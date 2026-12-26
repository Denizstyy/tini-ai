package com.tini.ai

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import android.os.StatFs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** İndirilecek bir dosya: belirli bir sürümden, özeti bilinen hâliyle. */
data class ModelDosyasi(val ad: String, val adres: String, val boy: Long, val ozet: String)

private const val HF = "https://huggingface.co"
private const val WHISPER = "$HF/csukuangfj/sherpa-onnx-whisper-small/resolve/8f3c18b358db4d1f2fc1eae49d75cd20989e4309"
private const val SUPERTONIC = "$HF/csukuangfj2/sherpa-onnx-supertonic-3-tts-int8-2026-05-11/resolve/cca5a0e6c96e1d2c720986bf7e75fcc81dee3ae4"

/** Tini'nin düşünen modeli: kullanıcı telefonuna göre seçer. [goz]: o zihnin resme bakan parçası; ilk resimde ayrıca iner. */
enum class Zihinler(val ad: String, val aciklama: String, val dosya: ModelDosyasi, val rahatBellek: Long, val goz: ModelDosyasi) {
    HIZLI(
        "Hızlı", "Çoğu telefon için. Güzel Türkçe konuşur, çabuk cevap verir. En az 6 GB bellek ister.",
        ModelDosyasi(
            "gemma-4-E2B-it-qat-UD-Q4_K_XL.gguf",
            "$HF/unsloth/gemma-4-E2B-it-qat-GGUF/resolve/66a399f68ddd113b06dff02fca9523e55465d11d/gemma-4-E2B-it-qat-UD-Q4_K_XL.gguf",
            2_620_370_976L, "e531007218dfab990486a5de7676a6932d6ea8dea233d1f698d7c21cf8a16889",
        ),
        5_300_000_000L,
        ModelDosyasi(
            "mmproj-gemma-4-E2B-it-Q8_0.gguf",
            "$HF/ggml-org/gemma-4-E2B-it-GGUF/resolve/2a8538c2e2d4687953a86c422c7c623cfd022880/mmproj-gemma-4-E2B-it-Q8_0.gguf",
            557_368_096L, "042cc2561806cd3b5cb5efb25cab76911e3100c43cc09d854904f921924b1429",
        ),
    ),
    ZEKI(
        "Zeki", "Güçlü telefonlar için. Daha akıllı, biraz daha yavaş. En az 8 GB bellek ister, 12 GB'ta rahat eder.",
        ModelDosyasi(
            "gemma-4-E4B-it-qat-UD-Q4_K_XL.gguf",
            "$HF/unsloth/gemma-4-E4B-it-qat-GGUF/resolve/8c5a9e4fd5482e2be20fe0bf013b4c262a8f4265/gemma-4-E4B-it-qat-UD-Q4_K_XL.gguf",
            4_215_695_776L, "df0fd4ee07072c607c29a0a1cb4f98918426cca12f45a2776bdd6ee6d09a4de3",
        ),
        7_200_000_000L,
        ModelDosyasi(
            "mmproj-gemma-4-E4B-it-Q8_0.gguf",
            "$HF/ggml-org/gemma-4-E4B-it-GGUF/resolve/8903cb408c7df39cde2ed15fac397e6d7be92951/mmproj-gemma-4-E4B-it-Q8_0.gguf",
            559_874_848L, "9257f21a0f5358204b4a612cff83fad2e56412f4f607f0049331ce60c0cf9d34",
        ),
    ),
    HAFIF(
        "Hafif", "Belleği az telefonlar için. En küçüğü bu ama Türkçesi zayıf, resimlerden de az anlar.",
        ModelDosyasi(
            "Qwen3.5-2B-Q4_K_M.gguf",
            "$HF/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/Qwen3.5-2B-Q4_K_M.gguf",
            1_280_835_840L, "aaf42c8b7c3cab2bf3d69c355048d4a0ee9973d48f16c731c0520ee914699223",
        ),
        3_300_000_000L,
        ModelDosyasi(
            "mmproj-Qwen3.5-2B-F16.gguf",
            "$HF/unsloth/Qwen3.5-2B-GGUF/resolve/f6d5376be1edb4d416d56da11e5397a961aca8ae/mmproj-F16.gguf",
            668_227_264L, "7035e9cb8d7c6a9681d07eef9a364783e86ea4cd73faab2eabb4f43a101830c7",
        ),
    ),
    ;

