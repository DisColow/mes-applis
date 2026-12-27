"""Dessine les figurines sur socle, en fichiers à ouvrir dans 3D Builds.

    python3 outils/dessin_figurines.py DOSSIER

Visage vers -Y, Z en haut, en millimètres : neuf centimètres de haut, comme de vraies figurines.
Voir modele_figurines.py pour la suite. Les armes des employés restent dessinées par le jeu (ennemi.gd).
"""
import os, sys
P = sys.argv[1] + "/project/"
os.makedirs(P, exist_ok=True)
parts={}; asm=[]
FIN='''  frame repere = place(origin: [0, 0, 0], z: [0, 0, 1], x: [1, 0, 0])
}
'''
def oct_(w,d,c,x=0,y=0):
    a,b=w/2,d/2
    return "polygon([%s])"%", ".join("[%g mm, %g mm]"%(x+p,y+q) for p,q in [(-a+c,-b),(a-c,-b),(a,-b+c),(a,b-c),(a-c,b),(-a+c,b),(-a,b-c),(-a,-b+c)])
def rect(w,d,x=0,y=0): return "rect(%g mm, %g mm, center: [%g mm, %g mm])"%(w,d,x,y)
def poly(ps): return "polygon([%s])"%", ".join("[%g mm, %g mm]"%p for p in ps)
class Part:
    def __init__(s,fig,nom,titre,coul,mat="PLA"):
        s.n=0; s.fig=fig; s.nom=nom
        s.t='partdown 3\npart "%s" {\n  material "%s"\n  color "%s"\n  made by print\n  or made by print(process: "SLA"), material "Resin" (density: 1150 kg/m3)\n\n'%(titre,mat,coul)
        parts[fig+"_"+nom]=s
    def c(s,t): s.t+="  // %s\n"%t; return s
    def pile(s,nom,*et):
        """empile des tranches (z, forme) : prisme si deux formes égales, sinon tronc"""
        for k in range(len(et)-1):
            (z0,a),(z1,b)=et[k],et[k+1]; s.n+=1; i="%s_%d"%(nom,k+1)
            s.t+="  sketch %s_bas on xy(%g mm) { s = %s }\n"%(i,z0,a)
            if a==b: s.t+="  %s = extrude(%s_bas, %g mm)\n"%(i,i,z1-z0)
            else: s.t+="  sketch %s_haut on xy(%g mm) { s = %s }\n  %s = loft([%s_bas, %s_haut])\n"%(i,z1,b,i,i,i)
        return s
    def face(s,nom,y,e,forme):
        """plaque sur un plan de face, d'épaisseur e vers l'avant (-Y)"""
        s.t+="  sketch %s_plan on xz(%g mm) { s = %s }\n  %s = extrude(%s_plan, %g mm)\n"%(nom,-y,forme,nom,nom,e); return s
    def bras(s,nom,plan,forme,pts):
        s.t+="  sketch %s_coupe on %s { s = %s }\n  %s = sweep(%s_coupe, along: [%s], bend: 0)\n"%(nom,plan,forme,nom,nom,", ".join("[%g mm, %g mm, %g mm]"%p for p in pts)); return s
