package com.tini.ai

import android.app.NotificationManager
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDateTime

/** Gerçek Android'de (telefon ya da öykünücü) uçtan uca: ./gradlew connectedDebugAndroidTest */
class TelefonTest {
    private val arac = InstrumentationRegistry.getInstrumentation()
    private val app = arac.targetContext.tini

    private fun kabuk(komut: String): String =
        android.os.ParcelFileDescriptor.AutoCloseInputStream(arac.uiAutomation.executeShellCommand(komut)).bufferedReader().readText()

    private fun bekle(ne: String, sn: Int = 60, kosul: () -> Boolean) {
        val son = System.nanoTime() + sn * 1_000_000_000L
        while (!kosul()) {
            assertTrue("$ne: $sn saniyede olmadı", System.nanoTime() < son)
            Thread.sleep(200)
        }
    }

    @Test fun yazinca_cevap_verir() {
        arac.runOnMainSync { app.sohbet.yaz("12 kere 12 kaç eder?") }
        bekle("cevap") { app.sohbet.mesajlar.value.lastOrNull()?.metin == "Sonuç 144." }
    }

    @Test fun hatirlatici_gercekten_calar() {
        kabuk("pm grant com.tini.ai android.permission.POST_NOTIFICATIONS")
        val y = app.getSystemService(NotificationManager::class.java)
        y.cancelAll()
        assertTrue(app.hatirlaticilar.ekle(LocalDateTime.now().plusSeconds(6), "deneme"))
        bekle("bildirim", 90) { y.activeNotifications.any { it.notification.extras.getString("android.title") == "Deneme" } }
        assertTrue(app.hatirlaticilar.hepsi().none { it.metin == "deneme" })
    }

