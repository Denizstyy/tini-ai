package com.tini.ai

/** Evde kolay yemekler: tarif, malzemesi ve "evde yumurta ve domates var, ne yapayım". Küçük zihin ölçü ve sıra uyduruyor. */
internal object Mutfak {
    private class Yemek(val ad: String, val soz: List<String>, val malzeme: List<String>, val yapilis: String, val ocak: Boolean, val ana: List<String>)

    fun bil(t: String): String? {
        if (t.split(' ').size > 14) return null
        eldekiyle(t)?.let { return it }
        Regex("(?:evde |kolay |bana )*(.+?)(?: ?n?[iu]n)? (?:nasil (?:yapilir|yapiliyor|yaparim|yapabilirim|yapayim|yapicam|pisirilir|pisiririm|pisirebilirim|hazirlanir|haslanir|demlenir|demlerim)|tarifi?(?:ni)?(?: (?:ver|soyle|anlat|ne|nedir)\\w*)?|yapilisi(?:ni)?(?: (?:ver|soyle|anlat|ne|nedir)\\w*)?|(?:yapmak|pisirmek) istiyorum)(?: misin)?|(.+?)(?: ?n?[iu]n)? (?:malzemeleri|icinde ne var|icine ne konur|icin ne (?:lazim|gerekir|gerekli))(?: (?:ne|neler|nelerdir))?")
            .matchEntire(t)?.let { m ->
                val ad = (m.groupValues[1] + m.groupValues[2]).replace(Regex("^(?:bir |1 |guzel |basit )+"), "")
                val y = bul(ad) ?: return null
                return if (m.groupValues[2].isNotEmpty()) "${y.ad} için: ${y.malzeme.joinToString(", ")}." else yaz(y)
            }
        return null
    }

    private fun bul(ad: String): Yemek? = (listOf(ad, "${ad}n") + iyeliksiz(ad)).firstNotNullOfOrNull { a -> YEMEKLER.firstOrNull { a in it.soz } }

    private fun yaz(y: Yemek) = "${y.ad}\nMalzeme: ${y.malzeme.joinToString(", ")}.\n${y.yapilis}${if (y.ocak) "\nOcakta ilk kez pişiriyorsan yanında bir büyük olsun." else ""}"

    /** En çok eldekini kullanan, en az eksiği olan üç yemek. Yağ, tuz ve baharat her evde var sayılır. */
    private fun eldekiyle(t: String): String? {
        val m = Regex("(?:evde |elimde |dolapta |sadece |yalniz )+(.+?) var(?: (?:bunlarla |bununla )?(?:ne|neler) (?:yap|pisir|yiy|yes|hazirla)\\w*(?: .*)?)|(.+?) ile (?:ne|hangi yemek) (?:yapilir|yapabilirim|yapayim|yapsam|pisirebilirim|pisirsem|yapilabilir)(?: .*)?").matchEntire(t) ?: return null
        val el = (m.groupValues[1] + m.groupValues[2]).split(' ', ',').filter { it.length > 1 }
        fun var_(ana: String) = sade(ana).let { a -> el.any { it == a || it.startsWith(a) && it.length - a.length in 1..4 && a.length > 3 } }
        val l = YEMEKLER.map { y -> y to y.ana.filterNot(::var_) }.filter { (y, eksik) -> eksik.size < y.ana.size && eksik.size <= y.ana.size - eksik.size }
            .sortedByDescending { (y, eksik) -> (y.ana.size - eksik.size) * 10 - eksik.size * 6 }.take(3)
        if (l.isEmpty()) return null
        return l.joinToString("; ", "Şunları yapabilirsin: ", ". Birinin adıyla \"nasıl yapılır\" de, anlatayım.") { (y, eksik) -> y.ad + if (eksik.isEmpty()) "" else " (eksiği: ${eksik.joinToString(", ")})" }
    }

