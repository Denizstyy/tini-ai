package com.tini.ai

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime

/** Söylenen sınav notları ve ortalamaları. Dosyada satır satır durur: "2026-12-24 85 matematik". */
class Karne(internal val dosya: Notlar, private val simdi: () -> LocalDateTime = LocalDateTime::now) {
    data class Puan(val gun: LocalDate, val puan: Int, val ders: String)

    fun hepsi(): List<Puan> = dosya.oku().mapNotNull { s ->
        SATIR.matchEntire(s)?.destructured?.let { (g, p, d) -> try { Puan(LocalDate.parse(g), p.toInt(), d) } catch (e: java.time.DateTimeException) { null } }
    }

    fun sil(p: Puan) = yaz(hepsi() - p)
    private fun yaz(l: List<Puan>) = dosya.yaz(l.map { "${it.gun} ${it.puan} ${it.ders}" })
    private fun ort(l: List<Puan>): String = BigDecimal(l.map { it.puan }.average()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
    private fun buyuk(s: String) = s.replaceFirstChar { it.titlecase(TR) }

    /** Söz notlarla ilgili değilse null. */
    fun yap(t: String): String? = birkac(t) ?: ikinci(t) ?: ekle(t) ?: duzelt(t) ?: sil(t) ?: uc(t) ?: gerekli(t) ?: belge(t) ?: sor(t)

    /** "Türkçeden 70 fizikten 80 aldım". */
    private fun birkac(t: String): String? {
        val bir = "$DERS(?:dan|den|tan|ten)?(?: $TUR\\w*)? (\\d{1,3})"
        val g = Regex("(?:(bugun|dun) )?(?:ben )?((?:$bir)(?: (?:ve |bir de )?$bir)+) (?:aldim|geldi|almisim|aldik)").matchEntire(t)?.groupValues ?: return null
        val l = Regex(bir).findAll(g[2]).map { ADLAR.getValue(it.groupValues[1]) to it.groupValues[2].toInt() }.toList()
        if (l.any { it.second > 100 }) return "Not 100'den büyük olmaz. Doğrusunu söyler misin?"
        l.forEach { (d, p) -> ekle("${g[1]} ${sade(d)} $p aldim".trim()) ?: return null }
        return "Yazdım: ${l.joinToString { "${it.first} ${it.second}" }}. " + if (l.all { it.second >= 70 }) "Güzel, eline sağlık!" else "Eline sağlık."
    }

    /** "Birinci yazılı 60, ortalama 70 için ikinci kaç olmalı". Hedef söylenmezse geçme notu 50'dir. */
    private fun ikinci(t: String): String? {
        val m = Regex("(?:ilk|birinci|1|1 inci) (?:yazili|sinav|not)\\w*(?: notum)? (\\d{1,3})\\b(.*)").matchEntire(t) ?: return null
        val gerisi = m.groupValues[2]
        if (!Regex("\\bkac (?:al|ol|lazim|gerek)").containsMatchIn(gerisi)) return null
        val ilk = m.groupValues[1].toInt()
        val hedef = Regex("\\b(\\d{2,3})\\b").find(gerisi)?.value?.toInt() ?: 50
        if (ilk > 100 || hedef > 100) return "Not 100'den büyük olmaz. Doğrusunu söyler misin?"
        val gerek = hedef * 2 - ilk
        return if (gerek <= 0) "İkincisinden sıfır alsan bile ortalaman $hedef altına düşmez." else if (gerek > 100) "Olmuyor: ikincisinden 100 alsan ortalaman ${BigDecimal(ilk + 100).divide(BigDecimal(2)).stripTrailingZeros().toPlainString().replace('.', ',')} eder."
        else "Ortalamanın $hedef olması için ikinci yazılıdan en az $gerek almalısın. Sözlü notları hesaba katmadım."
    }

    private fun ekle(t: String): String? {
        val m = Regex("(?:(bugun|dun) )?(?:ben )?$DERS(?:dan|den|tan|ten)?(?: $TUR\\w*)?(?: (bugun|dun))? (\\d{1,3})(?: puan)? (?:aldim|geldi|almisim|aldik)(?: (?:cok )?(?:mutluyum|sevindim|uzgunum|uzuldum|sinirliyim))?(?: (?:cok|ya|bugun))?").matchEntire(t)
            ?: Regex("()$DERS(?: $TUR\\w*)? (?:notum|puanim)() (\\d{1,3})(?: (?:oldu|geldi))?").matchEntire(t) ?: return null
        val (g1, d, g2, p) = m.destructured
        val puan = p.toInt()
        if (puan > 100) return "Not 100'den büyük olmaz. Doğrusunu söyler misin?"
        val ders = ADLAR.getValue(d)
        val bugun = simdi().toLocalDate()
        yaz((hepsi() + Puan(if ("dun" in g1 + g2) bugun.minusDays(1) else bugun, puan, ders)).takeLast(EN_COK))
        val l = hepsi().filter { it.ders == ders }
        val soz = if (puan >= 85) "Harika, tebrikler!" else if (puan >= 70) "Güzel, eline sağlık!" else if (puan >= 50) "Fena değil, bir dahakine daha iyi olur." else "Canın sıkılmasın, bir dahakine birlikte çalışırız."
        return "Yazdım: $ders $puan. ${if (l.size > 1) "Ortalaman ${ort(l)}. " else ""}$soz"
    }

    /** "Fizik notumu 75 yap": son yazılan not değişir, yenisi eklenmez. */
    private fun duzelt(t: String): String? {
        val m = Regex("(?:son )?$DERS notumu (\\d{1,3})(?: ?(?:e|a|ye|ya|i|u|olarak))? (?:yap|duzelt|degistir|cevir|guncelle)\\w*(?: misin)?").matchEntire(t) ?: return null
        val ders = ADLAR.getValue(m.groupValues[1])
        val puan = m.groupValues[2].toInt()
        if (puan > 100) return "Not 100'den büyük olmaz. Doğrusunu söyler misin?"
        val l = hepsi()
        val i = l.indexOfLast { it.ders == ders }
        if (i < 0) return ekle("${m.groupValues[1]} $puan aldim")
        yaz(l.mapIndexed { j, p -> if (j == i) p.copy(puan = puan) else p })
        return "Düzelttim: $ders ${l[i].puan} yerine $puan."
    }

    /** "En düşük notum ne", "en iyi dersim hangisi". */
    private fun uc(t: String): String? {
        val m = Regex("en (dusuk|kotu|zayif|yuksek|iyi) (notum|dersim|ortalamam)(?: (?:ne|kac|hangisi|hangi ders|hangi derste|hangi dersten|nedir))?|en (dusuk|yuksek) notu(?:mu)? (?:hangi dersten|nereden) aldim").matchEntire(t) ?: return null
        val l = hepsi().groupBy { it.ders }.takeIf { it.isNotEmpty() } ?: return "Sınav notlarını bilmiyorum. \"Matematikten 85 aldım\" gibi söylersen yazarım."
        val iyi = (m.groupValues[1] + m.groupValues[3]) in setOf("yuksek", "iyi")
        if (m.groupValues[2] in setOf("dersim", "ortalamam")) {
            val o = l.mapValues { (_, x) -> x.map { it.puan }.average() }
            val d = (if (iyi) o.maxByOrNull { it.value } else o.minByOrNull { it.value })!!.key
            return "Söylediğin notlara göre en ${if (iyi) "iyi" else "zayıf"} dersin $d, ortalaman ${ort(l.getValue(d))}."
        }
        val hepsi = l.values.flatten()
        val p = if (iyi) hepsi.maxOf { it.puan } else hepsi.minOf { it.puan }
        return "En ${if (iyi) "yüksek" else "düşük"} notun $p: ${hepsi.filter { it.puan == p }.map { it.ders }.distinct().joinToString()}."
    }

    private fun sil(t: String): String? {
        val hepsi = hepsi()
        if (Regex("(?:karnemi|(?:butun |tum )?(?:sinav|ders) notlarimi) (?:sil|temizle)\\w*(?: misin)?").matches(t)) {
            yaz(emptyList())
            return if (hepsi.isEmpty()) "Yazılı bir sınav notun yok." else "Sınav notlarını sildim."
        }
        val d = Regex("(?:son )?$DERS notum(?:u) (?:sil|kaldir)\\w*(?: misin)?").matchEntire(t)?.groupValues?.get(1) ?: return null
        val son = hepsi.lastOrNull { it.ders == ADLAR.getValue(d) } ?: return null
        yaz(hepsi - son)
        return "Sildim: ${son.ders} ${son.puan}."
    }

    /** "Matematik ortalamam 70 olsun diye kaç almalıyım". */
    private fun gerekli(t: String): String? {
        if (!Regex("\\bkac al(?:mam|mali\\w*|sam|irsam)\\b").containsMatchIn(t)) return null
        val ders = ADLAR.getValue(Regex("\\b$DERS(?:dan|den|tan|ten)?\\b").find(t)?.groupValues?.get(1) ?: return null)
        // Lisede ve ortaokulda dersi geçme notu 50.
        val hedef = Regex("\\b(\\d{2,3})\\b").find(t)?.value?.toInt() ?: if (Regex("\\b(?:gec(?:mek|mem|erim|ebilmek)|kalmam(?:ak|am))\\b").containsMatchIn(t)) 50 else return null
        val l = hepsi().filter { it.ders == ders }
        if (hedef > 100) return null
        if (l.isEmpty()) return "$ders notunu bilmiyorum. \"${buyuk(ders)} notum 85\" gibi söyle.".let(::buyuk)
        val gerek = hedef * (l.size + 1) - l.sumOf { it.puan }
        return if (gerek <= 0) "Ortalaman ${ort(l)}; sıfır alsan bile $hedef altına düşmezsin." else if (gerek > 100) "Ortalaman ${ort(l)}. Tek sınavla $hedef olmuyor; 100 alırsan ${ort(l + Puan(simdi().toLocalDate(), 100, ders))} olur."
        else "Ortalaman ${ort(l)}. $hedef için bir sonraki sınavdan en az $gerek almalısın."
    }

    /** "Takdir alır mıyım", "teşekkür için kaç lazım". */
    private fun belge(t: String): String? {
        if (!Regex("(?:takdir|tesekkur)\\w*(?: belgesi\\w*)?(?: (?:almak|alabilmek))?(?: icin)? (?:kac (?:lazim|gerek\\w*|almam lazim|almaliyim|ortalama\\w*(?: (?:lazim|gerek\\w*))?|puan(?: (?:lazim|gerek\\w*))?|olmali)|ortalama\\w* kac(?: olmali)?|(?:alir|alabilir|alacak) miyim|(?:kacla|kacta|kac ortalamayla) (?:alinir|aliniyor|veriliyor|verilir)|nasil alinir|geliyor mu|gelir mi)|(?:takdir|tesekkur)\\w* mi (?:tesekkur|takdir)\\w* (?:mu|mi).*").matches(t)) return null
        val kural = "Teşekkür için ortalama 70 ile 84,99 arası, takdir için 85 ve üstü gerekir; devamsızlık ve davranış da önemlidir."
        val l = hepsi().groupBy { it.ders }.values.map { x -> x.map { it.puan }.average() }
        if (l.isEmpty()) return "$kural Notlarını söylersen ortalamana bakarım."
        val o = l.average()
        return "Bana söylediğin notlarla ortalaman ${BigDecimal(o).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')}: ${if (o >= 85) "takdir" else if (o >= 70) "teşekkür" else "şimdilik belge"} ${if (o >= 70) "tutuyor" else "tutmuyor"}. $kural"
    }

    private fun sor(t: String): String? {
        val hepsi = hepsi()
        Regex("(?:benim )?$DERS(?: $TUR\\w*)? (?:not(?:um|larim)(?:in ortalamasi)?|puan(?:im|larim)|ortalamam)(?: (?:kac|ne|neler|nedir|nasil|goster\\w*|soyle\\w*))?").matchEntire(t)?.let { m ->
            val ders = ADLAR.getValue(m.groupValues[1])
            val l = hepsi.filter { it.ders == ders }
            if (l.isEmpty()) return if ("notlar" in t) null else buyuk("$ders notunu bilmiyorum. \"${buyuk(ders)} notum 85\" gibi söylersen yazarım.")
            return buyuk("$ders: ${l.joinToString { "${it.puan}" }}." + if (l.size > 1) " Ortalaman ${ort(l)}." else "")
        }
        if (!Regex("(?:benim )?(?:karnem(?:i)?|(?:sinav|ders) notlarim|(?:genel |not |sinav )*ortalamam|(?:butun |tum |sinav |ders )*notlarimin ortalamasi)(?: (?:kac|ne|neler|nedir|nasil|goster\\w*|soyle\\w*))?").matches(t)) return null
        if (hepsi.isEmpty()) return "Sınav notlarını bilmiyorum. \"Matematikten 85 aldım\" gibi söylersen yazar, ortalamanı hesaplarım."
        val dersler = hepsi.groupBy { it.ders }
        // Her dersin ağırlığı bir: ders saatlerini bilmediğinden karnedeki ortalamadan farklı olabilir.
        val genel = BigDecimal(dersler.values.map { l -> l.map { it.puan }.average() }.average()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
        return dersler.entries.joinToString("; ", postfix = ".") { (d, l) -> "${buyuk(d)} ${l.joinToString { "${it.puan}" }}" + if (l.size > 1) " (ortalama ${ort(l)})" else "" } +
            if (dersler.size > 1) " Derslerin ortalaması $genel; ders saatleri katılınca karnede biraz değişir." else ""
    }

    companion object {
        /** "matematik" → "matematik", "ingilizce" → "ingilizce"; tanınmayan ders boş kalır. */
        internal fun dersAdi(s: String): String = ADLAR[s] ?: ""
        private const val EN_COK = 300
        val SATIR = Regex("(\\d{4}-\\d{2}-\\d{2}) (100|\\d{1,2}) (.{2,30})")
        private const val TUR = "(?:sinav|yazili|sozlu|proje|odev|performans|quiz|deneme)"
        private val ADLAR = ("matematik fizik kimya biyoloji tarih coğrafya edebiyat türkçe ingilizce almanca fransızca felsefe geometri müzik resim beden din fen sosyal bilişim kodlama inkılap psikoloji sosyoloji mantık arapça").split(' ').associateBy(::sade) +
            mapOf("turk dili" to "edebiyat", "fen bilimleri" to "fen", "sosyal bilgiler" to "sosyal", "din kulturu" to "din", "beden egitimi" to "beden", "inkilap tarihi" to "inkılap", "gorsel sanatlar" to "resim")
        private val DERS = "(" + ADLAR.keys.sortedByDescending { it.length }.joinToString("|") + ")"
    }
}
