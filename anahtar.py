"""Tini'ye dışarıdan erişim: API anahtarı ve ağ ayarı.

Anahtar api-anahtari.json'da durur, yalnızca kullanıcı okuyabilir ve yeniden
kurulumda silinmez. Ağdan erişim kapalıyken API'ye yalnızca bu bilgisayardan
ulaşılır; açıkken aynı ağdaki cihazlar da anahtarla ulaşabilir.
"""
import json
import os
import secrets
import socket
from pathlib import Path

KOK = Path(__file__).resolve().parent
DOSYA = KOK / "api-anahtari.json"
PORT = int(os.environ.get("TINI_PORT", "3939"))


def _yaz(veri):
    gecici = DOSYA.with_suffix(".gecici")
    fd = os.open(gecici, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    with os.fdopen(fd, "w", encoding="utf-8") as f:
        json.dump(veri, f, ensure_ascii=False, indent=2)
    os.replace(gecici, DOSYA)


def oku():
    """{"anahtar": ..., "ag": bool}. Dosya yoksa yeni anahtar üretir."""
    try:
        veri = json.loads(DOSYA.read_text(encoding="utf-8"))
        if isinstance(veri.get("anahtar"), str) and len(veri["anahtar"]) >= 32:
            return {"anahtar": veri["anahtar"], "ag": veri.get("ag") is True}
    except (OSError, ValueError, AttributeError):
        pass
    veri = {"anahtar": yeni_anahtar(), "ag": False}
    _yaz(veri)
    return veri


def yeni_anahtar():
    return "tini-" + secrets.token_urlsafe(32)


def yenile():
    """Eski anahtarı geçersiz kılar, yenisini verir."""
    veri = oku()
    veri["anahtar"] = yeni_anahtar()
    _yaz(veri)
    return veri["anahtar"]


def ag_ayarla(acik):
    veri = oku()
    veri["ag"] = bool(acik)
    _yaz(veri)


def dogru_mu(gelen):
    return isinstance(gelen, str) and secrets.compare_digest(gelen.encode(), oku()["anahtar"].encode())


def yerel_ip():
    """Bu bilgisayarın ağdaki adresi. Dışarıya paket göndermez."""
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("192.0.2.1", 9))
            return s.getsockname()[0]
    except OSError:
        return "127.0.0.1"


def adres(ag=None):
    ag = oku()["ag"] if ag is None else ag
    return f"http://{yerel_ip() if ag else '127.0.0.1'}:{PORT}/v1"
