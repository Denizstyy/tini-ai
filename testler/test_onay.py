"""İzin penceresi: dosya yazarken içeriğin tamamı görünür."""
import os
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
import araclar

ICERIK = "\n".join(f"satır {i}" for i in range(500)) + "\nSON SATIR"


class OnayMetni(unittest.TestCase):
    def sor(self, icerik):
        sorulan = []
        sonuc = araclar.calistir("dosya_yaz", {"yol": "Belgeler/a.txt", "icerik": icerik},
                                 lambda metin, hep: sorulan.append(metin) or "hayir")
        self.assertIn("izin vermedi", sonuc)
        return sorulan[0]

    def test_uzun_icerik_kesilmez(self):
        self.assertTrue(self.sor(ICERIK).endswith("\n\n" + ICERIK))

    def test_icerigin_boyu_yazar(self):
        self.assertIn(f"Belgeler/a.txt\n{len(ICERIK)} karakter, 501 satır\n\n", self.sor(ICERIK))
        self.assertIn("\n0 karakter, 0 satır", self.sor(""))


@unittest.skipUnless(os.environ.get("DISPLAY"), "ekran yok (xvfb-run ile çalıştır)")
class MaskotPenceresi(unittest.TestCase):
    def ac(self, metin, hep=None):
        import maskot
        self.Gtk = maskot.Gtk
        p = maskot.onay_penceresi(metin, hep)
        self.addCleanup(p.destroy)
        p.show()
        while self.Gtk.events_pending():
            self.Gtk.main_iteration()
        return p

    def bul(self, p, tur):
        sonuc = [p] if isinstance(p, tur) else []
        for c in p.get_children() if isinstance(p, self.Gtk.Container) else ():
            sonuc += self.bul(c, tur)
        return sonuc

    def test_uzun_icerik_kaydirilir_ve_dugmeler_ekranda_kalir(self):
        p = self.ac("Bu dosyayı oluşturayım mı?\n\na.txt\n\n" + ICERIK, "~/Belgeler")
        yazi = self.bul(p, self.Gtk.TextView)[0].get_buffer()
        self.assertEqual(yazi.get_property("text"), "a.txt\n\n" + ICERIK)
        self.assertLess(p.get_allocated_height(), 600)
        self.assertGreater(self.bul(p, self.Gtk.ScrolledWindow)[0].get_allocated_height(), 150)
        self.assertEqual([b.get_label() for b in self.bul(p, self.Gtk.Button)], ["Hayır", "Evet, bir daha sorma", "Evet"])
        self.assertEqual(p.get_focus().get_label(), "Hayır")

    def test_hep_yoksa_dugmesi_de_yok(self):
        p = self.ac("Bu komutu çalıştırayım mı?\n\nrm a")
        self.assertEqual([b.get_label() for b in self.bul(p, self.Gtk.Button)], ["Hayır", "Evet"])


if __name__ == "__main__":
    unittest.main()
