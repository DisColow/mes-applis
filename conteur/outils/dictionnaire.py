"""Fabrique app/src/main/assets/{fr,en}.dicz : « mot<TAB>fréquence de 0 à 9 », trié.
Sources : an-array-of-french-words / an-array-of-english-words (npm, licence MIT) et FrequencyWords
(hermitdave, contenu CC-BY-SA 4.0), et pour le français dictionary-fr (npm, Grammalecte, MPL 2.0) déplié par hunspell.py :
la première liste ignore les verbes toujours pronominaux (s'écrier, s'évanouir…).
Usage : dictionnaire.py liste.json frequences.txt sortie.dicz [hunspell.json]"""
import gzip, json, math, re, sys, unicodedata
mots = {w.lower().replace("œ", "oe").replace("æ", "ae") for w in json.load(open(sys.argv[1]))}
if len(sys.argv) > 4:
    # Pas les formes très courtes : ce sont surtout des abréviations, qui cacheraient des mots mal lus.
    mots |= {w.replace("œ", "oe").replace("æ", "ae") for w in json.load(open(sys.argv[4])) if len(w) > 3}
freq = {}
for l in open(sys.argv[2], encoding="utf-8"):
    w, n = l.rsplit(" ", 1)
    freq[w.replace("œ", "oe")] = int(n)
haut = max(freq.values())
def note(w):
    return max(1, round(9 + math.log10(freq[w] / haut) * 1.4)) if w in freq else 0
# Un mot très fréquent absent de la liste (prénom, mot courant) est gardé ; les fautes rares des sous-titres, non.
extra = {w for w, n in freq.items() if n > 2000 and re.fullmatch(r"[a-zà-öø-ÿ]{2,}(-[a-zà-öø-ÿ]+)*", w)}
# Dans les sous-titres, « etre », « pere » ou « tres » sont courants : ce sont des mots sans leur accent, pas des mots.
nu = lambda w: "".join(c for c in unicodedata.normalize("NFD", w) if not unicodedata.combining(c))
accent = {}
for w in mots:
    if nu(w) != w: accent[nu(w)] = max(accent.get(nu(w), 0), freq.get(w, 0))
# Seulement si la forme accentuée est plus courante : Londres n'est pas un « londrès », ni Peter un « péter ».
extra = {w for w in extra if w in mots or accent.get(w, 0) <= freq[w]}
with gzip.GzipFile(sys.argv[3], "wb", 9, mtime=0) as f:
    for w in sorted(mots | extra | {"à", "y", "a", "ô"} | ({"i"} if "/en" in sys.argv[2] else set())):
        f.write(f"{w}\t{note(w)}\n".encode() if note(w) else f"{w}\n".encode())
print(len(mots | extra), "mots")
