package com.tini.ai

import androidx.test.core.app.ApplicationProvider
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Motorun gözle açılması, resmin zihne gidişi ve çizim tarifi; model yerine sahte sunucuyla. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class GozTest {
    private fun rol(i: JsonObject, n: Int) = i["messages"]!!.jsonArray[n].jsonObject["role"]!!.jsonPrimitive.content
    private fun icerik(i: JsonObject): List<JsonElement> = i["messages"]!!.jsonArray.map { it.jsonObject["content"]!! }
    /** Resimli mesajların sırası ve gönderdikleri resim. */
    private fun resimler(i: JsonObject) = icerik(i).mapIndexedNotNull { n, c ->
        (c as? JsonArray)?.let { n to it[0].jsonObject["image_url"]!!.jsonObject["url"]!!.jsonPrimitive.content.substringAfter("data:image/jpeg;base64,") }
    }
    private fun yazi(c: JsonElement) = if (c is JsonArray) c[1].jsonObject["text"]!!.jsonPrimitive.content else c.jsonPrimitive.content
    private val oku = { ad: String -> if (ad == "yok.jpg") null else ad.toByteArray() }
    private fun b64(ad: String) = java.util.Base64.getEncoder().encodeToString(ad.toByteArray())
    private fun soru(n: Int, resim: String? = null) = listOf(Mesaj(true, "soru $n", resim = resim), Mesaj(false, "cevap $n"))
    private fun istek(gecmis: List<Mesaj>, soz: String, resim: String? = null) = Zihin.istek("Deniz", gecmis, soz, null, resim = resim, resimOku = oku)

    @Test fun yalniz_son_resim_uc_soru_boyunca_gider() {
        val i = istek(soru(1, "a.jpg"), "Bu ne?", "b.jpg")
        assertEquals("yeni resim varken eskisi gitmez", listOf(3 to b64("b.jpg")), resimler(i))
        assertTrue("Bu ne?" in yazi(icerik(i)[3]) && "uydurma" in yazi(icerik(i)[3]))
        assertEquals("soru 1", yazi(icerik(i)[1]))
        assertEquals(listOf(1 to b64("b.jpg")), resimler(istek(soru(2, "b.jpg"), "Rengi ne?")))
        assertEquals(listOf(1 to b64("b.jpg")), resimler(istek(soru(2, "b.jpg") + soru(3) + soru(4), "Peki boyu?")))
        assertEquals("dördüncü soruda artık bakmaz", emptyList<Any>(), resimler(istek(soru(2, "b.jpg") + soru(3) + soru(4) + soru(5), "Peki?")))
        assertEquals("silinmiş resim", emptyList<Any>(), resimler(istek(soru(2, "yok.jpg"), "Rengi ne?")))
        // Tini'nin kendi çizdiği resim gözle bakılacak resim değildir.
        assertEquals(emptyList<Any>(), resimler(istek(listOf(Mesaj(true, "kedi çiz"), Mesaj(false, "İşte!", resim = "c.png", tarif = "a cat")), "Güzel olmuş")))
    }

    @Test fun resimli_soru_ayni_kalir_ki_yeniden_okunmasin() {
        val ilk = istek(emptyList(), "Bu ne?", "b.jpg")
        val sonra = istek(listOf(Mesaj(true, "Bu ne?", resim = "b.jpg"), Mesaj(false, "Kedi.")), "Rengi ne?")
        assertEquals(ilk["messages"]!!.jsonArray.toList(), sonra["messages"]!!.jsonArray.take(2))
        val uzun = (1..20).flatMap { listOf(Mesaj(true, "u".repeat(400)), Mesaj(false, "k".repeat(200))) }
        val harf = { i: JsonObject -> icerik(i).drop(1).sumOf { yazi(it).length } }
        assertTrue("resim yer kaplar, geçmiş kısalır", harf(istek(uzun, "Bu ne?", "b.jpg")) < 3_500 && harf(istek(uzun, "Bu ne?")) > 2_000)
    }

    @Test fun yazi_okutulunca_ve_cevirtince_hepsi_istenir() {
        /** Kullanıcının son sözü ve cevabın bizim yazdığımız başı. */
        fun son(i: JsonObject): Pair<String, String> {
            val l = i["messages"]!!.jsonArray.map { it.jsonObject }
            val bas = l.last().takeIf { it["role"]!!.jsonPrimitive.content == "assistant" }
            return yazi((if (bas == null) l.last() else l[l.size - 2])["content"]!!) to bas?.get("content")?.jsonPrimitive?.content.orEmpty()
        }
        fun ilk(soz: String) = son(istek(emptyList(), soz, "b.jpg"))
        for (s in listOf("Burada ne yazıyor?", "Bu yazıyı bana oku", "Yazanları okur musun?", "Okuyabilir misin?", "Neler yazmış?")) assertTrue(s, "aynısını yaz" in ilk(s).first && "yazı" in ilk(s).second)
        for (s in listOf("Bu yazıyı Türkçeye çevirir misin?", "İngilizceye tercüme et")) assertTrue(s, "hepsini çevir" in ilk(s).first && "Çevirisi" in ilk(s).second)
        for (s in listOf("Bu ne?", "Okul mu bu?", "Yazın mı çekilmiş?", "Kaç okuyucu var?", "Bu yazı tahtası kaç lira?")) assertTrue(s, "kısa" in ilk(s).first && ilk(s).second.isEmpty())
        assertTrue("yazı bitince kendi kendine konuşmasın", "stop" in istek(emptyList(), "Yazanları oku", "b.jpg") && "stop" !in istek(emptyList(), "Bu ne?", "b.jpg"))
        // Resimden sonra sorulsa da; ama resim yokken ya da resimden önceki sözde olmaz.
        val g = listOf(Mesaj(true, "Bu ne?", resim = "b.jpg"), Mesaj(false, "Bir sayfa."))
        val sonra = istek(g, "Üstünde ne yazıyor?")
        assertTrue("aynısını yaz" in son(sonra).first && son(sonra).second.isNotEmpty())
        assertEquals("Rengi ne?" to "", son(istek(g, "Rengi ne?")))
        assertEquals("Bana masal oku" to "", son(istek(emptyList(), "Bana masal oku")))
        assertEquals("Bana masal oku", yazi(icerik(istek(listOf(Mesaj(true, "Bana masal oku"), Mesaj(false, "Bir varmış.")) + g, "Güzel mi?"))[1]))
        assertEquals("okunan söz sonraki soruda aynı kalır", icerik(sonra).dropLast(1), icerik(istek(g + listOf(Mesaj(true, "Üstünde ne yazıyor?"), Mesaj(false, "Merhaba.")), "Peki rengi?")).take(4))
    }

    @Test fun internette_bulunan_resim_yazisi_sanilmaz() {
        val g = listOf(Mesaj(true, "Bu ne?", resim = "b.jpg"), Mesaj(false, "Bir kale."))
        val i = Zihin.istek("", g, "internette ara bu konuda ne yazıyor", "Kale: Yazan Ali Can. Devamını okuyun, dili çevirin.", resim = null, resimOku = oku)
        assertEquals("cevabın başı yazılmaz", "user", rol(i, i["messages"]!!.jsonArray.size - 1))
        assertTrue(yazi(icerik(i).last()), "Resimdeki" !in yazi(icerik(i).last()) && "stop" !in i)
        assertEquals("resim yine görünür", 1, resimler(i).size)
    }

    @Test fun okunan_yazinin_basini_tini_soyler_takilinca_durur() = SahteSunucu(" \nKÖŞE MARKET", "Kahve 5\nÇay 3\nÇay 3\nÇay 3\n" + "Su 1\n".repeat(60)).use { s ->
        val z = Zihin({ _, _ -> s.adres(true) }, resimOku = oku)
        val parcalar = ArrayList<String>()
        assertEquals("İşte resimdeki yazı:\n\nKÖŞE MARKET", z.cevapla("", emptyList(), "Burada ne yazıyor?", null, { true }, "b.jpg") { parcalar += it })
        assertEquals("İşte resimdeki yazı:\n\nKÖŞE MARKET", parcalar.joinToString(""))
        val c = z.cevapla("", emptyList(), "Yazanları oku", null, { true }, "b.jpg") {}
        assertEquals(c, listOf(1, 3), listOf("Kahve 5", "Çay 3").map { x -> c.lines().count { it == x } })
        assertTrue(c, c.lines().count { it == "Su 1" } in 1..4)
    }

    @Test fun kucuk_zihnin_resim_cevabini_tini_baslatir_ve_kisa_tutar() = SahteSunucu(" bir kedi var.").use { s ->
        val kucuk = Zihinler.HAFIF.dosya.ad
        fun i(model: String, soz: String, resim: String?, gecmis: List<Mesaj> = emptyList()) = Zihin.istek("", gecmis, soz, null, model = model, resim = resim, resimOku = oku)
        fun JsonObject.enCok() = this["max_tokens"]!!.jsonPrimitive.content.toInt()
        fun JsonObject.sonu() = yazi(icerik(this).last())
        val k = i(kucuk, "Bu ne?", "b.jpg")
        assertEquals("Bu resimde", k.sonu())
        assertTrue(k.enCok() <= 150 && k["stop"].toString() == "[\"\\n\"]")
        val g = listOf(Mesaj(true, "Bu ne?", resim = "b.jpg"), Mesaj(false, "Bir kedi."))
        assertTrue("sonraki sözün başı olmaz", i(kucuk, "Teşekkürler", null, g).let { it.sonu() == "Teşekkürler" && it.enCok() <= 150 && "stop" !in it })
        assertTrue("resim yokken karışmaz", i(kucuk, "Bu ne?", null).let { it.sonu() == "Bu ne?" && it.enCok() == 350 })
        assertTrue("büyük zihinlere gerekmez", i(Zihinler.HIZLI.dosya.ad, "Bu ne?", "b.jpg").let { "Bu ne?" in it.sonu() && it.enCok() == 350 && "stop" !in it })
        assertEquals("Bu resimde bir kedi var.", Zihin({ _, _ -> s.adres(true).copy(model = kucuk) }, resimOku = oku).cevapla("", emptyList(), "Bu ne?", null, { true }, "b.jpg") {})
    }

    @Test fun gozler_gerekince_istenir_acilmazsa_yaziyla_surer() = SahteSunucu("Kedi.", "Sarı.", "Bilmem.").use { s ->
        val istenen = ArrayList<Boolean>()
        var bozuk = false
        var acik = 0
        val z = Zihin({ goz, _ -> istenen += goz; acik++; if (goz && bozuk) throw MotorHatasi("Bellek yetmedi"); s.adres(goz) }, resimOku = oku) { acik-- }
        assertEquals("Kedi.", z.cevapla("", emptyList(), "Bu ne?", null, { true }, "b.jpg") {})
        val g = listOf(Mesaj(true, "Bu ne?", resim = "b.jpg"), Mesaj(false, "Kedi."))
        assertEquals("Sarı.", z.cevapla("", g, "Rengi ne?", null, { true }) {})
        assertEquals(listOf(true, true), istenen)
        bozuk = true; istenen.clear()
        assertEquals("gözler açılmadı: soru resimsiz sorulur", "Bilmem.", z.cevapla("", g, "Nasılsın?", null, { true }) {})
        assertEquals(listOf(true, false), istenen)
        assertTrue("image_url" in s.gelen[1] && "image_url" !in s.gelen[2])
        val h = runCatching { z.cevapla("", emptyList(), "Bu ne?", null, { true }, "b.jpg") {} }.exceptionOrNull()
        assertEquals("yeni resimde neden söylenir", "Bellek yetmedi", (h as ZihinHatasi).message)
        assertEquals(0, acik)
    }

    @Test fun yazi_okunurken_uzun_satir_yinelenmez() {
        val uzun = "Bu satır bir kez yazıyor ama model onu iki kez okudu."
        SahteSunucu("$uzun\n$uzun\nEkmek 15,00\nEkmek 15,00\n", "Kedi.").use { s ->
            val z = Zihin({ g, _ -> s.adres(g) }, resimOku = oku)
            val c = z.cevapla("", emptyList(), "Burada ne yazıyor?", null, { true }, "b.jpg") {}
            assertEquals(listOf(1, 2), listOf(uzun, "Ekmek 15,00").map { x -> c.lines().count { it == x } })
        }
    }

    @Test fun bolum_bolum_takilan_okuma_durur() = SahteSunucu("Başlık\n" + "birinci uzun satır\nikinci uzun satır\n".repeat(40)).use { s ->
        val c = Zihin({ _, _ -> s.adres(true) }, resimOku = oku).cevapla("", emptyList(), "Yazanları oku", null, { true }, "b.jpg") {}
        assertTrue(c, c.lines().count { it == "ikinci uzun satır" } in 1..4)
    }

    @Test fun cok_uzun_yazismada_da_resmi_gorur_silinince_uydurmaz() {
        val g = listOf(Mesaj(true, "Bu ne?", resim = "b.jpg"), Mesaj(false, "Bir sayfa. " + "y".repeat(3_500)))
        val i = istek(g, "Rengi ne?")
        assertEquals("resmin mesajı düştü, resim soruyla gider", listOf(b64("b.jpg")), resimler(i).map { it.second })
        assertTrue("Rengi ne?" in yazi(icerik(i).last()))
        val yok = istek(soru(1, "yok.jpg"), "Rengi ne?")
        assertTrue(yazi(icerik(yok).last()), "artık göremiyorsun" in yazi(icerik(yok).last()))
        assertTrue("göremiyorsun" !in istek(soru(1), "Rengi ne?").toString())
    }

    @Test fun uzun_yazismada_resim_bastan_okunmaz() {
        // Motor, önceki isteğin aynen duran başını yeniden okumaz; resim o başın içinde kalmalı.
        var g = (1..30).flatMap { soru(it) }
        var once = icerik(istek(g, "soru 31", "b.jpg"))
        assertEquals("eski yazışma resmi bekletmez: kişilik, bir soru, bir cevap, resim", 4, once.size)
        g = g + soru(31, "b.jpg")
        for (n in 32..33) {
            val simdi = icerik(istek(g, "soru $n"))
            assertEquals(once, simdi.take(once.size))
            once = simdi; g = g + soru(n)
        }
    }

    @Test fun dikkatli_bak_denmedikce_kucuk_resim_gider() = SahteSunucu("Kedi.", "Sarı.", "Miyav.", "Evet.").use { s ->
        val z = Zihin({ _, _ -> s.adres(true) }, resimOku = oku, kucukOku = { "kucuk-$it".toByteArray() })
        var g = emptyList<Mesaj>()
        for ((soz, resim) in listOf("Bu ne?" to "b.jpg", "Burada ne yazıyor?" to null, "Yanlış okudun, daha dikkatli bak" to null, "Toplam kaç?" to null)) {
            z.cevapla("", g, soz, null, { true }, resim) {}
            g = g + Mesaj(true, soz, resim = resim) + Mesaj(false, "Tamam.")
        }
        assertEquals("büyüğüne bir kez bakınca o kalır", listOf("kucuk-b.jpg", "kucuk-b.jpg", "b.jpg", "b.jpg"), s.gelen.map { i -> listOf("kucuk-b.jpg", "b.jpg").single { "base64," + b64(it) + "\"" in i } })
    }

    @Test fun yalniz_dikkatli_bakmasi_istenince_buyuk_resim() {
        fun buyuk(soz: String) = Zihin.ayrintili(emptyList(), soz, "b.jpg")
        for (s in listOf("Daha dikkatli bak", "Resme iyi bak", "Daha iyi bakar mısın?", "İyi bir bak", "İyice bak", "Yakından bak", "Tekrar oku", "Bir daha okur musun?", "Fişi ayrıntılı oku", "Yanlış okudun")) assertTrue(s, buyuk(s))
        for (s in listOf("Bu resmi iyi çizmişsin, bakalım", "Bu resmi iyi çizmişsin bakalım", "İyi bakalım, bu ne?", "İyi okumuşsun", "Yeniden merhaba, okulum burası", "Bu iyi bir bakkal mı?", "Dikkat çekici, bakkal nerede?")) assertTrue(s, !buyuk(s))
    }

    @Test fun soru_yazilirken_resme_bakilir() = SahteSunucu("x", "Kedi.").use { s ->
        var acik = 0
        val z = Zihin({ _, _ -> acik++; s.adres(true) }, resimOku = oku) { acik-- }
        val g = soru(1)
        z.onceden("", g, "b.jpg"); z.cevapla("", g, "Bu ne?", null, { true }, "b.jpg") {}
        assertEquals(0, acik)
        val (once, sonra) = s.gelen
        assertTrue(once, "\"max_tokens\":1," in once + "," && "\"stream\":false" in once)
        fun resmeKadar(x: String) = x.substringAfter("\"messages\"").substringBefore("Resme bak. ")
        assertEquals("aynı baş: motor resme bir daha bakmaz", resmeKadar(once), resmeKadar(sonra))
        Zihin({ _, _ -> throw MotorHatasi("Bellek yetmedi") }, resimOku = oku).onceden("", g, "b.jpg") // Susar.
    }

    @Test fun yazismanin_basi_her_sozde_kaymaz() {
        var g = emptyList<Mesaj>()
        var bas: Mesaj? = null
        var kaydi = 0
        for (n in 1..40) {
            val p = Zihin.pencere(g, 20, null, false, bas)
            if (n > 1) {
                if (p.first() !== bas) kaydi++
                assertTrue("$n: ${p.size}", p.size <= 16 && p.first().ben && p.last() === g.last() && p.size >= minOf(8, g.size))
            }
            bas = p.firstOrNull(); g = g + soru(n)
        }
        assertTrue("$kaydi", kaydi in 1..9)
        val uzun = g + soru(41) + Mesaj(true, "a".repeat(5_900)) + soru(42)
        assertEquals("sığmayan söz ve öncesi atılır", soru(42), Zihin.pencere(uzun, 200, null, false, bas))
    }

    @Test fun uzun_yazinin_cevirisi_kisaltilmaz() {
        fun enCok(s: String) = Zihin.istek("", emptyList(), s, null).let { it["max_tokens"]!!.jsonPrimitive.content.toInt() to ("Hepsini çevir" in it.toString()) }
        assertEquals(1_400 to true, enCok("Şunu Türkçeye çevir:\n" + "The cat sat on the mat. ".repeat(20))); assertEquals(350 to false, enCok("Cat ne demek, çevir"))
    }

    @Test fun gozleri_inmemis_tini_resim_sorusunda_soyler() = SahteSunucu("Bilmem.").use { s ->
        val z = Zihin({ _, _ -> s.adres(false) }, resimOku = oku)
        val h = runCatching { z.cevapla("", emptyList(), "Bu ne?", null, { true }, "b.jpg") {} }.exceptionOrNull()
        assertTrue("$h", h is ZihinHatasi && "gözlerimi" in h.message!!)
        val yok = runCatching { z.cevapla("", emptyList(), "Bu ne?", null, { true }, "yok.jpg") {} }.exceptionOrNull()
        assertTrue("$yok", yok is ZihinHatasi)
        assertEquals("Bilmem.", z.cevapla("", listOf(Mesaj(true, "Bu ne?", resim = "b.jpg"), Mesaj(false, "Kedi.")), "Rengi ne?", null, { true }) {})
        assertTrue("image_url" !in s.gelen.single())
    }

    @Test fun tarif_yazdirilir() = SahteSunucu(
        """{"main_subject":"orange cat","english_description":"An orange cat floating in space (near a red planet), [digital] art."}""",
        """{"main_subject":"","english_description":"A quiet lake: morning."}""",
        """{"main_subject":"cat","english_desc""", "Tabii, çiziyorum!", """{"main_subject":"cat","english_description":"  "}""",
    ).use { s ->
        val z = Zihin({ goz, _ -> assertTrue(!goz); s.adres(false) })
        val t = z.tarif("uzayda bir kedi çiz", null) { true }
        assertEquals(Tarif("orange cat", "An orange cat floating in space near a red planet , digital art."), t)
        assertEquals("(orange cat:1.3), An orange cat floating in space near a red planet , digital art.", t.cizim)
        val g = kotlinx.serialization.json.Json.parseToJsonElement(s.gelen[0]).jsonObject
        assertTrue("json_schema" in s.gelen[0] && "Turkish: uzayda bir kedi\n" in yazi(icerik(g).last()) && "Previous" !in yazi(icerik(g).last()))
        assertEquals("0", g["reasoning_budget_tokens"]!!.jsonPrimitive.content)
        assertEquals("A quiet lake morning.", z.tarif("sessiz olsun", Tarif("blue lake", "A lake.")) { true }.cizim)
        assertTrue("Previous picture: blue lake. A lake." in s.gelen[1] && "sessiz olsun" in s.gelen[1])
        assertTrue("Previous picture: A lake." in Zihin.tarifIstegi("sessiz olsun", Tarif("", "A lake.")).toString())
        assertTrue("Dictionary" !in s.gelen[0] && "Dictionary: kaz = goose." in Zihin.tarifIstegi("kazlar çiz", null).toString())
        repeat(3) { n -> assertTrue("$n", runCatching { z.tarif("kedi çiz", null) { true } }.exceptionOrNull() is ZihinHatasi) }
    }

    @Test fun olmayacak_sey_fircaya_soylenmez() = SahteSunucu(
        """{"main_subject":"Birthday cake, no candles","english_description":"A cake without any candles on a table. The room has no lights."}""",
        """{"main_subject":"snowman with no hat","english_description":"A snowman with no hat stands in the snow. Nobody is near."}""",
        """{"main_subject":"no cat","english_description":"A room."}""",
    ).use { s ->
        val z = Zihin({ _, _ -> s.adres(false) })
        fun t() = z.tarif("mumları kaldır", null) { true }
        assertEquals("fırça 'no candles'ı mum sanıyor", Tarif("Birthday cake", "A cake on a table. The room has no lights."), t())
        assertEquals(Tarif("snowman", "A snowman stands in the snow. Nobody is near."), t())
        assertEquals("A room.", t().cizim)
    }

    /** Sunucu yerine geçen küçük program: seçeneklerini yazar, /health'e "iyi" der. */
    private fun sahteMotor(klasor: File): File = File(klasor, "libllama-server.so").apply {
        writeText(
            """#!/usr/bin/env python3
import sys, os, json, http.server
open(sys.argv[0] + ".log", "a").write(" ".join(sys.argv[1:]) + "\n")
class S(http.server.BaseHTTPRequestHandler):
    def do_GET(self): self.send_response(200); self.end_headers()
    def log_message(self, *a): pass
    def do_POST(self):
        d = json.loads(self.rfile.read(int(self.headers["Content-Length"])))["filename"]
        yol = sys.argv[sys.argv.index("--slot-save-path") + 1] + d
        is_ = self.path.split("=")[1]
        open(sys.argv[0] + ".log", "a").write(is_ + "\n")
        if is_ == "save": open(yol, "w").write("okunan")
        elif open(yol).read() != "okunan": os._exit(1)
        self.send_response(200); self.end_headers()
if "oldur" in " ".join(sys.argv):
    os.kill(os.getpid(), 9)
http.server.HTTPServer(("127.0.0.1", int(sys.argv[sys.argv.index("--port") + 1])), S).serve_forever()
""",
        )
        setExecutable(true)
    }

    @Test fun motor_yalniz_gerekince_gozle_yeniden_acilir() {
        val k = File(ApplicationProvider.getApplicationContext<android.app.Application>().cacheDir, "motor").apply { mkdirs() }
        val p = sahteMotor(k)
        fun f(ad: String) = File(k, ad).apply { writeText("x") }
        val zihin = f("z.gguf"); val zihin2 = f("z2.gguf"); val goz = f("goz.gguf")
        val m = Motor(ApplicationProvider.getApplicationContext(), k, p, File(k, "gunluk"), 2)
        try {
            val a = m.ensureRunning(zihin)
            assertTrue(!a.goz)
            val b = m.ensureRunning(zihin, goz)
            assertTrue(b.goz); assertNotEquals(a, b)
            assertEquals("gözlü motor düz soruya da bakar", b, m.ensureRunning(zihin))
            assertEquals(b, m.ensureRunning(zihin, goz))
            assertTrue(!m.ensureRunning(zihin2).goz)
            val acilislar = File(p.path + ".log").readLines().filter { "--model" in it }
            assertEquals(listOf(false, true, false), acilislar.map { "--mmproj ${goz.path}" in it })
            val h = runCatching { m.ensureRunning(zihin, f("oldur.gguf")) }.exceptionOrNull()
            assertTrue("Android belleği geri aldıysa öyle denir: $h", h is MotorHatasi && "bellek" in h.message!!)
        } finally {
            m.stop()
        }
    }

    @Test fun geri_donulunce_motor_kapanmaz() {
        val k = File(ApplicationProvider.getApplicationContext<android.app.Application>().cacheDir, "motor2").apply { mkdirs() }
        val m = Motor(ApplicationProvider.getApplicationContext(), k, sahteMotor(k), File(k, "gunluk"), 2, gizliyken = 1)
        try {
            m.ensureRunning(File(k, "z.gguf").apply { writeText("x") }); m.done()
            m.arkaPlanda(); m.gorunur()
            Thread.sleep(2500)
            assertTrue("Tini yine ekranda: model bellekte kalır", m.running)
            m.arkaPlanda()
            val son = System.nanoTime() + 10_000_000_000
            while (m.running && System.nanoTime() < son) Thread.sleep(50)
            assertTrue("arkada kalınca kapanır", !m.running)
        } finally {
            m.stop()
        }
    }

    @Test fun motor_okudugunu_unutmaz() {
        val c = ApplicationProvider.getApplicationContext<android.app.Application>()
        val k = File(c.cacheDir, "motor3").apply { mkdirs() }
        val yuva = File(c.cacheDir, "yuva")
        val p = sahteMotor(k)
        val zihin = File(k, "z.gguf").apply { writeText("x") }
        fun isler() = File(p.path + ".log").readLines().map { if ("--model" in it) "ac" else it }.also { File(p.path + ".log").delete() }
        fun bekle(ne: String, oldu: () -> Boolean) { val son = System.nanoTime() + 10_000_000_000; while (!oldu()) { assertTrue(ne, System.nanoTime() < son); Thread.sleep(20) } }
        val m = Motor(c, k, p, File(k, "gunluk"), 2)
        try {
            m.ensureRunning(zihin); m.done()
            bekle("ilk okunan saklanır") { yuva.list().orEmpty().any { it.endsWith("-6.bin") } }
            m.ensureRunning(zihin); m.done(); m.stop()
            assertEquals(listOf("ac", "save", "save"), isler())
            m.ensureRunning(zihin)
            m.baskaIs(); m.done(); m.stop() // Çizim tarifi sohbetin yerine saklanmaz.
            assertEquals(listOf("ac", "restore", "save"), isler())
            m.ensureRunning(zihin); m.baskaIs(); m.done(); m.ensureRunning(zihin); m.done(); m.stop()
            assertEquals("tariften sonra sohbet geri gelir", listOf("ac", "restore", "save", "restore", "save"), isler())
            yuva.listFiles()!!.single().writeText("bozuk!")
            assertTrue("bozuk dosya motoru düşürse de Tini açılır", m.ensureRunning(zihin).baseUrl.isNotEmpty() && m.running)
            m.done(); m.stop()
            assertEquals(listOf("ac", "restore", "ac"), isler().take(3))
            yuva.listFiles()!!.single().writeText("yarı"); m.ensureRunning(zihin); m.done(); m.stop()
            assertEquals("kısa kalmış dosya hiç verilmez", "ac", isler().let { it[0].also { _ -> assertTrue("restore" !in it) } })
            m.ensureRunning(zihin); m.done(); m.unut()
            bekle("silinen sohbet dosyada da kalmaz") { yuva.list()!!.isEmpty() }
            m.stop()
            assertEquals(0, yuva.list()!!.size)
        } finally {
            m.stop()
        }
    }

    @Test fun yazarken_yazisma_okunur() = SahteSunucu("x", "Mavi.").use { s ->
        val z = Zihin({ _, _ -> s.adres(false) })
        val g = soru(1)
        z.onceden("", g, null); z.cevapla("", g, "En sevdiğin renk?", null, { true }) {}
        val (once, sonra) = s.gelen
        fun soruyaKadar(x: String) = x.substringAfter("\"messages\"").substringBeforeLast("{\"role\":\"user\"")
        assertEquals(soruyaKadar(once), soruyaKadar(sonra))
        assertTrue("soru 1" in once)
    }
}
