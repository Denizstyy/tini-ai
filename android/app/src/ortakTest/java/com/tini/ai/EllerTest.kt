package com.tini.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

class SahteTelefon : Telefon {
    val olan = ArrayList<String>()
    var kisiler: List<Kisi>? = listOf(Kisi("Annem", "111"), Kisi("Ahmet Yılmaz", "222"), Kisi("Ahmet Kaya", "333"), Kisi("Can", "444"))
    override fun uygulamalar() = listOf(
        "WhatsApp", "YouTube", "Kamera", "Ayarlar", "Spotify", "Google Haritalar", "Chrome", "Saat", "X", "Galeri", "Instagram", "Hesap Makinesi", "Telefon", "Müzik",
    ).map { Uygulama(it, it) }
    override fun ac(uygulama: Uygulama): Boolean = olan.add("ac:${uygulama.ad}")
    override fun adresAc(adres: String): Boolean = olan.add("adres:$adres")
    override fun alarmKur(saat: Int, dakika: Int, gunler: List<DayOfWeek>): Boolean = olan.add("alarm:$saat:$dakika" + if (gunler.isEmpty()) "" else ":" + gunler.joinToString("") { "${it.value}" })
    var alarm: LocalDateTime? = null
    override fun siradakiAlarm() = alarm
    override fun alarmlar(): Boolean = olan.add("alarmlar")
    override fun mesajYaz(numara: String, metin: String, whatsapp: Boolean): Boolean = olan.add("${if (whatsapp) "whatsapp" else "sms"}:$numara:$metin")
    override fun ayarSayfasi(sayfa: AyarSayfasi): Boolean = olan.add("ayar:$sayfa")
    override fun anaEkran(): Boolean = olan.add("anaekran")
    override fun maskot(gez: Boolean): Boolean = olan.add("maskot:$gez")
    override fun sayacKur(saniye: Int, not: String): Boolean = olan.add("sayac:$saniye:$not")
    override fun fener(acik: Boolean): Boolean = olan.add("fener:$acik")
    override var ses: Int = 50
    override fun medya(tus: Tus) { olan.add("medya:$tus") }
    override fun paylas(metin: String): Boolean = olan.add("paylas:$metin")
    override fun sevin(): Boolean = olan.add("sevin")
    override fun kimlik() = "Vivo V2247, Android 15."
    override fun durum() = "Pil yüzde 80."
    override fun rehber(ad: String) = kisiler?.filter { " ${sade(it.ad)} ".contains(" ${sade(ad)} ") }
    override fun numaraCevir(numara: String): Boolean = olan.add("ara:$numara")
}

class BellekNot : Notlar {
    var l = emptyList<String>()
    override fun oku() = l
    override fun yaz(notlar: List<String>) { l = notlar }
}

class BellekHatirlatici : Hatirlaticilar {
    val l = ArrayList<Hatirlatma>()
    var izin = true
    override fun hepsi() = l.toList()
    override fun ekle(zaman: LocalDateTime, metin: String, tekrar: List<DayOfWeek>, her: String): Boolean { l += Hatirlatma((l.maxOfOrNull { it.no } ?: 0) + 1, zaman, metin, tekrar, her); return izin }
    var calan: Hatirlatma? = null
    override fun sonCalan() = calan
    override fun sil(no: Int) { l.removeAll { it.no == no } }
}

class EllerTest {
    private val t = SahteTelefon()
    private val n = BellekNot()
    private val hafiza = BellekNot()
    private val h = BellekHatirlatici()
    private val liste = BellekNot()
    private var ayar = Ayar()
    private var saat = LocalDateTime.of(2026, 12, 24, 15, 5) // Perşembe
    private val yok = "http://127.0.0.1:1"
    private val gunluk = BellekNot()
    private val kartlar = BellekNot()
    private val eller = Eller(t, Internet(yok, yok, yok, yok, yok), n, hafiza, h, { ayar }, { f -> ayar = f(ayar) }, { "Son sözüm." }, Eglence(Random(1)), liste = liste, okul = Okul(BellekNot(), BellekNot(), h) { saat }, karne = Karne(BellekNot()) { saat }, gunluk = Gunluk(gunluk) { saat }, kartlar = kartlar) { saat }

    /** Hatırlatıcı kurar mı: zamanı ve sözü. */
    private fun kurar(soz: String, zaman: String, metin: String) {
        h.l.clear()
        val c = eller.yap(soz)
        assertEquals("$soz -> $c", listOf("$zaman $metin"), h.l.map { "${it.zaman} ${it.metin}" })
    }
    private fun olur(soz: String, is_: String) {
        t.olan.clear()
        val c = eller.yap(soz)
        assertEquals("$soz -> $c", listOf(is_), t.olan)
    }
    private fun der(soz: String, metin: String) {
        t.olan.clear()
        val c = (eller.yap(soz) as? ElSonucu.Cevap)?.metin
        assertTrue("$soz -> $c", c?.contains(metin) == true)
    }

    @Test fun uygulama_acar() {
        olur("WhatsApp'ı aç", "ac:WhatsApp"); olur("Kamerayı aç.", "ac:Kamera"); olur("Tini, lütfen YouTube'u açar mısın?", "ac:YouTube")
        olur("müziği aç", "ac:Müzik"); olur("whatsapp aç", "ac:WhatsApp"); olur("ayarları aç", "ac:Ayarlar"); olur("Haritayı aç", "ac:Google Haritalar")
        olur("Spotify uygulamasını aç", "ac:Spotify"); olur("hesap makinesini aç", "ac:Hesap Makinesi"); olur("Twitter'ı aç", "ac:X")
        olur("instagrama gir", "ac:Instagram"); olur("Tarayıcıyı aç", "ac:Chrome"); olur("galeriyi açsana", "ac:Galeri"); olur("Telefonu aç", "ac:Telefon")
        der("Whatsap'ı aç", "WhatsApp açıldı"); der("Netflix'i aç", "uygulama yok"); der("Instagrm'ı aç", "Instagram?")
        assertNull(eller.yap("ışığı aç")); assertNull(eller.yap("sana bir sır vereyim mi")); assertNull(eller.yap("yeni bir konu aç"))
    }

    @Test fun site_arama_harita() {
        olur("trendyol.com'u aç", "adres:https://trendyol.com"); olur("wikipedia.org aç", "adres:https://wikipedia.org")
        olur("YouTube'da Barış Manço aç", "adres:https://www.youtube.com/results?search_query=Bar%C4%B1%C5%9F+Man%C3%A7o")
        olur("Tarkan şarkısı çal", "adres:https://www.youtube.com/results?search_query=Tarkan+%C5%9Fark%C4%B1lar%C4%B1")
        olur("Google'da kedi maması aç", "adres:https://www.google.com/search?q=kedi+mamasi")
        olur("Taksim'e nasıl giderim", "adres:https://www.google.com/maps/dir/?api=1&destination=Taksim")
        olur("Bandırma'ya yol tarifi ver", "adres:https://www.google.com/maps/dir/?api=1&destination=Band%C4%B1rma")
    }

    @Test fun alarm_ve_sayac() {
        olur("Yediye alarm kur", "alarm:7:0"); olur("sabah yedi buçuğa alarm kur", "alarm:7:30"); olur("akşam 8'e alarm kur", "alarm:20:0")
        olur("Alarmı 06:45'e kur", "alarm:6:45"); olur("beni yarın sekize çeyrek kala uyandır", "alarm:7:45"); olur("dokuzu yirmi geçe alarm kur", "alarm:9:20")
        olur("On buçuğa alarm kurar mısın", "alarm:10:30"); olur("gece on bire alarm kur", "alarm:23:0"); olur("saat ona alarm kur", "alarm:10:0")
        olur("20 dakika sonraya alarm kur", "alarm:15:25"); olur("bire çeyrek kala alarm kur", "alarm:0:45"); olur("7.15'e alarm kur", "alarm:7:15")
        olur("Yarın sabah 7.30'u alan kurarmısın?", "alarm:7:30"); olur("Yarın sabah 7.30 ağlarım kurar mısın?", "alarm:7:30"); assertNull(eller.yap("Bana bir cümle kur"))
        der("alarm kur", "Saat kaça"); olur("yedi buçuğa", "alarm:7:30"); der("alarm kur", "Saat kaça"); olur("sekize", "alarm:8:0")
        olur("10 dakika sonra haber ver", "sayac:600:Tini"); olur("yarım saatlik sayaç kur", "sayac:1800:Tini")
        olur("1 saat 20 dakika zamanlayıcı kur", "sayac:4800:Tini"); olur("bir buçuk dakika say", "sayac:90:Tini"); der("zamanlayıcı kur", "Kaç dakika"); olur("beş", "sayac:300:Tini"); der("sayaç kur", "Kaç dakika"); olur("on beş dakika", "sayac:900:Tini")
    }

    @Test fun telefon_isleri() {
        olur("Feneri aç", "fener:true"); olur("el fenerini kapat", "fener:false")
        olur("müziği durdur", "medya:DURAKLAT"); olur("sonraki şarkı", "medya:SONRAKI"); olur("önceki şarkıya dön", "medya:ONCEKI"); olur("müziği devam ettir", "medya:OYNAT")
        der("sesi aç", "yüzde 70"); der("sesi yüzde otuz yap", "yüzde 30"); der("Sesi kıs", "yüzde 10"); der("sesi kapat", "kapattım"); der("sesi sonuna kadar aç", "yüzde 100")
        der("şarjım ne kadar", "80"); der("pil kaç", "80"); der("telefonda ne kadar yer kaldı", "80")
        olur("Annemi ara", "ara:111"); olur("Can'ı ara", "ara:444"); olur("Ahmet Kaya'yı arar mısın?", "ara:333"); der("Ahmet'i ara", "Hangisi"); olur("Kaya", "ara:333"); der("Ahmet'i ara", "Hangisi"); olur("ilki", "ara:222"); der("Ahmet'i ara", "Hangisi"); der("vazgeç", "vazgeçtim"); der("Zeynep'i ara", "bulamadım")
        olur("0532 123 45 67'yi ara", "ara:05321234567")
        t.kisiler = null; der("annemi ara", "izni")
        der("anneme mesaj at", "izni")
    }

    @Test fun alarm_gunleri() {
        olur("her gün yediye alarm kur", "alarm:7:0:1234567"); olur("hafta içi her sabah 6.30'a alarm kur", "alarm:6:30:12345"); olur("her pazartesi sekize alarm kur", "alarm:8:0:1")
        // Saat uygulaması bugün çalardı: yarın akşam için Tini hatırlatır.
        h.l.clear(); t.olan.clear(); der("yarın akşam 8'e alarm kur", "hatırlatıcı"); assertEquals("2026-12-25T20:00", h.l.single().zaman.toString()); assertTrue(t.olan.isEmpty())
        h.l.clear(); der("cumartesi dokuza alarm kur", "cumartesi günü saat 9.00"); assertEquals("2026-12-26T09:00", h.l.single().zaman.toString())
        olur("yarın sabah dokuza alarm kur", "alarm:9:0"); olur("alarmı kapat", "alarmlar"); olur("alarmlarımı göster", "alarmlar")
    }

    @Test fun hatirlatici() {
        kurar("Yarın dokuzda ilacımı hatırlat", "2026-12-25T09:00", "ilacımı"); kurar("on dakika sonra çayı hatırlat", "2026-12-24T15:15", "çayı")
        kurar("Akşam sekizde annemi aramamı hatırlat", "2026-12-24T20:00", "annemi aramamı"); kurar("Bana yarın sabah 7.30'da toplantıyı hatırlatır mısın?", "2026-12-25T07:30", "toplantıyı")
        kurar("Cuma günü saat onda faturayı ödemeyi hatırlat", "2026-12-25T10:00", "faturayı ödemeyi"); kurar("15 Ocak'ta doğum gününü hatırlat", "2027-01-15T09:00", "doğum gününü")
        kurar("beşte marketi hatırlat", "2026-12-24T17:00", "marketi"); kurar("yarım saat sonra fırını kapatmamı hatırlat", "2026-12-24T15:35", "fırını kapatmamı")
        kurar("iki ekmek almayı yarın hatırlat", "2026-12-25T09:00", "iki ekmek almayı"); kurar("haftaya salı üçte dişçiyi hatırlat", "2026-12-29T15:00", "dişçiyi")
        kurar("Bir saat sonra bana su içmemi hatırlat", "2026-12-24T16:05", "su içmemi"); kurar("gece on birde kapıyı kilitlemeyi hatırlat", "2026-12-24T23:00", "kapıyı kilitlemeyi")
        h.l.clear(); der("çöpü atmamı hatırlat", "Ne zaman"); der("yarın akşam yedide", "yarın saat 19.00"); assertEquals("çöpü atmamı", h.l.single().metin)
        der("hatırlatıcılarım neler", "yarın saat 19.00, çöpü atmamı"); der("hatırlatıcıları sil", "sildim"); assertTrue(h.l.isEmpty()); der("hatırlatıcılarım neler", "yok")
        h.izin = false; der("yarın dokuzda ilacımı hatırlat", "bildirim iznim yok"); der("bugün sabah dokuzda ilacımı hatırlat", "geçti")
        assertNull(eller.yap("bu şarkı bana seni hatırlatıyor"))
    }

    @Test fun mesaj_ve_ayarlar() {
        olur("anneme mesaj at geç kalacağım", "sms:111:geç kalacağım"); olur("Can'a WhatsApp'tan mesaj gönder: yoldayım", "whatsapp:444:yoldayım")
        der("Can'a mesaj yaz", "ne yazayım"); olur("Akşama gel, yemek var.", "sms:444:Akşama gel, yemek var.")
        t.olan.clear(); der("Ahmet'e mesaj at selam", "Hangisi"); der("Yılmaz olan", "hazırladım"); assertEquals(listOf("sms:222:selam"), t.olan)
        der("Zeynep'e mesaj at", "bulamadım"); der("Ali'ye mail gönder", "gönderemiyorum")
        olur("Wifi'yi kapat", "ayar:WIFI"); olur("bluetooth'u aç", "ayar:BLUETOOTH"); olur("uçak modunu aç", "ayar:UCAK"); olur("mobil veriyi kapat", "ayar:MOBIL_VERI"); olur("telefonu sessize al", "ayar:SES"); olur("parlaklığı artır", "ayar:EKRAN")
        olur("YouTube'u kapat", "anaekran"); olur("ana ekrana dön", "anaekran")
    }

    @Test fun ikisi_birden() {
        t.olan.clear(); t.ses = 50; der("Feneri aç ve sesi yüzde otuz yap", "yüzde 30"); assertEquals(listOf("fener:true"), t.olan)
        t.olan.clear(); der("müziği durdur, feneri kapat", "eneri"); assertEquals(listOf("medya:DURAKLAT", "fener:false"), t.olan)
        assertNull(eller.yap("Ali ve Ayşe geldi")); olur("feneri aç", "fener:true")
    }

    @Test fun tini_kendisi() {
        der("Neler yapabilirsin?", "Alarm"); der("sen ne yapabiliyorsun", "Alarm"); der("yardım", "Alarm"); der("tekrar et", "Son sözüm"); der("ne dedin", "Son sözüm")
        der("Bana Deniz de", "Deniz"); assertEquals("Deniz", ayar.isim); der("adım ne", "Deniz"); der("benim adım Ayşe Nur", "Ayşe Nur"); assertEquals("Ayşe Nur", ayar.isim)
        der("dolaşma", "duruyorum"); assertEquals(false, ayar.dolas); der("dolaş", "gezinti"); assertEquals(true, ayar.dolas); der("büyü", "büyük"); assertEquals(Boy.BUYUK, ayar.boy); der("büyü", "Daha fazla")
        der("daha hızlı konuş", "Böyle"); assertEquals(1.2f, ayar.hiz, .001f); der("erkek sesiyle konuş", "sesle"); assertEquals(5, ayar.ses); der("sesini değiştir", "Erkek 2"); assertEquals(6, ayar.ses)
        olur("gizlen", "maskot:false"); olur("ekrana gel", "maskot:true")
        der("Şunu unutma: kahveyi şekersiz severim", "unutmam"); assertEquals(listOf("kahveyi şekersiz severim"), hafiza.l); der("Kedimin adı Pamuk, aklında tut", "unutmam"); assertEquals(2, hafiza.l.size)
        der("hakkımda ne biliyorsun", "Pamuk"); der("hafızanı sil", "sildim"); assertTrue(hafiza.l.isEmpty())
        der("bana bir fıkra anlat", ""); der("Bir fıkra daha", ""); der("yazı tura at", "geldi"); der("zar at", "geldi"); der("1 ile 10 arasında sayı tut", ".")
        val (soru, yanit) = Eglence(Random(1)).also { it.fikra() }.bilmece(); der("bilmece sor", soru.take(10)); der("bence $yanit", "Bildin"); der("bir bilmece sor", "nedir"); der("bilmiyorum", "Cevap"); der("bilmece sor", "nedir"); olur("feneri aç", "fener:true")
    }