    companion object {
        /** Önceki sürümün "Zeki"si: yenisi inene kadar kullanılır, sonra silinebilir. */
        internal val ESKI = ModelDosyasi("Qwen3.5-4B-Q4_K_M.gguf", "", 2_740_937_888L, "")

        fun uygun(toplamBellek: Long) = if (toplamBellek in 1 until 4_700_000_000L) HAFIF else HIZLI
    }
}

/** Kulak (Whisper small) ve ses (Supertonic 3): bilgisayardaki Tini ile aynı modeller. */
object SesDosyalari {
    val KULAK_KODLAYICI = ModelDosyasi("small-encoder.int8.onnx", "$WHISPER/small-encoder.int8.onnx", 112_442_483, "4cbe7b22fa9026b843b60a68640c747de05bafb1a11b57edc0e66c232d9f33a9")
    val KULAK_COZUCU = ModelDosyasi("small-decoder.int8.onnx", "$WHISPER/small-decoder.int8.onnx", 262_226_114, "acad50b5c782696e91b55914cc5ab4f756f1532f76e22aa6fc615f39fb69a8ee")
    val KULAK_SOZLUK = ModelDosyasi("small-tokens.txt", "$WHISPER/small-tokens.txt", 816_730, "b34b360dbb493e781e479794586d661700670d65564001f23024971d1f2fa126")
    val SES_SURE = ModelDosyasi("duration_predictor.int8.onnx", "$SUPERTONIC/duration_predictor.int8.onnx", 3_700_147, "c3eb91414d5ff8a7a239b7fe9e34e7e2bf8a8140d8375ffb14718b1c639325db")
    val SES_YAZI = ModelDosyasi("text_encoder.int8.onnx", "$SUPERTONIC/text_encoder.int8.onnx", 36_416_150, "c7befd5ea8c3119769e8a6c1486c4edc6a3bc8365c67621c881bbb774b9902ff")
    val SES_VEKTOR = ModelDosyasi("vector_estimator.int8.onnx", "$SUPERTONIC/vector_estimator.int8.onnx", 78_400_833, "20cd86fa5c6effedfda0e7cffe5b0569ca401c440a0c3a1d72bf39286c0db3fd")
    val SES_DALGA = ModelDosyasi("vocoder.int8.onnx", "$SUPERTONIC/vocoder.int8.onnx", 25_991_073, "e923d60f53f95eb1ce235f1dc33ec56d9c057823c96fa6f8acf98f32b0da6152")
    val SES_AYAR = ModelDosyasi("tts.json", "$SUPERTONIC/tts.json", 8_253, "42078d3aef1cd43ab43021f3c54f47d2d75ceb4e75f627f118890128b06a0d09")
    val SES_HARF = ModelDosyasi("unicode_indexer.bin", "$SUPERTONIC/unicode_indexer.bin", 262_144, "8402ca48e5189a8950138580b0fff64db6f072f24ac07cd54ba8b2fbb9883b30")
    val SES_TARZ = ModelDosyasi("voice.bin", "$SUPERTONIC/voice.bin", 517_168, "67d5209b0ee8ce6c74105ffbe12fe6a7628aea3b4ba2fcb308a4a67938a93ce8")
    val HEPSI = listOf(KULAK_KODLAYICI, KULAK_COZUCU, KULAK_SOZLUK, SES_SURE, SES_YAZI, SES_VEKTOR, SES_DALGA, SES_AYAR, SES_HARF, SES_TARZ)
}

/** Tini'nin fırçası: SDXS-512, tek adımda çizen küçük bir model; ilk çizimde ayrıca iner. */
val FIRCA = ModelDosyasi(
    "sdxs-512-tinySDdistilled_Q8_0.gguf",
    "$HF/concedo/sdxs-512-tinySDdistilled-GGUF/resolve/3144d898d61492f8382ffcabec055733fc5b2a0e/sdxs-512-tinySDdistilled_Q8_0.gguf",
    682_847_200L, "409ab23582ee074c6b9d5395784fc0741b0599fb9d138686c69087c71678eb6a",
)

