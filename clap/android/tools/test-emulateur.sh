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
ok=0
for i in $(seq 1 240); do   # 20 minutes au plus
  sleep 5
  if adb logcat -d -s ClapTest:I | grep -q "FIN code="; then ok=1; break; fi
done
adb shell run-as $PKG cat files/selftest.json > "$OUT/selftest.json" 2>/dev/null
cat "$OUT/selftest.json"
adb logcat -d > "$OUT/logcat.txt"
grep -E "ClapTest|python|Python" "$OUT/logcat.txt" | tail -40
[ $ok = 1 ] || { echo "L'auto-test n'a pas fini à temps"; exit 1; }
adb logcat -d -s ClapTest:I | grep -q "FIN code=0" || { echo "Auto-test en échec"; exit 1; }

# Capture de l'appli au démarrage (interface réelle dans la WebView).
adb shell am force-stop $PKG
adb shell am start -W -n $PKG/.MainActivity
sleep 25
adb exec-out screencap -p > "$OUT/demarrage.png"
echo "Auto-test réussi"
