#!/usr/bin/env bash
# Essai complet dans un émulateur Android déjà démarré (lancé par GitHub Actions).
#   1. le banc : mesure ce que reçoit un enregistreur, avec et sans Néant ;
#   2. l'appli elle-même : mode Simple, puis mode Néant avec le vrai Shizuku.
# Usage : essais/emulateur.sh app-debug.apk shizuku.apk dossier-captures
set -u
APK=$1; SHIZUKU=$2; CAPTURES=$3
PAQUET=com.discolow.neant
mkdir -p "$CAPTURES"
echecs=0

verifier() { # nom, commande…
  local nom=$1; shift
  for _ in $(seq 20); do
    if "$@"; then echo "OK    $nom"; return; fi
    sleep 1
  done
  echo "ECHEC $nom"; echecs=$((echecs + 1))
}
photo() { adb exec-out screencap -p > "$CAPTURES/$1.png"; }
muet() { adb shell dumpsys audio | grep -A3 -- '- STREAM_MUSIC:' | grep -q 'Muted: true'; }
pas_muet() { ! muet; }
# Une politique audio LOOP_BACK enregistrée = le son part dans le vide.
vide() { adb shell dumpsys audio | sed -n '/^Audio policies:/,/^Events log/p' | grep -q 'route flags=0x2'; }
pas_vide() { ! vide; }
processus_vide() { adb shell ps -A -o NAME | grep -q "$PAQUET:vide"; }
plus_de_processus() { ! processus_vide; }
notification() { adb shell dumpsys notification --noredact | grep -q 'Le son part dans le néant'; }
toucher() { # touche l'élément dont le texte ou la description contient $1
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  local b
  b=$(adb exec-out cat /sdcard/ui.xml | tr '>' '\n' | grep -F "$1" | grep -oE 'bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"' | head -1 | grep -oE '[0-9]+' | tr '\n' ' ')
  [ -n "$b" ] || return 1
  # shellcheck disable=SC2086
  set -- $b
  adb shell input tap $((($1 + $3) / 2)) $((($2 + $4) / 2))
}

adb root >/dev/null; adb wait-for-device
adb shell settings put global window_animation_scale 1
adb install -r -g "$APK" || exit 1

echo "== Banc de mesure (Android $(adb shell getprop ro.build.version.release))"
adb push "$APK" /data/local/tmp/neant.apk >/dev/null
adb shell chmod 644 /data/local/tmp/neant.apk
adb shell "su 2000 sh -c 'CLASSPATH=/data/local/tmp/neant.apk timeout 60 app_process / $PAQUET.Banc'" | tee banc.txt
grep -q 'BANC REUSSI' banc.txt || { echecs=$((echecs + 1)); adb logcat -d | grep -i -E 'audiopolic|AudioRecord|AudioFlinger|Neant' | tail -60; }

echo "== Appli, mode Simple"
adb shell am start -W -n $PAQUET/.ui.MainActivity >/dev/null; sleep 4
photo accueil
adb shell am start-foreground-service -n $PAQUET/.son.NeantService >/dev/null
verifier "le volume média est coupé" muet
verifier "la notification est là" notification
adb shell input keyevent KEYCODE_VOLUME_UP; sleep 2
verifier "une touche de volume ne rend pas le son" muet
adb shell am start -W -n $PAQUET/.ui.MainActivity >/dev/null; sleep 6
photo simple
adb shell cmd statusbar expand-notifications; sleep 3
photo notification
adb shell cmd statusbar collapse; sleep 1
adb shell am stopservice -n $PAQUET/.son.NeantService >/dev/null
verifier "le volume revient" pas_muet

echo "== Appli, mode Néant avec Shizuku"
adb install -r -g "$SHIZUKU"
adb shell pm grant $PAQUET moe.shizuku.manager.permission.API_V23
dossier=$(dirname "$(adb shell pm path moe.shizuku.privileged.api | tr -d '\r' | cut -d: -f2 | head -1)")
adb shell "su 2000 $dossier/lib/x86_64/libshizuku.so" | tail -3
sleep 4
adb shell am force-stop $PAQUET
adb shell am start -W -n $PAQUET/.ui.MainActivity >/dev/null; sleep 4
verifier "choisir le mode Néant" toucher 'Vraie sortie vide'
sleep 1
verifier "toucher le cercle" toucher 'Envoyer le son dans le néant'
verifier "le processus du vide tourne" processus_vide
verifier "Android a enregistré la redirection" vide
verifier "l'appli se dit active" sh -c "adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb exec-out cat /sdcard/ui.xml | grep -q 'Le son part dans le néant'"
sleep 2; photo neant
verifier "toucher le cercle pour éteindre" toucher 'Rétablir le son'
verifier "le vide se referme" pas_vide
verifier "toucher le cercle pour rallumer" toucher 'Envoyer le son dans le néant'
verifier "le vide se rouvre" vide
adb shell am force-stop $PAQUET
verifier "appli tuée : le vide se referme tout seul" plus_de_processus
verifier "appli tuée : la redirection est retirée" pas_vide

[ $echecs -eq 0 ] || { adb shell dumpsys audio | grep -i -A12 'polic' | head -60; adb logcat -d | grep -i -E 'shizuku|neant|AudioPolicy|AudioRecord' | tail -80; }
echo "Échecs : $echecs"
exit $((echecs > 0))
