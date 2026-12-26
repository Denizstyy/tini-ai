"""Tini'nin aklında tuttukları: notlar ve "şunu unutma" denenler.

notlar.json ve hafiza.json'da dururlar, yalnızca kullanıcı okuyabilir ve yeniden kurulumda silinmezler.
"""
import json
import os
import sys
import threading


def gizli_yaz(yol, veri):
    """Dosyayı yalnızca kullanıcının okuyabileceği biçimde, yarım kalmadan yazar."""
    gecici = yol.with_suffix(".gecici")
    fd = os.open(gecici, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    with os.fdopen(fd, "w", encoding="utf-8") as f:
        json.dump(veri, f, ensure_ascii=False, indent=1)
    os.replace(gecici, yol)


def liste_oku(yol, gecerli):
    """Dosyadaki listeden geçerli kayıtlar. Dosya bozuksa kenara ayrılır, üzerine yazılmaz."""
    try:
        ham = json.loads(yol.read_text(encoding="utf-8"))
        if not isinstance(ham, list):
            raise ValueError("liste değil")
        return [k for k in ham if isinstance(k, dict) and gecerli(k)]
    except FileNotFoundError:
        pass
    except (OSError, ValueError) as h:
        print(f"{yol.name} okunamadı:", h, file=sys.stderr, flush=True)
        try:
            os.replace(yol, yol.with_suffix(".bozuk"))
        except OSError:
            pass
    return []


class Notlar:
    """Numaralı kısa yazılar. en_cok aşılırsa en eskisi düşer."""

    def __init__(self, yol, en_cok, uzunluk):
        self.yol, self.en_cok, self.uzunluk = yol, en_cok, uzunluk
        self.kilit = threading.Lock()
        self.liste = liste_oku(yol, lambda k: isinstance(k.get("no"), int) and isinstance(k.get("metin"), str))

    def hepsi(self):
        with self.kilit:
            return list(self.liste)

    def _yaz(self, liste):
        gizli_yaz(self.yol, liste)  # Yazılamazsa hata verir: "not aldım" deyip kaybetmesin.
        self.liste = liste

    def ekle(self, metin):
        with self.kilit:
            no = max((k["no"] for k in self.liste), default=0) + 1
            self._yaz([*self.liste, {"no": no, "metin": metin[:self.uzunluk]}][-self.en_cok:])

    def sil(self, *nolar):
        with self.kilit:
            self._yaz([k for k in self.liste if k["no"] not in nolar])
