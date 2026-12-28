package com.tini.ai

/** Türkçe dersi: yazım, zıt ve eş anlam, hece, terimler. Sorulan söz listede yoksa null; o zaman zihin cevaplar. */
internal object DilBilgisi {
    private fun ciftler(s: String) = s.split('|').map { it.split('=') }.map { it[0] to it[1].split('/') }

    /** Doğrusu = sık yapılan yanlışları. */
    private val YAZIM = ciftler(
        "herkes=herkez|yalnız=yanlız|yanlış=yalnış|şoför=şöför|orijinal=orjinal|sürpriz=süpriz|kirpik=kiprik|tıraş=traş|egzoz=egzos/eksoz|eşofman=eşortman/eşorfman|makine=makina|laboratuvar=labaratuvar/laboratuar|kılavuz=klavuz|" +
            "entelektüel=entellektüel|inisiyatif=insiyatif|aksesuar=aksesuvar|bisküvi=püsküvi/büsküvi|deterjan=deterjen|doküman=döküman|espri=espiri|fark etmek=farketmek|grup=gurup|kravat=kıravat|meyve=meyva|metot=metod|pantolon=pantalon|" +
            "poğaça=poaça/poça|program=proğram|stajyer=stajer|şarj=şarz|unvan=ünvan|vejetaryen=vejeteryan|birçok=bir çok|birkaç=bir kaç|her şey=herşey|hiçbir=hiç bir|bir şey=birşey|pek çok=pekçok|hoş geldin=hoşgeldin|hoşça kal=hoşçakal|" +
            "art arda=ardarda/ard arda|ya da=yada|her gün=hergün|her zaman=herzaman|şu an=şuan|sağ ol=sağol|ilkokul=ilk okul|kapüşon=kapişon/kapşon|sandviç=sandöviç/sandaviç|çünkü=çünki|değil=diil|psikoloji=pisikoloji|tabii=tabi|kontrol=kontrül|egzersiz=ekzersiz|mahsus=mahsusen",
    )
    private val ZIT = ciftler(
        "büyük=küçük|uzun=kısa|siyah=beyaz|iyi=kötü|güzel=çirkin|sıcak=soğuk|zengin=fakir|zor=kolay|hızlı=yavaş|genç=yaşlı|yeni=eski|ağır=hafif|açık=kapalı|dolu=boş|kalın=ince|geniş=dar|yüksek=alçak|derin=sığ|kuru=ıslak/yaş|temiz=kirli|" +
            "tatlı=acı|cesur=korkak|çalışkan=tembel|cömert=cimri|mutlu=mutsuz/üzgün|güçlü=zayıf/güçsüz|pahalı=ucuz|var=yok|gece=gündüz|ileri=geri|aşağı=yukarı|iç=dış|sağ=sol|alt=üst|önce=sonra|erken=geç|uzak=yakın|az=çok|artı=eksi|gelmek=gitmek|" +
            "gülmek=ağlamak|almak=vermek|başlamak=bitmek|sevmek=nefret etmek|savaş=barış|dost=düşman|doğru=yanlış|başarı=başarısızlık|gerçek=yalan/hayal|karanlık=aydınlık|sert=yumuşak|düz=eğri|tok=aç|canlı=cansız|yaz=kış|usta=çırak/acemi|" +
            "soyut=somut|olumlu=olumsuz|genel=özel|gelir=gider|iniş=çıkış|giriş=çıkış|inmek=çıkmak|kazanmak=kaybetmek|ödül=ceza|özgürlük=esaret|bekar=evli|kuzey=güney|doğu=batı|taze=bayat|sabırlı=sabırsız|kolaylık=zorluk|sessiz=gürültülü|kalabalık=tenha/ıssız|bol=kıt|parlak=mat|yavaşlamak=hızlanmak|bulmak=kaybetmek|hatırlamak=unutmak|çoğalmak=azalmak|dürüst=yalancı/sahtekâr|saygılı=saygısız|neşeli=üzgün/keyifsiz|alçakgönüllü=kibirli|bilgili=bilgisiz/cahil|iyimser=kötümser|zarar=kâr|nicel=nitel|öznel=nesnel|tutumlu=savurgan|esnek=katı|sade=süslü|büyümek=küçülmek|yaklaşmak=uzaklaşmak|ilk=son|seyrek=sık|yerli=yabancı|nazik=kaba|serin=ılık|üretim=tüketim|artmak=azalmak",
    )
    private val ES = ciftler(
        "cesur=yürekli|korkak=ödlek|mutlu=mesut|güzel=hoş|küçük=ufak|büyük=iri|temiz=pak|sözlük=lügat|deney=tecrübe|yetenek=kabiliyet|kuşku=şüphe|öneri=teklif|sağlık=sıhhat|tören=merasim|belge=vesika|yoksulluk=fakirlik|gezi=seyahat|kent=şehir|baş=kafa|çabalamak=uğraşmak|özgün=orijinal|saygın=itibarlı|sık sık=çoğu kez|anımsamak=hatırlamak|tutumlu=idareli|konut=mesken|giysi=elbise|alan=saha|umut=ümit|dost=arkadaş|düşünce=fikir|gereksinim=ihtiyaç|sevinç=neşe|öfke=kızgınlık|besin=gıda|kıyı=sahil|vücut=beden|siyah=kara|beyaz=ak|kırmızı=al|yaşlı=ihtiyar|öğrenci=talebe|öğretmen=muallim|okul=mektep|doktor=hekim|sözcük=kelime|cümle=tümce|yıl=sene|yanıt=cevap|soru=sual|anı=hatıra|ad=isim|armağan=hediye|uygarlık=medeniyet|özgürlük=hürriyet|" +
            "ulus=millet|yurt=vatan|barış=sulh|savaş=harp|yürek=kalp|akıl=us|zaman=vakit|misafir=konuk|fakir=yoksul|zengin=varlıklı|güz=sonbahar|öykü=hikâye|şiir=manzume|önder=lider|sınav=imtihan|ders=derslik|görev=vazife|neden=sebep|sonuç=netice|" +
            "örnek=misal|yöntem=metot|olanak=imkân|koşul=şart|deneyim=tecrübe|bilgin=âlim|düş=rüya|gökyüzü=sema|deprem=zelzele|tutsak=esir|onarım=tamir|ülke=memleket|bağımsızlık=istiklal|yargıç=hâkim|sınır=hudut|eser=yapıt|kural=kaide|anlam=mana|" +
            "eski=köhne|kolay=basit|zor=güç|hızlı=süratli|cimri=pinti|çabuk=tez|ileti=mesaj|güçlü=kuvvetli|mutluluk=saadet|çağdaş=modern|doğa=tabiat|varsıl=zengin|toplum=cemiyet|yaşam=hayat|ırmak=nehir|yazar=muharrir|kanıt=delil|ödün=taviz|abide=anıt",
    ).filterNot { it.first in setOf("ders", "şiir", "eski") }

