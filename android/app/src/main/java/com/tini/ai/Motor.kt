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
 *
 * What the model has read (Tini's character, the chat, a picture) is kept in a file when it stops and given
 * back when it starts: reading all of it again takes a phone half a minute, giving it back a few milliseconds.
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
    /** Where the server keeps what it has read. Only this app can open it. */
    private val yuva = File(context.cacheDir, "yuva")
    /** The server has read something of the chat that is not in the file yet. */
    private var kirli = false
    /** What the server read last is not the chat; it must not replace the chat's file. */
    private var yabanci = false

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
            if (!yabanci || geriVer(current)) {
                yabanci = false
                kirli = true
                return current
            }
        }
        kapat()
        var ep = baslat(modelFile, goz, isActive)
        // A file the server cannot digest takes it down, though not always at once; geriVer has deleted it.
        if (!geriVer(ep)) ep = baslat(modelFile, goz, isActive)
        yabanci = false
        kirli = true
        return ep
    }

    private fun baslat(modelFile: File, goz: File?, isActive: () -> Boolean): MotorAdresi {
        stopLocked()
        if (!binary.isFile) throw MotorHatasi("Tini'nin motoru bu telefonun işlemcisine uygun değil (yalnızca 64 bit ARM destekleniyor).")
        if (!modelFile.isFile) throw MotorHatasi("Model dosyası bulunamadı. Modeli yeniden indir.")
        val port = ServerSocket(0).use { it.localPort }
        val key = randomKey()
        yuva.mkdirs()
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
            "--slot-save-path", yuva.path + "/",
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
        // Android may close a hidden app without a word.
        if (hidden || model?.let(::kayit) == null) timer.execute(::bostaKaydet)
    }

    /** The server is about to read something other than the chat: a drawing's description, a self test. */
    @Synchronized
    fun baskaIs() {
        if (users <= 1) kaydet() // Otherwise the server is busy with another turn and this would wait for it.
        yabanci = true
    }

    /** The chat was deleted: what was read of it goes too. */
    fun unut() {
        timer.execute {
            synchronized(this) {
                yabanci = true
                yuva.listFiles()?.forEach { it.delete() }
            }
        }
    }

    @Synchronized
    private fun bostaKaydet() {
        if (!inUse) kaydet()
    }

    /** The name tells the model, the app version and the length: a file cut short would crash the server. */
    private fun anahtar(m: File) = "%08x-".format("${m.name} ${m.length()} ${BuildConfig.VERSION_CODE}".hashCode())
    private fun kayit(m: File): File? = yuva.listFiles()?.firstOrNull { it.name == anahtar(m) + it.length() + ".bin" }

    private fun kaydet() {
        val ep = endpoint ?: return
        val m = model ?: return
        if (!kirli || yabanci || process?.isAlive != true) return
        kirli = false
        if (yuva.usableSpace < YUVA_YER) return
        val yeni = File(yuva, "yeni.bin")
        val oldu = yuvaIsi(ep, "save", yeni.name) && yeni.length() > 0
        if (oldu) yuva.listFiles()?.forEach { if (it != yeni) it.delete() }
        if (!oldu || !yeni.renameTo(File(yuva, anahtar(m) + yeni.length() + ".bin"))) yeni.delete()
    }

    /** False if there was a file and the server did not take it. */
    private fun geriVer(ep: MotorAdresi): Boolean {
        val f = model?.let(::kayit) ?: return true
        return yuvaIsi(ep, "restore", f.name).also { if (!it) f.delete() }
    }

    private fun yuvaIsi(ep: MotorAdresi, is_: String, ad: String): Boolean = try {
        val c = URL("${ep.baseUrl}/slots/0?action=$is_").openConnection() as HttpURLConnection
        c.connectTimeout = 1_000
        c.readTimeout = 15_000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Authorization", "Bearer ${ep.apiKey}")
        c.setRequestProperty("Content-Type", "application/json")
        try {
            c.outputStream.use { it.write("{\"filename\":\"$ad\"}".toByteArray()) }
            c.responseCode == 200
        } finally {
            c.disconnect()
        }
    } catch (e: IOException) {
        false
    }

    /**
     * Nothing of Tini is on the screen any more. The model is the largest thing in the phone's memory, so
     * Android would close the whole app for it: keep it only for a short look at another app.
     */
    fun arkaPlanda() {
        timer.execute { synchronized(this) { hidden = true; if (process?.isAlive == true && !inUse) { kaydet(); scheduleIdleStop() } } }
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
    fun stop() = kapat()

    private fun kapat() {
        if (!inUse) kaydet()
        stopLocked()
    }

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
        if (!inUse) kapat()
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
        /** A full chat takes about 80 MB; a phone with less room than this is left alone. */
        private const val YUVA_YER = 500_000_000L
        internal const val NO_MEMORY = "Telefonda bunun için yeterli boş bellek yok. Diğer uygulamaları kapatıp yeniden dene."

        /** Big cores only on most phones: 4 threads beats 8 that include the small cores. */
        fun defaultThreads(): Int = Runtime.getRuntime().availableProcessors().let { (it / 2).coerceIn(2, 4) }

        private fun randomKey(): String {
            val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
