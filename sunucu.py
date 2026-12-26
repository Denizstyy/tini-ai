#!/usr/bin/env python3
"""Tini AI: yerel sohbet sunucusu.

Yazılı sohbet ve izinler yalnızca bu bilgisayardan kullanılır. /v1/ altındaki
OpenAI uyumlu API ise API anahtarıyla, istenirse aynı ağdaki cihazlardan da kullanılır.
"""
import base64
import datetime
import http.client
import json
import os
import re
import secrets
import signal
import subprocess
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

import anahtar
import araclar
import cizer
import defter
import hatirlatici
import notlar
import secimler
import sozler
import zihinler

KOK = Path(__file__).resolve().parent
PORT = int(os.environ.get("TINI_PORT", "3939"))
OLLAMA_PORT = int(os.environ.get("TINI_OLLAMA_PORT", "11439"))
OLLAMA = f"http://127.0.0.1:{OLLAMA_PORT}"
IZINLI_HOST = {f"127.0.0.1:{PORT}", f"localhost:{PORT}"}
AYAR = secimler.ayarlar()
EN_BUYUK_ISTEK = 1_000_000
GORSELLER = KOK / "gorseller"  # Yazılı sohbette eklenen resimler
GORSEL_ADI = defter.GORSEL_ADI
EN_BUYUK_GORSEL = 4_000_000
EN_COK_GORSEL = 100
DEFTER = defter.Defter(KOK / "sohbet.json")
HATIRLATICILAR = hatirlatici.Hatirlaticilar(KOK / "hatirlaticilar.json")
NOTLAR = notlar.Notlar(KOK / "notlar.json", en_cok=200, uzunluk=1000)
HAFIZA = notlar.Notlar(KOK / "hafiza.json", en_cok=20, uzunluk=160)  # Her cevapta modele gider, kısa kalmalı.
SOZLER = sozler.Sozler(HATIRLATICILAR, NOTLAR, HAFIZA)
KISISEL, KISISEL_TANIM = sozler.araclar(SOZLER, araclar._)
CALAN = []  # Zamanı gelen son hatırlatıcılar; maskot buradan alıp söyler.
ONAYLAR = {}  # Ekranda cevap bekleyen izinler


def ollama_baslat():
    ortam = dict(
        os.environ,
        OLLAMA_HOST=f"127.0.0.1:{OLLAMA_PORT}",
        OLLAMA_MODELS=str(KOK / "modeller"),
        OLLAMA_NUM_PARALLEL="1",
        OLLAMA_MAX_LOADED_MODELS="1",
        OLLAMA_FLASH_ATTENTION="1",
        OLLAMA_KV_CACHE_TYPE="q8_0",  # Yarı bellek: küçük kartta modelin daha çoğu karta sığar.
        OLLAMA_NO_CLOUD="1",
        OLLAMA_NOPRUNE="1",
    )
    with open(KOK / "ollama.log", "ab") as kayit:
        return subprocess.Popen(
            [str(KOK / "ollama/bin/ollama"), "serve"],
            env=ortam, stdout=kayit, stderr=kayit, start_new_session=True,
        )


def ollama_iste(yol, veri=None, sure=5, yontem=None):
    govde = None if veri is None else json.dumps(veri).encode()
    istek = urllib.request.Request(
        OLLAMA + yol, data=govde, headers={"Content-Type": "application/json"}, method=yontem)
    try:
        return urllib.request.urlopen(istek, timeout=sure)
    except urllib.error.URLError:
        raise
    except (OSError, http.client.HTTPException) as h:  # Bağlantı kurulduktan sonra koptu.
        raise urllib.error.URLError(h) from h


def cevap_satirlari(akis):
    """Modelin cevabı. Motor cevabın ortasında kapanırsa bu, "kullanıcı durdurdu" sanılmamalı."""
    try:
        for satir in akis:
            yield json.loads(satir)
    except (OSError, ValueError, http.client.HTTPException) as h:
        raise urllib.error.URLError(f"cevap yarıda kesildi ({h})") from h


def motoru_koru(motor, kapaniyor):
    """Motor kendiliğinden kapanırsa (çoğu zaman bellek yetmediğinden) yeniden başlatır. motor: [süreç]."""
    bekle = 1
    while True:
        basladi = time.time()
        motor[0].wait()
        bekle = 1 if time.time() - basladi > 300 else min(60, bekle * 2)
        if kapaniyor.wait(bekle):
            return
        print(time.strftime("%H:%M:%S"), "Model motoru kapandı, yeniden başlatılıyor.", file=sys.stderr, flush=True)
        try:
            motor[0] = ollama_baslat()
        except OSError as h:
            print("Motor başlatılamadı:", h, file=sys.stderr, flush=True)
        if kapaniyor.is_set():  # Tam bu sırada Kapat'a basıldı.
            return motor[0].terminate()


def hatirlat(simdi=None):
    """Zamanı gelen hatırlatıcıları bildirir, sohbete yazar ve maskota bırakır."""
    simdi = simdi or datetime.datetime.now()
    for k in HATIRLATICILAR.gelenler(simdi):
        metin = hatirlatici.soz(k, simdi)
        DEFTER.ekle(metin)
        CALAN.append({"no": secrets.token_hex(8), "metin": metin, "an": time.time(),
                      "alarm": k["tur"] == "alarm" and simdi - k["zaman"] <= hatirlatici.GEC})
        del CALAN[:-20]
        try:
            araclar.bildir(metin)
        except Exception as h:  # Bildirim hizmeti yoksa sohbette ve seste yine çıkar.
            print("Bildirim gösterilemedi:", h, file=sys.stderr, flush=True)