    private class Terim(soz: String, val anlam: String) { val soz = Regex(soz) }
    private val TERIMLER = listOf(
        Terim("isim|ad", "İsim, varlıkların ve kavramların adıdır: kalem, Ankara, sevgi."),
        Terim("sifat|on ?ad", "Sıfat, ismin önüne gelip onu niteler ya da belirtir: kırmızı araba, üç elma, bu ev."),
        Terim("zamir|adil", "Zamir, ismin yerini tutar: ben, o, bu, kimse, hangisi."),
        Terim("zarf|belirtec", "Zarf, fiili, sıfatı ya da başka bir zarfı durum, zaman, miktar gibi yönlerden belirtir: hızlı koştu, dün geldi, çok güzel."),
        Terim("fiil|eylem", "Fiil, iş, oluş ya da durum bildirir; kişi ve zaman alır: koştum, sararıyor, uyuyacak."),
        Terim("edat|ilgec", "Edat tek başına anlamı olmayan, sözcükler arasında ilgi kuran sözcüktür: gibi, için, kadar, ile, göre."),
        Terim("baglac", "Bağlaç, sözcükleri ya da cümleleri birbirine bağlar: ve, ama, çünkü, ya da, de."),
        Terim("unlem", "Ünlem, duygu ya da seslenme bildirir: ah, ey, eyvah, hey."),
        Terim("yuklem", "Yüklem, cümlede yargıyı bildiren ögedir: \"Ali okula gitti\" cümlesinde yüklem \"gitti\"."),
        Terim("ozne", "Özne, yüklemdeki işi yapan ya da oluşta bulunandır. Yükleme \"kim, ne\" diye sorulur: \"Ali okula gitti\" cümlesinde özne \"Ali\"."),
        Terim("(?:belirtili )?nesne", "Nesne, öznenin yaptığı işten etkilenen ögedir. Yükleme \"neyi, kimi, ne\" diye sorulur: \"Kitabı okudum\" cümlesinde nesne \"kitabı\"."),
        Terim("dolayli tumlec|yer tamlayicisi", "Dolaylı tümleç yön, yer ve çıkma bildirir; -e, -de, -den ekiyle biter: \"Okula gitti\" cümlesinde \"okula\"."),
        Terim("zarf tumleci", "Zarf tümleci, yüklemi zaman, durum, miktar, neden gibi yönlerden tamamlar: \"Dün hızlıca koştu\" cümlesinde \"dün\" ve \"hızlıca\"."),
        Terim("(?:kisilestirme|teshis)", "Kişileştirme, insan olmayan bir varlığa insan özelliği vermektir: \"Güneş bize gülümsedi.\""),
        Terim("(?:benzetme|tesbih)", "Benzetme, bir varlığı ortak bir özelliğiyle başka bir varlığa benzetmektir: \"Aslan gibi güçlü.\""),
        Terim("(?:abartma|mubalaga)", "Abartma, bir şeyi olduğundan çok büyük ya da küçük göstermektir: \"Seni bin yıl bekledim.\""),
        Terim("konusturma|intak", "Konuşturma, insan olmayan bir varlığı konuşturmaktır; fabllarda çok olur."),
        Terim("deyim", "Deyim, çoğu gerçek anlamından uzaklaşmış kalıplaşmış söz öbeğidir: göze girmek, etekleri zil çalmak."),
        Terim("atasozu", "Atasözü, öğüt veren, söyleyeni belli olmayan kalıplaşmış sözdür: \"Damlaya damlaya göl olur.\""),
        Terim("es sesli(?: kelime| sozcuk)?|sestes", "Eş sesli sözcükler aynı yazılır ama anlamları başkadır: yüz (sayı) ve yüz (surat)."),
        Terim("mecaz(?: anlam)?", "Mecaz, sözcüğün gerçek anlamından bütünüyle uzaklaşmasıdır: \"Bana soğuk davrandı.\""),
        Terim("unlu uyumu|buyuk unlu uyumu", "Büyük ünlü uyumunda kalın ünlüyle (a, ı, o, u) başlayan sözcük kalın, ince ünlüyle (e, i, ö, ü) başlayan ince sürer: kapılar, evler."),
        Terim("unlu dusmesi|hece dusmesi", "Ünlü düşmesi, ek gelince ikinci hecedeki dar ünlünün düşmesidir: ağız, ağzı."),
        Terim("unsuz yumusamasi", "Ünsüz yumuşamasında sondaki p, ç, t, k ünlüyle başlayan ek alınca b, c, d, ğ olur: kitap, kitabı."),
        Terim("unsuz benzesmesi|unsuz sertlesmesi", "Ünsüz benzeşmesinde sert ünsüzle (f, s, t, k, ç, ş, h, p) biten sözcükten sonra c, d, g sertleşir: kitapçı, ağaçta."),
        Terim("kucuk unlu uyumu", "Küçük ünlü uyumunda düz ünlüden (a, e, ı, i) sonra düz, yuvarlak ünlüden (o, ö, u, ü) sonra dar yuvarlak (u, ü) ya da düz geniş (a, e) ünlü gelir."),
        Terim("belirtili (?:isim |ad )?tamlamasi?", "Belirtili isim tamlamasında iki sözcük de ek alır: evin kapısı, Ali'nin kalemi."),
        Terim("belirtisiz (?:isim |ad )?tamlamasi?", "Belirtisiz isim tamlamasında yalnız ikinci sözcük ek alır: okul kapısı, çay bardağı."),
        Terim("takisiz (?:isim |ad )?tamlamasi?", "Takısız tamlamada iki sözcük de ek almaz; birinci, ikincinin neden yapıldığını ya da neye benzediğini söyler: tahta kaşık, demir kapı. Birçok kaynak bunu sıfat tamlaması sayar."),
        Terim("zincirleme (?:isim |ad )?tamlamasi?", "Zincirleme isim tamlaması en az üç isimden kurulur: okul müdürünün odası, evin kapısının kolu."),
        Terim("(?:isim|ad) tamlamasi", "İsim tamlaması, bir ismi başka bir isimle tamamlar. Belirtili: evin kapısı. Belirtisiz: okul çantası. Zincirleme: okul müdürünün odası."),
        Terim("sifat tamlamasi", "Sıfat tamlaması, bir sıfat ile bir isimden kurulur: kırmızı elma, üç kişi, bu ev."),
        Terim("fiilimsi(?:ler)?|eylemsi(?:ler)?", "Fiilimsi, fiilden türeyip isim, sıfat ya da zarf gibi kullanılan sözcüktür. İsim-fiil: okumak, gülüş, yazma. Sıfat-fiil: gelen misafir, okunacak kitap. Zarf-fiil: koşarak, gelince."),
        Terim("isim fiil(?:ler)?|ad eylem", "İsim-fiil -ma, -ış, -mak ekleriyle kurulur: okuma, bakış, yazmak."),
        Terim("sifat fiil(?:ler)?|ortac", "Sıfat-fiil -an, -ası, -mez, -ar, -dik, -ecek, -miş ekleriyle kurulur: koşan çocuk, tanıdık yüz, geçmiş gün."),
        Terim("zarf fiil(?:ler)?|bagfiil|ulac", "Zarf-fiil fiile durum ya da zaman katar: koşarak geldi, gelince ara, gülüp geçti."),
        Terim("cumlenin ogeleri|cumle ogeleri", "Temel ögeler yüklem ile öznedir; yardımcı ögeler nesne, dolaylı tümleç ve zarf tümlecidir. Önce yüklem bulunur, öbürleri ona sorulur."),
        Terim("isim cumlesi", "İsim cümlesinde yüklem ek fiil almış bir isimdir: \"Hava çok güzeldi.\""), Terim("fiil cumlesi", "Fiil cümlesinde yüklem çekimli bir fiildir: \"Eve geldi.\""),
        Terim("devrik cumle", "Devrik cümlede yüklem sonda değildir: \"Geldi bahar.\""), Terim("kurallı cumle|kurali cumle|kuralli cumle", "Kurallı cümlede yüklem sondadır: \"Bahar geldi.\""),
        Terim("yan anlam", "Yan anlam, sözcüğün gerçek anlamına bağlı olarak kazandığı yeni anlamdır: masanın ayağı, şişenin ağzı."), Terim("gercek anlam|temel anlam", "Gerçek anlam, sözcük söylenince akla ilk gelen anlamdır: \"Ağzımı yıkadım.\""),
        Terim("ek fiil|ek eylem", "Ek fiil ismi yüklem yapar ya da fiilin zamanını birleştirir: idi, imiş, ise, -dir. \"Güzeldi, geliyordu.\""),
        Terim("ozel isim|ozel ad", "Özel isim tek bir varlığın adıdır ve büyük harfle başlar: Ankara, Ayşe, Van Gölü. Gelen ekler kesme işaretiyle ayrılır."),
    )

