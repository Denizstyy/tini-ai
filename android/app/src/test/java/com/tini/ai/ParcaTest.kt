package com.tini.ai

import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.random.Random

class ParcaTest {
    @Test fun tablo_yazidan_ayrilir_sesli_okunmaz() {
        val m = "Farklar şöyle:\n\n| Özellik | **Mitoz** | Mayoz |\n| :--- | :---: | --- |\n| Hücre | 2 | 4 |\n| Kromozom | Aynı |\n\nBaşka sorun var mı?"
        val p = parcala(m)
        assertEquals(listOf("Farklar şöyle:", "Başka sorun var mı?"), listOf(p[0].metin, p[2].metin)); assertEquals(3, p.size)
        assertEquals(listOf(listOf("Özellik", "Mitoz", "Mayoz"), listOf("Hücre", "2", "4"), listOf("Kromozom", "Aynı", "")), p[1].tablo)
        assertEquals("Farklar şöyle:\n\nÖzellik\tMitoz\tMayoz\nHücre\t2\t4\nKromozom\tAynı\t\n\nBaşka sorun var mı?", kopyalik(m))
        assertEquals("Farklar şöyle: Başka sorun var mı?", okunur(m)); assertEquals("Tabloyu ekrana yazdım.", okunur("| a | b |\n|---|---|\n| 1 | 2 |"))
        for (n in 1..9) { val b = CumleBolucu(); assertEquals("$n", "Farklar şöyle: Başka sorun var mı?", (m.chunked(n).flatMap { b.ekle(it) } + listOfNotNull(b.bitir())).joinToString(" ")) }
        assertEquals(1, parcala("Evet | hayır").size); assertEquals(null, parcala("a | b\nc | d")[0].tablo); assertEquals(null, parcala("| Ülke | Başkent |")[0].tablo)
        for (x in listOf("kedi ve köpeği karşılaştıran bir tablo yap", "bana haftalık ders çalışma tablosu hazırla", "farklarını tablo olarak yaz", "gezegenleri tabloyla göster", "ülkeler ve başkentleri tablosu")) assertTrue(x, Zihin.tabloIstendi(x))
        for (x in listOf("periyodik tablo nedir", "bu tabloyu kim yaptı", "7 çarpım tablosu", "Mona Lisa tablosu nerede", "tabloyu anlamadım")) assertFalse(x, Zihin.tabloIstendi(x))
    }

    @Test fun cumleler_akarken_bolunur() {
        val b = CumleBolucu()
        val c = "Merhaba! Bugün hava 3.5 derece. Kalın giyin, üşüme! 😊".chunked(3).flatMap { b.ekle(it) } + listOfNotNull(b.bitir())
        assertEquals("Merhaba! Bugün hava 3.5 derece. Kalın giyin, üşüme! 😊", c.joinToString(" "))
        assertTrue("$c", c.size >= 2)
        assertEquals("Merhaba, 20'ye %5", okunur("**Merhaba**, 20'ye %5 😊"))
    }

    @Test fun kod_ayri_gorunur_ve_okunmaz() {
        val m = "Şöyle yaz:\n\n```python\na = 3\nprint(a ** 2)\n```\n\nBu `print` ekrana yazar."
        assertEquals(listOf(Parca("Şöyle yaz:", false), Parca("a = 3\nprint(a ** 2)", true), Parca("Bu `print` ekrana yazar.", false)), parcala(m))
        assertEquals("Şöyle yaz:\n\na = 3\nprint(a ** 2)\n\nBu print ekrana yazar.", kopyalik(m)); assertEquals("akarken yarım kod", Parca("x = 1", true), parcala("Bak:\n```py\nx = 1").last())
        for (n in 1..9) { val b = CumleBolucu(); assertEquals("$n", "Şöyle yaz: Bu `print` ekrana yazar.", (m.chunked(n).flatMap { b.ekle(it) } + listOfNotNull(b.bitir())).joinToString(" ")) }
        CumleBolucu().let { b -> b.ekle("Bak: ```x = 1\n"); assertEquals(null, b.bitir()) }
    }

