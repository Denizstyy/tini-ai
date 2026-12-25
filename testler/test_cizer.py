"""cizer.py: indirme, çizme, durdurma. Yerel sunucu ve sahte çizim programıyla."""
import contextlib
import hashlib
import io
import os
import struct
import sys
import tempfile
import threading
import time
import unittest
import zipfile
import zlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
import cizer
import secimler

GB = cizer.GB


def png(**yazi):
    def parca(tur, veri):
        return struct.pack(">I", len(veri)) + tur + veri + struct.pack(">I", zlib.crc32(tur + veri))
    return (b"\x89PNG\r\n\x1a\n" + parca(b"IHDR", struct.pack(">IIBBBBB", 1, 1, 8, 2, 0, 0, 0))
            + b"".join(parca(b"tEXt", k.encode() + b"\0" + v.encode()) for k, v in yazi.items())
            + parca(b"IDAT", zlib.compress(b"\0\1\2\3")) + parca(b"IEND", b""))


SAHTE = r"""#!/bin/bash
[ "$1" = --list-devices ] && { echo "${SAHTE_KART:-CPU	Islemci}"; exit 0; }
echo "$*" >> cagri; echo $$ > pid; pwd > yer
while [ $# -gt 0 ]; do [ "$1" = -o ] && hedef="$2"; shift; done
printf '  |###  | 210/298 -   3.25GB/s\r'
for i in 1 2 3 4; do printf "  |==>  | $i/4 - 1.07s/it - ETA 00:01\r"; sleep ${SAHTE_SURE:-0.05}; done
[ -n "$SAHTE_HATA" ] && { echo "vk: out of memory"; exit 1; }
cp ornek.png "$hedef"
"""


class Depo(BaseHTTPRequestHandler):
    """Parçaları veren yerel sunucu. kes: klein.gguf ilk istekte bu kadar bayttan sonra kopar."""
    dosyalar, istekler, kes, bozuk = {}, [], 0, False

    def log_message(self, *_):
        pass

    def do_GET(self):
        veri, bas = self.dosyalar[self.path[1:]], 0
        aralik = self.headers.get("Range")
        Depo.istekler.append((self.path[1:], aralik))
        if Depo.bozuk:
            Depo.bozuk, veri = False, b"x" * len(veri)
        if aralik:
            bas = int(aralik[6:-1])
        self.send_response(206 if aralik else 200)
        self.send_header("Content-Length", str(len(veri) - bas))
        self.end_headers()
        if Depo.kes and self.path == "/klein.gguf":
            veri, Depo.kes = veri[:bas + Depo.kes], 0
        with contextlib.suppress(OSError):
            for i in range(bas, len(veri), 100_000):
                self.wfile.write(veri[i:i + 100_000])
                time.sleep(self.server.yavas)


class Temel(unittest.TestCase):
    def setUp(self):
        self.gecici = tempfile.TemporaryDirectory()
        self.addCleanup(self.gecici.cleanup)
        self.kok = Path(self.gecici.name)
        tampon = io.BytesIO()
        with zipfile.ZipFile(tampon, "w") as z:
            z.writestr("sd-cli", SAHTE)
        Depo.dosyalar = {"program.zip": tampon.getvalue(), "klein.gguf": os.urandom(3_000_000),
                         "yazi.gguf": os.urandom(1_000_000), "vae.safetensors": os.urandom(1000)}
        Depo.istekler, Depo.kes, Depo.bozuk = [], 0, False
        self.depo = ThreadingHTTPServer(("127.0.0.1", 0), Depo)
        self.depo.yavas = 0
        threading.Thread(target=self.depo.serve_forever, daemon=True).start()
        self.addCleanup(self.depo.server_close)
        self.addCleanup(self.depo.shutdown)
        for ad, yeni in (("PARCALAR", [{"ad": ad, "adres": f"http://127.0.0.1:{self.depo.server_port}/{ad}",
                                        "boy": len(v), "ozet": hashlib.sha256(v).hexdigest()}
                                       for ad, v in Depo.dosyalar.items()]), ("BEKLE", 0.05)):
            y = mock.patch.object(cizer, ad, yeni)
            y.start()
            self.addCleanup(y.stop)
        y = mock.patch.object(secimler, "DOSYA", self.kok / "secimler.json")
        y.start()
        self.addCleanup(y.stop)
        self.bosaltilan = []
        self.c = self.yeni()

    def yeni(self, kart=0, ana=16 * GB):
        c = cizer.Cizer(self.kok / "cizim", lambda: self.kok / "Resimler/Tini",
                        lambda: self.bosaltilan.append(1), (kart, ana))
        self.addCleanup(c.kapat)
        return c

    def bekle(self, kosul, sure=8):
        son = time.time() + sure
        while time.time() < son:
            if kosul():
                return
            time.sleep(0.02)
        self.fail("beklenen olmadı: " + str(self.c.durum()))

    def hazirla(self):
        self.c.indir()
        self.bekle(lambda: self.c.durum()["hal"] == "hazir")
        (self.kok / "cizim/ornek.png").write_bytes(png(parameters="gizli tarif", dgl="/home/ad/tini-ai"))