    private val ORNEK = Regex("(?:bana )?(.{3,30}?)(?: (?:nedir|ne demek))?(?: icin)?(?: (?:bir|iki|uc|bes|birkac|\\d))? ornek(?:ler)?(?: (?:ver|soyle|yaz)\\w*)?(?: misin)?")
    private const val KELIME = "(?:kelimesi|sozcugu)"

    fun bil(soz: String, t: String): String? {
        val s = soz.trim().trimEnd('.', '!', '?').lowercase(TR)
        // "Zincirleme isim tamlamasına örnek ver": anlamların içinde örnek de var.
        ORNEK.matchEntire(t)?.let { m -> val ad = m.groupValues[1]; listOf(ad, ad.dropLast(2), ad.dropLast(1)).firstNotNullOfOrNull { a -> TERIMLER.firstOrNull { it.soz.matches(a) } }?.let { return it.anlam } }
        if (t.split(' ').size > 9) return null
        return kural(t) ?: yazim(t) ?: anlam(t) ?: hece(s) ?: terim(t)
    }

    private fun kural(t: String): String? = when {
        Regex("(?:de(?: ve)? da|de|da)(?: bagla\\w*| eki)? (?:ayri mi|nasil|bitisik mi|ne zaman ayri|ne zaman bitisik)(?: (?:yazilir|yaziliyor))?").matches(t) ->
            "\"Dahi\" anlamındaki de, da ayrı yazılır: \"Ben de geldim.\" Yer bildiren ek bitişiktir: \"Evde kaldım.\" Çıkarınca cümle bozulmuyorsa ayrı yaz."
        Regex("(?:ki)(?: bagla\\w*| eki)? (?:ayri mi|nasil|bitisik mi|ne zaman ayri|ne zaman bitisik)(?: (?:yazilir|yaziliyor))?").matches(t) ->
            "Bağlaç olan ki ayrı yazılır: \"Duydum ki gelmişsin.\" Ek olan ki bitişiktir: \"evdeki, seninki.\" Oysaki, mademki, çünkü, belki, sanki, hâlbuki, meğerki bitişiktir."
        Regex("(?:soru eki(?: olan)? )?(?:mi|mi mi|mi mu)(?: (?:soru )?eki| soru eki)? (?:ayri mi|nasil|bitisik mi)(?: (?:yazilir|yaziliyor))?").matches(t) -> "Soru eki mı, mi her zaman ayrı yazılır, ardından gelen ekler ona bitişir: \"Geldin mi? Gelecek misin?\""
        Regex("sey (?:ayri mi|nasil|bitisik mi)(?: (?:yazilir|yaziliyor))?").matches(t) -> "\"Şey\" her zaman ayrı yazılır: her şey, bir şey, hiçbir şey."
        else -> null
    }

