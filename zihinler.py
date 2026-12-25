"""Tini'nin düşünen modelleri: liste, bilgisayara uygunluk, indirme ve geçiş.

Seçim secimler.json'da durur. Yeni model inerken eskisi cevap vermeyi sürdürür; inince Tini ona geçer.
Kurulum da burayı kullanır:  python3 zihinler.py sor   ve   python3 zihinler.py sec KOD
"""
import http.client
import json
import shutil
import subprocess
import sys
import threading
import time
from pathlib import Path

import secimler

KOK = Path(__file__).resolve().parent
GB = 1_000_000_000
# boy: inen dosyaların toplam baytı.
LISTE = [
    {"kod": "qwen3.5:2b", "ad": "Hafif", "alt": "Qwen3.5 2B", "boy": 2_683_396_812,
     "aciklama": "Zayıf bilgisayarlar için. Çabuk ama Türkçesi zayıf, daha çok yanılır."},
    {"kod": "qwen3.5:4b", "ad": "Dengeli", "alt": "Qwen3.5 4B", "boy": 3_324_173_934,
     "aciklama": "Tini'nin eski modeli. Türkçesi bazen tökezler."},
    {"kod": "gemma4:e2b", "ad": "Hızlı", "alt": "Gemma 4 E2B", "boy": 4_587_156_505,
     "aciklama": "Çabuk cevap verir, Türkçesi güzel."},
    {"kod": "gemma4:e4b", "ad": "Zeki", "alt": "Gemma 4 E4B", "boy": 6_583_656_505,
     "aciklama": "Türkçesi en güzeli, daha doğru cevap verir."},
]


def gb(bayt):
    return f"{bayt / GB:.1f} GB".replace(".", ",")


def bul(kod):
    return next((z for z in LISTE if z["kod"] == kod), None)


def ad(kod):
    z = bul(kod)
    return z["ad"] if z else kod


# --- bilgisayara uygunluk ---
def kart_bellegi():
    """NVIDIA kartının belleği (MB); kart ya da sürücü yoksa 0."""
    try:
        r = subprocess.run(["nvidia-smi", "--query-gpu=memory.total", "--format=csv,noheader,nounits"],
                           capture_output=True, text=True, timeout=5)
        return max(int(s) for s in r.stdout.split())
    except (OSError, ValueError, subprocess.SubprocessError):
        return 0


def donanim():
    """(ekran kartı belleği, ana bellek) bayt olarak."""
    kart = kart_bellegi() * 1024 * 1024
    for d in Path("/sys/class/drm").glob("card*/device/mem_info_vram_total"):  # AMD
        try:
            boy = int(d.read_text())
        except (OSError, ValueError):
            continue
        if boy > 3_500_000_000:  # Daha küçüğü işlemcinin içindeki karttır, modele yetmez.
            kart = max(kart, boy)
    try:
        ana = next(int(s.split()[1]) * 1024 for s in open("/proc/meminfo", encoding="ascii") if s.startswith("MemTotal"))
    except (OSError, StopIteration, ValueError):
        ana = 0
    return kart, ana


def uygunluk(boy, kart, ana):
    """"kart": hepsi ekran kartında. "yavas": bir kısmı kartta. "islemci": uygun kart yok. "sigmaz": belleğe sığmaz."""
    if kart >= boy + 0.8 * GB:
        return "kart"
    if kart + ana - 4 * GB < boy:
        return "sigmaz"
    return "yavas" if kart else "islemci"


UYGUNLUK = {"kart": "Ekran kartına sığar, hızlı çalışır.", "yavas": "Ekran kartına tam sığmaz, yavaşlar.",
            "islemci": "İşlemcide çalışır.", "sigmaz": "Bilgisayarının belleğine sığmaz."}


# --- seçme ve indirme ---
class Durduruldu(Exception):
    pass


