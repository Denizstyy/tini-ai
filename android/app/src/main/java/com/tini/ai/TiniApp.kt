package com.tini.ai

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.File
import java.io.IOException

val Context.tini: TiniApp get() = applicationContext as TiniApp

class TiniApp : Application() {
    val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var ayarlar: AyarDeposu private set
    lateinit var modeller: ModelDeposu private set
    lateinit var sohbet: Sohbet private set
    lateinit var arsiv: SohbetArsivi private set
    private lateinit var motor: Motor
    private lateinit var firca: Firca
    lateinit var ses: SesDolabi private set
    lateinit var hatirlaticilar: HatirlaticiDeposu private set
    lateinit var notlar: NotDosyasi private set
    lateinit var hafiza: NotDosyasi private set
    lateinit var liste: NotDosyasi private set
    lateinit var dersler: NotDosyasi private set
    lateinit var takvim: NotDosyasi private set
    lateinit var puanlar: NotDosyasi private set
    lateinit var gunlukler: NotDosyasi private set
    lateinit var kartlar: NotDosyasi private set
    lateinit var yanlislar: NotDosyasi private set
    val karne get() = Karne(puanlar)
    val gunluk get() = Gunluk(gunlukler)
    lateinit var okul: Okul private set
    lateinit var resimler: Resimler private set

    /** Ekranda gezen Tini açık ama kenara çekildi; bildirimden ya da "ekrana gel" deyince döner. */
    val gizli = MutableStateFlow(false)

    /** Yazı alanına eklenmiş, henüz gönderilmemiş resmin adı. */
    /** Her artışta Tini bir kez sevinip zıplar. */
    val sevinc = MutableStateFlow(0)

    val taslak = MutableStateFlow<String?>(null)

    /** Başka uygulamadan paylaşılan, yazı alanına konmayı bekleyen yazı. */
    val gelenYazi = MutableStateFlow<String?>(null)
    private val resimKilidi = Any()
    internal var temizlik: Job? = null
        private set

    /** Resim eklenemeyince nedeni; yazı alanının üstünde, okunana kadar durur. */
    val uyari = MutableStateFlow<String?>(null)

    /** Seçilen, çekilen ya da paylaşılan resmi arka planda yazı alanına ekler. */
    fun resimAl(adres: Uri) {
        uyari.value = null
        kapsam.launch(Dispatchers.IO) {
            try {
                val yeni = synchronized(resimKilidi) { resimler.ekle(adres).also { yeni -> taslak.getAndUpdate { yeni }?.let { resimleriSil(setOf(it)) } } }
                if (modeller.zihinYolu() != null && modeller.gozYolu() != null) sohbet.hazirlan(yeni)
            } catch (e: ResimHatasi) { uyari.value = e.message }
        }
    }

    /** Eklenen resimden vazgeçildi. */
    fun resmiKaldir() {
        taslak.getAndUpdate { null }?.let { resimleriSil(setOf(it)) }
    }

    private fun resimleriSil(adlar: Set<String>) {
        kapsam.launch(Dispatchers.IO) { resimler.sil(adlar) }
    }

    /** Uygulama açılırken, ne sohbette ne yazı alanında olan resimleri siler. */
    private fun resimleriTemizle() {
        temizlik = kapsam.launch(Dispatchers.IO) { synchronized(resimKilidi) { resimler.temizle(sohbet.resimler + arsiv.resimler() + sohbet.resimler + setOfNotNull(taslak.value)) } }
    }

    private val yedek get() = Yedek(ayarlar, notlar, hafiza, liste, hatirlaticilar, sohbet, dersler, takvim, puanlar, gunlukler, kartlar, arsiv, yanlislar)

    /** Yedeği seçilen dosyaya yazar; olup biteni söyleyen cümleyi döner. */
    fun yedekAl(adres: Uri): String = try {
        // "wt": üstüne yazılan dosya daha uzunsa sonunda eskisi kalmasın.
        (contentResolver.openOutputStream(adres, "wt") ?: throw IOException("dosya açılamadı")).use { it.write(yedek.al().toByteArray()) }
        "Yedeği kaydettim."
    } catch (e: Exception) {
        android.util.Log.w("Tini", "Yedek yazılamadı", e)
        "Yedeği kaydedemedim. Başka bir yer seçip yeniden dene."
    }

