package com.tini.ai

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields

/** Zihni beklemeden söylenen ders bilgileri: il plakaları, elementler, tarihler. Yalnız yeri ve yılı tartışmasız olanlar. */
internal object Bilgiler {
    /** Sırası plaka numarasıdır. */
    val ILLER = ("Adana Adıyaman Afyonkarahisar Ağrı Amasya Ankara Antalya Artvin Aydın Balıkesir Bilecik Bingöl Bitlis Bolu Burdur Bursa Çanakkale Çankırı Çorum Denizli Diyarbakır Edirne Elazığ Erzincan Erzurum Eskişehir Gaziantep " +
        "Giresun Gümüşhane Hakkâri Hatay Isparta Mersin İstanbul İzmir Kars Kastamonu Kayseri Kırklareli Kırşehir Kocaeli Konya Kütahya Malatya Manisa Kahramanmaraş Mardin Muğla Muş Nevşehir Niğde Ordu Rize Sakarya Samsun Siirt Sinop " +
        "Sivas Tekirdağ Tokat Trabzon Tunceli Şanlıurfa Uşak Van Yozgat Zonguldak Aksaray Bayburt Karaman Kırıkkale Batman Şırnak Bartın Ardahan Iğdır Yalova Karabük Kilis Osmaniye Düzce").split(' ')
    private val IL_ADI = mapOf("afyon" to 3, "antep" to 27, "izmit" to 41, "maras" to 46, "adapazari" to 54, "urfa" to 63, "icel" to 33)

    /** Numara, simge, ad. */
    val ELEMENTLER = ("1 H Hidrojen|2 He Helyum|3 Li Lityum|4 Be Berilyum|5 B Bor|6 C Karbon|7 N Azot|8 O Oksijen|9 F Flor|10 Ne Neon|11 Na Sodyum|12 Mg Magnezyum|13 Al Alüminyum|14 Si Silisyum|15 P Fosfor|16 S Kükürt|17 Cl Klor|18 Ar Argon|" +
        "19 K Potasyum|20 Ca Kalsiyum|21 Sc Skandiyum|22 Ti Titanyum|23 V Vanadyum|24 Cr Krom|25 Mn Mangan|26 Fe Demir|27 Co Kobalt|28 Ni Nikel|29 Cu Bakır|30 Zn Çinko|31 Ga Galyum|32 Ge Germanyum|33 As Arsenik|34 Se Selenyum|35 Br Brom|36 Kr Kripton|" +
        "47 Ag Gümüş|48 Cd Kadmiyum|50 Sn Kalay|51 Sb Antimon|53 I İyot|54 Xe Ksenon|55 Cs Sezyum|56 Ba Baryum|74 W Tungsten|78 Pt Platin|79 Au Altın|80 Hg Cıva|82 Pb Kurşun|86 Rn Radon|88 Ra Radyum|90 Th Toryum|92 U Uranyum|94 Pu Plütonyum")
        .split('|').map { it.split(' ') }.map { (n, s, a) -> Triple(n.toInt(), s, a) }

    private val FORMUL = mapOf(
        "su" to "H2O", "karbondioksit" to "CO2", "karbon dioksit" to "CO2", "karbonmonoksit" to "CO", "karbon monoksit" to "CO", "tuz" to "NaCl", "sofra tuzu" to "NaCl", "yemek tuzu" to "NaCl", "amonyak" to "NH3", "metan" to "CH4", "ozon" to "O3",
        "glikoz" to "C6H12O6", "sulfurik asit" to "H2SO4", "hidroklorik asit" to "HCl", "nitrik asit" to "HNO3", "sodyum hidroksit" to "NaOH", "kirec tasi" to "CaCO3", "hidrojen peroksit" to "H2O2", "oksijen gazi" to "O2",
    )