class Secici:
    """ayar["model"]'i değiştirir. iste: Ollama'ya istek atan işlev; isit: seçilen modeli belleğe alan işlev."""

    def __init__(self, ayar, iste, isit, klasor):
        self.ayar, self.iste, self.isit, self.klasor = ayar, iste, isit, Path(klasor)
        self.kilit = threading.RLock()
        self.inis = None  # {"kod", "inen", "toplam", "dur", "gec"}
        self.hata = ""
        self.bekle = 5
        self.donanim = donanim()

    def inmisler(self):
        with self.iste("/api/tags") as y:
            return {m["name"] for m in json.load(y)["models"]}

    def inen(self):
        """Süren indirme: {"kod", "ad", "yuzde"} ya da None."""
        if (i := self.inis) is None:
            return None
        return {"kod": i["kod"], "ad": ad(i["kod"]), "yuzde": min(99, int(100 * i["inen"] / i["toplam"]))}

    def liste(self):
        try:
            var = self.inmisler()
        except (OSError, ValueError, KeyError):
            var = {self.ayar["model"]}
        sonuc = [z | {"boy_yazi": gb(z["boy"]), "inmis": z["kod"] in var,
                      "uygunluk": uygunluk(z["boy"], *self.donanim)} for z in LISTE]
        for z in sonuc:
            z["uygunluk_yazi"] = UYGUNLUK[z["uygunluk"]]
        if not bul(self.ayar["model"]):  # ayarlar.json'a elle yazılmış bir model.
            sonuc.insert(0, {"kod": self.ayar["model"], "ad": self.ayar["model"], "alt": "", "boy": 0, "boy_yazi": "",
                             "aciklama": "ayarlar.json'daki model.", "inmis": self.ayar["model"] in var,
                             "uygunluk": "kart", "uygunluk_yazi": ""})
        return {"secili": self.ayar["model"], "inen": self.inen(), "hata": self.hata, "liste": sonuc}

    def basla(self):
        """Ollama açılınca: seçilen model yoksa inmiş olan birine döner, yarım kalan indirmeyi sürdürür."""
        var = self.inmisler()
        if self.ayar["model"] not in var:
            if yedek := next((z["kod"] for z in LISTE if z["kod"] in var), None):
                print("Seçilen model yok:", self.ayar["model"], "yerine", yedek, file=sys.stderr, flush=True)
                self.ayar["model"] = yedek
        if (kod := secimler.oku().get("inecek")) and bul(kod):
            try:
                self.sec(kod)
            except ValueError as h:
                self.hata = str(h)

    def sec(self, kod):
        """İnmiş modele hemen geçer, inmemişi indirmeye başlar. Olmuyorsa nedenini ValueError ile söyler."""
        with self.kilit:
            var = self.inmisler()
            if kod in var:
                if self.inis:
                    self.inis["gec"] = False  # Kullanıcı bu arada başkasını seçti.
                return self._gec(kod)
            if not (z := bul(kod)):
                raise ValueError("Böyle bir model yok.")
            if self.inis:
                if self.inis["kod"] == kod:
                    self.inis["gec"] = True  # Arada başkasına geçmişti, yine bunu istiyor.
                    return None
                raise ValueError(f"Şu an {ad(self.inis['kod'])} iniyor. Önce onu bekle ya da durdur.")
            if uygunluk(z["boy"], *self.donanim) == "sigmaz":
                raise ValueError(f"{z['ad']} bilgisayarının belleğine sığmaz.")
            bos, gerek = shutil.disk_usage(self.klasor).free, z["boy"] - self._yarim() + GB
            if bos < gerek:
                raise ValueError(f"Yer yetmiyor: {gb(gerek)} boş alan gerekiyor, sende {gb(bos)} var.")
            self.hata = ""
            self.inis = {"kod": kod, "inen": 0, "toplam": z["boy"], "dur": threading.Event(), "gec": True,
                         "parcalar": {}, "once": self._dosyalar()}
            secimler.yaz(inecek=kod)
            threading.Thread(target=self._indir, args=(self.inis,), daemon=True).start()

    def durdur(self):
        """İndirmeyi bırakır; inen parçalar silinir."""
        with self.kilit:
            if self.inis:
                self.inis["dur"].set()

    def sil(self, kod):
        with self.kilit:
            if kod == self.ayar["model"]:
                raise ValueError("Kullandığın modeli silemezsin. Önce başkasını seç.")
            if not bul(kod) or kod not in self.inmisler():
                raise ValueError("Bu model zaten yok.")
            self.iste("/api/delete", {"model": kod}, sure=60, yontem="DELETE").close()

    def _gec(self, kod):
        self.hata = ""
        secimler.yaz(model=kod)
        if kod != self.ayar["model"]:
            self.ayar["model"] = kod
            print("Model değişti:", kod, file=sys.stderr, flush=True)
            threading.Thread(target=self.isit, daemon=True).start()

    def _dosyalar(self):
        return {p.name for p in (self.klasor / "blobs").glob("sha256-*")}

    def _yarimlar(self):
        return list((self.klasor / "blobs").glob("*-partial*"))

    def _yarim(self):
        return sum(p.stat().st_blocks * 512 for p in self._yarimlar())

    def _indir(self, inis):
        hata = ""
        try:
            for deneme in range(1, 6):
                try:
                    self._cek(inis)
                    hata = ""
                    break
                except (OSError, ValueError, http.client.HTTPException) as h:
                    hata = str(h)
                    print("Model inemedi:", inis["kod"], hata, file=sys.stderr, flush=True)
                    if "no space" in hata:
                        break
                    if inis["dur"].wait(self.bekle * deneme):
                        raise Durduruldu from None
        except Durduruldu:
            time.sleep(1)  # Ollama yazmayı bıraksın.
            with self.kilit:
                self._temizle(inis)
                self._bitir()
            return
        with self.kilit:
            self._bitir()
            if hata:
                self.hata = (f"{ad(inis['kod'])} inmedi: " + (
                    "yer kalmadı." if "no space" in hata else "bağlantı koptu. Yeniden seçersen kaldığı yerden sürer."))
            elif inis["gec"]:
                self._gec(inis["kod"])

    def _temizle(self, inis):
        """Yarım dosyaları ve bu indirmenin hiçbir modele ait olmayan parçalarını siler."""
        for p in self._yarimlar():
            p.unlink(missing_ok=True)
        kullanilan = "".join(p.read_text(encoding="utf-8", errors="replace")
                             for p in (self.klasor / "manifests").rglob("*") if p.is_file())
        gelen = self._dosyalar() - inis["once"] | {p.replace(":", "-") for p in inis["parcalar"]}
        for ad_ in gelen:
            if ad_.replace("-", ":", 1) not in kullanilan:
                (self.klasor / "blobs" / ad_).unlink(missing_ok=True)

    def _bitir(self):
        self.inis = None
        secimler.yaz(inecek=None)

    def _cek(self, inis):
        parcalar = inis["parcalar"]
        with self.iste("/api/pull", {"model": inis["kod"], "stream": True}, sure=900) as akis:
            for satir in akis:
                if inis["dur"].is_set():
                    raise Durduruldu
                v = json.loads(satir)
                if v.get("error"):
                    raise OSError(v["error"])
                if v.get("digest"):
                    parcalar[v["digest"]] = v.get("completed", 0)
                    inis["inen"] = sum(parcalar.values())
                if v.get("status") == "success":
                    return
        raise OSError("indirme yarıda kesildi")