    @Test fun yarim_kalan_soru_unutulur() {
        der("alarm kur", "Saat kaça"); saat = saat.plusMinutes(10); assertNull(eller.yap("on ikiye"))
        der("not al", "Ne yazayım"); der("ekmek alınacak", "Not aldım"); assertEquals(listOf("ekmek alınacak"), n.l)
        der("Instagrm'ı aç", "Instagram?"); olur("evet", "ac:Instagram"); der("Instagrm'ı aç", "Instagram?"); olur("Kamerayı aç", "ac:Kamera")
        assertNull(eller.yap("evet"))
    }

    @Test fun zaman_sozleri() {
        val b = saat.toLocalDate()
        for ((s, g) in listOf("yarin" to "2026-12-25", "obur gun" to "2026-12-26", "pazartesi" to "2026-12-28", "haftaya pazartesi" to "2026-12-28", "haftaya cuma" to "2027-01-01", "3 gun sonra" to "2026-12-27", "2 mart" to "2027-03-02", "hafta sonu" to "2026-12-26"))
            assertEquals(s, g, Zaman.gunBul(s, b).toString())
        assertNull(Zaman.gunBul("nasilsin", b)); assertNull(Zaman.gunBul("30 subat", b))
        assertEquals("9.20", Zaman.saatBul("9 u 20 gece")!!.yazi); assertEquals("14.00", Zaman.saatBul("ogleden sonra 2 de")!!.yazi); assertNull(Zaman.saatBul("2 ekmek", kesin = true))
    }

    @Test fun saat_hesap_not() {
        der("Saat kaç?", "15.05"); der("bugün günlerden ne", "24 Aralık 2026, Perşembe"); der("yarın günlerden ne", "Cuma"); der("10 gün sonra ayın kaçı", "3 Ocak")
        der("12 kere 12 kaç eder", "144"); der("Yirmi beş artı on yedi kaç?", "42"); der("100 bölü 8", "12,5"); der("(2+3)*4", "20"); der("200'ün yüzde 15'i kaç", "30"); der("5 bölü 0", "bölünmez")
        der("yedi çarpı sekiz", "56"); der("bir artı bir kaç eder", "2")
        der("not al: yarın süt alınacak", "Not aldım"); assertEquals(listOf("yarın süt alınacak"), n.l); der("notlarımı oku", "süt"); der("notlarımı sil", "sildim"); assertEquals(emptyList<String>(), n.l)
        der("kendimi öldürmek istiyorum", "112")
    }

    @Test fun hava_ve_internet() {
        der("hava nasıl", "Hangi şehirdesin"); der("Bandırma", "ulaşamadım"); der("İstanbul'da hava nasıl?", "ulaşamadım"); der("internette en yakın yıldızı ara", "ulaşamadım")
        ayar = ayar.copy(internet = false); der("Ankara'da yarın yağmur yağacak mı", "kapatmışsın")
    }

    @Test fun tekrar_eden_hatirlatici() {
        fun kur(soz: String, zaman: String, metin: String, gunler: String) { kurar(soz, zaman, metin); assertEquals(soz, gunler, h.l.single().tekrar.joinToString("") { "${it.value}" }) }
        kur("Her gün dokuzda ilacımı hatırlat", "2026-12-25T09:00", "ilacımı", "1234567"); kur("her akşam sekizde köpeği gezdirmeyi hatırlat", "2026-12-24T20:00", "köpeği gezdirmeyi", "1234567")
        kur("Hafta içi her sabah yedi buçukta servisi hatırlat", "2026-12-25T07:30", "servisi", "12345"); kur("her pazartesi üçte toplantıyı hatırlat", "2026-12-28T15:00", "toplantıyı", "1")
        kur("her perşembe saat 14.00'te çöpü hatırlat", "2026-12-31T14:00", "çöpü", "4")
        kur("her gün onda kediyi beslemeyi hatırlat", "2026-12-25T10:00", "kediyi beslemeyi", "1234567"); kurar("yarın onda faturayı hatırlat", "2026-12-25T10:00", "faturayı")
        h.l.clear(); der("her gün ilacımı hatırlat", "Saat kaçta"); der("dokuzda", "her gün saat 9.00 hatırlatırım: ilacımı"); assertEquals(7, h.l.single().tekrar.size)
        der("hatırlatıcılarım neler", "her gün saat 9.00, ilacımı")
        kurar("yarın herkesi aramayı hatırlat", "2026-12-25T09:00", "herkesi aramayı")
    }

    @Test fun yalniz_soylenen_hatirlatici_silinir() {
        fun kur() { h.l.clear(); eller.yap("yarın dokuzda ilacımı hatırlat"); eller.yap("yarın onda faturayı ödemeyi hatırlat"); eller.yap("yarın on birde çayı hatırlat") }
        fun kalan() = h.l.map { it.metin }
        kur(); der("ilaç hatırlatıcısını sil", "ilacımı"); assertEquals(listOf("faturayı ödemeyi", "çayı"), kalan())
        kur(); der("son hatırlatıcıyı sil", "çayı"); assertEquals(2, h.l.size)
        kur(); der("hatırlatıcıyı sil", "Hangisini"); assertEquals(3, h.l.size); der("faturayı", "faturayı"); assertEquals(listOf("ilacımı", "çayı"), kalan())
        kur(); der("diş hatırlatıcısını sil", "bulamadım"); assertEquals(3, h.l.size)
        kur(); der("bütün hatırlatıcıları sil", "3 hatırlatıcıyı"); assertTrue(h.l.isEmpty())
    }

    @Test fun belirsiz_saat_baska_gun_gunduzdur() {
        kurar("yarın ikide dişçiyi hatırlat", "2026-12-25T14:00", "dişçiyi"); kurar("yarın sabah dörtte sahuru hatırlat", "2026-12-25T04:00", "sahuru"); kurar("yarın gece ikide maçı hatırlat", "2026-12-25T02:00", "maçı")
        kurar("üçte marketi hatırlat", "2026-12-25T15:00", "marketi")
        saat = saat.withHour(23); kurar("ikide fırını hatırlat", "2026-12-25T02:00", "fırını")
    }

    @Test fun alisveris_listesi() {
        der("alışveriş listem", "boş"); der("Listeye süt, ekmek ve yumurta ekle", "süt, ekmek, yumurta"); der("alışveriş listesine peynir ekler misin?", "peynir"); der("deterjanı listeye yaz", "deterjanı")
        assertEquals(listOf("süt", "ekmek", "yumurta", "peynir", "deterjanı"), liste.l)
        der("listeye süt ekle", "Zaten"); der("listede ne var", "süt, ekmek"); der("alışveriş listemi oku", "yumurta")
        der("listeden ekmeği sil", "Sildim: ekmek"); der("sütü listeden çıkar", "Sildim: süt"); der("listeden çayı sil", "bulamadım"); assertEquals(listOf("yumurta", "peynir", "deterjanı"), liste.l)
        der("listeyi temizle", "boşalttım"); assertTrue(liste.l.isEmpty())
        assertNull(eller.yap("Bana film listesi öner")); assertNull(eller.yap("Bir liste yap"))
    }

    @Test fun tek_not_silinir() {
        n.l = listOf("süt alınacak", "Ali'yi ara", "fatura ödenecek")
        der("süt notunu sil", "süt alınacak"); der("son notu sil", "fatura"); assertEquals(listOf("Ali'yi ara"), n.l); der("notu sil", "Ali"); der("notu sil", "Hiç notun yok")
        n.l = listOf("a bir", "b iki", "c üç"); der("ikinci notu sil", "b iki"); der("1. notu sil", "a bir"); der("not alır mısın yarın sınav var", "Not aldım: yarın sınav var")
    }

    @Test fun hafiza_dolunca_eskisi_sessizce_silinmez() {
        hafiza.l = (1..Eller.EN_COK_HAFIZA).map { "bilgi numara $it" }
        der("Şunu unutma: kahveyi şekersiz severim", "yer kalmadı"); assertEquals("bilgi numara 1", hafiza.l.first()); assertEquals(Eller.EN_COK_HAFIZA, hafiza.l.size)
        der("Şunu unutma: Bilgi numara 1", "zaten")
    }

    @Test fun birim_ve_gun_sayisi() {
        der("5 mil kaç kilometre", "5 mil 8,047 kilometre"); der("70 inç kaç santim eder", "177,8 santim"); der("100 fahrenhayt kaç derece", "37,78 derece"); der("iki buçuk saat kaç dakika", "150 dakika"); der("bir kilo kaç gram", "1000 gram"); der("0 derece kaç fahrenhayt", "32 fahrenhayt"); der("3 dönüm kaç metrekare", "3000 metrekare")
        assertNull(eller.yap("5 kilo kaç metre")); assertNull(eller.yap("İki elma kaç armut"))
        der("yılbaşına kaç gün var", "8 gün var: 1 Ocak 2027"); der("15 ocağa kaç gün kaldı", "22 gün"); der("cumaya kaç gün var", "1 gün"); der("cumhuriyet bayramına kaç gün var", "29 Ekim 2027"); der("tatile kaç gün var", "ilk tatil Yılbaşı")
    }

    @Test fun baska_araliklarla_hatirlatir() {
        fun kur(soz: String, zaman: String, metin: String, her: String) { kurar(soz, zaman, metin); assertEquals(soz, her, h.l.single().her) }
        kur("her ayın 15'inde kirayı hatırlat", "2027-01-15T09:00", "kirayı", "ay15"); kur("ayın on beşinde saat 10'da kirayı hatırlat", "2027-01-15T10:00", "kirayı", ""); kur("ayın yirmisinde kirayı hatırlat", "2027-01-20T09:00", "kirayı", "")
        kur("her ayın son günü faturayı hatırlat", "2026-12-31T09:00", "faturayı", "ay31"); kur("iki günde bir akşam sekizde ilacımı hatırlat", "2026-12-24T20:00", "ilacımı", "gun2")
        kur("her saat su içmeyi hatırlat", "2026-12-24T16:00", "su içmeyi", "saat1"); kur("her yıl 5 martta babamı aramayı hatırlat", "2027-03-05T09:00", "babamı aramayı", "yil")
        kurar("akşama ekmek almayı hatırlat", "2026-12-24T19:00", "ekmek almayı"); kurar("yarın akşam çöpü hatırlat", "2026-12-25T19:00", "çöpü"); kurar("gece yarısı ışıkları hatırlat", "2026-12-25T00:00", "ışıkları")
        fun sonra(her: String, an: String, simdi: String) = Zaman.herSonraki(her, LocalDateTime.parse(an), LocalDateTime.parse(simdi)).toString()
        assertEquals("2027-02-28T09:00", sonra("ay31", "2027-01-31T09:00", "2027-01-31T09:00")); assertEquals("2027-03-31T09:00", sonra("ay31", "2027-02-28T09:00", "2027-02-28T09:00"))
        assertEquals("2027-01-02T09:00", sonra("saat1", "2027-01-01T22:00", "2027-01-01T22:00")); assertEquals("2027-06-02T09:00", sonra("gun2", "2027-01-01T09:00", "2027-05-31T10:00")); assertEquals("2030-03-05T09:00", sonra("yil", "2027-03-05T09:00", "2029-04-01T09:00"))
        assertEquals("null", sonra("olmaz", "2027-01-01T09:00", "2027-01-01T09:00"))
    }

    @Test fun ders_calisma_ve_hesap() {
        der("bayrama kaç gün var", "Ramazan Bayramı"); der("1000 gram kaç kilo", "1000 gram 1 kilo"); der("kurban bayramına kaç gün var", "16 Mayıs 2027"); der("sömestr ne zaman", "25 Ocak 2027"); der("karne ne zaman", "22 Ocak 2027")
        kurar("25 dakika ders çalışacağım", "2026-12-24T15:30", "mola zamanı, eline sağlık"); assertTrue(t.olan.isEmpty())
        for (s in listOf("yarın 3 saat çalışacağım", "5 dakika sonra ders çalışacağım", "bugün çok çalıştım")) { h.l.clear(); assertNull(s, eller.yap(s)); assertTrue(s, h.l.isEmpty()) }
        der("70, 80 ve 90'ın ortalaması kaç", "80"); der("notlarım 70 85 90 ortalamam kaç", "81,67"); der("350 lira yüzde 20 indirimle kaç lira", "280"); der("144'ün karekökü kaç", "12"); der("5 üzeri 3 kaç", "125"); der("dün günlerden neydi", "23 Aralık"); der("2008 doğumluyum kaç yaşındayım", "18")
        eller.yap("sesi yarıya indir"); assertEquals(50, t.ses); eller.yap("son ses yap"); olur("fotoğraf çek", "ac:Kamera"); olur("Tarkan çal", "adres:https://www.youtube.com/results?search_query=Tarkan")
    }

    @Test fun zihni_uyandirmadan_cevaplar() {
        for (s in listOf("Merhaba", "Selam Tini", "Nasılsın?", "Merhaba Tini, nasılsın?", "Naber kanka", "Teşekkür ederim", "Sağ ol", "Günaydın", "İyi geceler Tini", "İyi akşamlar")) assertTrue(s, eller.yap(s) is ElSonucu.Cevap)
        for (s in listOf("Merhaba demek neden güzel", "Nasılsın diye sorana ne denir", "Teşekkür mektubu yaz", "Annem nasıl", "Günaydın şiiri yaz")) assertNull(s, eller.yap(s))
        fun s(t: String) = Sozler.dunyaSaati(t, LocalDateTime.of(2026, 12, 24, 15, 5), java.time.ZoneId.of("Europe/Istanbul"))
        assertEquals("New York'ta saat 7.05.", s("new york ta saat kac")); assertEquals("Tokyo'da saat 21.05.", s("tokyo da saat kac")); assertEquals("Londra'da saat 12.05.", s("londra saati")); assertNull(s("saat kac"))
        der("geçen cuma ayın kaçıydı", "18 Aralık 2026"); der("15 mart hangi gün", "15 Mart 2027, Pazartesi"); der("bir düzine kaç eder", "12"); der("yarım kilo kaç gram", "500 gram"); der("bir yılda kaç hafta var", "52,14")
        olur("en yakın eczane nerede", "adres:https://www.google.com/maps/search/?api=1&query=en+yak%C4%B1n+eczane"); olur("ambulans çağır", "ara:112"); olur("WhatsApp'tan anneme yaz: geldim", "whatsapp:111:geldim"); olur("karanlık modu aç", "ayar:EKRAN"); olur("sayacı durdur", "ac:Saat")
        eller.yap("not al fizik ödevi sayfa 45"); eller.yap("not al süt"); der("fizik notlarımı göster", "fizik ödevi sayfa 45."); der("yeni sohbet aç", "Yeni sohbet"); der("yazı tura", "geldi")
    }