    private class Olay(soz: String, val cevap: String) { val soz = Regex(soz) }
    private val OLAYLAR = listOf(
        Olay("cumhuriyet\\w* (?:ne zaman |hangi yil |kac yilinda |hangi tarihte )?(?:ilan|kurul)|turkiye cumhuriyeti|turkiye (?:ne zaman|hangi yil|kac yilinda) kurul", "Cumhuriyet 29 Ekim 1923'te ilan edildi."),
        Olay("ataturk\\w* .*dog(?:du|um|mus)", "Atatürk 1881'de Selanik'te doğdu."), Olay("ataturk\\w* (?:(?:ne zaman|hangi (?:yil|tarih)\\w*|kac yilinda) (?:oldu|vefat)|olum\\w*|vefat\\w*)", "Atatürk 10 Kasım 1938'de İstanbul'da, Dolmabahçe Sarayı'nda öldü."),
        Olay("samsun\\w* .*cik|milli mucadele .*basla", "Atatürk 19 Mayıs 1919'da Samsun'a çıktı."), Olay("(?:tbmm|meclis)\\w* .*(?:acil|kurul)", "Türkiye Büyük Millet Meclisi 23 Nisan 1920'de açıldı."),
        Olay("istanbul\\w* (?:.* )?feth\\w*", "İstanbul 29 Mayıs 1453'te Fatih Sultan Mehmet tarafından fethedildi."), Olay("osmanli\\w* .*kurul", "Osmanlı Devleti'nin kuruluşu 1299 kabul edilir."),
        Olay("osmanli\\w* .*(?:yikil|son bul|sona er)", "Osmanlı Devleti, 1 Kasım 1922'de saltanatın kaldırılmasıyla sona erdi."),
        Olay("malazgirt", "Malazgirt Savaşı 26 Ağustos 1071'de yapıldı; Alp Arslan, Bizans'ı yendi."), Olay("miryokefalon", "Miryokefalon Savaşı 1176'da yapıldı."), Olay("kosedag", "Kösedağ Savaşı 1243'te yapıldı; Anadolu Selçuklu, Moğollara yenildi."),
        Olay("ankara savasi", "Ankara Savaşı 1402'de Yıldırım Bayezid ile Timur arasında yapıldı."), Olay("caldiran", "Çaldıran Savaşı 1514'te yapıldı; Yavuz Sultan Selim, Şah İsmail'i yendi."), Olay("mohac", "Mohaç Meydan Muharebesi 1526'da yapıldı."),
        Olay("preveze", "Preveze Deniz Savaşı 28 Eylül 1538'de yapıldı."), Olay("karlofca", "Karlofça Antlaşması 1699'da imzalandı."), Olay("tanzimat", "Tanzimat Fermanı 3 Kasım 1839'da ilan edildi."),
        Olay("\\b(?:1|birinci|i) mesrutiyet", "Birinci Meşrutiyet 1876'da ilan edildi."), Olay("\\b(?:2|ikinci|ii) mesrutiyet", "İkinci Meşrutiyet 1908'de ilan edildi."),
        Olay("canakkale\\w* (?:deniz |kara )?(?:savas|zafer)", "Çanakkale Deniz Zaferi 18 Mart 1915'te kazanıldı; kara savaşları 1916 başında bitti."), Olay("mondros", "Mondros Ateşkes Antlaşması 30 Ekim 1918'de imzalandı."), Olay("sevr\\b", "Sevr Antlaşması 10 Ağustos 1920'de imzalandı, ama yürürlüğe girmedi."),
        Olay("sakarya (?:meydan|savas|muharebe)", "Sakarya Meydan Muharebesi 23 Ağustos - 13 Eylül 1921 arasında yapıldı."), Olay("buyuk taarruz|baskomutan", "Büyük Taarruz 26 Ağustos 1922'de başladı, 30 Ağustos'ta zaferle sonuçlandı."),
        Olay("lozan", "Lozan Barış Antlaşması 24 Temmuz 1923'te imzalandı."), Olay("saltanat\\w* .*kaldir", "Saltanat 1 Kasım 1922'de kaldırıldı."), Olay("halifelik\\w* .*kaldir", "Halifelik 3 Mart 1924'te kaldırıldı."),
        Olay("harf (?:devrim|inkilab)|yeni (?:turk )?(?:harf|alfabe)", "Yeni Türk harfleri 1 Kasım 1928'de kabul edildi."), Olay("istiklal marsi\\w* .*(?:kabul|yazil)", "İstiklal Marşı 12 Mart 1921'de kabul edildi. Mehmet Akif Ersoy yazdı."),
        Olay("medeni kanun", "Türk Medeni Kanunu 17 Şubat 1926'da kabul edildi."), Olay("soyadi kanunu", "Soyadı Kanunu 21 Haziran 1934'te kabul edildi."), Olay("kadin\\w* .*secme", "Kadınlar milletvekili seçme ve seçilme hakkını 5 Aralık 1934'te aldı."),
        Olay("\\b(?:1|birinci|i) dunya savasi", "Birinci Dünya Savaşı 1914'te başladı, 1918'de bitti."), Olay("\\b(?:2|ikinci|ii) dunya savasi", "İkinci Dünya Savaşı 1939'da başladı, 1945'te bitti."),
        Olay("fransiz (?:ihtilal|devrim)", "Fransız İhtilali 1789'da başladı."), Olay("kavimler gocu", "Kavimler Göçü 375'te başladı."), Olay("amerika\\w* .*kesf", "Kristof Kolomb, Amerika'ya 12 Ekim 1492'de ulaştı."), Olay("\\bay(?:a|da)? .*(?:ayak bas|gidil|cikil)", "İnsan Ay'a ilk kez 20 Temmuz 1969'da ayak bastı: Neil Armstrong."),
    )
    private val NE_ZAMAN = Regex("\\b(?:ne zaman|hangi (?:yil|tarih)\\w*|kac yilinda|kacinci yil\\w*|tarihi (?:ne|nedir|kac)|hangi yuzyil\\w*)\\b")

