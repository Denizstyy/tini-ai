package com.tini.ai

import java.time.LocalDateTime

/**
 * Söylenip sonra sorulan küçük şeyler: "Anahtarı çekmeceye koydum" / "Anahtarım nerede", Wi-Fi şifresi,
 * kardeşin yaşı, kitapta kalınan sayfa. "Aklımdakiler"de durur; oradan görünür ve silinir.
 */
class Hatira(private val hafiza: Notlar, private val simdi: () -> LocalDateTime) {
    fun yap(soz: String, t: String): String? = yer(soz, t) ?: wifi(soz, t) ?: yas(t) ?: sayfa(t) ?: olcu(t) ?: boy(t)

    /** [eskisi] olan satırların yerine [yeni] geçer. */
    private fun koy(yeni: String, eskisi: (String) -> Boolean): Boolean {
        val kalan = hafiza.oku().filterNot { eskisi(sade(it)) }
        if (kalan.size >= EN_COK_HAFIZA) return false
        hafiza.yaz(kalan + yeni.take(160))
        return true
    }

    private fun bul(uyar: (String) -> Boolean) = hafiza.oku().lastOrNull { uyar(sade(it)) }

    private fun yer(soz: String, t: String): String? {
        KOYDUM.matchEntire(t)?.takeIf { " nereye " !in it.value }?.let { m ->
            val (nesne, nereye) = m.destructured
            if (YAKINLAR.keys.any { nesne.startsWith(it) } || nesne.split(' ').any { it in SORU } || nereye.split(' ').any { it in SORU || it in YER_DEGIL }) return null
            val temiz = soz.trim().trimEnd('.', '!').replace(Regex("^(?:(?:az önce|şimdi|bugün|ben)\\s+)+", RegexOption.IGNORE_CASE), "").replaceFirstChar { it.lowercase(TR) }
            if (temiz.length > 90) return null
            return if (koy(temiz) { e -> KOYDUM.matchEntire(e)?.groupValues?.get(1)?.let { ayni(it, nesne) } == true }) "Aklımda. Nereye koyduğunu sorarsan söylerim." else DOLU
        }
        NEREDE.matchEntire(t)?.let { m ->
            val nesne = m.groupValues[1]
            val e = bul { e -> KOYDUM.matchEntire(e)?.groupValues?.get(1)?.let { ayni(it, nesne) } == true }
            if (e != null) return "Şöyle demiştin: \"$e\"."
            return if (Regex("(?:anahtar|cuzdan|gozlu|araba|canta|kitab|kulakli|saat|kumanda|defter|kimli)\\w*m").matches(nesne) || "koy" in t || "park" in t) "Bunu bana söylememiştin. \"Anahtarı çekmeceye koydum\" gibi söylersen aklımda tutarım." else null
        }
        return null
    }

    /** "anahtari" ile "anahtarim", "gozlugu" ile "gozluk" aynı şeydir. */
    private fun ayni(a: String, b: String): Boolean {
        val (x, y) = a.split(' ') to b.split(' ')
        if (x.size != y.size) return false
        return x.indices.all { i -> x[i] == y[i] || x[i].commonPrefixWith(y[i]).length.let { o -> o >= 3 && o >= minOf(x[i].length, y[i].length) - 1 && maxOf(x[i].length, y[i].length) - o <= 5 } }
    }

    /** Wi-Fi şifresi en az sekiz karakterdir; "şifresi nedir" kayıt sanılmaz. */
    private fun wifi(soz: String, t: String): String? {
        if (!Regex("(?:ev(?:in|imin)? )?(?:wifi|wi fi|vayfay|internet|modem)\\w*(?: \\w{1,3})? sifre.*").matches(t)) return null
        if (Regex(".*sifre(?:si|m|miz|sini|mizi|mi)?(?: (?:ne|neydi|nedir|kac|kacti|soyle\\w*|goster\\w*|hatirlat\\w*))(?: misin)?").matches(t)) {
            return bul { it.startsWith("wifi sifresi ") }?.let { "Wi-Fi şifren: ${it.substringAfter("şifresi ")}" } ?: "Bana söylememişsin. \"Wifi şifresi\" deyip ardından şifreyi yazarsan aklımda tutarım; internete göndermem."
        }
        val sifre = Regex("(?i)şifre\\p{L}*\\s*[:=]?\\s*(?:(?:kaydet|bu|şu|şudur|şöyle)\\s*[:=]?\\s+)?(\\S{8,63})(?:\\s+kaydet)?$").find(soz.trim())?.groupValues?.get(1) ?: return null
        if (sifre.all { it.isLetter() } && sade(sifre) == sifre && sifre.length < 10 && !Regex("(?i).*(?:kaydet|[:=]).*").matches(soz)) return null
        if (Regex("(?:degistir|unuttum|kirma|bulma|ogren|calis|goster|sifirla|nasil)\\w*").matches(sade(sifre))) return null
        return if (koy("wifi şifresi $sifre") { it.startsWith("wifi sifresi ") }) "Wi-Fi şifresini aklıma yazdım. İnternete göndermem." else DOLU
    }

