package com.tini.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

/** Günü belli bir sınav, ödev ya da benzeri. [ad]: "matematik sınavı". */
data class OkulIsi(val gun: LocalDate, val ad: String)

/**
 * Ders programı, sınavlar ve ödevler. "Pazartesi matematik, fizik dersim var" ve "Cuma tarih sınavım var" denince
 * yazar, sorulunca söyler; sınavı ve ödevi bir akşam önceden hatırlatır.
 */
class Okul(
    /** Her satır bir ders: "1 matematik"; baştaki sayı gün, sıra derslerin sırası. */
    private val dersler: Notlar,
    /** Her satır bir iş: "2027-01-08 matematik sınavı". */
    private val takvim: Notlar,
    private val hatirlaticilar: Hatirlaticilar,
    private val simdi: () -> LocalDateTime = LocalDateTime::now,
) {
    fun program(): Map<DayOfWeek, List<String>> = dersler.oku().mapNotNull { s -> DayOfWeek.entries.find { "${it.value}" == s.substringBefore(' ') }?.let { it to s.substringAfter(' ') } }
        .groupBy({ it.first }, { it.second }).toSortedMap()

    /** Günü geçmemiş olanlar, yakından uzağa. */
    fun isler(): List<OkulIsi> = takvim.oku().mapNotNull { s ->
        try { OkulIsi(LocalDate.parse(s.substringBefore(' ')), s.substringAfter(' ')) } catch (e: java.time.DateTimeException) { null }
    }.filter { it.gun >= simdi().toLocalDate() }.sortedBy { it.gun }

    fun gunuSil(g: DayOfWeek) = dersler.yaz(dersler.oku().filterNot { it.startsWith("${g.value} ") })

    fun sil(i: OkulIsi) {
        takvim.yaz((isler() - i).map(::satir))
        hatirlaticilar.hepsi().filter { it.metin == hatirlatma(i) }.forEach { hatirlaticilar.sil(it.no) }
    }

    fun isYaz(i: OkulIsi) = "${i.ad}, ${Zaman.gunAdi(i.gun, simdi().toLocalDate())}"

    private fun satir(i: OkulIsi) = "${i.gun} ${i.ad}"
    /** "matematik sınavı" -> "yarın matematik sınavın var". */
    private fun hatirlatma(i: OkulIsi) = "yarın " + (TURLER.values.firstOrNull { i.ad.endsWith(it.eki) || i.ad.endsWith(it.ad) }?.let { i.ad.removeSuffix(it.eki).removeSuffix(it.ad) + it.senin } ?: i.ad) + " var"

    fun yap(soz: String, t: String): String? = programSor(t) ?: programYaz(soz, t) ?: isSor(t) ?: isYaz(soz, t)

    // --- ders programı ---
    private fun programSor(t: String): String? {
        val p = program()
        if (Regex("(?:benim )?ders program(?:im|imi|i|imiz)?(?: (?:ne|nasil|neler|nedir|oku|goster|soyle)\\w*)*(?: misin)?|(?:bu hafta )?(?:hangi|ne) derslerim var").matches(t)) {
            return if (p.isEmpty()) BOS else p.entries.joinToString(" ") { (g, l) -> "${gunAdi(g)}: ${l.joinToString()}." }
        }
        if (Regex("(?:benim )?ders programimi (?:sil|temizle|unut)\\w*(?: misin)?").matches(t)) {
            dersler.yaz(emptyList())
            return "Ders programını sildim."
        }
        Regex("($GUN)(?: gunu)?(?:ki)? ders(?:lerimi|leri|lerini|imi) (?:sil|temizle|unut|kaldir)\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val g = gun(m.groupValues[1]) ?: return null
            gunuSil(g)
            return "${gunAdi(g)} derslerini sildim."
        }
        val m = Regex("($GUN_SOZU)(?: gunu)?(?:ki)? $DERS_SORUSU").matchEntire(t) ?: Regex("$DERS_SORUSU ($GUN_SOZU)(?: gunu)?").matchEntire(t) ?: return null
        val soz = m.groupValues.drop(1).firstOrNull { Regex(GUN_SOZU).matches(it) } ?: return null
        val g = Zaman.gunBul(soz, simdi().toLocalDate())?.dayOfWeek ?: return null
        if (p.isEmpty()) return BOS
        val l = p[g] ?: return "${gunAdi(g)} günü dersin yok."
        val sorulan = Regex("(?:$GUN_SOZU)(?: gunu)? (.+?)(?: ders\\w*)? var mi").matchEntire(t)?.groupValues?.get(1)?.takeIf { it in DERSLER }
        if (sorulan != null) return l.firstOrNull { sade(it).startsWith(sorulan) }?.let { "Evet, $it var. Dersler: ${l.joinToString()}." } ?: "Hayır, yok. ${gunAdi(g)} dersleri: ${l.joinToString()}."
        val yer = Regex("\\b(ilk|son) ders").find(t)?.groupValues?.get(1)
        val ad = when (soz) { "bugun" -> "Bugün"; "yarin" -> "Yarın"; else -> "${gunAdi(g)} günü" }
        return if (yer != null) "$ad $yer ders ${if (yer == "ilk") l.first() else l.last()}." else "$ad ${l.size} dersin var: ${l.joinToString()}."
    }

    private fun programYaz(soz: String, t: String): String? {
        if (Regex("\\d").containsMatchIn(t) || Regex("\\b(?:mi|ne|neler|hangi|kac|degil|yok|sil)\\b").containsMatchIn(t)) return null
        val sozler = soz.trim().trimEnd('.', '!').split(Regex("\\s+"))
        val s = sozler.map(::sade)
        var i = s.indexOfFirst { it !in setOf("tini", "her", "benim", "bak", "peki", "") }
        val g = s.getOrNull(i)?.let { Regex("($GUN)(?:leri|lari)?").matchEntire(it) }?.let { gun(it.groupValues[1]) } ?: return null
        i++
        if (s.getOrNull(i) in setOf("gunu", "gunleri")) i++
        var son = s.size
        // "Pazartesi derslerim: matematik, fizik" bütün günü, "Pazartesi fizik dersim var" yalnız o dersi söyler.
        val butun = s.getOrNull(i) in setOf("derslerim", "derslerimiz", "dersler", "dersleri") || s.getOrNull(i) == "ders" && s.getOrNull(i + 1)?.startsWith("program") == true
        if (butun) {
            i += if (s[i] == "ders") 2 else 1
            if (s.last() in setOf("var", "olsun")) son--
        } else {
            if (s.last() != "var" || s.getOrNull(s.size - 2)?.let { Regex("ders(?:im|imiz|i|lerim|lerimiz|leri)").matches(it) } != true) return null
            son -= 2
        }
        if (i >= son) return null
        val yazi = sozler.subList(i, son).joinToString(" ")
        val yeni = yazi.split(Regex("\\s*[,;:]\\s*|\\s+(?:ve|ile|sonra|bir de)\\s+", RegexOption.IGNORE_CASE)).flatMap(::ayir).map { it.trim().lowercase(TR).take(40) }.filter { it.isNotEmpty() }
        val bilinen = yeni.all { sade(it) in DERSLER }
        if (yeni.isEmpty() || yeni.size > 15 || yeni.any { d -> sade(d).split(' ').let { it.size > 3 || it.any { x -> x in DERS_DEGIL } } }) return null
        if (butun && !bilinen && ':' !in soz && yeni.size < 2) return null // "Pazartesi derslerim bitti".
        val eski = if (butun) emptyList() else program()[g].orEmpty()
        val gunluk = eski + if (butun) yeni else yeni.filter { it !in eski }
        dersler.yaz(dersler.oku().filterNot { it.startsWith("${g.value} ") } + gunluk.map { "${g.value} $it" })
        return "Yazdım. ${gunAdi(g)}: ${gunluk.joinToString()}."
    }

    /** Kulak virgül koymamış olabilir: "matematik fizik beden eğitimi" hepsi bilinen derslerse ayrılır. */
    private fun ayir(s: String): List<String> {
        val w = s.trim().split(Regex("\\s+"))
        val cikan = ArrayList<String>()
        var i = 0
        while (i < w.size) {
            val n = (2 downTo 1).firstOrNull { i + it <= w.size && sade(w.subList(i, i + it).joinToString(" ")) in DERSLER } ?: return listOf(s)
            cikan += w.subList(i, i + n).joinToString(" ")
            i += n
        }
        return cikan
    }

    // --- sınav ve ödev ---
    /** Söze uyan işler; [t] "matematik sınavımı sil" ya da "tarih ödevimi bitirdim" değilse null. */
    fun silinecek(t: String): List<OkulIsi>? {
        val m = Regex("(.*?)\\b($IS)(?:im|m|imiz|miz|um|umuz)?(?:i|u|yi|yu|ni|nu)? (?:sil|iptal (?:et|oldu)|kaldir|unut|bitirdim|yaptim|bitti|oldum|teslim ettim)\\w*(?: misin)?").matchEntire(t) ?: return null
        return uyan(m.groupValues[1], m.groupValues[2]).ifEmpty { null }
    }

    private fun isSor(t: String): String? {
        val m = Regex("(.*?)\\b($IS)(ler\\w*|lar\\w*|im|m|imiz|miz|um|umuz|i|u|si|su|ina|una|ima|uma|ya|ye|a|e|mi?n?a|sina|sine|ime|ine)?(?: (.*))?").matchEntire(t) ?: return null
        val (once, tur, ek, sonra) = m.destructured
        val kac = Regex("(?:daha )?kac gun(?: (?:var|kaldi|sonra))?").matches(sonra)
        val coklu = ek.startsWith("ler") || ek.startsWith("lar")
        val sorar = kac || Regex("(?:ne zaman|hangi gun|neler|var mi)(?: \\w+)?").matches(sonra) || sonra == "var" && Regex("\\b(?:hangi|ne|baska)\\b").containsMatchIn(once) ||
            coklu && (sonra.isEmpty() || Regex("(?:ne|oku|goster|soyle|hangileri)\\w*(?: misin)?").matches(sonra))
        if (!sorar || Regex("\\b(?:onun|senin|kpss|lgs|yks|tyt|ayt|kac kisi)\\b").containsMatchIn(once)) return null
        val bugun = simdi().toLocalDate()
        val g = Zaman.gunBul(once, bugun)
        val haftaSonu = bugun.plusDays(7L - bugun.dayOfWeek.value)
        val l = uyan(once, tur).filter { (g == null || it.gun == g) && (!Regex("\\bbu hafta\\b").containsMatchIn(once) || it.gun <= haftaSonu) }
        val ad = TURLER.getValue(tur).ad
        if (l.isEmpty()) {
            if (isler().any { it.ad.contains(ad) }) return "Bildiğim böyle bir $ad yok."
            return "Bildiğim bir $ad yok. \"Cuma matematik ${TURLER.getValue(tur).senin.dropLast(1)}m var\" gibi söylersen aklımda tutar, bir akşam önceden hatırlatırım."
        }
        if (kac) return l.first().let { i -> ChronoUnit.DAYS.between(bugun, i.gun).let { n -> if (n == 0L) "Bugün: ${i.ad}!" else "$n gün var: ${isYaz(i)}." } }
        return l.take(6).joinToString("; ", postfix = ".") { isYaz(it) }.replaceFirstChar { it.titlecase(TR) }
    }

    private fun uyan(once: String, tur: String): List<OkulIsi> {
        val kok = tur
        val ders = once.split(' ').filter { it.isNotEmpty() && it !in SORU_SOZU && !Regex("(?:$GUN)(?:ye|ya|yi)?").matches(it) }
        return isler().filter { i -> sade(i.ad).let { a -> kok in a && ders.all { d -> a.split(' ').any { x -> x == d || d.length >= 4 && x.startsWith(d.take(d.length - 1)) } } } }
    }

    private fun isYaz(soz: String, t: String): String? {
        if (Regex("\\b(?:mi|ne|neden|hangi|kac|nasil|keske|eger|degil|yok|gecti|kotu|iyi|sen|senin|onun)\\b").containsMatchIn(t)) return null
        val bugun = simdi().toLocalDate()
        val gun = Zaman.gunBul(t, bugun) ?: return null
        // "Cuma matematik sınavım var", "tarih ödevim yarına", "cuma günü matematik sınavı var".
        val kalan = Zaman.geriye(soz).split(Regex("\\s+")).filter { it.isNotEmpty() && sade(it) !in setOf("benim", "bir", "bizim", "") }
        val s = kalan.map(::sade)
        val var_ = s.lastOrNull() in setOf("var", "olacak", "olacagim", "olucam")
        val yer = if (var_) s.size - 2 else s.lastIndex
        val m = Regex("($IS)(im|m|imiz|miz|um|umuz|i|u|si|su)?").matchEntire(s.getOrNull(yer) ?: return null) ?: return null
        val benim = m.groupValues[2].let { it.isNotEmpty() && it.last() in "mz" }
        if (!var_ && !benim || yer > 4) return null
        val tur = TURLER.getValue(m.groupValues[1])
        val ders = kalan.subList(0, yer).joinToString(" ").trim(' ', ',').lowercase(TR)
        if (ders.split(' ').any { sade(it) in DERS_DEGIL }) return null
        val yeni = OkulIsi(gun, if (ders.isEmpty()) tur.ad else "$ders ${tur.eki}")
        if (yeni in isler()) return "Bunu zaten biliyorum: ${isYaz(yeni)}."
        takvim.yaz((isler() + yeni).map(::satir))
        val an = gun.minusDays(1).atTime(18, 0)
        val son = if (m.groupValues[1] in setOf("odev", "proje", "sunum")) "Kolay gelsin!" else "Başarılar!"
        if (an <= simdi()) return "Yazdım: ${isYaz(yeni)}. $son"
        val duyulur = hatirlaticilar.ekle(an, hatirlatma(yeni))
        return "Yazdım: ${isYaz(yeni)}. Bir gün önce akşam altıda hatırlatırım. $son" + if (duyulur) "" else Eller.BILDIRIM_YOK
    }

    private fun gun(s: String): DayOfWeek? = Zaman.GUNLER[s]
    private fun gunAdi(g: DayOfWeek) = g.getDisplayName(TextStyle.FULL, TR)

    private companion object {
        const val GUN = "pazartesi|sali|carsamba|persembe|cumartesi|cuma|pazar"
        const val DERS_ADI = "sosyal bilgiler|gorsel sanatlar|turk edebiyati|inkilap tarihi|fen bilimleri|beden egitimi|din kulturu|bilgisayar|istatistik|matematik|ingilizce|" +
            "fransizca|psikoloji|sosyoloji|rehberlik|teknoloji|geometri|biyoloji|edebiyat|cografya|inkilap|almanca|felsefe|bilisim|kodlama|ekonomi|turkce|sosyal|" +
            "arapca|mantik|saglik|fizik|kimya|tarih|beden|resim|muzik|hukuk|spor|fen|din"
        const val GUN_SOZU = "bugun|yarin|obur gun|$GUN"
        const val DERS_SORUSU = "(?:(?:$DERS_ADI)(?: ders\\w*)? var mi|(?:hangi|ne|kac|ilk|son) ders\\w*(?: var| ne| hangisi| neler)?|ders\\w*(?: ne| neler| var mi| nedir| hangileri| soyle\\w*)|dersler\\w*)"
        const val IS = "sinav|yazili|sozlu|odev|proje|sunum|quiz|vize|final|deneme"
        class Tur(val ad: String, /** "matematik sınavı". */ val eki: String, val senin: String)
        val TURLER = mapOf(
            "sinav" to Tur("sınav", "sınavı", "sınavın"), "yazili" to Tur("yazılı", "yazılısı", "yazılın"), "sozlu" to Tur("sözlü", "sözlüsü", "sözlün"), "odev" to Tur("ödev", "ödevi", "ödevin"),
            "proje" to Tur("proje", "projesi", "projen"), "sunum" to Tur("sunum", "sunumu", "sunumun"), "quiz" to Tur("quiz", "quizi", "quizin"), "vize" to Tur("vize", "vizesi", "vizen"),
            "final" to Tur("final", "finali", "finalin"), "deneme" to Tur("deneme", "denemesi", "denemen"),
        )
        const val BOS = "Ders programını bilmiyorum. \"Pazartesi derslerim: matematik, fizik, tarih\" gibi gün gün söyle, aklımda tutayım."
        val DERSLER = DERS_ADI.split('|').toSet()
        val DERS_DEGIL = setOf("cok", "zor", "kolay", "hic", "bos", "az", "bitti", "basliyor", "iptal", "guzel", "sikici", "icin", "gibi", "ama", "cunku", "diye", "var", "onemli", "buyuk", "ozel", "ders", "dersim", "dersi")
        val SORU_SOZU = setOf("bu", "hafta", "benim", "hangi", "ne", "baska", "yarin", "yarinki", "bugun", "gunu", "gun", "obur", "haftaya", "su", "o", "bir", "tini", "sonraki", "ilk", "en", "yakin", "gelecek", "butun", "tum")
    }
}
