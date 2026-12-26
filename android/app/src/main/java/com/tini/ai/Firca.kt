package com.tini.ai

import android.util.Log
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.random.Random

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
            // Bitmiş programı "öldürmek" yazdığının okunmamış kalanını da atar.
            if (p.isAlive) { p.destroyForcibly(); p.waitFor(1, TimeUnit.SECONDS) }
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

/** Çizilmiş resim: [Resimler]deki adı ve İngilizce tarifi. */
data class Cizilen(val ad: String, val tarif: String)

/** İsteneni çizen; denemelerde sahtesi verilir. */
interface Ressam {
    /** Fırçası inmiş mi. */
    val hazir: Boolean

    /** [eski]: değiştirilecek resmin tarifi. Yarıda kesilirse null döner. */
    fun ciz(istek: String, eski: String?, aktif: () -> Boolean, asama: (String) -> Unit): Cizilen?
}

/** Tarifi zihne yazdırır, fırçaya çizdirir. */
class TelefonRessami(
    private val zihin: Zihin,
    private val firca: Firca,
    private val resimler: Resimler,
    private val model: () -> File?,
    private val bosBellek: () -> Long,
    private val zihniKapat: () -> Unit,
    /** Çizilirken yazılan yer. */
    private val gecici: File,
) : Ressam {
    private class Son(val tarif: Tarif, val tohum: Long)
    private var son: Son? = null

    override val hazir get() = model() != null

    override fun ciz(istek: String, eski: String?, aktif: () -> Boolean, asama: (String) -> Unit): Cizilen? {
        val m = model() ?: throw FircaHatasi("Fırçamı bulamadım. Yeniden indirir misin?")
        val onceki = son?.takeIf { it.tarif.aciklama == eski }
        val yeniden = onceki != null && Cizim.yenidenMi(istek)
        val tarif = if (yeniden) onceki.tarif else {
            asama("Ne çizeceğimi düşünüyorum…")
            zihin.tarif(istek, eski?.let { onceki?.tarif ?: Tarif("", it) }, aktif)
        }
        if (!aktif()) return null
        if (Cizim.uygunsuz("${tarif.konu} ${tarif.aciklama}")) throw ZihinHatasi("Bunu çizemem. Başka bir şey iste, onu çizeyim.")
        if (bosBellek() < AZ_BELLEK) zihniKapat()
        // Aynı tohum aynı resme götürür: "şapka taksın" denince yalnız istenen değişsin.
        val tohum = if (onceki != null && !yeniden) onceki.tohum else Random.nextLong(1, Int.MAX_VALUE.toLong())
        val f = File(gecici, "cizim.png")
        if (!firca.ciz(m, tarif.cizim, f, tohum, aktif, asama)) return null
        val ad = resimler.al(f)
        son = Son(tarif, tohum)
        return Cizilen(ad, tarif.aciklama)
    }

    private companion object {
        /** Boş bellek bundan azsa zihin açıkken fırça sığmayabilir. */
        const val AZ_BELLEK = 1_500_000_000L
    }
}
