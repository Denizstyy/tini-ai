package com.tini.ai

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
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
import java.time.Duration

/** Gerçek ekranları açar, çökme arar ve görüntülerini build/ekranlar'a yazar. */
@RunWith(RobolectricTestRunner::class)
class EkranTest {
    private val app get() = ApplicationProvider.getApplicationContext<TiniApp>()

    private fun bekle(n: Int = 20) = repeat(n) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)); Thread.sleep(10) }

    private fun cek(v: View, ad: String, en: Int = 1080, boy: Int = 2340) {
        v.measure(View.MeasureSpec.makeMeasureSpec(en, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(boy, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, en, boy)
        bekle(4)
        val b = Bitmap.createBitmap(en, boy, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(b))
        File(File("build/ekranlar").apply { mkdirs() }, "$ad.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun modeller() {
        for (d in app.modeller.gerekenler()) java.io.RandomAccessFile(app.modeller.yol(d).apply { parentFile!!.mkdirs() }, "rw").use { it.setLength(d.boy) }
        app.modeller.basla()
        assertEquals(ModelHali.Hazir, app.modeller.hal.value)
    }

    private fun ekran(ad: String, nere: String? = null, hazirla: () -> Unit = {}) {
        hazirla()
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java).putExtra("nere", nere)).use { s ->
            bekle()
            s.onActivity { cek(it.window.decorView, ad) }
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

    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun kurulum() = ekran("1-kurulum")
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun bos_sohbet() = ekran("2-bos") { modeller(); app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") } }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun sohbet() = ekran("3-sohbet") { sohbetli() }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-night-420dpi") fun sohbet_gece() = ekran("4-sohbet-gece") { sohbetli() }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h2900dp-420dpi") fun ayarlar() {
        modeller()
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz", sehir = "Bandırma") }
        app.hatirlaticilar.ekle(java.time.LocalDateTime.now().plusDays(1).withHour(9).withMinute(0), "ilacımı almayı")
        app.notlar.yaz(listOf("süt alınacak")); app.hafiza.yaz(listOf("kahveyi şekersiz severim"))
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java).putExtra("nere", "ayarlar")).use { s -> bekle(); s.onActivity { cek(it.window.decorView, "5-ayarlar", 1080, 7600) } }
    }
    @Test @Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi") fun eski_zihinle_konusur_yenisini_onerir() = ekran("10-yeni-zihin") {
        // 1.0'dan güncellenen telefon: eski model duruyor, yenisi henüz inmedi.
        modeller()
        app.modeller.yol(Zihinler.HIZLI.dosya).renameTo(app.modeller.yol(Zihinler.HAFIF.dosya))
        java.io.RandomAccessFile(app.modeller.yol(Zihinler.HAFIF.dosya), "rw").use { it.setLength(Zihinler.HAFIF.dosya.boy) }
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

    @Test @Config(sdk = [35]) fun bozulan_indirme_yalniz_kendini_yeniler() {
        val y = app.getSystemService(android.app.DownloadManager::class.java)
        val s = shadowOf(y)
        ModelDeposu.bekleNs = 300_000_000
        org.robolectric.shadows.ShadowStatFs.registerStats(app.getExternalFilesDir("modeller")!!.path, 10_000_000, 9_000_000, 9_000_000)
        app.modeller.indir()
        assertTrue(app.modeller.hal.value.toString(), app.modeller.hal.value is ModelHali.Iniyor)
        assertEquals(11, s.requestCount)
        fun istek(no: Long) = shadowOf(s.getRequest(no))
        for (n in 0L..10L) istek(n).setStatus(android.app.DownloadManager.STATUS_RUNNING)
        istek(3).setStatus(android.app.DownloadManager.STATUS_FAILED)
        val son = System.nanoTime() + 8_000_000_000
        while (System.nanoTime() < son && (0L..40L).none { it > 10 && s.getRequest(it) != null }) bekle(5)
        assertEquals("ötekiler durmaz, bozulan yeniden sıraya girer", 11, s.requestCount)
        assertTrue(s.getRequest(3) == null && s.getRequest(11) != null && s.getRequest(2) != null)
        assertTrue(app.modeller.hal.value.toString(), app.modeller.hal.value is ModelHali.Iniyor)
        app.modeller.iptal()
        assertEquals(0, s.requestCount)
        assertEquals(ModelHali.Yok, app.modeller.hal.value)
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
