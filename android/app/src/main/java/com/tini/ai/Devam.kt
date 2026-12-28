package com.tini.ai

/**
 * Bir önceki söze yaslanan kısa sözler: "bir tane daha", "yumurta da ekle", "peki Fransa'nın", "ona 6 ekle", "yok 8 olsun".
 * Kendi başına anlamı olmayan sözü tam söze çevirir; gerisini aynı kurallar yapar. İlgisi yoksa null.
 */
internal object Devam {
    /** [ilk]: konuyu açan söz ("bilmece sor"), [cevap]: Tini'nin son cevabı. */
    fun ac(soz: String, t: String, ilk: String, ilkT: String, cevap: String): String? {
        if (t.isEmpty() || t.length > 60) return null
        return birDaha(t, ilk, ilkT) ?: listeye(soz, t, cevap) ?: dahaCok(t, ilk, ilkT) ?: hesapla(t, cevap) ?: acKapat(t, ilkT) ?: borcOdendi(t, cevap) ?: sorulaniSil(t, ilkT) ?: yarim(soz, t, ilk, ilkT, cevap) ?: ayniKonu(soz, t, ilk, ilkT, cevap) ?: peki(soz, t, ilkT, cevap)
    }

    fun dahaOlur(ilkT: String) = TEKRARLANIR.containsMatchIn(ilkT)

    private fun birDaha(t: String, ilk: String, ilkT: String): String? =
        if (dahaOlur(ilkT) && Regex("(?:(?:hadi|haydi|bana|peki) )*(?:(?:bir|1|bi) (?:tane )?daha|(?:bir )?baska(?:si|sini| (?:bir )?tane)?|(?:bir )?baskasi(?:ni)?|yine|yeniden|sonraki|siradaki|yenisi(?:ni)?)(?: (?:anlat|sor|soyle|ver|at|oner|oku|sec|yaz|bul|olsun|var mi|yok mu))?(?: misin)?").matches(t)) ilk else null

    private fun listeye(soz: String, t: String, cevap: String): String? {
        if (!Regex("^(?:Listeye ekledim|Listeden çıkardım|Alışveriş listen)").containsMatchIn(cevap)) return null
        if (Regex("\\b(?:liste\\w*|alarm\\w*|not|notu?|hatirlat\\w*|sinav\\w*|odev\\w*|ders\\w*|takvim\\w*|dakika|saat|foto\\w*|resim|onu|bunu|hepsini|ne|nasil|neden|niye|kim|hangi\\w*|m[iu]|son)\\b").containsMatchIn(t)) return null
        val s = soz.trim().trimEnd('.', '!')
        Regex("^(?:(?:bir de|ayrıca|bi de)\\s+)?(.{2,60}?)(?:\\s+d[ae])?\\s+(?:ekle|al|yaz|ekler misin|lazım|gerek)$", RegexOption.IGNORE_CASE).find(s)?.let { return "listeye ${it.groupValues[1]} ekle" }
        Regex("^(?:bir de|bi de|ayrıca)\\s+(\\p{L}{2,20}(?:\\s\\p{L}{2,20})?)$", RegexOption.IGNORE_CASE).find(s)?.let { return "listeye ${it.groupValues[1]} ekle" }
        Regex("^(.{2,60}?)\\s+(?:çıkar|sil|kaldır|çıkarır mısın)$", RegexOption.IGNORE_CASE).find(s)?.let { return "listeden ${it.groupValues[1]} çıkar" }
        return null
    }

    /** "Bugün 50 soru çözdüm" sonrası "20 daha çözdüm". */
    private fun dahaCok(t: String, ilk: String, ilkT: String): String? {
        val m = Regex("(\\d{1,4}) (?:\\w+ )?daha (coz|oku|ic|calis|yuru|harca)\\w*").matchEntire(t) ?: return null
        if (!Regex("\\b${m.groupValues[2]}(?:tum|dum|dim|tim|udum|um|stim|dim)\\b").containsMatchIn(ilkT)) return null
        val sayi = SAYI.findAll(ilk).toList().singleOrNull() ?: return null
        return ilk.replaceRange(sayi.range, m.groupValues[1])
    }

