package com.tini.ai

import java.io.IOException
import java.net.URLEncoder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class Uygulama(val no: String, val ad: String)
data class Kisi(val ad: String, val numara: String)
enum class Tus { OYNAT, DURAKLAT, SONRAKI, ONCEKI }

/** Tini'nin telefonda dokunabildiği şeyler; denemelerde sahtesi kullanılır. */
interface Telefon {
    fun uygulamalar(): List<Uygulama>
    fun ac(uygulama: Uygulama): Boolean
    /** Bir adresi (site, harita, YouTube araması) uygun uygulamada açar. */
    fun adresAc(adres: String): Boolean
    /** [gunler] boşsa bir kez, en yakın o saatte çalar. */
    fun alarmKur(saat: Int, dakika: Int, gunler: List<DayOfWeek> = emptyList()): Boolean
    /** Saat uygulamasının alarm listesini açar. */
    fun alarmlar(): Boolean
    /** Telefonda kurulu ilk alarmın vakti; yoksa null. */
    fun siradakiAlarm(): LocalDateTime? = null
    fun sayacKur(saniye: Int, not: String): Boolean
    fun fener(acik: Boolean): Boolean
    /** Medya sesi, yüzde. */
    var ses: Int
    fun medya(tus: Tus)
    fun durum(): String
    /** Rehberde arar; izin yoksa null. */
    fun rehber(ad: String): List<Kisi>?
    fun numaraCevir(numara: String): Boolean
    /** Mesajı yazılı hâlde açar; göndermek kullanıcıya kalır. */
    fun mesajYaz(numara: String, metin: String, whatsapp: Boolean): Boolean
    fun ayarSayfasi(sayfa: AyarSayfasi): Boolean
    fun anaEkran(): Boolean
    /** Yazıyı Android'in paylaşma penceresiyle verir; kime gideceğini kullanıcı seçer. */
    fun paylas(metin: String): Boolean
    /** Markası, modeli ve Android sürümü. */
    fun kimlik(): String
    /** Tini sevinip zıplar; ekranda görünmüyorsa false. */
    fun sevin(): Boolean
    /** Ekranda gezen Tini'yi çağırır ya da gönderir; izin yoksa false. */
    fun maskot(gez: Boolean): Boolean
}

enum class AyarSayfasi { WIFI, BLUETOOTH, MOBIL_VERI, UCAK, KONUM, EKRAN, SES }

/**
 * [tekrar]: her hafta yinelendiği günler. [her]: başka aralıkla yineleme: "yil", "ay15" (ayın 15'i), "gun2" (iki günde bir),
 * "saat1" (gündüz saat başı). İkisi de boşsa bir kerelik. [zaman] sıradaki çalıştır.
 */
data class Hatirlatma(val no: Int, val zaman: LocalDateTime, val metin: String, val tekrar: List<DayOfWeek> = emptyList(), val her: String = "") {
    fun neZaman(bugun: LocalDate): String {
        val saat = " saat %d.%02d".format(zaman.hour, zaman.minute)
        return if (her.startsWith("saat")) Zaman.herYaz(her, zaman) else if (her.isNotEmpty()) Zaman.herYaz(her, zaman) + saat else if (tekrar.isNotEmpty()) Zaman.tekrarYaz(tekrar) + saat else Zaman.anYaz(zaman, bugun)
    }

    /** Yineleniyorsa [simdi]den sonraki çalışı, değilse null. */
    fun sonraki(simdi: LocalDateTime): Hatirlatma? = when {
        her.isNotEmpty() -> Zaman.herSonraki(her, zaman, simdi)?.let { copy(zaman = it) }
        tekrar.isNotEmpty() -> copy(zaman = Zaman.siradaki(tekrar, zaman.toLocalTime(), maxOf(simdi, zaman)))
        else -> null
    }
}

/** Tini'nin kendi hatırlatıcıları; zamanı gelince bildirir ve seslenir. */
interface Hatirlaticilar {
    fun hepsi(): List<Hatirlatma>
    /** Bildirim izni yoksa false: kurulur ama duyulmayabilir. */
    fun ekle(zaman: LocalDateTime, metin: String, tekrar: List<DayOfWeek> = emptyList(), her: String = ""): Boolean
    fun sil(no: Int)
    /** Az önce çalan; "ertele" onu yeniden kurar. */
    fun sonCalan(): Hatirlatma? = null
}

/** Notların durduğu yer. */
interface Notlar {
    fun oku(): List<String>
    fun yaz(notlar: List<String>)
}

sealed interface ElSonucu {
    /** İş yapıldı ya da cevap belli; modele sorulmaz. */
    data class Cevap(
        val metin: String,
        /** Başka uygulama ya da müzik açıldı: sesli sohbet burada biter ki mikrofon onu dinlemesin. */
        val bitir: Boolean = false,
    ) : ElSonucu
    /** Model cevaplasın; [bilgi] internetten bulunanlar. */
    data class Bilgi(val bilgi: String) : ElSonucu
    /** Resim çizilecek; [eski]: değiştirilecek resmin tarifi, [once]: aynı sözde istenip yapılmış öbür işlerin cevabı. */
    data class Ciz(val istek: String, val eski: String?, val once: Cevap? = null) : ElSonucu
}

/**
 * Tini'nin elleri. Söylenen sözde bir iş varsa onu burada, modele sormadan yapar: telefondaki küçük
 * model araçları güvenilir kullanamıyor, yapmadığı işi yaptım diyebiliyor. İş yoksa null döner ve
 * sözü model cevaplar.
 */
