package com.tini.ai

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Ekranda gezen Tini: diğer uygulamaların üstünde küçük bir pencere. Dokun: konuş ya da sustur.
 * Sürükle: taşı. Basılı tut: menü. Bildirimi, masaüstündeki tepsi simgesinin yerini tutar.
 */
class MaskotServisi : Service() {
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val saat = Handler(Looper.getMainLooper())
    private lateinit var pencereler: WindowManager
    private lateinit var maskot: MaskotGorunumu
    private lateinit var balon: BalonGorunumu
    private var menu: View? = null
    private val oyun = MaskotOyunu()
    private val gizli get() = tini.gizli.value
    /** Android bu çalışmada mikrofonu verdi mi. Arka planda (telefon açılınca) başladıysa vermez. */
    private var mikrofonVar = false
    private var ekranAcik = true
    private var eklendi = false
    private var balonEklendi = false
    private var piksel = 5f
    private lateinit var alan: Alan

    private val ekranDinleyici = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            ekranAcik = i.action == Intent.ACTION_SCREEN_ON
            if (!ekranAcik) menuKapat()
            dongu()
        }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        calisiyor = true
        pencereler = getSystemService(WindowManager::class.java)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(KANAL, "Ekranda gezen Tini", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
        )
        maskot = MaskotGorunumu(this, MaskotCizimi.al(this), oyun)
        balon = BalonGorunumu(this)
        alan = alanOlc()
        boyAyarla()
        oyun.x = alan.sag * .7f
        oyun.y = alan.ust.toFloat() // Yukarıdan düşerek gelir.
        dokunma()
        ekranAcik = getSystemService(PowerManager::class.java).isInteractive
        registerReceiver(ekranDinleyici, IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) })
        val app = tini
        kapsam.launch {
            var onceki = Hal.BOS
            app.sohbet.durum.collect { d ->
                oyun.hal = d.hal
                if (onceki == Hal.KONUS && d.hal != Hal.KONUS) mutluOl()
                onceki = d.hal
                balon.metin = d.balon
                yerlestir()
                bildirimYenile()
            }
        }
        kapsam.launch { app.sevinc.drop(1).collect { mutluOl(zipla = true) } }
        kapsam.launch {
            app.sohbet.durum.map { it.resim }.distinctUntilChanged().collectLatest { ad ->
                balon.resim = ad?.let { withContext(Dispatchers.IO) { app.resimler.ac(it) } }
                yerlestir()
            }
        }
        kapsam.launch {
            app.ayarlar.ayar.map { it.boy to it.dolas }.distinctUntilChanged().collect {
                boyAyarla()
                oyun.dolas = it.second
                yerlestir()
                bildirimYenile()
            }
        }
        kapsam.launch { app.onde.collect { yerlestir() } }
        kapsam.launch { app.gizli.collect { yerlestir(); bildirimYenile() } }
        kapsam.launch { app.ayarlar.ayar.map { it.ekranda }.distinctUntilChanged().collect { if (!it) stopSelf() } }
    }

    override fun onStartCommand(i: Intent?, bayrak: Int, no: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            one(false)
            tini.ayarlar.degistir { it.copy(ekranda = false) }
            stopSelf()
            return START_NOT_STICKY
        }
        // Mikrofon türü yalnızca izin varken ve uygulama öndeyken alınabilir; olmazsa Tini yine gezer.
        // Bildirim düğmeleri yeniden istemez: arka planda istemek var olan mikrofonu da kaybettirir.
        if (i?.action == null) one((i?.getBooleanExtra(ONDE, false) == true || Build.VERSION.SDK_INT < 30) && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        when (i?.action) {
            KONUS -> { tini.gizli.value = false; konus() }
            GIZLE -> { tini.gizli.value = !gizli; if (gizli) tini.sohbet.dur() }
            KAPAT -> kapat()
        }
        yerlestir()
        bildirimYenile()
        dongu()
        return START_STICKY
    }

    private fun one(mikrofon: Boolean) {
        val b = bildirim()
        mikrofonVar = mikrofon
        if (Build.VERSION.SDK_INT < 30) return startForeground(BILDIRIM, b)
        val ozel = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE
        try {
            startForeground(BILDIRIM, b, if (mikrofon) ozel or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else ozel)
        } catch (e: RuntimeException) { // SecurityException ya da ForegroundServiceStartNotAllowedException
            mikrofonVar = false
            try { startForeground(BILDIRIM, b, ozel) } catch (e2: RuntimeException) { stopSelf() }
        }
    }

    /** Dokununca: konuşur ya da susar. Mikrofonu yoksa uygulama açılır; Android onu ancak öndeyken verir. */
    private fun konus() {
        if (tini.sohbet.mesgul || mikrofonVar) tini.sohbet.konusYaDaSus() else ekranAc("konus")
    }

    override fun onDestroy() {
        calisiyor = false
        kapsam.cancel()
        saat.removeCallbacksAndMessages(null)
        unregisterReceiver(ekranDinleyici)
        menuKapat()
        if (eklendi) pencereler.removeView(maskot)
        if (balonEklendi) pencereler.removeView(balon)
        super.onDestroy()
    }

    override fun onConfigurationChanged(yeni: android.content.res.Configuration) {
        super.onConfigurationChanged(yeni)
        alan = alanOlc()
        boyAyarla()
        menuKapat()
        yerlestir()
    }

    // --- pencereler ---
    private fun boyAyarla() {
        piksel = (tini.ayarlar.simdi.boy.dp * resources.displayMetrics.density).roundToInt().coerceAtLeast(1).toFloat()
        maskot.piksel = piksel
    }

    private fun alanOlc(): Alan {
        if (Build.VERSION.SDK_INT >= 30) {
            val m = pencereler.maximumWindowMetrics
            val i = m.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            return Alan(i.left, i.top, m.bounds.width() - i.right, m.bounds.height() - i.bottom)
        }
        val d = DisplayMetrics()
        @Suppress("DEPRECATION")
        pencereler.defaultDisplay.getMetrics(d) // Gezinme çubuğu hariç alan
        @SuppressLint("DiscouragedApi", "InternalInsetResource")
        val ust = resources.getIdentifier("status_bar_height", "dimen", "android").let { if (it > 0) resources.getDimensionPixelSize(it) else 0 }
        return Alan(0, ust, d.widthPixels, d.heightPixels)
    }

    private fun duzen(en: Int, boy: Int, x: Int, y: Int, ek: Int = 0) = LayoutParams(
        en, boy, x, y, LayoutParams.TYPE_APPLICATION_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL or LayoutParams.FLAG_LAYOUT_NO_LIMITS or LayoutParams.FLAG_LAYOUT_IN_SCREEN or ek,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if (Build.VERSION.SDK_INT >= 30) fitInsetsTypes = 0
        title = "Tini"
    }

    private fun ekle(v: View, p: LayoutParams): Boolean = try {
        pencereler.addView(v, p)
        true
    } catch (e: RuntimeException) { // İzin tam bu sırada geri alınmış olabilir.
        tini.ayarlar.degistir { it.copy(ekranda = false) }
        false
    }

    /** Pencereleri oyundaki yere taşır; uygulamanın kendisi öndeyken ya da gizliyken kaldırır. */
    private fun yerlestir() {
        val gorunsun = !gizli && !tini.onde.value && Settings.canDrawOverlays(this)
        val en = (MaskotCizimi.EN * piksel).toInt()
        val boy = ((MaskotCizimi.BOY + MaskotCizimi.UST) * piksel).toInt()
        val x = oyun.x.toInt()
        val y = oyun.y.toInt()
        if (gorunsun && !eklendi) {
            eklendi = ekle(maskot, duzen(en, boy, x, y))
        } else if (!gorunsun && eklendi) {
            pencereler.removeView(maskot)
            eklendi = false
            menuKapat()
        } else if (eklendi) {
            val p = maskot.layoutParams as LayoutParams
            if (p.x != x || p.y != y || p.width != en) {
                p.x = x; p.y = y; p.width = en; p.height = boy
                pencereler.updateViewLayout(maskot, p)
            }
        }
        val balonOlsun = eklendi && balon.metin.isNotEmpty()
        if (balonOlsun) {
            val (w, h) = balon.olc(minOf(alan.sag - alan.sol, dp(320)))
            val orta = x + en / 2
            val bx = (orta - w / 2).coerceIn(alan.sol + dp(4), maxOf(alan.sol + dp(4), alan.sag - w - dp(4)))
            val ustte = y + MaskotCizimi.UST * piksel.toInt() - h
            val by = maxOf(alan.ust, ustte)
            balon.uc = (orta - bx).toFloat()
            if (!balonEklendi) {
                balonEklendi = ekle(balon, duzen(w, h, bx, by))
            } else {
                val p = balon.layoutParams as LayoutParams
                if (p.x != bx || p.y != by || p.width != w || p.height != h) {
                    p.x = bx; p.y = by; p.width = w; p.height = h
                    pencereler.updateViewLayout(balon, p)
                }
                balon.invalidate()
            }
        } else if (balonEklendi) {
            pencereler.removeView(balon)
            balonEklendi = false
        }
        dongu()
    }

    private var kacAdim = 1
    private val adim = object : Runnable {
        override fun run() {
            // Yerinde dururken ekran saniyede 25 yerine 8 kez yenilenir; oyunun saati aynı hızda işler.
            repeat(kacAdim) { oyun.adim(alan, piksel) }
            yerlestir()
            maskot.invalidate()
            dongu()
        }
    }

    /** Görünmüyorken ya da ekran kapalıyken hiç çalışmaz; pil harcamaz. */
    private fun dongu() {
        saat.removeCallbacks(adim)
        kacAdim = if (oyun.duruyor) 3 else 1
        if (eklendi && ekranAcik) saat.postDelayed(adim, 40L * kacAdim)
    }

    private fun mutluOl(zipla: Boolean = false) {
        if (zipla) oyun.zipla(piksel)
        oyun.mutlu = true
        saat.postDelayed({ oyun.mutlu = false }, 1_000)
    }

    // --- dokunma ---
    @SuppressLint("ClickableViewAccessibility")
    private fun dokunma() {
        val esik = ViewConfiguration.get(this).scaledTouchSlop
        var basX = 0f
        var basY = 0f
        var farkX = 0f
        var farkY = 0f
        var suruklendi = false
        var uzun = false
        val uzunBas = Runnable {
            uzun = true
            oyun.birak()
            maskot.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            menuAc()
        }
        maskot.setOnTouchListener { v, o ->
            when (o.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    basX = o.rawX; basY = o.rawY
                    farkX = o.rawX - oyun.x; farkY = o.rawY - oyun.y
                    suruklendi = false; uzun = false
                    oyun.tut()
                    menuKapat()
                    v.postDelayed(uzunBas, ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE -> if (!uzun) {
                    if (!suruklendi && abs(o.rawX - basX) + abs(o.rawY - basY) > esik) {
                        suruklendi = true
                        v.removeCallbacks(uzunBas)
                    }
                    if (suruklendi) {
                        oyun.x = o.rawX - farkX
                        oyun.y = o.rawY - farkY
                        yerlestir()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    v.removeCallbacks(uzunBas)
                    if (!uzun) oyun.birak()
                    if (!suruklendi && !uzun) v.performClick()
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.removeCallbacks(uzunBas)
                    oyun.birak()
                }
            }
            true
        }
        maskot.setOnClickListener { konus() }
        balon.setOnClickListener {
            val s = tini.sohbet
            // Resme ya da "fırçamı indir" sözüne dokunan sohbeti görmek ister.
            if (s.durum.value.resim != null || !s.mesgul && s.bekleyenCizim.value != null) ekranAc("sohbet")
            s.dur()
        }
    }

    // --- menü ---
    private fun menuAc() {
        menuKapat()
        val s = tini.sohbet
        val a = tini.ayarlar
        val ogeler = listOf<Pair<String, () -> Unit>>(
            (if (s.mesgul) "Sus" else "Konuş") to { konus() },
            (if (a.simdi.dolas) "Olduğun yerde dur" else "Dolaş") to { a.degistir { it.copy(dolas = !it.dolas) } },
            "Yazılı sohbeti aç" to { ekranAc("sohbet") },
            "Ses ve ayarlar" to { ekranAc("ayarlar") },
            "Gizle" to { s.dur(); tini.gizli.value = true },
            "Kapat" to { kapat() },
        )
        val kutu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply { setColor(KAGIT); setStroke(dp(3), KOYU); cornerRadius = dp(6).toFloat() }
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        for ((ad, is_) in ogeler) {
            kutu.addView(
                TextView(this).apply {
                    text = ad
                    textSize = 16f
                    setTextColor(KOYU)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER_VERTICAL
                    minHeight = dp(48)
                    setPadding(dp(18), 0, dp(24), 0)
                    background = RippleDrawable(ColorStateList.valueOf(0x336B3FA6), null as Drawable?, GradientDrawable().apply { setColor(-1) })
                    setOnClickListener { menuKapat(); is_() }
                },
            )
        }
        kutu.setOnTouchListener { _, o -> (o.actionMasked == MotionEvent.ACTION_OUTSIDE).also { if (it) menuKapat() } }
        kutu.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val w = kutu.measuredWidth
        val h = kutu.measuredHeight
        val x = (oyun.x + MaskotCizimi.EN * piksel / 2 - w / 2).toInt().coerceIn(alan.sol + dp(4), maxOf(alan.sol + dp(4), alan.sag - w - dp(4)))
        val y = (oyun.y.toInt() - h).coerceAtLeast(alan.ust)
        if (ekle(kutu, duzen(w, h, x, y, LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH))) menu = kutu
    }

    private fun menuKapat() {
        menu?.let { pencereler.removeView(it) }
        menu = null
    }

    private fun ekranAc(nere: String) = startActivity(Intent(this, AnaEkran::class.java).putExtra("nere", nere).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    private fun kapat() {
        tini.sohbet.dur()
        tini.gizli.value = false
        tini.ayarlar.degistir { it.copy(ekranda = false) }
        stopSelf()
    }

    // --- bildirim ---
    private fun bildirim(): Notification {
        fun hizmet(ne: String) = PendingIntent.getService(this, ne.hashCode(), Intent(this, MaskotServisi::class.java).setAction(ne), PendingIntent.FLAG_IMMUTABLE)
        val ac = PendingIntent.getActivity(this, 1, Intent(this, AnaEkran::class.java).putExtra("nere", "sohbet"), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val s = tini.sohbet
        fun dugme(ad: String, ne: String) = Notification.Action.Builder(null as android.graphics.drawable.Icon?, ad, hizmet(ne)).build()
        return Notification.Builder(this, KANAL)
            .setSmallIcon(R.drawable.bildirim)
            .setContentTitle(if (gizli) "Tini gizlendi" else "Tini ekranda")
            .setContentText(s.durum.value.balon.ifEmpty { "Konuşmak için Tini'ye dokun" })
            .setContentIntent(ac)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(0xFF6B3FA6.toInt())
            .addAction(dugme(if (s.mesgul) "Sus" else "Konuş", KONUS))
            .addAction(dugme(if (gizli) "Göster" else "Gizle", GIZLE))
            .addAction(dugme("Kapat", KAPAT))
            .build()
    }

    private var sonBildirim = ""

    private fun bildirimYenile() {
        // Yalnızca görünen bir şey değişince; Android sık yenilenen bildirimi kısar.
        val k = "$gizli ${tini.sohbet.mesgul} ${tini.sohbet.durum.value.balon}"
        if (k == sonBildirim) return
        sonBildirim = k
        getSystemService(NotificationManager::class.java).notify(BILDIRIM, bildirim())
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()

    companion object {
        private const val KANAL = "maskot"
        private const val BILDIRIM = 1
        private const val KONUS = "konus"
        private const val GIZLE = "gizle"
        private const val KAPAT = "kapat"
        private const val ONDE = "onde"

        /** Maskot hizmeti şu an ayakta mı. */
        @Volatile var calisiyor = false
            private set
        internal const val KOYU = 0xFF24123D.toInt()
        internal const val KAGIT = 0xFFFFF8EC.toInt()

        /** [onde]: uygulama ekranda; Android mikrofonu ancak o zaman verir. */
        fun basla(c: Context, onde: Boolean = true) {
            try {
                c.startForegroundService(Intent(c, MaskotServisi::class.java).putExtra(ONDE, onde))
            } catch (e: IllegalStateException) {
                android.util.Log.w("Tini", "Maskot başlatılamadı", e)
            }
        }
    }
}

@SuppressLint("ViewConstructor")
class MaskotGorunumu(c: Context, private val cizim: MaskotCizimi, private val oyun: MaskotOyunu) : View(c) {
    var piksel = 4f

    init {
        contentDescription = "Tini. Konuşmak için dokun, menü için basılı tut."
    }

    override fun onDraw(tuval: Canvas) = cizim.ciz(tuval, piksel, oyun)
}

/** Basamaklı köşeli konuşma balonu: maskotla aynı piksel dili. */
class BalonGorunumu(c: Context) : View(c) {
    private val d = c.resources.displayMetrics.density
    private val boya = Paint().apply { isAntiAlias = false }
    private val yazi = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MaskotServisi.KOYU
        textSize = 15 * c.resources.displayMetrics.scaledDensityUygun
        typeface = Typeface.DEFAULT_BOLD
    }
    private var duzen: StaticLayout? = null
    private var olculen = ""
    private var olculenEn = 0
    var uc = 0f
    var metin = ""
        set(v) {
            field = v
            contentDescription = v
        }
    /** Yazının altında durur. */
    var resim: Bitmap? = null
        set(v) {
            field = v
            invalidate()
        }
    private val resimBoyasi = Paint(Paint.FILTER_BITMAP_FLAG)

    /** Resmin balondaki yeri: en çok 176 dp'lik kareye sığar. */
    private fun resimYeri(r: Bitmap, sol: Float, ust: Float): RectF {
        val o = 176 * d / maxOf(r.width, r.height)
        return RectF(sol, ust, sol + r.width * o, ust + r.height * o)
    }

    /** Balonun boyu (en, boy). */
    fun olc(enCok: Int): Pair<Int, Int> {
        if (duzen == null || olculen != metin || olculenEn != enCok) {
            val ic = (enCok - 40 * d).toInt().coerceAtLeast(1)
            val gerek = metin.lines().maxOf { ceil(yazi.measureText(it)).toInt() }.coerceIn(1, ic)
            duzen = StaticLayout.Builder.obtain(metin, 0, metin.length, yazi, gerek).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(8)
                .setEllipsize(android.text.TextUtils.TruncateAt.END).build()
            olculen = metin
            olculenEn = enCok
        }
        val y = duzen!!
        val r = resim?.let { resimYeri(it, 0f, 8 * d) }
        return (maxOf(y.width.toFloat(), r?.width() ?: 0f) + 32 * d).toInt() to (y.height + (r?.bottom ?: 0f) + 34 * d).toInt()
    }

    override fun onDraw(t: Canvas) {
        val y = duzen ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        val u = 3 * d
        val m = uc.coerceIn(6 * u, maxOf(6 * u, w - 6 * u))
        fun govde(k: Float) {
            t.drawRect(2 * u + k, k, w - 2 * u - k, h - 4 * u - k, boya)
            t.drawRect(u + k, u + k, w - u - k, h - 5 * u - k, boya)
            t.drawRect(k, 2 * u + k, w - k, h - 6 * u - k, boya)
            for (i in 0..2) {
                val g = (3 - i) * u
                t.drawRect(m - g + k, h - 5 * u + i * u, m + g - k, h - 3 * u + i * u - k, boya)
            }
        }
        boya.color = MaskotServisi.KOYU
        govde(0f)
        boya.color = MaskotServisi.KAGIT
        govde(u)
        t.save()
        t.translate(16 * d, 11 * d)
        y.draw(t)
        resim?.let { t.drawBitmap(it, null, resimYeri(it, 0f, y.height + 8 * d), resimBoyasi) }
        t.restore()
    }

    private val DisplayMetrics.scaledDensityUygun: Float get() = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, 1f, this)
}