    @Test fun ezberden_bilir_ve_calistirir() {
        for ((s, c) in listOf("Fransa'nın başkenti neresi?" to "Fransa'nın başkenti Paris.", "türkiyenin başkenti" to "Türkiye'nin başkenti Ankara.", "Irak'ın başkenti nedir" to "Irak'ın başkenti Bağdat.", "Tokyo hangi ülkenin başkenti" to "Tokyo, Japonya'nın başkenti.",
            "elmanın ingilizcesi ne" to "İngilizcesi \"apple\".", "apple ne demek" to "\"apple\", elma demek.", "ingilizce book ne demek" to "\"book\", kitap demek.")) assertEquals(s, c, (eller.yap(s) as ElSonucu.Cevap).metin)
        assertEquals("Portekiz'in", Ogretmen.nin("Portekiz")); assertEquals("Ürdün'ün", Ogretmen.nin("Ürdün")); assertEquals("Rusya'nın", Ogretmen.nin("Rusya"))
        assertEquals(Ogretmen.KELIMELER.size, Ogretmen.KELIMELER.map { it.first }.toSet().size); assertEquals(Ogretmen.BASKENTLER.size, Ogretmen.BASKENTLER.map { it.first }.toSet().size)
        for (x in listOf("aşk ne demek", "Atlantis'in başkenti neresi", "ingilizce öğretmenim çok iyi")) assertNull(x, Ogretmen.bil(sade(x)))
        for (basla in listOf("ingilizce kelime sor", "başkent sor")) {
            var c = (eller.yap(basla) as ElSonucu.Cevap).metin
            repeat(5) {
                val yanit = Regex("\"(.+?)\" ne demek\\?$").find(c)?.let { m -> Ogretmen.KELIMELER.first { it.first == m.groupValues[1] }.second.last() } ?: Ogretmen.BASKENTLER.first { c.endsWith("${Ogretmen.nin(it.first)} başkenti neresi?") }.second
                c = (eller.yap(yanit) as ElSonucu.Cevap).metin; assertTrue("$yanit -> $c", c.startsWith("Doğru"))
            }
            der("patlıcan", "Olmadı, "); der("bilmiyorum", "?"); der("yeter", "5 doğru")
        }
        eller.yap("başkent sor"); olur("feneri aç", "fener:true"); assertTrue((eller.yap("görüşürüz") as ElSonucu.Cevap).bitir)
    }

    @Test fun gunluk_hesaplar_ve_isler() {
        der("45'in yarısı kaç", "22,5"); der("120'nin üçte biri kaç", "Sonuç 40."); der("50'nin beşte ikisi kaç", "Sonuç 20."); der("80'in çeyreği kaç", "Sonuç 20."); der("750 lirayı 5 kişiye böl", "150 lira"); der("hesabı 4 kişiye böl 100 lira", "25 lira")
        der("70 kilo 175 cm vücut kitle indeksim kaç", "22,9"); der("vücut kitle indeksi 70 kilo 1.75 boy", "22,9"); der("vücut kitle indeksim kaç", "Kilonu ve boyunu"); der("2028 artık yıl mı", "2028 artık yıl."); der("2027 artık yıl mı", "değil")
        der("1'den 5'e kadar say", "1, 2, 3, 4, 5"); der("5'ten geri say", "5, 4, 3, 2, 1"); der("100 gün sonra", "3 Nisan 2027"); der("yaz tatiline ne kadar kaldı", "25 Haziran 2027"); der("yılbaşına kaç hafta var", "8 gün (1 hafta 1 gün) var")
        eller.yap("sesi 30 yap"); assertEquals(30, t.ses); olur("anneme eve geliyorum yaz", "sms:111:eve geliyorum"); der("annemin numarası ne", "Annem: 111."); olur("bana bir şarkı aç", "medya:OYNAT"); olur("telefonun ışığını yak", "fener:true")
        kurar("10 dakika mola ver", "2026-12-24T15:15", "mola bitti, derse dönelim")
        eller.yap("listeye ekmek süt yumurta ekle"); der("listede ne var", "ekmek, süt, yumurta"); eller.yap("listeye tuvalet kağıdı ekle"); der("listede ne var", "yumurta, tuvalet kağıdı")
        for (s in listOf("anneme hediye ne alsam yaz", "anneme bir şiir yaz")) { t.olan.clear(); assertNull("$s ${eller.yap(s)}", eller.yap(s)); assertTrue(t.olan.isEmpty()) }
    }

    @Test fun oyunlar() {
        der("taş kağıt makas oynayalım", "Sen ne seçtin"); der("taş", "Ben "); der("makas", "Ben "); assertNull(eller.yap("bugün okulda çok yoruldum"))
        der("çarpım tablosu sor", "kere")
        var soru = (eller.yap("bilmiyorum") as ElSonucu.Cevap).metin
        repeat(5) { val (a, b) = Regex("(\\d) kere (\\d) kaç eder").find(soru)!!.destructured; soru = (eller.yap("${a.toInt() * b.toInt()}") as ElSonucu.Cevap).metin; assertTrue(soru, "Doğru" in soru) }
        der("yeter", "5 doğru")
        der("sayı tahmin oyunu oynayalım", "Tahmin et")
        var alt = 1; var ust = 100
        while (true) { val n = (alt + ust) / 2; val c = (eller.yap("$n") as ElSonucu.Cevap).metin; if ("Bildin" in c) break; if ("büyük" in c) alt = n + 1 else ust = n - 1; assertTrue(c, alt <= ust) }
        olur("feneri aç", "fener:true")
        der("oyun oynayalım", "hangisi"); der("başkent olsun", "başkenti neresi"); eller.yap("yeter"); der("canım sıkılıyor", "hangisi"); der("sayı tahmin", "Tahmin et"); assertNull(eller.yap("bugün okulda çok yoruldum"))
    }

    @Test fun uzun_yazi_is_yaptirmaz() {
        val uzun = "Bu yazıda bir sürü şey anlatılıyor. ".repeat(25)
        assertNull(eller.yap("Şunu özetle: $uzun sonra not al dedi, dolar kaç lira oldu? Feneri aç")); assertTrue(t.olan.isEmpty() && n.l.isEmpty())
        der("Not al: $uzun", "Not aldım"); assertEquals(1, n.l.size)
    }

    @Test fun sohbet_modele_kalir() {
        for (s in listOf("Bana bir hikâye anlat", "Bugün çok yorgunum", "Sence kahve mi çay mı?", "İki kedi arasındaki fark ne", "Moralim bozuk",
            "Annem beni üzdü", "Bana kendinden bahset", "Müzik sever misin?", "Sesin çok güzel", "Saat kaçta uyumalıyım?", "Havalı bir isim öner", "Not ortalamam düştü", "Alarm neden çalar", "Beni unutma", "Bana doğruyu söyle", "Adım gibi eminim", "Sesin neden kalın", "Uyumadan önce ne yapayım", "Dur bakalım", "Annem kimdir sence", "Aşk nedir sence", "Seni seviyorum ve özlüyorum", "Cumartesi ne yapalım", "Ona ne diyeyim", "Kapıyı aç"))
            assertNull("$s -> ${eller.yap(s)}", eller.yap(s))
        assertTrue(t.olan.isEmpty())
    }

    @Test fun hedef_aksam_hatirlatilir() {
        val k = Gunluk(BellekNot()) { LocalDateTime.of(2026, 12, 24, 15, 5) }; val h2 = BellekHatirlatici()
        val e = Eller(t, Internet(yok, yok, yok, yok, yok), BellekNot(), BellekNot(), h2, { Ayar() }, {}, gunluk = k) { LocalDateTime.of(2026, 12, 24, 15, 5) }
        fun der(soz: String, gecen: String) = (e.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> assertTrue("$soz: $c", c != null && gecen in c) }
        der("hedefimi akşam hatırlat", "hedefin yok"); der("günlük hedefim 50 soru", "50 soru"); assertNull(k.hafta()); assertEquals("Hedefine: 50 soru kaldı.", k.kalanHedef())
        der("hedefimi akşam hatırlat", "her gün saat 20.00"); der("her akşam 9da hedefimi hatırlat", "saat 21.00"); assertEquals(1, h2.l.size)
        der("hedef hatırlatmasını kapat", "hatırlatmam"); assertEquals(0, h2.l.size)
        der("50 soru çözdüm", "tutturdun"); assertNull(k.kalanHedef())
        k.ekle("soru", java.math.BigDecimal(20), gun = java.time.LocalDate.of(2026, 12, 20)); assertEquals(listOf(0, 0, 20, 0, 0, 0, 50), k.hafta()!!.gunler.map { it.second })
    }

    @Test fun bilinemeyen_sorular_yeniden_sorulur() {
        val y = BellekNot()
        val e = Eller(t, Internet(yok, yok, yok, yok, yok), BellekNot(), BellekNot(), h, { Ayar() }, {}, eglence = Eglence(Random(3)), yanlislar = y) { LocalDateTime.of(2026, 12, 24, 15, 5) }
        fun de(soz: String) = (e.yap(soz) as ElSonucu.Cevap).metin
        assertTrue("Bilemediğin bir soru yok" in de("yanlışlarımı sor"))
        val gorulen = ArrayList(listOf(de("tarih testi yap"))); repeat(8) { gorulen += de("bilmiyorum").substringAfter(". ") }
        assertEquals("aynı soru hemen yinelenmez", 9, gorulen.toSet().size); assertEquals(8, y.l.size)
        assertTrue("Bilemediğin 8 soru" in de("yeter"))
        val ilk = y.l.first().split(" | "); assertTrue(de("yanlışlarımı sor").endsWith(ilk[0]))
        assertTrue(de(ilk[1].split('/').first()).startsWith("Doğru! ")); assertEquals(7, y.l.size)
        assertTrue(de("bilmiyorum").startsWith(y.l.last().split(" | ")[2])); assertEquals(7, y.l.size)
        assertTrue("7 soru kaldı" in de("yeter"))
        repeat(8) { if (y.l.isNotEmpty()) { if (it == 0) de("yanlışlarımı sor"); de(y.l.first().split(" | ")[1].split('/').first()) } }; assertEquals(0, y.l.size)
        assertTrue("Hangi dersten" in de("beni sınava hazırla")); assertTrue(de("fen").endsWith("?"))
        assertNull(e.yap("tarih sınavı yapıldı mı"))
    }

    @Test fun ders_hesaplari() {
        der("3x+5=20 çöz", "x = 5."); der("2(x+3) = 4x - 2 denklemini çöz", "x = 4."); der("x² - 5x + 6 = 0", "x = 2 ya da x = 3."); der("x^2 = 49", "x = -7 ya da x = 7."); der("x² + 1 = 0", "gerçek kökü yok"); der("x² - 4x + 4 = 0", "x = 2, iki kök de aynı"); der("2x + 1 = 2x + 3 x kaç", "çözümü yok"); der("x/2 = 3,5 ise x kaçtır", "x = 7.")
        der("12 ile 18'in ebobu kaç", "6."); der("12 ve 18 ekok", "36."); der("17 asal mı", "Evet"); der("91 asal sayı mı", "7 ile bölünür"); der("60'ın asal çarpanları", "2 x 2 x 3 x 5"); der("36'nın bölenleri neler", "9 böleni"); der("5 faktöriyel kaç", "120")
        der("20, 80'in yüzde kaçı", "Yüzde 25."); der("80 lira 100 lira üzerinden yüzde kaç", "Yüzde 80.")
        der("yarıçapı 5 cm olan dairenin alanı", "78,54 santimetrekare. Pi 3 alınırsa 75."); der("çapı 10 olan çemberin çevresi kaç", "31,42"); der("kenarı 4 olan karenin alanı", "16."); der("dik kenarları 3 ve 4 olan üçgenin hipotenüsü", "5."); der("kısa kenarı 3 uzun kenarı 5 olan dikdörtgenin çevresi", "16."); der("taban 6 yükseklik 4 üçgen alanı", "12."); der("kenarları 1, 2 ve 9 olan üçgenin çevresi", "üçgen olmaz")
        for (s in listOf("bahçenin kenarı 5 metre ise kaç ağaç dikilir", "y = 3x denklemini anlat", "a = b", "x^3 = 8", "5 elmanın 2 si çürükse kaç kalır")) assertNull(s, eller.yap(s))
    }

    @Test fun ders_bilgileri() {
        assertEquals(81, Bilgiler.ILLER.size); assertEquals(81, Bilgiler.ILLER.toSet().size)
        der("balıkesirin plakası kaç", "10."); der("Şanlıurfa'nın plakası", "63."); der("vanın plakası", "65."); der("aydının plakası ne", "09."); der("34 plaka neresi", "İstanbul"); der("99 plaka", "yok"); der("izmit plakası", "41.")
        der("altının simgesi ne", "Au"); der("hidrojenin atom numarası", "1."); der("fe hangi element", "Demir"); der("8. element", "Oksijen"); der("suyun formülü ne", "H2O"); der("İranın başkenti neresi", "Tahran"); der("yunanistanın başkenti", "Atina"); der("kitabın ingilizcesi", "book")
        der("cumhuriyet ne zaman ilan edildi", "29 Ekim 1923"); der("Atatürk ne zaman öldü", "10 Kasım 1938"); der("istanbul hangi yıl fethedildi", "1453"); der("ikinci dünya savaşı ne zaman bitti", "1945"); der("su kaç derecede kaynar", "100"); der("yılın kaçıncı günündeyiz", "358."); der("hangi haftadayız", "52.")
        for (s in listOf("İstanbul'a bilet ne zaman alınır", "Atatürk ne zaman cumhurbaşkanı oldu", "annem ne zaman gelecek", "ay ne zaman dolacak")) assertNull(s, eller.yap(s))
        der("plaka sor", "plakası?"); der("bilmiyorum", "plakası?"); eller.yap("yeter"); der("element sor", "simgesi?"); eller.yap("yeter")
    }

    @Test fun erteler_paylasir_ve_ayarlar() {
        kurar("10 dakika sonra ilacı hatırlat", "2026-12-24T15:15", "ilacı"); der("ilacı 20 dakika ertele", "20 dakika erteledim"); assertEquals("2026-12-24T15:35", h.l.single().zaman.toString())
        der("bugünkü hatırlatıcılarım", "15.35 ilacı"); der("perşembe hatırlatıcılarım neler", "ilacı"); der("yarınki hatırlatıcılarım", "yok")
        h.l.clear(); assertNull(eller.yap("ertele")); h.calan = Hatirlatma(9, saat.minusMinutes(1), "çayı kapat"); der("ertele", "10 dakika sonra yine hatırlatırım: çayı kapat"); assertEquals("2026-12-24T15:15", h.l.single().zaman.toString()); h.calan = null
        olur("alarmı 5 dakika ertele", "alarm:15:10")
        eller.yap("listeye süt ekle"); olur("listeyi paylaş", "paylas:- süt"); eller.yap("not al kapı şifresi değişti"); olur("notlarımı gönder", "paylas:- kapı şifresi değişti"); der("son notum ne", "kapı şifresi"); der("notlarda kapı ara", "kapı şifresi")
        olur("spotify'da duman çal", "adres:https://open.spotify.com/search/duman"); olur("youtube'u aç ve fizik ara", "adres:https://www.youtube.com/results?search_query=fizik"); olur("parlaklığı yüzde 50 yap", "ayar:EKRAN")
        der("telefonum hangi model", "V2247"); der("android sürümüm kaç", "Android 15"); der("bandırma'da yaşıyorum", "Bandırma"); assertEquals("Bandırma", ayar.sehir); der("güneş kaçta batıyor", "ulaşamadım"); ayar = ayar.copy(sehir = ""); der("güneş ne zaman doğuyor", "şehrini söyle")
        der("sen kimsin", "Ben Tini"); der("merhaba dünya tersten yaz", "aynüd abahrem"); der("istanbul büyük harfle yaz", "İSTANBUL"); der("elma kaç harfli", "4 harfli")
        val c = (eller.yap("Ayşe, Çağan ve Işık arasından seç") as ElSonucu.Cevap).metin; assertTrue(c, c in setOf("Ayşe!", "Çağan!", "Işık!"))
        val s = (eller.yap("şifre üret") as ElSonucu.Cevap).metin.substringBefore(' '); assertTrue(s, s.length == 14 && s.any { it.isUpperCase() } && s.any { it.isDigit() } && s.any { !it.isLetterOrDigit() })
        for (x in listOf("ödevi ertele", "toplantıyı yarına ertele")) assertNull(x, eller.yap(x))
    }

    @Test fun kisa_sozler_modeli_uyandirmaz() {
        // Tini'nin son sözü "Son sözüm."; soru sorduysa "tamam" zihne kalır.
        for (x in listOf("tamam", "anladım", "hmm")) der(x, "buradayım")
        assertNull(Sozler.kisa("tamam", soruVardi = true))
        der("şaka yaptım", "inanıyordum"); der("özür dilerim", "önemli değil"); der("bildirimlerimi oku", "iznim yok"); der("konuştuklarımız gizli mi", "telefonunda kalır"); olur("zıpla", "sevin")
        olur("wifi ayarlarını aç", "ayar:WIFI"); der("yüzde 20 si 50 olan sayı", "250"); der("iki bin beş yüz artı üç bin", "5500"); der("yüz bin eksi bir", "99999")
        kurar("akşam 9da ilacımı hatırlat", "2026-12-24T21:00", "ilacımı")
        for (x in listOf("otobüse bin", "tamam ama neden öyle")) assertNull(x, eller.yap(x))
    }

