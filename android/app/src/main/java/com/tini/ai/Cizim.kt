package com.tini.ai

/** Çizim isteğini sözden tanır. Buradaki [t]ler [sade] ve [Sayilar.rakamla]dan geçmiş sözdür. */
object Cizim {
    /** KONULU: "uzayda bir kedi çiz". KONUSUZ: "resim çizer misin"; ne çizileceği sorulur. */
    enum class Istek { KONULU, KONUSUZ }

    private const val CIZ = "ciz(?:sene|sen|elim|in|iver|er mis\\w+|ebilir mis\\w+|men\\w* ist\\w+)?"
    private const val YAP = "(?:yap(?:sana|iver|ar mis\\w+|abilir mis\\w+)?|tasarla\\w*|olustur\\w*|uret\\w*|hazirla\\w*)(?: mis\\w+)?"
    private const val RESIM = "(?:resi?m(?!en|li)\\w*|gorsel\\w*|cizim\\w*|logo\\w*|afis\\w*|poster\\w*|illustrasyon\\w*|karikatur\\w*|avatar\\w*)"
    private val ISTEK = Regex("\\b$CIZ\\b|\\b$RESIM(?: \\w+){0,2} (?:$YAP|ist(?:iyorum|erim))\\b|\\bduvar kagidi\\b.* $YAP\\b")
    /** Söz çizmekle bitiyorsa içindeki "kapatan", "çalan", "hava" bir iş değil, resmin konusudur. */
    private val CIZLE_BITER = Regex("\\b$CIZ(?: bana| bize| ya| olur mu)?$")
    private val YAPLA_BITER = Regex("\\b(?:$YAP|ist(?:iyorum|erim))(?: bana| bize)?$")

    private val DEGIL = Regex(
        "\\b(?:bunu|sunu|onu|cizdigi\\w*|foto\\w*)\\b.*\\bduvar kagidi\\b|\\b(?:nasil|klasor\\w*|dosya\\w*|goster\\w*|indir\\w*|sil|gonder\\w*|ders\\w*|slogan\\w*|metin|metni)\\b|\\b(?:altini|ustunu) ciz",
    )
    /** "Duvar kağıdını deniz.jpg yap": resim zaten var. */
    private val VAR_OLAN = Regex("\\.(?:jpe?g|png|webp|svg)\\b|\\bresmi(?:ni)? duvar kagidi\\b|\\bduvar kagid(?:in|im)\\w+")
    private val IS = Regex("\\b(?:ac|acar|acsana|kapat\\w*|oynat\\w*|durdur\\w*|cal|bul|bulsana|ara|arar|arasana|yukselt|kis|getir|hava|derece|bos yer|fikra)\\b")
    private val SORU = Regex("\\b(?:neden|niye|nicin|kac\\w*|hangi\\w*|hesapla\\w*|acikla\\w*|coz\\w*|fark\\w*|yoksa|gerek\\w*|zor mu|kolay mi)\\b")
    private val KONUSUZ = Regex(
        "\\b(?:tini|sen|bana|bize|bir|bi|1|sey|seyler|de|da|resi?m\\w*|gorsel\\w*|cizim\\w*|lutfen|hadi|haydi|tekrar|yeniden|daha|yine|baska|onu|bunu|sunu|duvar kagidi|guzel|tane|ya|simdi|istersen|olur|mu)\\b",
    )
    private val FIIL = Regex("\\b(?:ciz|yap|tasarla|olustur|uret|hazirla|isti|iste)\\w*(?: mis\\w+)?")
    private val YETENEK = Regex("(?:sen )?(?:ne|neler|resim|cizim)? ?(?:ciz|yap)(?:ebili|abili)(?:rsin|yor musun|r misin)|(?:sen )?resim (?:ciziyor|cizmeyi biliyor|yapmayi biliyor) (?:musun|misin)")

