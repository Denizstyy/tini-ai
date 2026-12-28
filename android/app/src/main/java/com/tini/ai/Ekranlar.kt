package com.tini.ai

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------- Tini'nin sahnesi

/** Canlı Tini: gezen maskotla aynı çizim, yerinde durur; dokununca mutlu olur. */
@Composable
fun CanliTini(durum: Durum, modifier: Modifier = Modifier, dokun: () -> Unit) {
    val c = LocalContext.current
    val cizim = remember { MaskotCizimi.al(c) }
    val oyun = remember { MaskotOyunu().apply { dolas = false } }
    var kare by remember { mutableIntStateOf(0) }
    var mutluSonu by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(40)
            oyun.adim(Alan(0, 0, 1000, 0), 1f)
            kare++
        }
    }
    val sevinc by c.tini.sevinc.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        val ilk = sevinc
        snapshotFlow { sevinc }.collect { if (it != ilk) { oyun.zipla(1f); mutluSonu = kare + 50 } }
    }
    oyun.hal = durum.hal
    Canvas(
        modifier.clip(RoundedCornerShape(24.dp)).clickable(onClickLabel = "Tini'ye dokun", role = Role.Button) { mutluSonu = kare + 30; dokun() }
            .semantics { contentDescription = "Tini" },
    ) {
        oyun.mutlu = kare < mutluSonu
        val b = minOf(size.width / MaskotCizimi.EN, size.height / (MaskotCizimi.BOY + MaskotCizimi.UST)).toInt().coerceAtLeast(1).toFloat()
        drawIntoCanvas { t ->
            t.nativeCanvas.save()
            t.nativeCanvas.translate((size.width - MaskotCizimi.EN * b) / 2, (oyun.y + MaskotCizimi.BOY + MaskotCizimi.UST - 1).coerceAtMost(0f) * b + size.height - (MaskotCizimi.BOY + MaskotCizimi.UST) * b + b)
            cizim.ciz(t.nativeCanvas, b, oyun)
            t.nativeCanvas.restore()
        }
    }
}

/** Nota şeridi: cevaptaki her parça bir nota olur, masaüstündeki gibi. */
@Composable
private fun NotaSeridi(metin: String, suruyor: Boolean) {
    val cizgi = MaterialTheme.colorScheme.outlineVariant
    val renk = MaterialTheme.colorScheme.primary
    val notalar = remember(metin) { metin.split(' ').filter { it.isNotEmpty() }.takeLast(60) }
    Canvas(Modifier.fillMaxWidth().height(36.dp).background(MaterialTheme.colorScheme.surface).clearAndSetSemantics { }) {
        val s = size.height / 8
        for (i in 1..7) drawLine(cizgi, Offset(0f, i * s), Offset(size.width, i * s), 1f)
        var x = size.width - 10.dp.toPx()
        for ((i, n) in notalar.withIndex().reversed()) {
            val g = (6 + n.length * 4).coerceAtMost(44).dp.toPx()
            x -= g
            if (x + g < 0) break
            drawRect(if (i == notalar.lastIndex && suruyor) Color(0xFFE8673A) else renk, Offset(x, n.sumOf { it.code } % 8 * s + 1), Size(g, s - 1))
            x -= 3.dp.toPx()
        }
    }
}

private fun halYazisi(d: Durum): String = when (d.hal) {
    Hal.BOS -> d.balon.ifEmpty { "Hazırım" }
    Hal.UYAN -> d.balon.ifEmpty { "Bir saniye…" }
    Hal.DINLE -> "Dinliyorum…"
    Hal.DUSUN -> if (d.balon.startsWith("“") || d.balon.isEmpty()) "Düşünüyorum…" else d.balon.take(60)
    Hal.CIZ -> d.balon.ifEmpty { "Çiziyorum…" }
    Hal.KONUS -> "Konuşuyorum"
}

// ---------------------------------------------------------------- sohbet

/** Boş ekranda dokununca denenen örnekler. Hepsi zihin uyanmadan çalışır; `ornekler_calisir` denemesi bunu sınar. */
internal val YAPABILDIKLERIM = listOf(
    "Okul" to listOf("Pazartesi derslerim: matematik, tarih, İngilizce", "Yarın matematik sınavım var", "Matematikten 85 aldım", "Takdir alır mıyım?", "Bugün okula gitmedim", "Günlük hedefim 50 soru", "Bugün 40 soru çözdüm", "Haftalık raporum", "İstiklal Marşı'nı oku", "Kart ekle: Malazgirt = 1071", "Kartlarımdan sor", "3x + 5 = 20 çöz", "Büyük kelimesinin zıt anlamlısı ne?", "Türkçe sorusu sor", "25 dakika ders çalışacağım"),
    "Bilgi" to listOf("Mitoz nedir?", "Dairenin alanı nasıl bulunur?", "Suç ve Ceza kimin eseri?", "Ege bölgesinin illeri", "Go fiilinin 3. hâli", "Etekleri zil çalmak ne demek?", "Göz ile ilgili deyimler", "Deyim sorusu sor", "Edebiyattan soru sor", "Burnum kanıyor, ne yapmalıyım?"),
    "Günlük işler" to listOf("Yarın yedide uyandır", "Her gün dokuzda ilacımı hatırlat", "Listeye süt ve ekmek ekle", "Not al: kitabı geri ver", "Markete 50 lira harcadım", "Ali'ye 50 lira borç verdim", "Anahtarı çekmeceye koydum", "İlacımı içtim", "Yarın ne var?", "Dolar kaç lira?", "Geri al"),
    "Oyun ve eğlence" to listOf("Oyun oynayalım", "XOX oynayalım", "İngilizce pratik yapalım", "Kelime türetme oynayalım", "Ben kimim oynayalım", "Adam asmaca oynayalım", "Bilmece sor", "Fen sorusu sor", "İlginç bir bilgi söyle", "Zıpla"),
    "Telefon" to listOf("YouTube'da belgesel aç", "Sesi yüzde 30 yap", "Feneri aç", "Pilim kaç?", "En yakın eczane"),
    "Tini" to listOf("En sevdiğim renk mavi", "Kısa cevap ver", "Daha yavaş konuş", "Ekrana gel", "Gizlen", "Konuştuklarımız gizli mi?"),
)
private val ONERILER = listOf("Hava nasıl?", "10 dakika sonra çayı hatırlat", "İngilizce kelime sor", "Bir fıkra anlat", "Uzayda bir kedi çiz")

