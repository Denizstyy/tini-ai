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

# Bunlar her işi yapabildiği için "bir daha sorma" sunulmaz, her seferinde sorulur.
HEP_SOR = {
    "sudo", "su", "pkexec", "doas", "rm", "rmdir", "dd", "mkfs", "shred", "wipefs", "fdisk",
    "parted", "chmod", "chown", "chattr", "mv", "cp", "ln", "truncate", "kill", "pkill", "killall",
    "shutdown", "reboot", "poweroff", "halt", "systemctl", "loginctl", "crontab", "at",
    "bash", "sh", "zsh", "fish", "dash", "python", "python3", "perl", "ruby", "node", "php", "lua",
    "env", "xargs", "eval", "exec", "source", ".", "nohup", "setsid", "timeout", "watch", "nice",
    "find", "awk", "sed", "tee", "curl", "wget", "ssh", "scp", "rsync", "nc", "git-shell",
    "flatpak-spawn", "gio", "xdg-open", "dbus-send", "gsettings", "dconf",
}
# Bunlarda alt komut da önemli: "git status" ile "git push" ayrı izinlerdir.
IKI_KELIME = {"git", "apt", "apt-get", "dnf", "flatpak", "snap", "npm", "pip", "pip3", "docker",
              "podman", "nmcli", "pactl", "playerctl", "gnome-extensions"}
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
    if BIRLESIK.search(komut):
        return None
    try:
        kelimeler = shlex.split(komut)
    except ValueError:
        return None
    if not kelimeler or "=" in kelimeler[0] or kelimeler[0] in HEP_SOR or "/" in kelimeler[0]:
        return None
    return kelimeler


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
        if k[0] in IKI_KELIME:
            if len(k) < 2 or k[1].startswith("-"):
                return None  # "git -C x push" gibi: alt komut belirsiz, hep sorulur.
            bas = k[:2]
        else:
            bas = k[:1]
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