    fun yedekYukle(adres: Uri): String = try {
        val b = (contentResolver.openInputStream(adres) ?: throw IOException("dosya açılamadı")).use { g ->
            val cikan = java.io.ByteArrayOutputStream()
            val t = ByteArray(16_384)
            while (true) {
                val n = g.read(t)
                if (n < 0) break
                cikan.write(t, 0, n)
                if (cikan.size() > Yedek.EN_BUYUK) throw YedekHatasi("Bu dosya bir Tini yedeği değil.")
            }
            cikan.toByteArray()
        }
        yedek.yukle(b.decodeToString())
    } catch (e: YedekHatasi) {
        e.message.orEmpty()
    } catch (e: Exception) {
        android.util.Log.w("Tini", "Yedek okunamadı", e)
        "Dosyayı okuyamadım."
    }

    /** Uygulamanın kendisi ekranda mı; öyleyse gezen Tini kenara çekilir. */
    private val _onde = MutableStateFlow(false)
    val onde: StateFlow<Boolean> = _onde

    override fun onCreate() {
        super.onCreate()
        CokmeKaydi.kur(this)
        ayarlar = AyarDeposu(this, Zihinler.uygun(ModelDeposu.toplamBellek(this)))
        modeller = ModelDeposu(this, kapsam, ayarlar).apply { basla() }
        motor = Motor(this)
        firca = Firca(File(applicationInfo.nativeLibraryDir.orEmpty()))
        ses = SesDolabi(this, modeller, kapsam)
        hatirlaticilar = HatirlaticiDeposu(this)
        notlar = NotDosyasi(File(filesDir, "notlar.json"))
        hafiza = NotDosyasi(File(filesDir, "hafiza.json"))
        liste = NotDosyasi(File(filesDir, "liste.json"))
        dersler = NotDosyasi(File(filesDir, "dersler.json")) { BugunPenceresi.yenile(this) }
        takvim = NotDosyasi(File(filesDir, "takvim.json")) { BugunPenceresi.yenile(this) }
        puanlar = NotDosyasi(File(filesDir, "karne.json"))
        gunlukler = NotDosyasi(File(filesDir, "gunluk.json")) { BugunPenceresi.yenile(this) }
        kartlar = NotDosyasi(File(filesDir, "kartlar.json"))
        yanlislar = NotDosyasi(File(filesDir, "yanlislar.json"))
        resimler = Resimler(this)
        okul = Okul(dersler, takvim, hatirlaticilar)
        val eller = Eller(AndroidTelefon(this), Internet(), notlar, hafiza, hatirlaticilar, { ayarlar.simdi }, ayarlar::degistir, sonSoz = { sohbet.sonSoz }, sonCizim = { sohbet.sonCizim }, liste = liste, okul = okul, karne = karne, gunluk = gunluk, kartlar = kartlar, yanlislar = yanlislar, sohbetYazisi = { sohbet.yazi() })
        val adres = { goz: Boolean, aktif: () -> Boolean ->
            val z = modeller.zihinYolu() ?: throw MotorHatasi("Önce zihnimi indirmen gerekiyor. Tini uygulamasını aç.")
            motor.ensureRunning(z, if (goz) modeller.gozYolu() else null, isActive = aktif)
        }
        val zihin = Zihin(adres, { hafiza.oku().filter(Hatira::zihneLazim) }, { resimler.oku(it) }, { resimler.kucukOku(it) }, okulu = okul::zihne, bitti = { motor.done() }, baskaIs = motor::baskaIs)
        val ressam = TelefonRessami(zihin, firca, resimler, modeller::fircaYolu, { ModelDeposu.bosBellek(this) }, motor::stop, cacheDir)
        arsiv = SohbetArsivi(File(filesDir, "sohbetler"), resimDustu = ::resimleriSil)
        sohbet = Sohbet(
            kapsam, { ayarlar.simdi }, eller, zihin, ses::ver, SohbetDosyasi(File(filesDir, "sohbet.json")), ressam, ::resimleriSil,
            bitti = ses::kullanildi, unutuldu = motor::unut, arsiv = arsiv,
        )
        kapsam.launch(Dispatchers.IO) { arsiv.yenile(); eller.isin() }
        resimleriTemizle() // Uygulama yarıda kapandıysa kalanlar.
        kapsam.launch {
            // Fırça inince beklettiği isteği çizer; konuşma sürüyorsa bitmesini bekler.
            combine(modeller.firca.hal, sohbet.durum) { h, d -> h == ModelHali.Hazir && d.hal == Hal.BOS }.distinctUntilChanged().filter { it }.collect { sohbet.bekleyeniCiz() }
        }
        kapsam.launch { hatirlaticilar.liste.collect { BugunPenceresi.yenile(this@TiniApp) } }
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(a: Activity) { _onde.value = true }
            override fun onActivityStopped(a: Activity) { if (!a.isChangingConfigurations) _onde.value = false }
            override fun onActivityCreated(a: Activity, b: Bundle?) = Unit
            override fun onActivityResumed(a: Activity) = Unit
            override fun onActivityPaused(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) = Unit
        })
    }

    /** Tini kendiliğinden konuşur; ekranda değilse yalnızca sohbete yazar, bildirim zaten çalar. */
    fun seslen(metin: String) = sohbet.seslen(metin, sesli = (onde.value || MaskotServisi.calisiyor) && modeller.konusabilir())

    fun sinama() = Sinama(this, modeller::zihinYolu, modeller::gozYolu, modeller::fircaYolu, { zihin, goz -> motor.ensureRunning(zihin, goz).also { motor.baskaIs() } }, motor::done, motor::stop, firca, ses::ver) { ayarlar.simdi }

    /** Zihin ya da modeller değişti: açık motor kapanır, sıradaki söz yenisiyle başlar. */
    fun zihniBirak() {
        kapsam.launch(Dispatchers.IO) { motor.stop() }
    }

    /** Soru yazılmaya başlandı: zihin şimdiden uyansın. Bellek darsa beklenir, ötekiler kapanmasın. */
    fun yaziliyor() {
        val b = android.app.ActivityManager.MemoryInfo().also { getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(it) }
        if (!b.lowMemory && modeller.zihinYolu() != null) sohbet.hazirlan()
    }

    /** Sohbet ekranı yeniden göründü. */
    fun gorunur() = motor.gorunur()

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND || level in ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW until ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            motor.onMemoryShort()
            if (!sohbet.mesgul) ses.birak()
        } else if (level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN && !MaskotServisi.calisiyor) {
            motor.arkaPlanda()
        }
    }
}