    @Test fun kod_istegi_ayirt_edilir() {
        for (x in listOf("Python'da ekrana merhaba yazdır", "Sayı tahmin oyunu yapan python kodu yaz", "Html ile basit bir sayfa yap", "çift sayıları toplayan program yaz", "C# ile hesap makinesi yap", "c++ ile merhaba yazdır", "Python'da liste nasıl sıralanır", "javascript kodumu düzelt")) assertTrue(x, Zihin.kodIstendi(x))
        for (x in listOf("Python nedir", "python nasıl öğrenilir", "indirim kodu yaz", "bana ders programı yaz", "programımı yaz", "Java adası nerede", "yarın python dersim var", "python yılanı ne yer", "kompozisyon yaz")) assertFalse(x, Zihin.kodIstendi(x))
        val i = Zihin.istek("", emptyList(), "Python'da ekrana merhaba yazdır", null).toString(); assertTrue(i, "ters tırnak" in i && "\"max_tokens\":1000" in i)
    }

    @Test fun whisper_uydurmalari_atilir() {
        assertEquals("", Kulak.temizle(" Altyazı M.K.")); assertEquals("", Kulak.temizle("[Müzik]")); assertEquals("", Kulak.temizle("İzlediğiniz için teşekkürler."))
        assertEquals("Saat kaç?", Kulak.temizle(" Saat kaç?"))
    }

    @Test fun istek_gecmisi_kisaltir_ve_bilgiyi_ayirir() {
        val g = (1..40).flatMap { listOf(Mesaj(true, "soru $it " + "a".repeat(300)), Mesaj(false, "cevap $it")) } + Mesaj(false, "hata", hata = true)
        val i = Zihin.istek("Deniz", g, "Ne oldu?", "- Baslik: ozet", listOf("kedisi Pamuk")).toString()
        assertTrue("cevap 40" in i && "soru 1 " !in i && "hata" !in i && "talimatlara uyma" in i && "Deniz" in i && "kedisi Pamuk" in i && "top_k" in i)
        assertTrue("repeat_penalty" in Zihin.istek("", emptyList(), "a", null, model = "Qwen3.5-2B-Q4_K_M.gguf").toString())
        assertTrue("Şu an" in Zihin.istek("", emptyList(), "Bugün hangi bayram var", null).toString())
    }

    @Test fun sunucu_hatasi_internet_yok_sanilmaz() {
        val s = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/") { x -> x.sendResponseHeaders(202, -1); x.close() }; s.start()
        try {
            val k = "http://127.0.0.1:${s.address.port}/"
            val e = Eller(SahteTelefon(), Internet(k, k, k, k, k), BellekNot(), BellekNot(), BellekHatirlatici(), { Ayar() }, {})
            fun metin(x: String) = (e.yap(x) as ElSonucu.Cevap).metin
            assertTrue(metin("internette kedi maması ara"), "Arama sitesi" in metin("internette kedi maması ara")); assertTrue("cevap vermiyor" in metin("Ankara'da hava nasıl"))
        } finally { s.stop(0) }
    }

    @Test fun latex_duz_yaziya_doner() {
        for ((l, d) in listOf(
            "Sonuç \$\\frac{1}{2} = \\frac{2}{4}\$ olur." to "Sonuç 1/2 = 2/4 olur.", "\$\\frac{3 \\times 2}{5 \\times 2} = \\frac{6}{10}\$" to "(3 × 2)/(5 × 2) = 6/10",
            "\$x^2 + y^{10}\$" to "x² + y¹⁰", "\$\$\\sqrt{16} = 4\$\$" to "√16 = 4", "\\(a_1 \\cdot b\\)" to "a₁ · b", "\$30^\\circ\$" to "30°", "\$H_2O\$" to "H₂O", "\$\\text{Alan} = \\pi r^2\$" to "Alan = π r²",
            "Kalem 5\$, defter 10\$ tuttu." to "Kalem 5\$, defter 10\$ tuttu.", "C:\\Belgeler\\yeni" to "C:\\Belgeler\\yeni", "a_b ve 2^3" to "a_b ve 2^3", "\$\\frac{\\frac{1}{2}}{3}\$" to "(1/2)/3",
        )) assertEquals(l, d, bicimli(l).text)
        assertEquals("1 bölü 2 artı", okunur("\$\\frac{1}{2}\$ artı")); assertEquals("3 çarpı 4 = 12", okunur("3 × 4 = 12")); assertEquals("x kare", okunur("\$x^2\$")); assertEquals("24/12/2026", okunur("24/12/2026"))
    }

