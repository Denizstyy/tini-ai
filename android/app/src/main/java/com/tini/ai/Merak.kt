package com.tini.ai

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Çok sorulan "neden, nasıl" soruları, ülke ve bayraklar, burç, yaşanan gün, İngilizce kelime öğretme. Zihin bunlarda bekletiyor, kimi zaman da uyduruyor. */
internal object Merak {
    fun bil(t: String, bugun: LocalDate, sec: (Int) -> Int): String? {
        if (t.split(' ').size > 12) return null
        return neden(t) ?: ulke(t) ?: burc(t) ?: yasanan(t, bugun) ?: kelime(t, sec) ?: carpimTablosu(t) ?: ucgen(t) ?: cokgen(t) ?: ingilizceSay(t)
    }

    private fun neden(t: String): String? {
        val s = t.replace(Regex("^(?:peki |ya |acaba |tini |sence )+|(?: acaba| ki| peki| kisaca)+$"), "")
        return NEDENLER.firstOrNull { (kok, _) -> kok.all { it.containsMatchIn(s) } }?.takeIf { s.split(' ').size <= 7 }?.second
    }

    /** "Zürafa boyun neden | cevap": baştaki sözlerin hepsi soruda geçmeli. */
    private val NEDENLER: List<Pair<List<Regex>, String>> = """
        zurafa\w* boy\w*, neden|niye|nicin|uzun mu = Zürafanın uzun boynu, başka hayvanların yetişemediği yüksek dallardaki yapraklara ulaşmasını sağlar. Erkekler boyunlarıyla güç yarışı da yapar. Boynunda bizim gibi yalnız yedi omur vardır.
        gokyuzu\w*|gok, mavi, neden|niye|nicin = Güneş ışığı havadaki moleküllere çarpıp saçılır. Mavi ışık kırmızıdan çok daha fazla saçıldığı için gökyüzünün her yanından gözümüze mavi gelir.
        gun batimi\w*|gunes batarken|gunbatimi\w*, kirmizi|turuncu|kizil, neden|niye|nicin = Güneş batarken ışığı havada daha uzun yol alır. Mavi ışık yolda saçılıp dağılır, gözümüze daha çok kırmızı ve turuncu ulaşır.
        deniz|denizler|deniz suyu, tuzlu, neden|niye|nicin = Yağmur ve ırmaklar kayalardan çözdükleri mineralleri denize taşır. Su buharlaşır ama tuz kalır; milyonlarca yılda birikir.
        deniz|denizler|okyanus\w*, mavi, neden|niye|nicin = Su, ışığın kırmızı kısmını daha çok emer, maviyi geri yansıtıp saçar. Gökyüzünün rengi de yüzeyde yansır.
        uzay\w*, ses, var|duyul\w*|yayil\w*|cik\w* = Hayır, uzayda ses duyulmaz. Ses yayılmak için hava, su ya da katı gibi bir ortam ister; uzay neredeyse boşluktur.
        hickir\w*, neden|niye|nicin|gec\w* = Hıçkırık, diyafram kasının istemsiz kasılmasıdır. Çoğu birkaç dakikada kendiliğinden geçer. Nefesini kısa süre tutmak ya da yavaşça su içmek yardım edebilir. İki günü geçerse doktora gidilir.
        ruya\w*, neden|niye|nicin|nasil = Rüyaları en çok gözlerin hızlı oynadığı REM uykusunda görürüz. Nedeni tam bilinmiyor; beynin gün içindeki anı ve duyguları işlediği düşünülüyor.
        gok gurul\w*|gokgurul\w*|gok gurle\w*, neden|niye|nicin|nasil = Yıldırım ve şimşek havayı bir anda çok ısıtır. Hava patlar gibi genleşir, bu ses gök gürültüsüdür. Işık sesten hızlı olduğu için önce şimşeği görürüz.
        simsek|yildirim, nasil|neden, olus\w*|olur|cakar|duser = Bulutta buz ve su tanecikleri çarpışır, artı ve eksi yükler ayrılır. Fark çok büyüyünce elektrik boşalır. Bulutlar arasında olana şimşek, yere inene yıldırım denir.
        gokkusagi\w*, nasil|neden = Güneş ışığı yağmur damlalarına girince kırılır, içeride yansır ve renklerine ayrılıp çıkar. Güneş arkandayken karşıdaki yağmurda görürsün.
        yaprak\w*, sarar\w*|dok\w*|renk\w*, neden|niye|nicin = Sonbaharda gün kısalınca ağaç yeşil klorofili üretmeyi bırakır; alttaki sarı ve turuncu renkler ortaya çıkar. Yaprağı döken ağaç kışın suyunu korur.
        kar, nasil|neden, olus\w*|yagar = Bulutta su buharı donup buz kristali olur. Kristaller birleşip kar tanesi olarak düşer; aradaki hava da soğuksa erimeden yere ulaşır.
        dolu, nasil|neden, olus\w*|yagar = Fırtına bulutunda su damlaları yukarı aşağı savrulurken kat kat donar. Hava akımı taşıyamayacak kadar ağırlaşınca dolu olarak düşer.
        ruzgar, nasil|neden, olus\w*|eser = Güneş yeryüzünü her yerde eşit ısıtmaz. Hava, basıncın yüksek olduğu yerden alçak olduğu yere akar; bu akış rüzgârdır.
        yildiz\w*, neden|niye|nicin, parl\w*|kirp\w*|yanip = Yıldızlar çekirdeklerindeki füzyonla ışık yayar. Işık havadan geçerken titrediği için bize göz kırpıyor gibi görünür.
        ucak\w*, nasil, uc\w*|havada = Motor uçağı ileri iter. Kanatların biçimi ve açısı havayı aşağı yönlendirir, bu da uçağı yukarı iten kaldırma kuvvetini oluşturur.
        gemi\w*, nasil|neden, bat\w*|yuz\w*|100\w*|dur\w* = Gemi, ağırlığı kadar suyu yana iter; su da onu aynı kuvvetle yukarı kaldırır. İçi hava dolu olduğu için ortalama yoğunluğu sudan azdır.
        buz, neden|niye|nicin, yuz\w*|100\w*|bat\w* = Su donunca genleşir, aynı ağırlık daha çok yer kaplar. Buzun yoğunluğu sudan az olduğu için yüzer.
        sogan\w*, neden|niye|nicin, agla\w*|goz\w*|yas\w* = Soğan kesilince havaya tahriş edici bir gaz çıkar. Göz kendini korumak için yaş üretir. Soğanı önce soğutmak ve keskin bıçak kullanmak azaltır.
        kedi\w*, neden|niye|nicin, mirla\w*|mirilda\w*|gurul\w* = Kediler çoğu zaman rahat ve mutluyken mırlar; hasta ya da korkmuşken kendilerini yatıştırmak için de mırlayabilir.
        kedi\w*, neden|niye|nicin|nasil, dort ayak\w*|ayakustu = Kedilerin iç kulağı düşerken yönünü hemen anlar, esnek omurgaları havada dönmelerini sağlar. Yine de yüksekten düşmek onları yaralar.
        kopek\w*, neden|niye|nicin, kuyru\w* = Köpekler kuyruklarıyla duygularını belli eder. Gevşek, geniş sallama genelde sevinçtir; dik ve gergin sallama huzursuzluk da olabilir.
        flamingo\w*, neden|niye|nicin, pembe\w* = Flamingolar yedikleri alg ve küçük karideslerdeki boyar maddeler yüzünden pembeleşir. Yavruları gridir.
        yarasa\w*, neden|niye|nicin, bas asagi|bas asa\w*|ters = Yarasalar yerden kolay havalanamaz; baş aşağı asılıyken kendini bırakıp hemen uçar. Ayaklarındaki kirişler asılıyken kilitlenir, yorulmazlar.
        ari\w*, nasil|neden, bal = İşçi arılar çiçeklerden nektar toplar, kovanda birbirine aktarıp enzim katar. Kanat çırparak suyunu uçururlar, koyulaşınca bal olur. Bal kışlık besinleridir.
        dinozor\w*, neden|nasil|niye|ne zaman, yok|oldu|oldul\w*|tuken\w* = En çok kabul edilen açıklama, yaklaşık 66 milyon yıl önce Meksika kıyısına dev bir göktaşının çarpması. Kuşlar, dinozorların yaşayan torunlarıdır.
        parmak\w*, neden|niye|nicin, buru\w*|kiris\w* = Suda uzun kalınca sinirler parmak ucundaki damarları daraltır ve deri kırışır. Islak şeyleri daha iyi tutmamıza yaradığı düşünülüyor.
        neden|niye|nicin, terle\w*|terler\w* = Terin buharlaşması deriden ısı alır, böylece vücut serinler.
        neden|niye|nicin, uyu\w*|uyku\w*, gerek\w*|ihtiya\w*|uyuruz|uyuyoruz|onemli = Uykuda beden onarılır, beyin öğrendiklerini kalıcı kılar, bağışıklık güçlenir. 13-18 yaşta günde 8-10 saat önerilir.
        ay, neden|niye|nicin|nasil, sekil\w*|bicim\w*|degis\w*|hilal = Ay hep aynı yuvarlaktır. Dünya'nın çevresinde dolanırken Güneş'in aydınlattığı yüzünün farklı kısmını görürüz; evreler böyle oluşur.
        gunes, tutul\w*, nasil|neden|nedir = Ay, Dünya ile Güneş'in arasına girince gölgesi Dünya'ya düşer; buna Güneş tutulması denir. Çıplak gözle bakılmaz, özel gözlük gerekir.
        ay tutul\w*, nasil|neden|nedir = Dünya, Güneş ile Ay'ın arasına girince Ay gölgede kalır ve kızıllaşır. Bakmak zararsızdır.
        gelgit\w*|med cezir, nasil|neden|nedir = Ay'ın, biraz da Güneş'in çekimi deniz suyunu kabartır. Dünya döndükçe kıyılarda su günde genelde iki kez yükselip alçalır.
        wifi|wi fi|kablosuz internet, nasil calis\w* = Modem interneti radyo dalgalarına çevirip yayar, telefonun anteni bu dalgaları alıp yeniden veriye çevirir. Duvarlar dalgayı zayıflatır.
        mikrodalga\w*, nasil = Mikrodalga fırın, yiyecekteki su moleküllerini hızla titreştirir; bu hareket ısıya dönüşür. Metal kap konmaz, kıvılcım çıkarır.
        yapay zeka\w*, nasil calis\w*|nasil ogren\w* = Yapay zekâ çok sayıda örnekteki örüntüleri öğrenir ve yeni soruda en uygun cevabı tahmin eder. İnsan gibi anlamaz, bazen yanlış da söyler; önemli şeyleri kontrol etmek gerekir.
    """.trimIndent().lines().map { l -> l.substringBefore(" = ").split(", ").map { Regex("(?:^| )(?:${it.trim()})(?= |$)") } to l.substringAfter(" = ").trim() }

