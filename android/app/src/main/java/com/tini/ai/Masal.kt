package com.tini.ai

/** Kısa, kendi yazdığım masallar. Zihin masal yazarken uzun sürüyor ve ortada kalıyor; konusu söylenen masal yine onundur. */
internal object Masal {
    fun bil(t: String, sec: (Int) -> Int): String? =
        if (Regex("(?:(?:hadi|bana|bir|kisa|guzel|baska|tini|uyku|uyumadan once|yatmadan once|uyumam icin) )*(?:masal|uyku masali|bir masal)(?: daha)?(?: (?:anlat|soyle|oku)\\w*)(?: (?:misin|bana))?|(?:bir )?masal daha").matches(t)) MASALLAR[sec(MASALLAR.size)] else null

    private val MASALLAR = listOf(
        "Bir varmış, bir yokmuş. Karanlıktan korkan küçük bir ateş böceği varmış. Işığını hep kısık tutar, kimse görmesin istermiş. Bir gece ormanda bir serçe yavrusu yuvasını kaybetmiş, ağlıyormuş. " +
            "Ateş böceği önce saklanmış, sonra dayanamamış, ışığını sonuna kadar açmış. Serçe ışığı izleyip yuvasını bulmuş. O geceden sonra ateş böceği karanlıktan korkmamış; çünkü ışığın kendinde olduğunu anlamış. Gökten üç elma düşmüş, biri de senin yastığının altına.",
        "Bir varmış, bir yokmuş. Bir köyde hiç acele etmeyen bir kaplumbağa ile hiç durmayan bir rüzgâr yaşarmış. Rüzgâr \"Ben dünyayı bir günde gezerim\" diye övünürmüş. Kaplumbağa sormuş: \"Peki dağın ardındaki mavi çiçek nasıl kokar?\" Rüzgâr susmuş, çünkü hiç durup koklamamış. " +
            "Ertesi gün ikisi birlikte yavaş yavaş yürümüşler. Rüzgâr ilk kez çiçeği koklamış, o gün bugündür ilkbaharda yavaş esermiş. Onlar ermiş muradına, biz çıkalım kerevetine.",
        "Evvel zaman içinde, yıldızları sayan bir çocuk varmış. Her gece sayar, hep aynı yerde uyuyakalırmış. Bir gece küçük bir yıldız inip sormuş: \"Neden bitirmeden uyuyorsun?\" Çocuk \"Bitirirsem yarın ne yapacağım?\" demiş. " +
            "Yıldız gülmüş, göğe dönünce arkadaşlarına anlatmış. O geceden beri yıldızlar, çocuk sayarken göz kırpar, sayıyı karıştırırmış ki masal hiç bitmesin. Şimdi sen de say bakalım: bir, iki, üç...",
        "Bir varmış, bir yokmuş. Bir değirmencinin çok konuşan bir eşeği varmış. Her işe \"Yapamam\" dermiş. Değirmenci bir gün sırtına boş bir çuval koymuş, \"İçinde dağ var\" demiş. Eşek inleye inleye taşımış. " +
            "Köye varınca çuvalı açmışlar, bomboş. Eşek utanmış: \"Meğer ağır olan çuval değil, benim yapamammış.\" Ertesi gün dolu çuvalı taşırken türkü söylemiş. Gökten üç elma düşmüş, üçünü de eşek yemiş.",
        "Evvel zaman içinde, bir çift çorabın teki kaybolmuş. Öteki çorap çekmecede beklemekten sıkılıp yola çıkmış. Halının dağlarını, koltuğun mağarasını aşmış. Mağarada tozlu bir ses duymuş: \"Beni aramaya geldin mi?\" " +
            "Kayıp çorap, bir kalem kapağı ve iki boncukla krallık kurmuş meğer! Ama kral olmak tek başına sıkıcıymış. İkisi el ele çekmeceye dönmüşler. O yüzden kaybolan çorabı ararsan, önce koltuğun altına bak.",
    )
}
