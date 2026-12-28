package com.tini.ai

/** Atasözleri ve deyimler, anlamlarıyla. Küçük model bunları sözcük sözcük yorumluyor. */
internal object Deyimler {
    class Soz(val metin: String, val anlam: String) { val sade = sade(metin) }

    private fun oku(s: String) = s.trimIndent().lines().filter { '=' in it }.map { Soz(it.substringBefore('=').trim(), it.substringAfter('=').trim()) }

    private val ATASOZU = oku("""
        Damlaya damlaya göl olur=Küçük birikimler zamanla büyük sonuç verir.
        Sakla samanı, gelir zamanı=Bugün işe yaramayan şey bir gün lazım olabilir, atma.
        Ağaç yaşken eğilir=İnsan küçük yaşta kolay eğitilir.
        Bir elin nesi var, iki elin sesi var=Birlikte çalışınca daha çok iş başarılır.
        Ak akçe kara gün içindir=Para, sıkıntılı günler için biriktirilir.
        Acele işe şeytan karışır=Aceleyle yapılan işte yanlış çok olur.
        Ayağını yorganına göre uzat=Harcamanı gelirine göre yap.
        Üzüm üzüme baka baka kararır=Sürekli birlikte olanlar birbirinin huyunu kapar.
        Bana arkadaşını söyle, sana kim olduğunu söyleyeyim=İnsan arkadaşlarına benzer, onlardan tanınır.
        Dost kara günde belli olur=Gerçek dost zor zamanda yanında olandır.
        Balık baştan kokar=Bir yerdeki bozulma yönetenlerden başlar.
        Bugünün işini yarına bırakma=İşini zamanında yap, erteleme.
        Çok gezen mi bilir, çok okuyan mı=Hem gezip görmek hem okumak insana bilgi katar.
        Denize düşen yılana sarılır=Çok zorda kalan, tehlikeli olsa da her çareye başvurur.
        El elden üstündür=Bir işi senden iyi yapan her zaman bulunur, böbürlenme.
        Gülü seven dikenine katlanır=Sevdiği şey için insan sıkıntısına da dayanır.
        Güneş balçıkla sıvanmaz=Açık bir gerçek gizlenemez.
        Hatasız kul olmaz=Herkes yanlış yapabilir.
        İşleyen demir ışıldar=Çalışan insan gelişir, canlı kalır.
        Komşu komşunun külüne muhtaçtır=Komşular en küçük şeyde bile birbirine ihtiyaç duyar.
        Mart kapıdan baktırır, kazma kürek yaktırır=Mart ayında havaya güvenilmez, yeniden soğuk olur.
        Ne ekersen onu biçersin=Nasıl davranırsan öyle karşılık görürsün.
        Öfkeyle kalkan zararla oturur=Öfkeyle davranan sonunda zarar görür.
        Rüzgâr eken fırtına biçer=Kötülük eden daha büyüğüyle karşılaşır.
        Sabreden derviş muradına ermiş=Sabırlı olan isteğine kavuşur.
        Sütten ağzı yanan yoğurdu üfleyerek yer=Bir kez zarar gören, sonra gereğinden çok dikkat eder.
        Tatlı dil yılanı deliğinden çıkarır=Güzel sözle en zor insan bile yumuşatılır.
        Taşıma suyla değirmen dönmez=Dışarıdan gelen küçük yardımlarla sürekli iş yürümez.
        Yuvarlanan taş yosun tutmaz=Sürekli iş ya da yer değiştiren birikim yapamaz.
        Zararın neresinden dönülse kârdır=Yanlış bir işten ne kadar erken vazgeçilirse o kadar iyidir.
        Bakarsan bağ olur, bakmazsan dağ olur=Emek verilen şey güzelleşir, bakımsız kalan bozulur.
        Bin bilsen de bir bilene danış=Ne kadar bilgili olsan da başkasının görüşünü al.
        Bıçak yarası geçer, dil yarası geçmez=Kırıcı sözün acısı unutulmaz.
        Dağ dağa kavuşmaz, insan insana kavuşur=İnsanlar ne kadar uzak olsa da bir gün karşılaşabilir.
        Görünen köy kılavuz istemez=Apaçık olan şeyi anlatmaya gerek yoktur.
        Her kuşun eti yenmez=Herkese aynı davranılmaz; herkesin hakkından gelinmez.
        Horozu çok olan köyün sabahı geç olur=Çok kişinin karıştığı iş gecikir.
        İğneyi kendine, çuvaldızı başkasına batır=Başkasına yapacağın şeyin acısını önce kendinde dene.
        Keskin sirke küpüne zarar=Öfkeli insan en çok kendine zarar verir.
        Lafla peynir gemisi yürümez=Konuşmakla iş olmaz, çalışmak gerekir.
        Minareyi çalan kılıfını hazırlar=Kötü iş yapan, nasıl saklayacağını önceden düşünür.
        Nerede birlik, orada dirlik=Anlaşan insanların olduğu yerde huzur olur.
        Perşembenin gelişi çarşambadan bellidir=Bir işin nasıl biteceği başlangıcından anlaşılır.
        Su testisi su yolunda kırılır=İnsan hep uğraştığı tehlikeli işte zarar görür.
        Terzi kendi söküğünü dikemez=İnsan başkasına yaptığı işi kendine yapamaz.
        Vakit nakittir=Zaman para kadar değerlidir, boşa harcanmaz.
        Yalancının mumu yatsıya kadar yanar=Yalan kısa sürede ortaya çıkar.
        Meyve veren ağaç taşlanır=Başarılı insan çok eleştirilir.
        Boş çuval ayakta durmaz=Aç insan çalışamaz; bilgisi olmayan da ayakta kalamaz.
        Gün doğmadan neler doğar=Umudu kesmemeli, beklenmedik şeyler olabilir.
        Aç ayı oynamaz=Emeğinin karşılığını almayan iyi çalışmaz.
        Körle yatan şaşı kalkar=Kötülerle birlikte olan onlara benzer.
    """)

