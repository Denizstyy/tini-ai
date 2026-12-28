package com.tini.ai

/** Son harf oyununun kelimeleri ve "Ben kimim" ipuçları. */
internal object SozOyunu {
    val KELIMELER = ("araba armut ayna aslan anahtar ağaç ada altın arı ay balık bardak bulut bisiklet bal bahçe boya biber cam ceviz ceket cüzdan ceylan çanta çilek çiçek çorap çatal çadır deniz defter dağ dolap davul domates dondurma " +
        "elma ekmek ev eldiven erik etek ezgi elmas fil fındık fincan fener fırın flüt göl gemi gül güneş gözlük gitar gömlek horoz halı hamur havuç hazine harita ırmak ızgara ıspanak ıhlamur ışık ıslık iğne incir ip inek ipek ilaç iskele " +
        "jilet jeton jöle kalem kitap kedi kapı karpuz kaşık köprü kuş lamba limon lale leylek leblebi lahana masa makas mum muz merdiven martı mektup nar nehir nane nota nohut nilüfer orman oda okul otobüs oyuncak ok ocak ödül ördek örtü önlük öykü ökçe " +
        "papatya pencere peynir patates pamuk perde radyo resim roket rüya reçel raf robot saat sandalye sabun simit su süt soğan şemsiye şapka şeker şişe şiir şehir tavuk tarak tren top telefon tabak tuz uçak uçurtma uzay un uyku usta ütü üzüm ülke ünlü üçgen üflemek " +
        "vapur vazo vişne valiz vadi yıldız yumurta yaprak yoğurt yol yelken yüzük zeytin zil zebra zarf zürafa zeka zincir").split(' ').filter { it != "üflemek" && it != "ünlü" }

    private val TR = java.util.Locale.forLanguageTag("tr")
    /** Yazılan sözün küçük harfli hâli; tek kelime değilse boş. */
    fun kelime(soz: String): String? = soz.trim().trimEnd('.', '!', '?', ',').lowercase(TR).takeIf { k -> k.length in 2..20 && k.all(Char::isLetter) }
    /** "ğ" ile başlayan kelime yoktur; o zaman ondan önceki harf aranır. */
    fun sonHarf(k: String): Char = k.last { it != 'ğ' }
    /** Telefonda şapkasız yazan da oynayabilsin: ş ile s, ı ile i bir sayılır. */
    fun uyar(onceki: String, k: String) = sade(sonHarf(onceki).toString()) == sade(k.first().toString())
    fun sonraki(onceki: String, denen: Set<String>, sec: (Int) -> Int): String? {
        val l = KELIMELER.filter { it !in denen && uyar(onceki, it) }
        // Önce harfin tam aynısı.
        return l.filter { it.first() == sonHarf(onceki) }.ifEmpty { l }.takeIf { it.isNotEmpty() }?.let { it[sec(it.size)] }
    }

    /** Cevap, sonra zordan kolaya üç ipucu. */
    val KIMIM = """
        fil|Çok iyi bir hafızam var.|Kulaklarımla serinlerim.|Hortumum var.
        zürafa|Günde çok az uyurum.|Dilim koyu renkli ve uzundur.|Boynum çok uzundur.
        penguen|Kuşum ama uçamam.|Buzda karnımın üstünde kayarım.|Siyah beyaz giyinmiş gibiyim.
        ahtapot|Üç kalbim var.|Kanım mavidir.|Sekiz kolum var.
        arı|Dans ederek yol tarif ederim.|Çiçekten çiçeğe gezerim.|Bal yaparım.
        yarasa|Memeliyim ama uçarım.|Sesimin yankısıyla yolumu bulurum.|Baş aşağı uyurum.
        kaplumbağa|Çok uzun yaşarım.|Yavaş yürürüm.|Evimi sırtımda taşırım.
        deve|Uzun süre susuz kalabilirim.|Kumda batmadan yürürüm.|Sırtımda hörgüç var.
        kirpi|Geceleri gezerim.|Korkunca top olurum.|Sırtım dikenlidir.
        ay|Kendi ışığım yok.|Denizleri kabartırım.|Geceleri gökyüzünde görünürüm.
        güneş|Aslında bir yıldızım.|Işığım size yaklaşık sekiz dakikada gelir.|Doğudan doğar, batıdan batarım.
        satürn|Çok hafifim, yeterince büyük bir denizde yüzerdim.|Güneş'e yakınlıkta altıncıyım.|Halkalarımla ünlüyüm.
        mars|Güneş sisteminin en yüksek dağı bende.|İki küçük uydum var.|Kızıl gezegen derler.
        ankara|Keçim ve kedim ünlüdür.|Plakam 06.|Türkiye'nin başkentiyim.
        istanbul|Eski adlarımdan biri Bizantion.|İki kıtadayım.|Kız Kulesi bende.
        nemrut|Üstümde dev taş başlar var.|Gün doğumu izlemeye gelirler.|Adıyaman'da bir dağım.
        mısır|Firavunlar beni yönetti.|Nil içimden geçer.|Piramitler bende.
        japonya|Binlerce adadan oluşurum.|Fuji Dağı bende.|Başkentim Tokyo.
        edison|Ampulü kullanışlı hâle getirdim.|Fonografı yaptım.|Adım Thomas.
        einstein|1921 Nobel Fizik Ödülü benim.|Görelilik kuramını kurdum.|E=mc² denince akla gelirim.
        newton|Hareketin üç yasasını yazdım.|Kuvvet birimine adım verildi.|Yer çekimi ve elma öyküsüyle bilinirim.
        mimar sinan|Kayseriliyim, uzun yıllar baş mimarlık yaptım.|Ustalık eserim Edirne'dedir.|Selimiye ve Süleymaniye'yi yaptım.
        mehmet akif ersoy|Veterinerlik okudum.|Safahat benim kitabım.|İstiklal Marşı'nı yazdım.
        nasreddin hoca|Akşehir'de türbem var.|Göle maya çaldım.|Eşeğe ters binerim.
        buz|Suda yüzerim.|Isınınca kaybolurum.|Donmuş suyum.
        gölge|Işık olmadan yaşayamam.|Hep peşindeyim.|Öğlen kısalır, akşam uzarım.
        saat|Hep çalışırım ama yorulmam.|Kollarım var, elim yok.|Zamanı gösteririm.
        kitap|Yapraklarım var, ağaç değilim.|Konuşmadan anlatırım.|Kütüphanede yaşarım.
    """.trimIndent().lines().map { it.trim().split('|') }

    fun bildi(cevap: String, c: String): Boolean {
        val a = sade(cevap)
        val adlar = if (' ' in a) listOf(a, a.substringAfterLast(' ')) else listOf(a)
        return adlar.any { Regex("(?:(?:bence|sen|bu|galiba|cevap) )*${Regex.escape(it)}(?:sin|sun)?(?: (?:mi|mu)(?:sin|sun)?)?(?: (?:olabilir|galiba|bence))?").matches(c) }
    }
}
