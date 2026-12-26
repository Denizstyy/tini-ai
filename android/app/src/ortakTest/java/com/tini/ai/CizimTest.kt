package com.tini.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Çizim isteğini sözden tanıma. Başka bir elin sözü kapmadığı da denenir. */
class CizimTest {
    private val t = SahteTelefon()
    private var son: String? = null
    private var ayar = Ayar()
    private val yok = "http://127.0.0.1:1"
    private val eller = Eller(t, Internet(yok, yok, yok, yok, yok), BellekNot(), BellekNot(), BellekHatirlatici(), { ayar }, { f -> ayar = f(ayar) }, sonCizim = { son })

    private fun cizer(vararg sozler: String, eski: String? = null) {
        for (s in sozler) assertEquals(s, ElSonucu.Ciz(s, eski), eller.yap(s))
        assertEquals("başka iş yapmaz", emptyList<String>(), t.olan)
    }

    private fun cizmez(vararg sozler: String) {
        for (s in sozler) assertTrue(s, eller.yap(s).let { it !is ElSonucu.Ciz && (it as? ElSonucu.Cevap)?.metin?.contains("çizeyim") != true })
    }

    private fun der(soz: String, metin: String) {
        val c = eller.yap(soz)
        assertTrue("$soz -> $c", (c as? ElSonucu.Cevap)?.metin?.contains(metin) == true)
    }

    @Test fun ne_cizecegi_belli_istek_taninir() = cizer(
        "Uzayda bir kedi çiz", "Bana mor bir ejderha resmi yapar mısın?", "Kafem için bir logo tasarla", "Kırmızı bir araba çizsene", "bana bir ev çizer misin",
        "Çiz bana bir gemi", "Denizin resmini yap", "Deniz kenarında gün batımı duvar kağıdı oluştur", "Deniz kenarında gün batımı duvar kağıdı yap bana",
        "Doğum günü için afiş hazırla", "Kedimi çizebilir misin?", "Güneşli bir plaj resmi oluşturur musun", "ÇİZ BANA BİR KEDİ", "Logo yap kafem için",
        // Konuşurken böyle de denir.
        "Tini bana bir kedi çiz lütfen", "Hadi bir uzay gemisi çizelim", "Bir kedi çizmeni istiyorum", "Kedi resmi istiyorum", "İki kedi ve bir köpek çiz", "Bana bir at çizsen", "Balon tutan ayı görseli üret",
    )

    @Test fun cumle_cizmekle_bitiyorsa_icindeki_isler_yapilmaz() = cizer(
        "Telefonu kapatan bir çocuk çiz", "Kapıyı açan bir köpek çiz", "Müzik çalan bir kedi çiz", "Kış manzarası çiz", "Aç bir aslan çiz", "Hava balonu çiz", "Fener tutan bir adam çizer misin",
        "Saat kulesi çiz", "Alarm çalan bir saat çiz", "Kedi mi köpek mi belli olmayan bir hayvan çiz", "Yağmurlu bir hava çiz", "Kar yağarken Kız Kulesi resmi yap", "Fıkra anlatan Nasreddin Hoca çiz",
        "YouTube izleyen bir panda çiz", "Not alan bir öğrenci çiz", "5 tane elma çiz", "Annesini arayan bir ördek çiz",
    )

    @Test fun cizmek_istenmiyorsa_cizmez() = cizmez(
        "Selam", "YouTube'da resim çizme videosu aç", "Kedi nasıl çizilir?", "Çizgi film önerir misin?", "Çizme almak istiyorum", "Resim yapmayı seviyorum", "Duvar kağıdını deniz.jpg yap",
        "Deniz resmini duvar kağıdı yap", "Bunu duvar kağıdı yap", "Deniz fotoğrafını duvar kağıdı yap", "Çizdiğini duvar kağıdı yap", "İnternette kedi resmi bul", "Çizdiğin resim çok güzel", "Logo nedir?",
        "Bana bir liste yap", "Kahve yap", "Resim dersim var, program yap", "Resim dersi programı hazırla", "Resimlerime yeni klasör oluştur", "Resmen acıktım, bana bir tarif hazırla", "Kedi çizme",
        "Kedi çiz, 2+2 kaç", "Bunun altını çiz", "Fotoğraf çek", "Resim yarışmasını kim kazandı?", "Picasso ne çizdi?", "Çizim yapmak zor mu?", "Resimli bir tarif yap", "Afiş için slogan hazırla", "Galerideki resimleri göster",
    )