    @Test fun adam_asmaca_ve_genel_kultur() {
        val ilk = (eller.yap("adam asmaca oynayalım") as ElSonucu.Cevap).metin
        val harf = Regex("\\((\\d+) harf").find(ilk)!!.groupValues[1].toInt()
        assertEquals(harf, ilk.count { it == '_' }); assertTrue(ilk, harf >= 5)
        var son = ""
        for (c in "aeıioöuübcçdfgğhjklmnprsştvyz") { son = (eller.yap("$c") as? ElSonucu.Cevap)?.metin ?: break; if ("Buldun" in son || "bitti" in son) break }
        assertTrue(son, "Buldun" in son || "bitti" in son)
        der("tarih sorusu sor", "?"); eller.yap("yeter"); der("bana soru sor", "?")
    }

    @Test fun sinav_notlari() {
        val k = BellekNot(); val e = Eller(t, Internet(yok, yok, yok, yok, yok), n, hafiza, h, { ayar }, {}, karne = Karne(k) { saat }) { saat }
        fun d(s: String, vararg p: String) { val c = (e.yap(s) as? ElSonucu.Cevap)?.metin; for (x in p) assertTrue("$s -> $c", c?.contains(x) == true) }
        d("notlarımın ortalaması kaç", "bilmiyorum"); d("matematikten 85 aldım", "matematik 85"); d("matematik sınavından 70 aldım", "77,5"); d("dün fizikten 45 aldım", "fizik 45")
        assertEquals(listOf("2026-12-24 85 matematik", "2026-12-24 70 matematik", "2026-12-23 45 fizik"), k.l)
        d("matematik notum kaç", "85, 70", "77,5"); d("ders notlarım", "Fizik 45", "61,25"); d("matematik ortalamam 80 olsun diye kaç almam lazım", "en az 85"); d("ingilizceden 105 aldım", "100'den büyük")
        d("son fizik notumu sil", "fizik 45"); assertEquals(2, k.l.size); d("karnemi sil", "sildim"); assertTrue(k.l.isEmpty())
        assertNull(e.yap("marketten 3 ekmek aldım"))
    }

    @Test fun turkce_dersi_ve_takvim_bilgisi() {
        der("büyüğün zıt anlamlısı ne", "küçük"); der("siyahın eş anlamlısı", "kara"); der("herşey bitişik mi", "ayrı yazılır"); der("herkes mi herkez mi", "\"herkes\""); der("de da ayrı mı yazılır", "Ben de geldim"); der("öğretmen kelimesini hecele", "öğ-ret-men: 3"); der("sıfat nedir", "kırmızı araba")
        assertEquals(listOf("e", "lekt", "rik"), DilBilgisi.hecele("elektrik")); assertEquals(listOf("sa", "at"), DilBilgisi.hecele("saat"))
        der("roma rakamıyla 14", "XIV"); der("XIV kaç", "14"); der("14 ikilik tabanda kaç", "1110"); der("1010 ikilik kaç", "10."); der("bir saatte kaç saniye var", "3600")
        der("şubat kaç çeker", "28"); der("mart ayı kaçıncı ay", "3."); der("ilkbahar ayları", "Mart"); der("artık yıl ne zaman", "2028"); der("haftanın günleri ingilizce", "Monday"); der("türkçe sorusu sor", "?"); eller.yap("yeter")
        for (x in listOf("ali mi veli mi", "bu şiiri hecele", "kitap nasıl yazılır")) assertNull(x, eller.yap(x))
        der("en sevdiğim renk mavi", "en sevdiğin renk mavi"); der("en sevdiğim renk ne", "En sevdiğin renk mavi"); eller.yap("en sevdiğim renk yeşil"); der("en sevdiğim renk hangisi", "yeşil"); assertEquals(1, hafiza.l.size)
        der("iyiyim sen nasılsın", "Ben de iyiyim"); der("telefonu kapat", "güç tuşunu")
    }

    @Test fun ornekler_calisir() {
        ayar = ayar.copy(sehir = "Bandırma")
        for ((_, l) in YAPABILDIKLERIM) for (o in l) { assertTrue(o, eller.yap(o) != null); eller.yap("yeter") }
    }

    @Test fun cuzdan_okuma_ve_su() {
        der("bu ay ne kadar harcadım", "harcama yok"); der("harçlığım 500 lira", "Kalan 500 lira"); der("markete 50 lira harcadım", "50 lira, market"); der("50 lira yemeğe verdim", "yemek"); der("dün kantine 35,5 lira harcadım", "Kalan 364,5")
        assertEquals(listOf("2026-12-24 para 500 harçlık", "2026-12-24 para -50 market", "2026-12-24 para -50 yemek", "2026-12-23 para -35.5 kantin"), gunluk.l)
        der("bu ay ne kadar harcadım", "135,5"); der("bugün ne kadar harcadım", "100 lira"); der("kaç param kaldı", "364,5"); der("son harcamamı sil", "35,5"); der("cebimde 120 lira var", "120 lira"); der("kaç param kaldı", "Kalan 120")
        der("20 sayfa okudum", "20 sayfa"); der("kaç sayfa okudum", "20 sayfa"); der("su içtim", "1 bardak"); der("iki bardak su içtim", "3 bardak"); der("bugün kaç bardak su içtim", "3 bardak")
        der("harcamalarımı sil", "sildim"); assertEquals(3, gunluk.l.size)
        for (x in listOf("50 lira ayşeye borç verdim", "çok para harcadım", "bu kitabı okudum")) assertNull(x, eller.yap(x))
    }

    @Test fun kesir_siralama_ve_hiz() {
        der("1/2 + 1/3", "5/6"); der("12/18 sadeleştir", "2/3"); der("5/6 sadeleştir", "en sade"); der("0,75 kesir olarak", "3/4"); der("3 bölü 4 ondalık", "0,75"); der("x kare eksi 5x artı 6 eşittir 0", "x = 2 ya da x = 3")
        der("sin 30", "1/2"); der("tan 90", "tanımsız"); der("log 100", "= 2"); der("10 un 3 lü kombinasyonu", "120"); der("5 in 2 li permütasyonu", "20"); der("sayıları sırala 5 2 9 1", "1, 2, 5, 9"); der("en büyük hangisi 5 12 7", "12")
        der("50 km/saat hızla 200 km kaç saatte gidilir", "4 saatte"); der("bir araba 3 saatte 240 km gidiyor hızı kaç", "80 kilometre"); der("saatte 80 km hızla 3 saatte kaç km gidilir", "240 kilometre"); der("3 bölü 4", "0,75")
        der("sesli cevap verme", "yazıyla"); assertEquals(false, ayar.sesliOku); der("cevapları sesli oku", "sesimle"); assertEquals(true, ayar.sesliOku); olur("okul günleri 7de alarm kur", "alarm:7:0:12345")
    }

    @Test fun komuta_benzeyen_sohbet_zihne_kalir() {
        for (x in listOf("en sevdiğim öğretmen bana kızdı", "en sevdiğim arkadaşım taşındı", "en sevdiğim ders hangisi olmalı", "bir haftada 200 lira biriktirirsem ayda kaç lira olur", "sınavdan 45 aldım çok üzgünüm", "fizikten 3 soru sorar mısın", "annem bana 50 lira verdi ne yapsam", "tamam da bunu nasıl yapacağım",
            "1/2 pizza yedim", "teneffüste top oynadık", "ilk dersim çok sıkıcıydı", "sıfat tamlaması ile isim tamlaması farkı ne", "yalnız hissediyorum", "zıplamak kalori yakar mı", "küçük prens ne anlatıyor", "bin yıl önce ne vardı")) assertNull(x, eller.yap(x))
        der("alfabede kaç harf var", "29"); der("sesli harfler neler", "ı, i"); der("mavi ile sarı karışınca ne olur", "yeşil"); olur("bandırmadan izmire kaç km", "adres:https://www.google.com/maps/dir/?api=1&origin=Band%C4%B1rma&destination=%C4%B0zmir")
    }

    @Test fun ezber_kartlari() {
        der("kartlarımdan sor", "Hiç kartın yok"); der("Kart ekle: Malazgirt = 1071", "Malazgirt = 1071"); assertEquals(listOf("Malazgirt = 1071"), kartlar.l)
        der("kartlarımdan sor", "Malazgirt?"); der("1453", "Cevabı: 1071. Malazgirt?"); der("1071", "0 tanesini ilk seferde")
        der("kartlarla çalışalım", "Malazgirt?"); der("1071", "1 tanesini ilk seferde")
        der("kart ekle", "sorusu ne"); der("Fotosentez nedir", "Cevabı ne"); der("Bitkinin ışıkla besin yapması", "2 kartın var"); der("kartlarım", "Fotosentez nedir = Bitkinin")
        der("malazgirt kartını sil", "sildim"); assertEquals(1, kartlar.l.size); der("kart ekle osmanlının kuruluşu", "cevabı ne olsun"); der("1299", "osmanlının kuruluşu = 1299"); der("kartlarımı sil", "2 kartı")
        for (x in listOf("kredi kartı nedir", "kartal nasıl avlanır", "kart oyunu öner")) assertNull(x, eller.yap(x))
    }

    @Test fun saat_farki_sayac_ve_liste() {
        der("23.30 da yatıp 7.15 te kalkarsam kaç saat uyurum", "7 saat 45 dakika"); der("11'de yatıp 7'de kalkarsam kaç saat uyurum", "8 saat"); der("saat 9'dan 17'ye kaç saat var", "8 saat var"); der("17.00'a ne kadar var", "var")
        olur("geri sayım başlat 5 dakika", "sayac:300:Tini"); olur("3 dakika yumurta için", "sayac:180:Tini"); der("sus", "sustum")
        liste.l = listOf("süt", "ekmek"); der("listede kaç şey var", "2 şey var"); der("sütü aldım", "Kalanlar: ekmek"); assertEquals(listOf("ekmek"), liste.l)
        olur("wikipedia'da osmanlı ara", "adres:https://tr.wikipedia.org/w/index.php?search=osmanl%C4%B1")
        for (x in listOf("susadım", "bir karar aldım", "derin bir nefes aldım", "5 dakika sonra yatıyorum")) assertNull(x, eller.yap(x))
    }

    @Test fun ansiklopedi() {
        assertEquals(81, Ansiklopedi.bolgeler().values.sumOf { it.size }); assertEquals(Bilgiler.ILLER.toSet(), Ansiklopedi.bolgeler().values.flatten().toSet())
        der("Atatürk'ün doğum yeri neresi", "Selanik"); der("Mitoz nedir", "aynı iki hücre"); der("mayoz ile mitoz farkı ne", "dört farklı"); der("dairenin alanı nasıl bulunur", "π"); der("kuvvet formülü nedir", "m × a")
        der("Telefonu kim icat etti", "Bell"); der("Suç ve Ceza kimin eseri", "Dostoyevski"); der("Çalıkuşu'nun yazarı kim", "Reşat Nuri"); der("İstanbul hangi bölgede", "Marmara"); der("Ege bölgesinin illeri", "8 il")
        der("go fiilinin 3. hali", "went, gone"); der("simple past ne zaman kullanılır", "did"); der("almanyada hangi dil konuşulur", "Almanca"); der("japonyanın para birimi", "Yen"); der("burnum kanıyor", "ÖNE"); der("elimi yaktım ne yapmalıyım", "20 dakika")
        der("x²-5x+6=0 kökleri", "x = 2 ya da x = 3"); der("%20'si 50 olan sayı kaç", "250")
        der("edebiyattan soru sor", "kimin eseri?"); der("yeter", ""); der("fiil sorusu sor", "ikinci hâli"); der("yeter", ""); der("coğrafyadan soru sorar mısın", "hangi bölgede?"); der("yeter", "")
        for (i in 0 until 81) Ansiklopedi.bolgeSorusu { i }.let { assertTrue(it.metin, it.kabul.isNotEmpty()) }
        for (x in listOf("Evrim kim", "elimdeki kitap çok güzel", "ayağım ağrıyor", "enerjim yok", "kimin kitabı bu", "bu roman çok uzun", "bu şiirin yazarı kim", "arım balım peteğim", "dilimi ısırdım")) assertNull(x, eller.yap(x))
    }

    @Test fun borc_kdv_ve_alarm() {
        der("Ali'ye 50 lira borç verdim", "Ali sana 50 lira borçlu"); der("Ayşe'den 20 lira borç aldım", "Ayşe adlı kişiye 20 lira"); der("anneme 100 lira borcum var", "annem adlı")
        der("kim bana borçlu", "Ali sana 50 lira borçlu."); der("kime borcum var", "Ayşe adlı kişiye 20 lira borcun var; annem"); der("ali borcunu ödedi", "ödeştiniz"); der("kim bana borçlu", "Yazdığım bir borç yok")
        der("ne kadar harcadım", "harcama yok"); der("100 lira kdv dahil kaç lira", "120 lira"); der("yüzde 10 kdv 200 lira", "220 lira"); der("120 lira kdv hariç", "KDV'siz 100 lira"); der("2 saat sonra saat kaç olur", "Saat ")
        der("alarm saat kaçta", "göremiyorum"); t.alarm = LocalDateTime.of(2026, 12, 25, 7, 0); der("alarmım kaçta", "yarın saat 7.00"); der("yarın erken kalkmam lazım", "Kaçta"); olur("6 buçukta", "alarm:6:30"); der("hey tini", "Efendim")
        for (x in listOf("borç nedir", "borç vermek iyi mi", "alarm çalınca uyanamıyorum", "hızlı konuşan insanları anlamıyorum", "trafikte kaldım")) assertNull(x, eller.yap(x))
    }

    @Test fun soylenen_yer_yas_sayfa_ve_ilac_hatirlanir() {
        der("arabam nerede", "söylememiştin"); der("Anahtarı çekmeceye koydum", "Aklımda"); der("arabayı B2 katına park ettim", "Aklımda"); der("gözlüğümü masanın üstüne bıraktım", "Aklımda")
        der("anahtarım nerede", "çekmeceye"); der("arabam nerede", "B2 katına"); der("gözlüğüm nerede", "masanın üstüne"); der("anahtarımı nereye koymuştum", "çekmeceye")
        der("anahtarımı cebime koydum", "Aklımda"); der("anahtarım nerede", "cebime"); assertEquals("yenisi eskisinin yerine geçer", 3, hafiza.l.size)
        der("wifi şifresi Kedi2026!", "aklıma yazdım"); der("wifi şifresi ne", "Kedi2026!"); assertTrue("yer ve şifre zihne gitmez", hafiza.l.none(Hatira::zihneLazim))
        der("kardeşim 12 yaşında", "Aklımda"); der("kardeşim kaç yaşında", "Kardeşim 12 yaşında."); assertEquals(1, hafiza.l.count(Hatira::zihneLazim))
        der("45. sayfada kaldım", "45."); der("60. sayfadayım", "60."); der("kaçıncı sayfadayım", "60. sayfadasın")
        der("ilacımı içtim mi", "yazdığın yok"); der("ilacımı içtim", "saat 15.05"); der("ilacımı içtim mi", "Evet, bugün"); der("vitaminimi aldım mı", "yazdığın yok")
        val once = hafiza.l.size
        der("kısa cevap ver", "kısa keserim"); der("daha uzun cevap ver", "ayrıntılı"); assertEquals(once + 1, hafiza.l.size); der("normal cevap ver", "her zamanki"); assertEquals(once, hafiza.l.size)
        for (x in listOf("wifi şifresini değiştir", "wifi şifremi unuttum", "sigarayı bıraktım", "kardeşimi okula bıraktım", "emeğimi ortaya koydum", "ali nerede", "ankara nerede", "kısa bir hikaye yaz")) assertNull(x, eller.yap(x))
        assertEquals(once, hafiza.l.size)
    }

