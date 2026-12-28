"""Dessine les chatons, Chouquette et leur ombrelle, en fichiers à ouvrir dans 3D Builds.

    python3 outils/dessin_chats.py DOSSIER
    python3 outils/modele_arbres.py chats.json modeles/chats.glb      # après l'export « built »

Un seul chaton, assis, en morceaux dessinés chacun autour de son articulation : chaton.gd les anime. Il
change aussi la robe, en remplaçant les quatre couleurs ci-dessous. Chouquette est le même chaton, plus les
pièces « chouquette » : un collier, un grelot et des grains de sucre.
"""
import math, sys
from partdown import Piece, coins, ecrit, rond

PIECES = []
POIL, RAYURE, CLAIR, IRIS = "#f2984a", "#c4622a", "#fff2cc", "#5fe08a"  # À garder identiques dans chaton.gd.
NOIR, ROSE, BLANC, ROUGE, OR = "#1f1c2a", "#ff8fae", "#ffffff", "#e8383d", "#ffc92e"
PELUCHE = ('"Nylon" (density: 1150 kg/m3)', "cut")
# Les articulations, comme dans chaton.gd : (x, avant, haut).
OS = {"corps": (0, 0, 0), "tete": (0, 20, 490), "paupieres": (0, 20, 490), "patteg": (-100, 140, 330), "patted": (100, 140, 330),
      "piedg": (-190, 60, 70), "piedd": (190, 60, 70), "queue": (0, -240, 80), "bout": (0, -420, 100)}


def P(nom, titre, coul, *m):
    PIECES.append(Piece(nom, titre, coul, *(m or PELUCHE)))
    return PIECES[-1]


def corps():
    m = "chat_corps"
    P(m + "_poil", "Corps", POIL).tendue("z", [(0, coins(-205, -240, 205, 140, 70)), (110, coins(-250, -290, 250, 165, 90)), (260, coins(-225, -230, 225, 160, 80)),
                                              (430, coins(-155, -120, 155, 145, 55)), (510, coins(-115, -85, 115, 115, 40))], "Un chaton assis, tout en rondeurs.")
    P(m + "_ventre", "Plastron", CLAIR).tendue("z", [(110, coins(-120, 60, 120, 178, 40)), (300, coins(-135, 60, 135, 182, 45)), (470, coins(-95, 40, 95, 158, 35))], "Le plastron clair.")
    r = P(m + "_rayures", "Rayures du dos", RAYURE)
    for z0, z1, a, b in ((165, 215, (252, -281, 90), (243, -264, 86)), (285, 330, (220, -220, 78), (201, -191, 71)), (395, 432, (174, -148, 62), (160, -126, 56))):
        r.tendue("z", [(z0, coins(-a[0], a[1], a[0], 10, a[2])), (z1, coins(-b[0], b[1], b[0], 10, b[2]))], "Une rayure.")