    private fun ulke(t: String): String? {
        if (Regex("(?:dunyanin )?en kalabalik ulke(?:si)?(?: (?:hangisi|neresi|ne|hangi ulke))?|nufusu en (?:cok|fazla) olan ulke(?: .*)?|dunyada en cok insan\\w* (?:hangi ulkede|nerede)(?: .*)?").matches(t)) return "Dünyanın en kalabalık ülkesi Hindistan; 2023'te Çin'i geçti."
        if (Regex("(?:gunes sisteminin |gunes sisteminde(?:ki)? )?hangi gezegen en buyuk(?:tur)?|en buyuk gezegen(?: .*)?").matches(t)) return "En büyük gezegen Jüpiter."
        if (Regex("(?:dunyanin )?en kucuk ulke(?:si)?(?: (?:hangisi|neresi|ne))?").matches(t)) return "Dünyanın en küçük ülkesi Vatikan."
        if (Regex("istanbul\\w*(?: (?:u|un|nun))? (?:kacta|kac yilinda|hangi yil\\w*|ne zaman|hangi tarihte) (?:fethedildi|alindi|fethedilmistir)|istanbul\\w*(?: un| nun)? fethi (?:ne zaman|hangi yil\\w*|kac\\w*|hangi tarihte)(?: .*)?").matches(t)) return "İstanbul 29 Mayıs 1453'te, II. Mehmet döneminde fethedildi."
        Regex("(.+?) hangi kita(?:da|dadir|da yer alir|da bulunur)").matchEntire(t)?.let { m ->
            val ad = m.groupValues[1]
            KITALAR.entries.firstOrNull { (_, l) -> l.any { sade(it) == ad } }?.let { (k, l) -> return "${l.first { sade(it) == ad }}, $k." }
        }
        val ad = (Regex("(.+?) bayra(?:gi|ginin|ginda) (?:ne renk\\w*|hangi renk\\w*|rengi\\w*|renkleri\\w*|nasil)(?: .*)?").matchEntire(t) ?: return null).groupValues[1]
        return iyeliksiz(ad).firstNotNullOfOrNull { BAYRAK[it] }?.let { "$it." }
    }

