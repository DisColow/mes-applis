"""Dessine l'enclume, la camionnette et le char mécanique de NORMA, en fichiers à ouvrir dans 3D Builds.

    python3 outils/dessin_engins.py DOSSIER
    python3 outils/modele_arbres.py engins.json modeles/engins.glb      # après l'export « built »

L'enclume et la camionnette sont des objets ordinaires, dessinés posés au sol : c'est heros.gd qui les met
au bout d'un manche. Le char est un jouet en fer-blanc à remonter, entier et tout en volumes pleins, avec un
canon minuscule. 3D Builds refuse les armes : ne rien y ajouter de ce genre.
"""
import math, sys
from partdown import Piece, coins, ecrit, rond

PIECES = []
GOMME, NOIR, CREME, ORANGE, ACIER, PHARE = "#2b2836", "#1f1c2a", "#fff2cc", "#ff8c1f", "#b9c0d4", "#ffe27a"
CAOUTCHOUC, VERRE = ('"Rubber" (density: 1100 kg/m3)', "mold"), ('"Glass" (density: 2500 kg/m3)', "mold")


def P(nom, titre, coul, *m):
    PIECES.append(Piece(nom, titre, coul, *m))
    return PIECES[-1]


def enclume():
    m = "enclume_corps"
    c = P(m + "_fonte", "Corps de l'enclume", "#4a4f63", '"4140 steel"', "forge then machine")
    c.tendue("z", [(0, coins(-310, -470, 310, 470, 90)), (120, coins(-290, -450, 290, 450, 90)), (330, coins(-170, -290, 170, 290, 60)),
                   (430, coins(-170, -290, 170, 290, 60)), (580, coins(-240, -560, 240, 480, 60))], "Les pieds et la taille.")
    c.boite(-240, -640, 570, 240, 500, 800, "Le corps, avec son talon.")
    t = P(m + "_table", "Table de frappe", "#8f97b3", '"4140 steel"', "forge then machine")
    t.boite(-262, -660, 780, 262, 510, 850, "La table, polie par les coups.")
    b = P(m + "_bigorne", "Bigorne", "#5f667f", '"4140 steel"', "forge then machine")
    b.tendue("y", [(490, rond(225, 8, 0, 690)), (820, rond(170, 8, 0, 715)), (1130, rond(40, 8, 0, 760))], "La corne, pour cintrer le fer.")
    q = P(m + "_oeil", "Œil carré", NOIR)
    q.boite(-60, -540, 845, 60, -420, 853, "Le trou carré du talon.").plat(rond(38, 6, 0, -320), 845, 853, "Le trou rond.")
    e = P(m + "_etiquette", "Étiquette de prix", "#ffd23c", '"Cardboard" (density: 200 kg/m3)', "cut")
    e.cote([(-120, 610), (120, 610), (180, 685), (120, 760), (-120, 760)], 236, 256, "Le prix : personne ne l'a enlevé.")
    P(m + "_prix", "Prix", "#d9362f", '"Cardboard" (density: 200 kg/m3)', "cut").cote([(-80, 660), (80, 660), (80, 705), (-80, 705)], 250, 262, "Soldée.")