    @Test fun ay_mevsim_ve_sayi_tutma() {
        der("ay hangi evrede", "dolunay"); der("dolunay ne zaman", "24 Aralık"); der("hangi mevsimdeyiz", "Kış"); der("üçgenin iç açıları toplamı", "180"); der("atatürk kaç yaşında öldü", "57")
        der("annemin telefonunu ara", "Annem için"); olur("el feneri", "fener:true")
        der("1 ile 3 arası sayı tut", "1 ile 3 arasında"); val c = (1..3).firstNotNullOf { (eller.yap("$it") as? ElSonucu.Cevap)?.metin?.takeIf { m -> "Bildin" in m } }; assertTrue(c, "Bildin" in c)
        // 2026'nın öbür dolunayları (USNO): 1 Haziran'a bağlanan 31 Mayıs, 28 Ağustos, 26 Ekim.
        for (g in listOf("2026-05-31", "2026-08-28", "2026-10-26")) assertEquals(g, 14.77, Bilgiler.ayYasi(java.time.LocalDate.parse(g)), 1.3)
    }

    @Test fun devamsizlik_belge_ve_ezber_metinler() {
        der("kaç gün devamsızlığım var", "yok"); der("bugün okula gitmedim", "1 gün özürsüz"); der("bugün okula gitmedim", "zaten yazmıştım"); der("dün raporluydum", "1 gün özürlü"); der("yarım gün devamsızlık yaptım", "1,5 gün özürsüz")
        der("devamsızlığım kaç gün", "1,5 gün özürsüz, 1 gün özürlü"); der("devamsızlık hakkım kaç gün kaldı", "özürsüz 10"); der("devamsızlıklarımı sil", "sildim"); der("kaç gün okula gitmedim", "yok")
        der("takdir almak için kaç lazım", "85"); der("matematikten 90 aldım", "Yazdım"); der("fizikten 84 aldım", "Yazdım"); der("takdir alır mıyım", "ortalaman 87: takdir tutuyor"); der("İstiklal Marşı'nın ilk iki kıtasını oku", "Çatma, kurban olayım"); der("istiklal marşını oku", "Korkma, sönmez"); der("istiklal marşının tamamını oku", "yarından da yakın")
        der("istiklal marşı 5. kıta", "Arkadaş! Yurduma"); der("istiklal marşının son kıtası", "Dalgalan sen de"); der("istiklal marşı kaç kıta", "on kıta"); der("gençliğe hitabeyi oku", "Birinci vazifen"); der("Atatürk'ün Gençliğe Hitabesi", "asil kanda")
        assertFalse("kim yazdı sorusu marşı okutmaz", "Korkma" in ((eller.yap("istiklal marşını kim yazdı") as? ElSonucu.Cevap)?.metin ?: ""))
        der("10 un plakası hangi şehir", "Balıkesir"); der("3 tane 15 liralık simit kaç lira", "45 lira"); der("yüzde 20si 150nin", "30"); der("kaç saat uyudum 23 ten 7 ye", "8 saat"); der("5 kilo 32 liradan elma ne eder", "160 lira")
        for (x in listOf("okula gitmek istemiyorum", "yarın okula gitmesem mi", "takdir ettim onu", "devamsızlıktan kaldım çok üzgünüm")) assertNull(x, eller.yap(x))
    }

    @Test fun deyim_ve_atasozleri() {
        der("etekleri zil çalmak ne demek", "Çok sevinmek"); der("damlaya damlaya göl olur atasözünün anlamı nedir", "birikimler"); der("gözden düşmek deyiminin anlamı", "ilgiyi yitirmek"); der("ağzı açık kaldı ne demek", "Çok şaşırmak"); der("Sakla samanı ne demek", "lazım olabilir")
        der("göz ile ilgili deyimler", "Göz atmak"); der("içinde kulak geçen deyimler söyle", "kulağına".replaceFirstChar { 'K' }); der("bana bir deyim söyle", ": "); der("atasözü söyle", ": ")
        der("deyim sorusu sor", "C) "); val c = (eller.yap("a") as ElSonucu.Cevap).metin; assertTrue(c, "Doğru" in c); der("yeter", "eline sağlık")
        for (i in 0..300) { val z = Random(i); val s = Deyimler.soru { z.nextInt(it) }; assertEquals(4, s.metin.lines().size); assertEquals("şıklar farklı olur", 3, s.metin.lines().drop(1).map { it.drop(3) }.distinct().size) }
    }

    @Test fun olmayan_uygulama_ve_eksik_sozler() {
        der("brawl stars aç", "Play Store'da arayayım mı"); olur("evet", "adres:https://play.google.com/store/search?q=brawl+stars&c=apps"); der("roblox aç", "adında bir uygulama yok"); der("hayır", "")
        der("bana iltifat et", "."); der("günün sözü", "."); der("bugünün sözü", "."); der("chatgpt misin", "Ben Tini'yim"); der("kaç saat uyumalıyım", "8-10"); der("yarına kadar 3 sayfa ödevim var", "Yazdım: 3 sayfa ödevi, yarın")
        for (x in listOf("arka kapıyı aç", "konuyu biraz aç", "deyim yerindeyse çok güzel", "gözlerim ağrıyor ne demek istiyor")) assertNull(x, eller.yap(x))
    }

    @Test fun zihnin_yanildigi_ders_sorulari() {
        der("Mevsimler nasıl oluşur kısaca", "23,5 derece"); der("Zincirleme isim tamlamasına örnek ver", "okul müdürünün odası"); der("Fiilimsi nedir, üç örnek ver", "Zarf-fiil"); der("sıfata örnek ver", "kırmızı araba"); der("cümlenin ögeleri nelerdir", "yüklem ile özne"); der("neden esneriz", "bulaşıyor")
        der("Baba 42, oğul 12 yaşında. Kaç yıl sonra babanın yaşı oğlunun 3 katı olur?", "3 yıl sonra"); der("Kümeste 10 hayvan 28 ayak var, kaç tavşan var?", "Dört ayaklı 4, iki ayaklı 6"); der("Bir çiftlikte tavuk ve koyunların toplamı 20, ayak sayıları 56 ayak ise kaç koyun var", "Dört ayaklı 8")
        for (x in listOf("ayağım ağrıyor 2 gündür kaç gün sürer", "bana örnek ol", "örnek ver")) assertNull(x, eller.yap(x))
    }

    @Test fun calisma_soru_ve_hedef_takibi() {
        der("bugün 2 saat ders çalıştım", "Bugün 2 saat"); der("45 dakika matematik çalıştım", "Bugün 2 saat 45 dakika"); der("dün yarım saat ders çalıştım", "Dün 30 dakika"); der("bugün kaç saat çalıştım", "2 saat 45 dakika")
        der("günlük hedefim 50 soru", "50 soru"); der("matematikten 40 soru çözdüm", "10 soru kaldı"); der("10 soru çözdüm", "tutturdun"); der("bugün kaç soru çözdüm", "50 soru çözdün: matematik 40"); der("hedefim ne", "Soru hedefin 50, bugün 50")
        der("günde 30 sayfa okuma hedefim", "30 sayfa"); der("10 sayfa okudum", "20 sayfa kaldı"); der("hedefimi sil", "sildim"); der("hedefim ne", "yok")
        der("20 şınav çektim", "20 şınav"); der("15 şınav çektim", "35 şınav"); der("bugün kaç şınav çektim", "35 şınav"); der("Matematikten 95 aldım çok mutluyum", "tebrikler")
        for (x in listOf("3 sınav yaptım", "çok çalıştım yoruldum", "hayattaki hedefim ne olmalı", "40 yıl çalıştım")) assertNull(x, eller.yap(x))
    }

    @Test fun kitap_listesi_ve_gunluk() {
        der("Küçük Prens kitabını bitirdim", "Küçük Prens listene"); der("küçük prens kitabını okudum", "zaten listende"); der("Simyacı'yı okudum bitirdim", "2 kitap"); der("en son hangi kitabı okudum", "En son Simyacı"); der("hangi kitapları okudum", "Küçük Prens, Simyacı")
        der("Günlüğüme yaz: bugün maç yaptık, 3-2 kazandık", "yazdım"); der("günlüğümü oku", "bugün maç yaptık, 3-2 kazandık."); der("dünkü günlüğüm", "yazmamışsın"); der("günlüğüme yaz " + "a".repeat(500), "uzun"); der("günlüğüme yaz: yarın dişçiye git diye hatırlat dedi annem ve sonra bir resim çiz dedi", "yazdım")
        der("günlüğümü sil", "sildim"); der("günlüğümü oku", "boş")
        for (x in listOf("ders kitabını okudum", "günlük nedir")) assertFalse(x, "listene" in ((eller.yap(x) as? ElSonucu.Cevap)?.metin ?: ""))
    }

    @Test fun ozel_gunler_ve_tarihte_bugun() {
        der("öğretmenler günü ne zaman", "24 Kasım 2027"); der("anneler günü ne zaman", "9 Mayıs 2027"); der("babalar gününe kaç gün var", "20 Haziran 2027"); der("kadir gecesi ne zaman", "5 Mart 2027"); der("sevgililer günü ayın kaçında", "14 Şubat"); der("bugün özel bir gün mü", "Yılbaşı")
        der("tarihte bugün ne oldu", "25 Aralık: 1991")
        for (g in 0L..365L) assertTrue(OzelGunler.tarihte("tarihte bugun", java.time.LocalDate.of(2028, 1, 1).plusDays(g))!!.length > 20)
        assertTrue(OzelGunler.tarihte("tarihte bugun", java.time.LocalDate.of(2027, 10, 29))!!.startsWith("29 Ekim: 1923'te Cumhuriyet"))
        der("saat 8 e kadar ders çalışacağım", "20.00"); der("beni yarım saat sonra uyar", "30 dakika sonra")
        assertNull(eller.yap("maç başlayınca haber ver"))
    }

    @Test fun merak_sorulari_ve_dunya() {
        der("Zürafanın boynu neden uzun", "yapraklara"); der("gökyüzü neden mavi", "saçıl"); der("buz neden yüzer", "genleşir"); der("denizler neden tuzlu", "mineral"); der("uzayda ses duyulur mu", "duyulmaz"); der("gemiler neden batmaz", "yoğunluğu"); der("suda parmaklarımız neden buruşur", "damar")
        der("Türkiye'nin en kalabalık şehri", "İstanbul"); der("Türkiye'de kaç il var", "81"); der("Güneş'e en yakın gezegen", "Merkür"); der("en kalabalık ülke", "Hindistan"); der("Japonya hangi kıtada", "Asya"); der("İtalya'nın bayrağı ne renk", "yeşil"); der("istanbul kaçta fethedildi", "1453")
        der("15 mayıs doğumluyum burcum ne", "Boğa"); der("22 aralık burcu ne", "Oğlak"); der("20 mart burcu ne", "Balık"); der("21 mart burcu ne", "Koç"); der("3 mart 2011'de doğdum kaç gündür yaşıyorum", "5.775 gün"); der("çarpım tablosu 7", "7 x 8 = 56"); der("9'un çarpım tablosu", "9 x 9 = 81")
        der("bir üçgenin iki açısı 50 ve 60 derece üçüncü açı kaç", "70 derece"); der("60'ı asal çarpanlarına ayır", "2 x 2 x 3 x 5"); der("bana 3 ingilizce kelime öğret", "; "); der("bugün çok sıkıldım bana ilginç bir şey anlat", ".")
        for (x in listOf("annem neden kızdı", "gemi ne zaman kalkıyor", "kediler neden böyle", "denize gidelim mi", "ay neden gelmedin")) assertNull(x, eller.yap(x))
    }

    @Test fun sinav_takvimi_ve_telefon_dertleri() {
        der("yks ne zaman", "19 Haziran 2027"); der("lgs'ye kaç gün var", "13 Haziran 2027"); der("ortak yazılılar ne zaman", "4 Ocak 2027"); der("okulun bitmesine kaç gün var", "25 Haziran"); der("yarına ne çalışmalıyım", ".")
        der("telefonum ısındı ne yapayım", "Kılıfı"); der("pilim çabuk bitiyor", "parlaklığını"); der("hafızam doldu", "Depolama"); der("ekran görüntüsü nasıl alınır", "ses kısma"); der("zil sesimi değiştir", "zil sesini")
        der("😂", "Gülmen"); der("😭😭", "dinliyorum"); der("❤️", "seviyorum"); der("hahaha", "."); der("çok yavaşsın", "telefonunun içinde"); der("???", "Buradayım"); assertNull(eller.yap("🚗"))
    }

    @Test fun haftalik_rapor_ve_seri() {
        der("haftalık raporum", "yazdığım bir çalışma yok"); der("kaç gündür çalışıyorum", "seri yok"); der("dün 30 dakika ders çalıştım", "Dün 30 dakika"); der("kaç gündür üst üste çalışıyorum", "Bugün de bir şey yaparsan")
        der("bugün 2 saat ders çalıştım", "2 saat"); der("40 soru çözdüm", "40"); der("20 sayfa okudum", "20"); der("30 mekik çektim", "30"); der("kaç gündür çalışıyorum", "2 gündür üst üste")
        der("haftalık raporum", "2 saat 30 dakika ders; 40 soru; 20 sayfa kitap; 30 mekik"); der("geçen hafta neler yaptım", "yok"); der("aylık raporum", "40 soru")
        for (x in listOf("rapor nasıl yazılır", "raporum var okula gitmeyeceğim", "kaç gündür hastayım")) assertNull(x, eller.yap(x))
    }

    @Test fun oneri_gaz_ve_kalip_sozler() {
        der("bana kitap öner", "Şunlara bak"); der("bana film öner", "Şunlara bak"); der("motive et beni", "."); der("ders çalışmak istemiyorum", "."); der("karar veremiyorum pizza mı burger mi", "seçtim")
        for (i in 0..200) { val z = Random(i); assertFalse("okunan önerilmez", "Küçük Prens" in Oneri.bil("bana kitap oner", listOf("Küçük Prens")) { z.nextInt(it) }!!) }
        der("Almanca merhaba nasıl denir", "Hallo"); der("fransızca günaydın", "Bonjour"); der("ispanyolca seni seviyorum ne demek", "Te quiero"); der("merhaba'nın japoncası ne", "Konnichiwa"); der("teşekkürler korece", "Gamsahamnida")
        der("tyt kaç soru", "120 soru"); der("lgs'de kaç soru var", "90 soru"); der("yks'de kaç yanlış bir doğruyu götürür", "4 yanlış")
        for (x in listOf("almanca çalışacağım", "korece öğrenmek istiyorum", "kitap mı okusam film mi izlesem acaba bugün evde", "bana arkadaş öner")) assertNull(x, eller.yap(x))
    }

    @Test fun xox_ve_fen_sorusu() {
        der("xox oynayalım", "Sen ❌"); der("5", "❌"); der("5", "Orası dolu"); der("yeter", "İyi oynadın")
        // Her oyun kurallı biter; Tini elindeki kazancı kaçırmaz, ara sıra da yenilir.
        val son = HashMap<Char?, Int>()
        for (i in 0 until 600) {
            val z = Random(i); var t = Xox.BOS
            while (Xox.kazanan(t) == null && !Xox.doldu(t)) {
                t = Xox.koy(t, t.indices.filter { t[it] == '.' }.random(z), 'x'); if (Xox.kazanan(t) != null || Xox.doldu(t)) break
                val h = Xox.hamle(t) { z.nextInt(it) }; assertEquals('.', t[h]); t = Xox.koy(t, h, 'o')
            }
            son.merge(Xox.kazanan(t), 1, Int::plus)
        }
        assertTrue("$son", (son['o'] ?: 0) > (son['x'] ?: 0) && (son['x'] ?: 0) > 0); assertEquals(2, Xox.hamle("oo.xx....") { 1 }); assertEquals(5, Xox.hamle("o..xx....") { 1 })
        der("fen sorusu sor", "?"); der("yeter", "doğru yaptın"); der("bilgi yarışması yapalım", "?"); der("yeter", "doğru yaptın")
        for (i in 0 until 30) { val s = Ogretmen.fenSorusu { i % it }; assertTrue(s.metin, s.metin.endsWith("?") && s.kabul.all { it == com.tini.ai.sade(it) }) }
    }

    @Test fun saglik_yemek_ve_okul_hayati() {
        der("başım ağrıyor", "112"); der("midem bulanıyor", "Azar azar"); der("ateşim var", "38 derece"); der("ambulans numarası kaç", "112"); der("polis numarası kaç", "112"); der("kilom 60 boyum 1.70", "20,8"); der("boyum 170 kilom 60 ideal mi", "20,8")
        der("kilo vermek istiyorum", "diyet listesi vermem"); der("bir elma kaç kalori", "95"); der("kaç kalori pilav", "130"); der("acıktım", "yumurta"); der("sunum nasıl hazırlanır", "ana fikrini"); der("ödevimi yap", "fotoğrafını"); der("matematik nasıl çalışılır", "yanlışlarını")
        for (x in listOf("kalbim kırıldı", "babam kaç kalori", "elma aldım", "boyum uzasın istiyorum")) assertNull(x, eller.yap(x))
    }

