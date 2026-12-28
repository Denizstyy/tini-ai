package com.tini.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.TemporalAdjusters

/** Her yıl aynı kurala göre gelen özel günler ve tarihte o gün olanlar. */
internal object OzelGunler {
    private class Gun(soz: String, val ad: String, val bul: (Int) -> LocalDate) { val soz = Regex(soz) }

    private fun sabit(soz: String, ad: String, ay: Int, gun: Int) = Gun(soz, ad) { LocalDate.of(it, ay, gun) }
    private fun pazar(soz: String, ad: String, ay: Int, kacinci: Int) = Gun(soz, ad) { LocalDate.of(it, ay, 1).with(TemporalAdjusters.dayOfWeekInMonth(kacinci, DayOfWeek.SUNDAY)) }

    private val GUNLER = listOf(
        sabit("\\bogretmenler gunu", "Öğretmenler Günü", 11, 24), sabit("\\bsevgililer gunu", "Sevgililer Günü", 2, 14),
        pazar("\\banneler gunu", "Anneler Günü", 5, 2), pazar("\\bbabalar gunu", "Babalar Günü", 6, 3),
        sabit("\\b(?:dunya )?kadinlar gunu", "Dünya Kadınlar Günü", 3, 8), sabit("\\bcevre gunu", "Dünya Çevre Günü", 6, 5),
        sabit("\\bhayvanlar(?:i koruma)? gunu", "Hayvanları Koruma Günü", 10, 4), sabit("\\bnevruz", "Nevruz", 3, 21),
        sabit("\\b(?:isci|emek|is ci) bayrami|\\bemek ve dayanisma", "Emek ve Dayanışma Günü", 5, 1), sabit("\\bsaka gunu|\\bnisan 1 sakasi", "1 Nisan şaka günü", 4, 1),
        sabit("\\bcumhuriyet bayrami", "Cumhuriyet Bayramı", 10, 29), sabit("\\bzafer bayrami", "Zafer Bayramı", 8, 30),
        sabit("\\b(?:cocuk bayrami|ulusal egemenlik)", "Ulusal Egemenlik ve Çocuk Bayramı", 4, 23),
        sabit("\\b(?:genclik(?: ve spor)? bayrami|spor bayrami|ataturk u anma)", "Atatürk'ü Anma, Gençlik ve Spor Bayramı", 5, 19),
        sabit("\\bdemokrasi(?: ve milli birlik)? (?:gunu|bayrami)", "Demokrasi ve Millî Birlik Günü", 7, 15),
        sabit("\\bcanakkale zaferi", "Çanakkale Zaferi'nin yıl dönümü", 3, 18), sabit("\\b(?:yerli mali|tutum yatirim)", "Yerli Malı Haftası'nın ilk günü", 12, 12),
        sabit("\\bengelliler gunu", "Dünya Engelliler Günü", 12, 3), sabit("\\b(?:yilbasi|yeni yil)", "Yılbaşı", 1, 1),
        sabit("\\bpi gunu", "Pi Günü", 3, 14), sabit("\\btip bayrami", "Tıp Bayramı", 3, 14), sabit("\\bdil bayrami", "Türk Dil Bayramı", 9, 26),
    )

    /** Sözde geçen özel günün [bugun] ya da sonrasındaki ilk tarihi. */
    fun bul(t: String, bugun: LocalDate): Pair<String, LocalDate>? =
        GUNLER.firstOrNull { it.soz.containsMatchIn(t) }?.let { g -> g.ad to g.bul(bugun.year).let { if (it < bugun) g.bul(bugun.year + 1) else it } }