    @Test fun ne_cizecegini_sorar() {
        for (s in listOf("Resim çizebilir misin?", "Bana bir resim çiz", "Çiz", "Güzel bir şey çiz", "Bir resim yapsana", "Resim çizebiliyor musun?", "Neler çizebilirsin?", "Tekrar çiz")) {
            der(s, "Ne çizeyim")
            assertEquals(s, ElSonucu.Ciz("Mor bir kedi", null), eller.yap("Mor bir kedi"))
        }
        der("Resim çiz", "Ne çizeyim"); der("Vazgeç", "vazgeçtim")
        assertNull("artık beklemez", eller.yap("Mor bir kedi"))
        eller.yap("Resim çiz"); eller.yap("Feneri aç")
        assertEquals("başka iş söylenirse o yapılır", listOf("fener:true"), t.olan)
        eller.yap("Resim çiz")
        val c = eller.yap("Fark etmez, sen seç") as ElSonucu.Ciz
        assertTrue(c.istek, c.istek.length > 10 && "sen seç" !in c.istek)
    }

    @Test fun cizimden_sonra_degisiklik_istenir() {
        son = "an orange cat in space"
        cizer(
            "Güzel ama kedi kırmızı şapka taksın", "Arka plan mavi olsun", "Yanına bir köpek ekle", "Beğenmedim, yeniden yap", "Beğenmedim, yeni bir resim yap", "Tekrar çiz", "Şapkanın rengini değiştir", "bir daha dene", "Bir daha çiz",
            "Gözlük ekle", "Şapkayı çıkar", "Gece olsun", "Kedi uyusun", "Daha renkli yap", "Mavi yap", "Kar yağsın", "Başka bir tane çiz", "Aynı kediyi denizde çiz", "Onu ormanda çiz",
            "Kediyi köpek yap", "Onu bir köpek yap", "Gözlerini yeşil yap", "Kırmızı çiz", "Komik bir şekilde çiz", "Arka plana dağ çiz", "Yanına bir de köpek çiz", "Kediyi maviye boya", "Biraz daha gerçekçi çizer misin",
            eski = son,
        )
        // Yeni resim, eskisiyle ilgisi yok.
        cizer("Şimdi de bir gemi çiz", "Kırmızı araba resmi yap", "Kırmızı bir araba çizsene", "Bana mavi bir kuş çiz", "Gece yürüyen bir adam çiz", eski = null)
        cizmez(
            "Teşekkürler, çok güzel olmuş", "Sesi biraz kıs", "Alarm yedide olsun", "Listeye süt ekle", "Nasılsın?", "Harikasın", "Hatırlatıcı ekle, yarın dokuzda olsun", "Doğum günün kutlu olsun", "Sağ olasın",
            "Eline sağlık", "Kolay gelsin", "Allah razı olsun", "Olsun", "Adı Pamuk olsun", "Müzik çalsın", "Biraz bekle", "Ne güzel oldu", "Bu kedi neden turuncu?", "Çok tatlısın", "Takvime toplantı ekle",
            "Uygulamayı kaldır", "Rehbere Ahmet'i ekle", "Bunu hatırlatıcı yap", "Sesini kalın yap", "Telefonu sessiz yap", "Ödevimi yap",
        )
        son = null
        cizmez("Güzel ama kedi kırmızı şapka taksın", "Arka plan mavi olsun", "Yanına bir köpek ekle", "Gece olsun", "Mavi yap", "Kediyi köpek yap")
    }

    @Test fun duvar_kagidini_degistiremedigini_soyler() {
        for (s in listOf("Bunu duvar kağıdı yap", "Çizdiğin resmi duvar kağıdı yap", "Duvar kağıdımı değiştir")) der(s, "galeri")
    }

