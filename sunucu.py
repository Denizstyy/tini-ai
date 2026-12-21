#!/usr/bin/env python3
"""Tini AI: yerel sohbet sunucusu. Yalnızca bu bilgisayardan erişilir."""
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
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

import araclar

KOK = Path(__file__).resolve().parent
PORT = int(os.environ.get("TINI_PORT", "3939"))
OLLAMA_PORT = int(os.environ.get("TINI_OLLAMA_PORT", "11439"))
OLLAMA = f"http://127.0.0.1:{OLLAMA_PORT}"
IZINLI_HOST = {f"127.0.0.1:{PORT}", f"localhost:{PORT}"}
AYAR = json.loads((KOK / "ayarlar.json").read_text(encoding="utf-8"))
EN_BUYUK_ISTEK = 1_000_000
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


def ollama_iste(yol, veri=None, sure=5):
    govde = None if veri is None else json.dumps(veri).encode()
    istek = urllib.request.Request(
        OLLAMA + yol, data=govde, headers={"Content-Type": "application/json"})
    return urllib.request.urlopen(istek, timeout=sure)


def modeli_isit():
    """Modeli açılışta belleğe alır; böylece ilk cevap beklemez."""
    for _ in range(60):
        try:
            ollama_iste("/api/version").close()
            break
        except OSError:
            time.sleep(0.5)
    try:
        ollama_iste("/api/generate", {
            "model": AYAR["model"], "keep_alive": AYAR["bellekte_tut"],
            "options": AYAR["secenekler"], "stream": False}, sure=600).close()
    except OSError as h:
        print("Model ısıtılamadı:", h, file=sys.stderr, flush=True)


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


def dusunsun_mu(metin):
    """Gerçek sorularda düşünür, iş isteklerinde ve sohbette hemen cevap verir."""
    if AYAR["derin_dusunme"] != "otomatik":
        return bool(AYAR["derin_dusunme"])
    return bool(SORU.search(metin) or len(re.findall(r"\d+", metin)) > 1) and not IS.search(metin)


def mesajlari_temizle(ham):
    """Tarayıcıdan gelen geçmişi doğrular ve son mesajlarla sınırlar."""
    if not isinstance(ham, list):
        raise ValueError("mesajlar bir liste olmalı")
    temiz = []
    for m in ham:
        if (not isinstance(m, dict) or m.get("role") not in ("user", "assistant")
                or not isinstance(m.get("content"), str)):
            raise ValueError("geçersiz mesaj")
        if m["content"].strip():
            temiz.append({"role": m["role"], "content": yuzdeleri_yaz(m["content"])})
    if not temiz or temiz[-1]["role"] != "user":
        raise ValueError("son mesaj kullanıcıdan olmalı")
    return temiz[-AYAR["hatirlanan_mesaj"]:]


class Istek(BaseHTTPRequestHandler):
    def log_message(self, *_):
        pass

    def izinli(self):
        # Başka web sitelerinin bu sunucuyu kullanmasını engeller.
        kaynak = self.headers.get("Origin")
        return (self.headers.get("Host") in IZINLI_HOST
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
        self.yanitla(404, {"hata": "bulunamadı"})

    def durum(self):
        sonuc = {"hazir": False, "model": AYAR["model"], "gpu": None}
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
            if self.path != "/api/sohbet":
                return self.yanitla(404, {"hata": "bulunamadı"})
            mesajlar = mesajlari_temizle(veri.get("mesajlar"))
        except (ValueError, AttributeError) as h:
            return self.yanitla(400, {"hata": str(h)})
        self.sohbet(mesajlar, bool(veri.get("sesli")))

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

    def sohbet(self, mesajlar, sesli):
        sistem = AYAR["kisilik"] + time.strftime("\nBugünün tarihi: %d.%m.%Y, saat %H:%M.")
        if sesli:
            sistem += AYAR["sesli_kural"]
        dusun = dusunsun_mu(mesajlar[-1]["content"])
        if dusun:
            sistem += AYAR["dusunme_kural"]
        mesajlar = [{"role": "system", "content": sistem}, *mesajlar]
        self.send_response(200)
        self.send_header("Content-Type", "application/x-ndjson; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        try:
            try:
                for tur in range(7):
                    sonuc = self.bir_tur(mesajlar, araclar.TANIM if tur < 6 else [], dusun and tur == 0)
                    if sonuc == "boş" and dusun and tur == 0:
                        continue  # Düşünürken sınıra takıldı; bir de hemen cevaplasın.
                    if sonuc != "devam":
                        break
            except urllib.error.HTTPError as h:
                self.yolla({"error": h.read().decode(errors="replace")[:500]})
            except urllib.error.URLError as h:
                self.yolla({"error": f"Modele ulaşılamadı: {h.reason}"})
        except OSError:
            pass  # Kullanıcı durdurdu; bağlantı kapanınca model de durur.

    def bir_tur(self, mesajlar, tanim, dusun):
        """Modelin bir cevabını iletir, istediği araçları çalıştırır. "devam", "bitti" veya "boş" döner."""
        soz, cagrilar = "", []
        with ollama_iste("/api/chat", {
                "model": AYAR["model"], "messages": mesajlar, "tools": tanim, "stream": True,
                "think": dusun, "keep_alive": AYAR["bellekte_tut"],
                "options": AYAR["secenekler"] | {"num_predict": 2500 if dusun else 1200}}, sure=300) as akis:
            for satir in akis:
                v = json.loads(satir)
                if v.get("error"):
                    self.yolla({"error": v["error"]})
                    return "bitti"
                m = v.get("message", {})
                cagrilar += m.get("tool_calls") or []
                if m.get("content"):
                    soz += m["content"]
                    self.yolla({"message": {"content": m["content"]}})
        if not cagrilar:
            return "bitti" if soz.strip() else "boş"
        mesajlar.append({"role": "assistant", "content": soz, "tool_calls": cagrilar})
        for c in cagrilar[:4]:
            ad, girdi = c["function"]["name"], c["function"].get("arguments") or {}
            self.yolla({"olay": "arac", "metin": araclar.ANLAT.get(ad, "Yapıyorum")})
            sonuc = araclar.calistir(ad, girdi, self.onay_iste)
            print(time.strftime("%H:%M:%S"), ad, json.dumps(girdi, ensure_ascii=False)[:200], "->",
                  sonuc[:80].replace("\n", " "), file=sys.stderr, flush=True)
            mesajlar.append({"role": "tool", "tool_name": ad, "content": sonuc})
        return "devam"


def main():
    sunucu = ThreadingHTTPServer(("127.0.0.1", PORT), Istek)
    sunucu.daemon_threads = True
    motor = ollama_baslat()
    threading.Thread(target=modeli_isit, daemon=True).start()

    def dur(sinyal, _):
        print(time.strftime("%H:%M:%S"), "Sinyalle kapandı:", sinyal, file=sys.stderr, flush=True)
        threading.Thread(target=sunucu.shutdown).start()
    signal.signal(signal.SIGTERM, dur)
    signal.signal(signal.SIGINT, dur)
    try:
        sunucu.serve_forever()
    finally:
        sunucu.server_close()
        motor.terminate()
        try:
            motor.wait(10)
        except subprocess.TimeoutExpired:
            motor.kill()


if __name__ == "__main__":
    sys.exit(main())
