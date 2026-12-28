package com.tini.ai

/**
 * Derste geçen kavramlar, formüller, icatlar, kitaplar, bölgeler ve ilk yardım. Küçük zihin bunların bir kısmını yanlış biliyor
 * ("Atatürk Samsun'da doğdu"), hepsi için de yirmi saniye düşünüyor; burada yazılı olan hemen ve doğru söylenir.
 */
internal object Ansiklopedi {
    private const val NE = "(?: (?:ne|nedir|nedir kisaca|ne demek|ne demektir|neye denir|nelerdir|neler|ne anlama gelir|kisaca|acikla|tanimi|tanimi nedir|tanimi ne|hangileri|hangileridir|say|sayar misin|sirala|anlat|ne ise yarar))"
    private const val KIM = "(?: (?:kim|kimdir|kimdi|kimler|ne|nedir|hangisi|hangisidir|soyle))?"

    /** Sözler=açıklama. Sözler virgülle ayrılır ve [sade] biçimindedir. */
    private fun tablo(s: String): Map<String, String> = s.trimIndent().lines().flatMap { l -> val (k, v) = l.split('=', limit = 2); k.split(',').map { it.trim() to v.trim() } }.toMap()

    internal val TERIM = tablo("""
        kara delik=Kara delik, çekimi ışığın bile kaçamayacağı kadar güçlü olan gök cismidir. Çoğu, çok büyük bir yıldızın ömrünün sonunda çökmesiyle oluşur.
        fotosentez=Fotosentez, bitkilerin güneş ışığıyla karbondioksit ve sudan besin yapmasıdır. Bu sırada havaya oksijen verirler. Yapraktaki klorofil ışığı yakalar.
        solunum=Solunum, hücrenin besini parçalayıp enerji elde etmesidir. Oksijenli solunumda besin ve oksijen harcanır; karbondioksit, su ve enerji çıkar.
        mitoz,mitoz bolunme=Mitozda bir hücreden, onunla aynı iki hücre oluşur. Kromozom sayısı değişmez; büyüme ve onarım böyle olur.
        mayoz,mayoz bolunme=Mayozda bir hücreden kromozom sayısı yarıya inmiş dört hücre oluşur. Üreme hücreleri böyle yapılır, çeşitlilik sağlar.
        dna=DNA, canlının kalıtım bilgisini taşıyan, çift sarmal biçiminde moleküldür. Dört bazı vardır: adenin, timin, guanin, sitozin.
        rna=RNA, DNA'daki bilgiyi taşıyıp protein yapımında görev alan tek zincirli moleküldür. Timin yerine urasil bulunur.
        gen=Gen, DNA'nın bir özelliği belirleyen parçasıdır.
        kromozom=Kromozom, DNA'nın proteinlerle paketlenmiş hâlidir. İnsanın vücut hücrelerinde 46 kromozom vardır.
        hucre=Hücre, canlının en küçük yapı ve görev birimidir. Hücre zarı, sitoplazma ve çoğunda çekirdek bulunur.
        mitokondri=Mitokondri, hücrenin enerji üreten organelidir. Oksijenli solunum burada tamamlanır.
        ribozom=Ribozom, hücrede protein yapılan yerdir.
        kloroplast=Kloroplast, bitki hücresinde fotosentezin yapıldığı, klorofil taşıyan organeldir.
        enzim=Enzim, canlıdaki tepkimeleri hızlandıran, kendisi harcanmayan maddedir.
        hormon=Hormon, bezlerin kana verdiği, vücudun işleyişini düzenleyen maddedir. İnsülin kan şekerini düşürür.
        ekosistem=Ekosistem, bir bölgedeki canlılarla cansız çevrenin birlikte oluşturduğu bütündür.
        besin zinciri=Besin zinciri, canlıların birbirini yiyerek enerjiyi aktarmasıdır: ot, çekirge, kurbağa, yılan, kartal gibi. Başında üreticiler vardır.
        evrim=Evrim, canlı topluluklarının kalıtsal özelliklerinin kuşaklar boyunca değişmesidir.
        virus=Virüs, yalnızca canlı bir hücrenin içinde çoğalabilen çok küçük yapıdır. Antibiyotikler virüse etki etmez.
        bakteri=Bakteri, çekirdeği olmayan tek hücreli canlıdır. Kimi hastalık yapar, kimi yararlıdır; yoğurdu bakteriler yapar.
        atom=Atom, elementin özelliğini taşıyan en küçük parçasıdır. Çekirdeğinde proton ve nötron, çevresinde elektronlar bulunur.
        molekul=Molekül, en az iki atomun bağ yaparak oluşturduğu yapıdır. Su molekülü iki hidrojen, bir oksijendir.
        element=Element, tek cins atomdan oluşan saf maddedir. Demir, oksijen, altın gibi.
        bilesik=Bileşik, farklı elementlerin belirli oranda birleşmesiyle oluşan saf maddedir. Su ve karbondioksit gibi.
        karisim=Karışım, maddelerin özelliklerini yitirmeden bir araya gelmesidir. Her yeri aynı görünen homojen, görünmeyen heterojendir.
        izotop=İzotoplar, proton sayısı aynı, nötron sayısı farklı atomlardır.
        iyon=İyon, elektron almış ya da vermiş atomdur. Elektron veren artı, alan eksi yüklü olur.
        asit=Asit, suya hidrojen iyonu veren maddedir; pH'ı 7'den küçüktür, turnusolu kırmızıya çevirir. Limon ve sirke asitlidir.
        baz=Baz, suya hidroksit iyonu veren maddedir; pH'ı 7'den büyüktür, turnusolu maviye çevirir. Sabun baziktir.
        ph=pH, bir sıvının asit mi baz mı olduğunu gösterir. 7 nötr, altı asit, üstü bazdır.
        kuvvet=Kuvvet, cismin hareketini ya da biçimini değiştiren etkidir. Birimi newtondur.
        ivme=İvme, hızın bir saniyede ne kadar değiştiğidir. Birimi metre bölü saniye karedir.
        surtunme kuvveti,surtunme=Sürtünme, birbirine değen yüzeyler arasında harekete karşı koyan kuvvettir.
        basinc=Basınç, birim yüzeye dik etki eden kuvvettir. Birimi paskaldır; yüzey küçüldükçe basınç artar.
        enerji=Enerji, iş yapabilme yeteneğidir. Yok olmaz, bir türden başkasına dönüşür. Birimi jouledür.
        yogunluk=Yoğunluk, birim hacimdeki madde miktarıdır: kütle bölü hacim. Suyunki santimetreküpte 1 gramdır.
        kutle=Kütle, madde miktarıdır; her yerde aynı kalır ve kilogramla ölçülür. Ağırlık ise yer çekimine göre değişir.
        agirlik=Ağırlık, cisme etki eden yer çekimi kuvvetidir. Newtonla ölçülür, Ay'da Dünya'dakinin yaklaşık altıda biridir.
        newtonun birinci yasasi,newtonun birinci kanunu,newtonun 1 yasasi,eylemsizlik yasasi=Newton'un birinci yasası, eylemsizlik: net kuvvet sıfırsa duran cisim durur, hareketli cisim aynı hızla düz gider.
        newtonun ikinci yasasi,newtonun ikinci kanunu,newtonun 2 yasasi,temel yasa=Newton'un ikinci yasası: net kuvvet = kütle × ivme, F = m × a. Kuvvet artınca ivme artar, kütle artınca azalır.
        newtonun ucuncu yasasi,newtonun ucuncu kanunu,newtonun 3 yasasi,etki tepki yasasi=Newton'un üçüncü yasası, etki-tepki: her kuvvete eşit büyüklükte ve ters yönde bir tepki kuvveti vardır.
        fotosentez denklemi,fotosentez formulu,fotosentezin denklemi=Fotosentez: 6CO₂ + 6H₂O + ışık → C₆H₁₂O₆ + 6O₂. Karbondioksit ve sudan, ışıkla besin ve oksijen oluşur.
        solunum denklemi,oksijenli solunum denklemi,oksijenli solunumun denklemi=Oksijenli solunum: C₆H₁₂O₆ + 6O₂ → 6CO₂ + 6H₂O + enerji (ATP).
        cumlenin ogeleri,cumle ogeleri=Cümlenin öğeleri: yüklem (iş, oluş, yargı), özne (işi yapan), nesne (işten etkilenen), yer tamlayıcısı (nereye, nerede, nereden) ve zarf tamlayıcısı (ne zaman, nasıl, neden). Önce yüklemi bul, sonra "kim, ne" diye sor.
        kafiye,uyak=Kafiye, dize sonlarındaki ses benzerliğidir. Tek ses yarım, iki ses tam, üç ve daha çok ses zengin kafiyedir. Yazılışı aynı, anlamı ayrı sözcüklerle cinaslı kafiye olur.
        redif=Redif, dize sonlarında görevi ve anlamı aynı olan ek ya da sözcüklerin yinelenmesidir. Önce redif, sonra kafiye aranır.
        standart sapma=Standart sapma, verilerin ortalamadan ne kadar uzağa yayıldığını gösterir. Küçükse veriler ortalamaya yakın, büyükse dağınıktır.
        newton kanunlari,newton yasalari,newtonun hareket yasalari,newtonun kanunlari,newtonun yasalari=Bir: net kuvvet yoksa cisim duruyorsa durur, gidiyorsa sabit hızla gider. İki: kuvvet eşittir kütle çarpı ivme. Üç: her etkiye eşit ve zıt bir tepki vardır.
        ohm kanunu,ohm yasasi=Ohm Yasası: gerilim eşittir akım çarpı direnç. V = I × R.
        isik yili=Işık yılı, ışığın bir yılda aldığı yoldur, yaklaşık 9,5 trilyon kilometre. Zaman değil, uzaklık birimidir.
        kuresel isinma=Küresel ısınma, havadaki sera gazlarının artmasıyla Dünya'nın ortalama sıcaklığının yükselmesidir. En büyük nedeni kömür, petrol ve gaz yakılmasıdır.
        sera etkisi=Sera etkisi, atmosferdeki gazların ısıyı tutmasıdır. Olmasa Dünya donardı; gazlar artınca ısınma da artar.
        deprem=Deprem, yer kabuğundaki kırılmayla açığa çıkan enerjinin yeri sarsmasıdır.
        fay hatti,fay=Fay, yer kabuğunda iki yanı birbirine göre kaymış kırıktır. Depremlerin çoğu faylarda olur.
        erozyon=Erozyon, toprağın su ve rüzgârla taşınıp gitmesidir. Ağaçlandırma onu azaltır.
        enlem=Enlem, bir yerin Ekvator'a uzaklığının derecesidir. Paraleller 0'dan 90'a kadar gider.
        boylam=Boylam, bir yerin Greenwich'ten geçen başlangıç meridyenine uzaklığının derecesidir. İki meridyen arası 4 dakikadır.
        ekvator=Ekvator, Dünya'yı kuzey ve güney yarım küreye ayıran, 0 derece enlemindeki dairedir.
        asal sayi,asal sayilar=Asal sayı, 1'den büyük olup yalnız 1'e ve kendisine bölünen sayıdır. 2, 3, 5, 7, 11, 13 gibi.
        rasyonel sayi,rasyonel sayilar=Rasyonel sayı, iki tam sayının oranı olarak yazılabilen sayıdır; paydası sıfır olamaz.
        irrasyonel sayi,irrasyonel sayilar=İrrasyonel sayı, iki tam sayının oranı olarak yazılamayan sayıdır. Pi ve karekök 2 gibi.
        mutlak deger=Mutlak değer, sayının sıfıra uzaklığıdır; eksi olamaz. Eksi 5'in mutlak değeri 5'tir.
        pi sayisi,pi=Pi, dairenin çevresinin çapına oranıdır, yaklaşık 3,14159.
        pisagor teoremi,pisagor bagintisi=Dik üçgende dik kenarların kareleri toplamı hipotenüsün karesine eşittir: a² + b² = c². 3, 4, 5 üçgeni gibi.
        fonksiyon=Fonksiyon, her girdiyi tam olarak bir çıktıya eşleyen kuraldır. f(x) = 2x + 1 ise f(3) = 7 olur.
        turev=Türev, bir fonksiyonun o andaki değişim hızıdır; eğrinin teğetinin eğimidir. x²'nin türevi 2x'tir.
        integral=İntegral, türevin tersidir; belirli integral eğrinin altında kalan alanı verir.
        obeb,ebob=EBOB, sayıların ortak bölenlerinin en büyüğüdür. 12 ile 18'in EBOB'u 6'dır.
        okek,ekok=EKOK, sayıların ortak katlarının en küçüğüdür. 4 ile 6'nın EKOK'u 12'dir.
        demokrasi=Demokrasi, halkın kendini seçtiği temsilcilerle yönettiği düzendir. Serbest seçim, eşitlik ve özgürlüklere dayanır.
        cumhuriyet=Cumhuriyet, devlet başkanının soydan gelmediği, egemenliğin millete ait olduğu yönetim biçimidir.
        monarsi=Monarşi, yetkinin kral ya da padişah gibi soydan gelen bir kişide olduğu yönetimdir.
        laiklik=Laiklik, devletin din kurallarına göre yönetilmemesi ve herkesin inancında özgür olmasıdır.
        ataturk ilkeleri,ataturkun ilkeleri=Atatürk ilkeleri altı tanedir: Cumhuriyetçilik, Milliyetçilik, Halkçılık, Devletçilik, Laiklik, İnkılapçılık.
        kapitulasyon,kapitulasyonlar=Kapitülasyonlar, Osmanlı'nın yabancı devletlere verdiği ticari ve hukuki ayrıcalıklardır. Lozan Antlaşması ile kaldırıldı.
        tekalifi milliye,tekalifi milliye emirleri,tekalif i milliye=Tekâlif-i Milliye, Sakarya Savaşı'ndan önce Mustafa Kemal'in ordunun ihtiyacı için halktan destek istediği emirlerdir; Ağustos 1921'de yayımlandı.
        misaki milli,misak i milli=Misak-ı Millî, vatanın sınırlarını ve bölünmezliğini belirten karardır; 28 Ocak 1920'de son Osmanlı Mebusan Meclisi'nde kabul edildi.
        ronesans=Rönesans, 14. ve 15. yüzyılda İtalya'da başlayan, sanat ve bilimde yeniden doğuş dönemidir.
        reform=Reform, 16. yüzyılda Almanya'da Martin Luther ile başlayan, Katolik Kilisesi'nde yenilik hareketidir.
        enflasyon=Enflasyon, fiyatların genel olarak sürekli artmasıdır; aynı parayla daha az şey alınır.
        gsyh,gayri safi yurt ici hasila=GSYH, bir ülkede bir yılda üretilen mal ve hizmetlerin toplam değeridir.
        yapay zeka=Yapay zekâ, bilgisayarların örneklerden öğrenip dil anlama, resim tanıma gibi işleri yapmasıdır. Ben de öyle bir şeyim!
        algoritma=Algoritma, bir işi bitirmek için sırayla izlenen açık adımlardır. Yemek tarifi gibi.
        islamin sartlari,islamin sarti=İslam'ın beş şartı: kelime-i şehadet, namaz, oruç, zekât, hac.
        divan edebiyati=Divan edebiyatı, Osmanlı döneminde aruz ölçüsüyle, Arapça ve Farsçanın etkisinde yazılan edebiyattır. Fuzuli, Baki, Nedim ustalarındandır.
        roman=Roman, yaşanmış ya da yaşanabilecek olayları kişi, yer ve zaman ayrıntısıyla anlatan uzun yazı türüdür.
        makale=Makale, bir konuda bilgi vermek ya da bir düşünceyi kanıtlarla savunmak için yazılan yazıdır.
        deneme=Deneme, yazarın bir konudaki düşüncelerini kanıtlama kaygısı olmadan, sohbet eder gibi yazdığı türdür.
        fabl=Fabl, kahramanları çoğunlukla hayvanlar olan ve sonunda ders veren kısa öyküdür. Ezop ve La Fontaine ünlüdür.
        epik siir=Epik şiir, kahramanlık ve savaşı coşkuyla anlatan şiirdir.
        lirik siir=Lirik şiir, aşk, özlem gibi duyguları içten anlatan şiirdir.
        present perfect,present perfect tense=Present perfect, geçmişte olup etkisi süren ya da zamanı söylenmeyen işler içindir: have ya da has, artı fiilin üçüncü hâli. "I have finished my homework."
        simple past,past simple,simple past tense=Simple past, geçmişte bitmiş işler içindir: fiilin ikinci hâli kullanılır, olumsuzu ve sorusu "did" ile yapılır. "I watched a film yesterday."
        simple present,present simple,simple present tense=Simple present, alışkanlıklar ve genel doğrular içindir. He, she, it öznelerinde fiile -s gelir. "She plays tennis."
        present continuous,present continuous tense=Present continuous, şu an olan işler içindir: am, is, are artı fiilin -ing hâli. "I am reading."
        past continuous,past continuous tense=Past continuous, geçmişte bir anda sürmekte olan işler içindir: was, were artı -ing. "I was sleeping when you called."
    """)

