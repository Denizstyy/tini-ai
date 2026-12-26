"""tini-kur.sh, kaynak dosyalarla aynı olmalı. Değilse: ./paketle.sh"""
import base64
import io
import tarfile
import unittest
from pathlib import Path

KOK = Path(__file__).resolve().parent.parent


class Paket(unittest.TestCase):
    def test_kurulum_dosyasi_kaynakla_ayni(self):
        bas, isaret, paket = (KOK / "tini-kur.sh").read_bytes().partition(b"\n__DOSYALAR__\n")
        self.assertEqual(bas + isaret, (KOK / "kur-sablon.sh").read_bytes())
        with tarfile.open(fileobj=io.BytesIO(base64.b64decode(paket))) as t:
            dosyalar = [u for u in t if u.isfile()]
            self.assertIn("izinler.py", [u.name for u in dosyalar])
            for u in dosyalar:
                with self.subTest(u.name):
                    self.assertTrue(t.extractfile(u).read() == (KOK / u.name).read_bytes(), "değişmiş, ./paketle.sh çalıştır")


if __name__ == "__main__":
    unittest.main()