sealed interface ModelHali {
    data object Yok : ModelHali
    data class Iniyor(val inen: Long, val toplam: Long, /** Neden durduğu; iniyorsa boş. */ val bekleme: String = "") : ModelHali {
        val oran: Float get() = if (toplam > 0) (inen.toFloat() / toplam).coerceIn(0f, 1f) else 0f
    }
    data object Denetleniyor : ModelHali
    data object Hazir : ModelHali
    data class Hata(val metin: String) : ModelHali
}

/**
 * Birlikte inen dosyalar ve inişleri. İndirmeyi Android'in kendi indiricisi yapar: uygulama kapansa da sürer,
 * bağlantı kopunca kaldığı yerden devam eder. Biten her dosya özetiyle denetlenir.
 */
open class Paket(
    context: Context,
    private val kapsam: CoroutineScope,
    ad: String,
    /** Bu paketten inmiş ya da inmekte olabilecek her dosya. */
    private val hepsi: List<ModelDosyasi>,
    /** Android'in indirme bildiriminde yazar. */
    private val bildirim: (ModelDosyasi) -> String,
    private val gerek: () -> List<ModelDosyasi> = { hepsi },
) {
    protected val app: Context = context.applicationContext
    private val kayit = app.getSharedPreferences("indirme", Context.MODE_PRIVATE)
    private val indirici = app.getSystemService(DownloadManager::class.java)
    private val _hal = MutableStateFlow<ModelHali>(ModelHali.Yok)
    val hal: StateFlow<ModelHali> = _hal.asStateFlow()
    private var izleyen: Job? = null
    /** Durdurma arayüzden, izleme arkadan gelir: iptal edilen bir inişin geç kalan sözü yeni durumu ezmesin. */
    private val kilit = Any()
    private var sira = 0
    private val kotaliKaydi = "kotaliDa$ad"

    private val klasor: File? get() = app.getExternalFilesDir("modeller")

    fun yol(d: ModelDosyasi): File = File(klasor ?: app.filesDir, d.ad)
    protected fun indiMi(d: ModelDosyasi) = yol(d).let { it.isFile && it.length() == d.boy }
    fun gerekenler(): List<ModelDosyasi> = gerek()
    fun eksikler() = gerekenler().filterNot(::indiMi)
    /** Paketin tamamı, bayt. */
    val boy: Long get() = gerekenler().sumOf { it.boy }
    /** İnecek bayt. */
    val inecek: Long get() = eksikler().sumOf { it.boy }

    /** Bağlantı kotalı mı (mobil veri, kişisel erişim noktası). */
    fun kotali(): Boolean = try {
        app.getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered == true
    } catch (e: SecurityException) {
        false
    }

    /** Duruma yeniden bakar: uygulama açılınca ve gerekenler değişince. */
    open fun basla() {
        birak(hepsi - gerekenler().toSet())
        if (eksikler().isEmpty()) _hal.value = ModelHali.Hazir
        else if (suren().isNotEmpty()) izle()
        else _hal.value = ModelHali.Yok
    }

    /** Her şey indi. */
    protected open fun indi() = Unit

    private fun suren(): Map<ModelDosyasi, Long> = gerekenler().mapNotNull { d ->
        kayit.getLong(d.ad, -1).takeIf { it >= 0 }?.let { d to it }
    }.toMap()

    /** [kotaliDa]: mobil veriyle de insin; değilse Wi-Fi beklenir. */
    fun indir(kotaliDa: Boolean = false) {
        val h = _hal.value
        if (h is ModelHali.Iniyor || h == ModelHali.Denetleniyor) return
        val k = klasor ?: return hata("Telefonun depolama alanına ulaşılamadı.")
        k.mkdirs()
        val eksik = eksikler()
        if (eksik.isEmpty()) {
            _hal.value = ModelHali.Hazir
            return
        }
        val gereken = eksik.sumOf { it.boy } + PAY
        val bos = try { StatFs(k.path).availableBytes } catch (e: IllegalArgumentException) { Long.MAX_VALUE }
        if (bos < gereken) return hata("Yer yetmiyor: ${ModelDeposu.gb(gereken)} boş alan gerekiyor, telefonda ${ModelDeposu.gb(bos)} var.")
        val e = kayit.edit()
        for (d in eksik) {
            if (kayit.getLong(d.ad, -1) >= 0) continue
            try {
                e.putLong(d.ad, sirala(d, kotaliDa))
            } catch (h2: RuntimeException) {
                e.apply()
                iptal()
                return hata("İndirme başlatılamadı. Telefonda \"İndirme Yöneticisi\" uygulaması kapalı olabilir.")
            }
        }
        e.putBoolean(kotaliKaydi, kotaliDa).apply()
        denemeler.clear()
        izle()
    }

    private fun sirala(d: ModelDosyasi, kotaliDa: Boolean): Long {
        parca(d).delete()
        return indirici.enqueue(
            DownloadManager.Request(Uri.parse(d.adres))
                .setTitle("Tini AI")
                .setDescription(bildirim(d))
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
                .setDestinationUri(Uri.fromFile(parca(d)))
                .setAllowedOverMetered(kotaliDa)
                .setAllowedOverRoaming(false),
        )
    }

    /** Verilen dosyaların süren inişini durdurur. */
    private fun birak(dosyalar: List<ModelDosyasi>) {
        val e = kayit.edit()
        for (d in dosyalar) {
            val no = kayit.getLong(d.ad, -1)
            if (no >= 0) {
                indirici.remove(no)
                parca(d).delete()
                e.remove(d.ad)
            }
        }
        e.apply()
    }

    /** Wi-Fi beklerken mobil veriye geçer. İndirici bunu süren inişte değiştiremez, yarım dosya baştan iner. */
    fun mobilVeriyle() {
        iptal()
        indir(kotaliDa = true)
    }

    fun iptal() = synchronized(kilit) {
        izleyen?.cancel()
        sira++
        birak(hepsi)
        _hal.value = if (eksikler().isEmpty()) ModelHali.Hazir else ModelHali.Yok
    }

    open fun sil() {
        iptal()
        hepsi.forEach { yol(it).delete() }
        _hal.value = ModelHali.Yok
    }

    private fun parca(d: ModelDosyasi) = File(yol(d).path + ".part")

    private fun hata(metin: String) {
        _hal.value = ModelHali.Hata(metin)
    }

    /** Bu indirişte her dosyanın kaç kez yeniden denendiği. */
    private val denemeler = java.util.concurrent.ConcurrentHashMap<String, Int>()

    /**
     * İnişi izler. Bir dosya olmazsa ötekiler inmeyi sürdürür, olmayan biraz sonra kendiliğinden yeniden
     * denenir; [DENEME] kez olmazsa söylenir ve "İndir" yalnızca kalanı indirir.
     */
    private fun izle() {
        val benim = synchronized(kilit) { izleyen?.cancel(); ++sira }
        val inecekler = gerekenler()
        val toplam = inecekler.sumOf { it.boy }
        _hal.value = ModelHali.Iniyor(inecekler.filter(::indiMi).sumOf { it.boy }, toplam)
        izleyen = kapsam.launch(Dispatchers.IO) {
            val yeniden = HashMap<ModelDosyasi, Long>() // dosya -> ne zaman yeniden denenecek
            var sorun = ""
            /** Bu iniş hâlâ geçerliyse yapar; durdurulduysa false. */
            fun yap(is_: () -> Unit): Boolean = synchronized(kilit) { (sira == benim).also { if (it) is_() } }
            fun olmadi(d: ModelDosyasi, metin: String) {
                kayit.edit().remove(d.ad).apply()
                sorun = metin
                val n = (denemeler[d.ad] ?: 0) + 1
                denemeler[d.ad] = n
                if (n <= DENEME) yeniden[d] = System.nanoTime() + n * bekleNs
            }
            while (isActive) {
                val gecerli = yap {
                    for ((d, an) in yeniden.toMap()) if (System.nanoTime() >= an) {
                        yeniden.remove(d)
                        try {
                            kayit.edit().putLong(d.ad, sirala(d, kayit.getBoolean(kotaliKaydi, false))).apply()
                        } catch (e: RuntimeException) {
                            sorun = "İndirme yeniden başlatılamadı."
                        }
                    }
                }
                if (!gecerli) return@launch
                val kalan = suren()
                if (kalan.isEmpty() && yeniden.isEmpty()) {
                    val tamam = eksikler().isEmpty()
                    if (yap { _hal.value = if (tamam) ModelHali.Hazir else if (sorun.isEmpty()) ModelHali.Yok else ModelHali.Hata(sorun) } && tamam) indi()
                    return@launch
                }
                var inen = inecekler.filter(::indiMi).sumOf { it.boy }
                var suruyor = false
                var bekleme = if (kalan.isEmpty()) "Bağlantı koptu, birazdan yeniden deneyeceğim" else ""
                for ((d, no) in kalan) {
                    val s = sor(no)
                    when (s?.hal) {
                        null -> suruyor = true // İndirici şu an cevap vermedi; birazdan yine sorulur.
                        KAYIP -> yap {
                            // Bildirimden ya da İndirilenler'den kaldırılmış: kullanıcı istemediyse kendiliğinden yeniden başlamaz.
                            parca(d).delete()
                            kayit.edit().remove(d.ad).apply()
                            sorun = "İndirme, telefonun indirme listesinden kaldırılmış. İstersen yeniden başlat; biten dosyalar baştan inmez."
                        }
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            if (kalan.size == 1) yap { _hal.value = ModelHali.Denetleniyor }
                            val saglam = saglamMi(d) // Büyük dosyada uzun sürer; o arada durdurulabilsin.
                            yap {
                                val sonuc = yerlestir(d, saglam)
                                if (sonuc == null) {
                                    kayit.edit().remove(d.ad).apply()
                                    inen += d.boy
                                } else {
                                    olmadi(d, sonuc)
                                }
                                indirici.remove(no) // Dosya taşındıktan sonra: remove() indirdiğini de siler.
                            }
                        }
                        DownloadManager.STATUS_FAILED -> yap {
                            indirici.remove(no)
                            if (s.neden == DownloadManager.ERROR_INSUFFICIENT_SPACE) denemeler[d.ad] = DENEME // Yeniden denemek yer açmaz.
                            olmadi(d, sebep(s.neden))
                        }
                        else -> {
                            inen += s.inen
                            if (s.hal != DownloadManager.STATUS_PAUSED) suruyor = true
                            else bekleme = if (s.neden == DownloadManager.PAUSED_QUEUED_FOR_WIFI) WIFI_BEKLIYOR else "İnternet bekleniyor"
                        }
                    }
                }
                if (suren().isNotEmpty() || yeniden.isNotEmpty()) yap { _hal.value = ModelHali.Iniyor(inen, toplam, if (suruyor) "" else bekleme) }
                delay(700)
            }
        }
    }

    private fun saglamMi(d: ModelDosyasi) = parca(d).let { p -> try { p.length() == d.boy && ozet(p) == d.ozet } catch (e: IOException) { false } }

    /** Biten dosyayı yerine koyar; olmadıysa nedenini döner. */
    private fun yerlestir(d: ModelDosyasi, saglam: Boolean): String? {
        val p = parca(d)
        if (!saglam) {
            p.delete()
            return "İnen dosya bozuk çıktı. Yeniden dene."
        }
        val y = yol(d)
        y.delete()
        return if (p.renameTo(y)) null else "Dosya kaydedilemedi."
    }

    private class Satir(val hal: Int, val neden: Int, val inen: Long)

    /** İnişin hâli: listede yoksa [KAYIP], indirici cevap vermediyse null. */
    private fun sor(no: Long): Satir? = try {
        indirici.query(DownloadManager.Query().setFilterById(no))?.use { c ->
            if (!c.moveToFirst()) Satir(KAYIP, 0, 0) else Satir(
                c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
                c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)),
                c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)).coerceAtLeast(0),
            )
        }
    } catch (e: RuntimeException) {
        null
    }

    private fun sebep(n: Int) = when (n) {
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Yer kalmadığı için indirme durdu."
        DownloadManager.ERROR_HTTP_DATA_ERROR, DownloadManager.ERROR_CANNOT_RESUME -> "Bağlantı koptu. Yeniden dene, biten dosyalar baştan inmez."
        in 400..599 -> "Model sunucusu hata verdi ($n). Biraz sonra yeniden dene."
        else -> "İndirme olmadı. İnternetini kontrol edip yeniden dene."
    }

    companion object {
        private const val PAY = 300L * 1024 * 1024
        private const val DENEME = 4
        private const val KAYIP = -1
        const val WIFI_BEKLIYOR = "Wi-Fi bekleniyor"
        /** Yeniden denemeden önceki bekleme; denemelerde kısaltılır. */
        internal var bekleNs = 8_000_000_000L

        fun ozet(f: File): String {
            val d = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { g ->
                val t = ByteArray(1 shl 20)
                while (true) {
                    val n = g.read(t)
                    if (n < 0) break
                    d.update(t, 0, n)
                }
            }
            return d.digest().joinToString("") { "%02x".format(it) }
        }
    }
}