    private val DEYIM = oku("""
        ağzı açık kalmak=Çok şaşırmak.
        ağzı kulaklarına varmak=Çok sevinmek.
        ağzında bakla ıslanmamak=Sır saklayamamak.
        ağzından baklayı çıkarmak=Sakladığı şeyi sonunda söylemek.
        ağız birliği etmek=Aynı şeyi söylemek için anlaşmak.
        akıntıya kürek çekmek=Sonuç vermeyecek bir işe boşuna uğraşmak.
        aklı başından gitmek=Çok heyecanlanmak ya da korkmak, ne yapacağını bilememek.
        ayağını denk almak=Dikkatli davranmak.
        ayak uydurmak=Uyum sağlamak.
        ayakları yere basmak=Gerçekçi düşünmek.
        baltayı taşa vurmak=Farkında olmadan birini kıracak ya da yersiz söz söylemek.
        bardağı taşıran son damla=Sabrı tüketen son olay.
        başı dönmek=Dengesini yitirecek gibi olmak; bir şeyden çok etkilenmek.
        başından savmak=Birini ya da bir işi uydurma nedenle uzaklaştırmak.
        burnu havada olmak=Kendini beğenmiş olmak.
        burnundan solumak=Çok öfkeli olmak.
        burnunun dikine gitmek=Öğüt dinlemeyip bildiğini yapmak.
        burun kıvırmak=Beğenmemek, küçümsemek.
        can kulağıyla dinlemek=Çok dikkatli dinlemek.
        canı burnunda olmak=Çok yorgun ve bezgin olmak.
        çam devirmek=Farkında olmadan karşısındakini kıran bir söz söylemek.
        çantada keklik=Elde edilmesi kesin sayılan şey.
        çenesi düşük=Çok ve gereksiz konuşan.
        çileden çıkmak=Çok öfkelenmek, sabrı tükenmek.
        dil dökmek=Birini inandırmak için tatlı sözler söylemek.
        dilinde tüy bitmek=Aynı şeyi söylemekten usanmak.
        dili tutulmak=Şaşkınlık ya da korkudan konuşamamak.
        dört gözle beklemek=Çok istekle, sabırsızlıkla beklemek.
        ekmeğini taştan çıkarmak=En zor işlerden bile geçimini sağlamak.
        el ele vermek=Birlikte çalışmak, yardımlaşmak.
        eli açık olmak=Cömert olmak.
        eli ayağına dolaşmak=Telaştan ne yapacağını şaşırmak.
        eli kolu bağlı kalmak=Bir şey yapamaz durumda olmak.
        etekleri zil çalmak=Çok sevinmek.
        etekleri tutuşmak=Çok telaşlanmak.
        göz atmak=Kısaca bakmak.
        göz boyamak=Kötü bir şeyi iyi göstererek aldatmak.
        göz kulak olmak=Koruyup gözetmek.
        göz yummak=Bir yanlışı görmezden gelmek.
        gözden düşmek=Eski değerini ve ilgiyi yitirmek.
        gözden geçirmek=İncelemek, kontrol etmek.
        göze almak=Bir işin tehlikesini baştan kabul etmek.
        göze batmak=Dikkat çekip rahatsız etmek.
        gözü açılmak=Gerçeği görmek, deneyim kazanmak.
        gözü tok=Hırslı olmayan, elindekiyle yetinen.
        gözünde büyütmek=Bir şeyi olduğundan zor ya da önemli saymak.
        gözüne girmek=Birinin beğenisini kazanmak.
        havadan sudan konuşmak=Önemsiz şeylerden konuşmak.
        iki ayağını bir pabuca sokmak=Birini çok acele ettirip sıkıştırmak.
        ipe un sermek=Bir işi yapmamak için bahane uydurmak.
        içi içine sığmamak=Sevinçten ya da heyecandan yerinde duramamak.
        kafa yormak=Bir konu üzerinde çok düşünmek.
        kafası karışmak=Ne düşüneceğini bilememek.
        kaş yapayım derken göz çıkarmak=İyilik yapmaya çalışırken zarar vermek.
        kalbini kırmak=Üzmek, gücendirmek.
        kılı kırk yarmak=Çok titiz ve ayrıntılı davranmak.
        kırk yılda bir=Çok seyrek.
        kulağına küpe olmak=Aldığı dersi hiç unutmamak.
        kulak asmamak=Önem vermemek, dinlememek.
        kulak kabartmak=Belli etmeden dinlemeye çalışmak.
        kulak misafiri olmak=Yanında konuşulanı istemeden duymak.
        kulak vermek=Dikkatle dinlemek.
        küplere binmek=Çok öfkelenmek.
        lafı ağzında gevelemek=Açıkça söylememek.
        lafı gediğine koymak=Yerinde, etkili bir söz söylemek.
        pabucu dama atılmak=Yenisi gelince eski önemini yitirmek.
        pire için yorgan yakmak=Küçük bir şeye kızıp büyük zarara girmek.
        pişmiş aşa su katmak=Yoluna girmiş bir işi bozmak.
        saman altından su yürütmek=Gizlice iş çevirmek.
        sudan çıkmış balığa dönmek=Yeni bir ortamda ne yapacağını bilememek.
        sudan ucuz=Çok ucuz.
        suya düşmek=Bir tasarının gerçekleşmemesi.
        taş kesilmek=Şaşkınlıktan ya da korkudan kıpırdayamamak.
        tüyleri diken diken olmak=Korkudan, soğuktan ya da heyecandan ürpermek.
        yelkenleri suya indirmek=Direnmekten vazgeçip yumuşamak.
        yüreği ağzına gelmek=Birden çok korkmak.
        yüzü gülmek=Mutlu olmak.
        yüzünden düşen bin parça=Çok asık yüzlü.
        yola gelmek=Söz dinler, doğru davranır duruma gelmek.
        üstüne tuz biber ekmek=Bir acıyı ya da sıkıntıyı artırmak.
    """)