    private val OLGULAR = listOf(
        Olay("isik hizi\\w*(?: (?:kac|ne kadar|nedir).*)?", "Işık boşlukta saniyede yaklaşık 300 bin kilometre yol alır."), Olay("ses(?:in)? hizi\\w*(?: (?:kac|ne kadar|nedir).*)?", "Ses havada saniyede yaklaşık 340 metre yol alır."),
        Olay("su(?:yun)? (?:kac derecede kayna\\w*|kaynama (?:noktasi|sicakligi)\\w*(?: (?:kac|nedir).*)?)", "Su deniz seviyesinde 100 derecede kaynar."), Olay("su(?:yun)? (?:kac derecede don\\w*|donma (?:noktasi|sicakligi)\\w*(?: (?:kac|nedir).*)?)", "Su 0 derecede donar."),
        Olay("yer ?cekimi ivmesi\\w*(?: (?:kac|nedir).*)?", "Yerçekimi ivmesi yaklaşık 9,8 metre bölü saniye karedir; derslerde çoğu kez 10 alınır."), Olay("mutlak sifir(?: (?:kac|nedir).*)?", "Mutlak sıfır -273,15 derecedir."),
        Olay("(?:gunes sistemi\\w* )?en buyuk gezegen(?:i)?(?: (?:hangisi|nedir|ne).*)?|en buyuk gezegen hangisi\\w*", "En büyük gezegen Jüpiter."), Olay("gunese en yakin gezegen(?: (?:hangisi|nedir|ne).*)?", "Güneş'e en yakın gezegen Merkür."),
        Olay("(?:gezegenler\\w*|gunes sistemi\\w* gezegenler\\w*)(?: (?:neler\\w*|say\\w*|sirala\\w*|sirasi\\w*|hangileri\\w*))+", "Güneş'e yakınlık sırasıyla: Merkür, Venüs, Dünya, Mars, Jüpiter, Satürn, Uranüs, Neptün."),
        Olay("turkiye(?:nin|de)? (?:kac (?:il|sehir)\\w*(?: var)?|il sayisi\\w*(?: kac)?)", "Türkiye'de 81 il var."), Olay("turkiyenin en (?:buyuk|kalabalik) (?:sehri|ili)(?: .*)?", "Türkiye'nin en kalabalık şehri İstanbul."), Olay("turkiyenin en yuksek dagi(?: .*)?", "Türkiye'nin en yüksek dağı Ağrı Dağı, 5137 metre."),
        Olay("(?:dunyanin )?en buyuk okyanus(?:u)?(?: .*)?", "En büyük okyanus Büyük Okyanus, yani Pasifik."), Olay("turkiyenin en (?:uzun nehri|buyuk golu)(?: .*)?", "En uzun nehrimiz Kızılırmak, en büyük gölümüz Van Gölü."),
        Olay("(?:dunyada )?kac kita\\w*(?: var)?|kitalar(?: (?:neler|say\\w*|hangileri))+", "Yedi kıta sayılır: Asya, Afrika, Kuzey Amerika, Güney Amerika, Antarktika, Avrupa, Avustralya."),
        Olay("turkiyenin nufusu(?: (?:kac|ne kadar|nedir))?(?: milyon)?", "Yaklaşık 86 milyon (TÜİK, 2025 sonu)."), Olay("dunyanin nufusu(?: (?:kac|ne kadar|nedir))?(?: milyar)?", "8 milyarı geçti (Birleşmiş Milletler'e göre Kasım 2022'de)."), Olay("dunyanin cevresi(?: (?:kac|ne kadar))?(?: (?:km|kilometre))?", "Dünya'nın çevresi ekvatorda yaklaşık 40 bin kilometre."),
        Olay("(?:turk |turkce )?alfabe(?:de|sinde|mizde)? (?:de )?kac harf(?: var)?|turkcede kac harf var", "Türk alfabesinde 29 harf var: 8 ünlü, 21 ünsüz."),
        Olay("(?:sesli|unlu) harfler(?: (?:neler|hangileri|say|nedir))?|kac (?:sesli|unlu) harf var", "Sekiz ünlü var: a, e, ı, i, o, ö, u, ü. Kalınlar a, ı, o, u; inceler e, i, ö, ü."),
        Olay("(?:sessiz|unsuz) harfler(?: (?:neler|hangileri|say|nedir))?|kac (?:sessiz|unsuz) harf var", "Yirmi bir ünsüz var: b, c, ç, d, f, g, ğ, h, j, k, l, m, n, p, r, s, ş, t, v, y, z."),
        Olay("(?:bir )?yuzyil kac yil(?:dir)?|(?:bir )?asir kac yil(?:dir)?", "Bir yüzyıl 100 yıl."), Olay("(?:gunes sisteminin |gunes sistemindeki )?en kucuk gezegen(?: .*)?", "En küçük gezegen Merkür."), Olay("(?:dunyanin )?en buyuk ulke(?:si)?(?: (?:hangisi|neresi|ne))?", "Yüzölçümü en büyük ülke Rusya."),
        Olay("roma(?: imparatorlugu)? ne zaman yikildi", "Batı Roma 476'da, Doğu Roma (Bizans) 1453'te yıkıldı."),
        Olay("(?:dunyanin )?en yuksek dag(?:i)?(?: (?:ne|nedir|hangisi|neresi|hangi dag))?|dunyanin en yuksek dagi .*|everest\\w* (?:kac metre|yuksekligi).*", "Dünyanın en yüksek dağı Everest, 8849 metre."), Olay("(?:insan(?:da|in)? )?(?:vucud\\w* )?kac kemik\\w*(?: var.*)?|insan vucudunda kac kemik\\w*(?: var.*)?", "Yetişkin bir insanda 206 kemik var."),
        Olay("istiklal marsi\\w* kim (?:yazdi|yazmis\\w*)|istiklal marsi\\w* (?:yazari|sairi)(?: .*)?", "İstiklal Marşı'nı Mehmet Akif Ersoy yazdı, Osman Zeki Üngör besteledi."),
    )

