package com.tini.ai

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import java.util.Locale

val TR: Locale = Locale.forLanguageTag("tr")

private val BINLIK = kotlin.text.Regex("(?<![\\d.,/:])([1-9]\\d{0,2})((?:\\.\\d{3})+)(?![\\d/:]|[.]\\d)")

/** "1.250.000" → "1250000": noktayla ayrılan binlikler ondalık sanılmasın. */
fun binlik(s: String): String = if ('.' !in s) s else BINLIK.replace(s) { it.value.replace(".", "") }

private val YALNIZ_ISLEM = kotlin.text.Regex("\\s*(?:(?:[Pp]eki|[Şş]imdi|[Tt]ini|[Bb]ana|[Bb]ir de)[ ,]+)?\\(*-?\\d[\\d.,+\\-−–*/xX×÷:()\\s]*(?:\\s*(?:kaç|kaçtır|kaç eder|eder|nedir|sonucu|hesapla|=|\\?))*\\s*")

/** "15 - 3": boşluk arasındaki çizgi, yalnız işlem yazılmışsa eksidir; [sade] onu noktalama sanıp atardı. "12 : 4" de bölmedir. */
fun islemYazisi(s: String): String =
    if (s.length > 80 || s.none { it in "-−–:" } || !YALNIZ_ISLEM.matches(s)) s
    else s.replace(kotlin.text.Regex("\\s*[-−–]\\s*"), "-").replace(kotlin.text.Regex("(?<=[\\d)])\\s+:\\s+(?=[\\d(])"), "/")

/** Türkçe harfleri ve noktalamayı sadeleştirir: "Kamerayı AÇ!" -> "kamerayi ac". Sayı işaretleri kalır. */
fun sade(s: String): String {
    val b = StringBuilder(s.length)
    for (c in s.lowercase(TR)) {
        b.append(
            when (c) {
                'ç' -> 'c'; 'ğ' -> 'g'; 'ı' -> 'i'; 'ö' -> 'o'; 'ş' -> 's'; 'ü', 'û' -> 'u'; 'â' -> 'a'; 'î' -> 'i'
                '×' -> '*'; '÷' -> '/'
                in 'a'..'z', in '0'..'9', '.', ',', ':', '%', '+', '*', '/', '-', '(', ')' -> c
                else -> ' '
            },
        )
    }
    // Cümle sonundaki nokta ve virgül sözün parçası değildir; 7.30 ve 0,5 içindekiler kalır.
    return b.toString().replace(Regex("[.,:-]+(?=\\s|$)|(?<=\\s|^)[.,:]+"), " ").replace(Regex("\\s+"), " ").trim()
}

/** "altinin" -> altinin, altin, alti: iyelik eki nerede başlıyor, sözden belli olmaz; bilinen hangisiyse odur. */
internal fun iyeliksiz(s: String): List<String> = listOf(s) + listOf("in", "un", "nin", "nun").flatMap { ek -> listOf(" $ek", ek).filter { s.endsWith(it) && s.length > it.length + 1 }.map { s.dropLast(it.length) } }
    .flatMap { k -> listOfNotNull(k, mapOf('b' to "p", 'g' to "k", 'd' to "t")[k.last()]?.let { k.dropLast(1) + it }) } // kitab-ın, ekmeğ-in

private val ISARET = mapOf(
    "times" to "×", "cdot" to "·", "div" to "÷", "pm" to "±", "mp" to "∓", "pi" to "π", "alpha" to "α", "beta" to "β", "gamma" to "γ", "theta" to "θ", "lambda" to "λ", "mu" to "μ", "omega" to "ω", "Omega" to "Ω", "Delta" to "Δ", "delta" to "δ", "sigma" to "σ", "rho" to "ρ",
    "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "neq" to "≠", "ne" to "≠", "approx" to "≈", "infty" to "∞", "rightarrow" to "→", "to" to "→", "Rightarrow" to "⇒", "implies" to "⇒", "degree" to "°", "circ" to "°", "angle" to "∠", "triangle" to "△",
    "in" to "∈", "cup" to "∪", "cap" to "∩", "subset" to "⊂", "emptyset" to "∅", "sum" to "∑", "int" to "∫", "ldots" to "…", "dots" to "…", "cdots" to "…", "quad" to " ", "qquad" to " ", "left" to "", "right" to "", "displaystyle" to "", "sin" to "sin", "cos" to "cos", "tan" to "tan", "cot" to "cot", "log" to "log", "ln" to "ln",
)
private const val US = "⁰¹²³⁴⁵⁶⁷⁸⁹"
private const val ALT = "₀₁₂₃₄₅₆₇₈₉"

