package com.tini.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
