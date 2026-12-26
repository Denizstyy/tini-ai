"""Modele sormadan yapılan işler: hatırlatıcı, sayaç, alarm, not ve "şunu unutma".

Küçük modeller araç kullanmayı atlayıp "hatırlatırım" diyebiliyor. Kalıbı belli sözler burada kesin
olarak yapılır; kalıba uymayanlarda model aynı işlere araç olarak ulaşır (ARACLAR).
"""
import datetime
import re

import zaman
from zaman import duz, hazirla

ACIL = re.compile(r"\b(intihar et|kendimi oldur|olmek istiyorum|yasamak istemiyorum|canima kiy|kendime zarar)")
ACIL_CEVAP = ("Bunu söylediğin için teşekkür ederim, çok zor bir an yaşıyor olabilirsin. Ben bir bilgisayar programıyım; "
              "şu an gerçek bir insana ihtiyacın var. Lütfen hemen 112'yi ara ya da güvendiğin birine haber ver ve yalnız kalma.")
VAZGEC = re.compile(r"(yok |hayir )?(bosver\w*|vazgec\w*|hayir|iptal( et)?|neyse|gerek yok|istemiyorum|istemem)")
SIL = r"\b(sil|iptal|temizle|kaldir|kapat)\w*"
GOSTER = r"(neler|ne( var)?|oku\w*|goster\w*|soyle\w*|var mi|listele\w*)"
_UNUTMA = "unutma|aklında tut|aklına yaz|hafızana yaz"