# --- kurulum ---
def oneri(kart, ana):
    """Bilgisayara en uygun model."""
    for kod in ("gemma4:e4b", "gemma4:e2b", "qwen3.5:4b"):
        if uygunluk(bul(kod)["boy"], kart, ana) == "kart":
            return kod
    return "gemma4:e2b" if ana > 12 * GB else "qwen3.5:2b"


def inmis(kod):
    ad_, _, etiket = kod.partition(":")
    return (KOK / "modeller/manifests/registry.ollama.ai/library" / ad_ / (etiket or "latest")).is_file()


def sor():
    """Kurulumda modeli sorar; seçilen kodu döndürür."""
    kart, ana = donanim()
    eski = secimler.oku().get("model")
    if not eski:  # Model seçimi gelmeden önce kurulmuş Tini.
        eski = json.loads((KOK / "ayarlar.json").read_text(encoding="utf-8"))["model"]
        eski = eski if inmis(eski) else None
    ilk = eski if bul(eski) else oneri(kart, ana)
    try:
        t = open("/dev/tty", "r+b", buffering=0)
    except OSError:
        return ilk
    with t:
        def yaz(s):
            t.write(s.encode())
        yaz("\nTini hangi modelle düşünsün? (Sonra menüden değiştirebilirsin.)\n")
        for i, z in enumerate(LISTE, 1):
            not_ = "  <- şu anki" if z["kod"] == eski else "  <- önerilen" if z["kod"] == oneri(kart, ana) else ""
            yaz(f"  {i}) {z['ad']} ({z['alt']}, {gb(z['boy'])}){not_}\n"
                f"     {z['aciklama']} {UYGUNLUK[uygunluk(z['boy'], kart, ana)]}\n")
        no = [z["kod"] for z in LISTE].index(ilk) + 1
        while True:
            yaz(f"Numara yaz ya da Enter'a bas [{no}]: ")
            cevap = t.readline().decode(errors="replace").strip()
            if not cevap:
                return ilk
            if cevap.isascii() and cevap.isdigit() and 1 <= int(cevap) <= len(LISTE):
                return LISTE[int(cevap) - 1]["kod"]
            yaz(f"1 ile {len(LISTE)} arasında bir numara yaz.\n")


if __name__ == "__main__":
    if sys.argv[1:] == ["sor"]:
        print(sor())
    elif sys.argv[1:2] == ["sec"] and len(sys.argv) == 3 and bul(sys.argv[2]):
        secimler.yaz(model=sys.argv[2], inecek=None)
        print(0 if inmis(sys.argv[2]) else -(-bul(sys.argv[2])["boy"] // GB))  # İnecek GB
    else:
        sys.exit("Böyle bir model yok. Olanlar: " + ", ".join(z["kod"] for z in LISTE))
