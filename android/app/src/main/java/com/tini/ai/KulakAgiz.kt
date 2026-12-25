package com.tini.ai

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import com.k2fsa.sherpa.onnx.SileroVadModelConfig
import com.k2fsa.sherpa.onnx.Vad
import com.k2fsa.sherpa.onnx.VadModelConfig
import java.io.Closeable
import java.io.File
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.math.abs

class SesHatasi(metin: String) : Exception(metin)

/** 16 kHz tek kanal ses veren kaynak; [oku] tamponu doldurunca döner, ses bitince false. */
interface Mikrofon : Closeable {
    fun oku(tampon: FloatArray): Boolean
}

class TelefonMikrofonu : Mikrofon {
    private val ham = ShortArray(PENCERE)
    private val kayit: AudioRecord

    init {
        val enAz = AudioRecord.getMinBufferSize(HIZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        @SuppressLint("MissingPermission") // İzin yoksa SecurityException aşağıda anlaşılır.
        val k = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, HIZ, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(enAz, HIZ))
        } catch (e: SecurityException) {
            throw SesHatasi(IZIN)
        } catch (e: IllegalArgumentException) {
            throw SesHatasi(ACILMADI)
        }
        if (k.state != AudioRecord.STATE_INITIALIZED) {
            k.release()
            throw SesHatasi(ACILMADI)
        }
        try {
            k.startRecording()
        } catch (e: IllegalStateException) {
            k.release()
            throw SesHatasi(ACILMADI)
        }
        if (k.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
            k.release()
            throw SesHatasi(ACILMADI)
        }
        kayit = k
    }

    override fun oku(tampon: FloatArray): Boolean {
        var n = 0
        while (n < tampon.size) {
            val r = kayit.read(ham, 0, minOf(ham.size, tampon.size - n))
            if (r <= 0) return false
            for (i in 0 until r) tampon[n + i] = ham[i] / 32768f
            n += r
        }
        return true
    }

    override fun close() {
        try { kayit.stop() } catch (e: IllegalStateException) { /* zaten durmuş */ }
        kayit.release()
    }

    private companion object {
        const val IZIN = "Mikrofon iznim yok. Tini'yi açıp Ayarlar'dan izin ver."
        const val ACILMADI = "Mikrofon açılamadı. Başka bir uygulama kullanıyor olabilir."
    }
}

private const val HIZ = 16_000
/** Silero'nun baktığı ses parçası: 32 milisaniye. */
private const val PENCERE = 512

/**
 * Ses modelleri yerel kodda durur: kullanılırken kapatılırsa uygulama çöker. [kapat] süren işlerin bitmesini
 * bekler; kapandıktan sonra gelen iş yerel koda hiç ulaşmaz.
 */
internal class Bekci {
    private val kilit = ReentrantReadWriteLock()
    private var kapandi = false

    fun <T> kullan(is_: () -> T): T = kilit.read {
        if (kapandi) throw SesHatasi("Sesim kapanmıştı. Yeniden dokun.")
        is_()
    }

    fun kapat(is_: () -> Unit) = kilit.write {
        if (!kapandi) {
            kapandi = true
            is_()
        }
    }
}

/** Tini'nin kulağı: konuşmanın başını ve sonunu bulur, yazıya çevirir. */
class Kulak(dosya: (ModelDosyasi) -> File, vad: File, isParcacigi: Int) : Closeable {
    private val bekci = Bekci()
    private val sezgi = Vad(
        null,
        VadModelConfig(sileroVadModelConfig = SileroVadModelConfig(model = vad.path, windowSize = PENCERE), sampleRate = HIZ, numThreads = 1, provider = "cpu"),
    )
    private val cevirici = OfflineRecognizer(
        null,
        OfflineRecognizerConfig(
            modelConfig = OfflineModelConfig(
                whisper = OfflineWhisperModelConfig(
                    encoder = dosya(SesDosyalari.KULAK_KODLAYICI).path,
                    decoder = dosya(SesDosyalari.KULAK_COZUCU).path,
                    language = "tr",
                    task = "transcribe",
                    tailPaddings = 300,
                ),
                tokens = dosya(SesDosyalari.KULAK_SOZLUK).path,
                numThreads = isParcacigi,
                modelType = "whisper",
            ),
        ),
    )

    /** Konuşma bitene kadar dinler; kimse konuşmazsa ya da [aktif] kapanırsa null. */
    fun dinle(mikrofon: Mikrofon, aktif: () -> Boolean, konusuyor: () -> Unit = {}): FloatArray? = bekci.kullan { duy(mikrofon, aktif, konusuyor) }

