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
            "soyut=somut|olumlu=olumsuz|genel=özel|gelir=gider|iniş=çıkış|giriş=çıkış|inmek=çıkmak|kazanmak=kaybetmek|ödül=ceza|özgürlük=esaret|bekar=evli|kuzey=güney|doğu=batı|taze=bayat|ilk=son|seyrek=sık|yerli=yabancı|nazik=kaba|serin=ılık|üretim=tüketim|artmak=azalmak",
    )
    private val ES = ciftler(
        "siyah=kara|beyaz=ak|kırmızı=al|yaşlı=ihtiyar|öğrenci=talebe|öğretmen=muallim|okul=mektep|doktor=hekim|sözcük=kelime|cümle=tümce|yıl=sene|yanıt=cevap|soru=sual|anı=hatıra|ad=isim|armağan=hediye|uygarlık=medeniyet|özgürlük=hürriyet|" +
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
        Terim("ozel isim|ozel ad", "Özel isim tek bir varlığın adıdır ve büyük harfle başlar: Ankara, Ayşe, Van Gölü. Gelen ekler kesme işaretiyle ayrılır."),
    )

    private const val KELIME = "(?:kelimesi|sozcugu)"

    fun bil(soz: String, t: String): String? {
        val s = soz.trim().trimEnd('.', '!', '?').lowercase(TR)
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

    private fun yazim(t: String): String? {
        val m = Regex("(.+?) (?:mi|mu) (.+?) (?:mi|mu)(?: (?:dogru|yazilir|dogrusu))*").matchEntire(t)
            ?: Regex("(.+?)(?: $KELIME)? (?:nasil yazil\\w+|dogru mu(?: yazil\\w+)?|(?:ayri|bitisik) mi(?: yazil\\w+)?|yazimi(?: nasil| nedir)?)").matchEntire(t) ?: return null
        val sorulan = m.groupValues.drop(1).filter { it.isNotEmpty() }
        val (d, y) = YAZIM.firstOrNull { (d, y) -> sorulan.all { x -> sade(d) == x || y.any { sade(it) == x } } } ?: return null
        val ayri = if (' ' in d) ", ayrı" else if (y.any { ' ' in it }) ", bitişik" else ""
        return "Doğrusu \"$d\"$ayri yazılır; \"${y[0]}\" yanlıştır."
    }

    private fun anlam(t: String): String? {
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
        val ad = Regex("(.+?)(?: (?:nedir|ne demek(?:tir)?|ne|neye denir|kime denir))").matchEntire(t)?.groupValues?.get(1) ?: return null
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
