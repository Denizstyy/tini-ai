package com.tini.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Bağlantı var ama sorulan yer cevap vermedi. */
class SunucuHatasi(val kod: Int) : IOException("HTTP $kod")

data class Bulunan(val baslik: String, val ozet: String, val adres: String)

/** Arama DuckDuckGo'ya, hava durumu Open-Meteo'ya, kur Frankfurter'a (Avrupa Merkez Bankası), bilgi soruları Vikipedi'ye gider. */
class Internet(
    private val aramaAdresi: String = "https://html.duckduckgo.com/html/",
    private val yerAdresi: String = "https://geocoding-api.open-meteo.com/v1/search",
    private val havaAdresi: String = "https://api.open-meteo.com/v1/forecast",
    private val kurAdresi: String = "https://api.frankfurter.dev/v1/latest",
    private val vikiAdresi: String = "https://tr.wikipedia.org/w/api.php",
    private val surumAdresi: String = "https://raw.githubusercontent.com/Denizstyy/tini-ai/main/apk/surum.json",
) {
    fun ara(sorgu: String): List<Bulunan> = sonuclar(indir(aramaAdresi, "q=${kod(sorgu)}&kl=tr-tr"))

    /** Hava durumu cümlesi; şehir bulunamazsa null. [gun]: kaç gün sonrası (0-7). [yagis]: "yağacak mı" diye soruldu. */
    fun hava(sehir: String, gun: Int = 0, yagis: Boolean = false, ruzgar: Boolean = false): Pair<String, String>? {
        val yer = (json("$yerAdresi?name=${kod(sehir)}&count=1&language=tr")["results"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return null
        val ad = yer.yazi("name") ?: sehir
        val v = json(
            "$havaAdresi?latitude=${yer.yazi("latitude")}&longitude=${yer.yazi("longitude")}" +
                "&current=temperature_2m,weather_code&timezone=auto&forecast_days=8" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max",
        )
        val simdi = v["current"]!!.jsonObject
        val gunler = v["daily"]!!.jsonObject
        fun sayi(ad2: String) = (gunler[ad2] as? JsonArray)?.getOrNull(gun)?.jsonPrimitive?.doubleOrNull?.roundToInt()
        val kodu = sayi("weather_code")
        val ihtimal = sayi("precipitation_probability_max")
        val gunAdi = if (gun < 2) "yarın" else LocalDate.now().plusDays(gun.toLong()).format(DateTimeFormatter.ofPattern("EEEE", TR)).lowercase(TR) + " günü"
        val b = StringBuilder()
        if (yagis) b.append(if ((ihtimal ?: 0) >= 60 || ihtimal == null && (kodu ?: 0) >= 51) "Evet, bekleniyor. " else if ((ihtimal ?: 0) >= 30) "Belki. " else "Pek beklenmiyor. ")
        if (gun > 0) {
            b.append("$ad için $gunAdi: ${HAVA[kodu] ?: "değişken"}, ")
        } else {
            val derece = simdi["temperature_2m"]?.jsonPrimitive?.doubleOrNull?.roundToInt() ?: throw IOException("hava yok")
            b.append("$ad şu an $derece derece, ${HAVA[simdi["weather_code"]?.jsonPrimitive?.intOrNull] ?: "değişken"}. Bugün ")
        }
        b.append("en yüksek ${sayi("temperature_2m_max")}, en düşük ${sayi("temperature_2m_min")} derece")
        ihtimal?.let { b.append(", yağış ihtimali yüzde $it") }
        sayi("wind_speed_10m_max")?.let { if (ruzgar || it >= 40) b.append(", rüzgâr en çok saatte $it kilometre${if (it >= 60) ", çok kuvvetli" else if (it >= 40) ", kuvvetli" else if (it < 20) ", hafif" else ""}") }
        return ad to b.append(".").toString()
    }

    /** Güneşin doğuş ve batış saati, "08:24" gibi; şehir bulunamazsa null. */
    fun gunes(sehir: String, gun: Int): Pair<String, String>? {
        val yer = (json("$yerAdresi?name=${kod(sehir)}&count=1&language=tr")["results"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return null
        val v = json("$havaAdresi?latitude=${yer.yazi("latitude")}&longitude=${yer.yazi("longitude")}&daily=sunrise,sunset&timezone=auto&forecast_days=2")["daily"]!!.jsonObject
        fun saat(ad: String) = (v[ad] as JsonArray)[gun].jsonPrimitive.content.substringAfter('T').take(5)
        return saat("sunrise") to saat("sunset")
    }

    /** Depodaki son sürüm: numarası, adı ve APK'nın adresi. Yalnızca kullanıcı "güncelleme var mı" diye bakınca. */
    fun sonSurum(): Triple<Int, String, String> {
        val v = json(surumAdresi)
        return Triple(v["kod"]!!.jsonPrimitive.intOrNull ?: throw IOException("sürüm yok"), v.yazi("ad").orEmpty(), v.yazi("adres").orEmpty())
    }

    /** Bir birimin kaç lira ettiği ve kurun günü. */
    fun kur(para: String): Pair<Double, LocalDate> {
        val v = json("$kurAdresi?base=$para&symbols=TRY")
        val lira = v["rates"]!!.jsonObject["TRY"]!!.jsonPrimitive.doubleOrNull ?: throw IOException("kur yok")
        return lira to LocalDate.parse(v.yazi("date"))
    }

    /** Türkçe Vikipedi'de en uygun maddelerin ilk cümleleri. */
    fun vikipedi(sorgu: String): List<Bulunan> {
        val v = json(
            "$vikiAdresi?action=query&format=json&formatversion=2&generator=search&gsrsearch=${kod(sorgu)}&gsrlimit=2" +
                "&prop=extracts&exintro=1&explaintext=1&exsentences=3&exlimit=2",
        )
        val sayfalar = (v["query"] as? JsonObject)?.get("pages") as? JsonArray ?: return emptyList()
        return sayfalar.map { it.jsonObject }.sortedBy { it["index"]?.jsonPrimitive?.intOrNull ?: 9 }.mapNotNull { s ->
            val ozet = s.yazi("extract")?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (ozet.length < 20) null else Bulunan(s.yazi("title").orEmpty(), ozet, "")
        }
    }

    private fun json(adres: String): JsonObject = Json.parseToJsonElement(indir(adres, null)).jsonObject
    private fun JsonObject.yazi(ad: String): String? = this[ad]?.jsonPrimitive?.contentOrNull
    private fun kod(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun indir(adres: String, govde: String?): String {
        val c = URL(adres).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 6_000
            c.readTimeout = 12_000
            c.setRequestProperty("User-Agent", if (adres.startsWith(aramaAdresi)) "Mozilla/5.0 (Android 14; Mobile; rv:140.0) Gecko/140.0 Firefox/140.0" else "TiniAI/1.1 (Android)")
            c.setRequestProperty("Accept-Language", "tr,en;q=0.6")
            if (govde != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                c.outputStream.use { it.write(govde.toByteArray()) }
            }
            if (c.responseCode != 200) throw SunucuHatasi(c.responseCode)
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
            51 to "hafif çiseli", 53 to "çiseli", 55 to "yoğun çiseli", 56 to "dondurucu çiseli", 57 to "dondurucu çiseli", 61 to "hafif yağmurlu", 63 to "yağmurlu",
            65 to "kuvvetli yağmurlu", 66 to "dondurucu yağmurlu", 67 to "dondurucu yağmurlu", 71 to "hafif karlı", 73 to "karlı", 75 to "yoğun karlı", 77 to "kar taneli", 80 to "sağanak yağışlı",
            81 to "sağanak yağışlı", 82 to "kuvvetli sağanak", 85 to "kar sağanaklı", 86 to "kar sağanaklı",
            95 to "gök gürültülü fırtına", 96 to "dolulu fırtına", 99 to "dolulu fırtına",
        )
    }
}
