package com.tini.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/** Söylenen zamanı anlar: "yarın dokuzda", "akşam sekiz buçukta", "cuma günü", "15 ocakta". Girdi [sade] ve [Sayilar.rakamla]'dan geçmiştir. */
object Zaman {
    internal val GUNLER = mapOf(
        "pazartesi" to DayOfWeek.MONDAY, "sali" to DayOfWeek.TUESDAY, "carsamba" to DayOfWeek.WEDNESDAY, "persembe" to DayOfWeek.THURSDAY,
        "cuma" to DayOfWeek.FRIDAY, "cumartesi" to DayOfWeek.SATURDAY, "pazar" to DayOfWeek.SUNDAY,
    )
    private val AYLAR = listOf("ocak", "subat", "mart", "nisan", "mayis", "haziran", "temmuz", "agustos", "eylul", "ekim", "kasim", "aralik")
    private const val GUN_SOZU = "pazartesi|sali|carsamba|persembe|cumartesi|cuma|pazar"
    private const val GUN_EKI = "(?:ye|ya|yi|leri|lari|si)?"
    private const val EK = "(?: ?(?:yi|yu|ye|ya|i|u|e|a|de|da|te|ta))?"
    private const val BULUNMA = "(?: ?(?:de|da|te|ta|e|a|ye|ya))"

    /** Bir süre: "10 dakika", "1 saat 20 dakika", "yarım saat", "1 bucuk saat"; saniye olarak. */
    fun sureBul(t: String): Int? {
        var sn = 0
        if (Regex("\\byarim saat").containsMatchIn(t)) sn += 1800
        if (Regex("\\bceyrek saat").containsMatchIn(t)) sn += 900
        Regex("(\\d{1,3}) bucuk (saat|dakika)\\w*").find(t)?.let { m -> sn += (m.groupValues[1].toInt() * 60 + 30) * if (m.groupValues[2] == "saat") 60 else 1 }
        Regex("(\\d{1,3}) (saat|dakika|dk|saniye|sn)\\w*").findAll(t).forEach { m ->
            sn += m.groupValues[1].toInt() * when (m.groupValues[2]) { "saat" -> 3600; "dakika", "dk" -> 60; else -> 1 }
        }
        return sn.takeIf { it in 1..86_400 }
    }

    fun sureYaz(sn: Int): String = listOfNotNull(
        (sn / 3600).takeIf { it > 0 }?.let { "$it saat" }, (sn % 3600 / 60).takeIf { it > 0 }?.let { "$it dakika" }, (sn % 60).takeIf { it > 0 }?.let { "$it saniye" },
    ).joinToString(" ")

    data class Saat(val saat: Int, val dakika: Int, /** "akşam", "sabah" gibi bir söz ya da 13-23 arası söylendi. */ val belli: Boolean) {
        val yazi get() = "%d.%02d".format(saat, dakika)
    }

