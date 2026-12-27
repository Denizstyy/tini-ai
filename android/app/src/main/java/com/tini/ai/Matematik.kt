package com.tini.ai

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

/** Derste sık sorulan hesaplar: denklem, EBOB, EKOK, bölenler, alan ve çevre. Küçük zihin bunlarda yanılır; kod yanılmaz. */
internal object Matematik {
    private val SAYI = Regex("\\d+(?:[.,]\\d+)?")
    private const val SORU = "(?: (?:kac|kactir|nedir|ne|neler|nelerdir|bul|hesapla|soyle|kac eder))*"

    /** [t] sadeleşmiş söz, [soz] kendisi: sadeleşirken "=" kaybolur. */
    fun coz(soz: String, t: String): String? = denklem(soz) ?: sayilar(t) ?: sekil(t)

    fun yaz(d: Double): String = BigDecimal(d).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')

    /** "3x + 5 = 20", "x² - 5x + 6 = 0": birinci ve ikinci derece. */
    private fun denklem(soz: String): String? {
        if ('=' !in soz || soz.length > 80) return null
        val s = soz.lowercase(TR).replace(Regex("(?<!\\p{L})x\\s+(?:kaç|kac|nedir|ne)\\p{L}*|(?<!\\p{L})(?:ise|denklem\\p{L}*|çöz\\p{L}*|coz\\p{L}*|misin|bul|tini)(?!\\p{L})|[?!:]"), " ")
            .replace("²", "^2").replace('−', '-').replace('×', '*').replace('·', '*').replace('÷', '/').replace(',', '.').replace(Regex("\\s+"), "").trimEnd('.')
        if (!Regex("[\\dx+\\-*/().^]+=[\\dx+\\-*/().^]+").matches(s) || 'x' !in s) return null
        val acik = s.replace("x^2", "(x*x)").replace(Regex("(?<=[\\d)x])(?=[x(])|(?<=\\))(?=\\d)"), "*")
        if ('^' in acik) return null
        val (sol, sag) = acik.split('=')
        // Değeri dört noktada bilinen denklemin derecesi ve katsayıları da bilinir.
        val f = try {
            DoubleArray(4) { x -> Hesap(sol.replace("x", "($x)").replace("(+", "(")).coz() - Hesap(sag.replace("x", "($x)")).coz() }
        } catch (e: IllegalArgumentException) {
            return null
        }
        if (f.any { !it.isFinite() }) return null
        val a = (f[2] - 2 * f[1] + f[0]) / 2
        val b = f[1] - f[0] - a
        val c = f[0]
        if (abs(9 * a + 3 * b + c - f[3]) > 1e-6) return null
        if (abs(a) < 1e-9) {
            if (abs(b) < 1e-9) return if (abs(c) < 1e-9) "Bu eşitlik her x için doğru." else "Bu denklemin çözümü yok."
            return "x = ${yaz(0.0 - c / b)}."
        }
        val d = b * b - 4 * a * c
        if (d < -1e-9) return "Bu denklemin gerçek kökü yok: diskriminant ${yaz(d)}."
        val k = sqrt(maxOf(d, 0.0))
        val kokler = listOf((-b - k) / (2 * a), (-b + k) / (2 * a)).sorted().map(::yaz).map { if (it == "-0") "0" else it }.distinct()
        return if (kokler.size == 1) "x = ${kokler[0]}, iki kök de aynı." else "x = ${kokler[0]} ya da x = ${kokler[1]}."
    }

    private tailrec fun obeb(a: Long, b: Long): Long = if (b == 0L) a else obeb(b, a % b)

    private fun carpanlar(n: Long): List<Long> {
        val l = ArrayList<Long>()
        var k = n
        var p = 2L
        while (p * p <= k) if (k % p == 0L) { l += p; k /= p } else p++
        if (k > 1) l += k
        return l
    }

    private fun sayilar(t: String): String? {
        val n = SAYI.findAll(t).map { it.value }.toList()
        if (n.isEmpty()) return null
        val tam = n.map { it.toLongOrNull()?.takeIf { x -> x in 1..1_000_000_000L } }
        val soz = SAYI.replace(t, " ").trim().replace(Regex("\\s+"), " ")
        val ek = "(?:(?:in|un|nin|nun|ile|ve|sayisinin|sayisi|sayilarinin) )*"
        if (tam.all { it != null }) {
            val x = tam.filterNotNull()
            if (x.size in 2..6 && Regex("$ek(?:ebob\\w*|obeb\\w*|en buyuk ortak bolen\\w*)$SORU").matches(soz)) return "EBOB'u ${x.reduce(::obeb)}."
            if (x.size in 2..6 && Regex("$ek(?:ekok\\w*|okek\\w*|en kucuk ortak kat\\w*)$SORU").matches(soz)) {
                val k = x.fold(1L) { a, b -> if (a > 1_000_000_000_000L / b) return null else a / obeb(a, b) * b }
                return "EKOK'u $k."
            }
            if (x.size == 1) {
                val s = x[0]
                if (Regex("${ek}asal(?: (?:mi|midir|sayi mi|sayi midir|bir sayi mi))").matches(soz)) {
                    val c = carpanlar(s)
                    return if (c.size == 1) "Evet, $s asal." else if (s == 1L) "Hayır, 1 asal sayılmaz." else "Hayır, $s asal değil: ${c[0]} ile bölünür."
                }
                if (s > 1 && Regex("${ek}asal carpan\\w*(?: ayir\\w*)?$SORU").matches(soz)) return "$s = ${carpanlar(s).joinToString(" x ")}."
                if (s <= 100_000 && Regex("$ek(?:tam |pozitif )*(?:bolen\\w*|carpanlari)$SORU").matches(soz)) return (1..s).filter { s % it == 0L }.let { l -> if (l.size > 40) null else "$s sayısının ${l.size} böleni var: ${l.joinToString()}." }
                if (s <= 20 && Regex("${ek}faktoriyel\\w*$SORU").matches(soz)) return "$s faktöriyel ${(1..s).fold(1L, Long::times)}."
            }
        }
        // "Yüzde 20'si 50 olan sayı".
        if (n.size == 2 && Regex("yuzde (?:si|i|u) olan sayi$SORU").matches(soz.replace(Regex("\\s+"), " "))) {
            val (o, a) = n.map { it.replace(',', '.').toDouble() }
            if (o > 0) return "O sayı ${yaz(a * 100 / o)}."
        }
        // "20, 80'in yüzde kaçı", "80 lira 100 lira üzerinden yüzde kaç".
        if (n.size == 2) {
            val (a, b) = n.map { it.replace(',', '.').toDouble() }
            val ne = "(?: ?(?:lira|tl|puan|soru\\w*|dogru|in|un|nin|nun|da|de|uzerinden))*"
            if (b > 0 && Regex("$ne yuzde kac(?:i|idir|tir|ini?|a denk gelir| eder| yapar)?").matches(" $soz".replace(Regex("\\s+"), " "))) return "Yüzde ${yaz(a / b * 100)}."
        }
        return null
    }