class Indirme(Temel):
    def test_iner_ve_hazir_olur(self):
        self.assertEqual(self.c.durum()["hal"], "yok")
        self.c.indir()
        self.bekle(lambda: self.c.durum()["hal"] == "hazir")
        self.assertTrue(os.access(self.kok / "cizim/program/sd-cli", os.X_OK))
        self.assertFalse((self.kok / "cizim/program.zip").exists())
        self.assertEqual(self.c.durum()["hata"], "")
        self.assertNotIn("cizim_inecek", secimler.oku())

    def test_kopunca_kaldigi_yerden_surer(self):
        Depo.kes = 1_000_000
        self.c.indir()
        self.bekle(lambda: self.c.durum()["hal"] == "hazir")
        self.assertTrue([a for _, a in Depo.istekler if a], "Range hiç istenmedi")

    def test_kapanip_acilinca_surer(self):
        self.depo.yavas = 0.05
        self.c.indir()
        self.bekle(lambda: self.c.durum()["yuzde"] > 20)
        self.assertTrue(secimler.oku()["cizim_inecek"])
        self.c.kapat()
        self.bekle(lambda: self.c.durum()["hal"] == "yok")
        self.assertTrue(secimler.oku()["cizim_inecek"])
        self.depo.yavas = 0
        self.c = self.yeni()
        self.c.basla()
        self.bekle(lambda: self.c.durum()["hal"] == "hazir")
        self.assertTrue([a for _, a in Depo.istekler if a])

    def test_bozuk_dosya_bastan_iner(self):
        Depo.bozuk = True
        self.c.indir()
        self.bekle(lambda: self.c.durum()["hal"] == "hazir")
        self.assertEqual([a for a, _ in Depo.istekler].count("program.zip"), 2)

    def test_hep_kopuksa_soyler(self):
        self.depo.shutdown()
        self.depo.server_close()
        self.c.indir()
        self.bekle(lambda: self.c.durum()["hata"])
        self.assertIn("bağlantı", self.c.durum()["hata"])
        self.assertEqual(self.c.durum()["hal"], "yok")

    def test_durdur_yarimlari_siler(self):
        self.depo.yavas = 0.05
        self.c.indir()
        self.bekle(lambda: self.c.durum()["yuzde"] > 20)
        self.c.durdur()
        self.bekle(lambda: self.c.durum()["hal"] == "yok")
        self.assertFalse((self.kok / "cizim").exists())
        self.assertNotIn("cizim_inecek", secimler.oku())

    def test_sil(self):
        self.hazirla()
        self.c.sil()
        self.assertEqual(self.c.durum()["hal"], "yok")
        self.assertFalse((self.kok / "cizim").exists())

    def test_eski_sistemde_engel_soyler(self):
        with mock.patch("platform.libc_ver", return_value=("glibc", "2.35")):
            self.assertIn("Linux", self.c.durum()["engel"])
            with self.assertRaisesRegex(ValueError, "Linux"):
                self.c.indir()
        self.assertEqual(self.c.durum()["engel"], "")

    def test_az_bellekte_engel_soyler(self):
        with self.assertRaisesRegex(ValueError, "bellek"):
            self.yeni(ana=4 * GB).indir()

    def test_yer_yoksa_soyler(self):
        with mock.patch("shutil.disk_usage", return_value=mock.Mock(free=10_000)):
            with self.assertRaisesRegex(ValueError, "Yer yetmiyor"):
                self.c.indir()


