"""Dessine les casques et les chaussures d'Ibrek, en fichiers à ouvrir dans 3D Builds.

    python3 outils/dessin_equipement.py DOSSIER
    python3 outils/modele_arbres.py equipement.json modeles/equipement.glb      # après l'export « built »

Rien que des objets ordinaires. Les casques sont dessinés autour de la base de la tête de l'automate, les
chaussures en deux morceaux qui plient avec ses orteils : « pied » autour de la cheville (le sol est à -90),
« bout » autour de l'articulation des orteils, 132 mm devant et 62 mm plus bas.
"""
import sys
from partdown import Piece, coins, ecrit, rond

PIECES = []
NOIR, CREME, ORANGE, ACIER, JAUNE, ROUGE = "#1f1c2a", "#fff2cc", "#ff8c1f", "#b9c0d4", "#ffc92e", "#e8383d"
GOMME = ('"Rubber" (density: 1100 kg/m3)', "mold")
TISSU = ('"Nylon" (density: 1150 kg/m3)', "cut")
SOL = -96  # Sous la cheville.
BOUT = 62  # De la cheville à l'articulation des orteils, en hauteur.


def P(nom, titre, coul, *m):
    PIECES.append(Piece(nom, titre, coul, *m))
    return PIECES[-1]


def casserole():
    m = "casserole_corps"
    c = P(m + "_cuve", "Casserole", "#8f98b5")
    c.tendue("z", [(425, rond(365, 12, 0, -30)), (640, rond(355, 12, 0, -30)), (715, rond(305, 12, 0, -30))], "La casserole, à l'envers.")
    P(m + "_bord", "Bord roulé", ACIER).tendue("z", [(410, rond(385, 12, 0, -30)), (435, rond(402, 12, 0, -30)), (460, rond(385, 12, 0, -30))], "Le bord roulé.")
    P(m + "_fond", "Fond en cuivre", "#e0824a", '"C110 copper"').plat(rond(262, 12, 0, -30), 705, 738, "Le fond, qui a vu du feu.")
    a = P(m + "_attache", "Attache du manche", ACIER)
    a.boite(330, -95, 520, 470, 35, 640, "L'attache, rivée.")
    r = P(m + "_rivets", "Rivets", "#59607a")
    for y in (-68, 8):
        r.plat(rond(22, 6, 415, y), 635, 655, "Un rivet.")
    q = P(m + "_manche", "Manche", "#3a3346", '"Nylon" (density: 1150 kg/m3)', "mold")
    q.tendue("x", [(450, coins(-85, 530, 25, 630, 22)), (760, coins(-105, 545, 45, 645, 28)), (930, coins(-90, 560, 30, 640, 26))], "Le manche en bakélite.")
    P(m + "_anneau", "Anneau pour l'accrocher", ORANGE).plat(rond(48, 8, 865, -30), 545, 660, "L'anneau.")
    o = P(m + "_blanc", "Blanc d'œuf", "#fffdf0", *TISSU)
    o.plat([(170, -60), (185, 40), (90, 95), (40, 175), (-70, 150), (-120, 60), (-195, 10), (-150, -110), (-50, -130), (20, -215), (110, -160)], 736, 757, "L'œuf du matin. Du mauvais côté.")
    P(m + "_jaune", "Jaune d'œuf", JAUNE, *TISSU).tendue("z", [(755, rond(82, 8, 0, -20)), (790, rond(70, 8, 0, -20)), (808, rond(38, 8, 0, -20))], "Son jaune.")


