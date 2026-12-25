package com.tini.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/** Söylenen zamanı anlar: "yarın dokuzda", "akşam sekiz buçukta", "cuma günü", "15 ocakta". Girdi [sade] ve [Sayilar.rakamla]'dan geçmiştir. */
object Zaman {
    private val GUNLER = mapOf(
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
        Regex("\\b(\\d{1,2}) hafta sonra").find(t)?.let { return bugun.plusWeeks(it.groupValues[1].toLong()) }
        Regex("\\b(\\d{1,2}) (${AYLAR.joinToString("|")})\\w*").find(t)?.let { m ->
            val ay = AYLAR.indexOf(m.groupValues[2]) + 1
            return try {
                LocalDate.of(bugun.year, ay, m.groupValues[1].toInt()).let { if (it < bugun) it.plusYears(1) else it }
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
        Regex("\\bhafta ici\\w*\\b").containsMatchIn(t) -> DayOfWeek.entries.take(5)
        Regex("\\b(her gun|her sabah|her aksam|her gece|hergun)\\b").containsMatchIn(t) -> DayOfWeek.entries
        Regex("\\bhafta sonlari\\b|\\bher hafta sonu\\b").containsMatchIn(t) -> listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        else -> Regex("\\bher ($GUN_SOZU)\\b|\\b($GUN_SOZU)(?:leri|lari)\\b").findAll(t).map { m -> GUNLER.getValue(m.groupValues.drop(1).first { it.isNotEmpty() }) }.distinct().toList()
    }

    /** Gün ve saatten gelecekteki anı bulur. Sabah mı akşam mı belli değilse en yakın olanı seçer. */
    fun an(gun: LocalDate?, saat: Saat, simdi: LocalDateTime): LocalDateTime {
        val g = gun ?: simdi.toLocalDate()
        val ilk = g.atTime(LocalTime.of(saat.saat, saat.dakika))
        if (ilk > simdi) return ilk
        if (!saat.belli && saat.saat in 1..11 && ilk.plusHours(12) > simdi) return ilk.plusHours(12)
        return if (gun == null) ilk.plusDays(1) else ilk
    }

    fun gunAdi(g: LocalDate, bugun: LocalDate): String = when (java.time.temporal.ChronoUnit.DAYS.between(bugun, g)) {
        0L -> "bugün"
        1L -> "yarın"
        in 2L..6L -> g.format(DateTimeFormatter.ofPattern("EEEE", TR)).lowercase(TR) + " günü"
        else -> g.format(DateTimeFormatter.ofPattern(if (g.year == bugun.year) "d MMMM" else "d MMMM yyyy", TR))
    }

    fun anYaz(a: LocalDateTime, bugun: LocalDate): String = gunAdi(a.toLocalDate(), bugun) + " saat " + "%d.%02d".format(a.hour, a.minute)

    private val ZAMAN_SOZU = Regex(
        "yarin\\w*|bugun|bu|aksam\\w*|sabah\\w*|gece|ogle|ogleden|oglen|ogleyin|sonra|saat|saatte|obur|ertesi|gun|gunu|haftaya|hafta|sonu|gelecek|onumuzdeki|" +
            "bucuk\\w*|bucug\\w*|dakika\\w*|dk|saniye\\w*|yarim|ceyrek|kala|bana|beni|tini|lutfen|hatirlat\\w*|hatirlatici\\w*|kur|kurar|misin|($GUN_SOZU)$GUN_EKI|" +
            "(${AYLAR.joinToString("|")})(ta|te|da|de|in|a|e)?|de|da|te|ta|diye|icin",
    )
    private val BAGLAYAN = setOf("bucuk", "gece", "kala", "dakika", "saat", "saniye", "dk", "da", "de", "ta", "te", "gun", "hafta", "ceyrek") + AYLAR

    /** "Yarın 9'da ilacımı hatırlat" -> "ilacımı": sözden zamanı ve "hatırlat"ı atar. */
    fun geriye(soz: String): String {
        val parca = soz.trim().split(Regex("[\\s,;:]+")).filter { it.isNotEmpty() }
        val sadeler = parca.map { sade(it) }
        val at = BooleanArray(parca.size)
        for (i in parca.indices.reversed()) {
            val s = sadeler[i]
            val saatEkli = s in Sayilar.SAAT_EKLI && i > 0 && (sadeler[i - 1] in Sayilar.SAAT_ONCE || Sayilar.rakamla(sadeler[i - 1]).first().isDigit())
            val sayi = saatEkli || Regex("[\\d.:]+( ?\\w{1,3})?").matches(s) || Sayilar.rakamla(s).matches(Regex("\\d+( \\w{1,3})?"))
            val birSure = s == "bir" && at.getOrElse(i + 1) { false } && Regex("(saat|dakika|hafta|gun|bucuk).*").matches(sadeler[i + 1])
            at[i] = if (birSure) {
                true
            } else if (sayi) {
                val sonraki = sadeler.getOrNull(i + 1)
                val ekli = saatEkli || Regex("\\d+([.:]\\d+)? (de|da|te|ta|e|a|ye|ya|i|u|yi|yu)").matches(Sayilar.rakamla(s)) || Regex("\\d{1,2}[.:]\\d{2}").matches(s)
                ekli || sonraki != null && (BAGLAYAN.any { sonraki.startsWith(it) && sonraki.length <= it.length + 3 } || at[i + 1] && (sonraki in Sayilar.SAAT_EKLI || Sayilar.rakamla(sonraki).first().isDigit())) || sadeler.getOrNull(i - 1) == "saat"
            } else {
                ZAMAN_SOZU.matches(s.replace(" ", ""))
            }
        }
        return parca.filterIndexed { i, _ -> !at[i] }.joinToString(" ").trim(' ', '.', '!', '?')
    }
}
