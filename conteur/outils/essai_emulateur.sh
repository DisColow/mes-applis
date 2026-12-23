#!/bin/bash
# Installe l'appli et lance l'essai de bout en bout. Résultats et captures dans essai/.
A=conteur/app/build/outputs/apk; P=com.discolow.conteur; mkdir -p essai
adb install -r -g $A/release/app-release.apk && adb install -r $(ls $A/androidTest/release/*.apk) || exit 1
adb shell settings put global hide_error_dialogs 1
adb logcat -c; adb logcat -v brief > essai/logcat.txt & LOG=$!
adb shell am instrument -w -e class $P.ExperienceOcrTest -e ia "${1:-non}" $P.test/androidx.test.runner.AndroidJUnitRunner | tee essai/resultat.txt
kill $LOG
adb pull /sdcard/Android/data/$P/files/captures essai/ || true
grep -E 'ESSAI' essai/logcat.txt | sed 's/^I\/ESSAI *([ 0-9]*): //'
grep -E 'FATAL|AndroidRuntime' essai/logcat.txt | head -40
grep -q '^OK (' essai/resultat.txt