    /** "Ali'ye 50 lira borç verdim" sonrası "20'sini verdi". */
    private fun borcOdendi(t: String, cevap: String): String? {
        val ad = Regex("^(?:Yazdım\\. )?(\\p{L}+) sana \\d").find(cevap)?.groupValues?.get(1) ?: return null
        val m = Regex("(?:bana )?(\\d{1,6}) ?(?:lira\\w*|tl)?(?: ?(?:si|sini|i|ini|u|unu))? (?:geri )?(?:verdi|odedi|getirdi|yolladi)").matchEntire(t)
        return if (m != null) "$ad ${m.groupValues[1]} lira ödedi" else if (Regex("(?:hepsini |borcunu |tamamini )(?:geri )?(?:verdi|odedi|getirdi)|odedi").matches(t)) "$ad borcunu ödedi" else null
    }

    /** Eksiği tamamlanan sözler: "kaç kaldı", "bitti", "yok babamı". */
    private fun yarim(soz: String, t: String, ilk: String, ilkT: String, cevap: String): String? {
        Regex("(?:(\\d{1,3}|bir) )?(bardak|sayfa|soru) daha").matchEntire(t)?.let { m ->
            val n = m.groupValues[1].let { if (it.isEmpty() || it == "bir") "1" else it }
            when (m.groupValues[2]) {
                "bardak" -> if ("su ictim" in ilkT) return "$n bardak su içtim"
                "sayfa" -> if (Regex("\\bsayfa\\b").containsMatchIn(ilkT) && Regex("\\boku\\w*").containsMatchIn(ilkT)) return "$n sayfa kitap okudum"
                else -> if ("soru cozdum" in ilkT) return "$n soru çözdüm"
            }
        }
        if (Regex("(?:onu |sayaci )?(?:iptal|iptal et|durdur|kapat|bitir)").matches(t) && "sayacı başlattım" in cevap) return "sayacı kapat"
        if (Regex("(?:bir )?(sonraki|siradaki|onceki)(?:ni|si|ne)?(?: (?:gec|ac|cal|sarki|sarkiya gec))*|gec|degistir").matches(t) && Regex("\\b(?:sarki|muzi[kg]|parca)\\w*").containsMatchIn(ilkT)) return if ("onceki" in t) "önceki şarkı" else "sonraki şarkı"
        // "Sesi aç" sonrası "biraz daha", "çok oldu".
        Regex("^(?:tini )?(?:muzigin |medya |telefonun )?sesi (?:biraz |az )?(ac|yukselt|artir|kis|azalt)\\w*(?: misin)?$").find(ilkT)?.let { m ->
            val ac = m.groupValues[1] in setOf("ac", "yukselt", "artir")
            if (Regex("(?:biraz |az |bi tik |bir tik )?daha(?: (?:ac|kis|artir|azalt))?|yetmedi|biraz daha").matches(t)) return if ("kis" in t || "azalt" in t || !ac && !t.endsWith(" ac")) "sesi kıs" else "sesi aç"
            if (Regex("(?:cok|fazla|biraz fazla|cok fazla) (?:oldu|actin|kistin|yuksek|az)|fazla").matches(t)) return if (ac) "sesi kıs" else "sesi aç"
        }
        Regex("(.+?) (?:ne zaman|nerede|kac yilinda|hangi yil) (?:dogdu|oldu|olmus|dogmus)").matchEntire(ilkT)?.let { m -> if (Regex("(?:peki )?(?:nerede|ne zaman|kac yilinda|kac yasinda) (?:dogdu|oldu|dogmus|olmus)").matches(t)) return "${m.groupValues[1]} ${t.removePrefix("peki ")}" }
        if ("edefin" in cevap && Regex("(?:ne kadar|kac(?: soru| sayfa| dakika)?) (?:kaldi|var)").matches(t)) return "hedefime ne kadar kaldı"
        Regex("(\\d{1,3}) (dakika|saat) ((?:\\w+ ){0,2})calisacagim").matchEntire(ilkT)?.let { m -> if (Regex("bitti|bitirdim|tamamladim|tamam bitti|calistim").matches(t)) return "${m.groupValues[1]} ${m.groupValues[2]} ${m.groupValues[3]}çalıştım" }
        Regex("^(?:yok|hayır|pardon|yanlış)[\\s,]+(\\p{L}{2,20}(?:\\s\\p{L}{2,20})?)$", RegexOption.IGNORE_CASE).find(soz.trim().trimEnd('.', '!'))?.let { m ->
            if (Regex("^\\p{L}+(?:\\s\\p{L}+)?\\s+ara$", RegexOption.IGNORE_CASE).matches(ilk.trim()) && Regex("[ıiuü]$").containsMatchIn(m.groupValues[1])) return "${m.groupValues[1]} ara"
        }
        return null
    }

