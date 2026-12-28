package com.tini.ai

/** Kitap ve film önerisi, gaz verme, kararsız kalınca seçme, yabancı dilde kalıp sözler, sınavların soru sayısı. */
internal object Oneri {
    /** [okunan]: listesinde olan kitaplar bir daha önerilmez. */
    fun bil(t: String, okunan: List<String>, sec: (Int) -> Int): String? {
        if (t.split(' ').size > 12) return null
        return kitapFilm(t, okunan, sec) ?: eglencelik(t, sec) ?: gaz(t, sec) ?: secim(t, sec) ?: HazirSoz.bil(t, sec) ?: kalip(t) ?: ingilizceKalip(t) ?: sinav(t)
    }

    private const val ONER = "(?:oner\\w*|onerir|onerisi(?: (?:ver|yap)\\w*)?|onerileri|tavsiye(?: (?:et|ver)\\w*)?|soyle\\w*)(?: (?:misin|bana))?"

    private fun kitapFilm(t: String, okunan: List<String>, sec: (Int) -> Int): String? {
        val m = Regex("(?:bana |bir |guzel |iyi |baska |(?:okuyacak|okumalik|izleyecek|izlemelik) )*(?:bir )?(kitap|roman|film)(?:ler)? $ONER|(?:hangi|ne) (kitabi|filmi) (?:okusam|okuyayim|izlesem|izleyeyim|okumaliyim|izlemeliyim)").matchEntire(t) ?: return null
        val film = "film" in m.groupValues[1] + m.groupValues[2]
        val bitti = okunan.map(::sade)
        val l = (if (film) FILM else KITAP).filter { sade(it.substringBefore(" (")) !in bitti }.ifEmpty { return "Bildiklerimin hepsini bitirmişsin!" }
        val bas = sec(l.size)
        val uc = List(minOf(3, l.size)) { l[(bas + it * 5) % l.size] }.distinct()
        return "Şunlara bak: ${uc.joinToString("; ")}." + if (film) "" else " Bitirince \"... kitabını bitirdim\" de, listene yazayım."
    }

    /** Dizi, oyun, müzik. Şarkıcı adı değil tür söylenir: zevk kişiye göredir, YouTube'da açılması kolaydır. */
    private fun eglencelik(t: String, sec: (Int) -> Int): String? {
        val ne = Regex("(?:bana |bir |guzel |iyi |baska |(?:izleyecek|izlemelik|oynayacak|dinleyecek|dinlemelik|telefon(?:da|a)?|mobil) )*(?:bir )?(dizi|oyun|muzik|sarki)(?:ler)? $ONER|(?:hangi|ne) (diziyi|oyunu|muzigi|sarkiyi) (?:izlesem|izleyeyim|oynasam|oynayayim|dinlesem|dinleyeyim)|ne (dinlesem|oynasam|oynayayim|dinleyeyim)").matchEntire(t)?.groupValues?.drop(1)?.first { it.isNotEmpty() } ?: return null
        val l = if (ne.startsWith("dizi")) DIZI else if (ne.startsWith("oy")) OYUN else MUZIK
        val bas = sec(l.size)
        return when (l) {
            MUZIK -> l[bas]
            else -> "Şunlara bak: ${List(3) { l[(bas + it * 5) % l.size] }.distinct().joinToString("; ")}." + if (l === OYUN) " Benimle de oynayabilirsin: \"XOX oynayalım\" ya da \"adam asmaca\" de." else " Yaş sınırına bakmayı unutma."
        }
    }

    private fun gaz(t: String, sec: (Int) -> Int): String? =
        if (Regex("(?:(?:kanka|hadi|tini|biraz|bana|beni) )*(?:motive et\\w*|motivasyon(?: (?:ver|konusmasi yap)\\w*)?|gaz ver\\w*|moral ver\\w*|cesaret ver\\w*|(?:ders )?calismak istemiyorum|(?:hic )?ders calisasim (?:yok|gelmiyor)|calisamiyorum|odaklanamiyorum)(?: (?:beni|bana|misin|hic))*").matches(t)) GAZ[sec(GAZ.size)] else null