    private const val NE = "(?: (?:ne|nedir|kac|kactir|hangisi|nere|neresi|neresidir|hangi il|hangi sehir|soyle|neyin))*"

    /** Plaka numarası; "izmit" 41'dir. */
    fun il(ad: String): Int? = IL_ADI[ad] ?: ILLER.indexOfFirst { sade(it) == ad }.takeIf { it >= 0 }?.plus(1)

    fun bil(t: String): String? {
        plaka(t)?.let { return it }
        alanKodu(t)?.let { return it }
        boya(t)?.let { return it }
        element(t)?.let { return it }
        Regex("(.+?) (?:kimyasal )?formulu$NE").matchEntire(t)?.let { m -> (iyeliksiz(m.groupValues[1]) + m.groupValues[1].removeSuffix("yun")).firstNotNullOfOrNull { FORMUL[it] }?.let { return "Formülü $it." } }
        if (Regex("(?:turkiye(?:de| nin|nin)? )?(?:toplam )?kac (?:il|sehir)(?:imiz|i|ler)?(?: var(?:dir)?)?").matches(t)) return "Türkiye'de 81 il var."
        if (t.split(' ').size > 9) return null
        // "Türkiye'nin" sadeleşince "turkiye nin" olur; ekler birleştirilerek de bakılır.
        val bitisik = t.replace(Regex("(?<=\\w{3}) (nin|nun|in|un|ni|nu|yi|yu|i|u|de|da|te|ta|deki|daki|ye|ya|e|a)\\b"), "$1")
        OLGULAR.firstOrNull { it.soz.matches(t) || it.soz.matches(bitisik) }?.let { return it.cevap }
        if (NE_ZAMAN.containsMatchIn(t)) return OLAYLAR.firstOrNull { it.soz.containsMatchIn(t) }?.cevap
        return null
    }

    /** Sırası [ILLER] ile aynıdır; İstanbul'un ikinci kodu 216 ayrıca bilinir. */
    private val ALAN = ("322 416 272 472 358 312 242 466 256 266 228 426 434 374 248 224 286 376 364 258 412 284 424 446 442 222 342 454 456 438 326 246 324 212 232 474 366 352 288 386 262 " +
        "332 274 422 236 344 482 252 436 384 388 452 464 264 362 484 368 346 282 356 462 428 414 276 432 354 372 382 458 338 318 488 486 378 478 476 226 370 348 328 380")
        .split(' ').map(String::toInt)

    /** "0216 neresi", "0312 nerenin kodu", "bursa alan kodu kaç". */
    private fun alanKodu(t: String): String? {
        Regex("0?([2-4]\\d\\d)(?: (?:alan|telefon|sehir))?(?: kodu)? (?:neresi\\w*|neren\\w*|hangi (?:il|sehir|sehrin|ilin|sehir\\w*|il\\w*))(?: (?:kodu|alan kodu|telefon kodu|numarasi))?(?: ?dir)?").matchEntire(t)?.let { m ->
            // "300 neresi" gibi bir söz kod sormuyor olabilir: başında sıfır ya da "kod" geçmeli.
            if (!t.startsWith("0") && "kod" !in t) return null
            val n = m.groupValues[1].toInt()
            return when (n) {
                212 -> "0212 İstanbul'un Avrupa yakası."
                216 -> "0216 İstanbul'un Anadolu yakası."
                392 -> "0392 Kuzey Kıbrıs."
                else -> ALAN.indexOf(n).takeIf { it >= 0 }?.let { "0$n ${ILLER[it]}." } ?: "0$n diye bir şehir kodu bilmiyorum."
            }
        }
        val il = Regex("(.{2,16}?)(?: (?:in|un|nin|nun|ilinin))? (?:alan|sehir|telefon) kodu(?: (?:kac|ne|nedir))?").matchEntire(t)?.groupValues?.get(1) ?: return null
        val i = iyeliksiz(il).firstNotNullOfOrNull(::il)?.minus(1) ?: return null
        return if (i == 33) "İstanbul'un Avrupa yakası 0212, Anadolu yakası 0216." else "${ILLER[i]} alan kodu 0${ALAN[i]}."
    }

