"""defter.py: yazılı ve sesli sohbetin ortak kaydı."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from defter import EN_COK, Defter


class DefterTest(unittest.TestCase):
    def setUp(self):
        d = tempfile.TemporaryDirectory()
        self.addCleanup(d.cleanup)
        self.yol = Path(d.name) / "sohbet.json"
        self.d = Defter(self.yol)

    def sozler(self, d=None):
        return [m["content"] for m in (d or self.d).oku()["mesajlar"]]

    def test_kapanip_acilinca_kalir(self):
        soru, cevap, _ = self.d.sor("Selam")
        self.d.cevapla(soru, cevap, "Selam!", {"ad": "Tini 1.png", "tarif": "a cat"})
        yeni = Defter(self.yol).oku()["mesajlar"]
        self.assertEqual(yeni, [{"no": soru, "role": "user", "content": "Selam"},
                                {"no": cevap, "role": "assistant", "content": "Selam!",
                                 "resim": {"ad": "Tini 1.png", "tarif": "a cat"}}])

    def test_dosyayi_yalniz_kullanici_okur(self):
        self.d.sor("gizli")
        self.assertEqual(self.yol.stat().st_mode & 0o777, 0o600)

    def test_geciken_cevap_kendi_sorusunun_altina_yazilir(self):
        bir, bir_cevap, _ = self.d.sor("bir")
        _, _, gecmis = self.d.sor("iki")
        self.assertEqual([m["content"] for m in gecmis], ["bir", "iki"])
        self.d.cevapla(bir, bir_cevap, "birin cevabı")
        self.assertEqual(self.sozler(), ["bir", "birin cevabı", "iki"])

    def test_silinen_sohbete_geciken_cevap_yazilmaz(self):
        soru, cevap, _ = self.d.sor("bir")
        self.assertEqual([m["content"] for m in self.d.sil()], ["bir"])
        self.d.cevapla(soru, cevap, "geç kaldım")
        self.assertEqual(self.sozler(), [])
        self.assertEqual(self.sozler(Defter(self.yol)), [])

    def test_bos_cevap_yazilmaz(self):
        soru, cevap, _ = self.d.sor("bir")
        self.d.cevapla(soru, cevap, " \n")
        self.assertEqual(self.sozler(), ["bir"])

    def test_degismediyse_liste_yeniden_verilmez(self):
        self.d.sor("bir")
        surum = self.d.oku()["surum"]
        self.assertEqual(self.d.oku(surum), {"surum": surum})
        self.d.sor("iki")
        self.assertEqual(len(self.d.oku(surum)["mesajlar"]), 2)
        self.assertIn("mesajlar", Defter(self.yol).oku(surum))  # Sunucu yeniden açıldı.

    def test_eski_mesajlar_birikmez(self):
        self.d.tasi([{"role": "user", "content": str(i)} for i in range(EN_COK + 5)])
        self.assertEqual((len(self.sozler()), self.sozler()[0]), (EN_COK, "5"))
        self.d.sor("son")
        self.assertEqual((len(self.sozler()), self.sozler()[-1]), (EN_COK, "son"))

    def test_tasinan_sohbet_basa_gelir_ve_ayiklanir(self):
        self.d.sor("sesle sorulan")
        g = "a" * 32 + ".jpg"
        self.d.tasi([{"role": "user", "content": "eski", "gorsel": g, "fazla": 1}, {"role": "system", "content": "x"}, 5,
                     {"role": "user", "content": 5}, {"role": "user", "content": "yol", "gorsel": "../gizli.jpg"},
                     {"role": "assistant", "content": "Çizdim", "resim": {"ad": "a.png", "tarif": "a cat"}},
                     {"role": "assistant", "content": "bozuk", "resim": {"ad": 5}}])
        liste = self.d.oku()["mesajlar"]
        self.assertEqual(len({m.pop("no") for m in liste}), 5)
        self.assertEqual(liste, [{"role": "user", "content": "eski", "gorsel": g}, {"role": "user", "content": "yol"},
                                 {"role": "assistant", "content": "Çizdim", "resim": {"ad": "a.png", "tarif": "a cat"}},
                                 {"role": "assistant", "content": "bozuk"}, {"role": "user", "content": "sesle sorulan"}])
        with self.assertRaises(ValueError):
            self.d.tasi("x")

    def test_bozuk_dosya_saklanip_bos_baslanir(self):
        for bozuk in ("{yarım", '{"a": 1}'):
            self.yol.write_text(bozuk, encoding="utf-8")
            d = Defter(self.yol)
            self.assertEqual(self.sozler(d), [])
            self.assertEqual(self.yol.with_suffix(".bozuk").read_text(encoding="utf-8"), bozuk)
            d.sor("yeni")
            self.assertEqual(json.loads(self.yol.read_text(encoding="utf-8"))[0]["content"], "yeni")

    def test_disk_doluyken_sohbet_surer(self):
        d = Defter(self.yol.parent / "yok" / "sohbet.json")  # Yazılamayan yer.
        d.sor("bir")
        self.assertEqual(self.sozler(d), ["bir"])


if __name__ == "__main__":
    unittest.main()