    /** "X ile Y farkı". */
    private val FARK = listOf(
        setOf("mitoz", "mayoz") to "Mitozda aynı iki hücre oluşur ve kromozom sayısı değişmez. Mayozda dört farklı hücre oluşur, kromozom sayısı yarıya iner. Mitoz büyüme, mayoz üreme içindir.",
        setOf("kutle", "agirlik") to "Kütle madde miktarıdır, her yerde aynıdır, kilogramla ölçülür. Ağırlık yer çekimi kuvvetidir, yere göre değişir, newtonla ölçülür.",
        setOf("element", "bilesik") to "Element tek cins atomdan, bileşik farklı atomların belirli oranda birleşmesinden oluşur. Oksijen element, su bileşiktir.",
        setOf("bilesik", "karisim") to "Bileşikte maddeler özelliğini yitirir ve oran sabittir. Karışımda özellikler korunur, oran değişebilir ve fiziksel yolla ayrılır.",
        setOf("asit", "baz") to "Asidin pH'ı 7'den küçüktür, turnusolu kırmızı yapar, tadı ekşidir. Bazın pH'ı 7'den büyüktür, turnusolu mavi yapar, ele kaygan gelir.",
        setOf("isi", "sicaklik") to "Isı, sıcaktan soğuğa geçen enerjidir, joule ile ölçülür. Sıcaklık, taneciklerin ortalama hareketinin ölçüsüdür, termometreyle ölçülür.",
        setOf("virus", "bakteri") to "Bakteri kendi başına yaşayan tek hücreli canlıdır, antibiyotik ona etki eder. Virüs yalnız canlı hücrede çoğalır, antibiyotikten etkilenmez.",
        setOf("hava durumu", "iklim") to "Hava durumu kısa süreli, iklim ise bir bölgenin uzun yıllar boyunca görülen ortalama hava özelliğidir.",
    )