@Composable
fun SohbetEkrani(ustte: Boolean, konusIstendi: Boolean = false, konusuldu: () -> Unit = {}, ayarlaraGit: () -> Unit) {
    val c = LocalContext.current
    val sohbet = c.tini.sohbet
    val durum by sohbet.durum.collectAsStateWithLifecycle()
    val mesajlar by sohbet.mesajlar.collectAsStateWithLifecycle()
    val ayar by c.tini.ayarlar.ayar.collectAsStateWithLifecycle()
    val model by c.tini.modeller.hal.collectAsStateWithLifecycle()
    val konusabilir = remember(model, ayar.zihin) { c.tini.modeller.konusabilir() }
    var metin by rememberSaveable { mutableStateOf("") }
    val taslak by c.tini.taslak.collectAsStateWithLifecycle()
    val gozHali by c.tini.modeller.goz.hal.collectAsStateWithLifecycle()
    val gorebilir = remember(gozHali, model, ayar.zihin) { c.tini.modeller.gozYolu() != null }
    val fircaHali by c.tini.modeller.firca.hal.collectAsStateWithLifecycle()
    val bekleyenCizim by sohbet.bekleyenCizim.collectAsStateWithLifecycle()
    var buyuk by rememberSaveable { mutableStateOf<String?>(null) }
    buyuk?.let { BuyukResim(it) { buyuk = null } }
    val uyari by c.tini.uyari.collectAsStateWithLifecycle()
    val tekrarOlur by sohbet.tekrarOlur.collectAsStateWithLifecycle()
    val gelenYazi by c.tini.gelenYazi.collectAsStateWithLifecycle()
    LaunchedEffect(gelenYazi) {
        gelenYazi?.let { metin = if (metin.isBlank()) it else "$metin\n$it"; c.tini.gelenYazi.compareAndSet(it, null) }
    }
    val mesgul = durum.hal != Hal.BOS
    // Balon, gezen Tini içindir; sohbette zaten yazan söz başlıkta bir daha durmasın.
    val baslikta = if (mesajlar.any { !it.ben && it.metin == durum.balon }) durum.copy(balon = "") else durum
    val konus = izinIsteyici(Manifest.permission.RECORD_AUDIO) { sohbet.konusYaDaSus() }
    LaunchedEffect(konusIstendi) {
        if (konusIstendi) {
            konusuldu()
            if (!sohbet.mesgul) konus()
        }
    }
    val yazili = metin.isNotBlank() || taslak != null
    val basladi = metin.length >= 3
    LaunchedEffect(basladi) { if (basladi) c.tini.yaziliyor() }
    val gider = yazili && (taslak == null || gorebilir)
    val gonder = {
        // Resim önce yazı alanından alınır: tam o sırada yenisi eklenirse gönderilen silinmesin.
        if (gider && c.tini.taslak.compareAndSet(taslak, null)) {
            sohbet.yaz(metin, taslak)
            metin = ""
        }
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).statusBarsPadding()) {
            val ekranBoyu = androidx.compose.ui.platform.LocalConfiguration.current
            // Yan çevrilmiş telefonda sahne ekranın yarısını kaplar, konuşma görünmezdi: Tini başlıkta durur.
            val alcak = ekranBoyu.screenHeightDp < 480
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tini", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, modifier = Modifier.semantics { heading() })
                    Text(halYazisi(baslikta), fontSize = 14.sp, maxLines = 2, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (alcak) CanliTini(durum, Modifier.size(96.dp, 72.dp)) { }
                // Dar ekranda ve büyük yazıda "Tini" ile "Hazırım" harf harf bölünmesin.
                val dar = ekranBoyu.screenWidthDp / ekranBoyu.fontScale < 260
                if (mesajlar.isNotEmpty()) TextButton(onClick = sohbet::yeniSohbet) {
                    Text(if (dar) "Yeni" else "Yeni sohbet", if (dar) Modifier.semantics { contentDescription = "Yeni sohbet" } else Modifier, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                TextButton(onClick = ayarlaraGit) { Text("Ayarlar", color = MaterialTheme.colorScheme.onPrimaryContainer) }
            }
            // Klavye açıkken sahne küçülür ki yazılanlar görünsün.
            val klavye = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).getBottomDp() > 120
            if (!alcak) CanliTini(durum, Modifier.fillMaxWidth().height(if (klavye) 72.dp else if (ekranBoyu.screenHeightDp < 680) 128.dp else 168.dp)) { }
        }
        NotaSeridi(mesajlar.lastOrNull { !it.ben }?.metin.orEmpty(), mesgul)
        if (model != ModelHali.Hazir) ModelKarti(Modifier.padding(16.dp))
        val liste = rememberLazyListState()
        val ciziyor = durum.hal == Hal.CIZ
        // Son cevabın altındaki düğmeler; iş sürerken ve resmin altında olmaz.
        val altSatir = !mesgul && mesajlar.lastOrNull()?.let { !it.ben && it.resim == null } == true
        LaunchedEffect(mesajlar.size, mesajlar.lastOrNull()?.metin?.length, ciziyor, altSatir) {
            if (mesajlar.isNotEmpty()) liste.scrollToItem(if (ciziyor || altSatir) mesajlar.size else mesajlar.lastIndex, 100_000)
        }
        // Klavye açılınca liste kısalır; son söz klavyenin üstünde kalsın.
        LaunchedEffect(liste) {
            var once = 0
            snapshotFlow { liste.layoutInfo.viewportSize.height }.collect { boy ->
                val son = liste.layoutInfo.totalItemsCount - 1
                if (boy < once && son >= 0) liste.scrollToItem(son, 100_000)
                once = boy
            }
        }
        // Son çizim hâlâ değiştirilebiliyorsa altında yazar.
        val degisen = remember(mesajlar) { if (sohbet.sonCizim == null) -1 else mesajlar.indexOfLast { it.tarif != null } }
        if (mesajlar.isEmpty()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(if (ayar.isim.isBlank()) "Merhaba, ben Tini." else "Merhaba ${ayar.isim}!", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Mikrofona dokunup konuş ya da yaz.", Modifier.padding(top = 4.dp, bottom = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (ayar.ekranda && ustte) Text("Uygulamadan çıkınca ekranında gezerim.", Modifier.padding(bottom = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Bugun()
                for (o in ONERILER) {
                    Text(o, Modifier.fillMaxWidth().clickable(role = Role.Button) { sohbet.yaz(o) }.heightIn(min = 48.dp).padding(vertical = 13.dp), fontSize = 17.sp)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 2.dp)
                }
                Yapabildiklerim(sohbet::yaz)
                EskiSohbetler()
            }
        } else {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(), state = liste,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(mesajlar) { i, m -> MesajSatiri(m, i == degisen) { buyuk = it } }
                if (ciziyor) item { CizimYeri() } else if (altSatir) item { CevapDugmeleri(mesajlar.last(), tekrarOlur, konusabilir, mesajlar.lastOrNull { it.ben }?.takeIf { it.resim == null }?.metin) { metin = it } }
            }
        }
        if (bekleyenCizim != null && fircaHali != ModelHali.Hazir) {
            PaketKarti(c.tini.modeller.firca, "Fırçayı indir", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), vazgec = sohbet::cizimdenVazgec) {
                Text("Çizmek için fırçam gerekiyor. Bir kez iner, sonra internetsiz de çizerim.", fontSize = 15.sp, lineHeight = 21.sp)
            }
        }
        uyari?.let { UyariSatiri(it) { c.tini.uyari.value = null } }
        if (taslak == null && metin.length > UZUN_YAZI) UzunYazi(metin, konusabilir) { istek ->
            sohbet.yaz("$istek:\n$metin")
            metin = ""
        }
        taslak?.let { ad ->
            if (!gorebilir) {
                PaketKarti(c.tini.modeller.goz, "Gözleri indir", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), hazir = "Resme bakabilmem için önce yeni zihnimi indirmelisin.") {
                    Text("Resme bakabilmem için gözlerimi indirmen gerekiyor. Bir kez iner; resimlerin telefondan çıkmaz.", fontSize = 15.sp, lineHeight = 21.sp)
                }
            }
            EklenenResim(ad)
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
            Box(Modifier.height(56.dp), Alignment.Center) { ResimDugmesi() }
            Spacer(Modifier.size(4.dp))
            OutlinedTextField(
                metin, { metin = it },
                // Fiziksel klavyede Enter gönderir, Shift+Enter alt satıra geçer.
                Modifier.weight(1f).onPreviewKeyEvent { e ->
                    if (e.key != Key.Enter || e.isShiftPressed) false else { if (e.type == KeyEventType.KeyDown) gonder(); true }
                },
                placeholder = { Text(if (taslak == null) "Tini'ye yaz" else "Resmi sor") }, maxLines = 5, shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { gonder() }),
            )
            Spacer(Modifier.size(10.dp))
            if (yazili) {
                Button(gonder, Modifier.height(56.dp), enabled = gider, shape = RoundedCornerShape(16.dp)) { Text("Gönder", fontWeight = FontWeight.Bold) }
            } else {
                MikrofonDugmesi(mesgul) { if (mesgul) sohbet.dur() else konus() }
            }
        }
    }
}

