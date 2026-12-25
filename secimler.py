"""Menüden seçilenler: ses ve model. secimler.json'da durur, yeniden kurulumda silinmez."""
import fcntl
import json
import os
from pathlib import Path

DOSYA = Path(__file__).resolve().parent / "secimler.json"


def oku():
    try:
        veri = json.loads(DOSYA.read_text(encoding="utf-8"))
        return veri if isinstance(veri, dict) else {}
    except (OSError, ValueError):
        return {}


def yaz(**yeni):
    """Verilenleri kaydeder, None olanı siler. Maskot ve sunucu ayrı ayrı yazar;
    kilit, birinin yazdığını öbürünün ezmesini önler."""
    with open(DOSYA.with_suffix(".kilit"), "w") as kilit:
        fcntl.flock(kilit, fcntl.LOCK_EX)
        veri = {k: v for k, v in (oku() | yeni).items() if v is not None}
        gecici = DOSYA.with_suffix(".gecici")
        gecici.write_text(json.dumps(veri, ensure_ascii=False, indent=2), encoding="utf-8")
        os.replace(gecici, DOSYA)
