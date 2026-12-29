#!/bin/sh
# Tourne les films de l'arbre de compétences dans le vrai jeu et les range dans films/.
# Depuis i-break-you/ :  GODOT=/chemin/godot outils/films_competences.sh [ROT ELAN …]   (sans nom : les 21)
# Il faut xvfb-run, ffmpeg (avec libtheora) et python3. Les images passent par /tmp/films.
# À relancer quand une compétence change d'allure, puis refaire les images : essai captures-arbre.
set -e
cd "$(dirname "$0")/.."
export GODOT="${GODOT:-godot}"
TOUS="ROT ELAN BOULE PLONGEON ONDE TOUPIE TETE PLAT DOUBLE ECLAIR PLANE TRIPLE GRANDE FUSEE FULGURANT VOL COLOSSE SUPERSONIQUE METEORE DEMENAGEUR COMETE"
mkdir -p films /tmp/films
cat > /tmp/films/un.sh <<'UN'
n=$(echo "$1" | tr A-Z a-z)
d=/tmp/films/${n:?}
rm -rf "$d" "$d.json"
xvfb-run -a -s "-screen 0 1280x720x24" "$GODOT" --path . --resolution 1280x720 --fixed-fps 30 --audio-driver Dummy -- film-competence "$1" > "$d.log" 2>&1 || true
[ -f "$d.json" ] || { echo "RATÉ : $1 (voir $d.log)"; exit 1; }
ffmpeg -y -loglevel error -framerate 30 -i "$d/%04d.jpg" -c:v libx264 -preset fast -crf 12 "$d.mkv"
rm -rf "$d"
echo "tourné : $n"
UN
echo ${@:-$TOUS} | tr ' ' '\n' | xargs -P "${EN_MEME_TEMPS:-4}" -I{} sh /tmp/films/un.sh {}
# Le poids compte : il est dans l'APK. LARGEUR et QUALITE (0 à 10) le règlent.
for v in /tmp/films/*.mkv; do
	n=$(basename "$v" .mkv)
	ffmpeg -y -loglevel error -i "$v" -vf "scale=${LARGEUR:-640}:-2:flags=lanczos" -pix_fmt yuv420p -c:v libtheora -q:v "${QUALITE:-2}" -g 150 "films/$n.ogv"
done
python3 - <<'PY'
import glob, json, re
f = "scripts/films_competences.gd"
try:
    films = {m[0]: m[1] for m in re.findall(r"^\t(\d+): (\{.*\}),$", open(f).read(), re.M)}
except FileNotFoundError:
    films = {}
for j in glob.glob("/tmp/films/*.json"):
    d = json.load(open(j))
    films[str(int(d["cle"]))] = json.dumps({k: d[k] for k in ("nom", "coupe", "duree", "gestes")}, ensure_ascii=False)
with open(f, "w") as s:
    s.write("""class_name FilmsCompetences
## Écrit par outils/films_competences.sh : ne pas modifier à la main.
## Par compétence : son film dans films/, quand commence le rang 3, la durée,
## et les boutons à montrer : [nom, début, fin, tenu jusqu'au bout ?], en secondes.

const FILMS := {
""" + "".join("\t%s: %s,\n" % (k, films[k]) for k in sorted(films, key=int)) + "}\n")
PY
du -ch films/*.ogv | tail -1
