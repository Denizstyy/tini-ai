"""Hatırlatıcılar, sayaçlar ve alarmlar.

hatirlaticilar.json'da dururlar. Tini açıkken zamanı gelince çalarlar; kapalıyken zamanı geçenler
Tini açılınca "kaçırdın" diye söylenir.
"""
import datetime
import threading

import zaman
from notlar import gizli_yaz, liste_oku

GEC = datetime.timedelta(minutes=2)  # Bundan geç kalan, Tini kapalıyken kaçırılmıştır.


def _gecerli(k):
    try:
        datetime.datetime.fromisoformat(k["zaman"])
    except (KeyError, TypeError, ValueError):
        return False
    return (isinstance(k.get("no"), int) and isinstance(k.get("metin"), str)
            and k.get("tur") in ("hatirlatma", "sayac", "alarm")
            and isinstance(k.get("gunler"), list) and all(g in range(7) for g in k["gunler"]))


class Hatirlaticilar:
    def __init__(self, yol):
        self.yol, self.kilit = yol, threading.Lock()
        self.liste = liste_oku(yol, _gecerli)
        self.son_calan = None  # "Ertele" bunu erteler.

    def hepsi(self):
        """Zaman sırasıyla kayıtlar; zaman alanı datetime olarak."""
        with self.kilit:
            return sorted(({**k, "zaman": datetime.datetime.fromisoformat(k["zaman"])} for k in self.liste),
                          key=lambda k: k["zaman"])

    def _yaz(self, liste):
        gizli_yaz(self.yol, liste)
        self.liste = liste

    def ekle(self, an, metin, tur="hatirlatma", gunler=()):
        with self.kilit:
            no = max((k["no"] for k in self.liste), default=0) + 1
            self._yaz([*self.liste, {"no": no, "zaman": an.replace(microsecond=0).isoformat(), "metin": metin[:200],
                                     "tur": tur, "gunler": list(gunler)}])

    def sil(self, *nolar):
        with self.kilit:
            self._yaz([k for k in self.liste if k["no"] not in nolar])

    def gelenler(self, simdi):
        """Zamanı gelenleri döner. Tekrar edenler bir sonraki güne kurulur, diğerleri listeden çıkar."""
        gelen = [k for k in self.hepsi() if k["zaman"] <= simdi]
        if not gelen:
            return []
        with self.kilit:
            nolar, liste = {k["no"] for k in gelen}, []
            for k in self.liste:
                if k["no"] not in nolar:
                    liste.append(k)
                elif k["gunler"]:
                    a = datetime.datetime.fromisoformat(k["zaman"])
                    liste.append({**k, "zaman": zaman.sonraki(k["gunler"], a.hour, a.minute, simdi).isoformat()})
            try:
                self._yaz(liste)
            except OSError:  # Disk dolu: yine de çalsın ama saniyede bir yeniden çalmasın.
                self.liste = liste
            self.son_calan = gelen[-1]
        return gelen


def soz(k, simdi):
    """Zamanı gelen kaydın söylenecek sözü."""
    if simdi - k["zaman"] > GEC:
        return f"Ben kapalıyken zamanı geçti, {zaman.an_yaz(k['zaman'], simdi.date())}: {k['metin']}."
    return {"alarm": f"Alarm zamanı, saat {k['zaman'].hour}.{k['zaman'].minute:02d}!",
            "sayac": f"Süre doldu: {k['metin']}."}.get(k["tur"], f"Hatırlatayım: {k['metin']}.")