    /** Aynı konuda ikinci söz: "onu cumaya al", "2 ekmek de", "bir de 8'de", "fizikten 60", "10 daha", "nüfusu kaç". */
    private fun ayniKonu(soz: String, t: String, ilk: String, ilkT: String, cevap: String): String? {
        val ham = soz.trim().trimEnd('.', '!', '?')
        Regex("^(?:Düzelttim\\. )?Yazdım: (.{2,40}?) (sınav|ödev)ı?i?,").find(cevap)?.let { m ->
            val (ad, tur) = m.destructured
            val iyelik = if (tur == "sınav") "sınavı" else "ödevi"
            if (Regex("(?:ona )?kac gun (?:kaldi|var)").matches(t)) return "$ad ${iyelik}${if (tur == "sınav") "na" else "ne"} kaç gün kaldı"
            if (Regex("ne zaman(?:di)?").matches(t)) return "$ad ${iyelik}m ne zaman"
            if (Regex("(?:onu |bunu )(?:sil|iptal et|kaldir)").matches(t)) return "$ad ${iyelik}${if (tur == "sınav") "nı" else "ni"} sil"
            Regex("(?:onu |bunu )(.{3,25}) (?:al|ertele|kaydir|tasi|yap|cek)").matchEntire(t)?.let { return "$ad $iyelik ${it.groupValues[1]} ertelendi" }
        }
        if (Regex("^(?:Listeye ekledim|Listeden çıkardım|Alışveriş listen)").containsMatchIn(cevap)) {
            Regex("^(\\d{1,2}(?:\\s\\p{L}{2,15}){1,2})\\s+d[ae]$", RegexOption.IGNORE_CASE).find(ham)?.let { return "listeye ${it.groupValues[1]} ekle" }
            if (Regex("(?:geriye )?kac (?:sey|tane|urun) (?:kaldi|var)").matches(t)) return "listemde kaç şey var"
            if (Regex("(?:hepsini|tamamini|listeyi) (?:sil|temizle|bosalt)").matches(t)) return "alışveriş listesini temizle"
        }
        if (cevap.startsWith("Alarmı")) Regex("(?:bir de|bi de|ayrica) (?:saat )?(\\d{1,2}(?:[.:]\\d{2}| bucuk)?)(?: ?(?:de|da|te|ta|e|a|ye|ya))?(?: (?:kur|olsun|uyandir))?").matchEntire(t)?.let { m ->
            return "${Regex("\\b(?:yarin|her gun|hafta ici)\\b").find(ilkT)?.value?.plus(" ").orEmpty()}${if ("aksam" in ilkT) "akşam " else ""}${m.groupValues[1]} alarm kur"
        }
        if (Regex("\\w+ (?:dan|den|tan|ten)? ?\\d{1,3} aldim|\\w+(?:dan|den|tan|ten) \\d{1,3}(?: aldim)?").containsMatchIn(ilkT)) {
            if (Regex("(?:(?:bir de|ve) )?\\w{3,15}(?:dan|den|tan|ten) (?:de |da )?(?:\\d{1,2}|100)").matches(t)) return "$ham aldım"
        }
        Regex("(\\d{1,4}) (?:tane )?daha").matchEntire(t)?.let { m ->
            if (Regex("^(?:bugun |simdi )?\\d{1,4} (?:\\w+ ){1,2}(?:cozdum|okudum|ictim|calistim|yurudum|kostum|harcadim)$").matches(ilkT)) SAYI.findAll(ilk).toList().singleOrNull()?.let { return ilk.replaceRange(it.range, m.groupValues[1]) }
        }
        // "Fransa'nın başkenti" sonrası "nüfusu kaç": konu aynı ülke.
        if (Regex("(?:onun |peki )?(?:nufusu|baskenti|para birimi|dili|resmi dili|yuzolcumu|kitasi|plakasi|telefon kodu|bolgesi)(?: (?:ne|neresi|kac|nedir))?").matches(t))
            Regex("^(\\p{L}{3,20}['’]?(?:n[ıiuü]n|[ıiuü]n)?)\\s+(?:başkenti|nüfusu|para birimi|dili|resmi dili|plakası|telefon kodu|bölgesi|yüzölçümü)", RegexOption.IGNORE_CASE).find(ilk.trim())?.let { return "${it.groupValues[1]} ${ham.removePrefix("onun ").removePrefix("peki ")}" }
        return null
    }

