"""araclar.py, ses.py, secimler.py, acilis.py ve tini betiği."""
import io
import json
import os
import shutil
import subprocess
import sys
import tempfile
import threading
import time
import unittest
from pathlib import Path
from unittest import mock

KOK = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(KOK))
import acilis
import araclar
import secimler


class Hesap(unittest.TestCase):
    def test_buyuk_sayilar_bozulmaz(self):
        for islem, sonuc in (("1234*5678", "7006652"), ("1.500,50 * 2", "3001"), ("1.234.567 + 1", "1234568"), ("240 * 0.75", "180"),
                             ("0,1+0,2", "0.3"), ("10/4", "2.5"), ("1/100000", "1e-05"), ("5-5", "0"), ("100", "100"), ("-3 * 2", "-6")):
            self.assertEqual(araclar.hesapla(islem), f"{islem} = {sonuc}")

    def test_kod_calismaz(self):
        with self.assertRaises(ValueError):
            araclar.hesapla("__import__('os')")


class Komut(unittest.TestCase):
    def test_sure_dolunca_alt_surecler_de_durur(self):
        with tempfile.TemporaryDirectory() as d, mock.patch.object(araclar, "KOMUT_SURESI", 1):
            basla = time.time()
            self.assertIn("durduruldu", araclar.komut_calistir(f"(sleep 2; touch {d}/yazildi) | cat; true"))
            self.assertLess(time.time() - basla, 1.8)
            time.sleep(1.5)
            self.assertFalse(Path(d, "yazildi").exists())

    def test_cikti(self):
        self.assertEqual(araclar.komut_calistir("echo a; echo b >&2; exit 3"), "Çıkış kodu 3\na\nb")


class SesDuzeyi(unittest.TestCase):
    def dene(self, islem, cikti, pactl=False):
        komutlar = []

        def calistir(komut, **_):
            komutlar.append(komut)
            return mock.Mock(stdout=cikti)
        with mock.patch.object(araclar.subprocess, "run", calistir), \
                mock.patch.object(araclar.shutil, "which", lambda ad: None if pactl else ad):
            return araclar.ses_degistir(islem), komutlar

    def test_artir_azalt(self):
        self.assertEqual(self.dene("artır", "Volume: 0.40\n")[0], "Ses yüzde 55 oldu.")
        self.assertEqual(self.dene("azalt", "Volume: 0.10 [MUTED]\n")[0], "Ses yüzde 0 oldu.")
        soz, komutlar = self.dene("artır", "Volume: front-left: 26214 /  40% / -23,88 dB", pactl=True)
        self.assertEqual(soz, "Ses yüzde 55 oldu.")
        self.assertEqual(komutlar[-1], ["pactl", "set-sink-volume", "@DEFAULT_SINK@", "55%"])

    def test_sustur(self):
        self.assertEqual(self.dene("sustur", "")[1], [["wpctl", "set-mute", "@DEFAULT_AUDIO_SINK@", "1"]])
        self.assertIn("olmalı", self.dene("zıpla", "")[0])


class Muzik(unittest.TestCase):
    def dene(self, islem, **calarlar):
        basilan = []

        class Yol:
            def call_sync(self, ad, _y, _a, yontem, girdi, *_):
                sonuc = mock.Mock()
                if yontem == "ListNames":
                    sonuc.unpack.return_value = (["org.freedesktop.DBus", *("org.mpris.MediaPlayer2." + c for c in calarlar)],)
                elif yontem == "Get":
                    sonuc.unpack.return_value = (calarlar[ad.split(".")[-1]],)
                else:
                    basilan.append((ad.split(".")[-1], yontem))
                return sonuc
        with mock.patch.object(araclar.Gio, "bus_get_sync", lambda *_: Yol()):
            return araclar.muzik(islem), basilan

    def test_yalniz_dogru_calara_gider(self):
        self.assertEqual(self.dene("oynat", a="Stopped", b="Paused")[1], [("b", "Play")])
        self.assertEqual(self.dene("oynat", a="Playing", b="Paused"), ("Zaten çalıyor.", []))
        self.assertEqual(self.dene("sonraki", a="Paused", b="Playing")[1], [("b", "Next")])
        self.assertEqual(self.dene("duraklat", a="Playing", b="Playing")[1], [("a", "Pause"), ("b", "Pause")])
        self.assertIn("açık bir müzik", self.dene("oynat")[0])