    private fun burc(t: String): String? {
        val m = Regex("(?:ben |benim )?(?:burcum (?:ne|nedir) )?(\\d{1,2}) (\\w+)(?: (?:19|20)\\d\\d)?(?: (?:dogumluyum|dogumlu\\w*|da dogdum|de dogdum|ta dogdum|te dogdum|dogumlular\\w*|tarihinde dogdum))?(?: (?:burcum|burcu|hangi burc|ne burcu)(?: (?:ne|nedir|hangisi))?)?").matchEntire(t) ?: return null
        if ("burc" !in t) return null
        val ay = AYLAR.indexOf(m.groupValues[2]) + 1
        val gun = m.groupValues[1].toInt()
        if (ay == 0 || gun !in 1..31) return null
        val (ad, _) = BURCLAR.last { (_, bas) -> bas <= ay * 100 + gun }
        return "$ad burcu. Burçlar eğlencelik; kişiliği belirlediğine dair bilimsel kanıt yok."
    }

    /** "3 Mart 2011'de doğdum, kaç gündür yaşıyorum". */
    private fun yasanan(t: String, bugun: LocalDate): String? {
        if (!Regex("kac gun(?:dur|luk)?\\b").containsMatchIn(t) || !Regex("\\byas[ai]\\w*|\\bgunlugum\\b|kac gunlu[kg]").containsMatchIn(t)) return null
        val m = Regex("\\b(\\d{1,2}) (\\w+) ((?:19|20)\\d\\d)\\b").find(t) ?: return "Doğum tarihini de söyle: \"3 Mart 2011'de doğdum, kaç gün yaşadım\" gibi."
        val g = try { LocalDate.of(m.groupValues[3].toInt(), AYLAR.indexOf(m.groupValues[2]) + 1, m.groupValues[1].toInt()) } catch (e: java.time.DateTimeException) { return null }
        val n = ChronoUnit.DAYS.between(g, bugun)
        return if (n <= 0) null else "${"%,d".format(TR, n)} gün olmuş, yaklaşık ${"%,d".format(TR, ChronoUnit.WEEKS.between(g, bugun))} hafta."
    }