    /** "Fizik sınavım ne zaman" sonrası "onu sil". */
    private fun sorulaniSil(t: String, ilkT: String): String? =
        if (!Regex("(?:onu |bunu )(?:sil|iptal et|kaldir)\\w*").matches(t)) null else Regex("(\\w+(?: \\w+)?) (sinav|odev)(?:i|im)? ne zaman.*").matchEntire(ilkT)?.let { m -> "${m.groupValues[1]} ${if (m.groupValues[2] == "sinav") "sınavını" else "ödevini"} sil" }

    private fun hesapla(t: String, cevap: String): String? {
        val n = Regex("^Sonuç (-?\\d+(?:,\\d+)?)\\.").find(cevap)?.groupValues?.get(1) ?: return null
        val s = t.replace(Regex("^(?:(?:simdi|peki|ona|buna|onu|bunu|sonuca|sonucu|sonuctan|ondan|bundan|uzerine|onun|bunun|sonucun) )+"), "")
        Regex("(\\d{1,9}) (?:daha )?(?:ekle|topla|arti)\\w*(?: misin)?|arti (\\d{1,9})(?: kac\\w*)?").matchEntire(s)?.let { return "$n + ${it.ilki()}" }
        Regex("(\\d{1,9}) (?:i |u )?(?:cikar|eksilt)\\w*(?: misin)?|eksi (\\d{1,9})(?: kac\\w*)?").matchEntire(s)?.let { return "$n - ${it.ilki()}" }
        Regex("(\\d{1,9}) ?(?:le |la |ile )?carp\\w*(?: misin)?|(?:carpi|kere) (\\d{1,9})(?: kac\\w*)?").matchEntire(s)?.let { return "$n x ${it.ilki()}" }
        Regex("(\\d{1,9}) ?(?:e |a |ye |ya )?bol\\w*(?: misin)?|bolu (\\d{1,9})(?: kac\\w*)?").matchEntire(s)?.let { return "$n / ${it.ilki()}" }
        Regex("yuzde (\\d{1,3}) ?(?:si|i|u|su)?(?: (?:kac|ne)\\w*)?").matchEntire(s)?.let { return "$n x ${it.ilki()} / 100" }
        return when {
            Regex("yarisi(?: (?:kac|ne)\\w*)?").matches(s) -> "$n / 2"
            Regex("(?:2 kati|iki kati|iki katini al)(?: (?:kac|ne)\\w*)?").matches(s) -> "$n x 2"
            Regex("karesi(?: (?:kac|ne)\\w*)?|karesini al").matches(s) -> "$n x $n"
            else -> null
        }
    }

    private fun MatchResult.ilki() = groupValues.drop(1).first { it.isNotEmpty() }

    private fun acKapat(t: String, ilkT: String): String? {
        val ad = Regex("\\b(fener|flas|muzi[kg]|wifi|bluetooth)\\w* (?:ac|kapat|kapa|yak|sondur|cal|durdur)\\w*(?: misin)?$").find(ilkT)?.groupValues?.get(1) ?: return null
        val f = Regex("(?:(?:geri|tekrar|yine|yeniden|simdi|onu|artik) )*(ac|kapat|kapa|sondur|yak|durdur|baslat)(?: (?:artik|simdi|geri|tekrar))*(?: misin)?").matchEntire(t)?.groupValues?.get(1) ?: return null
        val acik = f == "ac" || f == "yak" || f == "baslat"
        return when (ad) {
            "fener", "flas" -> if (acik) "feneri aç" else "feneri kapat"
            "wifi" -> if (acik) "wifi aç" else "wifi kapat"
            "bluetooth" -> if (acik) "bluetooth aç" else "bluetooth kapat"
            else -> if (acik) "müzik çal" else "müziği durdur"
        }
    }

