"""sunucu.py: resimli sohbet ve resim çizme. Sahte Ollama ve sahte çizerle."""
import base64
import http.client
import datetime
import json
import os
import socket
import sys
import tempfile
import threading
import time
import types
import unittest
import urllib.error
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from unittest import mock


def bos_port():
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


PORT, OLLAMA = bos_port(), bos_port()
os.environ |= {"TINI_PORT": str(PORT), "TINI_OLLAMA_PORT": str(OLLAMA)}
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
import anahtar
import sunucu
import sozler
from defter import Defter
from hatirlatici import Hatirlaticilar
from notlar import Notlar

# Ses tanıma ve konuşma paketleri büyük; burada yalnızca ses.py'nin sunucuyla konuşan kısmı sınanır.
for _ad, _icerik in (("faster_whisper", ("WhisperModel",)), ("faster_whisper.vad", ("VadOptions", "get_speech_timestamps")),
                     ("supertonic", ("TTS",))):
    sys.modules[_ad] = types.ModuleType(_ad)
    for _x in _icerik:
        setattr(sys.modules[_ad], _x, None)
import maskot
import ses

JPG = b"\xff\xd8\xff\xe0" + b"resim" * 20


class SahteOllama(BaseHTTPRequestHandler):
    istekler, cevaplar = [], []

    def log_message(self, *_):
        pass

    def do_POST(self):
        veri = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        SahteOllama.istekler.append((self.path, veri))
        m = SahteOllama.cevaplar.pop(0) if self.path == "/api/chat" else {}
        if veri.get("format") and m.get("tool_calls"):  # Araç çağrısı yerine yalnızca tarif istendi.
            m = {"content": json.dumps({"english_description": m["tool_calls"][0]["function"]["arguments"].get("tarif")})}
        self.send_response(200)
        self.end_headers()
        self.wfile.write(json.dumps({"message": m, "done": True}).encode() + b"\n")


class SahteCizer:
    def __init__(self):
        self.hal, self.engel, self.mesgul, self.yuzde, self.yavas = "hazir", "", False, 0, False
        self.istenen, self.indirilen, self.hata = [], 0, None

    def durum(self):
        return {"hal": self.hal, "yuzde": 40, "boy_yazi": "5,2 GB", "engel": self.engel, "hata": "", "ciziyor": self.mesgul}

    def indir(self):
        self.indirilen += 1
        self.hal = "iniyor"

    def durdur(self):
        self.hal = "yok"

    def sil(self):
        raise ValueError("Şu an resim çiziyorum. Bitince silebilirsin.")

    def ciz(self, tarif, haber):
        self.istenen.append(tarif)
        haber(50)
        if self.hata:
            raise ValueError(self.hata)
        return "Tini 2026-12-25 18.37.12.png"


def arac(ad, **girdi):
    return {"content": "", "tool_calls": [{"function": {"name": ad, "arguments": girdi}}]}


