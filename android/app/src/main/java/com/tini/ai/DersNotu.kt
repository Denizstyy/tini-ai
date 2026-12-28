package com.tini.ai

/**
 * Kısa ders notları. Tam sorulunca doğrudan söylenir; başka türlü sorulunca ("Malazgirt'in önemi ne", "bana Lozan'ı anlat")
 * zihne sorunun yanında verilir: küçük zihin tarih ve terimleri uyduruyor, önünde yazınca doğru anlatıyor.
 */
internal object DersNotu {
    val NOTLAR: Map<String, String> = """
        malazgirt savasi,malazgirt=Malazgirt Savaşı 26 Ağustos 1071'de Büyük Selçuklu Sultanı Alparslan ile Bizans İmparatoru Romen Diyojen arasında oldu. Selçuklular kazandı; Anadolu'nun kapıları Türklere açıldı.
        miryokefalon savasi,miryokefalon=Miryokefalon Savaşı 1176'da Anadolu Selçuklu Sultanı II. Kılıç Arslan ile Bizans arasında oldu. Selçuklular kazandı; Anadolu'nun Türk yurdu olduğu kesinleşti.
        kosedag savasi,kosedag=Kösedağ Savaşı 1243'te Anadolu Selçukluları ile Moğollar arasında oldu. Moğollar kazandı, Anadolu Selçuklu Devleti onlara bağlandı ve beylikler dönemi başladı.
        ankara savasi=Ankara Savaşı 1402'de Yıldırım Bayezid ile Timur arasında oldu. Timur kazandı; Osmanlı'da şehzadelerin taht kavgası olan Fetret Devri (1402-1413) başladı.
        istanbulun fethi,istanbul un fethi,istanbulu kim fethetti,istanbul ne zaman fethedildi=İstanbul'u 29 Mayıs 1453'te II. Mehmet (Fatih) aldı. Bizans İmparatorluğu sona erdi, şehir Osmanlı başkenti oldu; bu olay Orta Çağ'ın sonu, Yeni Çağ'ın başı sayılır.
        mohac savasi,mohac=Mohaç Savaşı 1526'da Kanuni Sultan Süleyman ile Macar Kralı II. Lajos arasında oldu. Osmanlı kısa sürede kazandı.
        karlofca antlasmasi,karlofca=Karlofça Antlaşması 1699'da imzalandı. Osmanlı ilk kez büyük ölçüde toprak kaybetti, gerileme dönemi başladı.
        lale devri=Lale Devri 1718 Pasarofça Antlaşması ile başlayıp 1730 Patrona Halil İsyanı ile bitti. III. Ahmet padişah, Nevşehirli Damat İbrahim Paşa sadrazamdı. İbrahim Müteferrika matbaayı kurdu.
        tanzimat fermani,tanzimat=Tanzimat Fermanı 3 Kasım 1839'da, Abdülmecid döneminde, Mustafa Reşit Paşa tarafından Gülhane'de okundu. Can, mal ve namus güvenliği, gelire göre vergi ve yasa önünde eşitlik sözü verdi.
        islahat fermani,islahat=Islahat Fermanı 1856'da, Abdülmecid döneminde ilan edildi. Müslüman olmayanların haklarını genişletti: devlet memuru olabilme, okul açabilme gibi.
        birinci mesrutiyet,1 mesrutiyet,kanuni esasi=Birinci Meşrutiyet 23 Aralık 1876'da II. Abdülhamit döneminde ilan edildi. Kanun-i Esasi ilk Osmanlı anayasasıdır.
        ikinci mesrutiyet,2 mesrutiyet=İkinci Meşrutiyet Temmuz 1908'de II. Abdülhamit döneminde ilan edildi; Kanun-i Esasi yeniden yürürlüğe girdi.
        mondros ateskes antlasmasi,mondros=Mondros Ateşkes Antlaşması 30 Ekim 1918'de imzalandı; Osmanlı'yı Rauf Bey temsil etti. 7. maddesi İtilaf Devletleri'ne güvenliklerini tehdit eden yerleri işgal hakkı veriyordu. İşgaller bununla başladı.
        sevr antlasmasi,sevr=Sevr Antlaşması 10 Ağustos 1920'de Osmanlı Hükûmeti'ne imzalatıldı, Osmanlı topraklarını paylaştırıyordu. Ankara'daki Meclis tanımadı; Kurtuluş Savaşı kazanılınca hiç uygulanmadı.
        amasya genelgesi=Amasya Genelgesi 22 Haziran 1919'da yayımlandı. "Milletin bağımsızlığını yine milletin azim ve kararı kurtaracaktır" diyerek Kurtuluş Savaşı'nın amacını ve yolunu duyurdu.
        erzurum kongresi=Erzurum Kongresi 23 Temmuz - 7 Ağustos 1919'da toplandı. Vatanın bir bütün olduğu ve bölünemeyeceği kabul edildi, manda ve himaye reddedildi.
        sivas kongresi=Sivas Kongresi 4-11 Eylül 1919'da toplandı. Bütün ülkeyi temsil etti, milli cemiyetler tek çatıda birleşti, manda ve himaye kesin olarak reddedildi.
        kurtulus savasi cepheleri,kurtulus savasinda cepheler,kurtulus savasindaki cepheler,kurtulus savasi cephe=Kurtuluş Savaşı'nda üç cephe vardı. Doğu'da Kâzım Karabekir Ermenilere karşı, Güney'de halk ve Kuvayımilliye Fransızlara karşı (Antep, Maraş, Urfa), Batı'da düzenli ordu Yunanlara karşı savaştı (İnönü, Kütahya-Eskişehir, Sakarya, Büyük Taarruz).
        sakarya savasi,sakarya meydan savasi,sakarya meydan muharebesi=Sakarya Meydan Savaşı 23 Ağustos - 13 Eylül 1921'de Yunan ordusuna karşı kazanıldı. Mustafa Kemal'e gazi unvanı ve mareşal rütbesi verildi. Türk ordusu savunmadan saldırıya geçti.
        buyuk taarruz,baskomutanlik meydan savasi,baskomutanlik meydan muharebesi=Büyük Taarruz 26 Ağustos 1922'de başladı, 30 Ağustos'ta Başkomutanlık Meydan Muharebesi kazanıldı, 9 Eylül'de İzmir kurtuldu.
        lozan antlasmasi,lozan baris antlasmasi,lozan=Lozan Barış Antlaşması 24 Temmuz 1923'te imzalandı; Türkiye'yi İsmet Paşa temsil etti. Yeni Türk devletinin bağımsızlığı bütün dünyaca tanındı, kapitülasyonlar kalktı, sınırların çoğu çizildi. Musul sorunu sonraya kaldı.
        23 nisan=23 Nisan 1920'de Türkiye Büyük Millet Meclisi Ankara'da açıldı. Atatürk bu günü çocuklara armağan etti; Ulusal Egemenlik ve Çocuk Bayramı olarak kutlanır.
        19 mayis=19 Mayıs 1919'da Mustafa Kemal Samsun'a çıktı, Kurtuluş Savaşı başladı. Atatürk'ü Anma, Gençlik ve Spor Bayramı olarak kutlanır.
        30 agustos=30 Ağustos 1922'de Başkomutanlık Meydan Muharebesi kazanıldı. Zafer Bayramı olarak kutlanır.
        29 ekim=29 Ekim 1923'te cumhuriyet ilan edildi. Cumhuriyet Bayramı olarak kutlanır.
        inkilap,inkilaplar=İnkılap, toplum düzeninde yapılan köklü ve hızlı yeniliktir. Örnek: harf inkılabı (1 Kasım 1928), saltanatın kaldırılması (1 Kasım 1922), halifeliğin kaldırılması (3 Mart 1924).
        fatih sultan mehmet=Fatih Sultan Mehmet (II. Mehmet, 1432-1481), 7. Osmanlı padişahıdır. 1453'te 21 yaşında İstanbul'u aldı, Bizans'a son verdi.
        kanuni sultan suleyman=Kanuni Sultan Süleyman (1494-1566), 10. Osmanlı padişahıdır. 46 yılla tahtta en uzun kalan padişahtır; onun döneminde devlet en güçlü çağını yaşadı.
        mimar sinan=Mimar Sinan (yaklaşık 1490-1588), Osmanlı'nın baş mimarıdır. Şehzade Camii'ne çıraklık, Süleymaniye'ye kalfalık, Edirne'deki Selimiye'ye ustalık eserim demiştir.
        yunus emre=Yunus Emre, 13. yüzyılın sonu ile 14. yüzyılın başında yaşamış halk şairidir. Tanrı ve insan sevgisini sade Türkçeyle, ilahilerle anlattı.
        mevlana=Mevlana Celaleddin Rumi (1207-1273), Konya'da yaşamış şair ve düşünürdür. En bilinen eseri Mesnevi'dir; hoşgörüyü ve sevgiyi anlatır.
        birinci dunya savasi,1 dunya savasi=Birinci Dünya Savaşı 1914-1918'de İttifak Devletleri (Almanya, Avusturya-Macaristan, Osmanlı, Bulgaristan) ile İtilaf Devletleri (İngiltere, Fransa, Rusya ve sonra ABD, İtalya) arasında oldu. Avusturya-Macaristan veliahdının Saraybosna'da öldürülmesiyle başladı; İtilaf kazandı.
        ikinci dunya savasi,2 dunya savasi=İkinci Dünya Savaşı 1939'da Almanya'nın Polonya'ya saldırmasıyla başladı, 1945'te bitti. Mihver (Almanya, İtalya, Japonya) Müttefiklere (İngiltere, SSCB, ABD, Fransa) yenildi. Türkiye savaşa fiilen girmedi.
        fransiz ihtilali=Fransız İhtilali 1789'da başladı. Eşitlik, özgürlük, adalet ve milliyetçilik düşüncelerini yaydı; çok uluslu imparatorluklar bundan zarar gördü.
        sanayi devrimi=Sanayi Devrimi 18. yüzyılda İngiltere'de buhar gücüyle çalışan makinelerle başladı. El emeğinin yerini fabrika aldı; ham madde ve pazar arayışı sömürgeciliği artırdı.
        karadeniz iklimi=Karadeniz ikliminde her mevsim yağış olur; yazlar serin, kışlar ılıktır. Doğal bitki örtüsü ormandır.
        akdeniz iklimi=Akdeniz ikliminde yazlar sıcak ve kurak, kışlar ılık ve yağışlıdır. Doğal bitki örtüsü makidir.
        karasal iklim=Karasal iklimde yazlar sıcak ve kurak, kışlar soğuk ve kar yağışlıdır; gece ile gündüz sıcaklık farkı büyüktür. Doğal bitki örtüsü bozkırdır.
        turkiyenin iklimleri,turkiyede gorulen iklimler,turkiyenin iklimi=Türkiye'de üç ana iklim görülür. Karadeniz: her mevsim yağışlı. Akdeniz: yazı sıcak ve kurak, kışı ılık ve yağışlı. Karasal: yazı sıcak, kışı soğuk ve karlı. Marmara'da bunların arası bir geçiş iklimi vardır.
        dogal afet,dogal afetler=Doğal afetler: deprem, sel, heyelan, çığ, volkan patlaması, kasırga, hortum, kuraklık, tsunami ve orman yangını (yıldırımla çıkarsa).
        volkan,volkanlar,yanardag=Volkanlar, yerin altındaki erimiş kaya olan magmanın yer kabuğundaki çatlaklardan yüzeye çıkmasıyla oluşur. Yüzeye çıkan magmaya lav denir. Ağrı, Erciyes ve Nemrut Türkiye'deki volkanik dağlardır.
        su dongusu=Su döngüsünde su ısınıp buharlaşır, yükselince soğuyup yoğunlaşarak bulut olur, yağmur ya da kar olarak yere iner, akarsularla ve yer altından denize döner.
        elektrik akimi=Elektrik akımı, iletkendeki elektrik yüklerinin aynı yönde hareketidir. Kapalı devrede pilin sağladığı gerilim elektronları iter. Akım ampermetreyle, amper birimiyle ölçülür.
        ohm kanunu,ohm yasasi=Ohm yasası: gerilim = akım × direnç, V = I × R. 12 voltluk pil 4 ohmluk dirençten 3 amper geçirir.
        hucre bolunmesi=Hücre bölünmesi iki türlüdür. Mitozda aynı iki hücre oluşur, büyüme ve onarım sağlar. Mayozda kromozomu yarıya inmiş dört hücre oluşur, üreme hücreleri böyle yapılır.
        besin zinciri=Besin zinciri, canlıların birbirini yiyerek enerji aktarmasıdır: ot, çekirge, kurbağa, yılan, kartal. Hep üreticiyle, yani bitkiyle başlar; ölenleri ayrıştırıcılar toprağa kazandırır.
        sindirim sistemi=Sindirim ağızda başlar; yemek borusu, mide, ince bağırsak ve kalın bağırsak diye sürer. Besinlerin emilmesi en çok ince bağırsakta olur. Karaciğer ve pankreas salgılarıyla yardım eder.
        dolasim sistemi=Dolaşım sistemi kalp, damarlar ve kandan oluşur. Atardamar kanı kalpten götürür, toplardamar kalbe getirir, kılcal damarda madde alışverişi olur. Kalp dört odacıklıdır.
        bosaltim sistemi=Boşaltım sisteminde böbrekler kanı süzüp idrarı oluşturur; idrar borusu, idrar kesesi ve idrar kanalıyla dışarı atılır. Deri terle, akciğer karbondioksitle yardım eder.
        maddenin halleri=Maddenin katı, sıvı ve gaz hâlleri vardır. Katıdan sıvıya erime, sıvıdan gaza buharlaşma, gazdan sıvıya yoğunlaşma, sıvıdan katıya donma, katıdan gaza süblimleşme denir.
        gunes tutulmasi=Güneş tutulmasında Ay, Dünya ile Güneş'in arasına girer; Ay'ın gölgesi Dünya'ya düşer. Yeni ay evresinde olur.
        ay tutulmasi=Ay tutulmasında Dünya, Güneş ile Ay'ın arasına girer; Dünya'nın gölgesi Ay'a düşer. Dolunay evresinde olur.
        gunes sistemi=Güneş sisteminde Güneş'e yakınlık sırasıyla sekiz gezegen vardır: Merkür, Venüs, Dünya, Mars, Jüpiter, Satürn, Uranüs, Neptün.
        ana dusunce,ana fikir=Ana düşünce, yazarın paragrafta asıl vermek istediği iletidir. "Yazar bunu niçin yazmış" diye sorulur; çoğu kez ilk ya da son cümlededir. Konu ise "ne anlatılıyor" sorusunun cevabıdır.
        hikaye unsurlari,hikayenin unsurlari,hikaye ogeleri=Hikâyenin unsurları olay, kişiler, yer, zaman ve anlatıcıdır. Bölümleri serim, düğüm ve çözümdür.
        noktalama isaretleri=Noktalama işaretlerinin başlıcaları: nokta cümleyi bitirir; virgül eş görevli sözleri ayırır; iki nokta açıklama ya da örnekten önce gelir; soru ve ünlem işareti cümlenin sonuna konur; kesme işareti özel isme gelen eki ayırır.
        have got,has got=Have got sahip olmayı anlatır: I, you, we, they ile have got, he, she, it ile has got. "I have got a cat." Olumsuzu haven't got, hasn't got; sorusu "Have you got a pen?"
        a an farki,a ve an farki,a ile an farki,a an=A ile an, tekil ve herhangi bir şey için kullanılır. Sessiz sesle başlayana a (a book, a university), sesli harf sesiyle başlayana an (an apple, an hour) gelir.
        am is are,is am are,to be fiili=To be: I ile am, he, she, it ile is, you, we, they ile are kullanılır. "I am a student. She is happy. They are here." Olumsuzu not eklenir; soruda başa gelir: "Are you ready?"
        there is there are,there is=There is tekil, there are çoğul şeylerin var olduğunu söyler: "There is a book. There are two books." Olumsuzu there isn't, there aren't.
        can could,can ve could,could=Can şimdi yapabilmeyi, could geçmişte yapabilmeyi ya da kibar ricayı anlatır: "I can swim. I could swim when I was five. Could you help me?" İkisinden sonra fiil yalın gelir.
        must have to,must ve have to=Must konuşanın kendi gördüğü zorunluluktur: "I must study." Have to dışarıdan gelen kuraldır: "I have to wear a uniform." Mustn't yasak, don't have to gerek yok demektir.
        simple past past continuous,past simple past continuous=Simple past bitmiş işi anlatır: "I ate dinner." Past continuous o sırada sürmekte olanı: "I was eating when you called." İkisi bir aradayken kısa iş simple past, uzun olan past continuous olur.
        comparative superlative,comparative=Kısa sıfata karşılaştırmada -er, en üstünlükte the ... -est gelir: tall, taller, the tallest. Uzun sıfatta more ve the most: more beautiful, the most beautiful. Düzensiz: good, better, the best; bad, worse, the worst.
    """.trimIndent().lines().flatMap { l -> val (k, v) = l.split('=', limit = 2); k.split(',').map { it.trim() to v.trim() } }.toMap()