    private val HEPSI = ATASOZU + DEYIM
    private const val NE = "(?: (?:atasozu|atasozunun|deyimi|deyiminin|sozu|sozunun))?(?: (?:ne demek(?:tir)?|ne anlama gel\\w*|ne anlatir|ne anlatiyor|anlami(?: (?:ne|nedir))?|anlamini (?:soyle|acikla|yaz)\\w*(?: misin)?|nedir|acikla\\w*(?: misin)?))"

    /** "etekleri zil çaldı", "gözden düştü" gibi çekimli söyleyişte son sözün kökü yeter. */
    private fun ayni(soz: Soz, a: String): Boolean {
        if (soz.sade == a) return true
        if (soz in ATASOZU) return a.length >= 12 && (soz.sade.startsWith(a) || a.startsWith(soz.sade))
        val (x, y) = soz.sade.split(' ') to a.split(' ')
        if (x.size != y.size || x.size < 2 || x.dropLast(1) != y.dropLast(1)) return false
        val kok = x.last().removeSuffix("mak").removeSuffix("mek").trimEnd('a', 'e')
        return x.last() != kok && kok.length >= 2 && y.last().startsWith(kok)
    }

    fun bil(t: String): String? {
        Regex("(.{6,70}?)$NE").matchEntire(t)?.groupValues?.get(1)?.let { a -> HEPSI.firstOrNull { ayni(it, a) }?.let { return "\"${it.metin.replaceFirstChar { h -> h.titlecase(TR) }}\": ${it.anlam}" } }
        // "Göz ile ilgili deyimler", "içinde kulak geçen atasözleri", "bana beş deyim söyle".
        val m = Regex("(?:bana |icinde )*(?:(\\w{2,12})(?: (?:ile ilgili|gecen|hakkinda|kelimesi gecen|sozcugu gecen|olan))) (deyim|atasoz)\\w*(?: (?:soyle|yaz|ver|say|neler|goster|bul)\\w*)?(?: misin)?").matchEntire(t) ?: return null
        val aranan = m.groupValues[1]
        val l = (if (m.groupValues[2] == "deyim") DEYIM else ATASOZU).filter { s -> s.sade.split(' ').any { it.startsWith(aranan) || aranan.length >= 4 && it.startsWith(aranan.dropLast(1)) } }
        if (l.isEmpty()) return null
        return l.take(6).joinToString("\n") { "${it.metin.replaceFirstChar { h -> h.titlecase(TR) }}: ${it.anlam}" }
    }