def cone():
    m = "cone_corps"
    o = P(m + "_plastique", "Cône", "#ff6a1f", *GOMME)
    o.plat(coins(-355, -390, 355, 320, 70), 492, 550, "Le socle.")
    o.tendue("z", [(550, rond(285, 12, 0, -35)), (1130, rond(82, 12, 0, -35))], "Le cône.")
    p = P(m + "_patins", "Patins", "#34303f", *GOMME)
    for x in (-260, 260):
        for y in (-295, 225):
            p.boite(x - 62, y - 62, 468, x + 62, y + 62, 500, "Un patin.")
    b = P(m + "_bandes", "Bandes réfléchissantes", "#fffdf0", *TISSU)
    def r(z): return 285 - (z - 550) * 203 / 580
    for z0, z1 in ((640, 770), (890, 985)):
        b.tendue("z", [(z0, rond(r(z0) + 9, 12, 0, -35)), (z1, rond(r(z1) + 9, 12, 0, -35))], "Une bande.")
    P(m + "_embase", "Embase de la lampe", NOIR).plat(rond(112, 10, 0, -35), 1115, 1165, "L'embase de la lampe.")
    P(m + "_lampe", "Lampe de chantier", JAUNE, '"Glass" (density: 2500 kg/m3)', "mold").tendue("z", [(1165, rond(86, 10, 0, -35)), (1250, rond(98, 10, 0, -35)), (1310, rond(55, 10, 0, -35))], "La lampe, qui ne clignote plus.")
    e = P(m + "_etiquette", "Étiquette", ROUGE, *TISSU)
    e.boite(-150, 300, 505, 150, 328, 538, "« Propriété de la voirie ».")


def cuve():
    m = "cuve_corps"
    def r(x): return rond(x, 12, 0, -25)
    P(m + "_verre", "Cuve transparente", "#a9e4f2", '"Glass" (density: 2500 kg/m3)', "mold").tendue("z", [(450, r(372)), (830, r(395))], "La cuve à poussière.")
    c = P(m + "_cercles", "Cerclages", ORANGE)
    c.tendue("z", [(405, r(405)), (490, r(418))], "Le cerclage du bas.").tendue("z", [(790, r(430)), (875, r(418))], "Le cerclage du haut.")
    n = P(m + "_nervures", "Montants", CREME)
    for x, y in ((300, 215), (-300, 215), (300, -265), (-300, -265)):
        n.plat(coins(x - 38, y - 38, x + 38, y + 38, 14), 470, 810, "Un montant.")
    P(m + "_couvercle", "Couvercle", "#6b7596").tendue("z", [(870, r(385)), (955, r(290)), (985, r(200))], "Le couvercle bombé.")
    f = P(m + "_fermoirs", "Fermoirs", ACIER)
    for s in (1, -1):
        f.boite(s * 385, -85, 760, s * 455, 35, 930, "Un fermoir.")
    P(m + "_cadran", "Manomètre", "#34303f").face(rond(118, 10, 0, 645), 330, 408, "Le tour du manomètre.")
    P(m + "_email", "Cadran", "#fffbe0").face(rond(88, 10, 0, 645), 400, 418, "Le cadran.")
    P(m + "_aiguille", "Aiguille", ROUGE).face([(-16, 610), (16, 610), (62, 712), (42, 720)], 414, 426, "L'aiguille, dans le rouge.")
    # Le tuyau en soufflet, qui retombe vers l'arrière.
    t = P(m + "_tuyau", "Tuyau", "#59607a", *GOMME)
    t.tendue("z", [(975, r(105)), (1120, rond(105, 8, 0, -60)), (1215, rond(105, 8, 0, -150))], "Le départ du tuyau.")
    t.tendue("y", [(-150, rond(95, 8, 0, 1175)), (-330, rond(95, 8, 0, 1140)), (-480, rond(95, 8, 0, 1030))], "Le tuyau, coudé.")
    a = P(m + "_anneaux", "Anneaux du soufflet", "#3b415c", *GOMME)
    a.plat(rond(132, 8, 0, -40), 1020, 1052, "Un anneau.").plat(rond(132, 8, 0, -58), 1090, 1122, "Un anneau.")
    a.face(rond(122, 8, 0, 1158), -270, -236, "Un anneau.").face(rond(122, 8, 0, 1115), -385, -351, "Un anneau.")
    P(m + "_embout", "Embout", ORANGE).tendue("y", [(-470, rond(118, 8, 0, 1035)), (-570, rond(150, 8, 0, 960))], "L'embout, qui aspire le ciel.")