/** Zihnin arada yazdığı LaTeX ("$\\frac{1}{2}$") düz yazıya döner: "1/2". Başka metne dokunmaz. */
fun formulsuz(metin: String): String {
    if ('\\' !in metin && !Regex("\\$[^$\\n]*[\\^_=][^$\\n]*\\$").containsMatchIn(metin)) return metin
    var s = metin.replace(Regex("\\\\[\\[\\]()]"), "").replace("\\,", " ").replace("\\;", " ").replace("\\ ", " ").replace("\\%", "%").replace("\\{", "{").replace("\\}", "}")
    s = s.replace(Regex("\\$\\$?([^$]*?(?:[\\^_=\\\\]|^\\s*[\\w+*/ ().-]+\\s*$)[^$]*?)\\$\\$?"), "$1").replace(Regex("\\$([\\w ]{1,12})\\$"), "$1")
    fun par(x: String) = x.trim().let { if (Regex("[\\p{L}\\p{N}.,√π²³]+").matches(it)) it else "($it)" }
    // İçten dışa: iç içe kesirler de açılır.
    for (i in 0..5) {
        val once = s
        s = Regex("\\\\(?:text|mathrm|mathbf|textbf|mathit|operatorname|boxed|overline|vec)\\{([^{}]*)\\}").replace(s) { it.groupValues[1] }
        s = Regex("\\\\[dt]?frac\\{([^{}]*)\\}\\s*\\{([^{}]*)\\}").replace(s) { "${par(it.groupValues[1])}/${par(it.groupValues[2])}" }
        s = Regex("\\\\sqrt(?:\\[(\\d)\\])?\\{([^{}]*)\\}").replace(s) { (it.groupValues[1].toIntOrNull()?.let { k -> "${US[k]}" } ?: "") + "√" + par(it.groupValues[2]) }
        s = Regex("\\^(?:\\{([^{}\\\\]*)\\}|(\\d|\\w))").replace(s) { m -> (m.groupValues[1] + m.groupValues[2]).let { u -> if (Regex("-?\\d+").matches(u)) u.map { if (it == '-') '⁻' else US[it - '0'] }.joinToString("") else "^${par(u)}" } }
        s = Regex("_(?:\\{([^{}\\\\]*)\\}|(\\d))").replace(s) { m -> (m.groupValues[1] + m.groupValues[2]).let { u -> if (Regex("\\d+").matches(u)) u.map { ALT[it - '0'] }.joinToString("") else u } }
        s = Regex("\\\\([A-Za-z]+)(?![A-Za-z{])").replace(s) { ISARET[it.groupValues[1]] ?: it.value }
        if (s == once) break
    }
    return s.replace("^°", "°").replace("^{°}", "°")
}

/** Cevabın bir parçası; [kod] ise üç tırnak arasındaki program. */
data class Parca(val metin: String, val kod: Boolean, val tablo: List<List<String>>? = null)

/** Yazıyı ve kodu ayırır. Akarken kapanmamış kod da koddur. */
fun parcala(metin: String): List<Parca> {
    if ("```" !in metin) return tablolu(metin)
    return metin.split("```").mapIndexed { i, s ->
        // İlk satır yalnız dilin adıysa ("python") koda girmez.
        if (i % 2 == 1) listOf(Parca(s.replace(Regex("^[ \\t]*[\\w+#.-]*[ \\t]*(?:\\r?\\n|$)"), "").trimEnd(), true)) else tablolu(s.trim('\n', '\r', ' '))
    }.flatten().filter { it.metin.isNotEmpty() }
}

