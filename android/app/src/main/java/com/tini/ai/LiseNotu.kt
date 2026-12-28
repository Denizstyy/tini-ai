package com.tini.ai

/**
 * Lise derslerinin sık sorulan konuları. [DersNotu]'dan farkı, sorunun yan sözlerini de tanıması: "hücre zarının görevi nedir",
 * "Talas Savaşı'nın önemi", "DNA ile RNA arasındaki fark" aynı nota gider; notlar görevi, önemi ve sonucu birlikte söyler.
 */
internal object LiseNotu {
    val NOTLAR: Map<String, String> = """
        tam kare ozdesligi,tam kare acilimi=Tam kare özdeşliği: (a + b)² = a² + 2ab + b² ve (a - b)² = a² - 2ab + b². Örnek: (x + 3)² = x² + 6x + 9.
        iki kare farki,2 kare farki,2 kare farki ozdesligi=İki kare farkı: a² - b² = (a - b)(a + b). Örnek: x² - 25 = (x - 5)(x + 5); 101² - 99² = 2 x 200 = 400.
        veri analizi=Veri analizi, toplanan bilgileri tablo ve grafikle düzenleyip yorumlamaktır. Sütun grafiği karşılaştırır, çizgi grafiği zamanla değişimi, daire grafiği bütünün parçalarını gösterir.
        donusum geometrisi=Dönüşüm geometrisi, şekli bozmadan taşımaktır: öteleme (kaydırma), yansıma (aynadaki görüntü) ve dönme. Üçünde de boyut değişmez.
        oteleme=Öteleme, şekli döndürmeden belli bir yönde kaydırmaktır. (3, 2) noktası 4 birim sağa, 1 birim aşağı ötelenince (7, 1) olur.
        yansima=Yansıma, şeklin bir doğruya göre aynadaki görüntüsüdür. x eksenine göre yansımada y'nin, y eksenine göre yansımada x'in işareti değişir: (3, 2) → (3, -2).
        egim=Eğim, dikey uzunluğun yatay uzunluğa bölümüdür: 3 birim ileride 6 birim yükselen doğrunun eğimi 2'dir. y = mx + n denkleminde eğim m'dir.
        benzerlik,ucgende benzerlik=Benzer şekillerin açıları aynı, kenarları orantılıdır. Kenar oranı k ise çevre oranı k, alan oranı k² olur.
        eslik,ucgende eslik=Eş şekillerin hem açıları hem kenar uzunlukları aynıdır; üst üste konunca çakışırlar. Eş üçgenlerin benzerlik oranı 1'dir.
        piramit=Piramit, tabanı çokgen, yan yüzleri bir tepede birleşen üçgenler olan cisimdir. Hacmi taban alanı x yükseklik / 3.
        silindir=Silindir, iki eş dairesel tabanı ve kıvrılmış bir dikdörtgen yan yüzü olan cisimdir. Hacmi πr²h, yan alanı 2πrh.
        mutasyon=Mutasyon, DNA'nın yapısında olan değişikliktir; radyasyon, bazı kimyasallar ya da kopyalama hatası yol açabilir. Üreme hücresindeyse yavruya geçebilir. Altı parmaklılık bir örnektir.
        modifikasyon=Modifikasyon, çevrenin etkisiyle genlerin işleyişinde olan, kalıtsal olmayan değişikliktir. Güneşte bronzlaşmak, sporla kasların gelişmesi gibi.
        adaptasyon,uyum=Adaptasyon, canlının yaşadığı ortamda yaşama ve üreme şansını artıran kalıtsal özelliktir: kutup ayısının beyaz kürkü, kaktüsün diken yaprakları gibi.
        mutasyon modifikasyon farki=Mutasyon DNA'nın yapısını değiştirir ve üreme hücresindeyse kalıtsaldır; modifikasyon genin işleyişini değiştirir, kalıtsal değildir.
        biyoteknoloji=Biyoteknoloji, canlılardan yararlanarak ürün geliştirmektir: maya ile ekmek, bakterilere insülin ürettirmek, gen aktarımı, aşılar gibi. Yararı kadar etik soruları da tartışılır.
        kati basinci,kati basinci neye baglidir=Katı basıncı ağırlıkla doğru, temas yüzeyiyle ters orantılıdır: P = G / S. Çivinin ucu sivri olduğu için batar, kar ayakkabısı geniş olduğu için batmaz.
        sivi basinci,sivi basinci neye baglidir=Sıvı basıncı derinlik ve sıvının yoğunluğuyla artar (P = h x d x g); kabın biçimine bağlı değildir. Baraj duvarlarının altı bu yüzden kalındır.
        periyodik sistem=Periyodik sistemde elementler artan atom numarasına göre dizilir. Yatay sıralar periyot (7 tane), dikey sütunlar gruptur (18 tane); aynı gruptakilerin kimyasal özellikleri benzer.
        turnusol kagidi,turnusol=Turnusol kâğıdı asitte kırmızı, bazda mavi olur. "Asit kırmızı, baz mavi" diye akılda tut.
        isi=Isı, sıcaklıkları farklı maddeler arasında aktarılan enerjidir; birimi joule ya da kaloridir. Sıcaktan soğuğa geçer, kalorimetre ile ölçülür.
        oz isi=Öz ısı, bir maddenin 1 gramının sıcaklığını 1 °C artırmak için gereken ısıdır. Suyunki büyüktür (4,18 J/g°C), bu yüzden deniz karadan geç ısınıp geç soğur.
        hal degisimi,hal degisimleri=Hâl değişimleri: erime (katı→sıvı), donma (sıvı→katı), buharlaşma (sıvı→gaz), yoğuşma (gaz→sıvı), süblimleşme (katı→gaz), kırağılaşma (gaz→katı). Saf maddede bu sırada sıcaklık değişmez.
        kaldirac=Kaldıraç, destek noktası çevresinde dönen çubuktur: kuvvet x kuvvet kolu = yük x yük kolu. Tahterevalli, makas, el arabası ve cımbız birer kaldıraçtır.
        makara=Sabit makara yalnız kuvvetin yönünü değiştirir. Hareketli makara kuvvetten iki kat kazandırır, yoldan iki kat kaybettirir. İşten kazanç olmaz.
        egik duzlem=Eğik düzlem, yükü dik kaldırmak yerine yokuştan çıkarmaktır: kuvvet x yol = yük x yükseklik. Yol uzadıkça gereken kuvvet azalır; rampa ve vida buna örnektir.
        oksijenli solunum=Oksijenli solunumda besin oksijenle parçalanıp karbondioksit, su ve çok enerji (ATP) oluşur; çoğu mitokondride gerçekleşir. Gece gündüz sürer.
        oksijensiz solunum,fermantasyon=Oksijensiz solunumda besin oksijen kullanılmadan parçalanır, az enerji çıkar. Mayada etil alkol ve karbondioksit, yorulan kasta laktik asit oluşur.
        karbon dongusu=Karbon döngüsü: bitkiler fotosentezle havadan karbondioksit alır; solunum, çürüme ve yanma onu geri verir. Fosil yakıtlar dengeyi bozup karbondioksiti artırır.
        azot dongusu=Azot döngüsü: havanın yaklaşık yüzde 78'i azottur ama canlılar doğrudan kullanamaz. Bakteriler ve yıldırım onu toprağa bağlar, bitkiler alır, çürükçüllerle toprağa ve havaya döner.
        surdurulebilir kalkinma=Sürdürülebilir kalkınma, bugünün ihtiyaçlarını gelecek kuşakların hakkını yemeden karşılamaktır: yenilenebilir enerji, geri dönüşüm, suyu ve toprağı koruyarak üretmek.
        elektrik yuku=İki tür elektrik yükü vardır: artı (proton) ve eksi (elektron). Aynı yükler birbirini iter, zıt yükler çeker. Artısı eksisine eşit cisim nötrdür.
        elektriklenme nasil olur=Elektriklenme üç yolla olur: sürtünme (balonu saça sürtmek), dokunma ve etki. Bu sırada elektronlar yer değiştirir, protonlar değiştirmez.
        topraklama=Topraklama, cisimdeki fazla yükün iletkenle toprağa aktarılmasıdır. Prizlerdeki toprak hattı ve paratoner bu yolla bizi korur.
        iklim=İklim, geniş bir bölgede uzun yıllar (en az 30 yıl) süren hava olaylarının ortalamasıdır. Onu klimatologlar inceler.
        hava olayi,hava olaylari=Hava olayları dar bir alanda kısa sürede görülür ve değişkendir: yağmur, kar, rüzgâr, sis, dolu. Onları meteorologlar inceler.
        iklim hava olayi farki,iklim hava durumu farki=Hava olayı bir yerde o günkü durumdur ve çabuk değişir; iklim aynı yerin uzun yıllar ortalamasıdır.
        etken edilgen fiil,etken ve edilgen fiil,etken edilgen=Etken fiilde işi yapan bellidir: "Ali camı sildi." Edilgen fiilde -l ya da -n eki vardır, yapan söylenmez: "Cam silindi" gibi.
        gecisli gecissiz fiil,gecisli ve gecissiz fiil,gecisli fiil,gecissiz fiil=Geçişli fiil nesne alır: "kitabı okudu" (neyi?). Geçişsiz fiil nesne almaz: "uyudu, geldi". Fiile "neyi, kimi" sor; cevap varsa geçişlidir.
        fiilde cati,fiil catisi=Fiilde çatı ikiye bakılarak bulunur. Öznesine göre: etken, edilgen, dönüşlü, işteş. Nesnesine göre: geçişli, geçişsiz, oldurgan, ettirgen.
        ataturk un okudugu okullar,ataturkun okudugu okullar,mustafa kemalin okudugu okullar=Mustafa Kemal'in okulları: Mahalle Mektebi, Şemsi Efendi Okulu, Selanik Mülkiye Rüştiyesi, Selanik Askerî Rüştiyesi, Manastır Askerî İdadisi, İstanbul Harp Okulu, Harp Akademisi.
        hidrellez=Hıdırellez 6 Mayıs'ta kutlanan bahar bayramıdır; Hızır ile İlyas'ın o gün buluştuğuna inanılır. Ateşten atlanır, gül ağacına dilek asılır. UNESCO kültür mirası listesindedir.
        kader,kader kaza farki=Kader, Allah'ın olacakları önceden bilip takdir etmesidir; kaza, zamanı gelince gerçekleşmesidir. İnsan iradesiyle yaptığı seçimlerden sorumludur.
        zekat=Zekât, dinen zengin sayılan Müslümanın malının belli bir bölümünü (para ve altında kırkta bir, yani yüzde 2,5) yılda bir kez ihtiyacı olanlara vermesidir. İslam'ın beş şartından biridir.
        oruc=Oruç, imsaktan akşam ezanına kadar yeme içmeden ibadet niyetiyle uzak durmaktır. Ramazan ayında tutulur; hasta ve yolcu sonra tutabilir. İslam'ın beş şartındandır.
        fitre,sadaka=Sadaka, Allah rızası için karşılıksız yapılan her iyiliktir; gülümsemek bile sadaka sayılır. Fitre ise Ramazan'da, bayramdan önce verilen sadakadır.
        degisken,programlamada degisken=Programlamada değişken, içine değer konan adlı bir kutudur: "puan = 5" dersen puan 5'i tutar, sonra değişebilir. Matematikte ise değeri bilinmeyen harftir.
        dongu,programlamada dongu=Döngü, aynı işi tekrar yaptıran komuttur. "for" belli sayıda, "while" bir koşul doğru oldukça döner. Koşul hiç bitmezse sonsuz döngü olur.
        html=HTML, web sayfalarının iskeletini yazma dilidir: başlık, paragraf, resim ve bağlantılar etiketlerle belirtilir. Örneğin <h1>Merhaba</h1> bir başlık yazar.
        css=CSS, web sayfasının görünüşünü belirler: renk, yazı tipi, boşluk, yerleşim. HTML iskeletse CSS kıyafettir.
        python ogret,python ogrenmek istiyorum,python dersi,python nasil ogrenilir=İlk Python dersi: print("Merhaba") ekrana yazar. ad = input("Adın ne? ") sorup cevabı saklar. print(3 + 4) toplar. if puan > 50: koşula bakar. for i in range(5): beş kez döner. Sırayla bunları dene; takıldığını bana sor.
        javascript=JavaScript, web sayfalarını hareketli yapan programlama dilidir: düğmeye basınca ne olacağını o söyler. Java ile adı benzer ama ayrı dildir.
        python=Python, okunması kolay bir programlama dilidir; başlangıç için çok uygundur. Örnek: print("Merhaba") ekrana Merhaba yazar. Veri, yapay zekâ ve web işlerinde kullanılır.
        isletim sistemi=İşletim sistemi, donanımla uygulamalar arasında duran ana yazılımdır: Android, iOS, Windows, macOS, Linux gibi.
        islemci,cpu=İşlemci (CPU), cihazın hesap yapan beynidir; komutları sırayla çalıştırır. Hızı gigahertz (GHz) ile ölçülür.
        ram,ram bellek=RAM, çalışan uygulamaların geçici belleğidir: hızlıdır ama cihaz kapanınca silinir. Dosyalar ise depolamada kalıcı durur.
        internet=İnternet, dünyadaki bilgisayar ağlarını birbirine bağlayan büyük ağdır. Web siteleri, e-posta ve oyunlar bu ağın üstünde çalışır.
        ip adresi,ip=IP adresi, ağdaki her cihazın numarasıdır; veriler bu adrese bakılarak gönderilir. Örneğin 192.168.1.10 gibi yazılır.
        bilgisayar virusu=Bilgisayar virüsü, dosyalara bulaşıp kendini kopyalayan kötü yazılımdır. Tanımadığın dosyayı açma, uygulamayı resmî mağazadan indir, güncellemeleri yap.
        bulut depolama,bulut bilisim=Bulut depolama, dosyalarını internetteki sunucularda saklamaktır: Google Drive gibi. Telefonun bozulsa da dosyalar durur; güçlü parola ve iki adımlı doğrulama kullan.
        veri tabani,veritabani=Veri tabanı, bilgilerin düzenli tablolar hâlinde saklandığı ve hızla arandığı sistemdir. Okulun not sistemi bir veri tabanı kullanır.
        siber zorbalik=Siber zorbalık, birini internette bilerek ve tekrar tekrar incitmektir. Cevap verme, ekran görüntüsü al, engelle, şikâyet et ve güvendiğin bir büyüğe anlat. Suç sayılabilir.
        telif hakki=Telif hakkı, bir eseri (yazı, müzik, resim, kod) üretenin onun nasıl kullanılacağına karar verme hakkıdır. Ödevde alıntı yaparsan kaynağını yaz.
        excel=Excel, hesap tablosu programıdır: hücrelere sayı yazar, formülle toplar, grafik çizersin. Formüller = ile başlar.
        excelde toplama nasil yapilir,excelde toplama,excel toplama formulu=Boş hücreye =TOPLA(A1:A10) yaz (İngilizce Excel'de =SUM(A1:A10)). Ortalama için =ORTALAMA(A1:A10). İki hücre için =A1+B1 yeter.
        qr kod,karekod=QR kod, kareler içine yazı ya da adres saklayan işarettir; kamerayla okunur. Tanımadığın yerdeki kodu okutmadan önce açılan adrese bak.
        vpn=VPN, internet trafiğini şifreleyip başka bir sunucu üzerinden geçiren hizmettir. Ücretsiz VPN'ler verini satabilir, dikkatli seç.
        blockchain,blokzincir=Blokzincir, kayıtların birbirine bağlı bloklar hâlinde birçok bilgisayarda birden tutulduğu defterdir; geçmiş kaydı değiştirmek çok zordur. Bitcoin bunu kullanır.
        ikili sistem,ikilik sistem,ikili sayi sistemi=İkili sistem yalnız 0 ve 1 kullanır; her basamak 2'nin kuvvetidir. 101 = 4 + 0 + 1 = 5. Bilgisayarlar böyle sayar.
        bit byte farki=Bit 0 ya da 1'dir, en küçük bilgidir; byte (bayt) 8 bittir ve yaklaşık bir harf tutar. İnternet hızı bitle, dosya boyutu baytla söylenir: 100 megabit hız saniyede yaklaşık 12 megabayt indirir.
        yazilim donanim farki=Donanım, elle tutulan parçalardır (ekran, işlemci); yazılım, onlara ne yapacağını söyleyen programlardır.
        iki adimli dogrulama=İki adımlı doğrulama, paroladan başka telefona gelen kod gibi ikinci bir kanıt ister. Parolan çalınsa bile hesabın korunur. Kodu kimseyle paylaşma.
        avrupa birligi,ab=Avrupa Birliği (AB), 27 Avrupa ülkesinin ekonomik ve siyasi birliğidir. Merkezi Brüksel'dir; çoğu üyesi avro kullanır. Türkiye aday ülkedir.
        nato=NATO, 1949'da kurulan savunma ittifakıdır: bir üyeye saldırı hepsine yapılmış sayılır. Türkiye 1952'de üye oldu. Merkezi Brüksel'dedir.
        birlesmis milletler,bm=Birleşmiş Milletler (BM), barışı korumak için 1945'te kuruldu. 193 üyesi var, merkezi New York'ta. Türkiye kurucu üyelerdendir.
        tbmm kac milletvekili,mecliste kac milletvekili,kac milletvekili,milletvekili sayisi=TBMM'de 600 milletvekili vardır; seçimler beş yılda bir yapılır.
        cumhurbaskani kac yilda bir secilir,cumhurbaskani kac yilligina secilir=Türkiye'de cumhurbaşkanı halk oyuyla beş yıllığına seçilir.
        anayasa=Anayasa, devletin temel yasasıdır: yönetimin nasıl işleyeceğini ve yurttaşların haklarını belirler. Hiçbir yasa anayasaya aykırı olamaz. Bugünkü anayasa 1982 tarihlidir.
        yasama yurutme yargi,kuvvetler ayriligi,yasama yurutme ve yargi=Yasama yasa yapar (TBMM), yürütme ülkeyi yönetir (Cumhurbaşkanı), yargı yasaları uygular (bağımsız mahkemeler). Üçünün ayrı olmasına kuvvetler ayrılığı denir.
        insan haklari=İnsan hakları, herkesin insan olduğu için doğuştan sahip olduğu haklardır: yaşama, özgürlük, eğitim, düşünce... Evrensel Bildirge 10 Aralık 1948'de kabul edildi.
        arz talep,arz ve talep,arz talep farki=Talep, alıcıların almak istediği; arz, satıcıların satmak istediği miktardır. Talep artar ya da arz azalırsa fiyat genellikle yükselir.
        ekvator nereden gecer,ekvator hangi ulkelerden gecer=Ekvator Güney Amerika'da Ekvador, Kolombiya ve Brezilya'dan; Afrika'da Gabon, Kongo, Uganda, Kenya ve Somali'den; Asya'da Endonezya'dan geçer.
        en kucuk kita,dunyanin en kucuk kitasi=En küçük kıta Avustralya, yani Okyanusya'dır.
        dunya gunese kac km,dunyanin gunese uzakligi,gunes dunyaya kac km,dunya ile gunes arasi kac km=Dünya ile Güneş arası ortalama 150 milyon kilometredir; ışık bu yolu yaklaşık 8 dakikada alır.
        ay dunyaya uzakligi,ayin dunyaya uzakligi,ay dunyaya kac km,dunya ile ay arasi kac km=Ay, Dünya'dan ortalama 384 bin kilometre uzaktadır.
        ayt kac dakika,ayt kac soru=AYT'de 160 soru için 180 dakika verilir. Kendi puan türünün iki testini, yani 80 soruyu çözersin. Yılın kesin bilgisi ÖSYM kılavuzundadır.
        obp nasil hesaplanir,obp,okul puani nasil hesaplanir=OBP, diploma notunun 5 katıdır: 80 ile mezun olan 400 OBP alır. Yerleştirmede OBP'nin 0,12'si eklenir, yani 400 için 48 puan. Geçen yıl yerleşenlerde bu katkı yarıya iner.
        hucre zari=Hücre zarı hücreyi sarar, biçim verir ve madde giriş çıkışını denetler. Seçici geçirgendir: her maddeyi geçirmez. Yapısı akıcı mozaik modeldir; protein, yağ ve karbonhidrattan oluşur.
        hucre duvari=Hücre duvarı bitki, mantar ve bakteri hücrelerinde zarın dışındaki sert, tam geçirgen katmandır. Bitkide selülozdan yapılır, dayanıklılık sağlar. Hayvan hücresinde yoktur.
        cekirdek,hucre cekirdegi=Çekirdek hücreyi yönetir ve kalıtım maddesi DNA'yı taşır. Bakterilerde çekirdek yoktur, DNA sitoplazmada bulunur.
        mitokondri=Mitokondri oksijenli solunumla enerji, yani ATP üretir. Kas ve karaciğer gibi çok enerji harcayan hücrelerde sayısı fazladır. Kendi DNA'sı vardır.
        ribozom=Ribozom protein üretir. Zarı yoktur ve bütün hücrelerde, bakterilerde bile bulunur.
        kloroplast=Kloroplast fotosentez yapar: ışıkla su ve karbondioksitten besin ve oksijen üretir. Yeşil rengi klorofil verir. Bitki ve alglerde bulunur, hayvanda yoktur.
        golgi,golgi aygiti,golgi cisimcigi=Golgi, maddeleri paketler ve salgılar. Tükürük ve ter bezi gibi salgı yapan hücrelerde çoktur.
        lizozom=Lizozom hücre içi sindirim yapar, içinde sindirim enzimleri bulunur. Özellikle hayvan hücrelerinde vardır.
        koful=Koful su, besin ve atık depolar. Bitki hücresinde büyük ve az, hayvan hücresinde küçük ve çoktur.
        endoplazmik retikulum=Endoplazmik retikulum hücre içinde madde taşıyan kanallardır. Üstünde ribozom varsa granüllü denir ve protein üretir; yoksa düzdür, yağ üretir.
        organel,organeller=Başlıca organeller: mitokondri enerji üretir, ribozom protein yapar, kloroplast fotosentez yapar, Golgi paketler, lizozom sindirir, koful depolar, endoplazmik retikulum taşır.
        bitki hayvan hucresi farki=Bitki hücresinde hücre duvarı ve kloroplast vardır, kofulu büyüktür, köşelidir. Hayvan hücresinde bunlar yoktur; sentrozomu vardır, kofulları küçüktür, daha yuvarlaktır.
        prokaryot okaryot farki=Prokaryot hücrede çekirdek ve zarlı organel yoktur, DNA sitoplazmadadır: bakteri ve arkeler. Ökaryot hücrede çekirdek ve zarlı organeller vardır: bitki, hayvan, mantar, protista.
        kalp=Kalp kanı bütün vücuda pompalar. Dört odacıklıdır: üstte iki kulakçık, altta iki karıncık. Sağ yarısında kirli, sol yarısında temiz kan bulunur. Yetişkinde dakikada 60-100 kez atar.
        bobrek,bobrekler=Böbrekler kanı süzüp atıkları ve fazla suyu idrarla atar; su, tuz ve kan basıncını dengeler. Süzen birimine nefron denir, her böbrekte yaklaşık bir milyon tane vardır.
        akciger,akcigerler=Akciğerler kana oksijen verir, kandan karbondioksiti alır. Bu alışveriş alveol denen küçük keseciklerde olur. Sağ akciğer üç, sol akciğer iki lobludur.
        karaciger=Karaciğer safra üretir, fazla şekeri glikojen olarak depolar, zehirli maddeleri zararsız hâle getirir, protein ve yağları işler. En büyük iç organdır ve kendini yenileyebilir.
        pankreas=Pankreas hem sindirim enzimleri üretir hem de hormon salgılar: insülin kan şekerini düşürür, glukagon yükseltir.
        insulin=İnsülin, pankreasın salgıladığı ve kandaki şekeri hücrelere sokarak kan şekerini düşüren hormondur. Azalırsa ya da etki etmezse şeker hastalığı olur. Tersini yapan hormon glukagondur.
        kan gruplari,kan grubu=Kan grupları A, B, AB ve 0'dır; Rh proteini varsa pozitif, yoksa negatif denir. Genel verici 0 Rh negatif, genel alıcı AB Rh pozitiftir. Kan verirken yine de aynı grup kullanılır.
        alyuvar=Alyuvar, içindeki hemoglobinle oksijen ve karbondioksit taşır, kana kırmızı rengini verir. İnsanda olgun alyuvarın çekirdeği yoktur, yaklaşık 120 gün yaşar.
        akyuvar=Akyuvar vücudu mikroplara karşı korur: kimi mikrobu yutar, kimi antikor üretir. Çekirdeklidir; hastalıkta sayısı artar.
        kan pulcugu,trombosit=Kan pulcukları (trombosit) kanın pıhtılaşmasını sağlar, yaralanınca kanamayı durdurur.
        sindirim sistemi organlari=Sırayla ağız, yutak, yemek borusu, mide, ince bağırsak, kalın bağırsak ve anüs. Karaciğer, pankreas ve tükürük bezleri de salgılarıyla yardım eder.
        solunum sistemi,solunum sistemi organlari=Hava sırayla burun, yutak, gırtlak, soluk borusu, bronşlar, bronşçuklar ve alveollere gider. Nefes alırken diyafram kasılıp düzleşir, akciğerler genişler.
        sinir sistemi=Sinir sistemi merkezî (beyin, beyincik, omurilik soğanı, omurilik) ve çevresel olarak ikiye ayrılır. Beyin düşünür ve öğrenir, beyincik dengeyi sağlar, omurilik soğanı solunum ve kalp atışını, omurilik refleksleri yönetir.
        beyincik=Beyincik dengeyi ve kasların uyumlu çalışmasını sağlar.
        refleks=Refleks, uyarana düşünmeden verilen ani tepkidir; çoğunu omurilik yönetir. Elini sobadan çekmek doğuştandır. Limon görünce ağzın sulanması sonradan kazanılmıştır, şartlı reflekstir.
        dna rna farki=DNA çift zincirlidir, şekeri deoksiriboz, bazları A, T, G, C'dir ve kalıtım bilgisini saklar. RNA tek zincirlidir, şekeri riboz, bazları A, U, G, C'dir ve protein yapımında görev alır.
        dna=DNA, kalıtım bilgisini taşıyan çift sarmal moleküldür. Yapı taşı nükleotittir: fosfat, deoksiriboz şekeri ve bir baz. Adenin timinle, guanin sitozinle eşleşir.
        mitoz mayoz farki=Mitozda bir hücreden kromozom sayısı aynı iki hücre çıkar; büyüme ve onarım sağlar. Mayozda kromozomu yarıya inmiş dört farklı hücre çıkar; üreme hücresi yapar, parça değişimiyle çeşitlilik sağlar.
        dominant,baskin gen,cekinik gen,baskin cekinik=Baskın (dominant) gen tek başına da etkisini gösterir, büyük harfle yazılır. Çekinik (resesif) gen ancak iki tanesi bir aradaysa görünür, küçük harfle yazılır. Kahverengi göz baskın, mavi çekinik sayılır.
        genotip fenotip farki=Genotip canlının gen yapısıdır: Aa gibi. Fenotip dıştan görünen özelliğidir: kahverengi göz gibi. Fenotipi genotip ile çevre birlikte belirler.
        biyocesitlilik=Biyoçeşitlilik, bir bölgedeki gen, tür ve ekosistem zenginliğidir. Türkiye üç iklim bölgesinde ve kıtaların kavşağında olduğundan zengindir. Yaşam alanlarının yok olması, kirlilik ve aşırı avlanma azaltır.
        madde donguleri=Doğadaki madde döngüleri su, karbon, azot, oksijen ve fosfor döngüleridir. Ayrıştırıcılar ölü canlılardaki maddeleri yeniden toprağa ve havaya kazandırır.
        osmoz difuzyon farki=Difüzyon maddelerin çok yoğundan az yoğuna yayılmasıdır, enerji harcanmaz. Osmoz, suyun yarı geçirgen zardan az yoğun çözeltiden çok yoğun çözeltiye geçmesidir.
        vitamin,vitaminler=A göze, D kemiğe, E hücreye, K pıhtılaşmaya; bunlar yağda çözünür. B sinirlere ve kan yapımına, C bağışıklık ve diş etine iyi gelir; bunlar suda çözünür, fazlası idrarla atılır.
        canlilarin siniflandirilmasi,canli alemleri=Canlılar altı âleme ayrılır: bakteriler, arkeler, protistler, mantarlar, bitkiler, hayvanlar. Basamaklar büyükten küçüğe: âlem, şube, sınıf, takım, aile, cins, tür.
        asit yagmuru,asit yagmurlari=Asit yağmuru, fabrika ve taşıtlardan çıkan kükürt ve azot oksitlerin havadaki suyla birleşip asit olarak yağmasıdır. Ormanlara, göllere, toprağa ve mermer yapılara zarar verir.
        ozon tabakasi=Ozon tabakası atmosferin stratosfer katmanındadır, Güneş'in zararlı morötesi ışınlarını tutar. Eski buzdolabı ve spreylerdeki CFC gazları onu inceltti; bu gazlar yasaklanınca iyileşmeye başladı.
        periyodik tablo,periyodik cetvel,periyodik tabloda kac element var=Periyodik tabloda 118 element vardır; 7 periyot ve 18 grupta, artan atom numarasına göre dizilir. Aynı gruptakilerin kimyası benzer. Solda metaller, sağda ametaller, en sağda soygazlar bulunur.
        katyon anyon,katyon,anyon,katyon anyon farki=Katyon elektron vererek artı yüklenen iyondur: Na⁺. Anyon elektron alarak eksi yüklenen iyondur: Cl⁻. Metaller katyon, ametaller çoğunlukla anyon olur.
        homojen karisim=Homojen karışımın her yeri aynıdır, içindekiler ayırt edilemez; buna çözelti denir: tuzlu su, hava, kolonya. Her yeri aynı olmayana heterojen denir: ayran, kumlu su, salata.
        heterojen karisim=Heterojen karışımın her yeri aynı değildir, içindekiler görülebilir: ayran, sis, kumlu su, zeytinyağlı su, salata. Türleri süspansiyon, emülsiyon, aerosol ve kolloiddir.
        homojen heterojen farki=Homojen karışımın her yeri aynıdır, buna çözelti denir: tuzlu su, hava. Heterojen karışımın her yeri aynı değildir: ayran, kumlu su, salata.
        cozunurluk=Çözünürlük, belirli sıcaklıkta 100 gram suda çözünebilen en çok madde miktarıdır. Katılarda sıcaklıkla genellikle artar. Gazlarda sıcaklık artınca azalır, basınç artınca artar.
        element bilesik farki=Element tek cins atomdan oluşur, sembolle gösterilir: demir, Fe. Bileşik en az iki farklı elementin belirli oranda birleşmesidir, formülle gösterilir: su, H₂O. Bileşik kimyasal yolla ayrışır.
        karisimlari ayirma,karisimlari ayirma yontemleri,ayirma yontemleri=Karışımları ayırma yöntemleri: süzme, eleme, mıknatıs, buharlaştırma, damıtma (kaynama noktası farkı), ayırma hunisi (yoğunluk farkı) ve çöktürme. Alkol ile su damıtmayla, yağ ile su ayırma hunisiyle ayrılır.
        asit baz farki=Asit suya H⁺ verir, tadı ekşidir, mavi turnusolu kızartır, pH'ı 7'den küçüktür: limon, sirke. Baz OH⁻ verir, tadı acı ve kaygandır, kırmızı turnusolu mavileştirir, pH'ı 7'den büyüktür: sabun, çamaşır suyu.
        fiziksel kimyasal degisim farki=Fiziksel değişimde maddenin yalnız biçimi değişir: buzun erimesi, kâğıdın yırtılması. Kimyasal değişimde yeni madde oluşur: yanma, paslanma, mayalanma, ekşime.
        atom modelleri=Atom modelleri: Dalton içi dolu küre, Thomson üzümlü kek, Rutherford çekirdekli atom, Bohr yörüngeler, bugünkü ise elektron bulutu, yani orbital modelidir.
        soygaz,soygazlar,soy gazlar=Soygazlar helyum, neon, argon, kripton, ksenon ve radondur. Son katmanları dolu olduğundan kararlıdırlar, kolay kolay tepkimeye girmezler; tek atomlu, renksiz gazlardır.
        metal ametal farki=Metaller parlaktır, ısı ve elektriği iletir, dövülür, elektron verir. Ametaller mattır, iletmez, kırılgandır, elektron alır ya da ortaklaşır. Cıva oda sıcaklığında sıvı olan metal, brom sıvı olan ametaldir.
        seri paralel baglama farki,seri baglama,paralel baglama=Seri bağlamada akım hepsinde aynıdır, gerilim paylaşılır, dirençler toplanır: R = R₁ + R₂; biri bozulunca hepsi söner. Paralelde gerilim aynıdır, akım bölünür: 1/R = 1/R₁ + 1/R₂; evdeki prizler böyledir.
        kaldirma kuvveti,arsimet prensibi=Kaldırma kuvveti, sıvıya batan cisme yukarı doğru etki eder ve taşırdığı sıvının ağırlığına eşittir: F = V(batan) × d(sıvı) × g. Cismin yoğunluğu sıvınınkinden küçükse yüzer, eşitse askıda kalır, büyükse batar.
        is guc enerji,is formulu=İş = kuvvet × yol, birimi jouldür; kuvvet hareket yönünde olmalıdır. Güç = iş ÷ zaman, birimi wattır. Enerji iş yapabilme yeteneğidir.
        potansiyel enerji=Potansiyel enerji, konumdan ya da esneklikten gelen depolanmış enerjidir. Yükseklikten gelen: E = m × g × h.
        kinetik potansiyel enerji farki=Kinetik enerji hareketten gelir: ½ × m × v². Potansiyel enerji konumdan gelir: m × g × h. Düşen topta potansiyel azalır, kinetik artar; sürtünme yoksa toplam değişmez.
        hiz surat farki,surat hiz farki=Sürat alınan yolun zamana bölümüdür, yönü yoktur. Hız yer değiştirmenin zamana bölümüdür, yönlüdür. Başladığın yere dönersen ortalama hızın sıfır, süratin sıfırdan büyüktür.
        ivme=İvme, hızın birim zamandaki değişimidir: a = Δv ÷ Δt, birimi m/s². Durgun hâlden 5 saniyede 20 m/s'ye çıkan aracın ivmesi 4 m/s²'dir.
        vektorel skaler farki=Skaler büyüklük yalnız sayı ve birimle söylenir: kütle, zaman, sıcaklık, enerji. Vektörel büyüklüğün yönü de vardır: kuvvet, hız, ivme, yer değiştirme, ağırlık.
        aynalar,ayna cesitleri=Düz ayna aynı boyda, simetrik görüntü verir. Çukur ayna ışığı toplar: makyaj aynası, el feneri. Tümsek ayna ışığı dağıtır, küçük ve geniş gösterir: araç dikiz aynası, mağaza köşeleri.
        mercekler,mercek cesitleri=İnce kenarlı mercek ışığı toplar; büyüteçte ve hipermetrop gözlüğünde kullanılır. Kalın kenarlı mercek ışığı dağıtır; miyop gözlüğünde kullanılır.
        isi iletim yollari,isinin yayilma yollari,isi aktarimi=Isı üç yolla yayılır: iletimle katılarda (tavanın sapı), konveksiyonla sıvı ve gazlarda (kaloriferin odayı ısıtması), ışımayla boşlukta bile (Güneş).
        elektriklenme,elektriklenme cesitleri=Elektriklenme üç yolla olur: sürtünme (saça sürülen balon), dokunma ve etki. Aynı yükler iter, zıt yükler çeker. Nötr cisimde artı ve eksi yük eşittir.
        koklu sayilarda toplama,koklu sayilarda toplama cikarma,koklu sayilarda cikarma=Köklü sayılarda ancak içleri aynı olanlar toplanır ya da çıkarılır; katsayılar toplanır, kök kalır: 3√2 + 5√2 = 8√2. Önce kökü sadeleştir: √8 + √2 = 2√2 + √2 = 3√2.
        koklu sayilarda carpma=Köklü sayılarda çarpma: √a × √b = √(a × b); katsayılar kendi arasında çarpılır: 2√3 × 5√2 = 10√6. Bölmede de √a ÷ √b = √(a ÷ b).
        koklu sayilar,koklu sayi kurallari,koklu sayilar kurallari=√a × √b = √(ab), √a ÷ √b = √(a/b), √(a²) = |a|. Toplamada içler aynı olmalı: 3√2 + 5√2 = 8√2. Kökten çıkarma: √12 = √(4 × 3) = 2√3. Paydadaki kök, pay ve payda o kökle çarpılarak kaldırılır.
        carpanlara ayirma,ozdeslikler=a² - b² = (a - b)(a + b). (a + b)² = a² + 2ab + b². (a - b)² = a² - 2ab + b². a³ - b³ = (a - b)(a² + ab + b²). a³ + b³ = (a + b)(a² - ab + b²). Önce hep ortak çarpana bak.
        ikinci dereceden denklem,ikinci dereceden denklemler=ax² + bx + c = 0 için Δ = b² - 4ac, kökler x = (-b ± √Δ) ÷ 2a. Kökler toplamı -b/a, çarpımı c/a'dır. "x² - 5x + 6 = 0 çöz" dersen çözerim.
        diskriminant=Diskriminant Δ = b² - 4ac'dir. Δ > 0 ise iki farklı gerçek kök, Δ = 0 ise eşit iki kök (çift kat kök), Δ < 0 ise gerçek kök yoktur.
        logaritma,logaritma kurallari=Logaritma üssü bulur: log₂8 = 3, çünkü 2³ = 8. Kurallar: log(ab) = log a + log b, log(a/b) = log a - log b, log aⁿ = n × log a. Tabanı e olana ln denir. logₐ1 = 0, logₐa = 1.
        trigonometri,trigonometrik degerler,sin cos tan,trigonometri tablosu,ozel acilar=sin 30° = 1/2, sin 45° = √2/2, sin 60° = √3/2. cos 30° = √3/2, cos 45° = √2/2, cos 60° = 1/2. tan 30° = √3/3, tan 45° = 1, tan 60° = √3. sin² + cos² = 1, tan = sin ÷ cos.
        eskenar ucgenin alani,eskenar ucgen alani,eskenar ucgen=Eşkenar üçgenin alanı = kenar² × √3 ÷ 4, yüksekliği = kenar × √3 ÷ 2. Kenarı 6 olanın alanı 9√3, yüksekliği 3√3'tür. Bütün açıları 60 derecedir.
        kupun yuzey alani,kup yuzey alani,kupun alani=Küpün yüzey alanı = 6 × kenar². Hacmi = kenar³. Kenarı 5 olanın alanı 150, hacmi 125'tir.
        prizmanin yuzey alani,dikdortgenler prizmasinin alani=Dikdörtgenler prizmasının yüzey alanı = 2 × (ab + bc + ac), hacmi = a × b × c.
        ebob ekok,ebob,ekok,ebob ekok farki=EBOB ortak bölenlerin en büyüğü, EKOK ortak katların en küçüğüdür. Sayılar asal çarpanlarına ayrılır: EBOB'da ortak olanların küçük üslüsü, EKOK'ta hepsinin büyük üslüsü alınır. Parçaya bölme EBOB, birlikte buluşma EKOK sorusudur.
        mutlak deger=Mutlak değer bir sayının sıfıra uzaklığıdır, hiç eksi olmaz: |-5| = 5. |x| = 3 ise x = 3 ya da -3. |x| < 3 ise -3 < x < 3. |x| > 3 ise x > 3 ya da x < -3.
        polinom,polinomlar=Polinomda x'in üsleri doğal sayıdır: P(x) = 2x³ - x + 5. Derecesi en büyük üstür (3). Katsayılar toplamı P(1), sabit terim P(0)'dır. P(x)'in x - a ile bölümünden kalan P(a)'dır.
        kumeler,kume islemleri=Birleşim (∪) iki kümedeki bütün elemanlar, kesişim (∩) ortak olanlar, fark (A \ B) yalnız A'da olanlardır. s(A ∪ B) = s(A) + s(B) - s(A ∩ B). n elemanlı kümenin 2ⁿ alt kümesi vardır.
        aritmetik dizi=Aritmetik dizide ardışık terimlerin farkı sabittir: aₙ = a₁ + (n - 1) × d. İlk n terimin toplamı n × (a₁ + aₙ) ÷ 2'dir. 3, 7, 11, 15 dizisinde d = 4.
        geometrik dizi=Geometrik dizide ardışık terimlerin oranı sabittir: aₙ = a₁ × rⁿ⁻¹. 2, 6, 18, 54 dizisinde r = 3.
        limit=Limit, x bir sayıya yaklaşırken fonksiyonun yaklaştığı değerdir. Sağdan ve soldan limit eşitse limit vardır. 0/0 çıkarsa çarpanlara ayırıp sadeleştir: (x² - 4) ÷ (x - 2), x 2'ye giderken 4 olur.
        turev kurallari,turev alma kurallari=Türev kuralları: xⁿ → n × xⁿ⁻¹, sabit → 0, (f × g)' = f'g + fg', (f ÷ g)' = (f'g - fg') ÷ g², sin x → cos x, cos x → -sin x, eˣ → eˣ, ln x → 1/x.
        lozan maddeleri,lozan antlasmasi maddeleri,lozan baris antlasmasi maddeleri=Lozan (24 Temmuz 1923): kapitülasyonlar kalktı, yeni Türk devleti tanındı, Yunanistan savaş tazminatı yerine Karaağaç'ı verdi, azınlıklar Türk vatandaşı sayıldı, nüfus değişimi kararlaştırıldı. Boğazlar komisyona kaldı (1936 Montrö ile çözüldü), Musul sonraya bırakıldı.
        amasya genelgesi onemi=Amasya Genelgesi (22 Haziran 1919) Kurtuluş Savaşı'nın amacını, gerekçesini ve yöntemini ilk kez duyurdu. Millî egemenlikten ilk kez söz etti ve Sivas'ta ulusal kongre çağrısı yaptı.
        talas savasi=Talas Savaşı 751'de Abbasiler ile Çin arasında oldu; Karluklar Abbasilere yardım etti ve Çin yenildi. Türkler İslamiyet'i kitleler hâlinde benimsemeye başladı, kâğıt yapımı İslam dünyasına ve oradan Avrupa'ya yayıldı.
        dandanakan savasi=Dandanakan Savaşı 1040'ta Tuğrul ve Çağrı Beyler ile Gazneliler arasında oldu. Selçuklular kazandı, Büyük Selçuklu Devleti kuruldu, Gazneliler geriledi.
        pasinler savasi=Pasinler Savaşı 1048'de Büyük Selçuklu ile Bizans arasında yapılan ilk büyük savaştır. Selçuklular kazandı, Anadolu'ya akınlar hızlandı.
        katvan savasi=Katvan Savaşı 1141'de Büyük Selçuklu Sultanı Sencer ile Karahitaylar arasında oldu. Selçuklular yenildi, devlet yıkılış sürecine girdi.
        nigbolu savasi=Niğbolu Savaşı 1396'da Yıldırım Bayezid ile Haçlı ordusu arasında oldu, Osmanlı kazandı. Abbasi halifesi Yıldırım'a "Sultan-ı İklim-i Rum" unvanını verdi.
        caldiran savasi=Çaldıran Savaşı 1514'te Yavuz Sultan Selim ile Safevi Şahı İsmail arasında oldu. Osmanlı kazandı, Doğu Anadolu'da egemenlik sağlandı.
        ridaniye savasi,mercidabik savasi=Mercidabık (1516) ve Ridaniye (1517) savaşlarında Yavuz Sultan Selim Memlükleri yendi. Suriye, Filistin ve Mısır alındı; Memlükler yıkıldı, halifelik Osmanlı'ya geçti, Baharat Yolu denetime girdi.
        preveze deniz savasi,preveze savasi=Preveze Deniz Savaşı 27 Eylül 1538'de Barbaros Hayrettin Paşa ile Haçlı donanması arasında oldu. Osmanlı kazandı, Akdeniz'de üstünlük sağladı. 27 Eylül bugün Deniz Kuvvetleri Günü'dür.
        kucuk kaynarca,kucuk kaynarca antlasmasi=Küçük Kaynarca Antlaşması 1774'te Rusya ile imzalandı. Kırım Osmanlı'dan ayrıldı, Osmanlı ilk kez savaş tazminatı ödedi, Rusya Ortodoksların koruyuculuğunu istedi.
        sened i ittifak,senedi ittifak=Sened-i İttifak 1808'de II. Mahmut ile ayanlar arasında imzalandı. Padişahın yetkisi ilk kez sınırlandı.
        trablusgarp savasi=Trablusgarp Savaşı 1911-1912'de Osmanlı ile İtalya arasında oldu. Uşi Antlaşması ile Kuzey Afrika'daki son toprak kaybedildi. Mustafa Kemal Derne ve Tobruk'ta savaştı.
        balkan savaslari=Birinci Balkan Savaşı'nda (1912-1913) Osmanlı, Midye-Enez hattının batısını kaybetti. İkincisinde (1913) Balkan devletleri birbiriyle savaşırken Edirne ve Kırklareli geri alındı.
        canakkale savasi,canakkale savaslari,canakkale zaferi=Çanakkale Savaşı 1915'te İngiltere ve Fransa'ya karşı kazanıldı; 18 Mart deniz zaferidir. Rusya'ya yardım gitmedi, savaş uzadı, Mustafa Kemal tanındı, ulusal bilinç güçlendi.
        osmanlinin yikilma nedenleri,osmanli neden yikildi=Başlıca nedenler: milliyetçilik akımı, Sanayi Devrimi'ne ayak uyduramama, kapitülasyonlar ve dış borçlar, merkezî yönetimin zayıflaması, uzun savaşlar ve toprak kayıpları. Birinci Dünya Savaşı yenilgisi son darbe oldu.
        kapitulasyon,kapitulasyonlar=Kapitülasyon, yabancılara verilen ticaret, vergi ve yargı ayrıcalığıdır. Kanuni döneminde Fransa'ya genişçe verildi, 1740'ta sürekli oldu, yerli üretimi zayıflattı. Lozan'da (1923) kaldırıldı.
        devsirme,devsirme sistemi=Devşirme, Hristiyan ailelerin yetenekli erkek çocuklarının alınıp eğitilerek asker (Yeniçeri) ya da devlet görevlisi yapılmasıydı. Enderun'da yetişenler sadrazamlığa kadar yükselebilirdi.
        timar sistemi,timar=Tımar, devlet toprağının vergisinin hizmet karşılığı sipahilere bırakılmasıydı. Hazineden para çıkmadan asker beslendi, üretim sürdü, taşrada güvenlik sağlandı. Bozulunca ordu ve ekonomi zayıfladı.
        halkcilik=Halkçılık, kimseye ayrıcalık tanımadan herkesi yasa önünde eşit saymak ve halkın yararını gözetmektir. Aşar vergisinin kalkması, Soyadı Kanunu ve kadınlara seçme hakkı bu ilkeyle ilgilidir.
        devletcilik=Devletçilik, halkın gücünün yetmediği büyük yatırımları devletin yapmasıdır. Sümerbank, Etibank ve Birinci Beş Yıllık Sanayi Planı (1933) örnektir.
        laiklik=Laiklik, devlet işlerinin din kurallarına dayanmaması ve herkesin inancında özgür olmasıdır. Halifeliğin kaldırılması (1924), Medeni Kanun (1926) ve 1937'de anayasaya girmesi başlıca adımlarıdır.
        inkilapcilik=İnkılapçılık, yapılan yenilikleri korumak ve çağın gerisinde kalmamak için sürekli yenilenmektir. Harf İnkılabı, Şapka Kanunu ve ölçülerin değişmesi örnektir.
        cumhuriyetcilik=Cumhuriyetçilik, egemenliğin millette olduğu, yöneticilerin seçimle geldiği yönetimi benimsemektir. Saltanatın kaldırılması ve çok partili hayat denemeleri bu ilkeyle ilgilidir.
        milliyetcilik=Atatürk milliyetçiliği, ırka değil ortak dil, tarih, kültür ve birlikte yaşama isteğine dayanır; barışçıdır. Türk Tarih Kurumu (1931) ve Türk Dil Kurumu (1932) bu ilkeyle ilgilidir.
        turkiyenin iklim tipleri,turkiyede iklim tipleri,turkiyedeki iklimler=Karadeniz: her mevsim yağışlı, orman. Akdeniz: yazı kurak ve sıcak, kışı ılık ve yağışlı, maki. Karasal: yazı sıcak, kışı soğuk ve karlı, bozkır. Marmara'da bunların arasında bir geçiş iklimi görülür.
        akarsu,akarsular=Akarsu, yatağında sürekli ya da zaman zaman akan sudur. Doğduğu yere kaynak, döküldüğü yere ağız, su topladığı alana havza denir. Denize ulaşırsa açık havza, ulaşamazsa kapalı havzadır. Rejimi, su miktarının yıl içindeki değişimidir.
        heyelan=Heyelan, toprağın ya da kayaların eğimli yamaçtan kaymasıdır. Eğim, bol yağış, killi toprak ve yol kazıları kolaylaştırır. Türkiye'de en çok Karadeniz'de, ilkbaharda görülür. Ağaçlandırma ve istinat duvarı azaltır.
        erozyon=Erozyon, toprağın su ve rüzgârla aşınıp taşınmasıdır. Bitki örtüsünün azlığı, eğim ve yanlış tarım artırır. Ağaçlandırma, teraslama ve eğime dik sürme azaltır.
        yerel saat,yerel saat hesaplama,yerel saat hesabi=Yerel saat boylama göre değişir: iki meridyen arası 4 dakikadır. Doğu ileridir. Boylam farkı × 4 dakika zaman farkını verir. İki yer aynı yarıdaysa boylamlar çıkarılır, farklı yarıdaysa toplanır.
        izohips,izohipsler,es yukselti egrisi=İzohips, haritada aynı yükseklikteki noktaları birleştiren eğridir. Birbirini kesmez, iç içedir. Sıklaşırsa eğim fazla, seyrekleşirse azdır. Deniz kıyısı sıfır metre eğrisidir.
        goc nedenleri,gocun nedenleri,gocun sebepleri,ic goc nedenleri=İtici nedenler: işsizlik, toprağın bölünmesi, eğitim ve sağlık yetersizliği, afet, savaş. Çekici nedenler: iş, okul, hastane, kent olanakları. Sonuçları: çarpık kentleşme, trafik, köylerin boşalması.
        dunyanin sekli,dunyanin seklinin sonuclari=Dünya geoittir: kutuplardan basık, ekvatordan şişkin. Bu yüzden ekvatordan kutba gidince Güneş ışınlarının açısı ve sıcaklık azalır, çizgisel hız azalır, yer çekimi artar, paraleller kısalır.
        dunyanin gunluk hareketi=Dünya kendi çevresinde 24 saatte, batıdan doğuya döner. Gece ile gündüz ve günlük sıcaklık farkı oluşur, yerel saatler değişir, sürekli rüzgârlar sapar.
        dunyanin yillik hareketi,eksen egikligi=Dünya Güneş çevresini 365 gün 6 saatte dolanır, ekseni 23°27' eğiktir. Mevsimler oluşur, gece gündüz süreleri değişir. Ekinokslar 21 Mart ve 23 Eylül, gündönümleri 21 Haziran ve 21 Aralık'tır.
        ic kuvvetler=İç kuvvetler enerjisini mantodan alır: dağ oluşumu (orojenez), kıta oluşumu (epirojenez), volkanizma ve deprem. Yeryüzünü yükseltir, engebeyi artırır.
        dis kuvvetler=Dış kuvvetler enerjisini Güneş'ten alır: akarsu, rüzgâr, buzul, dalga, yer altı suyu ve çözülme. Yeryüzünü aşındırır, biriktirir, düzleştirir.
        delta ovasi=Delta ovası, akarsuyun taşıdığı alüvyonu denize döküldüğü yerde biriktirmesiyle oluşur. Bafra, Çarşamba, Çukurova ve Silifke örnektir. Kıyının sığ, gelgitin az olması gerekir.
        sifat fiil ekleri,sifat fiil,ortac=Sıfat-fiil ekleri: -an, -ası, -mez, -ar, -dik, -ecek, -miş ("anası mezar dikecekmiş" diye ezberlenir). Gelen misafir, okunacak kitap, tanıdık yüz.
        isim fiil ekleri,isim fiil,mastar=İsim-fiil ekleri: -ma, -ış, -mak ("mayışmak" diye ezberlenir). Okumak güzeldir, gülüşü tatlı, yazmayı severim. Dondurma, çakmak gibi kalıcı adlar fiilimsi değildir.
        zarf fiil ekleri,zarf fiil,ulac=Zarf-fiil ekleri: -ken, -alı, -madan, -ince, -ip, -arak, -dıkça, -r…-maz, -casına. Gülerek geldi, gelince ara, okurken uyudu. Fiile "nasıl, ne zaman" diye sorulur.
        divan edebiyati=Divan edebiyatı 13-19. yüzyılda Arap ve Farsça etkisiyle gelişti. Aruz ölçüsü, ağır dil, beyit ve kalıplaşmış benzetmeler (mazmun) kullanılır; aşk, şarap, doğa işlenir. Türleri gazel, kaside, mesnevi, rubai. Fuzuli, Baki, Nedim, Nef'i önde gelir.
        halk edebiyati=Halk edebiyatı sözlü gelenekten doğdu: hece ölçüsü, sade dil, dörtlük, saz. Anonim (mani, türkü, ninni), âşık (koşma, semai, varsağı, destan) ve tekke (ilahi, nefes) diye ayrılır. Yunus Emre, Karacaoğlan, Köroğlu, Âşık Veysel önde gelir.
        divan halk edebiyati farki,halk divan edebiyati farki=Divan: aruz, beyit, Arapça ve Farsça ağırlıklı dil, yazılı, saray çevresi. Halk: hece, dörtlük, sade Türkçe, çoğu sözlü ve sazla, halk arasında.
        tanzimat edebiyati=Tanzimat edebiyatı 1860'ta Tercüman-ı Ahval gazetesiyle başlar. İlk dönem toplum içindir: Şinasi, Namık Kemal, Ziya Paşa. İkinci dönem sanat içindir: Recaizade Mahmut Ekrem, Abdülhak Hamit, Samipaşazade Sezai. Roman, tiyatro, makale bu dönemde girdi.
        servetifunun,servetifunun donemi,servetifunun edebiyati,servetifunun donemi yazarlari,servetifunun yazarlari,edebiyati cedide=Servetifünun (1896-1901) sanat için sanat anlayışındadır, dili ağırdır, Batılı teknik kullanır. Şairleri Tevfik Fikret, Cenap Şahabettin; romancıları Halit Ziya Uşaklıgil (Aşk-ı Memnu, Mai ve Siyah), Mehmet Rauf (Eylül).
        fecriati,fecr i ati=Fecriati (1909-1912), edebiyatımızda bildiri yayımlayan ilk topluluktur: "Sanat şahsi ve muhteremdir." En önemli adı Ahmet Haşim'dir.
        milli edebiyat,milli edebiyat donemi=Millî Edebiyat (1911-1923) Genç Kalemler dergisi ve Ömer Seyfettin'in "Yeni Lisan" yazısıyla başladı. Sade Türkçe, hece ölçüsü, Anadolu. Ziya Gökalp, Halide Edip, Yakup Kadri, Reşat Nuri, Mehmet Emin Yurdakul.
        ilk turk romani,edebiyatimizdaki ilkler=İlk yerli roman Şemsettin Sami'nin Taaşşuk-ı Talat ve Fitnat'ı (1872), ilk edebî roman Namık Kemal'in İntibah'ı (1876), ilk çeviri roman Telemak (1859), ilk tiyatro Şinasi'nin Şair Evlenmesi, ilk psikolojik roman Mehmet Rauf'un Eylül'üdür.
        hikaye turleri,oyku turleri=Olay hikâyesinde (Maupassant tarzı) merak ve sonuç önemlidir: Ömer Seyfettin. Durum hikâyesinde (Çehov tarzı) hayattan bir kesit verilir: Sait Faik, Memduh Şevket Esendal.
        kafiye turleri,uyak turleri,kafiye cesitleri=Yarım kafiye tek ses, tam kafiye iki ses, zengin kafiye üç ve daha çok ses benzerliğidir. Cinaslı kafiyede yazılışı aynı, anlamı farklı sözler kullanılır. Düzenleri: düz (aaab), çapraz (abab), sarma (abba).
        anlatim bozuklugu,anlatim bozukluklari=Anlatım bozukluğu cümlenin yanlış ya da belirsiz olmasıdır. Anlamca: gereksiz söz ("geri iade etmek"), çelişki ("kesinlikle gelebilir"), yanlış yerde söz. Yapıca: özne yüklem uyuşmazlığı, tümleç ya da ek eksikliği.
        paragrafta ana dusunce,ana dusunce bulma=Ana düşünce için "Yazar bunu niçin yazmış, ne demek istiyor?" diye sor. Çoğu kez ilk ya da son cümlededir; "kısacası, demek ki, bence, oysa" sonrasına dikkat et. Örnek cümle ana düşünce olmaz; seçenek paragrafın tamamını kapsamalı.
        soz sanatlari,edebi sanatlar=Teşbih benzetme, istiare tek ögeli benzetme, teşhis kişileştirme, intak konuşturma, mübalağa abartma, tezat zıtlık, kinaye iki anlamlı söz, tariz iğneleme, telmih bilinen bir olayı anımsatma, hüsnütalil güzel nedene bağlama.
        yazim kurallari de da,de da yazimi,de da nasil yazilir=Bağlaç olan de, da ayrı yazılır ve cümleden çıkınca anlam bozulmaz: "Sen de gel." Ek olan bitişiktir, çıkınca bozulur: "Evde kaldım." Ayrı yazılan hiçbir zaman te, ta olmaz.
        ki yazimi,ki nasil yazilir=Bağlaç olan ki ayrı yazılır: "Duydum ki gelmişsin." Ek olan bitişiktir: benimki, evdeki, akşamki. Kalıplaşanlar bitişik: belki, çünkü, hâlbuki, mademki, meğerki, oysaki, sanki. -ler ekleyip dene: evdekiler oluyorsa ektir.
        basit birlesik turemis farki,sozcukte yapi,basit turemis birlesik=Basit sözcük yapım eki almamıştır: ev, evler. Türemiş sözcük yapım eki almıştır: evli, gözlük. Birleşik sözcük iki sözcükten oluşur: hanımeli, gecekondu.
        yapim cekim eki farki,yapim eki cekim eki farki=Yapım eki sözcüğün anlamını değiştirip yeni sözcük yapar: göz, gözlük. Çekim eki anlamı değiştirmez, hâl, sayı, iyelik, zaman ya da kişi bildirir: gözler, gözüm, geldim.
        if clauses,if clause,if clauses type 1,if clauses type 2,if clauses type 3,conditionals,if clause turleri=Type 0 her zaman doğru: If you heat ice, it melts. Type 1 olası gelecek: If it rains, I will stay. Type 2 hayal: If I had money, I would travel. Type 3 geçmişte olmamış: If I had studied, I would have passed.
        modal verbs,modals,modal fiiller=Can yetenek ve izin, could geçmiş yetenek ve kibar rica, must zorunluluk ve kesin tahmin, mustn't yasak, have to dış zorunluluk, should öğüt, may ve might olasılık. Ardından fiil yalın gelir: You should sleep.
        some any farki,some any,some ve any=Some olumlu cümlede ve ikramda kullanılır: I have some milk. Would you like some tea? Any olumsuzda ve soruda: I don't have any milk. Do you have any milk?
        much many farki,much many=Many sayılabilen çoğullarla: many books. Much sayılamayanlarla, çoğu kez olumsuz ve soruda: much water. A lot of ikisiyle de olur. A few sayılabilen, a little sayılamayan az şey içindir.
        relative clauses,who which that farki=Who insan, which hayvan ve nesne, that ikisi, where yer, whose sahiplik, when zaman için kullanılır: The man who called. The book which I read. The house where I live. The girl whose bag is red.
        reported speech=Reported speech birinin sözünü aktarır; fiil bir geçmişe kayar: "I am tired" → He said he was tired. Will would, can could, today that day, tomorrow the next day olur. Soru aktarılırken düz cümle dizilişi kullanılır: He asked where I lived.
        gerund infinitive,gerund infinitive farki=Gerund fiil + ing'dir: enjoy, avoid, finish, mind ve edatlardan sonra gelir: I enjoy reading. Infinitive to + fiildir: want, decide, hope, need, plan sonrası: I want to read.
        comparative superlative,comparative superlative farki=Comparative iki şeyi karşılaştırır: taller than, more beautiful than. Superlative en üstünü söyler: the tallest, the most beautiful. Düzensizler: good, better, best; bad, worse, worst.
        used to=Used to artık yapılmayan eski alışkanlığı anlatır: I used to play football. Olumsuzu didn't use to. Be used to + ing ise alışkın olmaktır: I am used to waking up early.
        will going to farki=Will o anda verilen karar, söz ve tahmin içindir: I'll help you. Going to önceden yapılmış plan ve belirtisi görülen gelecek içindir: Look at the clouds, it's going to rain.
        felsefe=Felsefe, varlık, bilgi, ahlak ve anlam üzerine akılla, eleştirerek ve sorgulayarak düşünmektir. Sözcük Yunanca bilgelik sevgisi demektir. Dalları: ontoloji (varlık), epistemoloji (bilgi), etik (ahlak), estetik (güzel), mantık, siyaset felsefesi.
        psikoloji=Psikoloji, insan ve hayvan davranışlarını ve zihinsel süreçleri bilimsel yöntemle inceler. Wundt 1879'da ilk psikoloji laboratuvarını kurdu. Freud bilinçaltını, Pavlov ve Skinner öğrenmeyi, Piaget çocuk gelişimini çalıştı.
        sosyoloji=Sosyoloji toplumu, toplumsal kurumları ve ilişkileri inceler. Adını Auguste Comte koydu; Durkheim, Weber ve Marx kurucularındandır. Türkiye'de öncüsü Ziya Gökalp'tir.
        maslow,maslowun ihtiyaclar hiyerarsisi,ihtiyaclar hiyerarsisi=Maslow'a göre gereksinimler alttan üste sıralanır: fizyolojik, güvenlik, sevgi ve ait olma, saygınlık, kendini gerçekleştirme. Alttaki karşılanmadan üstteki öne çıkmaz.
        islamin sartlari,islamin 5 sarti=İslam'ın beş şartı: kelime-i şehadet getirmek, namaz kılmak, oruç tutmak, zekât vermek ve gücü yetenin hacca gitmesi.
        imanin sartlari,imanin 6 sarti=İmanın altı şartı: Allah'a, meleklere, kitaplara, peygamberlere, ahirete ve kadere inanmak.
    """.trimIndent().lines().flatMap { l -> val (k, v) = l.split('=', limit = 2); k.split(',').map { sade(it) to v.trim() } }.toMap()

