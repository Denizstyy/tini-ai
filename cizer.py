"""Tini'nin çizen eli: çizim programını ve modelini indirir, resim çizer.

Parçalar kurulumda inmez. İlk çizimde izin alınınca cizim/ klasörüne iner; resimler bu bilgisayarda çizilir.
"""
import hashlib
import http.client
import os
import platform
import re
import secrets
import shutil
import struct
import subprocess
import sys
import threading
import time
import urllib.request
import zipfile
from pathlib import Path

import secimler

GB = 1_000_000_000
BEKLE = 5  # Bağlantı kopunca yeniden denemeden önceki saniye; her denemede uzar.
EN_UZUN = 45 * 60  # Çizim bundan uzun sürerse bırakılır.
_HF = "https://huggingface.co/"
# Adresler belirli bir sürümü gösterir; özeti tutmayan dosya kullanılmaz.
PARCALAR = [
    {"ad": "program.zip", "boy": 48_913_075,
     "adres": "https://github.com/leejet/stable-diffusion.cpp/releases/download/master-1307-0a45f1e/"
              "sd-master-0a45f1e-bin-Linux-Ubuntu-24.04-x86_64-vulkan.zip",
     "ozet": "1ad5020b26750e9002e33926f6bcf2f9b94e9c5c3c0e83c04da697ddec0c31e8"},
    {"ad": "klein.gguf", "boy": 2_460_378_560,
     "adres": _HF + "leejet/FLUX.2-klein-4B-GGUF/resolve/3b1f5a9dc3abb32238b053aeb3d823c30afdacbd/flux-2-klein-4b-Q4_0.gguf",
     "ozet": "d1023499ef3f2f82ff7c50e6778495195c1b6cc34835741778868428111f9ff4"},
    {"ad": "yazi.gguf", "boy": 2_497_281_312,
     "adres": _HF + "unsloth/Qwen3-4B-GGUF/resolve/22c9fc8a8c7700b76a1789366280a6a5a1ad1120/Qwen3-4B-Q4_K_M.gguf",
     "ozet": "f6f851777709861056efcdad3af01da38b31223a3ba26e61a4f8bf3a2195813a"},
    {"ad": "vae.safetensors", "boy": 168_120_878,
     "adres": _HF + "black-forest-labs/FLUX.2-klein-4B/resolve/e7b7dc27f91deacad38e78976d1f2b499d76a294/"
                    "vae/diffusion_pytorch_model.safetensors",
     "ozet": "ca70d2202afe6415bdbcb8793ba8cd99fd159cfe6192381504d6c4d3036e0f04"},
]
ADIM = re.compile(rb"(\d+)/(\d+) - +[\d.]+(?:s/it|it/s)")
RESIM_ADI = re.compile(r"Tini [\d.-]+ [\d.-]+\.png")


class Durduruldu(Exception):
    pass


def resim_adi_mi(ad):
    return bool(RESIM_ADI.fullmatch(ad))


def png_temizle(veri):
    """Yalnızca görüntüyü bırakır: program tarifi ve ayarları resmin içine de yazıyor."""
    cikan, i = [veri[:8]], 8
    while i < len(veri):
        son = i + 12 + struct.unpack(">I", veri[i:i + 4])[0]
        if veri[i + 4:i + 5].isupper():  # Küçük harfle başlayanlar ek bilgidir.
            cikan.append(veri[i:son])
        i = son
    return b"".join(cikan)


