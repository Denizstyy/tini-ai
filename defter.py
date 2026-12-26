"""Tini ile tek sohbet: yazılı ve sesli konuşmalar aynı deftere yazılır.

sohbet.json'da durur, yalnızca kullanıcı okuyabilir ve yeniden kurulumda silinmez.
"""
import json
import os
import re
import secrets
import sys
import threading

EN_COK = 200  # Saklanan mesaj sayısı
GORSEL_ADI = re.compile(r"[0-9a-f]{32}\.jpg")


def _no():
    return secrets.token_hex(8)


def _ayikla(m):
    """Dışarıdan gelen mesajın bilinen alanlarını alır; mesaj bozuksa None."""
    if not isinstance(m, dict) or m.get("role") not in ("user", "assistant") or not isinstance(m.get("content"), str):
        return None
    yeni = {"no": _no(), "role": m["role"], "content": m["content"]}
    if m["role"] == "user" and GORSEL_ADI.fullmatch(str(m.get("gorsel"))):
        yeni["gorsel"] = m["gorsel"]
    r = m.get("resim")
    if m["role"] == "assistant" and isinstance(r, dict) and all(isinstance(r.get(k), str) for k in ("ad", "tarif")):
        yeni["resim"] = {"ad": r["ad"], "tarif": r["tarif"]}
    return yeni


class Defter:
    def __init__(self, yol):
        self.yol = yol
        self.kilit = threading.Lock()
        self.surum = _no()  # Her değişiklikte yenilenir; pencere neyi gördüğünü bununla söyler.
        self.mesajlar = []
        try:
            ham = json.loads(yol.read_text(encoding="utf-8"))
            if not isinstance(ham, list):
                raise ValueError("liste değil")
            self.mesajlar = [m | {"no": str(h.get("no") or m["no"])} for h in ham if (m := _ayikla(h))]
        except FileNotFoundError:
            pass
        except (OSError, ValueError) as h:
            print("Eski sohbet okunamadı:", h, file=sys.stderr, flush=True)
            try:
                os.replace(yol, yol.with_suffix(".bozuk"))
            except OSError:
                pass

    def _degisti(self, mesajlar):
        self.mesajlar, self.surum = mesajlar[-EN_COK:], _no()
        gecici = self.yol.with_suffix(".gecici")
        try:
            fd = os.open(gecici, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
            with os.fdopen(fd, "w", encoding="utf-8") as f:
                json.dump(self.mesajlar, f, ensure_ascii=False, indent=1)
            os.replace(gecici, self.yol)
        except OSError as h:  # Disk dolu olsa da sohbet sürer.
            print("Sohbet kaydedilemedi:", h, file=sys.stderr, flush=True)

    def oku(self, surum=""):
        """Sohbet. surum hâlâ güncelse mesajlar yeniden verilmez."""
        with self.kilit:
            return {"surum": self.surum} | ({} if surum == self.surum else {"mesajlar": list(self.mesajlar)})

    def sor(self, soz, gorsel=None):
        """Kullanıcının sözünü yazar. (sorunun nosu, cevabın alacağı no, bu söze kadarki sohbet) döner."""
        with self.kilit:
            m = {"no": _no(), "role": "user", "content": soz} | ({"gorsel": gorsel} if gorsel else {})
            self._degisti([*self.mesajlar, m])
            return m["no"], _no(), list(self.mesajlar)

    def cevapla(self, soru, no, metin, resim=None):
        """Cevabı sorusunun hemen altına yazar: kesilen bir cevap, sonraki sözden geç gelebilir.
        Soru silindiyse cevap da yazılmaz."""
        if not metin.strip():
            return
        with self.kilit:
            yer = next((i for i, m in enumerate(self.mesajlar, 1) if m["no"] == soru), None)
            if yer:
                m = {"no": no, "role": "assistant", "content": metin} | ({"resim": resim} if resim else {})
                self._degisti([*self.mesajlar[:yer], m, *self.mesajlar[yer:]])

    def tasi(self, eskiler):
        """Önceki sürümün tarayıcıda sakladığı sohbeti başa ekler."""
        if not isinstance(eskiler, list):
            raise ValueError("mesajlar bir liste olmalı")
        with self.kilit:
            self._degisti([*filter(None, map(_ayikla, eskiler)), *self.mesajlar])

    def sil(self):
        """Yeni sohbet. Silinen mesajları döndürür."""
        with self.kilit:
            silinen = self.mesajlar
            self._degisti([])
            return silinen
