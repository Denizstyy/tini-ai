package com.tini.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import kotlin.math.roundToInt

data class Bulunan(val baslik: String, val ozet: String, val adres: String)

/** Arama DuckDuckGo'ya, hava durumu Open-Meteo'ya gider; başka hiçbir yere istek atılmaz. */
class Internet(
    private val aramaAdresi: String = "https://html.duckduckgo.com/html/",
    private val yerAdresi: String = "https://geocoding-api.open-meteo.com/v1/search",
    private val havaAdresi: String = "https://api.open-meteo.com/v1/forecast",
) {
    fun ara(sorgu: String): List<Bulunan> = sonuclar(indir(aramaAdresi, "q=${kod(sorgu)}&kl=tr-tr"))

    /** Hava durumu cümlesi; şehir bulunamazsa null. [yarin]: yarının tahmini. */
    fun hava(sehir: String, yarin: Boolean): Pair<String, String>? {
        val yer = (json("$yerAdresi?name=${kod(sehir)}&count=1&language=tr")["results"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return null
        val ad = yer.yazi("name") ?: sehir
        val v = json(
            "$havaAdresi?latitude=${yer.yazi("latitude")}&longitude=${yer.yazi("longitude")}" +
                "&current=temperature_2m,weather_code&timezone=auto&forecast_days=2" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max",
        )
        val simdi = v["current"]!!.jsonObject
        val gun = v["daily"]!!.jsonObject
        val i = if (yarin) 1 else 0
        fun sayi(ad2: String) = (gun[ad2] as? JsonArray)?.getOrNull(i)?.jsonPrimitive?.doubleOrNull?.roundToInt()
        val b = StringBuilder()
        if (yarin) {
            b.append("$ad için yarın: ${HAVA[sayi("weather_code")] ?: "değişken"}, ")
        } else {
            val derece = simdi["temperature_2m"]?.jsonPrimitive?.doubleOrNull?.roundToInt() ?: throw IOException("hava yok")
            b.append("$ad şu an $derece derece, ${HAVA[simdi["weather_code"]?.jsonPrimitive?.intOrNull] ?: "değişken"}. Bugün ")
        }
        b.append("en yüksek ${sayi("temperature_2m_max")}, en düşük ${sayi("temperature_2m_min")} derece")
        sayi("precipitation_probability_max")?.let { b.append(", yağış ihtimali yüzde $it") }
        return ad to b.append(".").toString()
    }

    private fun json(adres: String): JsonObject = Json.parseToJsonElement(indir(adres, null)).jsonObject
    private fun JsonObject.yazi(ad: String): String? = (this[ad] as? JsonElement)?.jsonPrimitive?.contentOrNull
    private fun kod(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun indir(adres: String, govde: String?): String {
        val c = URL(adres).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8_000
            c.readTimeout = 12_000
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android 14; Mobile; rv:140.0) Gecko/140.0 Firefox/140.0")
            c.setRequestProperty("Accept-Language", "tr,en;q=0.6")
            if (govde != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                c.outputStream.use { it.write(govde.toByteArray()) }
            }
            if (c.responseCode != 200) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.use { g ->
                val cikan = java.io.ByteArrayOutputStream()
                val t = ByteArray(16_384)
                while (cikan.size() < EN_COK) {
                    val n = g.read(t)
                    if (n < 0) break
                    cikan.write(t, 0, n)
                }
                cikan.toString("UTF-8")
            }
        } finally {
            c.disconnect()
        }
    }

    companion object {
        private const val EN_COK = 2_000_000
        private val SONUC = Regex("class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>(.*?)(?=class=\"result__a\"|$)", RegexOption.DOT_MATCHES_ALL)
        private val OZET = Regex("class=\"result__snippet\"[^>]*>(.*?)</a>", RegexOption.DOT_MATCHES_ALL)

        internal fun sonuclar(sayfa: String): List<Bulunan> = SONUC.findAll(sayfa).mapNotNull { m ->
            val ham = coz(m.groupValues[1])
            val adres = Regex("[?&]uddg=([^&]+)").find(ham)?.let { URLDecoder.decode(it.groupValues[1], "UTF-8") } ?: ham
            if ("duckduckgo.com/y.js" in adres) null // reklam
            else Bulunan(metne(m.groupValues[2]), OZET.find(m.groupValues[3])?.let { metne(it.groupValues[1]) }.orEmpty(), adres)
        }.take(5).toList()

        private fun metne(h: String) = coz(h.replace(Regex("<[^>]+>"), "")).replace(Regex("\\s+"), " ").trim()

        private fun coz(s: String): String = s
            .replace(Regex("&#x([0-9a-fA-F]{1,5});")) { String(Character.toChars(it.groupValues[1].toInt(16))) }
            .replace(Regex("&#(\\d{1,6});")) { String(Character.toChars(it.groupValues[1].toInt().coerceAtMost(0x10FFFF))) }
            .replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ").replace("&amp;", "&")

        private val HAVA = mapOf(
            0 to "açık", 1 to "çoğunlukla açık", 2 to "parçalı bulutlu", 3 to "kapalı", 45 to "sisli", 48 to "sisli",
            51 to "hafif çiseli", 53 to "çiseli", 55 to "yoğun çiseli", 61 to "hafif yağmurlu", 63 to "yağmurlu",
            65 to "kuvvetli yağmurlu", 71 to "hafif karlı", 73 to "karlı", 75 to "yoğun karlı", 80 to "sağanak yağışlı",
            81 to "sağanak yağışlı", 82 to "kuvvetli sağanak", 85 to "kar sağanaklı", 86 to "kar sağanaklı",
            95 to "gök gürültülü fırtına", 96 to "dolulu fırtına", 99 to "dolulu fırtına",
        )
    }
}
