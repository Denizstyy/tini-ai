package com.tini.ai

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.provider.Settings
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.sqrt

/** Çökmeyi dosyaya yazar ki kullanıcı "Tini'yi sına" raporuyla gösterebilsin; telefondan kendiliğinden çıkmaz. */
object CokmeKaydi {
    private fun dosya(c: Context) = File(c.filesDir, "cokme.txt")

    fun kur(c: Context) {
        val eski = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { dosya(c).writeText("${LocalDateTime.now().withNano(0)} ${BuildConfig.VERSION_NAME}\n" + e.stackTraceToString().take(4_000)) } catch (x: IOException) { /* Yazılamadıysa yapacak şey yok. */ }
            eski?.uncaughtException(t, e)
        }
    }

    fun oku(c: Context): String = try { dosya(c).readText() } catch (e: IOException) { "" }

    /** Android'in bildiği son kapanışlar: bellek yetmedi, çöktü, yanıt vermedi. */
    fun kapanislar(c: Context): List<String> {
        if (Build.VERSION.SDK_INT < 30) return emptyList()
        val l = try { c.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(c.packageName, 0, 5) } catch (e: RuntimeException) { return emptyList() }
        return l.mapNotNull { x ->
            val ne = when (x.reason) {
                ApplicationExitInfo.REASON_ANR -> "yanıt vermedi"
                ApplicationExitInfo.REASON_CRASH -> "çöktü"
                ApplicationExitInfo.REASON_CRASH_NATIVE -> "yerel kodda çöktü"
                ApplicationExitInfo.REASON_LOW_MEMORY -> "bellek yetmedi"
                ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "çok kaynak kullandı"
                ApplicationExitInfo.REASON_SIGNALED -> "sistem kapattı (${x.status})"
                else -> return@mapNotNull null
            }
            LocalDateTime.ofInstant(Instant.ofEpochMilli(x.timestamp), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM HH.mm", TR)) + " " + ne
        }
    }
}