    /**
     * Söylenen saat: "7.30", "aksam 8 e", "7 bucuga", "8 e ceyrek kala", "9 u 20 gece".
     * [kesin]: tek başına bir sayı yetmez ("2 ekmek"), "9 da" ya da "saat 9" denmiş olmalı.
     */
    fun saatBul(t: String, kesin: Boolean = false): Saat? {
        var gecKala = false
        fun iki(m: MatchResult) = m.groupValues[1].toInt() to m.groupValues[2].toInt()
        var (s, d) = Regex("\\b(\\d{1,2})$EK (\\d{1,2}|ceyrek) (gece|kala|var)\\b").find(t)?.let { m ->
            gecKala = true
            val dk = m.groupValues[2].toIntOrNull() ?: 15
            val sa = m.groupValues[1].toInt()
            if (m.groupValues[3] == "gece") sa to dk else (sa + 23) % 24 to 60 - dk
        } ?: Regex("\\b(\\d{1,2})[.:](\\d{2})\\b").find(t)?.let(::iki)
            ?: Regex("\\b(\\d{1,2}) bucu[kg]\\w*").find(t)?.let { it.groupValues[1].toInt() to 30 }
            ?: Regex("\\b(?:saat|sabah|aksam|gece|sonra) (\\d{1,2}) (\\d{2})\\b").find(t)?.let(::iki)
            ?: Regex("\\b(?:saat|sabah|aksam|gece) (\\d{1,2})\\b").find(t)?.let { it.groupValues[1].toInt() to 0 }
            ?: Regex("\\b(\\d{1,2})$BULUNMA\\b").find(t)?.let { it.groupValues[1].toInt() to 0 }
            ?: (if (kesin) null else Regex("\\b(\\d{1,2})\\b").find(t)?.let { it.groupValues[1].toInt() to 0 })
            ?: return if (Regex("\\bogle(n|yin|nde)?\\b(?! ?den)").containsMatchIn(t)) Saat(12, 30, true) else if (Regex("\\bgece yarisi").containsMatchIn(t)) Saat(0, 0, true) else null
        if (s > 24 || d > 59) return null
        val sabah = Regex("\\bsabah\\w*\\b").containsMatchIn(t)
        val geceVakti = !gecKala && Regex("\\bgece\\b").containsMatchIn(t)
        val sonra = Regex("\\b(aksam\\w*|ogleden sonra|ikindi\\w*)\\b").containsMatchIn(t) || geceVakti && s in 8..11 ||
            s in 1..5 && Regex("\\bogle(n|yin)?\\b").containsMatchIn(t)
        if (sonra && s < 12) s += 12
        if (geceVakti && s == 12) s = 0
        return Saat(s % 24, d, sabah || sonra || geceVakti || s > 12 || s == 0)
    }