OFF={"norma":0,"mamie":70,"recrue":-70}
PEAU="#f7c89a"; ORANGE="#ff8f1f"; TENUE="#4c5cc2"; NOIR="#2a2a3a"; CREME="#fff6e0"; ROUGE="#d92638"
def d12(a): return "turn(ngon(12, across: %g mm), 15 deg)"%a
# ---- L'employé de NORMA, sans arme : il tend son formulaire.
Part("norma","socle","Socle","#3a3f5c").c("Le socle : un disque à douze pans, chanfreiné.").pile("disque",(0,d12(46)),(4,d12(46)),(6,d12(42)))
Part("norma","plaque","Plaque du socle","#ffcc33").c("La plaque de laiton, sur le pan avant.").face("plaque",-23,0.8,poly([(-5,0.8),(5,0.8),(5,3.4),(-5,3.4)]))
Part("norma","chaussures","Chaussures",NOIR).c("Deux chaussures cirées.").pile("gauche",(6,rect(9,16,6.5,-2)),(9.5,rect(8,12,6.5,0))).pile("droite",(6,rect(9,16,-6.5,-2)),(9.5,rect(8,12,-6.5,0)))
Part("norma","pantalon_s","Pantalon","#3a3f86").c("Deux jambes raides, qui se rejoignent au bassin.").pile("jambe_g",(9.5,rect(8,9,6.5)),(26,rect(11,12,6.5))).pile("jambe_d",(9.5,rect(8,9,-6.5)),(26,rect(11,12,-6.5))).pile("bassin",(26,rect(24,12)),(29,rect(25,14)))
v=Part("norma","veste_t","Veste",TENUE)
v.c("Le bas de la veste, puis les épaules, de part et d'autre du gilet.").pile("bas",(29,oct_(27,16,3)),(36,oct_(28,18,3))).pile("epaules",(55,oct_(33,18,3)),(59,oct_(16,13,3)))
v.c("Deux bras coudés : l'un en avant, l'autre tend le formulaire.").bras("bras_d","xy(56 mm)",rect(7,8,-19.8),[(-19.8,0,56),(-19.8,0,44),(-19.8,-15,44)]).bras("bras_g","xy(56 mm)",rect(7,8,19.8),[(19.8,0,56),(19.8,0,42),(19.8,-12,42)])
Part("norma","gilet","Gilet de chantier",ORANGE).c("Il s'évase, puis monte droit jusqu'aux épaules.").pile("gilet",(36,oct_(28,18,3)),(46,oct_(32.6,18,3)),(55,oct_(32.6,18,3)))
Part("norma","bandes","Bandes du gilet","#fff27a").c("Deux bandes réfléchissantes.").face("bande_g",-9,0.8,poly([(8.2,37),(11,37),(12.5,55),(9.5,55)])).face("bande_d",-9,0.8,poly([(-11,37),(-8.2,37),(-9.5,55),(-12.5,55)]))
Part("norma","chemise","Chemise",CREME).c("L'échancrure du gilet.").face("chemise",-9,0.8,poly([(0,40),(7,55),(-7,55)]))
Part("norma","cravate","Cravate",ROUGE).c("Nœud, puis pan en pointe.").face("cravate",-9.8,1,poly([(0,35),(3,39),(1.4,51),(2.6,55),(-2.6,55),(-1.4,51),(-3,39)]))
Part("norma","peau","Tête et mains",PEAU).c("Cou, mâchoire carrée, crâne.").pile("cou",(59,oct_(11,11,3)),(61,oct_(11,11,3))).pile("tete",(61,oct_(18,16,4,0,-1)),(65,oct_(25,22,5,0,-1)),(77,oct_(25,22,5,0,-1))) \
 .c("Deux oreilles.").pile("oreille_g",(67,rect(2.5,5,13.75)),(73,rect(2.5,5,13.75))).pile("oreille_d",(67,rect(2.5,5,-13.75)),(73,rect(2.5,5,-13.75))) \
 .c("Deux poings.").face("poing_d",-15,7.5,poly([(-24,40),(-16,40),(-16,48),(-24,48)])).face("poing_g",-12,7,poly([(16,38),(24,38),(24,46),(16,46)]))
Part("norma","nez","Nez","#ee9f78").c("Un bon gros nez.").pile("nez",(67.5,rect(6,5,0,-14.5)),(72,rect(3.5,3,0,-13.5)))
Part("norma","yeux","Yeux","#ffffff").face("oeil_g",-12,0.8,poly([(2.6,71),(8.6,71),(8.6,75.4),(2.6,74.2)])).face("oeil_d",-12,0.8,poly([(-2.6,71),(-2.6,74.2),(-8.6,75.4),(-8.6,71)]))
Part("norma","pupilles","Pupilles",NOIR).face("pupille_g",-12.8,0.5,poly([(3.4,71.4),(5.6,71.4),(5.6,74),(3.4,74)])).face("pupille_d",-12.8,0.5,poly([(-5.6,71.4),(-3.4,71.4),(-3.4,74),(-5.6,74)]))
Part("norma","moustache","Sourcils et moustache","#5a2f22").c("Sourcils froncés.").face("sourcil_g",-12,2,poly([(2,74.4),(9,75.8),(9,77),(2,76.6)])).face("sourcil_d",-12,2,poly([(-2,74.4),(-2,76.6),(-9,77),(-9,75.8)])) \
 .c("La moustache réglementaire.").face("moustache",-12,2.4,poly([(0,64.6),(4,63.2),(9,63.6),(7,66.4),(3,67.5),(-3,67.5),(-7,66.4),(-9,63.6),(-4,63.2)]))
Part("norma","casque","Casque de chantier",ORANGE).c("Le bord et sa visière.").pile("bord",(77,poly([(-15,-11),(-10,-21),(10,-21),(15,-11),(15,9),(11,13),(-11,13),(-15,9)])),(79,poly([(-15,-11),(-10,-21),(10,-21),(15,-11),(15,9),(11,13),(-11,13),(-15,9)]))) \
 .c("La calotte, en deux étages.").pile("calotte",(79,oct_(27,25,6,0,-0.5)),(85,oct_(25,23,6,0,-0.5)),(90,oct_(14,12,3,0,-0.5))) \
 .c("L'arête du dessus.").pile("arete",(85,rect(5,24,0,-0.5)),(91.5,rect(4,14,0,-0.5)))
