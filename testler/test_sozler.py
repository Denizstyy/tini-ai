"""Hatırlatıcı, sayaç, alarm, not ve "şunu unutma": sözden işe. Örneklerin çoğu Android'deki EllerTest'ten."""
import datetime
import json
import stat
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
import hatirlatici
import zaman
from notlar import Notlar
from sozler import Sozler

PERSEMBE = datetime.datetime(2026, 12, 24, 15, 5)


class Temel(unittest.TestCase):
    def setUp(self):
        k = tempfile.TemporaryDirectory()
        self.addCleanup(k.cleanup)
        self.k, self.simdi = Path(k.name), PERSEMBE
        self.h = hatirlatici.Hatirlaticilar(self.k / "h.json")
        self.n, self.b = Notlar(self.k / "n.json", 100, 500), Notlar(self.k / "b.json", 3, 160)
        self.s = Sozler(self.h, self.n, self.b, lambda: self.simdi)

    def der(self, soz, parca):
        c = self.s.yap(soz)
        self.assertIn(parca, c or "", f"{soz} -> {c}")

    def kurar(self, soz, an, metin, tur="hatirlatma", gunler=()):
        for k in self.h.hepsi():
            self.h.sil(k["no"])
        c = self.s.yap(soz)
        self.assertEqual([(k["zaman"].isoformat()[:16], k["metin"], k["tur"], k["gunler"]) for k in self.h.hepsi()],
                         [(an, metin, tur, list(gunler))], f"{soz} -> {c}")