/** Tini'nin modelleri: konuşması için gerekenler (zihin, kulak, ses) kendisi, [goz] ve [firca] ayrı iner. */
class ModelDeposu(context: Context, kapsam: CoroutineScope, private val ayarlar: AyarDeposu) : Paket(
    context, kapsam, "", Zihinler.entries.map { it.dosya } + SesDosyalari.HEPSI,
    { if (it.ad.endsWith(".gguf")) "Tini'nin zihni iniyor" else "Tini'nin kulağı ve sesi iniyor" },
    { listOf(ayarlar.simdi.zihin.dosya) + SesDosyalari.HEPSI },
) {
    /** Konuşan zihne uyan göz. */
    val goz = Paket(context, kapsam, "-goz", Zihinler.entries.map { it.goz }, { "Tini'nin gözleri iniyor" }, { listOf((kullanilan() ?: ayarlar.simdi.zihin).goz) })
    val firca = Paket(context, kapsam, "-firca", listOf(FIRCA), { "Tini'nin fırçası iniyor" })

    val toplamBellek: Long by lazy { toplamBellek(app) }

    override fun basla() {
        super.basla()
        goz.basla()
        firca.basla()
    }

    override fun indi() = goz.basla() // Yeni zihin geldi: gözü de onunki olmalı.

    /** Seçilen zihin; o inene kadar telefonda duran başka bir zihin. Hiçbiri yoksa null. */
    fun zihinYolu(): File? = (listOf(ayarlar.simdi.zihin.dosya) + Zihinler.entries.map { it.dosya } + Zihinler.ESKI).firstOrNull(::indiMi)?.let(::yol)
    /** Şu an konuşan zihin; hiçbiri inmediyse ya da önceki sürümün zihni kullanılıyorsa null. */
    fun kullanilan(): Zihinler? = zihinYolu()?.let { y -> Zihinler.entries.find { it.dosya.ad == y.name } }
    fun gozYolu(): File? = kullanilan()?.goz?.takeIf(::indiMi)?.let(::yol)
    fun fircaYolu(): File? = FIRCA.takeIf(::indiMi)?.let(::yol)
    /** Tini şu an konuşabilir mi: bir zihni, kulağı ve sesi var. */
    fun konusabilir(): Boolean = zihinYolu() != null && SesDosyalari.HEPSI.all(::indiMi)

    /** Kullanılmayan zihni ve gözünü siler. */
    fun digerZihniSil() = digerleri().forEach { yol(it).delete() }

    /** Silinebilecek zihinlerin yeri; seçilen henüz inmediyse 0, çünkü eskisi kullanılıyor. */
    fun digerZihinBoyu(): Long = digerleri().sumOf { yol(it).length() }

    private fun digerleri(): List<ModelDosyasi> {
        val secili = ayarlar.simdi.zihin
        return if (indiMi(secili.dosya)) (Zihinler.entries - secili).flatMap { listOf(it.dosya, it.goz) } + Zihinler.ESKI else emptyList()
    }

    /** İnen her şeyi siler. */
    override fun sil() {
        super.sil()
        yol(Zihinler.ESKI).delete()
        goz.sil()
        firca.sil()
    }

    companion object {
        fun toplamBellek(c: Context): Long = bellek(c).totalMem
        fun bosBellek(c: Context): Long = bellek(c).availMem
        private fun bellek(c: Context) = ActivityManager.MemoryInfo().also { c.getSystemService(ActivityManager::class.java)?.getMemoryInfo(it) }

        fun gb(b: Long): String = String.format(TR, "%.1f GB", b / 1e9)
    }
}
