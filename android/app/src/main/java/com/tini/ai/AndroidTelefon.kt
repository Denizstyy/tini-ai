package com.tini.ai

import android.Manifest
import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.view.KeyEvent
import java.util.Locale
import kotlin.math.roundToInt

class AndroidTelefon(private val c: Context) : Telefon {
    private val sesci = c.getSystemService(AudioManager::class.java)

    override fun uygulamalar(): List<Uygulama> {
        val pm = c.packageManager
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(i, 0).filter { it.activityInfo.packageName != c.packageName }
            .map { Uygulama(ComponentName(it.activityInfo.packageName, it.activityInfo.name).flattenToString(), it.loadLabel(pm).toString()) }
    }

    override fun ac(uygulama: Uygulama): Boolean = baslat(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(ComponentName.unflattenFromString(uygulama.no))
            .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
    )

    override fun adresAc(adres: String): Boolean = baslat(Intent(Intent.ACTION_VIEW, Uri.parse(adres)))

    override fun alarmKur(saat: Int, dakika: Int): Boolean = baslat(
        Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, saat).putExtra(AlarmClock.EXTRA_MINUTES, dakika)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "Tini").putExtra(AlarmClock.EXTRA_SKIP_UI, true),
    )

    override fun sayacKur(saniye: Int, not: String): Boolean = baslat(
        Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, saniye).putExtra(AlarmClock.EXTRA_MESSAGE, not).putExtra(AlarmClock.EXTRA_SKIP_UI, true),
    )

    override fun numaraCevir(numara: String): Boolean = baslat(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", numara, null)))

    private fun baslat(i: Intent): Boolean = try {
        c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    override fun fener(acik: Boolean): Boolean {
        val k = c.getSystemService(CameraManager::class.java) ?: return false
        return try {
            val no = k.cameraIdList.firstOrNull { k.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return false
            k.setTorchMode(no, acik)
            true
        } catch (e: CameraAccessException) {
            false
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    override var ses: Int
        get() = (100f * sesci.getStreamVolume(AudioManager.STREAM_MUSIC) / sesci.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).roundToInt()
        set(v) {
            try {
                sesci.setStreamVolume(AudioManager.STREAM_MUSIC, (v / 100f * sesci.getStreamMaxVolume(AudioManager.STREAM_MUSIC)).roundToInt(), AudioManager.FLAG_SHOW_UI)
            } catch (e: SecurityException) {
                // Rahatsız Etme açıkken bazı telefonlar izin vermez.
            }
        }

    override fun medya(tus: Tus) {
        val k = when (tus) {
            Tus.OYNAT -> KeyEvent.KEYCODE_MEDIA_PLAY
            Tus.DURAKLAT -> KeyEvent.KEYCODE_MEDIA_PAUSE
            Tus.SONRAKI -> KeyEvent.KEYCODE_MEDIA_NEXT
            Tus.ONCEKI -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }
        sesci.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, k))
        sesci.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, k))
    }

    override fun durum(): String {
        val pil = c.getSystemService(BatteryManager::class.java)
        val yuzde = pil.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val disk = StatFs(Environment.getDataDirectory().path)
        val b = ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        fun gb(v: Long) = String.format(Locale.forLanguageTag("tr"), "%.0f", v / 1e9)
        return "Pil yüzde $yuzde${if (pil.isCharging) ", şarj oluyor" else ""}. Depolamada ${gb(disk.availableBytes)} GB boş yer var. Belleğin ${gb(b.totalMem)} GB, ${gb(b.availMem)} GB'ı boşta."
    }

    override fun rehber(ad: String): List<Kisi>? {
        if (c.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
        val aranan = sade(ad)
        if (aranan.isEmpty()) return emptyList()
        val cikan = ArrayList<Kisi>()
        c.contentResolver.query(Phone.CONTENT_URI, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, "${Phone.IS_SUPER_PRIMARY} DESC")?.use { s ->
            while (s.moveToNext()) {
                val isim = s.getString(0) ?: continue
                val no = s.getString(1) ?: continue
                val k = sade(isim)
                if (k == aranan || " $k ".contains(" $aranan ")) cikan += Kisi(isim, no)
            }
        }
        return cikan
    }
}