    private fun plaka(t: String): String? {
        if (!Regex("\\bplaka").containsMatchIn(t)) return null
        val no = Regex("(?:turkiye(?:nin|de)? )?(?:plaka(?:si|sinin|li|nin)?(?: kodu| numarasi)? )?(\\d{1,2})(?: (?:plaka(?:si|li|nin)?(?: kodu)?|olan))*$NE").matchEntire(t)?.groupValues?.get(1)?.toInt()
        if (no != null) return if (no in 1..81) "%02d ${ILLER[no - 1]}.".format(no) else "$no diye bir il plakası yok; plakalar 81'e kadar."
        Regex("(\\d{1,2})(?: ?(?:un|in|nin|nun))? plaka(?:si)?(?: kodu)?(?: (?:hangi|nere\\w*)(?: (?:il\\w*|sehir\\w*))?)(?:dir)?").matchEntire(t)?.groupValues?.get(1)?.toInt()?.takeIf { it in 1..81 }?.let { return "%02d ${ILLER[it - 1]}.".format(it) }
        val ad = Regex("(.+?) (?:il )?(?:plaka(?:si|sinin|nin)?)(?: kodu| numarasi)?$NE").matchEntire(t)?.groupValues?.get(1) ?: return null
        return iyeliksiz(ad).firstNotNullOfOrNull(::il)?.let { "${ILLER[it - 1]} plakası %02d.".format(it) }
    }

    private fun element(t: String): String? {
        fun yaz(e: Triple<Int, String, String>) = "${e.third}: simgesi ${e.second}, atom numarası ${e.first}."
        Regex("(?:periyodik (?:tabloda|cetvelde) )?(?:atom numarasi )?(\\d{1,3}) ?(?:numarali |olan |inci |nci )*element$NE").matchEntire(t)?.let { m -> return ELEMENTLER.firstOrNull { it.first == m.groupValues[1].toInt() }?.let(::yaz) }
        Regex("([a-z]{1,2}) (?:hangi element\\w*(?: simgesi)?|(?:elementi|simgesi)(?: hangi element\\w*)?$NE)").matchEntire(t)?.let { m -> return ELEMENTLER.firstOrNull { sade(it.second) == m.groupValues[1] }?.let(::yaz) }
        val ad = Regex("(.+?)(?: elementi| elementinin)? (?:kimyasal )?(?:simgesi|sembolu|atom numarasi)$NE").matchEntire(t)?.groupValues?.get(1) ?: return null
        return iyeliksiz(ad).firstNotNullOfOrNull { a -> ELEMENTLER.firstOrNull { sade(it.third) == a } }?.let(::yaz)
    }

    /** "Yılın kaçıncı günü", "hangi haftadayız". */
    fun takvim(t: String, g: LocalDate): String? = when {
        Regex("(?:bugun )?(?:yilin|senenin) kacinci gunu\\w*(?: bugun)?").matches(t) -> "Bugün yılın ${g.dayOfYear}. günü. Yılın bitmesine ${ChronoUnit.DAYS.between(g, LocalDate.of(g.year, 12, 31))} gün var."
        Regex("(?:bugun )?haftanin kacinci gunu\\w*(?: bugun)?").matches(t) -> "Haftanın ${g.dayOfWeek.value}. günü."
        Regex("(?:yilin )?(?:kacinci|hangi) hafta(?:dayiz|sindayiz|si)?(?: bu)?").matches(t) -> "Yılın ${g.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}. haftasındayız."
        else -> null
    }

