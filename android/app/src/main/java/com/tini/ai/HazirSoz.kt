package com.tini.ai

/** Kısa kutlama, özür ve teşekkür mesajları, tanıtım yazıları, adlar, sunum konuları: her istekte başka biri. */
internal object HazirSoz {
    private const val YAZ = "(?: (?:yaz|yazar misin|yazsana|hazirla|soyle|oner|onerir misin|onerisi|onerileri|onersene|ver|bul|lazim|ne (?:yazayim|yazsam|olsun|yazabilirim|koyayim|koysam)))+"
    private const val KIME = "(?:(?:bana|kisa|guzel|komik|samimi|resmi|bir|icin|\\w+(?:im|um|m)(?:a|e|in|un)?|\\w+(?:ye|ya|e|a)|ogretmenime|ogretmenim) ){0,4}"

    fun bil(t: String, sec: (Int) -> Int): String? {
        if (t.length > 70) return null
        for ((k, l) in SOZ) if (k.matches(t)) return l[((son[k] ?: sec(l.size)) + 1).mod(l.size).also { son[k] = it }]
        for ((k, l) in LISTE) if (k.matches(t)) {
            val bas = sec(l.size)
            return List(5) { l[(bas + it * 3) % l.size] }.distinct().joinToString(", ") + ". Beğenmezsen \"başka öner\" de."
        }
        for ((k, v) in YARIM) if (k.matches(t)) return v
        return null
    }

    /** Her türün en son verilen sözü: "başka yaz" denince aynısı gelmesin. */
    private val son = java.util.concurrent.ConcurrentHashMap<Regex, Int>()

    private fun mesaj(ne: String, vararg soz: String) = Regex("$KIME(?:$ne)(?: (?:mesaji|sozu|yazisi|notu|cumlesi))$YAZ|$KIME(?:$ne) (?:mesaji|sozleri|mesajlari)") to soz.toList()

    private val SOZ = listOf(
        mesaj(
            "dogum gunu", "Doğum günün kutlu olsun! Yeni yaşın sana sağlık, bol kahkaha ve güzel sürprizler getirsin.", "İyi ki doğdun! Seninle geçen her gün daha eğlenceli. Nice mutlu yaşlara!",
            "Bugün senin günün! Dileklerin gerçek olsun, pastanın en büyük dilimi senin olsun. İyi ki varsın.", "Bir yaş daha büyüdün ama hâlâ en sevdiğim insanlardan birisin. Doğum günün kutlu olsun!",
        ),
        mesaj(
            "ozur|ozur dileme", "Seni kırdığım için özür dilerim. Söylediklerimi düşündüm, haklıydın. Uygun olduğunda konuşabilir miyiz?", "Dün sana haksızlık ettim, üzgünüm. Bir daha yapmamak için dikkat edeceğim.",
            "Özür dilerim. Mazeret bulmayacağım: hata bendeydi. Aramızın düzelmesi benim için önemli.",
        ),
        mesaj("tesekkur", "Yaptıkların için çok teşekkür ederim. Yanımda olduğunu bilmek bana iyi geldi.", "Emeğin ve sabrın için teşekkür ederim; iyi ki varsın.", "Yardımın olmasa bunu başaramazdım. Çok teşekkür ederim!"),
        mesaj("gecmis olsun", "Geçmiş olsun! Dinlen, bol su iç, bir şeye ihtiyacın olursa ben buradayım.", "Çok geçmiş olsun, en kısa zamanda iyileşmeni dilerim. Seni özledik!", "Hastalandığını duydum, üzüldüm. Acele etme, iyice dinlen. Geçmiş olsun."),
        mesaj("bassagligi|taziye", "Başınız sağ olsun. Acınızı paylaşıyorum, sabır diliyorum.", "Haberi duyunca çok üzüldüm. Başın sağ olsun; konuşmak istersen yanındayım."),
        mesaj("(?:ramazan |kurban )?bayram(?:i)?|bayram kutlama", "Bayramınız kutlu olsun! Sevdiklerinizle sağlıklı, neşeli bir bayram geçirmenizi dilerim.", "İyi bayramlar! Büyüklerimin ellerinden, küçüklerimin gözlerinden öperim.", "Bayramın kutlu olsun! Şekerin bol, sofran kalabalık olsun."),
        mesaj("yeni yil|yilbasi", "Mutlu yıllar! Yeni yıl sana sağlık, başarı ve güzel haberler getirsin.", "Yeni yılın kutlu olsun! Bu yıl hayallerine bir adım daha yaklaş.", "Mutlu yıllar! Geçen yılın yorgunluğu gitsin, güzel anıları kalsın."),
        mesaj("ogretmenler gunu", "Öğretmenler Gününüz kutlu olsun! Bize yalnız dersi değil, öğrenmeyi sevmeyi de öğrettiniz.", "Sabrınız ve emeğiniz için teşekkür ederim. Öğretmenler Gününüz kutlu olsun!"),
        mesaj("anneler gunu", "Anneler Günün kutlu olsun! Dünyadaki bütün iyi şeylerin başında sen varsın.", "Canım annem, emeğin için teşekkür ederim. Anneler Günün kutlu olsun!"),
        mesaj("babalar gunu", "Babalar Günün kutlu olsun! Arkamda olduğunu bilmek bana güç veriyor.", "Canım babam, öğrettiğin her şey için teşekkür ederim. Babalar Günün kutlu olsun!"),
        mesaj("mezuniyet|tebrik|basari", "Tebrikler! Emeğinin karşılığını aldın, seninle gurur duyuyorum.", "Başardın! Bu günü hak ettin; yolun açık olsun."),
        mesaj("iyi geceler", "İyi geceler! Bugünün yorgunluğu gitsin, yarın güzel başlasın.", "İyi uykular, rüyaların tatlı olsun."),
        mesaj("gunaydin", "Günaydın! Bugün güzel bir haber alırsın umarım.", "Günaydın! Kahvaltını atlama, günün aydın olsun."),
        mesaj("sinav|basarilar|sinav oncesi", "Sınavında başarılar! Çalıştın, biliyorsun; soruları sakin sakin oku.", "Bol şans! Takılırsan geç, sonra dönersin. Sana güveniyorum."),
        Regex("$KIME(?:instagram|insta|tiktok|profil|whatsapp|discord)?(?: icin)? ?(?:bio|biyografi|hakkimda yazisi|durum sozu|durum yazisi)(?:su|si|yu)?(?:$YAZ)?") to listOf(
            "Biraz müzik, biraz hayal, bolca merak.", "Bugün de öğreniyorum.", "Az söz, çok gülüş.", "Yükleniyor... %99", "Kendi hikâyemin yazarı.", "Kahkahası sesinden önce gelen kişi.", "Pilim az ama hevesim tam.", "Sakin deniz, meraklı kaptan.",
        ),
    )