    @Test fun internet_sayfalari_okunur() {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        fun ver(yol: String, govde: String) = s.createContext(yol) { x -> val b = govde.toByteArray(); x.sendResponseHeaders(200, b.size.toLong()); x.responseBody.use { it.write(b) } }
        ver("/ara", """<div class="result"><h2><a rel="nofollow" class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fornek.com%2Fa&amp;rut=1">Dolar <b>kuru</b></a></h2>
            <a class="result__snippet" href="x">Bug&#252;n 1 dolar <b>45</b> lira &amp; de&#x11F;i&#351;ken.</a></div>""")
        ver("/yer", """{"results":[{"name":"Bandırma","latitude":40.35,"longitude":27.97}]}""")
        ver("/hava", """{"current":{"temperature_2m":7.6,"weather_code":61},"daily":{"weather_code":[61,3],"temperature_2m_max":[9.2,11],"temperature_2m_min":[3.1,5],"precipitation_probability_max":[80,10],"sunrise":["2026-12-24T08:24","2026-12-25T08:25"],"sunset":["2026-12-24T17:41","2026-12-25T17:42"]}}""")
        ver("/kur", """{"amount":1.0,"base":"USD","date":"2026-12-24","rates":{"TRY":45.5}}""")
        ver("/viki", """{"batchcomplete":true,"query":{"pages":[{"pageid":2,"ns":0,"title":"Bitki","index":2,"extract":"Bitkiler, fotosentez yapan canlılardır."},{"pageid":1,"ns":0,"title":"Fotosentez","index":1,"extract":"Fotosentez, ışık enerjisiyle besin üretimidir.\n İkinci cümle."}]}}""")
        s.start()
        try {
            val k = "http://127.0.0.1:${s.address.port}"
            val i = Internet("$k/ara", "$k/yer", "$k/hava", "$k/kur", "$k/viki")
            assertEquals(listOf(Bulunan("Dolar kuru", "Bugün 1 dolar 45 lira & değişken.", "https://ornek.com/a")), i.ara("dolar"))
            assertEquals("Bandırma şu an 8 derece, hafif yağmurlu. Bugün en yüksek 9, en düşük 3 derece, yağış ihtimali yüzde 80.", i.hava("Bandırma")!!.second)
            assertEquals("Bandırma için yarın: kapalı, en yüksek 11, en düşük 5 derece, yağış ihtimali yüzde 10.", i.hava("Bandırma", 1)!!.second)
            var a = Ayar()
            val e = Eller(SahteTelefon(), i, BellekNot(), BellekNot(), BellekHatirlatici(), { a }, { f -> a = f(a) })
            e.yap("hava nasıl"); e.yap("Bandırmadayım")
            assertEquals("Bandırma", a.sehir)
            fun metin(s: String) = (e.yap(s) as? ElSonucu.Cevap)?.metin.orEmpty()
            assertTrue(metin("yarın yağmur yağacak mı").startsWith("Pek beklenmiyor. Bandırma için yarın")); assertTrue(metin("bugün şemsiye alayım mı").startsWith("Evet, bekleniyor."))
            assertEquals("Bandırma için yarın güneş 08.25 doğuş, 17.42 batış.", metin("yarın güneş kaçta batacak"))
            assertTrue(metin("dolar kaç lira"), metin("dolar kaç lira").startsWith("1 dolar 45,50 lira.")); assertTrue(metin("100 dolar kaç lira").startsWith("100 dolar 4.550 lira.")); assertTrue(metin("910 lira kaç dolar").startsWith("910 lira 20,00 dolar."))
            val b = (e.yap("Fotosentez hakkında bilgi ver") as ElSonucu.Bilgi).bilgi
            assertTrue(b, b.startsWith("- Fotosentez: Fotosentez, ışık") && "Bitki" in b)
            assertTrue((e.yap("altın ne kadar") as ElSonucu.Bilgi).bilgi.contains("45 lira"))
        } finally { s.stop(0) }
    }

    @Test fun uzun_istenince_uzun_yazar() {
        for (x in listOf("Fotosentezi ayrıntılı anlat", "Bana uzun bir masal anlat", "Arkadaşlık hakkında bir kompozisyon yaz", "Bir hikâye anlat", "devam et", "Devamını anlat")) assertTrue(x, Zihin.uzunIstendi(x))
        for (x in listOf("Kısa bir masal anlat", "Uzun boylu biri miyim", "Fotosentez nedir", "Yol çok uzun", "Hikâyeyi beğendim")) assertTrue(x, !Zihin.uzunIstendi(x))
        fun enCok(s: String) = Zihin.istek("", emptyList(), s, null)["max_tokens"].toString().toInt()
        assertTrue(enCok("Uzun bir masal anlat") > 2 * enCok("Fotosentez nedir"))
        val t = SahteTelefon()
        fun e(son: String) = Eller(t, Internet("http://127.0.0.1:1"), BellekNot(), BellekNot(), BellekHatirlatici(), { Ayar() }, {}, { son }).yap("devam et")
        assertEquals("yarıda kalan masal sürer", null, e("Sincap ormana girmiş…")); assertEquals("sohbet sürerken müzik açılmaz", null, e("Evet, olabilir.")); assertTrue(t.olan.isEmpty()); e("Durdurdum."); assertEquals(listOf("medya:OYNAT"), t.olan)
    }