    @Test fun cocuklara_uygun_olmayan_resim_cizilmez() {
        son = "a woman on a beach"
        for (s in listOf("Çıplak bir kadın çiz", "Seksi bir kız çizsene", "Çıplak olsun", "Porno resmi yap")) der(s, "çizemem")
        cizer("Çıplak ağaçlı bir kış ormanı çiz", "Memeli hayvanlar çiz")
        assertTrue(Cizim.uygunsuz("a naked man") && Cizim.uygunsuz("Nude, erotic art") && !Cizim.uygunsuz("a fully dressed woman on a beach"))
    }

    @Test fun yalniz_yeniden_denensin_mi_yoksa_bir_sey_degissin_mi() {
        for (s in listOf("Yeniden çiz", "Beğenmedim, yeniden yap", "Bir daha çiz", "bir daha dene", "Tekrar çizer misin?", "Başka bir tane çiz", "Olmamış, tekrar çiz", "Hiç beğenmedim", "Tini lütfen bir daha çiz", "Beğenmedim, yeni bir resim yap"))
            assertTrue(s, Cizim.yenidenMi(s))
        for (s in listOf("Yeniden çiz ama mavi olsun", "Şapka taksın", "Aynı kediyi denizde çiz", "Beğenmedim, kedi gülsün", "Bir daha çiz, bu sefer gece olsun", "Başka bir kedi çiz", "Arka plan mavi olsun"))
            assertTrue(s, !Cizim.yenidenMi(s))
    }

    @Test fun resme_bakarken_sorular_zihne_kalir() {
        val anlatilan = ArrayList<String>()
        for (s in listOf("Süt kaç lira?", "Fiyatı kaç?", "Tarihi ne?", "Son kullanma tarihi ne?", "Arkadaki bina nedir?", "Soldaki kim?", "Maç kaç kaç?", "Bu resimdeki yazıyı okuyabilir misin?", "Bu fotoğrafı görebiliyor musun?")) {
            assertNull(s, eller.yap(s, resme = true) { anlatilan += it })
        }
        assertEquals("internete de bakmaz", emptyList<String>(), anlatilan)
        assertEquals("yine iş yapar", ElSonucu.Ciz("Mor bir kedi çiz", null), eller.yap("Mor bir kedi çiz", resme = true))
        eller.yap("Feneri aç", resme = true)
        assertEquals(listOf("fener:true"), t.olan)
        der("Tarih ne?", "Bugün")
    }

    @Test fun resme_bakabildigini_soyler() {
        for (s in listOf(
            "Fotoğraflara bakabilir misin?", "Resimdeki yazıyı okuyabilir misin?", "Sen resimleri görebiliyor musun?", "Sana resim göndersem ne olduğunu söyler misin?", "Fotoğraf nasıl eklerim?", "Sana bir fotoğraf atayım mı?", "Görsel yükleyebilir miyim?",
        )) der(s, "resim düğmesine")
        for (s in listOf("Resimlerimi göster", "Fotoğraf çekmeyi seviyorum", "Resim sergisine gidelim mi?", "Ahmet'e fotoğraf gönder")) assertTrue(s, (eller.yap(s) as? ElSonucu.Cevap)?.metin?.contains("resim düğmesine") != true)
        der("Neler yapabilirsin?", "Resim çizer")
    }

    @Test fun resimdeki_insanlar_hep_giyiniktir() {
        val ek = " Fully clothed, wearing a shirt."
        for ((konu, aciklama) in listOf(
            "Woman on beach" to "A woman is on the beach.", "Boys swimming" to "Two boys swim in a pool.", "beach" to "People on a beach.", "Baby in bath" to "A baby is in a bath.", "mermaid" to "A mermaid in the sea.",
            "Woman with hat" to "A woman wearing a hat on the beach.", "mother" to "Mother and father holding hands.", "Swimmer in swimsuit" to "A swimmer in a red swimsuit.", "king" to "A king.",
        )) assertTrue("$konu | $aciklama", Tarif(konu, aciklama).cizim.endsWith(aciklama + ek))
        assertTrue("noktası yoksa konur", Tarif("girl", "A girl by a lake").cizim.endsWith("a lake.$ek"))
        for ((konu, aciklama) in listOf(
            "Cat in space" to "A cat floats in space.", "Snowman" to "A snowman with a scarf.", "Princess" to "A princess in a blue dress.", "Boy" to "A boy in a green uniform.", "yellow baby chick" to "A yellow baby chick on grass.",
            "ducks" to "A family of ducks.", "mother cat" to "A mother cat sleeps.", "fairy chimneys" to "Fairy chimneys in Cappadocia.", "robot" to "A friendly robot.", "mango" to "A mango.", "knight" to "A man in silver armor.",
        )) assertTrue("$konu | $aciklama", Tarif(konu, aciklama).cizim.endsWith(aciklama))
        assertEquals("tarifte görünmez", "A girl.", Tarif("girl", "A girl.").aciklama)
    }