    private val FORMUL = tablo("""
        hiz=Hız = yol ÷ zaman.
        yol=Yol = hız × zaman.
        zaman=Zaman = yol ÷ hız.
        kuvvet=Kuvvet = kütle × ivme, F = m × a.
        ivme=İvme = hız değişimi ÷ zaman.
        yogunluk,ozkutle=Yoğunluk = kütle ÷ hacim, d = m ÷ V.
        basinc=Katılarda basınç = kuvvet ÷ yüzey. Sıvılarda basınç = derinlik × yoğunluk × yer çekimi ivmesi.
        kinetik enerji=Kinetik enerji = ½ × kütle × hızın karesi.
        potansiyel enerji=Çekim potansiyel enerjisi = kütle × yer çekimi ivmesi × yükseklik.
        is=İş = kuvvet × yol.
        guc=Güç = iş ÷ zaman.
        agirlik=Ağırlık = kütle × yer çekimi ivmesi, G = m × g.
        ucgenin alani,ucgen alani,ucgen alan=Üçgenin alanı = taban × yükseklik ÷ 2.
        karenin alani,kare alani,kare alan=Karenin alanı = bir kenarın karesi.
        karenin cevresi,kare cevresi=Karenin çevresi = 4 × kenar.
        dikdortgenin alani,dikdortgen alani,dikdortgen alan=Dikdörtgenin alanı = kısa kenar × uzun kenar.
        dikdortgenin cevresi,dikdortgen cevresi=Dikdörtgenin çevresi = 2 × (kısa kenar + uzun kenar).
        dairenin alani,daire alani,daire alan,cemberin alani=Dairenin alanı = π × yarıçapın karesi.
        dairenin cevresi,daire cevresi,cemberin cevresi,cember cevresi=Çemberin çevresi = 2 × π × yarıçap.
        paralelkenarin alani,paralelkenar alani=Paralelkenarın alanı = taban × yükseklik.
        yamugun alani,yamuk alani=Yamuğun alanı = (alt taban + üst taban) × yükseklik ÷ 2.
        eskenar dortgenin alani,eskenar dortgen alani=Eşkenar dörtgenin alanı = köşegenlerin çarpımı ÷ 2.
        kupun hacmi,kup hacmi=Küpün hacmi = bir ayrıtın küpü.
        silindirin hacmi,silindir hacmi=Silindirin hacmi = π × yarıçapın karesi × yükseklik.
        koninin hacmi,koni hacmi=Koninin hacmi = π × yarıçapın karesi × yükseklik ÷ 3.
        kurenin hacmi,kure hacmi=Kürenin hacmi = 4 × π × yarıçapın küpü ÷ 3.
        kurenin alani,kurenin yuzey alani=Kürenin yüzey alanı = 4 × π × yarıçapın karesi.
        prizmanin hacmi,dikdortgenler prizmasinin hacmi=Dikdörtgenler prizmasının hacmi = en × boy × yükseklik.
        delta,diskriminant=Delta = b² - 4ac. Sıfırdan büyükse iki kök, sıfırsa tek kök vardır, küçükse gerçek kök yoktur.
        ikinci dereceden denklemin kokleri,ikinci derece denklem=Kökler = (-b ± √(b² - 4ac)) ÷ 2a.
        egim=Eğim = dikey değişim ÷ yatay değişim.
        permutasyon=P(n, r) = n! ÷ (n - r)!. Sıra önemlidir.
        kombinasyon=C(n, r) = n! ÷ (r! × (n - r)!). Sıra önemli değildir.
        faiz,basit faiz=Yıllık basit faiz = ana para × faiz oranı × yıl ÷ 100.
        vucut kitle indeksi=Vücut kitle indeksi = kilo ÷ boyun metre olarak karesi.
    """)

    private val ICAT = tablo("""
        telefon=Telefonun patentini 1876'da Alexander Graham Bell aldı.
        ampul=Kullanışlı ampulü 1879'da Thomas Edison geliştirdi.
        matbaa=Avrupa'da hareketli harfli matbaayı 1450 dolaylarında Johannes Gutenberg kurdu. Osmanlı'da ilk Türk matbaasını İbrahim Müteferrika 1727'de açtı.
        ucak=İlk motorlu uçuşu 1903'te Wright Kardeşler yaptı.
        yer cekimi,yer cekimi yasasi,yercekimi=Kütle çekim yasasını Isaac Newton buldu.
        radyo=Radyo haberleşmesini Guglielmo Marconi yaygınlaştırdı; Nikola Tesla da öncülerindendi.
        dinamit=Dinamiti Alfred Nobel icat etti.
        penisilin=Penisilini 1928'de Alexander Fleming buldu.
        buhar makinesi=Buhar makinesini James Watt geliştirip verimli hâle getirdi.
        www,web,world wide web=Web'i 1989'da Tim Berners-Lee tasarladı.
        kuduz asisi=Kuduz aşısını 1885'te Louis Pasteur geliştirdi.
        cicek asisi,asi=İlk aşıyı, çiçek hastalığına karşı 1796'da Edward Jenner yaptı.
        gorelilik,izafiyet,gorelilik teorisi,izafiyet teorisi=Görelilik kuramını Albert Einstein ortaya koydu.
        periyodik tablo,periyodik cetvel=Periyodik tabloyu 1869'da Dmitri Mendeleyev düzenledi.
        radyum=Radyumu 1898'de Marie ve Pierre Curie buldu.
        cebir=Cebirin kurucusu sayılan bilgin Harezmî'dir.
        evrim teorisi,evrim=Doğal seçilimle evrimi Charles Darwin ortaya koydu.
    """)

    /** Eser=yazarı. */
    private val ESER = tablo("""
        nutuk=Nutuk, Mustafa Kemal Atatürk'ün eseri.
        safahat=Safahat, Mehmet Akif Ersoy'un şiir kitabı.
        calikusu=Çalıkuşu'nu Reşat Nuri Güntekin yazdı.
        yaprak dokumu=Yaprak Dökümü'nü Reşat Nuri Güntekin yazdı.
        kurk mantolu madonna=Kürk Mantolu Madonna'yı Sabahattin Ali yazdı.
        kuyucakli yusuf=Kuyucaklı Yusuf'u Sabahattin Ali yazdı.
        icimizdeki seytan=İçimizdeki Şeytan'ı Sabahattin Ali yazdı.
        ince memed=İnce Memed'i Yaşar Kemal yazdı.
        ask i memnu,aski memnu=Aşk-ı Memnu'yu Halit Ziya Uşaklıgil yazdı.
        mai ve siyah=Mai ve Siyah'ı Halit Ziya Uşaklıgil yazdı.
        sinekli bakkal=Sinekli Bakkal'ı Halide Edib Adıvar yazdı.
        atesten gomlek=Ateşten Gömlek'i Halide Edib Adıvar yazdı.
        yaban=Yaban'ı Yakup Kadri Karaosmanoğlu yazdı.
        kiralik konak=Kiralık Konak'ı Yakup Kadri Karaosmanoğlu yazdı.
        dokuzuncu hariciye kogusu=Dokuzuncu Hariciye Koğuşu'nu Peyami Safa yazdı.
        fatih harbiye=Fatih-Harbiye'yi Peyami Safa yazdı.
        araba sevdasi=Araba Sevdası'nı Recaizade Mahmut Ekrem yazdı.
        intibah=İntibah'ı Namık Kemal yazdı.
        vatan yahut silistre=Vatan yahut Silistre'yi Namık Kemal yazdı.
        sair evlenmesi=Şair Evlenmesi'ni Şinasi yazdı.
        eylul=Eylül'ü Mehmet Rauf yazdı.
        saatleri ayarlama enstitusu=Saatleri Ayarlama Enstitüsü'nü Ahmet Hamdi Tanpınar yazdı.
        huzur=Huzur'u Ahmet Hamdi Tanpınar yazdı.
        tutunamayanlar=Tutunamayanlar'ı Oğuz Atay yazdı.
        benim adim kirmizi=Benim Adım Kırmızı'yı Orhan Pamuk yazdı.
        kar=Kar'ı Orhan Pamuk yazdı.
        sefiller=Sefiller'i Victor Hugo yazdı.
        suc ve ceza=Suç ve Ceza'yı Dostoyevski yazdı.
        savas ve baris=Savaş ve Barış'ı Tolstoy yazdı.
        anna karenina=Anna Karenina'yı Tolstoy yazdı.
        kucuk prens=Küçük Prens'i Antoine de Saint-Exupéry yazdı.
        don kisot=Don Kişot'u Cervantes yazdı.
        hamlet,romeo ve juliet,macbeth=Shakespeare yazdı.
        hayvan ciftligi,1984=George Orwell yazdı.
        seker portakali=Şeker Portakalı'nı José Mauro de Vasconcelos yazdı.
        simyaci=Simyacı'yı Paulo Coelho yazdı.
        kutadgu bilig=Kutadgu Bilig'i Yusuf Has Hacib yazdı.
        divanu lugatit turk,divan i lugatit turk,divani lugatit turk=Dîvânu Lugâti't-Türk'ü Kaşgarlı Mahmud yazdı.
        mesnevi=Mesnevi'yi Mevlânâ Celâleddîn-i Rûmî yazdı.
        seyahatname=Seyahatnâme'yi Evliya Çelebi yazdı.
        kasagi=Kaşağı'yı Ömer Seyfettin yazdı.
    """)

