package com.tini.ai

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Gerçek zihin, kulak ve sesle bütün konuşma: ses dosyası mikrofondan gelir gibi okunur, Tini duyar,
 * düşünür ve cevabını seslendirir. Ortam: TINI_SERVER, TINI_MODEL, TINI_SES (modeller), TINI_WAV (klasör), TINI_JNI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class GercekModelTest {
    private class DosyaMikrofonu(f: File) : Mikrofon {
        private val ses: FloatArray
        private var i = -16_000 // başta bir saniye sessizlik
        init {
            val b = ByteBuffer.wrap(f.readBytes().drop(44).toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            ses = FloatArray(b.remaining()) { b.get(it) / 32768f }
        }
        override fun oku(tampon: FloatArray): Boolean {
            for (k in tampon.indices) { tampon[k] = ses.getOrElse(i) { 0.0001f }; i++ }
            return true
        }
        override fun close() = Unit
    }

    @Test fun duyar_dusunur_konusur() {
        val s = System.getenv("TINI_SERVER"); val m = System.getenv("TINI_MODEL"); val d = System.getenv("TINI_SES"); val w = System.getenv("TINI_WAV")
        assumeNotNull(s, m, d, w)
        val c = ApplicationProvider.getApplicationContext<android.app.Application>()
        val motor = Motor(c, File(s!!).parentFile!!, File(s), File("build/motor.log"), 4)
        val bul = { x: ModelDosyasi -> File(d!!).walk().first { it.name == x.ad } }
        val kulak = Kulak(bul, File("src/main/assets/silero_vad.onnx"), 4)
        val agiz = Agiz(bul, 4)
        val telefon = SahteTelefon()
        val dosyalar = File(w!!).listFiles()!!.filter { it.extension == "wav" }.sorted()
        for (f in dosyalar) {
            var konusulan = 0f
            var ilk = 0L
            val bas0 = System.nanoTime()
            var sira = 0
            val sohbet = Sohbet(
                CoroutineScope(SupervisorJob() + Dispatchers.Default), { Ayar(isim = "Deniz") }, Eller(telefon, Internet("http://127.0.0.1:1"), BellekNot(), BellekNot(), BellekHatirlatici(), { Ayar() }, {}),
                Zihin({ _, a -> motor.ensureRunning(File(m!!), null, a) }) { motor.done() },
                { object : SesTakimi {
                    override val kulak = kulak
                    override val agiz = agiz
                    override fun mikrofon(): Mikrofon = if (sira++ == 0) DosyaMikrofonu(f) else object : Mikrofon { override fun oku(tampon: FloatArray) = true; override fun close() = Unit }.let { DosyaMikrofonu(File(w, "sessiz")) }
                    override val hoparlor = Hoparlor { p, _ -> if (ilk == 0L) ilk = System.nanoTime(); konusulan += p.ornekler.size.toFloat() / p.hiz }
                    override fun odak(al: Boolean) = Unit
                } },
                object : Defter { override fun oku() = emptyList<Mesaj>(); override fun yaz(mesajlar: List<Mesaj>) = Unit },
                object : Ressam { override val hazir = false; override fun ciz(istek: String, eski: String?, aktif: () -> Boolean, asama: (String) -> Unit) = null }, {},
            )
            sohbet.konusYaDaSus()
            val son = System.nanoTime() + 150_000_000_000L
            while (sohbet.mesgul && System.nanoTime() < son) Thread.sleep(50)
            assertTrue("${f.name}: süre yetmedi", !sohbet.mesgul)
            val l = sohbet.mesajlar.value
            println("SES ${f.name}: ${l.joinToString(" | ") { (if (it.ben) "DUYDU: " else "TINI: ") + it.metin }}  [ilk ses ${(ilk - bas0) / 100_000_000 / 10.0} sn, ${"%.1f".format(konusulan)} sn konuştu] ${sohbet.durum.value}")
            assertTrue("$l", l.size == 2 && l[0].ben && !l[1].ben && !l[1].hata && konusulan > .5f)
        }
        println("TELEFON: ${telefon.olan}")
        motor.stop(); kulak.close()
        // Konuşurken kapatılırsa çökmez: önce cümle biter.
        var bitti: SesParcasi? = null
        val okuyan = kotlin.concurrent.thread { bitti = agiz.seslendir("Bu cümle bitmeden kapatılmak isteniyor ama önce sonuna kadar okunması gerekiyor.", 2, 1f) }
        Thread.sleep(150)
        agiz.close()
        okuyan.join()
        assertTrue(bitti!!.ornekler.isNotEmpty())
    }
}
