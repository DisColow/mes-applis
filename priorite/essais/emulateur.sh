#!/usr/bin/env bash
# Roule pour de faux dans Tours, dans un vrai Android : l'appli doit reconnaître la rue et prévenir.
# Usage : emulateur.sh debug.apk release.apk captures
set -euo pipefail
DEBUG=$1; RELEASE=$2; SORTIE=$3
P=com.discolow.priorite
mkdir -p "$SORTIE"
photo() { adb exec-out screencap -p > "$SORTIE/$1.png"; }

preparer() {
  adb install -r -g "$1"
  adb shell appops set $P SYSTEM_ALERT_WINDOW allow
  adb shell settings put secure location_mode 3
}
# Touche le bouton qui porte ce texte.
toucher() {
  for _ in $(seq 12); do
    adb exec-out uiautomator dump /dev/tty 2>/dev/null > ecran.xml || true
    XY=$(python3 essais/trouver.py ecran.xml "$1") && { adb shell input tap $XY; return; }
    sleep 1
  done
  echo "Bouton introuvable : $1"; photo "introuvable"; return 1
}
rouler() { # suit un trajet, une position par seconde
  python3 essais/trajet.py | while read -r lon lat noeuds; do
    adb emu geo fix "$lon" "$lat" 50 10 "$noeuds" > /dev/null
    sleep 1
  done
}

echo "== Version finale (raccourcie par R8) : elle s'ouvre et démarre"
preparer "$RELEASE"
adb logcat -c
adb shell am start -W -n $P/.ui.MainActivity
sleep 3; photo accueil
toucher "Démarrer la conduite"; sleep 2; photo popup; toucher "J'ai compris"
sleep 4; photo demarrage
adb shell dumpsys activity services $P | grep -q "isForeground=true"
if adb logcat -d | grep -A15 "FATAL EXCEPTION"; then exit 1; fi
adb uninstall $P

echo "== Trajet, avec la carte de Tours déjà dans le téléphone"
preparer "$DEBUG"
adb push app/src/test/resources/2369_34.json.gz /data/local/tmp/carte.gz
adb shell "chmod 644 /data/local/tmp/carte.gz; run-as $P sh -c 'mkdir -p files/cartes && cp /data/local/tmp/carte.gz files/cartes/2369_34.json.gz'"
adb logcat -c
adb shell am start -W -n $P/.ui.MainActivity
toucher "Démarrer la conduite"; toucher "J'ai compris"
sleep 2
rouler &
for _ in $(seq 60); do sleep 1; adb logcat -d -s Priorite | grep -q ALERTE && break; done
photo alerte
adb shell input keyevent KEYCODE_HOME   # la suite se passe devant une autre appli
AVANT=$(adb logcat -d -s Priorite | grep -c ALERTE || true)
for _ in $(seq 60); do sleep 1; [ "$(adb logcat -d -s Priorite | grep -c ALERTE || true)" -gt "$AVANT" ] && break; done
sleep 1; photo bulle
wait
adb logcat -d -s Priorite
N=$(adb logcat -d -s Priorite | grep -c ALERTE || true)
if adb logcat -d | grep -A15 "FATAL EXCEPTION"; then exit 1; fi
# Le trajet va vers l'est (secteur 2) et compte huit priorités à droite : bien orientées, et annoncées assez tôt.
BONNES=$(adb logcat -d -s Priorite | grep -oP 'ALERTE \d+/[123] \w+ a \K\d+' | awk '$1 >= 25' | wc -l)
echo "$N alertes, dont $BONNES justes et à temps"
[ "$BONNES" -ge 5 ] && [ "$N" -le 10 ]