    /** "Pizza mı burger mi", "karar veremiyorum mavi mi yeşil mi". */
    private fun secim(t: String, sec: (Int) -> Int): String? {
        val m = Regex("(?:karar veremiyorum|kararsizim|kararsiz kaldim|sen sec|sence hangisi) (.{2,25}?) (?:mi|mu)(?: yoksa)? (.{2,25}?) (?:mi|mu)(?: (?:sence|sec\\w*))?|(.{2,25}?) (?:mi|mu) (.{2,25}?) (?:mi|mu) (?:sen sec|karar veremiyorum|kararsizim|kararsiz kaldim)").matchEntire(t) ?: return null
        val g = m.groupValues.drop(1).filter { it.isNotEmpty() }
        if (g.any { Regex("\\b(?:intihar|olmek|kesmek|sigara|icki|alkol|hap|ilac)\\b").containsMatchIn(it) }) return null
        return "Ben ${if (sec(2) == 0) "ilkini" else "ikincisini"} seçtim! İçinden \"keşke öteki olsaydı\" dediysen, demek ki ötekini istiyormuşsun."
    }

    /** "Almanca merhaba nasıl denir", "Fransızca günaydın", "ispanyolca seni seviyorum ne demek". */
    private fun kalip(t: String): String? {
        val m = Regex("(${DILLER.joinToString("|") { sade(it) }})(?:da|de)? (.+?)(?: (?:nasil (?:denir|soylenir|yazilir|derim)|ne demek|ne|nedir|de|soyle))?").matchEntire(t)
            ?: Regex("(.+?) (${DILLER.joinToString("|") { sade(it) }})(?:si|da|de)?(?: (?:nasil (?:denir|soylenir|yazilir|derim)|ne demek|ne|nedir))?").matchEntire(t)?.let { return cevir(it.groupValues[2], it.groupValues[1].replace(Regex(" (?:nin|nun|in|un)$"), "")) } ?: return null
        return cevir(m.groupValues[1], m.groupValues[2])
    }

    private fun cevir(dil: String, soz: String): String? {
        val i = DILLER.indexOfFirst { sade(it) == dil }
        val satir = KALIP.firstOrNull { (k, _) -> soz.trim() in k } ?: return null
        val c = satir.second.getOrNull(i)?.takeIf { it != "-" } ?: return null
        return "${DILLER[i]}: $c"
    }

    /** "How are you ne demek": sözün Türkçesi. */
    private fun ingilizceKalip(t: String): String? {
        val m = Regex("(?:ingilizce )?([a-z ]{2,40}?) (?:ne demek(?:tir)?|turkcesi(?: ne)?|ne anlama gel\\w*|anlami(?: ne)?)").matchEntire(t) ?: return null
        val soz = m.groupValues[1].trim()
        return INGILIZCE[soz]?.let { "Türkçesi: $it" }
    }

