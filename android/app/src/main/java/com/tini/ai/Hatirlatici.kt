package com.tini.ai

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Tini'nin hatırlatıcıları. Dosyada durur, zamanlamayı Android'in alarm hizmeti yapar: uygulama kapalıyken de,
 * telefon uykudayken de çalar. Telefon yeniden başlayınca [HatirlaticiAlici] hepsini yeniden kurar.
 */
class HatirlaticiDeposu(private val c: Context, private val f: File = File(c.filesDir, "hatirlaticilar.json")) : Hatirlaticilar {
    private val alarm = c.getSystemService(AlarmManager::class.java)
    private val kayit = c.getSharedPreferences("hatirlatici", Context.MODE_PRIVATE)
    private val _liste = MutableStateFlow(oku())
    val liste: StateFlow<List<Hatirlatma>> = _liste

    /** Bozuk bir kayıt ötekileri götürmez. */
    private fun oku(): List<Hatirlatma> = okuDosya(f) { Json.parseToJsonElement(it).jsonArray }.orEmpty().mapNotNull {
        try {
            val o = it.jsonObject
            Hatirlatma(o["no"]!!.jsonPrimitive.int, LocalDateTime.parse(o["zaman"]!!.jsonPrimitive.content), o["metin"]!!.jsonPrimitive.content, gunler(o["gunler"]?.jsonPrimitive?.contentOrNull), o["her"]?.jsonPrimitive?.contentOrNull.orEmpty())
        } catch (e: Exception) {
            null
        }
    }

    private fun yaz(l: List<Hatirlatma>) {
        _liste.value = l.sortedBy { it.zaman }
        yazDosya(f, JsonArray(l.map { h -> buildJsonObject { put("no", h.no); put("zaman", h.zaman.toString()); put("metin", h.metin); if (h.tekrar.isNotEmpty()) put("gunler", gunYazisi(h.tekrar)); if (h.her.isNotEmpty()) put("her", h.her) } }).toString())
    }

    override fun hepsi(): List<Hatirlatma> = _liste.value

    @Synchronized
    override fun ekle(zaman: LocalDateTime, metin: String, tekrar: List<DayOfWeek>, her: String): Boolean {
        // Numara yeniden kullanılmaz: ekranda duran eski bildirimin yerine yenisi geçmesin, "ertele"si yenisini ertelemesin.
        val no = maxOf(kayit.getInt("no", 0), hepsi().maxOfOrNull { it.no } ?: 0) + 1
        kayit.edit().putInt("no", no).apply()
        val h = Hatirlatma(no, zaman.withNano(0), metin.take(200), tekrar, her)
        yaz(hepsi() + h)
        kur(h)
        return Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    @Synchronized
    override fun sil(no: Int) {
        alarm.cancel(niyet(no))
        yaz(hepsi().filter { it.no != no })
    }

    /** Zamanı gelmiş olanları döner. Bir kerelikler listeden çıkar, tekrar edenler sıradaki gününe kurulur. */
    @Synchronized
    fun gelenler(simdi: LocalDateTime = LocalDateTime.now()): List<Hatirlatma> {
        val (gelen, kalan) = hepsi().partition { it.zaman <= simdi.plusSeconds(5) }
        if (gelen.isEmpty()) return gelen
        gelen.lastOrNull { it.metin != Okul.OZET && it.metin != Okul.HEDEF }?.let { son = it }
        val siradaki = gelen.mapNotNull { it.sonraki(simdi) }
        yaz(kalan + siradaki)
        siradaki.forEach(::kur)
        return gelen
    }

    @Volatile private var son: Hatirlatma? = null
    override fun sonCalan(): Hatirlatma? = son

    fun hepsiniKur() = hepsi().forEach(::kur)

    private fun niyet(no: Int) = PendingIntent.getBroadcast(
        c, no, Intent(c, HatirlaticiAlici::class.java).setAction(HatirlaticiAlici.CAL), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun kur(h: Hatirlatma) {
        val an = h.zaman.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()) {
                val goster = PendingIntent.getActivity(c, 0, Intent(c, AnaEkran::class.java).putExtra("nere", "sohbet"), PendingIntent.FLAG_IMMUTABLE)
                alarm.setAlarmClock(AlarmManager.AlarmClockInfo(an, goster), niyet(h.no))
            } else {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, an, niyet(h.no)) // Birkaç dakika gecikebilir.
            }
        } catch (e: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, an, niyet(h.no))
        }
    }
}