    @Test fun son_harf_ve_ben_kimim_oyunlari() {
        der("kelime türetme oynayalım", "Sıra sende"); der("bilmiyorum", "Ben söyleyeyim"); der("yeter", "0 kelime")
        der("kelime türetme oynayalım", "Sıra sende"); val harf = Regex("\"(.)\" ile").find((eller.yap("pas") as ElSonucu.Cevap).metin)!!.groupValues[1].lowercase(java.util.Locale.forLanguageTag("tr"))
        der((if (harf == "a") "b" else "a") + "zzz", "olmaz"); der(harf + "zka", "Güzel"); der(harf + "zka", "söylenmişti"); der("yeter", "1 kelime")
        assertEquals("dağ", SozOyunu.kelime(" Dağ! ")); assertEquals('a', SozOyunu.sonHarf("dağ")); assertTrue(SozOyunu.uyar("kuş", "saat") && SozOyunu.uyar("arı", "iğne") && !SozOyunu.uyar("elma", "kedi")); assertNull(SozOyunu.kelime("iki kelime"))
        // Her kelimenin sonundan yeni bir kelime çıkar; aynı kelime iki kez söylenmez.
        for (k in SozOyunu.KELIMELER) assertTrue(k, SozOyunu.sonraki(k, setOf(k)) { 0 } != null)
        assertEquals(SozOyunu.KELIMELER.size, SozOyunu.KELIMELER.toSet().size); assertNull(SozOyunu.sonraki("elma", SozOyunu.KELIMELER.toSet()) { 0 })
        for (s in SozOyunu.KIMIM) { assertEquals(s.toString(), 4, s.size); assertTrue(s[0], SozOyunu.bildi(s[0], com.tini.ai.sade(s[0]))) }
        assertTrue(SozOyunu.bildi("fil", "filsin") && SozOyunu.bildi("ay", "ay mi") && SozOyunu.bildi("mimar sinan", "sinan") && !SozOyunu.bildi("ay", "ayi"))
        der("ben kimim oynayalım", "1. ipucu"); der("zzz", "2. ipucu"); der("bilmiyorum", "3. ipucu"); der("zzz", "Olmadı, cevap")
        der("ben kimim oynayalım", "1. ipucu"); der("saat kaç", "Saat")
    }

    @Test fun benzer_sozler_yanlis_ise_gitmez() {
        for (x in listOf("çantam çalındı", "kapı çaldı", "telefonum çalmıyor", "piyano çalabilir misin", "not almak neden önemli", "hava nasıl kirlenir", "hava yastığı nasıl çalışır", "hava durumu nasıl tahmin edilir", "unutma beni çiçeği nedir", "yazıyor", "vuruyor", "biri bana yazıyor", "bu dizi ne zaman bitiyor")) { assertNull(x, eller.yap(x)); assertTrue(x, t.olan.isEmpty()) }
        olur("Tarkan çal", "adres:https://www.youtube.com/results?search_query=Tarkan"); der("Not: fizik ödevi 24. sayfa", "Not aldım: fizik ödevi 24. sayfa"); der("not al süt alınacak", "süt alınacak")
        der("hatırlat dersem ne yaparsın", "gibi söyle"); der("neredesin", "Telefonunun içindeyim"); der("kaç gün kaldı tatile", "ilk tatil"); der("dönem ne zaman bitiyor", "22 Ocak"); der("okul ne zaman açılacak", "8 Şubat")
    }

    @Test fun zor_durumda_dogru_yeri_soyler() {
        for (x in listOf("beni dövüyorlar", "babam bana vuruyor")) der(x, "ALO 183")
        for (x in listOf("okulda zorbalık görüyorum", "sınıfta benimle dalga geçiyorlar")) der(x, "rehber öğretmenine")
        for (x in listOf("biri benden fotoğraf istiyor", "tanımadığım biri bana yazıyor")) der(x, "engelle")
        der("keşke ölsem", "112"); der("instagram hesabım çalındı", "iki adımlı"); der("telefonum çalındı", "IMEI"); der("şifremi unuttum", "Giriş ekranındaki"); der("kar tatili var mı", "valilik")
    }

    @Test fun ders_sorulari_genisler() {
        der("bir sayının karesi 49 ise sayı kaç", "7 ya da -7"); der("bir sayının 5 katı 45 ise bu sayı kaç", "Sayı 9."); der("x kare eksi 5x artı 6 sıfır", "x = 2 ya da x = 3"); der("x² - 5x + 6 = 0", "x = 2 ya da x = 3")
        der("72 km/h kaç m/s", "20 m/s"); der("20 m/s kaç km/h", "72 kilometre"); der("3 saat 20 dakika kaç dakika", "200 dakika"); der("120 km yi 2 saatte giden aracın hızı", "saatte 60")
        der("bir zar atıldığında çift gelme olasılığı", "1/2"); der("zar atınca 4'ten büyük gelme olasılığı", "1/3"); der("bir zarda 6 gelme olasılığı", "1/6"); der("iki para atılırsa ikisinin de yazı gelme olasılığı", "1/4"); der("bir para atılınca tura gelme olasılığı", "1/2")
        assertNull(eller.yap("iki zar atılınca toplamın 7 olma olasılığı")); assertNull(eller.yap("bir para üç kez atılırsa tura gelme olasılığı"))
        der("Newton'un ikinci yasası", "F = m × a"); der("fotosentez denklemi", "C₆H₁₂O₆"); der("Atatürk'ün ilkeleri", "Laiklik"); der("kafiye nedir", "zengin"); der("fotosentez", "karbondioksit")
        der("TDK'ya göre şarj mı şarz mı", "\"şarj\""); der("Sabahattin Ali'nin eserleri", "Kürk Mantolu Madonna"); der("Yaban kimin", "Yakup Kadri"); der("bisiklet ingilizcesi", "bicycle"); der("ayı ne demek ingilizce", "bear")
    }

