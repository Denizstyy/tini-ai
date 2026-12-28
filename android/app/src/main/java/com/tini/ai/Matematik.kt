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
    private val ROMA = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    private fun roma(sayi: Int): String { var n = sayi; return buildString { for ((d, h) in ROMA) while (n >= d) { append(h); n -= d } } }
    private val TABAN = mapOf("ikilik" to 2, "2lik" to 2, "2 lik" to 2, "sekizlik" to 8, "8lik" to 8, "8 lik" to 8, "on altilik" to 16, "onaltilik" to 16, "16lik" to 16, "16 lik" to 16)

    /** "30 doğru 8 yanlış kaç net", "20 soruda 5 yanlışım var kaç puan". LGS'de üç, öbür sınavlarda dört yanlış bir doğruyu götürür. */
    fun net(t: String): String? {
        if (!Regex("\\b(?:net\\w*|kac puan|puanim)\\b").containsMatchIn(t)) return null
        fun say(ne: String) = Regex("\\b(\\d{1,3}) (?:tane |adet )?(?:$ne)").find(t)?.groupValues?.get(1)?.toInt()
        val soru = say("soru")
        val yanlis = say("yanlis") ?: if (say("dogru") != null && Regex("\\b(?:hic yanlis|yanlis(?:im)? yok)\\b").containsMatchIn(t)) 0 else null
        val bos = say("bos")
        val dogru = say("dogru") ?: if (soru != null && yanlis != null) soru - yanlis - (bos ?: 0) else return null
        if (dogru < 0 || soru != null && dogru + (yanlis ?: 0) + (bos ?: 0) > soru) return "Bu sayılar tutmuyor: doğru, yanlış ve boşların toplamı soru sayısını geçmemeli."
        if ("puan" in t) {
            val hepsi = soru ?: return null
            if (hepsi == 0) return null
            return "$hepsi soruda $dogru doğru, 100 üzerinden ${yaz(dogru * 100.0 / hepsi)} eder. Yanlışlar doğruyu götürmüyorsa ve sorular eşit puansa böyle."
        }
        val y = yanlis ?: if (soru != null) soru - dogru - (bos ?: 0) else return null
        val lgs = Regex("\\b(?:lgs|bursluluk|iokbs|(?:3|uc) yanlis (?:1|bir) dogru\\w*|[5-8] ?(?:inci |nci )?sinif)\\b").containsMatchIn(t)
        val n = dogru - y / if (lgs) 3.0 else 4.0
        return "$dogru doğru $y yanlış: ${yaz(n)} net. " + if (lgs) "Üç yanlış bir doğruyu götürür diye hesapladım." else "Dört yanlış bir doğruyu götürür diye hesapladım; LGS'de üç yanlış götürür, orada ${yaz(dogru - y / 3.0)} net olur."
    }

    /** "100'e kadar asal sayılar", "ilk 10 asal sayı", "iki basamaklı en küçük asal". */
    fun asallar(t: String): String? {
        fun asalMi(n: Int) = n > 1 && (2..Math.sqrt(n.toDouble()).toInt()).all { n % it != 0 }
        Regex("(\\d{1,4}) ?(?:e|a|ye|ya) kadar(?: olan)? (?:butun |tum )?asal(?: sayi\\w*)?(?: (?:neler\\w*|say|yaz|kac tane|kac tane var))?|(\\d{1,4}) ?(?:den|dan|ten|tan) kucuk (?:kac (?:tane )?)?asal(?: sayi\\w*)?(?: (?:neler\\w*|say|yaz|var|kac tane|kac tane var))?").matchEntire(t)?.let { m ->
            val n = (m.groupValues[1] + m.groupValues[2]).toInt()
            val l = (2..if (m.groupValues[2].isEmpty()) n else n - 1).filter(::asalMi)
            return if (l.isEmpty()) "Orada asal sayı yok; en küçük asal 2." else "${l.size} tane: ${l.take(60).joinToString()}${if (l.size > 60) " ve devamı" else ""}."
        }
        Regex("ilk (\\d{1,2}) asal(?: sayi\\w*)?(?: (?:neler\\w*|nedir|say|yaz))?").matchEntire(t)?.let { m ->
            val n = m.groupValues[1].toInt()
            if (n > 0) return "İlk $n asal sayı: ${generateSequence(2) { it + 1 }.filter(::asalMi).take(n).joinToString()}."
        }
        Regex("en (kucuk|buyuk) (\\d|bir|iki|uc|dort) basamakli asal(?: sayi)?(?: (?:kac\\w*|ne|nedir))?|(\\d|bir|iki|uc|dort) basamakli en (kucuk|buyuk) asal(?: sayi)?(?: (?:kac\\w*|ne|nedir))?").matchEntire(t)?.let { m ->
            val b = (m.groupValues[2] + m.groupValues[3]).let { it.toIntOrNull() ?: (listOf("bir", "iki", "uc", "dort").indexOf(it) + 1) }
            if (b !in 1..4) return null
            val alt = if (b == 1) 2 else Math.pow(10.0, b - 1.0).toInt()
            val ust = Math.pow(10.0, b.toDouble()).toInt() - 1
            return "${if ("kucuk" in t) (alt..ust).first(::asalMi) else (ust downTo alt).first(::asalMi)}."
        }
        return null
    }

    /** "Roma rakamıyla 14", "XIV kaç", "14 ikilik tabanda kaç", "1010 ikilik kaç". */
    fun sayiYazisi(soz: String, t: String): String? {
        val r = Sayilar.rakamla(t)
        (Regex("rom(?:a|en) rakam\\w*(?: ile)? (\\d{1,4})(?: (?:nasil|ne|kac)\\w*)?(?: yazilir)?").matchEntire(r) ?: Regex("(\\d{1,4})(?: (?:i|u|yi|yu|nin|in|un))? rom(?:a|en) rakam\\w*(?: (?:ile|nasil|ne|nedir|yaz\\w*|karsiligi))*").matchEntire(r))?.let { m ->
            val n = m.groupValues[1].toInt()
            return if (n in 1..3999) "$n, Roma rakamıyla ${roma(n)}." else "Roma rakamıyla 1'den 3999'a kadar yazabilirim."
        }
        Regex("(?:[Rr]om(?:a|en) rakamı\\S*\\s+)?([IVXLCDM]{2,15})(?:\\s+(?:kaç|ne|kaçtır|hangi sayı|nedir|roma rakamı kaç))+").matchEntire(soz.trim().trimEnd('?', '.'))?.let { m ->
            (1..3999).firstOrNull { roma(it) == m.groupValues[1] }?.let { return "${m.groupValues[1]} = $it." }
        }
        // Küçük harfle: "mi", "di" gibi Türkçe parçalar sayı sanılmasın diye en az üç harf ve "kaç eder" ister.
        Regex("(?:roma rakami\\w* )?([ivxlcdm]{3,15}) (?:kac(?:tir)?(?: eder)?|hangi sayi)").matchEntire(t)?.let { m ->
            (1..3999).firstOrNull { roma(it).lowercase(java.util.Locale.ROOT) == m.groupValues[1] }?.let { return "${m.groupValues[1].uppercase(java.util.Locale.ROOT)} = $it." }
        }
        val taban = TABAN.keys.sortedByDescending { it.length }.joinToString("|")
        Regex("(\\d{1,9})(?: (?:sayisi|sayisini|i|u|yi|yu|nin|in|un))? ($taban)(?: (?:sayi )?(?:taban|sistem)(?:da|de|inda|inde|a|e|ina|ine))(?: (?:kac\\w*|ne|nedir|cevir\\w*|yaz\\w*|nasil yazilir))?").matchEntire(t)?.let { m ->
            val b = TABAN.getValue(m.groupValues[2])
            return "${m.groupValues[1]}, ${m.groupValues[2]} tabanda ${m.groupValues[1].toInt().toString(b).uppercase()}."
        }
        Regex("([01]{2,20})(?: (?:sayisi|sayisini|i|u))? onluk(?: (?:sayi )?(?:taban|sistem)(?:da|inda|a|e|de))?(?: (?:kac\\w*|ne|nedir|cevir\\w*|yaz\\w*))?").matchEntire(t)?.let { m -> return "İkilik tabandaki ${m.groupValues[1]}, onluk tabanda ${m.groupValues[1].toLong(2)}." }
        (Regex("($taban) (?:taban|sistem)(?:daki|indaki|deki|da|de) (\\w{1,20}) (?:sayisi )?(?:kac\\w*|ne|nedir)(?: eder)?").matchEntire(t)?.let { it.groupValues[1] to it.groupValues[2] }
            ?: Regex("(\\w{1,20}) ($taban)(?: sayi(?:si)?)? (?:onlukta |onluk tabanda )?(?:kac\\w*|ne|nedir)(?: eder)?").matchEntire(t)?.let { it.groupValues[2] to it.groupValues[1] })?.let { (ad, s) ->
            return s.toLongOrNull(TABAN.getValue(ad))?.let { "$s, onluk tabanda $it." } ?: "${s.uppercase()} $ad tabanda bir sayı değil."
        }
        return null
    }

    /** "353 x 4 - 769" yalnız işlemdir; "x" bir malın adı sanılmasın. */
    private val YALIN_ISLEM = Regex("[\\d.,:+*/() x-]+(?: (?:kac|kac eder|eder|nedir))?")

    fun coz(soz: String, t: String): String? = DersHesap.bil(soz, t) ?: (if (YALIN_ISLEM.matches(t)) null else alisveris(Sayilar.rakamla(t)) ?: problem(Sayilar.rakamla(t))) ?: denklem(binlik(soz)) ?: kesir(soz, t) ?: ozel(t) ?: sayilar(t) ?: sekil(t)

    private fun kesirYaz(pay: Long, payda: Long): String {
        val b = obeb(abs(pay), abs(payda)).let { if (payda < 0) -it else it }
        return if (payda / b == 1L) "${pay / b}" else "${pay / b}/${payda / b}"
    }

    /** "1/2 + 1/3", "12/18 sadeleştir", "0,75 kesir olarak", "3 bölü 4 ondalık". */
    private fun kesir(soz: String, t: String): String? {
        val s = soz.trim().trimEnd('?', '.', '=').lowercase(TR).replace('×', '*').replace(Regex("\\s+(?:kaç(?: eder)?|kaçtır|sonucu|hesapla|nedir)$"), "")
        Regex("(\\d{1,6})\\s*/\\s*(\\d{1,6})\\s*([-+*xç:]|artı|eksi|çarpı|bölü)\\s*(\\d{1,6})\\s*/\\s*(\\d{1,6})").matchEntire(s)?.let { m ->
            val (a, b, i, c, d) = m.destructured
            val (p, q, r, w) = listOf(a, b, c, d).map(String::toLong)
            if (q == 0L || w == 0L) return "Payda sıfır olamaz."
            val (pay, payda) = when (i) { "+", "artı" -> p * w + r * q to q * w; "-", "eksi" -> p * w - r * q to q * w; "*", "x", "çarpı" -> p * r to q * w; else -> p * w to q * r }
            if (payda == 0L) return "Sıfıra bölünmez ki."
            val k = kesirYaz(pay, payda)
            return "Sonuç $k" + if ('/' in k) ", yani yaklaşık ${yaz(pay.toDouble() / payda)}." else "."
        }
        val r = Sayilar.rakamla(t)
        Regex("(\\d{1,9})(?: bolu |\\s*/\\s*)(\\d{1,9})(?:'?[iıuü]?)\\s*(?:kesrini |kesri )?(?:sadeleş\\S*|en sade hali\\S*)(?:\\s+mısın)?").matchEntire(s.replace(" bölü ", "/"))?.let { m ->
            val (a, b) = m.groupValues.drop(1).map(String::toLong)
            if (b == 0L) return "Payda sıfır olamaz."
            val k = kesirYaz(a, b)
            return if (k == "$a/$b") "$k zaten en sade hâli." else "$a/$b = $k."
        }
        Regex("(\\d{1,9}) (?:bolu )?(\\d{1,9}) (?:ondalik|ondalikli|virgullu)\\w*(?: .*)?").matchEntire(r)?.let { m -> val (a, b) = m.groupValues.drop(1).map(String::toDouble); return if (b == 0.0) "Payda sıfır olamaz." else "${BigDecimal(a / b).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')}." }
        Regex("(\\d{1,5})[.,](\\d{1,6})(?:[iıuü'])*\\s+(?:kesir|kesre)(?:\\s+\\S+){0,2}").matchEntire(s)?.let { m ->
            val (tam, ond) = m.destructured
            val payda = Math.pow(10.0, ond.length.toDouble()).toLong()
            return "$tam,$ond = ${kesirYaz(tam.toLong() * payda + ond.toLong(), payda)}."
        }
        return null
    }

    private val ACI = mapOf(0 to listOf("0", "1", "0"), 30 to listOf("1/2", "√3/2", "√3/3"), 45 to listOf("√2/2", "√2/2", "1"), 60 to listOf("√3/2", "1/2", "√3"), 90 to listOf("1", "0", "tanımsız"), 180 to listOf("0", "-1", "0"))

    /** Trigonometri, logaritma, kombinasyon, sıralama, hız problemi. */
    private fun ozel(t: String): String? {
        val r = Sayilar.rakamla(t).replace(Regex("^log ?(\\d{1,2}) (\\d{1,9})(?= |$)"), "log $1 tabaninda $2").removePrefix("trigonometri ")
        val ond = "(\\d{1,6}(?:[.,]\\d{1,3})?)"
        fun d(s: String) = s.replace(',', '.').toDouble()
        // Hız birimleri: 3,6'ya bölünür ya da onunla çarpılır.
        Regex("$ond (?:km|kilometre)[ /](?:saat|h|sa)\\w*(?:[ /](?:kac|m|metre|bolu|s|sn|saniye\\w*|cevir\\w*|eder|hiz\\w*)){2,}").matchEntire(r)?.let { return "${yaz(d(it.groupValues[1]) / 3.6)} m/s. Saatte kilometreyi 3,6'ya bölersin." }
        Regex("$ond (?:m|metre)[ /](?:s|sn|saniye)\\w*(?:[ /](?:kac|km|kilometre|bolu|h|sa|saat\\w*|cevir\\w*|eder|hiz\\w*)){2,}").matchEntire(r)?.let { return "Saatte ${yaz(d(it.groupValues[1]) * 3.6)} kilometre. Saniyede metreyi 3,6 ile çarparsın." }
        Regex("(\\d{1,4}) (?:saat|sa) (\\d{1,3}) (?:dakika|dk) (?:toplam |toplamda )?(?:kac|ne kadar) (dakika|saniye)(?: eder| yapar)?").matchEntire(r)?.let { m ->
            val dk = m.groupValues[1].toLong() * 60 + m.groupValues[2].toLong()
            return if (m.groupValues[3] == "saniye") "${dk * 60} saniye eder." else "$dk dakika eder."
        }
        Regex("(?:hangi sayinin|bir sayinin|sayinin) (karesi|kupu|yarisi|(\\d{1,4}) kati) $ond(?: ?(?:ise|se|sa|dir|dur|tir|tur|eder))?(?: (?:bu|o))?(?: sayi)?(?: (?:kac\\w*|nedir))?").matchEntire(r)?.let { m ->
            val x = d(m.groupValues[3])
            return when (m.groupValues[1]) {
                "karesi" -> kotlin.math.sqrt(x).let { k -> if (x == 0.0) "Sayı 0." else "Sayı ${yaz(k)} ya da -${yaz(k)}." }
                "kupu" -> "Sayı ${yaz(Math.cbrt(x))}."
                "yarisi" -> "Sayı ${yaz(x * 2)}."
                else -> d(m.groupValues[2]).let { k -> if (k == 0.0) null else "Sayı ${yaz(x / k)}." }
            }
        }
        olasilik(r)?.let { return it }
        Regex("(sin|sinus|cos|kosinus|tan|tanjant) (\\d{1,3})(?: derece)?$SORU").matchEntire(r.replace(Regex("^(\\d{1,3}) derece(?:nin|lik acinin) (sinus|kosinus|tanjant)\\w*"), "$2 $1"))?.let { m ->
            val i = when (m.groupValues[1].first()) { 's' -> 0; 't' -> 2; else -> 1 }
            val d = m.groupValues[2].toInt()
            val ad = listOf("sin", "cos", "tan")[i]
            ACI[d]?.let { return "$ad $d° = ${it[i]}." }
            val rad = Math.toRadians(d.toDouble())
            if (i == 2 && d % 180 == 90) return "tan $d° tanımsız."
            return "$ad $d° yaklaşık ${BigDecimal(listOf(Math.sin(rad), Math.cos(rad), Math.tan(rad))[i]).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')}."
        }
        Regex("(?:log|logaritma) (?:(\\d{1,3}) tabaninda )?(\\d{1,9})$SORU").matchEntire(r)?.let { m ->
            val taban = m.groupValues[1].toIntOrNull() ?: 10
            val x = m.groupValues[2].toDouble()
            if (x <= 0 || taban < 2) return null
            return "log${if (taban == 10) "" else " $taban tabanında"} ${m.groupValues[2]} = ${yaz(Math.log(x) / Math.log(taban.toDouble()))}."
        }
        Regex("(\\d{1,2}) ?(?:in|un|nin|nun)? (\\d{1,2}) ?(?:li|lu)? (kombinasyon|permutasyon)\\w*$SORU").matchEntire(r)?.let { m ->
            val (n, k) = m.groupValues.drop(1).take(2).map(String::toLong)
            if (k > n) return "$n elemandan $k tane seçilemez."
            var s = java.math.BigInteger.ONE
            for (i in 0 until k) s = s * java.math.BigInteger.valueOf(n - i)
            if (m.groupValues[3] == "kombinasyon") for (i in 1..k) s = s / java.math.BigInteger.valueOf(i)
            return "$n'in $k'li ${if (m.groupValues[3] == "kombinasyon") "kombinasyonu" else "permütasyonu"} $s.".replace("'in", " elemanın").replace("'li", "'li")
        }
        val n = SAYI.findAll(r).map { it.value }.toList()
        val soz = SAYI.replace(r, " ").trim().replace(Regex("\\s+"), " ")
        if (n.size in 2..20) {
            val d = n.map { it.replace(',', '.').toDouble() }
            if (Regex("(?:(?:su |bu )?sayilari )?(?:(?:kucukten buyuge|buyukten kucuge) (?:dogru )?)?(?:sirala|siralar misin)").matches(soz)) return (if ("buyukten" in soz) d.sortedDescending() else d.sorted()).joinToString { yaz(it) } + "."
            if (Regex("(?:en )?(?:buyuk|buyugu) (?:hangisi|olan|sayi)(?: hangisi)?|hangisi (?:daha |en )?buyuk").matches(soz)) return "En büyüğü ${yaz(d.max())}."
            if (Regex("(?:en )?(?:kucuk|kucugu) (?:hangisi|olan|sayi)(?: hangisi)?|hangisi (?:daha |en )?kucuk").matches(soz)) return "En küçüğü ${yaz(d.min())}."
        }
        // Yol, hız, zaman.
        if (n.size == 2 && Regex("\\b(?:hiz\\w*|gid\\w*|yol\\w*|sur\\w*)\\b").containsMatchIn(r) && Regex("\\bkac\\b|\\bhizi(?: ne| nedir)?$").containsMatchIn(r)) {
            fun bul(birim: String) = Regex("(\\d+(?:[.,]\\d+)?) (?:$birim)").find(r)?.groupValues?.get(1)?.replace(',', '.')?.toDouble()
            val hiz = bul("km[ /](?:saat|sa|h)\\b|(?:km|kilometre)\\w* hiz\\w*")
            val yol = Regex("(\\d+(?:[.,]\\d+)?) (?:km|kilometre)(?![ /](?:saat|sa|h|hiz)\\b)(?!\\w* hiz)").find(r)?.groupValues?.get(1)?.replace(',', '.')?.toDouble()
            val sure = Regex("(?<!km[ /])(?<!kilometre )\\b(\\d+(?:[.,]\\d+)?) saat\\w*").find(r)?.groupValues?.get(1)?.replace(',', '.')?.toDouble()
            if (hiz != null && yol != null && sure == null && hiz > 0) return "${yaz(yol / hiz)} saatte gider. Zaman = yol / hız."
            if (hiz != null && sure != null && yol == null) return "${yaz(hiz * sure)} kilometre gider. Yol = hız × zaman."
            if (yol != null && sure != null && hiz == null && sure > 0) return "Hızı saatte ${yaz(yol / sure)} kilometre. Hız = yol / zaman."
        }
        return null
    }

    fun yaz(d: Double): String = BigDecimal(d).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')

    /** "3x + 5 = 20", "x² - 5x + 6 = 0": birinci ve ikinci derece. */
    /** Bir zar ya da bir, iki, üç para atılınca. */
    private fun olasilik(r: String): String? {
        if (!Regex("\\bolasili\\w*|\\bihtimal\\w*").containsMatchIn(r) || r.length > 90) return null
        fun kesir(a: Int, b: Int) = obeb(a.toLong(), b.toLong()).toInt().let { o -> if (a == b) "1" else if (a == 0) "0" else "${a / o}/${b / o}" }
        if (Regex("\\bzar(?:da|i|in)?\\b").containsMatchIn(r) && !Regex("\\b(?:2|3|4|iki|uc|cift) zar\\b|toplam|ikisi|\\bkez\\b|\\bkere\\b|\\bdefa\\b").containsMatchIn(r)) {
            val s = Regex("\\b([1-6]) ?(?:den|dan|ten|tan) (buyuk|kucuk)").find(r)
            val l = when {
                s != null -> (1..6).filter { if (s.groupValues[2] == "buyuk") it > s.groupValues[1].toInt() else it < s.groupValues[1].toInt() }
                Regex("\\bcift\\b").containsMatchIn(r) -> listOf(2, 4, 6)
                Regex("\\btek\\b").containsMatchIn(r) -> listOf(1, 3, 5)
                Regex("\\basal\\b").containsMatchIn(r) -> listOf(2, 3, 5)
                else -> Regex("\\b([1-6]) (?:gelme|gelmesi|atma|gelir)").find(r)?.let { listOf(it.groupValues[1].toInt()) } ?: return null
            }
            return "Olasılık ${kesir(l.size, 6)}: altı sonuçtan ${l.size} tanesi uygun (${l.joinToString(", ")})."
        }
        val n = Regex("\\b(?:(1|2|3|bir) )?(?:madeni |hilesiz )?para (?:\\w+ )?(?:at\\w*|havaya)").find(r)?.let { it.groupValues[1].toIntOrNull() ?: 1 } ?: return null
        if (Regex("\\bkez\\b|\\bkere\\b|\\bdefa\\b|en az|en cok").containsMatchIn(r)) return null
        return when {
            n == 1 && Regex("\\b(?:yazi|tura)\\b").containsMatchIn(r) -> "Olasılık 1/2: iki sonuçtan biri uygun."
            n > 1 && Regex("\\b(?:ikisi|ikisinin|ucu|ucunun|hepsi|hepsinin)\\b").containsMatchIn(r) && Regex("\\b(?:yazi|tura)\\b").containsMatchIn(r) -> (1 shl n).let { "Olasılık 1/$it: $it sonuçtan yalnız biri uygun." }
            else -> null
        }
    }

    private fun denklem(ham: String): String? {
        // "x kare eksi 5x artı 6 sıfır": eşittir denmese de denklemdir.
        val soz = if ('=' !in ham && Regex("(?i)\\bx\\b.*\\s(?:sıfır|0)\\s*\\??$").containsMatchIn(ham) && !Regex("eşittir", RegexOption.IGNORE_CASE).containsMatchIn(ham)) ham.trim().trimEnd('?').trim().replace(Regex("\\s(?:sıfır|0)$"), " = 0") else ham.replace(Regex("(?i)(eşittir|=)\\s*sıfır"), "= 0")
        if ('=' !in soz && !Regex("eşittir", RegexOption.IGNORE_CASE).containsMatchIn(soz) || soz.length > 80) return null
        val s = soz.lowercase(TR).replace("eşittir", "=").replace(Regex("(?<!\\p{L})artı(?!\\p{L})"), "+").replace(Regex("(?<!\\p{L})eksi(?!\\p{L})"), "-").replace(Regex("(?<!\\p{L})çarpı(?!\\p{L})"), "*").replace(Regex("(?<!\\p{L})bölü(?!\\p{L})"), "/").replace(Regex("x['’]?\\s*(?:in\\s+)?kare(?:si)?(?!\\p{L})"), "x^2").replace(Regex("(?<!\\p{L})x\\s+(?:kaç|kac|nedir|ne)\\p{L}*|(?<!\\p{L})(?:ise|kök\\p{L}*|kok\\p{L}*|denklem\\p{L}*|çöz\\p{L}*|coz\\p{L}*|misin|bul|tini)(?!\\p{L})|[?!:]"), " ")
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

    /** Zihnin çözemediği iki kalıp: yaş problemi ve kümesteki ayaklar. */
    /** "Toplamları 20, farkları 4 olan iki sayı", "ardışık üç sayının toplamı 48", "biri diğerinin 3 katı, toplamları 40". */
    private fun ikiSayi(t: String): String? {
        val olan = Regex("(.+ kati) olan (?:2|iki) sayi(?:nin|n in) (.+)").matchEntire(t)
        if (olan != null) return ikiSayi("${olan.groupValues[1]} ${olan.groupValues[2]}")
        val ters = Regex("((?:(?:2|iki) sayi(?:nin|n in)? )?)(fark(?:i|lari) \\d+) (?:ve )?(toplam(?:i|lari) \\d+)(.*)").matchEntire(t)
        if (ters != null) return ters.destructured.let { (a, b, c, d) -> ikiSayi("$a$c $b$d") }
        Regex("(?:(?:2|iki) (?:dogal |tam )?sayi(?:nin|n in)? )?toplam(?:i|lari) (\\d{1,9}) (?:ve )?(?:fark(?:i|lari) )(\\d{1,9})\\b.*").matchEntire(t)?.let { m ->
            val (s, f) = m.destructured.toList().map { it.toLong() }
            if (f > s) return null
            if ((s + f) % 2 != 0L) return "Tam sayı çıkmaz: sayılar ${yaz((s + f) / 2.0)} ve ${yaz((s - f) / 2.0)}."
            return "Sayılar ${(s + f) / 2} ve ${(s - f) / 2}. Toplamla farkı topla, ikiye böl: ($s + $f) ÷ 2 = ${(s + f) / 2}. Ötekisi $s - ${(s + f) / 2} = ${(s - f) / 2}."
        }
        Regex("(?:ardisik )(\\d) (?:ardisik )?(tek |cift )?(?:dogal |tam )?sayi(?:nin|n in)? toplam(?:i|lari) (\\d{1,9})\\b.*").matchEntire(t)?.let { m ->
            val k = m.groupValues[1].toLong(); val tur = m.groupValues[2].trim(); val s = m.groupValues[3].toLong(); val adim = if (tur.isEmpty()) 1L else 2L
            if (k < 2) return null
            val pay = s - adim * k * (k - 1) / 2
            val ilk = pay / k
            if (pay % k != 0L || pay < 0 || tur == "tek" && ilk % 2 == 0L || tur == "cift" && ilk % 2 != 0L) return "Toplamı $s olan ardışık $k ${if (tur == "cift") "çift sayı" else if (tur == "tek") "tek sayı" else "doğal sayı"} yok."
            return "Sayılar ${(0 until k).joinToString(", ") { "${ilk + it * adim}" }}. En küçüğüne x de: $k·x + ${adim * k * (k - 1) / 2} = $s, x = $ilk."
        }
        Regex("(?:2 sayi(?:dan|nin)? )?(?:1|bir)i (?:digerinin|otekinin|oburunun) (\\d{1,3}) kati(?:dir|ysa|dir ve)? (?:ve )?(toplam|fark)(?:i|lari) (\\d{1,9})\\b.*").matchEntire(t.replace("biri", "1i"))?.let { m ->
            val k = m.groupValues[1].toLong(); val fark = m.groupValues[2] == "fark"; val s = m.groupValues[3].toLong()
            val pay = if (fark) k - 1 else k + 1
            if (k < 2) return null
            if (s % pay != 0L) return "Tam sayı çıkmaz: küçük sayı $s ÷ $pay = ${yaz(s / pay.toDouble())}."
            return "Sayılar ${s / pay} ve ${s / pay * k}. Küçüğüne x de: ${if (fark) "$k·x - x" else "x + $k·x"} = $s, $pay·x = $s, x = ${s / pay}."
        }
        return null
    }

    /** "300 sayfayı 10 günde bitirmek için günde kaç sayfa", "günde 20 sayfa okursam 300 sayfa kaç günde biter". */
    private fun gunluk(t: String): String? {
        val ne = "(sayfa|soru|kelime|test|konu)"
        Regex("$ne?\\b ?(\\d{1,5}) $ne\\w*(?: \\w+){0,2} (\\d{1,3}) (gunde|haftada)(?: \\w+){0,2} (?:gunde |her gun )(?:kac|ne kadar)(?: \\w+){0,3}").matchEntire(t)?.let { m ->
            val n = m.groupValues[2].toInt(); val g = m.groupValues[4].toInt() * if (m.groupValues[5] == "haftada") 7 else 1
            if (g == 0 || n == 0) return null
            val b = (n + g - 1) / g
            return "Günde $b ${m.groupValues[3]}." + if (n % g != 0) " Son gün biraz daha az kalır." else ""
        }
        Regex("(?:gunde|her gun) (\\d{1,4}) $ne\\w*(?: \\w+)? (\\d{1,5}) $ne\\w*(?: \\w+)? kac gun(?:de)?(?: \\w+){0,2}").matchEntire(t)?.let { m ->
            val b = m.groupValues[1].toInt(); val n = m.groupValues[3].toInt()
            if (b == 0 || m.groupValues[2] != m.groupValues[4]) return null
            return "${(n + b - 1) / b} günde biter."
        }
        return null
    }

    /** İşçi, havuz, doğru orantı, kâr, "bir sayının 3 katının 5 fazlası" problemleri. Kısa çözümüyle söylenir. */
    private fun oranti(t: String): String? {
        val s = "(\\d{1,7}(?:[.,]\\d{1,2})?)"
        fun d(x: String) = x.replace(',', '.').toDouble()
        gunluk(t)?.let { return it }
        val lira = "(?:lira|tl)"
        Regex("$s $lira(?:m|miz|si)?(?:dan|den|nin|n)?(?: (?:var|vardi|paramiz|param))? $s $lira(?:si|sini|yi|lik)? (?:\\w+ )?(?:harcadim|harcarsam|verdim|verirsem|gitti|cikarsa|cikar)(?: (?:geriye|elimde|ne|kac|kac lira|kac para|ne kadar|para|lira|kaldi|kalir|kaldim))+").matchEntire(t)?.let { m ->
            return (d(m.groupValues[1]) - d(m.groupValues[2])).let { if (it < 0) "Yetmez, ${yaz(-it)} lira eksik." else "${yaz(it)} lira kalır." }
        }
        // "3 arkadaş 450 lirayı nasıl böleriz", "7 kişi 910 lira kişi başı", "450 lirayı 3'e böl".
        (Regex("(\\d{1,3}) (?:kisi|arkadas|kardes)\\w* $s $lira\\w*(?: (?:hesabi|hesap))? (?:nasil |esit )*(?:bol\\w*|paylas\\w*|kisi basi\\w*|adam basi\\w*)(?: (?:ne kadar|kac lira|kac para|ne|kac|duser|eder))*").matchEntire(t)?.let { it.groupValues[2] to it.groupValues[1] }
            ?: Regex("$s $lira\\w* (\\d{1,3}) ?(?:e|a|ye|ya|kisiye|arkadasa|kisi|kisi arasinda)(?: (?:esit|nasil))* (?:bol\\w*|paylas\\w*)(?: .{0,20})?").matchEntire(t)?.let { it.groupValues[1] to it.groupValues[2] })?.let { (p, k) ->
            return if (d(k) == 0.0) null else "Kişi başı ${yaz(d(p) / d(k))} lira."
        }
        Regex("haftada (\\d) gun (?:gunde |gunluk )?$s $lira(?: (?:harcarsam|biriktirirsem|alirsam|alirim))?(?: (?:ne|kac|kac lira|ne kadar|haftada|eder|yapar|olur))+").matchEntire(t)?.let { m -> return (d(m.groupValues[1]) * d(m.groupValues[2])).let { "Haftada ${yaz(it)} lira, 4 haftada ${yaz(it * 4)} lira." } }
        Regex("$s (?:km|kilometre)(?: hizla| hizda|lik hizla)? (?:giden (?:araba|arac|tren|otobus) )?$s saat(?:te|de)? (?:ne kadar|kac km|kac kilometre)(?: (?:yol|gider|alir|yol alir|yol gider))*").matchEntire(t)?.let { m -> return "Yol = hız × zaman: ${m.groupValues[1]} × ${m.groupValues[2]} = ${yaz(d(m.groupValues[1]) * d(m.groupValues[2]))} km." }
        Regex("$s (?:lira|tl|kilo|metre|kisi|soru|gram|litre|ogrenci)(?:nin|n in|in|un|nun) yuzde $s ?(?:si|i|u|su|sini)?(?: (?:kac|ne kadar|nedir|ne)(?: \\w+){0,2})?").matchEntire(t)?.let { m ->
            return "Sonuç ${yaz(d(m.groupValues[1]) * d(m.groupValues[2]) / 100)}. ${m.groupValues[1]} × ${m.groupValues[2]} ÷ 100."
        }
        Regex("(?:(?:1|bir|ayni) isi? )?(\\d{1,4}) (isci|usta|makine|musluk)(?: \\w+){0,3} (\\d{1,4}) (gun|saat|dakika)(?:de|da|te)? (?:yap|bitir|tamamla|doldur|or|boya)\\w*(?: ise)? (?:ayni isi? )?(\\d{1,4}) \\2(?: \\w+){0,2} kac \\4(?:de|da|te)?(?: \\w+){0,2}").matchEntire(t)?.let { m ->
            val (a, _, g, birim, b) = m.destructured
            if (b.toInt() == 0) return null
            val is_ = a.toLong() * g.toLong()
            val ad = if (birim == "gun") "gün" else birim
            return "${yaz(is_ / b.toDouble())} $ad. Ters orantı: $a × $g = $is_, $is_ ÷ $b = ${yaz(is_ / b.toDouble())}."
        }
        Regex("(?:1|bir)i? musluk\\w* .*?\\b(\\d{1,3}) (saat|dakika|gun)\\w* .*?\\b(\\d{1,3}) \\2\\w* .*\\b(?:ikisi|birlikte|beraber)\\w*\\b.*\\bkac \\2.*").matchEntire(t)?.takeIf { "bosalt" !in t }?.let { m ->
            val a = m.groupValues[1].toInt(); val b = m.groupValues[3].toInt()
            if (a == 0 || b == 0) return null
            return "${yaz(a * b / (a + b).toDouble())} ${m.groupValues[2].replace("gun", "gün")}. 1/$a + 1/$b = ${a + b}/${a * b}; ters çevirince ${a * b} ÷ ${a + b}."
        }
        Regex("(\\d{1,5}) ((?:kilo |litre |metre |paket |kutu )?\\w+?)(?: icin)? $s (?:lira|tl)(?:ysa|yse| ise| ediyorsa| ederse| tutuyorsa)? (?:ise )?(\\d{1,5}) (?:tanesi|\\2|\\w+) (?:kac (?:lira|tl|para)|ne kadar|kaca)(?: (?:eder|tutar|yapar|olur))?").matchEntire(t)?.let { m ->
            val (a, ne, f, b) = m.destructured
            if (a.toInt() == 0 || ne in setOf("dolar", "euro", "gun", "saat", "ay") || ne.split(' ').none { Regex("\\b$b (?:tanesi|$it)\\b").containsMatchIn(t) }) return null
            return "${yaz(d(f) / a.toInt() * b.toInt())} lira. Bir tanesi $f ÷ $a = ${yaz(d(f) / a.toInt())} lira, $b tanesi bunun $b katı."
                .let { if (ne.startsWith("kilo") || ne.startsWith("litre") || ne.startsWith("metre")) it.replace("Bir tanesi", "Biri").replace("$b tanesi", "$b ${ne.substringBefore(' ')}") else it }
        }
        Regex("cevresi $s ?(cm|santim|santimetre|m|metre|)(?: olan)? kare(?:nin|n in) alani.*").matchEntire(t)?.let { m ->
            val k = d(m.groupValues[1]) / 4
            val b = when (m.groupValues[2]) { "" -> ""; "m", "metre" -> " metrekare"; else -> " santimetrekare" }
            return "Alanı ${yaz(k * k)}$b. Bir kenarı ${m.groupValues[1]} ÷ 4 = ${yaz(k)}, alanı ${yaz(k)} × ${yaz(k)}."
        }
        Regex("$s (?:lira|tl)(?:ya|ye) (?:al\\w*)(?: \\w+){0,2} $s (?:lira|tl)(?:ya|ye) sat\\w*(?: \\w+){0,2} (yuzde )?kac(?: lira| tl)? (?:kar|zarar)\\w*(?: \\w+){0,2}").matchEntire(t)?.let { m ->
            val a = d(m.groupValues[1]); val f = d(m.groupValues[2]) - a
            if (a == 0.0) return null
            if (f == 0.0) return "Ne kâr var ne zarar."
            val ad = if (f > 0) "kâr" else "zarar"
            return "${yaz(kotlin.math.abs(f))} lira $ad, yani yüzde ${yaz(kotlin.math.abs(f) / a * 100)}. Yüzdesi alış fiyatına bölünerek bulunur."
        }
        Regex("(?:maliyeti|alis fiyati) $s (?:lira|tl)(?: olan)?(?: \\w+)? yuzde $s kar(?:la|li|)(?: \\w+){0,2} satis fiyati.*").matchEntire(t)?.let { m ->
            val a = d(m.groupValues[1]); val k = a * d(m.groupValues[2]) / 100
            return "${yaz(a + k)} lira. Kâr ${yaz(k)} lira."
        }
        Regex("(?:hangi|1|bir) sayi(?:nin|n in) (\\d{1,4}) kati(?:nin|n in) (\\d{1,6}) (fazlasi|eksigi) (\\d{1,7})\\b.*").matchEntire(t)?.let { m ->
            val (k, b, yon, son) = m.destructured
            if (k.toInt() == 0) return null
            val ara = if (yon == "fazlasi") son.toLong() - b.toLong() else son.toLong() + b.toLong()
            return "Sayı ${yaz(ara / k.toDouble())}. ${k}x ${if (yon == "fazlasi") "+" else "-"} $b = $son, ${k}x = $ara, x = $ara ÷ $k."
        }
        Regex("(?:hangi|1|bir) sayi(?:nin|n in) (\\d{1,6}) (fazlasi|eksigi)(?:nin|n in) (\\d{1,4}) kati (\\d{1,7})\\b.*").matchEntire(t)?.let { m ->
            val (b, yon, k, son) = m.destructured
            if (k.toInt() == 0) return null
            val ara = son.toLong() / k.toDouble()
            return "Sayı ${yaz(if (yon == "fazlasi") ara - b.toLong() else ara + b.toLong())}. $son ÷ $k = ${yaz(ara)}, sonra $b ${if (yon == "fazlasi") "çıkar" else "ekle"}."
        }
        return null
    }

    private fun problem(t: String): String? {
        (ikiSayi(t) ?: oranti(t))?.let { return it }
        val n = Regex("\\d+").findAll(t).mapNotNull { it.value.toLongOrNull() }.toList()
        if (n.size == 3 && Regex("\\d+ (?:\\w+ )*?\\w+ \\d+ yasinda.*\\bkac (?:yil|sene) sonra .*\\byasi.* \\d+ kati.*").containsMatchIn(t)) {
            val (a, b, k) = n
            if (a <= b || k < 2) return null
            val pay = a - k * b
            if (pay == 0L) return "Şimdiden $k katı: $k × $b = $a."
            if (pay < 0 || pay % (k - 1) != 0L) return null
            val x = pay / (k - 1)
            return "$x yıl sonra. Yaşlar ${a + x} ve ${b + x} olur: $k × ${b + x} = ${a + x}. Denklemi: $a + x = $k · ($b + x)."
        }
        if (n.size == 2 && "ayak" in t && Regex("\\b(?:tavsan|tavuk|koyun|inek|kaz|ordek|keci)").containsMatchIn(t) && Regex("\\bkac\\b").containsMatchIn(t)) {
            val (bas, ayak) = n.sorted()
            if (ayak % 2 != 0L || ayak < 2 * bas || ayak > 4 * bas) return null
            val dort = (ayak - 2 * bas) / 2
            return "Dört ayaklı $dort, iki ayaklı ${bas - dort}. Hepsi iki ayaklı olsa ${2 * bas} ayak olurdu; fazla olan ${ayak - 2 * bas} ayak ikişer ikişer dört ayaklılara gider: ${ayak - 2 * bas} ÷ 2 = $dort."
        }
        return null
    }

    /** "3 tane 15 liralık simit kaç lira", "tanesi 15 liradan 3 simit ne eder", "yüzde 20'si 150'nin". */
    private fun alisveris(t: String): String? {
        val s = "(\\d{1,6}(?:[.,]\\d{1,2})?)"
        val son = "(?: (?:toplam )?(?:kac lira|kac para|ne kadar|ne eder|kac tl|kac eder|kaca gelir)(?: (?:eder|tutar|yapar|olur|tuttu))?)"
        val m = Regex("$s (?:tane|adet|kilo|paket|kisi|litre|metre) (?:tanesi |kilosu |adedi )?$s ?(?:lira|tl)(?:lik|dan|den)?(?: \\w+){0,2}$son").matchEntire(t)
            ?: Regex("(?:tanesi|kilosu|adedi|litresi) $s ?(?:lira|tl)(?:dan|den|ysa|ise)? (?:olan )?$s (?:tane |adet |kilo |litre )?(?:\\w+ ?){0,2}$son").matchEntire(t)
        Regex("$s (kg|kilo|kilogram|litre|lt|metre|paket|tane|adet) (?:(\\w+) )?$s ?(?:lira|tl)(?: ?(?:ise|ysa|sa|eder|ediyorsa))? $s \\2(?: \\3)?$son").matchEntire(t)?.let { x ->
            val (a, b, c) = listOf(1, 4, 5).map { x.groupValues[it].replace(',', '.').toDouble() }
            if (a > 0) return "${yaz(b / a * c)} lira. Birimi ${yaz(b / a)} lira."
        }
        if (m != null) return "${yaz(m.groupValues[1].replace(',', '.').toDouble() * m.groupValues[2].replace(',', '.').toDouble())} lira."
        Regex("(\\d{1,9}) ?(?:nin|in|un|nun) yuzde $s ?(?:si|i|u|su|sini?|ini?)?(?: (?:kac|ne kadar|kactir|kac eder|nedir))?").matchEntire(t)?.let { return "Sonuç ${yaz(it.groupValues[2].replace(',', '.').toDouble() * it.groupValues[1].toDouble() / 100)}." }
        Regex("(?:yuzde )$s ?(?:si|i|u|su)? (\\d{1,9}) ?(?:nin|in|un|nun)(?: (?:kac|ne kadar|kactir|kac eder))?").matchEntire(t)?.let { return "Sonuç ${yaz(it.groupValues[1].replace(',', '.').toDouble() * it.groupValues[2].toDouble() / 100)}." }
        return null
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
                if (s > 1 && Regex("(?:$ek|i |u |yi |yu )asal carpan\\w*(?: ayir\\w*)?$SORU").matches(soz)) return "$s = ${carpanlar(s).joinToString(" x ")}."
                if (s <= 100_000 && Regex("$ek(?:tam |pozitif )*(?:bolen\\w*|carpanlari)$SORU").matches(soz)) return (1..s).filter { s % it == 0L }.let { l -> if (l.size > 40) null else "$s sayısının ${l.size} böleni var: ${l.joinToString()}." }
                if (s <= 20 && Regex("${ek}faktoriyel\\w*$SORU").matches(soz)) return "$s faktöriyel ${(1..s).fold(1L, Long::times)}."
            }
        }
        // "Yüzde 20'si 50 olan sayı".
        if (n.size == 2 && Regex("(?:yuzde|%) ?(?:si|i|u) olan sayi$SORU").matches(soz.replace(Regex("\\s+"), " "))) {
            val (o, a) = n.map { it.replace(',', '.').toDouble() }
            if (o > 0) return "O sayı ${yaz(a * 100 / o)}."
        }
        // "60'ta 45 yüzde kaç", "45 60'ın yüzde kaçı" ile aynıdır.
        Regex("(\\d{1,6}) (?:ta|te|da|de|soruda|uzerinden) (\\d{1,6})(?: (?:dogru|puan))? yuzde kac(?: eder| yapar)?").matchEntire(t)?.let { m ->
            val b = m.groupValues[1].toDouble()
            if (b > 0) return "Yüzde ${yaz(m.groupValues[2].toDouble() / b * 100)}."
        }
        // "20, 80'in yüzde kaçı", "80 lira 100 lira üzerinden yüzde kaç".
        if (n.size == 2) {
            val (a, b) = n.map { it.replace(',', '.').toDouble() }
            val ne = "(?: ?(?:lira|tl|puan|soru\\w*|dogru|in|un|nin|nun|da|de|uzerinden))*"
            if (b > 0 && Regex("$ne yuzde kac(?:i|idir|tir|ini?|a denk gelir| eder| yapar)?").matches(" $soz".replace(Regex("\\s+"), " "))) return "Yüzde ${yaz(a / b * 100)}."
        }
        return null
    }

    private val SEKIL_SOZU = ("yuzey koni koninin yamuk yamugun ust alt paralelkenar paralelkenarin toplam bir bu yaricapi yaricap yaricapli capi cap capli olan daire dairenin daire cember cemberin kare karenin kup kupun dikdortgen dikdortgenin ucgen ucgenin dik kenari kenar kenarli kenarlari kenarlar uzunlugu uzunluklari " +
        "taban tabani yukseklik yuksekligi yuksekligi hipotenus hipotenusu alani alan alanini cevresi cevre cevresini hacmi hacim hacmini kac kactir nedir ne bul hesapla ve ile cm santim santimetre m metre cikar eder kisa uzun kenarinin " +
        "kure kurenin silindir silindirin eni boyu en boy dikdortgenler prizmasinin prizmasi prizma genisligi derinligi e a ye ya").split(' ').toSet()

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
        // "Yüksekliği 10 yarıçapı 3": yarıçap, adının ardından gelen sayıdır.
        val cap = Regex("\\b(yari)?cap\\w* (\\d+(?:[.,]\\d+)?)").find(t)
        val capSayi = cap?.groupValues?.get(2)?.replace(',', '.')?.toDouble() ?: n[0]
        val r = if (var_("yaricap")) capSayi else if (var_("cap")) capSayi / 2 else null
        val oteki = n.toMutableList().also { it.remove(capSayi) }.firstOrNull() ?: 0.0
        return when {
            var_("hipotenus") && Regex("hipotenus\\w* \\d").containsMatchIn(t) -> null
            var_("hipotenus") -> if (n.size == 2) "Hipotenüs ${uzunluk(sqrt(n[0] * n[0] + n[1] * n[1]))}." else null
            r != null && var_("silindir") && hacim && n.size == 2 -> hacim(PI * r * r * oteki)
            r != null && var_("silindir") && alan && var_("yuzey") && n.size == 2 -> alan(2 * PI * r * (r + oteki))
            r != null && var_("koni") && hacim && n.size == 2 -> hacim(PI * r * r * oteki / 3)
            var_("yamu") && alan && n.size == 3 && Regex("(?:.*taban\\w*.*){2}yuksekli\\w*.*").matches(t) -> alan((n[0] + n[1]) / 2 * n[2])
            var_("paralelkenar") && alan && n.size == 2 && var_("yukseklig") -> alan(n[0] * n[1])
            r != null && n.size == 1 && var_("kure") -> if (hacim) hacim(4.0 / 3 * PI * r * r * r) else if (alan) alan(4 * PI * r * r) else null
            r != null && n.size == 1 && (var_("daire") || var_("cember")) -> if (alan) alan(PI * r * r) + " Pi 3 alınırsa ${yaz(3 * r * r)}." else if (cevre) cevre(2 * PI * r) + " Pi 3 alınırsa ${yaz(6 * r)}." else null
            var_("kare") && n.size == 1 -> if (alan) alan(n[0] * n[0]) else if (cevre) cevre(4 * n[0]) else null
            var_("kup") && n.size == 1 -> if (hacim) hacim(n[0] * n[0] * n[0]) else if (alan) alan(6 * n[0] * n[0]) else null
            var_("prizma") && hacim && n.size == 3 -> hacim(n[0] * n[1] * n[2])
            var_("prizma") && alan && var_("yuzey") && n.size == 3 -> alan(2 * (n[0] * n[1] + n[1] * n[2] + n[0] * n[2]))
            var_("dikdortgen") && !var_("prizma") && n.size == 2 -> if (alan) alan(n[0] * n[1]) else if (cevre) cevre(2 * (n[0] + n[1])) else null
            var_("ucgen") && alan && n.size == 2 && (var_("taban") || "dik" in sozler) -> alan(n[0] * n[1] / 2)
            var_("ucgen") && cevre && n.size == 3 -> if (n.sorted().let { it[0] + it[1] <= it[2] }) "Kenarları böyle olan bir üçgen olmaz." else cevre(n.sum())
            else -> null
        }
    }
}
