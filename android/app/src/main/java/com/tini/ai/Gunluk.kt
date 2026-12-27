package com.tini.ai

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/** Söylenen harcamalar, okunan sayfalar ve içilen su. Dosyada satır satır: "2026-12-24 para -50 market". */
class Gunluk(private val dosya: Notlar, private val simdi: () -> LocalDateTime = LocalDateTime::now) {
    data class Kayit(val gun: LocalDate, val tur: String, val miktar: BigDecimal, val ne: String)

    fun hepsi(): List<Kayit> = dosya.oku().mapNotNull { s ->
        SATIR.matchEntire(s)?.destructured?.let { (g, t, m, n) -> try { Kayit(LocalDate.parse(g), t, BigDecimal(m), n.trim()) } catch (e: RuntimeException) { null } }
    }

    private fun ekle(tur: String, miktar: BigDecimal, ne: String = "", gun: LocalDate = simdi().toLocalDate()) =
        dosya.yaz((dosya.oku() + "$gun $tur ${miktar.toPlainString()} $ne".trim()).takeLast(EN_COK))

    fun sil(tur: String) = dosya.yaz(dosya.oku().filterNot { SATIR.matchEntire(it)?.groupValues?.get(2) == tur })

    /** Tür adı ve kısa özeti; Ayarlar'da görünür. */
    fun ozetler(): List<Triple<String, String, String>> = hepsi().groupBy { it.tur }.map { (t, l) ->
        when (t) {
            "para" -> Triple(t, "Cüzdan", "${l.size} kayıt, kalan ${para(l.toplam())}")
            "sayfa" -> Triple(t, "Okuma", "${yaz(l.toplam())} sayfa")
            else -> Triple(t, "Su", "${yaz(l.toplam())} bardak")
        }
    }

    private fun List<Kayit>.toplam(): BigDecimal = fold(BigDecimal.ZERO) { a, k -> a + k.miktar }
    private fun yaz(b: BigDecimal) = b.stripTrailingZeros().toPlainString().replace('.', ',')
    private fun para(b: BigDecimal) = "${yaz(b)} lira"

    /** "bu ay", "bu hafta", "dun", "toplam"; söylenmezse [yoksa]. */
    private fun ara(t: String, yoksa: String): Pair<String, ClosedRange<LocalDate>> {
        val b = simdi().toLocalDate()
        return when (Regex("\\b(bu ay|bu hafta|bugun|dun|toplam(?:da)?|gecen ay)\\b").find(t)?.value ?: yoksa) {
            "bu ay" -> "Bu ay" to b.withDayOfMonth(1)..b
            "gecen ay" -> "Geçen ay" to b.minusMonths(1).withDayOfMonth(1)..b.withDayOfMonth(1).minusDays(1)
            "bu hafta" -> "Bu hafta" to b.minusDays(b.dayOfWeek.value - 1L)..b
            "bugun" -> "Bugün" to b..b
            "dun" -> "Dün" to b.minusDays(1)..b.minusDays(1)
            else -> "Toplam" to LocalDate.MIN..b
        }
    }

    fun yap(soz: String, t: String): String? = if (t.split(' ').size > 9) null else cuzdan(soz, Sayilar.rakamla(t)) ?: okuma(Sayilar.rakamla(t)) ?: su(Sayilar.rakamla(t))