def chaussons():
    rose, clair = "#ffa9c4", "#ffd3e0"
    p, b = "chaussons_pied", "chaussons_bout"
    P(p + "_semelle", "Semelle", CREME, *GOMME).plat(coins(-165, -165, 165, 165, 55), SOL, SOL + 34, "La semelle.")
    P(p + "_talon", "Chausson", rose, *TISSU).tendue("z", [(SOL + 30, coins(-172, -175, 172, 175, 60)), (0, coins(-185, -185, 185, 180, 65)), (95, coins(-150, -155, 150, 130, 55))], "Le chausson, bien rembourré.")
    P(p + "_revers", "Revers en moumoute", CREME, *TISSU).tendue("z", [(70, coins(-168, -170, 168, 140, 60)), (105, coins(-188, -190, 188, 160, 66)), (145, coins(-165, -168, 165, 138, 60))], "Le revers en moumoute.")
    P(p + "_queue", "Pompon", "#fffdf0", *TISSU).tendue("y", [(-265, rond(38, 8, 0, 0)), (-225, rond(72, 8, 0, 0)), (-165, rond(60, 8, 0, 0))], "La queue du lapin.")
    P(b + "_semelle", "Semelle du bout", CREME, *GOMME).plat(coins(-165, -40, 165, 225, 60), SOL + BOUT, SOL + BOUT + 34, "La semelle, sous les orteils.")
    P(b + "_tete", "Tête de lapin", rose, *TISSU).tendue("z", [(-4, coins(-180, -60, 180, 240, 75)), (75, coins(-200, -60, 200, 255, 85)), (160, coins(-150, -40, 150, 190, 70)), (185, coins(-85, 0, 85, 140, 45))], "La tête du lapin.")
    P(b + "_museau", "Museau", clair, *TISSU).face(coins(-92, 0, 92, 92, 30), 215, 285, "Le museau.")
    P(b + "_nez", "Nez", "#e0527a", *TISSU).face([(-34, 92), (0, 48), (34, 92)], 275, 304, "Le nez.")
    y = P(b + "_yeux", "Yeux", NOIR)
    d = P(b + "_dents", "Dents", "#ffffff")
    o = P(b + "_oreilles", "Oreilles", rose, *TISSU)
    i = P(b + "_dedans", "Dedans des oreilles", "#ff7da6", *TISSU)
    for s in (1, -1):
        y.face(rond(27, 8, s * 122, 105), 215, 262, "Un œil.")
        d.boite(s * 3, 250, -18, s * 34, 288, 14, "Une dent.")
        a = [(s * 45, 165), (s * 125, 150), (s * 165, 330), (s * 130, 430), (s * 80, 400), (s * 45, 290)]
        o.face(a, 55, 100, "Une oreille.")
        i.face([(s * 68, 190), (s * 112, 185), (s * 140, 325), (s * 124, 392), (s * 92, 375), (s * 68, 285)], 98, 110, "Son dedans.")


def palmes():
    vert, sombre = "#23b89a", "#167a72"
    p, b = "palmes_pied", "palmes_bout"
    P(p + "_chausson", "Chausson de palme", vert, *GOMME).tendue("z", [(SOL, coins(-158, -150, 158, 175, 50)), (-20, coins(-165, -155, 165, 170, 55)), (45, coins(-135, -100, 135, 165, 50))], "Le chausson en caoutchouc.")
    s_ = P(p + "_sangle", "Sangle", NOIR, *TISSU)
    s_.plat(coins(-150, -172, 150, 90, 50), 45, 92, "La sangle du talon.")
    k = P(p + "_boucles", "Boucles", JAUNE)
    for s in (1, -1):
        k.boite(s * 140, -40, 36, s * 172, 50, 102, "Une boucle.")
    P(b + "_dessus", "Dessus du chausson", vert, *GOMME).tendue("y", [(-50, coins(-170, -34, 170, 112, 50)), (90, coins(-172, -34, 172, 62, 40)), (200, coins(-150, -34, 150, 16, 20))], "Le dessus du pied.")
    v = P(b + "_voile", "Voile", "#35d6b2", *GOMME)
    v.plat([(-165, 60), (165, 60), (225, 300), (330, 640), (285, 690), (165, 610), (110, 620), (0, 745), (-110, 620), (-165, 610), (-285, 690), (-330, 640), (-225, 300)], 6, 30, "La voile, coupée comme une patte de canard.")
    n = P(b + "_nervures", "Nervures", JAUNE, *GOMME)
    n.plat([(-20, 150), (20, 150), (24, 690), (0, 725), (-24, 690)], 0, 56, "La nervure du milieu.")
    r = P(b + "_rails", "Longerons", sombre, *GOMME)
    for s in (1, -1):
        r.plat([(s * 128, 80), (s * 172, 60), (s * 236, 300), (s * 338, 640), (s * 296, 685), (s * 196, 330)], -4, 64, "Un longeron.")


