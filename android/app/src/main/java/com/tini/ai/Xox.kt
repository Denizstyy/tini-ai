package com.tini.ai

/** Üç taş oyunu. Tahta dokuz harflik bir sözdür: 'x' oyuncu, 'o' Tini, '.' boş. */
internal object Xox {
    const val BOS = "........."
    private val CIZGI = listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 0, 3, 6, 1, 4, 7, 2, 5, 8, 0, 4, 8, 2, 4, 6).chunked(3)

    fun kazanan(t: String): Char? = CIZGI.firstOrNull { (a, b, c) -> t[a] != '.' && t[a] == t[b] && t[b] == t[c] }?.let { t[it[0]] }
    fun doldu(t: String) = '.' !in t
    fun koy(t: String, yer: Int, tas: Char): String = t.replaceRange(yer, yer + 1, tas.toString())

    /** Boş kareler numarasıyla görünür. */
    fun ciz(t: String): String = t.mapIndexed { i, c -> when (c) { 'x' -> "❌"; 'o' -> "⭕"; else -> "${i + 1}\uFE0F\u20E3" } }.chunked(3).joinToString("\n") { it.joinToString(" ") }

    /** Kazanır, yoksa engeller; ikisi de yoksa çoğu kez ortaya ya da köşeye oynar. Ara sıra dalar ki yenilebilsin. */
    fun hamle(t: String, sec: (Int) -> Int): Int {
        val bos = t.indices.filter { t[it] == '.' }
        bos.firstOrNull { kazanan(koy(t, it, 'o')) == 'o' }?.let { return it }
        val dalgin = sec(5) == 0
        if (!dalgin) bos.firstOrNull { kazanan(koy(t, it, 'x')) == 'x' }?.let { return it }
        if (!dalgin && 4 in bos) return 4
        return (if (dalgin) bos else bos.filter { it in listOf(0, 2, 6, 8) }.ifEmpty { bos }).let { it[sec(it.size)] }
    }
}
