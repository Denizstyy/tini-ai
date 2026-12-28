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
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.Settings
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.view.KeyEvent
import java.time.DayOfWeek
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

    override fun alarmKur(saat: Int, dakika: Int, gunler: List<DayOfWeek>): Boolean = baslat(
        Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR, saat).putExtra(AlarmClock.EXTRA_MINUTES, dakika)
            .putExtra(AlarmClock.EXTRA_MESSAGE, "Tini").putExtra(AlarmClock.EXTRA_SKIP_UI, true).apply {
                // Android haftayı pazardan (1) sayar.
                if (gunler.isNotEmpty()) putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, ArrayList(gunler.map { it.value % 7 + 1 }))
            },
    )

    override fun siradakiAlarm(): java.time.LocalDateTime? = c.getSystemService(android.app.AlarmManager::class.java)?.nextAlarmClock?.triggerTime
        ?.let { java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(it), java.time.ZoneId.systemDefault()) }

    override fun alarmlar(): Boolean = baslat(Intent(AlarmClock.ACTION_SHOW_ALARMS))

    override fun mesajYaz(numara: String, metin: String, whatsapp: Boolean): Boolean {
        if (!whatsapp) return baslat(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", numara, null)).putExtra("sms_body", metin))
        val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${uluslararasi(numara)}?text=${Uri.encode(metin)}"))
        return baslat(Intent(i).setPackage("com.whatsapp")) || baslat(Intent(i).setPackage("com.whatsapp.w4b")) || baslat(i)
    }

    override fun ayarSayfasi(sayfa: AyarSayfasi): Boolean {
        val panel = Build.VERSION.SDK_INT >= 29
        return baslat(
            Intent(
                when (sayfa) {
                    AyarSayfasi.WIFI -> if (panel) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS
                    AyarSayfasi.BLUETOOTH -> Settings.ACTION_BLUETOOTH_SETTINGS
                    AyarSayfasi.MOBIL_VERI -> if (panel) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_DATA_ROAMING_SETTINGS
                    AyarSayfasi.UCAK -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
                    AyarSayfasi.KONUM -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
                    AyarSayfasi.EKRAN -> Settings.ACTION_DISPLAY_SETTINGS
                    AyarSayfasi.SES -> Settings.ACTION_SOUND_SETTINGS
                },
            ),
        )
    }

    override fun sevin(): Boolean {
        if (!c.tini.onde.value && !MaskotServisi.calisiyor) return false
        c.tini.sevinc.value++
        return true
    }

    override fun anaEkran(): Boolean = baslat(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))

    override fun maskot(gez: Boolean): Boolean {
        if (!gez) {
            c.tini.gizli.value = true
            return true
        }
        if (!Settings.canDrawOverlays(c)) return false
        c.tini.gizli.value = false
        c.tini.ayarlar.degistir { it.copy(ekranda = true) }
        if (!MaskotServisi.calisiyor) MaskotServisi.basla(c, onde = c.tini.onde.value)
        return true
    }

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

    override fun paylas(metin: String): Boolean = baslat(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, metin), null))

    override fun kimlik(): String = "Telefonun ${Build.MANUFACTURER.replaceFirstChar { it.titlecase(Locale.ROOT) }} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}. İçindeki Tini ${BuildConfig.VERSION_NAME}."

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

    companion object {
        /** WhatsApp ülke koduyla ister: "0532 123 45 67" -> "905321234567". */
        fun uluslararasi(numara: String): String {
            val n = numara.filter { it.isDigit() }
            return when {
                numara.trim().startsWith("+") -> n
                n.startsWith("00") -> n.drop(2)
                n.length == 11 && n.startsWith("0") -> "9$n"
                n.length == 10 && n.startsWith("5") -> "90$n"
                else -> n
            }
        }
    }
}