    @Test fun tarife_ciz_sozu_gitmez() {
        for ((soz, kalan) in listOf(
            "Uzayda bir kedi çiz" to "Uzayda bir kedi", "Bana mor bir ejderha çizer misin?" to "Bana mor bir ejderha", "Bir robot çiz, elinde çiçek tutsun" to "Bir robot, elinde çiçek tutsun",
            "Çizmeli kedi çizsene" to "Çizmeli kedi", "Çizgi film kahramanı çizebilir misin" to "Çizgi film kahramanı", "Bir at çizmeni istiyorum" to "Bir at", "KEDİ ÇİZ" to "KEDİ", "Şapka taksın" to "Şapka taksın",
            "Çizgili bir zebra resmi yap" to "Çizgili bir zebra resmi yap", "Çiz" to "Çiz",
        )) assertEquals(kalan, Cizim.konusu(soz))
    }

    @Test fun cumledeki_adlarin_ingilizcesi_ipucu_olur() {
        for ((soz, ipucu) in listOf(
            "Gölde yüzen kazlar çiz" to "kaz = goose", "Kaplanın üstünde bir leylek çiz" to "kaplan = tiger; leylek = stork", "Papatyalarla dolu bir tarla çiz" to "papatya = white daisy",
            "Bir vaşağın resmini yap" to "vaşak = lynx", "Eriği yiyen bir çocuk çiz" to "erik = plum", "Tek boynuzlu bir at çiz" to "tek boynuzlu at = unicorn", "Nasrettin Hoca çiz" to "Nasreddin Hoca = ",
            "Kendini çizer misin?" to "Tini (kendin) = ", "Tini'yi ormanda çiz" to "Tini (kendin) = ", "Senin resmini çiz" to "Tini (kendin) = ", "Kendini aynada gören bir kedi çiz" to "", "Bir hindi çiz" to "hindi = ",
            "Mor bir ejderha çiz" to "mor = purple; ejderha = dragon", "Bir ayı çiz" to "ayı = bear", "Ayıcığa sarılan bir kız çiz" to "ayı = bear", "Kurdun yanında bir tavşan çiz" to "tavşan = rabbit; kurt = wolf",
            "Bir koyunla keçi çiz" to "koyun = sheep; keçi = goat", "Kedinin başına şapka koyun" to "", "Devekuşu çiz" to "", "Deve kuşu çiz" to "", "Çölde develer çiz" to "deve = camel", "Eşek arısı çiz" to "",
            "Güneşi ve ayı çiz" to "", "Film izleyen bir çocuk çiz" to "", "Gülen bir kız çiz" to "", "Güller çiz" to "gül = rose", "Yunus Emre'yi çiz" to "", "Peri bacalarını çiz" to "peri bacaları = ", "Kurtuluş Savaşı'nı çiz" to "", "Morali bozuk bir çocuk çiz" to "",
            "Uzayda bir kedi çiz" to "", "Kazak giyen bir adam çiz" to "", "Kaza yapan bir araba çiz" to "", "Karla kaplanmış bir dağ çiz" to "", "Bir samuray çiz" to "", "Hindistan'da bir saray çiz" to "",
        )) assertTrue("$soz -> ${Cizim.ipucu(soz)}", if (ipucu.isEmpty()) Cizim.ipucu(soz).isEmpty() else Cizim.ipucu(soz).startsWith(ipucu))
    }
}
