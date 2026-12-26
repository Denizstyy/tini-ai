#!/usr/bin/env bash
# Arkadaşa gönderilecek tek dosyayı üretir: tini-kur.sh
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
{ cat kur-sablon.sh
  tar --owner=0 --group=0 --sort=name --mtime=@0 -cf - *.py ayarlar.json tini simge.svg tepsi-simge.svg arayuz | gzip -9n | base64; } > tini-kur.sh
echo "$PWD/tini-kur.sh ($(du -h tini-kur.sh | cut -f1))"