class Cizer:
    """resimler: resimlerin kaydedileceği klasörü veren işlev; bosalt: Tini'nin zihnini bellekten çıkaran işlev;
    donanim: (ekran kartı belleği, ana bellek) bayt olarak."""

    def __init__(self, klasor, resimler, bosalt, donanim):
        self.klasor, self.resimler, self.bosalt = Path(klasor), resimler, bosalt
        self.kart, self.ana = donanim
        self.kilit, self.cizim = threading.RLock(), threading.Lock()
        self.inis = None  # {"dur": Event, "sil": bool}
        self.hata = ""
        self.surec, self.yuzde, self.kapandi = None, 0, False

    # --- durum ---
    @property
    def mesgul(self):
        return self.cizim.locked()

    @property
    def yavas(self):
        """Uygun ekran kartı yok; resim işlemcide çizilir."""
        return self.kart < 3.5 * GB

    def _var(self, p):
        if p["ad"] == "program.zip":
            return (self.klasor / "program/sd-cli").is_file()
        try:
            return (self.klasor / p["ad"]).stat().st_size == p["boy"]
        except OSError:
            return False

    def hazir(self):
        return all(self._var(p) for p in PARCALAR)

    def _yarim(self, p):
        return self.klasor / (p["ad"] + ".yarim")

    def _inen(self):
        return sum(p["boy"] if self._var(p) else self._yarim(p).stat().st_size if self._yarim(p).exists() else 0
                   for p in PARCALAR)

    def engel(self):
        """Bu bilgisayarda çizilemiyorsa nedeni, çizilebiliyorsa boş yazı."""
        ad, surum = platform.libc_ver()
        if ad != "glibc" or tuple(int(x) for x in re.findall(r"\d+", surum)[:2]) < (2, 38):
            return ("Resim çizmek için daha yeni bir Linux sürümü gerekiyor: Ubuntu 24.04, Debian 13, Fedora 39 "
                    "ya da sonrası.")
        if self.ana < 7.2 * GB:  # 8 GB'lık bilgisayarda biraz eksik görünür.
            return "Resim çizmek için en az 8 GB bellek gerekiyor."
        return ""

    def durum(self):
        toplam = sum(p["boy"] for p in PARCALAR)
        return {"hal": "iniyor" if self.inis else "hazir" if self.hazir() else "yok",
                "yuzde": min(99, 100 * self._inen() // toplam) if self.inis else 0,
                "boy_yazi": f"{toplam / GB:.1f} GB".replace(".", ","),
                "engel": self.engel(), "hata": self.hata, "ciziyor": self.mesgul}

    # --- indirme ---
    def basla(self):
        """Tini açılınca yarım kalan indirmeyi sürdürür."""
        if secimler.oku().get("cizim_inecek"):
            try:
                self.indir()
            except ValueError as h:
                self.hata = str(h)

    def indir(self):
        with self.kilit:
            if self.inis or self.hazir():
                return
            if neden := self.engel():
                raise ValueError(neden)
            self.klasor.mkdir(parents=True, exist_ok=True)
            bos = shutil.disk_usage(self.klasor).free
            gerek = sum(p["boy"] for p in PARCALAR) - self._inen() + GB
            if bos < gerek:
                raise ValueError(f"Yer yetmiyor: {gerek / GB:.1f} GB boş alan gerekiyor, sende {bos / GB:.1f} GB var."
                                 .replace(".", ",", 2))
            self.hata = ""
            self.inis = {"dur": threading.Event(), "sil": False}
            secimler.yaz(cizim_inecek=True)
            threading.Thread(target=self._indir, args=(self.inis,), daemon=True).start()

    def durdur(self):
        """İndirmeyi bırakır; inen parçalar silinir."""
        with self.kilit:
            if self.inis:
                self.inis["sil"] = True
                self.inis["dur"].set()

    def sil(self):
        with self.kilit:
            if self.mesgul:
                raise ValueError("Şu an resim çiziyorum. Bitince silebilirsin.")
            if self.inis:
                raise ValueError("Şu an iniyor. Önce durdur.")
            shutil.rmtree(self.klasor, ignore_errors=True)

    def _indir(self, inis):
        hata, deneme = "", 0
        try:
            while True:
                once = self._inen()
                try:
                    for p in PARCALAR:
                        if not self._var(p):
                            self._cek(p, inis)
                    break
                except (OSError, ValueError, http.client.HTTPException, zipfile.BadZipFile) as h:
                    print("Çizim parçası inemedi:", repr(h), file=sys.stderr, flush=True)
                    deneme = 1 if self._inen() > once else deneme + 1  # İlerliyorsa denemeyi sürdür.
                    if getattr(h, "errno", None) == 28:
                        hata = "Çizim parçaları inmedi: yer kalmadı."
                    elif deneme >= 5:
                        hata = "Çizim parçaları inmedi: bağlantı koptu. Yeniden indirirsen kaldığı yerden sürer."
                    if hata:
                        break
                    if inis["dur"].wait(BEKLE * deneme):
                        raise Durduruldu from None
        except Durduruldu:
            pass
        with self.kilit:
            if inis["sil"]:
                shutil.rmtree(self.klasor, ignore_errors=True)
            if not self.kapandi:  # Tini kapanıyorsa açılınca sürsün.
                secimler.yaz(cizim_inecek=None)
            self.hata, self.inis = hata, None

    def _cek(self, p, inis):
        yarim = self._yarim(p)
        var = yarim.stat().st_size if yarim.exists() else 0
        if var < p["boy"]:
            istek = urllib.request.Request(p["adres"], headers={"Range": f"bytes={var}-"} if var else {})
            with urllib.request.urlopen(istek, timeout=60) as y, \
                    open(yarim, "ab" if y.status == 206 else "wb") as f:
                while blok := y.read(1 << 18):
                    if inis["dur"].is_set():
                        raise Durduruldu
                    f.write(blok)
        if yarim.stat().st_size < p["boy"]:
            raise OSError(p["ad"] + " yarıda kesildi")
        ozet = hashlib.sha256()
        with open(yarim, "rb") as f:
            while blok := f.read(1 << 22):
                if inis["dur"].is_set():
                    raise Durduruldu
                ozet.update(blok)
        if ozet.hexdigest() != p["ozet"]:
            yarim.unlink()
            raise OSError(p["ad"] + " bozuk indi")
        if p["ad"] != "program.zip":
            return os.replace(yarim, self.klasor / p["ad"])
        acilan = self.klasor / "program.yeni"
        shutil.rmtree(acilan, ignore_errors=True)
        with zipfile.ZipFile(yarim) as z:
            z.extractall(acilan)
        (acilan / "sd-cli").chmod(0o755)
        os.replace(acilan, self.klasor / "program")
        yarim.unlink()

    # --- çizme ---
    def ciz(self, tarif, haber):
        """Resmi çizip kaydeder, dosyanın adını döndürür. haber(yüzde) saniyede bir çağrılır;
        hata fırlatırsa (kullanıcı durdurdu) çizim bırakılır. Çizemezse nedenini ValueError ile söyler."""
        if not self.cizim.acquire(blocking=False):
            raise ValueError("Şu an zaten bir resim çiziyorum. Bitince yenisini iste.")
        try:
            self.yuzde = 0
            haber(0)
            self.bosalt()
            gecici = self.klasor / "cizilen.png"
            boylar = (768, 512) if self._kartta_mi() else (512,)
            for boy in boylar:
                gecici.unlink(missing_ok=True)
                if self._calistir(tarif, boy, len(boylar) > 1, haber) and gecici.is_file():
                    return self._kaydet(gecici)
            raise ValueError("Resmi çizemedim. Bilgisayarının belleği yetmemiş olabilir; açık programları kapatıp yeniden dene.")
        finally:
            (self.klasor / "cizilen.png").unlink(missing_ok=True)
            self.cizim.release()

    def _ortam(self):
        return dict(os.environ, LD_LIBRARY_PATH=str(self.klasor / "program"))

    def _kartta_mi(self):
        """Kartın belleği yetiyor ve program kartı görüyorsa kartta çizilir."""
        if self.yavas:
            return False
        try:
            r = subprocess.run(["program/sd-cli", "--list-devices"], cwd=self.klasor, env=self._ortam(),
                               capture_output=True, text=True, errors="replace", timeout=30)
        except (OSError, subprocess.SubprocessError):
            return False
        return any(s.startswith("Vulkan") for s in r.stdout.splitlines())

    def _calistir(self, tarif, boy, kartta, haber):
        # Dosya adları kısa verilir: program tam yolu resmin içine yazıyor.
        komut = ["program/sd-cli", "--diffusion-model", "klein.gguf", "--llm", "yazi.gguf", "--vae", "vae.safetensors",
                 "-p", tarif, "--cfg-scale", "1.0", "--steps", "4", "-W", str(boy), "-H", str(boy),
                 "--seed", str(secrets.randbelow(2 ** 31)), "-o", "cizilen.png"]
        if not kartta:
            komut += ["--backend", "cpu"]
        bitis = time.monotonic() + EN_UZUN
        with self.kilit:
            if self.kapandi:
                raise ValueError("Tini kapanıyor.")
            surec = self.surec = subprocess.Popen(komut, cwd=self.klasor, env=self._ortam(), stdin=subprocess.DEVNULL,
                                                  stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        son = [b""]
        okur = threading.Thread(target=self._oku, args=(surec.stdout, son), daemon=True)
        okur.start()
        try:
            while True:
                try:
                    kod = surec.wait(1)
                    break
                except subprocess.TimeoutExpired:
                    haber(self.yuzde)
                if time.monotonic() > bitis:
                    raise ValueError("Resim çok uzun sürdü, bıraktım.")
        finally:
            if surec.poll() is None:
                surec.kill()
                surec.wait()
            okur.join(2)
            self.surec = None
        if self.kapandi:
            raise ValueError("Tini kapanıyor.")
        if kod:
            print("Çizim programı hata verdi:", kod, son[0].decode(errors="replace"), file=sys.stderr, flush=True)
        return kod == 0

    def _oku(self, akis, son):
        """Programın yazdıklarından ilerlemeyi çıkarır, son satırları hata için saklar."""
        with akis:
            while blok := akis.read1(4096):
                son[0] = (son[0] + blok)[-2000:]
                if m := ADIM.findall(son[0]):
                    self.yuzde = max(self.yuzde, 5 + 85 * int(m[-1][0]) // int(m[-1][1]))

    def _kaydet(self, gecici):
        klasor = self.resimler()
        klasor.mkdir(parents=True, exist_ok=True)
        zaman, n = time.strftime("%Y-%m-%d %H.%M.%S"), 1
        while (hedef := klasor / f"Tini {zaman}{f'-{n}' if n > 1 else ''}.png").exists():
            n += 1
        hedef.write_bytes(png_temizle(gecici.read_bytes()))
        return hedef.name

    def kapat(self):
        """Tini kapanırken: çizim biter, indirme açılınca sürmek üzere durur."""
        with self.kilit:
            self.kapandi = True
            if self.inis:
                self.inis["dur"].set()
            if self.surec:
                self.surec.kill()