/** Tekrar günleri dosyada "135" gibi durur: pazartesi, çarşamba, cuma. */
internal fun gunYazisi(g: List<DayOfWeek>) = g.joinToString("") { "${it.value}" }
internal fun gunler(s: String?): List<DayOfWeek> = s.orEmpty().mapNotNull { x -> DayOfWeek.entries.find { "${it.value}" == "$x" } }.distinct()

/** Hatırlatıcının zamanı geldi, telefon açıldı, saat değişti ya da Tini güncellendi. */
class HatirlaticiAlici : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val app = c.tini
        val depo = app.hatirlaticilar
        when (i.action) {
            ERTELE -> {
                c.getSystemService(NotificationManager::class.java).cancel(BILDIRIM + i.getIntExtra("no", 0))
                depo.ekle(LocalDateTime.now().plusMinutes(10), i.getStringExtra("metin").orEmpty().ifEmpty { "Hatırlatma" })
                return
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                // Mikrofonsuz başlar; dokununca uygulama açılır ve mikrofon geri gelir.
                if (app.ayarlar.simdi.ekranda && Settings.canDrawOverlays(c)) MaskotServisi.basla(c, onde = false)
            }
        }
        // Günün özeti ve hedeften kalan çalarken hazırlanır; boş günde bildirim gelmez.
        val gelen = depo.gelenler().mapNotNull { h ->
            when (h.metin) { Okul.OZET -> app.okul.ozetYaz()?.let { h.copy(metin = it) }; Okul.HEDEF -> app.gunluk.kalanHedef()?.let { h.copy(metin = it) }; else -> h }
        }
        for (h in gelen) bildir(c, h)
        if (gelen.isNotEmpty()) app.seslen(gelen.joinToString(". ") { if (it.metin == "Alarm") "Alarm zamanı" else if (ozetMi(it)) it.metin.trimEnd('.') else "Hatırlatayım: ${it.metin}" } + ".")
        if (i.action != CAL) depo.hepsiniKur()
    }

    private fun ozetMi(h: Hatirlatma) = h.metin.startsWith("Bugün: ") || h.metin.startsWith("Yarın: ") || h.metin.startsWith(Takip.HEDEF_KALAN)

    private fun bildir(c: Context, h: Hatirlatma) {
        val y = c.getSystemService(NotificationManager::class.java)
        y.createNotificationChannel(NotificationChannel(KANAL, "Hatırlatıcılar", NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) })
        val ac = PendingIntent.getActivity(c, 2, Intent(c, AnaEkran::class.java).putExtra("nere", "sohbet"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val ertele = PendingIntent.getBroadcast(
            c, h.no, Intent(c, HatirlaticiAlici::class.java).setAction(ERTELE).putExtra("no", h.no).putExtra("metin", h.metin), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        y.notify(
            BILDIRIM + h.no,
            Notification.Builder(c, KANAL).setSmallIcon(R.drawable.bildirim).setColor(0xFF6B3FA6.toInt()).setContentTitle(if (ozetMi(h)) h.metin.substringBefore(':') else h.metin.replaceFirstChar { it.titlecase(TR) })
                .setContentText(if (ozetMi(h)) h.metin.substringAfter(": ") else "Tini hatırlatıyor").apply { if (ozetMi(h)) style = Notification.BigTextStyle().bigText(h.metin.substringAfter(": ").replace("; ", "\n")) }.setCategory(Notification.CATEGORY_REMINDER).setContentIntent(ac).setAutoCancel(true)
                .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, "10 dakika ertele", ertele).build()).build(),
        )
    }

    companion object {
        const val CAL = "com.tini.ai.HATIRLAT"
        const val ERTELE = "com.tini.ai.ERTELE"
        private const val KANAL = "hatirlatma"
        private const val BILDIRIM = 1000
    }
}
