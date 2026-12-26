#!/usr/bin/env bash
# Tini AI kurulumu (Fedora, Ubuntu, Debian).  Kullanım: bash tini-kur.sh
set -euo pipefail
[ "$(id -u)" != 0 ] || { echo "Bunu sudo olmadan çalıştır. Gerekirse şifreni kendisi sorar."; exit 1; }
[ "$(uname -m)" = x86_64 ] || { echo "Tini yalnızca 64 bit Intel/AMD işlemcide çalışır."; exit 1; }
KOK="$HOME/tini-ai"
SURUM=v0.40.24
trap 'echo; echo "Kurulum yarıda kaldı. Aynı komutu tekrar çalıştırırsan kaldığı yerden devam eder." >&2' ERR
adim() { printf '\n== %s\n' "$*"; }

isim="${TINI_ISIM:-}"
if [ -z "$isim" ]; then
  eski="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["isim"])' "$KOK/secimler.json" 2>/dev/null || true)"
  read -rp "Tini sana nasıl seslensin? ${eski:+[$eski] }" isim </dev/tty
  isim="${isim:-$eski}"
fi
[[ "$isim" =~ ^[[:alpha:]][[:alpha:]\ ]{0,29}$ ]] || { echo "İsim yalnızca harflerden oluşsun."; exit 1; }
mkdir -p "$KOK"

adim "1/5 Sistem parçaları (şifreni sorabilir)"
if [ -n "${TINI_PAKETSIZ:-}" ]; then echo "atlandı"
elif command -v dnf >/dev/null; then
  sudo dnf install -y python3 python3-pip python3-gobject python3-cairo gtk3 libayatana-appindicator-gtk3 alsa-utils pipewire-alsa vulkan-loader zstd tar curl xdg-utils
elif command -v apt-get >/dev/null; then
  sudo apt-get update
  sudo apt-get install -y python3 python3-venv python3-gi python3-gi-cairo gir1.2-gtk-3.0 gir1.2-ayatanaappindicator3-0.1 alsa-utils pipewire-alsa libvulkan1 zstd tar curl xdg-utils
else echo "Bu kurulum Fedora, Ubuntu ve Debian içindir."; exit 1; fi

adim "2/5 Tini"
[ ! -e "$KOK/ayarlar.json" ] || cp "$KOK/ayarlar.json" "$KOK/ayarlar.eski.json"
sed '1,/^__DOSYALAR__$/d' "$0" | base64 -d | tar -xzf - -C "$KOK"
python3 - "$KOK" "$isim" <<'PY'
import sys
from pathlib import Path
for ad in ("ayarlar.json", "maskot.py", "ses.py", "arayuz/index.html"):
    p = Path(sys.argv[1]) / ad
    p.write_text(p.read_text(encoding="utf-8").replace("@ISIM@", sys.argv[2]), encoding="utf-8")
sys.path.insert(0, sys.argv[1])
import secimler
secimler.yaz(isim=sys.argv[2])  # Güncellemede yeniden yazmak gerekmesin.
PY
# Model: TINI_MODEL verilmişse o, yoksa sorulur. Bilgisayara uygun olan önerilir.
MODEL="${TINI_MODEL:-$(python3 "$KOK/zihinler.py" sor)}"
gerek=$(python3 "$KOK/zihinler.py" sec "$MODEL")   # İnecek GB; model zaten varsa 0.
gerek=$((gerek + 1))
A=ollama-linux-amd64.tar.zst
[ -e "$KOK/ollama/.$A" ] || gerek=$((gerek + 5))
[ -s "$KOK/ses/whisper-small/model.bin" ] || gerek=$((gerek + 2))
bos=$(df -Pk "$KOK" | awk 'NR==2{print int($4/976563)}')
[ "$bos" -ge "$gerek" ] || { echo "En az $gerek GB boş yer gerekiyor, sende $bos GB var. Yer aç ya da daha küçük bir model seç."; exit 1; }

adim "3/5 Yapay zekâ motoru (yaklaşık 1,7 GB)"
motor_indir() {  # dosya adı, sha256
  local dosya="$KOK/indirilen/$SURUM-$1" deneme
  mkdir -p "$KOK/indirilen"
  for deneme in 1 2 3; do
    curl -fL --retry 5 --retry-all-errors -C - -# -o "$dosya" "https://github.com/ollama/ollama/releases/download/$SURUM/$1" || true
    echo "$2  $dosya" | sha256sum -c --quiet - >/dev/null 2>&1 && break
    echo "İndirilen dosya bozuk ($(du -h "$dosya" 2>/dev/null | cut -f1 || echo 0)). Silip baştan indiriyorum ($deneme/3)."
    rm -f "$dosya"
    [ "$deneme" -lt 3 ] || { echo "3 denemede de olmadı. İnternet bağlantını ve boş yerini kontrol edip aynı komutu tekrar çalıştır."; return 1; }
    sleep 3
  done
  mkdir -p "$KOK/ollama"
  tar --zstd -xf "$dosya" -C "$KOK/ollama" || return 1
  rm -f "$dosya"
  touch "$KOK/ollama/.$1"
}
[ -e "$KOK/ollama/.$A" ] || motor_indir $A 0c19ca9dd31b1c942442ddbe2eb901a9961ee55d127e3d0828f34cb4beef2245
kart_var() { grep -qsix "$1" /sys/bus/pci/devices/*/vendor && grep -lsix "$1" /sys/bus/pci/devices/*/vendor | while read -r v; do grep -qs '^0x03' "${v%vendor}class" && echo var; done | grep -q var; }
amd_bellek=$(cat /sys/class/drm/card*/device/mem_info_vram_total 2>/dev/null | sort -n | tail -1 || true)
if command -v nvidia-smi >/dev/null && nvidia-smi >/dev/null 2>&1; then echo "NVIDIA ekran kartı bulundu."
elif kart_var 0x10de; then
  echo "NVIDIA kartın var ama sürücüsü çalışmıyor. Tini şimdilik işlemcide, yavaş çalışacak."
  echo "Fedora'da sürücü için: https://rpmfusion.org/Howto/NVIDIA  (sonra Tini'yi kapatıp açman yeter)"
