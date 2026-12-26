"""Söylenen zamanı anlar: "yarın dokuzda", "akşam sekiz buçukta", "her pazartesi", "on dakika sonra".

Android'deki Metin.kt ve Zaman.kt'nin karşılığı. t adlı girdiler hazirla()'dan geçmiştir.
"""
import datetime
import re

DEGER = {"sifir": 0, "bir": 1, "iki": 2, "uc": 3, "dort": 4, "dord": 4, "bes": 5, "alti": 6, "yedi": 7, "sekiz": 8,
         "dokuz": 9, "on": 10, "yirmi": 20, "otuz": 30, "kirk": 40, "elli": 50, "altmis": 60, "yetmis": 70,
         "seksen": 80, "doksan": 90, "yuz": 100}
SAYI_SOZU = re.compile("(" + "|".join(sorted(DEGER, key=len, reverse=True))
                       + ")(yi|yu|ye|ya|i|u|e|a|de|da|te|ta|den|dan|ten|tan|er|ar)?")
# Tek başına başka anlama da gelen sözler: "ona", "onu", "yuzde", "biri"...
BELIRSIZ = {"ona", "onu", "onda", "ondan", "onun", "yuzu", "yuze", "yuzde", "yuzden", "biri", "bire", "birden",
            "birde", "bir", "uca"}
SAAT_EKLI = {"bire", "ona", "onda", "onu", "birde", "biri"}  # Önünde saat sözü ya da onluk varsa saattir.
SAAT_ONCE = {"saat", "sabah", "aksam", "gece"}
GECE = {"ceyrek", "kala", "gece"}

