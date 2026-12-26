"""Menüden seçilenler (ses, model) secimler.json'da, kullanıcının elle değiştirdikleri ayarlarim.json'da
durur; ikisi de yeniden kurulumda silinmez. ayarlar.json'daki varsayılanlar her sürümde yenilenir."""
import fcntl
import json
import os
import sys
from pathlib import Path

KOK = Path(__file__).resolve().parent
DOSYA = KOK / "secimler.json"


def oku():
    try:
        veri = json.loads(DOSYA.read_text(encoding="utf-8"))
        return veri if isinstance(veri, dict) else {}
    except (OSError, ValueError):
        return {}


def ayarlar():
    """Varsayılanlar, üstüne ayarlarim.json, onun üstüne menüden seçilenler."""
    ayar = json.loads((KOK / "ayarlar.json").read_text(encoding="utf-8"))
    try:
        benim = json.loads((KOK / "ayarlarim.json").read_text(encoding="utf-8"))
        if not isinstance(benim, dict):
            raise ValueError("{ } içinde olmalı")
        if isinstance(benim.get("secenekler"), dict):
            benim["secenekler"] = ayar["secenekler"] | benim["secenekler"]
        ayar |= benim
    except FileNotFoundError:
        pass
    except (OSError, ValueError) as h:
        print("ayarlarim.json okunamadı, varsayılan ayarlar kullanılıyor:", h, file=sys.stderr, flush=True)
    return ayar | {k: v for k, v in oku().items() if v}


def yaz(**yeni):
    """Verilenleri kaydeder, None olanı siler. Maskot ve sunucu ayrı ayrı yazar;
    kilit, birinin yazdığını öbürünün ezmesini önler."""
    with open(DOSYA.with_suffix(".kilit"), "w") as kilit:
        fcntl.flock(kilit, fcntl.LOCK_EX)
        veri = {k: v for k, v in (oku() | yeni).items() if v is not None}
        gecici = DOSYA.with_suffix(".gecici")
        gecici.write_text(json.dumps(veri, ensure_ascii=False, indent=2), encoding="utf-8")
        os.replace(gecici, DOSYA)
