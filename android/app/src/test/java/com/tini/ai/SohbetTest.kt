package com.tini.ai

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

/** Sohbetin resimli akışı: çizdirme, değiştirme, susturma, gösterilen resme bakma. Ses yoktur. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SohbetTest {
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val telefon = SahteTelefon()
    private val sunucu = SahteSunucu("Sevindim! Bugün hava da çok güzel.", "Rica ederim!", "Olur!", "Tamam!")
    private val silinen: MutableList<Set<String>> = Collections.synchronizedList(ArrayList())
    private val haller: MutableList<Durum> = Collections.synchronizedList(ArrayList())
    private val defter = object : Defter {
        var l = emptyList<Mesaj>()
        override fun oku() = l
        override fun yaz(mesajlar: List<Mesaj>) { l = mesajlar }
    }

    private val ressam = object : Ressam {
        override var hazir = true
        val istenen: MutableList<String> = Collections.synchronizedList(ArrayList())
        var is_: (aktif: () -> Boolean) -> Cizilen? = { Cizilen("${istenen.size}-a.png", "a cat ${istenen.size}") }
        override fun ciz(istek: String, eski: String?, aktif: () -> Boolean, asama: (String) -> Unit): Cizilen? {
            istenen += "$istek|$eski"
            asama("Çiziyorum…")
            return is_(aktif)
        }
    }

    private val sohbet: Sohbet by lazy {
        val yok = "http://127.0.0.1:1"
        val eller = Eller(telefon, Internet(yok, yok, yok, yok, yok), BellekNot(), BellekNot(), BellekHatirlatici(), { Ayar() }, {}, sonCizim = { sohbet.sonCizim })
        val zihin = Zihin({ goz, _ -> sunucu.adres(goz) }, resimOku = { it.toByteArray() })
        Sohbet(kapsam, { Ayar() }, eller, zihin, { throw SesHatasi("ses yok") }, defter, ressam, { silinen += it }).also { s -> kapsam.launch(Dispatchers.Unconfined) { s.durum.collect { haller += it } } }
    }

    @After fun kapat() { kapsam.cancel(); sunucu.close() }

    private fun de(soz: String, resim: String? = null) { sohbet.yaz(soz, resim); bekle() }
    private fun bekle() {
        val son = System.nanoTime() + 10_000_000_000
        while (sohbet.mesgul) { check(System.nanoTime() < son) { "takıldı: ${sohbet.durum.value}" }; Thread.sleep(5) }
    }
    private val sonMesaj get() = sohbet.mesajlar.value.last()

    @Test fun cizilen_resim_sohbette_ve_balonda_cikar() {
        de("Uzayda bir kedi çiz")
        assertEquals(listOf(Mesaj(true, "Uzayda bir kedi çiz"), Mesaj(false, "İşte çizdim!", resim = "1-a.png", tarif = "a cat 1")), sohbet.mesajlar.value)
        assertEquals(sohbet.mesajlar.value, defter.l)
        assertTrue("$haller", haller.any { it.hal == Hal.CIZ && it.balon == "Çiziyorum…" })
        assertEquals("maskotun balonunda resim kalır", Durum(balon = "İşte çizdim!", resim = "1-a.png"), sohbet.durum.value)
    }

    @Test fun cizdikten_sonra_degisiklik_istenir() {
        de("Uzayda bir kedi çiz"); de("Kırmızı şapka taksın"); de("Çok güzel olmuş"); de("Arka plan mavi olsun")
        assertEquals(listOf("Uzayda bir kedi çiz|null", "Kırmızı şapka taksın|a cat 1", "Arka plan mavi olsun|a cat 2"), ressam.istenen)
        de("Teşekkürler"); de("Harikasın"); de("Gece olsun")
        assertEquals("aradan sohbet geçti, artık resme söylenmiş sayılmaz", 3, ressam.istenen.size)
    }

    @Test fun ayni_sozdeki_is_yapilir_soylenir_sonra_cizilir() {
        de("Feneri aç ve uzayda bir kedi çiz")
        assertEquals(listOf("fener:true"), telefon.olan)
        assertEquals(listOf("Feneri aç ve uzayda bir kedi çiz", "Feneri açtım.", "İşte çizdim!"), sohbet.mesajlar.value.map { it.metin })
        de("Kar yağsın ve feneri kapat")
        assertEquals(listOf("uzayda bir kedi çiz|null", "Kar yağsın|a cat 1"), ressam.istenen)
        ressam.hazir = false
        de("Feneri aç ve bir ev çiz")
        assertEquals("beklerken iş yeniden yapılmaz", ElSonucu.Ciz("bir ev çiz", null), sohbet.bekleyenCizim.value)
        ressam.hazir = true
        sohbet.bekleyeniCiz(); bekle()
        assertEquals(listOf("fener:true", "fener:false", "fener:true"), telefon.olan)
        assertEquals("bir ev çiz|null", ressam.istenen.last())
    }

    @Test fun firca_yoksa_soyler_inince_bekleyeni_cizer() {
        ressam.hazir = false
        de("Uzayda bir kedi çiz")
        assertTrue(sonMesaj.metin, "fırça" in sonMesaj.metin && sonMesaj.resim == null && !sonMesaj.hata)
        assertEquals(ElSonucu.Ciz("Uzayda bir kedi çiz", null), sohbet.bekleyenCizim.value)
        assertEquals(0, ressam.istenen.size)
        sohbet.bekleyeniCiz(); bekle()
        assertEquals("fırça hâlâ yoksa ses çıkarmaz", 2, sohbet.mesajlar.value.size)
        ressam.hazir = true
        sohbet.bekleyeniCiz(); bekle()
        assertEquals("Uzayda bir kedi çiz|null", ressam.istenen.single())
        assertEquals("1-a.png", sonMesaj.resim)
        assertNull(sohbet.bekleyenCizim.value)
        assertEquals("isteği yeniden yazmaz", 1, sohbet.mesajlar.value.count { it.ben })
        sohbet.bekleyeniCiz(); bekle()
        assertEquals("bekleyen yoksa çizmez", 1, ressam.istenen.size)
        ressam.hazir = false
        de("Bir ev çiz"); sohbet.cizimdenVazgec()
        assertNull(sohbet.bekleyenCizim.value)
        de("Bir ev çiz"); sohbet.yeniSohbet()
        assertNull(sohbet.bekleyenCizim.value)
    }

    @Test fun susturunca_cizim_eklenmez() {
        val basladi = AtomicInteger()
        // Resim tam susturulurken bitmiş olsun: yine de eklenmez.
        ressam.is_ = { aktif -> basladi.set(1); while (aktif()) Thread.sleep(5); basladi.set(2); Cizilen("8-c.png", "a cat") }
        sohbet.yaz("Uzayda bir kedi çiz")
        while (basladi.get() == 0) Thread.sleep(5)
        sohbet.dur()
        assertFalse(sohbet.mesgul)
        while (basladi.get() == 1) Thread.sleep(5)
        ressam.is_ = { Cizilen("9-b.png", "a dog") }
        de("Bir köpek çiz")
        assertEquals("eklenmeyen resim silinir", listOf(setOf("8-c.png")), silinen)
        assertEquals(listOf("Uzayda bir kedi çiz", "Bir köpek çiz", "İşte çizdim!"), sohbet.mesajlar.value.map { it.metin })
    }

    @Test fun olmayinca_nedenini_sohbette_soyler() {
        ressam.is_ = { throw FircaHatasi("Çizemedim. Bir daha dener misin?") }
        de("Uzayda bir kedi çiz")
        assertEquals(Mesaj(false, "Çizemedim. Bir daha dener misin?", hata = true), sonMesaj)
    }

    /** Düğmenin hâli mesajdan bir an sonra yetişir; ekran da onu akıştan izler. */
    private fun tekrarOlur(beklenen: Boolean) = kotlinx.coroutines.runBlocking { kotlinx.coroutines.withTimeout(5_000) { sohbet.tekrarOlur.first { it == beklenen } } }

    @Test fun olmayan_cevap_yeniden_denenir() {
        ressam.is_ = { throw FircaHatasi("Çizemedim.") }
        de("Feneri aç ve bir kedi çiz")
        tekrarOlur(true); assertTrue(sonMesaj.hata)
        ressam.is_ = { Cizilen("2-a.png", "a cat") }
        sohbet.yenidenDene(); bekle()
        assertEquals("fener bir daha yanmaz, hata satırı kalkar", listOf("Feneri aç ve bir kedi çiz", "Feneri açtım.", "İşte çizdim!"), sohbet.mesajlar.value.map { it.metin })
        assertEquals(listOf("fener:true"), telefon.olan)
        tekrarOlur(false)
        sohbet.yenidenDene(); bekle(); assertEquals(3, sohbet.mesajlar.value.size)
        ressam.is_ = { throw FircaHatasi("Çizemedim.") }
        de("Bir ev çiz"); de("Saat kaç?")
        tekrarOlur(false) // Sonra başka söz söylendi.
    }

    @Test fun yedekteki_sohbet_acik_sohbeti_ezmez() {
        assertTrue(sohbet.geriYukle(listOf(Mesaj(true, "eski"), Mesaj(false, "evet"))))
        assertEquals(sohbet.mesajlar.value, defter.l)
        assertFalse(sohbet.geriYukle(listOf(Mesaj(true, "başka")))); assertEquals("eski", sohbet.mesajlar.value[0].metin)
    }

    @Test fun kural_takilirsa_soru_modele_gider() {
        val yok = "http://127.0.0.1:1"
        val bozuk = object : Telefon by SahteTelefon() { override fun fener(acik: Boolean): Boolean = throw NumberFormatException("çok uzun") }
        val eller = Eller(bozuk, Internet(yok, yok, yok, yok, yok), BellekNot(), BellekNot(), BellekHatirlatici(), { Ayar() }, {})
        var soruldu = 0
        val s = Sohbet(kapsam, { Ayar() }, eller, Zihin({ goz, _ -> soruldu++; sunucu.adres(goz) }, resimOku = { it.toByteArray() }), { throw SesHatasi("ses yok") }, defter, ressam, {})
        s.yaz("feneri aç")
        val son = System.nanoTime() + 10_000_000_000
        while (s.mesgul && System.nanoTime() < son) Thread.sleep(5)
        assertEquals(1, soruldu)
    }

    @Test fun gosterilen_resme_zihin_bakar_eller_karismaz() {
        de("Feneri aç", "1-foto.jpg")
        assertEquals("söz resme söylendi", emptyList<String>(), telefon.olan)
        assertEquals(Mesaj(true, "Feneri aç", resim = "1-foto.jpg"), sohbet.mesajlar.value[0])
        assertEquals("Sevindim! Bugün hava da çok güzel.", sonMesaj.metin)
        assertTrue("image_url" in sunucu.gelen.single())
        assertTrue("$haller", haller.any { "Resme bakıyorum" in it.balon })
        de("Süt kaç lira?")
        assertTrue("resim hâlâ önünde", "image_url" in sunucu.gelen[1] && "Süt kaç lira?" in sunucu.gelen[1])
        de("  ", "2-foto.jpg")
        assertEquals("Bu resimde ne var?", sohbet.mesajlar.value.last { it.ben }.metin)
        de("  ")
        assertEquals("boş söz gitmez", 3, sunucu.gelen.size)
    }

    @Test fun sohbetten_dusen_resimler_silinir() {
        defter.l = (1..199).map { Mesaj(it % 2 == 1, "m$it", resim = if (it <= 3) "$it-x.png" else null) }
        de("Uzayda bir kedi çiz")
        assertEquals(setOf("2-x.png", "3-x.png", "1-a.png"), sohbet.resimler)
        assertEquals("yalnız düşen silinir", listOf(setOf("1-x.png")), silinen)
        sohbet.seslen("Çayı ocaktan al!", sesli = false)
        assertEquals(setOf("2-x.png"), silinen.last())
        repeat(3) { sohbet.seslen("Çayı ocaktan al!", sesli = false) }
        assertEquals("resim düşmediyse bir şey silinmez", 3, silinen.size)
        assertEquals(setOf("3-x.png"), silinen.last())
        sohbet.yeniSohbet()
        assertEquals("yeni sohbet: hiçbiri kalmaz", setOf("1-a.png"), silinen.last())
    }

    @Test fun cevap_yazilirken_gelen_hatirlatici_kaybolmaz() {
        // İlk parça sohbete düştüğü anda, cevabın kalanı gelmeden çalar.
        kapsam.launch(Dispatchers.Unconfined) {
            sohbet.mesajlar.first { l -> l.lastOrNull()?.ben == false }
            sohbet.seslen("Hatırlatayım: çayı.", sesli = true)
        }
        de("Bugün çok yoruldum")
        assertEquals(listOf("Bugün çok yoruldum", "Sevindim! Bugün hava da çok güzel.", "Hatırlatayım: çayı."), sohbet.mesajlar.value.map { it.metin })
        assertEquals("dosyada da durur", sohbet.mesajlar.value, defter.l)
    }
}
