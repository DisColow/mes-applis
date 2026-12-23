"""Déplie un dictionnaire Hunspell (index.dic, index.aff) en liste JSON de toutes les formes.
Usage : hunspell.py index.dic index.aff sortie.json"""
import json, re, sys
regles = {}
for l in open(sys.argv[2], encoding="utf-8"):
    c = l.split()
    if len(c) >= 5 and c[0] == "SFX":
        ajout, _, suite = c[3].partition("/")
        regles.setdefault(c[1], []).append(("" if c[2] == "0" else c[2], "" if ajout == "0" else ajout, suite, re.compile(f"(?:{c[4]})$")))
drapeaux = lambda s: [s[i:i + 2] for i in range(0, len(s), 2)]
mots = set()
def deplie(mot, suite, niveau=0):
    mots.add(mot)
    if niveau < 2:
        for d in drapeaux(suite):
            for ote, ajout, reste, si in regles.get(d, []):
                if mot.endswith(ote) and si.search(mot): deplie(mot[:len(mot) - len(ote)] + ajout, reste, niveau + 1)
for l in open(sys.argv[1], encoding="utf-8").read().split("\n")[1:]:
    mot, _, suite = l.split("\t")[0].split(" ")[0].strip().partition("/")
    if mot: deplie(mot, suite)
# Noms propres, abréviations et symboles : inutiles pour corriger un mot de roman.
mots = sorted(m for m in mots if re.fullmatch(r"[a-zà-öø-ÿœæ]{2,}(-[a-zà-öø-ÿœæ]+)*", m))
json.dump(mots, open(sys.argv[3], "w"), ensure_ascii=False)
print(len(mots), "formes")