    /** "İspanya'nın başkenti ne" sonrası "peki Fransa'nın". Yalnız "peki", "ya" ile: başka söz yeni konudur. */
    private fun peki(soz: String, t: String, ilkT: String, cevap: String): String? {
        val m = Regex("^(?:peki(?:\\s+ya)?|ya|e\\s+peki|peki\\s+o\\s+zaman)[\\s,]+(.{2,40}?)[\\s?.!]*$", RegexOption.IGNORE_CASE).find(soz.trim()) ?: Regex("^(.{2,40}?)[\\s,]+peki[\\s?.!]*$", RegexOption.IGNORE_CASE).find(soz.trim()) ?: return null
        val x = m.groupValues[1].trim()
        if (sade(x).split(' ').size > 3 || Regex("^(?:tamam|olur|oldu|sen|ben|neden|niye|nasil|ne|sonra|simdi|anladim|o|bu|tesekkur\\w*|sag ol|hayir|evet)\\b").containsMatchIn(sade(x))) return null
        Regex("\\d+(?:[.,]\\d+)? (\\w+) kac (\\w+)").matchEntire(ilkT)?.let { m -> if (Regex("\\d+(?:[.,]\\d+)?(?: \\w+)?").matches(sade(x))) return if (' ' in x) "$x kaç ${m.groupValues[2]}" else "$x ${m.groupValues[1]} kaç ${m.groupValues[2]}" }
        return KONU.firstOrNull { it.first.containsMatchIn(ilkT) }?.second?.replace("X", x) ?: if (cevap.startsWith("İngilizcesi")) "$x ingilizce" else null
    }

    private val KONU: List<Pair<Regex, String>> = listOf(
        "\\bbaskent" to "X başkenti", "\\bnufus" to "X nüfusu", "\\bplaka" to "X plakası", "\\btelefon kodu|\\balan kodu" to "X telefon kodu", "\\bpara birimi" to "X para birimi",
        "\\bes anlam" to "X eş anlamlısı", "\\bzit anlam" to "X zıt anlamlısı", "\\bkac hece" to "X kaç hece", "\\bkac harf" to "X kaç harfli",
        "\\bingilizce" to "X ingilizce", "\\bhava\\b|\\byagmur|\\bsemsiye|\\bne giy" to "X hava nasıl",
        "\\b(?:derslerim|hangi ders|ne dersim|dersim var|dersler)\\b" to "X derslerim ne", "\\bortalama" to "X ortalamam kaç", "\\bsinavim ne zaman|\\bsinavi ne zaman" to "X sınavım ne zaman",
        "\\b(?:dolar|euro|avro|sterlin|altin)\\w* (?:kac|ne kadar)" to "X kaç", "\\bkalori" to "X kaç kalori", "\\bnedir$|\\bne demek$" to "X nedir", "\\bnasil yapilir|\\btarifi" to "X nasıl yapılır", "\\bgunlerden ne|\\bayin kaci" to "X günlerden ne", "\\bkac gun (?:var|kaldi)" to "X kaç gün var",
    ).map { (k, v) -> Regex(k) to v }

    private val TEKRARLANIR = Regex("\\b(?:mesaji|sozu|yazisi|sozleri|bio|biyografi)\\b|\\b(?:fikra\\w*|bilmece\\w*|atasoz\\w*|deyim\\w*|saka|ilginc|enteresan|bilgi|masal\\w*|hikaye|siir|zar|yazi tura|yazi mi tura mi|rastgele|renk|sifre|parola|kelime ogret|oner\\w*|tarih testi|soru sor|sayi (?:tut|sec|soyle)|bir sey ogret|guzel soz|ozlu soz|tekerleme)\\b")

    private val SAYI = Regex("\\d+(?:[.:,]\\d+)?")
    private const val AYLAR = "ocak|şubat|mart|nisan|mayıs|haziran|temmuz|ağustos|eylül|ekim|kasım|aralık"
    private const val GUNLER = "bugün|yarın|öbür gün|pazartesi|salı|çarşamba|perşembe|cumartesi|cuma|pazar"