    private val YEMEKLER = """
        Makarna|makarna,haslanmis makarna,sade makarna|yarım paket makarna,2 litre su,1 tatlı kaşığı tuz,1 yemek kaşığı tereyağı ya da sıvı yağ|1) Suyu kaynat, tuzu at. 2) Makarnayı koy, arada karıştır. 3) Paketteki süre kadar (çoğu 8-10 dakika) pişir, birini tadıp bak. 4) Süz, yağla karıştır. Yoğurt, peynir ya da salçalı sos yakışır.|o|makarna
        Yoğurtlu makarna|yogurtlu makarna|yarım paket makarna,1 su bardağı yoğurt,1 diş sarımsak,1 yemek kaşığı tereyağı,pul biber|1) Makarnayı tuzlu suda haşla, süz. 2) Yoğurdu ezilmiş sarımsakla çırp. 3) Makarnanın üstüne dök. 4) Tereyağını pul biberle kızdırıp gezdir.|o|makarna,yoğurt
        Menemen|menemen|2 yumurta,2 domates,2 yeşil biber,2 yemek kaşığı sıvı yağ,tuz|1) Biberleri doğrayıp yağda 3-4 dakika kavur. 2) Rendelenmiş ya da küçük doğranmış domatesi ekle, suyunu çekene kadar pişir. 3) Yumurtaları kır, hafifçe karıştır. 4) Yumurta pişince tuzunu at, sıcak ye.|o|yumurta,domates,biber
        Omlet|omlet,peynirli omlet|2 yumurta,1 dilim peynir,1 tatlı kaşığı tereyağı,tuz|1) Yumurtaları tuzla çırp. 2) Tavada yağı erit, yumurtayı dök. 3) Kısık ateşte altı tutunca peyniri koy. 4) İkiye katla, bir dakika daha pişir.|o|yumurta,peynir
        Sahanda yumurta|sahanda yumurta,yagda yumurta,yumurta kirma|2 yumurta,1 yemek kaşığı tereyağı,tuz|1) Yağı orta ateşte erit. 2) Yumurtaları kır, tuzunu at. 3) Beyazı pişene kadar 3-4 dakika bekle; sarısı da pişsin istersen kapağını kapat.|o|yumurta
        Haşlanmış yumurta|haslanmis yumurta,yumurta|2 yumurta,yumurtaların üstünü örtecek kadar su|1) Suyu kaynat, yumurtaları kaşıkla yavaşça bırak. 2) Rafadan 3-4, kayısı kıvamı 6-7, katı 9-10 dakika. 3) Hemen soğuk suya al, kolay soyulur.|o|yumurta
        Pirinç pilavı|pilav,pirinc pilavi|1 su bardağı pirinç,1,5 su bardağı sıcak su,2 yemek kaşığı tereyağı,1 çay kaşığı tuz|1) Pirinci suyu berraklaşana kadar yıka, süz. 2) Yağda 3-4 dakika kavur. 3) Sıcak suyu ve tuzu ekle, kapağını kapat, kısık ateşte suyunu çekene kadar (12-15 dakika) pişir. 4) Ateşten al, 10 dakika dinlendir, sonra karıştır.|o|pirinç
        Bulgur pilavı|bulgur pilavi,bulgur|1 su bardağı pilavlık bulgur,2 su bardağı sıcak su,1 soğan,1 yemek kaşığı salça,2 yemek kaşığı sıvı yağ,tuz|1) Soğanı yağda kavur, salçayı ekleyip bir dakika çevir. 2) Bulguru kat, karıştır. 3) Sıcak suyu ve tuzu ekle, kısık ateşte suyunu çekene kadar pişir. 4) 10 dakika dinlendir.|o|bulgur,soğan
        Mercimek çorbası|mercimek corbasi,mercimek|1 su bardağı kırmızı mercimek,6 su bardağı su,1 soğan,1 havuç,1 yemek kaşığı salça,1 yemek kaşığı tereyağı,tuz|1) Soğan ve havucu doğra, yıkanmış mercimek ve suyla tencereye koy. 2) Yumuşayana kadar 25-30 dakika pişir. 3) Blenderdan geçir; sıcak sıçrar, dikkat et. 4) Yağda kavurduğun salçayı ve tuzu ekle, 5 dakika kaynat. Limonla ye.|o|mercimek,soğan,havuç
        Tarhana çorbası|tarhana corbasi,tarhana|3 yemek kaşığı toz tarhana,4 su bardağı su,1 yemek kaşığı tereyağı,1 tatlı kaşığı salça,nane|1) Tarhanayı 1 bardak soğuk suda yarım saat beklet, ez. 2) Yağda salçayı çevir, kalan suyu ekle. 3) Tarhanayı kat, sürekli karıştırarak kaynat. 4) Kısık ateşte 10 dakika pişir, naneyi serp.|o|tarhana
        Tost|tost,kasarli tost,peynirli tost|2 dilim ekmek,2 dilim kaşar peyniri,1 çay kaşığı tereyağı|1) Peyniri ekmeklerin arasına koy; istersen domates ya da sucuk ekle. 2) Dışına az tereyağı sür. 3) Tost makinesinde ya da kısık ateşte tavada iki yanını kızart, peynir eriyince al.|o|ekmek,peynir
        Patates kızartması|patates kizartmasi,kizarmis patates,patates|3 patates,kızartmalık sıvı yağ,tuz|1) Patatesleri soy, çubuk doğra, yıka ve iyice kurula: ıslak patates kızgın yağı sıçratır. 2) Kızgın yağda altın rengi olana kadar kızart. 3) Kâğıt havluya al, tuzla. Fırında 200 derecede az yağla 30-35 dakika da olur, daha güvenlidir.|o|patates
        Çoban salatası|coban salata,coban salatasi,salata|2 domates,1 salatalık,1 yeşil biber,yarım soğan,yarım limon,2 yemek kaşığı zeytinyağı,tuz|1) Hepsini yıka, küçük küp doğra. 2) Limon, zeytinyağı ve tuzla karıştır. 3) Bekletmeden ye, sulanır.||domates,salatalık,biber,soğan
        Cacık|cacik|2 su bardağı yoğurt,1 su bardağı soğuk su,1 salatalık,1 diş sarımsak,tuz,nane|1) Yoğurdu suyla çırp. 2) Salatalığı rendele ya da ince doğra. 3) Ezilmiş sarımsak, tuz ve naneyle karıştır, soğuk iç.||yoğurt,salatalık
        Ayran|ayran|1 su bardağı yoğurt,1 su bardağı soğuk su,1 çimdik tuz|1) Yoğurdu pürüzsüz olana kadar çırp. 2) Suyu ve tuzu ekle, köpürene kadar karıştır. 3) Soğuk iç.||yoğurt
        Limonata|limonata,ev yapimi limonata|3 limon,1 litre su,yarım su bardağı şeker|1) Limonları sık. 2) Şekeri biraz ılık suda erit. 3) Limon suyu ve soğuk suyla karıştır, tadına bak, buzla iç.||limon
        Krep|krep|1 su bardağı süt,1 su bardağı un,2 yumurta,1 çimdik tuz,tava için sıvı yağ|1) Yumurta, süt, un ve tuzu topaksız çırp, 10 dakika beklet. 2) Yağlanmış sıcak tavaya bir kepçe döküp yay. 3) Altı kızarınca çevir, bir dakika daha pişir. Peynirle de reçelle de olur.|o|süt,un,yumurta
        Pankek|pankek,pancake|1 su bardağı süt,1,5 su bardağı un,1 yumurta,2 yemek kaşığı şeker,1 paket kabartma tozu|1) Süt, yumurta ve şekeri çırp, un ve kabartma tozunu ekle; koyu bir hamur olsun. 2) Yağsız tavada kısık ateşte küçük yuvarlaklar dök. 3) Üstü göz göz olunca çevir, bir dakika daha pişir.|o|süt,un,yumurta
        Mozaik pasta|mozaik pasta,mozaik kek,biskuvili pasta|2 paket pötibör bisküvi,3 yemek kaşığı kakao,yarım su bardağı şeker,1 çay bardağı süt,125 gram tereyağı|1) Tereyağını erit, süt, şeker ve kakaoyla karıştır. 2) Bisküvileri elinle kırıp ekle, karıştır. 3) Streç filme sarıp rulo yap. 4) Buzlukta en az 3 saat beklet, dilimle. Fırın istemez.||bisküvi,kakao,süt
        Kek|kek,sade kek|3 yumurta,1 su bardağı şeker,1 su bardağı süt,yarım su bardağı sıvı yağ,2,5 su bardağı un,1 paket kabartma tozu,1 paket vanilya|1) Yumurta ve şekeri köpürene kadar çırp. 2) Süt ve yağı, sonra un, kabartma tozu ve vanilyayı ekle. 3) Yağlanmış kalıba dök. 4) Önceden ısıtılmış 170-180 derece fırında 35-45 dakika pişir; batırdığın kürdan temiz çıkıyorsa olmuştur.|o|yumurta,süt,un,şeker
        Sütlaç|sutlac|1 litre süt,1 çay bardağı pirinç,1 çay bardağı şeker,1 yemek kaşığı nişasta|1) Pirinci az suda yumuşayana kadar haşla. 2) Sütü ekle, karıştırarak kaynat, 15 dakika pişir. 3) Şekeri ve az soğuk sütle açılmış nişastayı kat, koyulaşınca kâselere dök. 4) Soğut, tarçın serp.|o|süt,pirinç,şeker
        Türk kahvesi|turk kahvesi,kahve|1 fincan soğuk su,2 çay kaşığı Türk kahvesi,isteğe göre şeker|1) Hepsini cezvede karıştır. 2) Kısık ateşte karıştırmadan bekle. 3) Köpük kabarınca köpüğü fincana al. 4) Bir taşım daha kaldırıp yavaşça dök.|o|kahve
        Çay|cay,demli cay|3-4 tatlı kaşığı siyah çay,bol su|1) Alt demlikte suyu kaynat. 2) Üst demliğe çayı koy, üstüne kaynar su ekle. 3) Kısık ateşte 12-15 dakika demle. 4) Bardağa az dem, üstüne sıcak su koy.|o|çay
        Patates püresi|patates puresi,pure|4 patates,yarım su bardağı sıcak süt,1 yemek kaşığı tereyağı,tuz|1) Patatesleri soy, doğra, tuzlu suda yumuşayana kadar haşla. 2) Süz, sıcakken ez. 3) Tereyağı ve sıcak sütü azar azar kat, pürüzsüz olana kadar karıştır.|o|patates,süt
        Ton balıklı sandviç|ton balikli sandvic,sandvic|2 dilim ekmek,1 küçük kutu ton balığı,2 yaprak marul,1 dilim domates|1) Ton balığının yağını süz. 2) Ekmeğe marul, domates ve ton balığını diz. 3) İstersen az limon sık.||ekmek,ton,domates
    """.trimIndent().lines().map { s ->
        val p = s.split('|')
        // "1,5 su bardağı": virgül yalnız ondan sonra rakam gelmiyorsa ya da öncesi harfse ayırır.
        Yemek(p[0], p[1].split(','), p[2].split(Regex("(?<!\\d),|,(?!\\d)")), p[3], p[4] == "o", p[5].split(','))
    }
}
