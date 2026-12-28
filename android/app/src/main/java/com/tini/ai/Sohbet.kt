package com.tini.ai

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DateTimeException
import java.util.concurrent.atomic.AtomicBoolean

enum class Hal { BOS, UYAN, DINLE, DUSUN, CIZ, KONUS }

/** Tini'nin o anki hâli; [balon] ekranda gezen Tini'nin balonunda yazar, [resim] yazının altında görünür. */
data class Durum(val hal: Hal = Hal.BOS, val balon: String = "", val resim: String? = null)

/** Sesin gerektirdikleri; denemelerde sahtesi verilir. */
interface SesTakimi {
    val kulak: Kulak
    val agiz: Agiz
    fun mikrofon(): Mikrofon
    val hoparlor: Hoparlor
    /** Başka uygulamaların müziğini konuşma boyunca susturur. */
    fun odak(al: Boolean)
}

/** Sohbetin saklandığı yer. */
interface Defter {
    fun oku(): List<Mesaj>
    fun yaz(mesajlar: List<Mesaj>)
}

/**
 * Tini ile tek sohbet: ekranda gezen Tini de yazılı sohbet ekranı da bunu kullanır, sesle söylenenler
 * yazılı sohbette görünür. Aynı anda tek iş yürür; yeni söz eskisini keser.
 */