    private val BOLGE = tablo("""
        marmara=Balıkesir, Bilecik, Bursa, Çanakkale, Edirne, İstanbul, Kırklareli, Kocaeli, Sakarya, Tekirdağ, Yalova
        ege=Afyonkarahisar, Aydın, Denizli, İzmir, Kütahya, Manisa, Muğla, Uşak
        akdeniz=Adana, Antalya, Burdur, Hatay, Isparta, Kahramanmaraş, Mersin, Osmaniye
        ic anadolu=Aksaray, Ankara, Çankırı, Eskişehir, Karaman, Kayseri, Kırıkkale, Kırşehir, Konya, Nevşehir, Niğde, Sivas, Yozgat
        karadeniz=Amasya, Artvin, Bartın, Bayburt, Bolu, Çorum, Düzce, Giresun, Gümüşhane, Karabük, Kastamonu, Ordu, Rize, Samsun, Sinop, Tokat, Trabzon, Zonguldak
        dogu anadolu=Ağrı, Ardahan, Bingöl, Bitlis, Elazığ, Erzincan, Erzurum, Hakkâri, Iğdır, Kars, Malatya, Muş, Tunceli, Van
        guneydogu anadolu,guneydogu=Adıyaman, Batman, Diyarbakır, Gaziantep, Kilis, Mardin, Siirt, Şanlıurfa, Şırnak
    """)
    private val BOLGE_ADI = mapOf("marmara" to "Marmara", "ege" to "Ege", "akdeniz" to "Akdeniz", "ic anadolu" to "İç Anadolu", "karadeniz" to "Karadeniz", "dogu anadolu" to "Doğu Anadolu", "guneydogu anadolu" to "Güneydoğu Anadolu", "guneydogu" to "Güneydoğu Anadolu")
    internal fun bolgeler(): Map<String, List<String>> = BOLGE.filterKeys { it != "guneydogu" }.mapValues { it.value.split(", ") }

    private val PARA = tablo("""
        turkiye=Türk lirası
        amerika,abd,amerika birlesik devletleri=Amerikan doları
        ingiltere,birlesik krallik=sterlin
        almanya,fransa,italya,ispanya,hollanda,belcika,yunanistan,portekiz,avusturya,finlandiya,irlanda=euro
        japonya=yen
        cin=yuan
        rusya=ruble
        isvicre=İsviçre frangı
        azerbaycan=manat
        hindistan=rupi
        guney kore=won
        ukrayna=grivna
        polonya=zloti
        isvec=İsveç kronu
        norvec=Norveç kronu
        danimarka=Danimarka kronu
        iran=İran riyali
        irak=Irak dinarı
        suudi arabistan=Suudi riyali
        misir=Mısır lirası
        brezilya=real
        kanada=Kanada doları
        avustralya=Avustralya doları
        meksika=Meksika pesosu
        macaristan=forint
        gurcistan=lari
        kazakistan=tenge
    """)

    private val DIL = tablo("""
        almanya,avusturya=Almanca
        fransa=Fransızca
        ingiltere,amerika,abd,avustralya=İngilizce
        italya=İtalyanca
        ispanya,meksika,arjantin,kolombiya,sili,peru,kuba=İspanyolca
        portekiz,brezilya=Portekizce
        hollanda=Felemenkçe
        belcika=Felemenkçe, Fransızca ve Almanca
        isvicre=Almanca, Fransızca, İtalyanca ve Romanşça
        kanada=İngilizce ve Fransızca
        japonya=Japonca
        cin=Çince
        rusya=Rusça
        yunanistan=Yunanca
        iran=Farsça
        misir,suudi arabistan,suriye,fas,cezayir=Arapça
        irak=Arapça ve Kürtçe
        azerbaycan=Azerbaycan Türkçesi
        guney kore,kore=Korece
        hindistan=en yaygını Hintçe; İngilizce ve yirmiden çok resmî dil daha var
        turkiye=Türkçe
    """)

    /** Fiilin üç hâli ve anlamı. */
    private val FIILLER = ("be was/were been olmak|become became become olmak|begin began begun başlamak|break broke broken kırmak|bring brought brought getirmek|build built built inşa etmek|buy bought bought satın almak|catch caught caught yakalamak|" +
        "choose chose chosen seçmek|come came come gelmek|cut cut cut kesmek|do did done yapmak|draw drew drawn çizmek|drink drank drunk içmek|drive drove driven sürmek|eat ate eaten yemek|fall fell fallen düşmek|feel felt felt hissetmek|" +
        "fight fought fought savaşmak|find found found bulmak|fly flew flown uçmak|forget forgot forgotten unutmak|get got got almak|give gave given vermek|go went gone gitmek|grow grew grown büyümek|have had had sahip olmak|hear heard heard duymak|" +
        "hit hit hit vurmak|hold held held tutmak|keep kept kept saklamak|know knew known bilmek|learn learned learned öğrenmek|leave left left ayrılmak|lose lost lost kaybetmek|make made made yapmak|mean meant meant anlamına gelmek|meet met met buluşmak|" +
        "pay paid paid ödemek|put put put koymak|read read read okumak|ride rode ridden binmek|ring rang rung çalmak|run ran run koşmak|say said said demek|see saw seen görmek|sell sold sold satmak|send sent sent göndermek|sing sang sung şarkı söylemek|" +
        "sit sat sat oturmak|sleep slept slept uyumak|speak spoke spoken konuşmak|spend spent spent harcamak|stand stood stood ayakta durmak|steal stole stolen çalmak|swim swam swum yüzmek|take took taken almak|teach taught taught öğretmek|" +
        "tell told told anlatmak|think thought thought düşünmek|throw threw thrown atmak|understand understood understood anlamak|wake woke woken uyanmak|wear wore worn giymek|win won won kazanmak|write wrote written yazmak").split('|').map { it.split(' ', limit = 4) }

    private val YAZARLAR = ("Çalıkuşu=Reşat Nuri Güntekin|Kürk Mantolu Madonna=Sabahattin Ali|İnce Memed=Yaşar Kemal|Aşk-ı Memnu=Halit Ziya Uşaklıgil|Sinekli Bakkal=Halide Edib Adıvar|Yaban=Yakup Kadri Karaosmanoğlu|Dokuzuncu Hariciye Koğuşu=Peyami Safa|" +
        "Araba Sevdası=Recaizade Mahmut Ekrem|İntibah=Namık Kemal|Eylül=Mehmet Rauf|Saatleri Ayarlama Enstitüsü=Ahmet Hamdi Tanpınar|Tutunamayanlar=Oğuz Atay|Benim Adım Kırmızı=Orhan Pamuk|Safahat=Mehmet Akif Ersoy|Sefiller=Victor Hugo|" +
        "Suç ve Ceza=Fyodor Dostoyevski|Savaş ve Barış=Lev Tolstoy|Küçük Prens=Antoine de Saint-Exupéry|Don Kişot=Miguel de Cervantes|Romeo ve Juliet=William Shakespeare|Hayvan Çiftliği=George Orwell|Kutadgu Bilig=Yusuf Has Hacib|Seyahatnâme=Evliya Çelebi|Kaşağı=Ömer Seyfettin")
        .split('|').map { it.substringBefore('=') to it.substringAfter('=') }

    fun eserSorusu(sec: (Int) -> Int): Ogretmen.Soru = YAZARLAR[sec(YAZARLAR.size)].let { (e, y) ->
        val ad = sade(y).split(' ')
        Ogretmen.Soru("\"$e\" kimin eseri?", listOf(sade(y), ad.last(), ad.takeLast(2).joinToString(" "), ad.dropLast(1).joinToString(" ")).distinct(), "\"$e\", yazarı $y.")
    }
    fun fiilSorusu(sec: (Int) -> Int): Ogretmen.Soru = FIILLER.filter { '/' !in it[1] }.let { l -> l[sec(l.size)] }.let { f -> Ogretmen.Soru("\"${f[0]}\" fiilinin ikinci hâli ne?", listOf(f[1], "${f[1]} ${f[2]}"), "${f[0]}, ${f[1]}, ${f[2]}: ${f[3]}.") }
    fun bolgeSorusu(sec: (Int) -> Int): Ogretmen.Soru = Bilgiler.ILLER[sec(Bilgiler.ILLER.size)].let { il ->
        val b = bolgeler().entries.first { il in it.value }.key
        Ogretmen.Soru("$il hangi bölgede?", listOf(b, "$b bolgesi", "$b bolgesinde", if (b == "guneydogu anadolu") "guneydogu" else b), "$il, ${BOLGE_ADI[b]} Bölgesi'nde.")
    }

