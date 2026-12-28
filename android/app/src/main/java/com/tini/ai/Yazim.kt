package com.tini.ai

/**
 * Hızlı yazılmış sözü ellerin anlayacağı hâle getirir: "yarn 7 de uyandr", "saat kaaaç", "knk hava nasl".
 * Yalnız listedeki sözcüklerin ünlüsü düşmüş ya da iki harfi yer değiştirmiş hâlleri düzelir; kısaltmalar ayrıca yazılıdır.
 * Zihne giden, not alınan ve mesaja yazılan metne dokunulmaz.
 */
internal object Yazim {
    fun duzelt(soz: String): String {
        val l = soz.split(' ').filter { it.isNotEmpty() }
        val bas = if (l.size > 1) l.takeWhile { cekirdek(it) in SESLENME }.size.coerceAtMost(l.size - 1) else 0
        var son = l.size
        while (son - bas > 2 && cekirdek(l[son - 1]) in SONDA || son - bas > 1 && cekirdek(l[son - 1]) in SESLENME - "ya") son--
        val kalan = l.subList(bas, son)
        val duz = kalan.mapIndexed { i, s ->
            // "Mat 85", "mat ödevi" derstir; "şah mat", "mat boya" değildir.
            DERS[sade(s)]?.takeIf { kalan.getOrNull(i + 1)?.let { n -> n[0].isDigit() || DERSLE.containsMatchIn(sade(n)) } == true } ?: sozcuk(s)
        }
        return if (duz == l) soz else duz.joinToString(" ") + if (son < l.size && soz.trim().endsWith("?")) "?" else ""
    }

    private fun cekirdek(s: String) = sade(s).trim()

    private fun sozcuk(s: String): String {
        val govde = s.trimEnd('.', ',', '!', '?', ':')
        if (govde.isEmpty() || govde.any { it.isDigit() || it == '.' || it == '/' } || ROMA.matches(govde) || govde == "Dakka" || govde == "www") return s // Dakka bir başkenttir.
        val son = s.substring(govde.length)
        // "Kaaaç", "saaat": üç kez aynı harf Türkçede yoktur.
        val kisa = if (SAAT.matches(govde)) "saat" else UZAYAN.replace(govde, "$1")
        val t = sade(kisa)
        return (KISALTMA[t] ?: BOZUK[t] ?: if (kisa != govde) kisa else return s) + son
    }

    private val UZAYAN = kotlin.text.Regex("(\\p{L})\\1{2,}")
    private val SAAT = kotlin.text.Regex("(?i)sa{3,}t")
    private val ROMA = kotlin.text.Regex("[IVXLCDM]+")
    private val DERS = mapOf("mat" to "matematik", "ing" to "ingilizce", "edb" to "edebiyat", "fiz" to "fizik", "biyo" to "biyoloji", "cog" to "coğrafya")
    private val DERSLE = kotlin.text.Regex("^(?:odev|sinav|ders|not|yazili|soru|proje|testi|kitab|calis)")
    private val SESLENME = setOf("knk", "kanka", "kanks", "abi", "aga", "bro", "lan", "ya", "yaa", "yav", "ee", "eee")
    private val SONDA = setOf("oglum", "knk", "kanka", "kanks", "abi", "aga", "bro", "reis", "la", "lan", "ya", "yaa", "yav", "be", "acaba")

    private val KISALTMA = mapOf(
        "zmn" to "zaman", "nzmn" to "ne zaman", "tmm" to "tamam", "tm" to "tamam", "eyw" to "eyvallah", "eyv" to "eyvallah", "tsk" to "teşekkürler", "tskler" to "teşekkürler", "tesekkurr" to "teşekkürler", "nolur" to "ne olur",
        "napiyon" to "ne yapıyorsun", "napiyosun" to "ne yapıyorsun", "naapiyon" to "ne yapıyorsun", "naptin" to "ne yaptın", "napcam" to "ne yapacağım", "naapcam" to "ne yapacağım", "napicam" to "ne yapacağım", "napsam" to "ne yapsam", "nerde" to "nerede", "nerdesin" to "neredesin",
        "olcak" to "olacak", "yagcak" to "yağacak", "gelcek" to "gelecek", "bitcek" to "bitecek", "calcak" to "çalacak", "baslicak" to "başlayacak", "dk" to "dakika", "dkk" to "dakika", "sn" to "saniye", "gnydn" to "günaydın", "gunaydn" to "günaydın",
        "cografa" to "coğrafya", "bugn" to "bugün", "yarn" to "yarın", "kc" to "kaç", "sli" to "salı", "prsmbe" to "perşembe", "crsmba" to "çarşamba", "uyandr" to "uyandır", "hatrlat" to "hatırlat",
        "cozdm" to "çözdüm", "aldm" to "aldım", "yaptm" to "yaptım", "okudm" to "okudum", "calistm" to "çalıştım", "hva" to "hava", "kurr" to "kur",
    )

    private val SOZCUK = listOf(
        "yarın", "bugün", "nasıl", "zaman", "alarm", "dakika", "sonra", "hatırlat", "uyandır", "matematik", "fizik", "kimya", "biyoloji", "tarih", "coğrafya", "edebiyat", "türkçe", "ingilizce", "felsefe", "sınav", "sınavı", "sınavım", "ödev", "ödevi", "ödevim", "dolar", "feneri",
        "müzik", "günaydın", "teşekkür", "merhaba", "nasılsın", "pazartesi", "çarşamba", "perşembe", "cumartesi", "akşam", "sabah", "listeye", "çözdüm", "çalıştım", "okudum", "ortalamam", "programım", "programı", "hangi",
    )
    /** Bozulunca başka bir Türkçe sözcük olan hâller düzeltilmez. */
    private val GERCEK = setOf("kiyma", "dakik", "fener", "program", "programmi", "sinavmi", "sonar", "okudmu", "calistmi", "cozdmu", "ortalamma", "sabha", "tarhi", "aksma")

    private val BOZUK: Map<String, String> by lazy {
        val duzgun = SOZCUK.map(::sade).toSet()
        buildMap {
            for (a in SOZCUK) {
                val s = sade(a)
                for (i in 1 until s.length) {
                    if (s[i] in "aeiou" && s.length >= 5) ekle(s.removeRange(i, i + 1), a, duzgun)
                    if (i < s.length - 1 && s[i] != s[i + 1]) ekle(s.substring(0, i) + s[i + 1] + s[i] + s.substring(i + 2), a, duzgun)
                }
            }
        }
    }

    private fun MutableMap<String, String>.ekle(bozuk: String, dogru: String, duzgun: Set<String>) {
        if (bozuk.length >= 4 && bozuk !in duzgun && bozuk !in GERCEK) putIfAbsent(bozuk, dogru)
    }
}