Part("norma","formulaire_planchette","Planchette","#a9683a").c("La planchette tendue vers le lecteur.").face("planchette",-19,1.4,poly([(12.5,36),(27.5,36),(27.5,56),(12.5,56)]))
Part("norma","formulaire_feuille","Formulaire 12-B","#ffffff").face("feuille",-20.4,0.6,poly([(14,37.5),(26,37.5),(26,53),(14,53)]))
Part("norma","formulaire_lignes","Lignes et pince",NOIR).c("La pince, puis trois lignes que personne ne lit.").face("pince",-20.4,1.6,poly([(17,53.6),(23,53.6),(23,56.8),(17,56.8)])).face("ligne_a",-21,0.3,poly([(15.5,49),(24.5,49),(24.5,50.6),(15.5,50.6)])).face("ligne_b",-21,0.3,poly([(15.5,45),(24.5,45),(24.5,46.6),(15.5,46.6)])).face("ligne_c",-21,0.3,poly([(15.5,41),(21,41),(21,42.6),(15.5,42.6)]))
# ---- La villageoise
Part("mamie","socle","Socle","#63b34a").c("Le même socle, couleur d'herbe : ceux-là, on ne les tape pas.").pile("disque",(0,d12(46)),(4,d12(46)),(6,d12(42)))
Part("mamie","plaque","Plaque du socle","#ffcc33").face("plaque",-23,0.8,poly([(-5,0.8),(5,0.8),(5,3.4),(-5,3.4)]))
Part("mamie","chaussons","Chaussons","#f0527a").pile("gauche",(6,rect(9,20,6.5,-6)),(10,rect(8,14,6.5,-4))).pile("droit",(6,rect(9,20,-6.5,-6)),(10,rect(8,14,-6.5,-4)))
Part("mamie","robe_t","Robe","#8a4fb5").c("Une robe en cloche.").pile("robe",(10,oct_(36,30,8)),(20,oct_(31,26,7)),(34,oct_(24,18,5)))
Part("mamie","tablier","Tablier",CREME).c("Il suit la pente de la robe.").pile("tablier",(12,rect(17,1.2,0,-15.2)),(20,rect(15,1.2,0,-13.6)),(34,rect(12,1.2,0,-9.6)))
g=Part("mamie","gilet_s","Gilet en laine","#19a3a3")
g.pile("buste",(34,oct_(25,18,5)),(44,oct_(28,18,5)),(53,oct_(28,18,5))).pile("epaules",(53,oct_(28,18,5)),(57,oct_(14,12,4)))
g.c("Un bras porte le cabas, l'autre salue le héros.").bras("bras_g","xy(52 mm)",rect(6,7,17),[(17,0,52),(17,0,40),(17,-10,40)]).bras("bras_d","yz(-14 mm)",rect(7,6,0,48),[(-14,0,48),(-19.5,0,48),(-19.5,0,64)])
Part("mamie","boutons","Boutons","#ffcc33").face("b_un",-9,0.8,poly([(-1.3,37),(1.3,37),(1.3,39.6),(-1.3,39.6)])).face("b_deux",-9,0.8,poly([(-1.3,43),(1.3,43),(1.3,45.6),(-1.3,45.6)])).face("b_trois",-9,0.8,poly([(-1.3,49),(1.3,49),(1.3,51.6),(-1.3,51.6)]))
Part("mamie","peau","Tête et mains","#f9d2ae").pile("cou",(57,oct_(9,9,2)),(59,oct_(9,9,2))).pile("tete",(59,oct_(14,14,4,0,-2)),(64,oct_(24,21,6,0,-2)),(76,oct_(24,21,6,0,-2))) \
 .c("Le poing du cabas, et la main qui salue.").face("poing",-10,7,poly([(13.5,36.5),(20.5,36.5),(20.5,43.5),(13.5,43.5)])).pile("main",(64,rect(7,8,-19.5)),(72,rect(9,5,-19.5)))
Part("mamie","cheveux","Chignon","#d5d8e6").c("La frange, l'arrière et le chignon.").pile("casque",(76,oct_(27,24.5,6,0,-1)),(81,oct_(26,23,6,0,-1)),(85,oct_(14,12,4,0,0))) \
 .pile("arriere",(64,poly([(12,2.5),(13.5,2.5),(7,11.5),(-7,11.5),(-13.5,2.5),(-12,2.5),(-6,8.5),(6,8.5)])),(76,poly([(12,2.5),(13.5,2.5),(7,11.5),(-7,11.5),(-13.5,2.5),(-12,2.5),(-6,8.5),(6,8.5)]))).pile("chignon",(84,oct_(9,9,2.5,0,2)),(88,oct_(15,15,4.4,0,2)),(93,oct_(13,13,3.8,0,2)),(96,oct_(6,6,1.7,0,2)))
