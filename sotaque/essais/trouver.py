"""Affiche le centre de l'élément cherché dans une capture uiautomator : début de texte, description ou « @interrupteur »."""
import html
import re
import sys

texte = open(sys.argv[1], encoding="utf-8", errors="replace").read()
vu = False
for balise in re.findall(r"<node[^>]*>", texte):
    champs = {k: html.unescape(v) for k, v in re.findall(r'([\w-]+)="([^"]*)"', balise)}
    if sys.argv[2] == "@interrupteur":
        # Les choix aussi se cochent : l'interrupteur est le premier après le texte « Un rappel par jour ».
        vu = vu or champs.get("text") == "Un rappel par jour"
        bon = vu and champs.get("checkable") == "true"
    else:
        bon = any(champs.get(k, "").startswith(sys.argv[2]) for k in ("text", "content-desc"))
    if bon:
        a, b, c, d = map(int, re.findall(r"\d+", champs["bounds"]))
        print((a + c) // 2, (b + d) // 2)
        sys.exit()
sys.exit(1)