    fun istek(t: String): Istek? {
        if (YETENEK.matches(t) && ("ciz" in t || "resim" in t)) return Istek.KONUSUZ
        if (!ISTEK.containsMatchIn(t) || DEGIL.containsMatchIn(t)) return null
        val cizle = CIZLE_BITER.containsMatchIn(t)
        if (!cizle && (SORU.containsMatchIn(t) || IS.containsMatchIn(t) && !YAPLA_BITER.containsMatchIn(t))) return null
        if (VAR_OLAN.containsMatchIn(t) && !Regex("\\bciz(?!di)").containsMatchIn(t)) return null
        val konu = FIIL.replace(KONUSUZ.replace(t, " "), " ")
        return if (Regex("\\w{2}").containsMatchIn(konu)) Istek.KONULU else if (Regex("\\bduvar kagidi\\b").containsMatchIn(t)) null else Istek.KONUSUZ
    }

    /** Sözden "çiz" çıkarılır, ne çizileceği kalır; yoksa zihin resmin içine bir de "çizim" koyuyor. */
    fun konusu(soz: String): String = CIZ_SOZU.replace(soz, "").trim(' ', ',', '.', '!', '?').ifEmpty { soz }
    private val CIZ_SOZU = Regex(" ?(?<!\\p{L})[çÇ][iİ]z(?:sene|sen|elim|in|iver|er m[iİ]s\\p{L}+|ebilir m[iİ]s\\p{L}+|men\\p{L}* ist\\p{L}+)?(?!\\p{L})", RegexOption.IGNORE_CASE)

    // --- çizilen resimden hemen sonra ---
    private const val YAPSIN = "olsun|taksin|giysin|tutsun|dursun|otursun|baksin|gulsun|gulumsesin|ucsun|binsin|uyusun|kossun|ziplasin|yuzsun|yesin|icsin|yatsin|oynasin|sarilsin|aglasin|kalksin|insin|ciksin|gitsin|gelsin|tasisin|surusun|" +
        "okusun|yurusun|parlasin|yagsin|batsin|dogsun|essin|yansin|acsin|kaplasin|dans etsin"
    private const val NITELIK = "(?:mavi|kirmizi|sari|yesil|mor|pembe|turuncu|siyah|beyaz|gri|kahverengi|lacivert|renkli|renksiz|buyuk|kucuk|uzun|kisa|gece|gunduz|karli|yagmurlu|komik|sirin|korkunc|gercekci|parlak|karanlik|aydinlik|yakin|uzak)\\w*"
    private const val YAP_CIZ = "(?:yap|ciz)(?:sana|sene|iver|ar misin|er misin|abilir misin|ebilir misin)?"
    /** Renk ve sıfat ancak hemen "yap"ın önündeyse değişikliktir: "kediyi mavi yap"; "kırmızı araba yap" yeni bir resimdir. */
    private val DEGISTIR = Regex(
        "\\b(?:(?:$YAPSIN)|begenmedim|(?:yeniden|tekrar|(?:bir|1|bi) daha) (?:yap|ciz|dene)\\w*|baska (?:(?:bir|1|bi) )?(?:tane|tur\\w*|sekilde)|" +
            "(?:ekle|boya|renklendir)(?:sene|sana|r misin|yebilir misin|yabilir misin|yelim|yalim|yiver)?|(?:cikar|kaldir)(?:sana|ir misin|abilir misin|iver)?|" +
            "(?:yanina|arkasina|onune|ustune|uzerine|altina|basina|eline|icine|arka plana)\\b.*\\b(?:koy|yap|ciz)\\w*|(?:reng\\w+|arka plan\\w*|tarz\\w*)\\b.*\\b(?:degistir|yap)\\w*|" +
            "(?:$NITELIK(?: renk\\w*| ton\\w*)?|daha \\w+|\\w+ (?:(?:bir|1|bi) )?sekilde) $YAP_CIZ|\\w+[iu] (?:(?!$RESIM)\\w+ ){1,3}yap(?:sana|iver|ar misin|abilir misin)?$)\\b",
    )
    private val DEGISTIR_DEGIL = Regex(
        "\\b(?:alarm|hatirlat|sayac|zamanlayici|takvim|liste|not|ses|muzi|sarki|tema|telefon|uygulama|rehber|mesaj|kutlu|hayirli|sag ol|gecmis olsun|afiyet|kolay gelsin|razi|canin|ad(?:i|in|im)\\b|(?:oyle|boyle) olsun|saat \\d)|^olsun(?: \\w+)?$|\\bmi(?:sin)?$",
    )
    private val AYNI = Regex("\\b(?:ayni\\w*|bu|o|onu|bunu|sunu|onun|bunun)\\b")