    private class Olgu(soz: String, val cevap: String) { val soz = Regex(soz) }
    private val OLGULAR = listOf(
        Olgu("(?:gunes sisteminde |toplam )?kac gezegen var(?:dir)?|gezegenler(?: (?:neler|nelerdir|sirasiyla|sirayla))*|gezegenlerin sirasi(?: ne)?", "Güneş'ten uzaklığa göre sekiz gezegen var: Merkür, Venüs, Dünya, Mars, Jüpiter, Satürn, Uranüs, Neptün. Plüton 2006'dan beri cüce gezegen sayılıyor."),
        Olgu("balik(?:lar)? (?:uyur mu|nasil uyur)", "Uyurlar ama göz kapakları olmadığı için gözleri açık kalır. Çoğu dipte ya da bir köşede yavaşlayıp dinlenir."),
        Olgu("(?:misir )?piramit\\w* (?:kim(?:ler)? (?:yapti|yapmis|insa etti)|nasil yapildi)", "Piramitleri Eski Mısır'da firavunlara mezar olarak binlerce işçi yaptı. En büyüğü Keops Piramidi, yaklaşık 4.500 yıl önce Gize'de bitti. Taşların tam olarak nasıl taşındığı hâlâ araştırılıyor."),
        Olgu("(?:chat ?gpt|gpt) (?:nedir|ne|ne demek)", "ChatGPT, OpenAI'ın yazıyla sohbet eden yapay zekâsıdır, 2022 sonunda çıktı. İnternetteki sunucularda çalışır; ben ise telefonunun içinde çalışırım."),
        Olgu("youtube(?:u|yi)? (?:kim(?:ler)? (?:kurdu|buldu|yapti)|ne zaman kuruldu)", "YouTube'u 2005'te Chad Hurley, Steve Chen ve Jawed Karim kurdu. 2006'da Google satın aldı."),
        Olgu("google(?:i|yi)? (?:kim(?:ler)? (?:kurdu|buldu|yapti)|ne zaman kuruldu)", "Google'ı 1998'de Larry Page ve Sergey Brin kurdu."),
        Olgu("instagram(?:i)? (?:kim(?:ler)? (?:kurdu|buldu|yapti)|ne zaman kuruldu)", "Instagram'ı 2010'da Kevin Systrom ve Mike Krieger çıkardı. 2012'de Facebook satın aldı."),
        Olgu("internet(?:i)? (?:kim(?:ler)? (?:buldu|icat etti|yapti)|ne zaman (?:bulundu|icat edildi))", "İnternetin atası 1969'da ABD'de kurulan ARPANET'tir; dilini Vint Cerf ve Bob Kahn geliştirdi. Web sayfalarını ise 1989'da Tim Berners-Lee buldu."),
        Olgu("futbol(?:da)? (?:(?:bir )?takim(?:da)? )?kac kisi(?:yle)?(?: (?:oynanir|oynar|var|olur))?|futbol(?: maci)? kac dakika(?: surer)?", "Futbol 11'er kişilik iki takımla, 45'er dakikalık iki devrede oynanır."),
        Olgu("basketbol(?:da)? (?:(?:bir )?takim(?:da)? )?kac kisi(?:yle)?(?: (?:oynanir|oynar|var|olur))?|basketbol(?: maci)? kac dakika(?: surer)?", "Basketbol 5'er kişilik iki takımla, 10'ar dakikalık dört çeyrekte oynanır. NBA'de çeyrekler 12 dakikadır."),
        Olgu("voleybol(?:da)? (?:(?:bir )?takim(?:da)? )?kac kisi(?:yle)?(?: (?:oynanir|oynar|var|olur))?|voleybol(?:da)? kac set\\w*(?: .*)?", "Voleybol 6'şar kişiyle oynanır; üç set alan kazanır. Setler 25, beşinci set 15 sayıda biter, iki farkla."),
        Olgu("2022 dunya kupasi(?:ni)? kim (?:kazandi|aldi)|dunya kupasi(?:ni)? (?:kim (?:kazandi|aldi) 2022(?: de)?|2022(?: de)? kim (?:kazandi|aldi))|2022 dunya sampiyonu(?: kim)?", "2022 Dünya Kupası'nı Arjantin kazandı; finalde Fransa'yı penaltılarla yendi."),
        Olgu("galatasaray(?: kulubu)? (?:ne zaman|kac yilinda) kuruldu|galatasaray(?:i)? kim kurdu", "Galatasaray'ı 1905'te Ali Sami Yen ve arkadaşları kurdu."),
        Olgu("fenerbahce(?: kulubu)? (?:ne zaman|kac yilinda) kuruldu", "Fenerbahçe 1907'de İstanbul Kadıköy'de kuruldu."),
        Olgu("besiktas(?: kulubu)? (?:ne zaman|kac yilinda) kuruldu", "Beşiktaş 1903'te jimnastik kulübü olarak kuruldu."),
        Olgu("trabzonspor(?: kulubu)? (?:ne zaman|kac yilinda) kuruldu", "Trabzonspor 1967'de kuruldu."),
        Olgu("(?:turkiyenin |turkiye nin )?ilk cumhurbaskani(?: (?:kim|kimdir|kimdi))?", "Türkiye'nin ilk cumhurbaşkanı Mustafa Kemal Atatürk'tür, 1923'ten 1938'e kadar. Ardından İsmet İnönü geldi."),
        Olgu("(?:turkiyenin |turkiye nin )?ilk basbakani(?: (?:kim|kimdir|kimdi))?", "Cumhuriyetin ilk başbakanı İsmet İnönü'dür."),
        Olgu("23 nisan(?:in)? (?:ne bayrami|nedir|ne|neden kutlan\\w*|onemi(?: ne)?|anlami(?: ne)?)", "23 Nisan Ulusal Egemenlik ve Çocuk Bayramı'dır. 1920'de o gün TBMM açıldı; Atatürk bayramı çocuklara armağan etti."),
        Olgu("19 mayis(?:in)? (?:ne bayrami|nedir|ne|neden kutlan\\w*|onemi(?: ne)?|anlami(?: ne)?)", "19 Mayıs Atatürk'ü Anma, Gençlik ve Spor Bayramı'dır. Mustafa Kemal 1919'da o gün Samsun'a çıkarak Kurtuluş Savaşı'nı başlattı."),
        Olgu("30 agustos(?:un)? (?:ne bayrami|nedir|ne|neden kutlan\\w*|onemi(?: ne)?|anlami(?: ne)?)", "30 Ağustos Zafer Bayramı'dır. 1922'de o gün Başkomutanlık Meydan Muharebesi kazanıldı."),
        Olgu("29 ekim(?:in)? (?:ne bayrami|nedir|ne|neden kutlan\\w*|onemi(?: ne)?|anlami(?: ne)?)", "29 Ekim Cumhuriyet Bayramı'dır. Cumhuriyet 1923'te o gün ilan edildi."),
        Olgu("15 temmuz(?:un)? (?:ne bayrami|ne gunu|nedir|neden (?:kutlan|anil)\\w*|onemi(?: ne)?|anlami(?: ne)?)", "15 Temmuz Demokrasi ve Millî Birlik Günü'dür. 2016'daki darbe girişiminin durdurulması ve hayatını kaybedenler anılır."),
        Olgu("10 kasim(?:da)? (?:saat kacta|nedir|ne oldu|onemi(?: ne)?|neden .*)|ataturk (?:saat kacta|kacta) (?:oldu|vefat etti)", "10 Kasım 1938'de saat dokuzu beş geçe Atatürk, Dolmabahçe Sarayı'nda hayatını kaybetti. Her yıl o saatte saygı duruşu yapılır."),
        Olgu("(?:1 |bir )?(elma|muz|yumurta|ekmek dilimi|dilim ekmek)(?:da|de|nin)? kac kalori(?: var)?|kac kalori(?: var)? (?:1 |bir )?(?:elma|muz|yumurta|dilim ekmek)(?:da|de)?", "Yaklaşık değerler: orta boy elma 95, muz 105, haşlanmış yumurta 75, bir dilim ekmek 70-80 kalori."),
        Olgu("(?:cok )?(?:stresliyim|gerginim)|(?:cok )?stres (?:altindayim|oldum)|stres(?:imi)? (?:nasil (?:azalt\\w*|at\\w*|gecer)|azalt\\w*)", "Dört say nefes al, altı say ver, bunu bir dakika yap. Sonra kafandakileri kâğıda yaz, yalnız ilk küçük adımı seç. Kısa bir yürüyüş de iyi gelir. Haftalarca geçmiyorsa ailene ya da rehber öğretmenine anlat."),
        Olgu("yumurta(?:yi)? (?:kac dakika(?:da)?|ne kadar|nasil|kac dk(?:da)?) (?:haslan\\w*|piser|pisir\\w*|kaynat\\w*)(?: (?:lazim|gerek|gerekir))?|haslanmis yumurta nasil yapilir", "Su kaynadıktan sonra say: rafadan 3-4, kayısı kıvamı 6-7, katı 9-10 dakika. Çıkarınca soğuk suya koyarsan kolay soyulur."),
        Olgu("ruyamda .+ (?:ne demek|anlami(?: ne)?|ne anlama gelir|neye isaret(?: eder)?|yorumla|yorumu(?: ne)?)|ruya (?:yorumla|tabiri|yorumu)\\w*(?: misin)?|(?:benim )?ruyami yorumla\\w*(?: misin)?", "Rüyaların kesin bir anlamı yok; bilim, geleceği haber verdiklerini göstermiyor. Çoğu zaman gün içinde yaşadıklarımızdan, duygularımızdan ve kaygılarımızdan izler taşır. İstersen rüyanı anlat, üstüne konuşalım."),
        Olgu("(?:insan(?:lar)? )?(?:neden|niye|nicin) esner(?:iz|ler)?|esneme(?:nin)? (?:nedeni|sebebi)(?: ne(?:dir)?)?", "Esnemenin nedeni kesin bilinmiyor. Uykulu ya da sıkılmışken uyanık kalmaya, beynin serinlemesine yardım ettiği düşünülüyor; başkasını görünce de bulaşıyor."),
        Olgu("(?:gunde )?kac saat uyumaliyim|(?:gunde )?kac saat uyumak (?:lazim|gerekir|gerek)|(?:gencler|ergenler|cocuklar) kac saat uyumali", "6-12 yaş için 9-12 saat, 13-18 yaş için 8-10 saat, yetişkinler için en az 7 saat uyku önerilir."),
        Olgu("(?:gunde )?(?:kac bardak|kac litre|ne kadar) su (?:icmeliyim|icmek (?:lazim|gerekir)|icilmeli|icmeli)", "Çoğu insana günde 6-8 bardak yeter; sıcakta ve sporda daha çok iç. Susamayı beklememek iyi olur."),
        Olgu("ataturk (?:kac yasinda|kacinda) (?:oldu|vefat etti|hayatini kaybetti)", "Atatürk 1881'de doğdu, 10 Kasım 1938'de 57 yaşında hayatını kaybetti."),
        Olgu("(?:(?:1|bir) )?ucgen(?:in|de)? ic acilar(?:i|inin)?(?: toplami)?(?: (?:kac|ne|kac derece|nedir))?", "Üçgenin iç açılarının toplamı 180 derecedir; dış açılarınınki 360."),
        Olgu("(?:dortgen|kare|dikdortgen)(?:in|nin|de)? ic acilar(?:i|inin)?(?: toplami)?(?: (?:kac|ne|kac derece|nedir))?", "Dörtgenin iç açılarının toplamı 360 derecedir."),
        Olgu("(?:ilk )?asal sayilar(?:i)? (?:say|sirala|yaz|soyle|neler|hangileri|nelerdir)", "50'ye kadar asal sayılar: 2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47."),
        Olgu("ataturk(?:un|)? (?:dogum yeri|nerede dog(?:du|mus\\w*)|nereli|nerelidir|hangi sehirde dog\\w*)$NE?(?: neresi\\w*)?", "Atatürk 1881'de Selanik'te doğdu."),
        Olgu("ataturk(?:un)? (?:annesi\\w*)(?: adi\\w*)?$KIM", "Atatürk'ün annesi Zübeyde Hanım."), Olgu("ataturk(?:un)? babasi\\w*(?: adi\\w*)?$KIM", "Atatürk'ün babası Ali Rıza Efendi."),
        Olgu("ataturk(?:un)? (?:kardesi|kiz kardesi)\\w*(?: adi\\w*)?$KIM", "Atatürk'ün kız kardeşi Makbule Atadan."),
        Olgu("ataturk(?:un)? (?:mezari|kabri|naasi) nerede|anitkabir nerede(?:dir)?|anitkabir hangi (?:il|sehir)de(?:dir)?", "Anıtkabir, Ankara'da."),
        Olgu("turkiye(?:nin|de)? ilk cumhurbaskani$KIM", "Türkiye'nin ilk cumhurbaşkanı Mustafa Kemal Atatürk."), Olgu("turkiye(?:nin)? ikinci cumhurbaskani$KIM", "İkinci cumhurbaşkanı İsmet İnönü."), Olgu("turkiye(?:nin)? ilk basbakani$KIM", "İlk başbakan İsmet İnönü."),
        Olgu("turkiye(?:nin)? ilk kadin basbakani$KIM", "Tansu Çiller, 1993'te başbakan oldu."), Olgu("ilk (?:turk )?kadin (?:savas )?pilot(?:u|umuz)?$KIM", "Sabiha Gökçen, dünyanın ilk kadın savaş pilotu olarak bilinir."),
        Olgu("(?:ilk osmanli padisahi|osmanlinin (?:ilk padisahi|kurucusu)|osmanli (?:devletinin |imparatorlugunun )?(?:ilk padisahi|kurucusu)|osmanliyi kim kurdu)$KIM", "Osman Bey."),
        Olgu("(?:son osmanli padisahi|osmanlinin son padisahi|osmanli (?:devletinin |imparatorlugunun )?son padisahi)$KIM", "Son padişah VI. Mehmed Vahdettin."),
        Olgu("(?:osmanli(?:nin)? )?(?:en uzun sure )(?:tahtta kalan |hukum suren )?(?:osmanli )?padisah(?:i)?$KIM", "En uzun Kanuni Sultan Süleyman tahtta kaldı: 46 yıl."),
        Olgu("osmanli padisahlari(?:nin)?(?: (?:sirasi|sirayla|neler|kimler|kimlerdir|say|sirala|listesi))*", "İlk on: Osman Bey, Orhan Bey, I. Murad, Yıldırım Bayezid, Çelebi Mehmed, II. Murad, Fatih Sultan Mehmed, II. Bayezid, Yavuz Sultan Selim, Kanuni Sultan Süleyman. Toplam 36 padişah var; sonuncusu VI. Mehmed Vahdettin."),
        Olgu("(?:kac |osmanlida kac |osmanlinin kac )(?:osmanli )?padisah(?:i)?(?: var\\w*)?", "Osmanlı'da 36 padişah tahta çıktı."),
        Olgu("turkiye(?:nin)? (?:kara )?(?:komsulari|sinir komsulari)(?: (?:kim|kimler|kimlerdir|neler|nelerdir|hangileri|say))?|turkiye(?:nin)? kac komsusu var|turkiye hangi ulkelerle komsu\\w*", "Türkiye'nin sekiz kara komşusu var: Yunanistan, Bulgaristan, Gürcistan, Ermenistan, Azerbaycan (Nahçıvan), İran, Irak, Suriye."),
        Olgu("turkiye(?:nin|de)? (?:cografi )?(?:bolgeleri|kac (?:cografi )?bolge(?:si|ye)?)(?: (?:neler|nelerdir|hangileri|say|var|vardir|ayrilir))*", "Yedi bölge var: Marmara, Ege, Akdeniz, İç Anadolu, Karadeniz, Doğu Anadolu, Güneydoğu Anadolu."),
        Olgu("turkiye(?:nin|yi)? (?:cevreleyen |)?(?:denizleri|kac denizi)(?: (?:neler|nelerdir|hangileri|var))*|turkiyeyi cevreleyen denizler(?: neler)?", "Karadeniz, Marmara, Ege ve Akdeniz."),
        Olgu("turkiye(?:nin)? (?:yuzolcumu|yuz olcumu|alani)(?: (?:ne kadar|kac|kac kilometre\\w*|nedir).*)?", "Türkiye'nin yüzölçümü yaklaşık 783 bin kilometrekare."),
        Olgu("turkiyenin en (?:dogu(?:su|sundaki il|daki ili)?|bati(?:si|sindaki il|daki ili)?|kuzey(?:i|indeki il|deki ili)?|guney(?:i|indeki il|deki ili)?)(?: (?:ucu|noktasi|neresi\\w*|hangi il|hangisi|ne))*", "En doğumuz Iğdır, en batımız Çanakkale'nin Gökçeada'sı, en kuzeyimiz Sinop'un İnceburun'u, en güneyimiz Hatay."),
        Olgu("bandirma (?:nerede|hangi ilde|hangi ile bagli|nereye bagli|hangi bolgede)\\w*", "Bandırma, Marmara Denizi kıyısında, Balıkesir'in bir ilçesidir."),
        Olgu("balikesir(?:in)? (?:kac ilcesi var|ilceleri(?: (?:neler|nelerdir|say|hangileri))?)", "Balıkesir'in 20 ilçesi var: Altıeylül, Ayvalık, Balya, Bandırma, Bigadiç, Burhaniye, Dursunbey, Edremit, Erdek, Gömeç, Gönen, Havran, İvrindi, Karesi, Kepsut, Manyas, Marmara, Savaştepe, Sındırgı, Susurluk."),
        Olgu("dunyanin en uzun (?:nehri|irmagi)$NE?(?: hangisi\\w*)?|(?:dunyadaki )?en uzun (?:nehir|irmak)(?: (?:hangisi|ne|nerede|neresi)\\w*)?", "En uzun nehir genellikle Nil sayılır, yaklaşık 6650 kilometre; Amazon ona çok yakındır."),
        Olgu("dunyanin en kalabalik (?:ulkesi|ulke)$NE?(?: hangisi\\w*)?", "En kalabalık ülke Hindistan; 2023'te Çin'i geçti."), Olgu("dunyanin en kucuk ulkesi$NE?(?: hangisi\\w*| neresi\\w*)?", "En küçük ülke Vatikan."),
        Olgu("dunyanin en buyuk (?:colu|sicak colu)(?: .*)?", "En büyük sıcak çöl Sahra. Soğuk çöller de sayılırsa Antarktika."), Olgu("dunyanin en buyuk adasi(?: .*)?", "En büyük ada Grönland."), Olgu("dunyanin en derin (?:yeri|noktasi|cukuru)(?: .*)?", "En derin yer Mariana Çukuru, yaklaşık 11 kilometre."),
        Olgu("(?:ayin dunyaya|dunyanin aya) (?:uzakligi|mesafesi)(?: .*)?|ay (?:dunyaya )?ne kadar uzak\\w*", "Ay, Dünya'ya ortalama 384 bin kilometre uzaktadır."), Olgu("(?:gunesin dunyaya|dunyanin gunese) (?:uzakligi|mesafesi)(?: .*)?|gunes (?:dunyaya )?ne kadar uzak\\w*", "Güneş, Dünya'ya yaklaşık 150 milyon kilometre uzaktadır; ışığı bize 8 dakikada gelir."),
        Olgu("dunya(?:nin)? (?:kac yasinda\\w*|yasi(?: kac\\w*)?)", "Dünya yaklaşık 4,5 milyar yaşında."), Olgu("evren(?:in)? (?:kac yasinda\\w*|yasi(?: kac\\w*)?)", "Evren yaklaşık 13,8 milyar yaşında."),
        Olgu("(?:gokyuzu neden mavi\\w*|neden gokyuzu mavi\\w*|gokyuzu niye mavi\\w*|niye gokyuzu mavi\\w*)", "Güneş ışığı havadaki moleküllere çarpınca saçılır. Mavi ışık kırmızıdan çok daha fazla saçıldığı için gökyüzünün her yanından gözümüze mavi gelir."),
        Olgu("(?:gokkusagi nasil olusur|gokkusagi neden olur|gokkusagi nedir)", "Güneş ışığı yağmur damlalarının içinde kırılıp yansıyınca renklerine ayrılır; gökkuşağını öyle görürüz."), Olgu("gokkusagi(?:nin|nda)? (?:renkleri|hangi renkler|kac renk)(?: .*)?", "Yedi renk sayılır: kırmızı, turuncu, sarı, yeşil, mavi, lacivert, mor."),
        Olgu("(?:mevsimler nasil olusur|mevsimler neden olusur|mevsimlerin olusma(?:si|sinin) (?:nedeni|sebebi)(?: .*)?)", "Dünya'nın ekseni 23,5 derece eğik olduğu ve Güneş'in çevresinde döndüğü için mevsimler oluşur."), Olgu("(?:gece (?:ve |ile )?gunduz nasil olusur\\w*|gece (?:ve |ile )?gunduz neden olusur\\w*)", "Dünya kendi çevresinde 24 saatte döndüğü için gece ve gündüz oluşur."),
        Olgu("(?:bir |yetiskin )*(?:insan(?:da|in|larin)?|agzimizda) (?:kac dis(?:i)?)(?: var\\w*)?", "Yetişkinde yirmilikler dahil 32 diş, çocukta 20 süt dişi olur."), Olgu("(?:insan )?kalb?(?:i|imiz)?p? (?:bir )?dakikada kac (?:kez|kere|defa) (?:atar|carpar)", "Dinlenirken çoğunlukla dakikada 60 ile 100 arası atar."),
        Olgu("(?:insan(?:in|da)? )?normal (?:vucut )?(?:sicakligi|atesi|isisi) (?:kac|kactir|nedir).*|(?:insan )?vucut (?:sicakligi|isisi) kac.*", "Vücut sıcaklığı çoğunlukla 36,5 ile 37 derece arasındadır; 38 ve üstü ateş sayılır."),
        Olgu("(?:insan(?:da|in)? )?(?:en buyuk organ(?:i|imiz)?)(?: .*)?", "En büyük organımız deri."), Olgu("orumce(?:k|gin) kac (?:bacakli|bacagi var|ayagi var|ayakli)\\w*", "Örümceğin 8 bacağı var."), Olgu("bocekler?(?:in)? kac (?:bacakli|bacagi var|ayagi var)\\w*", "Böceklerin 6 bacağı var."),
        Olgu("(?:dunyanin )?en hizli (?:kara )?hayvan(?:i)?(?: .*)?", "Karada en hızlısı çita, kısa mesafede saatte yaklaşık 100 kilometre. Dalışta gökdoğan 300'ü geçer."), Olgu("(?:dunyanin )?en buyuk hayvan(?:i)?(?: .*)?", "En büyük hayvan mavi balina, 30 metreye varır."), Olgu("(?:dunyanin )?en uzun hayvan(?:i)?(?: .*)?", "En uzun boylu kara hayvanı zürafa, 5 metreyi geçer."),
        Olgu("(?:mona lisa\\w* kim (?:yapti|cizdi)|mona lisa(?:nin)? ressami$KIM)", "Mona Lisa'yı Leonardo da Vinci yaptı."), Olgu("selimiye(?:yi| camii?\\w*)? kim(?:in eseri| yapti)\\w*|(?:suleymaniye\\w*(?: camii?\\w*)?) kim(?:in eseri| yapti)\\w*", "Mimar Sinan yaptı."),
        Olgu("(?:uzaya|uzaya cikan) ilk (?:insan|giden|cikan)(?: insan)?$KIM|uzaya ilk kim (?:cikti|gitti)", "Uzaya ilk çıkan insan Yuri Gagarin, 12 Nisan 1961."), Olgu("aya ilk (?:kim (?:cikti|ayak basti)|ayak basan(?: insan| kisi)?$KIM|cikan(?: insan| kisi)?$KIM)", "Ay'a ilk ayak basan Neil Armstrong, 20 Temmuz 1969."), Olgu("uzaya (?:cikan|giden) ilk turk$KIM|ilk turk astronot(?:u)?$KIM", "Alper Gezeravcı, Ocak 2024'te uzaya çıktı."),
        Olgu("istanbulun fethinin sonuclari(?: .*)?", "Bizans sona erdi, Osmanlı'nın başkenti İstanbul oldu, Karadeniz ile Akdeniz ticaret yolu Osmanlı'ya geçti. Kimi tarihçiler Orta Çağ'ı bununla bitirir."),
    )