    /** Söylenen gün; gün söylenmemişse null. */
    fun gunBul(t: String, bugun: LocalDate): LocalDate? {
        if (Regex("\\b(obur gun|yarindan sonra\\w*|ertesi gun)\\b").containsMatchIn(t)) return bugun.plusDays(2)
        if (Regex("\\byarin\\w*\\b").containsMatchIn(t)) return bugun.plusDays(1)
        Regex("\\b(\\d{1,3}) gun sonra").find(t)?.let { return bugun.plusDays(it.groupValues[1].toLong()) }
        Regex("\\b(\\d{1,2}) (hafta|ay|yil) sonra").find(t)?.let { m ->
            val n = m.groupValues[1].toLong()
            return when (m.groupValues[2]) { "hafta" -> bugun.plusWeeks(n); "ay" -> bugun.plusMonths(n); else -> bugun.plusYears(n) }
        }
        if (Regex("\\bay(?:in)? son(?:u|unda| gunu\\w*)\\b").containsMatchIn(t)) return bugun.with(TemporalAdjusters.lastDayOfMonth())
        ayinGunu(t)?.let { n -> return (0L..12L).map { bugun.withDayOfMonth(1).plusMonths(it) }.first { it.lengthOfMonth() >= n && it.withDayOfMonth(n) >= bugun }.withDayOfMonth(n) }
        // "15 ocağa", "3 aralığa": sondaki k yumuşar.
        Regex("\\b(\\d{1,2}) (${AYLAR.joinToString("|")})\\w*(?: (20\\d{2})\\b)?").find(t.replace("ocag", "ocak").replace("aralig", "aralik"))?.let { m ->
            val ay = AYLAR.indexOf(m.groupValues[2]) + 1
            return try {
                val gun = m.groupValues[1].toInt()
                // Yılı söylenmiş ileri bir tarih, bu yılın aynı günü sanılmasın.
                m.groupValues[3].toIntOrNull()?.let { y -> LocalDate.of(y, ay, gun).takeIf { it >= bugun }?.let { return it } }
                if (ay == 2 && gun == 29) (bugun.year..bugun.year + 8).filter { java.time.Year.isLeap(it.toLong()) }.map { LocalDate.of(it, 2, 29) }.first { it >= bugun }
                else LocalDate.of(bugun.year, ay, gun).let { if (it < bugun) it.plusYears(1) else it }
            } catch (e: java.time.DateTimeException) {
                null
            }
        }
        val haftaya = Regex("\\b(haftaya|gelecek hafta|onumuzdeki hafta)\\b").containsMatchIn(t)
        Regex("\\b($GUN_SOZU)$GUN_EKI\\b").find(t)?.let { m ->
            val g = GUNLER.getValue(m.groupValues[1])
            return if (haftaya) bugun.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).with(TemporalAdjusters.nextOrSame(g)) else bugun.with(TemporalAdjusters.next(g))
        }
        if (haftaya) return bugun.plusWeeks(1)
        if (Regex("\\bhafta sonu\\w*\\b").containsMatchIn(t)) return if (bugun.dayOfWeek == DayOfWeek.SATURDAY || bugun.dayOfWeek == DayOfWeek.SUNDAY) bugun else bugun.with(TemporalAdjusters.next(DayOfWeek.SATURDAY))
        if (Regex("\\b(bugun|bu (aksam|gece|sabah|ogle\\w*))\\b").containsMatchIn(t)) return bugun
        return null
    }

    /** Tekrar eden günler: "her gun", "hafta ici", "her pazartesi"; tekrar yoksa boş. */
    fun tekrarBul(t: String): List<DayOfWeek> = when {
        Regex("\\bhafta ici\\w*\\b|\\b(?:okul gunleri|her okul gunu)\\b").containsMatchIn(t) -> DayOfWeek.entries.take(5)
        Regex("\\b(her gun|her sabah|her aksam|her gece|hergun|sabahlari|aksamlari|geceleri|ogleleri|oglenleri)\\b").containsMatchIn(t) -> DayOfWeek.entries
        Regex("\\bhafta sonlari\\b|\\bher hafta sonu\\b").containsMatchIn(t) -> listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        else -> Regex("\\bher ($GUN_SOZU)\\b|\\b($GUN_SOZU)(?:leri|lari)\\b").findAll(t).map { m -> GUNLER.getValue(m.groupValues.drop(1).first { it.isNotEmpty() }) }.distinct().toList()
    }

    /** Tekrar günleri sözle: "her gün", "hafta içi her gün", "her pazartesi ve cuma". */
    fun tekrarYaz(g: List<DayOfWeek>): String = when {
        g.size == 7 -> "her gün"
        g == DayOfWeek.entries.take(5) -> "hafta içi her gün"
        else -> g.joinToString(" ve ", "her ") { it.getDisplayName(java.time.format.TextStyle.FULL, TR).lowercase(TR) }
    }

    /** "Ayın 15'inde", "ayın on beşinde": ayın kaçı. */
    private fun ayinGunu(t: String): Int? {
        val m = Regex("\\bayin (\\w+)(?: (\\w+))?").find(t) ?: return null
        fun sayi(s: String): Int? = AY_EKI.firstNotNullOfOrNull { ek -> if (s.endsWith(ek)) Sayilar.rakamla(s.removeSuffix(ek)).toIntOrNull() else null }
        val (ilk, iki) = m.destructured
        val onluk = ilk.toIntOrNull()
        // "15 inde", "10 besinde"; ek yoksa "ayın 3 güzel günü" gibi bir sözdür.
        val n = if (onluk == null) sayi(ilk) else if (iki in AY_EKI) onluk else if (onluk in listOf(10, 20, 30)) sayi(iki)?.takeIf { it in 1..9 }?.plus(onluk) else null
        return n?.takeIf { it in 1..31 }
    }
    private val AY_EKI = listOf("sinde", "sinda", "inde", "unde", "inda", "unda", "sine", "sina", "ine", "une", "ina", "una", "si", "i", "u")

    /** Haftanın günlerine bağlı olmayan yineleme, [Hatirlatma.her] biçiminde; yoksa null. */
    fun herBul(t: String): String? {
        Regex("\\b(\\d{1,2}) (gunde|saatte|haftada) (?:1|bir)\\b").find(t)?.let { m ->
            val n = m.groupValues[1].toInt().coerceAtLeast(1)
            return when (m.groupValues[2]) { "gunde" -> "gun$n"; "haftada" -> "gun${7 * n}"; else -> "saat${n.coerceAtMost(12)}" }
        }
        return when {
            Regex("\\bgun asiri\\b").containsMatchIn(t) -> "gun2"
            Regex("\\bhaftada (?:1|bir)\\b").containsMatchIn(t) -> "gun7"
            Regex("\\b(?:her saat(?: basi\\w*)?|saat basi|saatte (?:1|bir))\\b(?! \\d)").containsMatchIn(t) -> "saat1"
            Regex("\\bher (?:yil|sene)\\b").containsMatchIn(t) -> "yil"
            Regex("\\bher ay").containsMatchIn(t) -> if (Regex("\\bson(?:u|unda| gunu\\w*)\\b").containsMatchIn(t)) "ay31" else ayinGunu(t)?.let { "ay$it" } ?: "ay1"
            else -> null
        }
    }

    fun herYaz(her: String, an: LocalDateTime): String {
        val n = her.filter { it.isDigit() }.toIntOrNull() ?: 1
        return when {
            her == "yil" -> "her yıl " + an.format(DateTimeFormatter.ofPattern("d MMMM", TR))
            her == "ay31" -> "her ayın son günü"
            her.startsWith("ay") -> "her ayın $n. günü"
            her.startsWith("gun") -> if (n == 1) "her gün" else if (n == 7) "haftada bir" else "$n günde bir"
            else -> (if (n == 1) "her saat" else "$n saatte bir") + " (sabah ${GUNDUZ.first} ile gece ${GUNDUZ.last} arası)"
        }
    }

    /** İlk çalış. [gun]: sözde geçen gün. */
    fun herIlk(her: String, gun: LocalDate?, saat: LocalTime, simdi: LocalDateTime): LocalDateTime {
        if (her.startsWith("saat")) return herSonraki(her, simdi.withMinute(0).withSecond(0).withNano(0), simdi)!!
        val bas = (if (her == "yil" || her.startsWith("gun")) gun else null) ?: simdi.toLocalDate()
        val ilk = (if (her.startsWith("ay")) ayin(bas, her.drop(2).toInt()) else bas).atTime(saat)
        return if (ilk > simdi) ilk else herSonraki(her, ilk, simdi)!!
    }

    /** [an]da çalmış bir yinelemenin [simdi]den sonraki ilk çalışı; [her] tanınmıyorsa null. */
    fun herSonraki(her: String, an: LocalDateTime, simdi: LocalDateTime): LocalDateTime? {
        val n = her.filter { it.isDigit() }.toLongOrNull() ?: 1
        if (n < 1) return null
        val saatlik = her.startsWith("saat")
        /** Uzun süre kapalı kalan telefonda geçen günler tek tek sayılmasın. */
        val gecen = maxOf(0, if (saatlik) java.time.Duration.between(an, simdi).toHours() / n else java.time.temporal.ChronoUnit.DAYS.between(an, simdi) / n)
        val sira: (Long) -> LocalDateTime = when (her.filter { it.isLetter() }) {
            "yil" -> { k -> an.plusYears(k) }
            "ay" -> { k -> ayin(an.toLocalDate().withDayOfMonth(1).plusMonths(k), n.toInt()).atTime(an.toLocalTime()) }
            "gun" -> { k -> an.plusDays((gecen + k) * n) }
            "saat" -> { k -> an.plusHours((gecen + k) * n) }
            else -> return null
        }
        return (0L..400L).asSequence().map(sira).firstOrNull { it > simdi && it > an && (!saatlik || it.hour in GUNDUZ) }
    }

    private fun ayin(ay: LocalDate, gun: Int): LocalDate = ay.withDayOfMonth(minOf(gun, ay.lengthOfMonth()))
    /** Saat başı hatırlatma gece uyandırmasın. */
    private val GUNDUZ = 9..22

    /** Saati söylenmeyen vakit: "akşama", "yarın sabah". */
    fun vakitBul(t: String): Saat? = when {
        Regex("\\bogleden sonra\\b").containsMatchIn(t) -> Saat(15, 0, true)
        Regex("\\bikindi\\w*\\b").containsMatchIn(t) -> Saat(16, 0, true)
        Regex("\\baksam\\w*\\b").containsMatchIn(t) -> Saat(19, 0, true)
        Regex("\\bsabah\\w*\\b").containsMatchIn(t) -> Saat(9, 0, true)
        Regex("\\bgece\\b").containsMatchIn(t) -> Saat(22, 0, true)
        else -> null
    }

    /** [simdi]den sonra, [gunler]den birine ve [saat]e denk gelen ilk an. */
    fun siradaki(gunler: List<DayOfWeek>, saat: LocalTime, simdi: LocalDateTime): LocalDateTime =
        (0L..7L).map { simdi.toLocalDate().plusDays(it).atTime(saat) }.first { it > simdi && it.dayOfWeek in gunler }

    /** "Yarın üçte" gece üç değildir: hangi vakit olduğu söylenmemiş 1-5 arası öğleden sonradır. */
    fun gunduz(s: Saat): Saat = if (!s.belli && s.saat in 1..5) s.copy(saat = s.saat + 12, belli = true) else s

    /** Gün ve saatten gelecekteki anı bulur. Sabah mı akşam mı belli değilse bugün için en yakın olanı, başka gün için gündüzü seçer. */
    fun an(gun: LocalDate?, saat: Saat, simdi: LocalDateTime): LocalDateTime {
        if (gun != null && gun != simdi.toLocalDate()) return gunduz(saat).let { gun.atTime(it.saat, it.dakika) }
        val g = simdi.toLocalDate()
        val ilk = g.atTime(LocalTime.of(saat.saat, saat.dakika))
        if (ilk > simdi) return ilk
        if (!saat.belli && saat.saat in 1..11 && ilk.plusHours(12) > simdi) return ilk.plusHours(12)
        if (gun != null) return ilk
        // Akşam geç saatte "ikide" bu gecedir; gündüz söylenirse yarın öğleden sonra.
        return (if (simdi.hour < 21) gunduz(saat) else saat).let { g.plusDays(1).atTime(it.saat, it.dakika) }
    }

    fun gunAdi(g: LocalDate, bugun: LocalDate): String = when (java.time.temporal.ChronoUnit.DAYS.between(bugun, g)) {
        0L -> "bugün"
        1L -> "yarın"
        in 2L..6L -> g.format(DateTimeFormatter.ofPattern("EEEE", TR)).lowercase(TR) + " günü"
        else -> g.format(DateTimeFormatter.ofPattern(if (g.year == bugun.year) "d MMMM" else "d MMMM yyyy", TR))
    }

    fun anYaz(a: LocalDateTime, bugun: LocalDate): String = gunAdi(a.toLocalDate(), bugun) + " saat " + "%d.%02d".format(a.hour, a.minute)

    /** Sözden bütünüyle atılacak zamanlar: "her ayın 15'inde", "iki günde bir", "gece yarısı". */
    private val YINELEME = Regex(
        "(?<!\\p{L})(?:(?:her\\s+)?ayın\\s+(?:son\\s+günü(?:nde)?|(?:\\p{L}+\\s+)?\\S*(?:[ıiuü]nd[ae]|\\d['’]?\\S*))|(?:her\\s+)?ay\\s+sonu(?:nda)?|(?:her\\s+)?\\S+\\s+(?:günde|saatte|haftada)\\s+bir|haftada\\s+bir|gün\\s+aşırı|" +
            "her\\s+(?:saat(?:\\s+başı)?|yıl|sene|ay)|saat\\s+başı|gece\\s+yarısı(?:nda)?)(?!\\p{L})", RegexOption.IGNORE_CASE,
    )
    private val ZAMAN_SOZU = Regex(
        "yarin\\w*|bugun|bu|hergun|sonlari|aksam\\w*|sabah\\w*|gece|ogle|ogleden|oglen|ogleyin|sonra|saat|saatte|obur|ertesi|gun|gunu|haftaya|hafta|sonu|gelecek|onumuzdeki|" +
            "bucuk\\w*|bucug\\w*|dakika\\w*|dk|saniye\\w*|yarim|ceyrek|kala|bana|beni|tini|lutfen|hatirlat\\w*|hatirlatici\\w*|kur|kurar|misin|($GUN_SOZU)$GUN_EKI|" +
            "(${AYLAR.joinToString("|")})(ta|te|da|de|in|a|e|i|u)?|ocaga|araliga|ay|yil|de|da|te|ta|diye|icin",
    )
    private val BAGLAYAN = setOf("bucuk", "gece", "kala", "dakika", "saat", "saniye", "dk", "da", "de", "ta", "te", "gun", "hafta", "ceyrek", "ocaga", "araliga") + AYLAR

    /** "Ayın 20 sinde" ve "sabahları" zamandır, hatırlatılacak şeyin adı değil. */
    private val AYIN_GUNU = Regex("(?<!\\p{L})(?:(?:her\\s+)?ayın\\s+\\d{1,2}\\s*['’]?\\s*(?:s?[iıuü]n[dt][ea])|sabahları|akşamları|geceleri|öğleleri|öğlenleri)(?!\\p{L})", RegexOption.IGNORE_CASE)

    /** "Yarın 9'da ilacımı hatırlat" -> "ilacımı": sözden zamanı ve "hatırlat"ı atar. */
    fun geriye(soz: String): String {
        val parca = YINELEME.replace(AYIN_GUNU.replace(soz, " "), " ").trim().split(Regex("[\\s,;:]+")).filter { it.isNotEmpty() }
        val sadeler = parca.map { sade(it) }
        val at = BooleanArray(parca.size)
        for (i in parca.indices.reversed()) {
            val s = sadeler[i]
            val saatEkli = s in Sayilar.SAAT_EKLI && i > 0 && (Sayilar.saatOncesi(sadeler[i - 1], s) || Sayilar.rakamla(sadeler[i - 1]).first().isDigit())
            val sayi = saatEkli || Regex("[\\d.:]+( ?\\w{1,3})?").matches(s) || Sayilar.rakamla(s).matches(Regex("\\d+( \\w{1,3})?"))
            val birSure = s == "bir" && at.getOrElse(i + 1) { false } && Regex("(saat|dakika|hafta|gun|bucuk).*").matches(sadeler[i + 1])
            at[i] = if (birSure || s == "her" && at.getOrElse(i + 1) { false } || s.startsWith("ici") && sadeler.getOrNull(i - 1) == "hafta") {
                true
            } else if (sayi) {
                val sonraki = sadeler.getOrNull(i + 1)
                val ekli = saatEkli || Regex("\\d+([.:]\\d+)? ?(de|da|te|ta|e|a|ye|ya|i|u|yi|yu)").matches(Sayilar.rakamla(s)) || Regex("\\d{1,2}[.:]\\d{2}").matches(s)
                ekli || sonraki != null && (BAGLAYAN.any { sonraki.startsWith(it) && sonraki.length <= it.length + 3 } || at[i + 1] && (sonraki in Sayilar.SAAT_EKLI || Sayilar.rakamla(sonraki).first().isDigit())) || sadeler.getOrNull(i - 1) == "saat"
            } else {
                ZAMAN_SOZU.matches(s.replace(" ", ""))
            }
        }
        return parca.filterIndexed { i, _ -> !at[i] }.joinToString(" ").trim(' ', '.', '!', '?')
    }
}
