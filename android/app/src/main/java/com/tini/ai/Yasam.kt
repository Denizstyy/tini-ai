package com.tini.ai

/** Sağlıkla, yemekle ve okul hayatıyla ilgili sık sorular. Tanı koymaz; ne zaman büyüğe ya da doktora gidileceğini söyler. */
internal object Yasam {
    fun bil(t: String): String? {
        if (t.split(' ').size > 12) return null
        Regex("(?:benim )?boyum (?:1[ .,]?)?(\\d{2,3})(?: (?:cm|santim))? (?:ve )?kilom (\\d{2,3})(?: .*)?|(?:benim )?kilom (\\d{2,3})(?: kilo)? (?:ve )?boyum (?:1[ .,]?)?(\\d{2,3})(?: .*)?").matchEntire(t)?.takeIf { "indeks" !in t }?.let { m ->
            val (a, b, c, d) = m.destructured
            val boy = (a + d).toInt().let { if (it < 100) it + 100 else it } / 100.0
            val kilo = (b + c).toInt()
            if (boy !in 1.0..2.3 || kilo !in 15..250) return null
            return "Vücut kitle indeksin ${"%.1f".format(TR, kilo / boy / boy)}. Yetişkinde 18,5 ile 25 arası olağan sayılır; 18 yaşından küçükler için yaşa göre tabloya bakılır, onu aile hekimin söyler."
        }
        Regex("(?:(?:bir|1) )?(?:(?:tane|orta boy|bardak|dilim) )?(.+?)(?:da|de)? (?:kac|ne kadar) kalori(?: (?:var|eder|ki))?|kac kalori(?:dir)? (?:(?:bir|1) )?(.+)|(.+?)(?: ?n?[iu]n)? kalorisi(?: (?:kac|ne|nedir|ne kadar))?").matchEntire(t)?.let { m ->
            val ad = m.groupValues.drop(1).first { it.isNotEmpty() }.removePrefix("bardak ").removePrefix("dilim ").trim()
            KALORI.entries.firstOrNull { (k, _) -> k == ad || iyeliksiz(ad).any { it == k } }?.let { return "${it.value} Yaklaşık değerdir; büyüklüğe ve pişirmeye göre değişir." }
        }
        return CEVAP.firstOrNull { it.first.matches(t) }?.second
    }

    private val KALORI = mapOf(
        "elma" to "Orta boy bir elma 95 kalori.", "muz" to "Orta boy bir muz 105 kalori.", "portakal" to "Orta boy bir portakal 60 kalori.", "yumurta" to "Haşlanmış bir yumurta 75 kalori.", "ekmek" to "Bir dilim ekmek (25-30 gram) 70 kalori.",
        "simit" to "Bir simit 300 kalori.", "sut" to "Bir su bardağı tam yağlı süt 120 kalori.", "pilav" to "100 gram sade pişmiş pirinç 130 kalori; yağlı pilavda daha çoktur.", "makarna" to "100 gram haşlanmış makarna 155 kalori; sos bunu artırır.",
        "cikolata" to "100 gram sütlü çikolata 535 kalori; bir küçük kare 25 kadar.", "cips" to "100 gram patates cipsi 535 kalori.", "kola" to "330 mililitrelik bir kutu şekerli kola 140 kalori.", "patates kizartmasi" to "100 gram patates kızartması 310 kalori.",
        "domates" to "Orta boy bir domates 22 kalori.", "badem" to "On badem 70 kalori.", "ceviz" to "Bir tam ceviz 25-30 kalori.", "lahmacun" to "Bir lahmacun 250-300 kalori.",
    )