    /** Kısa ve genel; ağır her durumda 112. */
    private val ILK_YARDIM = listOf(
        Olgu("burn(?:um|u) kan(?:iyor|adi|arsa|ayinca)\\b.*|burun kanamas\\w*.*", "Otur ve başını hafifçe ÖNE eğ, geriye değil. Burnunun yumuşak yerini parmaklarınla 10 dakika hiç bırakmadan sık, ağzından nefes al. 20 dakikada durmazsa ya da başını çarptıysan 112'yi ara."),
        Olgu("(?:elim|kolum|parmagim|ayagim|elimi|parmagimi|kolumu)\\w* (?:yandi|yaktim|haslandi)\\b.*|yani[kg]\\w* (?:nasil tedavi|ne yap|ilk yardim|icin ne|nasil gecer|ne iyi gelir).*", "Yanan yeri 20 dakika serin, akan suyun altında tut. Buz, diş macunu ya da yoğurt sürme, su toplarsa patlatma. Avucundan büyükse, yüzdeyse ya da küçük bir çocuksa doktora git ya da 112'yi ara."),
        Olgu("deprem(?:de| aninda| sirasinda| olursa| olunca) (?:ne|neler|nasil) .*", "Çök, kapan, tutun: sağlam bir masanın yanına ya da altına çök, başını ve enseni koru, sarsıntı bitene kadar tutun. Camdan ve dolaptan uzak dur, asansöre ve merdivene koşma. Bitince gazı kapat, dışarı çık, açık alanda bekle."),
        Olgu("deprem cantas(?:i|in)\\w*(?: .*)?", "Su, dayanıklı yiyecek, fener ve yedek pil, düdük, ilk yardım malzemesi, kullandığın ilaçlar, pilli radyo, powerbank, battaniye, sıcak giysi, para ve belgelerin kopyası."),
        Olgu("(?:elim|parmagim|elimi|parmagimi|dizim|kolum)\\w* (?:kesildi|kestim|kaniyor|siyrildi)\\b.*", "Temiz bir bezle üzerine bastır ve kolunu yukarıda tut. Kanama durunca suyla yıka, temiz bir bantla kapat. Derinse, 10 dakikada durmuyorsa ya da paslı bir şey kestiyse doktora git; çok kanıyorsa 112'yi ara."),
        Olgu("(?:arim?|beni ari|ari) (?:soktu|sokmas\\w*).*", "İğneyi hemen çıkar, yeri sabunlu suyla yıka, beze sarılı buz koy. Nefes darlığı, yüzde ya da dilde şişme olursa hemen 112'yi ara; bu alerjidir."),
        Olgu("(?:bayilan|bayilana|biri bayil\\w*|bayilma\\w*) .*(?:ne|nasil|ilk yardim).*", "Sırtüstü yatır, nefes aldığına bak, ayaklarını biraz kaldır, yakasını gevşet. Nefes almıyorsa ya da bir dakikada kendine gelmezse 112'yi ara."),
        Olgu("(?:zehirlen\\w*|ilac ictim fazla).* (?:ne|kimi|nere|nasil).*", "Hemen 112'yi ara; ne yapacağını sormak için 114 Zehir Danışma da her saat açık. Onlar söylemeden kusturma. Yutulan şeyin kutusunu yanında tut."),
        Olgu("ayag?(?:im|imi|i)?\\w* burk\\w*(?: .*)?|bileg?i\\w* burk\\w*(?: .*)?", "Üstüne basma, beze sarılı buzu 15-20 dakika tut, bandajla sar, yukarı kaldır. Üstüne hiç basamıyorsan ya da şekli bozuksa doktora git, kırık olabilir."),
    )

