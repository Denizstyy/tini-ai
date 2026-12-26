#!/usr/bin/env bash
# Arkadaşa gönderilecek tek dosyayı üretir: tini-kur.sh
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
{ cat kur-sablon.sh
  tar --owner=0 --group=0 -czf - sunucu.py defter.py cizer.py araclar.py ses.py maskot.py izinler.py anahtar.py secimler.py zihinler.py ayarlar.json tini simge.svg tepsi-simge.svg arayuz | base64; } > tini-kur.sh
echo "$PWD/tini-kur.sh ($(du -h tini-kur.sh | cut -f1))"