    private fun sorular(s: String) = s.trimIndent().lines().map { it.split('|') }.map { p -> Ogretmen.Soru(p[0], p[1].split('/').map(::sade), p[2]) }
    /** Soru | kabul edilen cevaplar | doğrusu. */
    private val TARIH = sorular("""
        İstanbul hangi yıl fethedildi?|1453|İstanbul 1453'te fethedildi.
        İstanbul'u hangi padişah fethetti?|fatih/fatih sultan mehmet/2 mehmet/mehmet|İstanbul'u Fatih Sultan Mehmet fethetti.
        Cumhuriyet hangi yıl ilan edildi?|1923|Cumhuriyet 1923'te ilan edildi.
        Malazgirt Savaşı hangi yıl yapıldı?|1071|Malazgirt Savaşı 1071'de yapıldı.
        Atatürk hangi şehirde doğdu?|selanik/selanikte|Atatürk Selanik'te doğdu.
        Atatürk hangi yıl Samsun'a çıktı?|1919|Atatürk 1919'da Samsun'a çıktı.
        Türkiye Büyük Millet Meclisi hangi yıl açıldı?|1920|Meclis 23 Nisan 1920'de açıldı.
        Lozan Antlaşması hangi yıl imzalandı?|1923|Lozan 1923'te imzalandı.
        İstiklal Marşı'nı kim yazdı?|mehmet akif ersoy/mehmet akif/akif ersoy|İstiklal Marşı'nı Mehmet Akif Ersoy yazdı.
        Yeni Türk harfleri hangi yıl kabul edildi?|1928|Harf devrimi 1928'de yapıldı.
        Birinci Dünya Savaşı hangi yıl başladı?|1914|Birinci Dünya Savaşı 1914'te başladı.
        İkinci Dünya Savaşı hangi yıl bitti?|1945|İkinci Dünya Savaşı 1945'te bitti.
        Osmanlı Devleti'nin kurucusu kimdir?|osman bey/osman gazi/osman/1 osman|Osmanlı'nın kurucusu Osman Bey.
        Fransız İhtilali hangi yıl başladı?|1789|Fransız İhtilali 1789'da başladı.
        Kavimler Göçü hangi yıl başladı?|375|Kavimler Göçü 375'te başladı.
        TBMM'nin ilk başkanı kimdir?|mustafa kemal/ataturk/mustafa kemal ataturk|Meclisin ilk başkanı Mustafa Kemal.
        Son Osmanlı padişahı kimdir?|vahdettin/vahideddin/6 mehmet/mehmet vahdettin|Son padişah VI. Mehmet Vahdettin.
        Saltanat hangi yıl kaldırıldı?|1922|Saltanat 1 Kasım 1922'de kaldırıldı.
        Halifelik hangi yıl kaldırıldı?|1924|Halifelik 3 Mart 1924'te kaldırıldı.
        Türk kadını milletvekili seçme ve seçilme hakkını hangi yıl aldı?|1934|Bu hak 1934'te verildi.
        Soyadı Kanunu hangi yıl çıktı?|1934|Soyadı Kanunu 1934'te çıktı.
        Türk Medeni Kanunu hangi yıl kabul edildi?|1926|Medeni Kanun 1926'da kabul edildi.
        Çanakkale Deniz Zaferi hangi yıl kazanıldı?|1915|Çanakkale Deniz Zaferi 18 Mart 1915'te kazanıldı.
        Büyük Taarruz hangi yıl yapıldı?|1922|Büyük Taarruz 26 Ağustos 1922'de başladı.
        Mudanya Ateşkesi hangi yıl imzalandı?|1922|Mudanya Ateşkesi 11 Ekim 1922'de imzalandı.
        Mondros Ateşkesi hangi yıl imzalandı?|1918|Mondros 30 Ekim 1918'de imzalandı.
        Osmanlı Devleti hangi yıl kuruldu?|1299|Osmanlı'nın kuruluşu 1299 kabul edilir.
        Tanzimat Fermanı hangi yıl ilan edildi?|1839|Tanzimat Fermanı 1839'da ilan edildi.
        Ankara hangi yıl başkent oldu?|1923|Ankara 13 Ekim 1923'te başkent oldu.
        İlk Türk devletlerinde hükümdara Tanrı'nın verdiğine inanılan yönetme yetkisine ne denir?|kut|Buna kut denir.
        Malazgirt'te Selçuklu ordusunu kim yönetti?|alparslan/alp arslan/sultan alparslan|Selçuklu ordusunu Alparslan yönetti.
        Atatürk hangi yıl hayatını kaybetti?|1938|Atatürk 10 Kasım 1938'de hayatını kaybetti.
        Mimar Sinan'ın Edirne'deki ustalık eseri hangi cami?|selimiye/selimiye camii/selimiye cami|Ustalık eseri Selimiye Camii.
    """)
    private val GENEL = TARIH + sorular("""
        Güneş'e en yakın gezegen hangisi?|merkur|Güneş'e en yakın gezegen Merkür.
        En büyük gezegen hangisi?|jupiter|En büyük gezegen Jüpiter.
        Türkiye'nin en yüksek dağı hangisi?|agri/agri dagi|Türkiye'nin en yüksek dağı Ağrı Dağı.
        Türkiye'nin en büyük gölü hangisi?|van/van golu|Türkiye'nin en büyük gölü Van Gölü.
        Dünyanın en yüksek dağı hangisi?|everest/everest dagi|En yüksek dağ Everest.
        Dünyanın en büyük okyanusu hangisi?|buyuk okyanus/pasifik/pasifik okyanusu|En büyük okyanus Büyük Okyanus, yani Pasifik.
        Suyun formülü nedir?|h2o/h 2 o|Suyun formülü H2O.
        Bir düzine kaç tanedir?|12|Bir düzine 12 tane.
        Üçgenin iç açıları toplamı kaç derecedir?|180|Üçgenin iç açıları 180 derece eder.
        Örümceğin kaç bacağı vardır?|8|Örümceğin 8 bacağı var.
        Türkiye'de kaç il var?|81|Türkiye'de 81 il var.
        Gökkuşağında kaç renk sayılır?|7|Gökkuşağında 7 renk sayılır.
        En küçük asal sayı kaçtır?|2|En küçük asal sayı 2.
        Kanımızda oksijeni hangi hücreler taşır?|alyuvar/alyuvarlar/kirmizi kan hucreleri/eritrosit|Oksijeni alyuvarlar taşır.
        Bitkiler fotosentezde hangi gazı alır?|karbondioksit/karbon dioksit/co2|Bitkiler karbondioksit alır.
        Mona Lisa'yı kim yaptı?|leonardo da vinci/da vinci/leonardo|Mona Lisa'yı Leonardo da Vinci yaptı.
        Yer çekimi yasasını bulan bilim insanı kim?|newton/isaac newton|Yer çekimi yasasını Newton buldu.
        Satrançta kaç kare vardır?|64|Satranç tahtasında 64 kare var.
        Futbolda bir takım sahaya kaç kişi çıkar?|11|Bir futbol takımı 11 kişi çıkar.
        Türkiye'nin en uzun nehri hangisi?|kizilirmak|Türkiye'nin en uzun nehri Kızılırmak.
    """)
    fun tarihSorusu(sec: (Int) -> Int): Ogretmen.Soru = TARIH[sec(TARIH.size)]
    fun genelSoru(sec: (Int) -> Int): Ogretmen.Soru = GENEL[sec(GENEL.size)]

