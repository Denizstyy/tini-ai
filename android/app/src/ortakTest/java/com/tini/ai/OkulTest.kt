package com.tini.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class OkulTest {
    private val h = BellekHatirlatici()
    private val dersler = BellekNot()
    private val takvim = BellekNot()
    private val telefon = SahteTelefon()
    private val notlar = BellekNot()
    private var saat = LocalDateTime.of(2026, 12, 24, 15, 5) // Perşembe
    private val yok = "http://127.0.0.1:1"
    private val okul = Okul(dersler, takvim, h) { saat }
    private val eller = Eller(telefon, Internet(yok, yok, yok, yok, yok), notlar, BellekNot(), h, { Ayar(internet = false) }, {}, okul = okul) { saat }

    private fun der(soz: String, vararg parca: String) {
        val c = (eller.yap(soz) as? ElSonucu.Cevap)?.metin
        for (p in parca) assertTrue("$soz -> $c", c?.contains(p) == true)
    }
    private fun program(soz: String, vararg satir: String) { dersler.l = emptyList(); eller.yap(soz); assertEquals(soz, satir.toList(), dersler.l) }
    private fun is_(soz: String, vararg satir: String) { takvim.l = emptyList(); h.l.clear(); eller.yap(soz); assertEquals(soz, satir.toList(), takvim.l) }

    @Test fun ders_programi_yazilir() {
        program("Pazartesi derslerim: matematik, fizik ve beden eğitimi", "1 matematik", "1 fizik", "1 beden eğitimi")
        program("Salı günü derslerim matematik fizik din kültürü İngilizce", "2 matematik", "2 fizik", "2 din kültürü", "2 ingilizce")
        program("Cuma günü resim, müzik ve tarih dersim var", "5 resim", "5 müzik", "5 tarih")
        program("Her çarşamba veri yapıları dersim var.", "3 veri yapıları")
        program("Perşembe ders programım: kimya, biyoloji, kimya", "4 kimya", "4 biyoloji", "4 kimya")
        for (s in listOf("Pazartesi derslerim çok zor", "Pazartesi derslerim bitti", "Cuma dersim var", "Pazartesi hiç dersim yok", "Cuma saat 5'te matematik dersim var", "Pazartesi çok zor bir dersim var")) program(s)
        eller.yap("Cuma derslerim: matematik, fizik"); eller.yap("Cuma kimya dersim var")
        assertEquals(listOf("5 matematik", "5 fizik", "5 kimya"), dersler.l)
        eller.yap("Cuma derslerim: tarih, müzik")
        assertEquals(listOf("5 tarih", "5 müzik"), dersler.l)
    }

    @Test fun ders_programi_sorulur() {
        der("Yarın hangi derslerim var?", "bilmiyorum")
        eller.yap("Cuma derslerim: matematik, fizik, tarih"); eller.yap("Pazartesi derslerim: kimya, müzik")
        der("Yarın hangi derslerim var?", "Yarın 3 dersin var: matematik, fizik, tarih"); der("Hangi derslerim var yarın", "matematik"); der("Yarınki derslerim neler", "matematik"); der("cuma dersleri", "matematik")
        der("Yarın ilk ders ne?", "Yarın ilk ders matematik"); der("cuma günü son ders ne", "tarih"); der("Bugün dersim var mı?", "Perşembe günü dersin yok"); der("yarın kaç dersim var", "3 dersin")
        der("Yarın fizik var mı?", "Evet, fizik var"); der("yarın kimya dersi var mı", "Hayır, yok")
        der("Ders programım", "Pazartesi: kimya, müzik. Cuma: matematik, fizik, tarih."); der("ders programımı göster", "Pazartesi: kimya")
        der("Pazartesi derslerimi sil", "sildim"); assertTrue(dersler.l.none { it.startsWith("1") }); der("Ders programımı sil", "sildim"); assertTrue(dersler.l.isEmpty())
    }

    @Test fun sinav_ve_odev_yazilir() {
        is_("Cuma günü matematik sınavım var", "2026-12-25 matematik sınavı")
        assertEquals(listOf("2026-12-24T18:00 yarın matematik sınavın var"), h.l.map { "${it.zaman} ${it.metin}" })
        is_("5 Ocak'ta tarih yazılım var", "2027-01-05 tarih yazılısı"); assertEquals("yarın tarih yazılın var", h.l.single().metin)
        is_("Pazartesiye fizik ödevim var", "2026-12-28 fizik ödevi"); assertEquals("yarın fizik ödevin var", h.l.single().metin)
        is_("Haftaya salı biyoloji projem var", "2026-12-29 biyoloji projesi"); assertEquals("yarın biyoloji projen var", h.l.single().metin)
        is_("Matematik sınavım 15 ocakta", "2027-01-15 matematik sınavı"); is_("15 ocağa kimya ödevi var", "2027-01-15 kimya ödevi")
        is_("Yarın sınavım var", "2026-12-25 sınav")
        for (s in listOf("Sınavım kötü geçti", "Yarın sınavım var mı", "sınavlardan nefret ediyorum", "Yarın sınavım var ve çok korkuyorum", "dün matematik sınavım vardı", "yarın çok önemli bir sınavım var")) is_(s)
        saat = LocalDateTime.of(2026, 12, 24, 20, 0)
        is_("Yarın matematik sınavım var", "2026-12-25 matematik sınavı"); assertTrue("akşam altı geçti", h.l.isEmpty())
    }

    @Test fun sinav_sorulur_ve_silinir() {
        der("Sınavım ne zaman?", "Bildiğim bir sınav yok", "Cuma matematik sınavım var")
        for (s in listOf("5 ocakta matematik sınavım var", "8 ocakta fizik sınavım var", "Pazartesi matematik ödevim var")) eller.yap(s)
        der("Matematik sınavım ne zaman", "Matematik sınavı, 5 Ocak 2027."); der("Sınavlarım ne zaman?", "Matematik sınavı, 5 Ocak 2027; fizik sınavı, 8 Ocak 2027."); der("ödevlerim neler", "Matematik ödevi, pazartesi günü"); der("hangi sınavlarım var", "fizik")
        der("Matematik sınavına kaç gün var?", "12 gün var"); der("fizik sınavına kaç gün kaldı", "15 gün var"); der("bu hafta sınavım var mı", "Bildiğim böyle bir sınav yok"); der("ödevim var mı", "Matematik ödevi"); der("kimya sınavım ne zaman", "böyle bir sınav yok")
        der("KPSS sınavı ne zaman", "12 Eylül 2027"); der("yılbaşına kaç gün var", "8 gün")
        der("Matematik ödevimi bitirdim", "Sildim: matematik ödevi"); assertEquals(2, h.l.size)
        der("Matematik sınavımı sil", "Sildim: matematik sınavı"); assertEquals(listOf("2027-01-08 fizik sınavı"), takvim.l); assertEquals("yarın fizik sınavın var", h.l.single().metin)
        saat = LocalDateTime.of(2027, 1, 9, 9, 0); der("sınavlarım", "Bildiğim bir sınav yok")
    }

    @Test fun baska_isler_bozulmaz() {
        eller.yap("Not al: cuma matematik sınavım var"); assertEquals(1, notlar.l.size); assertTrue(takvim.l.isEmpty())
        eller.yap("Yarın dokuzda matematik sınavımı hatırlat"); assertEquals("matematik sınavımı", h.l.single().metin); assertTrue(takvim.l.isEmpty())
        assertNull(eller.yap("fizik ödevime yardım et")); der("Sınav kaygısı nasıl geçer", "nefes"); assertTrue(takvim.l.isEmpty()); der("final maçı ne zaman", "İnterneti"); der("bana bir proje fikri ver", "başka öner")
    }

    @Test fun uzak_tarihler() {
        val b = saat.toLocalDate()
        fun g(s: String) = Zaman.gunBul(Sayilar.rakamla(sade(s)), b).toString()
        assertEquals("2027-02-24", g("iki ay sonra")); assertEquals("2027-12-24", g("1 yıl sonra")); assertEquals("2028-02-29", g("29 şubatta")); assertEquals("2027-01-15", g("15 ocağa")); assertEquals("2027-12-03", g("3 aralığa")); assertEquals("null", g("31 nisan"))
    }

    @Test fun randevu_ve_dogum_gunu() {
        fun hat() = h.l.map { "${it.zaman} ${it.metin} ${it.her}".trim() }
        is_("yarın saat 3'te dişçim var", "2026-12-25T15:00 dişçi"); assertEquals(listOf("2026-12-25T14:00 bir saat sonra dişçin var"), hat())
        is_("Cuma günü maçım var", "2026-12-25 maç"); assertEquals(listOf("2026-12-24T18:00 yarın maçın var"), hat())
        is_("cuma saat 10'da fizik sınavım var", "2026-12-25T10:00 fizik sınavı"); assertEquals(listOf("2026-12-24T18:00 yarın fizik sınavın var"), hat())
        is_("Yarın Galatasaray maçı var"); is_("5 martta annemin doğum günü var", "0000-03-05 annemin doğum günü"); assertEquals(listOf("2027-03-05T09:00 bugün annemin doğum günü yil"), hat())
        is_("doğum günüm 12 mayıs", "0000-05-12 senin doğum günün"); is_("annemin doğum günü için ne alayım"); is_("Ali'nin doğum günü 1 Ocak", "0000-01-01 Ali'nin doğum günü")
        der("Ali'nin doğum gününe kaç gün var", "1 Ocak 2027, 8 gün var"); der("babamın doğum günü ne zaman", "Bilmiyorum"); der("Atatürk'ün doğum günü ne zaman", "1881")
        saat = LocalDateTime.of(2027, 1, 2, 9, 0); der("doğum günleri", "1 Ocak 2028")
    }

    @Test fun gunun_ozeti() {
        der("Yarın ne var?", "bir şey yok")
        for (s in listOf("Cuma derslerim: matematik, fizik", "yarın 14.30'da toplantım var", "Yarın dokuzda ilacımı hatırlat", "Her gün onda çayı hatırlat", "yarın tarih sınavım var")) eller.yap(s)
        der("Yarın ne var?", "Yarın: 2 ders: matematik, fizik; tarih sınavı; toplantı saat 14.30; saat 9.00 hatırlatma: ilacımı; saat 10.00 hatırlatma: çayı.")
        der("bu hafta ne var", "tarih sınavı, yarın"); der("yarınki programım", "matematik"); der("bugün işim var mı", "Bugün için")
        eller.yap("toplantımı sil"); assertTrue(h.l.none { "toplantı" in it.metin })
    }

    @Test fun gunun_ozetini_her_gun_soyler() {
        for (x in listOf("her sabah yedi buçukta günün özetini söyle", "her gün 7.30'da bugün ne var söyle", "her sabah bana programımı oku", "her sabah günün özetini hatırlat")) {
            der(x, "her gün saat 7.30"); assertEquals("2026-12-25T07:30 günün özeti", h.l.single().let { "${it.zaman} ${it.metin}" })
        }
        der("hafta içi her sabah 7'de günün özetini söyle", "saat 7"); assertEquals(5, h.l.single().tekrar.size)
        eller.yap("cuma derslerim: matematik, fizik"); eller.yap("cuma tarih sınavım var")
        assertNull(okul.ozetYaz()); saat = saat.withHour(18); assertEquals("Yarın: 2 ders: matematik, fizik; tarih sınavı.", okul.ozetYaz())
        saat = saat.plusDays(1).withHour(7); assertEquals("Bugün: 2 ders: matematik, fizik; tarih sınavı.", okul.ozetYaz())
        der("günün özeti", "matematik, fizik"); der("bugün ne var", "Bugün: 2 ders")
        der("her akşam 9'da günün özetini söyle", "yarının özetini"); assertEquals(21, h.l.single { it.metin == Okul.OZET }.zaman.hour)
        der("günün özetini kapat", "artık özet göndermem"); assertTrue(h.l.none { it.metin == Okul.OZET })
        assertNull(eller.yap("bu yazının özetini söyle"))
    }

    @Test fun okul_var_mi_takvime_ekle() {
        der("yarın okul var mı", "Yarın resmî tatil değil"); eller.yap("Cuma derslerim: matematik, fizik")
        der("yarın okul var mı", "2 dersin var"); der("yarın tatil mi", "Hayır. Yarın 2 dersin"); der("cumartesi okul var mı", "okul yok"); der("1 ocakta okul var mı", "Yılbaşı"); der("şimdiki dersim ne", "Bugün dersin yok")
        assertEquals(null, okul.gunYaz(java.time.LocalDate.of(2026, 12, 26))); assertEquals("1 Ocak 2027: resmî tatil: Yılbaşı.", okul.gunYaz(java.time.LocalDate.of(2027, 1, 1)))
        assertEquals("yarıyıl tatili", OkulTatili.meb(java.time.LocalDate.of(2027, 2, 5))); assertNull(OkulTatili.meb(java.time.LocalDate.of(2027, 2, 8))); assertEquals("Kurban Bayramı", OkulTatili.resmi(java.time.LocalDate.of(2027, 5, 17)))
        is_("takvime ekle yarın dişçi", "2026-12-25 dişçi"); is_("Takvime ekle: cuma saat 5 maç", "2026-12-25T17:00 maç"); is_("cumartesi saat 4'te halı saha takvime ekle", "2026-12-26T16:00 halı saha")
        assertEquals("2026-12-26T15:00 bir saat sonra halı sahan var", h.l.single().let { "${it.zaman} ${it.metin}" })
        der("hafta sonu ne var", "halı saha"); der("takvimden halı sahayı sil", "Sildim: halı saha"); assertTrue(h.l.isEmpty()); der("takvime ekle halı saha", "Hangi gün"); der("takvimden dişçiyi sil", "bulamadım")
        eller.yap("yarın tarih sınavım var"); der("iyi geceler", "İyi geceler! Yarın: 2 ders", "tarih sınavı"); der("gelecek hafta ne var", "Gelecek hafta için")
    }

    @Test fun ders_saatleri() {
        der("okul kaçta bitiyor", "Ders programını bilmiyorum"); eller.yap("Perşembe derslerim: matematik, fizik, kimya"); der("şimdi hangi ders var", "Ders saatlerini bilmiyorum"); der("okul kaçta bitiyor", "Ders saatlerini bilmiyorum")
        der("Ders saatlerim 13.30, 14.20, 15.10", "her ders 40 dakika"); assertEquals("0 40 13:30 14:20 15:10", dersler.l.last())
        der("şimdi hangi ders var", "Şu an ders yok. Sıradaki 3. ders: kimya, saat 15.10."); saat = saat.withHour(14).withMinute(30); der("şimdiki dersim ne", "Şimdi 2. ders: fizik, saat 15.00 olunca biter. Sıradaki 3. ders: kimya"); der("sıradaki dersim ne", "Sıradaki 3. ders: kimya")
        saat = saat.withHour(12); der("sıradaki dersim ne", "Sıradaki 1. ders: matematik, saat 13.30"); saat = saat.withHour(16); der("hangi ders var", "Bugünkü derslerin bitti")
        der("okul kaçta bitiyor", "saat 15.50 olunca biter"); der("derslerim kaçta başlıyor", "saat 13.30"); der("yarın okul kaçta bitiyor", "Cuma günü dersin yok"); der("bugün ne var", "3 ders: matematik, fizik, kimya (13.30-15.50)")
        der("Derslerim 8.30'da başlıyor, ders 45 dakika, teneffüs 15 dakika", "8.30, 9.30, 10.30", "45 dakika"); assertEquals(1, dersler.l.count { it.startsWith("0 ") }); assertEquals(3, okul.program().values.single().size)
        der("ders saatlerim ne", "8.30, 9.30"); der("ders saatlerimi sil", "sildim"); assertNull(okul.saatYazisi())
        for (x in listOf("film kaçta başlıyor", "ders başlıyor mu", "dersler çok zor başlıyor")) assertNull(x, eller.yap(x))
    }

    @Test fun sinava_ne_kadar_kaldi() { eller.yap("5 ocakta matematik sınavım var"); for (x in listOf("sınava kaç gün kaldı", "kaç gün kaldı sınava", "matematik sınavına ne kadar kaldı", "sınava kaç hafta var")) der(x, "12 gün var") }

    @Test fun ilk_ders_teneffus_ve_siradaki_tatil() {
        dersler.l = listOf("0 40 14:00 14:50 15:40", "4 matematik", "4 tarih", "4 fizik", "5 tarih")
        der("ilk dersim ne", "matematik"); der("son dersim hangisi", "fizik"); der("teneffüs ne zaman", "15.30", "25 dakika"); der("tarih dersim hangi gün", "Perşembe, Cuma")
        der("kaç gün sonra tatil", "Yılbaşı", "8 gün"); der("şubat tatili ne zaman", "25 Ocak"); der("okullar ne zaman kapanıyor", "25 Haziran")
        takvim.l = listOf("2027-01-05 matematik sınavı"); der("matematik sınavını sil", "Sildim")
    }

    @Test fun haftalik_ders_sayisi_ve_en_bos_gun() {
        dersler.l = listOf("1 matematik", "1 tarih", "1 matematik", "4 matematik", "4 fizik", "5 türk edebiyatı")
        der("haftada kaç saat matematik var", "Haftada 3 saat", "Pazartesi 2, Perşembe 1"); der("fizik haftada kaç saat", "Haftada 1"); der("haftada kaç saat kimya var", "böyle bir ders yok")
        der("en boş günüm hangisi", "Cuma", "1 ders"); der("en yoğun günüm", "Pazartesi", "3 ders"); der("matematik hangi günler", "Pazartesi, Perşembe"); der("türk edebiyatı hangi günler", "Cuma")
        dersler.l = emptyList(); der("en boş günüm hangisi", "Ders program")
    }

    @Test fun aya_gore_sinavlar_ve_saatsiz_isler() {
        takvim.l = listOf("2027-01-05 matematik sınavı", "2027-01-12 fizik sınavı", "2027-03-02 tarih sınavı")
        der("ocakta hangi sınavlar var", "Matematik sınavı", "fizik"); assertTrue("tarih" !in eller.yap("ocak ayındaki sınavlarım").let { (it as ElSonucu.Cevap).metin }); der("şubatta hangi sınavlar var", "böyle bir sınav yok")
        der("5 ocakta sınav var mı", "Matematik"); der("6 ocakta sınav var mı", "yok"); der("kaç sınavım var", "3 tane"); der("matematik sınavını 10 ocağa al", "Değiştirdim", "10 Ocak")
        der("haftaya salı dişçi var", "dişçi"); der("ayın 15inde doğum günü partisi var", "doğum günü partisi", "15 Ocak"); assertEquals(null, eller.yap("annemin yarın toplantısı var"))
    }

    @Test fun ertelenen_sinav_tasinir() {
        takvim.l = listOf("2027-01-05 matematik sınavı"); der("matematik sınavım 8 ocağa ertelendi", "8 Ocak 2027"); assertEquals(listOf("2027-01-08 matematik sınavı"), takvim.l)
        takvim.l = listOf("2027-01-05 matematik sınavı", "2027-01-06 fizik sınavı"); der("sınavım cumaya ertelendi", "Hangisi?")
        takvim.l = listOf("2027-01-05 matematik sınavı"); der("matematik sınavım ertelendi", "Hangi güne")
    }

    @Test fun canta_ve_gecen_dersler() {
        dersler.l = listOf("0 40 08:30 09:20 11:00", "4 matematik", "4 tarih", "4 fizik", "5 beden", "5 resim")
        takvim.l = listOf("2026-12-25 fizik ödevi")
        der("çantama ne koyayım", "Yarın derslerin: beden, resim", "eşofmanını, resim malzemelerini", "Unutma: fizik ödevi")
        der("bugün hangi dersler vardı", "3 dersin vardı: matematik, tarih, fizik"); der("dün hangi dersler vardı", "Dün dersin yoktu")
        der("öğle arası ne zaman", "10.00 ile 11.00"); der("okulun bitmesine ne kadar kaldı", "bitti")
    }

    @Test fun calisma_sirasi() {
        der("bugün ne çalışsam", "bilmiyorum")
        dersler.l = listOf("5 fizik"); takvim.l = listOf("2027-01-05 matematik sınavı", "2026-12-25 tarih ödevi", "2026-12-25 kimya sınavı", "2026-12-26T14:00 dişçi")
        der("çalışma programı yap", "1) tarih ödevi (yarın)", "2) kimya sınavı için genel tekrar", "3) matematik sınavı için 25 dakika, 12 gün var", "4) yarınki derslere kısa bir göz atma: fizik")
        assertNull(eller.yap("neden çalışmalıyım"))
    }

    @Test fun zihne_okul_bilgisi_gider() {
        dersler.l = listOf("5 matematik", "5 fizik"); takvim.l = listOf("2027-01-05 matematik sınavı", "0000-01-02 annemin doğum günü")
        assertEquals("matematik sınavı, 5 Ocak 2027", okul.zihne("yarinki sinavima nasil calisayim"))
        for (s in listOf("televizyon calismiyor", "nasilsin", "calisan bir motor")) assertEquals(null, okul.zihne(s))
    }

    @Test fun en_yakin_sinav_ve_kalan_ders() {
        takvim.l = listOf("2027-01-05 matematik sınavı", "2026-12-30 tarih sınavı"); der("en yakın sınavım ne", "tarih sınavı", "6 gün")
        is_("matematik ödevi ekle yarına", "2026-12-25 matematik ödevi")
        dersler.l = listOf("0 40 14:00 14:50 15:40", "4 matematik", "4 tarih", "4 fizik"); der("kaç ders kaldı", "1 dersin kaldı: fizik")
    }

    @Test fun odev_kolay_yazilir() {
        is_("matematik ödevi sayfa 45 yarına", "2026-12-25 matematik sayfa 45 ödevi"); is_("yarına matematik ödevim var sayfa 45-48", "2026-12-25 matematik sayfa 45-48 ödevi")
        is_("ingilizce ödevi cumaya kadar", "2026-12-25 ingilizce ödevi"); is_("ödev ekle kimya deney raporu pazartesi", "2026-12-28 kimya deney raporu ödevi")
        is_("proje ödevini 5 ocağa kadar yapmam lazım", "2027-01-05 proje ödevi"); is_("Pazartesiye tarih ödevi verildi", "2026-12-28 tarih ödevi")
        dersler.l = listOf("5 fizik"); is_("fizik ödevim var", "2026-12-25 fizik ödevi")
        takvim.l = emptyList(); der("biyoloji ödevim var", "Hangi güne", "Biyoloji ödevi cumaya"); der("ödevimi yaptım", "Eline sağlık")
        for (s in listOf("kompozisyon ödevi nasıl yazılır yarına", "ödev yapmak istemiyorum yarın", "bana ödev yaz")) assertNull(s, eller.yap(s))
        der("yarına sunum konusu bul", "başka öner"); der("matematik ödevimi yapar mısın", "fotoğrafını")
        assertTrue(takvim.l.isEmpty())
    }

    @Test fun tur38_eksikleri() {
        der("2 yazılım 60 ve 70 ortalamam kaç", "Ortalaması 65."); der("yazılı ortalaması 55 75 90", "73,33"); der("sözlüm 90 yazılım 70 ortalama", "Ortalaması 80.")
        der("5 mayıs 2010 hangi gün", "5 Mayıs 2010, Çarşamba."); der("31 şubat 2010 hangi gündü", "Öyle bir gün yok"); der("200ün yüzde 15i", "Sonuç 30."); der("45 derecenin sinüsü", "√2/2")
        der("karne günü", "22 Ocak 2027"); der("kim icat etti telefonu", "Bell"); der("noktalı virgül nerede kullanılır", "sıralı"); der("arkadaşım bana küstü", "Zor bir durum")
        der("bana su içmemi hatırlat her 2 saatte", "2 saatte bir", "su içmemi"); der("çöpü atmayı hatırlat yarın sabah 8de", "yarın saat 8.00", "çöpü atmayı"); assertEquals(2, h.l.size)
    }

    @Test fun tur39_eksikleri() {
        der("ayakkabı numaram 42", "ayakkabı numaran 42"); der("ayakkabı numaram kaç", "42"); der("kan grubum a pozitif", "A pozitif"); der("kan grubum ne", "A pozitif"); der("okul numaram kaç", "söylememiştin"); assertNull(eller.yap("kilom fazla mı"))
        assertFalse(Hatira.zihneLazim("okul numaran: 1234")); assertTrue(Hatira.zihneLazim("en sevdiğim renk mavi"))
        der("300 sayfa kitabı 10 günde bitirmek için günde kaç sayfa", "Günde 30 sayfa."); der("günde 20 sayfa okursam 300 sayfa kaç günde biter", "15 günde"); der("150 soruyu 7 günde bitirmek için her gün kaç soru çözmeliyim", "Günde 22 soru")
        der("50 liradan 17 lira harcadım ne kaldı", "33 lira kalır"); der("3 arkadaş 450 lirayı nasıl böleriz", "150 lira"); der("450 lirayı 3e böl", "150 lira"); der("90 km hızla 2 saatte ne kadar gider", "180 km")
        der("1 gb kaç mb", "1024 MB"); der("2 su bardağı un kaç gram", "240 gram"); der("iftara ne kadar var", "Diyanet"); der("8.30 ile 17.00 arası kaç saat", "8 saat 30 dakika")
        assertTrue((eller.yap("kura çek: Ali, Veli") as ElSonucu.Cevap).metin in setOf("Ali!", "Veli!"))
    }

    @Test fun hali_saha_ve_disci_yazilir() {
        is_("Cumartesi saat 3te halı saha var", "2026-12-26T15:00 halı saha"); is_("yarın saat 5te dişçi var", "2026-12-25T17:00 dişçi")
        for (x in listOf("yarın maç var", "yarın saat 8de maç var")) assertNull(x, eller.yap(x))
    }
}