class Cizme(Temel):
    def setUp(self):
        super().setUp()
        self.hazirla()

    def olu(self):
        pid = int((self.kok / "cizim/pid").read_text())
        try:
            os.kill(pid, 0)
            return False
        except ProcessLookupError:
            return True

    def test_cizer_ve_ilerleme_bildirir(self):
        yuzdeler = []
        with mock.patch.dict(os.environ, SAHTE_SURE="0.7"):
            ad = self.c.ciz("a cat", yuzdeler.append)
        self.assertTrue(cizer.resim_adi_mi(ad))
        self.assertTrue((self.kok / "Resimler/Tini" / ad).is_file())
        self.assertEqual(yuzdeler, sorted(yuzdeler))
        self.assertGreater(yuzdeler[-1], 25)
        self.assertLess(yuzdeler[-1], 100)
        self.assertEqual(self.bosaltilan, [1])
        self.assertFalse(self.c.mesgul)
        cagri = (self.kok / "cizim/cagri").read_text()
        self.assertIn("-p a cat ", cagri)
        self.assertIn("--backend cpu", cagri)
        self.assertIn("-W 512 -H 512", cagri)
        self.assertNotIn(str(self.kok), cagri)  # Tam yol resmin içine yazılabilir.

    def test_kart_varsa_kartta_cizer(self):
        self.c = self.yeni(kart=6 * GB)
        with mock.patch.dict(os.environ, SAHTE_KART="Vulkan0\tRTX 3050"):
            self.c.ciz("a cat", lambda y: None)
        cagri = (self.kok / "cizim/cagri").read_text()
        self.assertIn("-W 768 -H 768", cagri)
        self.assertNotIn("--backend", cagri)

    def test_kart_surucusu_yoksa_islemcide_cizer(self):
        self.c = self.yeni(kart=6 * GB)
        self.c.ciz("a cat", lambda y: None)
        self.assertIn("-W 512 -H 512", (self.kok / "cizim/cagri").read_text())

    def test_iki_resim_ust_uste_yazilmaz(self):
        with mock.patch("time.strftime", return_value="2026-12-25 18.37.12"):
            a, b = self.c.ciz("a", lambda y: None), self.c.ciz("b", lambda y: None)
        self.assertNotEqual(a, b)
        self.assertTrue(cizer.resim_adi_mi(a) and cizer.resim_adi_mi(b))

    def test_haber_hata_verince_program_olur(self):
        def haber(_):
            if (self.kok / "cizim/pid").exists():
                raise BrokenPipeError
        with mock.patch.dict(os.environ, SAHTE_SURE="5"), self.assertRaises(BrokenPipeError):
            self.c.ciz("a cat", haber)
        self.assertTrue(self.olu())
        self.assertFalse(self.c.mesgul)
        self.assertEqual(list((self.kok / "Resimler").rglob("*.png")), [])

    def test_kapat_programi_oldurur(self):
        hata = []

        def ciz():
            try:
                self.c.ciz("a cat", lambda y: None)
            except ValueError as h:
                hata.append(str(h))
        with mock.patch.dict(os.environ, SAHTE_SURE="5"):
            t = threading.Thread(target=ciz)
            t.start()
            self.bekle(lambda: (self.kok / "cizim/pid").exists())
            self.assertTrue(self.c.mesgul)
            with self.assertRaisesRegex(ValueError, "çiziyorum"):
                self.c.ciz("b", lambda y: None)
            with self.assertRaisesRegex(ValueError, "çiziyorum"):
                self.c.sil()
            self.c.kapat()
            t.join(3)
        self.assertFalse(t.is_alive())
        self.assertTrue(self.olu())
        self.assertTrue(hata)

    def test_pngden_tarif_silinir(self):
        ad = self.c.ciz("a cat", lambda y: None)
        veri = (self.kok / "Resimler/Tini" / ad).read_bytes()
        self.assertEqual(veri, png())

    def test_program_hata_verirse_neden(self):
        with mock.patch.dict(os.environ, SAHTE_HATA="1"), contextlib.redirect_stderr(io.StringIO()) as kayit:
            with self.assertRaisesRegex(ValueError, "çizemedim"):
                self.c.ciz("a cat", lambda y: None)
        self.assertIn("out of memory", kayit.getvalue())
        self.assertFalse(self.c.mesgul)

    def test_resim_adi(self):
        for ad in ("../a.png", "Tini 2026/1.png", "Tini .jpg", "Tini a.png", ""):
            self.assertFalse(cizer.resim_adi_mi(ad), ad)


if __name__ == "__main__":
    unittest.main()