class Sozler:
    def __init__(self, hatirlaticilar, notlar, hafiza, simdi=datetime.datetime.now):
        self.h, self.notlar, self.hafiza, self.simdi = hatirlaticilar, notlar, hafiza, simdi
        self.bekleyen = None  # (sorulduğu an, cevabı işleyen): Tini "Ne zaman?" diye sordu.

    def yap(self, soz):
        """Sözde burada yapılacak bir iş varsa yapar ve söylenecek cevabı döner; yoksa None."""
        t = hazirla(soz)
        if ACIL.search(t):
            return ACIL_CEVAP
        bekleyen, self.bekleyen = self.bekleyen, None
        if bekleyen and self.simdi() - bekleyen[0] < datetime.timedelta(minutes=3):
            if VAZGEC.fullmatch(t):
                return "Tamam, vazgeçtim."
            if cevap := bekleyen[1](soz, t):
                return cevap
        for is_ in (self._ertele, self._hatirlat, self._not, self._unutma, self._alarm, self._sayac):
            if cevap := is_(soz, t):
                return cevap
        return None

    def _sor(self, soru, sonra):
        self.bekleyen = (self.simdi(), sonra)
        return soru

    # --- hatırlatıcı, sayaç, alarm ---
    def _ertele(self, soz, t):
        son = self.h.son_calan
        if not son or not re.fullmatch(r"(bunu |onu |hatirlaticiyi |alarmi )?(\d+ \w+ |yarim saat )?(sonraya )?ertele\w*( misin)?"
                                       r"|(\d+ \w+|yarim saat) sonra (yine|tekrar|yeniden) (hatirlat|cal|soyle)\w*( misin)?", t):
            return None
        sn = zaman.sure_bul(t) or 600
        self.h.ekle(self.simdi() + datetime.timedelta(seconds=sn), son["metin"], son["tur"])
        self.h.son_calan = None
        return f"Tamam, {zaman.sure_yaz(sn)} erteledim."

    def _hatirlat(self, soz, t):
        if re.search(r"\b(hatirlatici|alarm|sayac)\w*.*" + SIL + r"|\bsayac\w* (durdur|bitir)", t):
            return self._hatirlatici_sil(t)
        if re.search(rf"\b(hatirlatici|alarm)\w*( \w+)? {GOSTER}\b|^(hatirlatici|alarm)(lar|larim|larimi)$|neyi hatirlat", t):
            return self.listele()
        if not re.search(r"\bhatirlat(sana|ir misin|irsin|iver|abilir misin|mani istiyorum)?( misin)?$|"
                         r"\bhatirlatici\w* (kur|ekle|olustur)|^hatirlat\b|\bhatirlat (bana|beni)$", t):
            return None
        if re.search(r"\b(ne|neydi|kimdi|dun|gecen|adimi)\b", t):
            return None  # "Dün ne konuştuğumuzu hatırlat": hatırlatıcı değil, soru.
        metin = zaman.geriye(soz) or "Hatırlatma"
        return self.hatirlat(t, metin) or self._sor("Ne zaman hatırlatayım?", lambda _, c: self.hatirlat(c, metin))

    def _hatirlatici_sil(self, t):
        son = self.h.son_calan
        if "kapat" in t and son and son["tur"] == "alarm" and self.simdi() - son["zaman"] < datetime.timedelta(minutes=5):
            return "Tamam, susuyorum."  # Az önce çalan alarm kastediliyor; her günkü alarmlar silinmesin.
        tur = "alarm" if "alarm" in t else "sayac" if "sayac" in t else None
        hepsi = [k for k in self.h.hepsi() if tur in (None, k["tur"])]
        if not hepsi:
            return {"alarm": "Kurulu alarmın yok.", "sayac": "Çalışan sayacın yok."}.get(tur, "Kurulu hatırlatıcın yok.")
        # "Yarınki alarmı sil", "sekizdeki alarmı sil": yalnızca o gün, o saat. Gün söylenince her günkü kalır.
        t = zaman.rakamla(re.sub(r"([dt])[ea]ki\b", r"\1e", t))
        gun, saat = zaman.gun_bul(t, self.simdi().date()), zaman.saat_bul(t)
        if gun or saat:
            hepsi = [k for k in hepsi if (not gun or k["zaman"].date() == gun and len(k["gunler"]) < 2) and (not saat or (
                k["zaman"].hour % (24 if saat[2] else 12), k["zaman"].minute) == (saat[0] % (24 if saat[2] else 12), saat[1]))]
            if not hepsi:
                return "Öyle bir kayıt bulamadım. " + self.listele()
        if tur or gun or saat:
            silinen = hepsi
        elif re.search(r"\bson\b", t):
            silinen = [max(hepsi, key=lambda k: k["no"])]
        else:
            # "İlaç hatırlatıcısını sil": yalnızca adı geçen. "Hatırlatıcıları sil": hepsi.
            sozler = [s for s in re.split(r"\bhatirlatici", t)[0].split() if len(s) > 2 and s not in ("butun", "tum", "kurdugum")]
            silinen = [k for k in hepsi if any(d.startswith(s[:max(4, len(s) - 2)]) for s in sozler
                                               for d in duz(k["metin"]).split())] if sozler else hepsi
            if not silinen:
                return "Öyle bir hatırlatıcı bulamadım. " + self.listele()
        self.h.sil(*(k["no"] for k in silinen))
        return f"Sildim: {silinen[0]['metin']}." if len(silinen) == 1 else f"{len(silinen)} tanesini sildim."

    def ne_zaman(self, k):
        if k["gunler"]:
            return f"{zaman.tekrar_yaz(k['gunler'])} saat {k['zaman'].hour}.{k['zaman'].minute:02d}"
        return zaman.an_yaz(k["zaman"], self.simdi().date())

    def listele(self):
        hepsi = self.h.hepsi()
        if not hepsi:
            return "Kurulu hatırlatıcın yok."
        ek = f" Bir de {len(hepsi) - 5} tane daha var." if len(hepsi) > 5 else ""
        return "Hatırlatacaklarım: " + "; ".join(f"{self.ne_zaman(k)}, {k['metin']}" for k in hepsi[:5]) + "." + ek

    def hatirlat(self, t, metin, tur="hatirlatma"):
        """Sözdeki zamana kurar. Zaman anlaşılmazsa None."""
        simdi = self.simdi()
        gunler = zaman.tekrar_bul(t)
        gun = None if gunler else zaman.gun_bul(t, simdi.date())
        sn = zaman.sure_bul(t) if gun is None and not gunler else None
        saat = zaman.saat_bul(t, kesin=tur != "alarm")
        if saat is None and re.fullmatch(r"\d{1,2}", t) and int(t) < 24:
            saat = int(t), 0, False
        if sn:
            a = simdi + datetime.timedelta(seconds=sn)
        elif gunler:
            s, d, _ = saat or (9, 0, True)
            a = zaman.sonraki(gunler, s, d, simdi)
        elif saat:
            a = zaman.an(gun, saat, simdi)
        elif gun and tur != "alarm":
            a = datetime.datetime.combine(gun, datetime.time(9))
        else:
            return None
        if a <= simdi:
            return "O saat geçti bile. İleri bir zaman söyle."
        self.h.ekle(a, metin, tur, gunler)
        ne = (f"{zaman.sure_yaz(sn)} sonra" if sn and sn < 7200
              else self.ne_zaman({"gunler": gunler, "zaman": a}))
        if tur == "alarm":
            return f"Alarmı kurdum: {ne}. O sırada bilgisayar açık olmalı."
        return f"Tamam, {ne} hatırlatırım" + ("." if metin == "Hatırlatma" else f": {metin}.")

    def _alarm(self, soz, t):
        if not (re.search(r"\b(alarm|uyandir)", t) and re.search(r"\b(kur|ayarla|uyandir|koy|ekle)", t)):
            return None
        if re.search(r"\b(nasil|neden|niye)\b", t):
            return None
        return (self.hatirlat(t, "Alarm", "alarm")
                or self._sor("Saat kaça kurayım?", lambda _, c: self.hatirlat(c, "Alarm", "alarm")))

    def _sayac(self, soz, t):
        kur = re.search(r"\b(zamanlayici|sayac|kronometre)\w* (kur|baslat|ac)", t)
        if not kur and not (zaman.sure_bul(t) and re.search(r"\b(zamanlayici\w*|sayac\w*|haber ver\w*|say|sure tut\w*)( misin)?$", t)):
            return None

        def baslat(_, c):
            sn = zaman.sure_bul(c) or (zaman.sure_bul(c + " dakika") if re.fullmatch(r"\d{1,3}", c) else None)
            if not sn:
                return None
            self.h.ekle(self.simdi() + datetime.timedelta(seconds=sn), zaman.sure_yaz(sn), "sayac")
            return f"Tamam, {zaman.sure_yaz(sn)} sonra haber veririm."
        return baslat(soz, t) or self._sor("Kaç dakika sayayım?", baslat)

    # --- not ---
    def _not(self, soz, t):
        if re.fullmatch(rf"(son |\d+ )?(numarali )?not(u|lar|larim|larimi)?( hepsini)? {SIL[2:]}( misin)?", t):
            notlar = self.notlar.hepsi()
            if not notlar:
                return "Hiç notun yok."
            if m := re.search(r"\d+", t):
                if not 1 <= int(m[0]) <= len(notlar):
                    return f"{m[0]} numaralı bir not yok."
                notlar = [notlar[int(m[0]) - 1]]
            elif t.startswith("son"):
                notlar = notlar[-1:]
            self.notlar.sil(*(n["no"] for n in notlar))
            return f"Notu sildim: {notlar[0]['metin']}." if len(notlar) == 1 else "Notlarını sildim."
        if re.fullmatch(rf"not(lar|larim|larimi|larimda)( {GOSTER})?( misin)?", t):
            return self.notlari_oku()
        m = re.match(r"(?:tini[, ]+)?(?:şunu |bunu |bana )?not (?:al(?:ır mısın|sana)?|et|düş)\b\s*[:,.]?\s*(.*)$", soz.strip(), re.I | re.S)
        m = m or re.match(r"(?:tini[, ]+)?(.+?)(?:\s+diye|\s+bunu|[,.;:])\s*not (?:al|et|düş)(?:ır mısın|sana)?[.!?]*$", soz.strip(), re.I | re.S)
        if not m:
            return None
        metin = m[1].strip()
        return self.not_al(metin) if metin else self._sor("Ne yazayım?", lambda s, _: self.not_al(s.strip()))

    def not_al(self, metin):
        self.notlar.ekle(metin)
        return "Not aldım: " + metin.rstrip(".!") + "."

    def notlari_oku(self):
        notlar = self.notlar.hepsi()
        if not notlar:
            return "Hiç notun yok. «Not al: süt alınacak» gibi söyle."
        return "Notların: " + "; ".join(f"{i}) {n['metin'].rstrip('.')}" for i, n in enumerate(notlar, 1)) + "."

    # --- "şunu unutma" ---
    def _unutma(self, soz, t):
        if re.fullmatch(r"(hakkimda|benimle ilgili) (ne|neler) (biliyorsun|hatirliyorsun)|aklinda (ne|neler) var|"
                        r"(neleri|neyi) (hatirliyorsun|unutmadin)", t):
            h = self.hafiza.hepsi()
            return ("Bildiklerim: " + "; ".join(k["metin"] for k in h) + "." if h else
                    "Henüz bir şey öğrenmedim. «Şunu unutma: kahveyi şekersiz severim» gibi söyle.")
        if re.fullmatch(r"(hafizani|aklindakileri|hakkimda bildiklerini|bildiklerini) (sil|temizle|unut)\w*|(her seyi|hepsini) unut", t):
            self.hafiza.sil(*(k["no"] for k in self.hafiza.hepsi()))
            return "Hakkında bildiklerimi sildim."
        m = (re.match(rf"(?:tini[, ]+)?(?:(?:şunu|bunu|sunu)\s+)?(?:{_UNUTMA})\s*[:,]?\s+(?:ki\s+)?(.+)$", soz.strip(), re.I | re.S)
             or re.match(rf"(?:tini[, ]+)?(.+?)[,.]?\s+(?:bunu\s+|sakın\s+)?(?:{_UNUTMA}|aklında olsun|aklında kalsın)[.!]*$",
                         soz.strip(), re.I | re.S))
        ne = m[1].strip().rstrip(".!") if m else ""
        if len(ne.split()) < 2 or duz(ne) in ("beni sakin", "sakin beni", "beni hic"):
            return None
        self.hafiza.ekle(ne)
        return f"Tamam, unutmam: {ne}."


# --- modele sunulan hâlleri ---
def araclar(s, tanimla):
    """({ad: işlev}, araç tanımları). API'den gelen isteklere sunulmaz: bunlar kullanıcının özel bilgisi."""
    def hatirlatici_kur(metin, zaman):
        return s.hatirlat(hazirla(zaman), metin) or "Zamanı anlayamadım. Kullanıcıya ne zaman olacağını sor."
    islev = {"hatirlatici_kur": hatirlatici_kur, "hatirlaticilar": s.listele, "not_al": s.not_al, "notlar": s.notlari_oku}
    return islev, [
        tanimla("hatirlatici_kur", "Kullanıcıya zamanı gelince bir şeyi hatırlatır.", metin="Hatırlatılacak iş, örnek: ilacını içmek",
                zaman="Kullanıcının söylediği zaman, örnek: yarın saat 9, 20 dakika sonra, her pazartesi 8.30"),
        tanimla("hatirlaticilar", "Kurulu hatırlatıcıları ve alarmları söyler."),
        tanimla("not_al", "Kullanıcının not defterine bir not yazar.", metin="Notun kendisi"),
        tanimla("notlar", "Kullanıcının aldığı notları söyler."),
    ]