    private fun kelime(t: String, sec: (Int) -> Int): String? {
        val m = Regex("(?:bana )?(?:gunun |bugunun )(?:ingilizce )?kelimesi(?:ni)?(?: (?:ne|nedir|soyle\\w*|ogret\\w*))?|(?:bana )?(?:(\\d{1,2}|bir|birkac)(?: tane)? )?(?:yeni )?(?:(\\d{1,2}|bir|birkac)(?: tane)? )?ingilizce kelime(?:ler)? (?:ogret|soyle|ver|say)\\w*(?: misin)?").matchEntire(t) ?: return null
        val n = when (val s = m.groupValues[1] + m.groupValues[2]) { "", "bir" -> 1; "birkac" -> 3; else -> s.toIntOrNull()?.coerceIn(1, 10) ?: 1 }
        val bas = sec(Ogretmen.KELIMELER.size)
        // Aralıklı alınır ki yan yana duran benzer kelimeler gelmesin.
        val l = List(n) { Ogretmen.KELIMELER[(bas + it * 17) % Ogretmen.KELIMELER.size] }.distinct()
        return if (n == 1) "${l[0].first}: ${l[0].second.joinToString(", ")}. Bir cümlede kullanmayı dene." else l.joinToString("; ", postfix = ".") { "${it.first}: ${it.second[0]}" }
    }

    /** "7'ler tablosu", "çarpım tablosu 7", "7 nin çarpım tablosu". */
    private fun carpimTablosu(t: String): String? {
        val m = Regex("(?:bana )?(?:carpim tablosu(?:nda)? (\\d{1,2})|(\\d{1,2})(?: ?(?:nin|nun|in|un|ler|lar|lerin|larin))* (?:carpim )?tablosu(?:nu)?)(?: (?:soyle|say|goster|yaz|ne|nedir|oku)\\w*)?(?: misin)?").matchEntire(t) ?: return null
        val n = (m.groupValues[1] + m.groupValues[2]).toInt().takeIf { it in 1..20 } ?: return null
        return (1..10).joinToString("\n") { "$n x $it = ${n * it}" }
    }

