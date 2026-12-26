"""Tini'nin elleri: bilgisayarda yapabildiği işler ve internet."""
import ast
import datetime
import html
import ipaddress
import json
import operator
import os
import re
import shutil
import signal
import socket
import subprocess
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

import gi
gi.require_version("Gio", "2.0")
from gi.repository import Gio, GLib

import izinler

EV = Path.home()
TARAYICI = {"User-Agent": "Mozilla/5.0 (X11; Linux x86_64; rv:140.0) Gecko/20100101 Firefox/140.0",
            "Accept-Language": "tr,en;q=0.6"}


def sade(s):
    s = s.replace("I", "ı").replace("İ", "i").lower()
    return s.translate(str.maketrans("çğıöşüâî", "cgiosuai")).strip()


def ortam():
    o = dict(os.environ)
    o.pop("GDK_BACKEND", None)
    return o


def baslat(*komut):
    subprocess.Popen(komut, env=ortam(), start_new_session=True, stdin=subprocess.DEVNULL,
                     stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


# --- uygulamalar ve dosyalar ---
def resim_klasoru():
    """Tini'nin çizdiği resimlerin durduğu klasör: Resimler/Tini."""
    return Path(GLib.get_user_special_dir(GLib.UserDirectory.DIRECTORY_PICTURES) or EV / "Resimler") / "Tini"


def uygulama_bul(ad):
    aranan, en_iyi = sade(ad), (0, None)
    if aranan in ("tarayici", "internet") and (u := Gio.AppInfo.get_default_for_uri_scheme("https")):
        return u
    esler = {"tarayici": ("firefox", "chrome", "chromium"), "dosyalar": ("nautilus", "dolphin", "nemo", "thunar"),
             "hesap makinesi": ("calculator", "kcalc"), "ayarlar": ("org.gnome.settings", "systemsettings"),
             "terminal": ("ptyxis", "org.gnome.terminal", "org.gnome.console", "konsole", "xfce4-terminal")}
    for u in Gio.AppInfo.get_all():
        if not u.should_show():
            continue
        isim, kimlik = sade(u.get_display_name()), sade(u.get_id() or "")
        puan = (5 if isim == aranan else 4 if isim.startswith(aranan) else 3 if aranan in isim
                else 2 if aranan in kimlik or any(e in kimlik for e in esler.get(aranan, ())) else 0)
        if puan > en_iyi[0]:
            en_iyi = (puan, u)
    return en_iyi[1]


def uygulama_ac(ad):
    u = uygulama_bul(ad)
    if not u:
        return f"'{ad}' adlı bir uygulama kurulu değil."
    baslat("gio", "launch", u.get_filename())
    return f"{u.get_display_name()} açıldı."


def site_ac(adres):
    adres = adres.strip()
    if not re.match(r"https?://", adres):
        adres = ("https://" + adres if re.fullmatch(r"[\w-]+(\.[\w-]+)+(/\S*)?", adres)
                 else "https://duckduckgo.com/?q=" + urllib.parse.quote_plus(adres))
    baslat("xdg-open", adres)
    return f"Tarayıcıda açıldı: {adres}"


def youtube_ac(arama):
    baslat("xdg-open", "https://www.youtube.com/results?search_query=" + urllib.parse.quote_plus(arama))
    return f"YouTube'da '{arama}' araması açıldı."


def dosya_bul(ad):
    aranan, bulunan = sade(ad), []
    for kok, klasorler, dosyalar in os.walk(EV):
        klasorler[:] = [k for k in klasorler if not k.startswith(".")
                        and k not in ("node_modules", "snap", "tini-ai", "__pycache__")]
        if len(Path(kok).relative_to(EV).parts) > 6:
            klasorler[:] = []
        bulunan += [str(Path(kok) / d) for d in klasorler + dosyalar
                    if aranan in sade(d) and not d.startswith(".")]
        if len(bulunan) >= 10:
            break
    return "\n".join(bulunan[:10]) or "Böyle bir dosya bulunamadı."


def dosya_ac(yol):
    y = Path(yol).expanduser().resolve()
    if not y.exists() or not y.is_relative_to(EV):
        return "Ev klasöründe böyle bir dosya yok. Önce dosya_bul ile tam yolunu bul."
    if y.is_file() and (y.suffix in (".desktop", ".sh", ".appimage") or os.access(y, os.X_OK)):
        return "Bu çalıştırılabilir bir dosya, güvenlik için açılmadı."
    baslat("xdg-open", str(y))
    return f"Açıldı: {y}"


# --- ses ve müzik ---
def _ses(wpctl, pactl):
    """PipeWire'da wpctl, eski PulseAudio'da pactl."""
    komut = ["wpctl", *wpctl] if shutil.which("wpctl") else ["pactl", *pactl]
    return subprocess.run(komut, check=True, timeout=5, capture_output=True, text=True,
                          env=ortam() | {"LC_ALL": "C"}).stdout


def ses_ayarla(yuzde):
    yuzde = max(0, min(100, int(_sayidan(yuzde))))
    _ses(["set-volume", "@DEFAULT_AUDIO_SINK@", f"{yuzde}%"], ["set-sink-volume", "@DEFAULT_SINK@", f"{yuzde}%"])
    return f"Ses yüzde {yuzde} oldu."


def ses_degistir(islem):
    s = sade(islem)
    if s in ("sustur", "kapat", "ac"):
        kapali = "0" if s == "ac" else "1"
        _ses(["set-mute", "@DEFAULT_AUDIO_SINK@", kapali], ["set-sink-mute", "@DEFAULT_SINK@", kapali])
        return "Ses açıldı." if s == "ac" else "Ses kapatıldı."
    if s not in ("artir", "azalt"):
        return "İşlem artır, azalt, sustur veya aç olmalı."
    m = re.search(r"Volume:.*?(\d+)%|Volume: ([\d.]+)", _ses(["get-volume", "@DEFAULT_AUDIO_SINK@"], ["get-sink-volume", "@DEFAULT_SINK@"]))
    simdi = int(m[1]) if m[1] else round(100 * float(m[2]))
    return ses_ayarla(simdi + (15 if s == "artir" else -15))


def muzik(islem):
    yontem = {"oynat": "Play", "duraklat": "Pause", "sonraki": "Next", "onceki": "Previous"}.get(sade(islem))
    if not yontem:
        return "İşlem oynat, duraklat, sonraki veya önceki olmalı."
    yol = Gio.bus_get_sync(Gio.BusType.SESSION)
    adlar = yol.call_sync("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus",
                          "ListNames", None, None, 0, 3000).unpack()[0]
    calarlar = {}
    for a in adlar:
        if a.startswith("org.mpris.MediaPlayer2."):
            try:
                calarlar[a] = yol.call_sync(a, "/org/mpris/MediaPlayer2", "org.freedesktop.DBus.Properties", "Get", GLib.Variant(
                    "(ss)", ("org.mpris.MediaPlayer2.Player", "PlaybackStatus")), None, 0, 3000).unpack()[0]
            except GLib.Error:
                continue  # Kapanmakta olan bir çalar öbürlerini engellemesin.
    if not calarlar:
        return "Şu an açık bir müzik veya video yok."
    calan = [a for a, durum in calarlar.items() if durum == "Playing"]
    if yontem == "Play" and calan:
        return "Zaten çalıyor."
    if yontem == "Pause" and not calan:
        return "Şu an çalan bir şey yok."
    # Çalan yoksa duraklatılmış olan; hepsi birden çalmaya başlamasın.
    secilen = calan or [min(calarlar, key=lambda a: calarlar[a] != "Paused")]
    for a in secilen if yontem == "Pause" else secilen[:1]:
        yol.call_sync(a, "/org/mpris/MediaPlayer2", "org.mpris.MediaPlayer2.Player", yontem, None, None, 0, 3000)
    return f"{islem} yapıldı."


def bildir(metin):
    """Masaüstü bildirimi; kullanıcı kapatana kadar durur."""
    Gio.bus_get_sync(Gio.BusType.SESSION).call_sync(
        "org.freedesktop.Notifications", "/org/freedesktop/Notifications", "org.freedesktop.Notifications", "Notify",
        GLib.Variant("(susssasa{sv}i)", ("Tini AI", 0, str(Path(__file__).resolve().parent / "simge.svg"), "Tini", html.escape(metin, quote=False), [],
                                         {"urgency": GLib.Variant("y", 2)}, -1)), None, 0, 3000)


# --- internet ---
def adres_denetle(adres):
    """Yalnızca herkese açık siteler: ev ağına ve bu bilgisayara istek atılmaz."""
    p = urllib.parse.urlsplit(adres)
    if p.scheme not in ("http", "https") or not p.hostname:
        raise ValueError("geçersiz adres")
    for b in socket.getaddrinfo(p.hostname, p.port or 443, type=socket.SOCK_STREAM):
        if not ipaddress.ip_address(b[4][0]).is_global:
            raise ValueError("bu adrese izin yok")


class Yonlendirme(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, istek, fp, kod, msj, basliklar, yeni):
        adres_denetle(yeni)
        return super().redirect_request(istek, fp, kod, msj, basliklar, yeni)


def indir(adres, veri=None):
    adres_denetle(adres)
    acici = urllib.request.build_opener(Yonlendirme, urllib.request.ProxyHandler({}))
    with acici.open(urllib.request.Request(adres, veri, TARAYICI), timeout=12) as y:
        if "text" not in y.headers.get("Content-Type", "text"):
            raise ValueError("sayfa metin değil")
        return y.read(2_000_000).decode(y.headers.get_content_charset() or "utf-8", "replace")


def metne(h):
    h = re.sub(r"(?is)<(script|style|noscript|svg|nav|footer|header)\b.*?</\1>", " ", h)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", h))).strip()


def internette_ara(sorgu):
    s = indir("https://html.duckduckgo.com/html/", urllib.parse.urlencode({"q": sorgu, "kl": "tr-tr"}).encode())
    sonuc = []
    for m in re.finditer(r'(?s)class="result__a"[^>]*href="([^"]+)"[^>]*>(.*?)</a>(.*?)(?=class="result__a"|$)', s):
        adres = html.unescape(m[1])
        adres = urllib.parse.parse_qs(urllib.parse.urlsplit(adres).query).get("uddg", [adres])[0]
        if "duckduckgo.com/y.js" in adres:
            continue  # reklam
        ozet = re.search(r'(?s)class="result__snippet"[^>]*>(.*?)</a>', m[3])
        sonuc.append(f"{metne(m[2])}\n{metne(ozet[1]) if ozet else ''}\n{adres}")
        if len(sonuc) == 5:
            break
    return "\n\n".join(sonuc) or "Sonuç bulunamadı."


def sayfa_oku(adres):
    return metne(indir(adres))[:4000]


HAVA = {0: "açık", 1: "çoğunlukla açık", 2: "parçalı bulutlu", 3: "kapalı", 45: "sisli", 48: "sisli",
        51: "hafif çiseli", 53: "çiseli", 55: "yoğun çiseli", 61: "hafif yağmurlu", 63: "yağmurlu",
        65: "kuvvetli yağmurlu", 71: "hafif karlı", 73: "karlı", 75: "yoğun karlı", 80: "sağanak yağışlı",
        81: "sağanak yağışlı", 82: "kuvvetli sağanak", 85: "kar sağanaklı", 86: "kar sağanaklı",
        95: "gök gürültülü fırtına", 96: "dolulu fırtına", 99: "dolulu fırtına"}


def hava_durumu(sehir):
    def getir(adres, **a):
        with urllib.request.urlopen(urllib.request.Request(
                adres + "?" + urllib.parse.urlencode(a), headers=TARAYICI), timeout=12) as y:
            return json.load(y)
    yerler = getir("https://geocoding-api.open-meteo.com/v1/search", name=sehir, count=1, language="tr").get("results")
    if not yerler:
        return f"{sehir} adlı bir yer bulunamadı."
    y = yerler[0]
    v = getir("https://api.open-meteo.com/v1/forecast", latitude=y["latitude"], longitude=y["longitude"],
              current="temperature_2m,weather_code", timezone="auto", forecast_days=4,
              daily="weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max")
    g = v["daily"]
    satir = [f"{y['name']} şu an: {v['current']['temperature_2m']:.0f} derece, {HAVA.get(v['current']['weather_code'], 'değişken')}"]
    for i, gun in enumerate(("bugün", "yarın", "öbür gün", "3 gün sonra")):
        satir.append(f"{gun} ({g['time'][i]}): {HAVA.get(g['weather_code'][i], 'değişken')}, en düşük {g['temperature_2m_min'][i]:.0f}, "
                     f"en yüksek {g['temperature_2m_max'][i]:.0f} derece, yağış ihtimali yüzde {g['precipitation_probability_max'][i]}")
    return "\n".join(satir)


PARA = {"dolar": "USD", "euro": "EUR", "avro": "EUR", "sterlin": "GBP", "pound": "GBP", "lira": "TRY", "tl": "TRY",
        "turk lirasi": "TRY", "yen": "JPY", "frank": "CHF"}


def doviz(miktar, birim, hedef):
    """Avrupa Merkez Bankası'nın günlük kuru (frankfurter.dev)."""
    b, h = (PARA.get(sade(x), x.strip().upper()) for x in (birim, hedef))
    if not all(re.fullmatch("[A-Z]{3}", x) for x in (b, h)):
        return "Para birimi dolar, euro, sterlin, lira ya da USD gibi bir kod olmalı."
    n = _sayidan(re.sub(r"\b\d{1,3}(?:\.\d{3})+\b", lambda m: m[0].replace(".", ""), miktar))  # 1.500 dolar
    if b == h:
        return f"{sayi_yaz(n)} {b}"
    try:
        with urllib.request.urlopen(urllib.request.Request(
                "https://api.frankfurter.dev/v1/latest?" + urllib.parse.urlencode({"base": b, "symbols": h}),
                headers=TARAYICI), timeout=12) as y:
            v = json.load(y)
    except urllib.error.HTTPError as hata:
        if hata.code == 404:
            return f"{b} için kur yok."
        raise
    return f"{sayi_yaz(n)} {b} = {sayi_yaz(round(n * v['rates'][h], 2))} {h} (Avrupa Merkez Bankası kuru, {v['date']}; bankalarda biraz farklı olabilir)"


def bilgisayar_durumu():
    d = shutil.disk_usage(EV)
    bellek = dict(re.findall(r"(\w+):\s+(\d+)", Path("/proc/meminfo").read_text()))
    isletim = re.search(r'PRETTY_NAME="(.*?)"', Path("/etc/os-release").read_text())[1]
    satir = [f"İşletim sistemi: {isletim} (Linux)",
             f"Disk: {d.free / 1e9:.0f} GB boş, toplam {d.total / 1e9:.0f} GB",
             f"RAM: {int(bellek['MemAvailable']) / 1048576:.1f} GB boş, toplam {int(bellek['MemTotal']) / 1048576:.1f} GB",
             f"İşlemci yükü: yüzde {min(100, 100 * os.getloadavg()[0] / os.cpu_count()):.0f}"]
    if shutil.which("nvidia-smi"):
        s = subprocess.run(["nvidia-smi", "--query-gpu=name,temperature.gpu,memory.used,memory.total",
                            "--format=csv,noheader"], capture_output=True, text=True, timeout=10)
        if s.returncode == 0:
            satir.append("Ekran kartı (ad, sıcaklık, dolu bellek, toplam bellek): " + s.stdout.strip())
    for b in Path("/sys/class/power_supply").glob("BAT*/capacity"):
        satir.append(f"Pil: yüzde {b.read_text().strip()}")
    return "\n".join(satir)


# --- hesap ---
def sayi_yaz(x):
    """7006652.0 -> "7006652", 0.1+0.2 -> "0.3"."""
    return f"{x:.6g}" if 0 < abs(x) < 1e-4 else f"{x:.6f}".rstrip("0").rstrip(".")


def hesapla(islem):
    """Yalnızca sayılar ve dört işlem; başka hiçbir kod çalışmaz."""
    isler = {ast.Add: operator.add, ast.Sub: operator.sub, ast.Mult: operator.mul, ast.Div: operator.truediv,
             ast.Mod: operator.mod, ast.FloorDiv: operator.floordiv, ast.USub: operator.neg}

    def coz(d):
        if isinstance(d, ast.Constant) and type(d.value) in (int, float):
            return d.value
        if isinstance(d, ast.BinOp) and type(d.op) in isler:
            return isler[type(d.op)](coz(d.left), coz(d.right))
        if isinstance(d, ast.UnaryOp) and type(d.op) in isler:
            return isler[type(d.op)](coz(d.operand))
        raise ValueError("yalnızca sayılar ve + - * / % kullanılabilir")
    metin = re.sub(r"\d{1,3}(?:\.\d{3})+(?=,\d)|\d{1,3}(?:\.\d{3}){2,}", lambda m: m[0].replace(".", ""), islem[:200])  # 1.500,50
    metin = metin.replace("×", "*").replace("÷", "/").replace(",", ".").strip()
    return f"{islem} = {sayi_yaz(coz(ast.parse(metin, mode='eval').body))}"


def saat_hesapla(saat, eklenecek_saat):
    s, d = (re.split(r"[.:]", saat.strip()) + ["0"])[:2]
    top = (int(s) * 60 + int(d) + round(float(eklenecek_saat.replace(",", ".")) * 60)) % 1440
    return f"Saat {top // 60:02d}.{top % 60:02d}"


def tarih_hesapla(gun_sonra):
    t = datetime.date.today() + datetime.timedelta(days=int(gun_sonra))
    gun = ("pazartesi", "salı", "çarşamba", "perşembe", "cuma", "cumartesi", "pazar")[t.weekday()]
    return f"Bugünden {gun_sonra} gün sonrası {t:%d.%m.%Y}, {gun}"


# --- onay isteyenler ---
KOMUT_SURESI = 90


def komut_calistir(komut):
    s = subprocess.Popen(["bash", "-c", komut], cwd=EV, env=ortam(), stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                         stderr=subprocess.STDOUT, text=True, errors="replace", start_new_session=True)
    try:
        cikti, _ = s.communicate(timeout=KOMUT_SURESI)
    except subprocess.TimeoutExpired:
        os.killpg(s.pid, signal.SIGKILL)  # Yalnızca bash değil, başlattıkları da dursun.
        s.communicate()
        return f"Komut {KOMUT_SURESI} saniyede bitmedi ve durduruldu."
    return f"Çıkış kodu {s.returncode}\n{cikti.strip()[-3000:] or '(çıktı yok)'}"


def dosya_yaz(yol, icerik):
    y = (EV / Path(yol).expanduser()).resolve()
    if not y.is_relative_to(EV) or any(p.startswith(".") for p in y.relative_to(EV).parts):
        return "Yalnızca ev klasöründeki gizli olmayan yerlere yazabilirim."
    if y.exists():
        return "Bu dosya zaten var, üzerine yazmadım. Başka bir ad seç."
    y.parent.mkdir(parents=True, exist_ok=True)
    y.write_text(icerik, encoding="utf-8")
    return f"Yazıldı: {y}"


def discord_ara(kisi):
    """Discord'da kişinin sohbetini açar; doğru kişi olduğunu görürse arama kısayolunu yollar."""
    from Xlib import X, XK, display, protocol
    from Xlib.ext import xtest
    d = display.Display()
    kok = d.screen().root
    atom = d.intern_atom

    def pencere():
        liste = kok.get_full_property(atom("_NET_CLIENT_LIST"), X.AnyPropertyType)
        for no in liste.value if liste else ():
            p = d.create_resource_object("window", no)
            try:
                if "discord" in " ".join(p.get_wm_class() or ()).lower():
                    return p
            except Exception:
                continue

    def baslik(p):
        b = p.get_full_property(atom("_NET_WM_NAME"), X.AnyPropertyType)
        return b.value.decode("utf-8", "replace") if b else ""

    def odakta(p):
        a = kok.get_full_property(atom("_NET_ACTIVE_WINDOW"), X.AnyPropertyType)
        return bool(a and a.value[0] == p.id)

    p = pencere()
    if not p:
        if "açıldı" not in uygulama_ac("discord"):
            return "Discord kurulu değil."
        for _ in range(60):
            time.sleep(0.5)
            if (p := pencere()) and "discord" in baslik(p).lower():
                break
        else:
            return "Discord açılamadı."
        time.sleep(6)
    kok.send_event(protocol.event.ClientMessage(
        window=p, client_type=atom("_NET_ACTIVE_WINDOW"), data=(32, [2, X.CurrentTime, 0, 0, 0])),
        event_mask=X.SubstructureRedirectMask | X.SubstructureNotifyMask)
    d.sync()
    time.sleep(0.8)
    if not odakta(p):
        return "Discord penceresini öne getiremedim. Kullanıcı Discord'a bir kez tıklayıp tekrar denesin."

    def tus(sim, *basili):
        if not odakta(p):
            raise RuntimeError("Discord penceresi arkada kaldı, durdum.")
        kod = d.keysym_to_keycode(sim)
        if not kod:
            return
        ek = list(basili)
        if d.keycode_to_keysym(kod, 0) != sim and d.keycode_to_keysym(kod, 1) == sim:
            ek.append(XK.XK_Shift_L)
        kodlar = [d.keysym_to_keycode(b) for b in ek] + [kod]
        for k in kodlar:
            xtest.fake_input(d, X.KeyPress, k)
        for k in reversed(kodlar):
            xtest.fake_input(d, X.KeyRelease, k)
        d.sync()
        time.sleep(0.05)

    ozel = {"ğ": 0x2bb, "ı": 0x2b9, "ş": 0x2ba}
    tus(XK.XK_k, XK.XK_Control_L)
    time.sleep(0.6)
    for h in "@" + kisi.replace("I", "ı").replace("İ", "i").lower():
        sim = ozel.get(h, ord(h))
        tus(sim if h != "@" and d.keysym_to_keycode(sim) else ord(sade(h) or " ")) if h != "@" else None
    time.sleep(1.2)
    tus(XK.XK_Return)
    time.sleep(1.5)
    if sade(kisi).split()[0] not in sade(baslik(p)):
        return f"Discord'da '{kisi}' ile eşleşen sohbeti açamadım (açılan: {baslik(p)}). Kimseyi aramadım."
    tus(XK.XK_apostrophe, XK.XK_Control_L)
    return f"{baslik(p)} sohbeti açıldı ve arama kısayolu gönderildi. Arama başlamadıysa telefon simgesine basılmalı."


# --- Liquid Glass başlatıcısı ---
LGL = "/opt/liquid-glass-launcher/bin/liquid-glass-launcher"
LGL_AYAR = Path(os.environ.get("XDG_CONFIG_HOME") or EV / ".config") / "liquid-glass-launcher/settings.json"
EVET = {"evet", "ac", "acik", "true", "1", "on"}
HAYIR = {"hayir", "kapat", "kapali", "false", "0", "off"}


def _secim(tablo):
    def cevir(d):
        d = sade(d)
        for deger, sozler in tablo.items():
            if d == sade(deger) or d in sozler:
                return deger
        raise ValueError("şunlardan biri olmalı: " + ", ".join(tablo))
    return cevir


def _sayidan(d):
    m = re.search(r"-?\d+(?:[.,]\d+)?", str(d))
    if not m:
        raise ValueError("bir sayı olmalı")
    return float(m.group().replace(",", "."))


def _sayi(alt, ust, tam=True):
    def cevir(d):
        s = _sayidan(d)
        if not alt <= s <= ust:
            raise ValueError(f"{alt} ile {ust} arası olmalı")
        return int(round(s)) if tam else s
    return cevir


def _evet_hayir(d):
    d = sade(d)
    if d in EVET:
        return True
    if d in HAYIR:
        return False
    raise ValueError("evet ya da hayır olmalı")


def _renk(d):
    d = d.strip()
    if not re.fullmatch(r"#?[0-9a-fA-F]{6}", d):
        raise ValueError("#0A84FF gibi bir renk kodu olmalı")
    return "#" + d.lstrip("#").upper()


def _resim(d):
    if sade(d) in {"yok", "kaldir", "hicbiri", "none", "null"}:
        return None
    p = Path(d).expanduser()
    p = p if p.is_absolute() else EV / p
    if not p.is_file():
        raise ValueError(f"{p} diye bir resim yok, önce dosya_bul ile tam yolunu bul")
    return str(p)


def _cam(d):
    s = _sayidan(d)
    s = s / 100 if s > 1 else s
    if not 0 <= s <= 1:
        raise ValueError("0 ile 100 arası olmalı")
    return round(s, 2)


# Türkçe ad: (dosyadaki ad, çevirici, okunur açıklama)
LGL_AYARLAR = {
    "tema": ("theme", _secim({"DARK": {"koyu", "karanlik", "gece", "dark"}, "LIGHT": {"aydinlik", "acik renk", "beyaz", "gunduz", "light"}}), "koyu veya aydınlık"),
    "simge_boyutu": ("iconSize", _sayi(48, 112), "48-112"),
    "sutun": ("columns", _sayi(4, 10), "4-10"),
    "satir": ("rows", _sayi(2, 7), "2-7"),
    "cam_yogunlugu": ("glassIntensity", _cam, "yüzde 0-100"),
    "bulaniklik": ("blurRadius", _sayi(0, 120), "0-120"),
    "duvar_kagidi": ("wallpaperPath", _resim, "resim yolu veya yok"),
    "hareket": ("motion", _secim({"REDUCED": {"az", "azaltilmis", "sade"}, "STANDARD": {"normal", "standart", "orta"}, "RICH": {"zengin", "cok", "bol", "canli"}}), "az, normal veya zengin"),
    "acilis_gorunumu": ("defaultView", _secim({"HOME": {"ana", "ana ekran", "home"}, "LIBRARY": {"kutuphane", "tum uygulamalar", "library"}}), "ana ekran veya kütüphane"),
    "widgetlar": ("showWidgets", _evet_hayir, "evet/hayır"),
    "oneriler": ("showSuggestions", _evet_hayir, "evet/hayır"),
    "acinca_gizle": ("hideOnLaunch", _evet_hayir, "uygulama açınca gizlensin mi"),
    "odak_gidince_gizle": ("hideOnFocusLoss", _evet_hayir, "başka yere tıklayınca gizlensin mi"),
    "asistan": ("assistantEnabled", _evet_hayir, "yapay zekâ asistanı açık mı"),
    "kilit_rengi": ("lockColor", _renk, "renk kodu"),
    "kilit_vurgu_rengi": ("lockAccent", _renk, "renk kodu"),
    "kilit_duvar_kagidi": ("lockUseWallpaper", _evet_hayir, "evet/hayır"),
}
LGL_LISTE = {"ana_ekrana_ekle": ("homeApps", True), "ana_ekrandan_cikar": ("homeApps", False),
             "favorilere_ekle": ("favorites", True), "favorilerden_cikar": ("favorites", False)}


def _lgl_pid():
    r = subprocess.run(["pgrep", "-af", "liquid-glass-launcher"], capture_output=True, text=True)
    return [s for s in r.stdout.splitlines() if "pgrep" not in s and "/bin/liquid-glass-launcher" in s]


def baslatici_durumu():
    if not os.path.exists(LGL):
        return "Liquid Glass Launcher kurulu değil."
    a = json.loads(LGL_AYAR.read_text()) if LGL_AYAR.exists() else {}
    satirlar = [f"{tr}: {a.get(ad, 'varsayılan')} ({aciklama})" for tr, (ad, _c, aciklama) in LGL_AYARLAR.items()]
    satirlar.append("ana ekran uygulamaları: " + (", ".join(a.get("homeApps", [])) or "yok"))
    satirlar.append("favoriler: " + (", ".join(a.get("favorites", [])) or "yok"))
    satirlar.append("Çalışıyor mu: " + ("evet" if _lgl_pid() else "hayır"))
    return "\n".join(satirlar)


def baslatici_ayarla(ayar, deger):
    if not os.path.exists(LGL):
        return "Liquid Glass Launcher kurulu değil."
    anahtar = sade(ayar).replace(" ", "_")
    if anahtar not in LGL_AYARLAR and anahtar not in LGL_LISTE:
        return "Böyle bir ayar yok. Olanlar: " + ", ".join([*LGL_AYARLAR, *LGL_LISTE])
    a = json.loads(LGL_AYAR.read_text()) if LGL_AYAR.exists() else {}
    if anahtar in LGL_AYARLAR:
        ad, cevir, _a = LGL_AYARLAR[anahtar]
        try:
            yeni = cevir(deger)
        except ValueError as h:
            return f"'{deger}' olmaz: {h}."
        eski, a[ad] = a.get(ad), yeni
        ozet = f"{anahtar}: {eski} -> {yeni}"
    else:
        ad, ekle = LGL_LISTE[anahtar]
        u = uygulama_bul(deger)
        if not u:
            return f"'{deger}' adlı bir uygulama kurulu değil."
        liste = [x for x in a.get(ad, []) if x != u.get_id()]
        if ekle:
            liste.append(u.get_id())
        a[ad] = liste
        ozet = f"{u.get_display_name()} {'eklendi' if ekle else 'çıkarıldı'} ({anahtar})"
    calisiyor = _lgl_pid()
    kabuk = any("--shell" in s for s in calisiyor)
    if calisiyor and not kabuk:   # Açıkken yazarsak kapanırken eskisini geri yazar.
        subprocess.run([LGL, "--quit"], env=ortam(), capture_output=True, timeout=10)
        for _ in range(50):
            if not _lgl_pid():
                break
            time.sleep(0.1)
    LGL_AYAR.parent.mkdir(parents=True, exist_ok=True)
    yedek = LGL_AYAR.with_name("settings.json.tini-yedek")
    if LGL_AYAR.exists() and not yedek.exists():
        shutil.copy2(LGL_AYAR, yedek)
    LGL_AYAR.write_text(json.dumps(a, indent=4, ensure_ascii=False))
    if kabuk:
        return f"Kaydedildi: {ozet}. Başlatıcı masaüstü kabuğu olarak çalıştığı için oturum yeniden açılınca görünecek."
    if calisiyor:
        baslat(LGL, "--hidden")
        return f"Kaydedildi ve başlatıcı yeniden açıldı: {ozet}."
    return f"Kaydedildi: {ozet}. Başlatıcı açılınca görünecek."


def baslatici_ac(islem):
    if not os.path.exists(LGL):
        return "Liquid Glass Launcher kurulu değil."
    bayrak = {"ac": None, "goster": None, "ara": "--search", "arama": "--search",
              "asistan": "--assistant", "gizle": "--hide", "kapat": "--quit"}
    s = sade(islem)
    if s not in bayrak:
        return "İşlem şunlardan biri olmalı: aç, ara, asistan, gizle, kapat"
    baslat(*[LGL] + ([bayrak[s]] if bayrak[s] else []))
    return {"ac": "Başlatıcı açıldı.", "goster": "Başlatıcı açıldı.", "ara": "Başlatıcı aramayla açıldı.",
            "arama": "Başlatıcı aramayla açıldı.", "asistan": "Başlatıcının asistanı açıldı.",
            "gizle": "Başlatıcı gizlendi.", "kapat": "Başlatıcı kapatıldı."}[s]


def _(ad, aciklama, /, **alanlar):
    return {"type": "function", "function": {"name": ad, "description": aciklama, "parameters": {
        "type": "object", "required": list(alanlar),
        "properties": {a: {"type": "integer" if a == "yuzde" else "string", "description": t}
                       for a, t in alanlar.items()}}}}


TANIM = [
    _("uygulama_ac", "Bilgisayarda kurulu bir uygulamayı açar (Firefox, Discord, Steam, dosyalar...).", ad="Uygulamanın adı"),
    _("site_ac", "Tarayıcıda bir siteyi ya da arama sonucunu kullanıcıya açar.", adres="Site adresi veya aranacak söz"),
    _("youtube_ac", "YouTube'da video veya şarkı araması açar.", arama="Aranacak video veya şarkı"),
    _("internette_ara", "Güncel bilgi, haber, maç sonucu, fiyat veya emin olmadığın şeyler için internette arar ve sonuçları sana verir.", sorgu="Arama sözü"),
    _("hava_durumu", "Bir şehrin şu anki havasını ve dört günlük tahminini verir.", sehir="Şehir adı"),
    _("doviz", "Güncel kurla para birimi çevirir. Dolar, euro kaç lira gibi sorularda kullan.", miktar="Örnek: 100", birim="dolar, euro, sterlin, lira...", hedef="Çevrilecek birim, örnek: lira"),
    _("hesapla", "Matematik işlemini kesin hesaplar. Her hesapta kullan.", islem="Örnek: 240 * 0.75"),
    _("saat_hesapla", "Bir saate süre ekler veya çıkarır. Uyku, buluşma, varış saati için kullan.", saat="Örnek: 22.30", eklenecek_saat="Eklenecek saat, örnek: 7 veya -1.5"),
    _("tarih_hesapla", "Bugünden belli gün sonrasının tarihini ve gününü verir.", gun_sonra="Gün sayısı, geçmiş için eksi"),
    _("bilgisayar_durumu", "Bu bilgisayarın boş disk yerini, RAM'ini, işlemcisini, ekran kartını ve pilini söyler."),
    _("sayfa_oku", "Bir internet sayfasının yazısını sana getirir.", adres="Tam adres"),
    _("ses_ayarla", "Bilgisayarın ses düzeyini ayarlar.", yuzde="0 ile 100 arası"),
    _("ses_degistir", "Sesi biraz artırır, azaltır, kapatır ya da açar.", islem="artır, azalt, sustur veya aç"),
    _("muzik", "Çalan müziği veya videoyu yönetir.", islem="oynat, duraklat, sonraki veya önceki"),
    _("dosya_bul", "Kullanıcının dosyalarını adına göre arar.", ad="Dosya adının bir parçası"),
    _("dosya_ac", "Bir dosyayı veya klasörü açar.", yol="Dosyanın tam yolu"),
    _("dosya_yaz", "Yeni bir dosya oluşturup içine yazar.", yol="Örnek: Belgeler/notlar.txt", icerik="Dosyanın içeriği"),
    _("komut_calistir", "Başka araçla yapılamayan işler için terminalde bash komutu çalıştırır.", komut="Tek satır bash komutu"),
    _("baslatici_durumu", "Liquid Glass Launcher (uygulama başlatıcısı) ayarlarının şu anki hâlini verir. Değiştirmeden önce bak."),
    _("baslatici_ayarla", "Liquid Glass Launcher'ı özelleştirir: tema, simge boyutu, sütun, satır, cam yoğunluğu, bulanıklık, duvar kağıdı, hareket, açılış görünümü, widgetlar, öneriler, gizlenme, asistan, kilit ekranı renkleri; ana ekrana veya favorilere uygulama ekler ya da çıkarır. Her ayar için ayrı çağır.", ayar="tema, simge_boyutu, sutun, satir, cam_yogunlugu, bulaniklik, duvar_kagidi, hareket, acilis_gorunumu, widgetlar, oneriler, acinca_gizle, odak_gidince_gizle, asistan, kilit_rengi, kilit_vurgu_rengi, kilit_duvar_kagidi, ana_ekrana_ekle, ana_ekrandan_cikar, favorilere_ekle, favorilerden_cikar", deger="Yeni değer. Örnek: koyu, 80, yüzde 60, evet, #0A84FF, Resimler/deniz.jpg veya uygulama adı"),
    _("baslatici_ac", "Liquid Glass Launcher'ı açar, aramasını veya yapay zekâ asistanını gösterir, gizler ya da kapatır.", islem="aç, ara, asistan, gizle veya kapat"),
    _("discord_ara", "Discord'da bir arkadaşı sesli arar.", kisi="Arkadaşın Discord'daki adı"),
]
ISLEV = {t["function"]["name"]: globals()[t["function"]["name"]] for t in TANIM}
def _yazma_onayi(a):
    """İçerik kesilmeden gösterilir; boyu da yazar ki aşağı kaydırılacak yer olduğu anlaşılsın."""
    i = a["icerik"]
    return (f"Bu dosyayı oluşturayım mı?\n\n{a['yol']}\n{len(i)} karakter, {len(i.splitlines())} satır\n\n{i}")


ONAY = {
    "komut_calistir": lambda a: f"Bu komutu çalıştırayım mı?\n\n{a['komut']}",
    "dosya_yaz": _yazma_onayi,
    "discord_ara": lambda a: f"Discord'da şu kişiyi arayayım mı?\n\n{a['kisi']}",
}
ANLAT = {"baslatici_ayarla": "Başlatıcıyı ayarlıyorum", "internette_ara": "İnternette arıyorum", "doviz": "Kura bakıyorum", "sayfa_oku": "Sayfayı okuyorum", "dosya_bul": "Dosyalarına bakıyorum"}


def calistir(ad, girdi, onay_iste, sunulan=None, ek_tanim=(), ek_islev=None):
    """Bir aracı çalıştırır. Sonuç her zaman modele gidecek bir yazıdır.
    sunulan: bu istekte modele verilen araçların adları; başkası çalıştırılmaz."""
    islev = ISLEV | (ek_islev or {})
    if ad not in islev or (sunulan is not None and ad not in sunulan):
        return "Böyle bir araç yok."
    try:
        gerekli = next(t for t in [*TANIM, *ek_tanim] if t["function"]["name"] == ad)["function"]["parameters"]["required"]
        girdi = {k: str(girdi[k]) for k in gerekli}
    except (KeyError, TypeError):
        return "Eksik bilgi: " + ", ".join(gerekli)
    if ad in ONAY and not izinler.izinli_mi(ad, girdi):
        hep = izinler.kural(ad, girdi)
        cevap = onay_iste(ONAY[ad](girdi), hep and hep["metin"])
        if cevap == "hep" and hep:
            izinler.ekle(hep)
        elif cevap != "evet":
            return "Kullanıcı izin vermedi. Yapma ve başka yoldan da deneme."
    try:
        return islev[ad](**girdi)
    except Exception as h:
        return f"Olmadı: {h}"