    private val AY_ADI = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
    private val MEVSIM = mapOf("ilkbahar" to "Mart, Nisan, Mayıs", "yaz" to "Haziran, Temmuz, Ağustos", "sonbahar" to "Eylül, Ekim, Kasım", "kis" to "Aralık, Ocak, Şubat")
    private const val AY_DONGUSU = 29.530588853
    /** Yeni aydan bu yana geçen gün, akşam vakti; ortalama döngüyle, yarım gün kadar şaşabilir. */
    internal fun ayYasi(g: java.time.LocalDate): Double = ((g.toEpochDay() + 0.75 - (java.time.LocalDate.of(2000, 1, 6).toEpochDay() + 0.76)) % AY_DONGUSU + AY_DONGUSU) % AY_DONGUSU
    private fun ayEvresi(g: java.time.LocalDate): String {
        val y = ayYasi(g)
        val ad = when {
            y < 1.5 || y > AY_DONGUSU - 1.5 -> "yeni ay; gökte neredeyse görünmez"
            y < 6 -> "hilal, büyüyor"
            y < 8.8 -> "ilk dördün; yarısı aydınlık"
            y < 13.3 -> "şişkin ay, dolunaya doğru büyüyor"
            y < 16.3 -> "dolunay"
            y < 20.7 -> "şişkin ay, küçülüyor"
            y < 23.6 -> "son dördün; yarısı aydınlık"
            else -> "hilal, küçülüyor"
        }
        return "Ay bu gece: $ad."
    }
    /** Aylar, mevsimler, artık yıl. */
    fun aylar(t: String, bugun: java.time.LocalDate): String? {
        fun ay(s: String) = AY_ADI.indexOfFirst { sade(it) == s }.takeIf { it >= 0 }
        fun artik(y: Int) = java.time.Year.isLeap(y.toLong())
        Regex("(?:bu )?(\\w+)(?: ayi)?(?: (?:kac gun(?: ceker| surer| var)?|kac ceker))").matchEntire(t)?.let { m ->
            val i = ay(m.groupValues[1]) ?: if (t.startsWith("bu ay")) bugun.monthValue - 1 else return@let
            return if (i == 1) "Şubat 28 gün, artık yıllarda 29. ${bugun.year} yılında ${if (artik(bugun.year)) 29 else 28}." else "${AY_ADI[i]} ${java.time.Month.of(i + 1).maxLength()} gün."
        }
        Regex("(\\w+)(?: ayi)? (?:kacinci ay|yilin kacinci ayi)(?:dir)?").matchEntire(t)?.let { m -> ay(m.groupValues[1])?.let { return "${AY_ADI[it]} yılın ${it + 1}. ayı." } }
        Regex("(?:yilin )?(\\d{1,2})\\.? ay(?:i)?(?: (?:hangisi|ne|hangi ay|nedir))+").matchEntire(t)?.let { m -> return AY_ADI.getOrNull(m.groupValues[1].toInt() - 1)?.let { "${m.groupValues[1]}. ay $it." } }
        Regex("(ilkbahar|yaz|sonbahar|kis)(?: mevsimi)? (?:aylari|hangi aylar\\w*)(?: (?:neler|ne|hangileri|hangisi))?").matchEntire(t)?.let { m -> return "${MEVSIM.getValue(m.groupValues[1])}." }
        if (Regex("(?:simdi |su an(?:da)? )?hangi mevsim(?:deyiz|de)?|(?:su an(?:da)? |simdi )?mevsim(?:lerden)? ne").matches(t)) return MEVSIM.entries.first { AY_ADI[bugun.monthValue - 1] in it.value }.key.let { if (it == "kis") "Kış" else it.replaceFirstChar { h -> h.titlecase(TR) } } + " mevsimindeyiz."
        if (Regex("(?:bugun |bu gece |su an(?:da)? )?(?:ay (?:hangi (?:evrede|evresinde|safhada)|evresi(?: (?:ne|nedir))?|ne durumda)|ayin (?:evresi|hangi evresindeyiz|hali|sekli)(?: (?:ne|nedir))?|dolunay (?:var mi|mi))(?: bugun| bu gece)?").matches(t)) return ayEvresi(bugun)
        if (Regex("(?:bir sonraki |sonraki |siradaki )?dolunay (?:ne zaman|hangi gun|kac gun sonra)").matches(t)) {
            fun uzak(g: java.time.LocalDate) = kotlin.math.abs(ayYasi(g) - AY_DONGUSU / 2)
            // Bu geceki dolunay, gelecek ayınki az daha yakın düştü diye atlanmasın.
            val d = (0L..30L).map { bugun.plusDays(it) }.first { uzak(it) < 1.5 }.let { ilk -> (0L..2L).map { ilk.plusDays(it) }.minBy(::uzak) }
            return "Yaklaşık ${d.dayOfMonth} ${AY_ADI[d.monthValue - 1]}; bir gün oynayabilir."
        }
        if (Regex("mevsimler(?: (?:neler|hangileri|say))?|kac mevsim var").matches(t)) return "Dört mevsim var: ilkbahar, yaz, sonbahar, kış."
        if (Regex("(?:bir sonraki |sonraki )?artik yil(?: ne zaman| hangi yil)").matches(t)) return "Sıradaki artık yıl ${(bugun.year..bugun.year + 8).first(::artik)}. O yıl Şubat 29 gün çeker."
        Regex("(\\d{4}) (?:kac gun(?: ceker)?)").matchEntire(t)?.let { m -> val y = m.groupValues[1].toInt(); return if (artik(y)) "$y artık yıl: 366 gün." else "$y artık yıl değil: 365 gün." }
        if (Regex("(?:haftanin )?gunler(?:i|in|inin)? ingilizce(?:si|leri)?(?: (?:ne|neler|say|soyle))?").matches(t)) return "Pazartesi Monday, salı Tuesday, çarşamba Wednesday, perşembe Thursday, cuma Friday, cumartesi Saturday, pazar Sunday."
        if (Regex("aylar(?:in)? ingilizce(?:si|leri)?(?: (?:ne|neler|say|soyle))?").matches(t)) return "January, February, March, April, May, June, July, August, September, October, November, December."
        if (Regex("mevsimler(?:in)? ingilizce(?:si|leri)?(?: (?:ne|neler|say|soyle))?").matches(t)) return "İlkbahar spring, yaz summer, sonbahar autumn, kış winter."
        if (Regex("renkler(?:in)? ingilizce(?:si|leri)?(?: (?:ne|neler|say|soyle))?").matches(t)) return "Kırmızı red, mavi blue, sarı yellow, yeşil green, turuncu orange, mor purple, pembe pink, siyah black, beyaz white, kahverengi brown, gri gray."
        return null
    }

