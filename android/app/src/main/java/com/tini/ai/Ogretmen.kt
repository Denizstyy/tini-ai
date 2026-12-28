package com.tini.ai

/** Tini'nin ezbere bildikleri: başkentler ve sık geçen İngilizce kelimeler. Sorulunca zihni beklemeden söyler, istenirse sınav yapar. */
internal object Ogretmen {
    /** Ülke, başkent. */
    val BASKENTLER = ("Türkiye=Ankara|Almanya=Berlin|Fransa=Paris|İtalya=Roma|İspanya=Madrid|Portekiz=Lizbon|İngiltere=Londra|İrlanda=Dublin|Hollanda=Amsterdam|Belçika=Brüksel|Lüksemburg=Lüksemburg|İsviçre=Bern|" +
        "Avusturya=Viyana|Polonya=Varşova|Çekya=Prag|Slovakya=Bratislava|Macaristan=Budapeşte|Romanya=Bükreş|Bulgaristan=Sofya|Yunanistan=Atina|Arnavutluk=Tiran|Sırbistan=Belgrad|Hırvatistan=Zagreb|Slovenya=Ljubljana|" +
        "Bosna Hersek=Saraybosna|Karadağ=Podgorica|Kosova=Priştine|Kuzey Makedonya=Üsküp|İsveç=Stockholm|Norveç=Oslo|Danimarka=Kopenhag|Finlandiya=Helsinki|İzlanda=Reykjavik|Estonya=Tallinn|Letonya=Riga|Litvanya=Vilnius|" +
        "Rusya=Moskova|Ukrayna=Kiev|Belarus=Minsk|Moldova=Kişinev|Gürcistan=Tiflis|Ermenistan=Erivan|Azerbaycan=Bakü|Kazakistan=Astana|Özbekistan=Taşkent|Türkmenistan=Aşkabat|Kırgızistan=Bişkek|Tacikistan=Duşanbe|" +
        "İran=Tahran|Irak=Bağdat|Suriye=Şam|Lübnan=Beyrut|Ürdün=Amman|Suudi Arabistan=Riyad|Katar=Doha|Kuveyt=Kuveyt|Umman=Maskat|Yemen=Sana|Afganistan=Kabil|Pakistan=İslamabad|Hindistan=Yeni Delhi|Bangladeş=Dakka|" +
        "Nepal=Katmandu|Çin=Pekin|Moğolistan=Ulan Batur|Japonya=Tokyo|Güney Kore=Seul|Kuzey Kore=Pyongyang|Vietnam=Hanoi|Tayland=Bangkok|Malezya=Kuala Lumpur|Filipinler=Manila|Mısır=Kahire|Libya=Trablus|Tunus=Tunus|" +
        "Cezayir=Cezayir|Fas=Rabat|Etiyopya=Addis Ababa|Kenya=Nairobi|Nijerya=Abuja|Senegal=Dakar|Somali=Mogadişu|Sudan=Hartum|Kanada=Ottawa|Meksika=Meksiko|Küba=Havana|Brezilya=Brasilia|Arjantin=Buenos Aires|Şili=Santiago|" +
        "Peru=Lima|Kolombiya=Bogota|Venezuela=Karakas|Uruguay=Montevideo|Avustralya=Canberra|Yeni Zelanda=Wellington").split('|').map { it.substringBefore('=') to it.substringAfter('=') }

