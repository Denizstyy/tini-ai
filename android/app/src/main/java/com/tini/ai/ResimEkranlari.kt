package com.tini.ai

import android.Manifest
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Saklanan bir resim. Yeri baştan bellidir ki dosya okununca liste zıplamasın; dosyası yoksa orada bunu yazar. */
@Composable
private fun Resim(ad: String, aciklama: String, modifier: Modifier, olcek: ContentScale = ContentScale.Crop) {
    val resimler = LocalContext.current.tini.resimler
    var yok by remember(ad) { mutableStateOf(false) }
    val b by produceState<ImageBitmap?>(null, ad) {
        value = withContext(Dispatchers.IO) { resimler.ac(ad)?.asImageBitmap() }
        yok = value == null
    }
    Box(modifier.semantics { contentDescription = aciklama }, Alignment.Center) {
        b?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = olcek) }
        if (yok) Text("Bu resmi bulamadım.", Modifier.background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp), fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Sohbetteki resim; dokununca büyür. */
@Composable
fun SohbetResmi(ad: String, aciklama: String, boy: Dp, buyut: (String) -> Unit) = Resim(
    ad, aciklama,
    Modifier.size(boy).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClickLabel = "Büyüt", role = Role.Button) { buyut(ad) },
)

/** Çizim sürerken resmin yeri: kareler tek tek boyanır. Ne kadar kaldığı bilinmediği için onu göstermez. */
@Composable
fun CizimYeri() {
    var n by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(80); n++ } }
    val sira = remember { (0 until KARE * KARE).shuffled(Random(5)) }
    val zemin = MaterialTheme.colorScheme.surface
    Canvas(Modifier.size(CIZIM_BOYU).clip(RoundedCornerShape(14.dp)).background(zemin).clearAndSetSemantics { }) {
        val k = size.width / KARE
        for ((i, yer) in sira.withIndex()) {
            val kat = (n + KARE * KARE - i) / (KARE * KARE) // Bu kare kaçıncı kez boyandı.
            if (kat > 0) drawRect(BOYALAR[(yer / KARE + yer % KARE * 2 + kat * 5) % BOYALAR.size], Offset(yer % KARE * k, yer / KARE * k), Size(k + 1, k + 1))
        }
    }
}

private const val KARE = 12
private const val YOK = "Bu resim artık telefonda yok."
val CIZIM_BOYU = 280.dp
private val BOYALAR = listOf(0xFF6B3FA6, 0xFFB58AE8, 0xFFFFBF73, 0xFFE8673A, 0xFFFDEEDA, 0xFFE8766D, 0xFFF5B342).map { Color(it) }

/** Yazı alanının solundaki düğme: fotoğraf çektirir ya da galeriden seçtirir. */
@Composable
fun ResimDugmesi() {
    val app = LocalContext.current.tini
    var acik by remember { mutableStateOf(false) }
    val secen = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) app.resimAl(it) }
    val ceken = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { oldu -> if (oldu) app.resimAl(app.resimler.kameraYeri()) }
    fun ac(yoksa: String, f: () -> Unit) {
        acik = false
        try { f() } catch (e: ActivityNotFoundException) { app.uyari.value = yoksa }
    }
    val renk = MaterialTheme.colorScheme.primary
    Box {
        Surface({ acik = true }, Modifier.size(48.dp).semantics { contentDescription = "Resim ekle" }, shape = CircleShape, color = Color.Transparent) {
            Canvas(Modifier.padding(11.dp)) { resimSimgesi(renk) }
        }
        DropdownMenu(acik, { acik = false }) {
            DropdownMenuItem({ Text("Fotoğraf çek", fontSize = 17.sp) }, { ac("Telefonunda fotoğraf çeken bir uygulama bulamadım.") { ceken.launch(app.resimler.kameraYeri()) } })
            DropdownMenuItem({ Text("Galeriden seç", fontSize = 17.sp) }, { ac("Telefonunda resim seçtiren bir uygulama bulamadım.") { secen.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } })
        }
    }
}

