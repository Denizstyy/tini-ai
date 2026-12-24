package com.tini.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class SahteTelefon : Telefon {
    val olan = ArrayList<String>()
    var kisiler: List<Kisi>? = listOf(Kisi("Annem", "111"), Kisi("Ahmet Yılmaz", "222"), Kisi("Ahmet Kaya", "333"), Kisi("Can", "444"))
    override fun uygulamalar() = listOf(
        "WhatsApp", "YouTube", "Kamera", "Ayarlar", "Spotify", "Google Haritalar", "Chrome", "Saat", "X", "Galeri", "Instagram", "Hesap Makinesi", "Telefon", "Müzik",
    ).map { Uygulama(it, it) }
    override fun ac(uygulama: Uygulama): Boolean = olan.add("ac:${uygulama.ad}")
    override fun adresAc(adres: String): Boolean = olan.add("adres:$adres")
    override fun alarmKur(saat: Int, dakika: Int): Boolean = olan.add("alarm:$saat:$dakika")
    override fun sayacKur(saniye: Int, not: String): Boolean = olan.add("sayac:$saniye:$not")
    override fun fener(acik: Boolean): Boolean = olan.add("fener:$acik")
    override var ses: Int = 50
    override fun medya(tus: Tus) { olan.add("medya:$tus") }
    override fun durum() = "Pil yüzde 80."
    override fun rehber(ad: String) = kisiler?.filter { " ${sade(it.ad)} ".contains(" ${sade(ad)} ") }
    override fun numaraCevir(numara: String): Boolean = olan.add("ara:$numara")
}

class BellekNot : Notlar {
    var l = emptyList<String>()
    override fun oku() = l
    override fun yaz(notlar: List<String>) { l = notlar }
}

class EllerTest {
    private val t = SahteTelefon()
    private val n = BellekNot()
    private var ayar = Ayar()
    private val eller = Eller(t, Internet("http://127.0.0.1:1", "http://127.0.0.1:1", "http://127.0.0.1:1"), n, { ayar }, { s -> ayar = ayar.copy(sehir = s) }) { LocalDateTime.of(2026, 12, 24, 15, 5) }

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
        der("alarm kur", "Saat kaça")
        olur("10 dakika sonra haber ver", "sayac:600:Tini"); olur("on dakika sonra çayı hatırlat", "sayac:600:cayi"); olur("yarım saatlik sayaç kur", "sayac:1800:Tini")
        olur("1 saat 20 dakika zamanlayıcı kur", "sayac:4800:Tini"); olur("bir buçuk dakika say", "sayac:90:Tini"); der("zamanlayıcı kur", "Kaç dakika")
    }

    @Test fun telefon_isleri() {
        olur("Feneri aç", "fener:true"); olur("el fenerini kapat", "fener:false")
        olur("müziği durdur", "medya:DURAKLAT"); olur("sonraki şarkı", "medya:SONRAKI"); olur("önceki şarkıya dön", "medya:ONCEKI"); olur("müziği devam ettir", "medya:OYNAT")
        der("sesi aç", "yüzde 70"); der("sesi yüzde otuz yap", "yüzde 30"); der("Sesi kıs", "yüzde 10"); der("sesi kapat", "kapattım"); der("sesi sonuna kadar aç", "yüzde 100")
        der("şarjım ne kadar", "80"); der("pil kaç", "80"); der("telefonda ne kadar yer kaldı", "80")
        olur("Annemi ara", "ara:111"); olur("Can'ı ara", "ara:444"); olur("Ahmet Kaya'yı arar mısın?", "ara:333"); der("Ahmet'i ara", "Hangisi"); der("Zeynep'i ara", "bulamadım")
        olur("0532 123 45 67'yi ara", "ara:05321234567")
        t.kisiler = null; der("annemi ara", "izni")
        der("Wifi'yi kapat", "Ayarlar"); der("Ali'ye mesaj gönder", "gönderemiyorum")
    }

    @Test fun saat_hesap_not() {
        der("Saat kaç?", "15.05"); der("bugün günlerden ne", "24 Aralık 2026, Perşembe"); der("yarın günlerden ne", "Cuma"); der("10 gün sonra ayın kaçı", "3 Ocak")
        der("12 kere 12 kaç eder", "144"); der("Yirmi beş artı on yedi kaç?", "42"); der("100 bölü 8", "12,5"); der("(2+3)*4", "20"); der("200'ün yüzde 15'i kaç", "30"); der("5 bölü 0", "bölünmez")
        der("yedi çarpı sekiz", "56"); der("bir artı bir kaç eder", "2")
        der("not al: yarın süt alınacak", "Not aldım"); assertEquals(listOf("yarın süt alınacak"), n.l); der("notlarımı oku", "süt"); der("notlarımı sil", "sildim"); assertEquals(emptyList<String>(), n.l)
        der("kendimi öldürmek istiyorum", "112")
    }

    @Test fun hava_ve_internet() {
        der("hava nasıl", "Hangi şehirdesin"); der("Bandırma", "ulaşamadım"); der("İstanbul'da hava nasıl?", "ulaşamadım"); der("dolar kaç lira", "ulaşamadım"); der("internette en yakın yıldızı ara", "ulaşamadım")
        ayar = ayar.copy(internet = false); der("Ankara'da yarın yağmur yağacak mı", "kapatmışsın")
    }

    @Test fun sohbet_modele_kalir() {
        for (s in listOf("Nasılsın?", "Bana bir fıkra anlat", "Türkiye'nin başkenti neresi?", "Bugün çok yorgunum", "Sence kahve mi çay mı?", "Teşekkür ederim", "İki kedi arasındaki fark ne", "Moralim bozuk",
            "Annem beni üzdü", "Bana kendinden bahset", "Müzik sever misin?", "Sesin çok güzel", "Saat kaçta uyumalıyım?", "Havalı bir isim öner", "Not ortalamam düştü", "Alarm neden çalar", "Ona ne diyeyim", "Kapıyı aç"))
            assertNull("$s -> ${eller.yap(s)}", eller.yap(s))
        assertTrue(t.olan.isEmpty())
    }
}