def camionnette():
    m = "camionnette_corps"
    jaune, sombre = "#f5bf33", "#d99a1c"
    c = P(m + "_caisse", "Fourgon", jaune)
    c.tendue("y", [(-1480, coins(-730, 300, 730, 1560, 130)), (-1380, coins(-760, 270, 760, 1590, 130)), (560, coins(-760, 270, 760, 1590, 130)), (640, coins(-740, 290, 740, 1570, 130))], "La caisse, aux arêtes rondes.")
    c.cote([(620, 270), (1480, 270), (1560, 400), (1540, 760), (1330, 850), (1010, 1430), (620, 1480)], -710, 710, "La cabine et son petit capot.")
    v = P(m + "_vitres", "Vitres", "#8fe0f5", *VERRE)
    v.cote([(1290, 880), (1350, 860), (1045, 1400), (985, 1400)], -600, 600, "Le pare-brise.")
    v.cote([(730, 880), (1220, 880), (965, 1340), (730, 1370)], -722, 722, "Les vitres des portes.")
    v.face([(-560, 950), (-90, 950), (-90, 1330), (-560, 1330)], -1500, -1470, "Une lucarne arrière.").face([(90, 950), (560, 950), (560, 1330), (90, 1330)], -1500, -1470, "L'autre lucarne.")
    b = P(m + "_bas", "Bas de caisse", sombre)
    b.cote([(-1400, 270), (560, 270), (560, 430), (-1400, 430)], -775, 775, "Un bandeau plus sombre.")
    b.face([(-25, 330), (25, 330), (25, 1480), (-25, 1480)], -1510, -1460, "La fente des portes arrière.")
    r = P(m + "_parechocs", "Pare-chocs", ACIER)
    r.plat([(-740, 1450), (740, 1450), (700, 1640), (-700, 1640)], 250, 390, "Le pare-chocs avant.").boite(-740, -1560, 250, 740, -1440, 380, "Le pare-chocs arrière.")
    p = P(m + "_phares", "Phares", PHARE, *VERRE)
    f = P(m + "_feux", "Feux arrière", "#ff4d5e", *VERRE)
    d = P(m + "_retros", "Rétroviseurs", NOIR)
    for s in (1, -1):
        p.face(rond(125, 8, s * 490, 590), 1500, 1600, "Un gros phare rond.")
        f.boite(s * 610, -1510, 480, s * 725, -1450, 700, "Un feu.")
        d.boite(s * 700, 1080, 900, s * 900, 1160, 1120, "Un rétroviseur.")
    d.face([(-330, 470), (330, 470), (330, 660), (-330, 660)], 1500, 1580, "La calandre.")
    pn = P(m + "_pneus", "Pneus", GOMME, *CAOUTCHOUC)
    en = P(m + "_enjoliveurs", "Enjoliveurs", CREME)
    for y in (-930, 1000):
        for s in (1, -1):
            pn.cote(rond(330, 10, y, 330), s * 560, s * 830, "Une roue.")
            en.cote(rond(165, 8, y, 330), s * 820, s * 850, "Son enjoliveur.")
    g = P(m + "_croissant", "Enseigne : un croissant", "#b5642a")
    lune = [(y + 0, z) for y, z in [(-900, 830), (-820, 700), (-620, 610), (-400, 610), (-200, 700), (-120, 830), (-260, 800), (-400, 760), (-620, 760), (-760, 800)]]
    g.cote([(y, z + 250) for y, z in lune], -775, 775, "La boulangerie cherche encore sa camionnette.")
    t = P(m + "_tole", "Tôle enfoncée", sombre)
    t.plat(rond(250, 8, 0, 0), 1560, 1602, "Le toit, enfoncé là où passe le lampadaire.")


