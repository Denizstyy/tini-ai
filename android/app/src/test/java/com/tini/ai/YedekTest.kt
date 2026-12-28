package com.tini.ai

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDateTime

/** Kullanıcının aldığı yedek ve Android'in kendiliğinden kopyalamadıkları. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YedekTest : EkranDenemesi() {
    private val z = LocalDateTime.of(2030, 1, 1, 9, 0) // Salı

    private fun doldur() {
        app.ayarlar.degistir { it.copy(isim = "Deniz", sehir = "Bandırma", ses = 6, kurulduMu = true) }
        app.notlar.yaz(listOf("süt alınacak")); app.hafiza.yaz(listOf("kahveyi şekersiz severim")); app.liste.yaz(listOf("ekmek"))
        app.hatirlaticilar.ekle(z.plusDays(1), "ilacımı"); app.hatirlaticilar.ekle(z.plusDays(2), "çöpü", listOf(DayOfWeek.THURSDAY)); app.hatirlaticilar.ekle(z.plusDays(3), "kirayı", her = "ay4")
        app.dersler.yaz(listOf("1 matematik", "1 fizik", "1 matematik", "0 40 08:30 09:20")); app.takvim.yaz(listOf("2030-01-04T10:00 tarih sınavı")); app.puanlar.yaz(listOf("2026-12-24 85 matematik")); app.gunlukler.yaz(listOf("2026-12-24 para -50 market"))
        app.sohbet.geriYukle(listOf(Mesaj(true, "Bu ne?", resim = "1-a.jpg"), Mesaj(false, "Kedi.")))
    }

    private fun bosalt() {
        app.ayarlar.degistir { Ayar(kurulduMu = true) }
        for (n in listOf(app.notlar, app.hafiza, app.liste, app.dersler, app.takvim, app.puanlar, app.gunlukler)) n.yaz(emptyList())
        app.hatirlaticilar.hepsi().forEach { app.hatirlaticilar.sil(it.no) }
        app.sohbet.yeniSohbet()
    }

    @Test fun yedek_dosyaya_gider_oldugu_gibi_doner() {
        doldur()
        val f = File(app.cacheDir, "yedek.json").apply { writeText("x".repeat(10_000)) } // Üstüne yazılan daha uzundu.
        val yer = Uri.fromFile(f)
        assertEquals("Yedeği kaydettim.", app.yedekAl(yer))
        assertTrue("resmin adı girmez", "1-a.jpg" !in f.readText())
        bosalt()
        val c = app.yedekYukle(yer)
        assertTrue(c, listOf("1 not", "1 bilgi", "1 liste", "3 hatırlatıcı", "3 ders", "1 sınav", "sohbetin").all { it in c })
        val a = app.ayarlar.simdi
        assertEquals(listOf("Deniz", "Bandırma", 6, true), listOf(a.isim, a.sehir, a.ses, a.kurulduMu))
        assertEquals(listOf("süt alınacak") to listOf("ekmek"), app.notlar.oku() to app.liste.oku())
        assertEquals(listOf("2026-12-24 85 matematik"), app.puanlar.oku()); assertEquals(listOf("2026-12-24 para -50 market"), app.gunlukler.oku())
        assertEquals(listOf("1 matematik", "1 fizik", "1 matematik", "0 40 08:30 09:20") to listOf("2030-01-04T10:00 tarih sınavı"), app.dersler.oku() to app.takvim.oku())
        assertEquals(listOf("${z.plusDays(1)} ilacımı []", "${z.plusDays(2)} çöpü [THURSDAY]", "${z.plusDays(3)} kirayı []ay4"), app.hatirlaticilar.hepsi().map { "${it.zaman} ${it.metin} ${it.tekrar}${it.her}" })
        assertEquals(listOf(Mesaj(true, "Bu ne?"), Mesaj(false, "Kedi.")), app.sohbet.mesajlar.value)
        // İkinci kez yüklemek çoğaltmaz, açık sohbete dokunmaz.
        val iki = app.yedekYukle(yer)
        assertTrue(iki, "eklenecek başka bir şey yoktu" in iki && "Açık bir sohbetin" in iki)
        assertEquals(3, app.hatirlaticilar.hepsi().size); assertEquals(1, app.notlar.oku().size)
    }

    @Test fun eski_sohbetler_ve_kartlar_yedege_girer() {
        app.arsiv.hepsiniSil(); app.arsiv.koy(listOf(Mesaj(true, "Merhaba"), Mesaj(false, "Selam!")), 1_000L); app.kartlar.yaz(listOf("Malazgirt = 1071")); app.yanlislar.yaz(listOf("Türkiye'nin başkenti neresi? | ankara | Ankara."))
        val yer = Uri.fromFile(File(app.cacheDir, "arsiv.json").apply { createNewFile() }); app.yedekAl(yer)
        app.arsiv.hepsiniSil(); app.kartlar.yaz(emptyList()); app.yanlislar.yaz(emptyList())
        val c = app.yedekYukle(yer)
        assertTrue(c, "1 eski sohbet" in c && "1 ezber kartı" in c)
        assertEquals(listOf(Mesaj(true, "Merhaba"), Mesaj(false, "Selam!")), app.arsiv.oku(1_000L)); assertEquals(listOf("Malazgirt = 1071"), app.kartlar.oku()); assertEquals(1, app.yanlislar.oku().size)
        assertTrue("çoğalmaz", "eski sohbet" !in app.yedekYukle(yer)); assertEquals(1, app.arsiv.liste.value.size)
        app.arsiv.hepsiniSil()
    }

    @Test fun bozuk_hatirlatici_otekileri_goturmez() {
        val f = File(app.cacheDir, "h.json")
        f.writeText("""[{"no":1,"zaman":"olmaz","metin":"a"},{"no":2,"zaman":"2030-01-02T09:00","metin":"ilacımı"}]""")
        assertEquals(listOf("ilacımı"), HatirlaticiDeposu(app, f).hepsi().map { it.metin })
        f.writeText("[{\"no\":1,")
        assertEquals(0, HatirlaticiDeposu(app, f).hepsi().size)
        assertTrue("okunamayan dosya kenara konur", File(f.path + ".bozuk").isFile)
    }

    @Test fun baska_dosya_yedek_sanilmaz() {
        doldur()
        val f = File(app.cacheDir, "x.json")
        for (s in listOf("", "merhaba", "[]", "{}", """{"tini":"x"}""", """{"tini":99}""")) {
            f.writeText(s)
            assertTrue(s, app.yedekYukle(Uri.fromFile(f)).let { "yedeği değil" in it || "güncelle" in it })
        }
        // Yarısı bozuk olan çökertmez: okunabilen gelir, geçmişte kalan hatırlatıcı gelmez.
        f.writeText("""{"tini":1,"ayarlar":{"ses":77,"boy":"DEV","isim":["x"]},"notlar":["a",{"b":1},null],"hatirlaticilar":[{"zaman":"dün"},{"zaman":"2020-01-01T09:00","metin":"eski"},{"zaman":"2020-01-01T09:00","metin":"her gün","gunler":"1234567"}],"sohbet":[5]}""")
        app.yedekYukle(Uri.fromFile(f))
        assertEquals(listOf("süt alınacak", "a"), app.notlar.oku()); assertEquals(6, app.ayarlar.simdi.ses); assertEquals("Deniz", app.ayarlar.simdi.isim)
        assertEquals(setOf("her gün", "ilacımı", "çöpü", "kirayı"), app.hatirlaticilar.hepsi().map { it.metin }.toSet())
        assertTrue(app.hatirlaticilar.hepsi().all { it.zaman > LocalDateTime.now() })
        assertEquals("Dosyayı okuyamadım.", app.yedekYukle(Uri.fromFile(File(app.cacheDir, "yok.json"))))
    }

    @Test fun android_hicbir_seyi_kendiliginden_kopyalamaz() {
        val x = app.resources.getXml(R.xml.yedek)
        val yerler = HashMap<String, HashSet<String>>()
        var bolum = ""
        while (x.next() != XmlPullParser.END_DOCUMENT) if (x.eventType == XmlPullParser.START_TAG) {
            if (x.name == "exclude") { assertEquals(".", x.getAttributeValue(null, "path")); yerler.getOrPut(bolum) { HashSet() } += x.getAttributeValue(null, "domain") } else bolum = x.name
        }
        val hepsi = setOf("root", "file", "database", "sharedpref", "external", "device_root", "device_file", "device_database", "device_sharedpref")
        assertEquals(mapOf("cloud-backup" to hepsi, "device-transfer" to hepsi), yerler)
    }

    @Test fun paylasilan_yazi_yazi_alanina_duser() {
        modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true) }
        val uzun = "Tini küçük bir yapay zekâ arkadaşıdır. ".repeat(8).trim()
        fun ac(i: Intent, f: (android.view.View) -> Unit) = androidx.test.core.app.ActivityScenario.launch<AnaEkran>(i.setClass(app, AnaEkran::class.java)).use { s -> bekle(); s.onActivity { f(it.window.decorView) } }
        ac(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, uzun)) { v ->
            cek(v, "22-paylasilan-yazi")
            assertTrue(yazilar(v), "Özetle" in yazilar(v) && acikMi(v, "Gönder"))
            assertTrue("kendiliğinden gitmez", app.sohbet.mesajlar.value.isEmpty() && app.gelenYazi.value == null)
            dokun(v, "Özetle")
            assertEquals("Şunu kısaca özetle:\n$uzun", app.sohbet.mesajlar.value.first().metin)
        }
        ac(Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, "serendipity")) { v -> assertTrue("Özetle" !in yazilar(v) && acikMi(v, "Gönder")) }
    }
}