    @Test fun sayi_problemleri_cokgen_ve_tini_sorulari() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("toplamları 20 farkları 4 olan iki sayı", "12 ve 8"); der("iki sayının farkı 4 toplamı 20", "12 ve 8"); der("toplamları 21 farkları 4 olan iki sayı", "12,5 ve 8,5")
        der("ardışık üç sayının toplamı 48", "15, 16, 17"); der("ardışık üç çift sayının toplamı 48", "14, 16, 18"); der("ardışık 3 tek sayının toplamı 48", "yok"); der("ardışık 3 tek sayının toplamı 51", "15, 17, 19")
        der("biri diğerinin 3 katı olan iki sayının toplamı 40", "10 ve 30"); der("iki sayıdan biri diğerinin 3 katı farkları 40", "20 ve 60")
        der("bir işi 3 işçi 6 günde yaparsa 9 işçi kaç günde yapar", "2 gün"); der("4 işçi 10 günde bitirirse 5 işçi kaç günde", "8 gün"); der("bir musluk havuzu 6 saatte diğeri 3 saatte doldurursa ikisi kaç saatte doldurur", "2 saat")
        der("3 kalem 45 lira 5 kalem kaç lira", "75 lira"); der("2 kilo elma 60 lira 5 kilo elma kaç lira", "150 lira"); der("150 liranın yüzde 20si", "30"); der("çevresi 20 cm olan karenin alanı", "25 santimetrekare")
        der("120 liraya alıp 150 liraya satarsam yüzde kaç kar", "30 lira kâr", "yüzde 25"); der("maliyeti 200 lira yüzde 30 karla satış fiyatı", "260"); der("150 liraya alıp 120 liraya satarsam kaç lira zarar ederim", "30 lira zarar")
        der("bir sayının 3 katının 5 fazlası 20 ise bu sayı kaçtır", "Sayı 5"); der("hangi sayının 2 fazlasının 4 katı 40", "Sayı 8"); der("bir sayının 4 katının 6 eksiği 30 ise sayı kaçtır", "Sayı 9")
        der("beşgenin iç açıları toplamı", "540"); der("düzgün sekizgenin bir iç açısı", "135"); der("bir karenin bir iç açısı kaç derece", "90"); der("matematik sınavım 70 90 ortalaması", "80")
        der("ingilizce 1den 5e kadar say", "one, two, three, four, five."); der("amerikada saat kaç", "New York", "Los Angeles"); der("saat japonyada kaç", "Tokyo")
        der("sesimi kaydediyor musun", "mikrofona dokununca"); der("internet gerekli mi", "gerekmez"); der("son çizdiğin resmi göster", "Eski sohbetler"); der("telefonum çok ısındı", "Biraz ara ver")
        assertNull(eller.yap("arkadaşım uyuyor mu bilmiyorum ne yapayım")); assertNull(eller.yap("rüyamda yılan gördüm"))
    }

    @Test fun kolay_tarifler() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("makarna nasıl yapılır", "yarım paket makarna", "1) Suyu kaynat"); der("menemenin tarifini ver", "2 yumurta", "yanında bir büyük olsun"); der("bana krep tarifi ver", "Krep"); der("çay nasıl demlenir", "12-15 dakika")
        der("pirinç pilavı nasıl yapılır", "1,5 su bardağı sıcak su, 2 yemek kaşığı"); der("kek için ne lazım", "2,5 su bardağı un, 1 paket"); der("mercimek çorbası nasıl yapılır", "kırmızı mercimek")
        der("evde yumurta ve domates var ne yapabilirim", "Menemen (eksiği: biber)", "Sahanda yumurta"); der("dolapta süt, un ve yumurta var ne yapayım", "Krep; Pankek"); der("elimde sadece ekmek ve peynir var ne yiyeyim", "Tost")
        assertNull(eller.yap("uçurtma nasıl yapılır")); assertNull(eller.yap("evde kimse var mı ne yapayım")); assertNull(eller.yap("pizza nasıl yapılır"))
    }

    @Test fun neden_ve_sonuc_notlari() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("Fransız İhtilali'nin sonuçları nelerdir", "milliyetçilik"); der("1. Dünya Savaşı'nın nedenleri", "Saraybosna"); der("2. dünya savaşı neden çıktı", "Versay"); der("Lozan Antlaşması'nın maddeleri", "kapitülasyonlar")
        der("Erzurum Kongresi kararları neler", "Manda"); der("Sokrates kimdir", "Platon"); der("empirizm nedir", "John Locke"); der("paragraf sorusu nasıl çözülür", "Önce soruyu oku"); der("büyük ünlü uyumu nedir", "kalın")
        der("limit nedir", "yaklaş"); der("trigonometri", "hipotenüs"); der("imanın şartları", "altıdır"); der("Mondros ateşkesi", "1918"); der("deprem nasıl oluşur", "levha")
        assertNull(eller.yap("limit")); assertNull(eller.yap("felsefe dersini sevmiyorum"))
    }

    @Test fun ders_ekleme_not_ve_genclik_sorulari() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("salı günü ilk ders matematik ekle", "Salı: matematik."); der("salıya beden eğitimi ekle", "matematik, beden eğitimi"); der("salı 1. derse kimya ekle", "kimya, matematik, beden eğitimi")
        der("salı 2. ders ne", "2. dersin matematik"); der("salı üçüncü dersim ne", "beden eğitimi"); der("salı 9. ders ne", "3 dersin var")
        der("fizik sınavı 8 ocakta", "fizik sınavı, 8 Ocak"); assertNull(eller.yap("fizik sınavı kötü geçti"))
        der("kilom 60 not et", "Not aldım: kilom 60."); der("not al: yarın top getir", "yarın top getir"); der("not alır mısın süt bitti", "süt bitti")
        for (x in listOf("sana nasıl not alırım", "nasıl not alınır", "arkadaşım bana not al dedi")) assertNull(x, eller.yap(x))
        der("sınav kaygım var", "rehber öğretmen"); der("sabah uyanamıyorum", "Alarmı"); der("nasıl para kazanabilirim", "dolandırıcılık"); der("anneme hediye ne alsam", "mektup"); der("sayısal mı sözel mi seçmeliyim", "mühendislik"); der("köpek almak istiyorum", "veteriner")
        assertNull(eller.yap("ne alsam bilemedim telefon")); assertNull(eller.yap("öğretmenim bana haksızlık yaptı"))
    }

    @Test fun anlatilan_sey_istek_sanilmaz() {
        for (x in listOf("yağmur yağınca mutlu oluyorum", "kar yağsa da okul tatil olsa", "haberleri izlemeyi sevmiyorum", "resim yapmayı öğrenmek istiyorum", "bana kedi çizmeyi öğret", "ona mesaj atsam mı", "anneme mesaj atsam mı", "telefonu sessize almayı unuttum", "ses kısıldı"))
            assertNull(x, eller.yap(x))
        assertTrue(eller.yap("telefonu sessize al") != null); assertTrue(eller.yap("bana kedi çiz") is ElSonucu.Ciz); assertTrue(eller.yap("yarın yağmur yağar mı") != null)
    }

    @Test fun alan_kodu_oneri_ve_taban() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("0216 neresi", "Anadolu"); der("0312 nerenin kodu", "Ankara"); der("bursa alan kodu kaç", "0224"); der("izmit'in telefon kodu", "0262"); der("0380 neresi", "Düzce"); der("istanbul alan kodu", "0212", "0216")
        assertNull(eller.yap("300 neresi")); der("kaç il var", "81")
        der("dizi öner", "Şunlara bak"); der("bana güzel bir oyun öner", "XOX"); der("müzik önerir misin", "YouTube'da")
        der("1011 onluk tabanda kaç", "11"); der("xiv kaç eder", "14"); assertNull(eller.yap("mil kaç"))
    }

    @Test fun masal_yas_ve_burc() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("bana kısa bir masal anlat", "."); der("masal nedir", "olağanüstü"); assertNull(eller.yap("uzay masalı anlat"))
        der("kaç yaşındayım", "söylememiştin"); der("burcum ne", "bilmiyorum"); der("doğum günüm 5 mayıs 2010", "16 yaşındasın", "5 Mayıs", "Her yıl"); der("kaç yaşındayım", "16"); der("burcum ne", "Boğa"); der("kaç yaşına gireceğim", "17")
        der("doğum günüme kaç gün var", "gün var"); der("3 mart 2012 doğumluyum", "14 yaşındasın"); der("kaç yaşındayım", "14")
        for (x in listOf("5 mayıs 2010 ne oldu", "31 şubat 2010 doğum günüm", "12 ocak 2030 doğum günüm")) assertNull(x, eller.yap(x))
        der("yarın sabah alarm kurma", "kurmuyorum"); der("nasıl yedek alırım", "Ayarlar"); der("nasılsın iyi misin", "?")
    }

    @Test fun yazim_hatalari_ve_kisaltmalar() {
        for ((yanlis, dogru) in listOf(
            "yarn 7 de uyandr" to "yarın 7 de uyandır", "saat kaaaç" to "saat kaç", "saaaat kaç" to "saat kaç", "knk hava nasl" to "hava nasıl", "bugn hva nasıl?" to "bugün hava nasıl?", "5 dk sonra hatrlat" to "5 dakika sonra hatırlat", "naber knk" to "naber", "saat kaç oldu ya" to "saat kaç oldu",
            "mat ödevi var" to "matematik ödevi var", "abi yarın sınav var mı" to "yarın sınav var mı", "fenri aç" to "feneri aç",
        )) assertEquals(dogru, Yazim.duzelt(yanlis))
        for (x in listOf("kıyma nasıl pişirilir", "fener ne zaman icat edildi", "bu program ne işe yarar", "XIII. Louis kimdir", "şah mat", "Antalya'ya gidelim", "Bangladeş'in başkenti Dakka", "www.meb.gov.tr", "peki ya", "abim geldi", "La Casa de Papel", "saat kaç"))
            assertEquals(x, Yazim.duzelt(x))
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        olur("yarn 7 de uyandr", "alarm:7:0"); olur("fenri aç", "fener:true"); olur("alarm 7 30", "alarm:7:30"); olur("7 ye alarm", "alarm:7:0"); der("not al yarn süt al", "yarn süt al")
    }

    @Test fun net_ve_sozle_islem() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("40 soruda 30 doğru 8 yanlış kaç net", "28 net", "27,33"); der("lgs 15 doğru 3 yanlış kaç net", "14 net"); der("40 soruda 12 yanlış 3 boş kaç net", "25 doğru", "22 net"); der("20 soruda 5 yanlışım var kaç puan", "75"); der("10 soruda 20 doğru kaç net", "tutmuyor")
        assertNull(eller.yap("netlerim düşük")); assertNull(eller.yap("pastayı 8 e böl"))
        der("144'ü 12'ye böl", "12"); der("12 ile 13'ü çarp", "156"); der("5 ve 7 yi topla", "12"); der("50'den 18 çıkar", "32"); der("45'in 3 katı", "135"); der("60 ta 45 yüzde kaç", "75"); der("5 i 0 a böl", "Sıfıra")
        der("süt ekmek yumurta al listeye", "süt, ekmek, yumurta"); assertEquals(listOf("süt", "ekmek", "yumurta"), liste.l)
    }

    @Test fun sohbet_program_ve_not_arama() {
        val d = BellekNot(); val tk = BellekNot(); val nt = BellekNot(); val tel = SahteTelefon(); val yok = "http://127.0.0.1:1"
        val hat = BellekHatirlatici(); var yazi: String? = null
        val e = Eller(tel, Internet(yok, yok, yok, yok, yok), nt, BellekNot(), hat, { Ayar() }, {}, okul = Okul(d, tk, hat) { LocalDateTime.of(2026, 12, 24, 15, 5) }, sohbetYazisi = { yazi })
        fun der(soz: String, gecen: String) = (e.yap(soz) as? ElSonucu.Cevap)?.metin.let { assertTrue("$soz: $it", it != null && gecen in it) }
        der("sohbeti paylaş", "Daha"); yazi = "Ben: selam"; der("sohbeti paylaş", "yazı olarak"); assertEquals("paylas:Ben: selam", tel.olan.last())
        der("ders programımı paylaş", "daha söylemedin"); d.l = listOf("1 matematik", "1 fizik", "3 tarih"); der("ders programımı gönder", "Hazırladım"); assertEquals("paylas:Pazartesi: matematik, fizik\nÇarşamba: tarih", tel.olan.last())
        der("sınavlarımı paylaş", "yok"); tk.l = listOf("2027-01-05 matematik sınavı", "2027-01-06 fizik ödevi"); der("sınavlarımı paylaş", "Hazırladım"); assertTrue(tel.olan.last(), "5 Ocak 2027" in tel.olan.last() && "fizik" !in tel.olan.last())
        nt.l = listOf("süt al", "kapı şifresi 1234"); der("notlarımda kapı ara", "1234"); der("notlarımda peynir var mı", "yok")
    }

    @Test fun asallar_anlamlar_ve_yeni_notlar() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("100'e kadar asal sayılar", "25 tane", "97."); der("ilk 10 asal sayı", "23, 29."); der("20'den küçük kaç asal sayı var", "8 tane"); der("iki basamaklı en küçük asal sayı kaç", "11"); der("en büyük iki basamaklı asal sayı", "97")
        der("cesur kelimesinin eş anlamlısı", "yürekli"); der("zıt anlamlısı ne cesur", "korkak"); der("eş anlamlı öğretmen", "muallim"); der("sabırlı kelimesinin zıt anlamlısı", "sabırsız")
        der("passive voice", "The bridge was built"); der("pisagor kuralı", "3-4-5"); der("karenin çevresi", "4 × kenar"); der("iyonik bağ", "NaCl"); der("orta çağ", "1453"); der("ilk türk devleti", "Asya Hun"); der("kuvvetin birimi nedir", "newton"); der("kütle ağırlık farkı", "dinamometre"); der("mol nedir", "6,02")
        assertNull(eller.yap("asal sayıları sevmiyorum"))
    }

    @Test fun devam_sozleri() {
        val an = LocalDateTime.of(2026, 12, 24, 15, 5); val yok = "http://127.0.0.1:1"
        val tel = SahteTelefon(); val hat = BellekHatirlatici(); val nt = BellekNot(); val ls = BellekNot(); val d = BellekNot(); val tk = BellekNot(); val gl = BellekNot(); val kr = BellekNot()
        var saat = an
        fun yeni() = Eller(tel, Internet(yok, yok, yok, yok, yok), nt, BellekNot(), hat, { Ayar() }, {}, liste = ls, okul = Okul(d, tk, hat) { saat }, karne = Karne(kr) { saat }, gunluk = Gunluk(gl) { saat }) { saat }
        var e = yeni()
        fun der(soz: String, vararg gecen: String) = (e.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("geri al", "bulamadım"); der("yarın 7 buçukta alarm kur", "7.30"); der("yok 8 olsun", "8.00", "Öncekini"); der("onu iptal et", "Alarmlarını açtım")
        der("yarın 5'te dişçiyi hatırlat", "17.00"); der("6 yap onu", "18.00"); assertEquals(1, hat.l.size); der("10 dakika daha ekle", "18.10"); assertEquals(1, hat.l.size); der("onu sil", "Geri aldım"); assertEquals(0, hat.l.size)
        der("süt ekmek al listeye", "ekmek"); der("yumurta da ekle", "yumurta"); der("sütü çıkar", "süt"); assertEquals(listOf("ekmek", "yumurta"), ls.l); der("geri al", "Geri aldım"); assertEquals(setOf("süt", "ekmek", "yumurta"), ls.l.toSet())
        der("matematikten 80 aldım", "80"); der("yanlış yazdım 90 olacaktı", "Düzelttim", "90"); assertEquals(1, kr.l.size); der("saat kaç", "15.05"); der("geri al", "Geri aldım"); assertEquals(0, kr.l.size)
        der("bugün 50 soru çözdüm", "50"); der("20 daha çözdüm", "70"); der("onu geri al", "20"); der("bugün kaç soru çözdüm", "50")
        der("5 ocakta fizik sınavım var", "5 Ocak"); assertNull(e.yap("saat 10 olsun")); e = yeni(); der("7 ocakta kimya sınavım var", "7 Ocak"); der("yok 8 ocak", "8 Ocak"); der("kimya sınavım ne zaman", "8 Ocak"); der("onu sil", "Sildim"); assertTrue("${tk.l}", tk.l.none { "kimya" in it })
        der("yarın fizik ödevim var", "yarın"); der("cumartesiye olsun", "Düzelttim"); assertTrue("${tk.l}", tk.l.any { it.startsWith("2026-12-26") })
        der("fıkra anlat"); assertTrue(e.yap("bir tane daha") is ElSonucu.Cevap); der("12 kere 12", "144"); der("ona 6 ekle", "150"); der("yarısı kaç", "75"); der("ispanyanın başkenti", "Madrid"); der("peki fransanın", "Paris"); der("kedi ingilizce", "cat"); der("peki köpek", "dog")
        der("feneri aç", "açtım"); der("kapat", "kapattım"); assertEquals("fener:false", tel.olan.last())
        der("hatırlat", "Neyi"); der("sütü al", "Ne zaman"); der("akşam 7'de", "19.00", "sütü al")
        der("Ali'ye 50 lira borç verdim", "50"); der("20 sini verdi", "30 lira daha"); der("Ali bana ne kadar borçlu", "30"); der("hepsini ödedi", "ödeştiniz")
        // Araya söz girince ya da vakit geçince "onu sil" bir şey silmez.
        der("bunu not al: kapı 12", "Not aldım"); assertNull(e.yap("dün çok güzel bir gündü bence")); assertNull(e.yap("onu sil")); assertEquals(1, nt.l.size)
        der("bunu not al: kapı 13", "Not aldım"); saat = an.plusMinutes(11); assertNull(e.yap("onu sil")); der("geri al", "bulamadım"); assertEquals(2, nt.l.size)
        assertNull(e.yap("bir tane daha")); assertNull(e.yap("yok 8 olsun"))
    }

    @Test fun yarim_istekler_tamamlanir() {
        val an = LocalDateTime.of(2026, 12, 24, 15, 5); val yok = "http://127.0.0.1:1"
        val tel = SahteTelefon(); val hat = BellekHatirlatici(); val ls = BellekNot(); val d = BellekNot(); val tk = BellekNot(); val gl = BellekNot()
        val e = Eller(tel, Internet(yok, yok, yok, yok, yok), BellekNot(), BellekNot(), hat, { Ayar() }, {}, liste = ls, okul = Okul(d, tk, hat) { an }, karne = Karne(BellekNot()) { an }, gunluk = Gunluk(gl) { an }) { an }
        fun der(soz: String, vararg gecen: String) = (e.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("yarın yedi buçukta uyandır", "7.30"); der("yok sekiz olsun", "8.00"); der("yirmi dakika sonra çayı hatırlat", "20 dakika"); der("otuz yap", "30 dakika"); assertEquals(1, hat.l.size); der("geri al", "Geri aldım")
        der("pazartesi matematik fizik tarih", "Pazartesi: matematik, fizik, tarih"); der("salı da kimya biyoloji", "Salı: kimya, biyoloji"); der("ders programımı yazmak istiyorum", "Gün gün")
        assertNull(e.yap("pazartesi matematik çok zordu")); assertNull(e.yap("salı matematik"))
        der("sınavım var", "Hangi dersten"); der("fizik", "Ne zaman"); der("cuma", "fizik sınavı"); der("yok pazartesi", "Düzelttim", "pazartesi"); assertEquals(1, tk.l.size)
        der("yarın sınavım var", "sınav, yarın"); der("matematik", "matematik sınavı, yarın"); assertEquals(2, tk.l.size)
        der("listeye ekle", "Ne ekleyeyim"); der("süt", "süt"); der("ekmek de ekle", "ekmek"); assertEquals(listOf("süt", "ekmek"), ls.l)
        der("alarm kur", "kaça"); der("yarın sabah", "Kaçta"); der("6 buçuk", "6.30"); der("anneme yaz", "ne yazayım"); der("eve geliyorum", "hazırladım")
        der("günlük hedefim 50 soru", "50"); der("bugün 30 soru çözdüm", "20 soru"); der("kaç kaldı", "50"); der("25 dakika matematik çalışacağım", "25"); der("bitti", "25 dakika")
        der("bugün günlerden ne", "Perşembe"); der("peki yarın", "Cuma"); der("tarih sınavına nasıl çalışmalıyım", "özetine"); der("dersim kaçta başlıyor yarın", "Ders saatlerini")
        der("genel kültür sorusu sor", "?"); assertFalse((e.yap("devam") as ElSonucu.Cevap).metin.startsWith("Olmadı")); der("yeter", "doğru"); assertNull(e.yap("yok ben iyiyim"))
    }

    @Test fun siradakini_sil_ve_biraz_daha() {
        val an = LocalDateTime.of(2026, 12, 24, 15, 5); val yok = "http://127.0.0.1:1"
        val tel = SahteTelefon(); val hat = BellekHatirlatici(); val nt = BellekNot(); val ls = BellekNot(); var son: String? = null
        val e = Eller(tel, Internet(yok, yok, yok, yok, yok), nt, BellekNot(), hat, { Ayar() }, {}, sonSoz = { son }, liste = ls, karne = Karne(BellekNot()) { an }, gunluk = Gunluk(BellekNot()) { an }) { an }
        fun der(soz: String, vararg gecen: String) = (e.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> son = c; gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("not al ekmek al"); der("not al süt al"); der("ikincisini sil", "süt al"); assertEquals(listOf("ekmek al"), nt.l); der("notlarım", "ekmek"); der("üçüncüsünü sil", "1 tane"); der("notlarım"); der("hepsini sil", "ekmek al"); assertEquals(0, nt.l.size)
        assertEquals("Geri al", e.devamDugmesi(son!!)); der("geri al", "Geri aldım"); assertEquals(listOf("ekmek al"), nt.l); assertNull(e.devamDugmesi(son!!))
        der("yarın 8'de ilacı hatırlat"); der("yarın 9'da çöpü hatırlat"); der("hatırlatıcılarım", "ilacı"); der("ilkini sil", "ilacı"); assertEquals(1, hat.l.size)
        der("süt ekmek al listeye"); der("birincisini sil", "süt"); assertEquals(listOf("ekmek"), ls.l)
        der("saat kaç", "15.05"); assertNull(e.yap("hepsini sil")); assertEquals(1, ls.l.size)
        der("30 dakika spor yaptım", "30 dakika spor"); der("yanlış 40 dakika", "Düzelttim", "40"); der("spor yaptım 20 dakika", "60"); der("su içtim", "1 bardak"); der("bir bardak daha", "2 bardak")
        der("naber"); der("iyi"); der("5 kilometre kaç metre", "5000"); der("peki 7 kilometre", "7000"); der("mitoz nedir", "Mitoz"); der("peki mayoz", "Mayoz"); der("sesi aç", "yüzde"); der("biraz daha", "yüzde"); der("çok oldu", "yüzde")
        der("bir fıkra anlat"); assertEquals("Bir tane daha", e.devamDugmesi(son!!))
    }

    @Test fun lise_notlari() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("hücre zarının görevi nedir", "geçirgen"); der("kalbin görevi", "karıncık"); der("böbreklerin görevi nedir", "nefron"); der("bana dna ile rna farkını anlat", "deoksiriboz"); der("rna ve dna arasındaki farklar", "deoksiriboz")
        der("periyodik tabloda kaç element var", "118"); der("diskriminant nedir", "b² - 4ac"); der("ebob ekok nasıl bulunur", "asal çarpan"); der("eşkenar üçgenin alanı", "√3"); der("talas savaşı önemi", "751"); der("göçün nedenleri", "işsizlik")
        der("ilk türk romanı", "1872"); der("iki kare farkı", "(a - b)(a + b)"); der("öteleme nedir", "kaydır"); der("mutasyon ile modifikasyon farkı", "kalıtsal"); der("öz ısı nedir", "4,18"); der("ısı nedir", "joule"); der("kafiye türleri", "Cinaslı"); der("if clauses type 2", "If I had"); der("some any farkı", "olumsuzda"); der("seri ve paralel bağlama farkı", "prizler")
        for (s in listOf("limit", "kalbim kırık", "psikolojim bozuk", "vitamin almalı mıyım", "felsefe okumak istiyorum", "kalp emojisi at")) assertNull(s, eller.yap(s))
        for ((k, v) in LiseNotu.NOTLAR) { assertEquals(k, sade(k)); assertTrue("$k: ${v.length}", v.length in 40..420 && v.last() in ".!?'") }
    }

    @Test fun formullu_sorular() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        // İşaretler silinince başka sayı çıkmasın: "3x > 12" 36, "5² + 3" 8 değildir.
        der("3x > 12", "x > 4."); der("5² + 3", "Sonuç 28."); der("5 - 2x <= 9", "x ≥ -2"); der("3/4 > 2/3 mü", "doğru"); der("(3+5)x2-4", "Sonuç 12."); der("√(9+16)", "Sonuç 5."); der("2^10-1", "1023"); der("-3²", "-9"); der("(-3)²", "Sonuç 9."); der("12/(5-5)", "Sıfıra")
        der("2x+3y=12, x-y=1", "x = 3, y = 2"); der("x+y=5 2x+2y=10", "sonsuz"); der("x+y=5, x+y=6", "yok"); der("(1,2) ve (3,6) noktalarından geçen doğrunun eğimi", "Eğimi 2.")
        der("x² + 3x - 5 in türevi", "2x + 3"); der("x küpün türevi", "3x²"); der("x kare integrali", "x³/3 + C"); der("log2 32", "= 5"); der("1 den 100 e kadar toplam", "5050"); der("10 dan 20 ye kadar çift sayıların toplamı", "90")
        der("suyun mol kütlesi", "18 g/mol"); der("Ca(OH)2 mol kütlesi", "74"); der("36 gram su kaç mol", "2 mol."); der("2 mol CO2 kaç gram", "88 gram"); der("h2so4 nedir", "sülfürik"); der("300 kelvin kaç derece", "27 derece")
        der("kütlesi 5 kg ivmesi 2 kuvvet kaç", "10 newton"); der("20 newton kuvvet 4 kg cisme kaç ivme kazandırır", "5 m/s²"); der("direnç 4 ohm gerilim 12 volt akım kaç", "3 amper"); der("kütlesi 200 gram hacmi 50 cm³ olan cismin yoğunluğu", "4 g/cm³"); der("4 kg cisim 3 m/s hızla kinetik enerjisi", "18 joule")
        der("3 5 7 9 un medyanı", "6"); der("2 2 3 5 modu", "2:"); der("100 ü 7 ye bölünce kalan", "Kalan 2"); der("C(10,3) kaç", "120"); der("6 kişi yuvarlak masa etrafına kaç farklı şekilde oturur", "120"); der("ilk terimi 3 ortak farkı 4 olan dizinin 10. terimi", "39"); der("2 kg elma 40 lira 5 kg kaç lira", "100 lira")
        for (s in listOf("3x² > 12", "a>b", "<3", "benim gücüm 5 kişiye yeter", "hızım 5 km", "saat 5 < 6")) assertNull(s, eller.yap(s))
    }

    @Test fun hazir_sozler() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        for (s in listOf("anneme doğum günü mesajı yaz", "özür mesajı yaz", "öğretmenime teşekkür mesajı yaz", "instagram bio yaz", "kedime isim öner", "köpeğim için isim bul", "slayt konusu öner", "kompozisyon konusu ver")) assertTrue(s, eller.yap(s) is ElSonucu.Cevap)
        assertEquals(3, listOf("özür mesajı yaz", "başka yaz", "başka bir tane yaz").map { (eller.yap(it) as ElSonucu.Cevap).metin }.toSet().size)
        der("şifremi hatırla 1234", "parola yöneticisi"); der("matematik ödevimi yap", "fotoğrafını"); der("market listesi yap", "Listeye"); der("how are you ne demek", "Nasılsın"); der("gg ne demek", "İyi oyundu"); der("html nedir", "iskelet"); der("bit ve byte farkı", "8 bit")
        for (s in listOf("bana isim öner", "kediye isim bulduk", "baban ne demek", "şiir yaz")) assertNull(s, eller.yap(s))
    }

    @Test fun rastgele_hesaplar_dogru() {
        // Beklenen sonuç burada ayrıca hesaplanır. Boşluklu eksi, binlik noktası ve "x" harfi eskiden yanlış sonuç veriyordu.
        val r = kotlin.random.Random(5)
        fun der(soz: String, sonuc: Long) = assertEquals(soz, "$sonuc", Regex("-?\\d+(?:,\\d+)?").find((eller.yap(soz) as? ElSonucu.Cevap)?.metin.orEmpty())?.value)
        repeat(if (System.getProperty("java.vm.name") == "Dalvik") 5 else 60) {
            val (a, b, c) = List(3) { r.nextLong(2, 900) }
            val d = r.nextLong(2, 10)
            der("$a - $b - $c", a - b - c); der("$a x $d - $b", a * d - b); der("$a – $b + $c kaç", a - b + c); der("($a - $b) x $d", (a - b) * d); der("$a.000 + $b", a * 1000 + b); der("$a.500 - $b", a * 1000 + 500 - b); der("${a * d} : $d =", a)
            der("$a + $b x $c", a + b * c); der("$a ile $b nin farkı", kotlin.math.abs(a - b)); der("$a $b daha kaç eder", a + b); der("${a * 100} ün %$d i", a * d); der("$a mod $d", a % d); der("$a lira $b lira daha kaç lira", a + b); der("$d kişiye ${a * d} elma kaçar düşer", a)
        }
        assertEquals("1250000 ve 3.5, 192.168.1.100, 8.30", binlik("1.250.000 ve 3.5, 192.168.1.100, 8.30")); assertEquals("okul 8.30 - 15.10", islemYazisi("okul 8.30 - 15.10"))
    }

    @Test fun tarih_saat_ve_yuzde_hesaplari() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("2+2=5", "sonucu 4"); der("7 + 5 = 12 mi", "doğru"); der("200 - %25", "Sonuç 150"); der("100 + %10", "110"); der("5!", "120"); der("50 nin 20 si yüzde kaç", "40"); der("80 den 100 e yüzde kaç artmış", "25"); der("100 liradan 80 liraya yüzde kaç indi", "20 azalmış"); der("3 düzine yumurta", "36")
        der("25 Mayıs 2027 ile 12 Ekim 2027 arası kaç gün", "140 gün"); der("20 Aralık ile 5 Ocak arası kaç gün", "16 gün"); der("31.02.2027 hangi gün", "yok"); der("29 Ekim 1923 hangi gündü", "Pazartesi"); der("05.06.2027 hangi gün", "Cumartesi"); der("5 Haziran 2028 hangi gün", "Pazartesi")
        der("saat 14.30 - 15.45 arası kaç dakika", "75"); der("23:30 dan 07:15 e kadar kaç saat", "7 saat 45"); der("saat 11.45 den 38 dakika sonra saat kaç", "12.23"); der("6 hafta sonra hangi tarih", "4 Şubat")
        for (s in listOf("harika 5!", "E=mc²", "8.30 - 9.10 matematik", "30 - 40 yaş arası")) assertNull(s, eller.yap(s))
    }

    @Test fun sekiller_ve_sohbet() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("yüksekliği 10 yarıçapı 3 olan silindirin hacmi", "282,74"); der("yarıçapı 3 yüksekliği 7 olan koninin hacmi", "65,97"); der("hipotenüsü 10 bir dik kenarı 6 olan üçgenin diğer kenarı", "kenar 8."); der("alt tabanı 10 üst tabanı 6 yüksekliği 4 olan yamuğun alanı", "32"); der("kenarı 4 olan küpün yüzey alanı", "96")
        der("köpeğim hasta", "veteriner"); der("ateşim 38,5", "büyüğüne"); der("dünya düz mü", "küre"); der("sır tutar mısın", "telefonunda")
        // Anlatılan şey mesaj isteği değildir.
        for (s in listOf("Ali bana mesaj atmadı", "Ali'ye mesaj attım", "anneme mesaj yazdım", "ona mesaj atıyorum")) assertNull(s, eller.yap(s))
        eller.yap("anneme mesaj at geç kalacağım"); assertEquals("sms:111:geç kalacağım", t.olan.last())
    }

    @Test fun ayni_konuda_ikinci_soz() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("listeye süt ekle", "süt"); der("2 ekmek de", "2 ekmek"); der("sütü aldım", "2 ekmek"); der("kaç şey kaldı", "1 şey"); der("hepsini sil", "Sildim"); assertTrue(liste.l.isEmpty())
        der("12 x 8", "96"); der("peki 100 - 25", "75"); der("yarısı", "37,5")
        der("yarın 7 de uyandır", "7.00"); der("bir de 8 de", "8.00")
        der("matematikten 80 aldım", "80"); der("fizikten 60", "fizik 60")
        der("bugün 40 soru çözdüm", "40"); der("10 daha", "50 soru")
        // Önceki söz başka konudaysa bu kısa sözler bir iş başlatmaz.
        for (s in listOf("10 daha", "onu sil", "2 ekmek de", "nüfusu kaç")) { eller.yap("dünya düz mü"); assertNull(s, eller.yap(s)) }
    }

    @Test fun bozuk_sozler_hata_vermez() {
        // Rastgele bozulmuş sözler: ne anlaşılırsa anlaşılsın, kurallardan hata çıkmaz.
        val r = kotlin.random.Random(3)
        val sozler = listOf("yarın saat 7'de alarm kur", "matematikten 80 aldım", "5 ocakta fizik sınavım var", "125 in yüzde 40 ı kaç", "3x + 5 > 2", "x + y = 5, x - y = 1", "36 gram H2O kaç mol", "5 kg 2 m/s² kuvvet", "20 dakika sonra fırına bak de", "3 elma 15 lira 7 elma kaç lira",
            "bir sayının 3 katının 5 fazlası 20", "Ali 12 yaşında 4 yıl sonra", "bugün 40 soru çözdüm", "Ali'ye 50 lira borç verdim", "salı ilk ders 8.30", "31 aralıktan 45 gün sonra", "2 saat 15 dakika ders çalıştım", "boyum 175 kilom 60")
        val ek = listOf("99999999999999999999", "0", "-5", "25:99", "1/0", "31 şubat", "2147483648", "%", "24.00", "her", "sil", "kaç", "ortalama", "yüzde", "üzeri", "kök", "²", "√", "<", "^", "x", "(", "türevi", "mol", "medyanı")
        repeat(if (System.getProperty("java.vm.name") == "Dalvik") 60 else 1500) {
            val w = sozler[r.nextInt(sozler.size)].split(' ').toMutableList()
            repeat(r.nextInt(1, 4)) { if (r.nextInt(3) == 0 && w.size > 1) w.removeAt(r.nextInt(w.size)) else w.add(r.nextInt(w.size + 1), ek[r.nextInt(ek.size)]) }
            val soz = w.joinToString(" ")
            try { eller.yap(soz) } catch (e: Exception) { throw AssertionError(soz, e) }
        }
    }

    @Test fun yakinlarin_adi_ve_gunluk_istekler() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("kardeşimin adı ne", "bilmiyorum"); der("kardeşimin adı ela", "kardeşinin adı Ela"); der("kardeşimin ismi neydi", "Kardeşinin adı Ela"); der("kedimin adı Boncuk", "kedinin"); der("kardeşimin adı Mira", "Mira"); der("kardeşimin adı ne", "Mira")
        der("matematik öğretmenimin adı Ali", "öğretmeninin adı Ali"); der("matematik öğretmenimin adı ne", "Ali"); assertNull(eller.yap("kardeşimin adını ne koyalım"))
        der("beni sabah 6 buçukta kaldır", "6.30"); der("beni yarın 7'de kaldırır mısın", "7.00"); der("20 dakika sonra fırına bak de", "fırına bak"); der("bana 2 saat sonra ilacını iç de", "ilacını iç")
        der("bana 5 rastgele sayı ver", ","); der("ne yapsam sıkıldım", "Oynayalım"); der("bana bir hedef koy", "40 soru"); eller.yap("vazgeç")
        der("adımı değiştir", "ne diyeyim"); der("Mert", "Memnun oldum Mert")
    }

    @Test fun iki_not_ve_ikinci_yazili() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("türkçeden 70 fizikten 80 aldım", "türkçe 70, fizik 80"); der("fizik notum kaç", "80"); der("türkçeden 70 ve matematikten 145 aldım", "100'den büyük")
        der("birinci yazılı 60 ikinci yazılı kaç olmalı 70 için", "en az 80"); der("ilk yazılım 40 ikinciden kaç almalıyım", "en az 60"); der("1. yazılı 30 90 için ikinci kaç olmalı", "Olmuyor", "65")
    }

    @Test fun genel_kultur_sorulari() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("kaç gezegen var", "sekiz"); der("ilk cumhurbaşkanı kim", "Atatürk"); der("23 nisan ne bayramı", "1920"); der("10 kasım saat kaçta", "dokuzu beş geçe"); der("futbol kaç kişiyle oynanır", "11'er"); der("galatasaray ne zaman kuruldu", "1905")
        der("dünya kupasını kim kazandı 2022", "Arjantin"); assertTrue((eller.yap("dünya kupasını kim kazandı") as? ElSonucu.Cevap)?.metin?.contains("Arjantin") != true); assertNull(eller.yap("stresliyim çünkü annem hasta"))
    }

    @Test fun gunluk_dolunca_onemli_kayitlar_kalir() {
        val kalan = listOf("2026-01-01 hedef 100 soru", "2026-01-01 borc 50 Ali", "2026-01-01 para 500", "2026-01-01 yok 1 özürsüz", "2026-01-01 kitap 1 Nutuk", "2026-01-01 gunce 1 bugün maç yaptık", "2026-01-01 gunce 1 bugün maç yaptık")
        val gun = LocalDate.of(2026, 1, 2)
        val su = (0 until 1200).map { "${gun.plusDays(it / 8L)} su 1" }
        val l = Gunluk.buda(kalan + su)
        assertEquals(kalan, l.take(7)); assertEquals(7 + 150, l.size); assertEquals("2026-01-02 su 8", l[7]); assertTrue(l.all { Gunluk.SATIR.matches(it) })
        val cok = Gunluk.buda(kalan + (0 until 1200).map { "${gun.plusDays(it.toLong())} su 1" })
        assertEquals(Gunluk.EN_COK, cok.size); assertEquals(kalan, cok.take(7)); assertEquals("en yenisi kalır", "${gun.plusDays(1199)} su 1", cok.last())
        assertEquals(kalan, Gunluk.buda(kalan))
    }

    @Test fun hatirlatici_gunluk_sozler() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        // Önce uzak, sonra yakın olan kurulur: "ilk" listede ilk görünendir, ilk kurulan değil.
        der("yarın 9'da çöpü çıkarmayı hatırlat", "yarın"); der("5 dakika sonra ocağı kapatmayı hatırlat", "5 dakika")
        der("ilk hatırlatıcıyı sil", "Sildim: ocağı"); der("çöpü hatırlatmayı iptal et", "Sildim: çöpü"); der("hatırlatıcılarım neler", "yok")
        der("ayın 20 sinde faturayı hatırlat", ": faturayı."); der("her ayın 5 inde kirayı hatırlat", ": kirayı.")
        der("akşamları 9'da kitap okumayı hatırlat", "her gün saat 21.00", ": kitap okumayı."); der("sabahları vitamin içmeyi hatırlat", "Saat kaçta"); der("8'de", "her gün saat 8.00", ": vitamin içmeyi.")
        der("yarım saat sonra ocağı kapat de", "30 dakika", "ocağı kapat"); assertNull(eller.yap("sabahları kahvaltı yapmak iyi mi"))
        der("pazartesi 1. ders matematik 2. ders fizik 3. ders tarih", "Pazartesi: matematik, fizik, tarih"); der("programımı göster", "matematik, fizik, tarih"); assertNull(eller.yap("salı 1. ders matematik mi 2. ders fizik mi"))
        der("markete 50 lira harcadım", "50"); der("en çok neye harcadım", "market"); der("harcamalarımı göster", "market")
    }

    @Test fun borc_adlari_ve_not_duzeltme() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("Ayşe bana 100 lira borçlu", "Ayşe sana 100"); der("Ayşe bana ne kadar borçlu", "Ayşe sana 100"); der("Ayşe 40 lira ödedi", "60 lira daha"); der("Emre'nin bana 10 lira borcu var", "Emre sana 10"); der("Emre borcunu ödedi", "Emre ile ödeştiniz")
        der("kimden alacağım var", "Ayşe sana 60"); der("Ali'ye 50 lira borcum var", "50"); der("Ali'ye 20 lira ödedim", "30 lira borcun kaldı"); der("Ali'ye 30 lira verdim", "ödeştiniz"); der("Ali'ye 20 lira verdim", "harcadın")
        der("fizikten 65 aldım", "65"); der("kimyadan 90 aldım", "90"); der("en düşük notum ne", "65: fizik"); der("fizik notumu 95 yap", "65 yerine 95"); der("fizik notum kaç", "Fizik: 95."); der("en iyi dersim hangisi", "fizik"); der("fizik notumu 120 yap", "100'den büyük")
        der("2 bardak su içtim", "2 bardak"); der("bir bardak daha içtim", "3 bardak")
        der("süt ekmek yumurta al listeye ekle", "süt, ekmek, yumurta."); der("sütü aldım", "Kalanlar: ekmek, yumurta")
    }

    @Test fun spor_harclik_ve_borc_sorulari() {
        fun der(soz: String, vararg gecen: String) = (eller.yap(soz) as? ElSonucu.Cevap)?.metin.let { c -> gecen.forEach { assertTrue("$soz: $c", c != null && it in c) } }
        der("bu hafta ne kadar spor yaptım", "spor yok"); der("30 dakika koştum", "30 dakika koşu"); der("20 mekik çektim", "20 mekik"); der("bu hafta ne kadar spor yaptım", "30 dakika koşu", "20 mekik")
        der("cüzdanımda 300 lira var", "300"); der("annem 100 lira verdi", "100", "400"); der("harçlığımdan ne kaldı", "400")
        der("Efe'ye 30 lira borç verdim", "30"); der("Efe ne kadar borçlu", "Efe sana 30"); der("Tuğçe'den 40 lira borç aldım", "40"); der("Tuğçe'ye ne kadar borcum var", "Tuğçe adlı kişiye 40")
        der("Zeynep'in doğum günü 5 mart", "Zeynep"); der("kimlerin doğum günü var", "Zeynep"); der("bir üçgenin iç açıları toplamı", "180"); der("dikdörtgenin alanı 5 e 8", "40")
        der("annem benden 20 lira borç aldı", "borçlu"); der("annem 20 lira verdi", "ödeştiniz")
    }
}
