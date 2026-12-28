package com.tini.ai

import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers
import java.io.File

/** Resimlerin alınması, saklanması ve verilmesi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 35])
class ResimTest {
    private val app get() = ApplicationProvider.getApplicationContext<TiniApp>()
    private val resimler get() = app.resimler

    /** Her denemede klasörler yenidir, FileProvider ise öncekini hatırlar. */
    @Before fun saglayiciyiUnuttur() = ReflectionHelpers.getStaticField<MutableMap<*, *>>(FileProvider::class.java, "sCache").clear()

    /** Açılıştaki temizlik denemenin eklediği resmi silmesin. */
    @Before fun temizligiBekle() { app.temizlik?.let { t -> kotlinx.coroutines.runBlocking { t.join() } } }

    /** Sol yarısı kırmızı, sağ yarısı mavi. */
    private fun ikiRenk(en: Int, boy: Int) = Bitmap.createBitmap(en, boy, Bitmap.Config.ARGB_8888).also {
        val c = Canvas(it)
        c.drawColor(Color.BLUE)
        c.clipRect(0, 0, en / 2, boy)
        c.drawColor(Color.RED)
    }

    private fun dosya(ad: String, b: Bitmap, bicim: Bitmap.CompressFormat) = File(app.cacheDir, ad).also { f -> f.outputStream().use { b.compress(bicim, 90, it) } }
    private fun kirmizi(renk: Int) = Color.red(renk) > 200 && Color.blue(renk) < 60
    private fun mavi(renk: Int) = Color.blue(renk) > 200 && Color.red(renk) < 60

    @Test fun yan_cekilen_foto_dik_durur_kuculur_konumu_silinir() {
        val f = dosya("foto.jpg", ikiRenk(3000, 2000), Bitmap.CompressFormat.JPEG)
        ExifInterface(f.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, "6") // Telefon dik tutuldu: gösterirken saat yönünde çevrilir.
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "40/1,21/1,0/1"); setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            saveAttributes()
        }
        assertTrue(String(f.readBytes(), Charsets.ISO_8859_1).contains("Exif"))
        val y = resimler.yol(resimler.ekle(paylasilan(f)))!!
        val b = BitmapFactory.decodeFile(y.path)
        assertEquals("683x1024", "${b.width}x${b.height}")
        assertTrue("üst kırmızı, alt mavi", kirmizi(b.getPixel(340, 100)) && mavi(b.getPixel(340, 900)))
        assertTrue(!String(y.readBytes(), Charsets.ISO_8859_1).contains("Exif"))
    }

    @Test fun kucuk_ve_saydam_resim_buyutulmez_beyaz_zemine_oturur() {
        val s = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        Canvas(s).apply { clipRect(0, 0, 100, 100); drawColor(Color.RED) }
        val b = BitmapFactory.decodeFile(resimler.yol(resimler.ekle(paylasilan(dosya("saydam.png", s, Bitmap.CompressFormat.PNG))))!!.path)
        assertEquals("200x100", "${b.width}x${b.height}")
        assertTrue(kirmizi(b.getPixel(40, 50)))
        val k = b.getPixel(160, 50)
        assertTrue("saydam yer beyaz: ${Integer.toHexString(k)}", Color.red(k) > 245 && Color.green(k) > 245 && Color.blue(k) > 245)
    }

    @Test fun zihne_giden_kucuk_resim_hep_ayni_baytlardir() {
        val ad = resimler.ekle(paylasilan(dosya("buyuk.png", ikiRenk(1500, 1000), Bitmap.CompressFormat.PNG)))
        val k = resimler.kucukOku(ad)!!
        val b = BitmapFactory.decodeByteArray(k, 0, k.size)
        assertEquals("672x448", "${b.width}x${b.height}")
        assertTrue(k.contentEquals(resimler.kucukOku(ad)!!))
        val az = resimler.ekle(paylasilan(dosya("az.png", ikiRenk(300, 200), Bitmap.CompressFormat.PNG)))
        assertTrue("küçük olana dokunulmaz", resimler.oku(az)!!.contentEquals(resimler.kucukOku(az)!!))
        assertEquals(null, resimler.kucukOku("yok.jpg"))
    }

    private fun olmaz(uri: Uri) {
        val once = File(app.filesDir, "resimler").list().orEmpty().toList()
        try {
            resimler.ekle(uri)
            throw AssertionError("alınmamalıydı: $uri")
        } catch (e: ResimHatasi) {
            assertTrue(e.message!!.isNotBlank())
        }
        assertEquals("yarım dosya kalmaz", once, File(app.filesDir, "resimler").list().orEmpty().toList())
    }

    @Test fun resim_olmayan_ve_kendi_dosyamizi_gosteren_adres_alinmaz() {
        olmaz(paylasilan(File(app.cacheDir, "sayfa.jpg").apply { writeText("<html>resim değil</html>") }))
        olmaz(paylasilan(File(app.cacheDir, "bos.png").apply { writeText("") }))
        olmaz(paylasilan(File(app.cacheDir, "yok.png")))
        val bizim = dosya("bizim.png", ikiRenk(10, 10), Bitmap.CompressFormat.PNG)
        olmaz(Uri.fromFile(bizim))
        File(app.filesDir, "resimler").mkdirs()
        bizim.copyTo(File(app.filesDir, "resimler/1-a.png"))
        olmaz(Uri.parse("content://com.tini.ai.dosyalar/resimler/1-a.png"))
    }

    @Test fun kamera_resmi_alinir_ham_hali_silinir() {
        val u = resimler.kameraYeri()
        app.contentResolver.openOutputStream(u)!!.use { ikiRenk(400, 300).compress(Bitmap.CompressFormat.JPEG, 90, it) }
        val b = BitmapFactory.decodeFile(resimler.yol(resimler.ekle(u))!!.path)
        assertEquals("400x300", "${b.width}x${b.height}")
        assertTrue(File(app.cacheDir, "kamera").listFiles().orEmpty().isEmpty())
    }

    @Test fun yalniz_sohbette_kalanlar_durur() {
        val f = paylasilan(dosya("a.png", ikiRenk(10, 10), Bitmap.CompressFormat.PNG))
        val a = resimler.ekle(f); val b = resimler.ekle(f)
        assertNotEquals(a, b)
        resimler.temizle(setOf(a))
        assertTrue(resimler.yol(a) != null && resimler.yol(b) == null)
        File(app.filesDir, "sohbet.json").writeText("[]")
        assertNull("yalnız kendi klasörü", resimler.yol("../sohbet.json"))
        resimler.temizle(emptySet())
        assertNull(resimler.yol(a))
        assertTrue(File(app.filesDir, "sohbet.json").isFile)
    }

    @Test fun galeriye_kaydedilir_ve_paylasilir() {
        val ad = resimler.ekle(paylasilan(dosya("a.png", ikiRenk(10, 10), Bitmap.CompressFormat.PNG)))
        val y = resimler.yol(ad)!!
        assertTrue(resimler.galeriyeKaydet(ad))
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            val k = shadowOf(app.contentResolver).insertStatements.single().contentValues
            assertEquals("Pictures/Tini", k.getAsString(MediaStore.MediaColumns.RELATIVE_PATH))
            assertEquals("image/jpeg", k.getAsString(MediaStore.MediaColumns.MIME_TYPE))
        } else {
            @Suppress("DEPRECATION")
            val g = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES), "Tini").listFiles()!!.single()
            assertTrue(g.readBytes().contentEquals(y.readBytes()))
        }
        assertTrue(!resimler.galeriyeKaydet("yok.png"))
        val pencere = resimler.paylas(ad)!!
        // Tini kendi resmini almaz: seçilse hiçbir şey olmazdı.
        assertEquals("Tini listede çıkmaz", listOf(ComponentName(app, AnaEkran::class.java)), pencere.getParcelableArrayExtra(Intent.EXTRA_EXCLUDE_COMPONENTS)?.toList())
        val i = pencere.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        val u = i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
        assertEquals("com.tini.ai.dosyalar", u.authority)
        assertTrue(i.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertTrue(app.contentResolver.openInputStream(u)!!.use { it.readBytes() }.contentEquals(y.readBytes()))
    }

    @Test fun bozuk_sohbet_dosyasi_silinmez_ayrilir() {
        val f = File(app.cacheDir, "bozuk.json").apply { writeText("[{\"ben\":true,") }
        val d = SohbetDosyasi(f)
        assertEquals(emptyList<Mesaj>(), d.oku())
        d.yaz(listOf(Mesaj(true, "Merhaba")))
        assertEquals("Merhaba", d.oku().single().metin)
        assertEquals("[{\"ben\":true,", File(f.path + ".bozuk").readText())
        assertEquals(emptyList<Mesaj>(), SohbetDosyasi(File(app.cacheDir, "yok.json")).oku())
        f.writeText("""[{"ben":true,"metin":"Selam"},{"ben":true},"x",{"ben":false,"metin":"Merhaba"}]""")
        assertEquals("bozuk mesaj ötekileri götürmez", listOf(Mesaj(true, "Selam"), Mesaj(false, "Merhaba")), d.oku())
    }

    @Test fun sohbet_dosyasi_resmi_ve_tarifi_saklar() {
        val f = File(app.cacheDir, "sohbet-deneme.json")
        f.writeText("""[{"ben":true,"metin":"Selam"}]""") // 1.1'in yazdığı
        assertEquals(listOf(Mesaj(true, "Selam")), SohbetDosyasi(f).oku())
        val l = listOf(Mesaj(true, "Bu ne?", resim = "1-a.jpg"), Mesaj(false, "Bir kedi."), Mesaj(false, "Çizdim.", resim = "2-b.png", tarif = "(cat:1.3), a cat"))
        SohbetDosyasi(f).yaz(l + Mesaj(false, "Olmadı", hata = true))
        assertEquals(l, SohbetDosyasi(f).oku())
    }
}