    /** "Bugün özel bir gün mü", "sıradaki özel gün ne". */
    fun ozel(t: String, bugun: LocalDate): String? {
        val yaz = { g: LocalDate -> g.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM", TR)) }
        val sira = GUNLER.map { it.ad to (it.bul(bugun.year).let { g -> if (g < bugun) it.bul(bugun.year + 1) else g }) }.sortedBy { it.second }
        if (Regex("bugun (?:ozel (?:bir )?gun mu|ne gunu|neyin gunu|hangi ozel gun|onemli (?:bir )?gun mu)(?: acaba)?").matches(t)) {
            val b = sira.filter { it.second == bugun }
            return if (b.isNotEmpty()) "Evet, bugün ${b.joinToString(" ve ") { it.first }}!" else "Bildiğim bir özel gün değil. Sıradaki ${sira[0].first}: ${yaz(sira[0].second)}."
        }
        if (Regex("(?:siradaki|en yakin|bir sonraki|yaklasan) ozel gun(?:ler)?(?: (?:ne|neler|ne zaman|hangisi))?").matches(t)) return "Sıradaki özel günler: ${sira.take(3).joinToString { "${it.first} (${yaz(it.second)})" }}."
        return null
    }

    /** "Tarihte bugün ne oldu". O güne ait bildiği yoksa en yakın sonrakini söyler. */
    fun tarihte(t: String, bugun: LocalDate): String? {
        val m = Regex("(?:tarihte (bugun|yarin|dun)|(bugun|yarin|dun) tarihte)(?: (?:ne|neler) (?:oldu|olmus|yasandi|var)| ne olmustu)?").matchEntire(t) ?: return null
        val gun = when (m.groupValues[1] + m.groupValues[2]) { "yarin" -> bugun.plusDays(1); "dun" -> bugun.minusDays(1); else -> bugun }
        val md = MonthDay.from(gun)
        val ayYaz = { g: MonthDay -> "${g.dayOfMonth} ${g.month.getDisplayName(java.time.format.TextStyle.FULL, TR)}" }
        OLAYLAR[md]?.let { l -> return "${ayYaz(md)}: ${l.joinToString(" ")}" }
        val s = OLAYLAR.keys.sorted().let { k -> k.firstOrNull { it > md } ?: k.first() }
        return "${ayYaz(md)} için bildiğim bir olay yok. En yakını ${ayYaz(s)}: ${OLAYLAR.getValue(s).joinToString(" ")}"
    }

    private val OLAYLAR: Map<MonthDay, List<String>> = """
        1.1 1926'da Türkiye'de miladi takvim kullanılmaya başlandı.
        4.1 1643'te fizikçi Isaac Newton doğdu.
        10.1 1921'de Birinci İnönü zaferi kazanıldı.
        10.1 1863'te dünyanın ilk metrosu Londra'da açıldı.
        15.1 1902'de şair Nâzım Hikmet doğdu.
        27.1 1756'da besteci Mozart doğdu.
        28.1 1986'da Challenger uzay mekiği kalkıştan 73 saniye sonra parçalandı.
        4.2 2004'te Facebook kuruldu.
        6.2 2023'te Kahramanmaraş depremleri oldu.
        11.2 1847'de mucit Thomas Edison doğdu.
        12.2 1809'da Charles Darwin doğdu.
        14.2 1876'da Alexander Graham Bell telefon için patent başvurusu yaptı.
        17.2 1926'da Türk Medeni Kanunu kabul edildi.
        3.3 1924'te halifelik kaldırıldı, Tevhid-i Tedrisat Kanunu çıktı.
        12.3 1921'de İstiklal Marşı Meclis'te kabul edildi.
        14.3 1879'da Albert Einstein doğdu.
        18.3 1915'te Çanakkale Deniz Zaferi kazanıldı.
        2.4 1805'te masal yazarı Andersen doğdu.
        12.4 1961'de Yuri Gagarin uzaya çıkan ilk insan oldu.
        15.4 1912'de Titanik battı.
        23.4 1920'de Türkiye Büyük Millet Meclisi açıldı.
        25.4 1915'te Çanakkale kara savaşları başladı.
        8.5 1945'te İkinci Dünya Savaşı Avrupa'da sona erdi.
        19.5 1919'da Mustafa Kemal Samsun'a çıktı.
        29.5 1453'te İstanbul fethedildi.
        21.6 1934'te Soyadı Kanunu kabul edildi.
        28.6 1914'te Saraybosna suikastı oldu; Birinci Dünya Savaşı'na giden yolu açtı.
        1.7 1926'da Kabotaj Kanunu yürürlüğe girdi.
        12.7 1932'de Türk Dil Kurumu kuruldu.
        15.7 2016'da darbe girişimi oldu ve bastırıldı.
        20.7 1969'da insanlar ilk kez Ay'a indi.
        20.7 1974'te Kıbrıs Barış Harekâtı başladı.
        23.7 1919'da Erzurum Kongresi toplandı.
        24.7 1923'te Lozan Barış Antlaşması imzalandı.
        6.8 1945'te Hiroşima'ya atom bombası atıldı.
        17.8 1999'da Marmara depremi oldu.
        23.8 1921'de Sakarya Meydan Muharebesi başladı.
        26.8 1071'de Malazgirt Zaferi kazanıldı.
        26.8 1922'de Büyük Taarruz başladı.
        30.8 1922'de Başkomutanlık Meydan Muharebesi kazanıldı.
        1.9 1939'da İkinci Dünya Savaşı başladı.
        4.9 1919'da Sivas Kongresi toplandı.
        9.9 1922'de İzmir kurtuldu.
        13.9 1921'de Sakarya Meydan Muharebesi zaferle sona erdi.
        17.9 1922'de Bandırma kurtuldu.
        26.9 1932'de Birinci Türk Dil Kurultayı toplandı.
        4.10 1957'de ilk yapay uydu Sputnik 1 fırlatıldı.
        6.10 1923'te Türk ordusu İstanbul'a girdi, şehir işgalden kurtuldu.
        13.10 1923'te Ankara başkent oldu.
        29.10 1923'te Cumhuriyet ilan edildi.
        1.11 1922'de saltanat kaldırıldı.
        1.11 1928'de yeni Türk harfleri kabul edildi.
        9.11 1989'da Berlin Duvarı yıkıldı.
        10.11 1938'de Mustafa Kemal Atatürk vefat etti.
        11.11 1918'de Birinci Dünya Savaşı'nı bitiren ateşkes imzalandı.
        20.11 1989'da Çocuk Haklarına Dair Sözleşme kabul edildi.
        5.12 1934'te Türk kadını milletvekili seçme ve seçilme hakkını kazandı.
        10.12 1948'de İnsan Hakları Evrensel Beyannamesi kabul edildi.
        17.12 1903'te Wright kardeşler ilk motorlu uçuşu yaptı.
        22.12 1914'te Sarıkamış Harekâtı başladı.
        25.12 1991'de Gorbaçov istifa etti, Sovyetler Birliği dağıldı.
        26.12 1925'te Türkiye'de miladi takvime geçilmesi kabul edildi.
        27.12 1919'da Mustafa Kemal Ankara'ya geldi.
        27.12 1936'da İstiklal Marşı şairi Mehmet Akif Ersoy vefat etti.
        28.12 1895'te Lumière kardeşler Paris'te ilk paralı sinema gösterisini yaptı.
    """.trim().lines().map { it.trim() }.groupBy({ s -> s.substringBefore(' ').split('.').let { (g, a) -> MonthDay.of(a.toInt(), g.toInt()) } }, { it.substringAfter(' ') })
}
