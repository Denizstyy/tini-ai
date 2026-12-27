package com.tini.ai

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.ServerSocket
import java.net.URL
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/** Where a running model answers: an OpenAI-style chat API on this phone only. */
data class MotorAdresi(val baseUrl: String, val apiKey: String, /** Çalışan model dosyasının adı. */ val model: String = "", /** Resme bakabiliyor mu. */ val goz: Boolean = false)

class MotorHatasi(message: String) : Exception(message)

/**
 * Runs llama.cpp's server (shipped in the APK as libllama-server.so) as a child process with the
 * downloaded model. It listens on 127.0.0.1 with a random key, so other apps on the phone cannot
 * use it. The process holds the model in memory: it is stopped after [IDLE_MINUTES] without use,
 * and the next question starts it again.
 */
class Motor(
    context: Context,
    private val libDir: File = File(context.applicationInfo.nativeLibraryDir.orEmpty()),
    private val binary: File = File(libDir, "libllama-server.so"),
    private val logFile: File = File(context.cacheDir, "tini-server.log"),
    private val threads: Int = defaultThreads(),
    /** Tini ekranda değilken boş duran model kaç saniye bellekte kalır. */
    private val gizliyken: Long = HIDDEN_S,
) {
    private var process: Process? = null
    private var endpoint: MotorAdresi? = null
    private var model: File? = null
    private var eyes: File? = null
    private val timer = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "tini-idle").apply { isDaemon = true } }
    private var idleStop: ScheduledFuture<*>? = null
    /** A turn is using the server; it is never stopped for being idle or for memory meanwhile. */
    private var users = 0
    private val inUse get() = users > 0
    private var memoryShort = false
    private var hidden = false

    val running: Boolean @Synchronized get() = process?.isAlive == true

    /**
     * Starts the server if needed and waits until the model is loaded (several seconds the first
     * time). Blocking: call it off the main thread. [isActive] returning false gives up early.
     * The caller reports the end of its turn with [done].
     *
     * [goz] is the model's vision part. It takes half a gigabyte more, so it is loaded only when a
     * picture has to be seen; a server that already has it also answers plain questions. Gemma sees
     * a picture as 280 tokens: twice that read small print slightly better, but took three times as long.
     */
    @Synchronized
    fun ensureRunning(modelFile: File, goz: File? = null, isActive: () -> Boolean = { true }): MotorAdresi {
        hidden = false
        users++ // Matched by done(), also after a failure.
        idleStop?.cancel(false)
        val current = endpoint
        if (current != null && process?.isAlive == true && model == modelFile && (goz == null || goz == eyes)) {
            return current
        }
        stopLocked()
        if (!binary.isFile) throw MotorHatasi("Tini'nin motoru bu telefonun işlemcisine uygun değil (yalnızca 64 bit ARM destekleniyor).")
        if (!modelFile.isFile) throw MotorHatasi("Model dosyası bulunamadı. Modeli yeniden indir.")
        val port = ServerSocket(0).use { it.localPort }
        val key = randomKey()
        val command = listOf(
            binary.path,
            "--model", modelFile.path,
            "--host", "127.0.0.1",
            "--port", port.toString(),
            "--api-key", key,
            "--ctx-size", CONTEXT.toString(),
            "--parallel", "1",
            "--threads", threads.toString(),
            "--jinja",
            "--reasoning", "off",
            "--cache-ram", "0",
            // Without it Gemma cannot step back even one word in what it has read, and starts over, picture included.
            "--swa-full",
            "--no-webui",
        ) + (if (goz == null) emptyList() else listOf("--mmproj", goz.path))
        val builder = ProcessBuilder(command)
            .redirectErrorStream(true)
            .redirectOutput(logFile)
        builder.environment()["LD_LIBRARY_PATH"] = libDir.path
        val p = try {
            builder.start()
        } catch (e: IOException) {
            throw MotorHatasi("Tini'nin motoru başlatılamadı.")
        }
        process = p
        model = modelFile
        eyes = goz
        val ep = MotorAdresi("http://127.0.0.1:$port", key, modelFile.name, goz != null)
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(START_TIMEOUT_S)
        while (true) {
            if (!p.isAlive) {
                val killed = p.exitValue() == 128 + 9 // Android took the memory back.
                stopLocked()
                throw MotorHatasi(if (killed) NO_MEMORY else crashMessage())
            }
            if (!isActive()) {
                stopLocked()
                throw MotorHatasi("Durduruldu.")
            }
            if (healthy(ep)) break
            if (System.nanoTime() > deadline) {
                stopLocked()
                throw MotorHatasi("Model zamanında yüklenemedi. Diğer uygulamaları kapatıp yeniden dene.")
            }
            Thread.sleep(250)
        }
        endpoint = ep
        return ep
    }

    /** The turn that called [ensureRunning] is over: the idle countdown starts. */
    @Synchronized
    fun done() {
        users = maxOf(0, users - 1)
        if (inUse) return
        if (process?.isAlive == true) scheduleIdleStop()
        memoryShort = false
    }

    /**
     * Nothing of Tini is on the screen any more. The model is the largest thing in the phone's memory, so
     * Android would close the whole app for it: keep it only for a short look at another app.
     */
    fun arkaPlanda() {
        timer.execute { synchronized(this) { hidden = true; if (process?.isAlive == true && !inUse) scheduleIdleStop() } }
    }

    /** Tini is on the screen again: the model gets its full idle time back. */
    fun gorunur() {
        timer.execute { synchronized(this) { hidden = false; if (process?.isAlive == true && !inUse) scheduleIdleStop() } }
    }

    /**
     * Android is short of memory, or the app went to the background: stop soon, but let a
     * running turn finish (opening an app also sends the app to the background). Returns at
     * once, so it is safe on the main thread.
     */
    fun onMemoryShort() {
        timer.execute {
            synchronized(this) {
                if (process?.isAlive == true) {
                    memoryShort = true
                    if (!inUse) {
                        scheduleIdleStop()
                        memoryShort = false
                    }
                }
            }
        }
    }

    @Synchronized
    fun stop() = stopLocked()

    private fun stopLocked() {
        idleStop?.cancel(false)
        idleStop = null
        process?.let { p ->
            p.destroy()
            if (!p.waitFor(2, TimeUnit.SECONDS)) p.destroyForcibly()
        }
        process = null
        endpoint = null
        model = null
        eyes = null
    }

    private fun scheduleIdleStop() {
        idleStop?.cancel(false)
        val seconds = if (memoryShort) MEMORY_SHORT_S else if (hidden) gizliyken else TimeUnit.MINUTES.toSeconds(IDLE_MINUTES)
        idleStop = timer.schedule({ stopIfIdle() }, seconds, TimeUnit.SECONDS)
    }

    @Synchronized
    private fun stopIfIdle() {
        if (!inUse) stopLocked()
    }

    private fun healthy(ep: MotorAdresi): Boolean = try {
        val c = URL(ep.baseUrl + "/health").openConnection() as HttpURLConnection
        c.connectTimeout = 500
        c.readTimeout = 1000
        c.setRequestProperty("Authorization", "Bearer ${ep.apiKey}")
        try {
            c.responseCode == 200
        } finally {
            c.disconnect()
        }
    } catch (e: IOException) {
        false
    }

    private fun crashMessage(): String {
        val tail = try {
            logFile.readLines().takeLast(40).joinToString("\n")
        } catch (e: IOException) {
            ""
        }
        return when {
            "failed to allocate" in tail || "out of memory" in tail.lowercase() || "bad_alloc" in tail ->
                NO_MEMORY
            "failed to load model" in tail || "gguf" in tail.lowercase() && "error" in tail.lowercase() ->
                "Model dosyası okunamadı. Ayarlar'dan inen dosyaları silip yeniden indir."
            else -> "Tini'nin motoru beklenmedik biçimde kapandı."
        }
    }

    companion object {
        const val CONTEXT = 4096
        private const val START_TIMEOUT_S = 180L
        private const val IDLE_MINUTES = 5L
        private const val MEMORY_SHORT_S = 20L
        private const val HIDDEN_S = 90L
        internal const val NO_MEMORY = "Telefonda bunun için yeterli boş bellek yok. Diğer uygulamaları kapatıp yeniden dene."

        /** Big cores only on most phones: 4 threads beats 8 that include the small cores. */
        fun defaultThreads(): Int = Runtime.getRuntime().availableProcessors().let { (it / 2).coerceIn(2, 4) }

        private fun randomKey(): String {
            val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