Part("mamie","monture","Lunettes","#e0304e").c("Deux gros verres, un pont.").face("rond_g",-12.5,1,"move(turn(ngon(8, across: 10 mm), 22.5 deg), by: [5.6 mm, 70.5 mm])").face("rond_d",-12.5,1,"move(turn(ngon(8, across: 10 mm), 22.5 deg), by: [-5.6 mm, 70.5 mm])")
Part("mamie","verres","Verres","#ffffff").face("verre_g",-13.5,0.4,"move(turn(ngon(8, across: 7.4 mm), 22.5 deg), by: [5.6 mm, 70.5 mm])").face("verre_d",-13.5,0.4,"move(turn(ngon(8, across: 7.4 mm), 22.5 deg), by: [-5.6 mm, 70.5 mm])")
Part("mamie","pupilles","Pupilles",NOIR).face("p_g",-13.9,0.4,poly([(3.6,69),(6.2,69),(6.2,72),(3.6,72)])).face("p_d",-13.9,0.4,poly([(-6.2,69),(-3.6,69),(-3.6,72),(-6.2,72)])).c("Le sourire.").face("sourire",-12.5,0.6,poly([(-3.6,64.8),(-2,64.1),(2,64.1),(3.6,64.8)]))
Part("mamie","joues","Nez et joues","#f58f86").pile("nez",(65.6,rect(4,3.4,0,-15.2)),(69.4,rect(2.4,2,0,-14.5))).face("joue_g",-12.5,0.5,poly([(5,64.2),(9,64.2),(9,65.4),(5,65.4)])).face("joue_d",-12.5,0.5,poly([(-9,64.2),(-5,64.2),(-5,65.4),(-9,65.4)]))
Part("mamie","cabas","Cabas","#d9512c").c("Le cabas et son anse, sous le poing.").pile("sac",(17,rect(12,9,17.5,-18.2)),(31,rect(15,11,17.5,-18.2))).pile("anse",(31,rect(5,2,17,-14)),(36.5,rect(5,2,17,-14)))
Part("mamie","baguette","Baguette de pain","#e6a24a").c("Une baguette bien cuite, qui dépasse.").pile("pain",(31,oct_(5,4.6,1.4,13.7,-20.5)),(50,oct_(5,4.6,1.4,13.7,-20.5)),(53,oct_(2.4,2.2,0.7,13.7,-20.5)))
Part("mamie","poireau","Poireau","#4f9e3a").pile("feuilles",(31,rect(3.4,3.4,21.3,-20.5)),(44,rect(6,5,21.8,-20.5)))
# ---- La recrue : même famille, réduite à l'essentiel, pour en aligner 2 400.
Part("recrue","socle","Socle léger","#3a3f5c").c("Huit pans seulement.").pile("disque",(0,oct_(42,42,12.3)),(5,oct_(38,38,11.1)))
Part("recrue","pantalon","Pantalon","#3a3f86").pile("jambes",(5,rect(18,12)),(28,rect(24,15)))
Part("recrue","veste","Veste",TENUE).pile("buste",(28,rect(26,17)),(56,rect(36,17)))
Part("recrue","cravate","Cravate",ROUGE).face("cravate",-8.5,1,poly([(0,33),(4,39),(2,56),(-2,56),(-4,39)]))
Part("recrue","tete","Tête",PEAU).pile("tete",(56,rect(18,18,0,-1)),(76,rect(24,22,0,-1)))
Part("recrue","lunettes","Lunettes noires",NOIR).face("lunettes",-12,1,poly([(-9.5,70),(9.5,70),(10,74.5),(-10,74.5)]))
Part("recrue","moustache","Moustache","#5a2f22").face("moustache",-12,1.6,poly([(-8,62),(8,62),(4,66),(-4,66)]))
Part("recrue","casque","Casque",ORANGE).pile("bord",(76,rect(30,32,0,-4)),(79,rect(30,32,0,-4))).pile("calotte",(79,rect(27,25,0,-0.5)),(90,rect(17,15,0,-0.5)))
for f in os.listdir(P):
    if f.endswith('.part.txt'): os.remove(P+f)
for k,p in parts.items(): open(P+k+'.part.txt','w').write(p.t+FIN)
a='partdown 3\nassembly "Figurines" {\n'
for k in parts: a+='  use %s = part("%s.part")\n'%(k,k)
for f,x in OFF.items(): a+='  frame place_%s = place(origin: [%g mm, 0, 0], z: [0, 0, 1], x: [1, 0, 0])\n'%(f,x)
for k,p in parts.items(): a+='  joint pose_%s = fixed(place_%s, %s.repere, same_way: true)\n'%(k,p.fig,k)
open(P+'main.asm.txt','w').write(a+'}\n')
