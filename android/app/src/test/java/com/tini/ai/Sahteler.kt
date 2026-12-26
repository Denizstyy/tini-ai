package com.tini.ai

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.view.View
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.allViews
import androidx.test.core.app.ApplicationProvider
import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.net.InetSocketAddress
import java.time.Duration

/** Sahte zihin: gelen istekleri saklar, sıradaki cevabı akıtır. */
class SahteSunucu(vararg cevaplar: String) : AutoCloseable {
    val gelen = java.util.Collections.synchronizedList(ArrayList<String>())
    private val sira = java.util.concurrent.LinkedBlockingQueue(cevaplar.toList())
    private val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/v1/chat/completions") { x ->
            gelen += x.requestBody.readBytes().decodeToString()
            val c = sira.poll() ?: "?"
            x.sendResponseHeaders(200, 0)
            x.responseBody.use { y ->
                for (p in c.chunked(7)) y.write("data: {\"choices\":[{\"delta\":{\"content\":${JsonPrimitive(p)}}}]}\n\n".toByteArray())
                y.write("data: [DONE]\n\n".toByteArray())
            }
        }
        start()
    }
    fun adres(goz: Boolean) = MotorAdresi("http://127.0.0.1:${s.address.port}", "x", "gemma", goz)
    override fun close() = s.stop(0)
}

/** Başka bir uygulamanın paylaştığı dosya. */
class Saglayici : ContentProvider() {
    override fun onCreate() = true
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor = ParcelFileDescriptor.open(File(uri.path!!), ParcelFileDescriptor.MODE_READ_ONLY)
    override fun getType(uri: Uri) = "image/*"
    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}

fun paylasilan(f: File): Uri {
    Robolectric.setupContentProvider(Saglayici::class.java, "baska.uygulama")
    return Uri.Builder().scheme("content").authority("baska.uygulama").path(f.path).build()
}

/** Ekran denemelerinin ortak parçası; görüntüler build/ekranlar'a yazılır. */
abstract class EkranDenemesi {
    protected val app get() = ApplicationProvider.getApplicationContext<TiniApp>()

    protected fun bekle(n: Int = 20) = repeat(n) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50)); Thread.sleep(10) }

    protected fun cek(v: View, ad: String, en: Int = 1080, boy: Int = 2340) {
        v.measure(View.MeasureSpec.makeMeasureSpec(en, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(boy, View.MeasureSpec.EXACTLY))
        v.layout(0, 0, en, boy)
        bekle(4)
        val b = Bitmap.createBitmap(en, boy, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(b))
        File(File("build/ekranlar").apply { mkdirs() }, "$ad.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Dosya inmiş gibi yapar: boyu doğru, içi boş. */
    protected fun inmis(vararg dosyalar: ModelDosyasi) = dosyalar.forEach { d ->
        java.io.RandomAccessFile(app.modeller.yol(d).apply { parentFile!!.mkdirs() }, "rw").use { it.setLength(d.boy) }
    }

    protected fun modeller() {
        inmis(*app.modeller.gerekenler().toTypedArray())
        app.modeller.basla()
        assertEquals(ModelHali.Hazir, app.modeller.hal.value)
    }

    private fun dugumler(kok: View): List<SemanticsNode> = kok.allViews.filterIsInstance<RootForTest>().flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true) }.toList()
    private fun yazilari(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() + n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    /** Ekranda görünen bütün yazılar ve simge adları. */
    protected fun yazilar(kok: View): String = dugumler(kok).flatMap(::yazilari).joinToString("\n")

    private fun dugme(kok: View, ad: String) = dugumler(kok).lastOrNull { n -> yazilari(n).any { ad in it } && SemanticsActions.OnClick in n.config } ?: throw AssertionError("\"$ad\" yok:\n${yazilar(kok)}")
    protected fun acikMi(kok: View, ad: String) = SemanticsProperties.Disabled !in dugme(kok, ad).config
    protected fun dokun(kok: View, ad: String) { dugme(kok, ad).config[SemanticsActions.OnClick].action!!(); bekle() }
}