    /** İngilizcesi, Türkçeleri. */
    val KELIMELER = ("apple=elma|water=su|bread=ekmek|milk=süt|egg=yumurta|cheese=peynir|book=kitap|pencil=kurşun kalem|pen=tükenmez kalem/kalem|notebook=defter|school=okul|teacher=öğretmen|student=öğrenci|friend=arkadaş|house=ev|door=kapı|" +
        "window=pencere/cam|table=masa|chair=sandalye|bed=yatak|kitchen=mutfak|garden=bahçe|street=sokak/cadde|city=şehir|village=köy|country=ülke|world=dünya|sky=gökyüzü|sun=güneş|moon=ay|star=yıldız|rain=yağmur|snow=kar|wind=rüzgâr|" +
        "sea=deniz|river=nehir|mountain=dağ|forest=orman|tree=ağaç|flower=çiçek|dog=köpek|cat=kedi|bird=kuş|fish=balık|horse=at|sheep=koyun|cow=inek|mother=anne|father=baba|brother=erkek kardeş/kardeş|sister=kız kardeş/kardeş|child=çocuk|" +
        "family=aile|head=baş/kafa|hand=el|eye=göz|ear=kulak|mouth=ağız|foot=ayak|heart=kalp|red=kırmızı|blue=mavi|green=yeşil|yellow=sarı|black=siyah|white=beyaz|big=büyük|small=küçük|long=uzun|short=kısa|old=eski/yaşlı|new=yeni|" +
        "young=genç|hot=sıcak|cold=soğuk|happy=mutlu|sad=üzgün|angry=kızgın/sinirli|tired=yorgun|hungry=aç|beautiful=güzel|easy=kolay|difficult=zor|fast=hızlı|slow=yavaş|cheap=ucuz|expensive=pahalı|clean=temiz|dirty=kirli|heavy=ağır|" +
        "strong=güçlü|weak=zayıf|brave=cesur|lazy=tembel|clever=zeki/akıllı|quiet=sessiz|dangerous=tehlikeli|important=önemli|different=farklı|same=aynı|go=gitmek|come=gelmek|eat=yemek|drink=içmek|sleep=uyumak|run=koşmak|walk=yürümek|" +
        "read=okumak|write=yazmak|listen=dinlemek|speak=konuşmak|see=görmek|buy=satın almak|sell=satmak|give=vermek|take=almak|open=açmak|close=kapatmak|learn=öğrenmek|teach=öğretmek|play=oynamak|swim=yüzmek|think=düşünmek|know=bilmek|" +
        "forget=unutmak|remember=hatırlamak|help=yardım etmek/yardım|wait=beklemek|begin=başlamak|finish=bitirmek|win=kazanmak|lose=kaybetmek|laugh=gülmek|cry=ağlamak|believe=inanmak|choose=seçmek|morning=sabah|evening=akşam|night=gece|" +
        "today=bugün|tomorrow=yarın|yesterday=dün|week=hafta|month=ay|year=yıl|spring=ilkbahar/bahar|summer=yaz|autumn=sonbahar|winter=kış|question=soru|answer=cevap/yanıt|exam=sınav|homework=ödev|lesson=ders|knowledge=bilgi|health=sağlık|" +
        "hospital=hastane|airport=havaalanı/havalimanı|bridge=köprü|library=kütüphane|weather=hava durumu/hava|environment=çevre|science=bilim|history=tarih|language=dil|dream=rüya/hayal|future=gelecek|experience=deneyim/tecrübe|success=başarı" +
        "|bicycle=bisiklet|car=araba|bus=otobüs|train=tren|plane=uçak|ship=gemi|ticket=bilet|road=yol|shop=dükkân/mağaza|market=pazar/market|money=para|clothes=giysi/kıyafet|shoe=ayakkabı" +
        "|coat=palto/mont|shirt=gömlek|dress=elbise|bag=çanta|umbrella=şemsiye|key=anahtar|clock=saat|phone=telefon|computer=bilgisayar|screen=ekran|picture=resim|music=müzik|song=şarkı|game=oyun|ball=top" +
        "|team=takım|player=oyuncu|race=yarış|rice=pirinç/pilav|meat=et|chicken=tavuk|soup=çorba|salt=tuz|sugar=şeker|honey=bal|butter=tereyağı|tea=çay|coffee=kahve|juice=meyve suyu|orange=portakal|banana=muz" +
        "|grape=üzüm|strawberry=çilek|cherry=kiraz|watermelon=karpuz|lemon=limon|tomato=domates|potato=patates|onion=soğan|carrot=havuç|breakfast=kahvaltı|lunch=öğle yemeği|dinner=akşam yemeği|knife=bıçak" +
        "|fork=çatal|spoon=kaşık|plate=tabak|glass=bardak/cam|rabbit=tavşan|bear=ayı|wolf=kurt|fox=tilki|lion=aslan|tiger=kaplan|elephant=fil|monkey=maymun|snake=yılan|frog=kurbağa|bee=arı|butterfly=kelebek" +
        "|spider=örümcek|duck=ördek|goat=keçi|mouse=fare|turtle=kaplumbağa|island=ada|lake=göl|desert=çöl|beach=plaj/kumsal|earthquake=deprem|fire=ateş/yangın|stone=taş|sand=kum|gold=altın" +
        "|silver=gümüş|iron=demir|wood=odun/tahta|paper=kâğıt|glue=yapıştırıcı|scissors=makas|ruler=cetvel|eraser=silgi|dictionary=sözlük|sentence=cümle|word=kelime/sözcük|letter=mektup/harf|number=sayı/numara" +
        "|page=sayfa|story=hikâye/öykü|poem=şiir|newspaper=gazete|doctor=doktor|nurse=hemşire|engineer=mühendis|lawyer=avukat|farmer=çiftçi|cook=aşçı/pişirmek|driver=sürücü/şoför|soldier=asker" +
        "|police officer=polis|neighbour=komşu|guest=misafir/konuk|king=kral|queen=kraliçe|arm=kol|leg=bacak|finger=parmak|nose=burun|tooth=diş|hair=saç|back=sırt|stomach=mide/karın|blood=kan|brain=beyin" +
        "|bone=kemik|skin=deri/cilt|love=sevmek/aşk|like=beğenmek/sevmek|want=istemek|need=ihtiyacı olmak|make=yapmak|find=bulmak|bring=getirmek|send=göndermek|carry=taşımak|break=kırmak|build=inşa etmek" +
        "|draw=çizmek|sing=şarkı söylemek|dance=dans etmek|jump=zıplamak|fly=uçmak|drive=araba sürmek|travel=seyahat etmek/yolculuk|visit=ziyaret etmek|meet=tanışmak/buluşmak|tell=anlatmak/söylemek" +
        "|show=göstermek|try=denemek|use=kullanmak|wash=yıkamak|wear=giymek|wake up=uyanmak|study=ders çalışmak|work=çalışmak/iş|rich=zengin|poor=fakir/yoksul|full=dolu/tok|empty=boş|deep=derin|wide=geniş" +
        "|narrow=dar|high=yüksek|low=alçak/düşük|thick=kalın|thin=ince|soft=yumuşak|hard=sert/zor|bright=parlak|dark=karanlık/koyu|safe=güvenli|sick=hasta|healthy=sağlıklı|polite=kibar/nazik|rude=kaba" +
        "|honest=dürüst|funny=komik|boring=sıkıcı|interesting=ilginç|famous=ünlü|useful=yararlı/faydalı|early=erken|late=geç|always=her zaman/daima|never=asla/hiçbir zaman|sometimes=bazen|often=sık sık" +
        "|because=çünkü|although=rağmen|between=arasında|under=altında|behind=arkasında|together=birlikte|again=tekrar/yine|pink=pembe|purple=mor|grey=gri|brown=kahverengi|peace=barış|war=savaş|freedom=özgürlük" +
        "|law=yasa/kanun|right=hak/sağ/doğru|society=toplum|culture=kültür|development=gelişme|opportunity=fırsat|advantage=avantaj|solution=çözüm|problem=sorun/problem|advice=tavsiye/öğüt|decision=karar" +
        "|reason=neden/sebep|result=sonuç|effect=etki|goal=hedef/amaç|skill=beceri|effort=çaba|habit=alışkanlık")
        .split('|').map { it.substringBefore('=') to it.substringAfter('=').split('/') }

