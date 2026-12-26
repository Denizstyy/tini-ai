package com.tini.ai

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Çizim programını çalıştıran parça; program yerine küçük bir betikle. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class FircaTest {
    @get:Rule val gecici = TemporaryFolder()
    private val model get() = File(gecici.root, "firca.gguf")
    private val resim get() = File(gecici.root, "resim.png")
    private lateinit var program: File

    @Before fun kur() {
        model.writeText("x")
        program = File(gecici.root, "libtini-ciz.so").apply {
            writeText(
                """#!/bin/sh
tarif=${'$'}(cat)
echo ${'$'}${'$'} > "${gecici.root}/no"
echo "loading 0 10"; echo "loading 5 10"
case "${'$'}tarif" in
  *bozuk*) echo "HATA model: açılamadı" >&2; exit 1;;
  *bellek*) kill -9 ${'$'}${'$'};;
  *bos*) exit 0;;
  *yarim*) echo yarim > "${'$'}2"; echo "sampling 0 1"; exec sleep 30;;
esac
echo "preparing 1 1"; echo "sampling 0 1"; echo "sampling 1 1"; echo "vae_decode 0 1"
echo "${'$'}tarif|${'$'}1|${'$'}3|${'$'}4" > "${'$'}2"
""",
            )
            setExecutable(true)
        }
    }

    private fun firca() = Firca(gecici.root, program, 3)
    private fun hata(tarif: String, f: Firca = firca()): String {
        val h = runCatching { f.ciz(model, tarif, resim, 1, { true }) {} }.exceptionOrNull()
        assertTrue("$tarif: $h", h is FircaHatasi)
        assertFalse("yarım resim kalmaz", resim.exists())
        return h!!.message!!
    }

    @Test fun cizer_ve_ne_yaptigini_soyler() {
        val asama = ArrayList<String>()
        assertTrue(firca().ciz(model, "(orange cat:1.3), an orange cat", resim, 42, { true }) { asama += it })
        assertEquals("(orange cat:1.3), an orange cat|${model.path}|42|3", resim.readText().trim())
        assertEquals(listOf("Fırçamı hazırlıyorum…", "Çiziyorum…", "Boyuyorum…"), asama)
    }

    @Test fun olmayinca_nedenini_soyler() {
        assertTrue("Çizemedim" in hata("bozuk"))
        assertTrue("bellek" in hata("bellek"))
        assertTrue("dosya yazılmadıysa resim yok demektir", "Çizemedim" in hata("bos"))
        assertTrue("işlemci" in hata("kedi", Firca(gecici.root, File(gecici.root, "yok.so"), 3)))
        program.setExecutable(false)
        hata("kedi")
    }

    @Test(timeout = 20_000) fun susturulunca_hemen_birakir() {
        val bas = System.nanoTime()
        fun gecen() = (System.nanoTime() - bas) / 1_000_000
        assertFalse(firca().ciz(model, "yarim", resim, 1, { gecen() < 500 }) {})
        assertTrue("${gecen()} ms", gecen() < 2_000)
        assertFalse("yarım resim kalmaz", resim.exists())
        assertFalse("program durdu", File("/proc/" + File(gecici.root, "no").readText().trim()).exists())
    }

    @Test fun cok_uzun_surerse_birakir() {
        val h = runCatching { Firca(gecici.root, program, 3, enCokSaniye = 1).ciz(model, "yarim", resim, 1, { true }) {} }.exceptionOrNull()
        assertTrue("$h", h is FircaHatasi && "uzun" in h.message!!)
        assertFalse(resim.exists())
    }

    // --- ressam: tarifi zihne yazdırır, fırçaya çizdirir ---
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val resimler by lazy { Resimler(app) }
    private var bosBellek = 4_000_000_000L
    private val olan = ArrayList<String>()
    private fun ressam(s: SahteSunucu, model: File? = this.model) =
        TelefonRessami(Zihin({ _, _ -> olan += "zihin"; s.adres(false) }), firca(), resimler, { model }, { bosBellek }, { olan += "zihin kapandı" }, gecici.root)
    private fun tarif(konu: String, aciklama: String) = """{"main_subject":"$konu","english_description":"$aciklama"}"""
    /** Betiğin yazdığı: tarif|model|tohum|iş parçacığı */
    private fun cizilen(c: Cizilen) = resimler.yol(c.ad)!!.readText().trim().split('|')

    @Test fun ressam_tarifi_yazdirir_cizdirir_saklar() = SahteSunucu(tarif("orange cat", "An orange cat in space.")).use { s ->
        val asama = ArrayList<String>()
        val r = ressam(s)
        assertTrue(r.hazir)
        val c = r.ciz("Uzayda bir kedi çiz", null, { true }) { asama += it }!!
        assertEquals("An orange cat in space.", c.tarif)
        assertEquals("(orange cat:1.3), An orange cat in space.", cizilen(c)[0])
        assertTrue("$asama", asama.size == 4 && "düşünüyorum" in asama[0])
        assertEquals("bellek boldu, zihin açık kaldı", listOf("zihin"), olan)
        assertEquals("ortada dosya kalmaz", listOf("libtini-ciz.so", "firca.gguf", "no").sorted(), gecici.root.list()!!.sorted())
        assertFalse(ressam(s, null).hazir)
    }

    @Test fun degisiklikte_resim_ayni_kalir_yeniden_denince_baskasi_cikar() =
        SahteSunucu(tarif("cat", "A cat."), tarif("cat", "A cat with a hat."), tarif("dog", "A dog."), tarif("cat", "A blue cat.")).use { s ->
            val r = ressam(s)
            val ilk = r.ciz("kedi çiz", null, { true }) {}!!
            val sapka = r.ciz("şapka taksın", ilk.tarif, { true }) {}!!
            assertEquals("aynı tohum: yalnız istenen değişir", cizilen(ilk)[2], cizilen(sapka)[2])
            assertTrue("konu da söylenir", "Previous picture: cat. A cat." in s.gelen[1])
            val tekrar = r.ciz("beğenmedim, yeniden çiz", sapka.tarif, { true }) {}!!
            assertEquals("tarif aynı, zihne yeniden sorulmaz", cizilen(sapka)[0], cizilen(tekrar)[0])
            assertEquals(sapka.tarif, tekrar.tarif)
            assertNotEquals(cizilen(sapka)[2], cizilen(tekrar)[2])
            val kopek = r.ciz("köpek çiz", null, { true }) {}!!
            assertNotEquals(cizilen(tekrar)[2], cizilen(kopek)[2])
            // Uygulama yeniden açılmış gibi: eskisini hatırlamaz, zihne sorar.
            r.ciz("yeniden çiz ama mavi olsun", "A cat.", { true }) {}
            assertEquals(4, s.gelen.size)
            assertTrue("Previous picture: A cat." in s.gelen[3])
        }

    @Test fun zihin_konuyu_unutsa_da_kar_evin_ustune_yagar() = SahteSunucu(tarif("small red house", "A small red house by a lake."), tarif("snow", "Snow is falling."), tarif("night sky", "A dark night sky.")).use { s ->
        val r = ressam(s)
        val ev = r.ciz("göl kenarında kırmızı bir ev çiz", null, { true }) {}!!
        val kar = r.ciz("kar yağsın", ev.tarif, { true }) {}!!
        assertEquals("(small red house:1.3), A small red house by a lake. Snow is falling.", cizilen(kar)[0])
        assertEquals("aynı tohum", cizilen(ev)[2], cizilen(kar)[2])
        val gece = r.ciz("bir de gece olsun", kar.tarif, { true }) {}!!
        assertEquals("(small red house:1.3), A small red house by a lake. Snow is falling. A dark night sky.", cizilen(gece)[0])
    }

    @Test fun bellek_azsa_cizmeden_once_zihin_kapanir() = SahteSunucu(tarif("cat", "A cat.")).use { s ->
        bosBellek = 1_000_000_000L
        ressam(s).ciz("kedi çiz", null, { true }) {}
        assertEquals(listOf("zihin", "zihin kapandı"), olan)
    }

    @Test fun uygunsuz_tarif_cizilmez_susturulunca_firca_ele_alinmaz() = SahteSunucu(tarif("naked man", "A man."), tarif("cat", "A cat.")).use { s ->
        val h = runCatching { ressam(s).ciz("bir adam çiz", null, { true }) {} }.exceptionOrNull()
        assertTrue("$h", h is ZihinHatasi && "çizemem" in h.message!!)
        var n = 0
        assertEquals(null, ressam(s).ciz("kedi çiz", null, { n++ < 3 }) {})
        assertFalse("program hiç açılmadı", File(gecici.root, "no").exists())
    }

    @Test fun sinama_gozu_ve_fircayi_da_dener() = SahteSunucu("İyiyim.", "TİNİ 42", "İyiyim.", "Bir kedi.").use { s ->
        fun sina(goz: File?, firca: File?): List<String> {
            olan.clear()
            val l = ArrayList<String>()
            Sinama(app, { model }, { goz }, { firca }, { _, g -> olan += "motor ${g != null}"; s.adres(g != null) }, { olan += "bitti" }, { olan += "kapandı" }, firca(), { throw IllegalStateException("ses yok") }) { Ayar() }.calistir { l += it }
            return l
        }
        val l = sina(model, model)
        val goz = l.single { it.startsWith("Göz: ") }
        assertTrue(goz, "TİNİ 42\"" in goz && "yazan" !in goz && "OLMADI" !in goz && "image_url" in s.gelen[1])
        val f = l.single { it.startsWith("Fırça: ") }
        assertTrue(f, "sn'de çizdi" in f && "Boyuyorum" in f)
        assertEquals("çizerken motor bellekte kalmaz", listOf("motor false", "bitti", "motor true", "bitti", "kapandı"), olan)
        assertTrue("resim geride kalmaz", app.cacheDir.list()!!.none { "sinama" in it })
        val yanlis = sina(model, File(gecici.root, "yok")).single { it.startsWith("Göz: ") }
        assertTrue(yanlis, "Bir kedi." in yanlis && "yazan: TİNİ 42" in yanlis)
        assertTrue(sina(null, null).containsAll(listOf("Göz: inmemiş", "Fırça: inmemiş", "Bitti.")))
    }
}
