package com.tini.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tini'nin on sesi; no, ses modelindeki sırası. */
data class TiniSesi(val no: Int, val ad: String)

val SESLER = (0..4).map { TiniSesi(it, "Kadın ${it + 1}") } + (5..9).map { TiniSesi(it, "Erkek ${it - 4}") }

enum class Boy(val ad: String, val dp: Float) { KUCUK("Küçük", 1.25f), ORTA("Orta", 1.75f), BUYUK("Büyük", 2.5f) }

data class Ayar(
    val isim: String = "",
    val ses: Int = 2,
    val hiz: Float = 1.05f,
    val zihin: Zihinler = Zihinler.HIZLI,
    val boy: Boy = Boy.ORTA,
    /** Ekranda dolaşsın mı, olduğu yerde mi dursun. */
    val dolas: Boolean = true,
    /** Ekranda gezen Tini açık mı. */
    val ekranda: Boolean = false,
    /** Yazılı sohbette de cevapları sesli okusun mu. */
    val sesliOku: Boolean = false,
    val internet: Boolean = true,
    val sehir: String = "",
    val kurulduMu: Boolean = false,
)

/** [ilkZihin]: kullanıcı seçmediyse telefonuna uyan zihin. */
class AyarDeposu(context: Context, private val ilkZihin: Zihinler = Zihinler.HIZLI) {
    private val p = context.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)
    private val _ayar = MutableStateFlow(oku())
    val ayar: StateFlow<Ayar> = _ayar.asStateFlow()
    val simdi: Ayar get() = _ayar.value

    private fun oku(): Ayar {
        val v = Ayar()
        return Ayar(
            isim = p.getString("isim", v.isim)!!,
            ses = p.getInt("ses", v.ses).coerceIn(0, SESLER.lastIndex),
            hiz = p.getFloat("hiz", v.hiz),
            zihin = Zihinler.entries.find { it.name == p.getString("zihin", null) } ?: ilkZihin,
            boy = Boy.entries.find { it.name == p.getString("boy", null) } ?: v.boy,
            dolas = p.getBoolean("dolas", v.dolas),
            ekranda = p.getBoolean("ekranda", v.ekranda),
            sesliOku = p.getBoolean("sesliOku", v.sesliOku),
            internet = p.getBoolean("internet", v.internet),
            sehir = p.getString("sehir", v.sehir)!!,
            kurulduMu = p.getBoolean("kuruldu", v.kurulduMu),
        )
    }

    @Synchronized
    fun degistir(f: (Ayar) -> Ayar) {
        val y = f(_ayar.value)
        _ayar.value = y
        p.edit().putString("isim", y.isim).putInt("ses", y.ses).putFloat("hiz", y.hiz).putString("zihin", y.zihin.name)
            .putString("boy", y.boy.name).putBoolean("dolas", y.dolas).putBoolean("ekranda", y.ekranda)
            .putBoolean("sesliOku", y.sesliOku).putBoolean("internet", y.internet).putString("sehir", y.sehir)
            .putBoolean("kuruldu", y.kurulduMu).apply()
    }
}