/** Tini'nin parçalarını tek tek dener ve sonucu düz yazıyla döner: sorun olunca neresinde olduğu görünsün. */
class Sinama(
    private val c: Context,
    private val zihinDosyasi: () -> File?,
    private val gozDosyasi: () -> File?,
    private val fircaDosyasi: () -> File?,
    /** Motoru bu zihinle, verildiyse bu gözle açar. */
    private val motoruAc: (zihin: File, goz: File?) -> MotorAdresi,
    private val motorBitti: () -> Unit,
    private val motoruKapat: () -> Unit,
    private val firca: Firca,
    private val ses: () -> SesTakimi,
    private val ayar: () -> Ayar,
) {
    fun calistir(yaz: (String) -> Unit) {
        val b = ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        yaz("Tini ${BuildConfig.VERSION_NAME}, ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, ${Build.SUPPORTED_ABIS.firstOrNull()}")
        yaz("Bellek ${ModelDeposu.gb(b.totalMem)}, boşta ${ModelDeposu.gb(b.availMem)}")
        val i = izinleriOku(c, 0)
        yaz("İzinler: mikrofon ${evet(i.mikrofon)}, ekranda gezme ${evet(Settings.canDrawOverlays(c))}, bildirim ${evet(i.bildirim)}, rehber ${evet(i.rehber)}")

        adim(yaz, "Zihin") {
            val d = zihinDosyasi() ?: return@adim "inmemiş"
            val bas = System.nanoTime()
            try {
                val a = motoruAc(d, null)
                val acilis = sure(bas)
                val soru = System.nanoTime()
                var ilk = 0L
                val z = Zihin({ _, _ -> a }).cevapla("", emptyList(), "Merhaba Tini, nasılsın?", null, { true }) { if (ilk == 0L) ilk = System.nanoTime() }
                "${d.name}, $acilis sn'de açıldı, ilk söz ${"%.1f".format(TR, (ilk - soru) / 1e9)} sn, cevap ${sure(soru)} sn: \"${z.take(120)}\""
            } finally {
                motorBitti()
            }
        }
        adim(yaz, "Göz") {
            val d = zihinDosyasi()
            val g = gozDosyasi()
            if (d == null || g == null) return@adim "inmemiş"
            val bas = System.nanoTime()
            try {
                val a = motoruAc(d, g)
                val acilis = sure(bas)
                val soru = System.nanoTime()
                val z = Zihin({ _, _ -> a }, resimOku = { yaziliResim() }).cevapla("", emptyList(), "Burada ne yazıyor?", null, { true }, "sinama") {}
                "$acilis sn'de açıldı, resme ${sure(soru)} sn'de baktı: \"${z.replace(Regex("\\s+"), " ").take(120)}\"" + if ("42" in z) "" else " (yazan: $YAZI)"
            } finally {
                motorBitti()
            }
        }
        adim(yaz, "Fırça") {
            val m = fircaDosyasi() ?: return@adim "inmemiş"
            motoruKapat() // İkisi birden belleğe sığmayabilir.
            val f = File(c.cacheDir, "sinama.png")
            val bas = System.nanoTime()
            val asama = ArrayList<String>()
            try {
                firca.ciz(m, "a red apple on a wooden table", f, 1, { true }) { asama += "$it ${sure(bas)}" }
                "${sure(bas)} sn'de çizdi (${asama.joinToString(", ")})"
            } finally {
                f.delete()
            }
        }
        var okunan: SesParcasi? = null
        adim(yaz, "Ses") {
            val bas = System.nanoTime()
            val t = ses()
            val yukleme = sure(bas)
            val s = System.nanoTime()
            okunan = t.agiz.seslendir(CUMLE, ayar().ses, 1f)
            "$yukleme sn'de yüklendi, ${"%.1f".format(TR, okunan.ornekler.size.toFloat() / okunan.hiz)} sn'lik cümleyi ${sure(s)} sn'de okudu"
        }
        okunan?.let { o ->
            adim(yaz, "Kulak") {
                val s = System.nanoTime()
                val d = ses().kulak.yaziyaCevir(yenidenOrnekle(o))
                "\"$d\" duydu, ${sure(s)} sn" + if (sade(d) == sade(CUMLE)) "" else " (söylenen: \"$CUMLE\")"
            }
        }
        adim(yaz, "Mikrofon") {
            ses().mikrofon().use { m ->
                val t = FloatArray(512)
                var kare = 0.0
                var n = 0
                repeat(45) { if (m.oku(t)) { for (v in t) kare += v * v; n += t.size } } // ~1,5 saniye
                val seviye = if (n == 0) 0.0 else sqrt(kare / n)
                if (n == 0) "ses gelmedi" else if (seviye == 0.0) "çalışıyor ama tamamen sessiz: başka bir uygulama kullanıyor ya da mikrofon erişimi kapalı olabilir" else "çalışıyor, seviye ${"%.4f".format(TR, seviye)}"
            }
        }
        CokmeKaydi.kapanislar(c).takeIf { it.isNotEmpty() }?.let { yaz("Son kapanışlar: " + it.joinToString("; ")) }
        CokmeKaydi.oku(c).takeIf { it.isNotEmpty() }?.let { yaz("Son çökme: " + it.lines().take(12).joinToString("\n")) }
        yaz("Bitti.")
    }

    private fun adim(yaz: (String) -> Unit, ad: String, is_: () -> String) = yaz(
        "$ad: " + try {
            is_()
        } catch (e: Exception) {
            "OLMADI. ${e.message ?: e.javaClass.simpleName}"
        } catch (e: UnsatisfiedLinkError) {
            "OLMADI. Bu telefonun işlemcisine uygun değil."
        },
    )

    /** Üstünde [YAZI] yazan küçük bir resim. */
    private fun yaziliResim(): ByteArray {
        val b = Bitmap.createBitmap(480, 240, Bitmap.Config.ARGB_8888)
        Canvas(b).apply {
            drawColor(Color.WHITE)
            drawText(YAZI, 60f, 150f, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 90f; color = Color.BLACK })
        }
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
    }

    private fun evet(v: Boolean) = if (v) "var" else "yok"
    private fun sure(bas: Long) = "%.1f".format(TR, (System.nanoTime() - bas) / 1e9)

    companion object {
        const val CUMLE = "Bugün hava çok güzel."
        private const val YAZI = "TİNİ 42"

        /** Kulak 16 bin örnekle dinler. */
        fun yenidenOrnekle(p: SesParcasi, hedef: Int = 16_000): FloatArray {
            if (p.hiz == hedef) return p.ornekler
            val oran = p.hiz.toDouble() / hedef
            return FloatArray((p.ornekler.size / oran).toInt()) { i ->
                val y = i * oran
                val k = y.toInt()
                val kalan = (y - k).toFloat()
                p.ornekler[k] * (1 - kalan) + p.ornekler.getOrElse(k + 1) { 0f } * kalan
            }
        }
    }
}
