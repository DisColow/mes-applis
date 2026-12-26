#!/usr/bin/env bash
# Installe le jeu dans l'émulateur, lance une partie en touchant l'écran et vérifie qu'il tourne toujours.
set -euo pipefail
P=com.discolow.ibreakyou
mkdir -p emulateur
trap 'adb logcat -d > emulateur/journal.txt || true' EXIT
adb install -r essai.apk
adb logcat -c
adb shell monkey -p "$P" -c android.intent.category.LAUNCHER 1
sleep 30
adb exec-out screencap -p > emulateur/menu.png
read -r L H < <(python3 - <<'PY'
import struct
d = open("emulateur/menu.png", "rb").read(24)
print(*struct.unpack(">II", d[16:24]))
PY
)
echo "écran : ${L}x${H}"
# Repère 720 points de haut ; « Jouer » est vers (315, 370).
pt() { echo $((($1) * H / 720)); }
adb shell input tap "$(pt 315)" "$(pt 370)"
sleep 12
adb exec-out screencap -p > emulateur/partie.png
adb shell input swipe "$(pt 165)" "$(pt 560)" "$(pt 165)" "$(pt 460)" 4000
for _ in 1 2 3; do adb shell input tap $((L - $(pt 140))) "$(pt 585)"; sleep 1; done
sleep 3
adb exec-out screencap -p > emulateur/coup.png
adb shell pidof "$P" || { echo "Le jeu s'est arrêté"; exit 1; }
if adb logcat -d | grep -E "SCRIPT ERROR|FATAL EXCEPTION|Fatal signal"; then echo "Erreur dans le journal"; exit 1; fi