    @Test fun maskot_ekranda_gezer() {
        kabuk("appops set com.tini.ai SYSTEM_ALERT_WINDOW allow")
        kabuk("pm grant com.tini.ai android.permission.RECORD_AUDIO")
        app.ayarlar.degistir { it.copy(ekranda = true, kurulduMu = true) }
        app.startActivity(Intent(app, AnaEkran::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        bekle("uygulama açılsın") { app.onde.value }
        bekle("hizmet başlasın") { MaskotServisi.calisiyor }
        kabuk("input keyevent KEYCODE_HOME")
        bekle("uygulama kapansın") { !app.onde.value }
        fun pencere() = kabuk("dumpsys window windows").lines().any { it.contains("Window #") && it.trim().endsWith(" Tini}:") }
        bekle("maskot penceresi", 90, ::pencere)
        val tur = kabuk("dumpsys activity services com.tini.ai").lines().first { "isForeground=true" in it }
        android.util.Log.i("TiniTest", tur)
        app.gizli.value = true
        bekle("gizlensin", 90) { !pencere() }
        app.gizli.value = false
        app.ayarlar.degistir { it.copy(ekranda = false) }
        bekle("kapansın") { !MaskotServisi.calisiyor }
    }

    /** Küçücük bir modelle: motor telefonda program olarak başlıyor, soruya cevap akıyor. Model önceden files/deneme.gguf'a konur. */
    @Test fun motor_calisir() {
        val m = File(app.filesDir, "deneme.gguf")
        assumeTrue(m.isFile)
        val motor = Motor(app)
        try {
            val parcalar = ArrayList<String>()
            Zihin({ _, _ -> motor.ensureRunning(m) }) { motor.done() }.cevapla("", emptyList(), "Hello", null, { parcalar.size < 5 }) { parcalar += it }
            assertTrue("$parcalar", parcalar.size >= 5)
        } finally {
            motor.stop()
        }
    }

    /** Gözler ve fırça telefonda program olarak açılır, "dur" deyince ölür. Modeller önceden telefona konur. */
    @Test fun goz_ve_firca_acilir() {
        val zihin = app.modeller.zihinYolu()
        val goz = app.modeller.gozYolu()
        val firca = app.modeller.fircaYolu()
        assumeTrue(zihin != null && goz != null && firca != null)
        fun acik(ad: String) = kabuk("ps -A -o NAME").lines().any { ad in it }
        val motor = Motor(app)
        try { assertTrue(motor.ensureRunning(zihin!!, goz).goz && acik("llama-server")) } finally { motor.stop() }
        bekle("motor kapansın") { !acik("llama-server") }
        val cikis = File(app.cacheDir, "deneme.png")
        val asama = java.util.Collections.synchronizedList(ArrayList<String>())
        val bitti = Firca(File(app.applicationInfo.nativeLibraryDir)).ciz(firca!!, "a red apple", cikis, 1, { "Çiziyorum…" !in asama }) { asama += it }
        assertTrue(!bitti && !cikis.exists())
        assertEquals(listOf("Fırçamı hazırlıyorum…", "Çiziyorum…"), asama)
        bekle("fırça kapansın") { !acik("tini-ciz") }
    }

    /** Başka uygulamadan paylaşılan resim yazı alanına düşer, "Kaydet" onu galerideki Tini albümüne koyar. */
    @Test fun resim_paylasilir_ve_galeriye_kaydedilir() {
        val c = app.contentResolver
        val yer = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val gelen = c.insert(yer, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, "deneme.png"); put(MediaStore.MediaColumns.MIME_TYPE, "image/png") })!!
        try {
            c.openOutputStream(gelen)!!.use { Bitmap.createBitmap(1600, 800, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }.compress(Bitmap.CompressFormat.PNG, 100, it) }
            app.startActivity(
                Intent(app, AnaEkran::class.java).setAction(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, gelen).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            bekle("resim yazı alanına düşsün", 120) { app.taslak.value != null }
            val ad = app.taslak.value!!
            val r = app.resimler.ac(ad)!!
            assertEquals(listOf(1024, 512), listOf(r.width, r.height))
            assertTrue(Color.red(r.getPixel(500, 250)) > 240 && Color.blue(r.getPixel(500, 250)) < 20)
            assertTrue(app.resimler.galeriyeKaydet(ad))
            val nerede = c.query(yer, arrayOf(MediaStore.MediaColumns.RELATIVE_PATH), "${MediaStore.MediaColumns.DISPLAY_NAME} = ?", arrayOf("Tini-$ad"), null)!!.use { if (it.moveToFirst()) it.getString(0) else null }
            assertEquals("Pictures/Tini/", nerede)
            c.delete(yer, "${MediaStore.MediaColumns.DISPLAY_NAME} = ?", arrayOf("Tini-$ad"))
            app.resmiKaldir()
            bekle("vazgeçilen resim silinsin") { app.resimler.yol(ad) == null }
        } finally {
            c.delete(gelen, null, null)
        }
    }

    /** Fotoğraf uygulamasının yazdığı yer: yan çekilmiş fotoğraf dik gelir, geçici dosya kalmaz. */
    @Test fun cekilen_fotograf_dik_gelir() {
        val u = app.resimler.kameraYeri()
        val f = File(app.cacheDir, "yan.jpg")
        f.outputStream().use { Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        ExifInterface(f.path).apply { setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString()); saveAttributes() }
        app.contentResolver.openOutputStream(u)!!.use { c -> f.inputStream().use { it.copyTo(c) } }
        f.delete()
        val ad = app.resimler.ekle(u)
        val r = app.resimler.ac(ad)!!
        assertEquals(listOf(200, 400), listOf(r.width, r.height))
        assertTrue(File(app.cacheDir, "kamera").list().isNullOrEmpty())
        app.taslak.value = ad
        app.resmiKaldir()
        bekle("resim silinsin") { app.resimler.yol(ad) == null }
    }

    /** Ayarlar'daki "Tini'yi sına"; modeller telefona kopyalandıysa onları da dener. */
    @Test fun sinama_raporu() {
        kabuk("pm grant com.tini.ai android.permission.RECORD_AUDIO")
        val l = ArrayList<String>()
        app.sinama().calistir { android.util.Log.i("TiniTest", it); l += it }
        assertEquals("Bitti.", l.last())
        if (SesDosyalari.HEPSI.all { app.modeller.yol(it).length() == it.boy }) assertTrue("$l", l.none { it.startsWith("Ses: OLMADI") || it.startsWith("Kulak: OLMADI") })
        if (app.modeller.gozYolu() != null) assertTrue("$l", l.any { it.startsWith("Göz: ") && "42" in it && "(yazan:" !in it })
        if (app.modeller.fircaYolu() != null) assertTrue("$l", l.any { it.startsWith("Fırça: ") && "çizdi" in it })
    }
}