/** Açılışta günün dersleri, işleri ve hedefleri; söylenmiş bir şey yoksa görünmez. */
@Composable
private fun Bugun() {
    val app = LocalContext.current.tini
    var kez by remember { mutableStateOf(0) }
    // Uygulamaya dönülünce gün değişmiş olabilir.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) { kez++; onPauseOrDispose { } }
    val (gun, isler) = remember(kez) { app.okul.ozet() }
    val hedefler = remember(kez) { app.gunluk.hedefler() }
    val hafta = remember(kez) { app.gunluk.hafta() }
    if (isler.isEmpty() && hedefler.isEmpty() && hafta == null) return
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isler.isNotEmpty()) Text(Zaman.gunAdi(gun, java.time.LocalDate.now()).replaceFirstChar { it.titlecase(TR) }, Modifier.semantics { heading() }, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        for (i in isler) Text(i.replaceFirstChar { it.titlecase(TR) }, fontSize = 16.sp, lineHeight = 22.sp)
        if (hedefler.isNotEmpty()) Text(if (hedefler.size == 1) "Bugünkü hedefin" else "Bugünkü hedeflerin", Modifier.semantics { heading() }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        for ((ad, yazi, oran) in hedefler) Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                Text(ad, Modifier.weight(1f), fontSize = 16.sp)
                Text(yazi, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator({ oran }, Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics { }, drawStopIndicator = {})
        }
        if (hafta != null) HaftaGrafigi(hafta)
    }
}

