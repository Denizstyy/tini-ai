package com.tini.ai

import android.app.NotificationManager
import android.content.Intent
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

    /** Ayarlar'daki "Tini'yi sına"; ses modelleri telefona kopyalandıysa onları da dener. */
    @Test fun sinama_raporu() {
        kabuk("pm grant com.tini.ai android.permission.RECORD_AUDIO")
        val l = ArrayList<String>()
        app.sinama().calistir { android.util.Log.i("TiniTest", it); l += it }
        assertEquals("Bitti.", l.last())
        if (SesDosyalari.HEPSI.all { app.modeller.yol(it).length() == it.boy }) assertTrue("$l", l.none { it.startsWith("Ses: OLMADI") || it.startsWith("Kulak: OLMADI") })
    }
}