def bottes():
    p, b = "bottes_pied", "bottes_bout"
    semelle, cuir = "#34303f", "#f5a81c"
    q = P(p + "_semelle", "Semelle", semelle, *GOMME)
    q.plat(coins(-178, -190, 178, 165, 45), SOL, SOL + 48, "La semelle.")
    P(p + "_cuir", "Botte", cuir).tendue("z", [(SOL + 46, coins(-168, -178, 168, 175, 50)), (20, coins(-168, -170, 168, 165, 50)), (150, coins(-160, -165, 160, 140, 50))], "Le cuir jaune.")
    P(p + "_col", "Col matelassé", "#7a3b22", *TISSU).tendue("z", [(128, coins(-172, -178, 172, 152, 55)), (160, coins(-186, -192, 186, 166, 60)), (192, coins(-170, -176, 170, 150, 55))], "Le col matelassé.")
    P(p + "_contrefort", "Contrefort", semelle, *GOMME).tendue("z", [(SOL + 46, coins(-176, -196, 176, -60, 50)), (10, coins(-174, -186, 174, -80, 45))], "Le contrefort du talon.")
    l = P(p + "_lacets", "Lacets", ROUGE, *TISSU)
    for k, z in enumerate((42, 84)):
        l.boite(-95, 120, z, 95, 172 - 8 * k, z + 20, "Un rang de lacets.")
    P(p + "_tirant", "Tirant", ROUGE, *TISSU).boite(-30, -205, 120, 30, -172, 235, "Le tirant, pour les enfiler.")
    P(b + "_semelle", "Semelle du bout", semelle, *GOMME).plat(coins(-185, -45, 185, 265, 70), SOL + BOUT, SOL + BOUT + 48, "La semelle du bout.")
    c = P(b + "_coque", "Coque en acier", ACIER)
    c.tendue("z", [(10, coins(-190, 60, 190, 275, 80)), (95, coins(-182, 60, 182, 255, 78)), (150, coins(-120, 60, 120, 185, 55))], "La coque en acier, à l'épreuve du monde entier.")
    P(b + "_cou", "Cou-de-pied", cuir).tendue("z", [(10, coins(-172, -50, 172, 110, 40)), (110, coins(-166, -50, 166, 100, 40)), (165, coins(-120, -40, 120, 80, 35))], "Le cuir du dessus.")
    d = P(b + "_bandes", "Bandes de chantier", NOIR, *TISSU)
    for x in (-125, -25, 75):
        d.face([(x, 14), (x + 45, 14), (x + 75, 62), (x + 30, 62)], 255, 279, "Une bande de chantier.")
    r = P(b + "_rivets", "Rivets", "#59607a")
    for s in (1, -1):
        r.cote(rond(20, 6, 100, 60), s * 175, s * 200, "Un rivet.")


casserole(); cone(); cuve(); chaussons(); palmes(); bottes()
places = {"casserole": (-1700, 0, 0), "cone": (0, 0, 0), "cuve": (1100, 0, 0)}
for k, o in enumerate(("chaussons", "palmes", "bottes")):  # Le bout devant son pied, comme sur le héros.
    places[o + "_pied"] = (1100 * k - 1100, 1000, 96)
    places[o + "_bout"] = (1100 * k - 1100, 1132, 96 - BOUT)
ecrit(sys.argv[1], "Équipement d'Ibrek", PIECES, places)