    /** İki açısı verilen üçgenin üçüncü açısı. */
    /** "Beşgenin iç açıları toplamı", "düzgün altıgenin bir iç açısı". */
    private fun cokgen(t: String): String? {
        val m = Regex("(?:1 |bir )?(duzgun )?(kare|dikdortgen|dortgen|paralelkenar|yamuk|eskenar dortgen|besgen|altigen|yedigen|sekizgen|dokuzgen|ongen|onikigen)(?: ?n?in)? (?:(1|bir) )?ic aci(?:si|lari|larinin|lar)?(?: ?n?in)?( toplam\\w*)?(?: (?:kac|ne|nedir|derece|kactir|kac derece(?:dir)?))*").matchEntire(t) ?: return null
        val ad = m.groupValues[2]
        val n = listOf("besgen", "altigen", "yedigen", "sekizgen", "dokuzgen", "ongen", "", "onikigen").indexOf(ad).let { if (it < 0) 4 else it + 5 }
        val toplam = (n - 2) * 180
        if (m.groupValues[3].isNotEmpty() && m.groupValues[4].isEmpty()) return if (ad == "kare" || ad == "dikdortgen") "Her iç açısı 90 derece." else if (n == 4) null else "Düzgün ${n}genin bir iç açısı ${Matematik.yaz(toplam / n.toDouble())} derece: $toplam ÷ $n.".replace("${n}genin", "$n kenarlı çokgenin")
        return "$toplam derece. $n kenarlı çokgende (n - 2) × 180 = ${n - 2} × 180 = $toplam."
    }

    /** "İngilizce 1'den 10'a kadar say". */
    private fun ingilizceSay(t: String): String? {
        val r = Sayilar.rakamla(t)
        val m = Regex("(?:ingilizce )?(?:(?:1|bir) ?(?:den|dan) )?(\\d{1,3}) ?(?:a|e|ya|ye)? (?:kadar )?(?:ingilizce )?(?:say|sayar misin|sayilar\\w*)").matchEntire(r)?.takeIf { "ingilizce" in r } ?: return null
        val son = m.groupValues[1].toInt()
        val bir = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen twenty".split(' ')
        if (son < 2 || son > 100) return null
        val ilk = "1-${minOf(son, 20)}: " + bir.take(son).joinToString(", ") + "."
        return if (son <= 20) ilk else "$ilk Sonra onluklar: ${"twenty thirty forty fifty sixty seventy eighty ninety".split(' ').take(minOf(son, 99) / 10 - 1).joinToString(", ")}${if (son == 100) ", one hundred" else ""}. Aradakiler yan yana gelir: 21 twenty-one, 35 thirty-five."
    }

    private fun ucgen(t: String): String? {
        if ("ucgen" !in t || "aci" !in t || !Regex("\\b(?:ucuncu|diger|oteki|kalan|obur)\\w*").containsMatchIn(t)) return null
        val n = Regex("\\d{1,3}").findAll(t.replace(Regex("\\b1 (?=ucgen)|\\b2 (?=(?:ic )?aci)"), "")).map { it.value.toInt() }.toList()
        if (n.size != 2 || n.any { it == 0 }) return null
        return if (n.sum() >= 180) "Bu iki açı bir üçgende olmaz; toplamları 180'den küçük olmalı." else "Üçüncü açı 180 - (${n[0]} + ${n[1]}) = ${180 - n.sum()} derece."
    }