    private val LISTE = listOf(
        Regex("$KIME(?:kedi|kopek|kopeg|kus|muhabbet kusu|balik|hamster|tavsan|kaplumbaga|evcil hayvan)(?:me|m|ime|im|uma|um|ma|imiz|imize|ya|ye|e|a)?(?: icin)? (?:isim|ad|isimleri|adi|ismi)$YAZ") to
            listOf("Pamuk", "Zeytin", "Tarçın", "Boncuk", "Limon", "Fıstık", "Gece", "Karamel", "Bulut", "Mırmır", "Çakıl", "Susam", "Duman", "Leblebi", "Şans", "Paşa", "Kakao"),
        Regex("$KIME(?:oyun(?:daki)? )?(?:karakter|hikaye karakteri|kahraman)(?:ime|im|i|e|ine)?(?: icin)? (?:isim|ad|adi|ismi)$YAZ") to
            listOf("Alaz", "Tuna", "Yağız", "Rüzgâr", "Ilgaz", "Mira", "Asya", "Çınar", "Lodos", "Ayza", "Atlas", "Defne", "Kuzey", "Umay"),
        Regex("$KIME(?:slayt|sunum|proje|arastirma|performans)(?: odevi)?(?: icin)? (?:konusu|konulari|konu|fikri|fikirleri)$YAZ|(?:hangi|ne) konuda (?:sunum|slayt|proje) (?:yapayim|yapsam|hazirlayayim|hazirlasam)") to listOf(
            "Depremden önce evde ne yapmalı", "Plastiğin denizde başına gelenler", "Yapay zekâ nasıl öğrenir", "Uyku ve ders başarısı", "Türk bilim insanları: Aziz Sancar, Cahit Arf", "Suyun şehirdeki yolculuğu", "Parolalar nasıl kırılır, nasıl korunur",
            "Arılar yok olursa ne olur", "Göbeklitepe", "Mars'ta yaşanır mı", "Reklamlar bizi nasıl ikna eder", "Müziğin beyne etkisi", "Yenilenebilir enerji", "Osmanlı'dan bugüne İstanbul'un su kemerleri",
        ),
        Regex("$KIME(?:kompozisyon|deneme|yazi)(?: icin)? (?:konusu|konulari|konu)$YAZ") to
            listOf("Zaman", "Telefonsuz bir gün", "Bir ağacın günlüğü", "Dostluk", "Başarısızlıktan öğrendiklerim", "On yıl sonraki ben", "Kitapların kokusu", "Empati", "Bir özür", "Köy mü şehir mi"),
    )

    private val YARIM = listOf(
        "(?:(?:benim|su|bana) )*(?:(\\w+) )?odev(?:imi|i|lerimi) (?:yap|coz|hallet)(?:ar misin|sana|iver)?(?: misin)?" to "Soruyu buraya yaz ya da fotoğrafını gönder, birlikte çözelim. Ne istediğini de söyle: cevabı mı, nasıl çözüldüğünü mü?",
        "(?:(?:bana|bir) )*kod yaz(?:ar misin|sana)?" to "Ne yapsın, hangi dilde olsun? Mesela: \"Python'da iki sayıyı toplayan kod yaz\".",
        "(?:benim )?(?:canli )?konumum(?:u|un) (?:gonder|paylas|at|yolla)\\w*(?: misin)?(?: .*)?" to "Konumunu ben göndermiyorum. WhatsApp'ta sohbeti aç, ataç işaretine, sonra Konum'a dokun. Yalnız tanıdığın birine gönder.",
        "(?:(?:telefon|instagram|hesap|oyun|okul|eba|e okul|gmail|google) )?sifre(?:mi|lerimi) (?:hatirla|kaydet|sakla|unutma|aklinda tut|yaz)(?: .*)?" to "Hesap parolalarını bana yazma; telefonunu eline alan görebilir. Telefonundaki parola yöneticisi (Google Parola Yöneticisi) bunun için daha güvenli. Wi-Fi şifresini tutabilirim: \"wifi şifresi ...\" de.",
        "(?:bir )?(?:market|alisveris|bakkal|pazar) listesi (?:yap|hazirla|olustur|cikar)(?:alim|ar misin|sana)?" to "Hadi yapalım! \"Listeye süt, ekmek, yumurta ekle\" de. Markette \"listemi göster\" dersen okurum.",
    ).map { (k, v) -> Regex(k) to v }
}