    private val SORAR = Regex("\\b(?:ne|nedir|neden|niye|nicin|nasil|nerede|kim|kimdir|hangi\\w*|kac\\w*|anlat\\w*|acikla\\w*|ozetle\\w*|ozet\\w*|onemi|onemli|ozelli\\w*|fark\\w*|sonuc\\w*|sebep\\w*|sebeb\\w*|orne[kg]\\w*|bilgi|gorev\\w*|ogret\\w*|soyle\\w*|mi|midir|mu|mudur|yaz\\w*|kullanil\\w*)\\b")

    private fun gecer(soz: String, k: String): Boolean = soz == k || k.length >= 4 && (soz.startsWith(k) || k.last() in "kptc" && soz.startsWith(k.dropLast(1) + mapOf('k' to 'g', 'p' to 'b', 't' to 'd', 'c' to 'c').getValue(k.last()))) && soz.length - k.length <= 7

    /** Soruda adı geçen notlar; [ek]: başka tablolar. Zihne sorunun yanında gider. */
    fun ilgili(t: String, ek: Map<String, String>): String? {
        val s = t.split(' ')
        if (s.size > 30 || !SORAR.containsMatchIn(t)) return null
        fun uyar(k: String): Boolean = k.split(' ').let { p -> (p.size > 1 || p[0].length >= 4) && p.all { x -> s.any { gecer(it, x.removeSuffix("si").let { y -> if (y.length >= 4 && p.size > 1) y else x }) } } }
        val bulunan = (NOTLAR.entries + ek.entries).filter { uyar(it.key) }.sortedByDescending { it.key.length }.map { it.value }.distinct().take(2)
        return bulunan.joinToString(" ").ifEmpty { null }
    }
}
