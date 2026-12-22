#!/usr/bin/env python3
"""Lance la vraie appli dans un émulateur, s'en sert comme un utilisateur et prend les captures du README.

Échoue si l'appli plante. Les données viennent des vrais serveurs OpenStreetMap ; s'ils ne répondent
pas, les captures sont incomplètes, mais ce n'est pas une erreur de l'appli.
"""
import os, re, subprocess, sys, time

OUT = sys.argv[1]
PKG = "fr.mesapplis.cap"
os.makedirs(OUT, exist_ok=True)

def adb(*a, check=False):
    return subprocess.run(["adb", *a], capture_output=True, check=check, timeout=90).stdout

def sh(c): return adb("shell", c).decode(errors="replace")
def fix(lat, lon): adb("emu", "geo", "fix", str(lon), str(lat))

def shot(name):
    with open(f"{OUT}/{name}.png", "wb") as f: f.write(adb("exec-out", "screencap", "-p"))
    print("capture", name, flush=True)

def find(text):
    sh("uiautomator dump /sdcard/ui.xml")
    x = sh("cat /sdcard/ui.xml")
    for m in re.finditer(r"<node [^>]*>", x):
        n = m.group(0)
        if re.search(r'(text|content-desc)="[^"]*' + re.escape(text), n):
            a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n).groups())
            return (a + c) // 2, (b + d) // 2

def tap(text, wait=20):
    end = time.time() + wait
    while time.time() < end:
        p = find(text)
        if p:
            sh(f"input tap {p[0]} {p[1]}"); return True
        time.sleep(1)
    print("introuvable :", text, flush=True); shot("absent-" + re.sub(r"\W", "", text)); return False

def loaded(wait=60):
    """Attend la fin du chargement des panneaux."""
    end = time.time() + wait; time.sleep(4)
    while time.time() < end and find("Chargement des panneaux"): time.sleep(2)
    time.sleep(3)

def alive(step):
    log = adb("logcat", "-d", "-b", "crash").decode(errors="replace")
    if PKG in log or not sh(f"pidof {PKG}").strip():
        print(log[-6000:]); sys.exit(f"L'appli a planté : {step}")

START = (45.75890, 4.83390)   # Lyon, presqu'île
sh("settings put global window_animation_scale 0"); sh("settings put global animator_duration_scale 1")
sh("settings put secure location_mode 3")
sh("cmd statusbar expand-notifications; cmd statusbar collapse")
for p in ("ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "POST_NOTIFICATIONS"):
    sh(f"pm grant {PKG} android.permission.{p}")
fix(*START)
sh(f"am start -W -n {PKG}/.MainActivity")
for _ in range(8): fix(*START); time.sleep(1)
loaded(90); shot("carte"); alive("carte")

tap("Boulangeries"); time.sleep(12); shot("categorie"); alive("catégorie"); tap("Effacer la recherche")
tap("Réglages"); time.sleep(3); shot("reglages")
sh("input swipe 500 1500 500 300 300"); time.sleep(2); shot("reglages-suite"); alive("réglages"); sh("input keyevent BACK")

tap("Où va-t-on"); time.sleep(2); sh("input text 'hopital%sedouard%sherriot'"); time.sleep(6); shot("recherche"); alive("recherche")
if "--sombre" in sys.argv: pass
sh("input keyevent BACK"); time.sleep(1)
if find("Adresse, ville") or find("Retour"): sh("input keyevent BACK")
# Trajet dans le 8e arrondissement : ralentisseurs, stops, priorités à droite.
sh(f"am start -W -a android.intent.action.VIEW -d 'geo:0,0?q=45.7395,4.8965(Boulevard%20Pinel)' {PKG}")
time.sleep(6); shot("lieu"); alive("lieu")
tap("Itinéraire"); time.sleep(10); shot("itineraire"); alive("itinéraire")
tap("Simuler"); time.sleep(20)
for i in range(1, 9): shot(f"guidage-{i}"); alive("guidage"); time.sleep(9)
sh("cmd statusbar expand-notifications"); time.sleep(2); shot("notification"); sh("cmd statusbar collapse"); time.sleep(1)
tap("Voir tout le trajet"); time.sleep(3); shot("vue-ensemble"); tap("Revenir à ma position"); time.sleep(1)
tap("Arrêter"); time.sleep(3)

# Quartier résidentiel, de près : les panneaux posés sur la carte.
for lat, lon, name in ((45.7352, 4.8935, "panneaux"),):
    for _ in range(4): fix(lat, lon); time.sleep(1)
    tap("Revenir à ma position", 4); loaded(60); shot(name); alive(name)
tap("Réglages"); time.sleep(1); tap("Sombre"); time.sleep(1); sh("input keyevent BACK"); time.sleep(10); shot("sombre"); alive("sombre")
print(adb("logcat", "-d", "-s", "AndroidRuntime:E", "Mbgl:W").decode(errors="replace")[-3000:])
