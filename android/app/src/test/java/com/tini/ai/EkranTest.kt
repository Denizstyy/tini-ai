package com.tini.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.view.View
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings
import java.io.File

/** Gerçek ekranları açar ve çökme arar. */
@RunWith(RobolectricTestRunner::class)
class EkranTest : EkranDenemesi() {
    private fun ekran(ad: String, nere: String? = null, yukseklik: Int? = null, hazirla: () -> Unit = {}) {
        hazirla()
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java).putExtra("nere", nere)).use { s ->
            bekle()
            s.onActivity { if (yukseklik == null) cek(it.window.decorView, ad) else cek(it.window.decorView, ad, 1080, yukseklik) }
        }
    }

    private fun sohbetli() {
        modeller()
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }
        SohbetDosyasi(File(app.filesDir, "sohbet.json"))
        app.sohbet.yaz("Saat kaç?"); bekle(30)
        app.sohbet.yaz("12 kere 12 kaç eder?"); bekle(30)
        assertEquals("${app.sohbet.mesajlar.value}", 4, app.sohbet.mesajlar.value.size)
        assertEquals("Sonuç 144.", app.sohbet.mesajlar.value.last().metin)
        assertEquals(Hal.BOS, app.sohbet.durum.value.hal)
    }

    @Test @Config(sdk = [35], qualifiers = "w360dp-h640dp-320dpi", fontScale = 2f) fun kucuk_ekran_kocaman_yazi() {
        sohbetli(); ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { s -> bekle(); s.onActivity { val v = it.window.decorView; cek(v, "26-kucuk", 720, 1280); assertTrue(yazilar(v), "Yeni" in yazilar(v) && "Sonuç 144." in yazilar(v)) } }
    }
    @Test @Config(sdk = [35], qualifiers = "w360dp-h740dp-420dpi") fun tablo_ekranda_tablo_gibi_durur() {
        modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }
        app.sohbet.geriYukle(listOf(Mesaj(true, "Kedi ve köpeği karşılaştıran bir tablo yap"), Mesaj(false, "İşte tablon:\n\n| Özellik | Kedi | Köpek |\n| :--- | :--- | :--- |\n| Sosyal yapı | Bağımsız | Sosyal |\n| Eğitim | Daha zor | Daha kolay |\n| İletişim | Ses ve vücut dili | Ses ve vücut dili |\n\nBaşka bir özellik ekleyeyim mi?")))
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { s -> bekle(); s.onActivity { val v = it.window.decorView; cek(v, "28-tablo", 945, 1942); assertTrue(yazilar(v), "Daha zor" in yazilar(v) && "|" !in yazilar(v)) } }
    }
    @Test @Config(sdk = [35], qualifiers = "w740dp-h360dp-land-320dpi") fun yan_cevrilince_konusma_gorunur() {
        sohbetli(); ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { s -> bekle(); s.onActivity { val v = it.window.decorView; cek(v, "27-yan", 1480, 720); assertTrue(yazilar(v), "Yeni sohbet" in yazilar(v) && "Sonuç 144." in yazilar(v)) } }
    }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun kurulum() = ekran("1-kurulum")
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun bos_sohbet() = ekran("2-bos") { modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") } }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun kod_kutuda_durur() = ekran("13-kod") {
        modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true) }
        app.sohbet.geriYukle(listOf(Mesaj(true, "Python'da iki sayıyı toplayan program yaz"), Mesaj(false, "Şöyle bir **program** olur:\n\n```python\nsayi1 = int(input(\"Birinci sayıyı gir: \"))\nsayi2 = int(input(\"İkinci sayıyı gir, sonra Enter'a bas: \"))\nprint(\"Toplam:\", sayi1 + sayi2)\n```\n\n`input` klavyeden yazılanı alır, `int` onu sayıya çevirir.")))
    }
    private fun dolu() {
        modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }
        val g = java.time.LocalDateTime.now().let { if (it.hour >= 18) it.plusDays(1) else it }.toLocalDate()
        app.dersler.yaz(java.time.DayOfWeek.entries.flatMap { listOf("${it.value} matematik", "${it.value} fizik", "${it.value} edebiyat") }); app.takvim.yaz(listOf("$g matematik sınavı", "${g}T16:30 dişçi"))
        app.gunluk.yap("günlük hedefim 50 soru", "gunluk hedefim 50 soru"); app.gunluk.yap("30 soru çözdüm", "30 soru cozdum"); app.gunluk.yap("günlük hedefim 2 saat", "gunluk hedefim 2 saat"); app.gunluk.yap("45 dakika ders çalıştım", "45 dakika ders calistim")
        for ((once, dk) in listOf(1L to 90, 2L to 30, 4L to 120, 6L to 60)) app.gunluk.ekle("calisma", java.math.BigDecimal(dk), gun = java.time.LocalDate.now().minusDays(once))
    }
    @Test @Config(sdk = [35]) fun hedeften_kalan_aksam_bildirilir() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val y = shadowOf(app.getSystemService(android.app.NotificationManager::class.java))
        fun cal() { app.hatirlaticilar.ekle(java.time.LocalDateTime.now().minusSeconds(1), Okul.HEDEF, java.time.DayOfWeek.entries); HatirlaticiAlici().onReceive(app, Intent(HatirlaticiAlici.CAL)); bekle(10) }
        cal(); assertEquals("Hedef yokken susar.", 0, y.allNotifications.size)
        app.gunluk.yap("Günlük hedefim 50 soru", "gunluk hedefim 50 soru"); app.gunluk.yap("30 soru çözdüm", "30 soru cozdum"); cal()
        val b = y.allNotifications.single(); assertEquals("Hedefine", b.extras.getString("android.title")); assertEquals("20 soru kaldı.", b.extras.getString("android.text"))
        shadowOf(app.getSystemService(android.app.NotificationManager::class.java)); app.getSystemService(android.app.NotificationManager::class.java).cancelAll()
        app.gunluk.yap("20 soru çözdüm", "20 soru cozdum"); cal(); assertEquals("Tamamlanan günde susar.", 0, y.allNotifications.size)
    }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun acilista_bugun_gorunur() = ekran("11-bugun") { dolu() }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-night-420dpi", fontScale = 1.5f) fun bugun_gece_buyuk_yazi() = ekran("12-bugun-gece", yukseklik = 3600) { dolu() }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun sohbet() = ekran("3-sohbet") { sohbetli() }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-night-420dpi") fun sohbet_gece() = ekran("4-sohbet-gece") { sohbetli() }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h2900dp-420dpi") fun ayarlar() {
        modeller()
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz", sehir = "Bandırma") }
        app.hatirlaticilar.ekle(java.time.LocalDateTime.now().plusDays(1).withHour(9).withMinute(0), "ilacımı almayı")
        app.hatirlaticilar.ekle(java.time.LocalDateTime.now().plusDays(1).withHour(21).withMinute(0), "köpeği gezdirmeyi", java.time.DayOfWeek.entries.take(5)); app.liste.yaz(listOf("ekmek"))
        app.notlar.yaz(listOf("süt alınacak")); app.hafiza.yaz(listOf("kahveyi şekersiz severim"))
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java).putExtra("nere", "ayarlar")).use { s -> bekle(); s.onActivity { cek(it.window.decorView, "5-ayarlar", 1080, 7600) } }
    }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun eski_zihinle_konusur_yenisini_onerir() = ekran("10-yeni-zihin") {
        // 1.0'dan güncellenen telefon: eski model duruyor, yenisi henüz inmedi.
        modeller()
        app.modeller.yol(Zihinler.HIZLI.dosya).delete()
        inmis(Zihinler.HAFIF.dosya)
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }
        app.modeller.basla()
        assertEquals(ModelHali.Yok, app.modeller.hal.value)
        assertTrue(app.modeller.konusabilir())
        assertEquals(Zihinler.HAFIF.dosya.ad, app.modeller.zihinYolu()!!.name)
        assertEquals(0L, app.modeller.digerZihinBoyu())
    }

    @Test @Config(sdk = [26, 33, 35]) fun hatirlatici_calar_ertelenir_yeniden_kurulur() {
        val saatler = shadowOf(app.getSystemService(android.app.AlarmManager::class.java))
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val d = app.hatirlaticilar
        assertTrue(d.ekle(java.time.LocalDateTime.now().minusSeconds(1), "ilacımı"))
        assertTrue(d.ekle(java.time.LocalDateTime.now().plusDays(1), "faturayı"))
        assertEquals(2, saatler.scheduledAlarms.size)
        assertEquals(2, HatirlaticiDeposu(app).hepsi().size) // Dosyadan okunur.
        HatirlaticiAlici().onReceive(app, Intent(HatirlaticiAlici.CAL)); bekle(10)
        val b = shadowOf(app.getSystemService(android.app.NotificationManager::class.java)).allNotifications.single()
        assertEquals("Ilacımı".length, b.extras.getString("android.title")!!.length)
        assertEquals(1, b.actions.size)
        assertEquals("Hatırlatayım: ilacımı.", app.sohbet.mesajlar.value.last().metin)
        assertEquals(listOf("faturayı"), d.hepsi().map { it.metin })
        HatirlaticiAlici().onReceive(app, Intent(HatirlaticiAlici.ERTELE).putExtra("no", 1).putExtra("metin", "ilacımı"))
        assertEquals(listOf("ilacımı", "faturayı"), d.hepsi().map { it.metin })
        for (a in saatler.scheduledAlarms.toList()) a.operation?.let { app.getSystemService(android.app.AlarmManager::class.java).cancel(it) }
        HatirlaticiAlici().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(2, saatler.scheduledAlarms.size)
        d.hepsi().forEach { d.sil(it.no) }
        assertEquals(0, saatler.scheduledAlarms.size)
    }

    @Test @Config(sdk = [35]) fun tekrar_eden_hatirlatici_siradaki_gune_kurulur() {
        val saatler = shadowOf(app.getSystemService(android.app.AlarmManager::class.java))
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val d = app.hatirlaticilar
        val dun = java.time.LocalDateTime.now().minusDays(1).withNano(0)
        d.ekle(dun, "ilacımı", java.time.DayOfWeek.entries)
        HatirlaticiAlici().onReceive(app, Intent(HatirlaticiAlici.CAL)); bekle(10)
        val h = HatirlaticiDeposu(app).hepsi().single()
        assertEquals(7, h.tekrar.size)
        assertTrue("${h.zaman}", h.zaman > java.time.LocalDateTime.now() && h.zaman <= dun.plusDays(2) && h.zaman.toLocalTime() == dun.toLocalTime())
        assertEquals("tek alarm, sıradaki güne", 1, saatler.scheduledAlarms.size)
        assertEquals("Hatırlatayım: ilacımı.", app.sohbet.mesajlar.value.last().metin)
        d.gelenler(); assertEquals("hemen yeniden çalmaz", 1, app.sohbet.mesajlar.value.size)
        d.sil(h.no); assertEquals(0, saatler.scheduledAlarms.size)
    }

    @Test @Config(sdk = [26, 35], qualifiers = "w411dp-h891dp-420dpi") fun gunun_ozeti_bildirilir_ana_ekranda_durur() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val y = shadowOf(app.getSystemService(android.app.NotificationManager::class.java))
        fun cal() { app.hatirlaticilar.ekle(java.time.LocalDateTime.now().minusSeconds(1), Okul.OZET, java.time.DayOfWeek.entries); HatirlaticiAlici().onReceive(app, Intent(HatirlaticiAlici.CAL)); bekle(10) }
        cal(); assertEquals("Boş günde susar.", 0, y.allNotifications.size)
        val w = shadowOf(android.appwidget.AppWidgetManager.getInstance(app))
        val no = w.createWidget(BugunPenceresi::class.java, R.layout.bugun)
        fun yazi() = w.getViewFor(no).findViewById<android.widget.TextView>(R.id.isler).text.toString()
        assertTrue(yazi(), "Bana söylediğin bir şey yok" in yazi())
        val gun = app.okul.ozet().first
        app.dersler.yaz(java.time.DayOfWeek.entries.flatMap { listOf("${it.value} matematik", "${it.value} fizik") }); app.takvim.yaz(listOf("$gun tarih sınavı")); bekle(10)
        assertTrue(yazi(), yazi().startsWith("2 ders: matematik, fizik\nTarih sınavı"))
        cek(w.getViewFor(no), "11-pencere", 700, 400)
        app.gunluk.yap("Günlük hedefim 100 soru", "gunluk hedefim 100 soru"); app.gunluk.yap("40 soru çözdüm", "40 soru cozdum"); bekle(10)
        assertTrue(yazi(), yazi().endsWith("Bugünkü hedef, soru: 40 / 100")); cek(w.getViewFor(no), "11-pencere-hedef", 700, 400)
        cal()
        val b = y.allNotifications.single()
        assertTrue(b.extras.getString("android.title")!!, b.extras.getString("android.title") in setOf("Bugün", "Yarın"))
        assertTrue("2 ders: matematik, fizik" in b.extras.getString("android.text")!!)
    }

    @Test @Config(sdk = [26, 35], qualifiers = "w411dp-h891dp-420dpi") fun yeni_sohbet_eskisini_kaybetmez() {
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }
        fun konus(vararg m: Mesaj) { app.sohbet.geriYukle(m.toList()); app.sohbet.yeniSohbet() }
        konus(Mesaj(false, "Hatırlatayım: çayı.")); assertEquals("Tini'nin tek başına söylediği sohbet değildir.", 0, app.arsiv.liste.value.size)
        konus(Mesaj(true, "Fotosentez nedir?"), Mesaj(false, "Bitkilerin besin yapması."), Mesaj(false, "olmadı", hata = true))
        konus(Mesaj(true, "Tarih sınavıma nasıl çalışayım, konular çok uzun ve zamanım az kaldı"), Mesaj(false, "Önce özet çıkar."))
        val l = app.arsiv.liste.value
        assertEquals(listOf(2, 2), l.map { it.adet }); assertEquals("Fotosentez nedir?", l[1].baslik); assertTrue(l[0].neZaman(), l[0].neZaman().startsWith("Bugün "))
        assertEquals("dosyadan okunur", l, SohbetArsivi(File(app.filesDir, "sohbetler")) { }.also { it.yenile() }.liste.value)
        modeller()
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { x -> bekle(); x.onActivity { val v = it.window.decorView; assertTrue(yazilar(v), "Eski sohbetler" in yazilar(v) && "Fotosentez nedir?" in yazilar(v)); cek(v, "12-eski-sohbetler", 1080, 3000) } }
        app.sohbet.eskiyiAc(l[1].no); bekle(5)
        assertEquals(listOf("Fotosentez nedir?", "Bitkilerin besin yapması."), app.sohbet.mesajlar.value.map { it.metin }); assertEquals(1, app.arsiv.liste.value.size)
        app.sohbet.eskiyiAc(l[0].no); assertEquals("açık sohbetin üstüne yazmaz", 2, app.sohbet.mesajlar.value.size); assertEquals(1, app.arsiv.liste.value.size)
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun eski_sohbetlerde_aranir() {
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }; app.arsiv.hepsiniSil()
        listOf("Fotosentez nedir?" to "Bitkilerin güneş ışığıyla kendi besinini yapmasıdır.", "Şiir yazar mısın" to "Deniz mavi, gök mavi.", "Merhaba" to "Selam!", "Kaç kıta var" to "Yedi.").forEachIndexed { i, (a, b) -> app.arsiv.koy(listOf(Mesaj(true, a), Mesaj(false, b)), 1000L + i) }
        assertEquals(setOf(1000L), app.arsiv.ara("GÜNEŞ ışığı").keys); assertEquals(setOf(1001L), app.arsiv.ara("siir").keys); assertEquals(0, app.arsiv.ara("volkan").size); assertEquals(0, app.arsiv.ara(" . ").size)
        assertTrue(app.arsiv.ara("besini").values.single(), app.arsiv.ara("besini").values.single().startsWith("…ışığıyla kendi") || "besinini" in app.arsiv.ara("besini").values.single())
        modeller()
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { x ->
            bekle(); x.onActivity { dokun(it.window.decorView, "Hepsini göster (4)") }; bekle(5)
            x.onActivity { val v = it.window.decorView; assertTrue(yazilar(v), "Sohbetlerde ara" in yazilar(v)); cek(v, "12b-sohbette-ara", 1080, 3000) }
        }
        app.arsiv.hepsiniSil()
    }

    @Test @Config(sdk = [35]) fun eski_sohbet_silinince_resmi_de_gider() {
        val dusen = ArrayList<Set<String>>()
        val d = SohbetArsivi(File(app.cacheDir, "arsiv"), 2) { dusen += it }
        fun koy(an: Long, resim: String) = d.koy(listOf(Mesaj(true, "s$an", resim = resim), Mesaj(false, "c")), an)
        koy(1, "a.png"); koy(1, "b.png"); koy(5, "b.png")
        assertEquals("en eskisi yer açar", listOf(5L, 2L), d.liste.value.map { it.no }); assertEquals(listOf(setOf("a.png")), dusen)
        d.sil(2); assertEquals("öbür sohbette geçen resim durur", 1, dusen.size)
        assertEquals(setOf("b.png"), d.resimler()); d.hepsiniSil(); assertEquals(setOf("b.png"), dusen.last()); assertEquals(0, d.liste.value.size)
    }

    @Test @Config(sdk = [35]) fun yeni_hatirlatici_eski_bildirimin_yerine_gecmez() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        for (m in listOf("ilacımı", "çayı")) {
            app.hatirlaticilar.ekle(java.time.LocalDateTime.now().minusSeconds(1), m)
            HatirlaticiAlici().onReceive(app, Intent(HatirlaticiAlici.CAL)); bekle(5)
        }
        val b = shadowOf(app.getSystemService(android.app.NotificationManager::class.java)).allNotifications
        assertEquals(2, b.size)
        fun ertelenen(n: android.app.Notification) = shadowOf(n.actions[0].actionIntent).savedIntent.getStringExtra("metin")
        assertEquals(setOf("ilacımı", "çayı"), b.map(::ertelenen).toSet())
    }

    @Test @Config(sdk = [34]) fun mikrofonsuz_maskot_uygulamayi_acar() {
        ShadowSettings.setCanDrawOverlays(true)
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        app.ayarlar.degistir { it.copy(ekranda = true) }
        // Telefon açılınca başlar: Android mikrofonu vermez.
        HatirlaticiAlici().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        val i = shadowOf(app).nextStartedService
        assertEquals(MaskotServisi::class.java.name, i.component!!.className)
        val k = Robolectric.buildService(MaskotServisi::class.java, i).create().startCommand(0, 1)
        bekle(10)
        org.robolectric.util.ReflectionHelpers.getField<MaskotGorunumu>(k.get(), "maskot").performClick()
        assertEquals("konus", shadowOf(app).nextStartedActivity.getStringExtra("nere"))
        assertEquals(Hal.BOS, app.sohbet.durum.value.hal)
        k.destroy()
    }

    private fun indirici(): org.robolectric.shadows.ShadowDownloadManager {
        Paket.bekleNs = 300_000_000
        org.robolectric.shadows.ShadowStatFs.registerStats(app.getExternalFilesDir("modeller")!!.path, 10_000_000, 9_000_000, 9_000_000)
        return shadowOf(app.getSystemService(android.app.DownloadManager::class.java))
    }

    @Test @Config(sdk = [35]) fun goz_ve_firca_ayri_iner() {
        val s = indirici()
        val m = app.modeller
        app.ayarlar.degistir { it.copy(zihin = Zihinler.HIZLI) }
        modeller()
        assertEquals(listOf(ModelHali.Yok, ModelHali.Yok), listOf(m.goz.hal.value, m.firca.hal.value))
        assertTrue(m.gozYolu() == null && m.fircaYolu() == null)
        m.goz.indir()
        assertEquals(1, s.requestCount)
        assertEquals(Zihinler.HIZLI.goz.adres, shadowOf(s.getRequest(0)).uri.toString())
        assertTrue(m.goz.hal.value is ModelHali.Iniyor)
        assertEquals("göz inerken Tini konuşur", listOf(ModelHali.Hazir, ModelHali.Yok), listOf(m.hal.value, m.firca.hal.value))
        m.goz.iptal()
        inmis(Zihinler.HIZLI.goz, FIRCA)
        m.basla()
        assertEquals(listOf(ModelHali.Hazir, ModelHali.Hazir), listOf(m.goz.hal.value, m.firca.hal.value))
        assertEquals(Zihinler.HIZLI.goz.ad, m.gozYolu()!!.name)
        m.firca.sil()
        assertTrue(m.fircaYolu() == null && m.firca.hal.value == ModelHali.Yok && m.gozYolu() != null && m.konusabilir())
    }

    @Test @Config(sdk = [35]) fun goz_konusan_zihne_uyar() {
        val m = app.modeller
        app.ayarlar.degistir { it.copy(zihin = Zihinler.HIZLI) }
        modeller()
        inmis(Zihinler.HIZLI.goz)
        app.ayarlar.degistir { it.copy(zihin = Zihinler.ZEKI) }
        m.basla()
        assertEquals("yeni zihin inene kadar eskisi bakar", Zihinler.HIZLI.goz.ad, m.gozYolu()!!.name)
        assertEquals(0L, m.digerZihinBoyu())
        inmis(Zihinler.ZEKI.dosya)
        m.basla()
        assertEquals("eski göz yeni zihne uymaz", null, m.gozYolu())
        assertEquals(ModelHali.Yok, m.goz.hal.value)
        assertEquals(Zihinler.ZEKI.goz.boy, m.goz.inecek)
        assertEquals(Zihinler.HIZLI.dosya.boy + Zihinler.HIZLI.goz.boy, m.digerZihinBoyu())
        m.digerZihniSil()
        assertTrue(!m.yol(Zihinler.HIZLI.dosya).exists() && !m.yol(Zihinler.HIZLI.goz).exists() && m.konusabilir())
        // 1.0'ın zihninin gözü yok: seçilen zihin istenir.
        m.yol(Zihinler.ZEKI.dosya).delete()
        inmis(Zihinler.ESKI)
        assertTrue(m.konusabilir() && m.gozYolu() == null)
    }

    @Test @Config(sdk = [35]) fun iptal_yalniz_kendi_paketini_durdurur() {
        val s = indirici()
        app.modeller.indir(); app.modeller.goz.indir(); app.modeller.firca.indir(kotaliDa = true)
        assertEquals(13, s.requestCount)
        app.modeller.goz.iptal()
        assertEquals(12, s.requestCount)
        assertTrue(app.modeller.hal.value is ModelHali.Iniyor && app.modeller.firca.hal.value is ModelHali.Iniyor)
        assertEquals(ModelHali.Yok, app.modeller.goz.hal.value)
        app.modeller.iptal()
        assertEquals(1, s.requestCount)
        assertTrue(app.modeller.firca.hal.value is ModelHali.Iniyor)
        app.modeller.sil()
        assertEquals("her şeyi silmek hepsini durdurur", 0, s.requestCount)
    }

    @Test @Config(sdk = [35]) fun inen_dosya_denetlenip_yerine_konur() {
        val s = indirici()
        var indi = 0
        val d = ModelDosyasi("deneme.gguf", "https://example.org/deneme.gguf", 7, sha("merhaba"))
        val p = object : Paket(app, app.kapsam, "-deneme", listOf(d), { "" }) { override fun indi() { indi++ } }
        p.indir()
        File(p.yol(d).path + ".part").writeText("bozuk!!")
        shadowOf(s.getRequest(0)).setStatus(android.app.DownloadManager.STATUS_SUCCESSFUL)
        sonuna { s.getRequest(1) != null }
        assertTrue("özeti tutmayan kullanılmaz", !p.yol(d).exists() && indi == 0)
        File(p.yol(d).path + ".part").writeText("merhaba")
        shadowOf(s.getRequest(1)).setStatus(android.app.DownloadManager.STATUS_SUCCESSFUL)
        sonuna { p.hal.value == ModelHali.Hazir }
        assertEquals("merhaba", p.yol(d).readText())
        assertEquals(1, indi)
    }

    private fun sha(yazi: String) = java.security.MessageDigest.getInstance("SHA-256").digest(yazi.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun sonuna(kosul: () -> Boolean) {
        val son = System.nanoTime() + 8_000_000_000
        while (System.nanoTime() < son && !kosul()) bekle(5)
        assertTrue("beklenen olmadı", kosul())
    }

    @Test @Config(sdk = [35]) fun bozulan_indirme_yalniz_kendini_yeniler() {
        val s = indirici()
        app.modeller.indir()
        assertTrue(app.modeller.hal.value.toString(), app.modeller.hal.value is ModelHali.Iniyor)
        assertEquals(11, s.requestCount)
        fun istek(no: Long) = shadowOf(s.getRequest(no))
        for (n in 0L..10L) istek(n).setStatus(android.app.DownloadManager.STATUS_RUNNING)
        istek(3).setStatus(android.app.DownloadManager.STATUS_FAILED)
        sonuna { s.getRequest(11) != null }
        assertEquals("ötekiler durmaz, bozulan yeniden sıraya girer", 11, s.requestCount)
        assertTrue(s.getRequest(3) == null && s.getRequest(11) != null && s.getRequest(2) != null)
        assertTrue(app.modeller.hal.value.toString(), app.modeller.hal.value is ModelHali.Iniyor)
        app.modeller.iptal()
        assertEquals(0, s.requestCount)
        assertEquals(ModelHali.Yok, app.modeller.hal.value)
    }

    @Test @Config(sdk = [35]) fun listeden_kaldirilan_indirme_soylenir() {
        val s = indirici()
        val m = app.modeller.firca
        m.indir()
        app.getSystemService(android.app.DownloadManager::class.java).remove(0L) // Kullanıcı bildirimden kaldırdı.
        sonuna { m.hal.value is ModelHali.Hata }
        assertTrue("${m.hal.value}", "kaldırılmış" in (m.hal.value as ModelHali.Hata).metin)
        assertEquals("kendiliğinden yeniden başlamaz", 0, s.requestCount)
        m.indir(); assertTrue(m.hal.value is ModelHali.Iniyor)
        m.iptal(); bekle(30); assertEquals("durdurulan iniş geri gelmez", ModelHali.Yok, m.hal.value)
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun wifi_beklerken_mobil_veriye_gecilir() {
        val s = indirici()
        modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true) }
        val m = app.modeller.goz
        // Sahte indirici bekleme nedenini veremiyor; durum elle konur.
        org.robolectric.util.ReflectionHelpers.getField<kotlinx.coroutines.flow.MutableStateFlow<ModelHali>>(m, "_hal").value = ModelHali.Iniyor(0, 1, Paket.WIFI_BEKLIYOR)
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java).putExtra("nere", "ayarlar")).use { a -> bekle(); a.onActivity { dokun(it.window.decorView, "Mobil veriyle indir") } }
        assertEquals(1, s.requestCount)
        assertTrue("yeni istek mobil veriyle", shadowOf(s.getRequest(0)).allowedOverMetered)
        m.iptal()
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h1600dp-420dpi") fun yapabildikleri_dokununca_denenir() {
        modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { a ->
            bekle()
            a.onActivity { x ->
                val v = x.window.decorView
                assertTrue(yazilar(v), "Oyun ve eğlence" in yazilar(v) && "Adam asmaca oynayalım" !in yazilar(v))
                dokun(v, "Oyun ve eğlence"); bekle(); cek(v, "25-yapabildiklerim", 1080, 3600)
                dokun(v, "Adam asmaca oynayalım"); sonuna { app.sohbet.mesajlar.value.size == 2 }
                assertTrue(app.sohbet.mesajlar.value.last().metin, "harf" in app.sohbet.mesajlar.value.last().metin)
            }
        }
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun cevabin_altindaki_dugmeler() {
        sohbetli()
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { a ->
            bekle()
            a.onActivity { x ->
                val v = x.window.decorView
                dokun(v, "Kopyala")
                assertEquals("Sonuç 144.", app.getSystemService(android.content.ClipboardManager::class.java).primaryClip!!.getItemAt(0).text)
                assertTrue("Sesli oku" in yazilar(v))
                dokun(v, "Paylaş"); val i = shadowOf(app).nextStartedActivity ?: shadowOf(x).nextStartedActivity
                @Suppress("DEPRECATION") val ic = i.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!; assertEquals("Sonuç 144.", ic.getStringExtra(Intent.EXTRA_TEXT))
                dokun(v, "Soruyu düzenle"); assertTrue(yazilar(v), "Gönder" in yazilar(v)); cek(v, "25-duzenle")
                app.uyari.value = "Bu resmi açamadım."; bekle(); cek(v, "23-uyari")
                assertTrue("Bu resmi açamadım." in yazilar(v)); dokun(v, "Tamam"); assertEquals(null, app.uyari.value)
                app.sohbet.yaz("Bugün çok yoruldum"); sonuna { !app.sohbet.mesgul }; bekle(); cek(v, "24-yeniden-dene")
                assertTrue(yazilar(v), "Yeniden dene" in yazilar(v) && "Kopyala" !in yazilar(v))
            }
        }
    }

    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun kayittan_sonra_geri_al_dugmesi() {
        sohbetli()
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java)).use { a ->
            bekle()
            a.onActivity { x ->
                val v = x.window.decorView
                fun yaz(soz: String) { app.sohbet.yaz(soz); sonuna { !app.sohbet.mesgul }; bekle() }
                yaz("Matematikten 80 aldım"); cek(v, "26-geri-al")
                assertTrue(yazilar(v), "Geri al" in yazilar(v)); dokun(v, "Geri al"); sonuna { !app.sohbet.mesgul }; bekle()
                assertTrue(yazilar(v), "Geri aldım" in yazilar(v)); assertEquals(null, app.sohbet.devamDugmesi(app.sohbet.mesajlar.value.last()))
                yaz("Bir fıkra anlat"); dokun(v, "Bir tane daha"); sonuna { !app.sohbet.mesgul }; bekle()
                assertEquals("Bir tane daha", app.sohbet.mesajlar.value.last { it.ben }.metin); assertTrue(!app.sohbet.mesajlar.value.last().hata)
                yaz("12 kere 12"); assertTrue(yazilar(v), "Bir tane daha" !in yazilar(v).substringAfter("Sonuç 144."))
            }
        }
    }

    @Test @Config(sdk = [35]) fun sinama_modelsiz_de_cokmez() {
        val l = ArrayList<String>()
        app.sinama().calistir { l += it }
        assertTrue("$l", l.any { it == "Zihin: inmemiş" } && l.any { it.startsWith("Ses: OLMADI") } && l.last() == "Bitti.")
    }

    @Test @Config(sdk = [26]) fun eski_android() = ekran("6-android8")

    @Test @Config(sdk = [26, 30, 34, 35], qualifiers = "w411dp-h891dp-420dpi") fun maskot_gezer_dinler_menusu_acilir() {
        ShadowSettings.setCanDrawOverlays(true)
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        app.ayarlar.degistir { it.copy(ekranda = true) }
        val k = Robolectric.buildService(MaskotServisi::class.java, Intent(app, MaskotServisi::class.java).putExtra("onde", true)).create().startCommand(0, 1)
        bekle(60)
        val pencereler = org.robolectric.util.ReflectionHelpers.getField<Any>(k.get(), "pencereler")
        assertTrue(pencereler is android.view.WindowManager)
        fun <T> alan(ad: String): T = org.robolectric.util.ReflectionHelpers.getField(k.get(), ad)
        val m: MaskotGorunumu = alan("maskot")
        val p = m.layoutParams as android.view.WindowManager.LayoutParams
        assertTrue(alan<Boolean>("eklendi"))
        assertTrue("düştü: ${p.y}", p.y > 500)
        cek(m, "7-maskot", p.width, p.height)
        app.sohbet.bildir("Merhaba! Ben Tini, ekranında dolaşıyorum. Konuşmak için bana dokun.")
        bekle(4)
        assertTrue(alan<Boolean>("balonEklendi"))
        val b: BalonGorunumu = alan("balon")
        val bp = b.layoutParams as android.view.WindowManager.LayoutParams
        cek(b, "8-balon", bp.width, bp.height)
        assertTrue("balon üstte", bp.y + bp.height <= p.y + p.height && bp.x >= 0 && bp.x + bp.width <= 1080)
        org.robolectric.util.ReflectionHelpers.callInstanceMethod<Any>(k.get(), "menuAc")
        val menu: View = alan("menu")
        val mp = menu.layoutParams as android.view.WindowManager.LayoutParams
        cek(menu, "9-menu", mp.width, mp.height)
        // Model yokken dokunmak çökmez, ne yapılacağını söyler.
        m.performClick(); bekle(20)
        assertTrue(app.sohbet.durum.value.toString(), "indir" in app.sohbet.durum.value.balon)
        val bildirim = shadowOf(k.get()).lastForegroundNotification
        assertEquals(3, bildirim.actions.size)
        k.get().onStartCommand(Intent(app, MaskotServisi::class.java).setAction("gizle"), 0, 2); bekle(4)
        assertTrue(!alan<Boolean>("eklendi"))
        app.gizli.value = false; bekle(4)
        assertTrue("ekrana gel", alan<Boolean>("eklendi"))
        k.get().onStartCommand(Intent(app, MaskotServisi::class.java).setAction("kapat"), 0, 3); bekle(4)
        assertTrue(!app.ayarlar.simdi.ekranda && shadowOf(k.get()).isStoppedBySelf)
        k.destroy()
    }
}