    private fun cuzdan(soz: String, t: String): String? {
        val gun = simdi().toLocalDate().let { if (Regex("\\bdun\\b").containsMatchIn(t)) it.minusDays(1) else it }
        Regex("(?:(?:bugun|dun|az once|simdi) )*(?:(.{2,30}?) )?$PARA(?: (.{2,30}?))? (?:harcadim|verdim|odedim)").matchEntire(t)?.let { m ->
            val (once, m1, sonra) = m.destructured
            val ad = (once.ifEmpty { sonra }).trim()
            if (Regex("\\b(?:borc|kim|mi|ne|kac|her|gunde|ayda)\\w*").containsMatchIn(ad)) return null
            // "markete" → "market": özgün yazılışı sözden alınır.
            val ne = ad.split(' ').filter { it !in setOf("bugun", "dun", "icin", "az", "once", "ya", "ye", "a", "e") }.lastOrNull()?.let { a -> soz.split(Regex("[\\s'’]+")).firstOrNull { sade(it) == a } ?: a }?.lowercase(TR)?.let(::yalin).orEmpty()
            val miktar = BigDecimal(m1.replace(',', '.'))
            if (miktar.signum() == 0) return null
            ekle("para", -miktar, ne, gun)
            val (ad2, aralik) = ara("bu ay", "bu ay")
            val harcanan = hepsi().filter { it.tur == "para" && it.miktar.signum() < 0 && it.gun in aralik }.toplam().negate()
            return "Yazdım: ${para(miktar)}${if (ne.isEmpty()) "" else ", $ne"}. $ad2 ${para(harcanan)} harcadın.${kalan()}"
        }
        (Regex("(?:bu (?:hafta|ay)(?:ki)? )?(?:harcligim|param|cebimde|cuzdanimda) $PARA(?: (?:var|oldu))?").matchEntire(t) ?: Regex("$PARA (?:harclik|para) (?:aldim|geldi|verdiler|verdi)").matchEntire(t) ?: Regex("(?:harclik )(?:olarak )?$PARA aldim").matchEntire(t))?.let { m ->
            val miktar = BigDecimal(m.groupValues[1].replace(',', '.'))
            if (Regex("(?:param|cebimde|cuzdanimda).*").matches(t)) {
                // Elindeki parayı söylüyor: kalan o olsun.
                ekle("para", miktar - hepsi().filter { it.tur == "para" }.toplam(), "düzeltme")
                return "Tamam, cüzdanında ${para(miktar)} var. \"Markete 50 lira harcadım\" dersen düşerim."
            }
            ekle("para", miktar, "harçlık", gun)
            return "Yazdım: ${para(miktar)} harçlık.${kalan()}"
        }
        val l = hepsi().filter { it.tur == "para" }
        if (Regex("(?:ne kadar|kac) (?:param|lira(?:m)?) (?:kaldi|var)|(?:kalan )?param (?:ne kadar|kac)(?: kaldi)?|cuzdanim(?:da)?(?: (?:ne kadar|kac lira))?(?: (?:var|kaldi))?").matches(t)) {
            return if (l.isEmpty()) "Paranı bilmiyorum. \"Harçlığım 500 lira\" dersen harcadıkça düşerim." else "Kalan ${para(l.toplam())}."
        }
        if (Regex("(?:bugun |dun |bu hafta |bu ay |gecen ay |toplam(?:da)? )?(?:(?:toplam )?(?:ne kadar|kac lira|kac para) (?:para )?harcadim|harcamalarim(?: (?:ne|neler|ne kadar|goster|soyle))?|nereye harcadim)(?: (?:bugun|bu ay|bu hafta))?").matches(t)) {
            val (ad, aralik) = ara(t, "bu ay")
            val h = l.filter { it.miktar.signum() < 0 && it.gun in aralik }
            if (h.isEmpty()) return "$ad yazdığım bir harcama yok. \"Markete 50 lira harcadım\" gibi söyle."
            val neler = h.groupBy { it.ne.ifEmpty { "diğer" } }.map { (n, x) -> n to x.toplam().negate() }.sortedByDescending { it.second }
            return "$ad ${para(h.toplam().negate())} harcadın" + if (neler.size > 1 || neler[0].first != "diğer") ": ${neler.take(6).joinToString { (n, x) -> "$n ${yaz(x)}" }}." else "."
        }
        if (Regex("(?:son harcamami|son harcamayi) (?:sil|geri al)\\w*").matches(t)) {
            val son = l.lastOrNull { it.miktar.signum() < 0 } ?: return "Yazdığım bir harcama yok."
            val satirlar = dosya.oku()
            val i = satirlar.indexOfLast { it == "${son.gun} para ${son.miktar.toPlainString()} ${son.ne}".trim() }
            dosya.yaz(satirlar.filterIndexed { k, _ -> k != i })
            return "Sildim: ${para(son.miktar.negate())}${if (son.ne.isEmpty()) "" else ", ${son.ne}"}.${kalan()}"
        }
        if (Regex("(?:harcamalarimi|cuzdanimi|butun harcamalarimi) (?:sil|temizle|sifirla)\\w*").matches(t)) { sil("para"); return "Cüzdan kayıtlarını sildim." }
        return null
    }