    private val AYLAR = "ocak subat mart nisan mayis haziran temmuz agustos eylul ekim kasim aralik".split(' ')
    private val BURCLAR = listOf("Oğlak" to 101, "Kova" to 120, "Balık" to 219, "Koç" to 321, "Boğa" to 420, "İkizler" to 521, "Yengeç" to 621, "Aslan" to 723, "Başak" to 823, "Terazi" to 923, "Akrep" to 1023, "Yay" to 1122, "Oğlak" to 1222)
    private val KITALAR = mapOf(
        "Avrupa kıtasında" to "Almanya|Fransa|İtalya|İspanya|Portekiz|İngiltere|İrlanda|Hollanda|Belçika|Lüksemburg|İsviçre|Avusturya|Polonya|Çekya|Slovakya|Macaristan|Romanya|Bulgaristan|Yunanistan|Arnavutluk|Sırbistan|Hırvatistan|Slovenya|Bosna Hersek|Karadağ|Kosova|Kuzey Makedonya|İsveç|Norveç|Danimarka|Finlandiya|İzlanda|Estonya|Letonya|Litvanya|Ukrayna|Belarus|Moldova",
        "topraklarının çoğu Asya'da, Trakya kısmı Avrupa'da" to "Türkiye",
        "hem Avrupa'da hem Asya'da; topraklarının çoğu Asya'da, nüfusunun çoğu Avrupa'da" to "Rusya",
        "Asya kıtasında" to "Özbekistan|Türkmenistan|Kırgızistan|Tacikistan|İran|Irak|Suriye|Lübnan|Ürdün|Suudi Arabistan|Katar|Kuveyt|Umman|Yemen|Afganistan|Pakistan|Hindistan|Bangladeş|Nepal|Çin|Moğolistan|Japonya|Güney Kore|Kuzey Kore|Vietnam|Tayland|Malezya|Filipinler|Endonezya|İsrail|Filistin",
        "Afrika kıtasında" to "Libya|Tunus|Cezayir|Fas|Etiyopya|Kenya|Nijerya|Senegal|Somali|Sudan|Güney Afrika|Madagaskar",
        "topraklarının çoğu Afrika'da, Sina Yarımadası Asya'da" to "Mısır",
        "Kuzey Amerika kıtasında" to "Kanada|Meksika|Küba|Amerika|ABD|Amerika Birleşik Devletleri",
        "Güney Amerika kıtasında" to "Brezilya|Arjantin|Şili|Peru|Kolombiya|Venezuela|Uruguay|Paraguay|Bolivya|Ekvador",
        "Okyanusya'da" to "Avustralya|Yeni Zelanda",
    ).mapValues { it.value.split('|') }
    private val BAYRAK = ("turkiye=Kırmızı zeminde beyaz ay ve yıldız|italya=Dikey yeşil, beyaz ve kırmızı|fransa=Dikey mavi, beyaz ve kırmızı|almanya=Yatay siyah, kırmızı ve altın sarısı|ispanya=Kırmızı, sarı, kırmızı yatay şeritler; ortası daha geniş|ingiltere=Beyaz zeminde kırmızı haç; Birleşik Krallık bayrağı mavi, beyaz ve kırmızıdır|" +
        "hollanda=Yatay kırmızı, beyaz ve mavi|belcika=Dikey siyah, sarı ve kırmızı|irlanda=Dikey yeşil, beyaz ve turuncu|rusya=Yatay beyaz, mavi ve kırmızı|ukrayna=Üstü mavi, altı sarı|polonya=Üstü beyaz, altı kırmızı|avusturya=Yatay kırmızı, beyaz, kırmızı|isvicre=Kırmızı zeminde beyaz haç|yunanistan=Mavi beyaz şeritler ve köşede beyaz haç|" +
        "bulgaristan=Yatay beyaz, yeşil ve kırmızı|romanya=Dikey mavi, sarı ve kırmızı|macaristan=Yatay kırmızı, beyaz ve yeşil|isvec=Mavi zeminde sarı haç|norvec=Kırmızı zeminde beyaz kenarlı lacivert haç|danimarka=Kırmızı zeminde beyaz haç|finlandiya=Beyaz zeminde mavi haç|azerbaycan=Yatay mavi, kırmızı ve yeşil; ortasında beyaz ay yıldız|" +
        "japonya=Beyaz zeminde kırmızı daire|cin=Kırmızı zeminde biri büyük, dördü küçük beş sarı yıldız|hindistan=Yatay safran, beyaz ve yeşil; ortasında lacivert çark|guney kore=Beyaz zeminde kırmızı mavi daire ve dört köşede siyah çizgiler|kanada=Kırmızı, beyaz, kırmızı; ortasında kırmızı akçaağaç yaprağı|amerika=Kırmızı beyaz şeritler ve mavi köşede elli beyaz yıldız|abd=Kırmızı beyaz şeritler ve mavi köşede elli beyaz yıldız|" +
        "brezilya=Yeşil zeminde sarı eşkenar dörtgen ve içinde mavi küre|arjantin=Açık mavi, beyaz, açık mavi; ortasında güneş|meksika=Dikey yeşil, beyaz ve kırmızı; ortasında kartal").split('|').associate { it.substringBefore('=') to it.substringAfter('=') }
}