class Sunucu(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.sunucular = [ThreadingHTTPServer(("127.0.0.1", PORT), sunucu.Istek),
                         ThreadingHTTPServer(("127.0.0.1", OLLAMA), SahteOllama)]
        for s in cls.sunucular:
            threading.Thread(target=s.serve_forever, daemon=True).start()

    @classmethod
    def tearDownClass(cls):
        for s in cls.sunucular:
            s.shutdown()
            s.server_close()

    def tearDown(self):
        for t in threading.enumerate():
            if t.name == "isit":  # Isıtma isteği sonraki sınamaya karışmasın.
                t.join(5)

    def setUp(self):
        d = tempfile.TemporaryDirectory()
        self.addCleanup(d.cleanup)
        self.kok = Path(d.name)
        self.cizer = SahteCizer()
        self.acilan = []
        SahteOllama.istekler, SahteOllama.cevaplar = [], []
        self.h = Hatirlaticilar(self.kok / "h.json")
        self.notlar, self.hafiza = (Notlar(self.kok / ad, 20, 160) for ad in ("n.json", "b.json"))
        s = sozler.Sozler(self.h, self.notlar, self.hafiza)
        self.bildirilen = []
        for hedef, ad, yeni in ((sunucu, "HATIRLATICILAR", self.h), (sunucu, "NOTLAR", self.notlar),
                                (sunucu, "HAFIZA", self.hafiza), (sunucu, "SOZLER", s), (sunucu, "CALAN", []),
                                (sunucu, "KISISEL", sozler.araclar(s, sunucu.araclar._)[0]),
                                (sunucu.araclar, "bildir", self.bildirilen.append),
                                (sunucu, "DEFTER", Defter(self.kok / "sohbet.json")),
                                (sunucu, "GORSELLER", self.kok / "gorseller"), (sunucu, "CIZER", self.cizer),
                                (sunucu.araclar, "resim_klasoru", lambda: self.kok / "Resimler/Tini"),
                                (sunucu.araclar, "baslat", lambda *k: self.acilan.append(k)),
                                (anahtar, "DOSYA", self.kok / "anahtar.json")):
            y = mock.patch.object(hedef, ad, yeni)
            y.start()
            self.addCleanup(y.stop)

    def iste(self, yol, veri=None, tur="application/json", **baslik):
        if veri is not None and not isinstance(veri, bytes):
            veri = json.dumps(veri).encode()
        r = urllib.request.Request(f"http://127.0.0.1:{PORT}{yol}", veri, {"Content-Type": tur, **baslik})
        try:
            with urllib.request.urlopen(r, timeout=10) as y:
                return y.status, y.read()
        except urllib.error.HTTPError as h:
            return h.code, h.read()

    def yukle(self, veri=JPG):
        kod, govde = self.iste("/api/gorsel", veri, "image/jpeg")
        self.assertEqual(kod, 200, govde)
        return json.loads(govde)["ad"]

    def sohbet(self, *mesajlar, onay=None, sesli=False):
        """Son mesajı sorar, öncekiler sohbetin geçmişi olur. Olayları ve birleşik sözü döndürür.
        onay: izin sorusuna verilecek cevap."""
        sunucu.DEFTER.sil()
        sunucu.DEFTER.tasi(list(mesajlar[:-1]))
        return self.sor(mesajlar[-1]["content"], mesajlar[-1].get("gorsel"), onay, sesli)

    def sor(self, soz, gorsel=None, onay=None, sesli=False):
        r = urllib.request.Request(f"http://127.0.0.1:{PORT}/api/sohbet",
                                   json.dumps({"soz": soz, "gorsel": gorsel, "sesli": sesli}).encode(),
                                   {"Content-Type": "application/json"})
        olaylar, cevap = [], ""
        with urllib.request.urlopen(r, timeout=10) as y:
            for s in y:
                v = json.loads(s)
                self.assertNotIn("error", v)
                cevap += v.get("message", {}).get("content", "")
                if "olay" in v:
                    olaylar.append(v)
                if v.get("olay") == "onay":
                    self.iste("/api/onay", {"no": v["no"], "cevap": onay})
        return olaylar, cevap

    @staticmethod
    def giden(sira=-1):
        return [v for yol, v in SahteOllama.istekler if yol == "/api/chat"][sira]

    # --- görsel okuma ---
    def test_gorsel_modele_gider(self):
        adlar = [self.yukle(JPG + bytes([i])) for i in range(3)]
        SahteOllama.cevaplar = [{"content": "Bir kedi."}]
        _, soz = self.sohbet({"role": "user", "content": "ilk", "gorsel": adlar[0]}, {"role": "assistant", "content": "a"},
                             {"role": "user", "content": "iki", "gorsel": adlar[1]}, {"role": "assistant", "content": "b"},
                             {"role": "user", "content": "", "gorsel": adlar[2]})
        self.assertEqual(soz, "Bir kedi.")
        g = self.giden()
        self.assertEqual(g["tools"], [])
        self.assertFalse(g["think"])
        self.assertIn(sunucu.AYAR["gorsel_kural"], g["messages"][0]["content"])
        kullanici = [m for m in g["messages"] if m["role"] == "user"]
        self.assertEqual(["images" in m for m in kullanici], [False, True, True])
        self.assertEqual(base64.b64decode(kullanici[2]["images"][0]), JPG + b"\2")
        self.assertEqual(kullanici[2]["content"], "Bu resimde ne var?")

    def test_resimsiz_soruda_araclar_acik(self):
        SahteOllama.cevaplar = [{"content": "Selam!"}]
        self.sohbet({"role": "user", "content": "Selam"})
        g = self.giden()
        self.assertIn("resim_ciz", [t["function"]["name"] for t in g["tools"]])
        self.assertNotIn(sunucu.AYAR["gorsel_kural"], g["messages"][0]["content"])

    def test_silinmis_gorsel_hata_vermez(self):
        ad = self.yukle()
        (self.kok / "gorseller" / ad).unlink()
        SahteOllama.cevaplar = [{"content": "Göremiyorum."}]
        _, soz = self.sohbet({"role": "user", "content": "Bu ne?", "gorsel": ad})
        self.assertEqual(soz, "Göremiyorum.")
        son = self.giden()["messages"][-1]
        self.assertNotIn("images", son)
        self.assertIn("artık yok", son["content"])

    def test_gorsel_geri_verilir(self):
        ad = self.yukle()
        self.assertEqual(self.iste("/gorsel/" + ad), (200, JPG))
        self.assertEqual(self.iste("/gorsel/" + ad, Origin="http://kotu.example")[0], 403)

    def test_gorsel_yolu_disari_cikamaz(self):
        (self.kok / "gizli.jpg").write_bytes(b"x")
        for yol in ("/gorsel/../gizli.jpg", "/gorsel/%2e%2e%2fgizli.jpg", "/gorsel/", "/resim/../../gizli.jpg",
                    "/resim/Tini%201/../a.png", "/resim/gizli.jpg"):
            self.assertEqual(self.iste(yol)[0], 404, yol)

    def test_resim_olmayan_ya_da_buyuk_dosya_alinmaz(self):
        self.assertEqual(self.iste("/api/gorsel", b"<html>", "image/jpeg")[0], 400)
        self.assertEqual(self.iste("/api/gorsel", JPG, "text/plain")[0], 400)
        b = http.client.HTTPConnection("127.0.0.1", PORT, timeout=10)  # Yalnızca boyu söyler; gövde okunmadan reddedilir.
        self.addCleanup(b.close)
        b.putrequest("POST", "/api/gorsel")
        for ad, deger in (("Content-Type", "image/jpeg"), ("Content-Length", "4000001")):
            b.putheader(ad, deger)
        b.endheaders()
        self.assertEqual(b.getresponse().status, 413)

    def test_eski_gorseller_birikmez(self):
        with mock.patch.object(sunucu, "EN_COK_GORSEL", 3):
            adlar = []
            for i in range(5):
                adlar.append(self.yukle(JPG + bytes([i])))
                os.utime(self.kok / "gorseller" / adlar[-1], (i, i))
        self.assertLessEqual(len(list((self.kok / "gorseller").iterdir())), 3)
        self.assertEqual(self.iste("/gorsel/" + adlar[-1])[0], 200)

    # --- hatırlatıcı, not, hafıza ---
    def test_hatirlatici_modele_sorulmadan_kurulur(self):
        _, soz = self.sor("on dakika sonra çayı hatırlat")
        self.assertEqual(soz, "Tamam, 10 dakika sonra hatırlatırım: çayı.")
        self.assertEqual(SahteOllama.istekler, [])
        self.assertEqual(self.sozler()[-1], ("assistant", soz))

    def test_zamani_gelen_bildirilir_yazilir_ve_maskota_gider(self):
        self.sor("on dakika sonra çayı hatırlat")
        sunucu.hatirlat(datetime.datetime.now() + datetime.timedelta(minutes=10, seconds=1))
        self.assertEqual(self.bildirilen, ["Hatırlatayım: çayı."])
        self.assertEqual(self.sozler()[-1], ("assistant", "Hatırlatayım: çayı."))
        calan = json.loads(self.iste("/api/calan")[1])
        self.assertEqual([(k["metin"], k["alarm"]) for k in calan], [("Hatırlatayım: çayı.", False)])
        sunucu.hatirlat(datetime.datetime.now() + datetime.timedelta(minutes=11))
        self.assertEqual(len(self.bildirilen), 1)

    def test_bildirim_hizmeti_yoksa_yine_calar(self):
        self.sor("on dakika sonra çayı hatırlat")
        with mock.patch.object(sunucu.araclar, "bildir", side_effect=RuntimeError("yok")):
            sunucu.hatirlat(datetime.datetime.now() + datetime.timedelta(minutes=11))
        self.assertEqual(len(sunucu.CALAN), 1)

    def test_model_de_hatirlatici_kurabilir(self):
        SahteOllama.cevaplar = [arac("hatirlatici_kur", metin="su içmek", zaman="yarın saat 9"), {"content": "Kurdum."}]
        self.sor("yarın dokuz gibi su içeyim diye bana seslenir misin")
        self.assertEqual([(k["metin"], k["zaman"].hour) for k in self.h.hepsi()], [("su içmek", 9)])
        self.assertIn("yarın saat 9.00", self.giden()["messages"][-1]["content"])

    def test_akilda_tutulan_modele_gider_api_ye_gitmez(self):
        self.sor("Şunu unutma: kahveyi şekersiz severim")
        SahteOllama.cevaplar = [{"content": "Şekersiz."}, {"content": "Selam!"}]
        self.sor("Kahvemi nasıl içerim")
        self.assertIn("kahveyi şekersiz severim", self.giden()["messages"][0]["content"])
        self.iste("/v1/chat/completions", {"messages": [{"role": "user", "content": "notlarımı oku"}]},
                  Authorization="Bearer " + anahtar.oku()["anahtar"])
        g = self.giden()
        self.assertNotIn("şekersiz", g["messages"][0]["content"])
        self.assertFalse(sunucu.KISISEL.keys() & {t["function"]["name"] for t in g["tools"]})

    def test_defterler_gorulur_ve_silinir(self):
        self.sor("not al: süt al")
        self.sor("her gün dokuzda ilacımı hatırlat")
        d = json.loads(self.iste("/api/defterler")[1])
        self.assertEqual(d["hatirlaticilar"], [{"no": 1, "metin": "ilacımı", "ne_zaman": "her gün saat 9.00"}])
        kod, govde = self.iste("/api/defter-sil", {"tur": "notlar", "no": d["notlar"][0]["no"]})
        self.assertEqual((kod, json.loads(govde)["notlar"]), (200, []))
        for veri in ({"tur": "x", "no": 1}, {"tur": "notlar", "no": "1"}, {}):
            self.assertEqual(self.iste("/api/defter-sil", veri)[0], 400, veri)
        self.assertEqual(self.iste("/api/defterler", Origin="http://kotu.example")[0], 403)

    # --- model motoru ---
    def test_motor_cevabin_ortasinda_kapanirsa_soylenir(self):
        def kopuk():
            yield b'{"message": {"content": "Bir var"}}\n'
            raise ConnectionResetError("koptu")

        class Akis:
            __enter__, __exit__ = lambda self: kopuk(), lambda *_: False
        olaylar = []
        istek = sunucu.Istek.__new__(sunucu.Istek)
        with mock.patch.object(sunucu, "ollama_iste", return_value=Akis()):
            istek.cevapla([{"role": "user", "content": "Selam"}], False, olaylar.append, [], None)
        self.assertEqual(olaylar[0], {"message": {"content": "Bir var"}})
        self.assertIn("yarıda kesildi", olaylar[1]["error"])

    def test_kapanan_motor_yeniden_baslar(self):
        kapaniyor, baslayan = threading.Event(), []

        def baslat():
            baslayan.append(1)
            kapaniyor.set()
            return mock.Mock()
        with mock.patch.object(sunucu, "ollama_baslat", baslat), mock.patch.object(sunucu.time, "time", side_effect=[0, 999]), \
                mock.patch.object(kapaniyor, "wait", return_value=False):
            motor = [mock.Mock()]
            sunucu.motoru_koru(motor, kapaniyor)
        self.assertEqual(baslayan, [1])
        motor[0].terminate.assert_called_once()  # O sırada Kapat'a basılmıştı.

    # --- tek sohbet: yazılı ve sesli ---
    def gecmis(self, surum=""):
        return json.loads(self.iste("/api/gecmis?surum=" + surum)[1])

    def sozler(self):
        return [(m["role"], m["content"]) for m in self.gecmis()["mesajlar"]]

    def konus(self, soz, iptal=None):
        """Maskotun gerçek cevapla'sını sahte bir ağızla çalıştırır; okuduğu cümleleri döndürür."""
        okunan, iptal = [], iptal or threading.Event()
        m = types.SimpleNamespace(iptal=iptal, durum=lambda *_: None, izin_kapat=lambda *_: False, mutlu_sonu=0, ses=types.SimpleNamespace(
            seslendir=lambda metin: metin, cal=lambda wav, _: okunan.append(wav)))
        maskot.Maskot.cevapla(m, soz)
        return okunan

    def test_sesli_konusma_yazili_sohbette_gorunur_ve_kalir(self):
        SahteOllama.cevaplar = [{"content": "Merhaba! Bugün nasılsın bakalım?"}]
        self.assertEqual(self.konus("Selam Tini"), ["Merhaba! Bugün nasılsın bakalım?"])
        beklenen = [("user", "Selam Tini"), ("assistant", "Merhaba! Bugün nasılsın bakalım?")]
        self.assertEqual(self.sozler(), beklenen)
        with mock.patch.object(sunucu, "DEFTER", Defter(self.kok / "sohbet.json")):  # Tini kapanıp açıldı.
            self.assertEqual(self.sozler(), beklenen)

    def test_yazili_ve_sesli_birbirini_hatirlar(self):
        SahteOllama.cevaplar = [{"content": "Aklımda."}, {"content": "Mor demiştin."}, {"content": "Evet, mor."}]
        self.sor("En sevdiğim renk mor")
        self.konus("Hangi rengi seviyordum")
        self.assertIn(sunucu.AYAR["sesli_kural"], self.giden()["messages"][0]["content"])
        self.assertEqual([m["content"] for m in self.giden()["messages"][1:]],
                         ["En sevdiğim renk mor", "Aklımda.", "Hangi rengi seviyordum"])
        self.sor("Emin misin")
        self.assertEqual([m["content"] for m in self.giden()["messages"][1:]][2:],
                         ["Hangi rengi seviyordum", "Mor demiştin.", "Emin misin"])

    def test_yazilida_gosterilen_resim_sesle_sorulur(self):
        SahteOllama.cevaplar = [{"content": "Bir kedi."}, {"content": "Turuncu."}]
        self.sor("Bu ne?", self.yukle())
        self.konus("Peki ne renk")
        self.assertIn("images", self.giden()["messages"][1])

    def test_sesle_cizilen_resim_yazili_sohbette_gorunur(self):
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        self.konus("Uzayda bir kedi çiz")
        self.assertEqual(self.gecmis()["mesajlar"][-1]["resim"], {"ad": "Tini 2026-12-25 18.37.12.png", "tarif": "a cat"})

    def test_ilk_olay_mesajlarin_nosunu_verir(self):
        SahteOllama.cevaplar = [{"content": "Selam!"}]
        olaylar, _ = self.sor("Selam")
        self.assertEqual(olaylar[0], {"olay": "kayit", "soru": self.gecmis()["mesajlar"][0]["no"],
                                      "cevap": self.gecmis()["mesajlar"][1]["no"]})

    def test_yarida_kesilen_cevap_saklanir(self):
        with mock.patch.object(sunucu.Istek, "bir_tur", autospec=True) as tur:
            def kopar(_, model, mesajlar, tanim, dusun, yolla, *__):
                yolla({"message": {"content": "Bir varmış"}})
                raise BrokenPipeError
            tur.side_effect = kopar
            self.sor("Masal anlat")
        self.assertEqual(self.sozler(), [("user", "Masal anlat"), ("assistant", "Bir varmış")])

    def test_gecmis_degismediyse_yeniden_yollanmaz(self):
        SahteOllama.cevaplar = [{"content": "Selam!"}]
        self.sor("Selam")
        surum = self.gecmis()["surum"]
        self.assertEqual(self.gecmis(surum), {"surum": surum})

    def test_yeni_sohbet_hepsini_ve_resimleri_siler(self):
        ad = self.yukle()
        SahteOllama.cevaplar = [{"content": "Bir kedi."}, {"content": "Selam!"}]
        self.sor("Bu ne?", ad)
        self.assertEqual(self.iste("/api/gecmis-sil", {})[0], 200)
        self.assertEqual(self.sozler(), [])
        self.assertEqual(self.iste("/gorsel/" + ad)[0], 404)
        self.konus("Selam")
        self.assertEqual(len(self.giden()["messages"]), 2)  # Ses de eskiyi unutur.

    def test_tarayicidaki_eski_sohbet_tasinir(self):
        self.assertEqual(self.iste("/api/gecmis-tasi", {"mesajlar": [{"role": "user", "content": "eski"}]})[0], 200)
        self.assertEqual(self.sozler(), [("user", "eski")])
        self.assertEqual(self.iste("/api/gecmis-tasi", {"mesajlar": "x"})[0], 400)

    def test_gecersiz_soz_deftere_yazilmaz(self):
        for veri in ({"soz": "  "}, {"soz": 5}, {}, {"soz": "", "gorsel": "../gizli.jpg"},
                     {"mesajlar": [{"role": "user", "content": "eski sayfa"}]}):
            self.assertEqual(self.iste("/api/sohbet", veri)[0], 400, veri)
        self.assertEqual(self.sozler(), [])

    def test_gecmis_baska_siteye_verilmez(self):
        for yol, veri in (("/api/gecmis", None), ("/api/gecmis-sil", {}), ("/api/gecmis-tasi", {"mesajlar": []})):
            self.assertEqual(self.iste(yol, veri, Origin="http://kotu.example")[0], 403, yol)

    def test_api_istekleri_sohbete_karismaz(self):
        SahteOllama.cevaplar = [{"content": "Selam!"}]
        self.iste("/v1/chat/completions", {"messages": [{"role": "user", "content": "x"}]},
                  Authorization="Bearer " + anahtar.oku()["anahtar"])
        self.assertEqual(self.sozler(), [])

    # --- resim çizme ---
    def test_cizim_istegi_taninir(self):
        for s in ("Uzayda bir kedi çiz", "Bana mor bir ejderha resmi yapar mısın?", "Kafem için bir logo tasarla",
                  "Kırmızı bir araba çizsene", "bana bir ev çizer misin", "Çiz bana bir gemi", "Denizin resmini yap",
                  "Deniz kenarında gün batımı duvar kağıdı oluştur", "Deniz kenarında gün batımı duvar kağıdı yap bana", "Doğum günü için afiş hazırla", "Kedimi çizebilir misin?", "kedi.png adıyla bir kedi çiz", "Güneşli bir plaj resmi oluşturur musun", "ÇİZ BANA BİR KEDİ", "Logo yap kafem için"):
            self.assertTrue(sunucu.cizim_istegi_mi(s), s)
        for s in ("Selam", "Resim çizebilir misin?", "Bana bir resim çiz", "YouTube'da resim çizme videosu aç", "Kedi nasıl çizilir?",
                  "Çizgi film önerir misin?", "Çizme almak istiyorum", "Resim yapmayı seviyorum", "Duvar kağıdını deniz.jpg yap", "Duvar kağıdını Resimler/deniz.jpg yap",
                  "Resimler klasöründeki kedi.png dosyasını duvar kağıdı yap", "Logo.svg dosyasını simge yap",
                  "Deniz resmini duvar kağıdı yap", "Bunu duvar kağıdı yap", "Duvar kağıdı yap", "Deniz fotoğrafını duvar kağıdı yap",
                  "Çizdiğini duvar kağıdı yap", "İnternette kedi resmi bul", "Çizdiğin resim çok güzel", "Logo nedir?",
                  "Bana bir liste yap", "Kedi çiz, 2+2 kaç", "Tekrar çiz", "Kahve yap", "Resim dersim var, program yap", "Resimlerime yeni klasör oluştur", "Resmen acıktım, bana bir tarif hazırla", "Kedi çizme"):
            self.assertFalse(sunucu.cizim_istegi_mi(s), s)

    def test_var_olan_resim_icin_cizim_araci_verilmez(self):
        for s, var in (("Duvar kağıdını Resimler/deniz.jpg yap", False), ("Çizdiğin resmi duvar kağıdı yap", False),
                       ("Deniz resmini duvar kağıdı yap", False), ("Duvar kağıdımı değiştir", False), ("tatil.PNG nerede?", False),
                       ("Selam", True)):
            SahteOllama.cevaplar = [{"content": "Tamam."}]
            self.sohbet({"role": "user", "content": s})
            self.assertEqual("resim_ciz" in [t["function"]["name"] for t in self.giden()["tools"]], var, s)

    def test_cizimden_sonra_degisiklik(self):
        cizilen = {"role": "assistant", "content": "Çizdim.", "resim": {"ad": "Tini 1.png", "tarif": "a cat"}}
        def cizdi(s, once):
            self.cizer.istenen.clear()
            SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat") if once is cizilen and beklenen else {"content": "Tamam."}]
            self.sohbet({"role": "user", "content": "kedi çiz"}, once, {"role": "user", "content": s})
            return bool(self.cizer.istenen)
        beklenen = True
        for s in ("Güzel ama kedi kırmızı şapka taksın", "Arka plan mavi olsun", "Yanına bir köpek ekle", "Beğenmedim, yeniden yap",
                  "Tekrar çiz", "Şapkanın rengini değiştir", "bir daha dene"):
            if s == "Tekrar çiz":  # Tek başına da ne istendiği belirsiz; yalnızca çizimden sonra anlamlı.
                self.assertFalse(sunucu.cizim_istegi_mi(s))
            self.assertTrue(cizdi(s, cizilen), s)
            self.assertIn("a cat", json.dumps(self.giden()["messages"]))  # Eski tarif modele gider.
            self.assertFalse(cizdi(s, {"role": "assistant", "content": "Tamam."}), s)
        beklenen = False
        for s in ("Teşekkürler, çok güzel olmuş", "Sesi biraz kıs", "Alarm yedide olsun", "Listeye süt ekle", "Nasılsın?", "Harikasın",
                  "Temayı değiştir", "Hatırlatıcı ekle, yarın dokuzda olsun", "Doğum günün kutlu olsun", "Sağ olasın"):
            self.assertFalse(cizdi(s, cizilen), s)
            self.assertNotIn("format", self.giden(), s)

    def test_cizim_isteginde_modelden_yalniz_tarif_istenir(self):
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        self.sohbet({"role": "user", "content": "Selam"}, {"role": "assistant", "content": "Selam!"},
                    {"role": "user", "content": "Uzayda bir kedi çiz"})
        g = self.giden()
        self.assertEqual(g["format"]["required"], ["english_description"])
        self.assertEqual(g["messages"], [{"role": "system", "content": sunucu.AYAR["tarif_kural"]},
                                         {"role": "user", "content": "Request in Turkish: Uzayda bir kedi çiz\n"
                                                                      "Write the description in English."}])
        self.assertFalse(g["think"])

    def test_bozuk_tarifte_kullanicinin_sozu_cizilir(self):
        for bozuk in ('{"english_description": "a ca', '{"english_description": " "}', "[]", '{"english_description": 5}'):
            SahteOllama.cevaplar = [{"content": bozuk}]
            self.sohbet({"role": "user", "content": "Uzayda bir kedi çiz"})
            self.assertEqual(self.cizer.istenen.pop(), "Uzayda bir kedi çiz", bozuk)

    def test_indirmeden_once_modele_sorulmaz(self):
        self.cizer.hal = "yok"
        self.sohbet({"role": "user", "content": "Uzayda bir kedi çiz"}, onay="hayir")
        self.assertEqual([y for y, _ in SahteOllama.istekler if y == "/api/chat"], [])

    def test_model_araci_kendisi_cagirirsa(self):
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        _, soz = self.sohbet({"role": "user", "content": "Bana bir şey çiz"})
        self.assertIn("tools", self.giden())
        self.assertEqual(self.cizer.istenen, ["a cat"])
        self.assertIn("Çizdim", soz)

    def test_cizim_olay_ve_sabit_soz(self):
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat in space")]
        olaylar, soz = self.sohbet({"role": "user", "content": "Uzayda bir kedi çiz"})
        self.assertEqual(self.cizer.istenen, ["a cat in space"])
        self.assertIn({"olay": "resim", "ad": "Tini 2026-12-25 18.37.12.png", "tarif": "a cat in space"}, olaylar)
        self.assertTrue(any("%50" in o.get("metin", "") for o in olaylar))
        self.assertIn("Çizdim", soz)
        self.assertEqual(self.acilan, [])
        self.assertEqual(len([1 for y, _ in SahteOllama.istekler if y == "/api/chat"]), 1)

    def test_sesle_istenince_resim_acilir(self):
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        self.sohbet({"role": "user", "content": "Kedi çiz"}, sesli=True)
        self.assertEqual(self.acilan, [("xdg-open", str(self.kok / "Resimler/Tini/Tini 2026-12-25 18.37.12.png"))])

    def test_cizilen_resim_verilir(self):
        d = self.kok / "Resimler/Tini"
        d.mkdir(parents=True)
        (d / "Tini 2026-12-25 18.37.12.png").write_bytes(b"png")
        self.assertEqual(self.iste("/resim/Tini%202026-12-25%2018.37.12.png"), (200, b"png"))

    def test_cizim_hatasi_soylenir(self):
        self.cizer.hata = "Resmi çizemedim."
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        olaylar, soz = self.sohbet({"role": "user", "content": "Kedi çiz"})
        self.assertEqual(soz, "Resmi çizemedim.")
        self.assertNotIn("resim", [o["olay"] for o in olaylar])

    def test_cizim_izin_ister_ve_indirir(self):
        self.cizer.hal = "yok"
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        olaylar, soz = self.sohbet({"role": "user", "content": "Kedi çiz"}, onay="evet")
        soru = next(o for o in olaylar if o["olay"] == "onay")
        self.assertIn("5,2 GB", soru["metin"])
        self.assertIsNone(soru["hep"])
        self.assertEqual((self.cizer.indirilen, self.cizer.istenen), (1, []))
        self.assertIn("başladım", soz)
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        _, soz = self.sohbet({"role": "user", "content": "Kedi çiz"})
        self.assertIn("iniyor", soz)
        self.assertEqual(self.cizer.indirilen, 1)

    def test_izin_yoksa_indirmez(self):
        self.cizer.hal = "yok"
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        _, soz = self.sohbet({"role": "user", "content": "Kedi çiz"}, onay="hayir")
        self.assertEqual(self.cizer.indirilen, 0)
        self.assertIn("indirmedim", soz)

    def test_engel_varsa_sormaz(self):
        self.cizer.hal, self.cizer.engel = "yok", "Daha yeni bir Linux gerekiyor."
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat")]
        olaylar, soz = self.sohbet({"role": "user", "content": "Kedi çiz"})
        self.assertEqual(soz, "Daha yeni bir Linux gerekiyor.")
        self.assertNotIn("onay", [o["olay"] for o in olaylar])

    def test_bos_tarif(self):
        SahteOllama.cevaplar = [arac("resim_ciz")]
        _, soz = self.sohbet({"role": "user", "content": "Çiz"})
        self.assertEqual(self.cizer.istenen, [])
        self.assertTrue(soz)

    def test_baska_isle_birlikte(self):
        SahteOllama.cevaplar = [
            {"content": "", "tool_calls": arac("resim_ciz", tarif="a cat")["tool_calls"] + arac("hesapla", islem="2+2")["tool_calls"]},
            {"content": "Çizdim, sonuç da 4."}]
        _, soz = self.sohbet({"role": "user", "content": "Kedi çiz, 2+2 kaç"})
        self.assertEqual(soz, "Çizdim, sonuç da 4.")
        self.assertEqual([m["tool_name"] for m in self.giden()["messages"] if m["role"] == "tool"], ["resim_ciz", "hesapla"])

    def test_cizerken_ikinci_soru(self):
        self.cizer.mesgul, self.cizer.yuzde = True, 40
        _, soz = self.sohbet({"role": "user", "content": "Selam"})
        self.assertIn("çiziyorum", soz)
        sunucu.modeli_isit()
        self.assertEqual(SahteOllama.istekler, [])
        kod, _ = self.iste("/v1/chat/completions", {"messages": [{"role": "user", "content": "x"}]},
                           Authorization="Bearer " + anahtar.oku()["anahtar"])
        self.assertEqual(kod, 503)

    def test_api_cizim_araci_yok(self):
        SahteOllama.cevaplar = [arac("resim_ciz", tarif="a cat"), {"content": "Olmadı."}]
        kod, govde = self.iste("/v1/chat/completions", {"messages": [{"role": "user", "content": "Kedi çiz"}]},
                               Authorization="Bearer " + anahtar.oku()["anahtar"])
        self.assertEqual(kod, 200, govde)
        self.assertNotIn("resim_ciz", json.dumps(self.giden(0)["tools"]))
        self.assertEqual(self.cizer.istenen, [])

    def test_cizilen_resim_gecmiste_arac_cagrisi_olur(self):
        SahteOllama.cevaplar = [{"content": "Tamam"}]
        self.sohbet({"role": "user", "content": "Kedi çiz"},
                    {"role": "assistant", "content": "Çizdim!", "resim": {"ad": "x", "tarif": "a cat"}},
                    {"role": "user", "content": "Şapka da ekle"})
        m = self.giden()["messages"][1:]
        self.assertEqual([x["role"] for x in m], ["user", "assistant", "tool", "assistant", "user"])
        self.assertEqual(m[1]["tool_calls"][0]["function"], {"name": "resim_ciz", "arguments": {"tarif": "a cat"}})

    def test_cizim_yonetimi(self):
        for yol in ("/api/durum", "/api/modeller"):
            self.assertEqual(json.loads(self.iste(yol)[1])["cizim"]["hal"], "hazir", yol)
        self.cizer.hal = "yok"
        self.assertEqual(json.loads(self.iste("/api/cizim", {"is": "indir"})[1])["cizim"]["hal"], "iniyor")
        self.assertEqual(json.loads(self.iste("/api/cizim", {"is": "durdur"})[1])["cizim"]["hal"], "yok")
        kod, govde = self.iste("/api/cizim", {"is": "sil"})
        self.assertEqual((kod, json.loads(govde)["hata"]), (409, "Şu an resim çiziyorum. Bitince silebilirsin."))
        self.assertEqual(self.iste("/api/cizim", {"is": "x"})[0], 400)


if __name__ == "__main__":
    unittest.main()