    fun rastgele(deyim: Boolean, sec: (Int) -> Int): String = (if (deyim) DEYIM else ATASOZU).let { l -> l[sec(l.size)] }.let { "${it.metin.replaceFirstChar { h -> h.titlecase(TR) }}: ${it.anlam}" }

    /** Anlamı söylenir, üç seçenekten hangisi olduğu sorulur. */
    fun soru(sec: (Int) -> Int): Ogretmen.Soru {
        val bas = sec(DEYIM.size)
        val dogru = DEYIM[bas]
        // Yanlış şıklar listenin uzak yerlerinden: yan yana duranlar birbirine benziyor.
        val adim = DEYIM.size / 4 + sec(DEYIM.size / 4)
        val secenek = (1..DEYIM.size).asSequence().map { DEYIM[(bas + it * adim) % DEYIM.size] }.filter { it.anlam != dogru.anlam }.distinctBy { it.metin }.take(2).toMutableList()
        val yer = sec(3)
        secenek.add(yer, dogru)
        return Ogretmen.Soru(
            "Hangisi \"${dogru.anlam.trimEnd('.').replaceFirstChar { it.lowercase(TR) }}\" demek?\n" + secenek.withIndex().joinToString("\n") { (i, s) -> "${"ABC"[i]}) ${s.metin}" },
            listOf(dogru.sade, "${"abc"[yer]}", "${"abc"[yer]} sikki"), "Doğrusu ${"ABC"[yer]}: ${dogru.metin}.",
        )
    }
}