    private fun yas(t: String): String? {
        Regex("$YAKIN(?: (?:bugun|artik|simdi))? (\\d{1,3}) yasin(?:da|a girdi|a basti)").matchEntire(t)?.let { m ->
            val (kim, n) = m.destructured
            if (n.toInt() !in 1..120) return null
            val ad = YAKINLAR.getValue(kim)
            return if (koy("$ad $n yaşında (${simdi().year})") { Regex("$kim \\d+ yasinda.*").matches(it) }) "Aklımda: $ad $n yaşında." else DOLU
        }
        val kim = Regex("$YAKIN kac yasinda(?:ydi)?").matchEntire(t)?.groupValues?.get(1) ?: return null
        val m = bul { Regex("$kim \\d+ yasinda.*").matches(it) }?.let { Regex("(\\d+) yaşında(?: \\((\\d{4})\\))?").find(it) }
        val ad = YAKINLAR.getValue(kim).replaceFirstChar { it.titlecase(TR) }
        if (m == null) return "Bana söylememiştin. \"$ad 12 yaşında\" gibi söylersen aklımda tutarım."
        val yil = m.groupValues[2].toIntOrNull()
        return if (yil == null || yil == simdi().year) "$ad ${m.groupValues[1]} yaşında." else "$yil yılında ${m.groupValues[1]} yaşında demiştin."
    }

    private fun sayfa(t: String): String? {
        val s = Regex("(?:(\\w+(?: \\w+)?) )??(?:kitab(?:in|imin|imda|ta)|kitapta|romanin|romanda)? ?(\\d{1,4}) (?:inci |nci |uncu |ncu |ci |cu )?(?:sayfa(?:da|sinda)(?:yim)?(?: kaldim)?)").matchEntire(t)
        if (s != null && (t.endsWith("kaldim") || t.endsWith("dayim"))) {
            return if (koy("kitabımın ${s.groupValues[2]}. sayfasında kaldım") { KALDIGI.matches(it) }) "Tamam, ${s.groupValues[2]}. sayfadasın. \"Kaçıncı sayfadayım\" dersen söylerim." else DOLU
        }
        if (!Regex("(?:kitab(?:in|imin|imda)|kitapta|romanin)? ?(?:kacinci|kac|hangi) sayfa(?:da|sinda)(?:yim|ydim| kaldim| kalmistim)").matches(t.trim())) return null
        return bul { KALDIGI.matches(it) }?.let { "${Regex("\\d+").find(it)!!.value}. sayfadasın." } ?: "Bana söylememiştin. \"45. sayfada kaldım\" dersen aklımda tutarım."
    }

    /** "Boyum 175", "ayakkabı numaram 42", "okul numaram 1234", "kan grubum A pozitif"; sonra "okul numaram kaç". */
    private fun olcu(t: String): String? {
        val m = Regex("(?:benim )?(${OLCULER.keys.joinToString("|")})(?: (?:artik|bu))?(?: (.+))?").matchEntire(t) ?: return null
        val ad = OLCULER.getValue(m.groupValues[1])
        val deger = m.groupValues[2]
        val kok = sade(ad)
        if (Regex("(?:kac(?:ti|di)?|ne(?:ydi|dir)?|soyle\\w*|hatirliyor musun)").matches(deger)) return bul { it.startsWith("$kok: ") || it.startsWith("$kok ") }?.let { "${ad.replaceFirstChar { c -> c.titlecase(TR) }}: ${it.substringAfter(": ")}." } ?: "Bana söylememiştin. \"${ad.replaceFirstChar { c -> c.titlecase(TR) }.let { x -> if (x == "Kan grubun") "Kan grubum A pozitif" else x.dropLast(1) + "m 42" }}\" gibi söylersen aklımda tutarım.".takeIf { deger.isNotEmpty() }
        val yazi = if (kok == "kan grubun") Regex("(a|b|ab|0|sifir) ?(?:rh ?)?(pozitif|negatif|arti|eksi)").matchEntire(deger)?.let { x -> x.groupValues[1].uppercase().replace("SIFIR", "0") + if (x.groupValues[2] in setOf("pozitif", "arti")) " pozitif" else " negatif" }
            else Regex("(\\d{1,3}(?:[.,]\\d{1,2})?|\\d{1,8})(?: (?:cm|santim|kilo|kg|numara))?(?: (?:oldu|kaydet|unutma))?").matchEntire(deger)?.groupValues?.get(1)
        return if (yazi == null) null else if (koy("$ad: $yazi") { it.startsWith("$kok: ") || it.startsWith("$kok ") }) "Aklımda: $ad $yazi." else DOLU
    }

