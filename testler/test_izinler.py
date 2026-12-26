"""izinler.py: "bir daha sorma" yalnızca zararsız işlere sunulur."""
import json
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
import izinler

# Dosya silebilen, üzerine yazabilen ya da başka bir komutu çalıştırabilen satırlar.
HEP_SORULUR = """
rm -rf Belgeler
sudo ls
busybox rm -rf Belgeler
busybox.static rm a
toybox rm a
docker run -v /home:/h alpine rm -rf /h
docker exec kutu rm a
docker container rm kutu
docker system prune -af
docker compose down -v
docker-compose down -v
podman run -v /home:/h alpine rm -rf /h
podman unshare rm a
flatpak run --command=sh org.gnome.Maps
flatpak uninstall org.gnome.Maps
snap run code
npm exec rimraf Belgeler
npm run temizle
npx rimraf Belgeler
pip uninstall numpy
pip3.12 uninstall numpy
apt remove firefox
git clean -fdx
git rm notlar.txt
git reset --hard
git checkout notlar.txt
git push --force
git log --output=notlar.txt
git diff --outpu notlar.txt
gnome-extensions uninstall a
nmcli connection delete ev
stdbuf -o0 rm a
ionice rm a
taskset 1 rm a
time rm a
command rm a
builtin eval ls
! rm a
trap 'rm a' EXIT
compgen -C 'rm a'
systemd-run --user rm a
systemd-inhibit rm a
flock kilit rm a
parallel rm ::: a
unshare rm a
chroot kok rm a
script -c 'rm a'
tmux new 'rm a'
tar cf a.tar b --checkpoint-action=exec=rm
rg --pre rm a
fd a -x rm
man -P rm ls
gawk -f a
python3.12 a.py
perl5.38 a.pl
lua5.4 a.lua
nodejs a.js
ksh a
make temizle
vim.tiny -c '!rm a'
mkfs.ext4 disk
unlink a
trash-put a
sort -o notlar.txt a
unzip -o a.zip
nc.openbsd a 80
r? a
bilinmeyen-program a
ls-benzeri a
file -C -m a
""".strip().splitlines()

SUNULUR = {"ls -la": "ls", "df -h": "df", "free -h": "free", "uptime": "uptime", "lsblk": "lsblk",
           "git status -sb": "git status", "git log --oneline": "git log", "docker ps -a": "docker ps",
           "podman images": "podman images", "flatpak list": "flatpak list", "pip3 list": "pip3 list",
           "npm ls": "npm ls", "nmcli radio wifi off": "nmcli radio", "playerctl next": "playerctl next"}


class Izinler(unittest.TestCase):
    def setUp(self):
        d = tempfile.TemporaryDirectory()
        self.addCleanup(d.cleanup)
        y = mock.patch.object(izinler, "DOSYA", Path(d.name) / "izinler.json")
        y.start()
        self.addCleanup(y.stop)

    def test_silebilen_komutlarda_sunulmaz(self):
        for k in HEP_SORULUR:
            with self.subTest(k):
                self.assertIsNone(izinler.kural("komut_calistir", {"komut": k}))

    def test_zararsiz_komutlarda_sunulur(self):
        for k, anahtar in SUNULUR.items():
            with self.subTest(k):
                kural = izinler.kural("komut_calistir", {"komut": k})
                self.assertEqual(kural and kural["anahtar"], anahtar)
                izinler.ekle(kural)
                self.assertTrue(izinler.izinli_mi("komut_calistir", {"komut": k}))

    def test_eskiden_verilmis_tehlikeli_izin_artik_gecmez(self):
        for anahtar, komut in (("busybox", "busybox rm a"), ("docker run", "docker run alpine rm a"), ("git clean", "git clean -fdx"),
                               ("git log", "git log --output=notlar.txt")):
            izinler.DOSYA.write_text(json.dumps([{"arac": "komut_calistir", "anahtar": anahtar, "metin": "x"}]))
            with self.subTest(komut):
                self.assertFalse(izinler.izinli_mi("komut_calistir", {"komut": komut}))


if __name__ == "__main__":
    unittest.main()