    /** Tini az önce bir resim çizdiyse: "şapka taksın", "arka plan mavi olsun", "yeniden çiz". */
    fun degisiklikMi(t: String): Boolean =
        DEGISTIR.containsMatchIn(t) && !DEGISTIR_DEGIL.containsMatchIn(t.replace(Regex("(?:ar|er|ir|abilir|ebilir|yebilir) misin$"), "")) && !DEGIL.containsMatchIn(t) && !VAR_OLAN.containsMatchIn(t) &&
            (CIZLE_BITER.containsMatchIn(t) || !IS.containsMatchIn(t) && !SORU.containsMatchIn(t))

    /** Hiçbir şey değişmeden bir daha mı denensin: "beğenmedim, yeniden çiz". */
    fun yenidenMi(soz: String): Boolean {
        val t = sade(soz)
        return YENIDEN.containsMatchIn(t) && !Regex("\\w{2}").containsMatchIn(FIIL.replace(KONUSUZ.replace(YENIDEN.replace(t, " "), " "), " "))
    }
    private val YENIDEN = Regex("\\b(?:begenmedim|olmadi|olmamis|yeniden|tekrar|(?:bir|bi) daha|baska (?:bir )?(?:tane|turlu)|yeni|hic|pek|dene\\w*)\\b")

    /** Çizim isteği az önceki resme mi dayanıyor: "aynı kediyi denizde çiz". */
    fun ayniMi(t: String): Boolean = AYNI.containsMatchIn(t) || degisiklikMi(t)

    /** Tini'yi çocuklar da kullanır. Söz de, zihnin yazdığı İngilizce tarif de buradan geçer. */
    fun uygunsuz(metin: String): Boolean = UYGUNSUZ.containsMatchIn(sade(metin))
    private val UYGUNSUZ = Regex(
        "\\b(?:ciplak\\w*(?! (?:agac|dal|ayak|dag|tepe|kaya))|seks\\w*|sex\\w*|porno?\\w*|eroti\\w*|cinsel\\w*|sehvet\\w*|fahise\\w*|nude\\w*|naked|topless|nsfw|lingerie|genital\\w*)\\b",
    )

    /** Küçük zihnin yanlış çevirdiği adların doğrusu ("kaz" için "siyah at" diyordu); sözde geçiyorsa isteğin yanına yazılır. */
    fun ipucu(soz: String): String {
        val t = sade(soz)
        return SOZLUK.filter { it.first.containsMatchIn(t) }.joinToString("; ") { it.second }
    }