    /** Zihne sorunun yanında verilebilecekler: tek kısa sözcük ("kalp", "limit") başka anlamda da geçer, onlar verilmez. */
    val IPUCU = NOTLAR.filterKeys { ' ' in it || it.length >= 7 }

    private val FARKLAR = NOTLAR.filterKeys { it.endsWith(" farki") }.map { (k, v) -> k.removeSuffix(" farki").split(' ').toSet() to v }

    private val YAN = Regex(" (?:nedir|nelerdir|neler|nedirler|ne|neymis|ne demek|ne demektir|ne ise yarar|ne yapar|hakkinda bilgi(?: ver)?|(?:kisaca )?(?:anlat|acikla|ozetle|soyle|say)(?:ir misin|r misin)?|kisaca|tanimi|gorevi|gorevleri|onemi|ozellikleri|ozelligi|sonuclari|sonucu|formulu|formulleri|kurali|kurallari|nasil bulunur|nasil hesaplanir|nasil yapilir|nasil olusur|ne zaman kullanilir|nasil kullanilir|konu anlatimi|ornekleri)$")

    /** Sorunun yan sözleri atılınca bir notun adı kalıyorsa o not. */
    fun bil(t: String): String? {
        if (t.length > 70) return null
        var s = t.replace(Regex("^(?:bana |kisaca |lutfen )+"), "")
        if (Regex("\\bfark(?:i|ini|lar|lari|larini)?\\b").containsMatchIn(s)) {
            val sozler = s.replace(YAN, "").split(' ').filter { it !in setOf("ile", "ve", "arasindaki", "arasinda", "fark", "farki", "farkini", "farklar", "farklari", "farklarini", "nedir", "ne", "la", "le") }.map { x -> x.removeSuffix("nin").removeSuffix("nun") }.toSet()
            return FARKLAR.firstOrNull { it.first == sozler }?.second
        }
        val yalin = s
        repeat(4) {
            bak(s)?.let { n -> return n.takeIf { s != yalin || ' ' in s || s.length > 7 } }
            val kisa = s.replace(YAN, "")
            if (kisa == s) return null
            s = kisa
        }
        return null
    }

    private fun bak(s: String): String? = iyeliksiz(s).firstNotNullOfOrNull { NOTLAR[it] }
}
