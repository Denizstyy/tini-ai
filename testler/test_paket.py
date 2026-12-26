"""tini-kur.sh: içindeki dosyalar kaynakla aynı mı, eksik var mı? Değilse ./paketle.sh çalıştır."""
import base64
import io
import tarfile
import unittest
from pathlib import Path

KOK = Path(__file__).resolve().parent.parent


class PaketTest(unittest.TestCase):
    def test_kurulum_dosyasi_guncel(self):
        sablon, paket = (KOK / "tini-kur.sh").read_bytes().split(b"\n__DOSYALAR__\n", 1)
        self.assertEqual(sablon + b"\n__DOSYALAR__\n", (KOK / "kur-sablon.sh").read_bytes())
        with tarfile.open(fileobj=io.BytesIO(base64.b64decode(paket))) as t:
            icindeki = {u.name: t.extractfile(u).read() for u in t if u.isfile()}
        for ad, veri in icindeki.items():
            self.assertEqual(veri, (KOK / ad).read_bytes(), ad)
        self.assertEqual({p.name for p in KOK.glob("*.py")} - set(icindeki), set())


if __name__ == "__main__":
    unittest.main()
