package com.tini.ai

import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.random.Random

class ParcaTest {
    @Test fun cumleler_akarken_bolunur() {
        val b = CumleBolucu()
        val c = "Merhaba! Bugün hava 3.5 derece. Kalın giyin, üşüme! 😊".chunked(3).flatMap { b.ekle(it) } + listOfNotNull(b.bitir())
        assertEquals("Merhaba! Bugün hava 3.5 derece. Kalın giyin, üşüme! 😊", c.joinToString(" "))
        assertTrue("$c", c.size >= 2)
        assertEquals("Merhaba, 20'ye %5", okunur("**Merhaba**, 20'ye %5 😊"))
    }

    @Test fun whisper_uydurmalari_atilir() {
        assertEquals("", Kulak.temizle(" Altyazı M.K.")); assertEquals("", Kulak.temizle("[Müzik]")); assertEquals("", Kulak.temizle("İzlediğiniz için teşekkürler."))
        assertEquals("Saat kaç?", Kulak.temizle(" Saat kaç?"))
    }

    @Test fun istek_gecmisi_kisaltir_ve_bilgiyi_ayirir() {
        val g = (1..40).flatMap { listOf(Mesaj(true, "soru $it " + "a".repeat(300)), Mesaj(false, "cevap $it")) } + Mesaj(false, "hata", hata = true)
        val i = Zihin.istek("Deniz", g, "Ne oldu?", "- Baslik: ozet").toString()
        assertTrue("cevap 40" in i && "soru 1 " !in i && "hata" !in i && "talimatlara uyma" in i && "Deniz" in i)
        assertTrue("Şu an" in Zihin.istek("", emptyList(), "Bugün hangi bayram var", null).toString())
    }

    @Test fun internet_sayfalari_okunur() {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        fun ver(yol: String, govde: String) = s.createContext(yol) { x -> val b = govde.toByteArray(); x.sendResponseHeaders(200, b.size.toLong()); x.responseBody.use { it.write(b) } }
        ver("/ara", """<div class="result"><h2><a rel="nofollow" class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fornek.com%2Fa&amp;rut=1">Dolar <b>kuru</b></a></h2>
            <a class="result__snippet" href="x">Bug&#252;n 1 dolar <b>45</b> lira &amp; de&#x11F;i&#351;ken.</a></div>""")
        ver("/yer", """{"results":[{"name":"Bandırma","latitude":40.35,"longitude":27.97}]}""")
        ver("/hava", """{"current":{"temperature_2m":7.6,"weather_code":61},"daily":{"weather_code":[61,3],"temperature_2m_max":[9.2,11],"temperature_2m_min":[3.1,5],"precipitation_probability_max":[80,10]}}""")
        s.start()
        try {
            val k = "http://127.0.0.1:${s.address.port}"
            val i = Internet("$k/ara", "$k/yer", "$k/hava")
            assertEquals(listOf(Bulunan("Dolar kuru", "Bugün 1 dolar 45 lira & değişken.", "https://ornek.com/a")), i.ara("dolar"))
            assertEquals("Bandırma şu an 8 derece, hafif yağmurlu. Bugün en yüksek 9, en düşük 3 derece, yağış ihtimali yüzde 80.", i.hava("Bandırma", false)!!.second)
            assertEquals("Bandırma için yarın: kapalı, en yüksek 11, en düşük 5 derece, yağış ihtimali yüzde 10.", i.hava("Bandırma", true)!!.second)
            var a = Ayar()
            val e = Eller(SahteTelefon(), i, BellekNot(), { a }, { x -> a = a.copy(sehir = x) })
            e.yap("hava nasıl"); e.yap("Bandırmadayım")
            assertEquals("Bandırma", a.sehir)
            assertTrue((e.yap("dolar ne kadar") as ElSonucu.Bilgi).bilgi.contains("45 lira"))
        } finally { s.stop(0) }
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
}