    /** Cevap boyu: zihin aklındakileri her sözde okuduğundan oraya yazılması yeter. */
    private fun boy(t: String): String? {
        val m = Regex("(?:bana |lutfen |artik |bundan sonra |hep )*(?:daha )?(kisa|uzun|ayrintili|detayli|normal)(?: kisa)? (?:cevap(?:lar)? ver|cevapla|konus|yaz|anlat)(?:ir misin)?(?: artik| hep| bundan sonra)?").matchEntire(t) ?: return null
        val kalan = hafiza.oku().filterNot { it in BOYLAR }
        return when (m.groupValues[1]) {
            "normal" -> { hafiza.yaz(kalan); "Tamam, her zamanki gibi konuşurum." }
            "kisa" -> if (koy(KISA) { it == sade(KISA) || it == sade(UZUN) }) "Tamam, kısa keserim. Vazgeçersen \"normal cevap ver\" de." else DOLU
            else -> if (koy(UZUN) { it == sade(KISA) || it == sade(UZUN) }) "Tamam, daha ayrıntılı anlatırım; biraz daha uzun sürer. Vazgeçersen \"normal cevap ver\" de." else DOLU
        }
    }

    companion object {
        private val KOYDUM = Regex("(?:(?:az once|simdi|bugun|ben) )*(\\w{3,}(?: \\w{3,})??) ((?:\\w+ ){0,4}\\w*(?:[ae]|da|de|ta|te)) (?:koydum|biraktim|sakladim|park ettim|astim|kaldirdim)")
        private val NEREDE = Regex("(?:benim )?(\\w{3,}(?: \\w{3,})??) (?:nerede(?:ydi)?|nereye (?:koydum|koymustum|biraktim|birakmistim|sakladim|saklamistim|park ettim|park etmistim))(?: (?:biliyor|hatirliyor) musun)?")
        private val SORU = setOf("ne", "nereye", "kim", "neden", "niye", "nasil", "mi", "hangi", "kendimi", "onu", "bunu", "sunu", "yarida", "bir")
        private val YER_DEGIL = setOf("ortaya", "yarina", "sonraya", "haftaya", "bosa", "hale", "duruma", "sigara", "sigaraya", "isteye")
        private val YAKINLAR = mapOf(
            "annem" to "annem", "babam" to "babam", "abim" to "abim", "ablam" to "ablam", "kardesim" to "kardeşim", "dedem" to "dedem", "ninem" to "ninem", "anneannem" to "anneannem", "babaannem" to "babaannem",
            "halam" to "halam", "teyzem" to "teyzem", "dayim" to "dayım", "amcam" to "amcam", "kuzenim" to "kuzenim", "yegenim" to "yeğenim", "kedim" to "kedim", "kopegim" to "köpeğim",
        )
        private val YAKIN = "(${YAKINLAR.keys.joinToString("|")})"
        private val OLCULER = mapOf("boyum" to "boyun", "kilom" to "kilon", "ayakkabi numaram" to "ayakkabı numaran", "okul numaram" to "okul numaran", "ogrenci numaram" to "öğrenci numaran", "kan grubum" to "kan grubun", "beden numaram" to "beden numaran", "yuzuk olcum" to "yüzük ölçün")
        private val KALDIGI = Regex("kitabimin \\d+ sayfasinda kaldim")
        private const val KISA = "cevapların kısa olmasını isterim, bir iki cümle yeter"
        private const val UZUN = "cevapların ayrıntılı olmasını isterim"
        private val BOYLAR = setOf(KISA, UZUN)
        private const val EN_COK_HAFIZA = Eller.EN_COK_HAFIZA
        /** Yalnız sorulunca lazım olanlar zihne gitmez: her sözde okunup cevabı geciktirirlerdi. */
        fun zihneLazim(satir: String) = sade(satir).let { !KOYDUM.matches(it) && !KALDIGI.matches(it) && !it.startsWith("wifi sifresi ") && !satir.startsWith(Eller.DOGUM) && OLCULER.values.none { o -> it.startsWith(sade(o) + " ") } }
        private const val DOLU = "Aklımda yer kalmadı. Ayarlar'da \"Aklımdakiler\"den birini sil, sonra yine söyle."
    }
}
