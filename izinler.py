"""Hep izin verilen işler: Claude Code'daki "Evet, bir daha sorma" gibi.

İzin her şeye değil, işin türüne verilir: aynı komut (ls, git status), aynı klasöre
dosya yazma, Discord'da aynı kişiyi arama. Kurallar izinler.json'da durur, yeniden
kurulumda silinmez; menüdeki İzinler bölümünden geri alınır.
"""
import json
import os
import re
import shlex
from pathlib import Path

KOK = Path(__file__).resolve().parent
DOSYA = KOK / "izinler.json"
EV = Path.home()

# "Bir daha sorma" yalnızca burada ve ALT_KOMUT'ta yazan komutlara sunulur: dosya silemeyen, üzerine
# yazamayan ve başka komut çalıştıramayanlar. Listede olmayan her şey, tanınmasa da, her seferinde sorulur.
GUVENLI = set("""
ls pwd cat head tail wc cut tr nl tac rev fold column comm cmp diff grep egrep fgrep strings od hexdump jq seq
stat du df basename dirname realpath readlink md5sum sha1sum sha256sum sha512sum b2sum cksum
echo printf date cal uptime uname whoami id groups locale getent which type nproc arch
free vmstat lscpu lsblk lsusb lspci lsmod lsof sensors upower acpi ps pgrep pidof
ping host nslookup dig ss notify-send wpctl amixer brightnessctl
""".split())
# Bunlarda alt komut da önemli: "git status" ile "git add" ayrı izinlerdir. Yalnızca burada yazan
# alt komutlara izin verilebilir; "docker run", "git clean", "npm exec" gibi kalanlar hep sorulur.
ALT_KOMUT = {ad: set(altlar.split()) for ad, altlar in {
    "git": "status log diff show blame shortlog describe rev-parse ls-files add commit",
    "apt": "list search show policy", "dnf": "list search info repolist check-update",
    "flatpak": "list search info remotes history ps", "snap": "list find info version",
    "npm": "ls list view search outdated ping", "pip": "list show freeze check", "pip3": "list show freeze check",
    "docker": "ps images logs version info stats top inspect search",
    "podman": "ps images logs version info stats top inspect search",
    "nmcli": "general networking radio device monitor",
    "pactl": "list info stat get-default-sink get-default-source get-sink-volume get-sink-mute get-source-volume "
             "get-source-mute set-default-sink set-default-source set-sink-volume set-sink-mute set-source-volume "
             "set-source-mute set-card-profile move-sink-input",
    "playerctl": "play pause play-pause stop next previous status metadata volume position shuffle loop",
    "gnome-extensions": "list info show enable disable prefs",
}.items()}
# Birden çok komutu birleştiren ya da değişken açan işaretler: böyle komutlar hep sorulur.
BIRLESIK = re.compile(r"[;&|`$<>(){}\n\r\\]")


def oku():
    try:
        liste = json.loads(DOSYA.read_text(encoding="utf-8"))
        return [k for k in liste if isinstance(k, dict) and {"arac", "anahtar", "metin"} <= k.keys()]
    except (OSError, ValueError):
        return []


def yaz(liste):
    gecici = DOSYA.with_suffix(".gecici")
    gecici.write_text(json.dumps(liste, ensure_ascii=False, indent=2), encoding="utf-8")
    os.replace(gecici, DOSYA)


def _komut_kelimeleri(komut):
    """Komutun kelimeleri; "bir daha sorma" denemeyecek bir komutsa None."""
    if BIRLESIK.search(komut):
        return None
    try:
        k = shlex.split(komut)
    except ValueError:
        return None
    if not k:
        return None
    if k[0] in ALT_KOMUT:
        if len(k) < 2 or k[1] not in ALT_KOMUT[k[0]]:
            return None  # "git -C x push" gibi: alt komut belirsiz, hep sorulur.
        if k[0] == "git" and any(x.startswith("--ou") for x in k):
            return None  # "git log --output=dosya" dosyanın üzerine yazar; git kısaltılmışını da kabul eder.
        return k
    return k if k[0] in GUVENLI else None


def _klasor(yol):
    y = (EV / Path(yol).expanduser()).resolve()
    if not y.is_relative_to(EV) or any(p.startswith(".") for p in y.relative_to(EV).parts):
        return None
    return y.parent.relative_to(EV).as_posix()


def kural(ad, girdi):
    """Bu iş için "bir daha sorma" sunulabilirse kuralı, sunulamazsa None verir."""
    if ad == "komut_calistir":
        k = _komut_kelimeleri(girdi["komut"])
        if not k:
            return None
        bas = k[:2] if k[0] in ALT_KOMUT else k[:1]
        anahtar = " ".join(bas)
        return {"arac": ad, "anahtar": anahtar, "metin": f"«{anahtar}» ile başlayan komutlar"}
    if ad == "dosya_yaz":
        k = _klasor(girdi["yol"])
        if k is None:
            return None
        yer = "ev klasörünün ve içindeki gizli olmayan her klasörün" if k == "." else f"~/{k} klasörünün ve alt klasörlerinin"
        return {"arac": ad, "anahtar": k, "metin": f"{yer} içine yeni dosya oluşturma"}
    if ad == "discord_ara":
        kisi = " ".join(girdi["kisi"].split())
        if not kisi:
            return None
        return {"arac": ad, "anahtar": kisi.casefold(), "metin": f"Discord'da {kisi} kişisini arama"}
    return None


def _uyar(kayit, ad, girdi):
    if kayit["arac"] != ad:
        return False
    if ad == "komut_calistir":
        k = _komut_kelimeleri(girdi["komut"])
        bas = kayit["anahtar"].split()
        return bool(k) and k[:len(bas)] == bas
    if ad == "dosya_yaz":
        k = _klasor(girdi["yol"])
        a = kayit["anahtar"]
        return k is not None and (a == "." or k == a or k.startswith(a + "/"))
    if ad == "discord_ara":
        return " ".join(girdi["kisi"].split()).casefold() == kayit["anahtar"]
    return False


def izinli_mi(ad, girdi):
    return any(_uyar(k, ad, girdi) for k in oku())


def ekle(yeni):
    liste = [k for k in oku() if (k["arac"], k["anahtar"]) != (yeni["arac"], yeni["anahtar"])]
    yaz(liste + [yeni])


def kaldir(arac, anahtar):
    yaz([k for k in oku() if (k["arac"], k["anahtar"]) != (arac, anahtar)])