    /** "Fransa'nın". */
    fun nin(ad: String): String {
        val unlu = ad.lowercase(TR).last { it in "aeıioöuü" }
        val i = when (unlu) { 'a', 'ı' -> "ı"; 'e', 'i' -> "i"; 'o', 'u' -> "u"; else -> "ü" }
        return "$ad'${if (ad.last().lowercaseChar() in "aeıioöuü") "n" else ""}${i}n"
    }

    /** Hazır bilinen bir şey sorulduysa cevabı. */
    fun bil(t: String): String? {
        Regex("(.+?n) baskenti?(?:si)?(?: (?:neresi(?:dir)?|nere|nedir|ne|hangi sehir|hangisi|soyle))?").matchEntire(t)?.let { m ->
            iyeliksiz(m.groupValues[1]).firstNotNullOfOrNull { ad -> BASKENTLER.firstOrNull { sade(it.first) == ad } }?.let { (u, b) -> return "${nin(u)} başkenti $b." }
        }
        Regex("(.+?) hangi ulkenin baskenti(?:dir)?").matchEntire(t)?.let { m -> m.groupValues[1].replace("kanberra", "canberra").let { b -> BASKENTLER.firstOrNull { sade(it.second) == b } }?.let { (u, b) -> return "$b, ${nin(u)} başkenti." } }
        val ing = (Regex("(?:ingilizce(?:de|si)? )(.+?) (?:ne demek|nasil denir|ne)").matchEntire(t) ?: Regex("(.+?) (?:ne demek )?ingilizce(?:si|de|)(?: (?:ne|nedir|nasil|ne demek|nasil denir|ne denir|soyle))*").matchEntire(t))?.groupValues?.get(1)
        if (ing != null) {
            iyeliksiz(ing).firstNotNullOfOrNull { ad -> KELIMELER.firstOrNull { (_, l) -> l.any { sade(it) == ad } } }?.let { (e, _) -> return "İngilizcesi \"$e\"." }
            if ("ingilizce" == t.substringBefore(' ')) turkcesi(ing)?.let { return it }
        }
        return (Regex("(.+?)(?: ?n?[iu]n)? turkce(?:si|de)?(?: (?:ne|nedir|ne demek))*").matchEntire(t) ?: Regex("(.+?) ne demek(?:tir)?").matchEntire(t))?.groupValues?.get(1)?.let(::turkcesi)
    }

    private fun turkcesi(e: String): String? = KELIMELER.firstOrNull { it.first == e }?.let { (k, l) -> "\"$k\", ${l.joinToString(" ya da ")} demek." }