private val CIZGI = Regex("\\s*\\|?\\s*:?-{2,}:?\\s*(?:\\|\\s*:?-{2,}:?\\s*)*\\|?\\s*")

/** Markdown tablosunu yazıdan ayırır: başlık satırı, altında "|---|---|". Akarken yarım kalan son satır da görünür. */
private fun tablolu(metin: String): List<Parca> {
    if ('|' !in metin) return listOf(Parca(metin, false))
    val satir = metin.split('\n')
    val cikan = ArrayList<Parca>()
    val yazi = ArrayList<String>()
    fun bosalt() { yazi.joinToString("\n").trim('\n', '\r', ' ').let { if (it.isNotEmpty()) cikan += Parca(it, false) }; yazi.clear() }
    fun hucre(s: String) = s.trim().removePrefix("|").removeSuffix("|").split('|').map { bicimli(it.trim()).text }
    var i = 0
    while (i < satir.size) {
        if ('|' in satir[i] && i + 1 < satir.size && '|' in satir[i + 1] && CIZGI.matches(satir[i + 1])) {
            val bas = hucre(satir[i])
            val govde = satir.drop(i + 2).takeWhile { '|' in it }
            bosalt()
            // Eksik hücre boş kalır, fazlası son sütuna eklenir; satırlar aynı boyda olur.
            val l = listOf(bas) + govde.map(::hucre).map { h -> if (h.size > bas.size) h.take(bas.size - 1) + h.drop(bas.size - 1).joinToString(" ") else h + List(bas.size - h.size) { "" } }
            cikan += Parca(l.joinToString("\n") { it.joinToString("\t") }, false, l)
            i += 2 + govde.size
        } else yazi += satir[i++]
    }
    bosalt()
    return cikan
}

/** Panoya giden yazı: işaretler gider, kod olduğu gibi kalır. */
fun kopyalik(metin: String): String = parcala(metin).joinToString("\n\n") { if (it.kod || it.tablo != null) it.metin else bicimli(it.metin).text }

/** Sesli okunacak yazı: emoji, kod ve işaretler çıkar. */
fun okunur(metin: String): String = formulsuz(metin)
    .replace(Regex("(?<=[\\p{N}\\p{L})])\\s*[×·]\\s*(?=[\\p{N}\\p{L}(√])|(?<=\\d) ?\\* ?(?=\\d)"), " çarpı ").replace(Regex("\\s*÷\\s*"), " bölü ").replace(Regex("(?<=\\d)/(?=\\d{1,3}(?!\\d|/))(?<!/\\d{1,2}/)"), " bölü ")
    .replace("√", " karekök ").replace("²", " kare ").replace("³", " küp ").replace("π", "pi").replace("≈", " yaklaşık ").replace(Regex("₍|₎"), "")
    .replace(Regex("```.*?```", RegexOption.DOT_MATCHES_ALL), " ").replace(Regex("(?m)^\\s*\\|.*$"), " ")
    .replace(Regex("[^\\p{L}\\p{M}\\p{N}\\s.,;:!?'’\"()%+=/°-]"), " ")
    .replace(Regex("\\s+"), " ").replace(Regex(" (?=[.,;:!?])"), "").trim()
    .ifEmpty { if (parcala(metin).any { it.tablo != null }) "Tabloyu ekrana yazdım." else "" }

