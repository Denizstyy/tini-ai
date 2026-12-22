#!/usr/bin/env bash
# Arkadaşa gönderilecek tek dosyayı üretir: tini-kur.sh
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
model=$(python3 -c 'import json; print(json.load(open("ayarlar.json"))["model"])')
{ sed "s|@MODEL@|$model|" kur-sablon.sh
  tar --owner=0 --group=0 -czf - sunucu.py araclar.py ses.py maskot.py izinler.py anahtar.py ayarlar.json tini simge.svg tepsi-simge.svg arayuz | base64; } > tini-kur.sh
echo "$PWD/tini-kur.sh ($(du -h tini-kur.sh | cut -f1), $model)"
