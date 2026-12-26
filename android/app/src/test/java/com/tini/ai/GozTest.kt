package com.tini.ai

import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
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
import java.net.InetSocketAddress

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
        assertTrue(yazi(icerik(i)[3]).endsWith("Bu ne?") && "uydurma" in yazi(icerik(i)[3]))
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
        assertTrue("resim yer kaplar, geçmiş kısalır", harf(istek(uzun, "Bu ne?", "b.jpg")) < 3_500 && harf(istek(uzun, "Bu ne?")) > 4_500)
    }

    /** Sahte zihin: gelen istekleri saklar, sıradaki cevabı akıtır. */
    private class SahteSunucu(vararg cevaplar: String) : AutoCloseable {
        val gelen = java.util.Collections.synchronizedList(ArrayList<String>())
        private val sira = java.util.concurrent.LinkedBlockingQueue(cevaplar.toList())
        private val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v1/chat/completions") { x ->
                gelen += x.requestBody.readBytes().decodeToString()
                val c = sira.poll() ?: "?"
                x.sendResponseHeaders(200, 0)
                x.responseBody.use { y ->
                    for (p in c.chunked(7)) y.write("data: {\"choices\":[{\"delta\":{\"content\":${kotlinx.serialization.json.JsonPrimitive(p)}}}]}\n\n".toByteArray())
                    y.write("data: [DONE]\n\n".toByteArray())
                }
            }
            start()
        }
        fun adres(goz: Boolean) = MotorAdresi("http://127.0.0.1:${s.address.port}", "x", "gemma", goz)
        override fun close() = s.stop(0)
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
        assertTrue("json_schema" in s.gelen[0] && "uzayda bir kedi çiz" in s.gelen[0] && "Previous" !in yazi(icerik(g).last()))
        assertEquals("0", g["reasoning_budget_tokens"]!!.jsonPrimitive.content)
        assertEquals("A quiet lake morning.", z.tarif("sessiz olsun", "A lake.") { true }.cizim)
        assertTrue("A lake." in s.gelen[1] && "sessiz olsun" in s.gelen[1])
        assertTrue("Dictionary" !in s.gelen[0] && "Dictionary: kaz = goose." in Zihin.tarifIstegi("kazlar çiz", null).toString())
        repeat(3) { n -> assertTrue("$n", runCatching { z.tarif("kedi çiz", null) { true } }.exceptionOrNull() is ZihinHatasi) }
    }

    /** Sunucu yerine geçen küçük program: seçeneklerini yazar, /health'e "iyi" der. */
    private fun sahteMotor(klasor: File): File = File(klasor, "libllama-server.so").apply {
        writeText(
            """#!/usr/bin/env python3
import sys, http.server
open(sys.argv[0] + ".log", "a").write(" ".join(sys.argv[1:]) + "\n")
class S(http.server.BaseHTTPRequestHandler):
    def do_GET(self): self.send_response(200); self.end_headers()
    def log_message(self, *a): pass
if "oldur" in " ".join(sys.argv):
    import os; os.kill(os.getpid(), 9)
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
            val acilislar = File(p.path + ".log").readLines()
            assertEquals(listOf(false, true, false), acilislar.map { "--mmproj ${goz.path}" in it })
            val h = runCatching { m.ensureRunning(zihin, f("oldur.gguf")) }.exceptionOrNull()
            assertTrue("Android belleği geri aldıysa öyle denir: $h", h is MotorHatasi && "bellek" in h.message!!)
        } finally {
            m.stop()
        }
    }
}