    private fun yazim(soz: String): String? {
        val t = soz.replace(Regex("^(?:tdk(?: ?(?:ya|ye))?(?: gore)?|sence|acaba|dogrusu) "), "")
        val m = Regex("(.+?) (?:mi|mu) (.+?) (?:mi|mu)(?: (?:dogru|yazilir|dogrusu))*").matchEntire(t)
            ?: Regex("(.+?)(?: $KELIME)? (?:nasil yazil\\w+|dogru mu(?: yazil\\w+)?|(?:ayri|bitisik) mi(?: yazil\\w+)?|yazimi(?: nasil| nedir)?)").matchEntire(t) ?: return null
        val sorulan = m.groupValues.drop(1).filter { it.isNotEmpty() }
        val (d, y) = YAZIM.firstOrNull { (d, y) -> sorulan.all { x -> sade(d) == x || y.any { sade(it) == x } } } ?: return null
        val ayri = if (' ' in d) ", ayrı" else if (y.any { ' ' in it }) ", bitişik" else ""
        return "Doğrusu \"$d\"$ayri yazılır; \"${y[0]}\" yanlıştır."
    }

    private fun anlam(t: String): String? {
        // "Eş anlamlısı ne cesur", "zıt anlamlı uzun": sözcük sonda.
        Regex("(zit|es) ?anlam(?:lisi|i|li|lilari)?(?: (?:ne|nedir))? (\\w+(?: \\w+)?)").matchEntire(t)?.takeIf { it.groupValues[2].split(' ').none { x -> x in setOf("ne", "nedir", "kelime", "kelimeler", "sozcuk", "sozcukler", "sorusu", "oyunu", "sor", "testi") } }?.let { return anlam("${it.groupValues[2]} ${it.groupValues[1]} anlamlisi") }
        val m = Regex("(.+?) (zit|es|karsit)(?: ?anlam(?:lisi|i|lisini|lisi olan kelime)?|ti|iti|tti)?$NE").matchEntire(t)
            ?: Regex("(.+?) (zit)(?:ti|tidir)$NE").matchEntire(t) ?: Regex("(.+?) (karsit)i$NE").matchEntire(t) ?: return null
        val adlar = iyeliksiz(m.groupValues[1].replace(Regex(" $KELIME(?:nin|nun|n|)?$"), ""))
        val liste = if (m.groupValues[2] == "es") ES else ZIT
        for (ad in adlar) {
            val karsi = liste.firstOrNull { sade(it.first) == ad }?.let { it.first to it.second.joinToString(" ya da ") }
                ?: liste.firstOrNull { (_, l) -> l.any { sade(it) == ad } }?.let { (a, l) -> l.first { sade(it) == ad } to a } ?: continue
            return "\"${karsi.first.replaceFirstChar { it.titlecase(TR) }}\" sözcüğünün ${if (m.groupValues[2] == "es") "eş" else "zıt"} anlamlısı \"${karsi.second}\"."
        }
        return null
    }

