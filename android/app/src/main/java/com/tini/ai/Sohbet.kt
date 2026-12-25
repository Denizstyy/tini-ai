package com.tini.ai

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

enum class Hal { BOS, UYAN, DINLE, DUSUN, KONUS }

/** Tini'nin o anki hâli; [balon] ekranda gezen Tini'nin balonunda yazar. */
data class Durum(val hal: Hal = Hal.BOS, val balon: String = "", val mutlu: Boolean = false)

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
    /** Zihni önceden uyandırır, böylece ilk cevap daha çabuk gelir. */
    private val isit: () -> Unit = {},
    private val bitti: () -> Unit = {},
) {
    private val _durum = MutableStateFlow(Durum())
    val durum: StateFlow<Durum> = _durum.asStateFlow()
    private val _mesajlar = MutableStateFlow(defter.oku())
    val mesajlar: StateFlow<List<Mesaj>> = _mesajlar.asStateFlow()

    private var surenIs: Job? = null
    private var surenAnahtar = AtomicBoolean(false)

    val mesgul: Boolean get() = _durum.value.hal != Hal.BOS

    /** Dokununca: konuşuyorsa susar, değilse dinlemeye başlar. */
    fun konusYaDaSus() {
        if (mesgul) dur() else baslat { aktif -> sesliSohbet(aktif) }
    }

    fun yaz(metin: String) {
        val soz = metin.trim().take(2_000)
        if (soz.isNotEmpty()) baslat { aktif -> cevapla(soz, ayar().sesliOku, aktif) }
    }

    @Synchronized
    fun dur() {
        surenAnahtar.set(false)
        _durum.value = Durum()
    }

    fun yeniSohbet() {
        dur()
        _mesajlar.value = emptyList()
        defter.yaz(emptyList())
    }

    /** Tini'nin sohbetteki son sözü. */
    val sonSoz: String? get() = _mesajlar.value.lastOrNull { !it.ben && !it.hata }?.metin

    /** Tini kendiliğinden bir şey söyler (hatırlatıcı). Konuşma sürüyorsa bölmez, yalnızca sohbete yazar. */
    fun seslen(metin: String, sesli: Boolean) {
        ekle(Mesaj(false, metin))
        if (!sesli || mesgul) return
        baslat { aktif ->
            val t = ses()
            t.odak(true)
            try { oku(aktif) { it(metin) } } finally { t.odak(false) }
        }
    }

    /** Seçilen sesle kısa bir örnek okur. */
    fun sesDene() = baslat { aktif ->
        _durum.value = Durum(Hal.UYAN, "Sesimi değiştiriyorum…")
        val t = ses()
        val ornek = if (ayar().isim.isBlank()) "Merhaba, sesim artık böyle." else "Merhaba ${ayar().isim}, sesim artık böyle."
        val s = t.agiz.seslendir(ornek, ayar().ses, ayar().hiz)
        if (!aktif()) return@baslat
        _durum.value = Durum(Hal.KONUS, ornek)
        t.odak(true)
        try { t.hoparlor.cal(s, aktif) } finally { t.odak(false) }
    }

    /** Boştayken balonda kısa bir söz gösterir. */
    fun bildir(metin: String, sure: Long = 7_000) {
        kapsam.launch {
            if (mesgul) return@launch
            val d = Durum(balon = metin)
            _durum.value = d
            delay(sure)
            _durum.compareAndSet(d, Durum())
        }
    }

    @Synchronized
    private fun baslat(is_: suspend (aktif: () -> Boolean) -> Unit) {
        val onceki = surenIs
        surenAnahtar.set(false)
        val anahtar = AtomicBoolean(true)
        surenAnahtar = anahtar
        _durum.value = Durum(Hal.UYAN, "")
        surenIs = kapsam.launch(Dispatchers.IO) {
            onceki?.join() // Mikrofonu ve modeli bırakmasını bekler.
            var son = Durum()
            try {
                if (anahtar.get()) is_ { anahtar.get() }
            } catch (e: SesHatasi) {
                son = Durum(balon = e.message.orEmpty())
            } catch (e: ZihinHatasi) {
                son = Durum(balon = e.message.orEmpty())
                if (anahtar.get()) ekle(Mesaj(false, e.message.orEmpty(), hata = true))
            } catch (e: Exception) {
                android.util.Log.w("Tini", "Sohbet yarıda kaldı", e)
                son = Durum(balon = "Bir şeyler ters gitti. Tekrar dener misin?")
            } finally {
                bitti()
                synchronized(this@Sohbet) {
                    if (surenAnahtar === anahtar && anahtar.getAndSet(false)) _durum.value = son
                }
            }
            if (son.balon.isNotEmpty()) {
                delay(7_000)
                _durum.compareAndSet(son, Durum())
            }
        }
    }

    private suspend fun sesliSohbet(aktif: () -> Boolean) {
        goster(aktif, Durum(Hal.UYAN, "Uyanıyorum…"))
        kapsam.launch(Dispatchers.IO) { isit() }
        val t = ses()
        t.odak(true)
        try {
            while (aktif()) {
                goster(aktif, Durum(Hal.DINLE, "Dinliyorum…"))
                val dizi = t.mikrofon().use { m -> t.kulak.dinle(m, aktif) } ?: return
                goster(aktif, Durum(Hal.DUSUN, "Düşünüyorum…"))
                val soz = t.kulak.yaziyaCevir(dizi)
                if (soz.isEmpty() || !aktif()) continue
                goster(aktif, Durum(Hal.DUSUN, "“$soz”"))
                if (SUS.matches(sade(soz))) {
                    ekle(Mesaj(true, soz))
                    return
                }
                if (cevapla(soz, true, aktif)) return
            }
        } finally {
            t.odak(false)
        }
    }

    /** Bir söze cevap verir. Sesli sohbet burada bitmeliyse true döner. */
    private suspend fun cevapla(soz: String, sesli: Boolean, aktif: () -> Boolean): Boolean {
        val gecmis = _mesajlar.value
        ekle(Mesaj(true, soz))
        if (_durum.value.hal != Hal.DUSUN) goster(aktif, Durum(Hal.DUSUN, "Düşünüyorum…"))
        val el = eller.yap(soz) { goster(aktif, Durum(Hal.DUSUN, "$it…")) }
        if (!aktif()) return true
        if (el is ElSonucu.Cevap) {
            ekle(Mesaj(false, el.metin))
            if (sesli) oku(aktif) { it(el.metin) } else goster(aktif, Durum(Hal.DUSUN, el.metin))
            return el.bitir
        }
        val bilgi = (el as? ElSonucu.Bilgi)?.bilgi
        if (sesli) {
            oku(aktif) { soyle ->
                val b = CumleBolucu()
                modele(gecmis, soz, bilgi, aktif) { p -> b.ekle(p).forEach(soyle) }
                b.bitir()?.let(soyle)
            }
        } else {
            modele(gecmis, soz, bilgi, aktif) {}
        }
        return false
    }

    private fun modele(gecmis: List<Mesaj>, soz: String, bilgi: String?, aktif: () -> Boolean, parca: (String) -> Unit) {
        var basladi = false
        val hepsi = StringBuilder()
        val son = zihin.cevapla(ayar().isim, gecmis, soz, bilgi, aktif) { p ->
            if (!aktif()) return@cevapla
            hepsi.append(p)
            if (basladi) {
                _mesajlar.update { l -> if (l.isEmpty()) l else l.dropLast(1) + Mesaj(false, hepsi.toString()) }
            } else {
                basladi = true
                _mesajlar.update { it + Mesaj(false, hepsi.toString()) }
            }
            parca(p)
        }
        if (son.isEmpty() && aktif()) throw ZihinHatasi("Buna ne diyeceğimi bilemedim. Başka türlü sorar mısın?")
        defter.yaz(_mesajlar.value)
    }

    /** Cümleler geldikçe seslendirir ve sırayla okur; okurken sıradakini hazırlar. */
    private suspend fun oku(aktif: () -> Boolean, uret: (soyle: (String) -> Unit) -> Unit) = coroutineScope {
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
                goster(aktif, Durum(Hal.KONUS, yazi))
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
        _mesajlar.update { (it + m).takeLast(200) }
        defter.yaz(_mesajlar.value)
    }

    private companion object {
        val SUS = Regex("(tamam )?(sus|dur|kapat|yeter|gorusuruz|hosca kal|bay bay|iyi geceler|gorusmek uzere)( tini| artik)?")
    }
}
