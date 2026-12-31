#!/usr/bin/env bash
# Ouvre la version finale (raccourcie par R8) dans un vrai Android, du premier lancement au rappel.
# Usage : emulateur.sh release.apk captures
set -euo pipefail
APK=$1; SORTIE=$2
P=com.discolow.sotaque
mkdir -p "$SORTIE"
photo() { sleep 1; adb exec-out screencap -p > "$SORTIE/$1.png"; }
toucher() {
  for _ in $(seq 12); do
    adb exec-out uiautomator dump /dev/tty 2>/dev/null > ecran.xml || true
    XY=$(python3 essais/trouver.py ecran.xml "$1") && { adb shell input tap $XY; sleep 1; return; }
    sleep 1
  done
  echo "Introuvable : $1"; photo introuvable; adb logcat -d | grep -A15 "FATAL EXCEPTION" || true; return 1
}

adb root; adb wait-for-device
adb shell settings put global hide_error_dialogs 1   # celles des autres applis de l'émulateur
adb install -r -g "$APK"
adb logcat -c
adb shell am start -W -n $P/.ui.MainActivity
sleep 3; photo bienvenue
for _ in 1 2 3; do toucher "Continuer"; done
toucher "@interrupteur"; photo rappel_active
toucher "Continuer"; photo voix; toucher "Écouter" || true; sleep 5; adb logcat -d -s Sotaque
toucher "Vamos!"; photo accueil

echo "== Le rappel du jour"
adb shell input keyevent KEYCODE_HOME
adb shell am broadcast -n $P/.rappel.Rappel -a $P.RAPPEL
sleep 2
adb shell cmd statusbar expand-notifications; sleep 2; photo notification
adb shell dumpsys notification --noredact | grep -q "pkg=$P"
adb shell cmd statusbar collapse
adb shell am start -W -n $P/.ui.MainActivity

echo "== Les onglets, puis une étape"
toucher "Leçons"; photo lecons
toucher "Coach"; photo coach
toucher "Progrès"; photo progres
toucher "Séance"
toucher "Commencer"; photo consigne
toucher "C'est parti"; photo etape
adb logcat -d -s Sotaque
if adb logcat -d | grep -A15 "FATAL EXCEPTION"; then exit 1; fi
adb shell pidof $P