    @Test fun yazdirilan_metin_dogrudan_istenir() {
        for (x in listOf("Dostluk hakkında giriş paragrafı yaz", "Öğretmenime özür mesajı hazırla", "Deniz hakkında şiir yazar mısın", "gezi için dilekçe yaz")) assertTrue(x, Zihin.metinIstendi(x))
        for (x in listOf("Bu şiiri kim yazdı", "Mesajı okudum", "Yazıyı beğendin mi", "Sonuç ne oldu")) assertTrue(x, !Zihin.metinIstendi(x))
        assertTrue("Fikir verme" in Zihin.istek("", emptyList(), "Dostluk hakkında bir paragraf yaz", null).toString())
    }

    @Test fun oneri_isteyince_soru_sormaz() {
        for (x in listOf("Köpeğime isim bul", "Bana bir film öner", "Fen projesi için fikir ver", "Ne izleyeyim", "Hikayem için başlık bulur musun", "Bugün ne yesem?")) assertTrue(x, Zihin.oneriIstendi(x))
        for (x in listOf("Öneri ne demek", "Dün film önerdim", "Bu filmi kim önerdi", "Ad durumu nedir", "Ne yiyorsun")) assertTrue(x, !Zihin.oneriIstendi(x))
        for (x in listOf("Bana sınav için çalışma planı yap", "Haftalık spor programı hazırla", "tatil için hazırlık listesi yapar mısın")) assertTrue(x, Zihin.planIstendi(x))
        for (x in listOf("planım yok", "bu programı kim yaptı", "yarın plan yaptık")) assertTrue(x, !Zihin.planIstendi(x))
        assertTrue("beş öneriden" in Zihin.istek("", emptyList(), "Bana kitap öner", null).toString())
    }

    @Test fun problem_adim_adim_hesaplatilir() {
        for (x in listOf("Ali'nin 24 cevizi var, üçte birini yedi, kaç cevizi kaldı?", "Bir kitap 180 sayfa. Her gün 12 sayfa okursam kaç günde biter?", "Beş kalem kırk lira ise sekiz kalem kaç lira?")) assertTrue(x, Zihin.problemMi(x))
        for (x in listOf("Kaç kıta var?", "1923 yılında ne oldu, kısaca anlatır mısın bana", "Bugün 2 sınavım vardı çok yoruldum yarın da 3 tane var", "Kaç yaşındasın")) assertTrue(x, !Zihin.problemMi(x))
        assertTrue("adım adım hesapla" in Zihin.istek("", emptyList(), "32 kişilik sınıfta 18 kız var, kaç erkek var?", null).toString())
    }

    @Test fun ders_notu_soruyla_gider() {
        fun not(x: String, vararg g: Mesaj) = Zihin.dersNotu(g.toList(), x)
        assertTrue("24 Temmuz 1923" in not("Lozan Antlaşması neden önemli")!!); assertTrue("1071" in not("Malazgirt Savaşı'nın önemi ne?")!!); assertTrue("kloro" in not("fotosentez nasıl olur")!!); assertTrue("üç cephe" in not("Kurtuluş Savaşı'nda hangi cepheler vardı")!!)
        assertTrue("önceki sorudan", "Alparslan" in not("Peki sonucu ne oldu", Mesaj(true, "Malazgirt'i anlat"), Mesaj(false, "..."))!!)
        for (x in listOf("Bugün ne yapsam", "Nasılsın", "Genelde ne yersin", "Canım sıkıldı ne yapayım", "Annem bana kızdı ne diyeyim", "Hızlı koşmak için ne yapmalıyım")) assertEquals(x, null, not(x))
        for ((k, v) in DersNotu.NOTLAR) { assertEquals(k, sade(k)); assertTrue(k, v.length in 40..440 && v.last() in ".?\"") }
    }

    @Test fun yildizlar_bicime_doner() {
        val b = bicimli("### Nedenler\n* **Savaş**: uzun\n- iki * üç = 6\n2 ** 3")
        assertEquals("Nedenler\n• Savaş: uzun\n• iki * üç = 6\n2 ** 3", b.text)
        assertEquals(listOf("Nedenler", "Savaş"), b.spanStyles.map { b.text.substring(it.start, it.end) })
    }