def saate_bak():
    while True:
        try:
            hatirlat()
        except Exception as h:
            print("Hatırlatıcılara bakılamadı:", repr(h), file=sys.stderr, flush=True)
        time.sleep(1)


def defterler():
    """Yazılı sohbetteki Notlar penceresi için: hatırlatıcılar, notlar ve akılda tutulanlar."""
    return {"hatirlaticilar": [{"no": k["no"], "metin": k["metin"], "ne_zaman": SOZLER.ne_zaman(k)} for k in HATIRLATICILAR.hepsi()],
            "notlar": NOTLAR.hepsi(), "hafiza": HAFIZA.hepsi()}


def uyan():
    """Ollama açılınca seçilen modeli hazırlar."""
    for _ in range(60):
        try:
            ollama_iste("/api/version").close()
            break
        except OSError:
            time.sleep(0.5)
    try:
        SECICI.basla()
    except (OSError, ValueError, KeyError) as h:
        print("Modellere bakılamadı:", h, file=sys.stderr, flush=True)
    CIZER.basla()
    modeli_isit()


def modeli_isit():
    """Modeli belleğe alır; böylece ilk cevap beklemez."""
    if CIZER.mesgul:
        return  # Kart çizime ayrıldı; çizim bitince yeniden çağrılır.
    try:
        ollama_iste("/api/generate", {
            "model": AYAR["model"], "keep_alive": AYAR["bellekte_tut"],
            "options": AYAR["secenekler"], "stream": False}, sure=600).close()
    except OSError as h:
        print("Model ısıtılamadı:", h, file=sys.stderr, flush=True)


def zihni_bosalt():
    """Modeli bellekten çıkarır; ekran kartı ve bellek çizime kalır."""
    try:
        ollama_iste("/api/generate", {"model": AYAR["model"], "keep_alive": 0, "stream": False}, sure=60).close()
        for _ in range(60):
            with ollama_iste("/api/ps") as y:
                if not json.load(y)["models"]:
                    return
            time.sleep(0.5)
    except (OSError, ValueError, KeyError) as h:
        print("Model bellekten çıkarılamadı:", h, file=sys.stderr, flush=True)


SECICI = zihinler.Secici(AYAR, ollama_iste, modeli_isit, KOK / "modeller")
CIZER = cizer.Cizer(KOK / "cizim", araclar.resim_klasoru, zihni_bosalt, SECICI.donanim)
RESIM_CIZ = araclar._(
    "resim_ciz", "Resim çizer. Kullanıcı resim, çizim, logo, afiş ya da duvar kağıdı yapmanı isterse kullan. "
    "Çıplaklık içeren ya da gerçek bir kişiyi aşağılayan resim çizme.",
    tarif="Resmin İngilizce ve ayrıntılı tarifi: ne var, nerede, hangi tarzda")

SAYILAR = {"sıfır": 0, "bir": 1, "iki": 2, "üç": 3, "dört": 4, "beş": 5, "altı": 6, "yedi": 7, "sekiz": 8,
           "dokuz": 9, "on": 10, "yirmi": 20, "otuz": 30, "kırk": 40, "elli": 50, "altmış": 60,
           "yetmiş": 70, "seksen": 80, "doksan": 90, "yüz": 100}
_S = "|".join(sorted(SAYILAR, key=len, reverse=True))
YUZDE = re.compile(rf"\byüzde ({_S})(?: ({_S}))?(?=(?:[yn]?[aeıiuü]|[dt][ae]n?)?\b)", re.I)


def yuzdeleri_yaz(metin):
    """'yüzde otuz beşe' -> 'yüzde 35e'. Küçük model yazıyla sayıları karıştırıyor."""
    return YUZDE.sub(lambda m: f"yüzde {sum(SAYILAR[x.lower()] for x in m.groups() if x)}", metin)


SORU = re.compile(r"\b(neden|niye|niçin|kaç\w*|hangi\w*|hesapla\w*|mantık\w*|karşılaştır\w*|açıkla\w*|çöz\w*|"
                  r"fark\w*|yoksa|sence|gerek\w*|mıyım|miyim|muyum|müyüm|nasıl (?:çalış|yap|ol)\w*)\b|"
                  r"\bm[ıiuü]\b.*\bm[ıiuü]\b", re.I)
IS = re.compile(r"\b(aç|açar|açsana|kapat\w*|oynat\w*|durdur\w*|çal|bul|bulsana|ara|arar|arasana|yükselt|kıs|getir|"
                r"hava|derece|boş yer|fıkra)\b", re.I)


CIZ = re.compile(r"\bçiz(?:sene|elim|in|iver|er mis\w+|ebilir mis\w+|men\w* ist\w+)?\b|"
                 r"\b(?:resi?m(?!en)\w*|görsel\w*|çizim\w*|logo\w*|afiş\w*|poster\w*|illüstrasyon\w*|karikatür\w*|avatar\w*)(?:\s+\w+){0,2}\s+"
                 r"(?:yap|yapsana|yapıver|yapar mıs\w+|yapabilir mis\w+|tasarla\w*|oluştur\w*|üret\w*|hazırla\w*)\b|"
                 r"\bduvar kağıdı\b.*\b(?:yap|yapsana|yapar mıs\w+|tasarla\w*|oluştur\w*|üret\w*|hazırla\w*)\b", re.I)
