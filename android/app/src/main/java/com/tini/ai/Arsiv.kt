package com.tini.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** [no] dosyasının adıdır: sohbetin kaldırıldığı an, milisaniye. */
data class EskiSohbet(val no: Long, val baslik: String, val adet: Int) {
    fun neZaman(bugun: LocalDate = LocalDate.now()): String {
        val a = LocalDateTime.ofInstant(Instant.ofEpochMilli(no), ZoneId.systemDefault())
        val gun = when (a.toLocalDate()) { bugun -> "Bugün"; bugun.minusDays(1) -> "Dün"; else -> a.format(DateTimeFormatter.ofPattern(if (a.year == bugun.year) "d MMMM" else "d MMMM yyyy", TR)) }
        return "$gun %d.%02d, $adet mesaj".format(a.hour, a.minute)
    }
}

/** "Yeni sohbet" denince kaldırılan sohbetler, her biri ayrı dosyada; en çok [enCok] tane durur. */
class SohbetArsivi(private val yer: File, private val enCok: Int = 30, private val resimDustu: (Set<String>) -> Unit) {
    private val _liste = MutableStateFlow<List<EskiSohbet>>(emptyList())
    /** Yeniden eskiye. */
    val liste: StateFlow<List<EskiSohbet>> = _liste.asStateFlow()

    private fun dosya(no: Long) = File(yer, "$no.json")
    private fun nolar(): List<Long> = yer.list().orEmpty().mapNotNull { it.removeSuffix(".json").toLongOrNull().takeIf { _ -> it.endsWith(".json") } }.sortedDescending()

    @Synchronized
    fun yenile() {
        _liste.value = nolar().mapNotNull { no -> SohbetDosyasi(dosya(no)).oku().ifEmpty { null }?.let { EskiSohbet(no, baslik(it), it.size) } }
    }

    private fun baslik(l: List<Mesaj>) = (l.firstOrNull { it.ben } ?: l.first()).metin.replace(Regex("\\s+"), " ").trim().let { if (it.length > 80) it.take(79).trimEnd() + "…" else it }

    @Synchronized
    fun koy(l: List<Mesaj>, an: Long = System.currentTimeMillis()) {
        val sohbet = l.filterNot { it.hata }
        if (sohbet.none { it.ben }) return dusur(l)
        yer.mkdirs()
        val no = maxOf(an, (nolar().firstOrNull() ?: 0) + 1)
        SohbetDosyasi(dosya(no)).yaz(sohbet)
        for (eski in nolar().drop(enCok)) kaldir(eski)
        yenile()
    }

    /** Yedekten gelen sohbetler; burada olan ve yer kalmayan eklenmez. Kaç tane eklendiğini döner. */
    @Synchronized
    fun geriKoy(l: List<Pair<Long, List<Mesaj>>>): Int {
        val var_ = nolar()
        val yeni = l.filter { (no, m) -> no !in var_ && m.any { it.ben } }.distinctBy { it.first }.sortedByDescending { it.first }.take(maxOf(0, enCok - var_.size))
        if (yeni.isEmpty()) return 0
        yer.mkdirs()
        for ((no, m) in yeni) SohbetDosyasi(dosya(no)).yaz(m)
        yenile()
        return yeni.size
    }

    /** İçinde [ne] geçen sohbetler ve geçtiği yerden kısa bir parça. Şapkasız ve küçük harfle de bulunur. */
    fun ara(ne: String): Map<Long, String> {
        val aranan = sade(ne)
        if (aranan.length < 2) return emptyMap()
        return nolar().mapNotNull { no -> oku(no).firstOrNull { aranan in sade(it.metin) }?.let { no to parca(it.metin, aranan) } }.toMap()
    }

    private fun parca(metin: String, aranan: String): String {
        val sozler = metin.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val ilk = aranan.substringBefore(' ')
        val yer = sozler.indexOfFirst { ilk in sade(it) }.coerceAtLeast(0)
        val bas = maxOf(0, yer - 4)
        return (if (bas > 0) "…" else "") + sozler.subList(bas, minOf(sozler.size, yer + 8)).joinToString(" ").take(120) + if (yer + 8 < sozler.size) "…" else ""
    }

    fun oku(no: Long): List<Mesaj> = SohbetDosyasi(dosya(no)).oku()

    /** Sohbet yeniden açıldı: kaydı buradan çıkar, resimleri onunla gider. */
    @Synchronized
    fun cikar(no: Long) {
        dosya(no).delete()
        yenile()
    }

    @Synchronized
    fun sil(no: Long) {
        kaldir(no)
        yenile()
    }

    @Synchronized
    fun hepsiniSil() {
        nolar().forEach(::kaldir)
        yenile()
    }

    private fun kaldir(no: Long) {
        val l = oku(no)
        dosya(no).delete()
        dusur(l)
    }

    private fun dusur(l: List<Mesaj>) {
        val adlar = l.mapNotNullTo(HashSet()) { it.resim } - resimler()
        if (adlar.isNotEmpty()) resimDustu(adlar)
    }

    /** Eski sohbetlerde görünen resimlerin adları. */
    @Synchronized
    fun resimler(): Set<String> = nolar().flatMapTo(HashSet()) { no -> oku(no).mapNotNull { it.resim } }
}