    /** "Mevsimler nasıl oluşur, kısaca". */
    private val SUS = Regex("^(?:bana |lutfen )+|(?: (?:kisaca|lutfen|kisa|bana|anlat|acikla|soyle|anlatir misin|aciklar misin))+$")
    private val AYRI_EK = Regex("(?<=[a-z]{2}) (?=(?:n?[iu]n|y?[iu]|n[iu]|[dt][ae]n?|y?[ae])(?: |$))")

    /** "Atatürk'ün" sadeleşince eki ayrı kalır; bir de bitişiğine bakılır. */
    fun bil(t: String): String? = if (t.length > 110 || Zihin.tabloIstendi(t)) null else SUS.replace(t, "").let { k -> if (k != t && k.length > 5) ara(k) else null } ?: ara(t) ?: t.replace(AYRI_EK, "").takeIf { it != t }?.let(::ara) ?: LiseNotu.bil(t)

    private fun ara(t: String): String? {
        ILK_YARDIM.firstOrNull { it.soz.matches(t) }?.let { return it.cevap }
        OLGULAR.firstOrNull { it.soz.matches(t) }?.let { return it.cevap }
        DersNotu.NOTLAR[t]?.takeIf { ' ' in t || t.length > 7 }?.let { return it }
        t.replace(Regex(" (?:neler|nelerdir|nedir|ne|neydi|nelerdi|kisaca|hakkinda bilgi|kimdir|kim|kimdi)$"), "").takeIf { it != t && it.length > 2 }?.let { DersNotu.NOTLAR[it] }?.let { return it }
        // Yalnız konunun adını yazan da onu soruyordur: "fotosentez", "Atatürk'ün ilkeleri".
        if (' ' in t || t.length >= 7) (listOf(t) + if (' ' in t) iyeliksiz(t) else emptyList()).firstNotNullOfOrNull { TERIM[it] }?.let { return it }
        return terim(t) ?: fark(t) ?: formul(t) ?: t.takeIf { Regex(".* (?:cevresi|alani|hacmi)").matches(it) }?.let { FORMUL[it] } ?: icat(t) ?: eser(t) ?: bolge(t) ?: ulke(t) ?: fiil(t)
    }

