package com.tini.ai

import android.util.Log
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class FircaHatasi(metin: String) : Exception(metin)

/**
 * Çizim programını (`motor/cizer.cpp`) çalıştırır. Ayrı süreçtir: çökse de uygulama kapanmaz, bitince belleği geri verir,
 * "sus" denince öldürülür. Ağa bağlanmaz.
 */
class Firca(
    private val libDir: File,
    private val program: File = File(libDir, "libtini-ciz.so"),
    private val parcacik: Int = Motor.defaultThreads(),
    private val enCokSaniye: Long = 600,
) {
    /** Resmi [cikis]a çizer, bitince döner. [aktif] false olursa yarıda bırakıp false döner; geride dosya kalmaz. */
    @Synchronized
    fun ciz(model: File, tarif: String, cikis: File, tohum: Long, aktif: () -> Boolean, asama: (String) -> Unit): Boolean {
        if (!program.isFile) throw FircaHatasi("Fırçam bu telefonun işlemcisine uymuyor (64 bit ARM gerekiyor).")
        val gunluk = File(cikis.path + ".txt")
        val p = try {
            ProcessBuilder(program.path, model.path, cikis.path, tohum.toString(), parcacik.toString())
                .redirectError(gunluk).apply { environment()["LD_LIBRARY_PATH"] = libDir.path }.start()
        } catch (e: IOException) {
            gunluk.delete()
            Log.w("Tini", "Çizim programı açılmadı", e)
            throw FircaHatasi("Fırçamı elime alamadım. Uygulamayı yeniden kurmayı dener misin?")
        }
        var oldu = false
        var okuyan: Thread? = null
        try {
            // Program erken kapandıysa yazılamaz; nedeni aşağıda çıkış kodundan anlaşılır.
            try { p.outputStream.use { it.write(tarif.toByteArray()) } } catch (e: IOException) { Log.w("Tini", "Tarif verilemedi", e) }
            okuyan = thread(isDaemon = true) {
                var son = ""
                try {
                    p.inputStream.bufferedReader().forEachLine { satir ->
                        val a = ASAMA.entries.firstOrNull { satir.startsWith(it.key) }?.value ?: son
                        if (a != son) { son = a; asama(a) }
                    }
                } catch (e: IOException) { /* Program öldürüldü. */ }
            }
            val bas = System.nanoTime()
            while (!p.waitFor(100, TimeUnit.MILLISECONDS)) {
                if (!aktif()) return false
                if (System.nanoTime() - bas > TimeUnit.SECONDS.toNanos(enCokSaniye)) throw FircaHatasi("Çizmek çok uzun sürdü, bıraktım. Diğer uygulamaları kapatıp yeniden dene.")
            }
            oldu = p.exitValue() == 0 && cikis.length() > 0
            if (!oldu) {
                Log.w("Tini", "Çizim ${p.exitValue()} ile bitti: " + gunluk.readText().takeLast(600))
                throw FircaHatasi(if (p.exitValue() == 128 + 9) Motor.NO_MEMORY else "Çizemedim. Bir daha dener misin?")
            }
            return true
        } finally {
            p.destroyForcibly()
            p.waitFor(1, TimeUnit.SECONDS)
            okuyan?.join(1_000) // Döndükten sonra aşama bildirilmesin.
            gunluk.delete()
            if (!oldu) cikis.delete()
        }
    }

    private companion object {
        /** Programın yazdığı aşamalar ve Tini'nin söylediği. */
        val ASAMA = mapOf("loading" to "Fırçamı hazırlıyorum…", "sampling" to "Çiziyorum…", "vae_decode" to "Boyuyorum…")
    }
}