def tete():
    m = "chat_tete"
    P(m + "_poil", "Tête", POIL).tendue("z", [(-5, coins(-165, -130, 165, 185, 70)), (85, coins(-250, -175, 250, 232, 95)), (215, coins(-262, -180, 262, 232, 100)),
                                             (320, coins(-205, -135, 205, 170, 80)), (365, coins(-120, -80, 120, 100, 45))], "Une tête bien trop grosse : c'est un chaton.")
    P(m + "_museau", "Museau", CLAIR).tendue("y", [(200, coins(-105, 25, 105, 135, 38)), (288, coins(-72, 42, 72, 122, 30))], "Le museau.")
    P(m + "_nez", "Nez", ROSE).face([(-32, 126), (0, 88), (32, 126)], 260, 304, "La truffe.")
    b = P(m + "_bouche", "Bouche", NOIR)
    b.face([(-5, 95), (-5, 70), (5, 70), (5, 95)], 270, 296, "Le trait sous la truffe.")
    for s in (1, -1):
        b.face([(0, 74), (s * 14, 58), (s * 32, 58), (s * 50, 76), (s * 43, 83), (s * 29, 68), (s * 17, 68), (s * 5, 82)], 270, 296, "La moitié d'un sourire.")
    i, p, l = P(m + "_iris", "Yeux", IRIS), P(m + "_pupilles", "Pupilles", NOIR), P(m + "_reflets", "Reflets", BLANC)
    o, d = P(m + "_oreilles", "Oreilles", POIL), P(m + "_dedans", "Dedans des oreilles", ROSE)
    k = P(m + "_moustaches", "Moustaches", CLAIR)
    r = P(m + "_rayures", "Rayures de la tête", RAYURE)
    r.cote([(20, 340), (60, 380), (110, 378), (182, 328), (240, 238), (225, 230), (150, 310)], -20, 20, "La rayure du milieu.")
    for s in (1, -1):
        i.face(rond(72, 10, s * 122, 178), 205, 245, "Un œil immense.")
        p.face([(s * 122 + 44 * math.cos(a * math.pi / 5), 178 + 58 * math.sin(a * math.pi / 5)) for a in range(10)], 235, 252, "Une pupille pleine d'espoir.")
        l.face(rond(19, 6, s * 122 + 18, 206), 245, 258, "Un reflet.")
        x0, x1 = sorted((s * 72, s * 250))
        y0, y1 = sorted((s * 178, s * 232))
        o.tendue("z", [(270, coins(x0, -75, x1, 45, 30)), (475, coins(y0, -48, y1, -8, 12))], "Une oreille.")
        x0, x1 = sorted((s * 118, s * 222))
        y0, y1 = sorted((s * 188, s * 222))
        d.tendue("z", [(320, coins(x0, 0, x1, 47, 10)), (452, coins(y0, -30, y1, 4, 8))], "Son dedans.")
        r.cote([(60, 340), (90, 368), (120, 352), (178, 312), (170, 300), (110, 320)], s * 62, s * 96, "Une rayure du front.")
        for z, dz in ((92, 26), (62, -20)):
            u, v = sorted((s * 80, s * 330))
            c = [(u, z + (dz if u < v and s < 0 else 0)), (v, z + (dz if s > 0 else 0))]
            k.face([(c[0][0], c[0][1] - 6), (c[1][0], c[1][1] - 6), (c[1][0], c[1][1] + 6), (c[0][0], c[0][1] + 6)], 222, 234, "Une moustache.")
    q, t = P("chat_paupieres_poil", "Paupières", POIL), P("chat_paupieres_cils", "Yeux fermés", NOIR)
    for s in (1, -1):
        q.face(rond(76, 10, s * 122, 178), 225, 266, "Une paupière.")
        a = [(math.pi * (0.15 + 0.7 * j / 4)) for j in range(5)]
        t.face([(s * 122 + 58 * math.cos(x), 150 + 46 * math.sin(x)) for x in a] + [(s * 122 + 42 * math.cos(x), 144 + 32 * math.sin(x)) for x in reversed(a)], 260, 276, "Un œil fermé, ravi.")


def pattes():
    for c in "gd":
        m = "chat_patte" + c
        P(m + "_poil", "Patte avant", POIL).tendue("z", [(-265, coins(-52, -46, 52, 52, 20)), (0, coins(-62, -58, 62, 48, 24)), (45, coins(-40, -40, 40, 30, 16))], "Une patte.")
        P(m + "_chaussette", "Chaussette", CLAIR).tendue("z", [(-328, coins(-68, -56, 68, 92, 28)), (-285, coins(-72, -58, 72, 94, 30)), (-245, coins(-58, -52, 58, 60, 22))], "Sa chaussette.")
        d = P(m + "_doigts", "Doigts", RAYURE)
        for x in (-24, 24):
            d.boite(x - 5, 70, -322, x + 5, 99, -285, "Entre deux doigts.")
        m = "chat_pied" + c
        P(m + "_poil", "Patte arrière", POIL).tendue("z", [(-68, coins(-72, -110, 72, 90, 34)), (0, coins(-82, -120, 82, 100, 38)), (70, coins(-62, -100, 62, 60, 30))], "La cuisse repliée.")
        P(m + "_chaussette", "Chaussette arrière", CLAIR).tendue("z", [(-70, coins(-70, 50, 70, 178, 30)), (-25, coins(-74, 50, 74, 182, 32)), (22, coins(-56, 50, 56, 135, 24))], "Le bout du pied.")