    private val INGILIZCE = """
        how are you=Nasılsın?
        i love you=Seni seviyorum.
        thank you,thanks=Teşekkür ederim.
        you are welcome,you re welcome=Rica ederim.
        good morning=Günaydın.
        good night=İyi geceler (yatarken söylenir).
        good evening=İyi akşamlar.
        good afternoon=İyi günler, tünaydın.
        good luck=Bol şans.
        see you,see you later=Görüşürüz.
        what s your name,what is your name=Adın ne?
        nice to meet you=Tanıştığımıza memnun oldum.
        how old are you=Kaç yaşındasın?
        where are you from=Nerelisin?
        what s up,whats up,sup=Ne haber? (arkadaşça)
        i m fine,i am fine=İyiyim.
        i miss you,miss you=Seni özledim.
        i don t know,idk=Bilmiyorum.
        i don t understand=Anlamıyorum.
        excuse me=Affedersiniz, bakar mısınız?
        i m sorry,i am sorry=Özür dilerim.
        never mind,nevermind=Boş ver, önemi yok.
        of course=Elbette.
        take care=Kendine iyi bak.
        happy birthday=Doğum günün kutlu olsun.
        let s go=Hadi gidelim.
        come on=Hadi ama! (yüreklendirirken ya da sitem ederken)
        shut up=Kapa çeneni; kaba bir sözdür.
        by the way,btw=Bu arada, aklıma gelmişken.
        as soon as possible,asap=En kısa zamanda.
        lol=Çok güldüm (laughing out loud).
        omg=Aman Tanrım! (oh my God)
        brb=Hemen dönerim (be right back).
        afk=Klavye başında değil, uzakta (away from keyboard); oyunlarda kullanılır.
        gg=İyi oyundu (good game); maç bitince yazılır.
        noob=Acemi; oyunlarda küçümsemek için söylenir.
        crush=Hoşlanılan kişi.
        cringe=Utandırıcı, yapmacık bulunan şey.
        trust me=Bana güven.
        well done=Aferin, iyi iş.
        good job=İyi iş çıkardın.
        no problem=Sorun değil.
        what do you mean=Ne demek istiyorsun?
        can you help me=Bana yardım eder misin?
        i m hungry=Karnım aç.
        i m tired=Yorgunum.
        have a nice day=İyi günler dilerim.
        break a leg=Bol şans! Söz olarak "bacağını kır" ama sahneye çıkacaklara şans dilemek için söylenir.
        piece of cake=Çocuk oyuncağı, çok kolay iş.
        it s raining cats and dogs,raining cats and dogs=Bardaktan boşanırcasına yağıyor.
        once upon a time=Bir varmış bir yokmuş.
    """.trimIndent().lines().flatMap { s -> s.substringBefore('=').split(',').map { it to s.substringAfter('=') } }.toMap()

    private fun sinav(t: String): String? = SINAV.firstOrNull { it.first.matches(t) }?.second

    private val DILLER = listOf("İngilizce", "Almanca", "Fransızca", "İspanyolca", "İtalyanca", "Rusça", "Japonca", "Korece", "Arapça")