private fun DrawScope.resimSimgesi(renk: Color) {
    val u = size.width / 24
    drawRoundRect(renk, Offset(1.5f * u, 3.5f * u), Size(21 * u, 17 * u), CornerRadius(3 * u), style = Stroke(2.2f * u))
    drawCircle(renk, 1.9f * u, Offset(7.6f * u, 9 * u))
    drawPath(Path().apply { for ((i, p) in listOf(4f to 17.6f, 9.4f to 12.6f, 12.4f to 15.2f, 16.4f to 10.4f, 20f to 14.6f, 20f to 17.6f).withIndex()) if (i == 0) moveTo(p.first * u, p.second * u) else lineTo(p.first * u, p.second * u); close() }, renk)
}

/** Resim eklenemedi: nedeni, okunana kadar yazı alanının üstünde durur. */
@Composable
fun UyariSatiri(metin: String, kapat: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)).padding(start = 14.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(metin, Modifier.weight(1f).padding(vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.error)
    TextButton(kapat) { Text("Tamam") }
}

/** Yazı alanının üstünde: eklenmiş ama gönderilmemiş resim. */
@Composable
fun EklenenResim(ad: String) {
    val app = LocalContext.current.tini
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Resim(ad, "Eklenen resim", Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
        Text("Ne sormak istersin? Boş bırakırsan ne gördüğümü anlatırım.", Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton({ app.resmiKaldir() }, Modifier.semantics { contentDescription = "Resmi kaldır" }) { Text("Kaldır") }
    }
}

/** Resmin tamamı; altında galeriye kaydetme ve paylaşma. */
@Composable
fun BuyukResim(ad: String, kapat: () -> Unit) {
    val c = LocalContext.current
    val resimler = c.tini.resimler
    val kapsam = rememberCoroutineScope()
    var bilgi by remember { mutableStateOf("") }
    val kaydet = {
        kapsam.launch {
            bilgi = withContext(Dispatchers.IO) { if (resimler.yol(ad) == null) YOK else if (resimler.galeriyeKaydet(ad)) "Galeriye kaydettim." else "Kaydedemedim. Telefonda yer kalmamış olabilir." }
        }
        Unit
    }
    val izinliKaydet = izinIsteyici(Manifest.permission.WRITE_EXTERNAL_STORAGE, kaydet)
    Dialog(kapat, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xF7160B26)).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val beyaz = ButtonDefaults.textButtonColors(contentColor = Color.White)
            TextButton(kapat, Modifier.align(Alignment.End), colors = beyaz) { Text("Kapat", fontSize = 17.sp) }
            Resim(ad, "Resmin tamamı", Modifier.weight(1f).fillMaxWidth(), ContentScale.Fit)
            Text(bilgi, Modifier.padding(vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = Color.White)
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    if (Build.VERSION.SDK_INT < 29) izinliKaydet else kaydet, Modifier.heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB35C), contentColor = Color(0xFF2C1748)),
                ) { Text("Galeriye kaydet", fontWeight = FontWeight.Bold) }
                OutlinedButton({ resimler.paylas(ad).let { if (it == null) bilgi = YOK else c.startActivity(it) } }, Modifier.heightIn(min = 52.dp), colors = beyaz) { Text("Paylaş", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Ayarlar'da gözlerin ya da fırçanın durumu: iner, silinir. */
@Composable
fun ResimParcasi(paket: Paket, ad: String, aciklama: String, dugme: String, silinince: String) {
    val hal by paket.hal.collectAsStateWithLifecycle()
    val app = LocalContext.current.tini
    var soruluyor by remember { mutableStateOf(false) }
    if (hal == ModelHali.Hazir) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(ad, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text(aciklama, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton({ soruluyor = true }, Modifier.semantics { contentDescription = "Sil: $ad" }) { Text("Sil (${ModelDeposu.gb(paket.boy)})", color = MaterialTheme.colorScheme.error) }
        }
    } else {
        PaketKarti(paket, dugme, Modifier.padding(vertical = 6.dp)) {
            Text(ad, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(aciklama, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
    if (soruluyor) {
        AlertDialog(
            onDismissRequest = { soruluyor = false },
            title = { Text("$ad silinsin mi?") },
            text = { Text(silinince) },
            confirmButton = { TextButton({ soruluyor = false; app.sohbet.dur(); app.zihniBirak(); paket.sil() }) { Text("Sil", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ soruluyor = false }) { Text("Vazgeç") } },
        )
    }
}
