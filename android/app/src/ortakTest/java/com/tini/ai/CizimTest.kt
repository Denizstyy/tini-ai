package com.tini.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Çizim isteğini sözden tanıma. Başka bir elin sözü kapmadığı da denenir. */
class CizimTest {
    private val t = SahteTelefon()
    private val n = BellekNot()
    private val hafiza = BellekNot()
    private var son: String? = null
    private var ayar = Ayar()
    private val yok = "http://127.0.0.1:1"
    private val eller = Eller(t, Internet(yok, yok, yok, yok, yok), n, hafiza, BellekHatirlatici(), { ayar }, { f -> ayar = f(ayar) }, sonCizim = { son })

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

    /** [is_] yapılır, sözün geri kalanı [cizilen] diye çizilir. */
    private fun yaparCizer(soz: String, cizilen: String, vararg is_: String, eski: String? = null) {
        t.olan.clear()
        val c = eller.yap(soz) as? ElSonucu.Ciz
        assertEquals(soz, ElSonucu.Ciz(cizilen, eski, c?.once), c)
        assertTrue("$soz: yaptığını söyler", c?.once != null && "anlayamadım" !in c.once.metin)
        assertEquals(soz, is_.toList(), t.olan)
    }

    @Test fun ayni_sozdeki_is_de_resim_de_yapilir() {
        val ac = "fener:true"
        for ((soz, cizilen) in listOf(
            "Feneri aç ve bir kedi çiz" to "bir kedi çiz", "Bir kedi çiz ve feneri aç" to "Bir kedi çiz", "Feneri aç, sonra da bana bir kedi çizer misin?" to "bana bir kedi çizer misin?",
            "Feneri açar mısın, bir de kedi çizsene" to "kedi çizsene", "Feneri açabilir misin, sonra bir kedi çiz" to "bir kedi çiz", "Feneri açıp bir aslan çiz" to "bir aslan çiz", "Feneri açtıktan sonra bir kedi çiz" to "bir kedi çiz", "Bir kedi çizip feneri aç" to "Bir kedi çiz",
            "Feneri aç. Bir kedi çiz." to "Bir kedi çiz.", "Feneri aç bir kedi çiz" to "bir kedi çiz", "Feneri aç ve kedi resmi yap" to "kedi resmi yap", "FENERİ AÇ VE BİR KEDİ ÇİZ" to "BİR KEDİ ÇİZ",
            // Kalan bölünmez: hepsi tek resimdir.
            "Feneri aç ve iki kedi ve bir köpek çiz" to "iki kedi ve bir köpek çiz", "Feneri aç, bir ev çiz, bacasını kırmızı yap" to "bir ev çiz, bacasını kırmızı yap",
        )) yaparCizer(soz, cizilen, ac)
        yaparCizer("Tini, müziği durdur, feneri kapat ve bir kuş çiz", "bir kuş çiz", "medya:DURAKLAT", "fener:false")
        yaparCizer("Yediye alarm kur ve bir gemi çiz", "bir gemi çiz", "alarm:7:0")
        yaparCizer("Sesi yüzde otuz yap ve uzayda bir kedi çiz", "uzayda bir kedi çiz"); assertEquals(30, t.ses)
        yaparCizer("Yarın dokuzda ilacımı hatırlat ve bir kedi çiz", "bir kedi çiz")
        yaparCizer("Bir kedi çiz ve on dakika sonra çayı hatırlat", "Bir kedi çiz")
        yaparCizer("Fıkra anlat ve bir kedi çiz", "bir kedi çiz")
        yaparCizer("Spotify'ı aç ve bir kedi çiz", "bir kedi çiz", "ac:Spotify")
        assertTrue("başka uygulama açıldı, sesli sohbet biter", (eller.yap("Spotify'ı aç ve bir kedi çiz") as ElSonucu.Ciz).once!!.bitir)
    }

    @Test fun is_yapilir_resim_sorulur_ya_da_cizilmez() {
        der("Feneri aç ve resim çiz", "Feneri açtım. Çizerim! Ne çizeyim?")
        assertEquals(ElSonucu.Ciz("Mor bir kedi", null), eller.yap("Mor bir kedi"))
        der("Feneri kapat ve çıplak bir kadın çiz", "Feneri kapattım. Bunu çizemem")
        assertEquals(listOf("fener:true", "fener:false"), t.olan)
    }

    @Test fun once_cizim_sonra_yazi_ayrilir() {
        yaparCizer("Bir kedi çiz ve not al: süt alınacak", "Bir kedi çiz"); assertEquals(listOf("süt alınacak"), n.l)
        yaparCizer("Bir kedi çiz, sonra anneme mesaj at geç kalacağım", "Bir kedi çiz", "sms:111:geç kalacağım")
        yaparCizer("Feneri aç, bir kedi çiz ve şunu unutma: kahveyi şekersiz severim", "bir kedi çiz", "fener:true"); assertEquals(listOf("kahveyi şekersiz severim"), hafiza.l)
        t.olan.clear(); der("Feneri aç ve not al: ekmek ve süt", "Not aldım: ekmek ve süt"); assertEquals(listOf("fener:true"), t.olan)
        // Metni olmayan yazı işi: çizim ayrıdır, metin sorulur.
        yaparCizer("Not al ve bir kedi çiz", "bir kedi çiz"); der("ekmek", "Not aldım: ekmek")
    }

