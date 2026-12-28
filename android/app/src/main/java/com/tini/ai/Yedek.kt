package com.tini.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/** Yedek dosyası okunamadı. */
class YedekHatasi(metin: String) : Exception(metin)

/**
 * Tini'nin bildikleri tek dosyada: kullanıcı nereye koyacağını kendi seçer, kendiliğinden hiçbir yere gitmez.
 * Resimler ve inen modeller dosyaya girmez. Geri yükleme eklemekle yetinir: telefondaki hiçbir şey silinmez.
 */
class Yedek(
    private val ayarlar: AyarDeposu, private val notlar: Notlar, private val hafiza: Notlar, private val liste: Notlar,
    private val hatirlaticilar: Hatirlaticilar, private val sohbet: Sohbet, private val dersler: Notlar, private val takvim: Notlar, private val puanlar: Notlar, private val kayitlar: Notlar,
    private val kartlar: Notlar, private val arsiv: SohbetArsivi, private val yanlislar: Notlar,
) {
    fun al(): String {
        val a = ayarlar.simdi
        return buildJsonObject {
            put("tini", SURUM)
            put("ayarlar", buildJsonObject {
                put("isim", a.isim); put("sehir", a.sehir); put("ses", a.ses); put("hiz", a.hiz); put("boy", a.boy.name)
                put("dolas", a.dolas); put("sesliOku", a.sesliOku); put("internet", a.internet)
            })
            put("notlar", dizi(notlar.oku())); put("hafiza", dizi(hafiza.oku())); put("liste", dizi(liste.oku()))
            put("dersler", dizi(dersler.oku())); put("takvim", dizi(takvim.oku())); put("karne", dizi(puanlar.oku())); put("gunluk", dizi(kayitlar.oku())); put("kartlar", dizi(kartlar.oku())); put("yanlislar", dizi(yanlislar.oku()))
            put("hatirlaticilar", JsonArray(hatirlaticilar.hepsi().map { h -> buildJsonObject { put("zaman", h.zaman.toString()); put("metin", h.metin); put("gunler", gunYazisi(h.tekrar)); put("her", h.her) } }))
            put("sohbet", yazisma(sohbet.mesajlar.value.filterNot { it.hata }))
            put("arsiv", JsonArray(arsiv.liste.value.map { e -> buildJsonObject { put("no", e.no); put("sohbet", yazisma(arsiv.oku(e.no))) } }))
        }.toString()
    }

    private fun yazisma(l: List<Mesaj>) = JsonArray(l.map { m -> buildJsonObject { put("ben", m.ben); put("metin", m.metin) } })
    private fun mesajlar(o: JsonObject, ad: String) = o.dizi(ad).mapNotNull { it as? JsonObject }.mapNotNull { m -> m.yazi("metin")?.let { Mesaj(m.yazi("ben") == "true", it) } }

    /** Yedektekileri ekler; ne geldiğini söyleyen cümleyi döner. Dosya baştan sona okunamazsa hiçbir şeye dokunmaz. */
    fun yukle(metin: String, simdi: LocalDateTime = LocalDateTime.now()): String {
        val o = try { Json.parseToJsonElement(metin) as? JsonObject } catch (e: IllegalArgumentException) { null }
        val surum = o?.sayi("tini") ?: throw YedekHatasi("Bu dosya bir Tini yedeği değil.")
        if (surum > SURUM) throw YedekHatasi("Bu yedek daha yeni bir Tini'den. Önce Tini'yi güncelle.")
        val hatirlatmalar = o.dizi("hatirlaticilar").mapNotNull { it as? JsonObject }.mapNotNull { h ->
            val zaman = try { LocalDateTime.parse(h.yazi("zaman").orEmpty()) } catch (e: DateTimeParseException) { return@mapNotNull null }
            val h2 = Hatirlatma(0, zaman, h.yazi("metin").orEmpty().ifBlank { "Hatırlatma" }, gunler(h.yazi("gunler")), h.yazi("her").orEmpty())
            if (zaman > simdi) h2 else h2.sonraki(simdi)
        }
        val mesajlar = mesajlar(o, "sohbet")

        (o["ayarlar"] as? JsonObject)?.let { v ->
            ayarlar.degistir { a ->
                a.copy(
                    isim = v.yazi("isim")?.take(40)?.ifBlank { null } ?: a.isim, sehir = v.yazi("sehir")?.take(60)?.ifBlank { null } ?: a.sehir,
                    ses = v.sayi("ses")?.takeIf { it in SESLER.indices } ?: a.ses, hiz = (v["hiz"] as? JsonPrimitive)?.floatOrNull?.takeIf { it in .8f..1.4f } ?: a.hiz,
                    boy = Boy.entries.find { it.name == v.yazi("boy") } ?: a.boy, dolas = v.evet("dolas") ?: a.dolas, sesliOku = v.evet("sesliOku") ?: a.sesliOku, internet = v.evet("internet") ?: a.internet,
                )
            }
        }
        val gelenNot = ekle(notlar, o.sozler("notlar"), 1_000)
        val gelenBilgi = ekle(hafiza, o.sozler("hafiza").map { it.take(160) }, Eller.EN_COK_HAFIZA)
        val gelenListe = ekle(liste, o.sozler("liste").map { it.take(80) }, 100)
        val eldeki = dersler.oku()
        // Günün dersleri sıralıdır ve aynı ders iki kez olabilir: gün bütünüyle gelir ya da elde olduğu için hiç gelmez.
        val gunlukler = o.sozler("dersler").filter { d -> Regex("[1-7] .{1,40}|0 \\d{1,3}(?: \\d{2}:\\d{2}){1,16}").matches(d) && eldeki.none { it.firstOrNull() == d[0] } }.take(200)
        if (gunlukler.isNotEmpty()) dersler.yaz(eldeki + gunlukler)
        val gelenDers = gunlukler.count { it[0] != '0' }
        val gelenIs = ekle(takvim, o.sozler("takvim").filter { Regex("\\d{4}-\\d{2}-\\d{2}(?:T\\d{2}:\\d{2})? .{1,100}").matches(it) }, 200)
        val gelenPuan = ekle(puanlar, o.sozler("karne").filter { Karne.SATIR.matches(it) }, 300)
        val gelenGunluk = o.sozler("gunluk").filter { Gunluk.SATIR.matches(it) }.let { g -> if (kayitlar.oku().isNotEmpty()) 0 else { kayitlar.yaz(Gunluk.buda(g)); g.size } }
        val gelenKart = ekle(kartlar, o.sozler("kartlar").filter { " = " in it }.map { it.take(310) }, 300)
        val gelenYanlis = ekle(yanlislar, o.sozler("yanlislar").filter { it.split(" | ").size == 3 }.map { it.take(400) }, 100)
        val gelenSohbet = arsiv.geriKoy(o.dizi("arsiv").mapNotNull { it as? JsonObject }.mapNotNull { e -> e.yazi("no")?.toLongOrNull()?.takeIf { it > 0 }?.let { it to mesajlar(e, "sohbet") } })
        val yeni = hatirlatmalar.filter { y -> hatirlaticilar.hepsi().none { it.copy(no = 0) == y } }.take(200)
        for (h in yeni) hatirlaticilar.ekle(h.zaman, h.metin, h.tekrar, h.her)
        val sohbetGeldi = mesajlar.isNotEmpty() && sohbet.geriYukle(mesajlar)
        val gelen = listOfNotNull(
            "$gelenNot not".takeIf { gelenNot > 0 }, "$gelenBilgi bilgi".takeIf { gelenBilgi > 0 }, "$gelenListe liste maddesi".takeIf { gelenListe > 0 },
            "$gelenDers ders".takeIf { gelenDers > 0 }, "$gelenIs sınav ya da ödev".takeIf { gelenIs > 0 }, "$gelenPuan sınav notu".takeIf { gelenPuan > 0 }, "$gelenKart ezber kartı".takeIf { gelenKart > 0 }, "$gelenYanlis bilemediğin soru".takeIf { gelenYanlis > 0 }, "$gelenSohbet eski sohbet".takeIf { gelenSohbet > 0 }, "$gelenGunluk harcama, okuma ve su kaydı".takeIf { gelenGunluk > 0 },
            "${yeni.size} hatırlatıcı".takeIf { yeni.isNotEmpty() }, "sohbetin".takeIf { sohbetGeldi },
        )
        val sonuc = if (gelen.isEmpty()) "Ayarların geri geldi, eklenecek başka bir şey yoktu." else "Geri geldi: ${gelen.joinToString()}. Ayarların da yüklendi."
        return sonuc + if (mesajlar.isNotEmpty() && !sohbetGeldi) " Açık bir sohbetin olduğu için eski sohbet eklenmedi." else ""
    }

    /** Olmayanları ekler, kaç tane eklediğini döner. */
    private fun ekle(yer: Notlar, gelen: List<String>, enCok: Int): Int {
        val once = yer.oku()
        val yeni = gelen.filter { it.isNotBlank() && it !in once }.distinct().take(maxOf(0, enCok - once.size))
        if (yeni.isNotEmpty()) yer.yaz(once + yeni)
        return yeni.size
    }

    private fun dizi(l: List<String>) = JsonArray(l.map { JsonPrimitive(it) })
    private fun JsonObject.dizi(ad: String): List<JsonElement> = (this[ad] as? JsonArray).orEmpty()
    private fun JsonObject.sozler(ad: String) = dizi(ad).mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
    private fun JsonObject.yazi(ad: String) = (this[ad] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.sayi(ad: String) = (this[ad] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.evet(ad: String) = (this[ad] as? JsonPrimitive)?.booleanOrNull

    companion object {
        private const val SURUM = 1
        /** Bundan büyük dosya yedek değildir. */
        const val EN_BUYUK = 5_000_000
    }
}
