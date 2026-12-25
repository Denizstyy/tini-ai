#!/usr/bin/env python3
"""Tini AI: yerel sohbet sunucusu.

Yazılı sohbet ve izinler yalnızca bu bilgisayardan kullanılır. /v1/ altındaki
OpenAI uyumlu API ise API anahtarıyla, istenirse aynı ağdaki cihazlardan da kullanılır.
"""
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

import anahtar
import araclar
import secimler
import zihinler

KOK = Path(__file__).resolve().parent
PORT = int(os.environ.get("TINI_PORT", "3939"))
OLLAMA_PORT = int(os.environ.get("TINI_OLLAMA_PORT", "11439"))
OLLAMA = f"http://127.0.0.1:{OLLAMA_PORT}"
IZINLI_HOST = {f"127.0.0.1:{PORT}", f"localhost:{PORT}"}
AYAR = json.loads((KOK / "ayarlar.json").read_text(encoding="utf-8"))
AYAR["model"] = secimler.oku().get("model") or AYAR["model"]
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


def ollama_iste(yol, veri=None, sure=5, yontem=None):
    govde = None if veri is None else json.dumps(veri).encode()
    istek = urllib.request.Request(
        OLLAMA + yol, data=govde, headers={"Content-Type": "application/json"}, method=yontem)
    return urllib.request.urlopen(istek, timeout=sure)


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
    modeli_isit()


def modeli_isit():
    """Modeli belleğe alır; böylece ilk cevap beklemez."""
    try:
        ollama_iste("/api/generate", {
            "model": AYAR["model"], "keep_alive": AYAR["bellekte_tut"],
            "options": AYAR["secenekler"], "stream": False}, sure=600).close()
    except OSError as h:
        print("Model ısıtılamadı:", h, file=sys.stderr, flush=True)


SECICI = zihinler.Secici(AYAR, ollama_iste, modeli_isit, KOK / "modeller")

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
        if self.path == "/api/modeller":
            return self.yanitla(200, SECICI.liste())
        self.yanitla(404, {"hata": "bulunamadı"})

    def durum(self):
        sonuc = {"hazir": False, "model": AYAR["model"], "model_adi": zihinler.ad(AYAR["model"]),
                 "gpu": None, "inen": SECICI.inen()}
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
            if self.path != "/api/sohbet":
                return self.yanitla(404, {"hata": "bulunamadı"})
            mesajlar = mesajlari_temizle(veri.get("mesajlar"))
        except (ValueError, AttributeError) as h:
            return self.yanitla(400, {"hata": str(h)})
        self.sohbet(mesajlar, bool(veri.get("sesli")))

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
        self.yanitla(200, SECICI.liste())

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
        self.send_response(200)
        self.send_header("Content-Type", "application/x-ndjson; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        try:
            self.cevapla(mesajlar, sesli, self.yolla, araclar.TANIM, self.onay_iste)
        except OSError:
            pass  # Kullanıcı durdurdu; bağlantı kapanınca model de durur.

    def cevapla(self, mesajlar, sesli, yolla, tanim, onay, ek_sistem=""):
        """Modeli araçlarıyla çalıştırır, her parçayı ve olayı yolla'ya verir."""
        sistem = AYAR["kisilik"] + time.strftime("\nBugünün tarihi: %d.%m.%Y, saat %H:%M.")
        if sesli:
            sistem += AYAR["sesli_kural"]
        dusun = dusunsun_mu(mesajlar[-1]["content"])
        if dusun:
            sistem += AYAR["dusunme_kural"]
        if ek_sistem:
            sistem += "\nBu sohbeti başlatan programın ek talimatı:\n" + ek_sistem
        mesajlar = [{"role": "system", "content": sistem}, *mesajlar]
        model = AYAR["model"]  # Cevabın ortasında model değişmesin.
        try:
            for tur in range(7):
                sonuc = self.bir_tur(model, mesajlar, tanim if tur < 6 else [], dusun and tur == 0, yolla, onay)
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

    def bir_tur(self, model, mesajlar, tanim, dusun, yolla, onay):
        """Modelin bir cevabını iletir, istediği araçları çalıştırır. "devam", "bitti" veya "boş" döner."""
        soz, cagrilar = "", []
        with ollama_iste("/api/chat", {
                "model": model, "messages": mesajlar, "tools": tanim, "stream": True,
                "think": dusun, "keep_alive": AYAR["bellekte_tut"],
                "options": AYAR["secenekler"] | {"num_predict": 2500 if dusun else 1200}}, sure=300) as akis:
            for satir in akis:
                v = json.loads(satir)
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
        for c in cagrilar[:4]:
            ad, girdi = c["function"]["name"], c["function"].get("arguments") or {}
            yolla({"olay": "arac", "metin": araclar.ANLAT.get(ad, "Yapıyorum")})
            sonuc = araclar.calistir(ad, girdi, onay, {t["function"]["name"] for t in tanim})
            print(time.strftime("%H:%M:%S"), ad, json.dumps(girdi, ensure_ascii=False)[:200], "->",
                  sonuc[:80].replace("\n", " "), file=sys.stderr, flush=True)
            mesajlar.append({"role": "tool", "tool_name": ad, "content": sonuc})
        return "devam"


def main():
    ag = anahtar.oku()["ag"]
    sunucu = ThreadingHTTPServer(("0.0.0.0" if ag else "127.0.0.1", PORT), Istek)
    print(time.strftime("%H:%M:%S"), "API adresi:", anahtar.adres(ag), file=sys.stderr, flush=True)
    sunucu.daemon_threads = True
    motor = ollama_baslat()
    threading.Thread(target=uyan, daemon=True).start()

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
