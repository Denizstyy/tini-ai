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

# Bunlara "bir daha sorma" sunulmaz, her seferinde sorulur: dosya silebilir, üzerine yazabilir
# ya da kendilerine verilen başka bir komutu çalıştırabilirler ("busybox rm", "timeout 5 rm").
# Sürümlü adlar da sayılır: python3.12, mkfs.ext4, vim.tiny (bkz. _adlar).
HEP_SOR = set("""
sudo sudoedit su pkexec doas run0 runuser sg setpriv capsh
rm rmdir unlink dd mkfs mke2fs mkswap shred wipefs blkdiscard fdisk sfdisk cfdisk gdisk sgdisk parted chmod chown
chgrp chattr setfacl mv cp ln install truncate fallocate split csplit rename mmv srm wipe trash trash-put trash-rm
trash-empty gtrash mount umount fusermount udisksctl cryptsetup lvm btrfs zfs zpool logrotate tmpreaper tmpwatch
kill pkill killall skill xkill fuser shutdown reboot poweroff halt systemctl loginctl journalctl crontab at batch

bash sh rbash zsh fish dash ash ksh ksh93 mksh lksh csh tcsh elvish nu pwsh xonsh busybox toybox sbase-box
python pypy ipython perl ruby irb node nodejs deno bun php lua luajit tclsh wish expect gjs guile rscript Rscript julia
java jshell groovy scala osascript mono dotnet wine sqlite sqlite3 mysql mariadb psql mongosh redis-cli
npx pnpm pnpx yarn corepack pipx uv uvx poetry conda mamba gem bundle composer cargo rustc go gcc g++ cc clang
make gmake cmake ninja meson just rake ant mvn gradle docker-compose podman-compose buildah nerdctl ctr crictl kubectl
toolbox distrobox distrobox-enter lxc incus virsh machinectl vagrant ansible bwrap firejail

env xargs parallel eval exec source . command builtin coproc time trap compgen complete bind mapfile readarray enable
alias fc if while until then do else nohup setsid timeout watch nice ionice chrt taskset numactl stdbuf unbuffer script
scriptreplay flock lockf chroot fakeroot fakechroot unshare nsenter setarch linux32 linux64 prlimit softlimit strace
ltrace gdb lldb valgrind perf catchsegv entr inotifywait incron run-parts start-stop-daemon daemonize systemd-run
systemd-inhibit systemd-nspawn systemd-tmpfiles systemd-cat caffeine gnome-session-inhibit dbus-run-session dbus-launch
xvfb-run xinit startx tmux screen byobu zellij dtach abduco ssh-agent sshpass proxychains torsocks catatonit tini dumb-init
gnome-terminal konsole xterm kitty alacritty foot ptyxis kgx

find fd fdfind awk gawk mawk nawk sed gsed ed ex vi vim nvim view vimdiff nano pico emacs emacsclient micro hx joe
tee sponge sort uniq shuf patch xxd tree yq rg ag ack bat batcat fzf man less more
tar bsdtar cpio pax ar zip unzip 7z 7za 7zz 7zr rar unrar gzip gunzip bzip2 bunzip2 xz unxz zstd unzstd lz4 dpkg dpkg-deb rpm
convert mogrify magick ffmpeg sox gpg openssl objcopy strip
curl wget aria2c yt-dlp youtube-dl ssh ssh-keygen scp sftp ftp lftp rsync rclone nc ncat netcat socat telnet git-shell

flatpak-spawn gio gvfs-trash gvfs-rm gapplication gtk-launch dex xdg-open xdg-desktop-menu dbus-send gdbus busctl qdbus
gsettings dconf xdotool ydotool wtype dotool
""".split())
# Bunlarda alt komut da önemli: "git status" ile "git add" ayrı izinlerdir. Yalnızca burada yazan
# alt komutlara izin verilebilir; "docker run", "git clean", "npm exec" gibi kalanlar hep sorulur.
ALT_KOMUT = {ad: set(altlar.split()) for ad, altlar in {
    "git": "status log diff show blame shortlog describe rev-parse ls-files add commit",
    "apt": "list search show policy", "apt-get": "", "dnf": "list search info repolist check-update",
    "flatpak": "list search info remotes history ps", "snap": "list find info version",
    "npm": "ls list view search outdated ping", "pip": "list show freeze check",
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


def _adlar(program):
    """Komutun sürümsüz adları da: python3.12 -> python3, python; mkfs.ext4 -> mkfs."""
    kok = program.split(".")[0]
    return {program, kok, re.sub(r"[-\d]+$", "", kok)}


def _komut_kelimeleri(komut):
    """Komutun kelimeleri; "bir daha sorma" denemeyecek bir komutsa None."""
    if BIRLESIK.search(komut):
        return None
    try:
        k = shlex.split(komut)
    except ValueError:
        return None
    # Düz bir ad olmalı: "/bin/rm", "A=1 rm", "! rm" ve "r?" gibi yazımlar başka komuta dönüşebilir.
    if not k or not re.fullmatch(r"\w[\w.+-]*", k[0]):
        return None
    adlar = _adlar(k[0])
    if adlar & HEP_SOR:
        return None
    if program := next((a for a in adlar if a in ALT_KOMUT), None):
        if len(k) < 2 or k[1] not in ALT_KOMUT[program]:
            return None  # "git -C x push" gibi: alt komut belirsiz, hep sorulur.
        if program == "git" and any(x.startswith("--ou") for x in k):
            return None  # "git log --output=dosya" dosyanın üzerine yazar; git kısaltılmışını da kabul eder.
    return k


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
        bas = k[:2] if _adlar(k[0]) & ALT_KOMUT.keys() else k[:1]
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