    private const val EK = "(?:l[ae]r\\w*|y?[iu]|s[iu]\\w{0,2}|n?[iu]n|[dt][ae]n?|y?l[ae]|l[iu]|[iu]m\\w{0,2})?"
    private val SOZLUK = listOf(
        "kendin(?:i|in) (?:bir )?(?:resmini )?ciz\\w*|senin (?:bir )?resmini|tini (?:yi|nin)" to "Tini (kendin) = a cute small purple creature with big pointed ears",
        // En küçük zihin bunları da bilmiyor: "ejderha" için tavşan, "penguen" için kuş diyordu.
        "mor" to "mor = purple", "ejder(?:ha)?(?:lar\\w*|ler\\w*|si|nin|yi|in|i)?" to "ejderha = dragon", "tavsan\\w*" to "tavşan = rabbit", "tilki\\w*" to "tilki = fox", "kur[td](?:lar\\w*|un?)?" to "kurt = wolf", "bir (?:\\w+ ){0,2}ayi|ayi(?:lar|ci[kg])\\w*|ayiyi" to "ayı = bear",
        "fil(?:ler\\w*|in?)?" to "fil = elephant", "zurafa\\w*" to "zürafa = giraffe", "deve(?:ler\\w*|nin|yi)?(?! ?kus)" to "deve = camel", "koyun(?:lar\\w*|u|la)?(?! *$)" to "koyun = sheep", "keci(?:ler\\w*|nin|yi)?" to "keçi = goat", "ese[kg]\\w*(?! ari)" to "eşek = donkey",
        "horoz\\w*" to "horoz = rooster", "civciv\\w*" to "civciv = yellow baby chick", "sinca[pb]\\w*" to "sincap = squirrel", "kartal\\w*" to "kartal = eagle", "penguen\\w*" to "penguen = penguin", "yunus(?:lar\\w*|un?)?(?! emre)" to "yunus = dolphin", "ahtapot\\w*" to "ahtapot = octopus",
        "ugur boce\\w*" to "uğur böceği = ladybug", "salyangoz\\w*" to "salyangoz = snail", "gul(?:ler\\w*|un?)?" to "gül = rose", "peri(?:ler\\w*|nin|yi)?(?! baca)" to "peri = fairy", "cadi(?:lar\\w*|nin|yi)?" to "cadı = witch",
        "kaplan$EK" to "kaplan = tiger", "tek boynuz\\w*" to "tek boynuzlu at = unicorn", "nergis\\w*" to "nergis = daffodil", "kava[kg]$EK" to "kavak = poplar tree", "ayva$EK" to "ayva = quince",
        "kaz(?:lar\\w*|in|la|li)?" to "kaz = goose", "papatya\\w*" to "papatya = white daisy", "menekse\\w*" to "menekşe = violet flower", "gelinci[kg]\\w*" to "gelincik = red poppy", "cinar\\w*" to "çınar = plane tree",
        "eri[kg]$EK" to "erik = plum", "semaver\\w*" to "semaver = samovar", "korkulu[kg]\\w*" to "korkuluk = scarecrow", "deniz ana\\w*" to "deniz anası = jellyfish", "sirtlan\\w*" to "sırtlan = hyena",
        "porsu[kg]\\w*" to "porsuk = badger", "samur$EK" to "samur = sable", "hindi$EK" to "hindi = wild turkey with a fanned tail", "agackakan\\w*" to "ağaçkakan = woodpecker", "donme dola[pb]\\w*" to "dönme dolap = ferris wheel",
        "deniz ?at[il]\\w*" to "denizatı = seahorse", "istakoz\\w*" to "ıstakoz = lobster", "su aygir\\w*" to "su aygırı = hippopotamus", "vasa[kg]\\w*" to "vaşak = lynx", "kunduz\\w*" to "kunduz = beaver", "leyle[kg]\\w*" to "leylek = stork",
        "hamsi$EK" to "hamsi = anchovy fish", "lufer\\w*" to "lüfer = bluefish", "peygamber ?deve\\w*" to "peygamber devesi = praying mantis", "ney" to "ney = reed flute", "fayton\\w*" to "fayton = horse carriage",
        "yakamoz\\w*" to "yakamoz = sea sparkling with moonlight", "semazen\\w*" to "semazen = whirling dervish in a white robe", "peri baca\\w*" to "peri bacaları = fairy chimneys, tall cone rocks of Cappadocia",
        "van kedi\\w*" to "Van kedisi = white fluffy cat with one blue eye and one amber eye", "kangal\\w*" to "kangal = big tan dog with a black face", "kiz kulesi\\w*" to "Kız Kulesi = small white tower on a tiny island in the sea",
        "galata kulesi\\w*" to "Galata Kulesi = round medieval stone tower with a cone roof", "nasreddin hoca\\w*|nasrettin hoca\\w*" to "Nasreddin Hoca = old man with a white beard and a big white turban riding a donkey",
    ).map { (ad, dogrusu) -> Regex("\\b(?:$ad)\\b") to dogrusu }

    /** "Fark etmez, sen seç" denince. */
    val FIKIRLER = listOf(
        "Bulutların üstünde uçan mor bir ejderha", "Yağmurda şemsiye tutan sarı bir ördek", "Ay'da gitar çalan bir kedi", "Deniz kenarında kırmızı bir deniz feneri",
        "Ormanda kitap okuyan bir tilki", "Karlı dağların önünde renkli bir balon", "Çiçeklerle dolu bir bisiklet", "Denizin dibinde parlayan bir şato",
    )
}