class Sohbet(
    private val kapsam: CoroutineScope,
    private val ayar: () -> Ayar,
    private val eller: Eller,
    private val zihin: Zihin,
    /** Ses modellerini gerekirse yükler; birkaç saniye sürebilir. */
    private val ses: () -> SesTakimi,
    private val defter: Defter,
    private val ressam: Ressam,
    /** Adı verilen resimler artık sohbette değil, silinebilir. */
    private val resimDustu: (Set<String>) -> Unit,
    private val bitti: () -> Unit = {},
    /** Sohbet silindi. */
    private val unutuldu: () -> Unit = {},
    /** Yeni sohbet açılınca eskisi buraya kalkar; yoksa silinir. */
    private val arsiv: SohbetArsivi? = null,
) {
    private val _durum = MutableStateFlow(Durum())
    val durum: StateFlow<Durum> = _durum.asStateFlow()
    private val _mesajlar = MutableStateFlow(defter.oku())
    val mesajlar: StateFlow<List<Mesaj>> = _mesajlar.asStateFlow()

    private val _bekleyenCizim = MutableStateFlow<ElSonucu.Ciz?>(null)
    /** Fırça inmediği için çizilemeyen istek. */
    val bekleyenCizim: StateFlow<ElSonucu.Ciz?> = _bekleyenCizim.asStateFlow()

    private val _tekrar = MutableStateFlow<(suspend (aktif: () -> Boolean) -> Sonrasi)?>(null)
    /** Son cevap yarıda kaldı ve soru yeniden yazılmadan bir daha denenebilir. */
    val tekrarOlur: StateFlow<Boolean> = _tekrar.map { it != null }.stateIn(kapsam, SharingStarted.Eagerly, false)

    private var surenIs: Job? = null
    private var surenAnahtar = AtomicBoolean(false)

    val mesgul: Boolean get() = _durum.value.hal != Hal.BOS

    /** Dokununca: konuşuyorsa susar, değilse dinlemeye başlar. */
    fun konusYaDaSus() {
        if (mesgul) dur() else baslat { aktif -> sesliSohbet(aktif) }
    }

    /** [resim]: sözle birlikte gösterilen resmin adı. */
    fun yaz(metin: String, resim: String? = null) {
        val soz = metin.trim().take(EN_UZUN).ifEmpty { if (resim == null) return else "Bu resimde ne var?" }
        baslat { aktif -> cevapla(soz, ayar().sesliOku, aktif, resim).kalan }
    }

    /** Olmayan son cevabı ya da çizimi bir daha dener; aynı sözde yapılmış öbür işler yinelenmez. */
    fun yenidenDene() {
        val t = _tekrar.getAndUpdate { null } ?: return
        _mesajlar.update { l -> if (l.lastOrNull()?.hata == true) l.dropLast(1) else l }
        baslat { aktif -> denenebilir(aktif, t).kalan }
    }

    private suspend fun denenebilir(aktif: () -> Boolean, is_: suspend (aktif: () -> Boolean) -> Sonrasi): Sonrasi = try {
        is_(aktif)
    } catch (e: Exception) {
        if (aktif() && e !is SesHatasi && e !is CancellationException) _tekrar.value = is_
        throw e
    }

    /** Fırça indi: beklettiği isteği çizer. */
    fun bekleyeniCiz() {
        if (!ressam.hazir) return
        val b = _bekleyenCizim.getAndUpdate { null } ?: return
        baslat { aktif -> cizdir(b, ayar().sesliOku, aktif).kalan }
    }

    fun cizimdenVazgec() {
        _bekleyenCizim.value = null
    }

    private val hazirlaniyor = AtomicBoolean(false)

    /** Soru yazılmaya başlandı ya da yazı alanına [resim] eklendi: gönderilene kadar yazışmayı okur, resme bakar. */
    fun hazirlan(resim: String? = null) {
        if (mesgul) return // Süren cevabı yavaşlatmasın.
        if (!hazirlaniyor.compareAndSet(false, true) && resim == null) return
        val gecmis = _mesajlar.value
        kapsam.launch(Dispatchers.IO) { try { zihin.onceden(ayar().isim, gecmis, resim) } finally { hazirlaniyor.set(false) } }
    }

    @Synchronized
    fun dur() {
        surenAnahtar.set(false)
        _durum.value = Durum()
    }

    fun yeniSohbet() {
        dur()
        _bekleyenCizim.value = null
        _tekrar.value = null
        val eski = _mesajlar.getAndUpdate { emptyList() }
        sakla()
        unutuldu()
        if (arsiv == null) resimleriBirak(eski) else if (eski.isNotEmpty()) arsiv.koy(eski)
    }

    /** Sohbet boşken eskisini kaldığı yerden açar. */
    fun eskiyiAc(no: Long) {
        val l = arsiv?.oku(no).orEmpty()
        if (l.isEmpty() || mesajlar.value.isNotEmpty()) return
        dur()
        if (geriYukle(l)) arsiv?.cikar(no)
    }

    /** Yedekteki sohbeti geri koyar; açık bir sohbet varsa dokunmaz. */
    fun geriYukle(l: List<Mesaj>): Boolean = (!mesgul && _mesajlar.compareAndSet(emptyList(), l.takeLast(EN_COK))).also { if (it) sakla() }

    /** Sohbette görünen resimlerin adları. */
    val resimler: Set<String> get() = _mesajlar.value.mapNotNullTo(HashSet()) { it.resim }

    /** Üstünde değişiklik istenebilecek çizimin tarifi. Tini'nin son iki sözünden biri çizim değilse sohbet başka yere gitmiştir. */
    val sonCizim: String? get() = _mesajlar.value.filter { !it.ben && !it.hata }.takeLast(2).mapNotNull { it.tarif }.lastOrNull()

    /** Son cevabın altındaki devam düğmesinin sözü: "Geri al" ya da "Bir tane daha". */
    fun devamDugmesi(m: Mesaj): String? = if (m.ben || m.hata) null else eller.devamDugmesi(m.metin)

    /** Tini'nin sohbetteki son sözü. */
    val sonSoz: String? get() = _mesajlar.value.lastOrNull { !it.ben && !it.hata }?.metin

    /** Sohbet düz yazı olarak; "sohbeti paylaş" sözü ve hatalar girmez. Çok uzunsa sonu kalır: Android büyük yazıyı başka uygulamaya geçirmiyor. */
    fun yazi(): String? = _mesajlar.value.filterNot { it.hata }.dropLastWhile { it.ben }
        .joinToString("\n\n") { (if (it.ben) "Ben: " else "Tini: ") + if (it.ben) it.metin else kopyalik(it.metin) }.takeLast(100_000).ifBlank { null }

    /** Tini kendiliğinden bir şey söyler (hatırlatıcı). Konuşma sürüyorsa bölmez, yalnızca sohbete yazar. */
    fun seslen(metin: String, sesli: Boolean) {
        ekle(Mesaj(false, metin))
        if (sesli && !mesgul) sesliOku(metin)
    }

    /** Verilen yazıyı baştan sona okur; sohbete bir şey yazmaz. */
    fun sesliOku(metin: String) = baslat { aktif ->
        val t = ses()
        t.odak(true)
        try {
            oku(aktif) { soyle ->
                val b = CumleBolucu()
                (b.ekle(metin) + listOfNotNull(b.bitir())).forEach(soyle)
            }
        } finally { t.odak(false) }
        Durum()
    }

    /** Seçilen sesle kısa bir örnek okur. */
    fun sesDene() = baslat { aktif ->
        _durum.value = Durum(Hal.UYAN, "Sesimi değiştiriyorum…")
        val t = ses()
        val ornek = if (ayar().isim.isBlank()) "Merhaba, sesim artık böyle." else "Merhaba ${ayar().isim}, sesim artık böyle."
        val s = t.agiz.seslendir(ornek, ayar().ses, ayar().hiz)
        goster(aktif, Durum(Hal.KONUS, ornek))
        if (aktif()) {
            t.odak(true)
            try { t.hoparlor.cal(s, aktif) } finally { t.odak(false) }
        }
        Durum()
    }

    /** Boştayken balonda kısa bir söz gösterir. */
    fun bildir(metin: String, sure: Long = 7_000) {
        kapsam.launch {
            if (mesgul) return@launch
            val d = Durum(balon = metin)
            _durum.value = d
            balonuKapat(d, sure)
        }
    }

    /** [is_]in döndürdüğü, iş bitince boştaki hâldir; balonunda bir şey varsa biraz durur. */
    @Synchronized
    private fun baslat(is_: suspend (aktif: () -> Boolean) -> Durum) {
        val onceki = surenIs
        surenAnahtar.set(false)
        val anahtar = AtomicBoolean(true)
        surenAnahtar = anahtar
        _durum.value = Durum(Hal.UYAN, "")
        _tekrar.value = null
        surenIs = kapsam.launch(Dispatchers.IO) {
            onceki?.join() // Mikrofonu ve modeli bırakmasını bekler.
            var son = Durum()
            try {
                if (anahtar.get()) son = is_ { anahtar.get() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SesHatasi) {
                son = Durum(balon = e.message.orEmpty())
            } catch (e: Exception) {
                val metin = if (e is ZihinHatasi || e is FircaHatasi || e is ResimHatasi) e.message.orEmpty() else {
                    android.util.Log.w("Tini", "Sohbet yarıda kaldı", e)
                    "Bir şeyler ters gitti. Tekrar dener misin?"
                }
                son = Durum(balon = metin)
                if (anahtar.get()) ekle(Mesaj(false, metin, hata = true))
            } finally {
                bitti()
                synchronized(this@Sohbet) {
                    if (surenAnahtar === anahtar && anahtar.getAndSet(false)) _durum.value = son
                }
            }
            // Ayrı iştir: sıradaki söz balonun kapanmasını beklemesin.
            if (son.balon.isNotEmpty()) kapsam.launch { balonuKapat(son, if (son.resim == null) 7_000 else 30_000) }
        }
    }

    private suspend fun balonuKapat(d: Durum, sure: Long) {
        delay(sure)
        synchronized(this) { if (_durum.value === d) _durum.value = Durum() }
    }

    private suspend fun sesliSohbet(aktif: () -> Boolean): Durum {
        goster(aktif, Durum(Hal.UYAN, "Uyanıyorum…"))
        kapsam.launch(Dispatchers.IO) { zihin.onceden(ayar().isim, _mesajlar.value, null) } // İlk cevap daha çabuk gelir.
        val t = ses()
        t.odak(true)
        var kalan = Durum()
        try {
            while (aktif()) {
                goster(aktif, Durum(Hal.DINLE, "Dinliyorum…", kalan.resim)) // Çizilen resim balonda kalır: "şapka taksın" denebilsin.
                val dizi = t.mikrofon().use { m -> t.kulak.dinle(m, aktif) } ?: break
                goster(aktif, Durum(Hal.DUSUN, "Düşünüyorum…"))
                val soz = t.kulak.yaziyaCevir(dizi)
                if (soz.isEmpty() || !aktif()) continue
                goster(aktif, Durum(Hal.DUSUN, "“$soz”"))
                if (SUS.matches(sade(soz))) {
                    ekle(Mesaj(true, soz))
                    break
                }
                val c = cevapla(soz, true, aktif)
                kalan = c.kalan
                if (c.bitir) break
            }
        } finally {
            t.odak(false)
        }
        return kalan
    }

    /** Cevap verildikten sonrası. [bitir]: sesli sohbet burada bitsin. [kalan]: boşta balonda duracak olan. */
    private class Sonrasi(val bitir: Boolean = false, val kalan: Durum = Durum())

    private suspend fun cevapla(soz: String, sesli: Boolean, aktif: () -> Boolean, resim: String? = null): Sonrasi {
        val gecmis = _mesajlar.value
        ekle(Mesaj(true, soz, resim = resim))
        if (resim != null) goster(aktif, Durum(Hal.DUSUN, "Resme bakıyorum…"))
        else if (_durum.value.hal != Hal.DUSUN) goster(aktif, Durum(Hal.DUSUN, "Düşünüyorum…"))
        // Resimle gelen söz resme söylenmiştir: "feneri aç" yazan bir tabela fener açtırmasın.
        val el = if (resim != null) null else kuraldan(soz, gecmis, aktif)
        if (!aktif()) return Sonrasi(bitir = true)
        if (el is ElSonucu.Ciz) {
            // "Feneri aç ve kedi çiz": fener yandı bile; çizmek dakikalar sürebildiğinden önce o söylenir.
            el.once?.let { soyle(Mesaj(false, it.metin), sesli, aktif) }
            if (!aktif()) return Sonrasi(bitir = true)
            val s = denenebilir(aktif) { a -> cizdir(el.copy(once = null), sesli, a) }
            return Sonrasi(s.bitir || el.once?.bitir == true, s.kalan)
        }
        if (el is ElSonucu.Cevap) {
            soyle(Mesaj(false, el.metin), sesli, aktif)
            return Sonrasi(el.bitir)
        }
        val bilgi = (el as? ElSonucu.Bilgi)?.bilgi
        return denenebilir(aktif) { a ->
            if (sesli) {
                oku(a) { soyle ->
                    val b = CumleBolucu()
                    modele(gecmis, soz, bilgi, resim, a) { p -> b.ekle(p).forEach(soyle) }
                    b.bitir()?.let(soyle)
                }
            } else {
                modele(gecmis, soz, bilgi, resim, a) {}
            }
            Sonrasi()
        }
    }

    /** İsteneni çizer; fırça inmemişse isteği bekletir. */
    private suspend fun cizdir(c: ElSonucu.Ciz, sesli: Boolean, aktif: () -> Boolean): Sonrasi {
        if (!ressam.hazir) {
            _bekleyenCizim.value = c
            soyle(Mesaj(false, FIRCA_YOK), sesli, aktif)
            return Sonrasi(bitir = true, Durum(balon = FIRCA_YOK))
        }
        _bekleyenCizim.value = null
        val r = ressam.ciz(c.istek, c.eski, aktif) { goster(aktif, Durum(Hal.CIZ, it)) }
        if (r == null) return Sonrasi(bitir = true)
        if (!aktif()) {
            resimDustu(setOf(r.ad)) // Tam biterken susturuldu; sohbete girmeyecek.
            return Sonrasi(bitir = true)
        }
        soyle(Mesaj(false, CIZDIM, resim = r.ad, tarif = r.tarif), sesli, aktif)
        return Sonrasi(kalan = Durum(balon = CIZDIM, resim = r.ad))
    }

    /** Kurallar beklenmedik bir sayıya ya da tarihe takılırsa soru cevapsız kalmaz, modele gider. */
    private fun kuraldan(soz: String, gecmis: List<Mesaj>, aktif: () -> Boolean): ElSonucu? = try {
        eller.yap(soz, resme = Zihin.bakilan(gecmis, null) != null) { goster(aktif, Durum(Hal.DUSUN, "$it…")) }
    } catch (e: Exception) {
        if (e is NumberFormatException || e is ArithmeticException || e is DateTimeException || e is IndexOutOfBoundsException) null else throw e
    }

    /** Hazır bir sözü sohbete yazar, istenirse okur. */
    private suspend fun soyle(m: Mesaj, sesli: Boolean, aktif: () -> Boolean) {
        ekle(m)
        if (sesli) oku(aktif, m.resim) { it(m.metin) } else goster(aktif, Durum(Hal.DUSUN, m.metin, m.resim))
    }

    private fun modele(gecmis: List<Mesaj>, soz: String, bilgi: String?, resim: String?, aktif: () -> Boolean, parca: (String) -> Unit) {
        var yazilan: Mesaj? = null
        val hepsi = StringBuilder()
        val son = zihin.cevapla(ayar().isim, gecmis, soz, bilgi, aktif, resim) { p ->
            if (!aktif() || p.isEmpty()) return@cevapla
            hepsi.append(p)
            val eski = yazilan
            val yeni = Mesaj(false, hepsi.toString())
            // Cevap uzarken arkasına hatırlatıcı yazılmış olabilir: sonuncu değil, kendi mesajı değişir.
            _mesajlar.update { l -> if (eski == null) l + yeni else l.map { if (it === eski) yeni else it } }
            yazilan = yeni
            parca(p)
        }
        if (son.isEmpty() && aktif()) throw ZihinHatasi("Buna ne diyeceğimi bilemedim. Başka türlü sorar mısın?")
        sakla()
    }

    /** Cümleler geldikçe seslendirir ve sırayla okur; okurken sıradakini hazırlar. */
    private suspend fun oku(aktif: () -> Boolean, resim: String? = null, uret: (soyle: (String) -> Unit) -> Unit) = coroutineScope {
        val t = ses()
        val cumleler = Channel<String>(Channel.UNLIMITED)
        val sesler = Channel<Pair<String, SesParcasi>>(3)
        val seslendiren = launch(Dispatchers.Default) {
            try {
                for (c in cumleler) {
                    val temiz = okunur(c)
                    if (aktif() && temiz.any { it.isLetterOrDigit() }) sesler.send(c to t.agiz.seslendir(temiz, ayar().ses, ayar().hiz))
                }
            } finally {
                sesler.close()
            }
        }
        val okuyan = launch(Dispatchers.IO) {
            for ((yazi, parca) in sesler) {
                if (!aktif()) continue
                goster(aktif, Durum(Hal.KONUS, yazi, resim))
                t.hoparlor.cal(parca, aktif)
            }
        }
        try {
            uret { cumleler.trySend(it) }
        } finally {
            cumleler.close()
        }
        seslendiren.join()
        okuyan.join()
    }

    private fun goster(aktif: () -> Boolean, d: Durum) = synchronized(this) { if (aktif()) _durum.value = d }

    private fun ekle(m: Mesaj) {
        val dusen = _mesajlar.getAndUpdate { (it + m).takeLast(EN_COK) }.let { it.take(maxOf(0, it.size + 1 - EN_COK)) }
        sakla()
        resimleriBirak(dusen)
    }

    /** Hatırlatıcı başka yerden yazar: okuma ile yazma arasına girerse dosyada eski liste kalırdı. */
    private fun sakla() = synchronized(defter) { defter.yaz(_mesajlar.value) }

    /** [cikan] mesajların, sohbetin kalanında geçmeyen resimlerini bırakır. */
    private fun resimleriBirak(cikan: List<Mesaj>) {
        val adlar = cikan.mapNotNullTo(HashSet()) { it.resim } - resimler
        if (adlar.isNotEmpty()) resimDustu(adlar)
    }

    companion object {
        /** Bir seferde gönderilebilen harf; fazlası zihnin belleğine sığmaz. */
        const val EN_UZUN = 4_000
        /** Sohbette tutulan mesaj sayısı. */
        private const val EN_COK = 200
        private const val CIZDIM = "İşte çizdim!"
        private const val FIRCA_YOK = "Çizerim ama önce fırçamı indirmem gerekiyor. Sohbet ekranında \"Fırçayı indir\"e dokun, inince çizeceğim."
        private val SUS = Regex("(tamam )?(sus|dur|kapat|yeter)( tini| artik)?")
    }
}
