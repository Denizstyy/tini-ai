package com.tini.ai

import com.tini.ai.Matematik.yaz
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/** Lise derslerindeki formüllü sorular: mol, kuvvet, türev, eşitsizlik, iki bilinmeyenli denklem... Anlaşılmayan soru modele kalır. */
internal object DersHesap {
    fun bil(soz: String, t: String): String? {
        if (t.length > 130) return null
        val r = Sayilar.rakamla(t)
        return isaretli(soz) ?: islem(soz) ?: esitsizlik(soz) ?: ikiBilinmeyen(soz) ?: noktalar(soz, t) ?: turev(soz) ?: kimya(soz, r) ?: veri(r) ?: gunluk(soz, r) ?: dizi(r) ?: siralama(r) ?: fizik(r)
    }

    private fun d(s: String) = s.replace(',', '.').toDouble()

    private const val SON = "(?: (?:kac|kactir|nedir|ne|bul|hesapla|kac eder|ne kadar|ne kadardir|kactir bul))?"

    private val SORU = kotlin.text.Regex("\\s*(?:kaçtır|kaç eder|kaç|eder|nedir|sonucu|hesapla|çöz(?:er misin)?|çözümü|=|\\?)+\\s*$")

    private fun yalin(soz: String): String = binlik(soz).lowercase(TR).trim().trimEnd('.', '?', ' ').replace(SORU, "").replace('−', '-').replace('–', '-').replace('×', '*').replace('·', '*').replace('÷', '/')

    private val AYLAR = listOf("ocak", "şubat", "mart", "nisan", "mayıs", "haziran", "temmuz", "ağustos", "eylül", "ekim", "kasım", "aralık")
    private val DEGER = "(-?\\d{1,9}(?:[.,]\\d{1,4})?)"

    /** "2+2=5", "200 - %25", "5!", "14.30 - 15.45 arası kaç dakika", "05.06.2027 hangi gün": işareti silinince anlamı değişen sözler. */
    private fun isaretli(soz: String): String? {
        if (soz.length > 70 || soz.none { it.isDigit() }) return null
        val s = binlik(soz).lowercase(TR).trim().trimEnd('?', ' ').replace('−', '-').replace('–', '-')
        fun k(x: String) = kotlin.text.Regex(x).matchEntire(s)
        k("([\\d.,+\\-*/x×÷() ]+)=\\s*$DEGER(?:\\s*(?:mi|mı|mu|mü|doğru mu|eder mi))?")?.let { m ->
            val sol = m.groupValues[1].replace(',', '.').replace(kotlin.text.Regex("(?<=[\\d)])\\s*[x×]\\s*(?=[\\d(])"), "*").replace('÷', '/')
            if ('x' in sol || !kotlin.text.Regex("\\d[ )]*[-+*/]").containsMatchIn(sol)) return null
            val x = try { Hesap(sol).coz() } catch (e: IllegalArgumentException) { return null }
            return if (!x.isFinite()) "Sıfıra bölünmez ki." else if (abs(x - d(m.groupValues[2])) < 1e-6) "Evet, doğru." else "Hayır, sonucu ${ondalik(x)}."
        }
        (k("$DEGER\\s*([-+])\\s*(?:%\\s*|yüzde\\s+)$DEGER(?:\\s*(?:kaç|kaç eder|eder|=))*") ?: k("$DEGER\\s*([-+])\\s*$DEGER\\s*%(?:\\s*(?:kaç|kaç eder|eder|=))*"))?.let { m ->
            val (a, i, y) = m.destructured
            return "Sonuç ${ondalik(d(a) * (1 + (if (i == "-") -1 else 1) * d(y) / 100))}. ${ondalik(d(a))} sayısının yüzde ${ondalik(d(y))} kadarı ${ondalik(d(a) * d(y) / 100)}."
        }
        k("(\\d{1,2})\\s?!(?:\\s*(?:kaç|kaç eder|eder|nedir|=))*")?.let { m -> return "${m.groupValues[1]} faktöriyel ${fakt(m.groupValues[1].toInt())}." }
        k("(?:saat )?(\\d{1,2})[.:](\\d{2})\\s*(?:-|ile|ve|['’]?(?:den|dan|ten|tan))\\s*(\\d{1,2})[.:](\\d{2})(?:['’]?\\s?(?:e|a|ye|ya))?\\s*(?:arası|arasında|arasındaki süre|kadar)?\\s*(?:kaç (dakika|saat)|ne kadar(?: süre)?)(?: (?:var|eder|sürer|geçer))?")?.let { m ->
            val (a, b, c, e) = m.groupValues.subList(1, 5).map(String::toInt)
            if (a > 23 || c > 23 || b > 59 || e > 59) return null
            val dk = ((c * 60 + e) - (a * 60 + b)).mod(1440)
            return if (dk < 60) "$dk dakika." else "${dk / 60} saat${if (dk % 60 > 0) " ${dk % 60} dakika" else ""}, yani $dk dakika."
        }
        k("(\\d{1,2})[./](\\d{1,2})[./](\\d{4})\\s*(?:tarihi )?(?:hangi gün|günlerden ne|haftanın hangi günü|ne günü)(?:ydü|ydi|dü)?(?: .{0,12})?")?.let { m ->
            val (g, a, y) = m.groupValues.drop(1).map(String::toInt)
            val gun = try { java.time.LocalDate.of(y, a, g) } catch (e: java.time.DateTimeException) { return "Böyle bir tarih yok." }
            return gun.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE.", TR))
        }
        val ay = "ocak|ocağ|şubat|mart|nisan|mayıs|haziran|temmuz|ağustos|eylül|ekim|kasım|aralık|aralığ"
        k("(\\d{1,2}) ($ay)\\p{L}{0,4}(?: (\\d{4}))?['’]?\\p{L}{0,3} (?:ile |ve |- )?(\\d{1,2}) ($ay)\\p{L}{0,4}(?: (\\d{4}))?['’]?\\p{L}{0,3} (?:arası|arasında|arasındaki|kadar|arasi)?\\s*(?:kaç (?:gün|hafta)|ne kadar)(?: (?:var|eder|sürer|fark var))?")?.let { m ->
            val (g1, a1, y1, g2, a2, y2) = m.destructured
            fun ayNo(x: String) = AYLAR.indexOfFirst { it.startsWith(x.dropLast(1)) } + 1
            val yil = java.time.LocalDate.now().year
            return try {
                val ilk = java.time.LocalDate.of((y1.ifEmpty { y2 }).ifEmpty { "$yil" }.toInt(), ayNo(a1), g1.toInt())
                val son = java.time.LocalDate.of((y2.ifEmpty { y1 }).ifEmpty { "$yil" }.toInt(), ayNo(a2), g2.toInt()).let { if (it < ilk && y2.isEmpty()) it.plusYears(1) else it }
                val gun = abs(java.time.temporal.ChronoUnit.DAYS.between(ilk, son))
                "$gun gün var" + if (gun >= 14) ": ${gun / 7} hafta${if (gun % 7 > 0) " ${gun % 7} gün" else ""}." else "."
            } catch (e: java.time.DateTimeException) { "Böyle bir tarih yok." }
        }
        k("(?:saat )?(\\d{1,2})[.:](\\d{2})\\s*['’]?(?:den|dan|ten|tan)? (?:(\\d{1,2}) saat ?)?(?:(\\d{1,3}) (?:dakika|dk) ?)?(sonra|önce)(?:si|sı)? (?:saat )?kaç(?: (?:olur|eder|oluyor))?")?.let { m ->
            val (a, b, st, dk, yon) = m.destructured
            if (a.toInt() > 23 || b.toInt() > 59 || st.isEmpty() && dk.isEmpty()) return null
            val top = (a.toInt() * 60 + b.toInt() + (if (yon == "önce") -1 else 1) * (st.ifEmpty { "0" }.toInt() * 60 + dk.ifEmpty { "0" }.toInt())).mod(1440)
            return "Saat %d.%02d.".format(top / 60, top % 60)
        }
        k("(\\d{1,5}) düzine(?: \\p{L}+)?(?: (?:kaç|kaç tane|kaç eder|eder|kaç adet|ne kadar))*")?.let { return "${it.groupValues[1].toLong() * 12} tane; bir düzine 12'dir." }
        return null
    }