/** Son yedi gün, gün gün sütun. Dokunulan günün sayısı üstte yazar; başta bugün seçilidir. */
@Composable
private fun HaftaGrafigi(h: Takip.Hafta) = Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    val bugun = h.gunler.last().first
    var secili by remember(h) { mutableStateOf(bugun) }
    val enCok = h.gunler.maxOf { it.second }.coerceAtLeast(1)
    fun ad(g: java.time.LocalDate, boy: java.time.format.TextStyle) = g.dayOfWeek.getDisplayName(boy, TR)
    Text("Son 7 gün", Modifier.semantics { heading() }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    Text("${h.ad}, ${if (secili == bugun) "bugün" else ad(secili, java.time.format.TextStyle.FULL)}: ${h.yaz(h.gunler.first { it.first == secili }.second)}", fontSize = 16.sp, lineHeight = 22.sp)
    Row(Modifier.fillMaxWidth()) {
        for ((g, n) in h.gunler) Column(
            Modifier.weight(1f).clickable(role = Role.Button) { secili = g }.clearAndSetSemantics {
                contentDescription = "${ad(g, java.time.format.TextStyle.FULL)}: ${h.yaz(n)}"
                selected = secili == g
                onClick { secili = g; true }
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(72.dp), Alignment.BottomCenter) {
                // Sıfır da bir gündür: tabanda ince çizgi kalır.
                Box(
                    Modifier.width(20.dp).height(if (n == 0) 2.dp else (72f * n / enCok).coerceAtLeast(4f).dp)
                        .background(if (n == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                )
            }
            Text(ad(g, java.time.format.TextStyle.SHORT), Modifier.padding(vertical = 6.dp), fontSize = 13.sp, maxLines = 1, fontWeight = if (secili == g) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

/** Konu konu örnekler; konuya dokununca açılır, örneğe dokununca denenir. */
@Composable
private fun Yapabildiklerim(dene: (String) -> Unit) {
    var acik by rememberSaveable { mutableStateOf<String?>(null) }
    Text("Neler yapabilirim", Modifier.padding(top = 28.dp, bottom = 4.dp).semantics { heading() }, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    for ((konu, ornekler) in YAPABILDIKLERIM) {
        val bu = acik == konu
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = if (bu) "Kapat" else "Örnekleri göster", role = Role.Button) { acik = if (bu) null else konu }
                .semantics { stateDescription = if (bu) "Açık" else "Kapalı" }.heightIn(min = 48.dp).padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(konu, Modifier.weight(1f), fontSize = 17.sp, fontWeight = if (bu) FontWeight.Bold else FontWeight.Normal)
            Text(if (bu) "−" else "+", Modifier.clearAndSetSemantics { }, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (bu) for (o in ornekler) {
            Text(o, Modifier.fillMaxWidth().clickable(role = Role.Button) { dene(o) }.heightIn(min = 48.dp).padding(start = 16.dp, top = 12.dp, bottom = 12.dp), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 2.dp)
    }
}

/** Kaldırılmış sohbetler: dokununca kaldığı yerden sürer. */
@Composable
private fun EskiSohbetler() {
    val app = LocalContext.current.tini
    val eskiler by app.arsiv.liste.collectAsStateWithLifecycle()
    if (eskiler.isEmpty()) return
    var hepsi by rememberSaveable { mutableStateOf(false) }
    var silinecek by remember { mutableStateOf<EskiSohbet?>(null) }
    var hepsiSilinecek by remember { mutableStateOf(false) }
    if (silinecek != null || hepsiSilinecek) {
        val kapat = { silinecek = null; hepsiSilinecek = false }
        AlertDialog(
            onDismissRequest = kapat,
            title = { Text(if (hepsiSilinecek) "Eski sohbetlerin hepsi silinsin mi?" else "Bu sohbet silinsin mi?") },
            text = { Text(silinecek?.baslik ?: "${eskiler.size} sohbet silinir ve geri gelmez.") },
            confirmButton = { TextButton({ val s = silinecek; kapat(); if (s != null) app.arsiv.sil(s.no) else app.arsiv.hepsiniSil() }) { Text("Sil") } },
            dismissButton = { TextButton(kapat) { Text("Vazgeç") } },
        )
    }
    Text("Eski sohbetler", Modifier.padding(top = 28.dp, bottom = 4.dp).semantics { heading() }, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    var aranan by rememberSaveable { mutableStateOf("") }
    val araniyor = hepsi && aranan.trim().length >= 2
    val bulunan by androidx.compose.runtime.produceState<Map<Long, String>?>(null, aranan, araniyor, eskiler) { value = if (araniyor) withContext(Dispatchers.IO) { app.arsiv.ara(aranan) } else null }
    if (hepsi && eskiler.size > 3) OutlinedTextField(
        aranan, { aranan = it.take(60) }, Modifier.fillMaxWidth().padding(vertical = 8.dp), label = { Text("Sohbetlerde ara") }, singleLine = true,
        trailingIcon = if (aranan.isEmpty()) null else ({ TextButton({ aranan = "" }) { Text("Temizle") } }),
    )
    if (araniyor && bulunan?.isEmpty() == true) Text("Bunu içeren eski sohbet yok.", Modifier.padding(vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 16.sp)
    for (e in if (!hepsi) eskiler.take(3) else if (araniyor) eskiler.filter { it.no in bulunan.orEmpty() } else eskiler) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clickable(onClickLabel = "Bu sohbeti aç", role = Role.Button) { app.sohbet.eskiyiAc(e.no) }.padding(vertical = 10.dp)) {
                Text(e.baslik, fontSize = 17.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(e.neZaman(), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (araniyor) bulunan?.get(e.no)?.let { Text(it, fontSize = 15.sp, lineHeight = 21.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
            }
            TextButton({ silinecek = e }, Modifier.semantics { contentDescription = "Sil: ${e.baslik}" }) { Text("Sil") }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 2.dp)
    }
    val bosluk = androidx.compose.foundation.layout.PaddingValues(end = 20.dp)
    Row {
        if (eskiler.size > 3) TextButton({ hepsi = !hepsi }, contentPadding = bosluk) { Text(if (hepsi) "Daha az göster" else "Hepsini göster (${eskiler.size})") }
        if (hepsi || eskiler.size <= 3) TextButton({ hepsiSilinecek = true }, contentPadding = bosluk) { Text("Hepsini sil") }
    }
}

@Composable
private fun WindowInsets.getBottomDp(): Int {
    val d = androidx.compose.ui.platform.LocalDensity.current
    return with(d) { getBottom(d).toDp().value.toInt() }
}

@Composable
private fun MesajSatiri(m: Mesaj, degisir: Boolean, buyut: (String) -> Unit) = Box(Modifier.fillMaxWidth(), if (m.ben) Alignment.CenterEnd else Alignment.CenterStart) {
    if (m.ben) {
        Column(Modifier.padding(start = 48.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp, 16.dp, 3.dp, 16.dp)).padding(horizontal = 15.dp, vertical = 10.dp)) {
            m.resim?.let {
                SohbetResmi(it, "Gösterdiğin resim", 180.dp, buyut)
                Spacer(Modifier.height(8.dp))
            }
            SelectionContainer { Text(m.metin, fontSize = 17.sp, lineHeight = 25.sp) }
        }
    } else {
        Column(Modifier.widthIn(max = 560.dp).padding(end = 24.dp)) {
            val parcalar = remember(m.metin) { parcala(m.metin) }
            parcalar.forEachIndexed { i, p ->
                if (i > 0) Spacer(Modifier.height(10.dp))
                if (p.kod) KodKutusu(p.metin) else if (p.tablo != null) TabloKutusu(p.tablo) else SelectionContainer {
                    Text(remember(p.metin) { bicimli(p.metin) }, fontSize = 17.sp, lineHeight = 26.sp, color = if (m.hata) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground)
                }
            }
            m.resim?.let {
                Spacer(Modifier.height(8.dp))
                SohbetResmi(it, "Tini'nin çizdiği resim", CIZIM_BOYU, buyut)
            }
            if (degisir) {
                Text(
                    "“Yeniden çiz” ya da “Arka plan mavi olsun” gibi bir değişiklik isteyebilirsin.", Modifier.padding(top = 8.dp).widthIn(max = CIZIM_BOYU),
                    fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Program parçası: satırlar bölünmez, yana kayar; yalnız kodu kopyalayan düğmesi vardır. */
@Composable
private fun KodKutusu(kod: String) {
    val c = LocalContext.current
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))) {
        SelectionContainer {
            Text(kod, Modifier.horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 12.dp), fontSize = 15.sp, lineHeight = 22.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, softWrap = false)
        }
        TextButton({ panoya(c, kod) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp)) { Text("Kodu kopyala") }
        Text("Kodda yanılabilirim, çalıştırıp dene.", Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Üç sütuna kadar ekrana sığar; daha çoğu ya da büyük yazıda yana kayar. */
@Composable
private fun TabloKutusu(satirlar: List<List<String>>) {
    val sutun = satirlar[0].size
    val ekran = androidx.compose.ui.platform.LocalConfiguration.current
    val en = maxOf((minOf(ekran.screenWidthDp - 56, 536) / sutun).toFloat(), 96f * ekran.fontScale).dp
    val cizgi = MaterialTheme.colorScheme.outlineVariant
    SelectionContainer {
        Column(Modifier.horizontalScroll(rememberScrollState()).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))) {
            satirlar.forEachIndexed { i, s ->
                if (i > 0) androidx.compose.foundation.layout.Box(Modifier.width(en * sutun).height(1.dp).background(cizgi))
                // Ekran okuyucu satırı bir kerede okur.
                Row(Modifier.semantics(mergeDescendants = true) {}) {
                    s.forEach { Text(it, Modifier.width(en).padding(horizontal = 10.dp, vertical = 9.dp), fontSize = 15.sp, lineHeight = 21.sp, fontWeight = if (i == 0) FontWeight.Bold else null) }
                }
            }
        }
    }
}

private fun panoya(c: android.content.Context, metin: String) = c.getSystemService(android.content.ClipboardManager::class.java)?.setPrimaryClip(android.content.ClipData.newPlainText("Tini", metin))

/** Son cevabın altında: kopyala, sesli oku; cevap olmadıysa yeniden dene. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CevapDugmeleri(m: Mesaj, tekrarOlur: Boolean, konusabilir: Boolean, soru: String?, duzenle: (String) -> Unit) {
    val c = LocalContext.current
    val sohbet = c.tini.sohbet
    // Büyük yazıda düğmeler alt satıra iner.
    FlowRow {
        if (m.hata) {
            if (tekrarOlur) OutlinedButton(sohbet::yenidenDene) { Text("Yeniden dene") }
        } else {
            val bosluk = androidx.compose.foundation.layout.PaddingValues(end = 20.dp)
            val devam = remember(m) { sohbet.devamDugmesi(m) }
            if (devam != null) TextButton({ sohbet.yaz(devam) }, contentPadding = bosluk) { Text(devam, fontWeight = FontWeight.Bold) }
            TextButton({ panoya(c, kopyalik(m.metin)) }, contentPadding = bosluk) { Text("Kopyala") }
            if (konusabilir && m.metin.endsWith("…")) TextButton({ sohbet.yaz("Devam et") }, contentPadding = bosluk) { Text("Devam et") }
            if (konusabilir) TextButton({ sohbet.sesliOku(m.metin) }, contentPadding = bosluk) { Text("Sesli oku") }
            TextButton({
                val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, kopyalik(m.metin))
                try { c.startActivity(Intent.createChooser(i, null)) } catch (e: android.content.ActivityNotFoundException) { /* Paylaşacak uygulama yok. */ }
            }, contentPadding = bosluk) { Text("Paylaş") }
            if (soru != null && devam == null) TextButton({ duzenle(soru) }, contentPadding = bosluk) { Text("Soruyu düzenle") }
        }
    }
}

/** Yazı alanında uzun bir yazı var, büyük ihtimalle yapıştırıldı ya da paylaşıldı: ne yapılacağı tek dokunuşla seçilir. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UzunYazi(metin: String, konusabilir: Boolean, yap: (istek: String) -> Unit) = Column(Modifier.padding(horizontal = 16.dp)) {
    if (metin.length > Sohbet.EN_UZUN - 40) {
        Text("Yazı çok uzun; ilk ${"%,d".format(TR, Sohbet.EN_UZUN)} harfini okuyabilirim.", Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((ad, istek) in listOf("Özetle" to "Şunu kısaca özetle", "Türkçeye çevir" to "Şunu Türkçeye çevir", "Basitçe anlat" to "Şunu basitçe anlat")) {
            FilterChip(false, { yap(istek) }, { Text(ad, fontSize = 15.sp) }, enabled = konusabilir)
        }
    }
}

private const val UZUN_YAZI = 200

@Composable
private fun MikrofonDugmesi(mesgul: Boolean, dokun: () -> Unit) {
    val uzeri = MaterialTheme.colorScheme.onPrimary
    Surface(
        onClick = dokun, modifier = Modifier.size(56.dp).semantics { contentDescription = if (mesgul) "Sus" else "Tini ile konuş" }, shape = CircleShape,
        color = if (mesgul) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    ) {
        Canvas(Modifier.padding(15.dp)) { if (mesgul) drawRect(uzeri, Offset(size.width * .15f, size.height * .15f), size * .7f) else mikrofon(uzeri) }
    }
}

private fun DrawScope.mikrofon(renk: Color) {
    val u = size.width / 24
    drawRoundRect(renk, Offset(8 * u, 1 * u), Size(8 * u, 13 * u), CornerRadius(4 * u))
    drawArc(renk, 0f, 180f, false, Offset(4.5f * u, 4 * u), Size(15 * u, 14.5f * u), style = Stroke(2.2f * u))
    drawLine(renk, Offset(12 * u, 18.5f * u), Offset(12 * u, 23 * u), 2.2f * u)
}

// ---------------------------------------------------------------- model indirme

@Composable
fun ModelKarti(modifier: Modifier = Modifier) {
    val app = LocalContext.current.tini
    val m = app.modeller
    val ayar by app.ayarlar.ayar.collectAsStateWithLifecycle()
    PaketKarti(m, "İndir", modifier, hazir = "Tini'nin zihni ve sesi hazır.") {
        if (m.konusabilir()) {
            val iyilesecek = ayar.zihin != Zihinler.HAFIF && m.zihinYolu()?.name.orEmpty().startsWith("Qwen")
            Text(if (iyilesecek) "Yeni zihnim hazır, inmeyi bekliyor." else "Seçtiğin zihin inmeyi bekliyor.", fontWeight = FontWeight.SemiBold)
            Text(if (iyilesecek) "Türkçem çok daha iyi olacak. İnene kadar eskisiyle konuşurum." else "İnene kadar şimdikiyle konuşurum.", fontSize = 15.sp)
        } else {
            Text("Tini'nin zihni, kulağı ve sesi telefona bir kez iner. Sonrasında internetsiz de konuşur.", fontSize = 15.sp)
        }
    }
}

/** Bir paketi indirten kart: boyunu söyler, mobil veride ayrıca sorar, inerken ne kadar kaldığını gösterir. */
@Composable
fun PaketKarti(
    paket: Paket, dugme: String, modifier: Modifier = Modifier, /** İndikten sonra yazan. */ hazir: String = "", vazgec: (() -> Unit)? = null, /** İnmeden önce yazan. */ aciklama: @Composable () -> Unit,
) {
    val hal by paket.hal.collectAsStateWithLifecycle()
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (val h = hal) {
                ModelHali.Hazir -> Text(hazir, fontWeight = FontWeight.SemiBold)
                ModelHali.Denetleniyor -> {
                    Text("Dosyalar denetleniyor…", fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                is ModelHali.Iniyor -> {
                    Text(h.bekleme.ifEmpty { "İniyor: yüzde ${(h.oran * 100).toInt()}" }, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator({ h.oran }, Modifier.fillMaxWidth())
                    Text("${ModelDeposu.gb(h.inen)} / ${ModelDeposu.gb(h.toplam)}. Uygulamadan çıkabilirsin, indirme sürer.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (h.bekleme == Paket.WIFI_BEKLIYOR) TextButton({ paket.mobilVeriyle() }) { Text("Mobil veriyle indir (${ModelDeposu.gb(paket.inecek)})") }
                    OutlinedButton({ paket.iptal() }) { Text("İndirmeyi durdur") }
                }
                ModelHali.Yok, is ModelHali.Hata -> {
                    val boy = ModelDeposu.gb(paket.inecek)
                    var kotaliSoruluyor by remember { mutableStateOf(false) }
                    if (h is ModelHali.Hata) Text(h.metin, color = MaterialTheme.colorScheme.error)
                    aciklama()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button({ if (paket.kotali()) kotaliSoruluyor = true else paket.indir() }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text("$dugme ($boy)", fontWeight = FontWeight.Bold) }
                        if (vazgec != null) TextButton(vazgec, Modifier.padding(start = 8.dp)) { Text("Vazgeç") }
                    }
                    if (kotaliSoruluyor) {
                        AlertDialog(
                            onDismissRequest = { kotaliSoruluyor = false },
                            title = { Text("Mobil veriyle insin mi?") },
                            text = { Text("Şu an Wi-Fi'de değilsin. İndirme internet paketinden $boy harcar.") },
                            confirmButton = { TextButton({ kotaliSoruluyor = false; paket.indir() }) { Text("Wi-Fi'yi bekle") } },
                            dismissButton = { TextButton({ kotaliSoruluyor = false; paket.indir(kotaliDa = true) }) { Text("Mobil veriyle indir") } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZihinSecimi() {
    val app = LocalContext.current.tini
    val ayar by app.ayarlar.ayar.collectAsStateWithLifecycle()
    Column(Modifier.selectableGroup()) {
        for (z in Zihinler.entries) {
            Row(
                Modifier.fillMaxWidth().selectable(ayar.zihin == z, role = Role.RadioButton) {
                    if (ayar.zihin != z) {
                        app.sohbet.dur()
                        app.modeller.iptal()
                        app.ayarlar.degistir { it.copy(zihin = z) }
                        app.modeller.basla()
                        app.zihniBirak()
                    }
                }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(ayar.zihin == z, null, Modifier.padding(end = 12.dp))
                Column {
                    Text("${z.ad} (${ModelDeposu.gb(z.dosya.boy)})", fontWeight = FontWeight.SemiBold)
                    Text(
                        z.aciklama + if (app.modeller.toplamBellek < z.rahatBellek) " Bu telefonda belleğe zor sığar, yavaş olabilir." else "",
                        fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- kurulum

@Composable
fun KurulumEkrani(izinler: Izinler) {
    val c = LocalContext.current
    val ayar by c.tini.ayarlar.ayar.collectAsStateWithLifecycle()
    val hal by c.tini.modeller.hal.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 20.dp)) {
        CanliTini(Durum(), Modifier.fillMaxWidth().height(170.dp)) { }
        Text("Merhaba, ben Tini.", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 10.dp).semantics { heading() })
        Text("Telefonunun içinde yaşarım. Konuştukların telefondan çıkmaz; yalnızca hava, kur, arama ve bilgi soruları için internete bakarım.", Modifier.padding(top = 6.dp), fontSize = 17.sp, lineHeight = 25.sp)

        Baslik("Sana ne diyeyim?")
        IsimAlani(ayar.isim)

        Baslik("Hangi zihnimle geleyim?")
        ZihinSecimi()
        ModelKarti(Modifier.padding(top = 10.dp))

        Baslik("İzinlerim")
        IzinKartlari(izinler, rehber = false)

        Button(
            {
                c.tini.ayarlar.degistir { it.copy(kurulduMu = true) }
                if (izinler.ustte) ekrandaGez(c, true)
            },
            Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 24.dp).heightIn(min = 56.dp), enabled = hal == ModelHali.Hazir, shape = RoundedCornerShape(16.dp),
        ) { Text(if (hal == ModelHali.Hazir) "Başla" else "İndirme bitince başlarız", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun Baslik(ad: String) =
    Text(ad, Modifier.padding(top = 26.dp, bottom = 6.dp).semantics { heading() }, fontSize = 20.sp, fontWeight = FontWeight.Bold)

@Composable
private fun IsimAlani(isim: String) {
    val app = LocalContext.current.tini
    var v by rememberSaveable { mutableStateOf(isim) }
    OutlinedTextField(
        v, { v = it.take(40); app.ayarlar.degistir { a -> a.copy(isim = v.trim()) } }, Modifier.fillMaxWidth(), label = { Text("Adın") }, singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
    )
}

@Composable
private fun IzinKartlari(izinler: Izinler, rehber: Boolean) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    val c = LocalContext.current
    val mikrofon = izinIsteyici(Manifest.permission.RECORD_AUDIO)
    IzinKarti("Mikrofon", "Seninle sesli konuşmak için. Yalnızca bana dokununca dinlerim.", izinler.mikrofon, mikrofon)
    IzinKarti("Ekranda gezme", "Diğer uygulamaların üstünde dolaşmak için.", izinler.ustte) { ekrandaGez(c, true) }
    if (!izinler.ustte && Build.VERSION.SDK_INT >= 33) {
        Text(
            "Açılan sayfada düğme griyse: aşağıdan uygulama bilgisini aç, sağ üstteki üç noktaya dokun, \"Kısıtlanmış ayarlara izin ver\"i seç ve yeniden dene.",
            fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton({ uygulamaBilgisi(c) }) { Text("Uygulama bilgisini aç") }
    }
    if (Build.VERSION.SDK_INT >= 33) {
        IzinKarti("Bildirim", "Hatırlatıcılarını duyurmak ve beni bildirimden gizleyip kapatabilmen için.", izinler.bildirim, izinIsteyici(Manifest.permission.POST_NOTIFICATIONS))
    }
    if (rehber) IzinKarti("Rehber", "\"Annemi ara\" ya da \"Anneme mesaj at\" dediğinde numarayı bulmak için. Aramayı ve göndermeyi sen yaparsın.", izinler.rehber, izinIsteyici(Manifest.permission.READ_CONTACTS))
}

@Composable
private fun IzinKarti(ad: String, neden: String, verildi: Boolean, iste: () -> Unit) =
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(ad, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text(neden, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (verildi) Text("Verildi", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) else Button(iste) { Text("İzin ver") }
        }
    }

// ---------------------------------------------------------------- ayarlar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AyarEkrani(izinler: Izinler, geri: () -> Unit) {
    val c = LocalContext.current
    val app = c.tini
    val ayar by app.ayarlar.ayar.collectAsStateWithLifecycle()
    val hal by app.modeller.hal.collectAsStateWithLifecycle()
    val durum by app.sohbet.durum.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Ayarlar", Modifier.weight(1f).semantics { heading() }, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            TextButton(geri) { Text("Sohbete dön", fontWeight = FontWeight.SemiBold) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Baslik("Ekrandaki Tini")
            Anahtar("Ekranda gezsin", "Dokun: konuş. Sürükle: taşı. Basılı tut: menü.", ayar.ekranda && izinler.ustte) { ekrandaGez(c, it) }
            Anahtar("Dolaşsın", "Kapalıyken bıraktığın yerde durur.", ayar.dolas) { v -> app.ayarlar.degistir { it.copy(dolas = v) } }
            Text("Boyu", Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (b in Boy.entries) FilterChip(ayar.boy == b, { app.ayarlar.degistir { it.copy(boy = b) } }, { Text(b.ad, fontSize = 15.sp) })
            }

            var pencere by remember { mutableStateOf("Dersler, sınavlar, randevular ve hatırlatıcılar ana ekranında dursun.") }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Bugün ne var", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text(pencere, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton({ if (!BugunPenceresi.ekle(c)) pencere = "Ana ekranda boş bir yere basılı tut, \"Widget'lar\"dan Tini AI'yı seç." }) { Text("Ekle") }
            }

            Baslik("Sesi")
            Text(if (durum.hal == Hal.UYAN) durum.balon.ifEmpty { "Hazırlanıyor…" } else "Birine dokun, o sesle konuşayım.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            for (g in SESLER.chunked(5)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (s in g) {
                        FilterChip(ayar.ses == s.no, { app.ayarlar.degistir { it.copy(ses = s.no) }; if (hal == ModelHali.Hazir) app.sohbet.sesDene() }, { Text(s.ad, fontSize = 15.sp) })
                    }
                }
            }
            var hiz by remember { mutableFloatStateOf(ayar.hiz) }
            Text("Konuşma hızı: ${"%.2f".format(TR, hiz)}", Modifier.padding(top = 10.dp), fontWeight = FontWeight.SemiBold)
            Slider(
                hiz, { hiz = it }, Modifier.semantics { contentDescription = "Konuşma hızı" },
                onValueChangeFinished = { app.ayarlar.degistir { it.copy(hiz = hiz) }; if (hal == ModelHali.Hazir) app.sohbet.sesDene() }, valueRange = .8f..1.4f, steps = 11,
            )
            Anahtar("Yazınca da sesli oku", "Yazılı sohbette cevapları sesimle okurum.", ayar.sesliOku) { v -> app.ayarlar.degistir { it.copy(sesliOku = v) } }

            Baslik("Sen")
            IsimAlani(ayar.isim)
            var sehir by remember(ayar.sehir) { mutableStateOf(ayar.sehir) }
            OutlinedTextField(
                sehir, { sehir = it.take(60) }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Şehrin", maxLines = 1) }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { app.ayarlar.degistir { it.copy(sehir = sehir.trim()) }; defaultKeyboardAction(ImeAction.Done) }),
                trailingIcon = if (sehir.trim() == ayar.sehir) null else ({ TextButton({ app.ayarlar.degistir { it.copy(sehir = sehir.trim()) } }) { Text("Kaydet") } }),
            )
            Anahtar("İnternete bakabilsin", "Hava durumu, döviz, arama ve bilgi soruları (Vikipedi) için. Kapalıyken hiçbir şey sormam.", ayar.internet) { v -> app.ayarlar.degistir { it.copy(internet = v) } }

            var yuklenen by remember { mutableIntStateOf(0) }
            androidx.compose.runtime.key(yuklenen) { Aklimdakiler() }
            YedekBolumu { yuklenen++ }

            Baslik("Zihni")
            ZihinSecimi()
            if (hal != ModelHali.Hazir) ModelKarti(Modifier.padding(top = 8.dp))
            DosyaSilme(hal)

            Baslik("Resimler")
            ResimParcasi(app.modeller.goz, "Gözlerim", "Gösterdiğin resme bakar, ne olduğunu söylerim.", "Gözleri indir", "Yeniden indirene kadar resimlere bakamam.")
            ResimParcasi(app.modeller.firca, "Fırçam", "“Uzayda bir kedi çiz” dediğinde çizerim.", "Fırçayı indir", "Yeniden indirene kadar resim çizemem. Çizdiklerim kalır.")

            Baslik("İzinler")
            IzinKartlari(izinler, rehber = true)
            Baslik("Sorun mu var?")
            SinamaBolumu()

            Baslik("Sürüm")
            GuncellemeBolumu()
            Text(
                "Zihin: ${if (ayar.zihin == Zihinler.HAFIF) "Qwen3.5" else "Gemma 4"} (llama.cpp). Kulak: Whisper. Ses: Supertonic 3 (sherpa-onnx). Fırça: SDXS-512 (stable-diffusion.cpp). Hava: Open-Meteo. Kur: Avrupa Merkez Bankası. Bilgi: Vikipedi.",
                Modifier.padding(top = 14.dp), fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Hatırlatıcılar, notlar ve "bunu unutma" denenler: görülür ve tek tek silinir. */
@Composable
private fun Aklimdakiler() {
    val app = LocalContext.current.tini
    val hatirlatmalar by app.hatirlaticilar.liste.collectAsStateWithLifecycle()
    var notlar by remember { mutableStateOf(app.notlar.oku()) }
    var hafiza by remember { mutableStateOf(app.hafiza.oku()) }
    var alinacak by remember { mutableStateOf(app.liste.oku()) }
    var isler by remember { mutableStateOf(app.okul.isler()) }
    var program by remember { mutableStateOf(app.okul.program()) }
    var ders by remember { mutableStateOf(app.okul.saatYazisi()) }
    var puanlar by remember { mutableStateOf(app.karne.hepsi()) }
    var kartlar by remember { mutableStateOf(app.kartlar.oku()) }
    var gunluk by remember { mutableStateOf(app.gunluk.ozetler()) }
    val bugun = java.time.LocalDate.now()
    Baslik("Aklımdakiler")
    if (hatirlatmalar.isEmpty() && isler.isEmpty() && program.isEmpty() && ders == null && notlar.isEmpty() && hafiza.isEmpty() && alinacak.isEmpty() && puanlar.isEmpty() && gunluk.isEmpty() && kartlar.isEmpty()) {
        Text(
            "Henüz bir şey yok. \"Yarın dokuzda ilacımı hatırlat\", \"Not al: süt alınacak\" \"Şunu unutma: kahveyi şekersiz severim\" ya da \"Cuma matematik sınavım var\" diyebilirsin.",
            lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    for (h in hatirlatmalar) AkilSatiri(h.metin, h.neZaman(bugun)) { app.hatirlaticilar.sil(h.no) }
    for (i in isler) AkilSatiri(i.ad, app.okul.neZaman(i)) { app.okul.sil(i); isler = app.okul.isler() }
    ders?.let { AkilSatiri(it, "Ders saatleri") { app.okul.saatleriSil(); ders = null } }
    for ((g, l) in program) AkilSatiri(l.joinToString(), "${g.getDisplayName(java.time.format.TextStyle.FULL, TR)} dersleri") { app.okul.gunuSil(g); program = app.okul.program() }
    for (p in puanlar.takeLast(40)) AkilSatiri("${p.ders} ${p.puan}", "Sınav notu, ${Zaman.gunAdi(p.gun, bugun)}") { app.karne.sil(p); puanlar = app.karne.hepsi() }
    for (k in kartlar) AkilSatiri(k, "Ezber kartı") { app.kartlar.yaz(kartlar - k); kartlar = app.kartlar.oku() }
    for ((tur, ad, ozet) in gunluk) AkilSatiri(ozet, ad) { app.gunluk.sil(tur); gunluk = app.gunluk.ozetler() }
    alinacak.forEachIndexed { i, n -> AkilSatiri(n, "Alışveriş listesi") { app.liste.yaz(alinacak.filterIndexed { k, _ -> k != i }); alinacak = app.liste.oku() } }
    notlar.forEachIndexed { i, n -> AkilSatiri(n, "Not") { app.notlar.yaz(notlar.filterIndexed { k, _ -> k != i }); notlar = app.notlar.oku() } }
    hafiza.forEachIndexed { i, n -> AkilSatiri(n, "Aklımda") { app.hafiza.yaz(hafiza.filterIndexed { k, _ -> k != i }); hafiza = app.hafiza.oku() } }
}

/** Notları, hatırlatıcıları, ayarları ve sohbeti kullanıcının seçtiği dosyaya yazar, oradan geri alır. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YedekBolumu(yuklendi: () -> Unit) {
    val app = LocalContext.current.tini
    val kapsam = rememberCoroutineScope()
    var bilgi by remember { mutableStateOf("") }
    val yazan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { yer -> if (yer != null) kapsam.launch { bilgi = withContext(Dispatchers.IO) { app.yedekAl(yer) } } }
    val okuyan = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { yer ->
        if (yer != null) kapsam.launch { bilgi = withContext(Dispatchers.IO) { app.yedekYukle(yer) }; yuklendi() }
    }
    fun ac(f: () -> Unit) = try { f() } catch (e: android.content.ActivityNotFoundException) { bilgi = "Telefonunda dosya seçtiren bir uygulama bulamadım." }
    Baslik("Yedek")
    Text(
        "Telefon değiştirirken notların, listen, hatırlatıcıların, derslerin, ayarların ve sohbetin tek dosyada gelir; resimler gelmez. Dosya şifresizdir, güvendiğin bir yere koy.",
        lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton({ ac { yazan.launch("tini-yedek-${java.time.LocalDate.now()}.json") } }) { Text("Yedek al") }
        OutlinedButton({ ac { okuyan.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) } }) { Text("Yedekten geri yükle") }
    }
    if (bilgi.isNotEmpty()) Text(bilgi, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun AkilSatiri(metin: String, tur: String, sil: () -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f).padding(end = 12.dp)) {
        Text(metin, fontSize = 17.sp)
        Text(tur, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    TextButton(sil, Modifier.semantics { contentDescription = "Sil: $metin" }) { Text("Sil", color = MaterialTheme.colorScheme.error) }
}

/** Zihni, gözü, fırçayı, sesi, kulağı ve mikrofonu tek tek dener; raporu kullanıcı isterse paylaşır. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SinamaBolumu() {
    val c = LocalContext.current
    val app = c.tini
    val kapsam = rememberCoroutineScope()
    var rapor by rememberSaveable { mutableStateOf("") }
    var suruyor by remember { mutableStateOf(false) }
    Text("Kendimi baştan sona denerim ve neyin çalışmadığını söylerim. Bir iki dakika sürer.", lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            {
                suruyor = true
                rapor = ""
                app.sohbet.dur()
                kapsam.launch {
                    try {
                        withContext(Dispatchers.IO) { app.sinama().calistir { satir -> kapsam.launch { rapor += (if (rapor.isEmpty()) "" else "\n") + satir } } }
                    } finally {
                        suruyor = false
                    }
                }
            },
            enabled = !suruyor,
        ) { Text(if (suruyor) "Sınanıyor…" else "Tini'yi sına") }
        if (rapor.isNotEmpty() && !suruyor) {
            OutlinedButton({
                val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, rapor)
                c.startActivity(Intent.createChooser(i, "Raporu paylaş"))
            }) { Text("Raporu paylaş") }
        }
    }
    if (rapor.isNotEmpty()) {
        SelectionContainer {
            Text(
                rapor, Modifier.fillMaxWidth().padding(top = 10.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp)).padding(14.dp),
                fontSize = 14.sp, lineHeight = 21.sp,
            )
        }
    }
}

@Composable
private fun GuncellemeBolumu() {
    val c = LocalContext.current
    val kapsam = rememberCoroutineScope()
    var yazi by remember { mutableStateOf("Tini AI ${BuildConfig.VERSION_NAME}") }
    var adres by remember { mutableStateOf("") }
    Text(yazi)
    if (adres.isEmpty()) {
        OutlinedButton({
            kapsam.launch {
                yazi = "Bakıyorum…"
                yazi = try {
                    val (kod, ad, a) = withContext(Dispatchers.IO) { Internet().sonSurum() }
                    if (kod > BuildConfig.VERSION_CODE && a.startsWith("https://github.com/")) { adres = a; "Yeni sürüm var: $ad. Sende ${BuildConfig.VERSION_NAME} yüklü." } else "Tini AI ${BuildConfig.VERSION_NAME}. En yenisi sende."
                } catch (e: java.io.IOException) {
                    "Tini AI ${BuildConfig.VERSION_NAME}. Bakamadım, internet var mı?"
                } catch (e: RuntimeException) {
                    "Tini AI ${BuildConfig.VERSION_NAME}. Sürüm bilgisi okunamadı."
                }
            }
        }, Modifier.padding(top = 6.dp)) { Text("Güncelleme var mı bak") }
    } else {
        Button({ AndroidTelefon(c).adresAc(adres) }, Modifier.padding(top = 6.dp)) { Text("Yeni sürümü indir") }
    }
}

@Composable
private fun DosyaSilme(hal: ModelHali) {
    val app = LocalContext.current.tini
    var soruluyor by remember { mutableStateOf(false) }
    var digeri by remember(hal) { mutableStateOf(app.modeller.digerZihinBoyu()) }
    if (digeri > 0) OutlinedButton({ app.modeller.digerZihniSil(); digeri = 0 }, Modifier.padding(top = 8.dp)) { Text("Kullanılmayan zihni sil (${ModelDeposu.gb(digeri)})") }
    if (hal == ModelHali.Hazir) TextButton({ soruluyor = true }) { Text("İnen dosyaların hepsini sil", color = MaterialTheme.colorScheme.error) }
    if (soruluyor) {
        AlertDialog(
            onDismissRequest = { soruluyor = false },
            title = { Text("Hepsi silinsin mi?") },
            text = { Text("Tini'nin zihni, sesi, gözleri ve fırçası silinir; yeniden indirene kadar konuşamaz. Sohbetin ve ayarların kalır.") },
            confirmButton = {
                TextButton({ soruluyor = false; app.sohbet.dur(); app.zihniBirak(); app.ses.birak(); app.modeller.sil() }) { Text("Sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ soruluyor = false }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun ColumnScope.Anahtar(ad: String, aciklama: String, acik: Boolean, degis: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth().toggleable(acik, role = Role.Switch, onValueChange = degis).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(ad, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            Text(aciklama, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(acik, null)
    }
