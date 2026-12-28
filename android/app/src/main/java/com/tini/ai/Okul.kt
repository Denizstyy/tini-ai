package com.tini.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

/** Günü belli bir sınav, ödev, randevu ya da doğum günü. [ad]: "matematik sınavı". [yillik]: her yıl yinelenir, [gun] sıradakidir. */
data class OkulIsi(val gun: LocalDate, val ad: String, val saat: LocalTime? = null, val yillik: Boolean = false)

/**
 * Ders programı, sınavlar, ödevler, randevular ve doğum günleri. "Pazartesi matematik, fizik dersim var" ve "Cuma tarih
 * sınavım var" denince yazar, sorulunca söyler; sınavı ve ödevi bir akşam, saati belli randevuyu bir saat önceden hatırlatır.
 */
class Okul(
    /** Her satır bir ders: "1 matematik"; baştaki sayı gün, sıra derslerin sırası. */
    internal val dersler: Notlar,
    /** Her satır bir iş: "2027-01-08 matematik sınavı", "2027-01-08T14:30 dişçi", her yıl yinelenen "0000-03-05 annemin doğum günü". */
    internal val takvim: Notlar,
    private val hatirlaticilar: Hatirlaticilar,
    private val simdi: () -> LocalDateTime = LocalDateTime::now,
) {
    fun program(): Map<DayOfWeek, List<String>> = dersler.oku().mapNotNull { s -> DayOfWeek.entries.find { "${it.value}" == s.substringBefore(' ') }?.let { it to s.substringAfter(' ') } }
        .groupBy({ it.first }, { it.second }).toSortedMap()

    /** Günü geçmemiş olanlar, yakından uzağa. */
    fun isler(): List<OkulIsi> = takvim.oku().mapNotNull { s ->
        val (z, ad) = s.substringBefore(' ') to s.substringAfter(' ')
        try {
            val g = LocalDate.parse(z.substringBefore('T'))
            if (g.year > 0) OkulIsi(g, ad, z.substringAfter('T', "").ifEmpty { null }?.let(LocalTime::parse)) else OkulIsi(siradakiYil(g), ad, yillik = true)
        } catch (e: java.time.DateTimeException) { null }
    }.filter { it.gun >= simdi().toLocalDate() }.sortedWith(compareBy({ it.gun }, { it.saat }))

    fun gunuSil(g: DayOfWeek) = dersler.yaz(dersler.oku().filterNot { it.startsWith("${g.value} ") })

    fun sil(i: OkulIsi) {
        takvim.yaz((isler() - i).map(::satir))
        hatirlaticilar.hepsi().filter { it.metin in hatirlatmalar(i) }.forEach { hatirlaticilar.sil(it.no) }
    }

    fun isYaz(i: OkulIsi) = "${i.ad}, ${neZaman(i)}"
    fun neZaman(i: OkulIsi) = Zaman.gunAdi(i.gun, simdi().toLocalDate()) + (i.saat?.let { " saat " + saatYaz(it) } ?: "")
    private fun saatYaz(s: LocalTime) = "%d.%02d".format(s.hour, s.minute)

    /** Artık yıl olan 0 yılındaki günün sıradakisi; 29 Şubat artık olmayan yılda 28'inde. */
    private fun siradakiYil(g: LocalDate): LocalDate = simdi().toLocalDate().let { b -> g.withYear(b.year).let { if (it < b) g.withYear(b.year + 1) else it } }

    private fun satir(i: OkulIsi) = (if (i.yillik) "%04d-%02d-%02d".format(0, i.gun.monthValue, i.gun.dayOfMonth) else "${i.gun}") + (i.saat?.let { "T$it" } ?: "") + " ${i.ad}"
    /** "matematik sınavı" -> "yarın matematik sınavın var". */
    private fun hatirlatma(i: OkulIsi, once: String = "yarın") = if (i.yillik) "bugün ${i.ad}" else "$once " + (TURLER.values.firstOrNull { i.ad.endsWith(it.eki) || i.ad.endsWith(it.ad) }?.let { i.ad.removeSuffix(it.eki).removeSuffix(it.ad) + it.senin } ?: i.ad) + " var"

    private fun hatirlatmalar(i: OkulIsi) = setOf(hatirlatma(i), hatirlatma(i, BIR_SAAT))

    fun yap(soz: String, t: String): String? = takvimeYaz(soz, t) ?: dersEkle(soz, t) ?: ertelendi(t) ?: canta(t) ?: neCalisayim(t) ?: okulVarMi(t) ?: dersNe(t) ?: simdikiDers(t) ?: dersSaati(t) ?: gundem(t) ?: dogumGunu(soz, t) ?: programSor(t) ?: programYaz(soz, t) ?: isSor(t) ?: odevYaz(soz, t) ?: isYaz(soz, t) ?: odevBitti(t)

    fun dersMi(t: String) = t in DERSLER

    /** "Matematik sınavım 8 ocağa ertelendi", "fizik ödevi cumaya alındı": günü değişir, hatırlatması da. */
    private fun ertelendi(t: String): String? {
        val m = Regex("(.*?)\\b($IS)(?:imiz|miz|im|m|umuz|um|i|u|si|su|ni|nu)*(?: gunu| tarihi)? ?(.*?) ?(?:ertelendi|ertele(?:r misin)?|(?:al|cek|tasi)(?:ir misin|ar misin)?|degistir(?:ir misin)?|ertelediler|ertelenmis|alindi|aldilar|alinmis|cekildi|kaydi|degisti)").matchEntire(t) ?: return null
        val (ne, tur, gunSozu) = m.destructured
        if (tur !in OKUL) return null
        val bugun = simdi().toLocalDate()
        // "Cumaki sınav pazartesiye alındı": önceki gün eskisi, sonraki yenisidir.
        val eski = Zaman.gunBul(ne, bugun)
        val sozler = ne.split(' ').filter { s -> s.isNotEmpty() && Zaman.gunBul(s.removeSuffix("ki"), bugun) == null }.joinToString(" ")
        val l = uyan(sozler, tur).filter { eski == null || gunSozu.isEmpty() || it.gun == eski }
        if (l.isEmpty()) return null
        if (l.size > 1) return "Hangisi? ${l.take(4).joinToString("; ", transform = ::isYaz)}. Adıyla söyle: \"${l[0].ad.substringBefore(' ')} ${TURLER.getValue(tur).ad}ım cumaya ertelendi\" gibi."
        val yeni = Zaman.gunBul(gunSozu, bugun) ?: eski?.takeIf { gunSozu.isEmpty() } ?: return "Hangi güne? \"${l[0].ad} 8 ocağa ertelendi\" gibi söylersen değiştiririm."
        if (yeni == l[0].gun) return "Bunu zaten biliyorum: ${isYaz(l[0])}."
        sil(l[0])
        return "Değiştirdim. " + yaz(yeni, l[0].ad, l[0].saat, okul = true).removePrefix("Yazdım: ").replaceFirstChar { it.titlecase(TR) }
    }

    /** "Çantama ne koyayım", "yarın hangi kitapları götüreyim": sıradaki okul gününün dersleri ve teslimleri. */
    private fun canta(t: String): String? {
        val m = Regex("(?:($GUN_SOZU) )?(?:(?:okul )?cantam(?:a|i|da)? (?:(?:ne|neler|hangi \\w+) (?:koy|al|ol|hazirla|gerek|lazim)\\w*|hazirla\\w*)(?: (?:lazim|gerek|misin|bana yardim et))?|(?:okula )?hangi (?:kitap|defter)\\w* (?:getir|gotur|al|koy|lazim|gerek)\\w*(?: lazim| gerek)?|(?:okula )?ne(?:ler)? (?:gotur|getir)\\w*(?: lazim| gerek)?)").matchEntire(t) ?: return null
        if (program().isEmpty()) return BOS
        val z = simdi()
        val bugun = z.toLocalDate()
        val g = m.groupValues[1].ifEmpty { null }?.let { Zaman.gunBul(it, bugun) }
            ?: (0L..13L).map { bugun.plusDays(if (z.hour >= 9) it + 1 else it) }.firstOrNull { it.dayOfWeek in program() && OkulTatili.resmi(it) == null } ?: return null
        val ad = Zaman.gunAdi(g, bugun).replaceFirstChar { it.titlecase(TR) }
        val l = program()[g.dayOfWeek]?.takeIf { OkulTatili.resmi(g) == null } ?: return "$ad dersin yok, çantan boş kalabilir."
        val ek = l.mapNotNull { d -> sade(d).let { s -> if (s.startsWith("beden") || s == "spor") "eşofmanını" else if (s.startsWith("resim") || s.startsWith("gorsel")) "resim malzemelerini" else if (s.startsWith("muzik")) "çalgını" else null } }.distinct()
        val teslim = isler().filter { it.gun == g && !it.yillik }
        return "$ad derslerin: ${l.distinct().joinToString()}. Bunların kitap ve defterlerini${if (ek.isEmpty()) "" else ", " + ek.joinToString()} ve kalem kutunu koy." + if (teslim.isEmpty()) "" else " Unutma: ${teslim.joinToString { it.ad }}."
    }

    /** "Bugün ne çalışsam", "çalışma programı yap": önce yarına yetişecekler, sonra yaklaşan sınavlar, sonra yarının dersleri. */
    private fun neCalisayim(t: String): String? {
        if (!Regex("(?:bana )?(?:bugun |simdi |bu aksam |yarin icin |yarina )?(?:(?:ne|neye|hangi (?:ders|konu)\\w*) (?:calis(?:sam|ayim|mali\\w*|acagim|mam (?:lazim|gerek\\w*)))(?: iyi olur)?|(?:bana )?(?:bir )?(?:ders )?calisma (?:program|plan)\\w* (?:yap|hazirla|cikar|olustur|oner)\\w*(?: misin)?)(?: bugun| simdi)?").matches(t)) return null
        val bugun = simdi().toLocalDate()
        val yarin = bugun.plusDays(1)
        val isler = isler().filter { i -> !i.yillik && i.gun <= bugun.plusDays(21) && OKUL.any { sade(TURLER.getValue(it).ad) in sade(i.ad) } }
        val dersler = program()[yarin.dayOfWeek]?.takeIf { OkulTatili.resmi(yarin) == null }.orEmpty().distinct()
        if (isler.isEmpty() && dersler.isEmpty()) return "Yaklaşan bir sınavını ya da ödevini bilmiyorum. \"Cuma matematik sınavım var\" gibi söylersen sana göre sıraya koyarım."
        val sinav = isler.filter { i -> listOf("sınav", "yazılı", "sözlü", "quiz", "vize", "final", "deneme").any { it in i.ad } }
        val acil = isler.filter { it.gun <= yarin }
        val adim = ArrayList<String>()
        acil.filter { it !in sinav }.forEach { adim += "${it.ad} (${Zaman.gunAdi(it.gun, bugun)})" }
        sinav.take(3).forEach { i ->
            val n = ChronoUnit.DAYS.between(bugun, i.gun)
            adim += "${i.ad} için " + if (n <= 1) "genel tekrar, sınav ${Zaman.gunAdi(i.gun, bugun)}" else "${if (n <= 4) 50 else 25} dakika, $n gün var"
        }
        isler.filter { it !in sinav && it !in acil }.take(2).forEach { adim += "${it.ad} için 25 dakika, ${ChronoUnit.DAYS.between(bugun, it.gun)} gün var" }
        if (dersler.isNotEmpty()) adim += "yarınki derslere kısa bir göz atma: ${dersler.joinToString()}"
        return "Ben olsam şu sırayla giderdim. " + adim.mapIndexed { n, a -> "${n + 1}) $a." }.joinToString(" ") + " \"Pomodoro başlat\" dersen süreyi ben tutarım."
    }

    /** Zihne sorulan okul sorusunun yanında gider: "yarınki sınavıma nasıl çalışayım" neye çalışılacağı bilinmeden cevaplanamaz. */
    fun zihne(t: String): String? {
        if (!Regex("\\b(?:sinav\\w*|yazili\\w*|odev\\w*|calis(?:ayim|sam|mali\\w*|mam|ma (?:program|plan)\\w*|acag\\w*))\\b").containsMatchIn(t)) return null
        val yarin = simdi().toLocalDate().plusDays(1)
        return isler().filter { !it.yillik && it.gun <= yarin.plusDays(20) }.take(5).joinToString("; ", transform = ::isYaz).ifEmpty { null }
    }

    /** "Yarın ne var?", "bugünkü programım", "bu hafta ne var": dersler, işler ve hatırlatıcılar bir arada. */
    private fun gundem(t: String): String? {
        if (Regex("(?:benim )?(?:yapacaklarim|yapmam gerekenler|yapilacaklarim)(?: (?:ne|neler|nedir))?").matches(t)) return gundem("bugun ne var")
        val m = Regex("(bu hafta|hafta sonu|haftaya|gelecek hafta|onumuzdeki hafta|$GUN_SOZU)(?: gunu)?(?: ?k[iu])? (?:(?:benim )?(?:programim|planim|islerim|ajandam)\\w*(?: (?:ne|neler|nedir|nasil))?|(?:ne|neler) (?:var|yapacagim|yapacagiz|yapmam lazim|yapmaliyim)|(?:bir )?(?:isim|planim|programim) var mi)").matchEntire(t) ?: return null
        val bugun = simdi().toLocalDate()
        val pazar = bugun.plusDays(7L - bugun.dayOfWeek.value)
        val (g, son, hafta) = when (m.groupValues[1]) {
            "bu hafta" -> Triple(bugun, pazar, "Bu hafta")
            "hafta sonu" -> Triple(maxOf(bugun, pazar.minusDays(1)), pazar, "Hafta sonu")
            "haftaya", "gelecek hafta", "onumuzdeki hafta" -> Triple(pazar.plusDays(1), pazar.plusDays(7), "Gelecek hafta")
            else -> (Zaman.gunBul(m.groupValues[1], bugun) ?: return null).let { Triple(it, it, null) }
        }
        val l = gunluk(g, son)
        val ad = hafta ?: Zaman.gunAdi(g, bugun).replaceFirstChar { it.titlecase(TR) }
        return if (l.isEmpty()) "$ad için bana söylediğin bir şey yok." else "$ad: ${l.joinToString("; ")}."
    }

    /** [g] ile [son] arasında ne var; tek günse o günün dersleri de. */
    private fun gunluk(g: LocalDate, son: LocalDate = g): List<String> {
        val bugun = simdi().toLocalDate()
        val hafta = son > g
        val isler = isler().filter { it.gun in g..son }
        val benimkiler = isler().flatMap(::hatirlatmalar)
        val hatirlatmalar = hatirlaticilar.hepsi().filter { it.metin !in benimkiler && it.metin !in DERLENMEZ }.mapNotNull { h ->
            when {
                h.zaman.toLocalDate() in g..son -> h.zaman
                !hafta && g.dayOfWeek in h.tekrar && h.zaman.toLocalDate() <= g -> g.atTime(h.zaman.toLocalTime())
                else -> null
            }?.let { it to h.metin }
        }.sortedBy { it.first }
        val tatil = OkulTatili.resmi(g)
        val dersler = if (hafta || tatil != null) emptyList() else program()[g.dayOfWeek].orEmpty()
        return listOfNotNull(tatil?.takeIf { !hafta }?.let { "resmî tatil: $it" }, dersler.takeIf { it.isNotEmpty() }?.let { "${it.size} ders: ${it.joinToString()}" + (dersArasi(g.dayOfWeek)?.let { (a, b) -> " (${saatYaz(a)}-${saatYaz(b)})" } ?: "") }) +
            isler.map { if (hafta) isYaz(it) else it.ad + (it.saat?.let { s -> " saat " + saatYaz(s) } ?: "") } +
            hatirlatmalar.take(5).map { (z, metin) -> (if (hafta) Zaman.anYaz(z, bugun) else "saat " + saatYaz(z.toLocalTime())) + " hatırlatma: $metin" }
    }

    /** Günün özeti: akşam altıdan sonra yarınki, öncesinde bugünkü gün. */
    fun ozet(): Pair<LocalDate, List<String>> = simdi().let { z -> z.toLocalDate().plusDays(if (z.hour >= 18) 1 else 0) }.let { it to gunluk(it) }

    /** O günün özeti, "Yarın: 2 ders: …"; boşsa null. */
    fun gunYaz(g: LocalDate): String? = gunluk(g).ifEmpty { null }?.let { Zaman.gunAdi(g, simdi().toLocalDate()).replaceFirstChar { h -> h.titlecase(TR) } + ": ${it.joinToString("; ")}." }

    /** Her gün kendiliğinden gelen özetin metni; boş günde null. */
    fun ozetYaz(): String? = gunYaz(ozet().first)

    /** "Yarın okul var mı", "cuma tatil mi". */
    private fun okulVarMi(t: String): String? {
        val m = Regex("($GUN_SOZU|$TARIH)(?: gunu|da|de|ta|te)? (?:okul (?:var|yok) mu?i?|okula (?:gidecek miyim|gidiyor muyum)|(?:okul(?:lar)? )?tatil mi|ders var mi)|(?:okul var mi) ($GUN_SOZU)").matchEntire(t) ?: return null
        val bugun = simdi().toLocalDate()
        val g = Zaman.gunBul(m.groupValues[1].ifEmpty { m.groupValues[2] }, bugun) ?: return null
        val ad = Zaman.gunAdi(g, bugun).replaceFirstChar { it.titlecase(TR) }
        OkulTatili.resmi(g)?.let { return "$ad okul yok, resmî tatil: $it." }
        val l = program()[g.dayOfWeek]
        val not = OkulTatili.meb(g)?.let { " Millî Eğitim okullarında $it var." }.orEmpty()
        return when {
            l != null -> "${if ("tatil" in t) "Hayır. " else ""}$ad ${l.size} dersin var: ${l.joinToString()}.$not"
            OkulTatili.haftaSonu(g) -> "$ad ${gunAdi(g.dayOfWeek).lowercase(TR)}, okul yok."
            not.isNotEmpty() -> "$ad okul yok:${not.lowercase(TR)}".replace("millî eğitim", "Millî Eğitim")
            program().isNotEmpty() -> "$ad için bana söylediğin bir ders yok."
            else -> "$ad resmî tatil değil, okul var görünüyor. Ders programını söylersen derslerini de söylerim."
        }
    }

    /** "İlk dersim ne", "Tarih dersim hangi gün", "Teneffüs ne zaman". */
    private fun dersNe(t: String): String? {
        Regex("(?:bugun )?(ilk|son) ders(?:im|imiz)?(?: (?:ne|hangisi|hangi ders|nedir))").matchEntire(t)?.let { m ->
            if (program().isEmpty()) return BOS
            val l = program()[simdi().dayOfWeek] ?: return "Bugün dersin yok."
            return "Bugün ${m.groupValues[1]} dersin ${if (m.groupValues[1] == "ilk") l.first() else l.last()}."
        }
        // "Çarşamba 3. ders ne", "yarın ikinci dersim hangisi".
        Regex("(?:($GUN_SOZU)(?: gunu)? )?(?:(\\d{1,2})|($SIRA))(?: ?inci| ?nci| ?uncu)? ders(?:im|imiz|i)?(?: (?:ne|hangisi|hangi ders|nedir))").matchEntire(t)?.let { m ->
            if (program().isEmpty()) return BOS
            val bugun = simdi().toLocalDate()
            val g = if (m.groupValues[1].isEmpty()) bugun else Zaman.gunBul(m.groupValues[1], bugun) ?: return null
            val ad = Zaman.gunAdi(g, bugun).replaceFirstChar { it.titlecase(TR) }
            val l = program()[g.dayOfWeek] ?: return "$ad dersin yok."
            val n = m.groupValues[2].toIntOrNull() ?: (SIRA.split('|').indexOf(m.groupValues[3]) + 1)
            return if (n in 1..l.size) "$ad $n. dersin ${l[n - 1]}." else "$ad ${l.size} dersin var: ${l.joinToString()}."
        }
        Regex("(?:haftada (?:kac (?:saat|ders|kere|kez) )(\\w+(?: \\w+){0,3}?)|(\\w+(?: \\w+){0,3}?) (?:dersi )?haftada kac (?:saat|ders|kere|kez))(?: ders\\w*)?(?: (?:var|goruyoruz|aliyoruz|isliyoruz))?").matchEntire(t)?.let { m ->
            val d = m.groupValues.drop(1).first { it.isNotEmpty() }.takeIf { it in DERSLER } ?: return null
            if (program().isEmpty()) return BOS
            val n = program().values.sumOf { l -> l.count { sade(it).startsWith(d) } }
            return if (n == 0) "Ders programında böyle bir ders yok." else "Haftada $n saat var: " + program().mapNotNull { (g, l) -> l.count { sade(it).startsWith(d) }.takeIf { it > 0 }?.let { "${gunAdi(g)} $it" } }.joinToString() + "."
        }
        Regex("(?:haftanin |benim )?en (bos|dolu|yogun|rahat|kisa|uzun) (?:okul )?gun(?:um|umuz|u)?(?: (?:hangisi|hangi gun|ne|ne zaman))?|(?:haftanin |benim )?hangi gun(?:um|umuz)? (?:daha |en )?(bos|dolu|yogun|rahat)").matchEntire(t)?.let { m ->
            if (program().isEmpty()) return BOS
            val az = m.groupValues.drop(1).first { it.isNotEmpty() } in setOf("bos", "rahat", "kisa")
            val n = program().values.map { it.size }.let { if (az) it.min() else it.max() }
            return "Ders programına göre en ${if (az) "az" else "çok"} dersin ${program().filter { it.value.size == n }.keys.joinToString(transform = ::gunAdi)} günü: $n ders."
        }
        Regex("(\\w+(?: \\w+){0,3}?)(?: ders(?:im|imiz|i)?)? (?:ne zaman|hangi gun(?:ler|leri)?|ne gunu)(?: var)?").matchEntire(t)?.takeIf { it.groupValues[1] in DERSLER }?.let { m ->
            val d = m.groupValues[1]
            if (program().isEmpty()) return BOS
            val g = program().filter { (_, l) -> l.any { sade(it).startsWith(d) } }.keys
            return if (g.isEmpty()) "Ders programında böyle bir ders yok." else "${g.joinToString(transform = ::gunAdi)} günü var."
        }
        Regex("(dun|bugun) (?:hangi|ne) ders\\w* (?:vardi|gorduk|isledik|yaptik)").matchEntire(t)?.let { m ->
            if (program().isEmpty()) return BOS
            val l = program()[simdi().toLocalDate().minusDays(if (m.groupValues[1] == "dun") 1 else 0).dayOfWeek]
            val gun = if (m.groupValues[1] == "dun") "Dün" else "Bugün"
            return if (l == null) "$gun dersin yoktu." else "$gun ${l.size} dersin vardı: ${l.joinToString()}."
        }
        if (Regex("(?:okulun|derslerin) bitmesine (?:daha )?(?:kac (?:saat|dakika)|ne kadar) (?:var|kaldi)|okul(?:un)? (?:bitimine|cikisina) (?:kac (?:saat|dakika)|ne kadar) (?:var|kaldi)").matches(t)) {
            if (program().isEmpty()) return BOS
            if (saatler() == null) return SAAT_BOS
            val (bas, son) = dersArasi(simdi().dayOfWeek) ?: return "Bugün dersin yok."
            val an = simdi().toLocalTime()
            return if (an >= son) "Bugünkü derslerin bitti." else "Son ders saat ${saatYaz(son)} olunca biter, ${Zaman.sureYaz(ChronoUnit.MINUTES.between(an, son).toInt() * 60)} var." + if (an < bas) " Daha başlamadı bile." else ""
        }
        if (Regex("(?:ogle arasi|ogle teneffusu|ogle tatili)(?:miz)?(?: (?:ne zaman|kacta|saat kacta))?(?: bas\\w*)?").matches(t)) {
            val s = saatler() ?: return SAAT_BOS
            val i = s.bas.indices.drop(1).filter { ChronoUnit.MINUTES.between(s.bas[it - 1].plusMinutes(s.sure), s.bas[it]) >= 25 }.firstOrNull() ?: return "Söylediğin ders saatlerinde uzun bir ara göremiyorum."
            return "Öğle arası ${saatYaz(s.bas[i - 1].plusMinutes(s.sure))} ile ${saatYaz(s.bas[i])} arasında."
        }
        if (!Regex("(?:teneffus|zil)(?:e)? (?:ne zaman|kacta|kaca|kac dakika (?:var|kaldi)|ne kadar (?:var|kaldi))(?: (?:cal\\w*|bas\\w*))?|(?:ders|zil) ne zaman (?:bitiyor|bitecek|caliyor|calacak)|dersin bitmesine (?:kac dakika|ne kadar) (?:var|kaldi)").matches(t)) return null
        if (program().isEmpty()) return BOS
        val l = program()[simdi().dayOfWeek] ?: return "Bugün dersin yok."
        val s = saatler() ?: return SAAT_BOS
        val an = simdi().toLocalTime()
        val bitis = s.bas.take(l.size).map { it.plusMinutes(s.sure) }
        val i = s.bas.take(l.size).indices.firstOrNull { an >= s.bas[it] && an < bitis[it] } ?: return simdikiDers("sonraki ders")
        return "Bu ders saat ${saatYaz(bitis[i])} olunca biter, ${ChronoUnit.MINUTES.between(an, bitis[i])} dakika var."
    }

    private fun simdikiDers(t: String): String? {
        Regex("(?:(bugun|yarin) )?(.{3,20}?) (?:dersi(?:m|miz)? )?kacinci ders(?:te|im|imiz)?(?: (?:bugun|yarin))?").matchEntire(t)?.let { m ->
            val g = simdi().toLocalDate().plusDays(if ("yarin" in t) 1 else 0).dayOfWeek
            val l = program()[g] ?: return if (sade(m.groupValues[2]) in DERSLER) "${gunAdi(g)} günü dersin yok." else null
            val yer = l.indices.filter { sade(l[it]).startsWith(m.groupValues[2].removeSuffix(" dersi")) }
            if (yer.isEmpty()) return if (sade(m.groupValues[2]) in DERSLER) "${gunAdi(g)} günü bu dersin yok." else null
            return "${l[yer[0]].replaceFirstChar { it.titlecase(TR) }} ${yer.joinToString(" ve ") { "${it + 1}." }} ders."
        }
        if (Regex("(?:bugun )?(?:daha )?kac ders(?:im)? (?:daha )?(?:kaldi|var daha)").matches(t)) {
            if (program().isEmpty()) return BOS
            val l = program()[simdi().dayOfWeek] ?: return "Bugün dersin yok."
            val s = saatler() ?: return SAAT_BOS
            val kalan = (0 until minOf(l.size, s.bas.size)).filter { s.bas[it] > simdi().toLocalTime() }.map { l[it] }
            return if (kalan.isEmpty()) "Bugün başka dersin yok." else "${kalan.size} dersin kaldı: ${kalan.joinToString()}."
        }
        if (!Regex("(?:(?:simdi(?:ki)?|su an|siradaki|sonraki|bir sonraki) )+(?:hangi |ne )?ders\\w*(?: (?:ne|var|hangisi|nedir))*|hangi ders(?: var|teyiz|teyim)?|dersim ne|hangi derse gir\\w*").matches(t)) return null
        val l = program()[simdi().dayOfWeek] ?: return if (program().isEmpty()) BOS else "Bugün dersin yok."
        val s = saatler() ?: return "Ders saatlerini bilmiyorum ama bugünkü dersler sırayla: ${l.joinToString()}. \"Ders saatlerim 8.30, 9.20, 10.10\" gibi söylersen aklımda tutarım."
        val an = simdi().toLocalTime()
        val n = minOf(l.size, s.bas.size)
        val simdiki = (0 until n).firstOrNull { an >= s.bas[it] && an < s.bas[it].plusMinutes(s.sure) }
        val sonraki = (0 until n).firstOrNull { s.bas[it] > an }
        val sonra = sonraki?.let { "Sıradaki ${it + 1}. ders: ${l[it]}, saat ${saatYaz(s.bas[it])}." } ?: "Sonra başka dersin yok."
        return when {
            simdiki != null && !Regex("\\b(?:siradaki|sonraki)\\b").containsMatchIn(t) -> "Şimdi ${simdiki + 1}. ders: ${l[simdiki]}, saat ${saatYaz(s.bas[simdiki].plusMinutes(s.sure))} olunca biter. $sonra"
            simdiki == null && sonraki == null -> "Bugünkü derslerin bitti."
            simdiki == null && sonraki != 0 -> "Şu an ders yok. $sonra"
            else -> sonra
        }
    }

    /** Derslerin başladığı saatler ve bir dersin kaç dakika sürdüğü; dosyada "0 40 08:30 09:20". */
    private class Saatler(val sure: Long, val bas: List<LocalTime>)
    private fun saatler(): Saatler? = dersler.oku().firstOrNull { it.startsWith("0 ") }?.split(' ')?.let { p ->
        try { Saatler(p[1].toLong(), p.drop(2).map(LocalTime::parse)).takeIf { it.bas.isNotEmpty() } } catch (e: RuntimeException) { null }
    }
    fun saatleriSil() = dersler.yaz(dersler.oku().filterNot { it.startsWith("0 ") })
    fun saatYazisi(): String? = saatler()?.let { s -> s.bas.joinToString { saatYaz(it) } + " (${s.sure} dakika)" }

    /** O günkü derslerin başlangıcı ve bitişi. */
    private fun dersArasi(g: DayOfWeek): Pair<LocalTime, LocalTime>? {
        val s = saatler() ?: return null
        val n = program()[g]?.size ?: return null
        return s.bas[0] to s.bas[minOf(n, s.bas.size) - 1].plusMinutes(s.sure)
    }

    /** "Ders saatlerim 8.30, 9.20, 10.10", "Derslerim 8.30'da başlıyor, ders 40 dakika, teneffüs 10 dakika", "Yarın okul kaçta bitiyor?". */
    private fun dersSaati(t: String): String? {
        if (Regex("ders saatlerimi (?:sil|unut|temizle)\\w*(?: misin)?").matches(t)) { saatleriSil(); return "Ders saatlerini sildim." }
        if (Regex("(?:(?:$GUN_SOZU) )?ilk ders(?:im)? (?:saat )?kacta").matches(t)) return dersSaati("$t basliyor")
        Regex("(?:($GUN_SOZU) )?(?:sabah )?(?:kacta|saat kacta) (?:kalk|uyan)(?:mali|sam|ayim|mam lazim|mam gerek)\\w*").matchEntire(t)?.let { m ->
            val yarin = simdi().toLocalDate().plusDays(1)
            val g = if (m.groupValues[1].isEmpty()) yarin else Zaman.gunBul(m.groupValues[1], simdi().toLocalDate()) ?: return null
            if (program().isEmpty() || saatler() == null) return "Ders saatlerini bilirsem söylerim: \"Ders saatlerim 8.30, 9.20, 10.10\" gibi yaz."
            val bas = dersArasi(g.dayOfWeek)?.first ?: return "${gunAdi(g.dayOfWeek)} günü dersin yok, uykunu al."
            val kalk = bas.minusMinutes(75)
            return "İlk ders saat ${saatYaz(bas)}. Hazırlanmak ve yol için 1 saat 15 dakika ayırırsan ${saatYaz(kalk)} uygun. \"${if (g == yarin) "Yarın" else gunAdi(g.dayOfWeek)} ${saatYaz(kalk)} alarm kur\" de, kurayım."
        }
        if (Regex("ders saatlerim(?: (?:ne|neler|nedir|kac\\w*))?").matches(t)) return saatYazisi()?.let { "Ders saatlerin: $it." } ?: SAAT_BOS
        Regex("(?:($GUN_SOZU) )?(?:okul(?:um)?|ders(?:ler|lerim|im)?|son ders(?:im)?|ilk ders(?:im)?) (?:saat )?(?:kacta|ne zaman) (basli|biti|bitecek|baslayacak)\\w*(?: ($GUN_SOZU))?|(?:($GUN_SOZU) )?(?:okuldan )?kacta (cik|bit)\\w*").matchEntire(t)?.let { m ->
            val (g1, f1, g3, g2, f2) = m.destructured
            if (g1.isNotEmpty() && g3.isNotEmpty()) return null
            if (g1.isEmpty() && f1.isEmpty() && "okul" !in t) return null
            val g = Zaman.gunBul((g1.ifEmpty { g3 } + g2).ifEmpty { "bugun" }, simdi().toLocalDate())?.dayOfWeek ?: return null
            if (program().isEmpty()) return BOS
            if (saatler() == null) return SAAT_BOS
            val (bas, son) = dersArasi(g) ?: return "${gunAdi(g)} günü dersin yok."
            return if (f1.startsWith("basl")) "${gunAdi(g)} günü ilk ders saat ${saatYaz(bas)}." else if (f1.isNotEmpty() || f2.isNotEmpty()) "${gunAdi(g)} günü son ders saat ${saatYaz(son)} olunca biter." else null
        }
        if (Regex("\\b(?:mi|ne|neden|kac\\w*|yarin|bugun|$GUN)\\b").containsMatchIn(t)) return null
        val sure = (Regex("\\bders\\w* (\\d{2,3}) d(?:akika|k)").find(t) ?: Regex("\\b(\\d{2,3}) d(?:akika|k)\\w* ders").find(t))?.groupValues?.get(1)?.toLong()
        val saatSozu = Regex("\\b(\\d{1,2})[.:](\\d{2})\\b").findAll(t).mapNotNull { m -> val (s, d) = m.destructured; if (s.toInt() < 24 && d.toInt() < 60) LocalTime.of(s.toInt(), d.toInt()) else null }.toList()
        val bas = when {
            Regex("ders saatlerim\\b.*").matches(t) && saatSozu.size >= 2 -> saatSozu.map { if (it < saatSozu[0] && it.hour < 7) it.plusHours(12) else it }
            Regex("(?:benim |her gun )*(?:okulum?|derslerim|dersler)\\b.*\\bbasl(?:iyor|ar)\\b.*").matches(t) -> {
                val ilk = Zaman.saatBul(t.substringBefore("basl"), kesin = true)?.let { LocalTime.of(it.saat, it.dakika) } ?: return null
                val ara = Regex("\\b(?:teneffus|ara|mola)\\w* (\\d{1,2})").find(t)?.groupValues?.get(1)?.toLong() ?: 10
                (0L until 10L).map { ilk.plusMinutes(it * ((sure ?: 40) + ara)) }.takeWhile { it >= ilk }
            }
            else -> return null
        }
        if (bas.size > 16 || bas != bas.sorted()) return "Bu saatleri anlayamadım. \"Ders saatlerim 8.30, 9.20, 10.10\" gibi sırayla söyle."
        val kac = sure ?: if (saatSozu.size >= 2 && "saatlerim" in t) minOf(40, ChronoUnit.MINUTES.between(bas[0], bas[1])) else 40
        saatleriSil()
        dersler.yaz(dersler.oku() + "0 $kac ${bas.joinToString(" ")}")
        return "Yazdım. Dersler ${bas.take(8).joinToString { saatYaz(it) }}${if (bas.size > 8) " diye gidiyor" else ""}; her ders $kac dakika." +
            if ("saatlerim" in t) "" else " Öğle arası varsa ya da farklıysa saatleri tek tek söyle: \"Ders saatlerim 8.30, 9.20, 10.10\"."
    }

    /** "Takvime ekle: yarın saat 5'te dişçi", "cuma halı saha takvime ekle". Bilinmeyen bir iş de yazılır. */
    private fun takvimeYaz(soz: String, t: String): String? {
        Regex("(?:takvim|ajanda)(?:den|dan|imden|mdan) (.+?) (?:sil|cikar|kaldir)\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val aranan = m.groupValues[1].split(' ')
            val l = isler().filter { i -> sade(i.ad).split(' ').let { a -> aranan.all { s -> a.any { it == s || it.commonPrefixWith(s).length.let { n -> n >= 4 && n >= it.length - 1 } } } } }
            if (l.size != 1) return if (l.isEmpty()) "Takviminde böyle bir şey bulamadım." else "Birkaç tane var: ${l.joinToString("; ", transform = ::isYaz)}. Adını tam söyle."
            sil(l[0])
            return "Sildim: ${isYaz(l[0])}."
        }
        val yer = "(?:takvim(?:e|ime|ine)|ajanda(?:ya|ma|na))"
        val fiil = "(?:ekle|yaz|not et|kaydet)\\p{L}*(?:\\s+m[ıi]s[ıi]n)?"
        val ne = (Regex("^$yer\\s+(?:şunu\\s+)?$fiil[\\s:,]+(.+)$", RegexOption.IGNORE_CASE).find(soz.trim()) ?: Regex("^$yer\\s*[:,]?\\s+(.+?)\\s+$fiil$", RegexOption.IGNORE_CASE).find(soz.trim().trimEnd('.', '!'))
            ?: Regex("^(.+?)\\s+$yer\\s+$fiil$", RegexOption.IGNORE_CASE).find(soz.trim().trimEnd('.', '!')))?.groupValues?.get(1)?.trim()?.trimEnd('.', '!') ?: return null
        val s = Sayilar.rakamla(sade(ne))
        val sozu = if (s.endsWith(" var")) ne else "$ne var"
        isYaz(sozu, Sayilar.rakamla(sade(sozu)), zorla = true)?.let { return it }
        val gun = Zaman.gunBul(s, simdi().toLocalDate()) ?: if (Zaman.saatBul(s, kesin = true) != null) simdi().toLocalDate() else return "Hangi gün olduğunu söylemedin. \"Takvime ekle: cuma saat beşte halı saha\" gibi söyle."
        val ad = Zaman.geriye(ne).trim(' ', ',', ':').take(80)
        if (ad.isEmpty()) return "Ne yazacağımı söylemedin. \"Takvime ekle: cuma saat beşte halı saha\" gibi söyle."
        return yaz(gun, ad, saati(s), okul = false)
    }

    // --- doğum günü ---
    private fun dogumGunu(soz: String, t: String): String? {
        val m = Regex("(.*?)\\bdogum gun(?:u|um|umu|une|ume|lerini|leri)?\\b ?(.*)").matchEntire(t) ?: return null
        val (once, sonra) = m.destructured
        if (Regex("\\bhatirlat").containsMatchIn(t)) return null
        val bilinen = isler().filter { it.yillik }
        Regex("(bugun|yarin) (?:kimin )?dogum gun(?:u|un)?(?: (?:kimin|olan var mi|var mi|kimlerin))?").matchEntire(t)?.takeIf { Regex("\\b(?:kim\\w*|var mi)\\b").containsMatchIn(t) }?.let { x ->
            val g = simdi().toLocalDate().plusDays(if (x.groupValues[1] == "yarin") 1 else 0)
            val l = bilinen.filter { it.gun == g }
            return if (l.isEmpty()) "Bana söylediğin doğum günlerinden ${if (x.groupValues[1] == "yarin") "yarına" else "bugüne"} denk gelen yok." else l.joinToString(" ve ") { it.ad }.replaceFirstChar { it.titlecase(TR) } + "!"
        }
        if (Regex("(?:(?:daha )?kac gun(?: (?:var|kaldi))?|ne zaman(?:di|ydi)?|hangi gun|ayin kaci|neler|kimin)").matches(sonra) || "gunleri" in t && sonra.isEmpty() || Regex("(?:kimlerin|kimin) dogum gunu (?:var|yakin\\w*|yaklasiyor)").matches(t)) {
            val kim = once.split(' ').filter { it.isNotEmpty() && it !in SORU_SOZU && it !in setOf("dogum", "yaklasan", "kimin", "kimlerin") }
            val uyan = bilinen.filter { i -> val a = sade(i.ad).split(' '); if (kim.isEmpty() && "gunum" in t) i.ad.startsWith("senin ") else kim.all { k -> a.any { it == k || it.length >= 4 && k.length >= 4 && it.take(4) == k.take(4) } } }
            if (uyan.isNotEmpty()) return uyan.take(5).joinToString("; ", postfix = ".") { i -> "${i.ad} ${Zaman.gunAdi(i.gun, simdi().toLocalDate())}, " + ChronoUnit.DAYS.between(simdi().toLocalDate(), i.gun).let { if (it == 0L) "bugün" else "$it gün var" } }.replaceFirstChar { it.titlecase(TR) }
            return if ("gunleri" in t || "gunum" in t || Regex("\\b(?:annem|babam|abim|ablam|kardesim|dedem|ninem|anneannem|babaannem|halam|teyzem|dayim|amcam|\\w+(?:im|um)in)\\w*").containsMatchIn(once) || kim.isNotEmpty() && kim.size <= 2 && Regex("\\w+ (?:nin|nun|in|un)").matches(once.trim())) "Bilmiyorum. \"Annemin doğum günü 5 Mart\" gibi söylersen aklımda tutar, o gün hatırlatırım." else null
        }
        // "Annemin doğum günü 5 mart", "5 martta annemin doğum günü var", "doğum günüm 12 mayıs".
        if (Regex("\\b(?:mi|ne|neden|kac|kutla\\w*|icin|hediye\\w*|yaz|ciz\\w*|19\\d\\d|20\\d\\d)\\b").containsMatchIn(t) || !Regex("(?:.* )?(?:$TARIH|yarin)\\w*(?: .*)?").matches(t)) return null
        val sozler = soz.trim().trimEnd('.', '!').split(Regex("\\s+"))
        val yer = sozler.indexOfFirst { sade(it) == "dogum" }
        if (!Regex("(?:$TARIH|yarin)?\\w*(?: ?(?:da|de|ta|te))?(?: var)?").matches(sonra)) return null
        val kim = sozler.take(yer).filterNot { s -> sade(s).let { it.any(Char::isDigit) || Regex("(?:$AY)\\w*|tini|benim|bugun|yarin|").matches(it.substringBefore(' ')) } }.joinToString(" ").trim(' ', ',')
        if (kim.split(' ').size > 3) return null
        val gun = Zaman.gunBul(t, simdi().toLocalDate()) ?: return null
        val yeni = OkulIsi(gun, (if (kim.isEmpty()) "senin doğum günün" else "$kim doğum günü").take(80), yillik = true)
        bilinen.filter { it.ad == yeni.ad }.forEach(::sil)
        takvim.yaz((isler() + yeni).map(::satir))
        val ilk = gun.atTime(9, 0).let { if (it > simdi()) it else it.plusYears(1) }
        val duyulur = hatirlaticilar.ekle(ilk, hatirlatma(yeni), her = "yil")
        return "Yazdım: ${yeni.ad} ${gun.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", TR))}. Her yıl o sabah hatırlatırım." + if (duyulur) "" else Eller.BILDIRIM_YOK
    }

    // --- ders programı ---
    private fun programSor(t: String): String? {
        val p = program()
        if (Regex("(?:benim )?(?:ders program(?:im|imi|i|imiz)?|programim(?:i)?(?= (?:goster|oku|soyle)))(?: (?:ne|nasil|neler|nedir|oku|goster|soyle)\\w*)*(?: misin)?|(?:bu hafta )?(?:hangi|ne) derslerim var").matches(t)) {
            return if (p.isEmpty()) BOS else p.entries.joinToString(" ") { (g, l) -> "${gunAdi(g)}: ${l.joinToString()}." }
        }
        if (Regex("(?:sana )?(?:ders programimi|derslerimi) (?:yaz|gir|ekle|kaydet|soyle)\\w*(?: istiyorum| misin)?|ders program(?:i|imi)? (?:nasil )?(?:yaz|gir|ekle)\\w*").matches(t)) return "Gün gün söyle: \"Pazartesi matematik, fizik, tarih\", sonra \"Salı kimya, biyoloji\". Bitince \"ders programım\" dersen hepsini okurum."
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

    /** "Salı günü ilk ders matematik ekle", "cumaya fizik ekle". */
    private fun dersEkle(soz: String, t: String): String? {
        val m = Regex("($GUN)(?:ye|ya|e|a|yi)?(?: gunu(?:ne)?)?(?: (?:(ilk|son)|(?:(\\d{1,2})|($SIRA))(?: ?inci| ?nci| ?uncu)?) ders(?:e|i|im|ime)?)? ($DERS_ADI)(?: ders(?:i|ini|im))? (?:ekle|yaz|koy|olsun)\\w*(?: misin)?").matchEntire(t) ?: return null
        val g = gun(m.groupValues[1]) ?: return null
        val n = m.groupValues[5].split(' ').size
        val sozler = soz.trim().trimEnd('.', '!').split(Regex("[\\s,:]+"))
        val i = (0..sozler.size - n).firstOrNull { sade(sozler.subList(it, it + n).joinToString(" ")) == m.groupValues[5] } ?: return null
        val ders = sozler.subList(i, i + n).joinToString(" ").lowercase(TR)
        val l = program()[g].orEmpty().toMutableList()
        val sira = m.groupValues[3].toIntOrNull() ?: SIRA.split('|').indexOf(m.groupValues[4]).takeIf { it >= 0 && m.groupValues[4].isNotEmpty() }?.plus(1)
        val yer = if (m.groupValues[2] == "ilk") 0 else sira?.minus(1)?.coerceIn(0, l.size) ?: l.size
        if (l.size >= 15) return "${gunAdi(g)} günü zaten ${l.size} ders var."
        l.add(yer, ders)
        dersler.yaz(dersler.oku().filterNot { it.startsWith("${g.value} ") } + l.map { "${g.value} $it" })
        return "Yazdım. ${gunAdi(g)}: ${l.joinToString()}."
    }

    private fun programYaz(soz: String, t: String): String? {
        // "Pazartesi 1. ders matematik 2. ders fizik" sayılmış derslerdir.
        val sirali = Regex("(?i)(?<![\\p{L}\\d])\\d{1,2}[.]?\\s*ders(?:im|i)?\\s*[:=-]?\\s*(?=\\p{L})")
        if (sirali.findAll(soz).count() >= 2) return sirali.split(soz.trim().trimEnd('.', '!')).map { it.trim().trimEnd(',', ';') }.let { p -> if (sade(p[0]).removeSuffix(" gunu") !in Zaman.GUNLER || p.drop(1).any { it.isEmpty() || it.split(' ').size > 3 }) null else programYaz("${p[0]} derslerim: ${p.drop(1).joinToString()}", sade("${p[0]} derslerim ${p.drop(1).joinToString()}")) }
        if (Regex("\\d").containsMatchIn(t) || Regex("\\b(?:mi|ne|neler|hangi|kac|degil|yok|sil)\\b").containsMatchIn(t)) return null
        val sozler = soz.trim().trimEnd('.', '!').split(Regex("\\s+"))
        val s = sozler.map(::sade)
        var i = s.indexOfFirst { it !in setOf("tini", "her", "benim", "bak", "peki", "") }
        val g = s.getOrNull(i)?.let { Regex("($GUN)(?:leri|lari)?").matchEntire(it) }?.let { gun(it.groupValues[1]) } ?: return null
        i++
        if (s.getOrNull(i) in setOf("gunu", "gunleri")) i++
        if (s.getOrNull(i) in setOf("de", "da")) i++
        var son = s.size
        // "Pazartesi derslerim: matematik, fizik" bütün günü, "Pazartesi fizik dersim var" yalnız o dersi söyler.
        // "Salı kimya biyoloji": yalnız ders adları sayılmışsa bütün günü.
        val yalniz = Regex("$DERS_ADI").let { ad -> s.drop(i).filter { it != "ve" }.joinToString(" ").let { y -> Regex("(?:(?:$DERS_ADI)(?: |$)){2,10}").matches(y) && ad.findAll(y).count() >= 2 } }
        val butun = yalniz || s.getOrNull(i) in setOf("derslerim", "derslerimiz", "dersler", "dersleri") || s.getOrNull(i) == "ders" && s.getOrNull(i + 1)?.startsWith("program") == true
        if (yalniz) Unit else if (butun) {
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
        val m = Regex("(.*?)\\b($IS)(?:im|m|imiz|miz|um|umuz|in|un)?(?:i|u|yi|yu|ni|nu)? (?:sil|iptal (?:et|oldu)|kaldir|unut|bitirdim|yaptim|bitti|oldum|teslim ettim)\\w*(?: misin)?").matchEntire(t) ?: return null
        return uyan(m.groupValues[1], m.groupValues[2]).ifEmpty { null }
    }

    private fun isSor(t: String): String? {
        Regex("(?:benim )?(?:en yakin|ilk|siradaki|bir sonraki|sonraki) ($IS)(?:im|m|imiz)?(?: (?:ne zaman|ne|hangisi|nedir|hangi gun))?").matchEntire(t)?.let { m ->
            if (m.groupValues[1] !in OKUL) return null
            return uyan("", m.groupValues[1]).minByOrNull { it.gun }?.let { i -> "En yakını ${isYaz(i)}. ${ChronoUnit.DAYS.between(simdi().toLocalDate(), i.gun)} gün var." } ?: isSor("${m.groupValues[1]}larim")
        }
        Regex("(?:daha )?kac (gun|hafta) (?:var|kaldi) (.*\\b(?:$IS)\\w*)").matchEntire(t)?.let { return isSor("${it.groupValues[2]} kac ${it.groupValues[1]} kaldi") }
        Regex("(?:benim |onumde |daha |toplam |su an )*kac(?: tane)? ($IS)(?:im|m)(?: daha)? (?:var|kaldi)").matchEntire(t)?.takeIf { it.groupValues[1] in OKUL }?.let { x ->
            val l = uyan("", x.groupValues[1])
            return if (l.isEmpty()) isSor("${x.groupValues[1]}${if (x.groupValues[1].last { it in "aeiou" } in "aou" && x.groupValues[1] != "sunum") "larim" else "lerim"}") else "${l.size} tane: ${l.take(8).joinToString("; ", transform = ::isYaz)}."
        }
        val m = Regex("(.*?)\\b($IS)(ler\\w*|lar\\w*|im|m|imiz|miz|um|umuz|i|u|si|su|ina|una|ima|uma|ya|ye|a|e|mi?n?a|sina|sine|ime|ine)?(?: (.*))?").matchEntire(t) ?: return null
        val (once, tur, ek, sonra) = m.destructured
        val kac = Regex("(?:daha )?kac (?:gun|hafta)(?: (?:var|kaldi|sonra))?|ne kadar (?:var|kaldi)").matches(sonra)
        val coklu = ek.startsWith("ler") || ek.startsWith("lar")
        val sorar = kac || Regex("(?:ne zaman|hangi gun|neler|var mi)(?: \\w+)?").matches(sonra) || sonra == "var" && Regex("\\b(?:hangi|ne|baska)\\b").containsMatchIn(once) ||
            coklu && (sonra.isEmpty() || Regex("(?:ne|oku|goster|soyle|hangileri)\\w*(?: misin)?").matches(sonra))
        if (tur !in OKUL && !ek.trimEnd('u', 'z', 'i').endsWith("m")) return null // "Galatasaray maçı ne zaman" internete sorulur.
        if (!sorar || Regex("\\b(?:onun|senin|universite\\w*|kpss|lgs|yks|tyt|ayt|kac kisi)\\b").containsMatchIn(once)) return null
        val bugun = simdi().toLocalDate()
        val g = Zaman.gunBul(once, bugun)
        val haftaSonu = bugun.plusDays(7L - bugun.dayOfWeek.value)
        // "Ocakta hangi sınavlar var", "bu ay hangi sınavlar var": ayın adı ders adı değildir.
        val aySozu = Regex("\\b(?:$AY|ocag|aralig|mayis)(?:ta|te|da|de|taki|teki|daki|deki|ayinda|ayindaki)?\\b")
        val ay = if (g != null) null else aySozu.find(once)?.value?.let { x -> AY.split('|').indexOfFirst { x.take(3) == it.take(3) } + 1 }
        val buAy = g == null && Regex("\\bbu ay(?:ki)?\\b").containsMatchIn(once)
        val oncesi = once.replace(Regex("\\b\\d{1,2} (?=$AY|ocag|aralig)"), " ").replace(aySozu, " ").replace(Regex("\\b(?:bu )?ay(?:inda|indaki|ki)?\\b|\\bdaha\\b|\\bkac\\b"), " ")
        val l = uyan(oncesi, tur).filter { ay == null || it.gun.monthValue == ay }.filter { !buAy || it.gun.month == bugun.month && it.gun.year == bugun.year }.filter { (g == null || it.gun == g) && (!Regex("\\bbu hafta\\b").containsMatchIn(once) || it.gun <= haftaSonu) }
        val ad = TURLER.getValue(tur).ad
        if (l.isEmpty()) {
            if (isler().any { it.ad.contains(ad) }) return "Bildiğim böyle bir $ad yok."
            return "Bildiğim bir $ad yok. \"Cuma matematik ${TURLER.getValue(tur).senin.dropLast(1)}m var\" gibi söylersen aklımda tutar, bir akşam önceden hatırlatırım."
        }
        if (kac) return l.first().let { i -> ChronoUnit.DAYS.between(bugun, i.gun).let { n -> if (n == 0L) "Bugün: ${i.ad}!" else "$n gün var: ${isYaz(i)}." } }
        return l.take(6).joinToString("; ", postfix = ".") { isYaz(it) }.replaceFirstChar { it.titlecase(TR) }
    }

    private fun uyan(once: String, tur: String): List<OkulIsi> {
        val kok = sade(TURLER.getValue(tur).ad)
        val ders = once.split(' ').filter { it.isNotEmpty() && it !in SORU_SOZU && !Regex("(?:$GUN)(?:ye|ya|yi)?").matches(it) }
        return isler().filter { i -> sade(i.ad).let { a -> kok in a && ders.all { d -> a.split(' ').any { x -> x == d || d.length >= 4 && x.startsWith(d.take(d.length - 1)) } } } }
    }

    private fun saati(t: String): LocalTime? = Zaman.saatBul(t.replace(Regex("\\b\\d{1,2} (?:$AY|ocag|aralig)\\w*"), " "), kesin = true)?.let(Zaman::gunduz)?.let { LocalTime.of(it.saat, it.dakika) }

    /** [zorla]: "takvime ekle" dendi, "dişçi" gibi iyeliksiz söz de yeter. */
    private fun isYaz(soz: String, t: String, zorla: Boolean = false): String? {
        if (Regex("\\b(?:mi|ne|neden|hangi|kac|nasil|keske|eger|degil|yok|gecti|kotu|iyi|sen|senin|onun)\\b").containsMatchIn(t)) return null
        val bugun = simdi().toLocalDate()
        val gun = Zaman.gunBul(t, bugun) ?: return null
        // "Cuma matematik sınavım var", "tarih ödevim yarına", "cuma günü matematik sınavı var".
        val ekle = Regex("\\b(?:ekle|yaz|kaydet)\\b").containsMatchIn(t)
        val kalan = Zaman.geriye(soz).split(Regex("\\s+")).filter { !ekle || sade(it) !in setOf("ekle", "yaz", "kaydet") }.filter { it.isNotEmpty() && sade(it) !in setOf("benim", "bir", "bizim", "", "kadar", "yetismesi", "bitmesi", "gereken") }
        val s = kalan.map(::sade)
        val var_ = s.lastOrNull() in setOf("var", "olacak", "olacagim", "olucam")
        val yer = if (var_) s.size - 2 else s.lastIndex
        val m = Regex("($IS)(im|m|imiz|miz|um|umuz|i|u|si|su)?").matchEntire(s.getOrNull(yer) ?: return null) ?: return null
        val benim = m.groupValues[2].let { it.isNotEmpty() && it.last() in "mz" }
        val okul = m.groupValues[1] in OKUL
        // "Cumartesi saat üçte halı saha var" yazılır; "yarın maç var" başkasının maçı olabilir.
        // "Fizik sınavı 8 Ocak'ta": bilinen dersin sınavı, sonunda tarih.
        val haber = okul && yer == s.lastIndex && yer in 1..2 && s.subList(0, yer).joinToString(" ") in DERSLER && Regex(".*\\b(?:$TARIH|$GUN_SOZU)(?: ?(?:da|de|ta|te|na|ne|a|e|ya|ye))?(?: gunu)?").matches(t)
        if (!zorla && !benim && !haber && (!var_ && !ekle || !okul && (m.groupValues[1] == "mac" || saati(t) == null && (m.groupValues[1] !in GUNLUK || s.take(yer).any { Regex("\\w{2,}[nm][iu]n").matches(it) }))) || yer > 4) return null
        if (m.groupValues[1] == "saha" && s.getOrNull(yer - 1) != "hali") return null
        val saat = saati(t)
        if (!zorla && saat != null && gun.atTime(saat) <= simdi()) return null
        val tur = TURLER.getValue(m.groupValues[1])
        val ders = kalan.subList(0, yer).joinToString(" ").trim(' ', ',').lowercase(TR).let { if (m.groupValues[1] == "parti" && it.endsWith("doğum")) "$it günü" else it }
        if (ders.split(' ').any { sade(it) in DERS_DEGIL }) return null
        return yaz(gun, if (ders.isEmpty()) tur.ad else "$ders ${tur.eki}", saat, okul, if (!okul) "" else if (m.groupValues[1] in setOf("odev", "proje", "sunum")) " Kolay gelsin!" else " Başarılar!")
    }

    /**
     * "Matematik ödevi sayfa 45 yarına", "ingilizce ödevi cumaya kadar", "ödev ekle: kimya deney raporu pazartesi". Gün söylenmez ama ders
     * programı biliniyorsa ödev o dersin sıradaki gününe yazılır.
     */
    private fun odevYaz(soz: String, t: String): String? {
        if (!Regex("\\b(?:odev|proje|sunum)").containsMatchIn(t) || Regex("\\b(?:mi|ne|neden|hangi|kac|nasil|keske|eger|degil|yok|gecti|kotu|iyi|sen|senin|onun|sil|iptal|bitirdim|yaptim|bitti|yardim|konu\\w*|fikir\\w*|oneri\\w*|hakkinda|yazar|hazirla\\w*)\\b").containsMatchIn(t)) return null
        val yerler = ODEV_YERI.findAll(soz).map { it.value.trim().lowercase(TR) }.toList()
        val kisa = ODEV_YERI.replace(soz, " ")
        val bugun = simdi().toLocalDate()
        val soylenen = Zaman.gunBul(Sayilar.rakamla(sade(kisa)), bugun)
        val w = Zaman.geriye(kisa).split(Regex("[\\s,;:]+")).filter { it.isNotEmpty() }
        val ekle = w.any { sade(it) in EKLE }
        val kalan = w.filter { sade(it).let { x -> x.isNotEmpty() && x !in EKLE && x !in ODEV_DOLGU } }
        val yer = kalan.indexOfLast { ODEV.matches(sade(it)) }
        if (yer < 0) return null
        val m = ODEV.matchEntire(sade(kalan[yer])) ?: return null
        val once = kalan.subList(0, yer).joinToString(" "); val sonra = kalan.subList(yer + 1, kalan.size).joinToString(" ")
        // Dersi bilinmeyen söz ancak "ödev ekle" denince yazılır; "ödev yapmak zor yarına" ödev değildir.
        val ders = sade(once).replace(Regex(" ?\\b(?:proje|performans|donem|grup)$"), "")
        val ad = when {
            (ders in DERSLER || ders.isEmpty() && once.isNotEmpty()) && sonra.isEmpty() -> once
            once.isEmpty() && sonra.isEmpty() && (yerler.isNotEmpty() || ekle) && soylenen != null -> ""
            ekle && kalan.size in 2..6 -> "$once $sonra".trim()
            ders in DERSLER && ekle -> "$once $sonra"
            else -> return null
        }.lowercase(TR)
        val gun = soylenen ?: siradaki(ders, bugun) ?: return if (ders in DERSLER && (yerler.isNotEmpty() || Regex("\\b(?:var|verdi|verildi)$").containsMatchIn(t))) "Hangi güne? \"$ad ${TURLER.getValue(m.groupValues[1]).eki} cumaya\" gibi söyle, yazayım.".replace("\"$ad", "\"" + ad.replaceFirstChar { it.titlecase(TR) }) else null
        val tur = TURLER.getValue(m.groupValues[1])
        val bas = listOf(ad, yerler.joinToString(" ")).filter { it.isNotEmpty() }.joinToString(" ")
        return yaz(gun, if (bas.isEmpty()) tur.ad else "$bas ${tur.eki}", null, true, (if (soylenen == null) " Günü sen söylemedin, sıradaki $ad dersine yazdım." else "") + " Kolay gelsin!")
    }

    /** Ders programında [ders] dersinin olduğu ilk gün, bugün sayılmaz. */
    private fun siradaki(ders: String, bugun: LocalDate): LocalDate? = program().let { p -> (1L..7L).map(bugun::plusDays).firstOrNull { g -> p[g.dayOfWeek].orEmpty().any { sade(it) == ders } } }

    /** Tini'nin bilmediği bir ödev bitince de iki söz söylenir; bildiği ödevi [silinecek] bulur. */
    private fun odevBitti(t: String): String? {
        val m = Regex("(?:(?:tum|butun|sonunda|bugunku|bugun) )*(?:(.+?) )?odev(?:im|imi|ler|leri|lerim|lerimi|i)(?: (?:sonunda|bugun))? (?:bitirdim|yaptim|bitti|teslim ettim|tamamladim)").matchEntire(t) ?: return null
        if (m.groupValues[1].let { it.isNotEmpty() && it !in DERSLER }) return null
        val kalan = isler().filter { sade(it.ad).endsWith("odevi") || it.ad == "ödev" }
        return "Eline sağlık! " + if (kalan.isEmpty()) "Şimdi biraz dinlenmeyi hak ettin." else "Bildiğim başka ödev: ${kalan.take(3).joinToString("; ") { isYaz(it) }}."
    }

    private fun yaz(gun: LocalDate, ad: String, saat: LocalTime?, okul: Boolean, son: String = ""): String {
        if (saat != null && gun.atTime(saat) <= simdi()) return "O saat geçti bile. İleri bir zaman söyle."
        val yeni = OkulIsi(gun, ad, saat)
        if (yeni in isler()) return "Bunu zaten biliyorum: ${isYaz(yeni)}."
        takvim.yaz((isler() + yeni).map(::satir))
        val birSaat = !okul && saat != null
        val an = if (birSaat) gun.atTime(saat).minusHours(1) else gun.minusDays(1).atTime(18, 0)
        if (an <= simdi()) return "Yazdım: ${isYaz(yeni)}.$son"
        val duyulur = hatirlaticilar.ekle(an, hatirlatma(yeni, if (birSaat) BIR_SAAT else "yarın"))
        return "Yazdım: ${isYaz(yeni)}. ${if (birSaat) "Bir saat" else "Bir gün önce akşam altıda"}${if (birSaat) " önce" else ""} hatırlatırım.$son" + if (duyulur) "" else Eller.BILDIRIM_YOK
    }

    private fun gun(s: String): DayOfWeek? = Zaman.GUNLER[s]
    private fun gunAdi(g: DayOfWeek) = g.getDisplayName(TextStyle.FULL, TR)

    companion object {
        /** Bu adı taşıyan hatırlatıcı çalınca adı değil, günün özeti okunur. */
        internal const val MOLA_BITTI = "mola bitti, derse dönelim"
        const val OZET = "günün özeti"
        /** Bu adı taşıyan çalınca günlük hedeften kalan söylenir. */
        const val HEDEF = "günlük hedef"
        private const val GUN = "pazartesi|sali|carsamba|persembe|cumartesi|cuma|pazar"
        private const val DERS_ADI = "sosyal bilgiler|gorsel sanatlar|turk edebiyati|inkilap tarihi|fen bilimleri|beden egitimi|din kulturu|bilgisayar|istatistik|matematik|ingilizce|" +
            "fransizca|psikoloji|sosyoloji|rehberlik|teknoloji|geometri|biyoloji|edebiyat|cografya|inkilap|almanca|felsefe|bilisim|kodlama|ekonomi|turkce|sosyal|" +
            "arapca|mantik|saglik|fizik|kimya|tarih|beden|resim|muzik|hukuk|spor|fen|din"
        private val ODEV = Regex("(odev|proje|sunum)(?:im|m|imiz|miz|um|umuz|i|u|si|su|imi|umu|mi|ini|unu)?")
        private val EKLE = setOf("ekle", "yaz", "kaydet")
        private val ODEV_DOLGU = setOf("benim", "bir", "bizim", "kadar", "icin", "var", "verildi", "verdi", "verdiler", "ogretmen", "ogretmenim", "hoca", "hocamiz", "yapmam", "yapmaliyim", "yetistirmem", "yetistirmeliyim", "bitirmem", "teslim", "etmem", "lazim", "gerek", "gerekiyor", "yapacagim", "olarak", "gunu", "derse", "dersine", "dersi", "yeni", "tini", "lutfen")
        /** Ödevin kitaptaki yeri: "sayfa 45-48", "45. sayfa", "3. test", "ünite 2". */
        private val ODEV_YERI = Regex("(?<![\\p{L}\\d])(?:(?:sayfa|test|soru|sorular|ünite|unite|alıştırma|etkinlik)\\s+\\d{1,3}(?:\\s*-\\s*\\d{1,3})?(?![\\d.:])|\\d{1,3}(?:\\s*-\\s*\\d{1,3})?\\.?\\s+(?:sayfa|test|soru|ünite|alıştırma|etkinlik)(?!\\p{L}))", RegexOption.IGNORE_CASE)
        private const val SIRA = "birinci|ikinci|ucuncu|dorduncu|besinci|altinci|yedinci|sekizinci|dokuzuncu|onuncu"
        private const val GUN_SOZU = "bugun|yarin|obur gun|$GUN"
        private const val DERS_SORUSU = "(?:(?:$DERS_ADI)(?: ders\\w*)? var mi|(?:hangi|ne|kac|ilk|son) ders\\w*(?: var| ne| hangisi| neler)?|ders\\w*(?: ne| neler| var mi| nedir| hangileri| soyle\\w*)|dersler\\w*)"
        private val OKUL = setOf("sinav", "yazili", "sozlu", "odev", "proje", "sunum", "quiz", "vize", "final", "deneme")
        private const val IS = "sinav|yazili|sozlu|odev|proje|sunum|quiz|vize|final|deneme|randevu|disci|doktor|toplanti|parti|mac|antrenman|konser|gezi|ucus|ucag|dugun|prova|saha|kurs|gosteri|etkinlig"
        private const val AY = "ocak|subat|mart|nisan|mayis|haziran|temmuz|agustos|eylul|ekim|kasim|aralik"
        private const val TARIH = "\\d{1,2} (?:$AY)"
        private const val BIR_SAAT = "bir saat sonra"
        private val DERLENMEZ = setOf("mola zamanı, eline sağlık", MOLA_BITTI, OZET, HEDEF)
        private class Tur(val ad: String, /** "matematik sınavı". */ val eki: String, val senin: String)
        private val TURLER = mapOf(
            "sinav" to Tur("sınav", "sınavı", "sınavın"), "yazili" to Tur("yazılı", "yazılısı", "yazılın"), "sozlu" to Tur("sözlü", "sözlüsü", "sözlün"), "odev" to Tur("ödev", "ödevi", "ödevin"),
            "proje" to Tur("proje", "projesi", "projen"), "sunum" to Tur("sunum", "sunumu", "sunumun"), "quiz" to Tur("quiz", "quizi", "quizin"), "vize" to Tur("vize", "vizesi", "vizen"),
            "final" to Tur("final", "finali", "finalin"), "deneme" to Tur("deneme", "denemesi", "denemen"),
            "parti" to Tur("parti", "partisi", "partin"), "randevu" to Tur("randevu", "randevusu", "randevun"), "disci" to Tur("dişçi", "dişçisi", "dişçin"), "doktor" to Tur("doktor", "doktoru", "doktorun"), "toplanti" to Tur("toplantı", "toplantısı", "toplantın"),
            "saha" to Tur("saha", "saha", "sahan"), "mac" to Tur("maç", "maçı", "maçın"), "antrenman" to Tur("antrenman", "antrenmanı", "antrenmanın"), "konser" to Tur("konser", "konseri", "konserin"), "gezi" to Tur("gezi", "gezisi", "gezin"),
            "ucus" to Tur("uçuş", "uçuşu", "uçuşun"), "ucag" to Tur("uçak", "uçağı", "uçağın"), "dugun" to Tur("düğün", "düğünü", "düğünün"), "prova" to Tur("prova", "provası", "provan"),
            "kurs" to Tur("kurs", "kursu", "kursun"), "gosteri" to Tur("gösteri", "gösterisi", "gösterin"), "etkinlig" to Tur("etkinlik", "etkinliği", "etkinliğin"),
        )
        /** Saati söylenmese de takvime yazılanlar: "haftaya salı dişçi var". Konser, maç gibileri başkasının olabilir. */
        private val GUNLUK = setOf("disci", "doktor", "randevu", "toplanti", "gezi", "dugun", "parti", "kurs")
        private const val SAAT_BOS = "Ders saatlerini bilmiyorum. \"Ders saatlerim 8.30, 9.20, 10.10\" gibi söylersen aklımda tutarım."
        private const val BOS = "Ders programını bilmiyorum. \"Pazartesi derslerim: matematik, fizik, tarih\" gibi gün gün söyle, aklımda tutayım."
        private val DERSLER = DERS_ADI.split('|').toSet()
        private val DERS_DEGIL = setOf("cok", "zor", "kolay", "hic", "bos", "az", "bitti", "basliyor", "iptal", "guzel", "sikici", "icin", "gibi", "ama", "cunku", "diye", "var", "onemli", "buyuk", "ozel", "ders", "dersim", "dersi")
        private val SORU_SOZU = setOf("bu", "hafta", "benim", "hangi", "ne", "baska", "yarin", "yarinki", "bugun", "gunu", "gun", "obur", "haftaya", "su", "o", "bir", "tini", "sonraki", "ilk", "en", "yakin", "gelecek", "butun", "tum")
    }
}