GUNLER = ("pazartesi", "sali", "carsamba", "persembe", "cuma", "cumartesi", "pazar")
GUN_ADI = ("pazartesi", "salı", "çarşamba", "perşembe", "cuma", "cumartesi", "pazar")
AYLAR = ("ocak", "subat", "mart", "nisan", "mayis", "haziran", "temmuz", "agustos", "eylul", "ekim", "kasim", "aralik")
AY_ADI = ("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
_GUN = "pazartesi|sali|carsamba|persembe|cumartesi|cuma|pazar"
TARIH = r"\b(\d{1,2})[./](\d{1,2})[./](\d{4})\b"
_GUN_EKI = "(?:ye|ya|yi|leri|lari|si)?"
_EK = "(?: ?(?:yi|yu|ye|ya|i|u|e|a|de|da|te|ta))?"
_BULUNMA = "(?: ?(?:de|da|te|ta|e|a|ye|ya))"


def duz(s):
    """"Akşam 7.30'da!" -> "aksam 7.30 da": harfleri ve noktalamayı sadeleştirir."""
    s = s.replace("I", "ı").replace("İ", "i").lower().translate(str.maketrans("çğıöşüûâî", "cgiosuuai"))
    s = re.sub(r"[^a-z0-9.,:%+*/()-]", " ", s)
    s = re.sub(r"[.,:-]+(?=\s|$)|(?:(?<=\s)|^)[.,:]+", " ", s)
    return " ".join(s.split())


def rakamla(t):
    """"yedi bucuga" -> "7 bucuga", "yirmi bese" -> "25 e"."""
    cikis, toplam, son, sozler = [], -1, 0, t.split(" ")

    def bosalt(ek=None):
        nonlocal toplam
        if toplam >= 0:
            cikis.append(str(toplam))
        if ek:
            cikis.append(ek)
        toplam = -1
    for i, s in enumerate(sozler):
        m = SAYI_SOZU.fullmatch(s)
        once, sonra = sozler[i - 1] if i else "", sozler[i + 1] if i + 1 < len(sozler) else ""
        belirsiz = (s in BELIRSIZ
                    and not (s == "bir" and (toplam >= 10 or sonra.startswith(("bucu", "saat", "dakika"))))
                    and not (s in SAAT_EKLI and (toplam >= 10 or once in SAAT_ONCE or s in ("bire", "ona")
                                                 and (sonra == "alarm" or sonra.startswith("kur") or sonra in GECE))))
        if not m or belirsiz:
            bosalt()
            cikis.append(s)
            continue
        v = DEGER[m[1]]
        if toplam < 0:
            toplam = v
        elif v == 100 and 2 <= toplam <= 9:
            toplam *= 100
        elif v < son and (son == 100 or son >= 10 and v < 10):
            toplam += v
        else:
            bosalt()
            toplam = v
        son = v
        if m[2]:
            bosalt(m[2])
    bosalt()
    return " ".join(cikis)


def hazirla(soz):
    t = re.sub(r"^(?:(?:hey|tini|lutfen|hadi|acaba|simdi|bana|bi|peki|tamam) )+(?=\S)", "", rakamla(duz(soz)))
    return re.sub(r" (?:lutfen|tini|hadi)$", "", t)


def sure_bul(t):
    """"1 saat 20 dakika", "yarim saat", "1 bucuk saat": saniye olarak; yoksa ya da bir günden uzunsa None."""
    sn = 1800 * bool(re.search(r"\byarim saat", t)) + 900 * bool(re.search(r"\bceyrek saat", t))
    if m := re.search(r"(\d{1,3}) bucuk (saat|dakika)", t):
        sn += (int(m[1]) * 60 + 30) * (60 if m[2] == "saat" else 1)
    for m in re.finditer(r"(\d{1,4}) (saat|dakika|dk|saniye|sn)", t):
        sn += int(m[1]) * {"saat": 3600, "dakika": 60, "dk": 60}.get(m[2], 1)
    return sn if 1 <= sn <= 86400 else None


def sure_yaz(sn):
    return " ".join(f"{n} {ad}" for n, ad in ((sn // 3600, "saat"), (sn % 3600 // 60, "dakika"), (sn % 60, "saniye")) if n)


def saat_bul(t, kesin=False):
    """(saat, dakika, belli). belli: "akşam" gibi bir söz ya da 13-23 arası söylendi.
    kesin: tek başına bir sayı yetmez ("2 ekmek"), "9 da" ya da "saat 9" denmiş olmalı."""
    t = re.sub(TARIH + r"|\bayin \d{1,2}\b", " ", t)
    gec_kala = False
    if m := re.search(rf"\b(\d{{1,2}}){_EK} (\d{{1,2}}|ceyrek) (gece|kala|var)\b", t):
        gec_kala = True
        s, d = int(m[1]), 15 if m[2] == "ceyrek" else int(m[2])
        if m[3] != "gece":
            s, d = (s + 23) % 24, 60 - d
    elif m := (re.search(r"\b(\d{1,2})[.:](\d{2})\b", t)
               or re.search(r"\b(\d{1,2}) bucu[kg]", t)
               or re.search(r"\b(?:saat|sabah|aksam|gece|sonra) (\d{1,2}) (\d{2})\b", t)
               or re.search(r"\b(?:saat|sabah|aksam|gece) (\d{1,2})\b", t)
               or re.search(rf"\b(\d{{1,2}}){_BULUNMA}\b", t)
               or not kesin and re.search(r"\b(\d{1,2})\b", t)):
        s = int(m[1])
        d = int(m[2]) if m.re.groups == 2 else 30 if "bucu" in m[0] else 0
    elif re.search(r"\bogle(n|yin|nde)?\b(?! ?den)", t):
        return 12, 30, True
    elif "gece yarisi" in t:
        return 0, 0, True
    else:
        return None
    if s > 24 or d > 59:
        return None
    sabah = bool(re.search(r"\bsabah", t))
    gece = not gec_kala and bool(re.search(r"\bgece\b", t))
    sonra = (bool(re.search(r"\b(aksam|ogleden sonra|ikindi)", t)) or gece and 8 <= s <= 11
             or 1 <= s <= 5 and bool(re.search(r"\bogle(n|yin)?\b", t)))
    if sonra and s < 12:
        s += 12
    if gece and s == 12:
        s = 0
    return s % 24, d, sabah or sonra or gece or s > 12 or s == 0


def _gelecek(bugun, gun):
    """bugun'den sonraki ilk o gün."""
    return bugun + datetime.timedelta((gun - bugun.weekday() - 1) % 7 + 1)


def gun_bul(t, bugun):
    """Söylenen gün; söylenmemişse None."""
    if re.search(r"\b(obur gun|yarindan sonra|ertesi gun)", t):
        return bugun + datetime.timedelta(2)
    if re.search(r"\byarin", t):
        return bugun + datetime.timedelta(1)
    if m := re.search(r"\b(\d{1,3}) gun sonra", t):
        return bugun + datetime.timedelta(int(m[1]))
    if m := re.search(r"\b(\d{1,2}) hafta sonra", t):
        return bugun + datetime.timedelta(weeks=int(m[1]))
    if m := re.search(rf"\b(\d{{1,2}}) ({'|'.join(AYLAR)})", t):
        try:
            g = datetime.date(bugun.year, AYLAR.index(m[2]) + 1, int(m[1]))
            return g if g >= bugun else g.replace(year=g.year + 1)
        except ValueError:
            return None
    if m := re.search(TARIH, t) or re.search(r"\b(ayin) (\d{1,2})\b", t):
        try:
            if m[1] != "ayin":
                return datetime.date(int(m[3]), int(m[2]), int(m[1]))
            if int(m[2]) >= bugun.day:
                return bugun.replace(day=int(m[2]))
            return (bugun.replace(day=1) + datetime.timedelta(32)).replace(day=int(m[2]))
        except ValueError:
            return None
    haftaya = re.search(r"\b(haftaya|gelecek hafta|onumuzdeki hafta)\b", t)
    if m := re.search(rf"\b({_GUN}){_GUN_EKI}\b", t):
        gun = GUNLER.index(m[1])
        return _gelecek(bugun, 0) + datetime.timedelta(gun) if haftaya else _gelecek(bugun, gun)
    if haftaya:
        return bugun + datetime.timedelta(7)
    if re.search(r"\bhafta sonu", t):
        return bugun if bugun.weekday() > 4 else _gelecek(bugun, 5)
    if re.search(r"\b(bugun|bu (aksam|gece|sabah|ogle\w*))\b", t):
        return bugun
    return None


def tekrar_bul(t):
    """Tekrar eden günler (0: pazartesi): "her gun", "hafta ici", "her pazartesi"; tekrar yoksa boş."""
    if re.search(r"\bhafta ici", t):
        return [0, 1, 2, 3, 4]
    if re.search(r"\b(her (gun|sabah|aksam|gece)|hergun)\b", t):
        return list(range(7))
    if re.search(r"\bhafta sonlari\b|\bher hafta sonu\b", t):
        return [5, 6]
    return sorted({GUNLER.index(m[1] or m[2]) for m in re.finditer(rf"\bher ({_GUN})\b|\b({_GUN})(?:leri|lari| gunleri)\b", t)})


def tekrar_yaz(gunler):
    return {(0, 1, 2, 3, 4, 5, 6): "her gün", (0, 1, 2, 3, 4): "hafta içi her gün", (5, 6): "hafta sonları"}.get(
        tuple(gunler)) or "her " + " ve ".join(GUN_ADI[g] for g in gunler)


def sonraki(gunler, saat, dakika, simdi):
    """Tekrar eden bir işin simdi'den sonraki ilk anı."""
    for i in range(8):
        g = simdi.date() + datetime.timedelta(i)
        a = datetime.datetime.combine(g, datetime.time(saat, dakika))
        if g.weekday() in gunler and a > simdi:
            return a


def an(gun, saat, simdi):
    """Gün ve saatten gelecekteki anı bulur. Sabah mı akşam mı belli değilse olası olanı seçer."""
    s, d, belli = saat
    ilk = datetime.datetime.combine(gun or simdi.date(), datetime.time(s, d))
    ogleden_sonra = ilk + datetime.timedelta(hours=12)
    if not belli and 1 <= s <= 11 and ogleden_sonra > simdi:
        # "Salı üçte" gece üç değildir; bugün geçmiş saat de akşamıdır.
        if ilk <= simdi or gun and s <= 5:
            return ogleden_sonra
    if ilk > simdi:
        return ilk
    return ilk + datetime.timedelta(1) if gun is None else ilk


def an_yaz(a, bugun):
    fark = (a.date() - bugun).days
    gun = ("bugün" if fark == 0 else "yarın" if fark == 1 else GUN_ADI[a.weekday()] + " günü" if 2 <= fark <= 6
           else f"{a.day} {AY_ADI[a.month - 1]}" + (f" {a.year}" if a.year != bugun.year else ""))
    return f"{gun} saat {a.hour}.{a.minute:02d}"


_ZAMAN_SOZU = re.compile(
    r"yarin\w*|bugun|bu|aksam\w*|sabah\w*|gece|ogle|ogleden|oglen|ogleyin|sonra|saat|saatte|obur|ertesi|gun|gunu|gunleri|"
    r"haftaya|hafta|sonu|sonlari|ici|gelecek|onumuzdeki|bucuk\w*|bucug\w*|dakika\w*|dk|saniye\w*|yarim|ceyrek|kala|bana|"
    r"beni|tini|lutfen|hatirlat\w*|hatirlatici\w*|kur|kurar|misin|hergun|ekle|olustur\w*|olsun|ayin|"
    rf"({_GUN}){_GUN_EKI}|({'|'.join(AYLAR)})(ta|te|da|de|in|a|e)?|de|da|te|ta|diye|icin")
_BAGLAYAN = ("bucuk", "gece", "kala", "dakika", "saat", "saniye", "dk", "da", "de", "ta", "te", "gun", "hafta",
             "ceyrek", *AYLAR)


def geriye(soz):
    """"Yarın 9'da ilacımı hatırlat" -> "ilacımı": sözden zamanı ve "hatırlat"ı atar."""
    parca = [p for p in re.split(r"[\s,;:]+(?!\d\d\b)|[\s,;]+", soz.strip()) if p]
    s, at = [duz(p) for p in parca], [False] * (len(parca) + 1)
    s.append("")

    def rakam_mi(x):
        return rakamla(x)[:1].isdigit()
    for i in reversed(range(len(parca))):
        sonra, once = s[i + 1], s[i - 1] if i else ""
        saat_ekli = s[i] in SAAT_EKLI and bool(once) and (once in SAAT_ONCE or rakam_mi(once))
        r = rakamla(s[i])
        if s[i] == "her":
            at[i] = at[i + 1]
        elif s[i] == "bir" and at[i + 1] and re.match("saat|dakika|hafta|gun|bucuk", sonra):
            at[i] = True
        elif s[i] == "yarisi" and once == "gece" or re.fullmatch(TARIH + r".*", s[i]) or once == "ayin":
            at[i] = True
        elif saat_ekli or re.fullmatch(r"[\d.:]+( ?\w{1,3})?", r):
            at[i] = bool(saat_ekli or once == "saat" or re.fullmatch(r"\d{1,2}[.:]\d{2}", s[i])
                         or re.fullmatch(r"\d+([.:]\d+)? (de|da|te|ta|e|a|ye|ya|i|u|yi|yu)", r)
                         or any(sonra.startswith(b) and len(sonra) <= len(b) + 3 for b in _BAGLAYAN)
                         or at[i + 1] and (sonra in SAAT_EKLI or rakam_mi(sonra)))
        else:
            at[i] = bool(_ZAMAN_SOZU.fullmatch(s[i].replace(" ", "")))
    return " ".join(p for p, a in zip(parca, at) if not a).strip(" .!?")
