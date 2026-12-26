#!/usr/bin/env bash
# Auto-test de Clap sur un émulateur Android (lancé par la CI une fois l'émulateur démarré).
#   test-emulateur.sh <apk de test x86_64> <dossier des fichiers de test> <dossier des résultats>
# Le dossier de test contient visage.mp4 et parole.wav. L'appli (version de test) analyse les
# visages, détoure, fait les sous-titres avec Whisper et exporte, puis écrit selftest.json.
set -uo pipefail
APK=$1; IN=$2; OUT=$3
PKG=fr.mesapplis.clap
mkdir -p "$OUT"
adb install -r -g "$APK" || exit 1
# Fichiers de test dans Download : l'appli les lit comme des vidéos du téléphone.
adb shell mkdir -p /sdcard/Download/clap-test
adb push "$IN/visage.mp4" "$IN/parole.wav" /sdcard/Download/clap-test/
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity --es selftest /sdcard/Download/clap-test
# Capture du volet des notifications pendant que l'auto-test affiche une progression.
( for i in $(seq 1 1200); do
    if adb logcat -d -s python.stdout:I | grep -q "CLAP NOTIFICATION AFFICHEE"; then
      sleep 4; adb shell cmd statusbar expand-notifications; sleep 3
      adb exec-out screencap -p > "$OUT/notification.png"
      adb shell cmd statusbar collapse; break
    fi
    sleep 1
  done ) &
NOTIF_PID=$!
# Pendant le test « arrière-plan » : Accueil, écran éteint, veille profonde forcée (Doze).
( for i in $(seq 1 1500); do
    if adb logcat -d -s python.stdout:I | grep -q "CLAP ARRIERE PLAN DEBUT"; then
      adb shell input keyevent KEYCODE_HOME; sleep 2
      adb shell input keyevent KEYCODE_SLEEP; sleep 2
      adb shell dumpsys battery unplug
      adb shell dumpsys deviceidle force-idle
      echo "--- Clap en arrière-plan, écran éteint, veille forcée"
      break
    fi
    sleep 1
  done ) &
BG_PID=$!
ok=0
for i in $(seq 1 360); do   # 30 minutes au plus
  sleep 5
  if adb logcat -d -s ClapTest:I | grep -q "FIN code="; then ok=1; break; fi
done
kill $NOTIF_PID $BG_PID 2>/dev/null
adb shell dumpsys deviceidle unforce; adb shell dumpsys battery reset
adb shell input keyevent KEYCODE_WAKEUP; adb shell wm dismiss-keyguard; sleep 2
echo "--- Arrêts de processus par Android pendant le test"
adb logcat -d | grep -iE "phantom|excessive cpu|Killing [0-9]+:fr\.mesapplis|fr\.mesapplis.*(died|has died)|lowmemorykiller|freez" | grep -v uiautomator | tail -30
adb shell cmd statusbar collapse   # le volet ne doit pas rester ouvert pour la suite
adb shell run-as $PKG cat files/selftest.json > "$OUT/selftest.json" 2>/dev/null
cat "$OUT/selftest.json"
adb logcat -d > "$OUT/logcat.txt"
grep -E "ClapTest|python|Python" "$OUT/logcat.txt" | grep -v "Téléchargement" | tail -40
echo "--- Test en arrière-plan"
grep -E "CLAP AP|ClapTravaux|AndroidRuntime|F DEBUG" "$OUT/logcat.txt" | tail -60
[ $ok = 1 ] || { echo "L'auto-test n'a pas fini à temps"; exit 1; }
adb logcat -d -s ClapTest:I | grep -q "FIN code=0" || { echo "Auto-test en échec"; exit 1; }

# Capture de l'appli au démarrage (interface réelle dans la WebView).
adb shell am force-stop $PKG
adb shell cmd statusbar collapse
adb shell input keyevent KEYCODE_HOME
sleep 2
adb logcat -c
adb shell am start -W -n $PKG/.MainActivity
ui=0
for i in $(seq 1 24); do   # 2 minutes au plus
  sleep 5
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1
  adb shell cat /sdcard/ui.xml > "$OUT/ecran.xml" 2>/dev/null
  if grep -q "Médias" "$OUT/ecran.xml" && grep -q "Exporter" "$OUT/ecran.xml"; then ui=1; break; fi
done
sleep 3
adb exec-out screencap -p > "$OUT/demarrage.png"
adb logcat -d > "$OUT/logcat-interface.txt"
echo "--- Messages de l'interface"
grep -E "ClapWeb|Clap|python.std|FATAL|E AndroidRuntime|F DEBUG|F libc|chromium|mesapplis|lowmemory|died|Force" "$OUT/logcat-interface.txt" \
  | grep -v -E "avc:|cr_Cronet|uiautomator|AppsFilter|ziparchive|GraphicsEnvironment" | head -150
echo "--- Activité au premier plan"
adb shell dumpsys activity activities | grep -E "ResumedActivity|topResumed|mFocusedApp" | head -5
# Capture dans le journal (les artefacts ne sont pas toujours lisibles) : à décoder avec base64 -d.
for nom in demarrage notification; do
  [ -s "$OUT/$nom.png" ] || continue
  echo "--- CAPTURE $nom"; python3 -c "
from PIL import Image; im=Image.open('$OUT/$nom.png'); im.thumbnail((540,1200)); im.save('$OUT/petit.png', optimize=True)" \
    && base64 -w0 "$OUT/petit.png"; echo; echo "--- FIN CAPTURE"
done
[ $ui = 1 ] || { echo "L'interface n'est pas apparue"; exit 1; }
echo "Auto-test réussi"