    private fun hece(s: String): String? {
        val m = Regex("(\\p{L}{2,30})(?:['’]?[yı]?[ıiuü]|\\s+(?:kelimesini|sözcüğünü))?\\s+hecele(?:r misin|sene|yelim)?").matchEntire(s)
            ?: Regex("(\\p{L}{2,30})(?:\\s+(?:kelimesi|sözcüğü|kelimesinin))?\\s+(?:kaç hece(?:li|lidir|den oluşur|si var)?|heceleri(?:ne ayır)?|hecelere ayır)").matchEntire(s)
            ?: Regex("(?:kaç hece|hecele)\\s+(\\p{L}{2,30})").matchEntire(s) ?: return null
        val k = m.groupValues[1]
        val h = hecele(k)
        return if (h.isEmpty()) null else "${h.joinToString("-")}: ${h.size} hece."
    }

    /** İki ünlü arasındaki ünsüzlerden yalnız sonuncusu öteki heceye geçer: "elekt-rik". */
    fun hecele(k: String): List<String> {
        val sesli = k.indices.filter { k[it] in "aeıioöuüâîû" }
        if (sesli.isEmpty()) return emptyList()
        val kes = listOf(0) + sesli.zipWithNext { a, b -> if (b == a + 1) b else b - 1 } + k.length
        return kes.zipWithNext { a, b -> k.substring(a, b) }
    }

