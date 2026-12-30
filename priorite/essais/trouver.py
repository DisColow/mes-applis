"""Affiche le centre de l'élément qui porte ce texte dans une capture uiautomator."""
import re
import sys

texte = open(sys.argv[1], encoding="utf-8", errors="replace").read()
for balise in re.findall(r"<node[^>]*>", texte):
    if f'text="{sys.argv[2]}"' in balise.replace("&apos;", "'").replace("&#39;", "'"):
        a, b, c, d = map(int, re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', balise).groups())
        print((a + c) // 2, (b + d) // 2)
        sys.exit()
sys.exit(1)
