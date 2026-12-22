"""Tini'nin kulağı ve sesi. Hepsi bu bilgisayarda çalışır."""
import ctypes
import io
import json
import re
import subprocess
import time
import urllib.request
import wave
from pathlib import Path

import numpy as np
from faster_whisper import WhisperModel
from faster_whisper.vad import VadOptions, get_speech_timestamps
from supertonic import TTS

KOK = Path(__file__).resolve().parent
HIZ = 16000


def kart_bellegi():
    """NVIDIA kartın toplam belleği (MB); kart yoksa 0."""
    try:
        r = subprocess.run(["nvidia-smi", "--query-gpu=memory.total", "--format=csv,noheader,nounits"],
                           capture_output=True, text=True, timeout=5)
        return max(int(s) for s in r.stdout.split())
    except (OSError, ValueError, subprocess.SubprocessError):
        return 0


def kulak_ac(yol):
    """Kartta yer bolsa orada çalışır. 8 GB'tan küçük kartı dil modeline bırakır:
    model kartın tamamına sığınca cevaplar çok daha hızlı gelir."""
    if kart_bellegi() < 8000:
        return WhisperModel(yol, device="cpu", compute_type="int8", cpu_threads=4)
    try:
        for ad in ("libcublasLt.so.12", "libcublas.so.12"):
            ctypes.CDLL(str(KOK / "ollama/lib/ollama/cuda_v12" / ad), mode=ctypes.RTLD_GLOBAL)
        m = WhisperModel(yol, device="cuda", compute_type="int8_float16")
        list(m.transcribe(np.zeros(HIZ, np.float32), language="tr")[0])
        return m
    except (OSError, RuntimeError, ValueError) as h:
        print("Ses tanıma işlemcide çalışacak:", h, flush=True)
        return WhisperModel(yol, device="cpu", compute_type="int8", cpu_threads=4)


class Ses:
    def __init__(self, ayar):
        self.kulak_yolu = str(KOK / f"ses/whisper-{ayar['ses_tanima']}")
        self.kulak = kulak_ac(self.kulak_yolu)
        self.agiz = TTS(model_dir=str(KOK / "ses/supertonic"), intra_op_num_threads=4)
        self.tarz = self.agiz.get_voice_style(ayar["ses"])
        self.tempo = ayar["konusma_hizi"]

    def dinle(self, iptal, bekleme=8.0, sessizlik=0.9, en_uzun=30.0):
        """Konuşma bitene kadar dinler. Kimse konuşmazsa None döner."""
        kayit = subprocess.Popen(
            ["arecord", "-q", "-t", "raw", "-f", "S16_LE", "-r", str(HIZ), "-c", "1"],
            stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        ham = bytearray()
        vad = VadOptions(min_silence_duration_ms=300, speech_pad_ms=100)
        try:
            while not iptal.is_set():
                parca = kayit.stdout.read(HIZ * 2 // 4)
                if not parca:
                    raise RuntimeError("Mikrofon açılamadı: "
                                       + kayit.stderr.read().decode(errors="replace").strip())
                ham += parca
                dizi = np.frombuffer(bytes(ham), np.int16).astype(np.float32) / 32768
                sure = len(dizi) / HIZ
                soz = get_speech_timestamps(dizi, vad)
                if not soz:
                    if sure > bekleme:
                        return None
                elif sure - soz[-1]["end"] / HIZ > sessizlik or sure > en_uzun:
                    return dizi[max(0, soz[0]["start"] - HIZ // 5):]
            return None
        finally:
            kayit.kill()
            kayit.wait()

    def yaziya_cevir(self, dizi):
        """Ekran kartının belleği dolarsa (Ollama da orada) işlemciye geçip yeniden dener."""
        try:
            return self._cevir(dizi)
        except RuntimeError as h:
            if "cuda" not in str(h).lower():
                raise
            print("Ses tanıma işlemciye geçti:", h, flush=True)
            self.kulak = None
            self.kulak = WhisperModel(self.kulak_yolu, device="cpu", compute_type="int8", cpu_threads=4)
            return self._cevir(dizi)

    def _cevir(self, dizi):
        parcalar, _ = self.kulak.transcribe(
            dizi, language="tr", beam_size=3, vad_filter=True,
            condition_on_previous_text=False, initial_prompt="@ISIM@, Tini ile sohbet ediyor.")
        return " ".join(p.text.strip() for p in parcalar if p.no_speech_prob < 0.7).strip()

    def seslendir(self, metin):
        """Metni WAV baytlarına çevirir."""
        dizi, _ = self.agiz.synthesize(metin, self.tarz, total_steps=8, speed=self.tempo, lang="tr")
        dizi = np.clip(np.asarray(dizi).reshape(-1), -1, 1)
        tampon = io.BytesIO()
        with wave.open(tampon, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(self.agiz.sample_rate)
            w.writeframes((dizi * 32767).astype(np.int16).tobytes())
        return tampon.getvalue()

    @staticmethod
    def cal(wav, iptal):
        calar = subprocess.Popen(["aplay", "-q", "-"], stdin=subprocess.PIPE)
        try:
            calar.stdin.write(wav)
            calar.stdin.close()
            while calar.poll() is None:
                if iptal.is_set():
                    calar.kill()
                time.sleep(0.03)
        except BrokenPipeError:
            pass
        finally:
            calar.wait()


def okunur(metin):
    metin = re.sub(r"```.*?```", " ", metin, flags=re.S)
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s.,;:!?'’\"()%+=/°-]", " ", metin)).strip()


def cumleler(adres, mesajlar, iptal):
    """Modelin cevabını geldikçe cümle cümle, olayları sözlük olarak verir."""
    istek = urllib.request.Request(
        adres + "/api/sohbet", json.dumps({"mesajlar": mesajlar, "sesli": True}).encode(),
        {"Content-Type": "application/json"})
    tampon = ""
    with urllib.request.urlopen(istek, timeout=300) as yanit:
        for satir in yanit:
            if iptal.is_set():
                return
            v = json.loads(satir)
            if v.get("error"):
                raise RuntimeError(v["error"])
            if "olay" in v:
                if tampon.strip():
                    yield tampon.strip()
                    tampon = ""
                yield v
                continue
            tampon += v.get("message", {}).get("content", "")
            while (m := re.search(r"(?<!\d)[.!?…]+[\"')]*\s+|\n+", tampon)) and m.end() >= 12:
                yield tampon[:m.end()].strip()
                tampon = tampon[m.end():]
    if tampon.strip():
        yield tampon.strip()