    private fun terim(t: String): String? {
        val ad = Regex("(.+?)(?: (?:nedir|ne demek(?:tir)?|ne|nelerdir|neler|neye denir|kime denir)(?: kisaca)?)").matchEntire(t)?.groupValues?.get(1) ?: return null
        return TERIMLER.firstOrNull { it.soz.matches(ad) }?.anlam
    }

    fun turkceSorusu(sec: (Int) -> Int): Ogretmen.Soru = if (sec(3) == 0) {
        val (d, y) = YAZIM[sec(YAZIM.size)]
        val l = if (sec(2) == 0) listOf(d, y[0]) else listOf(y[0], d)
        // Kulak "herşey" ile "her şey"i ayıramaz; yazılışı sesle sorulmaz, sırası sorulur.
        val sira = l.indexOf(d)
        Ogretmen.Soru("Hangisi doğru, birinci mi ikinci mi? ${l[0]}, ${l[1]}", if (sira == 0) listOf("birinci", "1", "ilki", "bir") else listOf("ikinci", "2", "ikincisi", "iki"), "Doğrusu \"$d\".")
    } else {
        val zit = sec(2) == 0
        val (a, l) = (if (zit) ZIT else ES).let { it[sec(it.size)] }
        Ogretmen.Soru("\"$a\" sözcüğünün ${if (zit) "zıt" else "eş"} anlamlısı nedir?", l.map(::sade), "\"$a\" sözcüğünün ${if (zit) "zıt" else "eş"} anlamlısı \"${l.joinToString(" ya da ")}\".")
    }

    private const val NE = "(?: (?:ne|nedir|neydi|hangisi|soyle|olan kelime))*"
}
