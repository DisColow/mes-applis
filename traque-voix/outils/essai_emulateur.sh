#!/bin/bash
# Installe l'appli et lance l'essai de bout en bout. Résultats et captures dans essai/.
A=traque-voix/app/build/outputs/apk; P=com.discolow.traquevoix; mkdir -p essai
adb shell settings put global hide_error_dialogs 1
adb install -r -g $A/release/app-release.apk && adb install -r $(ls $A/androidTest/release/*.apk) || exit 1
# Le téléphone virtuel finit de démarrer : son écran d'accueil met parfois trop de temps à répondre.
sleep 45
adb logcat -c; adb logcat -v brief > essai/logcat.txt & LOG=$!
adb shell am instrument -w $P.test/androidx.test.runner.AndroidJUnitRunner | tee essai/resultat.txt
kill $LOG
adb pull /sdcard/Android/data/$P/files/captures essai/ || true
grep -E 'ESSAI' essai/logcat.txt | sed 's/^I\/ESSAI *([ 0-9]*): //'
grep -E 'FATAL|AndroidRuntime' essai/logcat.txt | head -40
grep -q '^OK (' essai/resultat.txt
