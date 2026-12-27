package com.tini.ai

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import kotlin.random.Random

/** Tini'nin çizimi: masaüstüyle aynı maskot.svg, katman katman piksel kutuları. */
class MaskotCizimi(svg: InputStream) {
    private class Kutu(val x: Int, val y: Int, val en: Int, val renk: Int)
    private class Katman(val ad: String, val kutular: ArrayList<Kutu> = ArrayList())

    private val katmanlar = ArrayList<Katman>()
    private val boya = Paint().apply { isAntiAlias = false; style = Paint.Style.FILL }

    init {
        val p = XmlPullParserFactory.newInstance().newPullParser()
        svg.use {
            p.setInput(it, "UTF-8")
            val gruplar = ArrayDeque<String>()
            while (true) {
                when (p.next()) {
                    XmlPullParser.END_DOCUMENT -> break
                    XmlPullParser.START_TAG -> when (p.name) {
                        "g" -> gruplar.addLast(p.getAttributeValue(null, "id").orEmpty())
                        "path" -> {
                            val ad = gruplar.lastOrNull().orEmpty()
                            if (katmanlar.lastOrNull()?.ad != ad) katmanlar += Katman(ad)
                            val renk = Color.parseColor(p.getAttributeValue(null, "fill"))
                            for (m in YOL.findAll(p.getAttributeValue(null, "d"))) {
                                val (x, y, w) = m.destructured
                                katmanlar.last().kutular += Kutu(x.toInt(), y.toInt(), w.toInt(), renk)
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> if (p.name == "g") gruplar.removeLast()
                }
            }
        }
    }

    /** [b]: bir maskot pikselinin ekrandaki boyu. Tuvalin sol üst köşesine, [UST] zıplama payıyla çizer. */
    fun ciz(tuval: Canvas, b: Float, o: MaskotOyunu) {
        tuval.save()
        if (o.yon > 0) {
            tuval.translate(EN * b, 0f)
            tuval.scale(-1f, 1f)
        }
        tuval.scale(b, b)
        tuval.translate(0f, UST.toFloat())
        val k = o.kare
        val yuru = o.yuruyor
        val faz = k / 5 % 4
        val kafa = if (yuru) faz % 2 else k / 22 % 2
        val mutlu = o.mutlu || o.tutuluyor
        val kirp = k % 110 < 4
        val agiz = o.hal == Hal.KONUS && k / 4 % 2 == 1
        for (kat in katmanlar) {
            var dx = 0
            var dy = 0
            when (kat.ad) {
                "mutlu-gozler" -> if (!mutlu) continue
                "gozler" -> if (mutlu || kirp) continue
                "agiz-acik" -> if (!(agiz || mutlu)) continue
                "agiz-kapali" -> if (agiz || mutlu) continue
            }
            when (kat.ad) {
                "sol-ayak" -> if (yuru && faz == 0) dy = -2
                "sag-ayak" -> if (yuru && faz == 2) dy = -2
                "kuyruk" -> dy = k / 12 % 2
                "beden" -> Unit
                else -> {
                    dy = kafa
                    if (o.hal == Hal.DUSUN) dx = -1
                    if ((kat.ad == "sol-kulak" || kat.ad == "sag-kulak") && o.hal == Hal.DINLE) dy -= 1 + k / 8 % 2 // Dinlerken kulaklarını diker.
                    if (kat.ad == "diyapazon" && o.hal == Hal.KONUS) dx = k / 2 % 2
                }
            }
            for (q in kat.kutular) {
                boya.color = q.renk
                tuval.drawRect((q.x + dx).toFloat(), (q.y + dy).toFloat(), (q.x + dx + q.en).toFloat(), (q.y + dy + 1).toFloat(), boya)
            }
        }
        if (o.hal == Hal.CIZ) firca(tuval, k)
        tuval.restore()
    }

    /** Çizerken boştaki elinde bir fırça olur; ucu renkten renge geçer, boyası havada kalır. */
    private fun firca(t: Canvas, k: Int) {
        fun kutu(x: Int, y: Int, en: Int, boy: Int, renk: Int) {
            boya.color = renk
            t.drawRect(x.toFloat(), y.toFloat(), (x + en).toFloat(), (y + boy).toFloat(), boya)
        }
        val renk = k / 24
        val y = 35 + intArrayOf(0, 1, 2, 1)[k / 4 % 4]
        kutu(5, y + 1, 5, 6, KOYU); kutu(6, y, 3, 14, KOYU)
        kutu(6, y + 2, 3, 3, BOYA[renk % BOYA.size]); kutu(7, y + 1, 1, 1, BOYA[renk % BOYA.size])
        kutu(6, y + 5, 3, 1, 0xFFFFE7A3.toInt())
        kutu(7, y + 6, 1, 7, 0xFFC87A24.toInt())
        for ((i, yer) in listOf(2 to 36, 1 to 41, 2 to 46).withIndex()) if (k / 8 % 4 > i) kutu(yer.first, yer.second, 2, 2, BOYA[(renk + i + 1) % BOYA.size])
    }

    companion object {
        const val EN = 48
        const val BOY = 56
        const val UST = 4
        private const val KOYU = 0xFF24123D.toInt()
        private val BOYA = intArrayOf(0xFFE8673A.toInt(), 0xFFF5B342.toInt(), 0xFFE8766D.toInt(), 0xFFB58AE8.toInt())
        private val YOL = Regex("M(\\d+) (\\d+)h(\\d+)")

        @Volatile private var tek: MaskotCizimi? = null
        fun al(c: Context): MaskotCizimi = tek ?: MaskotCizimi(c.assets.open("maskot.svg")).also { tek = it }
    }
}

/** Tini'nin gezdiği alan, piksel. */
data class Alan(val sol: Int, val ust: Int, val sag: Int, val alt: Int)

/** Tini'nin hareketi: saniyede 25 adım. Çizim ve pencereden bağımsızdır. */
class MaskotOyunu(private val zar: Random = Random.Default) {
    private enum class Is { DUR, YURU, ZIPLA }

    var x = 0f
    var y = 0f
    var yon = -1
        private set
    var kare = 0
        private set
    var hal = Hal.BOS
    var mutlu = false
    var dolas = true
    var tutuluyor = false
        private set
    private var hizY = 0f
    private var is_ = Is.DUR
    private var isSonu = 0

    val yuruyor: Boolean get() = is_ == Is.YURU && !tutuluyor && hizY == 0f
    /** Yerinde duruyorsa ekran daha seyrek yenilenir. */
    val duruyor: Boolean get() = is_ == Is.DUR && hizY == 0f && !tutuluyor && hal == Hal.BOS

    /** Bir adım. [b]: maskot pikselinin boyu; hızlar onunla ölçeklenir. */
    fun adim(a: Alan, b: Float) {
        kare++
        val en = MaskotCizimi.EN * b
        val zemin = a.alt - (MaskotCizimi.BOY + MaskotCizimi.UST) * b + b
        if (tutuluyor) return
        if (y < zemin) {
            hizY += .55f * b
            y = minOf(zemin, y + hizY)
            if (y >= zemin) hizY = 0f
        } else {
            y = zemin
            hizY = 0f
            if (hal != Hal.BOS || !dolas) {
                is_ = Is.DUR
                isSonu = kare
            } else if (kare > isSonu) {
                is_ = when (zar.nextInt(11)) { in 0..5 -> Is.YURU; in 6..9 -> Is.DUR; else -> Is.ZIPLA }
                isSonu = kare + zar.nextInt(75, 225)
                yon = if (zar.nextBoolean()) 1 else -1
                if (is_ == Is.ZIPLA) {
                    hizY = -4.4f * b
                    y -= 1
                    isSonu = kare + 38
                }
            }
            if (is_ == Is.YURU) x += yon * .55f * b
        }
        val sag = maxOf(a.sol.toFloat(), a.sag - en)
        if (x <= a.sol || x >= sag) {
            yon = if (x <= a.sol) 1 else -1
            x = x.coerceIn(a.sol.toFloat(), sag)
        }
    }

    /** Olduğu yerde sevinçle zıplar. */
    fun zipla(b: Float) {
        if (tutuluyor || hizY != 0f) return
        hizY = -4.4f * b
        y -= 1
        is_ = Is.DUR
        isSonu = kare + 38
    }

    fun tut() {
        tutuluyor = true
        hizY = 0f
    }

    fun birak() {
        tutuluyor = false
        hizY = 0f
        is_ = Is.DUR
        isSonu = kare + 25
    }
}
