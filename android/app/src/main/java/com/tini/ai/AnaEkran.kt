package com.tini.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class AnaEkran : ComponentActivity() {
    private var istenen by mutableStateOf<String?>(null)
    /** Kutu, kısayol ya da asistan tuşu "konuş" dedi; sohbet ekranı dinlemeye başlar. */
    private var konusIstendi by mutableStateOf(false)
    /** İzin ekranından dönünce arttırılır ki kartlar yeniden baksın. */
    private var tazele by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) nereye(intent)
        setContent {
            TiniTemasi {
                val a by tini.ayarlar.ayar.collectAsStateWithLifecycle()
                var ayarlarda by rememberSaveable { mutableStateOf(false) }
                istenen?.let { ayarlarda = it == "ayarlar"; konusIstendi = it == "konus"; istenen = null }
                val izinler = izinleriOku(this, tazele)
                Surface(color = MaterialTheme.colorScheme.background) {
                    when {
                        !a.kurulduMu -> KurulumEkrani(izinler)
                        ayarlarda -> {
                            BackHandler { ayarlarda = false }
                            AyarEkrani(izinler) { ayarlarda = false }
                        }
                        else -> SohbetEkrani(izinler.ustte, konusIstendi, { konusIstendi = false }) { ayarlarda = true }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        nereye(intent)
    }

    private fun nereye(i: Intent) {
        // Son uygulamalardan dönülünce eski istek yeniden gelir; o iş çoktan yapıldı.
        if (i.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        istenen = when (i.action) {
            Intent.ACTION_ASSIST, Intent.ACTION_VOICE_COMMAND -> "konus"
            Intent.ACTION_SEND -> {
                val resim = IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)
                if (resim != null) tini.resimAl(resim) else yaziAl(i.getCharSequenceExtra(Intent.EXTRA_TEXT))
                "sohbet"
            }
            // Başka uygulamada seçilen yazının menüsünden.
            Intent.ACTION_PROCESS_TEXT -> {
                yaziAl(i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT))
                "sohbet"
            }
            else -> i.getStringExtra("nere")
        }
    }

    /** Yazı yalnızca yazı alanına konur; göndermek kullanıcıya kalır. */
    private fun yaziAl(yazi: CharSequence?) {
        if (!yazi.isNullOrBlank()) tini.gelenYazi.value = yazi.toString().trim().take(20_000)
    }

    override fun onStart() {
        super.onStart()
        tini.gorunur()
    }

    override fun onResume() {
        super.onResume()
        tazele++
        // Mikrofonu ancak uygulama öndeyken alabilir; bu yüzden her açılışta yeniden başlatılır.
        if (tini.ayarlar.simdi.ekranda && Settings.canDrawOverlays(this)) MaskotServisi.basla(this)
    }
}

data class Izinler(val mikrofon: Boolean, val ustte: Boolean, val bildirim: Boolean, val rehber: Boolean)

@Suppress("UNUSED_PARAMETER")
fun izinleriOku(c: Context, tazele: Int): Izinler {
    fun var_(ad: String) = c.checkSelfPermission(ad) == PackageManager.PERMISSION_GRANTED
    return Izinler(
        var_(Manifest.permission.RECORD_AUDIO), Settings.canDrawOverlays(c),
        Build.VERSION.SDK_INT < 33 || var_(Manifest.permission.POST_NOTIFICATIONS), var_(Manifest.permission.READ_CONTACTS),
    )
}

/** İzin ister; daha önce kalıcı reddedildiyse uygulamanın ayar sayfasını açar. [sonra] yalnız izin çıkınca. */
@Composable
fun izinIsteyici(ad: String, sonra: () -> Unit = {}): () -> Unit {
    val c = LocalContext.current
    val isteyen = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { oldu ->
        val e = c as? ComponentActivity
        if (oldu) sonra()
        else if (e != null && !e.shouldShowRequestPermissionRationale(ad)) uygulamaBilgisi(c)
    }
    return { if (c.checkSelfPermission(ad) == PackageManager.PERMISSION_GRANTED) sonra() else isteyen.launch(ad) }
}

fun uygulamaBilgisi(c: Context) = c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", c.packageName, null)))

/** Ekranda gezen Tini'yi açar ya da kapatır; izin yoksa önce izin ekranına gider. */
@SuppressLint("InlinedApi")
fun ekrandaGez(c: Context, ac: Boolean) {
    c.tini.ayarlar.degistir { it.copy(ekranda = ac) }
    if (!ac) return
    if (Settings.canDrawOverlays(c)) return MaskotServisi.basla(c)
    val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.fromParts("package", c.packageName, null))
    try { c.startActivity(i) } catch (e: android.content.ActivityNotFoundException) { uygulamaBilgisi(c) }
}

/** Masaüstündeki Tini'nin renkleri. */
@Composable
fun TiniTemasi(icerik: @Composable () -> Unit) {
    val renkler = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFFFFB35C), onPrimary = Color(0xFF2C1748), background = Color(0xFF2A1A40), onBackground = Color(0xFFFDEEDA),
            surface = Color(0xFF38234F), onSurface = Color(0xFFFDEEDA), onSurfaceVariant = Color(0xFFCBB5D8), surfaceVariant = Color(0xFF472A6B),
            primaryContainer = Color(0xFF472A6B), onPrimaryContainer = Color(0xFFFDEEDA), outline = Color(0xFF9A7FB8), outlineVariant = Color(0xFF654A82),
            error = Color(0xFFFF9C8C), onError = Color(0xFF2C1748), secondaryContainer = Color(0xFF654A82), onSecondaryContainer = Color(0xFFFDEEDA),
            surfaceContainerHighest = Color(0xFF472A6B), surfaceContainerHigh = Color(0xFF38234F), surfaceContainer = Color(0xFF38234F),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF6B3FA6), onPrimary = Color(0xFFFFF8EC), background = Color(0xFFFBE3C4), onBackground = Color(0xFF2C1748),
            surface = Color(0xFFFFF8EC), onSurface = Color(0xFF2C1748), onSurfaceVariant = Color(0xFF6A4F7D), surfaceVariant = Color(0xFFFFBF73),
            primaryContainer = Color(0xFFFFBF73), onPrimaryContainer = Color(0xFF2C1748), outline = Color(0xFF8A6A4A), outlineVariant = Color(0xFFDCB58C),
            error = Color(0xFFB3261E), onError = Color(0xFFFFF8EC), secondaryContainer = Color(0xFFE9D5F5), onSecondaryContainer = Color(0xFF2C1748),
            surfaceContainerHighest = Color(0xFFF3D9B6), surfaceContainerHigh = Color(0xFFFFF8EC), surfaceContainer = Color(0xFFFFF8EC),
        )
    }
    MaterialTheme(colorScheme = renkler, content = icerik)
}