    /** Üs, kök ve parantezli işlem: "5² + 3", "(3+5)x2-4", "√144", "2^5". */
    private fun islem(soz: String): String? {
        if (soz.length > 80 || soz.none { it in "²³√^(" }) return null
        var s = yalin(soz).replace(',', '.').replace(kotlin.text.Regex("(?<=[\\d)²³])\\s*x\\s*(?=[\\d(√])"), "*").replace(" ", "")
        if (!kotlin.text.Regex("[\\d.+\\-*/()²³√^]+").matches(s) || !kotlin.text.Regex("[²³√^]|\\d[)]*[-+*/(]").containsMatchIn(s)) return null
        s = s.replace("²", "^2").replace("³", "^3")
        return try {
            var tur = 0
            // En içteki üs ve kök önce sayıya çevrilir; geriye Hesap'ın bildiği dört işlem kalır.
            while ('^' in s || '√' in s) {
                if (tur++ > 12) return null
                val kok = kotlin.text.Regex("√(?:(\\d+(?:\\.\\d+)?)(?!\\^)|\\(([^()√^]+)\\))").find(s)
                val us = kotlin.text.Regex("(?:(\\d+(?:\\.\\d+)?)|\\(([^()√^]+)\\))\\^(?:(\\d{1,3})|\\((-?\\d{1,3})\\))").find(s)
                val (yer, deger) = if (kok != null) {
                    val ic = Hesap(kok.groupValues[1] + kok.groupValues[2]).coz()
                    if (ic < 0) return "Negatif sayının karekökü gerçek sayı değil."
                    kok.range to sqrt(ic)
                } else {
                    us ?: return null
                    us.range to Hesap(us.groupValues[1] + us.groupValues[2]).coz().pow((us.groupValues[3] + us.groupValues[4]).toInt())
                }
                if (!deger.isFinite() || abs(deger) > 1e15) return null
                val yazi = java.math.BigDecimal(deger).setScale(10, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                s = s.replaceRange(yer, if (yazi.startsWith("-")) "($yazi)" else yazi)
            }
            val sonuc = Hesap(s.replace(kotlin.text.Regex("(?<=[\\d)])(?=\\()|(?<=\\))(?=\\d)"), "*")).coz()
            if (!sonuc.isFinite()) "Sıfıra bölünmez ki." else if (abs(sonuc) > 1e15) null else "Sonuç ${ondalik(sonuc)}."
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    private fun ondalik(x: Double) = java.math.BigDecimal(x).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')

    private fun cebir(soz: String): String = yalin(soz).replace("eşittir", "=")
        .replace(kotlin.text.Regex("(?<!\\p{L})artı(?!\\p{L})"), "+").replace(kotlin.text.Regex("(?<!\\p{L})eksi(?!\\p{L})"), "-")

    /** "3x > 12", "5 - 2x ≤ 9", "3/4 > 2/3 mü". */
    private fun esitsizlik(soz: String): String? {
        if (soz.length > 60 || soz.none { it in "<>≤≥" }) return null
        val s = cebir(soz).replace(kotlin.text.Regex("\\s(?:mı|mi|mu|mü|doğru mu)$"), "").replace(',', '.').replace("≤", "<=").replace("≥", ">=").replace(" ", "")
        val m = kotlin.text.Regex("([\\dx+\\-*/().]+)(<=|>=|<|>)([\\dx+\\-*/().]+)").matchEntire(s) ?: return null
        val (sol, isaret, sag) = m.destructured
        fun deger(ifade: String, x: Int) = Hesap(ifade.replace(kotlin.text.Regex("(?<=[\\d)x])(?=[x(])|(?<=[)x])(?=\\d)"), "*").replace("x", "($x)")).coz()
        val f = try { DoubleArray(3) { deger(sol, it) - deger(sag, it) } } catch (e: IllegalArgumentException) { return null }
        if (f.any { !it.isFinite() }) return null
        val a = f[1] - f[0]
        if (abs(f[2] - f[1] - a) > 1e-6) return null
        fun tutar(fark: Double) = when (isaret) { "<" -> fark < -1e-9; ">" -> fark > 1e-9; "<=" -> fark <= 1e-9; else -> fark >= -1e-9 }
        if (abs(a) < 1e-9) return if ('x' in s) (if (tutar(f[0])) "Bu eşitsizlik her x için doğru." else "Bu eşitsizliğin çözümü yok.") else if (tutar(f[0])) "Evet, doğru." else "Hayır, yanlış."
        val yon = if (a > 0) isaret else mapOf("<" to ">", ">" to "<", "<=" to ">=", ">=" to "<=").getValue(isaret)
        val cevap = "x ${yon.replace("<=", "≤").replace(">=", "≥")} ${ondalik(0.0 - f[0] / a).let { if (it == "-0") "0" else it }}."
        return if (a > 0) cevap else "$cevap Eksi sayıya bölünce eşitsizlik yön değiştirir."
    }

    /** "x + y = 10, x - y = 2". */
    private fun ikiBilinmeyen(soz: String): String? {
        if (soz.length > 80 || 'y' !in soz.lowercase(TR)) return null
        val s = cebir(soz).replace(kotlin.text.Regex("\\s*([-+=])\\s*"), "$1").replace(kotlin.text.Regex("(\\d)\\s*([xy])"), "$1$2")
        val kalip = kotlin.text.Regex("([-+]?\\d*)x([-+]\\d*)y=(-?\\d+)")
        val iki = kalip.findAll(s).toList()
        if (iki.size != 2 || !kotlin.text.Regex("[\\s,;]*(?:ve)?[\\s,;]*").matches(s.replace(kalip, ""))) return null
        fun kat(k: String) = when (k) { "", "+" -> 1.0; "-" -> -1.0; else -> k.toDouble() }
        val (a, b, c) = iki[0].destructured.toList().let { Triple(kat(it[0]), kat(it[1]), it[2].toDouble()) }
        val (p, q, n) = iki[1].destructured.toList().let { Triple(kat(it[0]), kat(it[1]), it[2].toDouble()) }
        val det = a * q - b * p
        if (det == 0.0) return if (abs(a * n - c * p) < 1e-9 && abs(b * n - c * q) < 1e-9) "İki denklem aynı doğruyu anlatıyor: sonsuz çözüm var." else "Bu iki denklemin ortak çözümü yok."
        return "x = ${ondalik((c * q - b * n) / det)}, y = ${ondalik((a * n - c * p) / det)}."
    }

    /** "(1,2) ve (3,6) noktalarından geçen doğrunun eğimi". */
    private fun noktalar(soz: String, t: String): String? {
        val n = kotlin.text.Regex("\\(\\s*(-?\\d{1,4})\\s*[,;]\\s*(-?\\d{1,4})\\s*\\)").findAll(soz.replace('−', '-')).map { it.groupValues[1].toDouble() to it.groupValues[2].toDouble() }.toList()
        if (n.size != 2) return null
        val (x1, y1) = n[0]
        val (x2, y2) = n[1]
        return when {
            Regex("\\begim").containsMatchIn(t) -> if (x1 == x2) "Bu doğru dik; eğimi tanımsız." else "Eğimi ${ondalik((y2 - y1) / (x2 - x1))}. Eğim = y'lerin farkı / x'lerin farkı."
            Regex("\\borta nokta").containsMatchIn(t) -> "Orta noktası (${ondalik((x1 + x2) / 2)}; ${ondalik((y1 + y2) / 2)})."
            Regex("\\b(?:uzaklik|uzakli|mesafe)").containsMatchIn(t) -> "Aralarındaki uzaklık ${ondalik(sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2)))}."
            else -> null
        }
    }

    private val US = "⁰¹²³⁴⁵⁶⁷⁸⁹"
    private fun ustYaz(n: Int) = n.toString().map { US[it - '0'] }.joinToString("")

    /** "x küpün türevi", "3x^2 + 5x türevi", "integral 2x". */
    private fun turev(soz: String): String? {
        val k = soz.lowercase(TR)
        val integral = "integral" in k
        if (k.length > 70 || !integral && "türev" !in k || 'x' !in k) return null
        val s = cebir(soz).replace("²", "^2").replace("³", "^3").replace(kotlin.text.Regex("\\s*(?:küpün|küpünün|küpü|küp)(?!\\p{L})"), "^3").replace(kotlin.text.Regex("\\s*(?:karenin|karesinin|karesi|kare)(?!\\p{L})"), "^2")
            .replace(kotlin.text.Regex("\\s+(?:üssü|üzeri)\\s+(\\d)"), "^$1")
            .replace(kotlin.text.Regex("(?:türev|integral)\\p{L}*|(?<!\\p{L})(?:al|alır mısın|fonksiyonunun|f\\(x\\)\\s*=|dx|kaç|nedir|bul|in|ın|ün|un|nin|nın|'?in|'?ın)(?!\\p{L})|['’]"), " ").replace(kotlin.text.Regex("\\s+"), "")
        if (!kotlin.text.Regex("[-+]?(?:\\d{0,4}x(?:\\^\\d)?|\\d{1,4})(?:[-+](?:\\d{0,4}x(?:\\^\\d)?|\\d{1,4}))*").matches(s)) return null
        val terimler = kotlin.text.Regex("([-+]?)(?:(\\d*)x(?:\\^(\\d))?|(\\d+))").findAll(s).map { m ->
            val (i, kat, us, sabit) = m.destructured
            val c = if (sabit.isNotEmpty()) sabit.toLong() else if (kat.isEmpty()) 1L else kat.toLong()
            (if (i == "-") -c else c) to if (sabit.isNotEmpty()) 0 else if (us.isEmpty()) 1 else us.toInt()
        }.toList()
        val yeni = if (integral) terimler.map { (c, n) -> Triple(c, (n + 1).toLong(), n + 1) } else terimler.filter { it.second > 0 }.map { (c, n) -> Triple(c * n, 1L, n - 1) }
        val b = StringBuilder()
        for ((pay, payda, n) in yeni) {
            if (pay == 0L) continue
            var x = abs(pay); var y = payda
            while (y != 0L) { val z = x % y; x = y; y = z }
            val (a, alt) = abs(pay) / x to payda / x
            b.append(if (b.isEmpty()) (if (pay < 0) "-" else "") else if (pay < 0) " - " else " + ")
            if (a != 1L || n == 0) b.append(a)
            if (n > 0) b.append('x')
            if (n > 1) b.append(ustYaz(n))
            if (alt != 1L) b.append("/$alt")
        }
        if (b.isEmpty()) b.append('0')
        return if (integral) "İntegrali $b + C." else "Türevi $b."
    }

    private val KUTLE = ("H 1|He 4|Li 7|Be 9|B 11|C 12|N 14|O 16|F 19|Ne 20|Na 23|Mg 24|Al 27|Si 28|P 31|S 32|Cl 35,5|Ar 40|K 39|Ca 40|Cr 52|Mn 55|Fe 56|Co 59|Ni 59|Cu 64|Zn 65|Br 80|Ag 108|I 127|Ba 137|Au 197|Hg 201|Pb 207")
        .split('|').associate { it.substringBefore(' ') to d(it.substringAfter(' ')) }

    private val BILESIK = ("H2O su|CO2 karbondioksit|CO karbonmonoksit|NaCl sodyum klorür (sofra tuzu)|NH3 amonyak|CH4 metan|O3 ozon|C6H12O6 glikoz|H2SO4 sülfürik asit|HCl hidroklorik asit|HNO3 nitrik asit|NaOH sodyum hidroksit|CaCO3 kalsiyum karbonat (kireç taşı)|" +
        "H2O2 hidrojen peroksit|O2 oksijen gazı|H2 hidrojen gazı|N2 azot gazı|Cl2 klor gazı|KOH potasyum hidroksit|Ca(OH)2 kalsiyum hidroksit (sönmüş kireç)|CaO kalsiyum oksit (sönmemiş kireç)|SO2 kükürt dioksit|SO3 kükürt trioksit|NO2 azot dioksit|KCl potasyum klorür|MgO magnezyum oksit|" +
        "Fe2O3 demir(III) oksit (pasın ana maddesi)|Al2O3 alüminyum oksit|CuSO4 bakır(II) sülfat (göz taşı)|NaHCO3 sodyum bikarbonat (yemek sodası)|Na2CO3 sodyum karbonat (çamaşır sodası)|H3PO4 fosforik asit|CH3COOH asetik asit (sirke asidi)|C2H5OH etil alkol|C2H6 etan|C3H8 propan|C2H4 eten|C2H2 asetilen|KNO3 potasyum nitrat|AgNO3 gümüş nitrat|CaCl2 kalsiyum klorür")
        .split('|').associate { it.substringBefore(' ') to it.substringAfter(' ') }

    private val AD_FORMUL = BILESIK.entries.flatMap { (f, ad) -> ad.split(" (").map { sade(it).trim(' ', ')') to f } }.toMap()

    private fun molKutle(f: String): Double? {
        var i = 0
        fun oku(ic: Boolean): Double? {
            var top = 0.0
            while (i < f.length) {
                val c = f[i]
                val birim = when {
                    c == '(' -> { i++; val x = oku(true) ?: return null; if (i >= f.length || f[i] != ')') return null; i++; x }
                    c == ')' && ic -> return top
                    c in 'A'..'Z' -> { val ad = if (i + 1 < f.length && f[i + 1] in 'a'..'z') f.substring(i, i + 2) else f.substring(i, i + 1); i += ad.length; KUTLE[ad] ?: return null }
                    else -> return null
                }
                val bas = i
                while (i < f.length && f[i].isDigit() && i - bas < 3) i++
                top += birim * if (i > bas) f.substring(bas, i).toInt() else 1
            }
            return if (ic) null else top
        }
        return oku(false)?.takeIf { it > 0 }
    }

    /** Sözde adı ya da formülü geçen bileşik. Küçük harfle yazılan formül yalnız listedekilerden tanınır. */
    private fun bilesik(soz: String, r: String): String? {
        val ham = soz.map { if (it in '₀'..'₉') '0' + (it - '₀') else it }.joinToString("")
        for (w in ham.split(kotlin.text.Regex("[\\s'’?,.]+"))) {
            BILESIK.keys.firstOrNull { it.equals(w, ignoreCase = true) && (w.length > 2 || it == w) }?.let { return it }
            if (kotlin.text.Regex("(?:[A-Z][a-z]?\\d{0,3}|\\(|\\)\\d{0,2}){2,}").matches(w) && w.any { it.isDigit() || it.isLowerCase() } && molKutle(w) != null) return w
        }
        return AD_FORMUL.entries.filter { (ad, _) -> Regex("\\b$ad(?:in|un|nin|nun|yun|i|u|yu)?\\b").containsMatchIn(r) }.maxByOrNull { it.key.length }?.value
    }

    private fun alt(f: String) = f.map { if (it.isDigit()) '₀' + (it - '0') else it }.joinToString("")

    private fun kimya(soz: String, r: String): String? {
        Regex("(\\w+(?:\\(\\w+\\)\\d?)?) (?:nedir|ne|hangi (?:madde|bilesik)|neyin formulu|hangi (?:madde|bilesig)\\w* formulu\\w*)").matchEntire(r)?.let { m ->
            BILESIK.entries.firstOrNull { it.key.length > 2 && it.key.any { c -> c.isDigit() || c.isLowerCase() } && sade(it.key) == m.groupValues[1] }?.let { (f, ad) -> return "${alt(f)}: $ad." }
        }
        if (!Regex("\\bmol\\w*").containsMatchIn(r)) return null
        val f = bilesik(soz, r) ?: return null
        val kutle = molKutle(f) ?: return null
        if (Regex(".*\\bmol (?:kutle|agirlig)\\w*.*").matches(r) && !Regex("(?:^| )\\d+(?:[.,]\\d+)? (?:gram|g|gr|mol)\\b").containsMatchIn(r)) return "${alt(f)} için mol kütlesi ${yaz(kutle)} g/mol."
        Regex("(\\d{1,6}(?:[.,]\\d{1,3})?) (?:gram|gr|g)\\b.* kac mol\\w*(?: eder| yapar| vardir| var)?").matchEntire(r)?.let { m -> return "${ondalik(d(m.groupValues[1]) / kutle)} mol. ${alt(f)} için mol kütlesi ${yaz(kutle)} g/mol; mol = kütle / mol kütlesi." }
        Regex("(\\d{1,6}(?:[.,]\\d{1,3})?) mol\\b.* kac (?:gram|gr|g)\\w*(?: eder| yapar| gelir)?").matchEntire(r)?.let { m -> return "${ondalik(d(m.groupValues[1]) * kutle)} gram. ${alt(f)} için mol kütlesi ${yaz(kutle)} g/mol; kütle = mol x mol kütlesi." }
        return null
    }

    private val SAYI = Regex("\\d{1,7}(?:[.,]\\d{1,4})?")
    private val VERI_SOZU = "medyan|medyani|ortanca|ortancasi|mod|modu|tepe|degeri|aciklik|acikligi|nedir|kac|kactir|ne|un|in|nin|nun|u|i|sayilarinin|sayilarin|sayilari|veri|veri grubunun|grubunun|ve|verilerin|verilerinin|bul|nin|olan|sayilar".split('|').toSet()

    /** "3 5 7 9'un medyanı", "2 2 3 5 modu". */
    private fun veri(r: String): String? {
        val ne = Regex("\\b(medyan|ortanca|mod|tepe deger|aciklig)(?:i|u|si|inin|ini|unu)?\\b").find(r)?.groupValues?.get(1) ?: return null
        val l = SAYI.findAll(r).map { d(it.value) }.toList().sorted()
        if (l.size < 3 || SAYI.replace(r, " ").split(' ', ',').any { it.isNotEmpty() && it !in VERI_SOZU }) return null
        return when (ne) {
            "medyan", "ortanca" -> "Ortancası (medyan) ${yaz(if (l.size % 2 == 1) l[l.size / 2] else (l[l.size / 2 - 1] + l[l.size / 2]) / 2)}. Küçükten büyüğe sıralanınca ortadaki değerdir."
            "aciklig" -> "Açıklığı ${yaz(l.last() - l.first())}: en büyük eksi en küçük."
            else -> l.groupingBy { it }.eachCount().let { say -> val en = say.values.max(); if (en == 1) "Her sayı bir kez geçiyor; tepe değeri (mod) yok." else "Tepe değeri (mod) ${say.filterValues { it == en }.keys.joinToString(" ve ") { yaz(it) }}: en çok geçen sayı." }
        }
    }

    /** "971:4", "971 ile 2'nin farkı", "5'e 3 daha", "250'nin %40'ı". */
    private fun gunluk(soz: String, r: String): String? {
        val ek = "(?: ?(?:i|u|yi|yu|e|a|ye|ya|in|un|nin|nun))?"
        val s = "(\\d{1,9}(?:,\\d{1,3})?)"
        // "8:30" saattir; 24'ten büyük ya da sorulmuş olan bölmedir.
        Regex("(\\d{1,9}) ?: ?(\\d{1,6})( .*|)").matchEntire(r)?.let { m ->
            val (a, b, son) = m.destructured
            if (son.isNotEmpty() && !Regex(" (?:kac|kac eder|kactir|eder|sonucu)").matches(son)) return null
            if (son.isEmpty() && '=' !in soz && a.toLong() <= 24) return null
            return if (b.toLong() == 0L) "Sıfıra bölünmez ki." else "Sonuç ${ondalik(a.toDouble() / b.toDouble())}."
        }
        Regex("$s$ek (?:ile|ve) $s$ek (?:arasindaki )?farki?$SON").matchEntire(r)?.let { return "Farkı ${ondalik(abs(d(it.groupValues[1]) - d(it.groupValues[2])))}." }
        Regex("$s$ek $s daha$SON(?: eder)?").matchEntire(r)?.let { return "Sonuç ${ondalik(d(it.groupValues[1]) + d(it.groupValues[2]))}." }
        Regex("hipotenus\\w* $s (?:ve |olan )?(?:bir |diger )?(?:dik )?kenar\\w* $s (?:olan )?(?:dik )?(?:ucgen\\w* )?(?:diger|oteki|obur|bilinmeyen|ucuncu) (?:dik )?kenar\\w*$SON").matchEntire(r)?.let { m ->
            val (c, a) = d(m.groupValues[1]) to d(m.groupValues[2])
            return if (a >= c) "Hipotenüs en uzun kenardır; $a ondan küçük olmalı.".replace(".0 ", " ") else "Diğer kenar ${ondalik(sqrt(c * c - a * a))}. a² + b² = c²."
        }
        Regex("$s mod $s$SON").matchEntire(r)?.let { m -> val b = d(m.groupValues[2]).toLong(); return if (b == 0L || ',' in m.value) null else "Kalan ${d(m.groupValues[1]).toLong() % b}." }
        Regex("$s$ek $s (fazlasi|eksigi)$SON").matchEntire(r)?.let { val (a, b) = d(it.groupValues[1]) to d(it.groupValues[2]); return "Sonuç ${ondalik(if (it.groupValues[3] == "eksigi") a - b else a + b)}." }
        Regex("$s$ek (?:kare)?koku$SON").matchEntire(r)?.let { return "Karekökü ${ondalik(sqrt(d(it.groupValues[1])))}." }
        Regex("(\\d{1,6}) yil kac ay(?: eder| yapar)?").matchEntire(r)?.let { return "${it.groupValues[1].toLong() * 12} ay eder." }
        Regex("$s (?:lira|tl) $s (?:lira|tl) daha(?: (?:kac lira|kac tl|kac para|ne kadar|kac|ne|eder|yapar|ne eder))*").matchEntire(r)?.let { return "${ondalik(d(it.groupValues[1]) + d(it.groupValues[2]))} lira." }
        Regex("(\\d{1,6}) (?:kisi|cocuk|arkadas|ogrenci)\\w* (\\d{1,7}) (\\w+) (?:kacar|kac tane|kaca)(?: tane)?(?: (?:duser|dusuyor|alir|verilir|olur))?").matchEntire(r)?.let { m ->
            val (k, n) = m.groupValues[1].toLong() to m.groupValues[2].toLong()
            return if (k == 0L) null else if (n % k == 0L) "Her birine ${n / k} düşer." else "Her birine ${n / k} düşer, ${n % k} artar."
        }
        Regex("(?:tanesi|kilosu|adedi) $s ?(?:lira|tl)(?:dan|den) (\\d{1,5}) (?:tane |adet |kilo )?\\w+").matchEntire(r)?.let { return "${ondalik(d(it.groupValues[1]) * d(it.groupValues[2]))} lira." }
        (Regex("$s$ek $s ?(?:i|u|si|su)? (?:yuzde kac(?:i|idir|tir)?|yuzde kaci(?: eder| yapar)?)").matchEntire(r)?.let { it.groupValues[1] to it.groupValues[2] } ?: Regex("$s,? $s ?(?:in|un|nin|nun) yuzde kac(?:i|idir)(?: eder)?").matchEntire(r)?.let { it.groupValues[2] to it.groupValues[1] })?.let { (tam, parca) ->
            return if (d(tam) == 0.0) null else "Yüzde ${yaz(d(parca) / d(tam) * 100)}."
        }
        Regex("$s ?(?:lira|tl)? ?(?:den|dan|ten|tan) $s ?(?:lira|tl)? ?(?:e|a|ye|ya) (?:(?:cikti|cikan|cikmis|indi|inen|dustu|dusen|dusmus) )?(?:\\w+ )?yuzde kac (?:art|azal|zam|in|dus|yuksel|ucuz|pahali)\\w*(?: .{0,15})?").matchEntire(r)?.let { m ->
            val (a, b) = d(m.groupValues[1]) to d(m.groupValues[2])
            return if (a == 0.0) null else "Yüzde ${yaz(abs(b - a) / a * 100)} ${if (b >= a) "artmış" else "azalmış"}. Fark ${ondalik(abs(b - a))}, ilk değere bölünür."
        }
        Regex("%$s ?(?:i|u|si|su|sini|ini)? $s$ek").matchEntire(r)?.let { return "Sonuç ${ondalik(d(it.groupValues[1]) * d(it.groupValues[2]) / 100)}." }
        Regex("$s$ek %$s$ek$SON").matchEntire(r)?.let { return "Sonuç ${ondalik(d(it.groupValues[1]) * d(it.groupValues[2]) / 100)}." }
        return null
    }

    private fun dizi(r: String): String? {
        val ek = "(?: ?(?:i|u|yi|yu|e|a|ye|ya|den|dan|ten|tan|in|un|nin|nun))?"
        Regex("(\\d{1,12})$ek (\\d{1,9})$ek (?:bolununce|bolunce|bolundugunde|bolersek|bolumunden|bolunmesinden|bolumunde|bol)(?: elde edilen)? kalan(?:i)?$SON").matchEntire(r)?.let { m ->
            val (a, b) = m.destructured
            return if (b.toLong() == 0L) "Sıfıra bölünmez ki." else "Kalan ${a.toLong() % b.toLong()}, bölüm ${a.toLong() / b.toLong()}."
        }
        Regex("(\\d{1,6}) ?(?:den|dan|ten|tan) (\\d{1,6}) ?(?:e|a|ye|ya) kadar (?:olan )?(?:(?:ardisik|dogal|tam) )*(?:(tek|cift) )?(?:(?:dogal|tam) )?(?:sayi\\w* )?topla\\w*$SON").matchEntire(r)?.let { m ->
            val (a, b, tur) = m.destructured
            var ilk = a.toLong(); var son = b.toLong()
            if (ilk >= son) return null
            val adim = if (tur.isEmpty()) 1L else 2L
            if (tur.isNotEmpty()) { val k = if (tur == "tek") 1L else 0L; if (ilk % 2 != k) ilk++; if (son % 2 != k) son-- }
            val adet = (son - ilk) / adim + 1
            return "Toplamı ${(ilk + son) * adet / 2}. Terim sayısı ($adet) x ilk ile sonun ortalaması."
        }
        Regex("ilk terim\\w* (\\d{1,4}) (?:olan |ve )*ortak (fark|carpan)\\w* (\\d{1,4}) (?:olan |ise )*(?:(?:aritmetik|geometrik|bir) )*(?:dizi\\w* )?(\\d{1,2})[.]? ?(?:inci |nci |uncu |ncu )?terim\\w*$SON").matchEntire(r)?.let { m ->
            val (a, tur, f, n) = m.destructured
            if (n.toInt() == 0) return null
            return if (tur == "fark") "$n. terim ${a.toLong() + (n.toLong() - 1) * f.toLong()}. Aritmetik dizide aₙ = a₁ + (n - 1) x d." else "$n. terim ${f.toBigInteger().pow(n.toInt() - 1).multiply(a.toBigInteger())}. Geometrik dizide aₙ = a₁ x rⁿ⁻¹."
        }
        return null
    }

    private fun fakt(n: Int) = (1..n).fold(java.math.BigInteger.ONE) { a, i -> a * i.toBigInteger() }

    /** "5 kişi yan yana kaç farklı şekilde oturur", "kombinasyon 10 3", "yuvarlak masa". */
    private fun siralama(r: String): String? {
        Regex("(?:(kombinasyon|permutasyon) |([cp]) ?\\( ?)(\\d{1,2})[ ,]+(\\d{1,2})(?: ?\\))?$SON").matchEntire(r)?.let { m ->
            val (ad, harf, a, b) = m.destructured
            val (n, k) = a.toInt() to b.toInt()
            if (k > n) return "Seçilecek sayı ($k), eleman sayısından ($n) büyük olamaz."
            val p = fakt(n) / fakt(n - k)
            return if (ad == "kombinasyon" || harf == "c") "C($n, $k) = ${p / fakt(k)}. Sıra önemsizdir." else "P($n, $k) = $p. Sıra önemlidir."
        }
        val soru = "kac (?:farkli |degisik )?(?:sekilde|bicimde|turlu) (?:otur\\w*|sirala\\w*|dizil\\w*|yerles\\w*)(?: .{0,12})?"
        Regex("(\\d{1,2}) kisi\\w* (?:(?:bir )?(yuvarlak|daire\\w*|cember\\w*) (?:bir )?(?:masa\\w* )?(?:etrafin\\w* |cevresin\\w* )?|(?:yan yana |bir siraya |siraya |bir banka |yan yana )?)$soru").matchEntire(r)?.let { m ->
            val n = m.groupValues[1].toInt()
            if (n !in 2..20) return null
            return if (m.groupValues[2].isNotEmpty()) "(${n} - 1)! = ${fakt(n - 1)} farklı şekilde. Yuvarlak masada bir kişi sabit tutulur." else "$n! = ${fakt(n)} farklı şekilde."
        }
        return null
    }

    // Büyüklükler: ad, birim. Sözdeki her sayı bir büyüklüğe bağlanamazsa soru modele kalır.
    private class Buyukluk(val ad: String, val soz: String, val birim: String)
    private val BUYUKLUK = listOf(
        Buyukluk("PE", "potansiyel enerji", "joule"), Buyukluk("KE", "kinetik enerji", "joule"), Buyukluk("U", "(?:gerilim|voltaj|potansiyel fark)", "(?:volt|v)"), Buyukluk("p", "momentum", "(?:kg ?m/s)"),
        Buyukluk("d", "(?:yogunlug|yogunluk|ozkutle)", "(?:g/cm3?|kg/m3?)"), Buyukluk("a", "ivme", "m/s2?"), Buyukluk("v", "(?:hiz|surat)", "m/s"), Buyukluk("m", "kutle", "(?:kg|kilogram|gram|gr|g)"),
        Buyukluk("P", "(?:basinc)", "(?:pascal|pa)"), Buyukluk("F", "kuvvet", "(?:newton|n)"), Buyukluk("I", "akim", "(?:amper|a)"), Buyukluk("R", "direnc", "(?:ohm)"), Buyukluk("W", "guc", "(?:watt|w)"),
        Buyukluk("V", "(?:hacim|hacm)", "(?:cm3?|m3|litre|ml|l)"), Buyukluk("S", "(?:yuzey alan|yuzey|alan)", "(?:m2|metrekare|m)"), Buyukluk("h", "(?:yuksekli[kg]|yukseg|yol)", "(?:metre|m)"),
    )
    private const val N = "(\\d{1,6}(?:[.,]\\d{1,3})?)"
    
    private val KALIPLAR = BUYUKLUK.map { b -> b to listOf(Regex("\\b${b.soz}\\w{0,5}(?: olan| ise)? $N( ${b.birim}\\w{0,3}(?![\\w/]))?"), Regex("\\b$N ?(${b.birim})(?:lik|luk)? ${b.soz}\\w{0,5}\\b"), Regex("\\b$N ?(${b.birim})(?:lik|luk|de|dan|den|ye|le|la)?(?![\\w/])")) }
    private val ISTENEN = BUYUKLUK.map { it.ad to Regex("\\b${it.soz}\\w{0,6}\\b") } + listOf("G" to Regex("\\bagirli[kg]\\w{0,4}\\b"), "Is" to Regex("\\byapilan is\\b|\\bis (?:kac|nedir)"))

    private fun fizik(r: String): String? {
        if (Regex("surtun|egik|\\byay\\b|verim|paralel|\\bseri\\b|yuzde|lira|\\btl\\b|\\bsu\\b|kisi|saat").containsMatchIn(r) || SAYI.findAll(r).count() !in 1..2) return null
        if (ISTENEN.none { it.second.containsMatchIn(r) }) return null
        val var_ = LinkedHashMap<String, Double>()
        val birim = HashMap<String, String>()
        var s = r.replace("m/s 2", "m/s2")
        for (tur in listOf(1, 0, 2)) for ((b, k) in KALIPLAR) k[tur].find(s)?.takeIf { tur < 2 || b.ad != "a" || "s2" in it.value }?.let { m ->
            if (b.ad in var_) return null
            var_[b.ad] = d(m.groupValues[1])
            birim[b.ad] = m.groupValues[2].trim()
            s = s.replaceRange(m.range, " # ")
        }
        if (s.any { it.isDigit() }) return null
        val istenen = ISTENEN.filter { it.second.containsMatchIn(s) }.map { it.first }.distinct().singleOrNull() ?: return null
        fun v(ad: String) = var_[ad]
        val gram = birim["m"].orEmpty().startsWith("g")
        val iki = var_.keys
        fun son(deger: Double, brm: String, formul: String) = if (!deger.isFinite()) "Sıfıra bölünmez ki." else "${ondalik(deger)} $brm. $formul."
        val kg = v("m")?.let { if (gram) it / 1000 else it }
        return when (istenen to iki) {
            "F" to setOf("m", "a") -> son(kg!! * v("a")!!, "newton", "Kuvvet = kütle x ivme")
            "a" to setOf("m", "F") -> son(v("F")!! / kg!!, "m/s²", "İvme = kuvvet / kütle")
            "m" to setOf("F", "a") -> son(v("F")!! / v("a")!!, "kilogram", "Kütle = kuvvet / ivme")
            "PE" to setOf("m", "h") -> son(kg!! * 10 * v("h")!!, "joule", "Potansiyel enerji = kütle x yerçekimi (10 alındı) x yükseklik")
            "KE" to setOf("m", "v") -> son(kg!! * v("v")!!.pow(2) / 2, "joule", "Kinetik enerji = kütle x hız² / 2")
            "p" to setOf("m", "v") -> son(kg!! * v("v")!!, "kg·m/s", "Momentum = kütle x hız")
            "I" to setOf("U", "R") -> son(v("U")!! / v("R")!!, "amper", "Akım = gerilim / direnç")
            "R" to setOf("U", "I") -> son(v("U")!! / v("I")!!, "ohm", "Direnç = gerilim / akım")
            "U" to setOf("I", "R") -> son(v("I")!! * v("R")!!, "volt", "Gerilim = akım x direnç")
            "W" to setOf("U", "I") -> son(v("U")!! * v("I")!!, "watt", "Güç = gerilim x akım")
            "P" to setOf("F", "S") -> son(v("F")!! / v("S")!!, "pascal", "Basınç = kuvvet / yüzey alanı")
            "Is" to setOf("F", "h") -> son(v("F")!! * v("h")!!, "joule", "İş = kuvvet x yol")
            "d" to setOf("m", "V") -> son(v("m")!! / v("V")!!, if (gram && birim["V"].orEmpty().let { it.startsWith("cm") || it.startsWith("ml") }) "g/cm³" else "", "Yoğunluk = kütle / hacim").replace(" . ", ". ")
            "G" to setOf("m") -> if (Regex("\\bcis(?:im|min)|\\bkutle").containsMatchIn(r)) son(kg!! * 10, "newton", "Ağırlık = kütle x yerçekimi (10 alındı; 9,8 alırsan ${ondalik(kg * 9.8)})") else null
            else -> null
        }
    }
}