    private fun kalan(): String = hepsi().filter { it.tur == "para" }.let { l -> if (l.none { it.miktar.signum() > 0 }) "" else " Kalan ${para(l.toplam())}." }

    private fun okuma(t: String): String? {
        val gun = simdi().toLocalDate().let { if (t.startsWith("dun ")) it.minusDays(1) else it }
        (Regex("(?:(?:bugun|dun|kitap|kitabimi|kitaptan) )*(\\d{1,4}) sayfa (?:kitap |roman )?okudum").matchEntire(t) ?: Regex("(?:(?:bugun|dun) )?kitap okudum (\\d{1,4}) sayfa").matchEntire(t))?.let { m ->
            ekle("sayfa", BigDecimal(m.groupValues[1]), gun = gun)
            val (_, hafta) = ara("bu hafta", "bu hafta")
            return "Aferin, yazdım! Bu hafta ${yaz(hepsi().filter { it.tur == "sayfa" && it.gun in hafta }.toplam())} sayfa oldu."
        }
        if (!Regex("(?:bugun |dun |bu hafta |bu ay |toplam(?:da)? )?(?:toplam )?(?:kac|ne kadar) (?:sayfa )?(?:kitap )?okudum(?: (?:bugun|bu hafta|bu ay))?").matches(t)) return null
        val (ad, aralik) = ara(t, "bu hafta")
        val n = hepsi().filter { it.tur == "sayfa" && it.gun in aralik }.toplam()
        return if (n.signum() == 0) "$ad yazdığım bir okuma yok. \"20 sayfa okudum\" gibi söyle." else "$ad ${yaz(n)} sayfa okudun."
    }

    private fun su(t: String): String? {
        Regex("(?:bugun )?(?:(?:(\\d{1,2}|bir) bardak )?su ictim|(\\d{1,2}) bardak daha (?:su )?ictim)").matchEntire(t)?.let { m ->
            ekle("su", BigDecimal(m.groupValues.drop(1).firstOrNull { it.toIntOrNull() != null } ?: "1"))
            return "Afiyet olsun! Bugün ${yaz(bugunSu())} bardak oldu."
        }
        if (!Regex("(?:bugun )?(?:kac bardak|ne kadar) su ictim(?: bugun)?").matches(t)) return null
        val n = bugunSu()
        return if (n.signum() == 0) "Bugün yazdığım su yok. Her bardakta \"su içtim\" de, sayarım." else "Bugün ${yaz(n)} bardak su içtin."
    }

    private fun bugunSu() = simdi().toLocalDate().let { b -> hepsi().filter { it.tur == "su" && it.gun == b }.toplam() }

    /** "markete" → "market", "yemeğe" → "yemek", "kantine" → "kantin". Bilinmeyen söz olduğu gibi kalır. */
    private fun yalin(s: String): String = BILINEN.firstOrNull { b -> sade(s) == sade(b) || Regex("${sade(b).let { if (it.last() == 'k') it.dropLast(1) + "[kg]" else it }}[yn]?[ea]").matches(sade(s)) } ?: s

    companion object {
        private const val EN_COK = 1000
        val SATIR = Regex("(\\d{4}-\\d{2}-\\d{2}) (para|sayfa|su) (-?\\d{1,9}(?:\\.\\d{1,2})?)( .{1,40})?")
        private const val PARA = "(\\d{1,7}(?:[.,]\\d{1,2})?) ?(?:tl|lira\\w*)(?: (?:yi|i|ya|a))?"
        private val BILINEN = "market yemek kantin otobüs dolmuş taksi yol kitap kırtasiye oyun kahve çay sinema kıyafet ayakkabı simit tost döner berber eczane hediye telefon internet fatura benzin okul defter kalem tatlı çikolata dondurma su meyve ekmek".split(' ')
    }
}