CIZ_DEGIL = re.compile(r"\b(?:bunu|şunu|onu|çizdiğin\w*|fotoğraf\w*)\b.*\bduvar kağıdı\b|\b(nasıl|klasör\w*|dosya\w*|göster\w*|indir\w*|sil|gönder\w*)\b", re.I)
# "Duvar kağıdını deniz.jpg yap": resim zaten var, yenisi çizilmez.
VAR_OLAN = re.compile(r"\.(?:jpe?g|png|webp|svg)\b|\bresmi(?:ni)? duvar kağıdı\b|\bduvar kağıd(?:ın|ım)\w+", re.I)
KONUSUZ = re.compile(r"\b(tini|sen|bana|bir|şey|de|da|resim|resmi|çizim|görsel|lütfen|hadi|haydi|"
                     r"tekrar|yeniden|daha|onu|bunu|şunu|duvar kağıdı)\b", re.I)


# Çizilen resimden hemen sonra: "kedi şapka taksın", "yanına köpek ekle", "yeniden yap".
DEGISTIR = re.compile(r"\b(?:olsun|taksın|giysin|tutsun|dursun|otursun|baksın|gülsün|uçsun|binsin|beğenmedim|"
                      r"(?:yeniden|tekrar|bir daha) (?:yap|çiz|dene)\w*|"
                      r"(?:yanına|arkasına|önüne|üstüne|üzerine|altına|başına|eline|içine|arka plana)\b.*\b(?:ekle|koy|yap)\w*|"
                      r"(?:rengi|arka plan|tarzı)\w*\b.*\b(?:değiştir|yap)\w*)\b", re.I)
DEGISTIR_DEGIL = re.compile(r"\b(?:alarm|hatırlat|sayaç|takvim|liste|ses|müzi|şarkı|tema|kutlu|sağ ol|geçmiş olsun|afiyet)", re.I)


AYNI = re.compile(r"\b(?:aynı|bu|o)\b", re.I)
TARIF = {"type": "object", "properties": {"english_description": {"type": "string"}}, "required": ["english_description"]}


def degisiklik_mi(metin):
    return bool(DEGISTIR.search(metin) and not DEGISTIR_DEGIL.search(metin)
                and not CIZ_DEGIL.search(metin) and not IS.search(metin) and not VAR_OLAN.search(metin))


def cizim_istegi_mi(metin):
    """"Uzayda bir kedi çiz" gibi ne çizileceği belli bir istek mi? Küçük modeller araçla çizmek yerine
    "çizdim" diyebiliyor; bu isteklerde onlara yalnızca tarif yazdırılır, çizimi Tini başlatır."""
    if not CIZ.search(metin) or CIZ_DEGIL.search(metin) or IS.search(metin) or SORU.search(metin):
        return False
    if VAR_OLAN.search(metin) and not re.search(r"\bçiz(?!di)", metin, re.I):
        return False
    kalan = re.sub(r"\b(çiz|yap)\w*( m[ıi]s\w+)?", " ", KONUSUZ.sub(" ", metin), flags=re.I)
    return bool(re.search(r"\w{2}", kalan))


def dusunsun_mu(metin):
    """Gerçek sorularda düşünür, iş isteklerinde ve sohbette hemen cevap verir."""
    if AYAR["derin_dusunme"] != "otomatik":
        return bool(AYAR["derin_dusunme"])
    return bool(SORU.search(metin) or len(re.findall(r"\d+", metin)) > 1) and not IS.search(metin)


def mesajlari_temizle(ham):
    """Sohbeti ya da API'den gelen geçmişi doğrular ve son mesajlarla sınırlar."""
    if not isinstance(ham, list):
        raise ValueError("mesajlar bir liste olmalı")
    temiz = []
    for m in ham:
        if (not isinstance(m, dict) or m.get("role") not in ("user", "assistant")
                or not isinstance(m.get("content"), str)):
            raise ValueError("geçersiz mesaj")
        yeni = {"role": m["role"], "content": yuzdeleri_yaz(m["content"])}
        if m["role"] == "user" and GORSEL_ADI.fullmatch(str(m.get("gorsel"))):
            yeni |= {"gorsel": m["gorsel"], "content": yeni["content"].strip() or "Bu resimde ne var?"}
        if m["role"] == "assistant" and isinstance(m.get("resim"), dict):
            yeni["tarif"] = str(m["resim"].get("tarif", ""))[:1500]
        if yeni["content"].strip():
            temiz.append(yeni)
    if not temiz or temiz[-1]["role"] != "user":
        raise ValueError("son mesaj kullanıcıdan olmalı")
    return temiz[-AYAR["hatirlanan_mesaj"]:]


def gorselleri_ekle(mesajlar):
    """Mesajları modelin biçimine çevirir: son iki resmi ekler, çizilen resimleri araç çağrısı olarak gösterir.
    İkinci sonuç: modele en az bir resim gidiyor mu."""
    sonuc, kalan = [], 2
    for m in reversed(mesajlar):
        yeni = {"role": m["role"], "content": m["content"]}
        if "gorsel" in m and kalan:
            kalan -= 1
            try:
                yeni["images"] = [base64.b64encode((GORSELLER / m["gorsel"]).read_bytes()).decode()]
            except OSError:
                yeni["content"] += "\n(Bu mesajdaki resim artık yok.)"
        sonuc.append(yeni)
        if m.get("tarif"):  # Ters sırada ekleniyor.
            sonuc += [{"role": "tool", "tool_name": "resim_ciz", "content": "Resim çizildi."},
                      {"role": "assistant", "content": "", "tool_calls": [
                          {"function": {"name": "resim_ciz", "arguments": {"tarif": m["tarif"]}}}]}]
    return sonuc[::-1], any("images" in m for m in sonuc)