    /**
     * "Yok 8 olsun", "yanlış, 90 olacaktı", "yok 6 ocak", "cuma olsun": son yapılan işi düzeltilmiş olarak yeniden söyler.
     * Yerine konacak şey [oncekiSoz] içinde bir tane değilse karışmaz.
     */
    fun duzelt(soz: String, t: String, oncekiSoz: String): String? {
        val once = if (oncekiSoz.any(Char::isDigit) || t.none(Char::isDigit)) oncekiSoz else Sayilar.rakamliSoz(oncekiSoz)
        if (t.length > 50) return null
        val s = t.replace(Regex("^(.*?)\\b\\d{1,4} degil "), "$1")
        val isaret = Regex("^(?:yok|hayir|pardon|yanlis|duzelt|aslinda)\\b|\\b(?:olsun|olacakti|diyecektim|demek istedim|olarak duzelt|olarak degistir)$|^(?:onu )?\\d{1,4} yap$|^onu .* yap$|\\byap onu$").containsMatchIn(s) || s != t
        if (!isaret) return null
        val kalan = s.split(' ').filter { it !in DOLGU }
        if (kalan.isEmpty() || kalan.size > 4) return null
        val duz = soz.lowercase(TR).replace(Regex("\\b\\d{1,4}['’]?\\p{L}{0,2}\\s+değil"), "").let { if (it.any(Char::isDigit)) it else s }
        val gun = Regex("(?<!\\p{L})(?:$GUNLER)(?=[yn]?[ae]?(?!\\p{L}))", RegexOption.IGNORE_CASE)
        val sayi = Regex("(\\d{1,4}(?:[.:,]\\d{1,2})?)(?:['’]?[ae]?)?(?:\\s+($AYLAR|buçuk|bucuk)(?!\\p{L}))?", RegexOption.IGNORE_CASE)
        // "Yanlış, 40 dakika": birim önceki sözde de geçiyordu.
        val eskiSozler = sade(once).split(' ')
        val yeniGun = gun.findAll(soz).toList()
        val yeniSayi = sayi.findAll(duz).toList()
        if (yeniGun.size == 1 && yeniSayi.isEmpty() && kalan.size <= 2) {
            val eski = gun.findAll(once).toList().singleOrNull() ?: return null
            return once.replaceRange(eski.range, yeniGun[0].value.lowercase(TR))
        }
        val y = yeniSayi.singleOrNull() ?: return null
        if (yeniGun.isNotEmpty() || kalan.any { k -> k.none(Char::isDigit) && k !in EKLER && k !in eskiSozler && AYLAR.split('|').none { sade(it) == k } && k != "bucuk" }) return null
        val ay = y.groupValues[2].takeIf { it.isNotEmpty() && !it.startsWith("bu") }
        val eskiler = Regex("(\\d{1,4}(?:[.:,]\\d{1,2})?)(\\s+(?:$AYLAR|buçuk))?(?=\\D|$)", RegexOption.IGNORE_CASE).findAll(once).toList()
        val eski = if (ay != null) eskiler.singleOrNull { it.groupValues[2].isNotBlank() && !it.groupValues[2].trim().startsWith("bu") } else eskiler.singleOrNull()
        if (eski == null || ay == null && Regex("\\bsaat\\w*\\b").containsMatchIn(t) && eski.groupValues[2].isNotBlank() && !eski.groupValues[2].trim().startsWith("bu")) return null
        val yerine = y.groupValues[1] + when { ay != null -> " $ay"; y.groupValues[2].isNotEmpty() -> " buçuk"; eski.groupValues[2].trim().startsWith("bu") -> ""; else -> eski.groupValues[2] }
        // "7 buçukta" yerine "8": bulunma eki sayıya geçer.
        return once.replaceRange(eski.range, yerine).replace(Regex("(?<=\\d)(?=[td][ae](?!\\p{L}))"), "'")
    }

    private val EKLER = setOf("e", "a", "ye", "ya", "de", "da", "te", "ta", "i", "u", "yi", "yu")
    private val DOLGU = setOf("yok", "hayir", "pardon", "yanlis", "yazdim", "soyledim", "oldu", "duzelt", "aslinda", "onu", "bunu", "olsun", "olacakti", "olacak", "yap", "demek", "istedim", "diyecektim", "saat", "saati", "aldim", "olarak", "degistir", "dogrusu", "sey", "ya", "o")

    /** Son işi geri alma isteği. true: açıkça "geri al"; false: "onu sil" gibi, yalnız hemen öncekine söylenmişse geçerli; null: değil. */
    fun geriMi(t: String): Boolean? = when {
        Regex("(?:(?:onu|bunu|son|yaptigini|soyledigimi|dedigimi|islemi|isi|en|az|once|onceki|oncekini|yaptigin|isi|yanlis|yanlislikla|oldu|soyledim|yazdim|pardon) )*geri al\\w*(?: misin)?").matches(t) -> true
        Regex("(?:(?:yok|pardon|tamam|yanlis|yanlislikla|oldu|yazdim|soyledim) )*(?:(?:onu|bunu|az once(?:ki)?(?: (?:notu|kaydi|yazdigini))?|son(?:uncuyu)?(?: (?:notu|kaydi|ekledigini|yazdigini|ekledigimi|yazdigimi))?) )?(?:sil|iptal|iptal et|kaldir|unut|vazgectim|vazgec|bosver)(?: (?:onu|bunu))?(?: misin)?").matches(t) -> false
        else -> null
    }
}
