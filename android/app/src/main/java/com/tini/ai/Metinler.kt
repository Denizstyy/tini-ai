package com.tini.ai

/** Harfi harfine söylenmesi gereken metinler: küçük model bunları uyduruyor. İkisi de kamu malıdır. */
object Metinler {
    private val MARS = """
        Korkma, sönmez bu şafaklarda yüzen al sancak;
        Sönmeden yurdumun üstünde tüten en son ocak.
        O benim milletimin yıldızıdır, parlayacak;
        O benimdir, o benim milletimindir ancak.

        Çatma, kurban olayım, çehreni ey nazlı hilâl!
        Kahraman ırkıma bir gül! Ne bu şiddet, bu celâl?
        Sana olmaz dökülen kanlarımız sonra helâl.
        Hakkıdır, Hakk'a tapan milletimin istiklâl.

        Ben ezelden beridir hür yaşadım, hür yaşarım.
        Hangi çılgın bana zincir vuracakmış? Şaşarım!
        Kükremiş sel gibiyim, bendimi çiğner, aşarım.
        Yırtarım dağları, enginlere sığmam, taşarım.

        Garbın âfâkını sarmışsa çelik zırhlı duvar,
        Benim iman dolu göğsüm gibi serhaddim var.
        Ulusun, korkma! Nasıl böyle bir imanı boğar,
        "Medeniyet" dediğin tek dişi kalmış canavar?

        Arkadaş! Yurduma alçakları uğratma sakın.
        Siper et gövdeni, dursun bu hayâsızca akın.
        Doğacaktır sana va'dettiği günler Hakk'ın.
        Kim bilir, belki yarın, belki yarından da yakın.

        Bastığın yerleri "toprak" diyerek geçme, tanı:
        Düşün altındaki binlerce kefensiz yatanı.
        Sen şehit oğlusun, incitme, yazıktır, atanı:
        Verme, dünyaları alsan da bu cennet vatanı.

        Kim bu cennet vatanın uğruna olmaz ki feda?
        Şüheda fışkıracak toprağı sıksan, şüheda!
        Canı, cananı, bütün varımı alsın da Huda,
        Etmesin tek vatanımdan beni dünyada cüda.

        Ruhumun senden İlâhî, şudur ancak emeli:
        Değmesin mabedimin göğsüne namahrem eli.
        Bu ezanlar ki şehadetleri dinin temeli,
        Ebedî yurdumun üstünde benim inlemeli.

        O zaman vecd ile bin secde eder, varsa, taşım.
        Her cerihamdan, İlâhî, boşanıp kanlı yaşım,
        Fışkırır ruh-ı mücerret gibi yerden na'şım.
        O zaman yükselerek arşa değer belki başım.

        Dalgalan sen de şafaklar gibi ey şanlı hilâl!
        Olsun artık dökülen kanlarımın hepsi helâl.
        Ebediyen sana yok, ırkıma yok izmihlâl.
        Hakkıdır, hür yaşamış bayrağımın hürriyet;
        Hakkıdır, Hakk'a tapan milletimin istiklâl!
    """.trimIndent().split("\n\n")

    private val HITABE = """
        Ey Türk gençliği! Birinci vazifen, Türk istiklâlini, Türk cumhuriyetini, ilelebet muhafaza ve müdafaa etmektir.

        Mevcudiyetinin ve istikbalinin yegâne temeli budur. Bu temel, senin en kıymetli hazinendir. İstikbalde dahi, seni bu hazineden mahrum etmek isteyecek dâhilî ve haricî bedhahların olacaktır. Bir gün, istiklâl ve cumhuriyeti müdafaa mecburiyetine düşersen, vazifeye atılmak için, içinde bulunacağın vaziyetin imkân ve şeraitini düşünmeyeceksin. Bu imkân ve şerait, çok namüsait bir mahiyette tezahür edebilir. İstiklâl ve cumhuriyetine kastedecek düşmanlar, bütün dünyada emsali görülmemiş bir galibiyetin mümessili olabilirler. Cebren ve hile ile aziz vatanın bütün kaleleri zapt edilmiş, bütün tersanelerine girilmiş, bütün orduları dağıtılmış ve memleketin her köşesi bilfiil işgal edilmiş olabilir. Bütün bu şeraitten daha elim ve daha vahim olmak üzere, memleketin dâhilinde iktidara sahip olanlar gaflet ve dalâlet ve hatta hıyanet içinde bulunabilirler. Hatta bu iktidar sahipleri, şahsi menfaatlerini müstevlilerin siyasi emelleriyle tevhit edebilirler. Millet, fakr u zaruret içinde harap ve bitap düşmüş olabilir.

        Ey Türk istikbalinin evlâdı! İşte, bu ahval ve şerait içinde dahi vazifen, Türk istiklâl ve cumhuriyetini kurtarmaktır. Muhtaç olduğun kudret, damarlarındaki asil kanda mevcuttur.
    """.trimIndent()

    private const val OKU = "(?: (?:oku\\w*|soyle\\w*|yaz\\w*|goster\\w*|ver\\w*|sozleri|metni|tamami\\w*|hepsi\\w*|tam metni|nasil(?:di)?|ne|neydi|nedir|bana|lutfen))*(?: misin)?"

    fun bil(soz: String): String? {
        val t = Sayilar.rakamla(soz)
        if (Regex("(?:bana )?(?:ataturkun |ataturk un )?genclige hitabe(?:si|yi|sini|nin)?$OKU").matches(t)) return HITABE
        if (!Regex("istiklal mars").containsMatchIn(t)) return null
        val ad = "(?:bana )?istiklal mars(?:i|ini|inin|imizin|imizi|imiz)?(?: n?in| ni| i)?"
        val sira = mapOf("ilk" to 1, "birinci" to 1, "ikinci" to 2, "ucuncu" to 3, "dorduncu" to 4, "besinci" to 5, "altinci" to 6, "yedinci" to 7, "sekizinci" to 8, "dokuzuncu" to 9, "onuncu" to 10, "son" to 10)
        Regex("$ad ilk (\\d{1,2}) kita\\w*$OKU").matchEntire(t)?.let { return MARS.take(it.groupValues[1].toInt().coerceIn(1, 10)).joinToString("\n\n") }
        Regex("$ad (?:(\\d{1,2}) ?(?:inci|nci|uncu|ncu|ci|cu)?|(${sira.keys.joinToString("|")})) kita\\w*$OKU").matchEntire(t)?.let { m ->
            val n = m.groupValues[1].toIntOrNull() ?: sira.getValue(m.groupValues[2])
            if (m.groupValues[1].isNotEmpty() && n == 10 && !Regex("10 ?(?:uncu|ncu|cu)").containsMatchIn(t)) return MARS.joinToString("\n\n")
            return MARS.getOrNull(n - 1) ?: "İstiklal Marşı on kıta."
        }
        if (Regex("$ad (?:kac kita|toplam kac kita)(?:dir|dan olusur|dan olusuyor)?").matches(t)) return "İstiklal Marşı on kıta, kırk bir dize. Törenlerde ilk iki kıtası söylenir."
        if (Regex("$ad(?: (?:tamamini|hepsini|butun kitalari\\w*|tum kitalari\\w*))$OKU").matches(t)) return MARS.joinToString("\n\n")
        if (Regex("$ad$OKU").matches(t) && !t.endsWith("nedir")) return MARS.take(2).joinToString("\n\n") + "\n\nOn kıtanın hepsi için \"İstiklal Marşı'nın tamamını oku\" de."
        return null
    }
}