def modeller():
    return SECICI.liste() | {"cizim": CIZER.durum()}


def api_mesajlari(ham):
    """OpenAI biçimindeki mesajları Tini'nin biçimine çevirir; sistem mesajlarını ayırır."""
    if not isinstance(ham, list):
        raise ValueError("messages bir liste olmalı")
    ek, sohbet = [], []
    for m in ham:
        if not isinstance(m, dict):
            raise ValueError("geçersiz mesaj")
        icerik = m.get("content")
        if isinstance(icerik, list):  # [{"type": "text", "text": ...}, ...]
            icerik = "\n".join(p.get("text", "") for p in icerik if isinstance(p, dict) and p.get("type") == "text")
        if icerik is None:
            icerik = ""
        if not isinstance(icerik, str):
            raise ValueError("content yazı olmalı")
        if m.get("role") in ("system", "developer"):
            ek.append(icerik)
        elif m.get("role") in ("user", "assistant"):
            sohbet.append({"role": m["role"], "content": icerik})
        # Araç mesajları atlanır: API'de dışarıdan araç tanımı kullanılmaz.
    return "\n".join(ek).strip()[:4000], sohbet


class Istek(BaseHTTPRequestHandler):
    def log_message(self, *_):
        pass

    def izinli(self):
        # Ağdaki başka cihazları ve başka web sitelerini engeller.
        kaynak = self.headers.get("Origin")
        return (self.client_address[0] in ("127.0.0.1", "::1", "::ffff:127.0.0.1")
                and self.headers.get("Host") in IZINLI_HOST
                and (kaynak is None or kaynak.removeprefix("http://") in IZINLI_HOST))

    def yanitla(self, kod, govde, tur="application/json; charset=utf-8"):
        if not isinstance(govde, bytes):
            govde = json.dumps(govde, ensure_ascii=False).encode()
        self.send_response(kod)
        self.send_header("Content-Type", tur)
        self.send_header("Content-Length", str(len(govde)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(govde)

    def do_GET(self):
        if self.path.startswith("/v1/"):
            return self.api("GET")
        if not self.izinli():
            return self.yanitla(403, {"hata": "izin yok"})
        if self.path == "/":
            return self.yanitla(200, (KOK / "arayuz/index.html").read_bytes(),
                                "text/html; charset=utf-8")
        if self.path == "/maskot.svg":
            return self.yanitla(200, (KOK / "arayuz/maskot.svg").read_bytes(),
                                "image/svg+xml")
        if self.path == "/simge.svg":
            return self.yanitla(200, (KOK / "simge.svg").read_bytes(), "image/svg+xml")
        if self.path == "/api/durum":
            return self.yanitla(200, self.durum())
        if self.path == "/api/calan":
            return self.yanitla(200, [k for k in CALAN if time.time() - k["an"] < 600])
        if self.path == "/api/defterler":
            return self.yanitla(200, defterler())
        if self.path == "/api/modeller":
            return self.yanitla(200, modeller())
        if self.path.split("?")[0] == "/api/gecmis":
            surum = urllib.parse.parse_qs(urllib.parse.urlsplit(self.path).query).get("surum", [""])[0]
            return self.yanitla(200, DEFTER.oku(surum))
        if self.path.startswith(("/gorsel/", "/resim/")):
            return self.resmi_ver(*self.path[1:].split("/", 1))
        self.yanitla(404, {"hata": "bulunamadı"})

    def resmi_ver(self, tur, ad):
        """Yazılı sohbete eklenen (gorsel) ya da Tini'nin çizdiği (resim) dosya."""
        ad = urllib.parse.unquote(ad)
        try:
            if tur == "gorsel" and GORSEL_ADI.fullmatch(ad):
                return self.yanitla(200, (GORSELLER / ad).read_bytes(), "image/jpeg")
            if tur == "resim" and cizer.resim_adi_mi(ad):
                return self.yanitla(200, (araclar.resim_klasoru() / ad).read_bytes(), "image/png")
        except FileNotFoundError:
            pass
        self.yanitla(404, {"hata": "resim yok"})

    def gorsel_al(self):
        """Yazılı sohbette eklenen resmi saklar. Tarayıcı onu küçültüp JPEG olarak yollar."""
        try:
            uzunluk = int(self.headers.get("Content-Length", 0))
        except ValueError:
            uzunluk = -1
        if not 0 < uzunluk <= EN_BUYUK_GORSEL:
            return self.yanitla(413, {"hata": "resim çok büyük"})
        veri = self.rfile.read(uzunluk)
        if self.headers.get("Content-Type") != "image/jpeg" or not veri.startswith(b"\xff\xd8\xff"):
            return self.yanitla(400, {"hata": "bu bir resim değil"})
        GORSELLER.mkdir(exist_ok=True)
        for eski in sorted(GORSELLER.iterdir(), key=lambda p: p.stat().st_mtime, reverse=True)[EN_COK_GORSEL - 1:]:
            eski.unlink(missing_ok=True)
        ad = secrets.token_hex(16) + ".jpg"
        (GORSELLER / ad).write_bytes(veri)
        self.yanitla(200, {"ad": ad})

    def durum(self):
        sonuc = {"hazir": False, "model": AYAR["model"], "model_adi": zihinler.ad(AYAR["model"]),
                 "gpu": None, "inen": SECICI.inen(), "cizim": CIZER.durum()}
        try:
            with ollama_iste("/api/tags") as y:
                adlar = {m["name"] for m in json.load(y)["models"]}
            sonuc["hazir"] = AYAR["model"] in adlar
            with ollama_iste("/api/ps") as y:
                for m in json.load(y)["models"]:
                    if m["name"] == AYAR["model"] and m.get("size"):
                        sonuc["gpu"] = round(100 * m.get("size_vram", 0) / m["size"])
        except (OSError, ValueError, KeyError):
            pass
        return sonuc

    def do_POST(self):
        if self.path.startswith("/v1/"):
            return self.api("POST")
        if self.izinli() and self.path == "/api/gorsel":
            return self.gorsel_al()
        if not self.izinli() or "application/json" not in self.headers.get("Content-Type", ""):
            return self.yanitla(403, {"hata": "izin yok"})
        try:
            uzunluk = int(self.headers.get("Content-Length", 0))
            if not 0 <= uzunluk <= EN_BUYUK_ISTEK:
                return self.yanitla(413, {"hata": "mesaj çok uzun"})
            veri = json.loads(self.rfile.read(uzunluk) or b"{}")
            if self.path == "/api/kapat":
                self.yanitla(200, {"tamam": True})
                print(time.strftime("%H:%M:%S"), "Kapat'a basıldı:",
                      "yazılı sohbet" if self.headers.get("Origin") else "maskot",
                      file=sys.stderr, flush=True)
                threading.Thread(target=self.server.shutdown).start()
                return
            if self.path == "/api/onay":
                if bekleyen := ONAYLAR.get(str(veri.get("no"))):
                    cevap = veri.get("cevap")
                    if cevap not in ("evet", "hep", "hayir"):
                        cevap = "evet" if veri.get("evet") is True else "hayir"
                    bekleyen["cevap"] = cevap
                    bekleyen["geldi"].set()
                return self.yanitla(200, {"tamam": bool(bekleyen)})
            if self.path == "/api/model":
                return self.model_isi(veri)
            if self.path == "/api/cizim":
                return self.cizim_isi(veri)
            if self.path == "/api/defter-sil":
                kaynak = {"hatirlaticilar": HATIRLATICILAR, "notlar": NOTLAR, "hafiza": HAFIZA}.get(str(veri.get("tur")))
                if not kaynak or not isinstance(veri.get("no"), int):
                    raise ValueError("geçersiz istek")
                kaynak.sil(veri["no"])
                return self.yanitla(200, defterler())
            if self.path == "/api/gecmis-sil":
                for m in DEFTER.sil():
                    if "gorsel" in m:
                        (GORSELLER / m["gorsel"]).unlink(missing_ok=True)
                return self.yanitla(200, {"tamam": True})
            if self.path == "/api/gecmis-tasi":
                DEFTER.tasi(veri.get("mesajlar"))
                return self.yanitla(200, {"tamam": True})
            if self.path != "/api/sohbet":
                return self.yanitla(404, {"hata": "bulunamadı"})
            if "mesajlar" in veri:
                raise ValueError("Tini yenilendi, bu sayfayı da yenile (F5)")
            soz, gorsel = veri.get("soz"), veri.get("gorsel")
            if gorsel is not None and not GORSEL_ADI.fullmatch(str(gorsel)):
                raise ValueError("geçersiz resim")
            if not isinstance(soz, str) or not soz.strip() and not gorsel:
                raise ValueError("mesaj boş")
        except (ValueError, AttributeError) as h:
            return self.yanitla(400, {"hata": str(h)})
        self.sohbet(soz.strip(), gorsel, bool(veri.get("sesli")))

    def model_isi(self, veri):
        """{"is": "sec" | "sil" | "durdur", "kod": ...}: model seçer, siler ya da indirmeyi durdurur."""
        kod = str(veri.get("kod", ""))
        isler = {"sec": lambda: SECICI.sec(kod), "sil": lambda: SECICI.sil(kod), "durdur": SECICI.durdur}
        try:
            isler[veri.get("is")]()
        except KeyError:
            return self.yanitla(400, {"hata": "geçersiz istek"})
        except ValueError as h:
            return self.yanitla(409, {"hata": str(h)})
        except OSError as h:
            print("Model işi olmadı:", h, file=sys.stderr, flush=True)
            return self.yanitla(502, {"hata": "Model motoruna ulaşılamadı. Biraz sonra yeniden dene."})
        self.yanitla(200, modeller())

    def cizim_isi(self, veri):
        """{"is": "indir" | "durdur" | "sil"}: çizim parçalarını indirir, indirmeyi durdurur ya da siler."""
        isler = {"indir": CIZER.indir, "durdur": CIZER.durdur, "sil": CIZER.sil}
        try:
            isler[veri.get("is")]()
        except KeyError:
            return self.yanitla(400, {"hata": "geçersiz istek"})
        except ValueError as h:
            return self.yanitla(409, {"hata": str(h)})
        self.yanitla(200, modeller())

    def yolla(self, olay):
        self.wfile.write(json.dumps(olay, ensure_ascii=False).encode() + b"\n")
        self.wfile.flush()

    def onay_iste(self, metin, hep=None):
        """Kullanıcının cevabını bekler: "evet", "hep" (bir daha sorma) ya da "hayir".
        Cevap gelmezse hayır sayılır. hep: "bir daha sorma" seçeneğinin neyi kapsadığı."""
        no = secrets.token_urlsafe(16)
        ONAYLAR[no] = cevap = {"geldi": threading.Event(), "cevap": "hayir"}
        try:
            self.yolla({"olay": "onay", "no": no, "metin": metin, "hep": hep})
            for _ in range(90):
                if cevap["geldi"].wait(1):
                    return cevap["cevap"]
                self.yolla({"olay": "bekle"})  # Bağlantı koptuysa burada anlaşılır.
            return "hayir"
        finally:
            del ONAYLAR[no]

    def sohbet(self, soz, gorsel, sesli):
        """Yazılı ya da sesli söylenene cevap verir; ikisi de aynı deftere yazılır."""
        soru, no, mesajlar = DEFTER.sor(soz, gorsel)
        parcalar, resim = [], {}

        def yolla(olay):
            if "message" in olay:
                parcalar.append(olay["message"]["content"])
            elif olay.get("olay") == "resim":
                resim.update(ad=olay["ad"], tarif=olay["tarif"])
            self.yolla(olay)
        self.send_response(200)
        self.send_header("Content-Type", "application/x-ndjson; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        try:
            self.yolla({"olay": "kayit", "soru": soru, "cevap": no})
            if not gorsel and (cevap := self.sozden_yap(soz)):
                yolla({"message": {"content": cevap}})
            else:
                self.cevapla(mesajlari_temizle(mesajlar), sesli, yolla, [*araclar.TANIM, *KISISEL_TANIM, RESIM_CIZ],
                             self.onay_iste, hafiza=[k["metin"] for k in HAFIZA.hepsi()])
        except OSError:
            pass  # Kullanıcı durdurdu; bağlantı kapanınca model de durur.
        finally:
            DEFTER.cevapla(soru, no, "".join(parcalar) or ("Çizdim." if resim else ""), resim)

    @staticmethod
    def sozden_yap(soz):
        """Hatırlatıcı, not gibi kalıbı belli işler: modele sorulmaz."""
        try:
            return SOZLER.yap(soz)
        except OSError as h:
            print("Kaydedilemedi:", h, file=sys.stderr, flush=True)
            return "Kaydedemedim. Diskte yer kalmamış olabilir."

    def cevapla(self, mesajlar, sesli, yolla, tanim, onay, ek_sistem="", hafiza=()):
        """Modeli araçlarıyla çalıştırır, her parçayı ve olayı yolla'ya verir."""
        if CIZER.mesgul:  # Model yüklenirse kart ikisine yetmez.
            return yolla({"message": {"content": f"Şu an resim çiziyorum, yüzde {CIZER.yuzde} bitti. Bitince konuşalım."}})
        sistem = AYAR["kisilik"] + time.strftime("\nBugünün tarihi: %d.%m.%Y, saat %H:%M.")
        if hafiza:
            sistem += AYAR["hafiza_kural"] + "".join(f"\n- {h}" for h in hafiza)
        if sesli:
            sistem += AYAR["sesli_kural"]
        istek, yeni_gorsel = mesajlar[-1]["content"], "gorsel" in mesajlar[-1]
        eski = next((m["tarif"] for m in mesajlar[-2:-1] if m.get("tarif")), "")  # Az önce çizilen resim
        dusun = not yeni_gorsel and dusunsun_mu(istek)
        if yeni_gorsel:
            tanim = []  # Araçlar açıkken küçük modeller resme bakmak yerine araç arıyor.
        elif RESIM_CIZ in tanim and (cizim_istegi_mi(istek) or eski and degisiklik_mi(istek)):
            return self.hemen_ciz(istek, eski if degisiklik_mi(istek) or AYNI.search(istek) else "", yolla, onay, sesli)
        elif VAR_OLAN.search(istek):
            tanim = [t for t in tanim if t is not RESIM_CIZ]
        mesajlar, gorselli = gorselleri_ekle(mesajlar)
        if gorselli:
            sistem += AYAR["gorsel_kural"]
        if dusun:
            sistem += AYAR["dusunme_kural"]
        if ek_sistem:
            sistem += "\nBu sohbeti başlatan programın ek talimatı:\n" + ek_sistem
        mesajlar = [{"role": "system", "content": sistem}, *mesajlar]
        model = AYAR["model"]  # Cevabın ortasında model değişmesin.
        try:
            for tur in range(7):
                sonuc = self.bir_tur(model, mesajlar, tanim if tur < 6 else [], dusun and tur == 0, yolla, onay, sesli)
                if sonuc == "boş" and dusun and tur == 0:
                    continue  # Düşünürken sınıra takıldı; bir de hemen cevaplasın.
                if sonuc != "devam":
                    break
        except urllib.error.HTTPError as h:
            yolla({"error": h.read().decode(errors="replace")[:500]})
        except urllib.error.URLError as h:
            yolla({"error": f"Modele ulaşılamadı: {h.reason}"})

    # --- OpenAI uyumlu API: /v1/models ve /v1/chat/completions ---
    def api_hata(self, kod, metin, tur="invalid_request_error"):
        self.yanitla(kod, {"error": {"message": metin, "type": tur}})

    def api(self, yontem):
        gelen = self.headers.get("Authorization", "")
        if not gelen.startswith("Bearer ") or not anahtar.dogru_mu(gelen[7:].strip()):
            print(time.strftime("%H:%M:%S"), "API: yanlış anahtar,", self.client_address[0],
                  file=sys.stderr, flush=True)
            return self.api_hata(401, "API anahtarı yanlış ya da eksik.", "invalid_api_key")
        if yontem == "GET" and self.path == "/v1/models":
            return self.yanitla(200, {"object": "list", "data": [
                {"id": "tini", "object": "model", "created": 0, "owned_by": "tini"}]})
        if yontem != "POST" or self.path != "/v1/chat/completions":
            return self.api_hata(404, "Böyle bir adres yok.")
        try:
            uzunluk = int(self.headers.get("Content-Length", 0))
            if not 0 < uzunluk <= EN_BUYUK_ISTEK:
                return self.api_hata(413, "İstek boş ya da çok büyük.")
            veri = json.loads(self.rfile.read(uzunluk))
            ek, ham = api_mesajlari(veri.get("messages"))
            mesajlar = mesajlari_temizle(ham)
        except (ValueError, AttributeError, TypeError) as h:
            return self.api_hata(400, str(h))
        if CIZER.mesgul:
            return self.api_hata(503, "Tini şu an resim çiziyor. Biraz sonra yeniden dene.", "server_error")
        print(time.strftime("%H:%M:%S"), "API isteği:", self.client_address[0], file=sys.stderr, flush=True)
        # Ekrandan izin isteyen araçlar (komut, dosya yazma, Discord) API'de hiç yoktur.
        tanim = [t for t in araclar.TANIM if t["function"]["name"] not in araclar.ONAY]
        kimlik, zaman = "chatcmpl-" + secrets.token_hex(12), int(time.time())

        def reddet(metin, hep=None):
            return "hayir"

        def parca(delta, bitis=None):
            return {"id": kimlik, "object": "chat.completion.chunk", "created": zaman, "model": "tini",
                    "choices": [{"index": 0, "delta": delta, "finish_reason": bitis}]}

        if veri.get("stream") is True:
            self.send_response(200)
            self.send_header("Content-Type", "text/event-stream; charset=utf-8")
            self.send_header("Cache-Control", "no-store")
            self.end_headers()

            def gonder(v):
                self.wfile.write(b"data: " + json.dumps(v, ensure_ascii=False).encode() + b"\n\n")
                self.wfile.flush()

            def yolla(olay):
                if "message" in olay:
                    gonder(parca({"content": olay["message"]["content"]}))
                elif "error" in olay:
                    gonder({"error": {"message": olay["error"], "type": "server_error"}})
            try:
                gonder(parca({"role": "assistant", "content": ""}))
                self.cevapla(mesajlar, False, yolla, tanim, reddet, ek)
                gonder(parca({}, "stop"))
                self.wfile.write(b"data: [DONE]\n\n")
                self.wfile.flush()
            except OSError:
                pass
            return
        metin, hatalar = [], []

        def topla(olay):
            if "message" in olay:
                metin.append(olay["message"]["content"])
            elif "error" in olay:
                hatalar.append(olay["error"])
        self.cevapla(mesajlar, False, topla, tanim, reddet, ek)
        if hatalar and not metin:
            return self.api_hata(502, hatalar[0], "server_error")
        self.yanitla(200, {"id": kimlik, "object": "chat.completion", "created": zaman, "model": "tini",
                           "choices": [{"index": 0, "finish_reason": "stop",
                                        "message": {"role": "assistant", "content": "".join(metin)}}],
                           "usage": {"prompt_tokens": 0, "completion_tokens": 0, "total_tokens": 0}})

    def hemen_ciz(self, istek, eski, yolla, onay, sesli):
        """Ne çizileceği belliyse modele yalnızca tarifi yazdırır. eski: değiştirilecek resmin tarifi ya da boş."""
        tarif = istek
        if CIZER.durum()["hal"] == "hazir":
            soru = f"Previous picture: {eski}\nChange wanted now: {istek}" if eski else f"Request in Turkish: {istek}"
            try:
                with ollama_iste("/api/chat", {
                        "model": AYAR["model"], "stream": False, "think": False, "format": TARIF,
                        "keep_alive": AYAR["bellekte_tut"], "options": AYAR["secenekler"] | {"num_predict": 400, "temperature": 0.4},
                        "messages": [{"role": "system", "content": AYAR["tarif_kural"]},
                                     {"role": "user", "content": soru + "\nWrite the description in English."}]}, sure=300) as y:
                    yazilan = json.loads(json.load(y)["message"]["content"])["english_description"]
                tarif = yazilan.strip() or istek
            except urllib.error.HTTPError as h:
                return yolla({"error": h.read().decode(errors="replace")[:500]})
            except urllib.error.URLError as h:
                return yolla({"error": f"Modele ulaşılamadı: {h.reason}"})
            except (ValueError, KeyError, TypeError, AttributeError):  # Tarif bozuk: kullanıcının sözüyle çizilir.
                tarif = f"{eski} {istek}".strip()
        sonuc = self.resim_ciz(tarif, yolla, onay, sesli)
        print(time.strftime("%H:%M:%S"), "Çizim isteği ->", sonuc[:80], file=sys.stderr, flush=True)
        yolla({"message": {"content": sonuc}})

    def resim_ciz(self, tarif, yolla, onay, sesli):
        """Resmi çizer, gerekirse önce indirmek için izin ister. Kullanıcıya söylenecek sözü döndürür."""
        tarif = str(tarif or "").strip()[:1500]
        if not tarif:
            return "Ne çizeceğimi anlayamadım. Biraz daha anlatır mısın?"
        d = CIZER.durum()
        if d["hal"] == "iniyor":
            return f"Çizim parçaları hâlâ iniyor, yüzde {d['yuzde']} oldu. Bitince haber veririm."
        if d["hal"] == "yok":
            if d["engel"]:
                return d["engel"]
            if onay(f"Resim çizmem için bir kez {d['boy_yazi']} indirmem gerekiyor. İndireyim mi?\n\n"
                    "Resimler senin bilgisayarında çizilir, hiçbir yere gönderilmez. "
                    "Sonra Model bölümünden silebilirsin.") != "evet":
                return "Tamam, indirmedim. Fikrin değişirse yine iste."
            try:
                CIZER.indir()
            except ValueError as h:
                return str(h)
            return (f"İndirmeye başladım, {d['boy_yazi']} inecek. Bitince haber veririm, o zaman yeniden iste. "
                    "Bu arada sohbet edebiliriz.")
        ek = ". Uygun ekran kartın olmadığı için dakikalar sürebilir" if CIZER.yavas else ""
        try:
            ad = CIZER.ciz(tarif, lambda yuzde: yolla({"olay": "arac", "metin": f"Çiziyorum, %{yuzde}{ek}"}))
        except ValueError as h:
            return str(h)
        finally:
            threading.Thread(target=modeli_isit, name="isit", daemon=True).start()
        yolla({"olay": "resim", "ad": ad, "tarif": tarif})
        if sesli:
            araclar.baslat("xdg-open", str(araclar.resim_klasoru() / ad))
        return "Çizdim, işte burada! Resimler içindeki Tini klasörüne de kaydettim."

    def bir_tur(self, model, mesajlar, tanim, dusun, yolla, onay, sesli=False):
        """Modelin bir cevabını iletir, istediği araçları çalıştırır. "devam", "bitti" veya "boş" döner."""
        soz, cagrilar = "", []
        with ollama_iste("/api/chat", {
                "model": model, "messages": mesajlar, "tools": tanim, "stream": True,
                "think": dusun, "keep_alive": AYAR["bellekte_tut"],
                "options": AYAR["secenekler"] | {"num_predict": 2500 if dusun else 1200}}, sure=300) as akis:
            for v in cevap_satirlari(akis):
                if v.get("error"):
                    yolla({"error": v["error"]})
                    return "bitti"
                m = v.get("message", {})
                cagrilar += m.get("tool_calls") or []
                if m.get("content"):
                    soz += m["content"]
                    yolla({"message": {"content": m["content"]}})
        if not cagrilar:
            return "bitti" if soz.strip() else "boş"
        mesajlar.append({"role": "assistant", "content": soz, "tool_calls": cagrilar})
        sunulan = {t["function"]["name"] for t in tanim}
        for c in cagrilar[:4]:
            ad, girdi = c["function"]["name"], c["function"].get("arguments") or {}
            if ad == "resim_ciz" and ad in sunulan:
                sonuc = self.resim_ciz(girdi.get("tarif"), yolla, onay, sesli)
                if len(cagrilar) == 1:  # Sonucu söylemek için modeli yeniden beklemeye gerek yok.
                    yolla({"message": {"content": ("\n\n" if soz.strip() else "") + sonuc}})
                    return "bitti"
            else:
                yolla({"olay": "arac", "metin": araclar.ANLAT.get(ad, "Yapıyorum")})
                sonuc = araclar.calistir(ad, girdi, onay, sunulan, KISISEL_TANIM, KISISEL)
            if ad in KISISEL:  # Notların içeriği kayıt dosyasına yazılmaz.
                girdi = sonuc_yazi = "(özel)"
            else:
                sonuc_yazi = sonuc[:80].replace("\n", " ")
            print(time.strftime("%H:%M:%S"), ad, json.dumps(girdi, ensure_ascii=False)[:200], "->",
                  sonuc_yazi, file=sys.stderr, flush=True)
            mesajlar.append({"role": "tool", "tool_name": ad, "content": sonuc})
        return "devam"


def main():
    ag = anahtar.oku()["ag"]
    sunucu = ThreadingHTTPServer(("0.0.0.0" if ag else "127.0.0.1", PORT), Istek)
    print(time.strftime("%H:%M:%S"), "API adresi:", anahtar.adres(ag), file=sys.stderr, flush=True)
    sunucu.daemon_threads = True
    motor, kapaniyor = [ollama_baslat()], threading.Event()
    for is_ in (uyan, saate_bak, lambda: motoru_koru(motor, kapaniyor)):
        threading.Thread(target=is_, daemon=True).start()

    def dur(sinyal, _):
        print(time.strftime("%H:%M:%S"), "Sinyalle kapandı:", sinyal, file=sys.stderr, flush=True)
        threading.Thread(target=sunucu.shutdown).start()
    signal.signal(signal.SIGTERM, dur)
    signal.signal(signal.SIGINT, dur)
    try:
        sunucu.serve_forever()
    finally:
        sunucu.server_close()
        kapaniyor.set()
        CIZER.kapat()
        motor[0].terminate()
        try:
            motor[0].wait(10)
        except subprocess.TimeoutExpired:
            motor[0].kill()


if __name__ == "__main__":
    sys.exit(main())