    /** Sırası [DILLER] ile aynı; Latin harfi kullanmayan dillerde okunuş yazılır. */
    private val KALIP = """
        merhaba,selam=Hello|Hallo|Bonjour|Hola|Ciao|Zdravstvuyte (arkadaşına: Privet)|Konnichiwa|Annyeonghaseyo|Merhaba (Marhaban)
        gunaydin=Good morning|Guten Morgen|Bonjour|Buenos días|Buongiorno|Dobroye utro|Ohayou gozaimasu|-|Sabah al-khayr
        iyi geceler=Good night|Gute Nacht|Bonne nuit|Buenas noches|Buonanotte|Spokoynoy nochi|Oyasuminasai|-|-
        iyi aksamlar=Good evening|Guten Abend|Bonsoir|Buenas tardes, hava karardıysa Buenas noches|Buonasera|Dobryy vecher|Konbanwa|-|Masa al-khayr
        tesekkurler,tesekkur ederim,sag ol,sagol=Thank you|Danke|Merci|Gracias|Grazie|Spasibo|Arigatou gozaimasu|Gamsahamnida|Shukran
        lutfen=Please|Bitte|S'il vous plaît|Por favor|Per favore|Pozhaluysta|Onegaishimasu|-|Min fadlak
        evet=Yes|Ja|Oui|Sí|Sì|Da|Hai|Ne|Na'am
        hayir=No|Nein|Non|No|No|Nyet|Iie|Aniyo|La
        ozur dilerim,pardon=I'm sorry|Entschuldigung|Pardon ya da Je suis désolé|Lo siento|Mi dispiace|Izvinite|Sumimasen ya da Gomen nasai|Joesonghamnida|Asif
        hosca kal,gorusuruz,gule gule=Goodbye, arkadaşına See you|Auf Wiedersehen, arkadaşına Tschüss|Au revoir|Adiós ya da Hasta luego|Arrivederci, arkadaşına Ciao|Do svidaniya, arkadaşına Poka|Sayounara, arkadaşına Mata ne|Annyeonghi gaseyo|Ma'a as-salama
        seni seviyorum=I love you|Ich liebe dich|Je t'aime|Te quiero ya da Te amo|Ti amo; aileye ve arkadaşa Ti voglio bene|Ya tebya lyublyu|Aishiteru ya da Suki desu|Saranghae|Uhibbuk
        nasilsin=How are you?|Wie geht es dir?|Comment ça va ?|¿Cómo estás?|Come stai?|Kak dela?|Ogenki desu ka?|-|Kayfa halak?
        benim adim,adim,benim adim deniz,adim deniz=My name is ...|Ich heiße ...|Je m'appelle ...|Me llamo ...|Mi chiamo ...|Menya zovut ...|Watashi wa ... desu|-|Ismi ...
        adin ne,senin adin ne=What's your name?|Wie heißt du?|Comment tu t'appelles ?|¿Cómo te llamas?|Come ti chiami?|Kak tebya zovut?|Onamae wa nan desu ka?|-|Ma ismuk?
        dogum gunun kutlu olsun,iyi ki dogdun=Happy birthday|Alles Gute zum Geburtstag|Joyeux anniversaire|Feliz cumpleaños|Buon compleanno|S dnyom rozhdeniya|Otanjoubi omedetou|Saengil chukahae|-
        afiyet olsun=Enjoy your meal|Guten Appetit|Bon appétit|Buen provecho|Buon appetito|Priyatnogo appetita|-|-|-
        mutlu yillar,yeni yilin kutlu olsun=Happy New Year|Frohes neues Jahr|Bonne année|Feliz año nuevo|Buon anno|S Novym godom|Akemashite omedetou|-|-
        anlamiyorum,anlamadim=I don't understand|Ich verstehe nicht|Je ne comprends pas|No entiendo|Non capisco|Ya ne ponimayu|Wakarimasen|-|La afham
        iyi sanslar=Good luck|Viel Glück|Bonne chance|Buena suerte|Buona fortuna|Udachi|Ganbatte|-|-
    """.trimIndent().lines().map { it.substringBefore('=').split(',') to it.substringAfter('=').split('|') }

    private val SINAV = listOf(
        "tyt(?: ?(?:de|da))? (?:kac soru\\w*|soru (?:sayisi|dagilimi))(?: .*)?" to "2026'da TYT'de 120 soru, 165 dakika vardı: Türkçe 40, sosyal bilimler 20, temel matematik 40, fen bilimleri 20. 2027'ninki ÖSYM kılavuzunda kesinleşir.",
        "ayt(?: ?(?:de|da))? (?:kac soru\\w*|soru (?:sayisi|dagilimi))(?: .*)?" to "2026'da AYT'de 160 soru, 180 dakika vardı: edebiyat-sosyal bilimler 1, sosyal bilimler 2, matematik ve fen bilimleri testlerinin her birinde 40. 2027'ninki ÖSYM kılavuzunda kesinleşir.",
        "lgs(?: ?(?:de|da))? (?:kac soru\\w*|soru (?:sayisi|dagilimi))(?: .*)?" to "2026'da LGS'de 90 soru vardı: sözel bölümde 50 (Türkçe 20, inkılap 10, din 10, yabancı dil 10), sayısal bölümde 40 (matematik 20, fen 20).",
        "(?:tyt|ayt|yks|lgs)(?: ?(?:de|da))? (?:kac yanlis|yanlislar)\\w* (?:bir |1 )?(?:kac )?dogru\\w*(?: .*)?" to "YKS'de 4 yanlış, LGS'de 3 yanlış bir doğruyu götürür.",
    ).map { (k, v) -> Regex(k) to v }

