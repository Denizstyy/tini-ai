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
        mondros ateskes antlasmasi,mondros ateskesi,mondros=Mondros Ateşkes Antlaşması 30 Ekim 1918'de imzalandı; Osmanlı'yı Rauf Bey temsil etti. 7. maddesi İtilaf Devletleri'ne güvenliklerini tehdit eden yerleri işgal hakkı veriyordu. İşgaller bununla başladı.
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
        karadeniz iklimi,karadeniz iklimi ozellikleri,karadeniz ikliminin ozellikleri=Karadeniz ikliminde her mevsim yağış olur; yazlar serin, kışlar ılıktır. Doğal bitki örtüsü ormandır.
        akdeniz iklimi,akdeniz iklimi ozellikleri,akdeniz ikliminin ozellikleri=Akdeniz ikliminde yazlar sıcak ve kurak, kışlar ılık ve yağışlıdır. Doğal bitki örtüsü makidir.
        karasal iklim,karasal iklim ozellikleri,karasal iklimin ozellikleri=Karasal iklimde yazlar sıcak ve kurak, kışlar soğuk ve kar yağışlıdır; gece ile gündüz sıcaklık farkı büyüktür. Doğal bitki örtüsü bozkırdır.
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
        osmanli devleti,osmanli imparatorlugu=Osmanlı Devleti 1299'da Söğüt ve çevresinde Osman Gazi tarafından kuruldu. Bursa, Edirne ve İstanbul sırasıyla başkent oldu. 1 Kasım 1922'de saltanatın kaldırılmasıyla sona erdi; son padişah VI. Mehmet Vahdettin'di.
        anadolu selcuklu devleti=Anadolu Selçuklu Devleti'ni 1077'ye doğru Süleyman Şah kurdu. İlk başkenti İznik, sonra Konya oldu. 1243 Kösedağ yenilgisinden sonra zayıfladı, 1308'de sona erdi.
        buyuk selcuklu devleti=Büyük Selçuklu Devleti 1040'ta Dandanakan Savaşı'nı kazanan Tuğrul ve Çağrı Beyler tarafından kuruldu. En parlak dönemi Melikşah zamanıdır.
        kavimler gocu=Kavimler Göçü 375'te Hunların batıya ilerlemesiyle başladı. Avrupa'nın etnik yapısı değişti, Roma 395'te ikiye ayrıldı ve Batı Roma 476'da yıkıldı.
        orhun yazitlari,orhun abideleri,gokturk yazitlari=Orhun Yazıtları, 8. yüzyılda Göktürklerden kalan, Türkçenin ilk uzun yazılı metinleridir. Bilge Kağan, Kül Tigin ve Tonyukuk adına dikildi; bugün Moğolistan'dadır.
        gokturkler,gokturk devleti=Göktürkler 552'de Bumin Kağan tarafından kuruldu. Tarihte "Türk" adını devlet adı olarak kullanan ilk devlettir; Orhun Yazıtları onlardan kaldı.
        uygurlar=Uygurlar 744'te devlet kurdu, Maniheizm'i benimseyip yerleşik yaşama geçti. Şehirler, tapınaklar ve kitaplar bıraktılar.
        mete han=Mete Han, Asya Hun Devleti'nin en güçlü hükümdarıdır; MÖ 209'da başa geçti. Orduda onlu sistemi kurdu; bu tarih Türk Kara Kuvvetleri'nin kuruluşu sayılır.
        talas savasi=Talas Savaşı 751'de Abbasiler ile Çin arasında oldu. Türk boyu Karlukların yardımıyla Abbasiler kazandı; Türklerin Müslüman olması hızlandı, kâğıt yapımı yayıldı.
        hacli seferleri=Haçlı Seferleri 1096'da başlayan, Avrupa'nın Kudüs'ü almak için yaptığı seferlerdir. Avrupalılar pusula, kâğıt ve barut gibi buluşları tanıdı; derebeylik zayıfladı.
        cografi kesifler=Coğrafi Keşifler 15. yüzyılın sonunda başladı. Bartolomeu Dias Ümit Burnu'na (1488), Kolomb Amerika'ya (1492), Vasco da Gama Hindistan'a (1498) ulaştı. İpek ve Baharat yolları önemini yitirdi.
        magna carta=Magna Carta 1215'te İngiltere'de imzalandı. Kralın yetkisi ilk kez yazılı bir belgeyle sınırlandı.
        hicret=Hicret, Hz. Muhammed'in 622'de Mekke'den Medine'ye göçüdür. Hicri takvimin başlangıcı sayılır.
        dort halife=Dört Halife dönemi 632-661 arasıdır. Sırasıyla Hz. Ebubekir, Hz. Ömer, Hz. Osman ve Hz. Ali halife oldu.
        balkan savaslari=Balkan Savaşları 1912-1913'te oldu. Birincisinde Osmanlı, Edirne dahil Rumeli'nin çoğunu yitirdi; ikincisinde Edirne geri alındı.
        trablusgarp savasi=Trablusgarp Savaşı 1911-1912'de İtalya ile oldu. Mustafa Kemal Derne ve Tobruk'ta savaştı. Uşi Antlaşması ile Osmanlı Kuzey Afrika'daki son toprağını yitirdi.
        canakkale savasi,canakkale savaslari=Çanakkale Savaşı'nda İtilaf donanması 18 Mart 1915'te durduruldu, kara savaşları Ocak 1916'da bitti. Mustafa Kemal Anafartalar'da tanındı; boğaz geçilemeyince Rusya'ya yardım gidemedi.
        kuvayi milliye,kuvayimilliye=Kuvayımilliye, işgallere karşı halkın kendi kurduğu bölgesel direniş birlikleridir. Düşmanı yavaşlattı, düzenli orduya zaman kazandırdı; sonra düzenli orduya katıldı.
        mudanya ateskes antlasmasi,mudanya=Mudanya Ateşkes Antlaşması 11 Ekim 1922'de imzalandı; İsmet Paşa katıldı. Kurtuluş Savaşı'nın silahlı bölümü bitti, Doğu Trakya savaşılmadan alındı.
        tevhidi tedrisat,tevhid i tedrisat=Tevhid-i Tedrisat Kanunu 3 Mart 1924'te çıktı. Bütün okullar Millî Eğitim Bakanlığına bağlandı, eğitim birleştirildi.
        medeni kanun=Türk Medeni Kanunu 17 Şubat 1926'da kabul edildi, İsviçre'den alındı. Kadın ve erkek evlenme, boşanma ve mirasta eşit oldu; resmî nikâh zorunlu oldu.
        kabotaj=Kabotaj Kanunu 1 Temmuz 1926'da yürürlüğe girdi. Türk kıyılarında gemi işletme hakkı yalnız Türk vatandaşlarına verildi.
        montro,montreux=Montrö Boğazlar Sözleşmesi 20 Temmuz 1936'da imzalandı. Boğazların yönetimi bütünüyle Türkiye'ye geçti.
        harf inkilabi,harf devrimi=Harf İnkılabı 1 Kasım 1928'de yapıldı. Arap harfleri yerine Latin kökenli Türk alfabesi kabul edildi; halkın okuması için Millet Mektepleri açıldı.
        kadinlara secme ve secilme,kadinlara secme secilme,kadinlarin secme hakki=Türkiye'de kadınlar 1930'da belediye, 1933'te muhtarlık, 5 Aralık 1934'te milletvekili seçimlerinde seçme ve seçilme hakkı aldı.
        cok partili hayat=İlk denemeler Terakkiperver Cumhuriyet Fırkası (1924) ve Serbest Cumhuriyet Fırkası'dır (1930). Kalıcı olarak 1946'da çok partili seçime geçildi; 1950'de iktidar seçimle değişti.
        turkiyenin bolgeleri,turkiyede kac bolge=Türkiye'nin yedi coğrafi bölgesi vardır: Marmara, Ege, Akdeniz, İç Anadolu, Karadeniz, Doğu Anadolu, Güneydoğu Anadolu. Yüzölçümü en büyük olan Doğu Anadolu'dur.
        yerel saat=Dünya bir meridyeni 4 dakikada döner. Doğudaki yerin yerel saati ileridir: meridyen farkı × 4 dakika. 15 meridyen bir saat eder.
        meridyen,paralel ve meridyen=Paraleller ekvatora paralel 180 çemberdir, enlemi gösterir. Meridyenler kutuptan kutba uzanan 360 yaydır, boylamı gösterir; başlangıcı Greenwich'tir.
        harita olcegi=Ölçek, haritadaki uzunluğun gerçeğe oranıdır. Gerçek uzunluk = haritadaki uzunluk × ölçek paydası. 1/500.000 ölçekte 1 cm, 5 kilometredir.
        nufus yogunlugu=Nüfus yoğunluğu = nüfus ÷ yüzölçümü; kilometrekareye düşen kişi sayısıdır.
        dunyanin hareketleri,dunyanin gunluk hareketi,dunyanin yillik hareketi=Dünya kendi ekseninde 24 saatte döner, gece ile gündüz olur. Güneş'in çevresinde 365 gün 6 saatte dolanır; eksen 23,5 derece eğik olduğu için mevsimler oluşur.
        periyodik tablo=Periyodik tabloda 118 element artan atom numarasına göre dizilir. Yatay sıralara periyot (7), düşey sütunlara grup (18) denir. Aynı gruptakilerin özellikleri benzer.
        hucre organelleri,organeller=Başlıca organeller: mitokondri enerji üretir, ribozom protein yapar, kloroplast fotosentez yapar, golgi paketler, lizozom sindirir, endoplazmik retikulum taşır, koful depolar. Kloroplast ve hücre duvarı bitkide vardır.
        bitki hucresi,hayvan hucresi=Bitki hücresinde hücre duvarı, kloroplast ve büyük koful vardır, köşelidir. Hayvan hücresinde bunlar yoktur, sentrozom vardır, yuvarlağa yakındır.
        isi ve sicaklik,isi ile sicaklik=Isı aktarılan enerjidir, joule ile, kalorimetre kabıyla ölçülür. Sıcaklık taneciklerin ortalama hareket enerjisinin göstergesidir, termometreyle, derece ile ölçülür.
        kinetik enerji=Kinetik enerji hareket enerjisidir: ½ × kütle × hızın karesi. Hız iki katına çıkarsa kinetik enerji dört katına çıkar.
        potansiyel enerji=Çekim potansiyel enerjisi = kütle × yer çekimi ivmesi × yükseklik. Yüksekte duran cisimde birikir; düşerken kinetik enerjiye döner.
        basit makineler,basit makine=Basit makineler kuvvetin yönünü ya da büyüklüğünü değiştirip işi kolaylaştırır: kaldıraç, makara, eğik düzlem, çıkrık, vida, dişli. İşten kazanç sağlamazlar; kuvvetten kazanılan kadar yoldan kaybedilir.
        kaldirma kuvveti=Sıvı, içindeki cisme yukarı doğru, taşırdığı sıvının ağırlığı kadar kuvvet uygular (Arşimet ilkesi). Cismin yoğunluğu sıvınınkinden küçükse yüzer, büyükse batar.
        isigin kirilmasi,isik kirilmasi=Işık bir ortamdan başka yoğunlukta bir ortama eğik geçerken yön değiştirir; buna kırılma denir. Suya sokulan kalemin kırık görünmesi bundandır.
        isigin yansimasi,isik yansimasi=Yansımada gelme açısı yansıma açısına eşittir. Düzgün yüzeyde düzgün, pürüzlü yüzeyde dağınık yansıma olur.
        iskelet sistemi=Yetişkin insanda 206 kemik vardır. İskelet vücuda biçim verir, organları korur, kaslarla birlikte hareketi sağlar; kemik iliğinde kan hücreleri yapılır.
        sinir sistemi=Merkezî sinir sistemi beyin, beyincik, omurilik soğanı ve omuriliktir; çevresel sinir sistemi bunları vücuda bağlar. Beyincik dengeyi, omurilik soğanı solunum gibi istemsiz işleri, omurilik refleksleri yönetir.
        solunum sistemi=Hava burun, yutak, gırtlak, soluk borusu, bronş ve bronşçuklardan geçip akciğerlerdeki alveollere ulaşır. Oksijen kana geçer, karbondioksit dışarı verilir.
        canlilarin siniflandirilmasi,omurgali hayvanlar,omurgalilar=Omurgalı hayvanlar beş gruptur: balıklar, iki yaşamlılar, sürüngenler, kuşlar, memeliler. Yalnız memeliler yavrularını sütle besler. Yunus ve yarasa memelidir.
        kimyasal tepkime,kimyasal degisim,fiziksel degisim=Fiziksel değişimde maddenin yalnız görünüşü değişir: buzun erimesi, kâğıdın yırtılması. Kimyasal değişimde yeni madde oluşur: yanma, paslanma, çürüme, mayalanma. Kimyasal tepkimede toplam kütle korunur.
        hece olcusu=Hece ölçüsünde dizelerdeki hece sayısı eşittir; en çok 7'li, 8'li ve 11'li kalıplar kullanılır. Halk şiirinin ölçüsüdür.
        aruz olcusu=Aruz ölçüsü hecelerin uzunluk ve kısalığına, yani açık ve kapalı oluşuna dayanır. Divan şiirinin ölçüsüdür; İstiklal Marşı da aruzla yazıldı.
        redif ve kafiye,redif kafiye,kafiye ve redif=Kafiye, dize sonlarında anlamı ya da görevi farklı seslerin benzemesidir. Redif, kafiyeden sonra gelen aynı görevli ek ya da aynı sözcüktür. Önce redif bulunur, kalanında kafiye aranır.
        halk edebiyati=Halk edebiyatı sözlü gelenekten doğdu; dili sade, ölçüsü hecedir. Üç kolu vardır: anonim (mani, ninni, türkü), âşık (koşma, semai) ve tekke (ilahi, nefes).
        tanzimat edebiyati=Tanzimat edebiyatı 1860'ta Tercüman-ı Ahval gazetesiyle başladı. Roman, tiyatro ve makale gibi türler girdi. Şinasi, Namık Kemal, Ziya Paşa ve Ahmet Mithat öncüleridir.
        milli edebiyat,milli edebiyat donemi=Millî edebiyat 1911'de Genç Kalemler dergisiyle Selanik'te başladı. "Yeni Lisan" ile sade Türkçe savunuldu. Ömer Seyfettin, Ziya Gökalp ve Ali Canip öncüleridir.
        garip akimi,birinci yeni=Garip akımını 1941'de Orhan Veli, Oktay Rifat ve Melih Cevdet başlattı. Ölçüyü, kafiyeyi ve süslü dili bıraktılar; günlük yaşamı konu aldılar.
        ani ve gunluk,ani ile gunluk,gunluk ile ani=Günlük, olaylar yaşandığı gün, tarih atılarak yazılır. Anı ise olayların üzerinden zaman geçtikten sonra yazılır.
        uslu sayi,uslu sayilar kurallari,uslu sayi kurallari,uslu sayilarin kurallari,uslu sayilar,uslu ifadeler=Üslü sayılarda tabanlar aynıysa çarpmada üsler toplanır, bölmede çıkarılır; üssün üssünde çarpılır. Sıfırdan farklı her sayının sıfırıncı kuvveti 1'dir; eksi üs ters çevirir: 2⁻³ = 1/8.
        koklu sayi,koklu sayilar kurallari,koklu sayilar,koklu ifadeler=Köklü sayılarda kök içleri aynıysa toplanır: 2√3 + 5√3 = 7√3. Çarpmada içler çarpılır: √2 × √8 = √16 = 4. Kök dışına tam kare çıkar: √12 = 2√3.
        olasilik=Olasılık = istenen durum sayısı ÷ bütün durumların sayısı. 0 ile 1 arasındadır. Bir zarda çift gelme olasılığı 3/6 = 1/2'dir.
        dogru oranti,ters oranti,oran oranti=Doğru orantıda biri artınca öbürü de aynı oranda artar, bölümleri sabittir. Ters orantıda biri artınca öbürü azalır, çarpımları sabittir: işçi artarsa süre kısalır.
        cokgenin ic acilari,cokgenlerin ic acilari=Çokgenin iç açıları toplamı (n - 2) × 180 derecedir. Beşgende 540, altıgende 720. Dış açılar toplamı hep 360 derecedir.
        kesirlerde toplama,kesir toplama,kesirleri toplama=Kesirler toplanırken önce paydalar eşitlenir, sonra paylar toplanır, payda aynı kalır: 1/2 + 1/3 = 3/6 + 2/6 = 5/6.
        kesirlerde bolme,kesirlerde carpma=Kesirler çarpılırken pay payla, payda paydayla çarpılır. Bölmede ikinci kesir ters çevrilip çarpılır: 2/3 ÷ 4/5 = 2/3 × 5/4 = 10/12 = 5/6.
        ozdeslik,ozdeslikler,carpanlara ayirma=Başlıca özdeşlikler: (a + b)² = a² + 2ab + b², (a - b)² = a² - 2ab + b², a² - b² = (a - b)(a + b).
        ortalama medyan mod,mod medyan,medyan=Aritmetik ortalama toplamın sayıya bölümüdür. Medyan, küçükten büyüğe dizilince ortadaki değerdir. Mod en çok tekrar edendir. Açıklık en büyük ile en küçüğün farkıdır.
        basit elektrik devresi=Basit elektrik devresinde pil, iletken kablo, ampul ve anahtar bulunur. Seri bağlı ampuller sönük yanar, biri sönünce hepsi söner; paralel bağlılar parlak yanar ve birbirini etkilemez.
        geri donusum=Geri dönüşüm, atıkların işlenip yeniden ham maddeye çevrilmesidir. Kâğıt, cam, metal ve plastik ayrı toplanır; enerji ve ham madde korunur.
        paragraf nasil yazilir,kompozisyon nasil yazilir=Kompozisyon giriş, gelişme ve sonuçtan oluşur. Girişte konu tanıtılır, gelişmede örnek ve nedenlerle açıklanır, sonuçta düşünce toparlanır. Önce konu ve ana düşünce belirlenir.
        verimli ders calisma,nasil ders calismaliyim,ders calisma yontemi=Verimli çalışmak için 25 dakika çalışıp 5 dakika ara ver, telefonu uzağa koy, okuduğunu kitabı kapatıp kendi sözünle anlat, konuyu bir gün ve bir hafta sonra tekrar et, bol soru çöz.
        comparative superlative,comparative=Kısa sıfata karşılaştırmada -er, en üstünlükte the ... -est gelir: tall, taller, the tallest. Uzun sıfatta more ve the most: more beautiful, the most beautiful. Düzensiz: good, better, the best; bad, worse, the worst.
        paragraf sorusu nasil cozulur,paragraf nasil cozulur,paragraf sorulari nasil cozulur,paragraf sorusu cozme=1) Önce soruyu oku: ana düşünce mi, değinilmeyen mi, sıralama mı soruluyor? 2) Paragrafı bir kez, durmadan oku; "ama, oysa, bu yüzden, kısacası" sözlerinden sonrası önemlidir. 3) Cevabı metinde bul, kendi bilgini katma. 4) "Her zaman, yalnızca, hiç" gibi kesin sözlü seçeneklere dikkat et. 5) Takıldıysan geç, sonra dön. Her gün 15-20 soru, süreyle.
        problem sorusu nasil cozulur,problem nasil cozulur,problemler nasil cozulur,problem cozme=1) Soruyu iki kez oku, ne istendiğini altını çizerek bul. 2) Verilenleri yaz ya da şekil çiz. 3) Bilinmeyene x de. 4) Cümleyi denkleme çevir: "3 katının 5 fazlası" = 3x + 5. 5) Çöz, sonucu soruya koyup dene. Kolay örnekten zora git, yanlış yaptığını bir gün sonra yeniden çöz.
        fransiz ihtilalinin sonuclari,fransiz ihtilali sonuclari=Fransız İhtilali (1789) mutlak krallıkları sarstı; milliyetçilik, eşitlik, özgürlük ve ulusal egemenlik düşünceleri yayıldı. Çok uluslu imparatorluklar dağılmaya başladı. Osmanlı'da Sırp ve Yunan isyanlarını etkiledi. Yeni Çağ'ın sonu, Yakın Çağ'ın başı sayılır.
        fransiz ihtilalinin nedenleri,fransiz ihtilali neden cikti,fransiz ihtilali nedenleri=Fransız İhtilali'nin nedenleri: kralın sınırsız yetkisi, soylu ve din adamlarının vergi vermemesi, halkın ağır vergi ve yoksulluk altında ezilmesi, savaşların bozduğu hazine ve Aydınlanma düşünürlerinin etkisi.
        sanayi devriminin sonuclari,sanayi devrimi sonuclari=Sanayi Devrimi'nin sonuçları: seri üretim başladı, fabrikalar kuruldu, köyden kente göç arttı, işçi sınıfı doğdu, ham madde ve pazar arayışı sömürgeciliği hızlandırdı. Osmanlı'da el tezgâhları ucuz fabrika malıyla yarışamadı.
        1 dunya savasinin nedenleri,birinci dunya savasinin nedenleri,birinci dunya savasi neden cikti,1 dunya savasi neden cikti=1. Dünya Savaşı'nın nedenleri: sömürge ve ham madde yarışı, silahlanma, milliyetçilik, İngiltere ile Almanya'nın rekabeti, Fransa'nın Alsas-Loren'i geri istemesi ve bloklaşma. Bardağı taşıran, 28 Haziran 1914'te Avusturya-Macaristan veliahdının Saraybosna'da öldürülmesi oldu.
        2 dunya savasinin nedenleri,ikinci dunya savasinin nedenleri,ikinci dunya savasi neden cikti,2 dunya savasi neden cikti=2. Dünya Savaşı'nın nedenleri: Versay Antlaşması'nın Almanya'ya ağır gelmesi, 1929 ekonomik bunalımı, Almanya'da Nazizm ve İtalya'da faşizmin yükselişi, Japonya'nın yayılmacılığı, Milletler Cemiyeti'nin etkisiz kalması. Savaş 1 Eylül 1939'da Almanya'nın Polonya'ya saldırmasıyla başladı.
        sakarya meydan muharebesinin onemi,sakarya savasinin onemi,sakarya meydan savasinin onemi,sakarya savasinin sonuclari=Sakarya Meydan Muharebesi (23 Ağustos-13 Eylül 1921) ile Yunan ilerleyişi durdu, ordumuz savunmadan saldırıya geçti. Mustafa Kemal'e mareşallik rütbesi ve gazilik unvanı verildi. Ardından Sovyet Cumhuriyetleriyle Kars, Fransa ile Ankara Antlaşması imzalandı.
        lozan antlasmasinin maddeleri,lozan maddeleri,lozan baris antlasmasinin maddeleri,lozanin maddeleri,lozan antlasmasinin onemi=Lozan (24 Temmuz 1923) ile kapitülasyonlar kalktı, Türkiye'nin bağımsızlığı tanındı, Yunanistan savaş tazminatı yerine Karaağaç'ı verdi, azınlıklar Türk vatandaşı sayıldı, Osmanlı borçları paylaştırılıp takside bağlandı. Boğazlar uluslararası bir komisyona bırakıldı (1936'da Montrö ile bize geçti), Musul sorunu sonraya kaldı.
        amasya genelgesinin onemi,amasya genelgesinin maddeleri=Amasya Genelgesi (22 Haziran 1919) Kurtuluş Savaşı'nın amacını, gerekçesini ve yöntemini ilk kez açıkladı: "Milletin bağımsızlığını yine milletin azim ve kararı kurtaracaktır." Sivas'ta ulusal bir kongre toplanmasını istedi.
        erzurum kongresi kararlari,erzurum kongresinin kararlari,erzurum kongresinin onemi=Erzurum Kongresi (23 Temmuz-7 Ağustos 1919) kararları: ulusal sınırlar içinde vatan bir bütündür, bölünemez. Yabancı işgaline karşı millet birlikte direnecektir. Manda ve himaye kabul edilemez. Gerekirse geçici bir hükümet kurulacaktır. Toplanışı bölgesel, kararları ulusaldır.
        sivas kongresi kararlari,sivas kongresinin kararlari,sivas kongresinin onemi=Sivas Kongresi (4-11 Eylül 1919): Erzurum kararları bütün ülke adına kabul edildi, bütün cemiyetler Anadolu ve Rumeli Müdafaa-i Hukuk Cemiyeti'nde birleşti, manda ve himaye kesin olarak reddedildi. Hem toplanışı hem kararları ulusaldır.
        malazgirt savasinin onemi,malazgirt savasinin sonuclari,malazgirtin onemi=Malazgirt Savaşı (26 Ağustos 1071) Anadolu'nun kapısını Türklere açtı. Ardından ilk Türk beylikleri (Saltuklu, Mengücekli, Danişmentli, Artuklu, Çaka) kuruldu. Bizans güçsüz düştü, bu da Haçlı Seferleri'nin nedenlerinden biri oldu.
        istanbulun fethinin sonuclari,istanbulun fethinin onemi=İstanbul'un fethi (29 Mayıs 1453): Bizans yıkıldı, Osmanlı'nın toprakları birleşti ve başkenti İstanbul oldu, II. Mehmet Fatih unvanını aldı. Toplarla surların yıkılabileceği görüldü, derebeylikler zayıfladı. Orta Çağ'ın sonu, Yeni Çağ'ın başı sayılır.
        hacli seferlerinin nedenleri,hacli seferleri neden yapildi=Haçlı Seferleri'nin nedenleri: Kudüs'ü ele geçirme isteği, papanın ve kilisenin gücünü artırma çabası, Bizans'ın Türklere karşı yardım istemesi, doğunun zenginliğine ve ticaret yollarına ulaşma isteği, topraksız soyluların toprak araması.
        hacli seferlerinin sonuclari=Haçlı Seferleri'nin sonuçları: kiliseye güven sarsıldı, derebeylik zayıfladı, Akdeniz limanları zenginleşti. Avrupalılar pusula, barut, kâğıt ve matbaayı doğudan tanıdı. Türklerin batıya ilerleyişi bir süre durdu, Anadolu çok yıkım gördü.
        cografi kesiflerin sonuclari=Coğrafi Keşifler'in sonuçları: yeni kıtalar ve yollar bulundu, ticaret Akdeniz'den Atlas Okyanusu'na kaydı, İpek ve Baharat yolları önemini yitirdi, sömürge imparatorlukları kuruldu, Avrupa zenginleşti. Osmanlı ticaret geliri azaldı.
        cografi kesiflerin nedenleri=Coğrafi Keşifler'in nedenleri: doğunun mallarına aracısız ulaşma isteği, pusulanın ve gemiciliğin gelişmesi, değerli maden arayışı, merak ve Hristiyanlığı yayma isteği.
        mesrutiyet=Meşrutiyet, hükümdarın yanında halkın seçtiği bir meclisin ve anayasanın bulunduğu yönetimdir. Osmanlı'da birincisi 1876'da Kanun-i Esasi ile, ikincisi 1908'de ilan edildi.
        ilk turk devletleri=Başlıca ilk Türk devletleri: Asya Hun, Avrupa Hun, Göktürk (Türk adını taşıyan ilk devlet), Uygur, Hazar, Avar, Türgiş ve Kutluk (II. Göktürk) devletleri.
        ilk musluman turk devletleri,ilk turk islam devletleri=İlk Türk-İslam devletleri: Karahanlılar (Orta Asya'da kurulan ilk Müslüman Türk devleti), Gazneliler ve Büyük Selçuklular. Mısır'da Tolunoğulları ve İhşidîler (Akşitler) kuruldu.
        deprem nasil olusur,deprem neden olur,depremin nedenleri=Yer kabuğu büyük levhalardan oluşur ve bunlar yavaşça hareket eder. Levhalar fay denen kırıklarda takılıp gerilir; gerilim kayaların gücünü aşınca kırılma olur ve enerji dalgalar hâlinde yayılır: deprem. Türkiye'nin başlıca fayları Kuzey Anadolu, Doğu Anadolu ve Batı Anadolu fay kuşaklarıdır.
        erozyon nasil onlenir,erozyonu onlemek=Erozyonu önlemenin yolları: ağaç dikmek ve ormanı korumak, eğimli tarlayı yukarıdan aşağıya değil, yamaca yatay sürmek, taraçalama yapmak, aşırı otlatmayı ve anız yakmayı bırakmak, nöbetleşe ekim yapmak.
        nufus piramidi=Nüfus piramidi, nüfusun yaşa ve cinsiyete göre dağılımını gösterir. Tabanı genişse doğum oranı yüksek, genç bir nüfus vardır. Tabanı dar, üstü genişse doğum az, yaşlı nüfus çoktur ve ülke genellikle gelişmiştir.
        ses nasil yayilir,sesin yayilmasi=Ses titreşimle oluşur ve dalgalar hâlinde her yöne yayılır. Yayılmak için madde ister; boşlukta yayılmaz. En hızlı katıda, sonra sıvıda, en yavaş gazda yayılır. Havada saniyede yaklaşık 340 metre gider.
        asit baz,asit ve baz,asitler ve bazlar,asit ve bazlar=Asitlerin tadı ekşidir, pH'ı 7'den küçüktür, mavi turnusolu kırmızıya çevirir: limon, sirke. Bazların tadı acıdır, ele kayganlık verir, pH'ı 7'den büyüktür, kırmızı turnusolu maviye çevirir: sabun, çamaşır suyu. Asitle baz tepkimeye girince tuz ve su oluşur. Temizlik ürünlerini karıştırma, zehirli gaz çıkabilir.
        soz sanatlari,edebi sanatlar,soz sanatlari nelerdir=Başlıca söz sanatları: benzetme (aslan gibi çocuk), kişileştirme (rüzgâr fısıldıyor), konuşturma (tilki "gel" dedi), abartma (bir ton yedim), karşıtlık (ağlarım hatıra geldikçe gülüştüklerimiz), ad aktarması (sobayı yaktım).
        destan=Destan, bir milleti derinden etkileyen savaş, göç, kahramanlık gibi olayları olağanüstü ögelerle anlatan uzun manzum eserdir. Doğal destanlar halkın ortak ürünüdür (Oğuz Kağan, Ergenekon, Manas); yapay destanı bir şair yazar (Üç Şehitler Destanı).
        roman turleri=Konusuna göre başlıca roman türleri: tarihî, polisiye, macera, bilim kurgu, psikolojik, sosyal, otobiyografik ve fantastik roman. Roman, olayı hikâyeden uzun anlatır, kişileri ve yerleri daha çoktur.
        masal,masalin ozellikleri=Masal, olağanüstü kişi ve olaylarla kurulu, yeri ve zamanı belirsiz anlatıdır. "Bir varmış bir yokmuş" gibi tekerlemeyle başlar, genellikle mutlu biter ve ders verir. Eskiden ağızdan ağza anlatılırdı.
        fabl=Fabl, kahramanları genellikle konuşan hayvanlar olan, sonunda ders veren kısa hikâyedir. Kişileştirme ve konuşturma sanatları kullanılır. Ezop, La Fontaine ve bizde Şeyhî'nin Harnâme'si bilinen örneklerdir.
        buyuk unlu uyumu=Büyük ünlü uyumu: bir kelimenin ilk hecesinde kalın ünlü (a, ı, o, u) varsa sonrakiler de kalın, ince ünlü (e, i, ö, ü) varsa sonrakiler de ince olur. "Çocuklar, çiçekler" uyar; "kitap, kardeş" uymaz. Tek heceli kelimelerde aranmaz.
        kucuk unlu uyumu=Küçük ünlü uyumu: düz ünlüden (a, e, ı, i) sonra düz ünlü; yuvarlak ünlüden (o, ö, u, ü) sonra ya düz-geniş (a, e) ya da dar-yuvarlak (u, ü) gelir. "Çocuk, yumurta" uyar; "çamur, yağmur, kavun" uymaz.
        faktoriyel=Faktöriyel, 1'den o sayıya kadar olan sayıların çarpımıdır: 5! = 5 × 4 × 3 × 2 × 1 = 120. 0! = 1 kabul edilir. "10 faktöriyel kaç" dersen hesaplarım.
        permutasyon,permutasyon ve kombinasyon,permutasyon kombinasyon farki,permutasyon kombinasyon,kombinasyon=Permütasyonda sıra önemlidir: P(n, r) = n! / (n - r)!. Kombinasyonda yalnız seçim önemlidir: C(n, r) = n! / (r! · (n - r)!). 5 kişiden 2'sini yan yana dizmek 20, 2 kişilik takım seçmek 10 yoldur.
        trigonometri,sinus kosinus tanjant,sinus,kosinus,tanjant=Dik üçgende sinüs = karşı ÷ hipotenüs, kosinüs = komşu ÷ hipotenüs, tanjant = karşı ÷ komşu. sin 30 = 1/2, cos 60 = 1/2, tan 45 = 1. Her açıda sin² + cos² = 1.
        limit=Limit, x bir sayıya yaklaşırken fonksiyonun hangi değere yaklaştığını söyler. x, 2'ye yaklaşırken x² + 1 ifadesi 5'e yaklaşır. Limitin var olması için sağdan ve soldan yaklaşınca aynı değer çıkmalıdır.
        felsefe=Felsefe, varlık, bilgi, ahlak ve güzellik üzerine akılla ve eleştirerek düşünme etkinliğidir. Sözün kökeni Yunanca "bilgelik sevgisi"dir. Kesin cevaptan çok iyi soru sormaya ve gerekçe göstermeye dayanır.
        sokrates=Sokrates (MÖ 470 dolayları-399), Atinalı düşünürdür. Hiç kitap yazmadı; onu öğrencisi Platon'dan tanırız. Soru sorarak karşısındakine düşündürüp doğruyu buldururdu. Gençleri yoldan çıkarmakla suçlanıp baldıran zehri içmeye mahkûm edildi.
        platon,eflatun=Platon (Eflatun), MÖ 4. yüzyılda yaşamış, Sokrates'in öğrencisi, Aristoteles'in hocası Yunan düşünürüdür. Atina'da Akademi'yi kurdu. Gördüğümüz dünyanın, değişmeyen "idealar"ın gölgesi olduğunu savundu. En bilinen eseri Devlet'tir.
        aristoteles,aristo=Aristoteles (MÖ 384-322), Platon'un öğrencisi, Büyük İskender'in hocasıdır. Mantığın kurucusu sayılır; biyoloji, ahlak ve siyaset üzerine de yazdı. Erdemi iki aşırılığın ortası olarak anlattı: cesaret, korkaklıkla gözü karalığın ortasıdır.
        descartes=René Descartes (1596-1650), Fransız düşünür ve matematikçidir. "Düşünüyorum, öyleyse varım" sözüyle bilinir. Bilginin kaynağını akılda gören akılcılığın öncüsüdür; koordinat sistemi onun adıyla anılır.
        empirizm,deneycilik=Empirizm (deneycilik), bilginin kaynağının deney ve duyular olduğunu savunur. John Locke'a göre zihin doğuştan boş bir levhadır. Karşıtı, bilginin kaynağını akılda gören rasyonalizmdir (akılcılık).
        rasyonalizm,akilcilik=Rasyonalizm (akılcılık), doğru bilginin kaynağının akıl olduğunu savunur. Platon, Descartes ve Farabi bu görüşe yakındır. Karşıtı, bilginin deneyden geldiğini söyleyen empirizmdir.
        ahlak felsefesi,etik=Ahlak felsefesi (etik), iyi ile kötüyü, doğru eylemin ne olduğunu, özgürlük ve sorumluluğu sorgular. Örneğin Kant'a göre eylemi iyi yapan, ödev duygusuyla yapılması; faydacılara göre ise en çok kişiye en çok mutluluğu vermesidir.
        sosyoloji,toplum bilimi=Sosyoloji, toplumu, toplumsal ilişkileri, kurumları ve değişimi inceleyen bilimdir. Adını Auguste Comte koydu; Türkiye'de öncüsü Ziya Gökalp'tir. Anket, görüşme ve gözlem kullanır.
        psikoloji=Psikoloji, insanın ve hayvanın davranışlarını ve zihinsel süreçlerini inceleyen bilimdir. Wilhelm Wundt 1879'da Leipzig'de ilk laboratuvarı kurunca felsefeden ayrı bir bilim sayıldı.
        hac=Hac, gücü yeten Müslümanların ömründe bir kez, Zilhicce ayının belirli günlerinde Kâbe'yi ve çevresindeki kutsal yerleri ziyaret etmesidir. Farzları ihrama girmek, Arafat'ta vakfe yapmak ve Kâbe'yi tavaf etmektir. İslam'ın beş şartından biridir.
        imanin sartlari,imanin sartlari nelerdir,imanin sartlari kac=İmanın şartları altıdır: Allah'a, meleklerine, kitaplarına, peygamberlerine, ahiret gününe, kadere inanmak.
        zekat kimlere verilir,zekat kime verilir=Zekât, Tevbe suresinin 60. ayetinde sayılan kişilere verilir: yoksullar, düşkünler, borçlular, yolda kalmışlar gibi. Kişi zekâtını annesine, babasına, dedesine, ninesine, çocuklarına, torunlarına ve eşine veremez.
        hz muhammed ne zaman dogdu,peygamberimiz ne zaman dogdu,hz muhammed,hz muhammed kimdir=Hz. Muhammed 571'de Mekke'de doğdu. 610'da kırk yaşındayken Hira'da ilk vahiy geldi, 622'de Medine'ye hicret etti, 632'de Medine'de vefat etti. Annesi Âmine, babası Abdullah'tır.
    """.trimIndent().lines().flatMap { l -> val (k, v) = l.split('=', limit = 2); k.split(',').map { it.trim() to v.trim() } }.toMap()

    private val SORAR = Regex("\\b(?:ne|nedir|neden|niye|nicin|nasil|nerede|kim|kimdir|hangi\\w*|kac\\w*|anlat\\w*|acikla\\w*|ozetle\\w*|ozet\\w*|onemi|onemli|ozelli\\w*|fark\\w*|sonuc\\w*|sebep\\w*|sebeb\\w*|orne[kg]\\w*|bilgi|gorev\\w*|ogret\\w*|soyle\\w*|mi|midir|mu|mudur|yaz\\w*|kullanil\\w*)\\b")

    private fun gecer(soz: String, k: String): Boolean = soz == k || k.length >= 4 && (soz.startsWith(k) || k.last() in "kptc" && soz.startsWith(k.dropLast(1) + mapOf('k' to 'g', 'p' to 'b', 't' to 'd', 'c' to 'c').getValue(k.last()))) && soz.length - k.length <= 7

    /** Soruda adı geçen notlar; [ek]: başka tablolar. Zihne sorunun yanında gider. */
    fun ilgili(t: String, ek: Map<String, String>): String? {
        val s = t.split(' ')
        if (s.size > 30 || !SORAR.containsMatchIn(t)) return null
        fun uyar(k: String): Boolean = k.split(' ').let { p -> (p.size > 1 || p[0].length >= 4) && p.all { x -> s.any { gecer(it, x.removeSuffix("si").let { y -> if (y.length >= 4 && p.size > 1) y else x }) } } }
        val bulunan = (NOTLAR.entries + ek.entries).filter { uyar(it.key) }.sortedByDescending { it.key.length }.map { it.value }.distinct().take(2)
        // Telefonda her fazla söz bekletir: ikinci not ancak ikisi kısaysa gider.
        return if (bulunan.sumOf { it.length } <= 420) bulunan.joinToString(" ").ifEmpty { null } else bulunan[0]
    }
}
