"""Tini oturum açılınca kendiliğinden başlasın mı: ~/.config/autostart/tini-ai.desktop"""
import os
from pathlib import Path

KOK = Path(__file__).resolve().parent


def dosya():
    return Path(os.environ.get("XDG_CONFIG_HOME") or Path.home() / ".config") / "autostart/tini-ai.desktop"


def acik_mi():
    return dosya().exists()


def ayarla(acik):
    d = dosya()
    if not acik:
        return d.unlink(missing_ok=True)
    d.parent.mkdir(parents=True, exist_ok=True)
    d.write_text(f"""[Desktop Entry]
Type=Application
Name=Tini AI
Exec="{KOK / 'tini'}"
Icon={KOK / 'simge.svg'}
Terminal=false
X-GNOME-Autostart-Delay=5
""", encoding="utf-8")