    private const val BAS = "(?:benim |cok |biraz |bugun |sabahtan beri )*"
    private val CEVAP = listOf(
        "(?:polis|ambulans|itfaiye|jandarma|acil(?: servis| durum)?|imdat)(?:in|nin)? (?:numarasi|telefonu|hatti|kac)(?: (?:kac|ne|nedir))?|(?:polisi|ambulansi|itfaiyeyi) (?:nasil ararim|kactan ararim)|112 (?:nedir|ne)" to
            "Türkiye'de polis, ambulans, itfaiye ve jandarma için tek numara var: 112. Ücretsizdir. Aradığında nerede olduğunu ve ne olduğunu söyle, kapat denmeden kapatma.",
        "${BAS}basim (?:cok |biraz )?agriyor(?: ne yap\\w*)?|bas agrisi nasil gecer" to "Geçmiş olsun. Su iç, bir şeyler ye, ekrandan uzaklaşıp sessiz ve loş bir yerde biraz dinlen. İlacı büyüğüne sormadan alma. Ağrı ani ve çok şiddetliyse, ateş, kusma, ense sertliği varsa ya da başını çarptıysan bekleme, doktora git ya da 112'yi ara.",
        "${BAS}(?:karnim|midem) (?:cok |biraz )?(?:agriyor|bulaniyor)(?: ne yap\\w*)?" to "Geçmiş olsun. Azar azar su iç, bir süre ağır ve yağlı yeme, dinlen. Ağrı sağ alt karna yerleşirse, giderek artarsa, ateş ya da kanlı kusma ve ishal varsa büyüğüne söyle, hemen doktora gidin.",
        "${BAS}(?:atesim) (?:var|cikti|yukseldi)(?: ne yap\\w*)?|kac derece ates sayilir|ates kac derece\\w*(?: .*)?" to "38 derece ve üstü ateş sayılır. Bol su iç, ince giyin, dinlen ve büyüğüne söyle. 39'u geçerse, üç günden uzun sürerse ya da nefes darlığı, bilinç bulanıklığı, ense sertliği varsa doktora gidin.",
        "${BAS}(?:bogazim|dislerim|disim) (?:cok |biraz )?agriyor(?: ne yap\\w*)?" to "Geçmiş olsun. Ilık tuzlu suyla gargara yapmak rahatlatır. Boğaz ağrısı ateşle birlikteyse ya da birkaç günde geçmezse doktora, diş ağrısında diş hekimine gitmek gerekir.",
        // Zor durumlar: önce güvende olmak, sonra güvenilen bir büyük ve doğru numara.
        "(?:evde |okulda |babam |annem |abim |ablam |biri |birileri |beni |bana )+(?:doven|dovuyor(?:lar)?|dovuyo|vuruyor(?:lar)?|siddet (?:uyguluyor(?:lar)?|goruyorum)|tehdit ediyor(?:lar)?)(?: ne yap\\w*)?" to
            "Bunu söylediğin iyi oldu. Bu senin suçun değil ve kimsenin sana vurmaya ya da seni tehdit etmeye hakkı yok. Şu an tehlikedeysen 112'yi ara. ALO 183 Sosyal Destek Hattı 7 gün 24 saat açık, onlara da anlatabilirsin. Güvendiğin bir büyüğe ya da rehber öğretmenine bugün söyle.",
        "(?:okulda |sinifta |sinifta herkes |herkes |arkadaslarim |bana |benimle |bir cocuk |cok )+(?:zorbalik (?:goruyorum|yapiyorlar|yapiyor|yapiliyor)|(?:dalga|alay) (?:geciyor(?:lar)?|ediyor(?:lar)?)|lakap takiyor(?:lar)?|dislaniyorum|disliyorlar)(?: ne yap\\w*)?" to
            "Bu çok can sıkıcı ve senin suçun değil. Cevap yetiştirmeye çalışma, oradan uzaklaş ve yanında bir arkadaşın olsun. Ne zaman, kim, ne yaptı, kısaca yaz; mesaj geldiyse ekran görüntüsünü sakla. Sonra rehber öğretmenine ve ailene anlat: söylemek ispiyonculuk değil. İstersen bana neler olduğunu yaz.",
        "(?:(?:internette(?:n)? |tanimadigim |biri(?:si)? |benden |bana |bir kisi |surekli )+(?:fotograf|resim|adres(?:imi)?|kamera|gorsel)(?:imi|ini)? (?:istiyor|atmami istiyor|acmami istiyor)|(?:internette )?tanimadigim (?:biri(?:si)?|bir kisi|kisiler) (?:bana |surekli )*(?:mesaj atiyor|yaziyor|mesaj atti|yazdi))(?: ne yap\\w*)?" to
            "Tanımadığın birine fotoğraf, adres, okul adı ya da şifre verme ve buluşma. Cevap yazma; ekran görüntüsünü al, engelle ve şikâyet et. Israr ederse, tehdit ederse ya da özel fotoğraf isterse utanma, hemen ailene söyle: suç onun. Acil durumda 112'yi ara.",
        "(?:\\w+ )?hesabim (?:calindi|ele gecirildi|hacklendi)(?: ne yap\\w*)?" to
            "Hemen giriş ekranındaki \"Şifremi unuttum\" yolunu dene ve e-postana gelen \"bu sen değilsen\" bağlantısına bak. E-posta şifreni de değiştir, iki adımlı doğrulamayı aç. Arkadaşlarına hesabından gelen mesajlara inanmamalarını söyle. \"Hesabını kurtarırım\" diye para isteyenlere kanma.",
        "(?:(?!wifi|wi |ders|not)\\w+ )?sifremi unuttum(?: ne yap\\w*)?" to "Giriş ekranındaki \"Şifremi unuttum\" yazısına dokun; e-postana ya da telefonuna gelen kodla yeni şifre koyarsın. Yenisini bir kâğıda yaz ve güvenli bir yerde sakla. Ben şifreleri tutmam.",
        "(?:benim )?(?:telefonum|telefonumu) (?:calindi|caldilar|kayboldu|kaybettim)(?: ne yap\\w*)?" to
            "Önce başka bir cihazdan google.com/android/find adresine Google hesabınla gir: telefonu çaldırabilir, kilitleyebilir ya da silebilirsin. Sonra operatörünü arayıp hattını kapattır, şifrelerini değiştir. Çalındıysa ailenle karakola gidin; telefonun IMEI numarası kutusunun üstünde yazar.",
        "kar tatili (?:var mi|olacak mi|oldu mu)|(?:yarin |bugun )?okullar tatil mi" to "Kar tatilini valilik duyurur. En doğrusu valiliğin kendi sayfasına bakmak; \"son dakika kar tatili ara\" dersen internette arama açarım.",
        "(?:normal )?(?:nabiz|kalp atisi)(?: dakikada)? (?:kac olmali|kac atar|kac(?:tir)?|normali kac)(?: .*)?|kalp dakikada kac (?:kez |kere )?atar" to "Dinlenirken ergen ve yetişkinde dakikada 60-100 atım olağandır; düzenli spor yapanlarda daha düşük olabilir. Ölçmek için bileğindeki nabzı 30 saniye say, 2 ile çarp.",
        "sivilce(?:ler|lerim)? nasil gecer|sivilcelerim (?:var|cikti|gecmiyor)(?: ne yap\\w*)?" to "Yüzünü günde iki kez yumuşak bir temizleyiciyle yıka, sıkma ve kurcalama; iz bırakır. \"Komedojenik değil\" yazan ürünleri seç. Birkaç ayda geçmezse ya da acıyan büyük sivilceler varsa cildiye doktoru işe yarar tedavi verir.",
        "(?:nasil )?kilo ver(?:mek istiyorum|irim|ebilirim|meliyim)(?: nasil)?|zayiflamak istiyorum|diyet (?:yapmak istiyorum|listesi (?:ver|yap)\\w*)|nasil (?:kilo veririm|zayiflarim)" to
            "Büyüme çağında öğün atlamak ve sıkı diyet zarar verir, o yüzden sana diyet listesi vermem. Şekerli içecek yerine su, her öğünde sebze ve protein, her gün 1 saat hareket iyi bir başlangıç. Kilon seni düşündürüyorsa aile hekimine ya da diyetisyene git; bedenin sana uygun mu, en doğru onlar söyler.",
        "gunde kac adim(?: atmaliyim| atilmali| atmak gerekir)?|gunde ne kadar (?:spor|egzersiz|hareket) (?:yapmaliyim|yapilmali|gerekir)" to "5-17 yaş için Dünya Sağlık Örgütü günde ortalama en az 60 dakika hareket öneriyor. 10 bin adım yaygın bir hedef ama şart değil; dünden biraz fazla yürümek de iyidir.",
        "(?:bugun |sabah |ogle |aksam |bu aksam |kahvaltida |ogle(?:n|ye) |acim |aciktim )*(?:ne (?:yesem|yiyeyim|yemeliyim|yapsam yemeye|atistirsam)|acim|aciktim|cok aciktim|cok acim)(?: (?:ki|acaba|sence))?" to
            "Kolay fikirler: peynirli yumurta ve domates, tost ve ayran, yoğurtlu makarna, mercimek çorbası, ton balıklı ya da peynirli salata, meyveli yoğurt. Elindeki malzemeyi söylersen ona göre düşünürüm.",
        "sunum(?:u|um)?(?:u)? nasil (?:yapilir|hazirlanir|yaparim|hazirlarim|yapmaliyim)|iyi (?:bir )?sunum nasil .*" to "1) Tek cümleyle ana fikrini yaz. 2) Üç başlığa böl. 3) Her slaytta az yazı, bir görsel. 4) İlk cümleni ezberle, gerisini anlat; slayttan okuma. 5) Ayna karşısında ya da birine iki kez dene, süreyi tut. 6) Sonunda bir cümlelik özet yap.",
        "(?:yarin |bugun |okulda )*sunumum var(?: (?:cok )?(?:heyecanliyim|korkuyorum|geriliyorum))?|(?:sunum|topluluk onunde konusma)\\w* (?:heyecani|korkusu)\\w*(?: .*)?" to "Heyecan normal, hazır olduğunu da gösterir. Başlamadan önce dört saniye nefes al, altı saniyede ver, üç kez tekrarla. İlk cümleni ezbere bil, sınıfta tanıdık bir yüze bak, yavaş konuş. İstersen konunu söyle, girişini birlikte yazalım.",
        "(?:benim )?odevimi (?:yap|yapar misin|yapabilir misin|yapsana)" to "Olur, birlikte yapalım. Soruyu yaz ya da resim düğmesinden fotoğrafını göster.",
        "(?:telefonsuz nasil calisirim|telefon(?:a)? bagimli\\w*(?: .*)?|telefonu birakamiyorum|cok (?:fazla )?telefona bakiyorum(?: .*)?)" to "Çalışırken telefonu başka odaya koy; yalnız ters çevirmek yetmiyor. 25 dakika çalış, 5 dakika bak. Bildirimleri kapat, yatmadan bir saat önce bırak. Ayarlar'daki ekran süresi bölümünden uygulamalara sınır koyabilirsin.",
        "hizli (?:okuma|okumak)(?: nasil .*)?|nasil (?:daha )?hizli okurum" to "Parmağını ya da kalemi satırın altında gezdir, geri dönme. İçinden seslendirmeyi azalt, sözcükleri ikili üçlü gruplar hâlinde gör. Her gün 15 dakika süre tutarak oku; anladığını bir cümleyle anlatamıyorsan yavaşla.",
        "(?:ezber nasil yapilir|nasil ezberlerim|(?:daha )?kolay ezberleme\\w*(?: .*)?)" to "Küçük parçalara böl, kapatıp kendine sor, yanlışını düzelt. Aynı gün, ertesi gün, üç gün sonra ve bir hafta sonra tekrar et. Yatmadan önce bir kez daha bak. Benimle de çalışabilirsin: \"Kart ekle: Malazgirt = 1071\".",
        "matematik nasil calis(?:ilir|irim|maliyim)" to "Önce konunun iki üç çözümlü örneğini kapatıp kendin çöz. Sonra kolaydan zora soru çöz; yanlışlarını ayrı deftere nedeniyle yaz ve üç gün sonra yeniden çöz. Az ama her gün çalışmak, haftada bir uzun çalışmaktan iyidir.",
    ).map { (k, v) -> Regex(k) to v }
}