class Doviz(unittest.TestCase):
    def test_cevirir(self):
        istenen = []

        def ac(istek, timeout):
            istenen.append(istek.full_url)
            return io.BytesIO(json.dumps({"date": "2026-12-24", "rates": {"TRY": 45.5}}).encode())
        with mock.patch.object(araclar.urllib.request, "urlopen", ac):
            self.assertTrue(araclar.doviz("1.500", "Dolar", "lira").startswith("1500 USD = 68250 TRY"))
        self.assertTrue(istenen[0].endswith("?base=USD&symbols=TRY"))
        self.assertIn("olmalı", araclar.doviz("1", "altın", "lira"))


class SesCalma(unittest.TestCase):
    def test_sus_deyince_hemen_susar(self):
        """Uzun bir cümle çalarken iptal, cümlenin bitmesini beklememeli."""
        import types
        sahte = {"faster_whisper": ("WhisperModel",), "faster_whisper.vad": ("VadOptions", "get_speech_timestamps"), "supertonic": ("TTS",)}
        for ad, icerik in sahte.items():
            sys.modules.setdefault(ad, types.SimpleNamespace(**dict.fromkeys(icerik)))
        import ses
        with tempfile.TemporaryDirectory() as d:
            Path(d, "aplay").write_text("#!/bin/sh\nexec sleep 5\n")
            Path(d, "aplay").chmod(0o755)
            iptal = threading.Event()
            threading.Timer(.2, iptal.set).start()
            basla = time.time()
            with mock.patch.dict(os.environ, PATH=d + ":" + os.environ["PATH"]):
                ses.Ses.cal(b"\0" * 1_000_000, iptal)
            self.assertLess(time.time() - basla, 1)
        self.assertEqual(ses.Ses.zil()[:4], b"RIFF")


class Ayarlar(unittest.TestCase):
    def test_kullanicinin_ayarlari_ustun(self):
        with tempfile.TemporaryDirectory() as d:
            k = Path(d)
            shutil.copy(KOK / "ayarlar.json", k)
            with mock.patch.object(secimler, "KOK", k), mock.patch.object(secimler, "DOSYA", k / "secimler.json"):
                varsayilan = secimler.ayarlar()
                (k / "ayarlarim.json").write_text('{"konusma_hizi": 1.3, "secenekler": {"temperature": 0.9}, "ses": "M1"}')
                secimler.yaz(ses="F1")
                a = secimler.ayarlar()
                self.assertEqual((a["konusma_hizi"], a["ses"]), (1.3, "F1"))
                self.assertEqual(a["secenekler"], varsayilan["secenekler"] | {"temperature": 0.9})
                (k / "ayarlarim.json").write_text("{bozuk")
                self.assertEqual(secimler.ayarlar()["konusma_hizi"], varsayilan["konusma_hizi"])


class Acilis(unittest.TestCase):
    def test_ac_kapat(self):
        with tempfile.TemporaryDirectory() as d, mock.patch.dict(os.environ, XDG_CONFIG_HOME=d):
            self.assertFalse(acilis.acik_mi())
            acilis.ayarla(True)
            self.assertTrue(acilis.acik_mi())
            self.assertIn(f'Exec="{KOK}/tini"', (Path(d) / "autostart/tini-ai.desktop").read_text())
            acilis.ayarla(False)
            acilis.ayarla(False)
            self.assertFalse(acilis.acik_mi())


@unittest.skipUnless(shutil.which("flock"), "flock yok")
class TiniBetigi(unittest.TestCase):
    def test_konus_acik_maskota_haber_verir_ve_kayit_kisalir(self):
        with tempfile.TemporaryDirectory() as d:
            shutil.copy(KOK / "tini", d)
            Path(d, "sunucu.log").write_bytes(b"x" * 5_000_001)
            maskot = subprocess.Popen([sys.executable, "-c", (
                "import fcntl,os,signal,sys\n"
                "k=open(sys.argv[1],'a+');fcntl.flock(k,fcntl.LOCK_EX)\n"
                "signal.pthread_sigmask(signal.SIG_BLOCK,[signal.SIGUSR1])\n"
                "k.write(str(os.getpid()));k.flush();print('hazır',flush=True)\n"
                "print(bool(signal.sigtimedwait([signal.SIGUSR1],5)))"), d + "/.maskot.kilit"], stdout=subprocess.PIPE, text=True)
            self.assertEqual(maskot.stdout.readline(), "hazır\n")
            subprocess.run([d + "/tini", "konus"], check=True, timeout=5)
            self.assertEqual(maskot.communicate(timeout=6)[0], "True\n")
            self.assertEqual(Path(d, "sunucu.log").stat().st_size, 500_000)


if __name__ == "__main__":
    unittest.main()
