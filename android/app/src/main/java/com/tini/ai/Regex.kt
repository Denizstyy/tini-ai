package com.tini.ai

import java.util.concurrent.ConcurrentHashMap

private typealias Asil = kotlin.text.Regex

/**
 * Pakette kotlin'in Regex'inin yerini alır. Android'de kalıp kurmak da eşlemek de pahalıdır ve Tini her sözde binden çok kalıp
 * dener; çoğu da sözle hiç ilgisizdir. Burada önce kalıbın geçmesini şart koştuğu sözlere bakılır ([sartlar]): hiçbiri
 * yoksa kalıp kurulmaz bile. Kurulan kalıp saklanır.
 */
class Regex private constructor(private val kalip: String, private val secenek: Set<RegexOption>) {
    private val asil: Asil by lazy(LazyThreadSafetyMode.PUBLICATION) { Asil(kalip, secenek) }
    private val sart: Array<String>? = if (secenek.isEmpty()) sartlar(kalip)?.toTypedArray() else null

    private fun olmaz(s: CharSequence): Boolean {
        val l = sart ?: return false
        for (x in l) if (s.contains(x)) return false
        if (DENETLE) check(!asil.containsMatchIn(s)) { "Şart yanlış: $kalip -> ${l.toList()} : $s" }
        return true
    }

    fun matches(s: CharSequence): Boolean = !olmaz(s) && asil.matches(s)
    fun matchEntire(s: CharSequence): MatchResult? = if (olmaz(s)) null else asil.matchEntire(s)
    fun containsMatchIn(s: CharSequence): Boolean = !olmaz(s) && asil.containsMatchIn(s)
    fun find(s: CharSequence, bas: Int = 0): MatchResult? = if (olmaz(s)) null else asil.find(s, bas)
    fun findAll(s: CharSequence, bas: Int = 0): Sequence<MatchResult> = if (olmaz(s)) emptySequence() else asil.findAll(s, bas)
    fun replace(s: CharSequence, yeni: String): String = if (olmaz(s)) s.toString() else asil.replace(s, yeni)
    fun replace(s: CharSequence, yeni: (MatchResult) -> CharSequence): String = if (olmaz(s)) s.toString() else asil.replace(s, yeni)
    fun replaceFirst(s: CharSequence, yeni: String): String = if (olmaz(s)) s.toString() else asil.replaceFirst(s, yeni)
    fun split(s: CharSequence, sinir: Int = 0): List<String> = if (olmaz(s)) listOf(s.toString()) else asil.split(s, sinir)
    override fun toString() = kalip

    companion object {
        /** Birim denemelerinde açıktır (build.gradle.kts): elenen her kalıp bir de gerçekten denenir. */
        private val DENETLE = System.getProperty("tini.denetle") != null
        private const val EN_COK = 6_000
        private val KURULU = ConcurrentHashMap<String, Regex>()

        operator fun invoke(kalip: String): Regex = KURULU[kalip] ?: Regex(kalip, emptySet()).also {
            // Kimi kalıbın içinde kullanıcının sözü geçer; birikmesin.
            if (KURULU.size >= EN_COK) KURULU.clear()
            KURULU[kalip] = it
        }
        operator fun invoke(kalip: String, s: RegexOption): Regex = Regex(kalip, setOf(s))
        operator fun invoke(kalip: String, s: Set<RegexOption>): Regex = Regex(kalip, s)
        fun escape(s: String): String = Asil.escape(s)

        /** "(?i)" gibi bir bayrak ya da adlı küme var mı? */
        private fun bayrakli(k: String): Boolean {
            var i = k.indexOf("(?")
            while (i >= 0) {
                if ((k.getOrNull(i + 2) ?: ' ') in 'a'..'z') return true
                i = k.indexOf("(?", i + 2)
            }
            return false
        }

        /** Eşleşen her yazıda bunlardan en az biri geçer; böyle bir şey söylenemiyorsa null. Emin olunmayan her yer yok sayılır. */
        internal fun sartlar(k: String): List<String>? = Okuyan(k).let { o -> if (bayrakli(k)) null else o.secenekler().takeIf { o.i == k.length } }
    }