/** Ekranda görünecek cevap: zihnin yıldızları koyu yazıya, madde işaretine ve başlığa döner. */
fun bicimli(ham0: String): AnnotatedString = buildAnnotatedString {
    val metin = formulsuz(ham0)
    val koyu = SpanStyle(fontWeight = FontWeight.Bold)
    metin.split('\n').forEachIndexed { i, ham ->
        if (i > 0) append('\n')
        val baslik = Regex("^\\s*#{1,6}\\s+(.+)$").matchEntire(ham)?.groupValues?.get(1)
        val s = (baslik ?: ham).replace(Regex("^(\\s*)[*-]\\s+(?=\\S)"), "$1• ")
        if (baslik != null) pushStyle(koyu)
        var son = 0
        for (m in Regex("\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*|`([^`]+)`").findAll(s)) {
            append(s.substring(son, m.range.first))
            if (m.groupValues[2].isNotEmpty()) withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(m.groupValues[2]) } else withStyle(koyu) { append(m.groupValues[1].replace("`", "")) }
            son = m.range.last + 1
        }
        append(s.substring(son))
        if (baslik != null) pop()
    }
}

/** Akarak gelen cevabı cümlelere böler; böylece Tini cevabın sonunu beklemeden konuşur. */
class CumleBolucu {
    private val tampon = StringBuilder()
    private var kodda = false

    fun ekle(parca: String): List<String> {
        tampon.append(parca)
        val cikan = ArrayList<String>()
        while (true) {
            // Tablo da ekrandan okunur, sesli okununca anlaşılmaz.
            if (!kodda && tampon.trimStart().startsWith('|')) {
                val son = tampon.indexOf("\n", tampon.indexOf("|"))
                if (son < 0) break
                tampon.delete(0, son + 1)
                continue
            }
            val tirnak = tampon.indexOf("```")
            // Program sesli okunmaz: kapanana kadar atlanır.
            if (kodda) {
                if (tirnak < 0) { if (tampon.length > 2) tampon.delete(0, tampon.length - 2); break }
                tampon.delete(0, tirnak + 3); kodda = false
                continue
            }
            val m = SON.findAll(tampon).firstOrNull { it.range.last + 1 >= EN_KISA }
            if (tirnak >= 0 && (m == null || m.range.last >= tirnak)) {
                tampon.substring(0, tirnak).trim().let { if (it.isNotEmpty()) cikan += it }
                tampon.delete(0, tirnak + 3); kodda = true
                continue
            }
            if (m == null) break
            val c = tampon.substring(0, m.range.last + 1).trim()
            tampon.delete(0, m.range.last + 1)
            if (c.isNotEmpty()) cikan += c
        }
        return cikan
    }

    fun bitir(): String? = (if (kodda || tampon.trimStart().startsWith('|')) "" else tampon.toString().trim()).also { tampon.clear(); kodda = false }.ifEmpty { null }

    private companion object {
        const val EN_KISA = 12
        val SON = Regex("(?<!\\d)[.!?…]+[\"')]*\\s+|\\n+")
    }
}

/** Yazıyla sayılar: "yedi bucuga" -> "7 bucuga", "yuzde otuz bese" -> "yuzde 35 e". Girdi [sade] olmalı. */
object Sayilar {
    private val DEGER = mapOf(
        "sifir" to 0, "bir" to 1, "iki" to 2, "uc" to 3, "dort" to 4, "dord" to 4, "bes" to 5, "alti" to 6, "yedi" to 7,
        "sekiz" to 8, "dokuz" to 9, "on" to 10, "yirmi" to 20, "otuz" to 30, "kirk" to 40, "elli" to 50, "altmis" to 60,
        "yetmis" to 70, "seksen" to 80, "doksan" to 90, "yuz" to 100,
    )
    private const val EK = "yi|yu|ye|ya|i|u|e|a|de|da|te|ta|den|dan|ten|tan|er|ar"
    private val SOZ = Regex("(" + DEGER.keys.sortedByDescending { it.length }.joinToString("|") + ")($EK)?")
    /** "ona", "onu", "onda", "bire bir", "yuzde", "yuzu", "elli": tek başına başka anlama da gelen sözler. */
    private val BELIRSIZ = setOf("ona", "onu", "onda", "ondan", "onun", "yuzu", "yuze", "yuzde", "yuzden", "biri", "bire", "birden", "birde", "bir", "uca", "oner", "yuzer")