    private val BOYA = mapOf(setOf("mavi", "sari") to "yeşil", setOf("kirmizi", "sari") to "turuncu", setOf("kirmizi", "mavi") to "mor", setOf("kirmizi", "beyaz") to "pembe", setOf("siyah", "beyaz") to "gri", setOf("mavi", "beyaz") to "açık mavi", setOf("kirmizi", "yesil") to "kahverengi", setOf("kirmizi", "siyah") to "bordo", setOf("mor", "sari") to "kahverengi", setOf("mavi", "turuncu") to "kahverengi")
    /** "Mavi ile sarı karışınca ne olur". */
    private fun boya(t: String): String? {
        val m = Regex("(\\w+)(?: (?:ile|ve|la|yla|arti))? (\\w+)(?: rengi)? (?:kari\\w+|birles\\w+)(?: (?:ne|hangi renk)(?: renk)?(?: (?:olur|cikar))?)?").matchEntire(t) ?: return null
        return BOYA[m.groupValues.drop(1).toSet()]?.let { "Boyada ${it} olur." }
    }

    fun plakaSorusu(sec: (Int) -> Int): Ogretmen.Soru = sec(81).let { i -> Ogretmen.Soru("%02d hangi ilin plakası?".format(i + 1), listOf(sade(ILLER[i])) + IL_ADI.filterValues { it == i + 1 }.keys, "%02d ${ILLER[i]}.".format(i + 1)) }
    fun elementSorusu(sec: (Int) -> Int): Ogretmen.Soru = ELEMENTLER[sec(ELEMENTLER.size)].let { Ogretmen.Soru("${it.second} hangi elementin simgesi?", listOf(sade(it.third)), "${it.second}, ${it.third.lowercase(TR)}.") }
}