class Eller(
    private val telefon: Telefon,
    private val internet: Internet,
    private val notlar: Notlar,
    /** "Bunu unutma" denen şeyler; zihin de bunları bilir. */
    private val hafiza: Notlar,
    private val hatirlaticilar: Hatirlaticilar,
    private val ayar: () -> Ayar,
    private val degistir: ((Ayar) -> Ayar) -> Unit,
    /** Tini'nin son cevabı: "tekrar et" için. */
    private val sonSoz: () -> String? = { null },
    private val eglence: Eglence = Eglence(),
    /** Sohbetin son sözü Tini'nin çizdiği bir resimse tarifi. */
    private val sonCizim: () -> String? = { null },
    /** Alışveriş listesi. */
    private val liste: Notlar = object : Notlar {
        private var l = emptyList<String>()
        override fun oku() = l
        override fun yaz(notlar: List<String>) { l = notlar }
    },
    /** Ders programı, sınavlar, ödevler. */
    private val okul: Okul? = null,
    /** Sınav notları. */
    private val karne: Karne? = null,
    /** Harcama, okuma ve su. */
    private val gunluk: Gunluk? = null,
    /** Kullanıcının ezber kartları: "ön yüz = arka yüz". */
    private val kartlar: Notlar? = null,
    /** Bilgi yarışmasında bilinemeyen sorular: "soru | kabul/edilenler | doğrusu". Bilinince silinir. */
    private val yanlislar: Notlar? = null,
    /** Açık sohbetin düz yazısı; paylaşmak için. */
    private val sohbetYazisi: () -> String? = { null },
    private val simdi: () -> LocalDateTime = LocalDateTime::now,
) {
    /** Tini bir şey sordu; sıradaki söz onun cevabı olabilir. */
    private class Bekleyen(val an: LocalDateTime, val serbest: Boolean, val hayirDa: Boolean, val cevap: (soz: String, t: String) -> ElSonucu?)
    private var bekleyen: Bekleyen? = null

    private fun hazirla(soz: String) = Sayilar.rakamla(sade(islemYazisi(binlik(soz)))).replace(ES_FIIL, "goster").replace(ES_HATIRLATMA, "hatirlaticilar$1").replace(Regex("^(?:(?:hey|tini|lutfen|hadi|acaba|simdi|bana|bi|peki|tamam) )+(?=\\S)"), "")
        .replace(Regex(" (?:lutfen|tini|hadi)$"), "")

    /** [resme]: Tini az önce gösterilen bir resme bakıyor; "soldaki kim?", "süt kaç lira?" o resme sorulmuştur. */
    /** Son iş: "yok 8 olsun", "onu geri al", "bir tane daha" buna söylenir. [ilk]: konuyu açan söz; [soz]: Tini sorduysa cevabıyla birlikte. */
    private class Is(
        val an: LocalDateTime, val ilk: String, val soz: String, val cevap: String,
        val once: List<List<String>>, val sonra: List<List<String>>, val eklenen: List<Hatirlatma>, val silinen: List<Hatirlatma>,
    ) {
        val degisti get() = once != sonra || eklenen.isNotEmpty() || silinen.isNotEmpty()
        val ekledi get() = eklenen.isNotEmpty() || once.indices.any { (sonra[it] - once[it].toSet()).isNotEmpty() }
        val alarm get() = cevap.startsWith("Alarmı ")
    }
    @Volatile private var onceki: Is? = null
    /** Bir şey yazan ya da silen son iş; araya başka soru girse de "geri al" bunu bulur. */
    private var degisen: Is? = null
    private val depolar = listOfNotNull(notlar, hafiza, liste, okul?.dersler, okul?.takvim, karne?.dosya, gunluk?.dosya, kartlar, yanlislar)

    fun yap(soz: String, resme: Boolean = false, anlat: (String) -> Unit = {}): ElSonucu? {
        val soruldu = bekleyen?.let { it.an.plusMinutes(3) > simdi() } == true
        if (!resme && !soruldu) devam(soz, anlat)?.let { return it }
        return isle(soz, resme, anlat, if (soruldu) onceki else null)
    }

    private fun devam(soz: String, anlat: (String) -> Unit): ElSonucu? {
        val t = hazirla(soz)
        val o = onceki?.takeIf { it.an.plusMinutes(10) > simdi() }
        val d = degisen?.takeIf { it.an.plusMinutes(10) > simdi() }
        when (Devam.geriMi(t)) {
            true -> return if (d != null && (o === d || o?.alarm != true)) geriAl(d) else if (o?.alarm == true) alarmiKapat() else cevap("Geri alacak bir iş bulamadım. Son on dakikada yazdığım ya da sildiğim bir şeyi geri alabilirim.")
            // "Süt notunu sil" sonrası "son notu sil" geri almak değil, bir şey daha silmektir.
            false -> if (o != null && (o.degisti || o.alarm) && (o.ekledi || o.alarm || !Regex("\\b(?:sil|kaldir|unut)\\b").containsMatchIn(t)) && (" notu" !in t || o.cevap.startsWith("Not aldım"))) return if (o.degisti) geriAl(o) else alarmiKapat()
            null -> {}
        }
        if (okul != null) Regex("(?:benim )?(sinav|yazili|odev)(?:im|m)? var").matchEntire(t)?.let { m ->
            val ne = when (m.groupValues[1]) { "sinav" -> "sınavım var"; "yazili" -> "yazılım var"; else -> "ödevim var" }
            return sor("Hangi dersten ve ne zaman?") { s, c -> if (okul.dersMi(c)) sor("Ne zaman?") { z, _ -> isle("${z.trim().trimEnd('.')} ${s.trim()} $ne", false, anlat, null) } else isle("${s.trim().trimEnd('.')} $ne", false, anlat, null) }
        }
        if (o == null) return null
        if (o.eklenen.size == 1 && o.silinen.isEmpty()) Regex("(?:onu )?(\\d{1,3}) (dakika|dk|saat) (?:daha|sonraya|ileri|gec|ertele)(?: (?:ekle|al|ertele|at|uzat|kaydir|olsun))?").matchEntire(t)?.let { m ->
            val h = hatirlaticilar.hepsi().firstOrNull { it.no == o.eklenen[0].no } ?: return@let
            val yeni = if (m.groupValues[2] == "saat") h.zaman.plusHours(m.groupValues[1].toLong()) else h.zaman.plusMinutes(m.groupValues[1].toLong())
            val eski = hatirlaticilar.hepsi()
            hatirlaticilar.sil(h.no); hatirlaticilar.ekle(yeni, h.metin, h.tekrar, h.her)
            val c = "Tamam, ${Zaman.anYaz(yeni, simdi().toLocalDate())} hatırlatırım: ${h.metin}."
            hatirla(Is(simdi(), o.ilk, o.soz, c, o.once, o.sonra, hatirlaticilar.hepsi() - eski.toSet(), emptyList()))
            return cevap(c)
        }
        siradaki(soz, t, o)?.let { return it }
        if (o.degisti || o.alarm) Devam.duzelt(soz, t, o.soz)?.let { y ->
            // "5'te hatırlat" akşama kurulduysa "6 olsun" da akşam altıdır.
            val aksam = o.eklenen.size == 1 && o.eklenen[0].zaman.hour in 13..22 && "hatırlat" in y && !Regex("\\b(?:sabah|aksam|ogle\\w*|gece|dakika|saat sonra)\\b").containsMatchIn(t + " " + hazirla(y))
            val yeni = if (aksam) Regex("(?<!\\d)([1-9]|1[01])(?=(?:[.:]\\d{2})?['’]?(?:[dty][ae]|[ae])?(?!\\p{L}|\\d))").replace(y) { "${it.value.toInt() + 12}" } else y
            if (o.degisti) cevir(o, geri = true)
            val r = isle(yeni, false, anlat, null)
            if (r is ElSonucu.Cevap && bekleyen == null) return if (o.alarm) r.copy(metin = r.metin + " Öncekini alarm listenden kapatabilirsin.") else r.copy(metin = "Düzelttim. " + r.metin)
            if (r != null) return r
            if (o.degisti) cevir(o, geri = false)
            onceki = o; degisen = d
        }
        // "Yarın sınavım var" sonrası "matematik": hangi ders olduğunu söylüyor.
        if (o.degisti && okul?.dersMi(t) == true && Regex("^Yazdım: (?:sınav|ödev),").containsMatchIn(o.cevap)) {
            cevir(o, geri = true)
            isle(Regex("(?i)(?=(?:sınav|ödev)[ıi]m)").replaceFirst(o.soz, "${soz.trim().trimEnd('.')} "), false, anlat, null)?.let { return it }
            cevir(o, geri = false)
        }
        return Devam.ac(soz, t, o.ilk, hazirla(o.ilk), o.cevap)?.let { yeni -> isle(yeni, false, anlat, null) }
    }

    /** Notlar, hatırlatıcılar ya da liste konuşulurken "ikincisini sil", "sonuncuyu sil", "hepsini sil". */
    private fun siradaki(soz: String, t: String, o: Is): ElSonucu? {
        val m = Regex("(?:(1|birinci|ilk|2|ikinci|3|ucuncu|4|dorduncu|5|besinci|son|sonuncu)(?:si|i|u|su)?(?:ni|yi|yu|nu)?(?: (?:inci|nci|uncu|ncu))?(?:si|yi|sini|yu)?|(hepsi)(?:ni)?) (?:sil|kaldir|iptal et)\\w*").matchEntire(t) ?: return null
        val sira = when (m.groupValues[1]) { "" -> null; "1", "birinci", "ilk" -> 0; "2", "ikinci" -> 1; "3", "ucuncu" -> 2; "4", "dorduncu" -> 3; "5", "besinci" -> 4; else -> -1 }
        val it2 = hazirla(o.ilk)
        fun <T> sec(l: List<T>) = if (sira == null) l else listOfNotNull(if (sira == -1) l.lastOrNull() else l.getOrNull(sira))
        fun yok(l: List<Any>) = cevap(if (l.isEmpty()) "Silecek bir şey yok." else "O kadar çok yok, ${l.size} tane var.")
        val depo = when {
            Regex("\\bhatirlat").containsMatchIn(it2) -> null
            Regex("\\bliste").containsMatchIn(it2) || o.cevap.startsWith("Listeye ekledim") -> liste
            Regex("\\bnot(?:lar\\w*|um|u)?\\b").containsMatchIn(it2) && Regex("^(?:Not|Hiç not|Son not)").containsMatchIn(o.cevap) -> notlar
            else -> return null
        }
        return izle(soz, null) {
            if (depo == null) {
                val h = hatirlaticilar.hepsi().sortedBy { it.zaman }
                sec(h).let { l -> if (l.isEmpty()) yok(h) else { l.forEach { hatirlaticilar.sil(it.no) }; cevap("Sildim: ${l.joinToString("; ") { it.metin }}. Vazgeçersen \"geri al\" de.") } }
            } else {
                val h = depo.oku()
                sec(h).let { l -> if (l.isEmpty()) yok(h) else { depo.yaz(if (sira == null) emptyList() else h.toMutableList().apply { removeAt(if (sira == -1) lastIndex else sira) }); cevap("Sildim: ${l.joinToString("; ")}. Vazgeçersen \"geri al\" de.") } }
            }
        }
    }

    /** Son cevabın altına düğme olabilecek devam sözü: bir şey yazdıysa "Geri al", fıkra gibiyse "Bir tane daha". */
    fun devamDugmesi(cevap: String): String? {
        val o = onceki?.takeIf { it.cevap == cevap && it.an.plusMinutes(10) > simdi() } ?: return null
        return if (o.degisti) "Geri al" else if (bekleyen == null && Devam.dahaOlur(hazirla(o.ilk))) "Bir tane daha" else null
    }

    private fun alarmiKapat() = acildi(telefon.alarmlar(), "Alarmlarını açtım. Kapatmayı oradan yapabilirsin, Android bana bırakmıyor.", ALARM_YOK)

    private fun hatirla(i: Is) { onceki = i; if (i.degisti) degisen = i }

    /** [geri]: işin yazdığını siler, sildiğini geri koyar; değilse işi yeniden uygular. Arada eklenenlere dokunmaz. */
    private fun cevir(i: Is, geri: Boolean) {
        depolar.forEachIndexed { n, depo ->
            val (eski, yeni) = if (geri) i.sonra[n] to i.once[n] else i.once[n] to i.sonra[n]
            if (eski == yeni) return@forEachIndexed
            val simdiki = depo.oku()
            depo.yaz(if (simdiki == eski) yeni else simdiki.toMutableList().apply { (eski - yeni.toSet()).forEach { remove(it) }; addAll((yeni - eski.toSet()).filter { it !in this }) })
        }
        for (h in if (geri) i.eklenen else i.silinen) hatirlaticilar.hepsi().firstOrNull { it.metin == h.metin && it.zaman == h.zaman }?.let { hatirlaticilar.sil(it.no) }
        for (h in if (geri) i.silinen else i.eklenen) if (h.zaman > simdi()) hatirlaticilar.ekle(h.zaman, h.metin, h.tekrar, h.her)
    }

    private fun geriAl(i: Is): ElSonucu {
        cevir(i, geri = true)
        onceki = null; degisen = null
        return cevap("Geri aldım: \"${i.soz.trim().take(80)}\" dediğini yok saydım.")
    }

    /** İşi yapar ve sonra gelecek "onu geri al" gibi sözler için aklında tutar. [sorulan]: Tini'nin sorusunu doğuran iş. */
    private fun isle(ham: String, resme: Boolean, anlat: (String) -> Unit, sorulan: Is?): ElSonucu? = izle(ham, sorulan) {
        val soz = ham.replace(UNUTTURMA, "hatırlat").replace(KALDIR, "uyandır").replace(BANA_DE, "$1 hatırlat").replace(HER_KAC) { "${it.groupValues[1]} ${it.groupValues[2]} bir" }.let { if (UYARI.containsMatchIn(it)) it.replace(UYAR, "hatırlat") else it }
        yapHazir(soz, resme, anlat)
    }

    /** [is_] neyi değiştirdiyse geri alınabilsin diye önünü ve sonunu saklar. */
    private fun izle(ham: String, sorulan: Is?, is_: () -> ElSonucu?): ElSonucu? {
        val once = depolar.map { it.oku() }
        val hOnce = hatirlaticilar.hepsi()
        val eskisi = onceki
        val r = is_()
        // Sorunun cevabı tam söz olarak işlendiyse ("Ne ekleyeyim?" → "listeye süt ekle") aklında o kalır.
        if (r is ElSonucu.Cevap && onceki !== eskisi && onceki?.cevap == r.metin) return r
        if (r !is ElSonucu.Cevap) { onceki = null; return r }
        val hSonra = hatirlaticilar.hepsi()
        hatirla(Is(simdi(), sorulan?.ilk ?: ham, if (sorulan != null) "${sorulan.soz} $ham" else ham, r.metin, once, depolar.map { it.oku() }, hSonra - hOnce.toSet(), hOnce - hSonra.toSet()))
        return r
    }

    private fun yapHazir(soz: String, resme: Boolean, anlat: (String) -> Unit): ElSonucu? {
        val t = hazirla(soz)
        if (t.isEmpty()) return if (resme) null else Sozler.yuz(soz)?.let(::cevap)
        if (ACIL.containsMatchIn(t)) return ElSonucu.Cevap(ACIL_CEVAP)
        if (!resme) gunluk?.gunceYaz(soz)?.let { return cevap(it) }
        val b = bekleyen
        bekleyen = null
        if (b != null && b.an.plusMinutes(3) > simdi()) {
            if (!b.hayirDa && Regex("(yok |hayir )?(bosver\\w*|vazgec\\w*|hayir|iptal( et)?|neyse|gerek yok|istemiyorum|istemem)").matches(t)) return cevap("Tamam, vazgeçtim.")
            if (b.serbest || !KOMUT.containsMatchIn(t)) b.cevap(soz, t)?.let { return it }
        }
        // Paylaşılan ya da yapıştırılan uzun yazı komut değildir; içinde geçen "not al", "dolar kaç" iş yaptırmasın.
        if (soz.length > UZUN) return if (YAZI.containsMatchIn(soz)) yazdir(soz) else null
        if (!YAZI.containsMatchIn(soz) && !Regex("\\b(?:mesaj|sms|whatsapp|not)\\b").containsMatchIn(t)) {
            val duz = Yazim.duzelt(soz)
            if (duz != soz) return isler(duz, hazirla(duz), resme, anlat)
        }
        return isler(soz, t, resme, anlat)
    }

    private fun isler(soz: String, t: String, resme: Boolean, anlat: (String) -> Unit): ElSonucu? =
        isVeYazi(soz, resme, anlat) ?: yaziVeCizim(soz) ?: yapVeCiz(soz, resme, anlat) ?: ikisiBirden(soz, t, resme, anlat) ?: tek(soz, t, resme, anlat)

    /** Not alır, aklında tutar ya da mesaj hazırlar: "çiz" ya da "kapat" geçse de söz bütünüyle yazılacak metindir. */
    private fun yazdir(soz: String): ElSonucu? = hazirla(soz).let { t -> not(soz, t) ?: unutma(soz, t) ?: mesaj(soz) }

    /** İki sonucu tek sözde toplar; çizim varsa en sona kalır. */
    private fun birlestir(a: ElSonucu, b: ElSonucu): ElSonucu? {
        val ciz = a as? ElSonucu.Ciz ?: b as? ElSonucu.Ciz
        val sozler = listOf(a, b).mapNotNull { it as? ElSonucu.Cevap ?: (it as? ElSonucu.Ciz)?.once }
        if (sozler.isEmpty()) return ciz
        val c = ElSonucu.Cevap(sozler.joinToString(" ") { it.metin }, sozler.any { it.bitir })
        return ciz?.copy(once = c) ?: c
    }

    /** "Bir kedi çiz ve not al: süt alınacak", "feneri aç, anneme mesaj at": önceki iş yapılır, yazıdan sonrası metnin kendisidir. */
    private fun isVeYazi(soz: String, resme: Boolean, anlat: (String) -> Unit): ElSonucu? {
        for (m in BAGLAC.findAll(soz)) {
            val once = soz.substring(0, m.range.first)
            val yazi = soz.substring(m.range.last + 1)
            if (YAZI.containsMatchIn(once) && !MESAJ_BASI.containsMatchIn(once)) return null // "Not al: süt, bir de anneme mesaj at" bütünüyle nottur.
            if (!YAZI.containsMatchIn(yazi)) continue
            val t = hazirla(once)
            val cizilir = Cizim.istek(t) != null || sonCizim() != null && Cizim.degisiklikMi(t)
            if (!cizilir && !telefonIsiMi(t, once)) continue
            val a = yapVeCiz(once, resme, anlat) ?: ikisiBirden(once, t, resme, anlat) ?: tek(once, t, resme, anlat) ?: continue
            return birlestir(a, yazdir(yazi) ?: cevap("\"${yazi.trim()}\" kısmını anlayamadım."))
        }
        return null
    }

    /** "Not al: süt alınacak ve bir kedi çiz": çizmek nota mı ait, ayrı bir iş mi sözden anlaşılmaz; sorar. */
    private fun yaziVeCizim(soz: String): ElSonucu? {
        val bas = YAZI.find(soz) ?: return null
        val aday = BAGLAC.findAll(soz, (bas.range.last - 1).coerceAtLeast(0)).filter { m ->
            m.range.first > bas.range.last - 1 && !(Regex("sonra", RegexOption.IGNORE_CASE).containsMatchIn(m.value) && Regex("[dt][ae]n$").containsMatchIn(soz.substring(0, m.range.first))) &&
                Cizim.istek(hazirla(soz.substring(m.range.last + 1))) == Cizim.Istek.KONULU
        }.toList()
        if (aday.isEmpty()) return null
        val bosMu = { m: MatchResult -> soz.substring(bas.range.last + 1, maxOf(m.range.first, bas.range.last + 1)).none { it.isLetterOrDigit() } }
        val m = aday.firstOrNull(bosMu) ?: aday.firstOrNull { Regex("sonra|ardından|bir de", RegexOption.IGNORE_CASE).containsMatchIn(it.value) } ?: aday.last()
        val yazi = soz.substring(0, m.range.first)
        val resim = soz.substring(m.range.last + 1).trim()
        fun ikisi() = cizim(resim, hazirla(resim))?.let { c -> yazdir(yazi)?.let { birlestir(it, c) } }
        if (bosMu(m)) return ikisi()
        val yer = sade(bas.value).let { if ("mesaj" in it || "sms" in it) "mesaja mı yazayım" else if ("not" in it || "yaz" in it && "akl" !in it) "nota mı yazayım" else "aklımda mı tutayım" }
        return sor("\"${resim.trimEnd('.', '!', '?')}\" kısmını çizeyim mi, yoksa $yer?", serbest = true, hayirDa = true) { _, c ->
            when {
                Regex("\\b(bosver\\w*|vazgec\\w*|iptal|neyse|ikisi de degil)\\b").containsMatchIn(c) -> cevap("Tamam, vazgeçtim.")
                Regex("\\b(hayir|yok|cizme)\\b").containsMatchIn(c) -> yazdir(soz)
                Regex("\\b(ciz\\w*|evet|ayri|ikisi\\w*|olur)\\b").containsMatchIn(c) -> ikisi()
                Regex("\\b(not\\w*|mesaj\\w*|yaz\\w*|akl\\w*|tut\\w*|icinde|oldugu gibi)\\b").containsMatchIn(c) -> yazdir(soz)
                else -> null
            }
        }
    }

    /**
     * "Feneri aç ve bir kedi çiz": işleri yapar, sözün kalanını çizdirir. Kalan bölünmez: "iki kedi ve bir köpek çiz" tek resimdir.
     * Telefonda yapılacak bir iş olduğu belli olmayan parça da resme aittir: "bir ev çiz, bacasını kırmızı yap".
     */
    private fun yapVeCiz(soz: String, resme: Boolean, anlat: (String) -> Unit): ElSonucu? {
        if (YAZI.containsMatchIn(soz)) return null
        // "Açıp koşan bir adam": ikisini de yapan resimdeki adamdır.
        val duz = ULAC.replace(soz) { m -> if (ORTAC.containsMatchIn(hazirla(soz.substring(m.range.last + 1)))) m.value else "${m.groupValues[1]} ve " }
        val isler = ArrayList<String>()
        val resim = StringBuilder()
        var bas = 0
        var baglac = ""
        for (m in BAGLAC.findAll(duz).toList() + null) {
            val p = duz.substring(bas, m?.range?.first ?: duz.length)
            if (telefonIsiMi(hazirla(p), p)) isler += p else if (p.isNotBlank() && !SESLENIS.matches(sade(p))) {
                if (resim.isNotEmpty()) resim.append(baglac)
                resim.append(p.trim())
            }
            if (m != null) { bas = m.range.last + 1; baglac = m.value }
        }
        if (isler.isEmpty() || resim.isEmpty()) return null
        val r = resim.toString()
        val rt = hazirla(r)
        if (Cizim.istek(rt) == null && (sonCizim() == null || !Cizim.degisiklikMi(rt))) return null
        val cikan = isler.map { p -> tek(p, hazirla(p), resme, anlat) as? ElSonucu.Cevap ?: cevap("\"${p.trim()}\" kısmını anlayamadım.") }
        val once = ElSonucu.Cevap(cikan.joinToString(" ") { it.metin }, cikan.any { it.bitir })
        return when (val c = cizim(r, rt)) {
            is ElSonucu.Ciz -> c.copy(once = once)
            is ElSonucu.Cevap -> ElSonucu.Cevap("${once.metin} ${c.metin}", once.bitir)
            else -> once
        }
    }

    private fun telefonIsiMi(t: String, soz: String): Boolean {
        if (Cizim.istek(t) != null || !IS_FIILI.containsMatchIn(t)) return false
        if (Regex("\\bhatirlat").containsMatchIn(t)) return Zaman.gunBul(t, simdi().toLocalDate()) != null || Zaman.sureBul(t) != null || Zaman.saatBul(t, kesin = true) != null
        // "Eline fener yap" resme söylenmiştir; "sesi yüzde otuz yap" telefona.
        if (Regex("\\byap\\w*( misin)?$").containsMatchIn(t)) return Regex("\\b(sesi?|parlaklig\\w*)\\b").containsMatchIn(t)
        if (IS_ADI.containsMatchIn(t)) return true
        if (!Regex("\\b(ac|baslat|calistir)\\w*( misin)?$").containsMatchIn(t)) return false
        val kok = adKoku(soz, "ac|acar|acsana|acabilir|baslat|calistir")
        return (listOf(kok) + hallerden(kok)).any { uygulamaBul(it, telefon.uygulamalar()) != null }
    }

    /** "Feneri aç ve sesi kıs": iki yanı da işse sırayla yapar. */
    private fun ikisiBirden(soz: String, t: String, resme: Boolean, anlat: (String) -> Unit): ElSonucu? {
        if (Regex("^(not|unutma|aklinda|sunu|bunu)\\b|\\b(mesaj|hatirlat\\w*|yaz)\\b").containsMatchIn(t)) return null
        val parca = soz.split(Regex("(?i)\\s+(?:ve|sonra(?: da)?|ardından|bir de)\\s+|\\s*[,;]\\s+")).filter { it.isNotBlank() }
        if (parca.size !in 2..3 || !parca.all { FIIL.containsMatchIn(hazirla(it)) }) return null
        val cikan = ArrayList<ElSonucu.Cevap>()
        for (p in parca) cikan += tek(p, hazirla(p), resme, anlat) as? ElSonucu.Cevap ?: if (cikan.isEmpty()) return null else cevap("\"${p.trim()}\" kısmını anlayamadım.")
        return ElSonucu.Cevap(cikan.joinToString(" ") { it.metin }, cikan.any { it.bitir })
    }

    private fun tek(soz: String, t: String, resme: Boolean, anlat: (String) -> Unit): ElSonucu? =
        (if (YAZI.containsMatchIn(soz)) yazdir(soz) else null) ?: cizim(soz, t) ?: (if (resme) null else resimSor(t)) ?: selam(t) ?: (Metinler.bil(t) ?: Deyimler.bil(t))?.let(::cevap) ?: (Ogretmen.bil(t) ?: Merak.bil(t, simdi().toLocalDate()) { eglence.sec(it) - 1 } ?: Masal.bil(t) { eglence.sec(it) - 1 } ?: Yasam.bil(t) ?: Mutfak.bil(t) ?: Oneri.bil(t, gunluk?.kitaplar().orEmpty()) { eglence.sec(it) - 1 })?.let(::cevap) ?: (if (resme) null else dersSorusu(soz, t)) ?: saatTarih(t, resme) ?: ozet(t) ?: hedefHatirlat(t) ?: karneIsi(t) ?: gunluk?.yap(soz, t)?.let(::cevap) ?: (if (resme) null else dogdum(t)) ?: (if (resme) null else Hatira(hafiza, simdi).yap(soz, t))?.let(::cevap) ?: kart(soz, t) ?: (if ("ortak" in t) tatil(t) else null) ?: okulIsi(soz, t) ?: gunSay(t) ?: yardim(t) ?: tekrar(t) ?: eglen(t, soz) ?: ertele(t) ?: hatirla(soz, t) ?: paylas(t) ?: alisveris(soz, t) ?: not(soz, t) ?: unutma(soz, t) ?: kendi(soz, t) ?: alarm(t) ?: calisma(t) ?: sayac(t) ?: fener(t) ?: muzik(t) ?: ses(t)
            ?: durum(t) ?: birim(t) ?: gunes(t, anlat) ?: havaSor(soz, t, anlat) ?: doviz(t, anlat) ?: (if (soz.any { it in "<>≤≥²³√^" }) null else hesap(t)) ?: harita(soz, t) ?: youtube(soz, t) ?: arama(soz, t, anlat)
            ?: numara(t) ?: mesaj(soz) ?: kisiAra(soz, t) ?: telefonAyari(t) ?: kamera(t) ?: ac(soz, t) ?: kapat(soz, t) ?: if (resme) null else guncel(soz, t, anlat) ?: bilgi(soz, t, anlat)

    /** Bir şey sorar; [serbest]: cevap ne olursa olsun kabul edilir, değilse komut gibi görünen söz yeni iştir. [hayirDa]: "hayır" vazgeçmek değil, cevaptır. */
    private fun sor(metin: String, serbest: Boolean = false, hayirDa: Boolean = false, sonra: (soz: String, t: String) -> ElSonucu?): ElSonucu {
        bekleyen = Bekleyen(simdi(), serbest, hayirDa, sonra)
        return cevap(metin)
    }

    private fun cevap(metin: String) = ElSonucu.Cevap(metin)
    private fun yapildi(oldu: Boolean, metin: String, olmadi: String) = cevap(if (oldu) metin else olmadi)
    private fun acildi(oldu: Boolean, metin: String, olmadi: String = ACILMADI) = ElSonucu.Cevap(if (oldu) metin else olmadi, bitir = oldu)

    /** Listeden sözle seçer: "son", "ikinci", "ilaç". Söz boşsa hepsi. */
    private fun <T> sec(l: List<T>, ne: String, yazi: (T) -> String): List<T> {
        val sozler = ne.split(' ').filter { it.isNotEmpty() && it !in SECME_DISI }
        if (sozler.isEmpty()) return l
        if (sozler.any { it.startsWith("hepsi") }) return l
        val s = sozler[0]
        val yer = when {
            s.startsWith("son") && s.length < 7 -> l.lastIndex
            s == "ilk" || s == "ilki" || s == "ilkini" || s.startsWith("birinci") -> 0
            s.startsWith("ikinci") -> 1
            s.startsWith("ucuncu") -> 2
            else -> s.toIntOrNull()?.minus(1)
        }
        if (yer != null && sozler.size == 1) return listOfNotNull(l.getOrNull(yer))
        return l.filter { x -> sade(yazi(x)).split(' ').let { m -> sozler.all { s -> m.any { benzer(s, it) } } } }
    }

    /** "ilaç" ile "ilacımı", "ekmek" ile "ekmeği" aynı sözdür. */
    private fun benzer(a: String, b: String): Boolean {
        val ortak = a.commonPrefixWith(b).length
        val kisa = minOf(a.length, b.length)
        return a == b || ortak >= 3 && ortak >= kisa || ortak >= 4 && ortak >= kisa - 1
    }

    /** Söylenene uyanı siler; birkaç tane uyuyorsa hangisi olduğunu sorar, yanlışını silmez. */
    private fun <T> birini(l: List<T>, ne: String, ad: String, yazi: (T) -> String, sil: (List<T>) -> Unit): ElSonucu {
        val bulunan = sec(l, ne, yazi)
        fun sildim(x: List<T>): ElSonucu {
            sil(x)
            return cevap(if (x.size == 1) "Sildim: ${yazi(x[0])}." else "${x.size} $ad sildim.")
        }
        return when (bulunan.size) {
            0 -> cevap("Böyle bir $ad bulamadım.")
            1 -> sildim(bulunan)
            else -> sor("Hangisini sileyim: ${bulunan.take(5).joinToString("; ", transform = yazi)}?", serbest = true) { _, c -> sec(bulunan, c, yazi).takeIf { it.size == 1 || Regex("\\bhepsi").containsMatchIn(c) }?.let(::sildim) }
        }
    }

    /** "Hedefimi akşam hatırlat", "her akşam 9'da hedefimi hatırlat", "hedef hatırlatmasını kapat". Bildirim yalnız eksik kalan günde gelir. */
    private fun hedefHatirlat(t: String): ElSonucu? {
        if (gunluk == null || !Regex("\\bhedef\\w* .*\\b(?:hatirlat\\w*|bildir\\w*)|\\bhedef\\w* hatirlat\\w*|\\bhatirlat\\w* hedef\\w*").containsMatchIn(t) || t.split(' ').size > 8) return null
        val kurulu = hatirlaticilar.hepsi().filter { it.metin == Okul.HEDEF }
        if (Regex("\\b(?:kapat|sil|iptal|istemiyorum|hatirlatma|birak|kaldir)\\b").containsMatchIn(t)) {
            kurulu.forEach { hatirlaticilar.sil(it.no) }
            return cevap(if (kurulu.isEmpty()) "Kurulu bir hedef hatırlatman yok zaten." else "Tamam, hedefini artık hatırlatmam.")
        }
        if (gunluk.hedefler().isEmpty()) return cevap("Günlük bir hedefin yok. Önce \"Günlük hedefim 50 soru\" de, sonra hatırlatırım.")
        val gunler = Zaman.tekrarBul(t).ifEmpty { DayOfWeek.entries }
        val s = Zaman.saatBul(t, kesin = true)?.let(Zaman::gunduz) ?: Zaman.Saat(20, 0, true)
        kurulu.forEach { hatirlaticilar.sil(it.no) }
        val duyulur = hatirlaticilar.ekle(Zaman.siradaki(gunler, java.time.LocalTime.of(s.saat, s.dakika), simdi()), Okul.HEDEF, gunler)
        return cevap("Tamam, ${Zaman.tekrarYaz(gunler)} saat ${s.yazi} hedefinden kalanı bildiririm. Tutturduğun gün susarım." + if (duyulur) "" else BILDIRIM_YOK)
    }

    /** "Her sabah yedi buçukta günün özetini söyle", "günün özetini kapat". */
    private fun ozet(t: String): ElSonucu? {
        if (okul == null || !Regex("\\b(?:gunun|gunluk|gunumun|sabah|aksam) ozet\\w*|\\b(?:gunumu|programimi|derslerimi)\\b|\\b(?:bugun|yarin) (?:ne|neler) (?:var|oldugunu|yapacagimi)\\b").containsMatchIn(t)) return null
        val kurulu = hatirlaticilar.hepsi().filter { it.metin == Okul.OZET }
        if (Regex("(?:.* )?ozet\\w* (?:artik )?(?:kapat|sil|iptal et|istemiyorum|verme|soyleme|gonderme|birak)\\w*(?: misin)?").matches(t)) {
            kurulu.forEach { hatirlaticilar.sil(it.no) }
            return cevap(if (kurulu.isEmpty()) "Kurulu bir özetin yok zaten." else "Tamam, artık özet göndermem.")
        }
        if (Regex("(?:bana )?(?:gunun|gunluk) ozeti\\w*(?: (?:ne|nedir|soyle\\w*|oku\\w*|ver\\w*))?(?: misin)?").matches(t)) return cevap(okul.ozetYaz() ?: "Bugün için bana söylediğin bir şey yok.")
        if (!Regex("\\b(?:her|hafta ici|gunleri)\\b").containsMatchIn(t) || !Regex("\\b(?:soyle|oku|anlat|hatirlat|bildir|ver|gonder|yolla|kur)\\w*(?: misin)?$").containsMatchIn(t)) return null
        val gunler = Zaman.tekrarBul(t).ifEmpty { DayOfWeek.entries }
        val s = (Zaman.saatBul(t, kesin = true)?.let(Zaman::gunduz) ?: Zaman.vakitBul(t).takeIf { "aksam" in t || "gece" in t }) ?: Zaman.Saat(7, 30, true)
        kurulu.forEach { hatirlaticilar.sil(it.no) }
        val duyulur = hatirlaticilar.ekle(Zaman.siradaki(gunler, java.time.LocalTime.of(s.saat, s.dakika), simdi()), Okul.OZET, gunler)
        return cevap("Tamam, ${Zaman.tekrarYaz(gunler)} saat ${s.yazi} ${if (s.saat >= 18) "yarının" else "günün"} özetini bildiririm: dersler, sınavlar, randevular. Boş günde susarım." + if (duyulur) "" else BILDIRIM_YOK)
    }

    /** Yazdığı notlarda o ders geçiyorsa "fizik notlarım" onlardır. */
    private fun karneIsi(t: String): ElSonucu? = if (Regex("\\w+ notlarim\\w*(?: \\w+)?").matches(t) && !Regex("(?:sinav|ders) .*").matches(t) && notlar.oku().any { t.substringBefore(' ') in sade(it).split(' ') }) null else karne?.yap(t)?.let(::cevap)

    private fun okulIsi(soz: String, t: String): ElSonucu? {
        val o = okul ?: return null
        o.silinecek(t)?.let { l -> return birini(l, "", "iş", o::isYaz) { x -> x.forEach(o::sil) } }
        return o.yap(soz, t)?.let(::cevap)
    }

    /** "Doğum günüm 5 Mayıs 2010": yılı hafızaya, günü takvime yazılır; "kaç yaşındayım" ve "burcum ne" buradan bilinir. */
    private fun dogdum(t: String): ElSonucu? {
        val bugun = simdi().toLocalDate()
        Regex("(?:ben |benim )?(?:dogum (?:gunum|tarihim) )?(\\d{1,2}) (\\w+?) ((?:19|20)\\d\\d)(?: ?(?:de|da|te|ta))?(?: (?:dogumluyum|dogdum|tarihinde dogdum|benim dogum gunum|dogum gunum|dogum tarihim))?").matchEntire(t)?.takeIf { "dogdum" in t || "dogumluyum" in t || "dogum gunum" in t || "dogum tarihim" in t }?.let { m ->
            val ay = AY_ADI.indexOf(m.groupValues[2]) + 1
            val g = try { LocalDate.of(m.groupValues[3].toInt(), ay, m.groupValues[1].toInt()) } catch (_: java.time.DateTimeException) { return null }
            if (g > bugun || g.year < bugun.year - 110) return null
            val satir = "$DOGUM ${g.format(DateTimeFormatter.ofPattern("d MMMM yyyy", TR))}"
            val kalan = hafiza.oku().filterNot { it.startsWith(DOGUM) }
            if (kalan.size >= EN_COK_HAFIZA) return cevap("Aklım doldu. \"Aklımdakiler\"den birkaçını silersen yazarım.")
            hafiza.yaz(kalan + satir)
            val gun = okul?.yap("Doğum günüm ${g.dayOfMonth} ${AY_YAZI[ay - 1]}", "dogum gunum ${g.dayOfMonth} ${AY_ADI[ay - 1]}")
            return cevap("${java.time.Period.between(g, bugun).years} yaşındasın. " + (gun ?: "Aklımda tutuyorum."))
        }
        val yas = Regex("(?:sence )?(?:ben )?kac yasinday(?:im|dim)(?: ben)?|yasim kac(?:ti)?|(?:ben )?kac yasina (?:girecegim|basacagim)").matches(t)
        val burc = Regex("(?:benim )?burcum (?:ne|nedir|neydi|hangisi)|ben hangi burcum").matches(t)
        if (!yas && !burc) return null
        val yazi = hafiza.oku().lastOrNull { it.startsWith(DOGUM) }?.substringAfter("$DOGUM ")
        val g = yazi?.let { try { LocalDate.parse(it, DateTimeFormatter.ofPattern("d MMMM yyyy", TR)) } catch (_: java.time.DateTimeException) { null } }
        if (burc) {
            val gun = g ?: okul?.isler()?.firstOrNull { it.yillik && it.ad == "senin doğum günün" }?.gun
            return cevap(gun?.let { Merak.bil("${it.dayOfMonth} ${AY_ADI[it.monthValue - 1]} burcum ne", bugun) { 0 } } ?: "Doğum gününü bilmiyorum. \"Doğum günüm 5 Mayıs 2010\" dersen söylerim.")
        }
        val kac = java.time.Period.between(g ?: return cevap("Bana söylememiştin. \"Doğum günüm 5 Mayıs 2010\" dersen hesaplar, doğum gününü de unutmam."), bugun).years
        return cevap(if ("yasina" in t) "Doğum gününde ${kac + 1} yaşına gireceksin." else "$kac yaşındasın.")
    }

    // --- resim ---
    private fun cizim(soz: String, t: String): ElSonucu? {
        val eski = sonCizim()
        val istek = Cizim.istek(t)
        val degisiklik = eski != null && Cizim.degisiklikMi(t)
        return when {
            istek == null && !degisiklik -> if (Regex("\\bduvar kagi\\w+\\b.*\\b(yap|ayarla|koy|degistir)\\w*").containsMatchIn(t)) cevap("Duvar kağıdını ben değiştiremiyorum. Resmi galeriye kaydet, oradan duvar kağıdı yapabilirsin.") else null
            Cizim.uygunsuz(soz) -> cevap("Bunu çizemem. Başka bir şey iste, onu çizeyim.")
            degisiklik || istek == Cizim.Istek.KONULU -> ElSonucu.Ciz(soz, eski?.takeIf { Cizim.ayniMi(t) })
            else -> sor("Çizerim! Ne çizeyim?") { c, ct ->
                if (Regex("(?:bilm(?!ece)\\w+|fark ?etmez|sen (?:sec|bil)\\w*|ne istersen|surpriz|herhangi).*").matches(ct)) ElSonucu.Ciz(Cizim.FIKIRLER.random(), null)
                else if (Cizim.uygunsuz(c)) cevap("Bunu çizemem. Başka bir şey iste, onu çizeyim.")
                else ElSonucu.Ciz(c, null)
            }
        }
    }

    private fun resimSor(t: String): ElSonucu? =
        if (Regex("(sen )?(sana )?(1 |bir |bu )?(foto|resim|resm|gorsel)\\w* ((\\w+ )?(\\w+(abil|ebil)(ir|iyor)|goruyor|anliyor|taniyor) m[iu]s[iu]n.*|(nasil |nereden )?(gonder|at|yolla|ekle|yukle|goster)\\w*(sem|sam|eyim|ayim|iyorum|ebilir miyim|abilir miyim|rim)\\b.*)").matches(t)) {
            cevap("Bakarım! Sohbette yazı alanının solundaki resim düğmesine dokun ya da bir fotoğrafı \"Paylaş\"tan bana gönder.")
        } else {
            null
        }

    // --- saat, tarih, hesap ---
    private fun selam(t: String): ElSonucu? {
        Sozler.selam(t, ayar().isim, simdi(), { eglence.sec(it) - 1 }) { okul?.gunYaz(it) }?.let { return ElSonucu.Cevap(it, bitir = Sozler.vedaMi(t)) }
        if (Regex("(?:konuyu degistir\\w*|(?:hadi )?baska (?:bir )?(?:sey|seyler|konu)\\w* konusalim|(?:bana )?(?:bir )?konu (?:ac|bul|soyle)\\w*|ne konusalim|canim (?:cok )?sikiliyor konusalim)(?: misin| mi)?").matches(t)) return cevap(Sozler.KONULAR[eglence.sec(Sozler.KONULAR.size) - 1])
        Sozler.kisa(t, sonSoz()?.contains('?') == true)?.let { return cevap(it) }
        return if (SEVIN.matches(t) && telefon.sevin()) cevap("Hop! Bak, zıplıyorum.") else null
    }

    private fun saatTarih(t: String, resme: Boolean): ElSonucu? {
        if (resme && Regex("(son \\w+ )?tarihi (ne|kac)").matches(t)) return null
        val z = simdi()
        (Sozler.saatFarki(t, z) ?: Sozler.kdv(t))?.let { return cevap(it) }
        if (Regex("(simdi |su an )?saat kac( oldu)?( acaba)?|saati? soyle.*").matches(t)) return cevap("Saat ${z.format(DateTimeFormatter.ofPattern("H.mm"))}.")
        Sozler.dunyaSaati(t, z)?.let { return cevap(it) }
        val gunSorusu = "(?:ayin kaci\\w*|gunlerden ne\\w*|hangi gun\\w*|ne gunu\\w*|hangi gune (?:denk )?gel\\w*|ayin kacina (?:denk )?gel\\w*)"
        Regex("(?:gecen|gecen haftaki) (\\w+)(?: gunu)? $gunSorusu").matchEntire(t)?.let { m -> Zaman.GUNLER[m.groupValues[1]]?.let { return cevap("Geçen ${gunYaz(z.toLocalDate().with(java.time.temporal.TemporalAdjusters.previous(it)))}.") } }
        Regex("((?:haftaya )?\\w+|\\d{1,2} \\w+)(?: gunu)? $gunSorusu").matchEntire(t)?.let { m ->
            if (m.groupValues[1] !in setOf("bugun", "dun", "yarin")) Zaman.gunBul(m.groupValues[1], z.toLocalDate())?.let { return cevap("${gunYaz(it)}.") }
        }
        if (Regex("(bugun )?(gunlerden ne|ayin kaci|hangi gun(deyiz)?|tarih ne|ne gunu)|(bugunun )?tarihi? (ne|kac)").matches(t)) {
            return cevap("Bugün ${gunYaz(z.toLocalDate())}.")
        }
        Regex("(\\d{1,3}) (hafta|ay|yil) (sonra|once)(?:si|sinin)? (?:bugun )?(?:gunlerden ne|ayin kaci|hangi gun|hangi tarih|tarih ne|ne gun)\\w*(?: .{0,12})?").matchEntire(t)?.let { m ->
            val n = m.groupValues[1].toLong() * if (m.groupValues[3] == "once") -1 else 1
            val gun = simdi().toLocalDate().let { when (m.groupValues[2]) { "hafta" -> it.plusWeeks(n); "ay" -> it.plusMonths(n); else -> it.plusYears(n) } }
            return cevap(gun.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE.", TR)))
        }
        Regex("(\\d{1,4}) gun (sonra|once)(?:si|sinin)? (?:gunlerden ne|ayin kaci|hangi gun|hangi tarih|tarih ne|ne gun).*").matchEntire(t)?.let { m ->
            val n = m.groupValues[1].toLong().let { if (m.groupValues[2] == "once") -it else it }
            return cevap("${m.groupValues[1]} gün ${if (n < 0) "önce" else "sonra"}: ${gunYaz(z.toLocalDate().plusDays(n))}.")
        }
        Regex("dun(?:ku tarih)? (?:gunlerden ne|ayin kaci|hangi gun|ne gunu|neydi).*").matchEntire(t)?.let { return cevap("Dün ${gunYaz(z.toLocalDate().minusDays(1))}.") }
        Regex("(?:ben )?((?:19|20)\\d\\d) (?:dogumlu\\w*|de dogdum|da dogdum|te dogdum|ta dogdum) .*kac yas\\w*.*").matchEntire(t)?.let { m ->
            val y = z.year - m.groupValues[1].toInt()
            if (y in 1..120) return cevap("Bu yılki doğum günün geçtiyse $y, geçmediyse ${y - 1} yaşındasın.")
        }
        Regex("(?:ben )?kac yasinda(?:yim|olurum) ((?:19|20)\\d\\d) (?:dogumlu\\w*|de dogdum|da dogdum|te dogdum|ta dogdum)").matchEntire(t)?.let { m ->
            val y = z.year - m.groupValues[1].toInt()
            if (y in 1..120) return cevap("Bu yılki doğum günün geçtiyse $y, geçmediyse ${y - 1} yaşındasın.")
        }
        // "5 Mayıs 2010 hangi gündü".
        Regex("(\\d{1,2}) (\\w+) (1[6-9]\\d\\d|2\\d\\d\\d)(?: tarihi)? (?:hangi gun\\w*|gunlerden ne\\w*|ne gunu?\\w*|hangi gune (?:denk )?gel\\w*)").matchEntire(t)?.let { m ->
            val ay = java.time.Month.entries.find { sade(it.getDisplayName(java.time.format.TextStyle.FULL, TR)) == m.groupValues[2] } ?: return@let
            val g = try { LocalDate.of(m.groupValues[3].toInt(), ay, m.groupValues[1].toInt()) } catch (e: java.time.DateTimeException) { return cevap("Öyle bir gün yok.") }
            return cevap("${gunYaz(g)}.")
        }
        Regex("(\\d{1,4}) (gun|hafta|ay) (sonra|once)").matchEntire(t)?.let { m ->
            val n = m.groupValues[1].toLong().let { if (m.groupValues[3] == "once") -it else it }
            val b = z.toLocalDate()
            return cevap("${gunYaz(when (m.groupValues[2]) { "gun" -> b.plusDays(n); "hafta" -> b.plusWeeks(n); else -> b.plusMonths(n) })}.")
        }
        Regex("yarin (gunlerden ne|ayin kaci|hangi gun|ne gunu).*").matchEntire(t)?.let { return cevap("Yarın ${gunYaz(z.toLocalDate().plusDays(1))}.") }
        return null
    }

    /** "Yılbaşına kaç gün var", "15 ocağa kaç gün kaldı". Bayram gibi her yıl değişen günleri bilmez. */
    private fun gunSay(t: String): ElSonucu? {
        simdi().toLocalDate().let { OzelGunler.tarihte(t, it) ?: OzelGunler.ozel(t, it) }?.let { return cevap(it) }
        tatil(t)?.let { return it }
        val m = Regex("(.+?) (?:kac (?:gun|hafta) (?:var|kaldi|sonra)|(?:daha )?kac (?:gun|hafta)|ne kadar (?:var|kaldi))").matchEntire(t) ?: Regex("kac (?:gun|hafta) (?:var|kaldi|sonra) (.+)").matchEntire(t) ?: return null
        val ne = m.groupValues[1]
        val bugun = simdi().toLocalDate()
        val g = OzelGunler.bul(ne, bugun)?.second ?: Zaman.gunBul(ne, bugun) ?: return null
        val n = java.time.temporal.ChronoUnit.DAYS.between(bugun, g)
        return cevap(if (n == 0L) "O gün bugün!" else "${gunSayisi(n, t)} var: ${gunYaz(g)}.")
    }

    private fun gunSayisi(n: Long, t: String) = "$n gün" + if ("hafta" in t && "hafta son" !in t && n >= 7) " (${n / 7} hafta${if (n % 7 == 0L) "" else " ${n % 7} gün"})" else ""

    /** Her yıl değişen günler: yalnız açıklanmış olanlar bilinir (Diyanet 2027 takvimi, MEB 2026-2027 çalışma takvimi). */
    private fun tatil(t: String): ElSonucu? {
        if (Regex("(?:(?:daha )?kac gun sonra tatil(?: var)?|tatile (?:daha )?(?:kac gun|ne kadar)(?: (?:var|kaldi))?|(?:kac gun|ne kadar) (?:kaldi|var) tatile|tatil(?:e)? ne zaman(?: girecegiz| girer)?|(?:ilk|en yakin|bir sonraki|sonraki|siradaki) (?:resmi )?tatil (?:ne zaman|hangi gun|ne))").matches(t)) {
            val bugun = simdi().toLocalDate()
            val (g, ad) = OkulTatili.siradaki(bugun) ?: return null
            val n = java.time.temporal.ChronoUnit.DAYS.between(bugun, g)
            return cevap("Hafta sonlarını saymazsak ilk tatil $ad: ${gunYaz(g)}. $n gün var.")
        }
        val kac = Regex("\\bkac (?:gun|hafta)\\b|\\bne kadar (?:var|kaldi)$").containsMatchIn(t)
        if (!kac && !Regex("^karne gunu$|\\bne zaman( basliyor| bitiyor| baslayacak| bitecek| bitiyo| biter| baslar| basliyo| acil\\w*| kapan\\w*| yapilacak| olacak| al(?:acagiz|acagim|iyoruz|iriz)| verilecek| verilir| dagitil\\w*)?$|\\b(?:hangi gun|(?:ayin )?kacinda)$").containsMatchIn(t) || t.split(' ').size > 8) return null
        val bugun = simdi().toLocalDate()
        val g = TATILLER.filter { it.soz.containsMatchIn(t) }.flatMap { x -> x.gunler.map { x.ad to LocalDate.parse(it) } }.filter { it.second >= bugun }.minByOrNull { it.second } ?: (if (kac) null else OzelGunler.bul(t, bugun)) ?: return null
        val n = java.time.temporal.ChronoUnit.DAYS.between(bugun, g.second)
        return cevap("${g.first} ${gunYaz(g.second)}. " + if (n == 0L) "Bugün!" else "$n gün var.")
    }

    private class Tatil(soz: String, val ad: String, vararg val gunler: String) { val soz = Regex(soz) }

    /** "5 mil kaç kilometre", "70 inç kaç santim". */
    private fun birim(t: String): ElSonucu? {
        Regex("(bir|\\d+|yarim) duzine (?:kac|ne kadar)(?: (?:eder|tane|adet|yapar))?").matchEntire(t)?.let { return cevap("${when (val n = it.groupValues[1]) { "bir" -> 12; "yarim" -> 6; else -> n.toLong() * 12 }} tane.") }
        // Mutfak ölçüsü yaklaşıktır: aynı bardağa undan az, şekerden çok gram girer.
        Regex("(bir|yarim|\\d+(?:[.,]\\d+)?) (gram|gr|su bardagi|bardak) (un|toz seker|seker|pirinc|pudra sekeri|bulgur|mercimek) (?:kac|ne kadar) (su bardagi|bardak|gram|gr)(?: (?:eder|yapar|olur))?").matchEntire(t)?.let { x ->
            val (n, birim, ne, hedef) = x.destructured
            val gram = BARDAK.getValue(ne); val s = when (n) { "bir" -> 1.0; "yarim" -> 0.5; else -> n.replace(',', '.').toDouble() }
            fun yaz(d: Double) = java.math.BigDecimal(d).setScale(1, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
            if (birim.startsWith("g") == hedef.startsWith("g")) return null
            return cevap(if (birim.startsWith("g")) "Yaklaşık ${yaz(s / gram)} su bardağı; bir bardağa $gram gram kadar girer." else "Yaklaşık ${yaz(s * gram)} gram.")
        }
        val m = Regex("(bir|yarim|ceyrek|\\d+(?:[.,]\\d+)?)( bucuk)? (.+?)(?:(?<=yil|gun|saat|hafta|dakika)(?:da|de|ta|te))? (?:kac|ne kadar) (.+?)(?: (?:eder|yapar|ediyor|yapiyor|olur|var|vardir))?").matchEntire(t) ?: return null
        val a = BIRIMLER.find { it.ad.matches(m.groupValues[3]) } ?: return null
        val b = BIRIMLER.find { it.ad.matches(m.groupValues[4]) } ?: return null
        if (a.tur != b.tur || a === b) return null
        val n = (when (val s = m.groupValues[1]) { "bir" -> 1.0; "yarim" -> 0.5; "ceyrek" -> 0.25; else -> s.replace(',', '.').toDouble() }) + if (m.groupValues[2].isEmpty()) 0.0 else 0.5
        val v = (n * a.kat + a.kay - b.kay) / b.kat
        fun yaz(d: Double) = java.math.BigDecimal(d).round(java.math.MathContext(if (Math.abs(d) >= 1000) 7 else 4, java.math.RoundingMode.HALF_UP)).stripTrailingZeros().toPlainString().replace('.', ',')
        return cevap("${yaz(n)} ${a.yazi} ${yaz(v)} ${b.yazi}.")
    }

    /** [kat] ve [kay] türün temel birimine çevirir. */
    private class Birim(val tur: Char, ad: String, val yazi: String, val kat: Double, val kay: Double = 0.0) { val ad = Regex(ad) }

    private fun gunYaz(g: LocalDate) = g.format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", TR))

    private fun hesap(t: String): ElSonucu? {
        fun sayi(s: String) = s.replace(',', '.').toDouble()
        fun yaz(d: Double) = java.math.BigDecimal(d).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
        val sayilar = SAYI.findAll(t).map { sayi(it.value) }.toList()
        Regex("(?:vucut kitle (?:indeks|endeks)\\w*|vki).*|.* (?:vucut kitle (?:indeks|endeks)\\w*|vki)\\b.*").matches(t).takeIf { it }?.let {
            val boy = sayilar.firstOrNull { it in 1.0..2.3 } ?: sayilar.firstOrNull { it in 100.0..230.0 && it != sayilar.firstOrNull { k -> k in 25.0..99.9 } }?.div(100)
            val kilo = sayilar.firstOrNull { it in 25.0..250.0 && it != boy && it != boy?.times(100) }
            if (boy == null || kilo == null) return cevap("Kilonu ve boyunu söyle: \"70 kilo 175 santim vücut kitle indeksim kaç?\"")
            return cevap("Vücut kitle indeksin ${java.math.BigDecimal(kilo / boy / boy).setScale(1, java.math.RoundingMode.HALF_UP).toString().replace('.', ',')}. Yetişkinlerde 18,5 ile 25 arası olağan sayılır; çocuk ve gençlerde yaşa göre bakılır.")
        }
        Regex("($SAYI)(?: \\w{1,3})? (?:(yarisi)|ceyregi|(?:(\\d{1,3})|uc)(?: ?(?:te|de|ta|da))? (\\d{1,3}|bir|iki|uc|dord)(?:i|si|u)?)(?: (?:kac|nedir|ne|kac eder))?").matchEntire(t)?.let { m ->
            val (_, yari, payda, pay) = m.destructured
            if (payda == "0") return null
            return cevap("Sonuç ${yaz(sayilar[0] * if (yari.isNotEmpty()) 0.5 else if (pay.isEmpty()) 0.25 else (pay.toDoubleOrNull() ?: mapOf("iki" to 2.0, "uc" to 3.0, "dord" to 4.0)[pay] ?: 1.0) / payda.ifEmpty { "3" }.toDouble())}.")
        }
        Regex("(?:hesabi )?($SAYI) (?:lira\\w*|tl\\w*)(?: hesabi)? (\\d{1,3}) kisi\\w*(?: (?:bol\\w*|kac\\w*|ne kadar)(?: .*)?)?|(?:hesabi )?(\\d{1,3}) kisi\\w* bol\\w* ($SAYI)(?: (?:lira|tl))?").matchEntire(t)?.let { m ->
            val (a, k1, k2, b) = m.destructured
            val kisi = (k1 + k2).toInt()
            if (kisi > 0) return cevap("Kişi başı ${yaz(sayi(a + b) / kisi)} lira.")
        }
        if (Regex("pi (?:sayisi|sayisinin degeri)?(?: ?(?:kac\\w*|nedir|ne))?").matches(t) && t != "pi ") return cevap("Pi yaklaşık 3,14159.")
        Regex("(\\d{4}) artik yil(?: mi)?(?:dir)?|artik yil mi (\\d{4})").matchEntire(t)?.let { m -> val y = (m.groupValues[1] + m.groupValues[2]).toLong(); return cevap("$y artık yıl${if (java.time.Year.isLeap(y)) "" else " değil"}.") }
        Regex("(?:1 den |birden )?(\\d{1,2}) ?(?:a|e|ya|ye) kadar say\\w*(?: misin)?").matchEntire(t)?.let { m -> val n = m.groupValues[1].toInt(); if (n in 2..30) return cevap((1..n).joinToString()) }
        Regex("(\\d{1,2}) ?(?:dan|den|tan|ten) geri(?:ye)? (?:dogru )?say\\w*(?: misin)?|geri(?:ye)? (?:dogru )?say\\w* (\\d{1,2})(?: ?(?:dan|den|tan|ten))?").matchEntire(t)?.let { m -> val n = (m.groupValues[1] + m.groupValues[2]).toInt(); if (n in 2..30) return cevap((n downTo 1).joinToString() + ". Bitti!") }
        // "350 lira yüzde 20 indirimle ne kadar", "yüzde 10 zamla 200 lira".
        Regex("(?:yuzde|%) ?($SAYI)(?: ?(?:lik|luk))? (indirim|zam)\\w*").find(t)?.takeIf { sayilar.size == 2 }?.let { m ->
            val oran = sayi(m.groupValues[1])
            val fiyat = SAYI.findAll(t.removeRange(m.range)).firstOrNull()?.let { sayi(it.value) } ?: return null
            return cevap("Yüzde ${yaz(oran)} ${if (m.groupValues[2] == "zam") "zamla ${yaz(fiyat * (1 + oran / 100))}" else "indirimle ${yaz(fiyat * (1 - oran / 100))}"} eder.")
        }
        // "2 yazılım 60 ve 70, ortalamam kaç": baştaki 2 not değil, notların sayısıdır.
        Regex("(?:benim )?(\\d) (?:yazili|sinav|not|ders)\\w* (.*\\bortalama.*)").matchEntire(t)?.let { m ->
            val l = SAYI.findAll(m.groupValues[2]).map { sayi(it.value) }.toList()
            if (l.size >= 2 && l.size == m.groupValues[1].toInt()) return cevap("Ortalaması ${yaz(l.average())}.")
        }
        if (Regex("\\bortalama").containsMatchIn(t) && sayilar.size >= 2 && SAYI.replace(t, " ").split(' ').all { it in ORTALAMA_SOZU }) return cevap("Ortalaması ${yaz(sayilar.average())}.")
        Regex("(?:(?:karekok|kok) ($SAYI)|($SAYI)(?: \\w{1,3})? karekoku)(?: (?:kac|nedir|ne).*)?").matchEntire(t)?.let { return cevap("Karekökü ${yaz(Math.sqrt(sayilar[0]))}.") }
        Regex("($SAYI)(?: \\w{1,3})? (karesi|kupu)(?: (?:kac|nedir|ne).*)?").matchEntire(t)?.let { m -> return cevap("${if (m.groupValues[2] == "kupu") "Küpü" else "Karesi"} ${yaz(Math.pow(sayilar[0], if (m.groupValues[2] == "kupu") 3.0 else 2.0))}.") }
        Regex("(\\d{1,4}) (?:uzeri|ussu) (\\d{1,2})(?: (?:kac|nedir|ne).*)?").matchEntire(t)?.let { m -> return cevap("Sonuç ${m.groupValues[1].toBigInteger().pow(m.groupValues[2].toInt())}.") }
        // "144'ü 12'ye böl", "12 ile 13'ü çarp", "50'den 18 çıkar", "45'in 3 katı".
        val ek = "(?: ?(?:i|u|yi|yu|e|a|ye|ya|den|dan|ten|tan|in|un|nin|nun))?"
        val kac = "(?: (?:kac\\w*|ne|nedir|eder|yapar|kalir))*"
        for ((soz, islem) in listOf(
            "($SAYI)$ek ($SAYI)$ek bol\\w*" to "/", "($SAYI)$ek (?:(?:ile|ve) )?($SAYI)$ek(?: ile)? carp\\w*" to "*", "($SAYI)$ek (?:(?:ile|ve) )?($SAYI)$ek topla\\w*" to "+",
            "($SAYI) ?(?:den|dan|ten|tan) ($SAYI)$ek (?:cikar\\w*|cikinca|eksilt\\w*)" to "-", "($SAYI) ?(?:e|a|ye|ya) ($SAYI) (?:ekle\\w*|ilave et\\w*)" to "+", "($SAYI) ?(?:in|un|nin|nun) ($SAYI) kati" to "*",
        )) Regex("$soz$kac(?: misin)?").matchEntire(t)?.let { m ->
            return hesap("${m.groupValues[1]} $islem ${m.groupValues[2]}".replace(',', '.'))
        }
        var s = t.replace(Regex("\\b(kac eder|kac yapar|kac|eder|ne eder|esittir|hesapla|nedir|sonucu|ne)\\b"), " ")
        s = s.replace(Regex("(\\d) (?:in|un|nin|nun) yuzde (?:si |i |u )?(\\d+)(?: ?(?:si|i|u|sini|ini))?(?= |$)"), "$1 * $2 / 100")
            .replace(Regex("(\\d) in yuzde"), "$1 yuzde")
            .replace(Regex("\\b(?:arti|toplam)\\b"), "+").replace(Regex("\\b(?:eksi|cikar)\\b"), "-")
            .replace(Regex("\\b(?:carpi|kere|x)\\b"), "*").replace(Regex("\\b(?:bolu)\\b"), "/")
            .replace(Regex("(?<=\\d) ?x ?(?=\\d)"), "*").replace(",", ".").trim()
        if (!Regex("[-\\d. +*/()]+").matches(s) || !Regex("\\d[ )]*[-+*/][ (]*[-\\d]").containsMatchIn(s)) return null
        val sonuc = try { Hesap(s).coz() } catch (e: IllegalArgumentException) { return null }
        if (!sonuc.isFinite()) return cevap("Sıfıra bölünmez ki.")
        val yazi = java.math.BigDecimal(sonuc).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')
        return cevap("Sonuç $yazi.")
    }

    // --- alarm ve sayaç ---
    private fun alarm(t: String): ElSonucu? {
        if (Regex("(?:.* )?alarm(?:i|lari)? kurma(?: artik| sakin)?").matches(t)) return cevap("Tamam, kurmuyorum.")
        if (Regex("(?:siradaki |ilk |sonraki )?alarm(?:im|i|lar|larim)? (?:saat )?(?:kacta|kaca kurulu|kac|ne zaman(?:a kurulu)?|kurulu mu|var mi)(?: kurulu| calacak| caliyor)?|(?:yarina |yarin )?alarm(?:im)? (?:kurulu mu|var mi)|yarin kacta (?:kalkacagim|uyanacagim)").matches(t)) {
            val z = telefon.siradakiAlarm() ?: return cevap("Kurulu bir alarm göremiyorum. \"Yarın yedide uyandır\" dersen kurarım.")
            // Hatırlatıcılar da alarm gibi kurulur; ilk çalacak olan onlardan biriyse telefonun alarmı görünmez.
            hatirlaticilar.hepsi().firstOrNull { it.zaman.withSecond(0).withNano(0) == z.withSecond(0).withNano(0) }?.let { return cevap("İlk çalacak olan benim hatırlatıcım: ${it.metin}, ${Zaman.anYaz(z, simdi().toLocalDate())}. Telefonun alarmları için \"alarmları göster\" de.") }
            return cevap("Sıradaki alarm ${Zaman.anYaz(z, simdi().toLocalDate())}.")
        }
        if (Regex("(?:yarin |sabah )*(?:erken|erkenden) (?:kalk|uyan)(?:mam|malıyım|maliyim|acagim)(?: (?:lazim|gerek|gerekiyor))?").matches(t)) return sor("Kaçta uyandırayım?") { _, c -> Zaman.saatBul(c)?.let { alarm("sabah ${"%d.%02d".format(it.saat, it.dakika)} uyandir") } }
        if (Regex("\\balarm\\w*\\b.*\\b(kapat\\w*|iptal|sil\\w*|goster\\w*|listele\\w*|neler|var mi|kaldir\\w*)\\b").containsMatchIn(t)) {
            return acildi(telefon.alarmlar(), "Alarmlarını açtım. Kapatmayı oradan yapabilirsin, Android bana bırakmıyor.", ALARM_YOK)
        }
        // "Alarm 7 30", "7 ye alarm", "alarm 6.45": kur demese de belli.
        Regex("(?:(?:yarin|sabah|aksam|bugun) )*(?:alarm (?:(?:yarin|sabah|aksam|saat) )*(\\d{1,2})(?:[ .:](\\d{2}))?|(?:saat )?(\\d{1,2})(?:[.:](\\d{2}))? ?(?:ye|ya|e|a|icin)? (?:bir )?alarm)").matchEntire(t)?.let { m ->
            val s = (m.groupValues[1] + m.groupValues[3]).toInt()
            val d = (m.groupValues[2] + m.groupValues[4]).ifEmpty { "0" }.toInt()
            if (s < 24 && d < 60) alarmSaati(t.replace(Regex("\\d{1,2}(?:[ .:]\\d{2})?.*"), "%d.%02d".format(s, d)))?.let { return it }
        }
        val acik = Regex("\\b(alarm\\w*|uyandir\\w*)\\b").containsMatchIn(t) && Regex("\\b(kur\\w*|ayarla\\w*|uyandir\\w*|koy|ekle)\\b").containsMatchIn(t)
        // Kulak "alarm" sözünü bazen "alan", "ağlarım" duyuyor; saat söylenip "kur" denmişse yine alarmdır.
        val yanlisDuyulan = Regex("\\bkur(ar ?misin|sana|un)?$").containsMatchIn(t) && !Regex("\\b(zamanlayici|sayac|kronometre)").containsMatchIn(t) &&
            Regex("\\b(sabah\\w*|aksam\\w*|yarin|saat|gece|\\d{1,2}[.:]\\d{2}|\\d{1,2} bucu\\w*)\\b").containsMatchIn(t) && Zaman.saatBul(t) != null
        if (!acik && !yanlisDuyulan) return null
        return alarmSaati(t) ?: sor("Saat kaça kurayım?", serbest = true) { _, c ->
            alarmSaati(c) ?: if (Regex("(?:yarin|sabah|aksam|bugun|gece|ogle\\w*|erken|erkenden)(?: (?:sabah|aksam|erken|erkenden|icin))*").matches(c)) sor("Kaçta?") { _, k -> alarmSaati("$c $k") } else null
        }
    }

    private fun alarmSaati(t: String): ElSonucu? {
        val z = simdi()
        Zaman.sureBul(t)?.let { sn ->
            val s = z.plusSeconds(sn.toLong())
            return yapildi(telefon.alarmKur(s.hour, s.minute), "Alarmı ${saatYaz(s.hour, s.minute)} için kurdum.", ALARM_YOK)
        }
        val saat = Zaman.saatBul(t) ?: return null
        val tekrar = Zaman.tekrarBul(t)
        if (tekrar.isNotEmpty()) {
            return yapildi(telefon.alarmKur(saat.saat, saat.dakika, tekrar), "Alarmı ${Zaman.tekrarYaz(tekrar)} ${saat.yazi} için kurdum.", ALARM_YOK)
        }
        val gun = Zaman.gunBul(t, z.toLocalDate())
        // Saat uygulaması tek seferlik alarmı en yakın o saate kurar; başka bir gün istendiyse Tini kendisi hatırlatır.
        val enYakin = z.toLocalDate().atTime(saat.saat, saat.dakika).let { if (it > z) it else it.plusDays(1) }
        if (gun != null && gun != enYakin.toLocalDate()) {
            val a = gun.atTime(saat.saat, saat.dakika)
            if (a <= z) return cevap("${saat.yazi} geçti bile. Başka bir saat söyle.")
            val duyulur = hatirlaticilar.ekle(a, "Alarm")
            return cevap("Saat uygulaması o güne tek seferlik alarm kuramıyor. Onun yerine ${Zaman.anYaz(a, z.toLocalDate())} için hatırlatıcı kurdum." + if (duyulur) "" else BILDIRIM_YOK)
        }
        return yapildi(telefon.alarmKur(saat.saat, saat.dakika), "Alarmı ${saat.yazi} için kurdum.", ALARM_YOK)
    }

    /** "25 dakika ders çalışacağım", "pomodoro başlat": süre bitince mola verdirir. */
    private fun calisma(t: String): ElSonucu? {
        val pomodoro = Regex("(?:bir |bi )?pomodoro\\w*(?: (?:sayaci|baslat|kur|yap|ac)\\w*)*(?: misin)?").matches(t)
        Regex("(?:ben )?(?:(?:aksam|bugun) )*saat (\\d{1,2})(?: (bucug?k?|\\d{2}))?(?: ?(?:ye|ya|e|a|u|una|ine))? kadar (?:ders )?calis(?:acagim|acaz|icam|ayim|iyorum)").matchEntire(t)?.let { m ->
            val s = m.groupValues[1].toInt().takeIf { it in 0..23 } ?: return null
            val dakika = if (m.groupValues[2].startsWith("bucu")) 30 else m.groupValues[2].toIntOrNull()?.takeIf { it < 60 } ?: 0
            val z = simdi()
            // Söylenen saatin önümüzdeki on iki saatteki ilk gelişi: öğleden sonra "8" yirmidir.
            val son = listOf(s, (s + 12) % 24).map { h -> z.withHour(h).withMinute(dakika).withSecond(0).withNano(0).let { if (it <= z) it.plusDays(1) else it } }.let { l -> if (s > 12) l[0] else l.min() }
            val duyulur = hatirlaticilar.ekle(son, "çalışma bitti, eline sağlık")
            return cevap("Kolay gelsin! Saat ${saatYaz(son.hour, son.minute)} olunca haber veririm." + if (duyulur) "" else BILDIRIM_YOK)
        }
        if (Regex("\\b(?:sonra|yarin|dun|her|hafta\\w*|gunu?|gunde|aksam|sabah)\\b").containsMatchIn(t)) return null
        Regex("(?:(\\d{1,2}) (?:dakika|dk)\\w* )?(?:mola (?:ver|baslat|yap)\\w*|mola veriyorum)(?: misin)?").matchEntire(t)?.let { m ->
            val dk = m.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: 5
            val duyulur = hatirlaticilar.ekle(simdi().plusMinutes(dk.toLong()), Okul.MOLA_BITTI)
            return cevap("Mola başladı. $dk dakika sonra çağırırım." + if (duyulur) "" else BILDIRIM_YOK)
        }
        if (!pomodoro && !Regex("(?:.* )?\\d+ (?:bucuk )?(?:dakika|dk|saat)\\w*(?: boyunca)?(?: \\w+){0,3} (?:calis(?:acagim|acaz|icam|ayim|iyorum|ip mola\\w*.*)|(?:ders )?calisma(?:si)? baslat\\w*)").matches(t)) return null
        val sn = if (pomodoro) 1500 else Zaman.sureBul(t) ?: return null
        val duyulur = hatirlaticilar.ekle(simdi().plusSeconds(sn.toLong()), "mola zamanı, eline sağlık")
        return cevap("Kolay gelsin! ${Zaman.sureYaz(sn)} sonra mola vermeni söylerim." + if (duyulur) "" else BILDIRIM_YOK)
    }

    private fun kamera(t: String): ElSonucu? {
        if (!Regex("(?:bir |bi )?(?:fotograf\\w*|foto|selfie|ozcekim|video)(?:mi)? cek\\w*(?: misin)?").matches(t)) return null
        val u = uygulamaBul("kamera", telefon.uygulamalar()) ?: return cevap(ACILMADI)
        return acildi(telefon.ac(u), "Kamerayı açtım, çekmek için düğmeye sen bas.")
    }

    private fun sayac(t: String): ElSonucu? {
        // "3 dakika yumurta için", "15 dakikaya alarm".
        if (Regex("\\d{1,3} (?:dakika|dk)\\w* (?:alarm|\\w+ icin|(?:geri )?say)|geri sayim\\b.*").matches(t)) sayacSuresi(t)?.let { return it }
        if (!Regex("\\b(geri sayim|zamanlayici\\w*|sayac\\w*|haber ver\\w*|say|sure tut\\w*|kronometre\\w*)\\b").containsMatchIn(t)) return null
        if (Zaman.sureBul(t) == null && Regex("\\bkronometre\\w* (kur|baslat|ac)\\w*|^kronometre(?: tut)?$").containsMatchIn(t)) {
            val u = uygulamaBul("saat", telefon.uygulamalar()) ?: return cevap("Kronometreyi ben başlatamıyorum. İstersen süre söyle, sayaç kurayım.")
            return acildi(telefon.ac(u), "Kronometreyi ben başlatamıyorum, ${u.ad} uygulamasını açtım; oradan başlatabilirsin.")
        }
        if (Zaman.sureBul(t) == null && !Regex("\\b(zamanlayici|geri sayim|sayac|kronometre)\\w* (kur|baslat|ac)\\w*").containsMatchIn(t)) return null
        return sayacSuresi(t) ?: sor("Kaç dakika sayayım?", serbest = true) { _, c -> sayacSuresi(c) ?: Regex("(\\d{1,3})").matchEntire(c)?.let { sayacSuresi("$c dakika") } }
    }

    private fun sayacSuresi(t: String): ElSonucu? {
        val sn = Zaman.sureBul(t) ?: return null
        return yapildi(telefon.sayacKur(sn, "Tini"), if ("haber ver" in t) "Tamam, ${Zaman.sureYaz(sn)} sonra haber veririm." else "${Zaman.sureYaz(sn)} için sayacı başlattım.", ALARM_YOK)
    }

    /** Bilgi tabloları ilk kullanımda kurulur; yavaş telefonda bu ilk soruyu bekletmesin diye açılışta arkada yapılır. Hiçbir şey değiştirmez. */
    fun isin() {
        val t = "tini isiniyor mu acaba"
        dersSorusu(t, t); Metinler.bil(t); Deyimler.bil(t); Ogretmen.bil(t); Merak.bil(t, simdi().toLocalDate()) { 0 }; Yasam.bil(t); Mutfak.bil(t); Oneri.bil(t, emptyList()) { 0 }
        Zihin.dersNotu(emptyList(), t)
    }

    private fun dersSorusu(soz: String, t: String): ElSonucu? = (Matematik.net(t) ?: Matematik.asallar(t) ?: Matematik.coz(soz, t) ?: Matematik.sayiYazisi(soz, t) ?: DilBilgisi.bil(soz, t) ?: Bilgiler.bil(t) ?: Ansiklopedi.bil(t) ?: Bilgiler.aylar(t, simdi().toLocalDate()) ?: Bilgiler.takvim(t, simdi().toLocalDate()) ?: Sozler.yaziOyunu(soz.trim()))?.let(::cevap)

    /** "Listeyi paylaş", "notlarımı gönder". */
    private fun paylas(t: String): ElSonucu? {
        if (Regex("(?:(?:bu|butun|tum) )?(?:sohbet(?:i|imizi)?|konusma(?:yi|mizi)?|yazisma(?:yi|mizi)?|konustuklarimizi) (?:paylas|gonder|yolla|disa aktar)\\w*(?: misin)?").matches(t)) {
            return acildi(telefon.paylas(sohbetYazisi() ?: return cevap("Daha paylaşacak bir şey konuşmadık.")), "Sohbeti yazı olarak hazırladım. Kime göndereceğini sen seç.")
        }
        Regex("(?:benim )?(?:(ders program)\\w*|(sinav|odev)(?:lar|ler)\\w*) (?:paylas|gonder|yolla)\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val o = okul ?: return null
            val gunluk = m.groupValues[1].isNotEmpty()
            val metin = if (gunluk) o.program().entries.joinToString("\n") { (g, l) -> "${g.getDisplayName(java.time.format.TextStyle.FULL, TR)}: ${l.joinToString()}" }
                else o.isler().filter { !it.yillik && m.groupValues[2] in sade(it.ad) }.sortedBy { it.gun }.joinToString("\n") { "${gunYaz(it.gun)}: ${it.ad}" }
            if (metin.isEmpty()) return cevap(if (gunluk) "Ders programını daha söylemedin." else "Yazılı bir ${if (m.groupValues[2] == "sinav") "sınavın" else "ödevin"} yok.")
            return acildi(telefon.paylas(metin), "Hazırladım. Kime göndereceğini sen seç.")
        }
        // "Notlarımda süt ara", "notlarımda anahtar var mı".
        Regex("not(?:lar(?:im)?(?:da|in icinde)|larim(?:da|in icinde)) (.{2,40}?) (?:ara|bul|var mi|geciyor mu)\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val l = notlar.oku().filter { n -> m.groupValues[1].split(' ').all { it in sade(n) } }
            return cevap(if (l.isEmpty()) "Notlarında böyle bir şey yok." else l.takeLast(10).joinToString("\n") { "- $it" })
        }
        val m = Regex("(?:(?:benim |butun |alisveris )?(liste)\\w*|(?:benim |butun )?(not)(?:lar\\w*|u|umu)|(?:(?:bu|son) )?(cevab|soyledig)\\w*) (?:paylas|gonder|yolla)\\w*(?: misin)?").matchEntire(t) ?: return null
        val metin = when {
            m.groupValues[1].isNotEmpty() -> liste.oku().ifEmpty { return cevap("Alışveriş listen boş.") }.joinToString("\n") { "- $it" }
            m.groupValues[2].isNotEmpty() -> notlar.oku().ifEmpty { return cevap("Hiç notun yok.") }.joinToString("\n") { "- $it" }
            else -> sonSoz() ?: return null
        }
        return acildi(telefon.paylas(metin), "Hazırladım. Kime göndereceğini sen seç.")
    }

    // --- hatırlatıcı ---
    /** "10 dakika ertele": az önce çalanı, yoksa sıradaki bir kereliği. */
    private fun ertele(t: String): ElSonucu? {
        val m = Regex("(?:(.+?) )?ertele\\w*(?: misin)?").matchEntire(t) ?: return null
        val ne = m.groupValues[1]
        val z = simdi()
        val sn = Zaman.sureBul(ne) ?: 600
        val sure = Zaman.sureYaz(sn)
        if (Regex("\\balarm").containsMatchIn(ne)) {
            val a = z.plusSeconds(sn.toLong())
            return yapildi(telefon.alarmKur(a.hour, a.minute), "Alarmı ${saatYaz(a.hour, a.minute)} için yeniden kurdum. Çalan varsa sen kapat.", ALARM_YOK)
        }
        val ad = ne.replace(Regex("\\bhatirlat\\w*|\\b(?:\\d+|bir|yarim|ceyrek|bucuk|dakika\\w*|dk|saat\\w*|sonraya|bunu|sunu|onu|beni|biraz|daha)\\b"), " ").trim().replace(Regex("\\s+"), " ")
        val calan = hatirlaticilar.sonCalan()?.takeIf { it.zaman.plusHours(1) > z }
        if (calan != null && (ad.isEmpty() || sec(listOf(calan), ad) { it.metin }.isNotEmpty())) {
            hatirlaticilar.ekle(z.plusSeconds(sn.toLong()), calan.metin)
            return cevap("Tamam, $sure sonra yine hatırlatırım: ${calan.metin}.")
        }
        val h = hatirlaticilar.hepsi().filter { it.tekrar.isEmpty() && it.her.isEmpty() }.sortedBy { it.zaman }
        val x = (if (ad.isEmpty()) h else sec(h, ad) { it.metin }).firstOrNull() ?: return if ("hatirlat" in ne || h.isNotEmpty() && ad.isEmpty()) cevap("Ertelenecek bir hatırlatıcı bulamadım.") else null
        hatirlaticilar.sil(x.no)
        val yeni = x.zaman.plusSeconds(sn.toLong())
        hatirlaticilar.ekle(yeni, x.metin)
        return cevap("$sure erteledim: ${x.metin}, ${Zaman.anYaz(yeni, z.toLocalDate())}.")
    }

    private fun hatirla(soz: String, t: String): ElSonucu? {
        if (!Regex("\\bhatirlat").containsMatchIn(t)) return null
        val bugun = simdi().toLocalDate()
        if (Regex("\\bhatirlatici\\w*.*\\b(sil|iptal|temizle|kaldir)\\w*").containsMatchIn(t)) {
            // "İlk hatırlatıcı" listede ilk görünen, yani en yakın olandır; "son" ise son kurulan.
            val h = hatirlaticilar.hepsi().let { l -> if (Regex("\\b(?:ilk|birinci|1)\\b").containsMatchIn(t)) l.sortedBy { it.zaman } else l.sortedBy { it.no } }
            if (h.isEmpty()) return cevap("Kurulu hatırlatıcın yok.")
            val ne = t.substringBefore("hatirlatici").trim()
            val hepsi = ne.split(' ').all { it in SECME_DISI } && Regex("\\bhatirlaticilar|\\b(hepsi|butun|tum)").containsMatchIn(t)
            if (!hepsi) return birini(h, ne, "hatırlatıcı", { it.metin }) { x -> x.forEach { hatirlaticilar.sil(it.no) } }
            h.forEach { hatirlaticilar.sil(it.no) }
            return cevap(if (h.size == 1) "Hatırlatıcıyı sildim: ${h[0].metin}." else "${h.size} hatırlatıcıyı sildim.")
        }
        // "Çöpü hatırlatmayı iptal et", "ilacı artık hatırlatma".
        Regex("(.+?) (?:hatirlatmayi|hatirlatmani) (?:iptal et|birak|kes|kaldir|sil)\\w*|(.+?) artik hatirlatma").matchEntire(t)?.let { m ->
            val h = hatirlaticilar.hepsi().sortedBy { it.zaman }
            return if (h.isEmpty()) cevap("Kurulu hatırlatıcın yok.") else birini(h, m.groupValues[1] + m.groupValues[2], "hatırlatıcı", { it.metin }) { x -> x.forEach { hatirlaticilar.sil(it.no) } }
        }
        Regex("(.+?) hatirlatici(?:lar|larim|larimi|m)?(?: (?:ne|neler|soyle\\w*|oku\\w*|goster\\w*|var mi))?").matchEntire(t)?.let { m ->
            val ad = m.groupValues[1].replace(Regex("(?<=yarin|bugun)k[iu]$"), "")
            val gun = if (Zaman.GUNLER[ad] == bugun.dayOfWeek) bugun else Zaman.gunBul(ad, bugun) ?: return@let
            val l = hatirlaticilar.hepsi().filter { it.zaman.toLocalDate() == gun || it.tekrar.isNotEmpty() && gun.dayOfWeek in it.tekrar && it.zaman.toLocalDate() <= gun }.sortedBy { it.zaman.toLocalTime() }
            return cevap(if (l.isEmpty()) "${gunYaz(gun)} için hatırlatıcın yok." else l.joinToString("; ", "${gunYaz(gun)}: ", ".") { "${saatYaz(it.zaman.hour, it.zaman.minute)} ${it.metin}" })
        }
        if (Regex("\\bhatirlatici\\w*( \\w+)? (neler|ne|oku\\w*|goster\\w*|soyle\\w*|var mi|listele\\w*)\\b|^hatirlatici(lar|larim|larimi)$|neyi hatirlat").containsMatchIn(t)) {
            val h = hatirlaticilar.hepsi().sortedBy { it.zaman }
            return cevap(if (h.isEmpty()) "Kurulu hatırlatıcın yok." else h.take(5).joinToString("; ", "Hatırlatacaklarım: ", ".") { "${it.neZaman(bugun)}, ${it.metin}" })
        }
        if (!Regex("\\bhatirlat(sana|ir misin|irsin|iver|abilir misin|mani istiyorum)?( misin)?$|\\bhatirlatici\\w* (kur|ekle|olustur)|^hatirlat\\b|\\bhatirlat (bana|beni)$|\\bhatirlat(?: misin)? (?:her|yarin|bugun|obur|haftaya|aksam|sabah|ogle\\w*|gece|saat|\\d+|yarim|pazartesi|sali|carsamba|persembe|cuma\\w*|pazar)(?: \\S+){0,5}$").containsMatchIn(t)) return null
        if (Regex("\\bhatirlat (?:dersem|deyince|ne demek|nasil)\\b").containsMatchIn(t)) return cevap("\"Yarın 7'de çantamı hazırlamayı hatırlat\" gibi söyle; zamanı gelince bildirim gönderirim.")
        val metin = Zaman.geriye(soz).ifEmpty { "Hatırlatma" }
        if (metin == "Hatırlatma" && Regex("hatirlat(?: (?:bana|beni|misin))?|bana hatirlat|(?:bir )?hatirlatici (?:kur|ekle|olustur)").matches(t)) return sor("Neyi, ne zaman hatırlatayım?", serbest = true) { s, c ->
            val ne = Zaman.geriye("$s hatırlat").ifEmpty { "Hatırlatma" }
            hatirlaKur(c, ne) ?: sor("Ne zaman hatırlatayım?", serbest = true) { _, z -> hatirlaKur(z, ne) }
        }
        return hatirlaKur(t, metin) ?: sor("Ne zaman hatırlatayım?", serbest = true) { _, c -> hatirlaKur(c, metin) }
    }

    /** [gunler]: tekrar günleri önceden söylendi, yalnız saati eksik. */
    private fun hatirlaKur(t: String, metin: String, gunler: List<DayOfWeek> = Zaman.tekrarBul(t)): ElSonucu? {
        val z = simdi()
        Zaman.herBul(t)?.let { her ->
            val s = (Zaman.saatBul(t.replace(Regex("\\bayin .*?(?:inde|unda|unde|inda|gunu)\\b|\\b\\d+ (?:gunde|saatte) (?:1|bir)\\b"), " "), kesin = true) ?: Zaman.vakitBul(t))?.let(Zaman::gunduz) ?: Zaman.Saat(9, 0, true)
            val ilk = Zaman.herIlk(her, Zaman.gunBul(t, z.toLocalDate()), java.time.LocalTime.of(s.saat, s.dakika), z)
            val duyulur = hatirlaticilar.ekle(ilk, metin, her = her)
            val saat = if (her.startsWith("saat")) "" else " saat ${s.yazi}"
            return cevap("Tamam, ${Zaman.herYaz(her, ilk)}$saat hatırlatırım${if (metin == "Hatırlatma") "" else ": $metin"}." + if (duyulur) "" else BILDIRIM_YOK)
        }
        if (gunler.isNotEmpty()) {
            val s = (Zaman.saatBul(t, kesin = true) ?: Regex("\\d{1,2}").matchEntire(t)?.let { Zaman.Saat(it.value.toInt() % 24, 0, false) })?.let(Zaman::gunduz)
                ?: return if (Zaman.tekrarBul(t).isEmpty()) null else sor("Saat kaçta hatırlatayım?", serbest = true) { _, c -> hatirlaKur(c, metin, gunler) }
            val duyulur = hatirlaticilar.ekle(Zaman.siradaki(gunler, java.time.LocalTime.of(s.saat, s.dakika), z), metin, gunler)
            return cevap("Tamam, ${Zaman.tekrarYaz(gunler)} saat ${s.yazi} hatırlatırım${if (metin == "Hatırlatma") "" else ": $metin"}." + if (duyulur) "" else BILDIRIM_YOK)
        }
        val gun = Zaman.gunBul(t, z.toLocalDate())
        val sure = if (gun == null) Zaman.sureBul(t) else null
        val saat = Zaman.saatBul(t.replace(Regex("\\bayin \\d.*?(?:inde|unda|unde|inda)\\b"), " "), kesin = true) ?: Zaman.vakitBul(t)
        val a = when {
            sure != null -> z.plusSeconds(sure.toLong())
            saat != null -> Zaman.an(gun, saat, z)
            gun != null -> gun.atTime(9, 0)
            else -> Regex("\\d{1,2}").matchEntire(t)?.let { Zaman.an(null, Zaman.Saat(it.value.toInt() % 24, 0, false), z) } ?: return null
        }
        if (a <= z) return cevap("O saat geçti bile. İleri bir zaman söyle.")
        val duyulur = hatirlaticilar.ekle(a, metin)
        val neZaman = if (sure != null && sure < 7200) "${Zaman.sureYaz(sure)} sonra" else Zaman.anYaz(a, z.toLocalDate())
        return cevap("Tamam, $neZaman hatırlatırım${if (metin == "Hatırlatma") "" else ": $metin"}." + if (duyulur) "" else BILDIRIM_YOK)
    }

    // --- Tini'nin kendisi ---
    private fun yardim(t: String): ElSonucu? =
        if (Regex("(sen )?(neler|ne|baska ne|baska neler|hangi isleri) (yapabil\\w*|yapiyorsun|yaparsin|biliyorsun|becerebil\\w*)( misin)?|yardim( et)?|komutlar(in)?( neler)?|(bana )?(ne|nasil|neler) yardim\\w* (ede\\w*|olabil\\w*)|ne ise yararsin|seni nasil kullan\\w*").matches(t)) {
            cevap(
                "Okulda: ders programını, sınavlarını, ödevlerini ve notlarını aklımda tutar, matematik ve Türkçe sorularında yardım ederim. Günlük işlerde: Alarm, hatırlatıcı, sayaç kurarım; not alır, alışveriş listeni tutar, havaya ve dövize bakarım. " +
                    "Telefonda: uygulama açar, müziği ve sesi yönetir, mesajını hazırlarım. Resim çizer, gösterdiğin resme bakarım. Canın sıkılırsa oyun oynar, fıkra anlatırım. Örnekler için \"Yeni sohbet\"e basıp \"Neler yapabilirim\" bölümüne bak.",
            )
        } else {
            null
        }

    private fun tekrar(t: String): ElSonucu? =
        if (Regex("(bir daha |tekrar )?(tekrar|tekrarla\\w*|tekrar et\\w*|tekrar soyle\\w*|bir daha soyle\\w*|ne dedin|duymadim|duyamadim)( misin)?").matches(t)) sonSoz()?.let { cevap(it) } else null

    private fun eglen(t: String, soz: String = t): ElSonucu? {
        if (Regex("(kisa |guzel |komik |bir |bi |baska |temel |nasreddin hoca |hoca |hadi )*(fikra\\w*|saka|espri\\w*)( daha)? (anlat|yap(?!t)|soyle)\\w*( misin)?|(bir )?(fikra|saka|espri) daha|beni guldur\\w*( misin)?").matches(t)) return cevap(eglence.fikra())
        if (Regex("(bir |bi |baska |hadi )*bilmece( daha)? (sor|soyle|anlat)\\w*( misin)?|(bir )?bilmece daha").matches(t)) {
            val (soru, yanit) = eglence.bilmece()
            return sor(soru, serbest = true) { _, c ->
                when {
                    sade(yanit) in c -> cevap("Bildin! Cevap $yanit. Bir tane daha ister misin?")
                    FIIL.containsMatchIn(c) && !Regex("\\bsoyle").containsMatchIn(c) -> null
                    Regex("\\b(bilm(?!ece)\\w+|bulama\\w+|pes|soyle\\w*|cevap\\w*|ne)\\b").containsMatchIn(c) -> cevap("Cevap $yanit!")
                    else -> cevap("Olmadı. Cevap $yanit!")
                }
            }
        }
        if (Regex("(bir )?(yazi tura|(bozuk )?para) at\\w*( misin)?|yazi mi tura mi|yazi tura").matches(t)) return cevap(eglence.yaziTura())
        oyun(t)?.let { return it }
        if (Regex("(?:bana |bir |bi )*tekerleme(?: daha)?(?: (?:soyle|oku|anlat)\\w*)?(?: misin)?").matches(t)) return cevap(Eglence.TEKERLEMELER[eglence.sec(Eglence.TEKERLEMELER.size) - 1])
        Regex("(?:bana |bir |bi |baska )*(deyim|atasozu)(?: daha)?(?: (?:ver|soyle|oku|ogret)\\w*)?(?: misin)?").matchEntire(t)?.takeIf { t != "deyim" && t != "atasozu" }?.let { m -> return cevap(Deyimler.rastgele(m.groupValues[1] == "deyim") { eglence.sec(it) - 1 }) }
        if (Regex("(?:bana |bir |biraz )*(?:iltifat (?:et|eder|yap)\\w*|(?:guzel bir sey|iyi bir sey) soyle\\w*)(?: misin)?").matches(t)) return cevap(ILTIFAT[eglence.sec(ILTIFAT.size) - 1])
        if (Regex("(?:bana |bir |bi |biraz )*(?:(?:bu)?gunun sozu|guzel (?:bir )?soz|atasozu|ozlu soz)(?: (?:ver|soyle|oku|yap)\\w*)?(?: misin)?").matches(t)) return cevap(Eglence.SOZLER[eglence.sec(Eglence.SOZLER.size) - 1])
        if (Regex("(?:(?:bugun )?(?:cok )?(?:canim )?(?:sikildim|sikiliyor(?:um)?) )?(?:bana |bir |bi )*(?:ilginc|enteresan|yeni)(?: bir)? (?:bilgi|sey)(?: daha)?(?: (?:ver|soyle|anlat|ogret)\\w*)?(?: misin)?|bunu biliyor muydun|(?:bana )?bir sey ogret").matches(t)) return cevap(Eglence.ILGINC[eglence.sec(Eglence.ILGINC.size) - 1])
        if (Regex("(?:bana |bir |guclu |yeni |rastgele )*(?:sifre|parola)(?: (?:uret|yap|olustur|oner|sec|ver)\\w*)(?: misin)?").matches(t)) return cevap("${sifre()} Bunu bir yere yaz. Sohbette de görünür; işin bitince \"Yeni sohbet\"e dokunup onu Eski sohbetler'den sil.")
        Regex("(.+?)(?: arasindan| icinden) (?:birini |bir tane |bir )?sec\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val asil = Regex("(?i)^(.+?)\\s+(?:arasından|içinden)\\s").find(soz.trim())?.groupValues?.get(1) ?: m.groupValues[1]
            val l = asil.split(if (',' in asil || Regex("(?i)\\s(?:ve|ile|veya|ya da)\\s").containsMatchIn(asil)) Regex("(?i)\\s*,\\s*|\\s+(?:ve|ile|veya|ya da)\\s+") else Regex("\\s+")).filter { it.isNotBlank() }
            if (l.size in 2..10 && l.none { Regex("\\d+").matches(it) || sade(it) in setOf("bunlar", "sunlar", "onlar", "bunlarin", "sunlarin") }) return cevap("${l[eglence.sec(l.size) - 1].replaceFirstChar { it.titlecase(TR) }}!")
        }
        Regex("^(?:rastgele\\s+)?(?:(?:bir\\s+)?(?:isim|kişi|birini)\\s+(?:seç|çek)|kura\\s+çek)\\p{L}*[\\s:,]+(.+)$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m ->
            val s = m.groupValues[1].trimEnd('.', '!', '?')
            val l = s.split(if (',' in s) Regex("\\s*,\\s*|\\s+ve\\s+") else Regex("\\s+(?:ve\\s+)?")).filter { it.isNotBlank() }
            if (l.size in 2..40) return cevap("${l[eglence.sec(l.size) - 1].replaceFirstChar { it.titlecase(TR) }}!")
        }
        if (Regex("(?:hadi |gel |bir )*adam asmaca(?: (?:oyna\\w*|oyunu|ac\\w*|baslat\\w*))*(?: misin| mi)?").matches(t)) {
            val l = Ogretmen.KELIMELER.flatMap { it.second }.filter { k -> k.length >= 5 && k.all(Char::isLetter) && 'â' !in k }.distinct()
            return asmaca("Bir kelime tuttum. ", l[eglence.sec(l.size) - 1], emptySet())
        }
        if (Regex("(bir )?zar at\\w*( misin)?").matches(t)) return cevap(eglence.zar())
        Regex("(?:bana )?(\\d{1,2}) (?:tane )?rastgele sayi(?: (?:tut|sec|soyle|ver)\\w*)?(?: misin)?").matchEntire(t)?.let { m -> return cevap(List(m.groupValues[1].toInt().coerceIn(1, 20)) { eglence.sec(100) }.joinToString(", ") + ". (1 ile 100 arasından)") }
        if (Regex("(?:bana |kendime |bir |gunluk )*hedef (?:koy|belirle|ver|oner)\\w*(?: misin)?").matches(t)) return cevap("Tutabileceğin küçük bir hedef en iyisi. Günde 40 soru ya da 1 saat çalışmayla başla, bir hafta tutturunca artır. \"Günlük hedefim 40 soru\" dersen her gün sayar, ne kadar kaldığını söylerim.")
        if (Regex("rastgele (?:bir )?sayi(?: (?:tut|sec|soyle|ver)\\w*)?(?: misin)?").matches(t)) return cevap(eglence.sayi(100))
        Regex("(?:1 ile|1 den|birden) (\\d{1,6})\\w*(?: \\w{1,3})? (?:arasinda |kadar )(?:rastgele )?(?:bir )?sayi (?:tut|sec|soyle)\\w*(?: misin)?").matchEntire(t)?.let { return cevap(eglence.sayi(it.groupValues[1].toInt().coerceAtLeast(2))) }
        return null
    }

    /** Karışabilen harfler (l, I, 0, O) yoktur. */
    private fun sifre(): String {
        val zar = java.security.SecureRandom()
        val takim = listOf("abcdefghjkmnpqrstuvwxyz", "ABCDEFGHJKLMNPQRSTUVWXYZ", "23456789", "*+-_")
        val l = (takim + List(10) { takim.joinToString("") }).map { it[zar.nextInt(it.length)] }.toMutableList()
        java.util.Collections.shuffle(l, zar)
        return l.joinToString("")
    }

    /** Birkaç söz süren oyunlar. Oyuna uymayan söz oyunu bitirir ve olağan yoldan cevaplanır. */
    private fun oyun(soz: String): ElSonucu? = oyunSec(soz.replace(DERSTEN, "$1 ").replace(DERS_TESTI, "$1 sorusu sor"))

    private fun oyunSec(t: String): ElSonucu? = when {
        Regex("(?:hadi |gel |bir |bi )*(?:x ?o ?x|sos|uc tas|tic tac toe|iks o iks)(?: (?:oyna\\w*|oyunu|ac|yap\\w*))*(?: misin| mi)?").matches(t) -> xox("Sen ❌, ben ⭕. ", Xox.BOS)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:fen|fen bilimleri|biyoloji|fizik)(?: (?:dersi|sorusu|sorulari|soru|sor\\w*|sinavi|yap\\w*))+(?: misin| mi)?").matches(t) && Regex("\\bsor").containsMatchIn(t) -> sinav("", 0, Ogretmen::fenSorusu)
        Regex("(?:hadi |gel |benimle |bana |biraz |bir |bi )*(?:ingilizce (?:konusma )?(?:pratigi|pratik|konusalim|konusma|sohbet|sohbeti|konus)|(?:hadi )?let s (?:talk|speak|practice)(?: in)?(?: english)?)(?: (?:yap\\w*|e[dt]\\w*|istiyorum))*(?: misin| mi)?").matches(t) ->
            cevap(Zihin.PRATIK + PRATIK_SORU[eglence.sec(PRATIK_SORU.size) - 1] + "\n\nİngilizce yaz, yanlışını düzeltirim. Nasıl denir diye Türkçe de sorabilirsin. Bitirmek için \"yeter\" de.")
        yanlislar != null && Regex("(?:hadi |bana |beni )*(?:yanlis(?:lar)?im(?:i|dan|lardan|larimi)?|yanlislar(?:im|imi|imdan|i|dan)|bilemedigim soru(?:lar)?(?:i|dan)?|yanlis (?:yaptigim |bildigim )?sorular(?:i|imi|dan)?)(?: (?:tekrar|bir daha|bana))*(?: (?:sor|calis|tekrar|test)\\w*)(?: (?:et\\w*|yap\\w*))?(?: misin)?").matches(t) -> yanlisSor("", 0)
        yanlislar != null && Regex("(?:quiz|yarisma|test|soru)?(?: ?)yanlislarim(?:i)? (?:sil|temizle)\\w*(?: misin)?").matches(t) -> { yanlislar.yaz(emptyList()); cevap("Bilemediğin soruları sildim.") }
        Regex("(?:hadi |bana |beni |benimle )*(?:yazili(?:ya)?|sinav(?:a|im icin|ima|larima)?|sinava) (?:hazirla|calistir)\\w*(?: misin)?|(?:hadi )?(?:beni |bana )?(?:sinav yap|test et|soru sorarak calistir)(?: misin)?").matches(t) ->
            sor("Hangi dersten sorayım: tarih, fen, coğrafya, edebiyat, Türkçe, matematik, İngilizce, kimya?", serbest = true) { _, c -> c.split(' ').firstNotNullOfOrNull { oyun("$it sorusu sor") } }
        t == "yeter" || Regex("(?:ingilizce )?pratigi? (?:bitir|birak)\\w*").matches(t) -> cevap("Tamam, burada bırakalım. İstediğin zaman yine buradayım.")
        Regex("(?:hadi |gel |bir |bi )*(?:kelime (?:turetme|zinciri|oyunu)|son harf(?:ten kelime)?|kelimeden kelime)(?: (?:oyna\\w*|oyunu|ac|yap\\w*))*(?: misin| mi)?").matches(t) ->
            SozOyunu.KELIMELER[eglence.sec(SozOyunu.KELIMELER.size) - 1].let { zincir("Son harfle yeni kelime bulacağız. Ben başlıyorum: $it.", it, setOf(it), 0) }
        Regex("(?:hadi |gel |bir |bi )*(?:ben kimim|bil bakalim(?: ben kimim)?|20 soru|yirmi soru|ipucu)(?: (?:oyna\\w*|oyunu|sor\\w*|yap\\w*))*(?: misin| mi)?").matches(t) && t != "ipucu" -> kimim("", SozOyunu.KIMIM[eglence.sec(SozOyunu.KIMIM.size) - 1], 1)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*matematik yarismasi(?: yap\\w*)?").matches(t) -> carpim("", 0)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:\\d{1,2} soruluk |karisik )?(?:test|yarisma|sinav) (?:yap\\w*|hazirla\\w*)(?: misin| mi)?").matches(t) -> oyunSec("genel kultur sorusu sor")
        Regex("(?:hadi |gel |bir )*tas kagit makas(?: (?:oyna\\w*|yap\\w*|var misin))?(?: misin| mi)?").matches(t) -> tasKagit("Taş, kâğıt, makas! Sen ne seçtin?")
        Regex("(?:hadi |gel |bir )*(?:sayi )?tahmin\\w*(?: (?:oyunu|oyna\\w*))*(?: misin| mi)?|aklindan (?:bir )?sayi tut\\w*(?: misin)?").matches(t) -> tahmin("1 ile 100 arasında bir sayı tuttum. Tahmin et!", eglence.sec(100), 1)
        Regex("(?:aklindan )?(\\d{1,3}) ?(?:ile|den|dan|ten|tan|la|le)? (\\d{1,3}) ?(?:e|a|ye|ya)? ?(?:arasi(?:nda|ndan)?|kadar) (?:bir )?sayi tut\\w*(?: misin)?").matches(t) -> Regex("\\d+").findAll(t).map { it.value.toInt() }.toList().sorted().let { (a, b) -> if (b - a < 2) null else tahmin("$a ile $b arasında bir sayı tuttum. Tahmin et!", a - 1 + eglence.sec(b - a + 1), 1) }
        Regex("(?:hadi |bana |bir |bi |biraz )*(?:carpim tablosu(?:ndan)?|carpma|matematik)(?: (?:sorusu|sorulari|calis\\w*|oyna\\w*|oyunu|sor\\w*))+(?: misin| mi)?").matches(t) -> carpim("", 0)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:ingilizce )?(?:kelime|ingilizce)(?: (?:sorusu|sorulari|soru|kelime|calis\\w*|oyna\\w*|oyunu|sinavi|sinav|sor\\w*|yap\\w*))+(?: misin| mi)?").matches(t) -> sinav("", 0, Ogretmen::kelimeSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*baskent(?:ler|leri)?(?: (?:sorusu|sorulari|soru|calis\\w*|oyna\\w*|oyunu|sinavi|sinav|sor\\w*|yap\\w*))+(?: misin| mi)?").matches(t) -> sinav("", 0, Ogretmen::baskentSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:edebiyat|yazar\\w*|kitap|eser)(?: (?:dersi|sorusu|sorulari|soru|sor\\w*|sinavi|calis\\w*|oyna\\w*|yap\\w*))+(?: misin| mi)?").matches(t) && Regex("\\bsor").containsMatchIn(t) -> sinav("", 0, Ansiklopedi::eserSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:deyim|atasozu)(?:ler)?(?: (?:sorusu|sorulari|soru|sor\\w*|sinavi|calis\\w*|oyna\\w*|yap\\w*))+(?: misin| mi)?").matches(t) && Regex("\\bsor|calis|oyna").containsMatchIn(t) -> sinav("", 0, Deyimler::soru)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:ingilizce )?(?:duzensiz )?fiil(?:ler)?(?: (?:dersi|sorusu|sorulari|soru|sor\\w*|sinavi|calis\\w*|oyna\\w*|yap\\w*))+(?: misin| mi)?").matches(t) && Regex("\\bsor").containsMatchIn(t) -> sinav("", 0, Ansiklopedi::fiilSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:bolge(?:ler)?|cografya|iller)(?: (?:dersi|sorusu|sorulari|soru|sor\\w*|sinavi|calis\\w*|oyna\\w*|yap\\w*))+(?: misin| mi)?").matches(t) && Regex("\\bsor").containsMatchIn(t) -> sinav("", 0, Ansiklopedi::bolgeSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*plaka(?: (?:sorusu|sorulari|soru|oyna\\w*|oyunu|calis\\w*|sor\\w*|yap\\w*))+(?: misin| mi)?").matches(t) -> sinav("", 0, Bilgiler::plakaSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:element|kimya)(?: (?:sorusu|sorulari|soru|oyna\\w*|oyunu|calis\\w*|sor\\w*|yap\\w*))+(?: misin| mi)?").matches(t) -> sinav("", 0, Bilgiler::elementSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:tarih|inkilap)(?: (?:dersi|sorusu|sorulari|soru|calis\\w*|sor\\w*|sinavi|yap\\w*))+(?: misin| mi)?").matches(t) && Regex("\\bsor").containsMatchIn(t) -> sinav("", 0, Bilgiler::tarihSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:turkce|yazim|(?:zit|es) anlam\\w*|dil bilgisi)(?: (?:dersi|sorusu|sorulari|soru|sor\\w*|sinavi|yap\\w*))+(?: misin| mi)?").matches(t) && Regex("\\bsor").containsMatchIn(t) -> sinav("", 0, DilBilgisi::turkceSorusu)
        Regex("(?:hadi |bana |beni |bir |bi |biraz )*(?:(?:genel kultur|bilgi)(?: (?:yarismasi|sorusu|sorulari|soru|oyna\\w*|oyunu|sor\\w*|yap\\w*))+|(?:bir )?soru(?:lar)? sor\\w*)(?: misin| mi)?").matches(t) -> sinav("", 0, Bilgiler::genelSoru)
        Regex("(?:hadi |gel |bir |bi |benimle )*oyun (?:oyna\\w*|ac\\w*|oynat\\w*)(?: misin| mi)?|hangi oyunlar\\w*(?: .*)?|(?:ne yap(?:sam|sak|ayim) )?(?:canim )?(?:cok )?sikil(?:dim|iyorum|iyor)(?: ne yap\\w*)?|canim (?:cok )?sikiliyor").matches(t) -> sor("Oynayalım mı? XOX, kelime türetme, ben kimim, taş kâğıt makas, sayı tahmin, çarpım tablosu, adam asmaca, genel kültür, edebiyat, coğrafya, başkent, plaka, element, İngilizce kelime ya da bilmece: hangisi?", serbest = true) { _, c ->
            when {
                Regex("\\btas\\b|\\bkagit\\b|\\bmakas\\b").containsMatchIn(c) -> oyun("tas kagit makas")
                Regex("\\bx ?o ?x\\b|uc tas").containsMatchIn(c) -> oyun("xox")
                Regex("\\bfen\\b").containsMatchIn(c) -> oyun("fen sorusu sor")
                "turet" in c || "zincir" in c || "son harf" in c -> oyun("kelime turetme")
                "kimim" in c || "ipucu" in c -> oyun("ben kimim")
                "tahmin" in c || Regex("\\bsayi\\b").containsMatchIn(c) -> oyun("sayi tahmin")
                "carpim" in c || "matematik" in c -> oyun("carpim tablosu sor")
                "asmaca" in c -> eglen("adam asmaca")
                "kultur" in c -> oyun("genel kultur sorusu sor")
                "edebiyat" in c || "yazar" in c -> oyun("edebiyat sorusu sor")
                "fiil" in c -> oyun("fiil sorusu sor")
                "cografya" in c || "bolge" in c -> oyun("cografya sorusu sor")
                "turkce" in c -> oyun("turkce sorusu sor")
                "tarih" in c -> oyun("tarih sorusu sor")
                "baskent" in c -> oyun("baskent sor")
                "plaka" in c -> oyun("plaka sor")
                "element" in c || "kimya" in c -> oyun("element sor")
                "ingilizce" in c || "kelime" in c -> oyun("kelime sor")
                "bilmece" in c -> eglen("bilmece sor")
                else -> null
            }
        }
        else -> null
    }

    private fun tasKagit(metin: String): ElSonucu = sor(metin, serbest = true) { _, c ->
        val sen = TAS.indexOfFirst { Regex("\\b${sade(it)}").containsMatchIn(c) }
        if (sen < 0) {
            if (Regex("(?:evet|olur|hadi|tamam|bir daha|tekrar)\\w*(?: oyna\\w*)?").matches(c)) tasKagit("Taş, kâğıt, makas! Sen ne seçtin?") else null
        } else {
            val ben = eglence.sec(3) - 1
            tasKagit("Ben ${TAS[ben]} dedim. " + (if (sen == ben) "Berabere!" else if ((sen + 1) % 3 == ben) "Ben kazandım!" else "Sen kazandın!") + " Bir daha seç ya da \"yeter\" de.")
        }
    }

    private fun xox(once: String, tahta: String): ElSonucu = sor("$once\n${Xox.ciz(tahta)}\nHangi kare? 1 ile 9 arası bir sayı söyle.", serbest = true) { _, c ->
        val yer = Regex("(?:\\w+ )?([1-9])(?: \\w+)?").matchEntire(c)?.groupValues?.get(1)?.toInt()?.minus(1)
        if (yer == null) {
            if (BIRAK.matches(c)) cevap("Tamam, bıraktık. İyi oynadın!") else null
        } else if (tahta[yer] != '.') xox("Orası dolu. ", tahta) else {
            val sen = Xox.koy(tahta, yer, 'x')
            if (Xox.kazanan(sen) == 'x') cevap("${Xox.ciz(sen)}\nKazandın, tebrikler! Bir daha istersen \"xox\" de.")
            else if (Xox.doldu(sen)) cevap("${Xox.ciz(sen)}\nBerabere! Bir daha istersen \"xox\" de.")
            else {
                val h = Xox.hamle(sen) { eglence.sec(it) - 1 }
                val ben = Xox.koy(sen, h, 'o')
                if (Xox.kazanan(ben) == 'o') cevap("${Xox.ciz(ben)}\nBen kazandım! Bir daha istersen \"xox\" de.") else xox("Ben ${h + 1} dedim. ", ben)
            }
        }
    }

    /** Son harf oyunu. Kelimenin sözlükte olup olmadığına bakılmaz; harf, tekrar ve biçim denetlenir. */
    private fun zincir(metin: String, son: String, denen: Set<String>, tur: Int): ElSonucu {
        val harf = SozOyunu.sonHarf(son).toString().uppercase(TR)
        return sor("$metin Sıra sende: \"$harf\" ile başlayan bir kelime söyle.", serbest = true) { soz, c ->
            val k = SozOyunu.kelime(soz)
            when {
                BIRAK.matches(c) -> cevap("Tamam, bıraktık. $tur kelime buldun, iyi oynadın!")
                Regex("bil(?:mi|emi|eme)\\w*|bulama\\w*|gec|pas").matches(c) -> (SozOyunu.sonraki(son, denen) { eglence.sec(it) - 1 })
                    ?.let { zincir("Ben söyleyeyim: $it.", it, denen + it, tur) } ?: cevap("Ben de bulamadım, berabere! $tur kelime buldun.")
                k == null || KOMUT.containsMatchIn(c) -> null
                k in denen -> zincir("$k söylenmişti.", son, denen, tur)
                !SozOyunu.uyar(son, k) -> zincir("$k olmaz.", son, denen, tur)
                else -> (SozOyunu.sonraki(k, denen + k) { eglence.sec(it) - 1 })
                    ?.let { zincir("Güzel! Ben de $it diyorum.", it, denen + k + it, tur + 1) } ?: cevap("Aklıma kelime gelmedi, sen kazandın! ${tur + 1} kelime buldun.")
            }
        }
    }

    /** Üç ipucu verir; [ipucu] kaçıncıda olduğudur. */
    private fun kimim(once: String, s: List<String>, ipucu: Int): ElSonucu {
        val ad = s[0].split(' ').joinToString(" ") { it.replaceFirstChar { h -> h.titlecase(TR) } }
        return sor("$once$ipucu. ipucu: ${s[ipucu]} Ben kimim?", serbest = true) { soz, c ->
            when {
                SozOyunu.bildi(s[0], c) -> cevap("Bildin, ben $ad! ${if (ipucu == 1) "Hem de ilk ipucunda." else "$ipucu ipucunda buldun."} Bir daha istersen \"ben kimim\" de.")
                BIRAK.matches(c) -> cevap("Tamam, bıraktık. Cevap: $ad.")
                Regex("bil(?:mi|emi|eme)\\w*|bulama\\w*|gec|pas|(?:bir |baska |yeni )*ipucu(?: daha)?(?: ver\\w*)?").matches(c) || (SozOyunu.kelime(soz) != null || c.split(' ').size <= 3) && !KOMUT.containsMatchIn(c) ->
                    if (ipucu == 3) cevap("Olmadı, cevap: $ad. Bir daha istersen \"ben kimim\" de.") else kimim(if (Regex("bil|bulama|gec|pas|ipucu").containsMatchIn(c)) "" else "Değil. ", s, ipucu + 1)
                else -> null
            }
        }
    }

    /** Altı yanlışta biter. [denen]: söylenmiş harfler. */
    private fun asmaca(once: String, kelime: String, denen: Set<Char>): ElSonucu {
        val hak = 6 - denen.count { it !in kelime }
        if (hak <= 0) return cevap("${once}Hakkın bitti, kelime \"$kelime\" idi. Bir daha istersen \"adam asmaca\" de.")
        if (kelime.all { it in denen }) return cevap("${once}Buldun: $kelime! Bir daha istersen \"adam asmaca\" de.")
        val acik = kelime.map { if (it in denen) it else '_' }.joinToString(" ")
        return sor("$once$acik (${kelime.length} harf). $hak yanlış hakkın var, bir harf söyle.", serbest = true) { soz, c ->
            val s = soz.trim().trimEnd('.', '!', '?').lowercase(TR).removeSuffix(" harfi").removeSuffix(" var mı").trim()
            when {
                s == kelime -> cevap("Bildin: $kelime! Bir daha istersen \"adam asmaca\" de.")
                s.length == 1 && s[0].isLetter() -> asmaca(if (s[0] in denen) "Bunu söylemiştin. " else if (s[0] in kelime) "Var! " else "Yok. ", kelime, denen + s[0])
                Regex("(?:yeter|bitir|pes|dur|bilm(?!ece)\\w+|bulama\\w+|soyle)(?: artik| ediyorum| ettim)?").matches(c) -> cevap("Kelime \"$kelime\" idi.")
                ' ' !in s && !KOMUT.containsMatchIn(c) && c.length >= 4 -> asmaca("O değil. ", kelime, denen)
                else -> null
            }
        }
    }

    private fun tahmin(metin: String, sayi: Int, kac: Int): ElSonucu = sor(metin, serbest = true) { _, c ->
        val n = Regex("(?:\\w+ )?(\\d{1,3})(?: \\w+)?").matchEntire(c)?.groupValues?.get(1)?.toInt()
        when {
            n == sayi -> cevap("Bildin, $sayi! $kac. tahminde buldun.")
            n != null -> tahmin(if (n < sayi) "Daha büyük." else "Daha küçük.", sayi, kac + 1)
            Regex("\\b(?:pes|bilm(?!ece)\\w+|bulama\\w+|soyle\\w*)\\b").containsMatchIn(c) -> cevap("$sayi tutmuştum.")
            else -> null
        }
    }

    private fun sinav(once: String, dogru: Int, uret: ((Int) -> Int) -> Ogretmen.Soru): ElSonucu {
        // Az önce sorulan hemen yine sorulmasın; soru sayısı az olan derste birkaç denemeden sonra razı olunur.
        val s = generateSequence { uret { eglence.sec(it) - 1 } }.take(12).let { l -> l.firstOrNull { it.metin !in sorulan } ?: l.first() }
        sorulan.addLast(s.metin); if (sorulan.size > 12) sorulan.removeFirst()
        return sor(once + s.metin, serbest = true) { _, c ->
            fun duz(x: String) = x.removePrefix("cevap ").removeSuffix(" demek").trim()
            when {
                duz(c) in s.kabul || s.kabul.any { it.endsWith("mak") || it.endsWith("mek") } && s.kabul.any { duz(c) == it.dropLast(3) } -> sinav(if ((dogru + 1) % 5 == 0) "Doğru, ${dogru + 1} oldu! " else "Doğru! ", dogru + 1, uret)
                Regex("(?:yeter|bitir|bitsin|dur|tamam)(?: artik| bu kadar)?").matches(c) -> cevap("$dogru doğru yaptın, eline sağlık!" + (yanlislar?.oku()?.size?.takeIf { it > 0 }?.let { " Bilemediğin $it soru duruyor; \"yanlışlarımı sor\" dersen onları çalışırız." } ?: ""))
                Regex("(?:\\w+ )?(?:bilm(?!ece)\\w+|pas|gec|unuttum|devam|siradaki|sonraki)").matches(c) -> { yanlisYaz(s); sinav("${s.dogru} ", dogru, uret) }
                c.split(' ').size <= 3 && !IS_FIILI.containsMatchIn(c) && !KOMUT.containsMatchIn(c) -> { yanlisYaz(s); sinav("Olmadı, ${s.dogru} ", dogru, uret) }
                else -> null
            }
        }
    }

    private val sorulan = ArrayDeque<String>()

    private fun yanlisYaz(s: Ogretmen.Soru) {
        val yer = yanlislar ?: return
        val satir = "${s.metin} | ${s.kabul.joinToString("/")} | ${s.dogru}"
        if (yer.oku().none { it.substringBefore(" | ") == s.metin }) yer.yaz((yer.oku() + satir).takeLast(100))
    }

    /** Bilinemeyenler baştan sorulur; bilinen listeden düşer, bilinmeyen sona gider. */
    private fun yanlisSor(once: String, dogru: Int): ElSonucu {
        val yer = yanlislar ?: return cevap(once)
        val satir = yer.oku().firstOrNull() ?: return cevap(if (dogru == 0) "Bilemediğin bir soru yok. \"Tarih sorusu sor\" de, çalışalım; bilemediklerini aklımda tutarım." else "${once}Hepsi bitti, bilemediğin soru kalmadı. Bravo!")
        val (metin, kabul, cevabi) = satir.split(" | ").takeIf { it.size == 3 } ?: run { yer.yaz(yer.oku() - satir); return yanlisSor(once, dogru) }
        return sor(once + metin, serbest = true) { _, c ->
            fun kaydir() { yer.yaz(yer.oku() - satir + satir) }
            when {
                c.removePrefix("cevap ").trim() in kabul.split('/') -> { yer.yaz(yer.oku() - satir); yanlisSor("Doğru! ", dogru + 1) }
                Regex("(?:yeter|bitir|bitsin|dur|tamam)(?: artik| bu kadar)?").matches(c) -> cevap("Tamam. $dogru yanlışını düzelttin, ${yer.oku().size} soru kaldı.")
                Regex("(?:\\w+ )?(?:bilm(?!ece)\\w+|pas|gec|unuttum|devam|siradaki|sonraki)").matches(c) || c.split(' ').size <= 3 && !IS_FIILI.containsMatchIn(c) && !KOMUT.containsMatchIn(c) -> { kaydir(); yanlisSor("$cevabi ", dogru) }
                else -> null
            }
        }
    }

    /** "Kart ekle: Malazgirt = 1071", "kartlarımdan sor". */
    private fun kart(soz: String, t: String): ElSonucu? {
        val yer = kartlar ?: return null
        if (!Regex("\\bkart(?:lar\\w*|i|im|imi|ini)?\\b").containsMatchIn(t) || Regex("\\b(?:kredi|banka|sim|hafiza|oyun|kimlik|davet|dogum)\\b").containsMatchIn(t)) return null
        fun koy(on: String, arka: String): ElSonucu {
            val o = on.trim().trim('"', '=', ':').trim().take(100)
            val a = arka.trim().trimEnd('.').trim('"').trim().take(200)
            if (o.isEmpty() || a.isEmpty()) return cevap("Kartın iki yüzü de dolu olmalı: \"Kart ekle: Malazgirt = 1071\".")
            val eski = yer.oku().filterNot { sade(it.substringBefore(" = ")) == sade(o) }
            if (eski.size >= 300) return cevap("300 kartın var, yenisine yer kalmadı. \"$o kartını sil\" gibi söyleyip yer açabilirsin.")
            yer.yaz(eski + "${o.replace(" = ", " ")} = $a")
            return cevap("Kart hazır: $o = $a. ${eski.size + 1} kartın var; \"kartlarımdan sor\" de, çalışalım.")
        }
        Regex("^(?:tini[, ]+)?(?:yeni |bir )?kart\\s+(?:ekle|yap|oluştur|yaz)\\p{L}*[\\s:,]*(.*)$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m ->
            val ne = m.groupValues[1]
            Regex("^(.+?)\\s*(?:=|:|\\s+eşittir\\s+|\\s+-\\s+)\\s*(.+)$").find(ne)?.let { return koy(it.groupValues[1], it.groupValues[2]) }
            if (ne.isNotBlank()) return sor("\"${ne.trim()}\" kartının cevabı ne olsun?", serbest = true) { c, _ -> koy(ne, c) }
            return sor("Kartın sorusu ne olsun?", serbest = true) { s, _ -> sor("Cevabı ne olsun?", serbest = true) { c, _ -> koy(s, c) } }
        }
        val l = yer.oku()
        if (Regex("(?:ezber |bilgi )?kartlar(?:im|imi)?(?: (?:neler|ne|goster|oku|soyle))?(?: misin)?").matches(t)) return cevap(if (l.isEmpty()) KART_YOK else "${l.size} kartın var: ${l.take(15).joinToString("; ")}${if (l.size > 15) "…" else "."}")
        if (Regex("(?:butun |tum )?kartlarim(?:i|in hepsini) (?:sil|temizle)\\w*").matches(t)) { yer.yaz(emptyList()); return cevap(if (l.isEmpty()) KART_YOK else "${l.size} kartı sildim.") }
        Regex("(.+?) kart(?:i|ini) (?:sil|kaldir)\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val k = l.filter { sade(it.substringBefore(" = ")) == m.groupValues[1] }.ifEmpty { sec(l, m.groupValues[1]) { it } }
            return if (k.size == 1) { yer.yaz(l - k.toSet()); cevap("Kartı sildim: ${k[0]}.") } else cevap(if (k.isEmpty()) "Böyle bir kart bulamadım." else "Birkaç kart uyuyor: ${k.take(4).joinToString("; ")}. Sorusunu tam söyle.")
        }
        if (!Regex("(?:hadi |bana |beni )*(?:ezber |bilgi )?kart(?:lar(?:im|imi|i|dan|imdan|imizdan|la|imla)?)(?: (?:bana |beni |soru |ile )*(?:sor|calis|sina|test|tekrar|baslat|ac)\\w*)(?: (?:et\\w*|yap\\w*))?(?: misin)?").matches(t)) return null
        if (l.isEmpty()) return cevap(KART_YOK)
        return kartSor("", l.shuffled(), 0, l.size)
    }

    /** Bilinmeyen kart destenin sonuna gider; deste bitene kadar sorulur. */
    private fun kartSor(once: String, deste: List<String>, ilkte: Int, hepsi: Int, tekrar: Set<String> = emptySet()): ElSonucu {
        val k = deste.firstOrNull() ?: return cevap("${once}Deste bitti! $hepsi karttan $ilkte tanesini ilk seferde bildin.")
        val (on, arka) = k.substringBefore(" = ") to k.substringAfter(" = ")
        return sor("$once$on?", serbest = true) { _, c ->
            val dogru = sade(arka).split(' ').toSet()
            val benim = c.split(' ').toSet()
            when {
                c == sade(arka) || sade(arka) in c || dogru.size >= 3 && dogru.count { it in benim } >= dogru.size * .6 -> kartSor("Doğru! ", deste.drop(1), if (k in tekrar) ilkte else ilkte + 1, hepsi, tekrar)
                Regex("(?:yeter|bitir|bitsin|dur|tamam)(?: artik| bu kadar)?").matches(c) -> cevap("Tamam. $hepsi karttan $ilkte tanesini ilk seferde bildin.")
                KOMUT.containsMatchIn(c) && !Regex("(?:\\w+ )?(?:bilm(?!ece)\\w+|pas|gec|unuttum|devam|siradaki|sonraki)").matches(c) -> null
                else -> kartSor("Cevabı: $arka. ", deste.drop(1) + k, ilkte, hepsi, tekrar + k)
            }
        }
    }

    private fun carpim(once: String, dogru: Int): ElSonucu {
        val a = eglence.sec(8) + 1
        val b = eglence.sec(8) + 1
        return sor("$once$a kere $b kaç eder?", serbest = true) { _, c ->
            val n = Regex("(?:\\w+ )?(\\d{1,3})(?: \\w+)?").matchEntire(c)?.groupValues?.get(1)?.toInt()
            when {
                n == a * b -> carpim(if ((dogru + 1) % 5 == 0) "Doğru, ${dogru + 1} oldu! " else "Doğru! ", dogru + 1)
                n != null || Regex("\\b(?:bilm(?!ece)\\w+|pas|gec)\\b").containsMatchIn(c) -> carpim("${if (n == null) "" else "Olmadı, "}$a kere $b ${a * b} eder. ", dogru)
                Regex("(?:yeter|bitir|bitsin|dur|tamam)(?: artik| bu kadar)?").matches(c) -> cevap("$dogru doğru yaptın, eline sağlık!")
                else -> null
            }
        }
    }

    private fun unutma(soz: String, t: String): ElSonucu? {
        if (Regex("(hakkimda|benimle ilgili) (ne|neler) (biliyorsun|hatirliyorsun)|aklinda (ne|neler) var|(neleri|neyi) (hatirliyorsun|unutmadin)").matches(t)) {
            val h = hafiza.oku()
            return cevap(if (h.isEmpty()) "Henüz bir şey öğrenmedim. \"Şunu unutma: kahveyi şekersiz severim\" gibi söyle." else "Bildiklerim: " + h.joinToString("; ") + ".")
        }
        if (Regex("(hafizani|aklindakileri|hakkimda bildiklerini|bildiklerini) (sil|temizle|unut)\\w*|(her seyi|hepsini) unut").matches(t)) {
            hafiza.yaz(emptyList())
            return cevap("Hakkında bildiklerimi sildim.")
        }
        if (Regex("beni unut(?:ur musun|sana)?").matches(t)) return cevap("Seni unutmak istemem! Yine de hakkında bildiklerimi silmemi istersen \"hakkımda bildiklerini sil\" de.")
        sevdigi(soz, t)?.let { return it }
        val i = RegexOption.IGNORE_CASE
        val ne = (Regex("^(?:tini[, ]+)?(?:(?:şunu|bunu|sunu)\\s+)?(?:unutma|aklında tut|aklına yaz|hafızana yaz)\\s*[:,]?\\s+(?:ki\\s+)?(.+)$", i).find(soz.trim())
            ?: Regex("^(?:tini[, ]+)?(.+?)[,.]?\\s+(?:bunu\\s+|sakın\\s+)?(?:unutma|aklında tut|aklında olsun|aklında kalsın|aklına yaz)[.!]*$", i).find(soz.trim()))
            ?.groupValues?.get(1)?.trim()?.trimEnd('.', '!') ?: return null
        if (Regex("\\b(?:nedir|kimdir|ne demek|nasil \\w+|cicegi)$").containsMatchIn(sade(ne))) return null // "Unutma beni çiçeği nedir"
        if (ne.split(Regex("\\s+")).size < 2 || sade(ne) in setOf("beni sakin", "sakin beni", "beni hic")) return null
        val bilinen = hafiza.oku()
        if (bilinen.any { sade(it) == sade(ne) }) return cevap("Bunu zaten aklımda tutuyorum.")
        if (bilinen.size >= EN_COK_HAFIZA) return cevap("Aklımda $EN_COK_HAFIZA şey var, yenisine yer kalmadı. Ayarlar'da \"Aklımdakiler\"den birini sil, sonra yine söyle.")
        hafiza.yaz(bilinen + ne.take(160))
        return cevap("Tamam, unutmam: $ne.")
    }

    /** "En sevdiğim renk mavi" akılda kalır, "en sevdiğim renk ne" oradan cevaplanır. */
    private fun sevdigi(soz: String, t: String): ElSonucu? {
        val m = Regex("(?:benim )?(en sevdigim (?:renk|yemek|ders|oyun|film|dizi|kitap|yazar|sarki|sarkici|grup|takim|futbolcu|hayvan|meyve|tatli|icecek|mevsim|ay|gun|sayi|ogretmen|spor|karakter|youtuber|sehir|ulke|araba|cicek|anime)|(?:(?:kucuk|buyuk|en yakin) )?(?:${YAKIN}(?:im|m)in|(?:\\w+ )?ogretmenimin|en yakin arkadasimin|arkadasimin|kusumun|okulumun|kopegimin|baligimin|dayimin) (?:adi|ismi)) (.+)").matchEntire(t) ?: return null
        val (tur, kalan) = m.destructured
        val adi = tur.endsWith(" ismi") || tur.endsWith(" adi")
        val eski = hafiza.oku().filter { sade(it).replaceFirst(" ismi ", " adi ").startsWith(tur.replace(Regex(" ismi$"), " adi") + " ") }
        if (Regex("(?:ne|neydi|nedir|hangisi|hangisiydi|kim|kimdi)(?: (?:biliyor|hatirliyor) musun)?").matches(kalan)) {
            return cevap(eski.lastOrNull()?.let { "${sana(it).replaceFirstChar { h -> h.titlecase(TR) }}." } ?: "Bunu bilmiyorum. Söylersen aklımda tutarım.")
        }
        if (kalan.split(' ').size > 4 || Regex("\\b(?:mi|mu|aklinda|unutma|kaydet|ne|neden|nasil|hakkinda|icin|ama|degil|ac|cal|ara|oku|yaz|ciz|anlat|soyle|bul|goster|gibi|bana|beni|benim|onu|olmali|olsa|olur|hangisi|bu|cok)\\b|(?:[dt][iu]|yor|acak|ecek|mis|mus)$").containsMatchIn(kalan)) return null
        val yeni = soz.trim().trimEnd('.', '!').replace(Regex("^(?:benim|Benim)\\s+"), "").replaceFirstChar { it.lowercase(TR) }.take(160)
            .let { y -> if (adi) y.replace(Regex("(?<=(?:adı|ismi)\\s)\\p{L}")) { it.value.uppercase(TR) } else y }
        val digerleri = hafiza.oku() - eski.toSet()
        if (digerleri.size >= EN_COK_HAFIZA) return null
        hafiza.yaz(digerleri + yeni)
        return cevap("Aklımda: ${sana(yeni)}." + if (tur.startsWith("en sevdigim")) " Güzel seçim!" else "")
    }

    /** "En sevdiğim renk" → "en sevdiğin renk", "kardeşimin adı" → "kardeşinin adı". */
    private fun sana(s: String) = s.replaceFirst("sevdiğim", "sevdiğin").replaceFirst(Regex("m([ıiuü])n(?= (?:adı|ismi))"), "n$1n")

    private fun kendi(soz: String, t: String): ElSonucu? {
        val a = ayar()
        if (Regex("(gizlen|saklan|kaybol|ekrandan (git|cekil|cik)|ekranda (gezme|dolasma|durma))( artik)?").matches(t)) {
            telefon.maskot(false)
            return ElSonucu.Cevap("Tamam, ekrandan çekildim. Uygulamada \"ekrana gel\" dersen dönerim.", bitir = true)
        }
        if (Regex("(ekrana (gel|cik|don)|ekranda (gez|dolas|dur)\\w*|geri gel)( misin)?").matches(t)) {
            return if (telefon.maskot(true)) cevap("Geliyorum! Uygulamadan çıkınca ekranında gezerim.") else cevap("Ekranda gezmek için iznim yok. Ayarlar'da \"Ekranda gezme\"ye izin ver.")
        }
        if (Regex("(dolasma|gezme|gezinme|yurume|kipirdama|(oldugun )?yerinde dur|oldugun yerde dur|otur)( artik)?").matches(t)) {
            degistir { it.copy(dolas = false) }
            return cevap("Tamam, burada duruyorum.")
        }
        if (Regex("(biraz )?(dolas|gez|gezin|yuru)(abilirsin|sana)?( biraz| artik)?").matches(t)) {
            degistir { it.copy(dolas = true) }
            return cevap("Yaşasın, gezintiye çıkıyorum!")
        }
        Regex("(?:biraz |daha )*(buyu|buyuk ol|kucul|kucuk ol)( biraz)?").matchEntire(t)?.let { m ->
            val yeni = Boy.entries.getOrNull(a.boy.ordinal + if (m.groupValues[1].startsWith("buyu")) 1 else -1) ?: return cevap(if (m.groupValues[1].startsWith("buyu")) "Daha fazla büyüyemem." else "Daha fazla küçülemem.")
            degistir { it.copy(boy = yeni) }
            return cevap("Oldu, şimdi ${yeni.ad.lowercase(TR)} boydayım.")
        }
        if (Regex("\\bkonus|\\bses(in|le|e)\\w*").containsMatchIn(t)) {
            Regex("(?:(?:biraz )?daha |biraz )?(hizli|yavas|cabuk|agir) konus\\w*( misin)?").matchEntire(t)?.let { m ->
                val h = (a.hiz + if (m.groupValues[1] in setOf("hizli", "cabuk")) .15f else -.15f).coerceIn(.8f, 1.4f)
                degistir { it.copy(hiz = h) }
                return cevap(if (h == a.hiz) "Bundan ötesi olmuyor." else "Böyle nasıl?")
            }
            Regex("(?:bir )?(erkek|kadin|kiz) ses(?:i|iyle|ine|ini)?(?: (\\d))?(?: \\w{1,3})?(?: ile)? (?:konus|gec|yap|sec|ol)\\w*( misin)?").matchEntire(t)?.let { m ->
                val bas = if (m.groupValues[1] == "erkek") 5 else 0
                val n = m.groupValues[2].toIntOrNull()?.takeIf { it in 1..5 }?.minus(1) ?: if (bas == 0) 2 else 0
                degistir { it.copy(ses = bas + n) }
                return cevap("Tamam, bundan sonra bu sesle konuşurum.")
            }
            if (Regex("(sesini degistir\\w*|baska (bir )?sesle konus\\w*)( misin)?").matches(t)) {
                val yeni = (a.ses + 1) % SESLER.size
                degistir { it.copy(ses = yeni) }
                return cevap("Bu sesim ${SESLER[yeni].ad}. Beğenmezsen yine \"sesini değiştir\" de.")
            }
        }
        (Regex("^(?:benim )?şehrim\\s+(\\p{L}{3,})[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim()) ?: Regex("^(?:ben )?(\\p{L}{3,})['’][dt][ae]\\s+(?:yaşıyorum|oturuyorum)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim()))?.groupValues?.get(1)
            ?.takeIf { sade(it) !in setOf("neresi", "hangisi", "nere", "nedir", "turkiye") }?.let { x ->
                val yer = x.lowercase(TR).replaceFirstChar { it.titlecase(TR) }
                degistir { it.copy(sehir = yer) }
                return cevap("Tamam, şehrin $yer. Havayı sorunca oraya bakarım.")
            }
        if (Regex("(benim )?(sehrim|yasadigim sehir) (ne|neresi|hangisi)").matches(t)) return cevap(if (a.sehir.isEmpty()) "Şehrini bilmiyorum. \"Şehrim Bandırma\" gibi söyle." else "Şehrin ${a.sehir}.")
        if (Regex("(benim )?(adim|ismim) (ne|neydi|nedir)|ben kimim").matches(t)) return cevap(if (a.isim.isBlank()) "Adını bilmiyorum. \"Adım Deniz\" gibi söyle." else "Adın ${a.isim}.")
        if (Regex("(?:benim )?(?:adimi|ismimi) (?:degistir|duzelt)\\w*(?: misin)?|(?:adimi|ismimi) yanlis (?:biliyorsun|soyluyorsun)").matches(t)) return sor("Sana ne diyeyim?") { c, _ -> c.trim().trimEnd('.', '!').takeIf { it.length in 2..30 && it.split(' ').size <= 2 }?.let { kendi(if (sade(it).startsWith("adim ")) it else "Adım $it", "adim " + sade(it)) } }
        val ad = (Regex("^(?:tini[, ]+)?(?:benim\\s+)?(?:adım|ismim)\\s+(\\p{L}+(?:\\s\\p{L}+)?)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim())
            ?: Regex("^(?:tini[, ]+)?bana\\s+(\\p{L}+(?:\\s\\p{L}+)?)\\s+(?:de|diyebilirsin|diye seslen|diye hitap et)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim()))?.groupValues?.get(1)
        if (ad != null && sade(ad).split(' ').none { it in setOf("ne", "neydi", "degil", "neden", "kotu", "guzel", "bir", "yalan", "dogruyu", "hic", "gibi", "kadar", "icin", "ile", "cikti", "var", "yok", "bunu", "sunu", "onu") }) {
            val temiz = ad.split(' ').joinToString(" ") { x -> x.lowercase(TR).replaceFirstChar { c -> c.titlecase(TR) } }
            degistir { it.copy(isim = temiz) }
            return cevap("Memnun oldum $temiz!")
        }
        return null
    }

    private fun saatYaz(s: Int, d: Int) = "%d.%02d".format(s, d)

    // --- telefon ---
    private fun fener(t: String): ElSonucu? {
        if (!Regex("\\b(fener\\w*|el feneri\\w*|flas\\w*)\\b").containsMatchIn(t) && !Regex("telefonun isi(?:k|gi|gini|klari|klarini) (?:yak|ac|sondur|kapat)\\w*(?: misin)?").matches(t)) return null
        val kapat = Regex("\\b(kapat\\w*|sondur\\w*)\\b").containsMatchIn(t)
        if (!kapat && !Regex("\\b(ac\\w*|yak\\w*)\\b|^(?:el )?fener(?:i)?$").containsMatchIn(t)) return null
        return yapildi(telefon.fener(!kapat), if (kapat) "Feneri kapattım." else "Feneri açtım.", "Fenere ulaşamadım. Kamera açıksa önce onu kapat.")
    }

    // --- alışveriş listesi ---
    private fun alisveris(soz: String, t: String): ElSonucu? {
        val eldeki = liste.oku()
        if (Regex("(?:(?:benim )?alisveris )?liste(?:m|mi|yi|mde|de|sinde|sini)?(?: (?:ne\\w*(?: var| kaldi)?|oku\\w*|goster\\w*|soyle\\w*))(?: misin)?|(?:(?:alisveris|yapilacaklar) liste\\w*|ne alacaktim|ne alacagim|marketten ne alacaktim)").matches(t)) {
            return cevap(if (eldeki.isEmpty()) "Alışveriş listen boş." else "Alışveriş listende: ${eldeki.joinToString()}.")
        }
        if (Regex("(?:alisveris )?liste(?:mde|de|sinde) kac (?:sey|tane|urun)(?: (?:var|kaldi))?").matches(t)) return cevap(if (eldeki.isEmpty()) "Alışveriş listen boş." else "${eldeki.size} şey var: ${eldeki.joinToString()}.")
        if (Regex("(?:(?:alisveris )?liste(?:ye|me|sine)|alisveris listeme) (?:bir sey |sunu |bunlari )?(?:ekle|yaz|koy)\\w*(?: misin)?").matches(t)) return sor("Ne ekleyeyim?", serbest = true) { c, _ -> isle("listeye ${c.trim().trimEnd('.', '!')} ekle", false, {}, null) }
        // "Süt ekmek yumurta al listeye", "listeye yaz süt ekmek".
        Regex("(?:(?:(?:alisveris )?listesine|listeye) (?:yaz|ekle|al) (.+)|(.+) (?:al|yaz|ekle|koy) listeye)").matchEntire(t)?.takeIf { it.groupValues.drop(1).joinToString("").split(' ').size <= 6 }?.let {
            val ne = Regex("(?i)\\b(?:alışveriş\\s+)?liste(?:ye|sine)\\s+(?:yaz|ekle|al)\\s+|\\s+(?:al|yaz|ekle|koy)\\s+listeye").replace(soz.trim().trimEnd('.', '!'), "").trim()
            if (ne.isNotEmpty() && ne != soz.trim()) return alisveris("Listeye $ne ekle", hazirla("Listeye $ne ekle"))
        }
        // "Sütü aldım": listedeyse düşer, değilse sohbettir.
        Regex("(?:marketten |ben )?(\\w+(?: \\w+)?) aldim").matchEntire(t)?.let { m ->
            val alinan = sec(eldeki, m.groupValues[1]) { it }.takeIf { it.size == 1 } ?: return@let
            liste.yaz(eldeki - alinan.toSet())
            return cevap("Listeden çıkardım: ${alinan[0]}. " + (eldeki - alinan.toSet()).let { if (it.isEmpty()) "Liste bitti!" else "Kalanlar: ${it.joinToString()}." })
        }
        if (Regex("(?:(?:butun |tum )?alisveris )?liste(?:mi|yi|sini)? (?:sil|temizle|bosalt)\\w*(?: misin)?").matches(t)) {
            liste.yaz(emptyList())
            return cevap("Alışveriş listeni boşalttım.")
        }
        val s = soz.trim().trimEnd('.', '!', '?')
        (Regex("$LISTE_ADI(?:ye|me|sine|e|a)\\s*[:,]?\\s+(.+?)\\s+(?:ekle|yaz|koy)$FIIL_EKI$", RegexOption.IGNORE_CASE).find(s) ?: Regex("^(.+?)[yn]?\\s+$LISTE_ADI(?:ye|me|sine)\\s+(?:ekle|yaz|koy)$FIIL_EKI$", RegexOption.IGNORE_CASE).find(s))?.let { m ->
            val yeni = m.groupValues[1].replace(Regex("(?<=\\S)\\s+al$", RegexOption.IGNORE_CASE), "").replace(Regex("^(?:tini|lütfen|bana)[, ]+", RegexOption.IGNORE_CASE), "").split(Regex("\\s*,\\s*|\\s+(?:ve|ile|bir de)\\s+", RegexOption.IGNORE_CASE)).flatMap { x -> x.trim().split(Regex("\\s+")).let { l -> if (l.size > 1 && l.all { sade(it) in MARKET }) l else listOf(x) } }.map { it.trim().take(80) }.filter { it.isNotEmpty() }
            val eklenen = yeni.filter { y -> eldeki.none { sade(it) == sade(y) } }.distinctBy(::sade)
            if (eklenen.isEmpty()) return cevap("Zaten listende: ${yeni.joinToString()}.")
            if (eldeki.size + eklenen.size > 100) return cevap("Listen çok uzadı. Önce \"listeyi temizle\" de.")
            liste.yaz(eldeki + eklenen)
            return cevap("Listeye ekledim: ${eklenen.joinToString()}.")
        }
        val silinen = Regex("(?:alisveris )?liste(?:den|mden|sinden) (.+?) (?:sil|cikar|kaldir)\\w*(?: misin)?").matchEntire(t) ?: Regex("(.+?) (?:alisveris )?liste(?:den|mden|sinden) (?:sil|cikar|kaldir)\\w*(?: misin)?").matchEntire(t) ?: return null
        return if (eldeki.isEmpty()) cevap("Alışveriş listen boş.") else birini(eldeki, silinen.groupValues[1], "şey", { it }) { x -> liste.yaz(eldeki - x.toSet()) }
    }

    private fun not(soz: String, t: String): ElSonucu? {
        if (Regex("notlar(im|imi)?( neler| ne)?( oku\\w*| goster\\w*| soyle\\w*)?|ne not aldi\\w*").matches(t)) {
            val n = notlar.oku()
            return cevap(if (n.isEmpty()) "Hiç notun yok." else "Notların: " + n.joinToString("; ") + ".")
        }
        Regex("(\\w+(?: \\w+)?) notlar(?:im|imi)?(?: (?:neler|ne|oku\\w*|goster\\w*|soyle\\w*|bul\\w*))?(?: misin)?").matchEntire(t)?.takeIf { "ortalama" !in t && it.groupValues[1] !in setOf("butun", "tum", "benim") }?.let { m ->
            val n = notlar.oku().ifEmpty { return cevap("Hiç notun yok.") }
            val l = sec(n, m.groupValues[1]) { it }
            return cevap(if (l.isEmpty()) "Notlarında böyle bir şey bulamadım." else l.joinToString("; ", postfix = "."))
        }
        if (Regex("(?:en )?son not(?:um|u|umu)?(?: (?:ne\\w*|oku\\w*|soyle\\w*))?(?: misin)?").matches(t)) return cevap(notlar.oku().lastOrNull()?.let { "Son notun: $it." } ?: "Hiç notun yok.")
        Regex("notlar(?:da|imda|imin icinde) (.+?) (?:ara|bul|var mi)\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val l = sec(notlar.oku(), m.groupValues[1]) { it }
            return cevap(if (l.isEmpty()) "Notlarında böyle bir şey bulamadım." else l.joinToString("; ", postfix = "."))
        }
        if (Regex("(butun |tum )?notlar(im|imi) (sil|temizle)\\w*").matches(t)) {
            notlar.yaz(emptyList())
            return cevap("Notlarını sildim.")
        }
        Regex("(?:(.+) )?not(?:u|umu|unu) (?:sil|kaldir)\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val n = notlar.oku()
            return if (n.isEmpty()) cevap("Hiç notun yok.") else birini(n.withIndex().toList(), m.groupValues[1], "not", { it.value }) { x -> notlar.yaz(n.filterIndexed { i, _ -> x.none { it.index == i } }) }
        }
        val m = Regex("^.*?(?<!\\p{L})(?:not al|not et|bunu yaz|şunu yaz|sunu yaz)(?:sana|sene|ıver|iver|(?:ar|er|ır|abilir|ebilir)\\s+m[ıi]s[ıi]n)?(?!\\p{L})(?!\\s+(?:de[dr]i|demek|diyor))[\\s:,.?]*(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(soz.trim())
            ?: Regex("^not\\s*:\\s*(.+)$", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)).find(soz.trim())
        if (m != null) {
            notlar.yaz(notlar.oku() + m.groupValues[1].trim().trimEnd('.'))
            return cevap("Not aldım: ${m.groupValues[1].trim().trimEnd('.')}.")
        }
        if (Regex("(?:bunu|sunu|soyledigini|bu cevabi|cevabi)(?: da)? not (?:al|et)\\w*(?: misin)?|(?:bunu|bu cevabi|cevabi) notlarima (?:ekle|yaz|kaydet)\\w*(?: misin)?").matches(t)) {
            val son = sonSoz()?.takeIf { it.isNotBlank() } ?: return sor("Ne yazayım?", serbest = true) { c, _ -> not("not al $c", "") }
            notlar.yaz(notlar.oku() + kopyalik(son).replace(Regex("\\s+"), " ").take(400))
            return cevap("Son söylediğimi notlarına yazdım.")
        }
        // "Kilom 60, not et": yazılacak olan önce söylenir.
        Regex("^(.{3,}?)[,:]?\\s+(?:bunu |diye )?not (?:et|al|alır mısın|eder misin)[.!]?$", RegexOption.IGNORE_CASE).find(soz.trim())?.takeIf { !Regex("\\b(?:nasil|neden|niye|ne|hangi|kac|bana|lutfen|sana|dedi\\w*)\\b").containsMatchIn(sade(it.groupValues[1])) }?.let {
            notlar.yaz(notlar.oku() + it.groupValues[1].trim())
            return cevap("Not aldım: ${it.groupValues[1].trim()}.")
        }
        return if (Regex("(bana )?not (al|et)\\w*").matches(t)) sor("Ne yazayım?", serbest = true) { c, _ -> not("not al $c", "") } else null
    }

    private fun muzik(t: String): ElSonucu? {
        if (Zihin.DEVAM.matches(t) && sonSoz()?.let { it.endsWith("…") || it.length > 250 } == true) return null // Masalın devamı isteniyor, müziğin değil.
        if (t == "devam et" && sonSoz()?.let { s -> !Regex("^(?:Durdurdum|Oynatıyorum|Sonrakine|Öncekine|YouTube|Spotify)").containsMatchIn(s) } == true) return null // Ortada müzik yok, sohbet sürüyor.
        val m = "\\b(muzi[kg]\\w*|sarki\\w*|video\\w*|parca\\w*)"
        if (Regex("(?:bir |biraz )?(?:sarki|muzik|sarkilar|bir seyler) (?:ac|cal|oynat|koy)\\w*(?: misin)?").matches(t)) {
            telefon.medya(Tus.OYNAT)
            return cevap("Oynatıyorum. Ses gelmezse \"Tarkan çal\" gibi ne istediğini söyle ya da \"Spotify'ı aç\" de.")
        }
        val tus = when {
            Regex("$m.*\\b(durdur\\w*|duraklat\\w*|kapat\\w*|sustur\\w*|kes)\\b").containsMatchIn(t) || t in setOf("durdur", "duraklat") -> Tus.DURAKLAT
            Regex("\\b(sonraki|siradaki|diger|baska) (sarki|parca|muzik|video)\\w*|\\b(sarki|parca)\\w* (gec|atla|degistir)\\w*").containsMatchIn(t) -> Tus.SONRAKI
            Regex("\\bonceki (sarki|parca|muzik|video)\\w*").containsMatchIn(t) -> Tus.ONCEKI
            Regex("(muzi[kg]\\w*|sarki\\w*|video\\w*)( devam)? (oynat|cal|baslat|devam et|devam ettir|surdur|et)\\w*|devam et(tir)?").matches(t) -> Tus.OYNAT
            else -> return null
        }
        telefon.medya(tus)
        return ElSonucu.Cevap(
            when (tus) {
                Tus.DURAKLAT -> "Durdurdum."
                Tus.OYNAT -> "Oynatıyorum. Ses gelmezse önce bir müzik uygulaması aç."
                Tus.SONRAKI -> "Sonrakine geçtim."
                Tus.ONCEKI -> "Öncekine döndüm."
            },
            bitir = tus != Tus.DURAKLAT,
        )
    }

    private fun ses(t: String): ElSonucu? {
        if (!Regex("^(telefonun |medya |muzigin )?ses(i|in|ini)?\\b|\\bsesi\\b").containsMatchIn(t) || Regex("\\b(kayit|kayd\\w*|mesaj\\w*)\\b|(?:ildi|iliyor|ilmis)$").containsMatchIn(t)) return null
        val yuzde = Regex("(?:yuzde|%) ?(\\d{1,3})|(\\d{1,3}) ?%|\\bsesi? (\\d{1,3})(?: ?[ae])? (?:yap|ayarla|getir|olsun)").find(t)?.let { m -> m.groupValues.drop(1).first { it.isNotEmpty() }.toInt() }
        val yeni = when {
            yuzde != null && Regex("\\b(yap|ayarla|getir|olsun|cikar|indir|ac|kis|al)\\w*\\b").containsMatchIn(t) -> yuzde
            Regex("\\b(sonuna kadar|son ses|en yuksek|full|ful)\\b").containsMatchIn(t) -> 100
            Regex("\\byari(ya|sina)\\b").containsMatchIn(t) -> 50
            Regex("\\b(kis|azalt|dusur|alcalt|indir)\\w*\\b").containsMatchIn(t) -> telefon.ses - 20
            Regex("\\b(ac|artir|yukselt|cikar)\\w*\\b").containsMatchIn(t) -> telefon.ses + 20
            Regex("\\b(kapat|kapa|sustur)\\w*\\b").containsMatchIn(t) -> 0
            else -> return null
        }.coerceIn(0, 100)
        telefon.ses = yeni
        return cevap(if (yeni == 0) "Medya sesini kapattım." else "Medya sesi yüzde $yeni oldu.")
    }

    private fun durum(t: String): ElSonucu? =
        if (Regex("(?:bu |benim )?(?:telefon|cihaz)(?:um|umun|im|imin|un|in)? (?:(?:hangi )?(?:model\\w*|marka\\w*)(?: (?:ne|nedir|hangisi))?|surum\\w*(?: (?:ne|kac|nedir))?|kac android)|(?:android )surum\\w*(?: (?:ne|kac|nedir|kacinci))?|(?:kac|hangi) android(?: surum\\w*)?(?: var)?").matches(t)) cevap(telefon.kimlik()) else
        if (Regex("\\b(pil\\w*|sarj\\w*|batarya\\w*) (yuzde )?(kac|ne kadar|ne durumda|durumu|kaldi)\\b.*|\\b(telefonun|cihazin) durumu.*|\\b(bos yer\\w*|depolama\\w*(?: alan\\w*)?|hafiza\\w*|ram\\w*) (ne kadar|kac|durumu|kaldi|var)\\b.*|\\bne kadar (sarj|pil|yer)\\w*.*").containsMatchIn(t)) cevap(telefon.durum()) else null

    // --- internet ---
    private class HavaSorusu(val gun: Int, val yagis: Boolean, val ruzgar: Boolean)

    private fun havaSor(soz: String, t: String, anlat: (String) -> Unit): ElSonucu? {
        // "Hava nasıl kirlenir", "hava yastığı nasıl çalışır" hava durumu sorusu değildir.
        if (Regex("\\bhava(?:nin)? (?:nasil )?(?:kirl|yasti|basinc|limani|yolu|kuvvet)\\w*|\\bnasil (?:tahmin|olus|ol[cu]ul|hesapla|temizle)\\w*").containsMatchIn(t)) return null
        if (Regex("\\bderecede\\b|\\bvucut\\b|\\bates(?:im|i)\\b").containsMatchIn(t)) return null
        // "Yağmur yağınca mutlu oluyorum", "kar yağsa da okul tatil olsa" sorulmamış, anlatılmıştır.
        if (Regex("\\b(?:kar|yagmur) yag(?:inca|dikca|sa|sin|arken|digi(?:nda)?)\\b").containsMatchIn(t) && Regex("(?:yorum|yoruz|rim|riz|sa|mi|sin)$").containsMatchIn(t)) return null
        if (!Regex("\\bhava(lar)? (durumu\\w*|nasil|kac derece|soguk mu|sicak mi)|\\bhava .*(durumu|kac derece|nasil\\w*)\\b|\\bkac derece|\\bdisari(?:si|da)? (?:hava )?(?:soguk|sicak|nasil|yagmurlu)|\\b(?:mont|hirka|kazak|kaban|ceket) (?:giyeyim|alayim|giymeli|almali)|\\b(yagmur|kar) (yag\\w*|var mi)|\\bruzgar(?:li)? (?:var mi|mi|nasil|olacak mi|kac km\\w*|esecek mi)\\b|\\bsemsiye|^(?:bugun |yarin |disari |okula )*ne giy(?:sem|eyim|meliyim|ecegim)(?: (?:bugun|yarin|disari|okula))*$").containsMatchIn(t)) return null
        val bugun = simdi().toLocalDate()
        val gun = Zaman.gunBul(t, bugun)?.let { java.time.temporal.ChronoUnit.DAYS.between(bugun, it).toInt() } ?: 0
        if (gun !in 0..7) return cevap("En çok bir hafta sonrasını görebiliyorum.")
        val s = HavaSorusu(gun, Regex("\\b(yagmur|kar|semsiye)").containsMatchIn(t), "ruzgar" in t)
        val sozler = soz.replace(Regex("['’]\\p{L}+"), "|").replace(Regex("[^\\p{L}| -]"), " ").split(Regex("\\s+")).filter { it.isNotEmpty() }
        val yer = sozler.filter { sade(it).let { x -> x !in HAVA_SOZU && !x.startsWith("yag") && !x.startsWith("semsiye") && !HAVA_GUNU.matches(x) } }.joinToString(" ").replace("|", "'")
        if (yer.isNotBlank()) return hava(yer, s, anlat)
        val sehir = ayar().sehir
        return if (sehir.isEmpty()) sor("Hangi şehirdesin? Bir kere söyle, sonra hatırlarım.") { c, x -> if (x.split(' ').size <= 3) hava(c, s, anlat) else null } else havaGetir(listOf(sehir), s, anlat)
    }

    /** "Güneş kaçta batıyor". */
    private fun gunes(soz: String, anlat: (String) -> Unit): ElSonucu? {
        val t = soz.replace(Regex("(?:saat )?(kacta|ne zaman) gunes (?=dog|bat)"), "gunes $1 ")
        val m = Regex("(?:(bugun|yarin) )?gunes (?:(bugun|yarin) )?(?:saat )?(?:kacta|ne zaman) (dog|bat)\\w*").matchEntire(t) ?: Regex("(?:(bugun|yarin) )?()(?:gun|gunes) (dog|bat)[iu]mi (?:saat )?(?:kacta|ne zaman)").matchEntire(t) ?: return null
        if (!ayar().internet) return cevap(INTERNET_KAPALI)
        val sehir = ayar().sehir.ifEmpty { return cevap("Önce şehrini söyle: \"Şehrim Bandırma\" gibi. Sonra yine sor.") }
        val yarin = "yarin" in m.groupValues
        anlat("Güneşe bakıyorum")
        return try {
            val (dogus, batis) = internet.gunes(sehir, if (yarin) 1 else 0) ?: return cevap("$sehir diye bir yer bulamadım.")
            cevap("$sehir için ${if (yarin) "yarın" else "bugün"} güneş ${dogus.replace(':', '.')} doğuş, ${batis.replace(':', '.')} batış.")
        } catch (e: IOException) {
            cevap(if (e is SunucuHatasi) "Hava durumunu veren yer şu an cevap vermiyor, biraz sonra yine sor." else BAGLANTI_YOK)
        } catch (e: RuntimeException) {
            cevap("Güneş saatlerini okuyamadım, biraz sonra yine sor.")
        }
    }

    private fun hava(yer: String, s: HavaSorusu, anlat: (String) -> Unit): ElSonucu {
        val ad = yer.trim().trimEnd('.', '!', '?')
        val sade = if (ad.contains(Regex("['’]"))) ad.substringBefore('\'').substringBefore('’') else ad
        val eksiz = sade.replace(Regex("(?<=\\p{L}{3})(da|de|ta|te|dayım|deyim|tayım|teyim|dayız|deyiz)$", RegexOption.IGNORE_CASE), "")
        // "İstanbulda" için önce "İstanbul"; "Niğde" gibi adlar için sonra olduğu gibi.
        return havaGetir(listOf(sade, eksiz).distinct().let { if (sade(sade) in SEHIR_DE) it else it.reversed() }, s, anlat)
    }

    private fun havaGetir(adlar: List<String>, s: HavaSorusu, anlat: (String) -> Unit): ElSonucu {
        if (!ayar().internet) return cevap(INTERNET_KAPALI)
        anlat("Havaya bakıyorum")
        return try {
            for (ad in adlar) internet.hava(ad, s.gun, s.yagis, s.ruzgar)?.let { (yer, metin) ->
                if (ayar().sehir.isEmpty()) degistir { it.copy(sehir = yer) }
                return cevap(metin)
            }
            cevap("${adlar.last()} diye bir yer bulamadım.")
        } catch (e: SunucuHatasi) {
            cevap("Hava durumunu veren yer şu an cevap vermiyor, biraz sonra yine sor.")
        } catch (e: IOException) {
            cevap(BAGLANTI_YOK)
        } catch (e: RuntimeException) {
            cevap("Hava durumunu okuyamadım, biraz sonra yine sor.")
        }
    }

    /** "100 dolar kaç lira": kuru Avrupa Merkez Bankası'ndan alır, hesabı kod yapar. */
    private fun doviz(t: String, anlat: (String) -> Unit): ElSonucu? {
        // "3 tane 15 liralık simit kaç lira" kur değil, çarpmadır.
        if (Regex("\\blira(?:lik|ya)\\b").containsMatchIn(t)) return null
        if ("bin " in t && Sayilar.rakamla(t) != t) return doviz(Sayilar.rakamla(t), anlat)
        val m = Regex("(?:(\\d+(?:[.,]\\d+)?) )?(dolar|euro|avro|sterlin|pound)\\w*( kuru)?( su an| bugun)? (kac|ne kadar|kuru|ne)\\b.*").matchEntire(t)
        val ters = Regex("(\\d+(?:[.,]\\d+)?) (?:turk )?(?:lira|tl)\\w* (?:kac|ne kadar) (dolar|euro|avro|sterlin|pound)\\w*.*").matchEntire(t)
        if (m == null && ters == null || !ayar().internet) return null
        val ad = (m?.groupValues?.get(2) ?: ters!!.groupValues[2]).let { if (it == "avro") "euro" else if (it == "pound") "sterlin" else it }
        val miktar = (m?.groupValues?.get(1) ?: ters!!.groupValues[1]).replace(',', '.').toDoubleOrNull() ?: 1.0
        anlat("Kura bakıyorum")
        val (kur, gun) = try { internet.kur(PARA.getValue(ad)) } catch (e: IOException) { return null } catch (e: RuntimeException) { return null }
        fun yaz(d: Double) = String.format(TR, if (d < 1000) "%.2f" else "%,.0f", d)
        fun tam(d: Double) = if (d % 1.0 == 0.0) String.format(TR, "%,.0f", d) else yaz(d)
        val gunu = gun.format(DateTimeFormatter.ofPattern("d MMMM", TR))
        return cevap(
            if (m != null) "${tam(miktar)} $ad ${yaz(miktar * kur)} lira. Avrupa Merkez Bankası'nın $gunu kuru, bankanda biraz farklı olabilir."
            else "${tam(miktar)} lira ${yaz(miktar / kur)} $ad. Avrupa Merkez Bankası'nın $gunu kuru, bankanda biraz farklı olabilir.",
        )
    }

    /** "Atatürk kimdir", "fotosentez nedir": Vikipedi'den kısa bilgi getirir, sözü model kurar. Bulamazsa model kendi bildiğini söyler. */
    private fun bilgi(soz: String, t: String, anlat: (String) -> Unit): ElSonucu? {
        if (!ayar().internet || !BILGI.containsMatchIn(t) || BILGI_DEGIL.containsMatchIn(t) || t.split(' ').size !in 2..12) return null
        anlat("Vikipedi'ye bakıyorum")
        val sorgu = soz.replace(Regex("(?i)\\b(bana|tini|lütfen|kimdir|nedir|ne demek(tir)?|hakkında|bilgi|ver(ir misin)?|anlat(ır mısın)?|kısaca)\\b|[?.!]"), " ").replace(Regex("\\s+"), " ").trim()
        if (sorgu.length < 2) return null
        val s = try { internet.vikipedi(sorgu) } catch (e: IOException) { return null } catch (e: RuntimeException) { return null }
        return if (s.isEmpty()) null else ElSonucu.Bilgi(s.joinToString("\n") { "- ${it.baslik}: ${it.ozet.take(450)}" })
    }

    private fun arama(soz: String, t: String, anlat: (String) -> Unit): ElSonucu? {
        if (!Regex("\\b(internet\\w*|google\\w*|web\\w*)\\b.*\\b(ara|arar|arat|bak|arastir|bul)\\w*\\b|\\barastir\\w*$").containsMatchIn(t)) return null
        val sorgu = soz.replace(Regex("(?i)\\b(internette|internetten|internete|google'?da|google’da|google'?dan|webde|bana|benim için|lütfen|tini)\\b"), " ")
            .replace(Regex("(?i)\\s+(ara(sana|r mısın)?|arat|bak(sana|ar mısın)?|araştır(ır mısın|sana)?|bul(ur musun|sana)?)\\s*[.!?]*\\s*$"), "").replace(Regex("\\s+"), " ").trim()
        if (sorgu.isEmpty()) return sor("Neyi arayayım?", serbest = true) { c, _ -> bul(c.trim(), anlat) }
        return bul(sorgu, anlat)
    }

    private fun guncel(soz: String, t: String, anlat: (String) -> Unit): ElSonucu? {
        if (!GUNCEL.containsMatchIn("$t ") || Regex("\\b(?:sev|sikil|nefret|hoslan)\\w*(?:yorum|m)$").containsMatchIn(t)) return null
        if (!ayar().internet) return cevap(INTERNET_KAPALI)
        return bul(soz.trim(), anlat)
    }

    private fun bul(sorgu: String, anlat: (String) -> Unit): ElSonucu {
        if (!ayar().internet) return cevap(INTERNET_KAPALI)
        anlat("İnternette arıyorum")
        val s = try { internet.ara(sorgu) } catch (e: IOException) {
            return cevap(if (e is SunucuHatasi) "Arama sitesi şu an cevap vermiyor. \"Google'da ${sorgu.take(40)} aç\" dersen tarayıcıda açarım." else BAGLANTI_YOK)
        } catch (e: RuntimeException) {
            return cevap("Arama sonuçlarını okuyamadım, biraz sonra yine dene.")
        }
        if (s.isEmpty()) return cevap("Bununla ilgili bir şey bulamadım. \"Google'da ${sorgu.take(40)} aç\" dersen tarayıcıda açarım.")
        return ElSonucu.Bilgi(s.take(4).joinToString("\n") { "- ${it.baslik.take(100)}: ${it.ozet.take(260)}" })
    }

    // --- açma ---
    private fun harita(soz: String, t: String): ElSonucu? {
        // "En yakın eczane nerede", "nöbetçi eczane": yerini Tini bilmez, harita bilir.
        Regex("(?i)^(?:bana\\s+)?(?:haritada(?:n)?\\s+)?((?:en yakın(?:daki|ımdaki)?|yakındaki|yakınımdaki|nöbetçi)\\s+\\p{L}+(?:\\s+\\p{L}+)??)(?:\\s+(?:nerede|neresi|bul|göster|var mı|hangisi)\\p{L}*)?[.?!]*$").find(soz.trim())?.let { m ->
            val yer = m.groupValues[1].lowercase(TR)
            return acildi(telefon.adresAc("https://www.google.com/maps/search/?api=1&query=${kod(yer)}"), "Haritada \"$yer\" aramasını açtım.")
        }
        val m = Regex("(?i)^(?:(?:yarın|bugün|şimdi|buradan|ben)\\s+)*(.*?)(?:['’]?\\s?(?:[yn]?[ea]))?\\s+(?:yol tarifi|nasıl gid\\w*|nasil gid\\w*)").find(soz.trim())
        val yer = m?.groupValues?.get(1)?.trim()
            ?: Regex("(?i)haritada\\s+(.+?)(?:['’]?[yn]?[ıiuü])?\\s+(?:göster|aç|bul)\\w*").find(soz)?.groupValues?.get(1)
            ?: return null
        if (yer.isEmpty()) return null
        val a = if ("tarif" in t || "gid" in t) "https://www.google.com/maps/dir/?api=1&destination=${kod(yer)}" else "https://www.google.com/maps/search/?api=1&query=${kod(yer)}"
        return acildi(telefon.adresAc(a), "${yer.replaceFirstChar { it.titlecase(TR) }} için haritayı açtım.")
    }

    private fun youtube(soz: String, t: String): ElSonucu? {
        Regex("(?i)spotify['’]?(?:da|de|dan|den)\\s+(.+?)\\s+(?:aç|ac|ara|oynat|çal|cal|bul|dinlet)\\p{L}*(?:\\s+m[ıi]s[ıi]n)?\\s*[.!?]*$").find(soz.trim())?.groupValues?.get(1)?.let { ne ->
            return acildi(telefon.adresAc("https://open.spotify.com/search/${kod(ne).replace("+", "%20")}"), "Spotify'da \"$ne\" aramasını açtım.")
        }
        val yt = Regex("(?i)youtube['’]?[uü]?\\s+aç(?:ıp)?(?:\\s+ve)?\\s+(.+?)\\s+(?:ara|bul|oynat|çal|izle)\\p{L}*\\s*[.!?]*$").find(soz.trim()) ?: Regex("(?i)youtube(?:['’]?(?:da|de|dan|den))\\s+(.+?)\\s+(?:aç|ac|ara|oynat|çal|cal|bul|izle)\\p{L}*(?:\\s+m[ıi]s[ıi]n)?\\s*[.!?]*$").find(soz.trim())
        val sarki = Regex("(?i)^(?:bana\\s+)?(.+?)\\s+(?:(?:şarkısını|sarkisini|şarkıları|şarkılarını|sarkilarini|şarkısı|klibini|türküsünü|parçasını|şarkı|müzik)\\s+(?:aç|ac|çal|cal|oynat)(?!ış)|çal(?!ış|ın|ar(?!\\s+m)|m|dı|abil)|dinlet)\\p{L}*(?:\\s+m[ıi]s[ıi]n)?\\s*[.!?]*$").find(soz.trim())
        val ne = yt?.groupValues?.get(1) ?: sarki?.takeIf { sade(it.groupValues[1]) !in setOf("bir", "su", "bu", "bana bir", "baska", "baska bir", "biraz", "youtube", "yt", "spotify", "apple") }?.takeIf { sade(it.groupValues[1]).split(' ').none { s -> s in setOf("alarm", "zil", "bir", "su", "bu") } || "sarki" in t }?.let { s ->
            s.groupValues[1] + if (Regex("sarki|klib|turku").containsMatchIn(t)) " şarkıları" else ""
        } ?: return null
        return acildi(telefon.adresAc("https://www.youtube.com/results?search_query=${kod(ne)}"), "YouTube'da \"$ne\" aramasını açtım.")
    }

    private fun numara(t: String): ElSonucu? {
        val n = Regex("((?:\\+?\\d[ ]?){3,14})(?:yi|i|u|e|ye|numarayi|numarasini)? ?ara\\w*( misin)?").matchEntire(t)?.groupValues?.get(1)?.replace(" ", "") ?: return null
        return acildi(telefon.numaraCevir(n), "$n numarasını yazdım, aramak için yeşil tuşa bas.")
    }

    private fun kisiAra(soz: String, t: String): ElSonucu? {
        if (Regex("(?:polis|ambulans|itfaiye|jandarma)\\w* (?:cagir|ara|haber ver|lazim)\\w*(?: misin)?").matches(t)) return acildi(telefon.numaraCevir("112"), "Hepsi 112'de. Numarayı yazdım, aramak için yeşil tuşa bas.")
        Regex("(?i)^(?:wikipedia|vikipedi)\\p{L}*['’]?(?:da|de|dan|den)?\\s+(.+?)\\s+ara\\p{L}*\\s*[.!?]*$").find(soz.trim())?.groupValues?.get(1)?.let { ne ->
            return acildi(telefon.adresAc("https://tr.wikipedia.org/w/index.php?search=${kod(ne)}"), "Vikipedi'de \"$ne\" aramasını açtım.")
        }
        Regex("(?:.+ )?(?:numarasi|telefonu|telefon numarasi)(?: (?:ne|kac|nedir|soyle\\w*|oku\\w*))").matchEntire(t)?.let {
            val kim = soz.trim().replace(Regex("(?i)\\s+(?:telefon )?(?:numarası|telefonu)\\s.*$"), "").replace(Regex("(?i)['’]?(?:[ıiuü]n|n[ıiuü]n)$"), "").trim()
            if (kim.isEmpty() || kim.split(' ').size > 3) return null
            val k = telefon.rehber(kim) ?: return cevap("Rehbere bakmak için iznim yok. Ayarlar'da Rehber'e izin ver.")
            return if (k.isEmpty()) cevap("Rehberinde \"$kim\" bulamadım.") else cevap(k.take(3).joinToString("; ", postfix = ".") { "${it.ad}: ${it.numara}" })
        }
        val m = Regex("(.+?) ara(r misin|sana|yalim|yabilir misin)?").matchEntire(t) ?: return null
        if (m.groupValues[1].split(' ').size > 3 || m.groupValues[1] in setOf("bir", "su", "bu")) return null
        val ham = soz.trim().replace(Regex("(?i)\\s+ara\\p{L}*(\\s+m[ıi]s[ıi]n)?\\s*[.!?]*$"), "").replace(Regex("(?i)^(tini|lütfen|hadi|bana)[, ]+"), "").replace(Regex("(?i)['’]?[ıiuü]n(?:[ıiuü]n)?\\s+(?:telefon )?(?:telefonunu|numarasını)$"), "")
        val kok = ham.substringBefore('\'').substringBefore('’').trim()
        val adaylar = (listOf(kok) + if (kok == ham) hallerden(kok) else emptyList()).distinct()
        for (a in adaylar) {
            val k = telefon.rehber(a) ?: return cevap("Birini aramak için rehber iznine ihtiyacım var. Ayarlar'da Rehber'e izin ver.")
            if (k.isEmpty()) continue
            return kisiSec(k, a) { acildi(telefon.numaraCevir(it.numara), "${it.ad} için numarayı açtım, aramak için yeşil tuşa bas.") }
        }
        return cevap("Rehberinde \"$kok\" bulamadım. İnternette aramamı istersen \"internette $kok ara\" de.")
    }

    /** Bulunan tek kişiyse işi yapar, birkaç kişiyse hangisi olduğunu sorar. */
    private fun kisiSec(bulunan: List<Kisi>, aranan: String, is_: (Kisi) -> ElSonucu): ElSonucu {
        val k = bulunan.filter { sade(it.ad) == sade(aranan) }.ifEmpty { bulunan }.distinctBy { it.ad }
        if (k.size == 1) return is_(k[0])
        val ilk = k.take(4)
        return sor("Birkaç kişi buldum: ${ilk.joinToString { it.ad }}. Hangisi?", serbest = true) { _, t ->
            val sira = when {
                Regex("\\b(ilk\\w*|birinci\\w*)\\b").containsMatchIn(t) -> 0
                Regex("\\bikinci\\w*\\b").containsMatchIn(t) -> 1
                Regex("\\bucuncu\\w*\\b").containsMatchIn(t) -> 2
                Regex("\\bson\\w*\\b").containsMatchIn(t) -> ilk.lastIndex
                else -> -1
            }
            val sozler = t.split(' ').flatMap { listOf(it) + hallerden(it) }.toSet()
            val secilen = ilk.getOrNull(sira) ?: ilk.map { x -> x to sade(x.ad).split(' ').count { it in sozler } }.filter { it.second > 0 }.sortedByDescending { it.second }
                .let { p -> p.firstOrNull()?.takeIf { p.size == 1 || p[1].second < it.second }?.first }
            secilen?.let(is_)
        }
    }

    private fun mesaj(soz: String): ElSonucu? {
        // "Anneme eve geliyorum yaz": yalnız yakınlar için; "şiire başlık yaz" mesaj değildir.
        Regex("^(annem|babam|ablam|abim|kardeşim|dedem|babaannem|anneannem|teyzem|halam|amcam|day[ıi]m|eşim)[ea]\\s+(.+)\\s+(?:yaz|de|söyle)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m ->
            if (!Regex("\\b(mesaj|sms|whatsapp|mektup|siir|ne|bir sey|hediye|not)\\b").containsMatchIn(sade(m.groupValues[2]))) return mesaj("${m.groupValues[1]}e mesaj yaz ${m.groupValues[2]}")
        }
        Regex("^(?:tini[, ]+)?(whatsapp|sms)['’]?\\s?(?:t[ae]n|d[ae]n)\\s+(\\p{L}+['’]?[ea])\\s+(.+?)\\s+diye\\s+(?:mesaj\\s+)?(?:at|gönder|yaz|yolla)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m -> return mesaj("${m.groupValues[2]} ${m.groupValues[1]} mesaj yaz ${m.groupValues[3]}") }
        Regex("^(annem|babam|ablam|abim|kardeşim|dedem|babaannem|anneannem|teyzem|halam|amcam|day[ıi]m|eşim)[ea]\\s+(?:bir şey\\s+)?yaz(?:ar mısın)?[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m -> return mesaj("${m.groupValues[1]}e mesaj yaz") }
        // "WhatsApp'tan Ali'ye yaz: neredesin" sözün düzü "Ali'ye WhatsApp mesaj yaz: neredesin".
        Regex("^(?:tini[, ]+)?(whatsapp|sms)['’]?\\s?(?:t[ae]n|d[ae]n|\\s+ile|l[ea])\\s+(.+?['’]?[yn]?[ea])\\s+(?:bir\\s+)?(?:mesaj\\s+)?((?:at|gönder|yaz|yolla)(?!\\p{L}).*)$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m -> return mesaj("${m.groupValues[2]} ${m.groupValues[1]} mesaj ${m.groupValues[3]}") }
        // "Ali'ye WhatsApp'tan yaz geliyorum".
        Regex("^(?:tini[, ]+)?(\\p{L}+['’]?\\s?[yn]?[ea])\\s+(whatsapp|sms)['’]?\\s?(?:t[ae]n|d[ae]n|\\s+ile|l[ea])\\s+(?:at|gönder|yaz|yolla)[\\s:,]+(.+)$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m -> return mesaj("${m.groupValues[1]} ${m.groupValues[2]} mesaj yaz ${m.groupValues[3]}") }
        // "WhatsApp'tan anneme naber yaz".
        Regex("^(?:tini[, ]+)?(whatsapp|sms)['’]?\\s?(?:t[ae]n|d[ae]n)\\s+(\\p{L}+['’]?[ea])\\s+(.+?)\\s+(?:diye\\s+)?(?:mesaj\\s+)?(?:at|gönder|yaz|yolla)[.!]*$", RegexOption.IGNORE_CASE).find(soz.trim())?.let { m -> return mesaj("${m.groupValues[2]} ${m.groupValues[1]} mesaj yaz ${m.groupValues[3]}") }
        val m = Regex("^(?:tini[, ]+)?(?:lütfen\\s+)?(.+?)['’]?(?:\\s?[yn]?[ea])\\s+(?:(whatsapp|sms)\\S*\\s+)?(?:bir\\s+)?(?:mesaj|sms)\\s+(?:at|gönder|yaz|yolla)(?!m[ae]|[dt][ıi]|m[ıi]yor|[ıi]yor|m[ıi][şs])\\p{L}*(?:\\s+m[ıi]s[ıi]n)?[\\s:,.?!]*(.*)$", RegexOption.IGNORE_CASE)
            .find(soz.trim()) ?: return null
        val (kim, yol, metin) = m.destructured
        // "Ona mesaj atsam mı" fikir sormaktır; kim olduğu da belli değildir.
        if (Regex("^(?:o|on|bu|bun|su|sun|bana|ban|san)$").matches(sade(kim)) || Regex("\\b(?:at|yaz|gonder|yolla)(?:sam|sak|mali|ayim|alim)\\w* mi(?:yim|yiz)?\\b").containsMatchIn(sade(soz))) return null
        val k = telefon.rehber(kim.trim()) ?: return cevap("Mesaj hazırlamak için rehber iznine ihtiyacım var. Ayarlar'da Rehber'e izin ver.")
        if (k.isEmpty()) return cevap("Rehberinde \"${kim.trim()}\" bulamadım.")
        val whatsapp = sade(yol).startsWith("whatsapp")
        return kisiSec(k, kim.trim()) { kisi ->
            fun hazirla(ne: String) = acildi(telefon.mesajYaz(kisi.numara, ne.trim(), whatsapp), "${kisi.ad} için mesajı hazırladım. Göndermek için sen bas.")
            if (metin.isNotBlank()) hazirla(metin) else sor("${kisi.ad} kişisine ne yazayım?", serbest = true) { c, _ -> hazirla(c) }
        }
    }

    /** Android'in uygulamalara kapattığı ayarlar: Tini doğru sayfayı açar, kullanıcı dokunur. */
    private fun telefonAyari(t: String): ElSonucu? {
        if (Regex("(?:sessiz mod|sessiz moda? (?:al|gec|ac)\\w*|sessizde? kal\\w*)").matches(t)) return acildi(telefon.ayarSayfasi(AyarSayfasi.SES), "Ses ayarını açtım, sessize oradan al. Yalnız ben susayım dersen \"sesli cevap verme\" de.")
        if (Regex("(?:yazi(?:lar)?(?:yi|i| tipini| boyutunu)?|harfleri?) (?:buyut|kucult|daha buyuk yap)\\w*(?: misin)?|yazi(?:lar)?(?:n|in)? (?:cok )?kucuk(?: (?:kaliyor|geliyor|gorunuyor))?|yazilari (?:okuyamiyorum|goremiyorum)").matches(t)) return acildi(telefon.ayarSayfasi(AyarSayfasi.EKRAN), "Ekran ayarını açtım. Yazı boyutunu oradan değiştirince benim yazım da büyür.")
        if (Regex("(?:kible|kabe) (?:ne taraf\\w*|nerede|hangi (?:yon|taraf)\\w*|yonu\\w*|bul\\w*|goster\\w*)|kibleyi (?:bul|goster)\\w*(?: misin)?").matches(t)) return acildi(telefon.adresAc("https://qiblafinder.withgoogle.com/"), "Google'ın kıble bulucusunu açtım. Telefonu düz tut, konum isterse izin ver.")
        TELEFON_DERDI.firstOrNull { it.first.matches(t) }?.let { return cevap(it.second) }
        if (Regex("zil ses(?:i|imi|ini) (?:degistir|ayarla|sec)\\w*(?: misin)?").matches(t)) return acildi(telefon.ayarSayfasi(AyarSayfasi.SES), "Ses ayarını açtım, zil sesini oradan seçebilirsin.")
        if (Regex("trafik (?:nasil|var mi|durumu)(?: .*)?").matches(t)) return acildi(telefon.adresAc("https://www.google.com/maps/@?api=1&map_action=map&layer=traffic"), "Haritada trafiği açtım. Kırmızı yollar sıkışık.")
        if (Regex("ses kaydi (?:al|yap|baslat|ac)\\w*(?: misin)?|sesimi kaydet\\w*(?: misin)?").matches(t)) return (uygulamaBul("ses kaydedici", telefon.uygulamalar()) ?: uygulamaBul("kaydedici", telefon.uygulamalar()))?.let { acildi(telefon.ac(it), "${it.ad} açıldı, kaydı oradan başlat.") } ?: cevap("Ses kaydedemem; telefonunun ses kayıt uygulamasının adını söylersen açarım.")
        if (Regex("(?:tini(?:yi|nin)? )?(?:uygulamayi guncelle\\w*|(?:tini(?:yi)? )?guncelle(?:me|n)?\\w*(?: var mi)?|yeni surum(?:un)? var mi)").matches(t)) return cevap("Ayarlar'ın en altındaki sürüme bak. Yeni sürüm olup olmadığına da oradan bakılır; çıkınca indirip kurabilirsin.")
        if (Regex("(?:senin )?surumun (?:kac|ne)|(?:hangi|kacinci) surumsun").matches(t)) return cevap(telefon.kimlik())
        if (Regex("(?:son )?(?:cizdigin |bu )?resmi (?:kaydet|galeriye (?:kaydet|at))\\w*(?: misin)?").matches(t)) return cevap("Resme dokun, büyüyünce altında \"Galeriye kaydet\" var.")
        if (Regex("\\b(mail|e posta|eposta) (at|gonder|yaz|yolla)\\w*").containsMatchIn(t)) return cevap("E-posta gönderemiyorum. İstersen \"Gmail'i aç\" de, açayım.")
        if (Regex("(?:tini(?:yi|nin)? )?(?:(?:nasil )?yedek (?:al|yukle)\\w*|yedekle\\w*|(?:yedegi|yedekten) (?:geri )?yukle\\w*|yedek nasil alinir)(?: misin)?").matches(t)) return cevap("Ayarlar'da \"Yedek\" bölümü var. \"Yedek al\" notlarını, hatırlatıcılarını ve sohbetini bir dosyaya yazar; yeni telefonda \"Yedekten geri yükle\" ile o dosyayı seçersin.")
        if (Regex("(?:qr|kare|karekod|barkod)(?: kod\\w*)? (?:oku|tara)\\w*(?: misin)?").matches(t)) return acildi(telefon.ac(uygulamaBul("kamera", telefon.uygulamalar()) ?: return cevap(ACILMADI)), "Kamerayı açtım, kodun üstüne tut. Bağlantı çıkarsa tanımadığın siteye girme.")
        if (Regex("(karanlik|koyu|gece|aydinlik) (mod|tema)\\w*(?: (?:i|u|a))?(?: (ac|kapat|gec|yap)\\w*)?(?: misin)?").matches(t)) return acildi(telefon.ayarSayfasi(AyarSayfasi.EKRAN), "Koyu temayı açılan sayfadan değiştirebilirsin; ben de ona uyarım.")
        if (Regex("(?:yeni (?:bir )?sohbet(?: (?:ac|baslat)\\w*)?|(?:sohbeti|konusmayi|mesajlari|gecmisi) (?:sil|temizle)\\w*)(?: misin)?").matches(t)) return cevap("Sohbet ekranının üstündeki \"Yeni sohbet\"e dokun, bu sohbet Eski sohbetler'e geçer. Büsbütün silmek için orada \"Sil\"e bas.")
        if (Regex("(?:sayaci|zamanlayiciyi|kronometreyi) (?:durdur|kapat|iptal et|sil)\\w*(?: misin)?").matches(t)) {
            val u = uygulamaBul("saat", telefon.uygulamalar()) ?: return cevap("Sayacı ben durduramıyorum; bildiriminden durdurabilirsin.")
            return acildi(telefon.ac(u), "Sayacı ben durduramıyorum, ${u.ad} uygulamasını açtım; oradan durdurabilirsin.")
        }
        if (Regex("\\bekran (goruntusu|resmi) (al|cek)\\w*").containsMatchIn(t)) return cevap("Ekran görüntüsünü ben alamıyorum; güç ve ses kısma tuşuna birlikte bas.")
        if (Regex("(?:ekran(?:in)? )?parlakli[kg]\\w* (?:yuzde |%)?\\d{1,3}(?: \\w{1,3})? (?:yap|getir|ayarla|al)\\w*(?: misin)?|(?:ekran(?:in)? )?parlakli[kg]\\w* (?:sonuna kadar|en (?:aza|yuksege)|sonuna) \\w+").matches(t)) return acildi(telefon.ayarSayfasi(AyarSayfasi.EKRAN), "Android bunu bana bırakmıyor ama ayarını açtım, sen dokunuver.")
        if (Regex("(?:son )?(?:mesajlarim|bildirimlerim|smslerim|whatsapp mesajlarim)(?:i|da ne var)? (?:oku|goster|soyle|ne)\\w*(?: misin)?|(?:son arayan|beni kim aradi|en son kim aradi).*").matches(t)) return cevap("Mesajlarını, bildirimlerini ve gelen aramaları göremem; öyle bir iznim yok. \"WhatsApp'ı aç\" dersen uygulamayı açarım.")
        Regex("(wifi|wi fi|bluetooth|ses|ekran|konum|internet|mobil veri|ucak modu) ayar\\w* ac\\w*(?: misin)?").matchEntire(t)?.let { m ->
            val sayfa = when (m.groupValues[1]) { "wifi", "wi fi" -> AyarSayfasi.WIFI; "bluetooth" -> AyarSayfasi.BLUETOOTH; "ses" -> AyarSayfasi.SES; "ekran" -> AyarSayfasi.EKRAN; "konum" -> AyarSayfasi.KONUM; "ucak modu" -> AyarSayfasi.UCAK; else -> AyarSayfasi.MOBIL_VERI }
            return acildi(telefon.ayarSayfasi(sayfa), "Ayarını açtım.")
        }
        if (Regex("(?:dum|dim|tum|tim|dun|din|du|di|tu|ti|mus|mis|yorum)$").containsMatchIn(t)) return null // "Sessize almayı unuttum" istek değildir.
        val m = Regex("\\b(wifi|wi fi|kablosuz|bluetooth|mobil veri|internet|ucak modu|konum|gps|ekran parlakligi|parlaklik|parlakligi|sessiz\\w*|rahatsiz etme\\w*|titresim\\w*)\\w*(?: (?:i|yi|u|nu|a|e|mod\\w*))* (ac|kapat|kis|artt?ir|azalt|al|gec|yukselt|dusur)\\w*").find(t) ?: return null
        val (ne, is_) = m.destructured
        if (ne == "internet" && is_ == "ac") return null // Tarayıcı isteniyor.
        val sayfa = when (ne) {
            "wifi", "wi fi", "kablosuz" -> AyarSayfasi.WIFI
            "bluetooth" -> AyarSayfasi.BLUETOOTH
            "mobil veri", "internet" -> AyarSayfasi.MOBIL_VERI
            "ucak modu" -> AyarSayfasi.UCAK
            "konum", "gps" -> AyarSayfasi.KONUM
            else -> if (ne.startsWith("parla") || ne.startsWith("ekran")) AyarSayfasi.EKRAN else AyarSayfasi.SES
        }
        return acildi(telefon.ayarSayfasi(sayfa), "Android bunu bana bırakmıyor ama ayarını açtım, sen dokunuver.")
    }

    private fun kapat(soz: String, t: String): ElSonucu? {
        if (Regex("(ana ekrana (don|git|gec)\\w*|ana ekran|(bu )?uygulamayi kapat\\w*|uygulamadan cik\\w*|cikis yap)( misin)?").matches(t)) return acildi(telefon.anaEkran(), "Ana ekrana döndüm.")
        if (Regex("(?:telefonu|ekrani|telefonumu)(?: yeniden)? (?:kapat|kilitle|baslat)\\w*(?: misin)?").matches(t)) return cevap("Bunu ben yapamam, Android izin vermiyor. Yandaki güç tuşunu kullan.")
        Regex("(?:sesli (?:cevap|konus)\\w*(?: verme| yapma|ma)|(?:sadece|yalniz|yalnizca) yaz(?:arak cevap ver)?|(?:cevaplari )?sesli okuma|konusmayi kapat(?: sadece yaz)?)|(?:cevaplari sesli oku|sesli cevap ver|yazinca da sesli oku)").matchEntire(t)?.let {
            val ac = Regex(".*(?:sesli oku|cevap ver)").matches(t) && "yaz" !in t.substringAfterLast(' ') && !t.startsWith("sadece") && !t.startsWith("yalniz")
            degistir { a -> a.copy(sesliOku = ac) }
            return cevap(if (ac) "Tamam, yazdığında da cevabı sesimle okurum." else "Tamam, yazdığında yalnız yazıyla cevap veririm. Mikrofonla konuşursan yine konuşurum.")
        }
        Regex("(?:bugun(?:ku)? |bu aksam(?:ki)? )?(?:ezan|iftar|sahur|imsak|namaz|aksam ezani|sabah namazi)(?:a|in|un)?(?: vakit\\w*| saat\\w*)?(?: (?:ne zaman|kacta|saat kacta|kac\\w*|goster|ac|ne kadar (?:var|kaldi)|kac (?:saat|dakika) (?:var|kaldi)|(?:okunuyor|okunacak)))*").takeIf { it.matches(t) && ' ' in t }?.let {
            return acildi(telefon.adresAc("https://namazvakitleri.diyanet.gov.tr"), "Vakitleri ezbere söylemem doğru olmaz; Diyanet'in vakitler sayfasını açtım, şehrini oradan seç.")
        }
        // "Bandırma'dan İzmir'e kaç km", "İstanbul Ankara arası kaç kilometre".
        (Regex("(\\p{L}+)['’]?(?:dan|den|tan|ten)\\s+(\\p{L}+?)['’]?(?:[yn]?[ae])\\s+(?:kaç\\s+(?:km|kilometre|saat)|ne kadar|nasıl giderim).*", RegexOption.IGNORE_CASE).matchEntire(soz.trim()) ?: Regex("(\\p{L}+)\\s+(\\p{L}+)\\s+(?:arası\\s+)?kaç\\s+(?:km|kilometre).*", RegexOption.IGNORE_CASE).matchEntire(soz.trim()))?.let { y ->
            val (a, b) = y.destructured.toList().map { it.replaceFirstChar { h -> h.titlecase(TR) } }
            if (listOf(a, b).all { x -> Bilgiler.il(sade(x)) != null || Bilgiler.il(sade(x) + "a") != null || sade(x) in ILCE }) return acildi(telefon.adresAc("https://www.google.com/maps/dir/?api=1&origin=${kod(a)}&destination=${kod(b)}"), "$a ile $b arasını haritada açtım; yol ve süre orada yazıyor.")
        }
        val m = Regex("(.+?) (?:kapat|kapatir misin|kapatsana|kapa)").matchEntire(t) ?: return null
        val u = (listOf(adKoku(soz, "kapa"), m.groupValues[1]) + hallerden(m.groupValues[1])).firstNotNullOfOrNull { uygulamaBul(it, telefon.uygulamalar()) } ?: return null
        return acildi(telefon.anaEkran(), "Android ${u.ad} uygulamasını benim kapatmama izin vermiyor, seni ana ekrana döndürdüm.")
    }

    /** "Kamera'yı aç" -> "kamera": sözdeki adı ekinden ve fiilinden ayırır. */
    private fun adKoku(soz: String, fiil: String) = hazirla(soz.replace(Regex("['’]\\p{L}+"), "")).replace(Regex(" ($fiil).*$"), "").replace(Regex(" uygulama\\w*$"), "")

    private fun ac(soz: String, t: String): ElSonucu? {
        val m = Regex("(.+?) (ac|acar misin|acsana|acin|acabilir misin|acalim|baslat|baslatir misin|calistir|e gir|ye gir|gir)( bakalim| da| artik| hemen)?").matchEntire(t) ?: return null
        val istenen = m.groupValues[1].replace(Regex(" uygulama\\w*$"), "").replace(Regex("^(bir|su|bu) "), "")
        Regex("([a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.(?:com|net|org|tr|io|dev|app|gov|edu|tv|me|co)(?:/\\S*)?)( ?[a-z]{1,3})?").matchEntire(istenen.replace(" nokta ", "."))?.let {
            return acildi(telefon.adresAc("https://${it.groupValues[1]}"), "${it.groupValues[1]} açıldı.")
        }
        Regex("(?:google|internet|tarayici|chrome)\\w*(?: (?:da|de|ta|te))? (.+)").matchEntire(istenen)?.takeIf { it.groupValues[1].length > 2 }?.let {
            return acildi(telefon.adresAc("https://www.google.com/search?q=${kod(it.groupValues[1])}"), "Tarayıcıda \"${it.groupValues[1]}\" aramasını açtım.")
        }
        if (istenen.split(' ').size > 4) return null
        val hepsi = telefon.uygulamalar()
        val kok = adKoku(soz, "ac|acar|acsana|acin|acabilir|acalim|baslat|baslatir|calistir|gir")
        val adaylar = (listOf(kok, istenen) + hallerden(kok)).distinct()
        val bulunan = adaylar.firstNotNullOfOrNull { uygulamaBul(it, hepsi) }
        if (bulunan != null) return acildi(telefon.ac(bulunan), "${bulunan.ad} açıldı.", "${bulunan.ad} açılamadı.")
        val ozelAd = Regex("['’]\\p{L}").containsMatchIn(soz) || kok.split(' ').size == 1 || kok in ESLER ||
            kok.split(' ').size == 2 && soz.trim().trimEnd('.', '!').split(' ').let { it.size == 3 && Regex("[^aeıioöuüAEIİOÖUÜnm]$").containsMatchIn(it[1]) && sade(it[0]) !in ACILMAZ }
        if (!ozelAd || kok in ACILMAZ) return null
        val yakin = hepsi.map { it.ad to uzaklik(sade(it.ad), kok) }.filter { it.second <= if (kok.length <= 4) 1 else 2 }.sortedBy { it.second }.map { it.first }.distinct().take(2)
        if (yakin.isEmpty()) return sor("Telefonunda \"$kok\" adında bir uygulama yok. Play Store'da arayayım mı?") { _, c ->
            if (Regex("(?:evet|he|aynen|tabi\\w*|olur|tamam|ara|indir)(?: (?:ara|olur|lutfen|indir))?").matches(c)) acildi(telefon.adresAc("https://play.google.com/store/search?q=${kod(kok)}&c=apps"), "Play Store'da \"$kok\" aramasını açtım.") else null
        }
        return sor("Telefonunda \"$kok\" adında bir uygulama yok. Şunu mu demek istedin: ${yakin.joinToString()}?") { _, c ->
            val secilen = yakin.firstOrNull { sade(it).split(' ')[0] in c } ?: yakin[0].takeIf { Regex("(evet|he|aynen|tabi\\w*|olur|tamam|onu|dogru)( onu)?").matches(c) }
            hepsi.firstOrNull { it.ad == secilen }?.let { acildi(telefon.ac(it), "${it.ad} açıldı.") }
        }
    }

    companion object {
        private val ILTIFAT = listOf(
            "Soru sormayı bırakmıyorsun, bu çok güzel bir huy.", "Seninle konuşunca keyfim yerine geliyor.", "Merak etmen seni herkesten bir adım öne geçiriyor.",
            "Bugün de elinden geleni yapıyorsun, gururluyum.", "Harika bir gülüşün olduğuna eminim. Göremiyorum ama sesinden belli.",
        )
        /** "Tarihten soru sor" ile "tarih sorusu sor" birdir. */
        private val DERSTEN = Regex("\\b(edebiyat|tarih|cografya|matematik|kimya|turkce|ingilizce)[dt][ae]n (?:\\d+ )?(?=.*\\bsor)")
        private val ES_FIIL = Regex("\\blistele\\w*(?: misin)?$")
        private val ES_HATIRLATMA = Regex("\\bhatirlatmalar(im|imi|i)?\\b")
        /** "Beni yarım saat sonra uyar". */
        private val UYAR = Regex("(?<=\\s)uyar(?:ır)?(?=\\s*(?:m[ıi]s[ıi]n)?\\s*[?.!]*$)", RegexOption.IGNORE_CASE)
        private val UYARI = Regex("^(?!.*(?:hatırlat|bitince|olunca|gelince)).*(?:sonra|dakikaya|saate|saat\\s+\\d+|\\d['’][dt][ae]).*\\suyar", RegexOption.IGNORE_CASE)
        private const val NE_YAPAYIM = "(?: (?:ne yap\\w*|nasil \\w+|neden|niye|ne oldu|napabilirim))?"
        private val TELEFON_DERDI = listOf(
            "(?:telefon(?:um|umun|lar)?|cihaz\\w*) (?:cok |neden |niye )?(?:isin\\w*|sicak\\w*|yaniyor)$NE_YAPAYIM" to "Oyun, uzun video, hızlı şarj ve benim düşünmem telefonu ısıtır. Kılıfı çıkar, güneşten çek, biraz dinlendir; şarjdayken oyun oynama. Elini yakacak kadar ısınır ya da arka kapağı şişerse kapatıp servise göster.",
            "(?:(?:telefonumun |telefonun )?(?:pil|sarj|batarya)\\w*) (?:cok |neden |niye )?(?:cabuk|hizli) (?:bit|azal|tuken)\\w*$NE_YAPAYIM" to "Ekran parlaklığını kıs, kullanmadığın konum ve Bluetooth'u kapat. Ayarlar'da Pil bölümü en çok harcayan uygulamayı gösterir. Uzun soru sormak ve resim çizdirmek de pili yorar.",
            "(?:hafiza\\w*|depolama\\w*|telefonum\\w*)(?: alan\\w*)? (?:cok )?(?:doldu|dolu|yetmiyor|yetersiz|kalmadi)$NE_YAPAYIM" to "Ayarlar'da Depolama bölümüne bak; en çok yer kaplayanı orada görürsün. Çöp kutusundaki fotoğrafları, eski videoları ve kullanmadığın uygulamaları silmek en çok yeri açar.",
            "ekran (?:goruntusu\\w*|resmi\\w*|fotografi\\w*) (?:nasil al\\w*|nasil cek\\w*)" to "Güç ve ses kısma düğmesine aynı anda kısaca bas. Çoğu Vivo'da üç parmağı ekranda aşağı kaydırmak da olur.",
            "(?:wifi|wi fi|internet)(?:im|imiz)? (?:cok |neden |niye )?(?:yavas\\w*|kopuyor|cekmiyor|gitti)$NE_YAPAYIM" to "Modeme yaklaş, Wi-Fi'ı kapatıp aç. Düzelmezse modemin fişini çek, 30 saniye bekle, tak. Başka cihazda da yavaşsa sorun hattadır.",
            "(?:telefonum|telefon) (?:cok |neden |niye )?(?:yavas\\w*|kasiyor|donuyor)$NE_YAPAYIM" to "Önce telefonu yeniden başlat. Depolamada yer aç, kullanmadığın uygulamaları kaldır, güncellemeleri yap. Ben düşünürken de telefon ağırlaşabilir.",
        ).map { (k, v) -> Regex(k) to v }
        private val UNUTTURMA = Regex("(?<=\\s)unutturma(?:\\s+bana)?(?=\\s*[.!]*$)", RegexOption.IGNORE_CASE)
        private const val FIIL_EKI = "(?:[aeıiuü]?r|sana|sene|y?[ae]b[ıi]l[ıi]r)?(?:\\s+m[ıi]s[ıi]n)?"
        internal const val EN_COK_HAFIZA = 20
        /** Doğum tarihi hafızada bu sözle başlar. */
        internal const val DOGUM = "doğum tarihin:"
        private val AY_YAZI = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
        private val AY_ADI = AY_YAZI.map(::sade)
        /** Bundan uzun söz yalnızca yazı işi olabilir. */
        private const val UZUN = 220
        private const val MESAJ_AT = "(?:(?:whatsapp|sms)\\S*\\s+)?(?:bir\\s+)?(?:mesaj|sms)\\s+(?:at|gönder|yaz|yolla)$FIIL_EKI"
        /** Arkasından gelen, başka işe benzese de yazılacak metin olan söz. */
        private val YAZI = Regex(
            "^\\s*(?:(?:tini|lütfen|hadi|bana)[, ]+)*(?:not\\s+(?:al|et|ed)$FIIL_EKI|(?:bunu|şunu|sunu)\\s+(?:yaz|unutma)|unutma|aklında tut|aklına yaz|(?:\\p{L}+\\s+){0,2}\\p{L}+['’]?[yn]?[ae]\\s+$MESAJ_AT)(?!\\p{L})",
            RegexOption.IGNORE_CASE,
        )
        private val MESAJ_BASI = Regex("(?:mesaj|sms)", RegexOption.IGNORE_CASE)
        private val LISTE_ADI = "(?:al[ıi][şs]veri[şs]\\s+)?liste"
        private val SECME_DISI = setOf("", "butun", "tum", "benim", "bu", "su", "o", "kurulu", "olan", "olani", "icin", "tini", "lutfen", "bana", "bir", "sil", "hatirlaticiyi", "notu")
        private val BARDAK = mapOf("un" to 120, "toz seker" to 180, "seker" to 180, "pirinc" to 180, "pudra sekeri" to 120, "bulgur" to 170, "mercimek" to 180)
        private val BIRIMLER = listOf(
            Birim('u', "(?:kilometre|km)\\w*", "kilometre", 1000.0), Birim('u', "(?:metre|m)", "metre", 1.0), Birim('u', "(?:santimetre|santim|cm)", "santim", .01), Birim('u', "(?:milimetre|milim|mm)", "milimetre", .001),
            Birim('u', "(?:deniz mili)", "deniz mili", 1852.0), Birim('u', "mil", "mil", 1609.344), Birim('u', "(?:inc|inch)", "inç", .0254), Birim('u', "(?:fit|feet|ayak)", "fit", .3048), Birim('u', "yarda", "yarda", .9144),
            Birim('a', "(?:kilogram|kilo|kg)", "kilo", 1000.0), Birim('a', "(?:gram|gr|g)", "gram", 1.0), Birim('a', "ton", "ton", 1e6), Birim('a', "(?:pound|libre|lb)", "libre", 453.59237), Birim('a', "(?:ons|oz)", "ons", 28.349523),
            Birim('h', "(?:litre|lt|l)", "litre", 1.0), Birim('h', "(?:mililitre|ml)", "mililitre", .001), Birim('h', "galon", "galon", 3.785411784),
            Birim('s', "(?:santigrat|celsius|derece)(?: derece)?", "derece", 1.0), Birim('s', "(?:fahrenhayt|fahrenheit)(?: derece)?", "fahrenhayt", 5 / 9.0, -160 / 9.0), Birim('s', "kelvin", "kelvin", 1.0, -273.0),
            Birim('z', "saniye", "saniye", 1.0), Birim('z', "dakika", "dakika", 60.0), Birim('z', "saat", "saat", 3600.0), Birim('z', "gun", "gün", 86_400.0), Birim('z', "hafta", "hafta", 604_800.0), Birim('z', "yil", "yıl", 31_536_000.0),
            Birim('h', "su bardagi", "su bardağı", .2), Birim('h', "cay bardagi", "çay bardağı", .1), Birim('h', "yemek kasigi", "yemek kaşığı", .015), Birim('h', "tatli kasigi", "tatlı kaşığı", .01), Birim('h', "cay kasigi", "çay kaşığı", .005),
            Birim('b', "(?:kb|kilobayt)", "KB", 1.0), Birim('b', "(?:mb|megabayt)", "MB", 1024.0), Birim('b', "(?:gb|gigabayt|giga)", "GB", 1024.0 * 1024), Birim('b', "(?:tb|terabayt)", "TB", 1024.0 * 1024 * 1024),
            Birim('y', "metrekare", "metrekare", 1.0), Birim('y', "donum", "dönüm", 1000.0), Birim('y', "hektar", "hektar", 10_000.0),
        )
        /** "Her 2 saatte su içmemi hatırlat": "2 saatte bir" demektir. */
        /** "Beni 6 buçukta kaldır" uyandırmaktır; saat yoksa başka bir şey istenmiş olabilir. */
        private val KALDIR = Regex("(?<=^beni\\s.{0,40}(?:\\d|buçuk|çeyrek|birde|ikide|üçte|dörtte|beşte|altıda|yedide|sekizde|dokuzda|onda).{0,12}\\s)kald[ıi]r(?=(?:[ıi]r\\s+m[ıi]s[ıi]n|sana)?[\\s?.!]*$)", RegexOption.IGNORE_CASE)
        /** "20 dakika sonra fırına bak de": o zaman söylenecek söz. */
        private val BANA_DE = Regex("^((?:bana\\s+)?(?:\\d{1,3}|yarım|bir)\\s+(?:dakika|dk|saat)\\s+sonra\\s+.{3,80}?)\\s+(?:de|diye\\s+seslen|diye\\s+haber\\s+ver)(?=[\\s.!]*$)", RegexOption.IGNORE_CASE)
        private val YAKIN = "(?:kardes|abi|abla|agabey|anne|baba|dede|nine|babaanne|anneanne|teyze|hala|amca|dayi|kuzen|sevgili|ogretmen|okul|kedi|kopek|kus|balik|hamster|tavsan)"
        private val HER_KAC = Regex("(?<!\\p{L})her\\s+(\\d{1,2}|iki|üç|dört|beş|altı|sekiz|on)\\s+(saatte|günde|haftada)(?!\\p{L})(?:\\s+bir(?!\\p{L}))?", RegexOption.IGNORE_CASE)
        private val SAYI = Regex("\\d+(?:[.,]\\d+)?")
        private val ORTALAMA_SOZU = setOf("", "sayilar", "sayilarin", "sayilarinin", "ortalama", "ortalamasi", "ortalamam", "ortalamasini", "ortalamami", "kac", "ve", "in", "un", "nin", "nun", "ile", "notlarim", "notlar", "notlarimin", "puanlarim", "sinavlarim", "nedir", "hesapla", "aldim", "ne", "eder", "olur", "benim", "su", "sinavim", "sinavlarimin", "sinavimin", "yazilim", "yazili", "sinav", "sozlum", "sozlu", "performansim", "performans", "projem", "proje", "yazililarim", "yazililarimin", "matematik", "fizik", "kimya", "biyoloji", "tarih", "cografya", "edebiyat", "turkce", "ingilizce", "almanca", "fen", "felsefe", "ders", "dersi", "dersinin")
        private val TATILLER = listOf(
            Tatil("\\bramazan bayrami|(?<!cumhuriyet |zafer |cocuk |spor |ramazan |kurban )\\bbayram(?:a|i)?\\b", "Ramazan Bayramı'nın ilk günü", "2027-03-09"),
            Tatil("\\bkurban bayrami|(?<!cumhuriyet |zafer |cocuk |spor |ramazan |kurban )\\bbayram(?:a|i)?\\b", "Kurban Bayramı'nın ilk günü", "2027-05-16"),
            // ÖSYM 2027 sınav takvimi; LGS tarihi MEB'in 2027 sınav uygulama takviminden.
            Tatil("\\b(?:tyt|yks|universite(?:ye giris)? sinavi?)", "TYT, yani YKS'nin ilk günü", "2027-06-19"), Tatil("\\b(?:ayt|ydt)\\b", "AYT ve YDT", "2027-06-20"), Tatil("\\b(?:lgs|liselere gecis)", "LGS", "2027-06-13"),
            Tatil("\\bortak (?:yazili|sinav)|\\byazili(?:lar)? haftasi|^(?:okul )?yazililar(?:i)?\\b", "Birinci dönemin ikinci ortak yazılılarının ilk günü (12 Ocak'a kadar sürüyor)", "2027-01-04"),
            Tatil("\\bmsu\\b", "MSÜ", "2027-03-20"), Tatil("\\bkpss", "KPSS A Grubu genel yetenek-genel kültür sınavı", "2027-09-12"), Tatil("\\bdgs", "DGS", "2027-07-18"),
            Tatil("\\bmirac kandil", "Miraç Kandili", "2027-01-04", "2027-12-24"), Tatil("\\bberat kandil", "Berat Kandili", "2027-01-22"), Tatil("\\bkadir gecesi", "Kadir Gecesi", "2027-03-05"),
            Tatil("\\bmevli[dt] kandil", "Mevlid Kandili", "2027-08-13"), Tatil("\\bregaip? kandil|\\bregaib kandil", "Regaib Kandili", "2027-12-02"), Tatil("\\basure gunu", "Aşure Günü", "2027-06-15"),
            Tatil("(?:^|siradaki |ilk |en yakin )kandil(?: gecesi)? (?:ne zaman|hangi gun)", "Kandil", "2027-01-04", "2027-01-22", "2027-03-05", "2027-08-13", "2027-12-02"),
            Tatil("\\bramazan(?! bayram)|\\boruc\\w*", "Ramazan'ın ilk günü", "2027-02-08"),
            Tatil("\\b(?:yariyil|somestr|subat tatil|(?:on ?bes|15) tatil)", "Yarıyıl tatilinin ilk günü", "2027-01-25"),
            Tatil("\\bkarne", "Birinci dönemin son günü", "2027-01-22"), Tatil("\\bkarne", "Ders yılının son günü", "2027-06-25"),
            Tatil("\\b(?:birinci |ilk |1 |bu )?donem\\w* (?:ne zaman )?bit\\w*|\\bdonem sonu", "Birinci dönemin son günü", "2027-01-22"), Tatil("\\b(?:ikinci|2) donem\\w* (?:ne zaman )?bas\\w*|\\bokul(?:lar)? (?:ne zaman |tekrar )*acil\\w*", "İkinci dönemin ilk günü", "2027-02-08"),
            Tatil("\\bara tatil", "Ara tatilin ilk günü", "2027-03-08"), Tatil("\\byaz tatili|\\byaz tatiline|\\bokul(?:lar)? ne zaman (?:kapan|bit)|\\bokul(?:lar)?(?: ?(?:in|un))? (?:kapan|bit)\\w*", "Ders yılının son günü", "2027-06-25"),
        )
        /** Kulak virgül koymaz: "ekmek süt yumurta" hepsi bilinen şeylerse ayrı ayrı yazılır. */
        private val MARKET = "ekmek sut yumurta peynir zeytin yogurt ayran su cay kahve seker tuz un pirinc bulgur makarna mercimek nohut fasulye domates salatalik biber patates sogan sarimsak limon elma armut muz portakal mandalina uzum karpuz kavun cilek havuc marul maydanoz ispanak kabak patlican tavuk balik kiyma sucuk salam sosis yag tereyagi zeytinyagi bal recel cikolata biskuvi cips kola gazoz soda deterjan sabun sampuan pecete simit ketcap mayonez salca".split(' ').toSet()
        private val SEVIN = Regex("(?:hadi |biraz )?(?:zipla|dans et|oyna bakalim|gulumse|sevin)\\w*(?: bakalim| misin)?")
        private val ILCE = setOf("bandirma", "edremit", "gonen", "erdek", "ayvalik", "bodrum", "alanya", "gebze", "cesme", "marmaris", "fethiye", "kusadasi", "inegol", "gemlik", "tarsus", "iskenderun")
        private val DERS_TESTI = Regex("\\b(tarih|inkilap|fen|fizik|biyoloji|kimya|cografya|edebiyat|turkce|ingilizce|matematik|genel kultur|baskent|plaka)(?: (?:bilgisi|bilimleri))?(?: (?:testi|quizi|sinavi|yarismasi) (?:yap|yapalim|yapar|yapsana|hazirla|hazirlar|coz|cozelim|baslat|ac)| (?:sorusu|soru) (?:sor|coz)\\w*| (?:sorulari|sorularini) (?:sor|coz)\\w*)(?: misin| mi)?$")
        private const val KART_YOK = "Hiç kartın yok. \"Kart ekle: Malazgirt = 1071\" gibi söyle; sonra \"kartlarımdan sor\" de, seni çalıştırayım."
        private val TAS = listOf("taş", "kâğıt", "makas")
        private const val ACILMADI = "Bunu açacak bir uygulama bulamadım."
        private const val ALARM_YOK = "Telefonunun saat uygulaması bunu benden kabul etmedi."
        internal const val INTERNET_KAPALI = "İnterneti Ayarlar'dan kapatmışsın, bu yüzden bakamıyorum."
        internal const val BAGLANTI_YOK = "İnternete ulaşamadım. Bağlantını kontrol edip yine sor."
        private val ACIL = Regex("\\b(intihar|kendimi oldur|olmek istiyorum|yasamak istemiyorum|canima kiy|kendime zarar|kendimi (?:kes|as)\\w*|(?:keske|artik) olsem|olmek isterdim)")
        internal const val ACIL_CEVAP = "Bunu söylediğin için teşekkür ederim, çok zor bir an yaşıyor olabilirsin. Ben küçük bir uygulamayım; " +
            "şu an gerçek bir insana ihtiyacın var. Lütfen hemen 112'yi ara ya da güvendiğin birine haber ver ve yalnız kalma."
        private val GUNCEL = Regex(
            "\\b(dolar|euro|avro|sterlin|altin|gram altin|ceyrek altin|bitcoin|borsa|benzin|mazot)\\w* (ne kadar|kac|kuru|fiyat|ne oldu)|\\bdoviz|" +
                "\\b(son dakika|haberler\\w*( ne|de ne)?|gundem\\w*) |\\b(?:(?:hangi mac\\w*|kimin maci) var\\b|mac var mi\\b)|\\bmaclar(?:i)? (?:ne|neler|hangileri|kacta)|\\bmac\\w* (kac kac|sonucu|ne zaman|skoru|kim kazandi)|\\bkim kazandi|\\bpuan durumu|\\bkac kac (?:bitti)?|\\basgari ucret|\\bkac (?:kere|kez|defa) sampiyon|^(?!tini |sen |ben |biz |siz |o |bu |\\w+[iu]?m |.*\\w+[iu]m )\\w{3,}(?: \\w{3,})? kac yasinda $|^(?!turkiye|dunya)\\w+(?: \\w{2,3})? nufusu (?:kac|ne kadar|$)|^gram altin $|\\bteknik direktoru kim|^(?:turkiye(?:nin)? |su anki )?(?:cumhurbaskani|milli egitim bakani|bakan) kim |\\b(?:otobus|feribot|vapur|tren|ido|budo)\\w* saatleri|" +
                "\\b(vizyonda|deprem (oldu|mu oldu)|fiyati ne|fiyati kac|kac lira(?! (?:olur|eder|kalir|kaldi|harcadim|yapar))) ",
        )
        internal const val BILDIRIM_YOK = " Ama bildirim iznim yok, duymayabilirsin; Ayarlar'dan izin ver."
        private val PARA = mapOf("dolar" to "USD", "euro" to "EUR", "sterlin" to "GBP")
        /** Yarım kalan bir sorunun cevabı değil, yeni bir iş gibi duran sözler. */
        private val KOMUT = Regex("\\b(ac|acar|kapat\\w*|kur|kurar|cal|ara|arar|hatirlat\\w*|kac|ne|nasil\\w*|nedir|kimdir|neden|mi|misin|musun)\\b")
        /** İki işi birleştiren sözün her yanı bunlardan biriyle bitmeli. */
        private val FIIL = Regex("\\b(ac|kapat|kapa|kur|cal|durdur|duraklat|kis|yukselt|yap|ayarla|artir|azalt|sustur|oynat|baslat|sondur|yak|soyle|say|gec|don)(ar misin|sana|ir misin|iver)?( misin)?$")
        /** Çizimle birlikte söylenen işin bittiği söz ve o işin telefonda yapılacağını belli eden ad. */
        private val IS_FIILI = Regex("\\b(ac|kapat|kapa|kur|cal|durdur|duraklat|kis|yukselt|yap|ayarla|artir|azalt|sustur|oynat|baslat|calistir|sondur|yak|say|gec|anlat|sor|at|uyandir|hatirlat|ekle)([aei]r misin|s[ae]na|[ae]bilir misin|iver)?$")
        private val IS_ADI = Regex("\\b(fener\\w*|flas\\w*|muzi[kg]\\w*|sarki\\w*|video\\w*|ses(i|ini)?|alarm\\w*|uyandir\\w*|sayac\\w*|zamanlayici\\w*|kronometre\\w*|(dakika|saniye) say|fikra|bilmece|zar|yazi tura|youtube|google|internet\\w*|wifi|wi fi|bluetooth|parlaklig\\w*|ucak modu\\w*|liste(ye|me|sine)|\\S+\\.(com|net|org|tr))\\b")
        private val BAGLAC = Regex(
            "\\s*[,;]\\s+(?:(?:ve|sonra|ardından|bir de)\\s+)?(?:da\\s+)?|[.!?]+\\s+|\\s+(?:ve(?:\\s+(?:sonra|ardından|bir de))?|(?:ondan\\s+)?(?<!(?:saniye|dakika|saat|gün|hafta)\\s)sonra(?:\\s+da)?|ardından|bir de)\\s+|" +
                // Kulak virgül koymayabilir: "feneri aç bir kedi çiz".
                "(?<=\\s(?:aç|kapat|kıs|yak|söndür|durdur|başlat|çal|kur))\\s+(?=(?:bir|bana)\\s)",
            RegexOption.IGNORE_CASE,
        )
        /** "Tini, feneri aç ve kedi çiz": Tini de çizilmesin. */
        private val SESLENIS = Regex("(?:hey |tini |lutfen |hadi |peki |tamam )*(?:hey|tini|lutfen|hadi|peki|tamam)")
        /** "Feneri açıp", "feneri açtıktan sonra". */
        private val ULAC = Regex("(?<!\\p{L})(aç|kapat|kıs|yak|kur|çal|durdur|başlat|oynat|söndür|yükselt|artır|azalt|anlat|çiz)(?:[ıiuü]p|[td][ıiuü]ktan\\s+sonra)\\s+", RegexOption.IGNORE_CASE)
        /** Bir adı niteleyen fiil: "koşan bir adam"; "bir aslan çiz"deki değil. */
        private val ORTAC = Regex("(?<!\\bbir )\\b\\w{2,}[ae]n (?!ciz|resm|ve\\b|ile\\b)\\w+")
        private val BILGI = Regex("\\b(kimdir|kim|nedir|ne demek(tir)?|nerede(dir)?|nerededir|kim (buldu|icat etti|yazdi|kurdu)|ne zaman (kuruldu|dogdu|oldu|basladi|bitti|icat edildi|kesfedildi|fethedildi|bulundu|yapildi|ilan edildi|alindi)|nufusu\\w*( kac| ne kadar)?|hangi yil\\w*( \\w+)?|kac yilinda( \\w+)?|yuksekligi( ne kadar| kac metre)?|hakkinda (kisaca )?bilgi( ver\\w*)?)( misin)?$")
        private val BILGI_DEGIL = Regex("\\b(sen|sence|senin|sana|seni|ben|benim|bana|bence|beni|bu|su|o|onun|bunun|sunun|onlar|biz|bizim|adin|adim|ismin|burada|orada|sorun|derdin|\\w+(dig|tig|dug|tug)(im|in|imiz|um|un)\\w*|annem\\w*|babam\\w*|sevgilim\\w*|arkadasim\\w*|kapida|gelen|arayan|anlami|hayatin)\\b")
        private val HAVA_GUNU = Regex("(pazartesi|sali|carsamba|persembe|cuma|cumartesi|pazar)(ye|ya|yi)?|obur|gunu?|haftaya|\\d+|ocak\\w*|subat\\w*|mart\\w*|nisan\\w*|mayis\\w*|haziran\\w*|temmuz\\w*|agustos\\w*|eylul\\w*|ekim\\w*|kasim\\w*|aralik\\w*")
        private val HAVA_SOZU = setOf(
            "hava", "havalar", "ruzgar", "ruzgarli", "esecek", "km", "havasi", "havalari", "durumu", "durumunu", "nasil", "nasilmis", "kac", "derece", "bugun", "yarin", "yarinki", "bugunku", "simdi", "su", "an", "olacak", "mi",
            "var", "yagmur", "kar", "soguk", "sicak", "soyle", "soyler", "misin", "bana", "tini", "acaba", "disarida", "disarisi", "disari", "mont", "hirka", "kazak", "kaban", "ceket", "giyeyim", "giymeli", "giysem", "giymeliyim", "giyecegim", "okula", "soguk", "sicak", "yagmurlu", "orada", "burada", "oralarda", "buralarda", "icin", "ne", "peki", "ya", "da", "de",
            "hafta", "sonu", "aksam", "sabah", "bu", "gece", "lutfen", "bak", "bakar", "ogren", "|", "la", "dir", "olur", "cok", "gibi", "sonra", "alayim", "almali", "miyim", "lazim", "gerek", "gerekir", "peki", "musun", "sicaklik", "disari",
        )
        private val PRATIK_SORU = listOf("How was your day?", "What is your favorite food?", "What do you do on weekends?", "Do you have any pets?", "What is your favorite game?", "Tell me about your best friend.", "What did you do yesterday?", "Where do you want to travel?")
        private val BIRAK = Regex("(?:yeter|bitir|pes|dur|birak)\\w*(?: artik| ediyorum| ettim)?")
        private val SEHIR_DE = setOf("nigde")
        private val ACILMAZ = setOf("isik", "isigi", "kapi", "kapiyi", "konu", "konuyu", "pencere", "sohbet", "sohbeti", "televizyon", "televizyonu", "klima", "klimayi", "beni", "onu", "bunu", "sunu", "arayi", "yolu", "karnim")

        private val ESLER = mapOf(
            "kamera" to listOf("camera", "kamera"), "fotograf" to listOf("kamera", "camera"), "ayarlar" to listOf("settings", "ayarlar"),
            "saat" to listOf("clock", "saat"), "takvim" to listOf("calendar", "google takvim", "takvim"), "galeri" to listOf("gallery", "photos", "fotograflar", "google fotograflar"),
            "fotograflar" to listOf("photos", "google fotograflar", "galeri"), "hesap makinesi" to listOf("calculator", "hesaplayici"), "hesaplayici" to listOf("calculator", "hesap makinesi"),
            "harita" to listOf("maps", "haritalar", "google haritalar"), "haritalar" to listOf("maps", "google haritalar"), "telefon" to listOf("phone", "telefon", "cevirici"),
            "mesajlar" to listOf("messages", "mesajlar", "google mesajlar"), "rehber" to listOf("contacts", "kisiler"), "kisiler" to listOf("contacts", "rehber"),
            "tarayici" to listOf("chrome", "firefox", "samsung internet", "internet", "browser"), "internet" to listOf("chrome", "samsung internet", "firefox"),
            "dosyalar" to listOf("files", "dosyalarim", "my files", "google files"), "magaza" to listOf("play store", "google play store"), "play store" to listOf("google play store"),
            "muzik" to listOf("spotify", "youtube music", "yt music", "yt muzik", "fizy", "samsung music", "music"), "eposta" to listOf("gmail", "email"), "mail" to listOf("gmail", "outlook", "email"),
            "google" to listOf("google", "chrome"), "youtube muzik" to listOf("yt music", "youtube music", "yt muzik"), "ceviri" to listOf("translate", "google ceviri", "cevir"),
            "twitter" to listOf("x"), "insta" to listOf("instagram"), "vatsap" to listOf("whatsapp"), "whatsap" to listOf("whatsapp"), "yutub" to listOf("youtube"),
        )

        internal fun uygulamaBul(aranan: String, hepsi: List<Uygulama>): Uygulama? {
            if (aranan.isEmpty()) return null
            val ad = hepsi.map { it to sade(it.ad) }
            ad.firstOrNull { it.second == aranan }?.let { return it.first }
            ESLER[aranan]?.forEach { e -> ad.firstOrNull { it.second == e }?.let { return it.first } }
            val bitisik = aranan.replace(" ", "")
            ad.firstOrNull { it.second.replace(" ", "") == bitisik }?.let { return it.first }
            if (aranan.length < 4) return null
            return ad.filter { it.second.startsWith("$aranan ") || it.second.endsWith(" $aranan") }.minByOrNull { it.second.length }?.first
        }

        /** "kamerayi" -> kamera, "muzigi" -> muzik, "annemi" -> annem: belirtme ve yönelme ekini atar. */
        internal fun hallerden(s: String): List<String> = listOf("yı", "yi", "yu", "yü", "nı", "ni", "nu", "nü", "ya", "ye", "ı", "i", "u", "ü", "a", "e")
            .filter { s.endsWith(it, ignoreCase = true) && s.length > it.length + 1 }.map { s.dropLast(it.length) }
            .flatMap { k -> if (k.last() in "gğ") listOf(k.dropLast(1) + "k", k) else listOf(k) }

        internal fun uzaklik(a: String, b: String): Int {
            var onceki = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                val satir = IntArray(b.length + 1)
                satir[0] = i
                for (j in 1..b.length) satir[j] = minOf(satir[j - 1] + 1, onceki[j] + 1, onceki[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
                onceki = satir
            }
            return onceki[b.length]
        }

        private fun kod(s: String) = URLEncoder.encode(s, "UTF-8")
    }
}

/** Dört işlem ve parantez; başka hiçbir şey çalışmaz. */
internal class Hesap(metin: String) {
    private val s = metin.replace(" ", "")
    private var i = 0

    fun coz(): Double = topla().also { require(i == s.length) }

    private fun topla(): Double {
        var v = carp()
        while (i < s.length && s[i] in "+-") v = if (s[i++] == '+') v + carp() else v - carp()
        return v
    }

    private fun carp(): Double {
        var v = tek()
        while (i < s.length && s[i] in "*/") v = if (s[i++] == '*') v * tek() else v / tek()
        return v
    }

    private fun tek(): Double {
        require(i < s.length)
        if (s[i] == '-') { i++; return -tek() }
        if (s[i] == '(') {
            i++
            return topla().also { require(i < s.length && s[i++] == ')') }
        }
        val b = i
        while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
        return requireNotNull(s.substring(b, i).toDoubleOrNull())
    }
}