    private val GAZ = listOf(
        "Yalnız beş dakika başla. Zor olan başlamak; beş dakika sonra bırakmak istersen bırak. \"5 dakika ders çalışacağım\" de, süreyi tutayım.",
        "Bugün hepsini bitirmen gerekmiyor, dünden bir adım ileride olman yeter. En kolay sorudan başla.",
        "Zorlanman, öğreniyor olduğunu gösterir. Kolay gelen şey zaten bildiğindir. Hadi bir soru daha!",
        "Telefonu ters çevir, masanı topla, bir bardak su al. 25 dakika sonra kendine teşekkür edeceksin. \"Pomodoro başlat\" de, ben beklerim.",
        "Şimdiye kadar kaç zor günü atlattın, hatırla. Bunu da yaparsın, ben de yanındayım!",
        "Mükemmel yapmaya çalışma, yalnız yap. Yarım yapılmış iş, hiç başlanmamış işten iyidir.",
        "Büyük işi üçe böl, şimdi yalnız ilk parçaya bak. Bitince bana söyle, birlikte sevinelim.",
    )
    private val KITAP = listOf(
        "Küçük Prens (Antoine de Saint-Exupéry)", "Simyacı (Paulo Coelho)", "Şeker Portakalı (José Mauro de Vasconcelos)", "Hayvan Çiftliği (George Orwell)", "Kürk Mantolu Madonna (Sabahattin Ali)", "Kuyucaklı Yusuf (Sabahattin Ali)",
        "İnce Memed (Yaşar Kemal)", "Hobbit (J.R.R. Tolkien)", "Harry Potter ve Felsefe Taşı (J.K. Rowling)", "Kızıl Dosya (Arthur Conan Doyle)", "Denizler Altında Yirmi Bin Fersah (Jules Verne)", "Fareler ve İnsanlar (John Steinbeck)",
        "Martı Jonathan Livingston (Richard Bach)", "Define Adası (Robert Louis Stevenson)", "Dokuzuncu Hariciye Koğuşu (Peyami Safa)", "Beyaz Diş (Jack London)", "Momo (Michael Ende)", "Otostopçunun Galaksi Rehberi (Douglas Adams)",
        "Saatleri Ayarlama Enstitüsü (Ahmet Hamdi Tanpınar)", "1984 (George Orwell)", "On Kişiydiler (Agatha Christie)", "Çalıkuşu (Reşat Nuri Güntekin)",
    )
    private val FILM = listOf(
        "Ters Yüz (2015)", "Yukarı Bak (2009)", "Ruhların Kaçışı (2001)", "Örümcek-Adam: Örümcek Evreninde (2018)", "Geleceğe Dönüş (1985)", "Yıldızlararası (2014)", "Babam ve Oğlum (2005)", "Hababam Sınıfı (1975)",
        "Neşeli Günler (1978)", "Selvi Boylum Al Yazmalım (1977)", "VOL·İ (2008)", "Koko (2017)", "Truman Show (1998)", "Yüzüklerin Efendisi: Yüzük Kardeşliği (2001)", "Umudunu Kaybetme (2006)", "Akıl Oyunları (2001)", "Ejderhanı Nasıl Eğitirsin (2010)",
    )

    private val DIZI = listOf(
        "Avatar: Son Hava Bükücü (2005)", "Esrarengiz Kasaba (2012)", "Seksenler (2012)", "Sherlock (2010)", "Merlin (2008)", "Avrupa Yakası (2004)", "Young Sheldon (2017)", "Bizim Gezegen belgeseli (2019)", "Cosmos belgeseli (2014)", "Doctor Who (2005)", "Rafadan Tayfa (2014)",
    )
    private val OYUN = listOf("satranç", "Minecraft", "2048", "Geometry Dash", "sudoku", "Stardew Valley", "Monument Valley", "mangala", "Mini Metro", "Brawl Stars", "Tetris")
    private val MUZIK = listOf(
        "Ders çalışırken sözsüz müzik iyi gider: lofi, piyano ya da film müziği. \"YouTube'da lofi aç\" dersen açarım.",
        "Moral için hareketli Türkçe pop ya da Anadolu rock dene. \"YouTube'da Anadolu rock aç\" dersen açarım.",
        "Yatmadan önce sakin bir şey: ney, piyano ya da yağmur sesi. \"YouTube'da yağmur sesi aç\" dersen açarım.",
    )
}