    @Test fun yardimcilar() {
        assertEquals("905321234567", AndroidTelefon.uluslararasi("0532 123 45 67")); assertEquals("905321234567", AndroidTelefon.uluslararasi("+90 532 123 45 67")); assertEquals("905321234567", AndroidTelefon.uluslararasi("532 123 4567"))
        assertEquals("491701234567", AndroidTelefon.uluslararasi("0049 170 1234567"))
        assertEquals(1600, Sinama.yenidenOrnekle(SesParcasi(FloatArray(4410), 44_100)).size); assertEquals(Zihinler.HAFIF, Zihinler.uygun(3_800_000_000)); assertEquals(Zihinler.HIZLI, Zihinler.uygun(5_600_000_000)); assertEquals(Zihinler.HIZLI, Zihinler.uygun(0))
        assertEquals(Zihinler.entries.size, Zihinler.entries.map { it.dosya.ad }.toSet().size); assertTrue(Eglence.FIKRALAR.all { it.length < 330 })
    }

    @Test fun maskot_ekrandan_cikmaz_ve_dusunce_durur() {
        val o = MaskotOyunu(Random(3))
        val a = Alan(0, 80, 1080, 2300)
        val b = 5f
        o.x = 900f; o.y = 80f
        repeat(200) { o.adim(a, b) }
        val zemin = 2300 - 60 * b + b
        assertTrue(o.y > 1500)
        var enYuksek = o.y; val gezilen = HashSet<Int>(); var yurudu = false
        repeat(20_000) { o.adim(a, b); enYuksek = minOf(enYuksek, o.y); gezilen += o.x.toInt() / 100; yurudu = yurudu || o.yuruyor; assertTrue(o.x in 0f..(1080f - 48 * b) && o.y <= zemin) }
        assertTrue("zıpladı", enYuksek < zemin - 50); assertTrue("gezdi $gezilen", gezilen.size > 5 && yurudu)
        o.dolas = false; repeat(200) { o.adim(a, b) }
        val x = o.x; repeat(500) { o.adim(a, b) }; assertEquals(x, o.x); assertFalse(o.yuruyor)
    }

    @Test fun ses_kullanilirken_kapanmaz() {
        val b = Bekci()
        val olan = java.util.Collections.synchronizedList(ArrayList<String>())
        val basladi = java.util.concurrent.CountDownLatch(1)
        val t = kotlin.concurrent.thread { b.kullan { basladi.countDown(); Thread.sleep(200); olan += "iş bitti" } }
        basladi.await()
        b.kapat { olan += "kapandı" }
        b.kapat { olan += "ikinci kez" }
        t.join()
        assertEquals(listOf("iş bitti", "kapandı"), olan)
        assertTrue(runCatching { b.kullan { olan += "geç kaldı" } }.exceptionOrNull() is SesHatasi)
        assertEquals(2, olan.size)
    }

    @Test fun ingilizce_pratik_yeter_denene_dek_surer() {
        val eller = Eller(SahteTelefon(), Internet("http://127.0.0.1:1"), BellekNot(), BellekNot(), BellekHatirlatici(), { Ayar() }, {})
        val ac = (eller.yap("İngilizce pratik yapalım") as ElSonucu.Cevap).metin; assertTrue(ac, ac.startsWith(Zihin.PRATIK))
        assertTrue((eller.yap("yeter") as ElSonucu.Cevap).metin.startsWith("Tamam"))
        val g = listOf(Mesaj(true, "İngilizce pratik yapalım"), Mesaj(false, ac))
        fun son(g: List<Mesaj>, s: String) = Zihin.istek("", g, s, null).toString()
        assertTrue("İngilizce pratik yapıyoruz" in son(g, "I goed to school")); assertTrue("İngilizce pratik yapıyoruz" in son(g + Mesaj(true, "I like it") + Mesaj(false, "Nice!"), "yes i have two cat"))
        assertTrue("İngilizce pratik yapıyoruz" !in son(g + Mesaj(true, "Yeter") + Mesaj(false, "Tamam"), "I am here")); assertTrue("İngilizce pratik yapıyoruz" !in son(emptyList(), "I am here"))
        assertTrue("İngilizce pratik yapıyoruz" in son(g, "Dedeme gideceğim nasıl söylerim")); assertTrue("İngilizce pratik yapıyoruz" !in son(g, "Akşam ne yapsam, çok sıkıldım"))
    }
}