elif [ "${amd_bellek:-0}" -gt 3500000000 ] && ! grep -qE 'Radeon (610M|Graphics)' /proc/cpuinfo; then
  echo "AMD ekran kartı bulundu, ek destek iniyor."
  A=ollama-linux-amd64-rocm.tar.zst
  [ -e "$KOK/ollama/.$A" ] || motor_indir $A bf9e8b80f536ad40a653a9bb02179c094f804831aa5f364e1dd6817028d17a46
else echo "Uygun bir ekran kartı bulunamadı (610M gibi tümleşik kartlar buna yetmez). Tini işlemcide, daha yavaş çalışacak."; fi

adim "4/5 Ses"
export ORT_DISABLE_TELEMETRY=1   # Ses kitaplığı (onnxruntime) Microsoft'a kullanım verisi yollamasın.
# İşletim sistemi yükseltilince Python değişir ve eski ortam çalışmaz; o zaman baştan kurulur.
"$KOK/ortam/bin/python" -m pip --version >/dev/null 2>&1 && [ -d "$KOK/ortam/lib/python$(python3 -c 'import sys; print("%d.%d" % sys.version_info[:2])')" ] ||
  python3 -m venv --clear --system-site-packages "$KOK/ortam"
"$KOK/ortam/bin/python" -m pip install -q faster-whisper==1.2.1 supertonic==1.3.1 python-xlib
mkdir -p "$KOK/ses"
"$KOK/ortam/bin/python" -W ignore -c 'import sys; from supertonic import TTS; TTS(model_dir=sys.argv[1])' "$KOK/ses/supertonic"
[ -s "$KOK/ses/whisper-small/model.bin" ] || "$KOK/ortam/bin/python" -W ignore -c \
  'import sys; from faster_whisper import download_model; download_model("small", output_dir=sys.argv[1])' "$KOK/ses/whisper-small"

adim "5/5 Dil modeli: $MODEL (birkaç GB, en uzun adım)"
export OLLAMA_HOST=127.0.0.1:11441 OLLAMA_MODELS="$KOK/modeller" OLLAMA_NOPRUNE=1 OLLAMA_NO_CLOUD=1
"$KOK/ollama/bin/ollama" serve >"$KOK/kurulum.log" 2>&1 & motor=$!
trap 'kill $motor 2>/dev/null || true' EXIT
for _ in $(seq 50); do curl -fsS "http://$OLLAMA_HOST/api/version" >/dev/null 2>&1 && break; sleep 0.3; done
for d in 1 2 3 4 5; do "$KOK/ollama/bin/ollama" pull "$MODEL" && break; [ "$d" -lt 5 ] || false; sleep 5; done

uyg="${XDG_DATA_HOME:-$HOME/.local/share}"
mkdir -p "$uyg/applications" "$uyg/icons/hicolor/scalable/apps"
cp "$KOK/simge.svg" "$uyg/icons/hicolor/scalable/apps/tini-ai.svg"
cat >"$uyg/applications/tini-ai.desktop" <<MENU
[Desktop Entry]
Type=Application
Name=Tini AI
Comment=Bilgisayarında çalışan yapay zekâ arkadaşın
Exec="$KOK/tini"
Icon=$KOK/simge.svg
Terminal=false
Categories=Utility;
Actions=konus;sohbet;notlar;

[Desktop Action konus]
Name=Konuş
Exec="$KOK/tini" konus

[Desktop Action sohbet]
Name=Yazılı sohbeti aç
Exec="$KOK/tini" pencere

[Desktop Action notlar]
Name=Hatırlatıcılar ve notlar
Exec="$KOK/tini" notlar
MENU
# Menü simgeyi hemen görsün diye önbellekleri tazeler (yoksa geçer).
gtk-update-icon-cache -qtf "$uyg/icons/hicolor" 2>/dev/null || true
update-desktop-database -q "$uyg/applications" 2>/dev/null || true
trap - ERR
printf '\nTini hazır, %s! Uygulama menüsünden "Tini AI" yazıp açabilirsin.\n' "$isim"
if curl -fsS -o /dev/null http://127.0.0.1:3939/api/durum 2>/dev/null; then echo "Tini şu an açık. Yeni hâli için menüsünden Kapat'a basıp yeniden aç."; fi
exit 0
__DOSYALAR__