    private fun terim(t: String): String? = (Regex("(?:ingilizce(?:de)? )?((?:simple|present|past) \\w+(?: tense)?) (?:ne zaman|nasil|nerede) kullanilir").matchEntire(t) ?: Regex("(?:bana )?(.+?)$NE+").matchEntire(t))?.groupValues?.get(1)?.let { a -> TERIM[a] ?: DersNotu.NOTLAR[a] ?: iyeliksiz(a).firstNotNullOfOrNull { DersNotu.NOTLAR[it] } ?: iyeliksiz(a).firstNotNullOfOrNull { TERIM[it] } }

    private fun fark(t: String): String? {
        if (!Regex("\\bfark\\w*\\b").containsMatchIn(t)) return null
        return FARK.firstOrNull { (a, _) -> a.all { Regex("\\b$it").containsMatchIn(t) } && t.split(' ').size <= 9 }?.second
    }

    private fun formul(t: String): String? {
        val ad = Regex("(.+?)(?: formulu| formulleri| hesabi)(?: (?:ne|nedir|neydi|soyle|yaz))?").matchEntire(t)?.groupValues?.get(1)
            ?: Regex("(.+?) nasil (?:bulunur|hesaplanir|bulunuyor|hesaplaniyor|bulurum|hesaplarim)").matchEntire(t)?.groupValues?.get(1) ?: return null
        return (listOf(ad, ad.removeSuffix("i"), ad.removeSuffix("ni") + "ni") + iyeliksiz(ad)).firstNotNullOfOrNull { FORMUL[it] }
    }

    /** "Telefonu kim icat etti", "ampulün mucidi". */
    private fun icat(t: String): String? {
        val ad = Regex("(?:peki )?kim (?:icat etti|buldu|kesfetti) (.+)").matchEntire(t)?.groupValues?.get(1)
            ?: Regex("(.+?) kim (?:icat et\\w*|buldu|bulmus\\w*|kesfet\\w*|yapti|gelistirdi|kurdu)").matchEntire(t)?.groupValues?.get(1)
            ?: Regex("(.+?)(?: mucidi| kasifi)$KIM").matchEntire(t)?.groupValues?.get(1) ?: return null
        return (listOf(ad) + listOf("yi", "yu", "ni", "nu", "i", "u").filter { ad.endsWith(it) }.map { ad.dropLast(it.length) }.flatMap { listOf(it, if (it.endsWith("g")) it.dropLast(1) + "k" else it) } + iyeliksiz(ad)).firstNotNullOfOrNull { ICAT[it] }
    }

    private fun eser(t: String): String? {
        // "Sabahattin Ali'nin eserleri"
        Regex("(.+?) (?:eserleri|kitaplari|romanlari)(?: (?:neler|nelerdir|ne))?").matchEntire(t)?.let { m ->
            val y = iyeliksiz(m.groupValues[1]).firstNotNullOfOrNull { ad -> YAZARLAR.firstOrNull { sade(it.second) == ad || sade(it.second).split(' ').last() == ad && ad.length > 4 }?.second } ?: return null
            return YAZARLAR.filter { it.second == y }.joinToString(", ", "$y deyince ilk akla gelen: ", ". Başka eserleri de var; tümü için internette aratabilirsin.") { it.first }
        }
        val ad = Regex("(.+?)(?: (?:kitabinin|romaninin|kitabi|romani|adli eserin|eserinin))?(?: (?:yazari|sairi)(?: kim\\w*)?| kimin(?: (?:eseri|kitabi|romani)\\w*)?| kim yaz(?:di|mis\\w*)| kime ait\\w*)").matchEntire(t)?.groupValues?.get(1) ?: return null
        return (listOf(ad) + listOf("yi", "yu", "ni", "nu", "i", "u").filter { ad.endsWith(it) }.map { ad.dropLast(it.length) } + iyeliksiz(ad)).firstNotNullOfOrNull { ESER[it] }
    }

    private fun bolge(t: String): String? {
        Regex("(marmara|ege|akdeniz|ic anadolu|karadeniz|dogu anadolu|guneydogu(?: anadolu)?)(?: bolgesi)?(?:nin|nde|ndeki)?(?: (?:illeri|iller|sehirleri|sehirler|hangi iller|kac il|kac il var|hangi sehirler)(?: (?:neler|nelerdir|hangileri|say|var|vardir))*)").matchEntire(t)?.let { m ->
            val iller = BOLGE.getValue(m.groupValues[1])
            return "${BOLGE_ADI[m.groupValues[1]]} Bölgesi'nde ${iller.split(", ").size} il var: $iller."
        }
        val ad = Regex("(.+?) hangi (?:cografi )?bolge(?:de|mizde|sinde|dedir|mizdedir|de yer alir)").matchEntire(t)?.groupValues?.get(1) ?: return null
        val il = Bilgiler.il(ad) ?: return null
        val adi = Bilgiler.ILLER[il - 1]
        return bolgeler().entries.firstOrNull { adi in it.value }?.let { "$adi, ${BOLGE_ADI[it.key]} Bölgesi'nde." }
    }

    private fun ulke(t: String): String? {
        (Regex("(.+?) hangi dil(?:i|ler|leri)? (?:konusul\\w*|konusuyor\\w*|konusur\\w*)").matchEntire(t) ?: Regex("(.+?) (?:resmi )?dili(?: (?:ne|nedir|hangisi))?").matchEntire(t))?.let { m ->
            val a = m.groupValues[1]
            val u = listOf(a, a.replace(Regex("(?:lilar|liler|lular|luler)$"), ""), a.replace(Regex(" ?[dt][ae]$"), "")) + iyeliksiz(a)
            return u.firstNotNullOfOrNull { DIL[it] }?.let { it.replaceFirstChar { h -> h.titlecase(TR) } + "." }
        }
        val ad = Regex("(.+?) para birimi(?: (?:ne|nedir|neydi|hangisi))?").matchEntire(t)?.groupValues?.get(1) ?: return null
        return iyeliksiz(ad).firstNotNullOfOrNull { PARA[it] }?.let { it.replaceFirstChar { h -> h.titlecase(TR) } + "." }
    }

    /** "Go fiilinin 3. hali", "went hangi fiilin ikinci hali", "write past participle". */
    private fun fiil(t: String): String? {
        fun yaz(f: List<String>) = "${f[0]}, ${f[1]}, ${f[2]}: ${f[3]}."
        if (Regex("(?:ingilizce )?duzensiz fiiller(?: (?:neler|nelerdir|listesi|say|soyle|goster))?").matches(t)) return "En çok geçenler: " + listOf("be", "go", "come", "see", "do", "have", "make", "take", "get", "give", "eat", "write").joinToString("; ") { a -> FIILLER.first { it[0] == a }.take(3).joinToString(" ") } + ". Birini sorarsan üç hâlini söylerim."
        val ad = Regex("(?:ingilizce )?(\\w+)(?: ?n?[iu]n| fiili(?:nin)?| fiilinin)?(?: (?:ikinci|ucuncu|2|3|uc|2\\.|3\\.))? (?:hali|halleri|hal|v2|v3|v2si|v3u|past participle|past tense|past)(?: (?:ne|nedir|neler))?").matchEntire(t)?.groupValues?.get(1) ?: return null
        return FIILLER.firstOrNull { ad in it[0].split('/') || ad in it[1].split('/') || ad == it[2] }?.let(::yaz)
    }
}