    /** "Yarın yedi buçukta uyandır" → "Yarın 7 buçukta uyandır": öbür sözlerin Türkçe harfleri kalır. */
    fun rakamliSoz(soz: String): String = soz.split(' ').joinToString(" ") { s ->
        val r = sade(s).let { if (it.isEmpty() || it == "bir" || ' ' in it) it else rakamla(it) }
        if (r.firstOrNull()?.isDigit() == true && s.none(Char::isDigit)) r.replaceFirst(' ', '\'') else s
    }

    fun rakamla(sade: String): String {
        val cikis = ArrayList<String>()
        var toplam = -1
        var son = 0
        var binler = 0
        fun bosalt(ek: String? = null) {
            if (toplam >= 0 || binler > 0) cikis += (binler + maxOf(toplam, 0)).toString()
            if (ek != null) cikis += ek
            toplam = -1
            binler = 0
        }
        val sozler = sade.split(' ')
        for ((i, s) in sozler.withIndex()) {
            val sonraki = sozler.getOrNull(i + 1)
            // "Bin" tek başına "otobüse bin" de olur; sayının içinde ya da ölçünün önünde bindir.
            if (s == "bin" && binler == 0 && (toplam > 0 || sonraki != null && (sonraki in ISLEM || sonraki in OLCU || sonraki != "bir" && sonraki in DEGER))) {
                binler = maxOf(toplam, 1) * 1000
                toplam = 0
                son = 1000
                continue
            }
            if (s.length <= 3 && s.all(Char::isDigit) && (sonraki == "bin" || binler > 0 && toplam <= 0)) {
                if (sonraki == "bin") bosalt()
                toplam = s.toInt()
                son = 1
                continue
            }
            val m = SOZ.matchEntire(s)
            val belirsiz = s in BELIRSIZ && !(s == "bir" && toplam >= 10) &&
                !(s == "bir" && sozler.getOrNull(i + 1)?.let { it.startsWith("bucu") || it.startsWith("saat") || it.startsWith("dakika") || it in ISLEM } == true) &&
                !(s == "bir" && sozler.getOrNull(i - 1) in ISLEM) &&
                !(s in SAAT_EKLI && (toplam >= 10 || saatOncesi(sozler.getOrNull(i - 1), s) || s in setOf("bire", "ona") && sozler.getOrNull(i + 1)?.let { it == "alarm" || it.startsWith("kur") || it in GECE } == true))
            if (m == null || belirsiz) {
                bosalt()
                cikis += s
                continue
            }
            val v = DEGER.getValue(m.groupValues[1])
            val ek = m.groupValues[2].ifEmpty { null }
            toplam = when {
                toplam < 0 || binler > 0 && toplam == 0 -> v
                v == 100 && toplam in 2..9 -> toplam * 100
                v < son && (son == 100 || son >= 10 && v < 10) -> toplam + v
                else -> { bosalt(); v }
            }
            son = if (v == 100) 100 else v
            if (ek != null) bosalt(ek)
        }
        bosalt()
        return cikis.joinToString(" ")
    }
    /** "Saat onda", "on birde": önünde saat sözü ya da onluk varsa saattir. */
    internal val SAAT_EKLI = setOf("bire", "ona", "onda", "onu", "birde", "biri")
    internal val SAAT_ONCE = setOf("saat", "sabah", "aksam", "gece")
    /** "Yarın onda", "her gün birde": günden sonra bulunma ekiyle söylenen de saattir; "yarın onu ara" değildir. */
    private val GUN_ONCE = Regex("yarin|bugun|gun|gunu|ici|pazartesi|sali|carsamba|persembe|cuma|cumartesi|pazar")
    internal fun saatOncesi(once: String?, s: String) = once in SAAT_ONCE || once != null && s in setOf("onda", "birde") && GUN_ONCE.matches(once)
    private val OLCU = setOf("lira", "tl", "metre", "kilometre", "gram", "kilo", "litre", "dolar", "euro", "yil", "adim", "kere", "kez")
    private val ISLEM = setOf("arti", "eksi", "carpi", "bolu")
    private val GECE = setOf("ceyrek", "kala", "gece")
}