/** Kulağı ve ağzı ilk gerektiğinde açar, uzun süre konuşulmayınca bellekten bırakır. */
class SesDolabi(private val app: Context, private val modeller: ModelDeposu, private val kapsam: CoroutineScope) {
    private var takim: Takim? = null
    private var birakan: Job? = null

    private inner class Takim(override val kulak: Kulak, override val agiz: Agiz) : SesTakimi {
        override val hoparlor: Hoparlor = TelefonHoparloru
        override fun mikrofon(): Mikrofon = TelefonMikrofonu()
        private val yonetici = app.getSystemService(AudioManager::class.java)
        private val istek = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener { }
            .build()

        override fun odak(al: Boolean) {
            if (al) yonetici.requestAudioFocus(istek) else yonetici.abandonAudioFocusRequest(istek)
        }
    }

    @Synchronized
    fun ver(): SesTakimi {
        birakan?.cancel()
        takim?.let { return it }
        if (SesDosyalari.HEPSI.any { modeller.yol(it).length() != it.boy }) throw SesHatasi("Önce sesimi indirmen gerekiyor. Tini uygulamasını aç.")
        val n = Motor.defaultThreads()
        return try {
            val kulak = Kulak(modeller::yol, sezgiDosyasi(app), n)
            val agiz = try { Agiz(modeller::yol, n) } catch (e: Throwable) { kulak.close(); throw e }
            Takim(kulak, agiz).also { takim = it }
        } catch (e: LinkageError) { // İkinci denemede NoClassDefFoundError gelir.
            throw SesHatasi("Sesim bu telefonun işlemcisinde çalışmıyor (64 bit ARM gerekiyor).")
        }
    }