    private val SEKIL_SOZU = ("bir bu yaricapi yaricap yaricapli capi cap capli olan daire dairenin daire cember cemberin kare karenin kup kupun dikdortgen dikdortgenin ucgen ucgenin dik kenari kenar kenarli kenarlari kenarlar uzunlugu uzunluklari " +
        "taban tabani yukseklik yuksekligi yuksekligi hipotenus hipotenusu alani alan alanini cevresi cevre cevresini hacmi hacim hacmini kac kactir nedir ne bul hesapla ve ile cm santim santimetre m metre cikar eder kisa uzun kenarinin " +
        "kure kurenin silindir silindirin eni boyu en boy dikdortgenler prizmasinin prizmasi prizma genisligi derinligi").split(' ').toSet()

    /** Yalnız ölçüleri söylenmiş tek şekil; içinde başka söz geçen problemi zihne bırakır. */
    private fun sekil(t: String): String? {
        val n = SAYI.findAll(t).map { it.value.replace(',', '.').toDouble() }.toList()
        val sozler = SAYI.replace(t, " ").split(' ').filter { it.isNotEmpty() }
        if (n.isEmpty() || !sozler.all { it in SEKIL_SOZU }) return null
        fun var_(bas: String) = sozler.any { it.startsWith(bas) }
        val birim = if (sozler.any { it == "cm" || it.startsWith("santim") }) "santimetre" else if (sozler.any { it == "m" || it == "metre" }) "metre" else ""
        fun uzunluk(d: Double) = "${yaz(d)}${if (birim.isEmpty()) "" else " $birim"}"
        fun alan(d: Double) = "Alanı ${yaz(d)}${if (birim.isEmpty()) "" else " ${birim}kare"}."
        fun cevre(d: Double) = "Çevresi ${uzunluk(d)}."
        fun hacim(d: Double) = "Hacmi ${yaz(d)}${if (birim.isEmpty()) "" else " ${birim}küp"}."
        val alan = sozler.any { it.startsWith("alan") }
        val cevre = var_("cevre")
        val hacim = var_("hac")
        if (listOf(alan, cevre, hacim, var_("hipotenus")).count { it } != 1) return null
        val r = if (var_("yaricap")) n[0] else if (var_("cap")) n[0] / 2 else null
        return when {
            var_("hipotenus") -> if (n.size == 2) "Hipotenüs ${uzunluk(sqrt(n[0] * n[0] + n[1] * n[1]))}." else null
            r != null && var_("silindir") && hacim && n.size == 2 -> hacim(PI * r * r * n[1])
            r != null && n.size == 1 && var_("kure") -> if (hacim) hacim(4.0 / 3 * PI * r * r * r) else if (alan) alan(4 * PI * r * r) else null
            r != null && n.size == 1 && (var_("daire") || var_("cember")) -> if (alan) alan(PI * r * r) + " Pi 3 alınırsa ${yaz(3 * r * r)}." else if (cevre) cevre(2 * PI * r) + " Pi 3 alınırsa ${yaz(6 * r)}." else null
            var_("kare") && n.size == 1 -> if (alan) alan(n[0] * n[0]) else if (cevre) cevre(4 * n[0]) else null
            var_("kup") && n.size == 1 -> if (hacim) hacim(n[0] * n[0] * n[0]) else if (alan) alan(6 * n[0] * n[0]) else null
            var_("prizma") && hacim && n.size == 3 -> hacim(n[0] * n[1] * n[2])
            var_("dikdortgen") && !var_("prizma") && n.size == 2 -> if (alan) alan(n[0] * n[1]) else if (cevre) cevre(2 * (n[0] + n[1])) else null
            var_("ucgen") && alan && n.size == 2 && (var_("taban") || "dik" in sozler) -> alan(n[0] * n[1] / 2)
            var_("ucgen") && cevre && n.size == 3 -> if (n.sorted().let { it[0] + it[1] <= it[2] }) "Kenarları böyle olan bir üçgen olmaz." else cevre(n.sum())
            else -> null
        }
    }
}