    @Test fun yazidan_sonraki_cizim_sorulur() {
        val soz = "Not al: süt alınacak ve bir kedi çiz"
        der(soz, "\"bir kedi çiz\" kısmını çizeyim mi, yoksa nota mı yazayım?"); assertTrue(n.l.isEmpty())
        val c = eller.yap("Çiz") as ElSonucu.Ciz
        assertEquals("bir kedi çiz", c.istek); assertEquals("Not aldım: süt alınacak.", c.once!!.metin); assertEquals(listOf("süt alınacak"), n.l)
        for (yanit in listOf("Nota yaz", "Hayır", "çizme, nota yaz")) { n.l = emptyList(); der(soz, "çizeyim mi"); der(yanit, "Not aldım"); assertEquals(yanit, listOf("süt alınacak ve bir kedi çiz"), n.l) }
        n.l = emptyList(); der(soz, "çizeyim mi"); der("Vazgeç", "vazgeçtim"); assertTrue(n.l.isEmpty())
        der("Anneme mesaj at geç kalacağım, sonra bir gemi çiz", "yoksa mesaja mı"); assertEquals("bir gemi çiz", (eller.yap("ikisini de yap") as ElSonucu.Ciz).istek); assertEquals(listOf("sms:111:geç kalacağım"), t.olan)
        der("Şunu unutma: kedim turuncu ve bir kedi çiz", "aklımda mı")
        eller.yap("vazgeç")
        // Bağlaç yoksa ya da "sonra" vakitse söz bütünüyle nottur.
        n.l = emptyList(); der("Not al: ödev için harita çiz", "Not aldım"); der("Not al: okuldan sonra ağaç çiz", "Not aldım"); assertEquals(listOf("ödev için harita çiz", "okuldan sonra ağaç çiz"), n.l)
    }

    @Test fun resmin_parcasi_is_sanilmaz() = cizer(
        "Bir ev çiz, bacasını kırmızı yap", "Karnı aç bir kedi çiz", "Müziği açıp dans eden bir kedi çiz", "Bir adam çiz, eline fener yap", "Bir robot çiz, elinde çiçek tutsun", "Fener tutan ve şapka takan bir adam çiz",
        "Bir kedi çiz ve yanına bir köpek çiz",
    )

    @Test fun hava_ve_vakit_az_onceki_resme_soylenir() {
        son = "A small red house by a lake."
        cizer(
            "Kar yağsın", "Kar da yağsın", "Bir de kar yağsın", "Üstüne kar yağsın", "Kar yağdır", "Kar yağdırır mısın?", "Kar yağarken çiz", "Kar yağarken resmini çiz", "Karlı bir havada çiz", "Kışın çiz", "Kış olsun", "Mevsim sonbahar olsun",
            "Hava karlı olsun", "Hava güneşli olsun", "Her yer karla kaplansın", "Kar yağmasın", "Yağmur yağdır", "Yağmur yağarken çizer misin", "Gün batımında çiz", "Şimdi gece çiz",
            eski = son,
        )
        cizer("Kar yağarken bir kedi çiz", "Kış manzarası çiz", "Karlı bir dağ çiz", eski = null)
        yaparCizer("Kar yağsın ve feneri aç", "Kar yağsın", "fener:true", eski = son)
        yaparCizer("Feneri aç, bir de kar yağsın", "kar yağsın", "fener:true", eski = son)
        cizmez("Yarın kar yağacak mı?", "Hava nasıl?", "Kar yağıyor mu?")
        son = null
        cizmez("Kar yağdır", "Kış olsun", "Hava karlı olsun")
    }

    @Test fun degisiklikte_konu_dusmez() {
        val ev = Tarif("small red house", "A small red house by a lake.")
        val kar = Tarif("snow", "Snow is falling.")
        for (s in listOf("Kar yağsın", "Kar yağdır", "Bir de kar yağsın", "Kış olsun", "Hava karlı olsun", "Kar yağarken çiz", "Karlı yap", "Arka plana kar ekle"))
            assertEquals(s, Tarif("small red house", "A small red house by a lake. Snow is falling."), Cizim.konuyuKoru(s, ev, kar))
        fun ayni(soz: String, eski: Tarif, yeni: Tarif) = assertEquals(soz, yeni, Cizim.konuyuKoru(soz, eski, yeni))
        ayni("Kar yağsın", ev, Tarif("snowy red house", "A red house covered in snow."))
        ayni("Kar yağsın", Tarif("two cats", "Two cats play."), Tarif("cats in snow", "Two cats play in the snow."))
        assertEquals("konu düştü, tarif sağlam", Tarif("small red house", "A house in snow."), Cizim.konuyuKoru("Kar yağsın", ev, Tarif("snow on house", "A house in snow.")))
        // Çizilen şeyin kendisi değişsin isteniyor.
        val kedi = Tarif("orange cat", "An orange cat.")
        for (s in listOf("Kediyi köpek yap", "Kedi yerine köpek olsun", "Köpek olsun", "Kedi gitsin, köpek gelsin", "Başka bir hayvan ekle")) ayni(s, kedi, Tarif("dog", "A dog."))
        ayni("Şapka taksın", kedi, Tarif("cat wearing a red hat", "An orange cat with a red hat."))
        ayni("Yanına bir köpek ekle", kedi, Tarif("dog and cat", "A dog and an orange cat."))
        // Uygulama yeniden açılmış: konu bilinmez, tarifi bilinir.
        val eski = Tarif("", "An orange cat floats in space.")
        assertEquals(Tarif("", "An orange cat floats in space. Snow is falling."), Cizim.konuyuKoru("Kar yağsın", eski, kar))
        ayni("Kar yağsın", eski, Tarif("orange cat", "An orange cat in snow."))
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