def char():
    m = "char_corps"
    v, clair, fonce = "#7aa85c", "#95c274", "#5c8545"
    c = P(m + "_coque", "Coque en fer-blanc", v)
    c.tendue("y", [(-1960, coins(-1000, 620, 1000, 1180, 160)), (-1700, coins(-1130, 520, 1130, 1380, 160)), (1350, coins(-1130, 520, 1130, 1380, 160)), (1960, coins(-980, 560, 980, 1020, 160))], "Une coque ventrue de jouet.")
    P(m + "_pont", "Pont", clair).tendue("z", [(1360, coins(-980, -1500, 980, 1250, 260)), (1560, coins(-860, -1380, 860, 1130, 260))], "Le dessus de la coque.")
    k = P(m + "_chenilles", "Chenilles", "#34303f", *CAOUTCHOUC)
    a = P(m + "_ailes", "Garde-boue", fonce)
    r = P(m + "_roues", "Roues", ORANGE)
    y_ = P(m + "_moyeux", "Moyeux", CREME)
    for s in (1, -1):
        k.cote([(-1750, 0), (1650, 0), (2080, 380), (2080, 620), (1800, 900), (-1850, 900), (-2100, 640), (-2100, 330)], s * 1080, s * 1640, "Une chenille d'un bloc : c'est un jouet.")
        a.cote([(-2150, 900), (1850, 900), (2160, 690), (2230, 760), (1900, 1000), (-2180, 1000)], s * 1050, s * 1690, "Le garde-boue.")
        for y in (-1350, -450, 450, 1350):
            r.cote(rond(350, 10, y, 420), s * 1630, s * 1690, "Une roue peinte.")
            y_.cote(rond(130, 6, y, 420), s * 1680, s * 1725, "Son moyeu.")
    # La tourelle : un gros bonbon, avec un canon ridicule.
    t = P(m + "_tourelle", "Tourelle", v)
    t.tendue("z", [(1540, rond(900, 10, 0, -150)), (1900, rond(980, 10, 0, -150)), (2280, rond(640, 10, 0, -150))], "Une tourelle en forme de cocotte.")
    P(m + "_collier", "Collier de la tourelle", clair).plat(rond(1010, 10, 0, -150), 1830, 1930, "Le joint des deux moitiés, comme sur un jouet embouti.")
    P(m + "_trappe", "Trappe", fonce).plat(rond(380, 8, 0, -230), 2260, 2370, "Le couvercle.")
    P(m + "_canon", "Canon miniature", fonce).face(rond(95, 8, 0, 1880), 600, 1080, "Une simple cheville pleine : le budget a été raboté.")
    P(m + "_bouchon", "Bouchon", ORANGE).face(rond(125, 8, 0, 1880), 1060, 1170, "Un bouchon orange, comme sur les jouets.")
    p = P(m + "_phares", "Phares", PHARE, *VERRE)
    j = P(m + "_cercles", "Cercles de phare", NOIR)
    for s in (1, -1):
        j.face(rond(240, 10, s * 560, 1130), 1500, 1880, "Un phare rond comme un œil.")
        p.face(rond(185, 10, s * 560, 1130), 1870, 1915, "Sa vitre.")
    b = P(m + "_parechoc", "Pare-chocs", CREME)
    b.boite(-1050, 1900, 520, 1050, 2060, 760, "Le pare-chocs.")
    q = P(m + "_bandes", "Bandes réglementaires", ORANGE)
    for x in (-840, -420, 0, 420, 840):
        q.face([(x - 170, 515), (x + 10, 515), (x + 170, 765), (x - 10, 765)], 2050, 2075, "Une bande en biais.")
    P(m + "_plaque", "Plaque d'immatriculation", "#ffffff").face([(-450, 820), (450, 820), (450, 1010), (-450, 1010)], 1900, 1990, "La plaque blanche.")
    o = P(m + "_antenne", "Antenne", NOIR)
    o.tendue("z", [(1900, rond(35, 5, -520, -620)), (3050, rond(22, 5, -520, -620))], "L'antenne.")
    P(m + "_fanion", "Fanion", ORANGE, '"Nylon" (density: 1150 kg/m3)', "cut").cote([(-640, 3040), (-640, 2700), (-1150, 2870)], -535, -505, "Le fanion de sécurité.")
    d = P(m + "_dossiers", "Dossiers en retard", CREME, '"Cardboard" (density: 200 kg/m3)', "cut")
    d.boite(330, -1450, 1540, 800, -1130, 1700, "Une pile de dossiers.").boite(360, -1430, 1700, 780, -1150, 1850, "Encore une pile.")
    # La clé pour le remonter, dessinée autour de son axe : elle tourne dans le jeu.
    e = P("cle_corps_tige", "Tige de la clé", ACIER)
    e.face(rond(75, 8), -420, 60, "La tige.").face(rond(170, 8), -30, 40, "La rondelle.")
    f = P("cle_corps_ailettes", "Ailettes de la clé", "#ffd23c")
    for s in (1, -1):
        f.face([(s * x, z) for x, z in ((0, -110), (180, -210), (470, -290), (690, -150), (690, 150), (470, 290), (180, 210), (0, 110))], -510, -400, "Une grosse ailette.")


enclume(); camionnette(); char()
ecrit(sys.argv[1], "Enclume, camionnette et char mécanique", PIECES, {"enclume": (-4300, 0, 0), "camionnette": (-2300, 0, 0), "char": (1300, 0, 0), "cle": (1300, -1960, 900)})