    private class Okuyan(val k: String) {
        var i = 0

        fun secenekler(): List<String>? {
            val hepsi = ArrayList<String>()
            var bilinir = true
            while (true) {
                val s = dizi()
                if (s == null) bilinir = false else hepsi += s
                if (i < k.length && k[i] == '|') i++ else break
            }
            return if (bilinir) hepsi.distinct().takeIf { it.size <= 40 } else null
        }

        /** Art arda gelenlerin hepsi geçmek zorundadır; içlerinden en ayırt edicisi seçilir. */
        private fun dizi(): List<String>? {
            var iyi: List<String>? = null
            val harfler = StringBuilder()
            fun aday(l: List<String>) { if (l.minOf { it.length } > (iyi?.minOf { it.length } ?: 1)) iyi = l }
            fun bitir() { if (harfler.length > 1) aday(listOf(harfler.toString())); harfler.setLength(0) }
            while (i < k.length && k[i] != '|' && k[i] != ')') {
                when (val c = k[i]) {
                    '(' -> {
                        bitir()
                        i++
                        val bakis = k.startsWith("?=", i) || k.startsWith("?!", i) || k.startsWith("?<=", i) || k.startsWith("?<!", i)
                        val duz = k.startsWith("?:", i)
                        val baska = !bakis && !duz && i < k.length && k[i] == '?'
                        if (duz) i += 2 else if (bakis) i += if (k[i + 1] == '<') 3 else 2
                        val ic = secenekler()
                        i++ // )
                        val sartli = nicelik()
                        if (sartli && !bakis && !baska && ic != null) aday(ic)
                    }
                    '[' -> {
                        bitir()
                        i++
                        if (k[i] == '^') i++
                        if (k[i] == ']') i++
                        while (k[i] != ']') i += if (k[i] == '\\') 2 else 1
                        i++
                        nicelik()
                    }
                    '\\' -> if (k.startsWith("\\Q", i)) { // Regex.escape
                        bitir()
                        val son = k.indexOf("\\E", i)
                        if (son - i > 3) aday(listOf(k.substring(i + 2, son)))
                        i = son + 2
                        nicelik()
                    } else {
                        bitir()
                        i += 2
                        if (k[i - 1] == 'p' && i < k.length && k[i] == '{') i = k.indexOf('}', i) + 1
                        nicelik()
                    }
                    '.', '^', '$' -> { bitir(); i++; nicelik() }
                    else -> {
                        i++
                        harfler.append(c)
                        val n = k.getOrNull(i)
                        if (n == '?' || n == '*' || n == '{') { harfler.setLength(harfler.length - 1); nicelik(); bitir() } else if (n == '+') { nicelik(); bitir() }
                    }
                }
            }
            bitir()
            return iyi
        }

        /** Arkadaki ?, *, +, {n,m} geçilir; öncesi en az bir kez geçmek zorundaysa true. */
        private fun nicelik(): Boolean {
            val c = k.getOrNull(i)
            val sart = when (c) {
                '?', '*' -> { i++; false }
                '+' -> { i++; true }
                '{' -> { i = k.indexOf('}', i) + 1; false }
                else -> return true
            }
            if (k.getOrNull(i) == '?' || k.getOrNull(i) == '+') i++
            return sart
        }
    }
}

internal fun CharSequence.replace(r: Regex, yeni: String): String = r.replace(this, yeni)
internal fun CharSequence.replace(r: Regex, yeni: (MatchResult) -> CharSequence): String = r.replace(this, yeni)
internal fun CharSequence.replaceFirst(r: Regex, yeni: String): String = r.replaceFirst(this, yeni)
internal fun CharSequence.split(r: Regex, sinir: Int = 0): List<String> = r.split(this, sinir)
internal fun CharSequence.contains(r: Regex): Boolean = r.containsMatchIn(this)
internal infix fun CharSequence.matches(r: Regex): Boolean = r.matches(this)
