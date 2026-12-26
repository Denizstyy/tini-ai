package com.tini.ai

import android.content.ComponentName
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

class ResimHatasi(metin: String) : Exception(metin)

/**
 * Sohbetteki resimler: gösterilenler ve Tini'nin çizdikleri. Uygulamanın kendi klasöründe dururlar; sohbette
 * yalnızca adları yazar, sohbetten çıkan resim silinir.
 */
class Resimler(private val app: Context) {
    private val klasor = File(app.filesDir, "resimler")
    private val yetki = app.packageName + ".dosyalar"
    private val kameraDosyasi = File(app.cacheDir, "kamera/foto.jpg")
    private val sira = AtomicInteger()

    /** Resmin dosyası; silinmişse null. */
    fun yol(ad: String): File? = if (AD.matches(ad)) File(klasor, ad).takeIf { it.isFile } else null

    fun ac(ad: String): Bitmap? = yol(ad)?.let { BitmapFactory.decodeFile(it.path) }

    /** Zihnin bakacağı hâli; silinmiş ya da bozulmuşsa null. */
    fun oku(ad: String): ByteArray? {
        val f = yol(ad) ?: return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        return if (o.outWidth <= 0) null else try { f.readBytes() } catch (e: IOException) { null }
    }

    /** [oku]nun küçültülmüşü; aynı resimden hep aynı baytlar çıkar, yoksa motor resme baştan bakardı. */
    fun kucukOku(ad: String): ByteArray? {
        val b = ac(ad) ?: return null
        val enCok = maxOf(b.width, b.height)
        if (enCok <= KUCUK) return oku(ad)
        val o = KUCUK / enCok.toDouble()
        val k = Bitmap.createScaledBitmap(b, (b.width * o).toInt().coerceAtLeast(1), (b.height * o).toInt().coerceAtLeast(1), true)
        return ByteArrayOutputStream().also { k.compress(Bitmap.CompressFormat.JPEG, 88, it) }.toByteArray()
    }

    /** Hazır bir dosyayı klasöre taşır, yeni adını döner. */
    fun al(f: File): String {
        val ad = "${System.currentTimeMillis()}-${sira.incrementAndGet()}.${f.extension}"
        klasor.mkdirs()
        if (!f.renameTo(File(klasor, ad))) throw ResimHatasi("Resmi kaydedemedim. Telefonda yer kalmamış olabilir.")
        return ad
    }

    /** Fotoğraf uygulamasının yazacağı yer. */
    fun kameraYeri(): Uri = FileProvider.getUriForFile(app, yetki, kameraDosyasi.apply { parentFile!!.mkdirs() })

    /**
     * Seçilen, çekilen ya da başka uygulamadan gelen resmi alır: dik çevirir, en çok [EN_COK] piksele küçültür ve
     * yeniden JPEG yapar; konum gibi gizli bilgiler böylece silinir.
     */
    fun ekle(uri: Uri): String {
        val kameradan = uri == kameraYeri()
        // Tini'nin kendi dosyasını gösteren adres dışarıdan gelmiş olamaz.
        if (uri.scheme != ContentResolver.SCHEME_CONTENT || uri.authority == yetki && !kameradan) throw ResimHatasi(ACILMADI)
        val gecici = File(app.cacheDir, "resim-${sira.incrementAndGet()}.jpg")
        try {
            val b = if (Build.VERSION.SDK_INT >= 28) yeniAc(uri) else eskiAc(uri)
            gecici.outputStream().use { if (!b.compress(Bitmap.CompressFormat.JPEG, 88, it)) throw IOException("yazılamadı") }
            b.recycle()
            return al(gecici)
        } catch (e: IOException) {
            throw ResimHatasi(ACILMADI)
        } catch (e: RuntimeException) { // İzin yok, bozuk dosya
            throw ResimHatasi(ACILMADI)
        } catch (e: OutOfMemoryError) {
            throw ResimHatasi("Bu resim telefonun belleğine sığmadı. Daha küçük bir resim dener misin?")
        } finally {
            gecici.delete()
            if (kameradan) kameraDosyasi.delete()
        }
    }