def queue():
    P("chat_queue_poil", "Queue", POIL).tendue("y", [(-190, rond(56, 8, 0, 22)), (30, rond(62, 8, 0, 0))], "Le départ de la queue.")
    P("chat_queue_rayure", "Anneau de la queue", RAYURE).face(rond(66, 8, 0, 11), -120, -75, "Un anneau.")
    P("chat_bout_poil", "Queue relevée", POIL).tendue("z", [(-52, rond(48, 8, 0, 12)), (10, rond(64, 8, 0, -8)), (190, rond(60, 8, 0, -50))], "Elle remonte.")
    P("chat_bout_rayure", "Anneau du haut", RAYURE).tendue("z", [(85, rond(69, 8, 0, -26)), (130, rond(68, 8, 0, -36))], "Un anneau.")
    P("chat_bout_pointe", "Pointe", CLAIR).tendue("z", [(185, rond(60, 8, 0, -50)), (250, rond(52, 8, 0, -50)), (320, rond(16, 8, 0, -30))], "La pointe claire.")


def chouquette():
    m = "chouquette_corps"
    P(m + "_collier", "Collier", ROUGE).tendue("z", [(452, coins(-160, -124, 160, 170, 56)), (498, coins(-142, -108, 142, 152, 50))], "Le collier.")
    P(m + "_grelot", "Grelot", OR, '"C360 brass"', "machine").tendue("y", [(150, rond(34, 8, 0, 432)), (185, rond(54, 8, 0, 432)), (215, rond(50, 8, 0, 432)), (238, rond(24, 8, 0, 432))], "Le grelot.")
    P(m + "_fente", "Fente du grelot", NOIR).boite(-34, 215, 414, 34, 240, 424, "Sa fente.")
    s = P(m + "_sucre", "Grains de sucre", BLANC)
    for x, y, z in ((-110, -214, 250), (30, -230, 262), (130, -190, 270), (-50, -165, 365), (75, -150, 372)):
        s.boite(x - 24, y - 26, z - 22, x + 24, y + 22, z + 22, "Un grain de sucre.")
    s = P("chouquette_tete_sucre", "Grains de sucre", BLANC)
    for x, y, z, t in ((-70, -40, 368, 28), (52, 30, 370, 30), (75, -85, 345, 25), (-125, 35, 348, 25), (-35, 85, 360, 24), (-20, -110, 345, 26), (140, -10, 345, 24)):
        s.boite(x - t, y - t, z - t, x + t, y + t, z + t * 0.8, "Un grain de sucre, comme sur les vraies.")


def ombrelle():
    m = "chat_ombrelle"
    vieux, creme = "#f0567e", "#fff2cc"
    e = [(560, 640), (400, 790), (60, 880)]
    P(m + "_toile", "Toile", vieux).tendue("z", [(z, rond(r, 8)) for r, z in e], "La toile, à huit pans.")
    q = P(m + "_pans", "Pans clairs", creme)
    for k in range(0, 8, 2):
        q.tendue("z", [(z + 3, [(0, 0)] + [rond(r + 7, 8)[j] for j in (k, k + 1)]) for r, z in e], "Un pan clair.")
    P(m + "_manche", "Manche", "#8a5a3a", '"Oak"', "saw then sand").plat(rond(20, 6), -60, 900, "Le manche.")
    P(m + "_pommeau", "Pommeau", OR).tendue("z", [(870, rond(46, 8)), (915, rond(52, 8)), (960, rond(18, 8))], "Le pommeau.")
    P(m + "_crosse", "Crosse", ROUGE).boite(-26, -26, -90, 26, 26, -40, "Le bas du manche.").boite(-26, -26, -120, 26, 100, -72, "La crosse.").boite(-26, 60, -100, 26, 100, -30, "Son bout relevé.")


corps(); tete(); pattes(); queue(); chouquette(); ombrelle()
places = {f"chat_{o}": p for o, p in OS.items()}
places |= {"chouquette_corps": OS["corps"], "chouquette_tete": OS["tete"], "chat_ombrelle": (1000, 0, 120)}
ecrit(sys.argv[1], "Chouquette et les chatons", PIECES, places)
