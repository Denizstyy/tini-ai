package com.tini.ai

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.provider.MediaStore
import android.view.View
import android.view.WindowManager
import androidx.core.content.FileProvider
import androidx.test.core.app.ActivityScenario
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowSettings
import org.robolectric.util.ReflectionHelpers
import java.io.File

/** Resim ekleme, gösterme, çizme ve paylaşmanın ekranları. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class ResimliEkranTest : EkranDenemesi() {
    @Before fun kur() {
        ReflectionHelpers.getStaticField<MutableMap<*, *>>(FileProvider::class.java, "sCache").clear()
        // Sınama kitaplığı ilk resmi arka planda açarken ara sıra çöküyor; ilkini burada açtırıyoruz.
        BitmapFactory.decodeFile(dosya("ilk.png", manzara(8, 8)).path)
        modeller()
        app.ayarlar.degistir { it.copy(kurulduMu = true, isim = "Deniz") }
    }

    /** Güneşli bir tepe. */
    private fun manzara(en: Int, boy: Int): Bitmap = Bitmap.createBitmap(en, boy, Bitmap.Config.ARGB_8888).also {
        val c = Canvas(it); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.rgb(126, 196, 232))
        p.color = Color.rgb(255, 209, 82); c.drawCircle(en * .75f, boy * .25f, boy * .12f, p)
        p.color = Color.rgb(92, 158, 88); c.drawOval(-en * .3f, boy * .6f, en * 1.2f, boy * 1.6f, p)
    }

    private fun dosya(ad: String, b: Bitmap) = File(app.cacheDir, ad).also { f -> f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } }
    private fun resim(en: Int = 512, boy: Int = 512) = app.resimler.al(dosya("r.png", manzara(en, boy)))
    private fun baskasinin() = paylasilan(dosya("baskasi.png", manzara(900, 600)))

    /** Sohbette bunlar yazıyormuş gibi. */
    private fun sohbette(vararg l: Mesaj) { ReflectionHelpers.getField<MutableStateFlow<List<Mesaj>>>(app.sohbet, "_mesajlar").value = l.toList() }
    private fun durum(d: Durum) { ReflectionHelpers.getField<MutableStateFlow<Durum>>(app.sohbet, "_durum").value = d }

    private fun ekranda(i: Intent = Intent(app, AnaEkran::class.java), f: (View) -> Unit) = ActivityScenario.launch<AnaEkran>(i).use { s ->
        bekle()
        var v: View? = null
        s.onActivity { v = it.window.decorView }
        f(v!!)
    }

    private fun sonuna(ne: String, kosul: () -> Boolean) {
        val son = System.nanoTime() + 8_000_000_000
        while (System.nanoTime() < son && !kosul()) bekle(3)
        assertTrue(ne, kosul())
    }

    private fun resimliSohbet() = sohbette(
        Mesaj(true, "Burası nasıl bir yer?", resim = resim(900, 600)), Mesaj(false, "Güneşli bir günde yemyeşil bir tepe görüyorum. Gökyüzü açık, tam piknik havası!"),
        Mesaj(true, "Uzayda bir kedi çiz"), Mesaj(false, "İşte çizdim!", resim = resim(), tarif = "a cat in space"),
    )

    @Test fun resimli_sohbet() {
        resimliSohbet()
        ekranda {
            cek(it, "11-resimli-sohbet")
            val y = yazilar(it)
            assertTrue(y, "Gösterdiğin resim" in y && "Tini'nin çizdiği resim" in y && "değişiklik" in y)
            // Üstüne konuşulunca değiştirilebileceği yazmaz.
            sohbette(*app.sohbet.mesajlar.value.toTypedArray(), Mesaj(true, "Saat kaç?"), Mesaj(false, "Saat 7.20."), Mesaj(true, "Saat kaç?"), Mesaj(false, "Saat 7.21."))
            bekle()
            assertTrue("değişiklik" !in yazilar(it))
        }
    }

    @Test fun dosyasi_olmayan_resmin_yerinde_yazi_durur() {
        sohbette(Mesaj(true, "Bu ne?", resim = "1-1.jpg"), Mesaj(false, "İşte çizdim!", resim = resim(), tarif = "a hill"))
        ekranda { v ->
            sonuna("yazı çıktı") { "Bu resmi bulamadım" in yazilar(v) }
            cek(v, "21-kayip-resim")
            assertEquals("yalnız kayıp olanda", 1, Regex("Bu resmi bulamadım").findAll(yazilar(v)).count())
        }
    }

    @Test @Config(qualifiers = "w411dp-h1200dp-night-420dpi") fun resimli_sohbet_gece() { resimliSohbet(); ekranda { cek(it, "12-resimli-gece", 1080, 3150) } }

    @Test fun cizerken_yeri_gorunur() {
        sohbette(Mesaj(true, "Uzayda bir kedi çiz"))
        durum(Durum(Hal.CIZ, "Çiziyorum…"))
        ekranda { bekle(60); cek(it, "13-cizerken"); assertTrue(yazilar(it), "Çiziyorum…" in yazilar(it) && "Sus" in yazilar(it)) }
    }

    @Test fun eklenen_resim_gozler_inince_gonderilir() = ekranda { v ->
        app.resimAl(baskasinin())
        sonuna("resim eklendi") { app.taslak.value != null }
        bekle(); cek(v, "14-goz-karti")
        assertTrue(yazilar(v), "Eklenen resim" in yazilar(v) && "gözlerimi" in yazilar(v) && "0,6 GB" in yazilar(v))
        assertTrue("göz yokken gitmez", !acikMi(v, "Gönder"))
        inmis(app.ayarlar.simdi.zihin.goz)
        app.modeller.goz.basla(); bekle(); cek(v, "15-resim-ekli")
        assertTrue(yazilar(v), "gözlerimi" !in yazilar(v) && acikMi(v, "Gönder"))
        val ad = app.taslak.value
        dokun(v, "Gönder")
        sonuna("gitti") { app.sohbet.mesajlar.value.any { it.ben } }
        assertEquals(Mesaj(true, "Bu resimde ne var?", resim = ad), app.sohbet.mesajlar.value.first())
        assertNull(app.taslak.value)
        // Vazgeçilen resim silinir, sohbetteki durur.
        app.resimAl(baskasinin()); sonuna("ikincisi") { app.taslak.value != null }
        val iki = app.taslak.value!!
        bekle(); dokun(v, "Resmi kaldır")
        sonuna("silindi") { app.resimler.yol(iki) == null }
        assertTrue(app.taslak.value == null && app.resimler.yol(ad!!) != null)
    }

    @Test fun resim_buyur_galeriye_kaydedilir_paylasilir() {
        val ad = resim()
        sohbette(Mesaj(true, "Tepe çiz"), Mesaj(false, "İşte çizdim!", resim = ad, tarif = "a hill"))
        ekranda { v ->
            dokun(v, "Tini'nin çizdiği resim")
            val b = ShadowDialog.getLatestDialog().window!!.decorView
            cek(b, "16-buyuk")
            dokun(b, "Galeriye kaydet")
            sonuna("kaydedildi") { "Galeriye kaydettim" in yazilar(b) }
            assertEquals(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, shadowOf(app.contentResolver).insertStatements.single().uri)
            dokun(b, "Paylaş")
            assertEquals(Intent.ACTION_CHOOSER, shadowOf(app).nextStartedActivity.action)
            dokun(b, "Kapat")
            assertTrue(!ShadowDialog.getLatestDialog().isShowing)
        }
    }

    @Test fun paylasilan_resim_yazi_alanina_duser() {
        fun gonder(u: Uri, bayrak: Int = 0) = Intent(app, AnaEkran::class.java).setAction(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).addFlags(bayrak)
        ekranda(gonder(baskasinin())) { v -> sonuna("eklendi") { app.taslak.value != null }; bekle(); assertTrue("Eklenen resim" in yazilar(v)) }
        app.resmiKaldir()
        // Son uygulamalardan yeniden açılınca aynı resim bir daha eklenmez.
        ekranda(gonder(baskasinin(), Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)) { assertNull(app.taslak.value) }
        // Tini'nin kendi dosyasını gösteren adres alınmaz.
        val ad = resim()
        sohbette(Mesaj(false, "İşte çizdim!", resim = ad))
        ekranda(gonder(Uri.parse("content://com.tini.ai.dosyalar/resimler/$ad"))) { v -> sonuna("söylendi") { "açamadım" in yazilar(v) }; assertNull(app.taslak.value) }
        val f = app.packageManager.queryIntentActivities(Intent(Intent.ACTION_SEND).setType("image/jpeg"), 0)
        assertEquals("paylaşma listesinde görünür", listOf(AnaEkran::class.java.name), f.map { it.activityInfo.name })
    }

    @Test fun firca_kartla_iner_beklenen_cizilir() {
        org.robolectric.shadows.ShadowStatFs.registerStats(app.getExternalFilesDir("modeller")!!.path, 10_000_000, 9_000_000, 9_000_000)
        val s = shadowOf(app.getSystemService(android.app.DownloadManager::class.java))
        ekranda { v ->
            assertTrue("Fırçayı indir (" !in yazilar(v))
            app.sohbet.yaz("Uzayda bir kedi çiz")
            sonuna("kart çıktı") { "Fırçayı indir (0,7 GB)" in yazilar(v) }
            cek(v, "17-firca-karti")
            dokun(v, "Vazgeç")
            assertTrue("Fırçayı indir (" !in yazilar(v) && app.sohbet.bekleyenCizim.value == null)
            app.sohbet.yaz("Uzayda bir kedi çiz")
            sonuna("yine çıktı") { "Fırçayı indir (0,7 GB)" in yazilar(v) }
            dokun(v, "Fırçayı indir")
            // Sınama telefonu mobil veride: paketten ne kadar gideceğini söyleyip sorar.
            val soru = ShadowDialog.getLatestDialog().window!!.decorView
            assertTrue(yazilar(soru), "0,7 GB harcar" in yazilar(soru))
            assertEquals(0, s.requestCount)
            dokun(soru, "Wi-Fi'yi bekle")
            sonuna("iniyor") { app.modeller.firca.hal.value is ModelHali.Iniyor }
            assertEquals(1, s.requestCount)
            app.modeller.firca.iptal()
            inmis(FIRCA); app.modeller.firca.basla()
            sonuna("beklemeden çizmeye geçti") { app.sohbet.bekleyenCizim.value == null }
            bekle(); assertTrue("Fırçayı indir (" !in yazilar(v))
            sonuna("bitti") { !app.sohbet.mesgul }
        }
    }

    @Test @Config(qualifiers = "w411dp-h2900dp-420dpi") fun ayarlardan_da_iner_silinir() {
        inmis(FIRCA); app.modeller.firca.basla()
        ekranda(Intent(app, AnaEkran::class.java).putExtra("nere", "ayarlar")) { v ->
            cek(v, "18-ayarlar-resimler", 1080, 7600)
            val y = yazilar(v)
            assertTrue(y, "Gözleri indir (0,6 GB)" in y && "Fırçayı indir (" !in y)
            dokun(v, "Sil: Fırçam")
            dokun(ShadowDialog.getLatestDialog().window!!.decorView, "Sil")
            assertEquals(ModelHali.Yok, app.modeller.firca.hal.value)
            assertTrue("Fırçayı indir (0,7 GB)" in yazilar(v))
        }
    }

    @Test @Config(sdk = [30, 35]) fun gezen_tini_resmi_balonda_gosterir() {
        ShadowSettings.setCanDrawOverlays(true)
        app.ayarlar.degistir { it.copy(ekranda = true) }
        val k = Robolectric.buildService(MaskotServisi::class.java, Intent(app, MaskotServisi::class.java)).create().startCommand(0, 1)
        bekle(60)
        fun <T> alan(ad: String): T = ReflectionHelpers.getField(k.get(), ad)
        val maskot: View = alan("maskot")
        durum(Durum(Hal.CIZ, "Çiziyorum…")); bekle(10)
        (maskot.layoutParams as WindowManager.LayoutParams).let { cek(maskot, "19-maskot-cizer", it.width, it.height) }
        val b: BalonGorunumu = alan("balon")
        val once = (b.layoutParams as WindowManager.LayoutParams).height
        durum(Durum(balon = "İşte çizdim!", resim = resim()))
        sonuna("balon büyüdü") { (b.layoutParams as WindowManager.LayoutParams).height > once + 300 }
        val p = b.layoutParams as WindowManager.LayoutParams
        cek(b, "20-resimli-balon", p.width, p.height)
        assertTrue("ekrandan taşmaz: ${p.x} ${p.y} ${p.width}x${p.height}", p.x >= 0 && p.y >= 0 && p.x + p.width <= 1080 && p.width in 400..860)
        b.performClick()
        assertEquals("sohbet", shadowOf(app).nextStartedActivity.getStringExtra("nere"))
        assertEquals(Durum(), app.sohbet.durum.value)
        bekle(5)
        app.sohbet.bildir("Merhaba!"); bekle(5)
        assertTrue("resim balonda kalmaz", (b.layoutParams as WindowManager.LayoutParams).height < once + 60)
        b.performClick()
        assertNull("düz balon yalnız susturur", shadowOf(app).nextStartedActivity)
        k.destroy()
    }

    @Test fun cizerken_maskot_degisir() {
        fun goruntu(h: Hal): Bitmap {
            val o = MaskotOyunu().apply { hal = h; dolas = false }
            return Bitmap.createBitmap(48 * 4, 60 * 4, Bitmap.Config.ARGB_8888).also { MaskotCizimi.al(app).ciz(Canvas(it), 4f, o) }
        }
        assertTrue(goruntu(Hal.UYAN).sameAs(goruntu(Hal.BOS)))
        assertNotEquals(true, goruntu(Hal.CIZ).sameAs(goruntu(Hal.BOS)))
    }

    @Test fun sohbette_yazan_soz_baslikta_bir_daha_durmaz() = ekranda { v ->
        app.sohbet.yaz("Uzayda bir kedi çiz")
        sonuna("cevap geldi") { !app.sohbet.mesgul && app.sohbet.mesajlar.value.size == 2 }
        bekle(3)
        val soz = app.sohbet.mesajlar.value.last().metin
        assertEquals("gezen Tini'nin balonunda durur", soz, app.sohbet.durum.value.balon)
        assertEquals(yazilar(v), 1, yazilar(v).split(soz).size - 1)
        assertTrue(yazilar(v), "Hazırım" in yazilar(v))
        // Sohbete yazılmayan haberin tek yeri başlıktır.
        durum(Durum())
        app.sohbet.bildir("Bu resmi açamadım."); bekle(3)
        assertTrue(yazilar(v), "Bu resmi açamadım." in yazilar(v) && "Hazırım" !in yazilar(v))
    }

    @Test fun uzun_sohbetten_resim_duserken_yenisi_silinmez() {
        val eski = resim()
        sohbette(Mesaj(true, "Burası neresi?", resim = eski), *Array(199) { Mesaj(it % 2 == 0, "m$it") })
        // Çizimi bitmiş ya da "Gönder"e basılmış, ama daha sohbete yazılmamış resim.
        val yeni = resim()
        app.seslen("Hatırlatayım: çayı.")
        sonuna("düşen silindi") { app.resimler.yol(eski) == null }
        bekle(3)
        assertNotNull("yenisi durur", app.resimler.yol(yeni))
        sohbette(Mesaj(false, "İşte çizdim!", resim = yeni))
        app.sohbet.yeniSohbet()
        sonuna("yeni sohbet hepsini siler") { app.resimler.yol(yeni) == null }
    }
}
