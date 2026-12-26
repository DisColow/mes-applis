#!/usr/bin/env bash
# Installe l'appli dans l'émulateur, passe d'un style à l'autre et vérifie qu'elle tourne toujours.
set -euo pipefail
P=com.discolow.ibreakyou.styles
mkdir -p emulateur
trap 'adb logcat -d > emulateur/journal.txt || true' EXIT
adb install -r essai.apk
adb logcat -c
adb shell monkey -p "$P" -c android.intent.category.LAUNCHER 1
sleep 45
adb exec-out screencap -p > emulateur/style-0.png
read -r L H < <(python3 -c '
import struct
print(*struct.unpack(">II", open("emulateur/style-0.png", "rb").read(24)[16:24]))')
echo "écran : ${L}x${H}"
pt() { echo $((($1) * H / 720)); }
for k in 1 2 3 4; do
  adb shell input tap $((L / 2 + $(pt 263))) "$(pt 54)"  # la flèche de droite
  sleep 10
  adb shell input tap $((L - $(pt 138))) "$(pt 585)"  # CASSER
  sleep 2
  adb exec-out screencap -p > "emulateur/style-$k.png"
done
adb shell pidof "$P" || { echo "L'appli s'est arrêtée"; exit 1; }
if adb logcat -d | grep -E "SCRIPT ERROR|SHADER ERROR|FATAL EXCEPTION|Fatal signal"; then echo "Erreur dans le journal"; exit 1; fi
