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
    @Test @Config(sdk = [35], qualifiers = "w411dp-h2400dp-420dpi") fun ayarlar() {
        modeller()
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz", sehir = "Bandırma") }
        ActivityScenario.launch<AnaEkran>(Intent(app, AnaEkran::class.java).putExtra("nere", "ayarlar")).use { s -> bekle(); s.onActivity { cek(it.window.decorView, "5-ayarlar", 1080, 6000) } }
    }
    @Test @Config(sdk = [26]) fun eski_android() = ekran("6-android8")

    @Test @Config(sdk = [26, 30, 34, 35], qualifiers = "w411dp-h891dp-420dpi") fun maskot_gezer_dinler_menusu_acilir() {
        ShadowSettings.setCanDrawOverlays(true)
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        app.ayarlar.degistir { it.copy(ekranda = true) }
        val k = Robolectric.buildService(MaskotServisi::class.java, Intent(app, MaskotServisi::class.java)).create().startCommand(0, 1)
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
        k.get().onStartCommand(Intent(app, MaskotServisi::class.java).setAction("kapat"), 0, 3); bekle(4)
        assertTrue(!app.ayarlar.simdi.ekranda && shadowOf(k.get()).isStoppedBySelf)
        k.destroy()
    }
}