    private fun duy(mikrofon: Mikrofon, aktif: () -> Boolean, konusuyor: () -> Unit): FloatArray? {
        sezgi.reset()
        val pencere = FloatArray(PENCERE)
        val hepsi = ArrayList<FloatArray>()
        var bas = -1      // konuşmanın başladığı pencere
        var son = 0       // son konuşulan pencere
        var ustUste = 0
        var enYuksek = 0f
        while (aktif()) {
            if (!mikrofon.oku(pencere)) throw SesHatasi("Mikrofon durdu. Tekrar dokunup dene.")
            hepsi += pencere.copyOf()
            for (x in pencere) enYuksek = maxOf(enYuksek, abs(x))
            val i = hepsi.lastIndex
            // Android, arka planda kalan uygulamaya hata vermeden tam sessizlik verir.
            if (enYuksek == 0f && i > 2 * SANIYE) throw SesHatasi("Android mikrofonumu susturdu. Beni bir kez açıp geri dönersen yine duyarım.")
            val olasilik = sezgi.compute(pencere)
            if (olasilik > (if (bas < 0) 0.5f else 0.35f)) {
                ustUste++
                son = i
                if (bas < 0 && ustUste >= 4) {
                    bas = i - 3
                    konusuyor()
                }
            } else {
                ustUste = 0
            }
            if (bas < 0) {
                if (i > BEKLE) return null
            } else if (i - son > SUS || i - bas > EN_UZUN) {
                val ilk = maxOf(0, bas - ON_PAY)
                val bit = minOf(hepsi.size, son + ON_PAY)
                val ses = FloatArray((bit - ilk) * PENCERE)
                for (k in ilk until bit) hepsi[k].copyInto(ses, (k - ilk) * PENCERE)
                return ses
            }
        }
        return null
    }

    fun yaziyaCevir(ses: FloatArray): String = bekci.kullan {
        val akis = cevirici.createStream()
        try {
            akis.acceptWaveform(ses, HIZ)
            cevirici.decode(akis)
            temizle(cevirici.getResult(akis).text)
        } finally {
            akis.release()
        }
    }

    override fun close() = bekci.kapat {
        sezgi.release()
        cevirici.release()
    }

    companion object {
        private const val SANIYE = HIZ / PENCERE
        private const val BEKLE = 8 * SANIYE
        private const val SUS = SANIYE * 9 / 10
        private const val EN_UZUN = 28 * SANIYE
        private const val ON_PAY = 10

        /** Whisper gürültüde bazen ezberindeki altyazı sözlerini yazar. */
        internal fun temizle(s: String): String {
            val t = s.replace(Regex("\\[[^]]*]|\\([^)]*\\)|\\*[^*]*\\*"), " ").replace(Regex("\\s+"), " ").trim()
            val d = sade(t)
            return if (d.isEmpty() || Regex("altyazi( m\\.?k)?|izlediginiz icin tesekkur\\w*( ederim)?|abone ol\\w*.*|(kanalima|videoyu) .*(abone|begen)\\w*.*|m\\.k").matches(d)) "" else t
        }
    }
}

class SesParcasi(val ornekler: FloatArray, val hiz: Int)

/** Tini'nin ağzı: yazıyı seçilen sesle okur. */
class Agiz(dosya: (ModelDosyasi) -> File, isParcacigi: Int) : Closeable {
    private val motor = OfflineTts(
        null,
        OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                supertonic = OfflineTtsSupertonicModelConfig(
                    durationPredictor = dosya(SesDosyalari.SES_SURE).path,
                    textEncoder = dosya(SesDosyalari.SES_YAZI).path,
                    vectorEstimator = dosya(SesDosyalari.SES_VEKTOR).path,
                    vocoder = dosya(SesDosyalari.SES_DALGA).path,
                    ttsJson = dosya(SesDosyalari.SES_AYAR).path,
                    unicodeIndexer = dosya(SesDosyalari.SES_HARF).path,
                    voiceStyle = dosya(SesDosyalari.SES_TARZ).path,
                ),
                numThreads = isParcacigi,
            ),
        ),
    )

    private val bekci = Bekci()

    fun seslendir(metin: String, ses: Int, hiz: Float): SesParcasi = bekci.kullan {
        val s = motor.generateWithConfig(metin, GenerationConfig(sid = ses, speed = hiz, numSteps = 6, extra = mapOf("lang" to "tr")))
        SesParcasi(s.samples, s.sampleRate)
    }

    override fun close() = bekci.kapat { motor.release() }
}

/** Hoparlör; denemelerde sahtesi kullanılır. */
fun interface Hoparlor {
    fun cal(ses: SesParcasi, aktif: () -> Boolean)
}

object TelefonHoparloru : Hoparlor {
    override fun cal(ses: SesParcasi, aktif: () -> Boolean) {
        if (ses.ornekler.isEmpty()) return
        val pcm = ShortArray(ses.ornekler.size) { (ses.ornekler[it].coerceIn(-1f, 1f) * 32767).toInt().toShort() }
        val enAz = AudioTrack.getMinBufferSize(ses.hiz, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(ses.hiz).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(enAz * 2)
            .build()
        try {
            t.play()
            var i = 0
            val adim = ses.hiz / 20
            while (i < pcm.size && aktif()) {
                val n = t.write(pcm, i, minOf(adim, pcm.size - i))
                if (n <= 0) break
                i += n
            }
            // Kısa cümle tampona sığar; stop() tamponu bitirir, çalma bitene kadar beklenir.
            if (aktif()) t.stop() else t.pause()
            val sonu = System.nanoTime() + 3_000_000_000L
            while (aktif() && t.playbackHeadPosition < i && System.nanoTime() < sonu) Thread.sleep(20)
        } catch (e: IllegalStateException) {
            // Ses aygıtı değişti (kulaklık çıktı); cümle yazıda kalır.
        } finally {
            t.release()
        }
    }
}