class Sozlerden(Temel):
    def test_hatirlatici(self):
        for soz, an, metin in (
                ("Yarın dokuzda ilacımı hatırlat", "2026-12-25T09:00", "ilacımı"),
                ("on dakika sonra çayı hatırlat", "2026-12-24T15:15", "çayı"),
                ("Akşam sekizde annemi aramamı hatırlat", "2026-12-24T20:00", "annemi aramamı"),
                ("Bana yarın sabah 7.30'da toplantıyı hatırlatır mısın?", "2026-12-25T07:30", "toplantıyı"),
                ("Yarın 14:45'te toplantıyı hatırlat", "2026-12-25T14:45", "toplantıyı"),
                ("Cuma günü saat onda faturayı ödemeyi hatırlat", "2026-12-25T10:00", "faturayı ödemeyi"),
                ("15 Ocak'ta doğum gününü hatırlat", "2027-01-15T09:00", "doğum gününü"),
                ("beşte marketi hatırlat", "2026-12-24T17:00", "marketi"),
                ("yarım saat sonra fırını kapatmamı hatırlat", "2026-12-24T15:35", "fırını kapatmamı"),
                ("iki ekmek almayı yarın hatırlat", "2026-12-25T09:00", "iki ekmek almayı"),
                ("haftaya salı üçte dişçiyi hatırlat", "2026-12-29T15:00", "dişçiyi"),
                ("Bir saat sonra bana su içmemi hatırlat", "2026-12-24T16:05", "su içmemi"),
                ("gece on birde kapıyı kilitlemeyi hatırlat", "2026-12-24T23:00", "kapıyı kilitlemeyi")):
            self.kurar(soz, an, metin)

    def test_tekrar_eden(self):
        self.kurar("Her gün dokuzda ilacımı hatırlat", "2026-12-25T09:00", "ilacımı", gunler=range(7))
        self.kurar("her pazartesi sabah 8.30'da çöpü hatırlat", "2026-12-28T08:30", "çöpü", gunler=[0])
        self.kurar("hafta içi her sabah yediye alarm kur", "2026-12-25T07:00", "Alarm", "alarm", range(5))
        self.der("hatırlatıcılarım neler", "hafta içi her gün saat 7.00")

    def test_tarihler_ve_kaliplar(self):
        self.kurar("yarın saat 9'a hatırlatıcı ekle", "2026-12-25T09:00", "Hatırlatma")
        self.kurar("Pazartesi günleri çöpü çıkarmamı hatırlat", "2026-12-28T09:00", "çöpü çıkarmamı", gunler=[0])
        self.kurar("ayın 15'inde kirayı ödememi hatırlat", "2027-01-15T09:00", "kirayı ödememi")
        self.kurar("31.12.2026 saat 14:30'da randevuyu hatırlat", "2026-12-31T14:30", "randevuyu")
        self.kurar("15.10.2027'de vizeyi hatırlat", "2027-10-15T09:00", "vizeyi")
        self.kurar("gece yarısı ilacı hatırlat", "2026-12-25T00:00", "ilacı")

    def test_yalniz_soylenen_alarm_silinir(self):
        for s in ("her gün yediye alarm kur", "yarın sekize alarm kur", "cumartesi dokuza alarm kur"):
            self.s.yap(s)
        self.der("yarın saat sekizdeki alarmı sil", "Alarm")
        self.der("cumartesi alarmını sil", "Alarm")
        self.der("on birdeki alarmı sil", "bulamadım")
        self.assertEqual([k["gunler"] for k in self.h.hepsi()], [list(range(7))])

    def test_soru_sorup_kurar(self):
        self.der("çöpü atmamı hatırlat", "Ne zaman")
        self.der("yarın akşam yedide", "yarın saat 19.00")
        self.assertEqual(self.h.hepsi()[0]["metin"], "çöpü atmamı")
        self.der("çöpü atmamı hatırlat", "Ne zaman")
        self.der("vazgeç", "vazgeçtim")
        self.der("alarm kur", "Saat kaça")
        self.simdi += datetime.timedelta(minutes=10)
        self.assertIsNone(self.s.yap("on ikiye"))

    def test_gecmis_saat(self):
        self.der("bugün sabah dokuzda ilacımı hatırlat", "geçti")
        self.assertEqual(self.h.hepsi(), [])

    def test_silme(self):
        for s in ("yarın dokuzda ilacımı hatırlat", "yarın onda çöpü hatırlat", "yarın yediye alarm kur"):
            self.s.yap(s)
        self.der("ilaç hatırlatıcısını sil", "ilacımı")
        self.der("kitap hatırlatıcısını sil", "bulamadım")
        self.assertEqual(len(self.h.hepsi()), 2)
        self.der("alarmı iptal et", "Alarm")
        self.der("sayacı iptal et", "sayacın yok")
        self.der("hatırlatıcıları sil", "çöpü")
        self.der("hatırlatıcılarımı göster", "yok")

    def test_alarm_ve_sayac(self):
        self.kurar("Yediye alarm kur", "2026-12-24T19:00", "Alarm", "alarm")
        self.kurar("beni yarın sekize çeyrek kala uyandır", "2026-12-25T07:45", "Alarm", "alarm")
        self.kurar("saat ona alarm kur", "2026-12-24T22:00", "Alarm", "alarm")
        self.kurar("20 dakika sonraya alarm kur", "2026-12-24T15:25", "Alarm", "alarm")
        self.kurar("10 dakika sonra haber ver", "2026-12-24T15:15", "10 dakika", "sayac")
        self.kurar("1 saat 20 dakika zamanlayıcı kur", "2026-12-24T16:25", "1 saat 20 dakika", "sayac")
        self.der("sayaç kur", "Kaç dakika")
        self.der("beş", "5 dakika")

    def test_erteleme(self):
        self.assertIsNone(self.s.yap("ertele"))
        self.s.yap("on dakika sonra çayı hatırlat")
        self.simdi += datetime.timedelta(minutes=10)
        self.h.gelenler(self.simdi)
        self.der("yarım saat ertele", "30 dakika")
        self.assertEqual(self.h.hepsi()[0]["zaman"], self.simdi + datetime.timedelta(minutes=30))

    def test_not(self):
        self.der("not al: yarın süt alınacak", "Not aldım")
        self.der("Ekmek bitti diye not al", "Ekmek bitti")
        self.der("not al", "Ne yazayım")
        self.der("Ali'ye borcum 50 lira", "borcum")
        self.assertEqual([n["metin"] for n in self.n.hepsi()], ["yarın süt alınacak", "Ekmek bitti", "Ali'ye borcum 50 lira"])
        self.der("notlarımı oku", "2) Ekmek bitti")
        self.der("2 numaralı notu sil", "Ekmek")
        self.der("son notu sil", "borcum")
        self.der("notlarımı sil", "süt")
        self.der("notlarım", "Hiç notun yok")

    def test_unutma(self):
        self.der("Şunu unutma: kahveyi şekersiz severim", "unutmam")
        self.der("Kedimin adı Pamuk, aklında tut", "unutmam")
        self.assertEqual([k["metin"] for k in self.b.hepsi()], ["kahveyi şekersiz severim", "Kedimin adı Pamuk"])
        self.der("hakkımda ne biliyorsun", "Pamuk")
        self.der("hafızanı sil", "sildim")
        self.assertEqual(self.b.hepsi(), [])

    def test_acil(self):
        self.der("kendimi öldürmek istiyorum", "112")

    def test_sohbet_modele_kalir(self):
        for s in ("Nasılsın?", "Bana bir hikâye anlat", "bu şarkı bana seni hatırlatıyor", "Not ortalamam düştü",
                  "Matematikten kötü not aldım", "Alarm neden çalar", "Beni unutma", "Bugün çok yorgunum", "Bana bir cümle kur",
                  "Saat kaçta uyumalıyım?", "İki kedi arasındaki fark ne", "Discord'u aç", "10 dakika sonra maç var",
                  "alarm nasıl kurulur", "Notlarımı nasıl yükseltirim", "Sesi yüzde 30 yap", "masaüstündeki notlar.txt dosyasını aç",
                  "bana uzayda bir kedi çiz", "Dün akşam sekizde ne oldu", "bana dün ne konuştuğumuzu hatırlat", "adımı hatırlat"):
            self.assertIsNone(self.s.yap(s), s)


