package com.tini.ai

import android.graphics.BitmapFactory
import androidx.core.content.FileProvider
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
import org.robolectric.util.ReflectionHelpers
import java.io.File

/**
 * Gerçek zihin, göz ve fırçayla yazılı sohbet: resim gösterilir, sorulur, çizdirilir. Ortam: TINI_SERVER, TINI_MODEL, TINI_GOZ,
 * TINI_CIZ (bu bilgisayar için derlenmiş tini-ciz), TINI_FIRCA ve TINI_SENARYO. Senaryonun her satırı "söz", isteğe bağlı olarak
 * sekmeyle ayrılmış "cevapta geçmesi gereken" ve "resmin yolu"dur; boş satır yeni sohbet demektir,
 * "!kapat" motoru kapatır. Çizilenler build/cizimler'dedir.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class GercekResimTest {
    @Test fun resme_bakar_ve_cizer() {
        val s = System.getenv("TINI_SERVER"); val m = System.getenv("TINI_MODEL"); val g = System.getenv("TINI_GOZ"); val senaryo = System.getenv("TINI_SENARYO")
        val ciz = System.getenv("TINI_CIZ"); val f = System.getenv("TINI_FIRCA")
        assumeNotNull(s, m, g, ciz, f, senaryo)
        ReflectionHelpers.getStaticField<MutableMap<*, *>>(FileProvider::class.java, "sCache").clear()
        val c = ApplicationProvider.getApplicationContext<android.app.Application>()
        val resimler = Resimler(c)
        val motor = Motor(c, File(s!!).parentFile!!, File(s), File("build/motor.log"), 4)
        val zihin = Zihin({ goz, a -> motor.ensureRunning(File(m!!), if (goz) File(g!!) else null, a) }, { emptyList() }, { resimler.oku(it) }, { resimler.kucukOku(it) }, motor::baskaIs) { motor.done() }
        val ressam = TelefonRessami(zihin, Firca(File(ciz!!).parentFile!!, File(ciz), 4), resimler, { File(f!!) }, { Long.MAX_VALUE }, motor::stop, c.cacheDir)
        val cizimler = File("build/cizimler").apply { deleteRecursively(); mkdirs() }
        val olmadi = mutableListOf<String>()
        fun yeni(): Sohbet {
            lateinit var sohbet: Sohbet
            val eller = Eller(SahteTelefon(), Internet("http://127.0.0.1:1"), BellekNot(), BellekNot(), BellekHatirlatici(), { Ayar() }, {}, sonSoz = { sohbet.sonSoz }, sonCizim = { sohbet.sonCizim })
            sohbet = Sohbet(
                CoroutineScope(SupervisorJob() + Dispatchers.Default), { Ayar(isim = "Deniz") }, eller, zihin, { throw AssertionError("ses istenmedi") },
                object : Defter { override fun oku() = emptyList<Mesaj>(); override fun yaz(mesajlar: List<Mesaj>) = Unit }, ressam, {},
            )
            return sohbet
        }
        var sohbet = yeni()
        var n = 0
        for (satir in File(senaryo!!).readLines().filterNot { it.startsWith("#") }) {
            if (satir.isBlank()) { sohbet = yeni(); println("---"); continue }
            if (satir == "!kapat") { motor.stop(); println("(motor kapandı)"); continue }
            val (soz, beklenen, yol) = satir.split('\t') + listOf("", "")
            val ad = yol.takeIf { it.isNotEmpty() }?.let { resimler.ekle(paylasilan(File(it))) }
            // Soruyu yazmak zaman alır; Tini o arada resme bakmaya başlar.
            System.getenv("TINI_YAZMA_SN")?.toLongOrNull()?.takeIf { ad != null }?.let { sohbet.hazirlan(ad!!); Thread.sleep(it * 1000) }
            val bas = System.nanoTime()
            val once = sohbet.mesajlar.value.size
            sohbet.yaz(soz, ad)
            while ((sohbet.mesgul || sohbet.mesajlar.value.size < once + 2) && System.nanoTime() - bas < 180_000_000_000) Thread.sleep(20)
            val cevap = sohbet.mesajlar.value.last()
            println("SEN${ad?.let { " [${yol.substringAfterLast('/')}]" }.orEmpty()}: $soz")
            println("TINI: ${cevap.metin}  [${"%.1f".format((System.nanoTime() - bas) / 1e9)} sn]${if (cevap.hata) " HATA" else ""}")
            cevap.resim?.let { r ->
                val k = File(cizimler, "${++n}.png").also { resimler.yol(r)!!.copyTo(it) }
                println("      ${k.name}: ${cevap.tarif}")
                if (BitmapFactory.decodeFile(k.path) == null) olmadi += "$soz: resim açılmadı"
            }
            if (cevap.ben || cevap.hata || beklenen.split('|').none { sade(it) in sade(cevap.metin) + if (cevap.resim != null) " resim" else "" }) olmadi += "$soz: ${cevap.metin}"
        }
        motor.stop()
        assertTrue(olmadi.joinToString("\n"), olmadi.isEmpty())
    }
}
