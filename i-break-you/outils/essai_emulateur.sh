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
# Repère 720 points de haut ; « Première mission » est vers (245, 330), « Planche volante » vers (245, 411) et « Mesurer mon téléphone » vers (590, 574).
pt() { echo $((($1) * H / 720)); }
adb shell input tap "$(pt 245)" "$(pt 330)"
sleep 12
# Première partie : la scène d'intro s'ouvre. On lit trois répliques, puis « Passer ».
adb exec-out screencap -p > emulateur/dialogue.png
for _ in 1 2 3 4; do adb shell input tap $((L / 2)) "$(pt 300)"; sleep 1; done
sleep 3
adb exec-out screencap -p > emulateur/dialogue-suite.png
# Deux scènes à passer : l'intro, puis le début de la mission.
adb shell input tap $((L - $(pt 93))) "$(pt 51)"
sleep 5
adb exec-out screencap -p > emulateur/mission.png
adb shell input tap $((L - $(pt 93))) "$(pt 51)"
sleep 4
adb exec-out screencap -p > emulateur/partie.png
adb shell input swipe "$(pt 165)" "$(pt 560)" "$(pt 165)" "$(pt 460)" 4000
for _ in 1 2 3; do adb shell input tap $((L - $(pt 140))) "$(pt 585)"; sleep 1; done
sleep 3
adb exec-out screencap -p > emulateur/coup.png
# La planche volante, le doigt sur GAZ.
adb shell am force-stop "$P"
adb shell monkey -p "$P" -c android.intent.category.LAUNCHER 1
sleep 25
adb shell input tap "$(pt 245)" "$(pt 411)"
sleep 10
adb shell input swipe $((L - $(pt 140))) "$(pt 585)" $((L - $(pt 140))) "$(pt 580)" 6000
adb exec-out screencap -p > emulateur/planche.png
# Banc d'essai : l'émulateur est trop lent pour dépasser les premiers paliers, il finit donc vite.
adb shell am force-stop "$P"
adb shell monkey -p "$P" -c android.intent.category.LAUNCHER 1
sleep 25
adb shell input tap "$(pt 590)" "$(pt 574)"
sleep 4
adb shell input tap $((L / 2)) "$(pt 440)"
sleep 15
adb exec-out screencap -p > emulateur/mesure.png
sleep 60
adb exec-out screencap -p > emulateur/mesure-resultats.png
adb shell pidof "$P" || { echo "Le jeu s'est arrêté"; exit 1; }
# Seulement nos plantages : les applis de Google plantent parfois toutes seules dans l'émulateur.
if adb logcat -d | grep -E "SCRIPT ERROR|Fatal signal.*ibreakyou|Process: $P"; then echo "Erreur dans le journal"; exit 1; fi