class Zaman(unittest.TestCase):
    def test_gunler(self):
        b = PERSEMBE.date()
        for s, g in (("yarin", "2026-12-25"), ("obur gun", "2026-12-26"), ("pazartesi", "2026-12-28"), ("haftaya pazartesi", "2026-12-28"),
                     ("haftaya cuma", "2027-01-01"), ("3 gun sonra", "2026-12-27"), ("2 mart", "2027-03-02"), ("hafta sonu", "2026-12-26"),
                     ("persembe", "2026-12-31")):
            self.assertEqual(str(zaman.gun_bul(s, b)), g, s)
        self.assertIsNone(zaman.gun_bul("nasilsin", b))
        self.assertIsNone(zaman.gun_bul("30 subat", b))

    def test_saatler(self):
        for s, bek in (("dokuzu yirmi geçe", (9, 20)), ("öğleden sonra ikide", (14, 0)), ("bire çeyrek kala", (0, 45)), ("yedi buçuğa", (7, 30)),
                       ("gece on birde", (23, 0)), ("gece on ikide", (0, 0)), ("öğlen", (12, 30)), ("saat 24'te", (0, 0))):
            self.assertEqual(zaman.saat_bul(zaman.hazirla(s))[:2], bek, s)
        self.assertIsNone(zaman.saat_bul("2 ekmek", kesin=True))
        self.assertIsNone(zaman.saat_bul("saat 27"))


class Calma(Temel):
    def test_calan_listeden_cikar(self):
        self.s.yap("on dakika sonra çayı hatırlat")
        self.assertEqual(self.h.gelenler(self.simdi), [])
        an = self.simdi + datetime.timedelta(minutes=10)
        gelen = self.h.gelenler(an)
        self.assertEqual(hatirlatici.soz(gelen[0], an), "Hatırlatayım: çayı.")
        self.assertEqual(self.h.gelenler(an), [])

    def test_kapaliyken_kacan(self):
        self.s.yap("on dakika sonra çayı hatırlat")
        yarin = self.simdi + datetime.timedelta(1)
        gelen = hatirlatici.Hatirlaticilar(self.k / "h.json").gelenler(yarin)
        self.assertIn("kapalıyken zamanı geçti", hatirlatici.soz(gelen[0], yarin))

    def test_tekrar_eden_sonrakine_kurulur(self):
        self.s.yap("hafta içi her sabah yediye alarm kur")
        self.assertEqual(len(self.h.gelenler(datetime.datetime(2026, 12, 25, 7, 0, 1))), 1)  # Cuma
        self.assertEqual(self.h.hepsi()[0]["zaman"], datetime.datetime(2026, 12, 28, 7, 0))

    def test_dosya_gizli_ve_kalici(self):
        self.s.yap("not al: gizli bir şey")
        self.assertEqual(stat.S_IMODE((self.k / "n.json").stat().st_mode), 0o600)
        self.assertEqual(Notlar(self.k / "n.json", 100, 500).hepsi()[0]["metin"], "gizli bir şey")

    def test_bozuk_dosya_kenara_ayrilir(self):
        (self.k / "h.json").write_text("{bozuk")
        self.assertEqual(hatirlatici.Hatirlaticilar(self.k / "h.json").hepsi(), [])
        self.assertTrue((self.k / "h.bozuk").exists())
        (self.k / "h.json").write_text(json.dumps([{"no": 1}, {"no": 2, "zaman": "dün", "metin": "a", "tur": "alarm", "gunler": []}]))
        self.assertEqual(hatirlatici.Hatirlaticilar(self.k / "h.json").hepsi(), [])

    def test_en_eskisi_duser(self):
        for i in range(5):
            self.b.ekle(f"bilgi {i}")
        self.assertEqual([k["metin"] for k in self.b.hepsi()], ["bilgi 2", "bilgi 3", "bilgi 4"])


if __name__ == "__main__":
    unittest.main()