    /** Sorusu, kabul edilen cevapları (sadeleşmiş) ve doğrusu. */
    class Soru(val metin: String, val kabul: List<String>, val dogru: String)
    /** Cevabı tek söz olan fen soruları. */
    private val FEN = """
        Vücudun en büyük atardamarının adı ne?|aort|Aort.
        Bitkiler hangi olayla besin üretir?|fotosentez|Fotosentez.
        Hücrenin enerji üreten organeli hangisi?|mitokondri|Mitokondri.
        Hücrede protein hangi organelde üretilir?|ribozom|Ribozom.
        Kanda oksijen taşıyan hücre hangisi?|alyuvar;eritrosit|Alyuvar.
        Vücudu mikroplara karşı savunan kan hücresi hangisi?|akyuvar;lokosit|Akyuvar.
        Kuvvetin birimi ne?|newton;nivton|Newton.
        İşin ve enerjinin birimi ne?|joule;jul|Joule.
        Elektrik akımının birimi ne?|amper|Amper.
        Gerilimin birimi ne?|volt|Volt.
        Direncin birimi ne?|ohm;om|Ohm.
        Gücün birimi ne?|watt;vat|Watt.
        Sıvının gaza dönüşmesine ne denir?|buharlasma|Buharlaşma.
        Gazın sıvıya dönüşmesine ne denir?|yogusma;yogunlasma|Yoğuşma.
        Katının sıvı olmadan gaza dönüşmesine ne denir?|sublimlesme;sublimasyon|Süblimleşme.
        Katının sıvıya dönüşmesine ne denir?|erime|Erime.
        DNA'daki yapı birimlerinin adı ne?|nukleotit;nukleotid|Nükleotit.
        İnsanda kaç kromozom bulunur?|46|46.
        Atomun çekirdeğindeki artı yüklü parçacık hangisi?|proton|Proton.
        Atomun çekirdeğindeki yüksüz parçacık hangisi?|notron|Nötron.
        Atomun eksi yüklü parçacığı hangisi?|elektron|Elektron.
        pH'ı 7'den küçük maddelere ne denir?|asit|Asit.
        pH'ı 7'den büyük maddelere ne denir?|baz|Baz.
        Kan şekerini düzenleyen insülin hangi organda üretilir?|pankreas|Pankreas.
        Vücudun en büyük organı hangisi?|deri;cilt|Deri.
        Havada en çok bulunan gaz hangisi?|azot;nitrojen|Azot.
        Güneş'e en yakın gezegen hangisi?|merkur|Merkür.
        Kızıl Gezegen hangisi?|mars|Mars.
        Dünya'nın uydusu hangisi?|ay|Ay.
        Kütlenin birimi ne?|kilogram;kg;kilo;gram|Kilogram.
        Basıncın birimi ne?|pascal;paskal|Pascal.
        Sıcaklığı ölçen alet hangisi?|termometre|Termometre.
        Kuvveti ölçen alet hangisi?|dinamometre|Dinamometre.
        Akım ölçen alet hangisi?|ampermetre|Ampermetre.
        Bitkide suyu köklerden yaprağa taşıyan doku hangisi?|ksilem;odun borusu;odun borulari|Ksilem, yani odun boruları.
        Kalıtımın yasalarını bezelyelerle bulan bilim insanı kim?|mendel;gregor mendel|Mendel.
        Görelilik kuramını kim ortaya koydu?|einstein;albert einstein;aynstayn|Einstein.
        Vücut hücrelerinde kromozom sayısını koruyan bölünme hangisi?|mitoz|Mitoz.
        Eşey hücrelerini oluşturan bölünme hangisi?|mayoz|Mayoz.
        Kanın pıhtılaşmasını sağlayan yapı hangisi?|trombosit;kan pulcugu;kan pulcuklari|Trombosit, yani kan pulcukları.
        Halkalarıyla ünlü gezegen hangisi?|saturn|Satürn.
        Sofra tuzunun formülü ne?|nacl;na cl|NaCl.
        Işığın renklerine ayrılması için kullanılan cam cisim ne?|prizma;isik prizmasi|Prizma.
        Örümceğin kaç bacağı vardır?|8;sekiz|Sekiz.
    """.trimIndent().lines().map { it.split('|') }.map { (s, k, d) -> Soru(s, k.split(';'), d) }
    fun fenSorusu(sec: (Int) -> Int): Soru = FEN[sec(FEN.size)]
    fun kelimeSorusu(sec: (Int) -> Int): Soru = KELIMELER[sec(KELIMELER.size)].let { (e, l) -> Soru("\"$e\" ne demek?", l.map(::sade), "\"$e\", ${l[0]} demek.") }
    fun baskentSorusu(sec: (Int) -> Int): Soru = BASKENTLER[sec(BASKENTLER.size)].let { (u, b) -> Soru("${nin(u)} başkenti neresi?", listOf(sade(b)), "${nin(u)} başkenti $b.") }
}