    @RequiresApi(28)
    private fun yeniAc(uri: Uri): Bitmap = beyaza(
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(app.contentResolver, uri)) { d, bilgi, _ ->
            val (en, boy) = kucult(bilgi.size.width, bilgi.size.height)
            d.setTargetSize(en, boy)
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        },
        Matrix(),
    )

    /** Android 8: yönü ve küçültmeyi kendimiz yaparız. */
    private fun eskiAc(uri: Uri): Bitmap {
        fun <T> oku(f: (java.io.InputStream) -> T): T = (app.contentResolver.openInputStream(uri) ?: throw IOException("açılmadı")).use(f)
        val s = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        oku { BitmapFactory.decodeStream(it, null, s) }
        if (s.outWidth <= 0 || s.outHeight <= 0) throw IOException("resim değil")
        s.inSampleSize = 1
        while (maxOf(s.outWidth, s.outHeight) / (s.inSampleSize * 2) >= EN_COK) s.inSampleSize *= 2
        s.inJustDecodeBounds = false
        val b = oku { BitmapFactory.decodeStream(it, null, s) } ?: throw IOException("resim değil")
        val yon = try { oku { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) } } catch (e: IOException) { 1 }
        val (en, boy) = kucult(b.width, b.height)
        val m = Matrix().apply { postScale(en / b.width.toFloat(), boy / b.height.toFloat()) }
        if (yon in listOf(2, 4, 5, 7)) m.postScale(-1f, 1f) // Ayna görüntüsü
        m.postRotate(when (yon) { 3, 4 -> 180f; 5, 8 -> 270f; 6, 7 -> 90f; else -> 0f })
        return beyaza(b, m)
    }

    private fun kucult(en: Int, boy: Int): Pair<Int, Int> {
        val o = minOf(1.0, EN_COK / maxOf(en, boy).toDouble())
        return Math.round(en * o).toInt().coerceAtLeast(1) to Math.round(boy * o).toInt().coerceAtLeast(1)
    }

    /** [m] ile çevirip beyaz zemine çizer: JPEG'de saydamlık yoktur, siyah çıkardı. */
    private fun beyaza(b: Bitmap, m: Matrix): Bitmap {
        val yer = android.graphics.RectF(0f, 0f, b.width.toFloat(), b.height.toFloat()).also(m::mapRect)
        m.postTranslate(-yer.left, -yer.top)
        val s = Bitmap.createBitmap(Math.round(yer.width()), Math.round(yer.height()), Bitmap.Config.ARGB_8888)
        Canvas(s).apply { drawColor(Color.WHITE); drawBitmap(b, m, Paint(Paint.FILTER_BITMAP_FLAG)) }
        b.recycle()
        return s
    }

    fun sil(adlar: Set<String>) = adlar.forEach { yol(it)?.delete() }

    /**
     * [kalanlar] dışındaki her şeyi siler. Yalnız uygulama açılırken: sonrasında klasörde, çizilmiş ya da gönderilmiş
     * ama henüz sohbete yazılmamış resim bulunabilir.
     */
    fun temizle(kalanlar: Set<String>) {
        klasor.listFiles()?.forEach { if (it.name !in kalanlar) it.delete() }
    }

    /** Galeride "Tini" albümüne kopyalar. Android 9 ve öncesinde depolama izni gerekir. */
    fun galeriyeKaydet(ad: String): Boolean {
        val f = yol(ad) ?: return false
        val yeniAd = "Tini-$ad"
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val c = app.contentResolver
                val k = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, yeniAd)
                    put(MediaStore.MediaColumns.MIME_TYPE, tur(ad))
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Tini")
                }
                val u = c.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, k) ?: return false
                try {
                    (c.openOutputStream(u) ?: throw IOException("açılmadı")).use { cikis -> f.inputStream().use { it.copyTo(cikis) } }
                } catch (e: IOException) {
                    c.delete(u, null, null)
                    throw e
                }
            } else {
                @Suppress("DEPRECATION")
                val g = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Tini/$yeniAd")
                g.parentFile!!.mkdirs()
                f.copyTo(g, overwrite = true)
                MediaScannerConnection.scanFile(app, arrayOf(g.path), arrayOf(tur(ad)), null)
            }
            true
        } catch (e: IOException) {
            false
        } catch (e: RuntimeException) {
            false
        }
    }

    /** Paylaşma penceresi; resmi yalnızca seçilen uygulama okuyabilir. Tini kendi resmini almadığı için listede çıkmaz. */
    fun paylas(ad: String): Intent? {
        val u = FileProvider.getUriForFile(app, yetki, yol(ad) ?: return null)
        val i = Intent(Intent.ACTION_SEND).setType(tur(ad)).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        i.clipData = android.content.ClipData.newRawUri(null, u)
        return Intent.createChooser(i, null).putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(app, AnaEkran::class.java)))
    }

    private fun tur(ad: String) = if (ad.endsWith(".png")) "image/png" else "image/jpeg"

    companion object {
        const val EN_COK = 1024
        /** Gemma'nın resme ayırdığı yerin yarısı kadarını doldurur. */
        const val KUCUK = 672
        private const val ACILMADI = "Bu resmi açamadım. Başka bir resim dener misin?"
        private val AD = Regex("[0-9]+-[0-9a-z]+\\.(jpg|png)")
    }
}