    /** Bir konuşma bitti; beş dakika kullanılmazsa bellek geri verilir. */
    fun kullanildi() {
        birakan?.cancel()
        birakan = kapsam.launch(Dispatchers.IO) {
            delay(5 * 60_000L)
            if (!app.tini.sohbet.mesgul) birak()
        }
    }

    fun birak() {
        kapsam.launch(Dispatchers.IO) {
            synchronized(this@SesDolabi) {
                if (app.tini.sohbet.mesgul) return@synchronized
                takim?.let { it.kulak.close(); it.agiz.close() }
                takim = null
            }
        }
    }

    companion object {
        /** Konuşma sezicisi APK'nın içinde gelir; yerel kod onu dosyadan okur. */
        fun sezgiDosyasi(c: Context): File {
            val f = File(c.noBackupFilesDir, "silero_vad.onnx")
            val boy = c.assets.open("silero_vad.onnx").use { it.available().toLong() }
            if (f.length() != boy) c.assets.open("silero_vad.onnx").use { g -> f.outputStream().use { g.copyTo(it) } }
            return f
        }
    }
}

internal fun yazDosya(f: File, metin: String) = try {
    val gecici = File(f.path + ".yeni")
    gecici.outputStream().use {
        it.write(metin.toByteArray())
        it.fd.sync() // Telefon o an kapanırsa dosya boş kalmasın.
    }
    gecici.renameTo(f)
    Unit
} catch (e: IOException) {
    android.util.Log.w("Tini", "${f.name} yazılamadı", e)
    Unit
}

/** [f]yi okur; yoksa null. Bozuksa üstüne yazılıp büsbütün gitmesin diye yanına ".bozuk" adıyla ayırır. */
internal fun <T> okuDosya(f: File, coz: (String) -> T): T? = try {
    if (f.isFile) coz(f.readText()) else null
} catch (e: Exception) {
    android.util.Log.w("Tini", "${f.name} okunamadı", e)
    if (e !is IOException) f.renameTo(File(f.path + ".bozuk"))
    null
}

class NotDosyasi(private val f: File, private val degisti: () -> Unit = {}) : Notlar {
    override fun oku(): List<String> = okuDosya(f) { m -> Json.parseToJsonElement(m).jsonArray.map { it.jsonPrimitive.content } }.orEmpty()
    @Synchronized
    override fun yaz(notlar: List<String>) {
        yazDosya(f, JsonArray(notlar.map { JsonPrimitive(it) }).toString())
        degisti()
    }
}

class SohbetDosyasi(private val f: File) : Defter {
    override fun oku(): List<Mesaj> = okuDosya(f) { m ->
        // Bozuk bir mesaj ötekileri götürmez.
        Json.parseToJsonElement(m).jsonArray.mapNotNull { e ->
            try {
                val o = e.jsonObject
                Mesaj(
                    o["ben"]!!.jsonPrimitive.booleanOrNull == true, o["metin"]!!.jsonPrimitive.content,
                    resim = o["resim"]?.jsonPrimitive?.contentOrNull, tarif = o["tarif"]?.jsonPrimitive?.contentOrNull,
                )
            } catch (x: RuntimeException) {
                null
            }
        }
    }.orEmpty()

    @Synchronized
    override fun yaz(mesajlar: List<Mesaj>) =
        yazDosya(f, JsonArray(mesajlar.filterNot { it.hata }.map { m ->
            buildJsonObject {
                put("ben", m.ben); put("metin", m.metin)
                m.resim?.let { put("resim", it) }
                m.tarif?.let { put("tarif", it) }
            }
        }).toString())
}
