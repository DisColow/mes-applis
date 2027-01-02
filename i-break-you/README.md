# I break you

**Android** · jeu d'action et de destruction dessiné comme une bande dessinée (prototype)

Il a le front bas, le cœur immense et une seule compétence : casser. La société NORMA recouvre le
monde de bâtiments tristes et d'antennes. Il va donc sauver le monde de la seule façon qu'il connaît.

[Télécharger IBreakYou.apk](https://github.com/DisColow/mes-applis/releases?q=i-break-you&expanded=true)
(la version la plus récente est en haut, le fichier est dans « Assets »).

| Menu | Début, avec le maillet de pépé |
|---|---|
| ![Menu](docs/menu.png) | ![Début](docs/debut.png) |
| **L'enclume sur un poteau** | **La camionnette sur un lampadaire** |
| ![Enclume](docs/enclume.png) | ![Camionnette](docs/camionnette.png) |
| **Une tour s'effondre** | **La fin : les poings** |
| ![Effondrement](docs/effondrement.png) | ![Cataclysme](docs/cataclysme.png) |
| **Le Tamanorme** | **La planche volante** |
| ![Le Tamanorme](docs/machine.png) | ![La planche sur la route](docs/planche-route.png) |
| **Le sol s'arrache** | **La tranchée reste** |
| ![Sol arraché](docs/sol-arrache.png) | ![Tranchée](docs/tranchee.png) |
| **Tout en bras** | **Tout en torse** |
| ![Bras](docs/fiche-bras.png) | ![Torse](docs/fiche-torse.png) |
| **L'armée de NORMA** | **Un seul coup** |
| ![Armée](docs/armee.png) | ![Coup](docs/armee-coup.png) |
| **Interdit de casser** | **Entrée du village** |
| ![Interdiction](docs/panneau-1.png) | ![Agglomération](docs/panneau-2.png) |
| **Morneville, la ville grise** | **Un pilier repeint** |
| ![Morneville](docs/ville.png) | ![Pilier repeint](docs/ville-peinture.png) |
| **La planche sur le lac** | **Ibrek plonge** |
| ![La planche sur le lac](docs/eau-planche.png) | ![Sous l'eau](docs/eau-plongee.png) |
| **Pause** | **Réglages** |
| ![Pause](docs/pause.png) | ![Réglages](docs/reglages.png) |

## Installer

1. Ouvrir le lien ci-dessus sur le téléphone et télécharger `IBreakYou.apk`.
2. Ouvrir le fichier et accepter l'installation depuis cette source si Android le demande.

Il faut un téléphone 64 bits (ARM) sous Android 7 ou plus. Aucun compte, et le jeu ne va jamais sur internet.
Deux autorisations, données d'office : la vibration, et le réseau, qui sert seulement à recevoir une carte du PC (« Ma carte »).

Pour l'éditeur de monde, sur PC Windows : voir plus bas.

## Jouer

- **Manche à gauche** : se déplacer. Il apparaît là où le pouce se pose.
- **Glisser à droite** : tourner la caméra.
- **CASSER** : un appui donne un coup ; un appui long le charge (plus large, plus fort).
- **Glisser de côté sur CASSER** : coup horizontal, qui fauche la base des bâtiments (voir « Faucher »). Un appui long le charge aussi.
- **SAUT** : sauter. En l'air, selon les compétences apprises : sauter encore, ou garder appuyé pour planer. Appuyer sur CASSER en l'air pour s'écraser au sol.
- **ROULADE** : esquiver dans la direction du manche (voir plus bas). Le bouton compte les secondes avant la suivante.
- **SPRINT** : courir 75 % plus vite. En vol, il devient **TURBO** : près de 400 km/h. Un appui l'enclenche, un autre le coupe ; il se coupe
  aussi après une seconde à l'arrêt. Préparer un coup chargé fait ralentir.
  Courir ne casse rien. En sprint, une **aura** apparaît devant lui : tant qu'elle est là, il emporte caisses, clôtures et lampadaires.

- **Médaillon du niveau**, en haut à gauche : la fiche du héros (muscles, tenue, compétences).
- **Nom de l'arme**, juste en dessous : l'écran d'équipement.
- **PLANCHE**, à droite sous la pause : monter sur la planche volante, partout et à tout moment, même en chute ou en vol. **RANGER** pour en descendre.

| Le sprint et son aura | L'aura dorée, qui perce les murs | Le turbo |
|---|---|---|
| ![Sprint](docs/sprint.png) | ![Aura dorée](docs/aura-doree.png) | ![Turbo](docs/turbo.png) |

- **L'étiquette en haut au milieu** : ton objectif. La toucher ouvre le **carnet de quêtes**. Une pastille rouge compte les quêtes que tu n'as pas encore vues.
- **PARLER** : apparaît à côté des gens qui ont un point d'exclamation doré au-dessus de la tête.

## L'éditeur de monde (PC Windows)

`EditeurIBreakYou.exe`, dans la même release que l'APK. Un seul fichier, rien à installer. Windows peut afficher « Windows a protégé votre
ordinateur », car le programme n'est pas signé : « Informations complémentaires », puis « Exécuter quand même ».

Il ouvre le vrai monde du jeu, vu d'en haut.

| La carte | Une maison ajoutée |
|---|---|
| ![Éditeur](docs/editeur.png) | ![Maison](docs/editeur-maison.png) |
| **Les bâtiments à poser** | **Les objets** |
| ![Bâtiments](docs/editeur-batiments.png) | ![Objets](docs/editeur-objets.png) |
| **Neuf tiroirs d'objets, et une recherche** | **Une forêt en un coup de pinceau** |
| ![À casser](docs/editeur-casser.png) | ![Forêt](docs/editeur-foret.png) |
| **Le sélecteur de carte** | **Une zone neuve, « Les Dunes »** |
| ![Choisir la carte](docs/editeur-zones.png) | ![Dans une zone](docs/editeur-dans-une-zone.png) |
| **Choisir où mène un portail** | **Le même, dans le jeu** |
| ![Régler un portail](docs/editeur-portail.png) | ![Le portail dans le jeu](docs/portail.png) |
| **Le chargement** | **L'arrivée dans la zone** |
| ![Chargement](docs/portail-chargement.png) | ![Arrivée](docs/portail-arrivee.png) |
| **Une nouvelle zone** | |
| ![Nouvelle zone](docs/editeur-zone-neuve.png) | |
| **Le relief** | **Peindre le sol** |
| ![Relief](docs/editeur-relief.png) | ![Peindre](docs/editeur-peindre.png) |
| **Un lac et ses réglages** | **Une rivière dessinée à la souris** |
| ![Régler un lac](docs/editeur-lac.png) | ![Dessiner une rivière](docs/editeur-riviere.png) |
| **Envoyer au téléphone** | **« Ma carte », sur le téléphone** |
| ![Envoi](docs/editeur-envoi.png) | ![Ma carte](docs/carte-telephone.png) |

- **Choisir** : cliquer pour prendre, tirer pour déplacer, R pour tourner, Ctrl+D pour copier, Suppr pour enlever. Tirer dans le vide prend plusieurs choses.
- **Bâtiments, Objets, Ennemis** : choisir une vignette, puis cliquer sur la carte. Un cadre rouge dit que la place est prise.
- **Eau** : « Lac », puis cliquer pour le poser ; « Rivière », puis dessiner son chemin bouton appuyé ; « Cascade », puis cliquer, et R pour la tourner. Cliquer dans l'eau la reprend : taille, profondeur et niveau se
  règlent à droite, dans la Vallée des cascades aussi. Le lit se creuse tout seul : le pinceau de relief n'y change rien.
- **Relief, Peindre, Forêt** : des pinceaux. Ctrl + molette change leur taille.
- **Collines !**, dans Relief : un clic fabrique des collines dans le rond du pinceau, creusées par la pluie. Chaque clic donne une autre forme ; Ctrl+Z si elle ne plaît pas, puis on retouche avec les autres pinceaux.
- **Essayer ici (F5)** : une vraie partie sur cette carte, là où l'on regarde. F5 encore pour revenir.
- **Vue** : molette pour approcher, clic droit tenu pour tourner, ZQSD ou molette tenue pour avancer, ou un clic sur la petite carte.

Tout s'enregistre tout seul dans `Documents/I break you/monde.json`, et les versions d'avant sont gardées à côté, dans `anciennes`.

**Sur le téléphone** : l'éditeur affiche « Envoyer au téléphone », le jeu « Ma carte » puis « Recevoir du PC ». Les deux doivent être sur le même Wi-Fi.
Sans Wi-Fi, copier `monde.json` sur le téléphone et choisir « Ouvrir un fichier ». « Remettre la carte du jeu » revient en arrière.

**Ce qui ne bouge pas** : les grands barrages, les camps de NORMA, le chantier, les étals, les passages barrés et le mont Bobo, liés à l'histoire. Les antennes, le
siège, les baraques et les agences de NORMA se déplacent, mais ne s'enlèvent pas. Morneville et le début de l'histoire ne s'éditent pas.
Une partie commencée sur une autre carte ne reprend que le héros et sa progression, pas les dégâts.

**Le monde officiel du jeu** : Po le dessine dans l'éditeur, puis « Donner à Claude » dit comment remettre `monde.json`. Il va dans `cartes/monde.json`, et la
mise à jour suivante l'apporte à tout le monde. Avant de publier, rejouer l'histoire dessus : `godot --headless --path . --fixed-fps 60 -- mission monde-officiel`
(aussi `parcours` et `livraisons`). Une carte reçue avant sur le téléphone laisse la place au monde officiel s'il est plus récent.

**Les décors en carton** : « Objets », tiroir « Limites ». Montagne, collines, sapins, immeubles ou paroi nue : un clic en pose un, tirer la souris en aligne
autant qu'il faut. Longueur (6 à 60 m), hauteur (3 à 40 m) et peinture se règlent dans la fiche. Rien ne les casse et rien ne les traverse. Dans le code :
`scripts/decoupe.gd`, qui dessine aussi le décor autour des cartes. Dans l'éditeur, le côté du décor qui cacherait la carte s'efface. Essais : `decoupes`, `captures-decoupes`.

| La grande carte dans son carton | Les décors à poser |
|---|---|
| ![Carton](docs/editeur-carton-loin.png) | ![Décors](docs/editeur-decoupes.png) |
| **Régler une montagne** | **Une zone « désert »** |
| ![Réglages](docs/editeur-decoupe-reglee.png) | ![Désert](docs/editeur-zone-desert.png) |
| **Le même désert, en jeu** | **Une zone « ville », en jeu** |
| ![Désert en jeu](docs/zone-desert-carton.png) | ![Ville en jeu](docs/zone-ville-carton.png) |

**Les zones** : le bouton en haut à gauche choisit la carte à modifier. La grande carte (hameau, plaine, village, ville), Chutt, la Vallée des cascades, et jusqu'à vingt-quatre
zones créées dans l'éditeur, de 116 mètres sur 326. On passe de l'une à l'autre par un portail (« Objets », tiroir « Passages »), derrière un court chargement :
une seule zone est en mémoire à la fois. Le héros garde son niveau, ses pièces et son équipement, et chaque zone reste comme on l'a laissée, sauvegarde comprise.
Un portail ne marche pas pendant une mission. Dans Chutt, le clocher, l'Oreille et sa butte restent à leur place, et les maisons se déplacent sans pouvoir être
supprimées. Morneville et le début de l'histoire ne se modifient pas encore.
Dans le code : `scripts/mondes.gd` (la liste des cartes), `scripts/zone_libre.gd`, `scripts/sol_zone.gd`, `scripts/portail.gd`, `Monde.debarque` (l'arrivée).
Dans le fichier, les zones sont dans `zones`, à côté des retouches de la grande carte.

Dans le code : `scripts/carte.gd` (les retouches, et leur fichier), `scripts/editeur.gd` et `scripts/editeur_vue.gd` (l'éditeur et son écran), `scripts/partage.gd`
(l'envoi par Wi-Fi). L'éditeur est le même projet, exporté avec l'option `editeur` ; pour l'ouvrir depuis Godot : `godot --path . -- ouvre-editeur`.
Les objets de la palette sont dans `scripts/bazar.gd` : une ligne dans `FICHES`, un dessin dans `dessine()`, une place dans `TIROIRS`.
Essais : `editeur`, `mondes` (créer une zone, la relier, y voyager, y reprendre), `captures-editeur`, `captures-mondes`, `planche-bazar` (tous les objets du bazar côte à côte).

## Le monde dans un carton

La mapmonde tient dans un carton ouvert, posé sur une table, dans un sous-sol. Le réglage **Dans un carton** ramène les montagnes et le ciel d'avant ;
rien d'autre ne change de place. Les zones créées dans l'éditeur ont chacune leur carton, avec un décor assorti à leur sol. Morneville, Chutt, les défis et le
début de l'histoire gardent leur ciel.

| Au départ | Au pied d'une paroi |
|---|---|
| ![Départ](docs/carton-depart.png) | ![Paroi](docs/carton-paroi.png) |
| **La plaine** | **Vu d'en haut** |
| ![Plaine](docs/carton-est.png) | ![Vol](docs/carton-vol.png) |
| **L'ampoule** | **Le réglage** |
| ![Ampoule](docs/carton-ampoule.png) | ![Réglages](docs/reglages.png) |

Dans le code : `scripts/carton.gd` (parois, rabats, table, sous-sol, découpes), `ombrages/carton.gdshader` (le décor lointain, dessiné par couches juste avant la
limite de vue, donc sans regarder plus loin), `images/carton/planche.png`, peinte par `outils/dessin_carton.py`. Dans le carton, `Plaine` n'a plus sa crête de
bord. Essais : `carton`, `captures-carton` ; `sans-carton` ajouté après un mode le rejoue dans le monde aux montagnes.

## Le hameau du départ

Le premier village est en terrasses : le bas du village au niveau du sol, une place ronde à 6 m et un moulin à 14 m.
On le voit de partout, il dit où l'on est.

| L'arrivée | Vu d'en haut |
|---|---|
| ![L'arrivée au hameau](docs/village-depart.png) | ![Le hameau vu d'en haut](docs/village-ciel.png) |
| **Le ravin et la règle** | **Le moulin aux cartes à jouer** |
| ![Le ravin](docs/village-ravin.png) | ![Le moulin](docs/village-moulin.png) |

![La passerelle entre le moulin et la boîte d'allumettes](docs/village-passerelle.png)

- **Deux ponts qui cassent.** La règle d'écolier tient deux gros coups. La passerelle de bâtons de glace, plus fragile,
  tombe aussi avec la boîte d'allumettes qui la porte. Sans pont, on traverse le ravin à pied.
- **Deux montées vers le moulin** : l'escalier de livres, depuis la place, et un chemin en lacet assez doux pour la planche.
- **Sept maisons en objets de la cave**, dans `scripts/cave.gd` : théière, boîte d'allumettes, boîte à œufs, brique de lait,
  livre ouvert, godasse et moulin en boîte à biscuits. Elles se posent aussi dans l'éditeur, rubrique « Maisons ».
- **La vie** : linge et fanions au vent, poules qui détalent, cerisiers. Le gris mauve est réservé à NORMA.

### La ferme de Gaston

| La grange et les silos | Le pré | Le champ de maïs |
|---|---|---|
| ![La ferme](docs/region-ferme.png) | ![Le pré](docs/region-pre.png) | ![Le maïs](docs/region-mais.png) |

Au sud du village, là où la partie commence : une grange, deux silos, un pré clôturé avec sept vaches et une baignoire pour abreuvoir, et 45 m sur 50 de maïs. Il se couche sur le passage d'Ibrek, et saute en pop-corn sous les coups. De loin, chaque carré du champ devient de simples rangs dentelés. Tout est dans `scripts/ferme.gd`.

**On touche les bords.** Autour du village, tout le fond du carton est du vrai sol (`scripts/pourtour.gd`), jusqu'aux parois. Quelques montagnes en carton y tiennent debout, et l'on passe derrière. Plus de limite invisible : seuls arrêtent le carton, et la clôture de NORMA tant que le pont est fermé.

Ce qui est loin est simplifié (`scripts/finesse.gd`) : au-delà de 90 m, les bâtiments perdent leurs joints, et au-delà de 110 m tout perd son trait d'encre, qui s'efface en douceur. Les petits objets lointains ne sont plus dessinés, et les petits décors d'une maison intacte ne font qu'un seul dessin jusqu'au premier coup. Mesuré pour la 0.81, au point de départ d'alors, le téléphone recevait 1 226 ordres de dessin au lieu de 2 017, et 804 000 triangles au lieu de 1 389 000 (hors ombres). L'éditeur, lui, montre toujours tout.

Godot écarte tout seul ce qui est hors du champ de la caméra, mais objet par objet : un morceau qui couvre toute la carte part en entier dès qu'un bout dépasse. Les choses posées par centaines sont donc découpées (un lot par champ, l'herbe en carrés). `mesure-champ` compte ce qui est envoyé au dessin et ce qui est vraiment devant la caméra.

**En mouvement**, l'herbe se sème devant la planche par petits morceaux, un demi-millième de seconde par image au plus. Mesurer : `calcul-planche` (temps de calcul de chaque image sur un trajet en planche), `mesure-planche` (ce qui est dessiné), `calcul-herbe`, `poids-ombres`. Sur le même trajet de 28 secondes, sans affichage et sur PC, la pire image demandait 19 ms de calcul dans la 0.83 et 11 dans la 0.84. Le gain n'a pas été mesuré sur un téléphone.

Le relief, les chemins et la vie sont dans `scripts/village.gd`, les ponts dans `scripts/pont.gd`.
Essais : `village` et `captures-village`.

## La première région

Tout autour du hameau, une région de 880 m de côté, avec du relief. NORMA et sa ville n'y sont plus : **Normopole** est devenue la dernière région, derrière une arche au fond des lavandes.

| Depuis le mont Genou | Les collines roussies |
|---|---|
| ![Depuis le mont Genou](docs/region-mont.png) | ![Les collines roussies](docs/region-col-automne.png) |
| **Velours-sur-Sillon** | **Ses champs en velours côtelé** |
| ![Velours-sur-Sillon](docs/region-velours.png) | ![Les champs](docs/region-champs.png) |
| **La pile de livres** | **Le réveil enterré** |
| ![La pile de livres](docs/region-livres.png) | ![Le réveil](docs/region-reveil.png) |
| **La lampe de bureau** | **Les terrasses de lavande** |
| ![La lampe](docs/region-lampe.png) | ![Les lavandes](docs/region-lavande.png) |

- **Quatre contrées, une couleur et un arbre chacune** : les prés clairs, les collines d'automne, les lavandes et leurs cyprès, la grande forêt sombre. Au milieu, le **mont Genou** et son chemin qui tourne jusqu'en haut.
- **Trois objets géants** se voient de partout : une pile de livres, une lampe de bureau, un réveil à moitié enterré. Ils se grimpent, avec une récompense au sommet. Le réveil est arrêté à 7 h 12 ; il sonne quand la grande antenne tombe.
- **Velours-sur-Sillon**, village fermier : une étable, un moulin, un silo en boîte de conserve, un épouvantail géant, et des champs en velours côtelé que l'on **laboure en planche**. Ça pousse derrière.
- **Seize lieux à découvrir**, chacun avec son nom à l'écran, et quelques pièces. De temps en temps, une rafale de pétales part vers le prochain.
- **Quatre camps**, trois nouvelles courses, des attractions à casser, des patrouilles et des boulons le long des routes, trois chatons.
- **Deux entrées** depuis le hameau : le pont de la plaine, et le col au bout du vallon.

**Le relief est calculé**, comme dans les outils de terrain : on dessine les grandes formes, puis 150 000 gouttes de pluie les creusent (`scripts/erosion.gd`), et les routes, les villages et les camps y font leur place (`scripts/relief.gd`). Le résultat est rangé dans `cartes/relief.bin`. Après un changement de route, de camp ou de forme, le refaire : `godot --headless --path . -- relief`.

Tout ce qui est au-delà de 300 m est redessiné en un seul maillage simple aux couleurs de plus en plus pâles (`scripts/panorama.gd`) : la vue porte jusqu'au bout, pour presque rien.

Contenu et textes : `scripts/contrees.gd` et `scripts/reperes.gd` ; le vallon : `scripts/vallon.gd` ; la ville : `scripts/normopole.gd`. Essais : `region`, `vue-region`, `captures-region`.

## Le mode histoire

**Histoire**, au menu. Un film montre le monde d'avant, quand chaque village avait sa couleur, jusqu'au jour où NORMA arrive. Puis la
décharge : Odile y parle toute seule à la montre arrêtée de pépé depuis deux cent douze jours, quand elle trouve Ibrek, un grelot de chat dans la main.
Elle le ramène à l'atelier sur une porte et passe trois jours à le réparer. À son réveil, il a oublié d'où il vient.

Vient l'**entraînement**, dans la cour : marcher, regarder, sauter, casser, coup chargé, faucher, attaque piquée, roulade, sprint, borne de remontage. Une carte dit quoi
faire et un doigt montre le bouton. La leçon suivante arrive quand le geste est réussi, et **Passer** va droit à la suite.

Odile explique alors ce qu'elle cherche : **pépé**, son grand-père horloger, enlevé par NORMA. La route mène au hameau de mamie Josette, où se joue la
première mission. La **planche volante** n'arrive qu'après ce premier village (en jeu libre, elle est là tout de suite).
La partie se garde dans sa propre case, « Histoire ».

| Le monde d'avant | La recette de la tarte |
|---|---|
| ![Village](docs/histoire-village.png) | ![Tarte](docs/histoire-tarte.png) |
| **Jusqu'au jour où** | **NORMA prend les couleurs** |
| ![Dirigeables](docs/histoire-jour.png) | ![Gris](docs/histoire-gris.png) |
| **La décharge** | **Odile trouve Ibrek** |
| ![Décharge](docs/histoire-decharge.png) | ![Trouvé](docs/histoire-trouve.png) |
| **La montre de pépé** | **Le grelot** |
| ![Montre](docs/histoire-montre.png) | ![Grelot](docs/histoire-grelot.png) |
| **L'atelier** | **Un tour de clé** |
| ![Atelier](docs/histoire-atelier.png) | ![Clé](docs/histoire-cle.png) |
| **L'horloge repart, Ibrek aussi** | **Le réveil** |
| ![Horloge](docs/histoire-horloge.png) | ![Réveil](docs/histoire-reveil.png) |
| **Première leçon** | **Faucher** |
| ![Marcher](docs/histoire-marcher.png) | ![Faucher](docs/histoire-faucher.png) |
| **Esquiver les coussins** | **La quête d'Odile** |
| ![Roulade](docs/histoire-roulade.png) | ![Pépé](docs/histoire-pepe.png) |
| **La borne de remontage** | **Et à quoi elle sert** |
| ![Borne](docs/histoire-borne.png) | ![Règle](docs/histoire-borne-regle.png) |
| **La route du hameau** | **La planche, après le premier village** |
| ![Route](docs/histoire-route.png) | ![Planche](docs/histoire-planche.png) |

Dans le code : `scripts/debut.gd` (la décharge et les leçons, mode d'emploi en haut du fichier), `scripts/sol_debut.gd` (le terrain), `scripts/films_histoire.gd` (les
deux films), `scripts/lecon_vue.gd` (la carte et le doigt), les textes `histoire_…` dans `scripts/dialogue/repliques.gd`. Essais : `histoire`, `captures-histoire`.

## La première mission

**Première mission**, au menu : « Rendez-nous Chouquette ». On arrive dans un village occupé, et la flèche mène à **Josette, la mairesse**. Les
automates de garde laissent passer tant qu'on ne casse rien. Josette raconte alors l'invasion, en **flashback**, puis la mission commence. NORMA a embarqué le chaton de mamie Josette, trop orange pour le
règlement. Il faut casser les caisses de NORMA, raser ses quatre baraques grises au hameau, casser trois vagues d'automates de renfort, fouiller
ses deux agences du village (à la masse), abattre la fourrière où Chouquette est perchée, la reprendre au Tamanorme et la ramener à
Josette. La ligne du haut dit quoi faire, la flèche dit où. **Jeu libre** lance l'ancienne partie, sans mission.

Les soldats de NORMA sont des **automates de série, vides** : on ne fait de mal à personne.

Trois moments passent en **cinématique**, avec un bouton **Passer** : le récit de Josette, les renforts qui sautent du dirigeable, et la livraison
du Tamanorme. Le récit se lit à son rythme : un appui affiche toute la phrase, un autre passe à la suite, et tout le monde attend. Il se revoit au
menu, bouton **Intro**, et ne se rejoue pas quand on relance la mission juste après l'avoir finie.

| On arrive au village | « Avant, c'était un village tranquille » |
|---|---|
| ![Arrivée](docs/mission-arrivee.png) | ![Vaches](docs/flashback-vaches.png) |
| **La place, un matin** | **Chouquette surveille l'étal** |
| ![Place](docs/flashback-place.png) | ![Chouquette](docs/flashback-chouquette.png) |
| **Le sol se met à trembler** | **L'armée de NORMA** |
| ![Champ](docs/flashback-champ.png) | ![Armée](docs/mission-armee.png) |
| **Chacun rentre chez soi** | **Les baraques tombent du ciel** |
| ![Fuite](docs/flashback-fuite.png) | ![Baraques](docs/flashback-baraques.png) |
| **L'armée repart, presque toute** | **Rien ne change, sauf le loyer** |
| ![Départ](docs/flashback-depart.png) | ![Loyer](docs/flashback-loyer.png) |

| Norma refuse toutes les audiences | Véhicule rouge : interdit |
|---|---|
| ![Audiences](docs/flashback-audiences.png) | ![Voiture](docs/mission-voiture.png) |
| **Les renforts arrivent du ciel** | **Vus d'en bas** |
| ![Parachutes](docs/mission-parachutes.png) | ![Casseroles](docs/mission-casseroles.png) |
| **Le Tamanorme** | **Il avale Chouquette** |
| ![Titre](docs/mission-titre.png) | ![Slurp](docs/mission-slurp.png) |

| Mamie Josette | L'oreillette commente en direct |
|---|---|
| ![Josette](docs/mission-josette.png) | ![Oreillette](docs/mission-radio.png) |
| **La fourrière** | **La livraison** |
| ![Fourrière](docs/mission-fourriere.png) | ![Livraison](docs/mission-livraison.png) |
| **Le Tamanorme a Chouquette** | **Le retour** |
| ![Boss](docs/mission-boss.png) | ![Retour](docs/mission-retour.png) |
| **Chouquette sur l'épaule** | **Elle descend de la fourrière** |
| ![Épaule](docs/mission-epaule.png) | ![Chute](docs/mission-chute.png) |

### La facture

Après la mission, NORMA envoie la note : chaque bloc, chaque vitre, chaque automate en miettes, et le Tamanorme hors garantie. Plus le total
est gros, mieux c'est, et le record est gardé. Ce qui a été cassé **chez les villageois** est compté à part et **retiré du total** :
on tape sur le gris, pas sur la couleur. À la fin du jeu libre, le bouton **Voir la facture** montre celle de toute la partie.

| Les lignes tombent une à une | Nouveau record |
|---|---|
| ![Facture en cours](docs/facture-en-cours.png) | ![Facture](docs/facture.png) |

Dans le code : `scripts/mission.gd` (le déroulé), `scripts/cinema.gd` (le lecteur de cinématiques), `scripts/films_mission.gd` (les plans), `scripts/casse.gd` (le compteur, par camp), `scripts/facture.gd` (les prix),
`scripts/feuille_facture.gd` (l'affichage), `scripts/dialogue/radio.gd` (l'oreillette).

## Sur ordinateur

Flèches ou ZQSD, J pour casser, G et H pour faucher à gauche et à droite, B pour la bombe, Espace pour sauter, K pour rouler, 1 à 4 pour les pouvoirs, E pour la planche,
haut et bas pour le gaz et le frein, Maj pour le sprint et le turbo, U pour l'améliorer, C pour la fiche du héros, I pour l'équipement, P pour la carte, Échap pour la pause.

### Les dialogues

La première partie s'ouvre, après la cinématique, sur une scène façon *visual novel* : des personnages dessinés en 2D, façon dessin
animé, posés devant le jeu en 3D. Toucher l'écran affiche toute la réplique, puis passe à la suivante.
**Passer** saute la scène. Elle ne se joue toute seule qu'une fois.

Pour écrire une réplique : les personnages ne savent pas tout. De temps en temps, un doute ou une question, en passant, jamais souligné (grimace `doute`).
Un ou deux par scène au plus.

| Deux dans la conversation | Gros plan |
|---|---|
| ![Dialogue](docs/dialogue-crac.png) | ![Gros plan](docs/dialogue-hurle.png) |
| **Un choix de réponse** | **Un directeur qui fond** |
| ![Choix](docs/dialogue-choix.png) | ![Fondu](docs/dialogue-fond.png) |

| Qui | Rôle |
|---|---|
| **Ibrek Iou** | le héros, une mâchoire avec un peu de tête posée dessus |
| **Odile** | l'ingénieure qui le guide dans l'oreillette, et qui n'a plus un nerf intact |
| **M. Plinthe** | directeur régional de NORMA, un rectangle qui perd ses angles quand il s'énerve |

Chacun connaît les mêmes 18 grimaces, et celui qui écoute réagit aussi :

![Les grimaces d'Ibrek](docs/grimaces-ibrek.png)
![Les grimaces d'Odile](docs/grimaces-odile.png)
![Les grimaces de M. Plinthe](docs/grimaces-plinthe.png)

#### Les moments imagés : en film ou en dessin

Quand il se passe vraiment quelque chose dans une réplique (Ibrek remercie la table de pépé, la table n'y survit pas), on le voit.
Deux versions à comparer, avec le bouton **Nouveau : film ou dessin ?** en haut à droite du menu :

| Cinématique en 3D | Illustration plein écran |
|---|---|
| ![Film](docs/image-table-film.png) | ![Dessin](docs/image-table-dessin.png) |

![Le choix](docs/image-table-choix.png)

La dernière version regardée est celle que l'histoire utilise ; **Réglages > Dialogues** en change aussi.
Pour l'instant, un seul moment existe : la table. Pour en ajouter un, mettre `"image": "nom"` sur les répliques concernées dans
`repliques.gd`, puis écrire son film dans `films_dialogue.gd` et son dessin dans `dialogue/illustration.gd`.
Les illustrations sont rangées dans des planches (`images/dialogues`) : après une retouche du dessin, relancer `fabrique-images`, puis `--import`.
Jamais de tracé en direct à l'écran : dans la 0.78, ses 450 000 sommets sont la cause probable d'un redémarrage de téléphone. `images-dialogue` surveille ce poids.
Le film demande le décor de la décharge ; ailleurs, c'est le dessin qui s'affiche.

### La montée en puissance

Tout ce qu'on casse rend plus fort, sur **60 niveaux**. Les poings nus n'arrivent qu'à la fin, et les dix derniers niveaux donnent les pouvoirs
de la démesure (voir plus bas). Un niveau
ordinaire s'annonce avec un petit titre ; une arme ou un pouvoir, en grand.

La montée est lente exprès : chaque niveau coûte plus que le précédent. La première mission se termine vers le niveau 14, et
raser tout ce qui est à NORMA sur la carte mène vers le niveau 30. La suite est prévue pour les prochaines régions. En
attendant, le bouton **Jeu libre** du menu propose de partir du niveau 1, 12, 23, 34, 47 ou 52, compétences comprises.
Le rythme se règle avec `REGULIER`, `PENTE` et `COURBE`, en haut de `scripts/puissance.gd`.

![Le choix du départ](docs/jeu-libre.png)

| Niveaux | Arme | Ce qu'elle casse |
|---|---|---|
| 1 à 11 | Le maillet de pépé | caisses, clôtures, maisons en bois |
| 12 à 22 | Une masse de chantier | arbres, voitures, brique |
| 23 à 33 | Une enclume sur un poteau | brique d'un coup, béton avec patience |
| 34 à 46 | Une camionnette sur un lampadaire | tours en béton, avec une onde de choc |
| 47 à 60 | **Ses poings** | tout, y compris l'acier et le quartier derrière |
| 56 à 60 | Un grand rouleau de peinture | le fadamantium de Morneville, que même les poings n'entament pas |

Une arme débloquée le reste, et sa force suit le niveau : on en change quand on veut dans l'écran d'équipement.

| Arme | Caractère |
|---|---|
| Maillet | léger, tape très vite |
| Masse | équilibrée |
| Enclume | fait très mal, mais frappe lentement |
| Camionnette | balaie très large, avec une onde de choc en plus |
| Poings | rapides et vexants : c'est surtout pour le plaisir |
| Grand rouleau | à prendre dans l'écran d'équipement ; la seule arme qui casse le fadamantium |

À partir du niveau 47, une arme fait 60 % de dégâts en plus et porte plus loin : entre ces mains-là, elle
fait plus de carnage que les poings.

![Une enclume au niveau 50](docs/carnage.png)

![L'enclume et la camionnette de près](docs/engins.png)

À partir du niveau 50, un **coup chargé** emporte aussi le sol : une tranchée s'ouvre sur 80 m environ, des plaques
de terre volent, les bâtiments au-dessus du trou s'écroulent et les nuages s'écartent. On peut descendre
dans la tranchée et en ressortir à pied.

### La démesure

Trois pouvoirs réservés à la fin, pour que la montagne et le vol plané gardent leur intérêt jusque-là.

| Niveau | Pouvoir | Comment |
|---|---|---|
| 52 | **Voler pour de vrai** | en l'air, garder SAUT appuyé : il décolle et monte, jusqu'à 320 m. Relâché, il reste sur place. Le manche le fait filer jusqu'à 190 km/h, avec un BANG au passage ; ROULADE devient DESCENDRE |
| 55 | **Soulever un bâtiment** | un bouton SOULEVER apparaît au pied d'un bâtiment. Il l'arrache entier, marche ou vole avec, et CASSER devient JETER : le cercle bleu montre où il va s'écraser |
| 58 | **La météorite** | PIQUER à plus de 22 m : il tombe à 750 km/h, le manche corrige la trajectoire. Plus il part de haut, plus le cratère est grand, jusqu'à plus de 30 m de rayon et 7 m de fond, et le souffle couche les immeubles autour |

En vol, il tourne en courbe et se penche dedans, la caméra l'accompagne, et il traverse les immeubles s'il va assez
vite. Près des crêtes, il monte tout seul pour passer par-dessus.

On survole toute l'île, montagnes comprises, mais on ne se pose que sur la carte. Le mont Bobo encaisse les
météorites sans se creuser. Le bouton **Cataclysme** du menu donne tout, tout de suite.

| Le vol | La météorite |
|---|---|
| ![Vol](docs/vol.png) | ![Météorite](docs/meteorite.png) |
| **L'impact** | **Le cratère** |
| ![Impact](docs/impact.png) | ![Cratère](docs/cratere.png) |
| **Soulever** | **Jeter** |
| ![Soulever](docs/soulever.png) | ![Jeter](docs/jeter.png) |

![Le bouton SOULEVER](docs/bouton-soulever.png)

### Les effondrements

Un bâtiment tient debout par ses blocs du bas. Quand trop d'appuis manquent, ce qui est au-dessus **bascule du
côté du coup et tombe avec la gravité** : il s'écrase par le bas, se casse en deux s'il est grand, abîme les
bâtiments qu'il touche (ils peuvent tomber à leur tour), assomme les automates dessous et laisse un tas de
gravats. On peut aussi taper un pan pendant sa chute.

| La tour bascule | Il ne reste qu'un tas |
|---|---|
| ![Chute](docs/chute.png) | ![Gravats](docs/gravats.png) |

### Faucher

Le coup de haut en bas écrase ; le coup horizontal **sectionne la base**. Le bâtiment tient tant que son poids reste
au-dessus de ses derniers appuis, puis il **bascule d'un seul bloc du côté entaillé**, comme un arbre, et laisse une
souche. Ce qu'il touche en tombant peut s'écrouler à son tour : en se plaçant entre deux immeubles, on fait tomber
l'un sur l'autre. Le héros a la tête dure, rien de tout ça ne le blesse.

En dessous du seuil de puissance, il faut plusieurs coups en avançant dans l'entaille. À partir du seuil, **un seul suffit**.
La puissance vient du niveau et des points mis en Force ; la fiche du héros l'affiche.

| Matière | Puissance | Niveau sans point de Force | Niveau en mettant tout en Force |
|---|---|---|---|
| Bois | 22 | 9 | 4 |
| Brique | 60 | 25 | 14 |
| Béton | 200 | 42 | 26 |
| Acier | 500 | 50 | 40 |

Contre les automates, il balaie tout ce qui est devant sur environ 140°, en faisant un peu moins mal que le coup vertical.

| Glisser sur CASSER | La tour bascule |
|---|---|
| ![Coup horizontal](docs/fauche-charge.png) | ![La tour bascule](docs/fauche.png) |

### Les quêtes

| Quelqu'un à qui parler | Sa demande |
|---|---|
| ![Parler](docs/quete-parler.png) | ![Demande](docs/quete-demande.png) |
| **La quête suivie, sa flèche bleue** | **Le carnet** |
| ![Quête suivie](docs/quete-suivie.png) | ![Carnet](docs/quete-carnet.png) |

**La grande quête** est celle du mode en cours : faire tomber NORMA, la première mission ou Morneville. Sa flèche est jaune.
**Les petites quêtes** se jouent en jeu libre, dans l'ordre qu'on veut. Une seule est suivie à la fois ; sa flèche est bleue.

| Quête | Qui la donne | Ce qu'il faut faire | Récompense |
|---|---|---|---|
| Le grand déballage | Paulette, au hameau | 8 caisses, puis 2 baraques de NORMA | 40 pièces |
| Minous en l'air | Simone, au hameau | 3 chatons, puis tous les autres | 80 pièces, 1 compétence |
| La plus belle vue | Yvonne, au hameau | Monter au mont Bobo et revenir raconter | 50 pièces, 1 muscle |
| Livreur de l'année | commence seule | Trouver la poule et livrer les trois colis | 60 pièces, 1 compétence |
| Ne pas taper. Vraiment. | la première caisse rouge qui saute | En faire sauter 6 | 50 pièces |
| Le permis planche | commence seule, une fois la plaine ouverte | Terminer les deux courses, puis la course-poursuite | 80 pièces, 1 compétence |
| Rendez-nous les couleurs | la Grande Plaine, ou le niveau 4 | Libérer les trois camps de NORMA | 60 pièces, 2 compétences |
| Chutt, le village qui chuchote | commence seule | Traverser la Grande Plaine jusqu'à l'arche et libérer Chutt | 60 pièces, 1 muscle, une seule fois |
| Effacer Morneville | le grand escalier, une fois ouvert | Passer sous l'arche à droite du siège et faire tomber la ville | 150 pièces, 2 muscles, 2 compétences |
| Les cinq grottes barrées | le mur, quand on le voit | Trouver de quoi passer, casser, aller au bout de la grotte | le cadeau de la grotte |

Ce qui est déjà fait compte : les caisses cassées avant de parler à Paulette ne sont pas perdues. Les quêtes repartent de zéro à chaque partie.

**Ajouter une quête** : une expression suffit, depuis n'importe quel fichier (voir `scripts/quete.gd`). Le carnet, la flèche, le point
d'exclamation, l'annonce et le paiement suivent tout seuls.

```gdscript
monde.quetes.ajoute(Quete.new("poules", "Le poulailler", "Trois poules se sont enfuies.")
    .donnee_par("Huguette", "Elles courent vite, les ingrates.", func() -> Vector3: return Vector3(5, 0, -20))
    .etape("Rattrape les poules", func() -> int: return poules_rattrapees, 3, func() -> Variant: return poule_la_plus_proche())
    .donne({"pieces": 30}))
```

Un monde à part, comme Morneville, donne sa propre grande quête en redéfinissant `Monde.grande_quete()`.

### La carte

| Au début, presque tout est au crayon | Elle se colorie là où l'on passe |
|---|---|
| ![Début](docs/carte-debut.png) | ![Région](docs/carte-region.png) |
| **Toucher un endroit** | **De près, le hameau** |
| ![Velours](docs/carte-velours.png) | ![Hameau](docs/carte-hameau.png) |
| **Le bouton, à côté de la pause** | **La flèche rose du repère** |
| ![Bouton](docs/carte-bouton.png) | ![Flèche](docs/carte-fleche.png) |

Le bouton vert à côté de la pause (ou le menu pause, ou P au clavier) ouvre la carte de la première région. Un doigt la fait glisser,
deux doigts l'agrandissent, le bouton jaune revient sur Ibrek.

- **Le coloriage** : le relief est dessiné partout au crayon ; les couleurs arrivent à une soixantaine de mètres autour d'Ibrek, et c'est gardé dans la partie.
- **Les icônes** : lieux découverts, camps (en rouge, puis en vert une fois libérés), arches, barrages, et de près les étals, courses, bornes allumées, passages vus et gens à qui parler.
- **Du haut du mont Genou**, les lieux et les camps qui restent à trouver apparaissent sur la carte.
- **Le repère** : toucher un endroit, puis « Y aller ». Une flèche rose y mène, avant celle des quêtes, et s'en va à l'arrivée.

Rien n'est recopié : relief, rues, routes, bâtiments, arbres et lieux sont lus dans le monde en cours. Un nouveau lieu dans `Contrees.LIEUX`, un camp
ou un portail y arrivent donc tout seuls. Un autre genre d'endroit s'ajoute dans `PlanRegion._releve()`.
Dans le code : `scripts/explore.gd`, `scripts/plan_region.gd`, `scripts/plan_vue.gd`, `ombrages/plan.gdshader`. Essais : `plan`, `captures-plan`.

### Les voitures et le mobilier

| La rue | Après un coup de masse |
|---|---|
| ![Voitures, caisses, barrière et benne](docs/objets.png) | ![Tout vole en pièces](docs/objets-casse.png) |

Trois véhicules : une **citadine**, un **tacot** chargé de paille (village et plaine) et un **fourgon** de NORMA (ville).
Chaque coup arrache une vraie pièce (portière, roue, capot, pare-chocs, botte de paille) et tasse la tôle ; les tirs
ennemis aussi. Les **caisses** partent en panneaux, les **barrières** en blocs de béton, les **bennes** se vident et les
**lampadaires** perdent leur lanterne. Au plus 48 pièces volent à la fois, sans moteur physique.

### Les arbres

| Sapins et arbres d'automne | La forêt après un coup |
|---|---|
| ![Les arbres de près](docs/arbres.png) | ![Des arbres couchés](docs/arbres-couches.png) |

Chaque espèce a quatre nuances. Un petit coup fait tomber une pièce : la cime, les pommes de pin, le nid ou les
champignons. Un gros déracine l'arbre, avec ses racines. Les 400 arbres de la forêt se passent de ces détails, pour
rester légers : environ 200 triangles chacun.

### Les caisses explosives

Vingt-deux caisses rouges attendent au pied des murs, dans la rue et devant le siège de NORMA. **Un coup l'allume et la
pousse** : on peut donc l'envoyer contre un mur ou dans un groupe d'automates. La mèche dure 1,1 seconde, un cercle rouge
de 5,6 m montre ce qui va sauter. L'explosion creuse la base des bâtiments proches, qui **basculent de son côté** : bois,
brique et béton ne résistent pas, l'acier seulement s'il est tout près. Elle allume les caisses voisines, et un
bâtiment qui s'écroule sur une caisse l'allume aussi. Les balles perdues de NORMA également.

Le héros y laisse un tiers de sa vie, sauf derrière un abri ou en pleine roulade.

| La seconde caisse va partir | La tour bascule sur la rue |
|---|---|
| ![Caisse explosive](docs/explosif.png) | ![Explosion](docs/explosion.png) |

### Le chantier et les bombes

Entre le village et la ville, à gauche de la route :

- **l'échafaudage** (8 m), une planche à gauche, une à droite : un saut simple suffit, dès le niveau 1 ;
- **la grue** (20 m), par ses plateformes en colimaçon avec le double saut, ou par le **monte-charge** bleu ;
- **les bombes** : une sur le toit de l'immeuble en chantier, une au bout de la flèche, quatre sur des toits de la ville
  qu'on atteint en grimpant aux murs ou en planant depuis la grue.

Toucher une bombe la ramasse, trois au plus. **Tenir le bouton orange** montre en bleu où elle va éclater, le
**relâcher** la lance. Elle démolit tout sur 9,5 m, acier compris. Une autre revient à la même place au bout de 45 s, tant
que le support existe.

Tout se casse : si ce qui porte une bombe disparaît, elle **tombe et explose en bas**. L'échafaudage suit son immeuble, et
la grue bascule d'un bloc dans le sens du coup, en cassant ce qu'elle touche.

| Le chantier | Au bout de la flèche | Viser |
|---|---|---|
| ![Chantier](docs/chantier.png) | ![Grue](docs/grue.png) | ![Bombe](docs/bombe.png) |

### Le mont Bobo

À gauche du hameau, au bout du chemin : 36 m de haut, avec des plateaux de 10 à 18 m de profondeur pour prendre son élan.
Tout s'attrape **en sautant ou en poussant le manche vers la prise** ; il n'y a pas de bouton de plus.

- **Rebords** : il s'y pend, les longe de côté, monte en poussant vers le mur, lâche en tirant en arrière. Tout ce qui est solide
  en a : la roche, mais aussi les toits et les trous des bâtiments. Si le bord casse, il tombe.
- **Échelles, grilles et lianes** : le manche fait grimper dans tous les sens, SAUT donne un coup de reins vers le haut, ou
  fait bondir de côté vers la prise suivante.
- **Cordes** : le manche balance, SAUT lâche avec l'élan.

Tout le parcours se fait au niveau 1 ; un robot le vérifie à chaque version. En tombant, on se retrouve un plateau plus bas. Il y a
souvent deux chemins : cordes et lianes au sud, corniches au nord. Deux bombes attendent au sommet, deux autres en route. Et
**le Caillou** : un coup, il dévale toute la montagne et traverse le hameau. Un autre pousse au bout d'une minute.

| Le mont Bobo | De corde en corde | Les lianes |
|---|---|---|
| ![Montagne](docs/montagne.png) | ![Cordes](docs/tarzan.png) | ![Lianes](docs/lianes.png) |
| **Pendu à un rebord** | **Le sommet** | |
| ![Rebord](docs/rebord.png) | ![Sommet](docs/sommet.png) | |

### Les combats et les abris

Les soldats de NORMA tirent plus juste et plus fort, et trois d'entre eux ont une **grosse attaque, toujours
annoncée en rouge**. Un point d'exclamation marque celui qui la prépare ; une flèche l'indique s'il est hors
de l'écran. Il n'y en a qu'une à la fois, deux à partir du niveau 29.

| Attaque | Qui | Annonce | Comment s'en sortir |
|---|---|---|---|
| **Obus** | le char | 2,1 s, une ligne rouge qui se fige à la fin | un abri, ou un pas de côté quand elle clignote |
| **Rafale** | le costaud à la mitrailleuse | 1,5 s, un cône au sol | un abri, courir de côté, ou le taper pour l'interrompre |
| **Classeurs** | le lance-roquettes | 1,9 s, quatre cercles au sol | sortir des cercles : ici, l'abri ne sert à rien |

**Barrières**, **sacs de sable** et **bennes** arrêtent les tirs. Près d'un abri, le héros s'accroupit tout seul
dès qu'on lâche le manche, et un bouclier vert s'affiche à côté de la vie. Un abri s'use : un obus emporte une
barrière, une benne tient plus longtemps. Voitures et arbres arrêtent aussi les balles. NORMA en livre de
nouveaux par les airs quand il n'en reste plus.

| L'obus | La rafale | Les classeurs |
|---|---|---|
| ![Obus](docs/combat-canon.png) | ![Rafale](docs/combat-rafale.png) | ![Classeurs](docs/combat-bombes.png) |

### La recherche et les renforts

![Les renforts tombent du ciel](docs/recherche-renforts.png)

Sur la grande carte, NORMA n'envoie plus personne sans raison. Elle vient quand Ibrek **rase un de ses bâtiments** ou **démonte
ses automates**. Des étoiles s'allument sous la fiche, et des parachutistes tombent.

| Étoiles | Dégâts (un bâtiment = 1, un soldat = 1/3, un char = 1) | À partir du niveau |
|---|---|---|
| 1 | 1 | 1 |
| 2 | 3 | 8 |
| 3 | 6 | 20 |
| 4 | 10 | 35 |

- **Chaque gros dégât appelle une vague**, jamais plus de trois en réserve. La première met cinq secondes à partir : filer
  avant suffit pour qu'elle ne vienne pas.
- **Démonter les renforts n'en appelle pas d'autres** : une fois tous cassés, c'est fini.
- **Casser chez les habitants** ne regarde pas NORMA.
- **Dans un camp**, seule la sirène appelle du monde. Pendant une mission, une livraison, un défi de planche ou le combat contre
  le Tamanorme, la recherche s'arrête. Chutt et Morneville ont leurs propres règles.

**Avoir la paix** est facile : il suffit de ne plus être vu. Au bout de 2,5 secondes, « ON TE CHERCHE » s'affiche et une barre se
vide, en 5 à 10 secondes selon les étoiles. Vide, tout le monde oublie, et les renforts remontent au ciel.

- **Derrière un mur, un abri ou une colline**, les automates ne le voient plus. Ils vont fouiller là où ils l'ont vu en dernier.
- **Sous un carton** : le bouton CARTON apparaît dès qu'on le cherche (touche X). Tout le monde oublie en trois secondes. On peut marcher
  dessous, à petits pas. Il ne s'enfile pas à moins de 12 m d'un automate qui regarde, et un carton qui marche sous son nez
  finit par l'intriguer. Taper, sauter ou rouler l'envoie valser.
- **Sous l'eau** et **dans un camp libéré**, on est caché aussi.

| Sous le carton | La paix |
|---|---|
| ![Le carton](docs/recherche-carton-marche.png) | ![La paix](docs/recherche-paix.png) |

Tous les réglages sont en haut de `scripts/recherche.gd`.

### Les figurines

Tous les personnages, sauf le héros et le Tamanorme, sont des **figurines sur socle**. Rien ne se plie : elles sautillent pour
avancer, reculent d'un cran quand elles tirent, se balancent quand on les bouscule et finissent couchées d'un bloc.

| Avant | Après |
|---|---|
| ![Avant](docs/personnages-avant.png) | ![Après](docs/personnages-apres.png) |

- **Socle sombre** : un soldat de NORMA, un **jouet mécanique en fer-blanc, vide**. Une clé tourne dans son dos, sa tête tient
  sur un ressort et saute quand il casse ; il n'en sort que des ressorts et des boulons. La couleur du costume dit lequel : bleu pour le fusil, violet pour les
  roquettes, presque noir et bien plus grand pour la mitrailleuse.
- **Socle vert** : une mamie du village. Il y en a trois, plus une derrière chaque étal du magasin. Elles saluent, commentent la casse et ne tombent jamais.

![Une mamie du village](docs/mamie.png)

Pour comparer : **Réglages > Figurines** rend les anciens personnages, même en pleine partie.

### La roulade

Il part en boule sur 7 à 8 m, dans la direction du manche, ou droit devant lui si on n'y touche pas. Pendant les
0,42 premières secondes, **rien ne le touche** : obus, explosion, charge du Tamanorme. La fin, 0,13 seconde, est
vulnérable. Il faut ensuite attendre **1,5 seconde**. Rouler annule un coup en préparation. Pas de roulade en
l'air, sur la planche ou pendant un pouvoir.

![La roulade](docs/roulade.png)

### Les zones d'effet

Toute attaque dessine au sol ce qu'elle va toucher, collines comprises : en **bleu** celles du héros, en
**rouge** celles des autres. Une teinte plus forte avance jusqu'au bord ; quand elle y arrive, ça part.

La **hauteur touchée** se voit aussi : une bulle pour ce qui frappe tout autour, un tunnel pour ce qui avance, un muret pour ce
qui balaie à plat. Ce qui dépasse n'est pas touché : les attaques au corps du Tamanorme s'arrêtent à 4 m, son tampon à 1 m.

- **Héros** : le coup simple (un éclair), le coup chargé avec son onde de choc, l'écrasement au sol, les quatre
  pouvoirs et la pièce de machine lancée. La bande bleue clignote quand la charge est pleine.
- **NORMA** : obus, rafale, classeurs, et l'endroit où va éclater chaque roquette. Les simples balles n'ont pas
  de zone : on voit leur trajet.
- **Tamanorme** : aspiration, charge (courbée quand il lui manque une patte), queue, tampon, coup de boule, colis.

| Coup chargé | Plat du ventre |
|---|---|
| ![Coup chargé](docs/zone-coup.png) | ![Plat du ventre](docs/zone-plat.png) |
| **Charge du Tamanorme** | **Aspiration** |
| ![Charge](docs/zone-charge.png) | ![Aspiration](docs/zone-aspire.png) |
| **Jusqu'au toit** | |
| ![Hauteur](docs/zone-hauteur.png) | |

### Le héros mécanique

Ibrek est aussi un automate de 67 pièces dessinées dans 3D Builds : os en acier, rotules en laiton, vérins aux
coudes et aux genoux, mâchoire de casse-noix, cape en pans articulés et une clé de remontoir dans le dos.
Ses mains et ses pieds visent un point, les coudes et les genoux suivent : un pied posé ne glisse pas. La clé se
remonte quand il charge un coup et se détend quand il cogne ; laissé tranquille, il finit par piquer du nez
avant de se remonter tout seul.

Son bassin est articulé : une aile par jambe, qui monte et descend sur son propre axe, un dos qui plie en deux
endroits et un vérin sur chaque flanc. C'est lui qui mène les gestes : il se porte au-dessus du pied posé, part avant
les épaules quand il cogne, encaisse les atterrissages. Quand Ibrek s'ennuie, il se dérouille les hanches.

![Le bassin pendant la marche, de face et de dos](docs/automate-bassin.png)

En l'air, CASSER déclenche l'attaque piquée : il se ramasse, fait un tour complet, lève les poings ou sa masse, les
abat dans le sol, reste un genou à terre, puis se relève (plus vite si on bouge). La météorite a la même fin, en plus long.

![L'attaque piquée, aux poings puis à la masse](docs/attaque-piquee.png)

![Course, coup de poing, coup de masse, saut et roulade](docs/automate-gestes.png)

### Les muscles

Chaque niveau donne un point à placer, avec 25 points au plus par caractéristique : sur 59, il faut choisir. Trois cartes apparaissent en haut de l'écran, sans arrêter la
partie ; on peut aussi les garder pour plus tard et les placer dans la fiche, où rester appuyé sur + en place plusieurs. Le corps change à chaque point.

![Les cartes](docs/cartes.png)

| Caractéristique | À 25 points | Sur le corps |
|---|---|---|
| **Force** | dégâts triplés, coups 30 % plus larges, ce qu'il frappe part plus loin | bras et poings énormes |
| **Résistance** | perd 4,5 fois moins de vie, récupère plus vite, se laisse moins bousculer, barre de vie plus longue | torse énorme |
| **Vitesse** | court 85 % plus vite, tape et charge 80 % plus vite, saute plus haut, roulade rechargée plus vite | cuisses absurdes |

Chaque point compte autant que le premier. Les cartes et la fiche affichent l'effet en chiffres.

| Tout en cuisses | Un peu de tout |
|---|---|
| ![Cuisses](docs/fiche-cuisses.png) | ![Mélange](docs/fiche-melange.png) |

### L'endurance et le butin

**Le sprint fatigue.** Un anneau vert apparaît à côté du héros : six secondes de sprint au départ, puis il est
essoufflé et doit récupérer un tiers de son souffle avant de repartir. Les points de Vitesse (deux fois plus à 25) et les rangs du sprint l'allongent. Le turbo en vol ne coûte rien.

**Ce qu'il casse laisse quelque chose.** Il suffit de passer à côté pour ramasser.

| | D'où | Effet |
|---|---|---|
| **Pièces** | caisses, clôtures, voitures, murs, ennemis (8 pour un char, 40 pour le Tamanorme) | à dépenser au magasin ; comptées en haut à droite |
| **Burgers** | parfois dans le décor, plus souvent sur les ennemis, toujours sur un char ; plus fréquents sous 50 de vie | rendent 20 de vie, et restent au sol s'il est en pleine forme |

| Le butin | L'endurance, et l'aura rouge du sprint au rang 3 |
|---|---|
| ![Pièces et burgers](docs/butin.png) | ![Anneau d'endurance](docs/endurance.png) |

### Le magasin

Deux mamies tiennent un étal : **Josette** au hameau, à gauche de la rue, et **Ginette** à l'entrée de la ville. En
s'approchant, un gros bouton **MAGASIN** apparaît (touche N au clavier). Rien ne renverse un étal.

| L'étal | La fenêtre |
|---|---|
| ![L'étal de Josette](docs/magasin-etal.png) | ![Le rayon équipement](docs/magasin.png) |
| ![Le rayon planche](docs/magasin-planche.png) | ![L'épicerie](docs/magasin-epicerie.png) |

- **Équipement** : les six objets, de 30 à 150 pièces. On peut toujours les gagner avec les chatons et les défis ; un
  cadeau déjà acheté se transforme en pièces. Un objet possédé, trouvé ou acheté, se **renforce** deux fois.
- **Planche** : les mêmes améliorations qu'à l'atelier, pour 40, 80 puis 140 pièces. Les points des boulons et des
  défis marchent toujours.
- **Épicerie** : burger maison (12, toute la vie), grosse bombe (35), jus de mollet (25, une minute de sprint sans
  fatigue), thermos (30, tous les pouvoirs rechargés) et galettes pour tous (20, elles calment les habitants).

Les compétences ne s'achètent pas : elles restent payées en points. Le mode Cataclysme commence avec 600 pièces.

### L'équipement

Un casque et une paire de chaussures à la fois, visibles sur lui. Un objet trouvé est enfilé tout de suite si la
place est libre ; sinon il attend dans l'écran d'équipement, avec un point rouge. Le tableau donne l'effet au premier rang. Le mode Cataclysme les donne tous.

| Objet | Où | Effet |
|---|---|---|
| Casserole | 1 chaton sauvé | les coups reçus font 30 % de moins |
| Chaussons | 2 chatons sauvés | saute 40 % plus haut |
| Cône | 3 chatons sauvés | les coups chargés montent deux fois plus vite |
| Bottes | 4 chatons sauvés | s'écraser au sol touche deux fois plus large |
| Cuve | Tamanorme démonté | les pouvoirs se rechargent deux fois plus vite |
| Palmes | un défi de planche terminé | court 15 % plus vite |

Toucher le **nom de l'arme** sous la barre de vie, ou un des trois emplacements de la fiche, ouvre l'écran d'équipement :
armes, casques, chaussures. Le jeu est en pause, mais Ibrek respire, et un doigt posé sur le décor le fait tourner.

- **Toucher un objet le lui fait essayer.** En dessous, ce que ça change par rapport à ce qu'il porte, en vrais chiffres du
  jeu (niveau, muscles et compétences compris) : vert s'il y gagne, rouge s'il y perd.
- **Rien n'est enfilé avant le bouton jaune** (ou un second appui sur la carte). Partir sans confirmer lui rend sa tenue.
- Ce qu'il n'a pas encore est cadenassé, avec le moyen de l'obtenir et ce que ça donnerait.
- Un **point rouge** signale un objet trouvé et pas encore regardé.

| Une arme avant de la prendre | Un casque à l'essai |
|---|---|
| ![Armes](docs/equipement-armes.png) | ![Casques](docs/equipement-casques.png) |
| **Les chaussures** | **Une arme pas encore gagnée** |
| ![Chaussures](docs/equipement-chaussures.png) | ![Arme verrouillée](docs/equipement-verrou.png) |
| **La fiche et ses trois emplacements** | **Le raccourci, sous la vie** |
| ![Fiche](docs/fiche.png) | ![En jeu](docs/equipement-jeu.png) |

| Casserole et chaussons | Cône et palmes | Cuve et bottes |
|---|---|---|
| ![Casserole et chaussons](docs/equipement-corps-1.png) | ![Cône et palmes](docs/equipement-corps-2.png) | ![Cuve et bottes](docs/equipement-corps-3.png) |

Les chaussures sont en deux morceaux : le bout plie avec les orteils quand il court, et le tout grossit avec ses jambes.

### L'arbre de compétences

Rien ne s'apprend tout seul. Chaque niveau donne des **points de compétence**, en plus du point de muscle, à dépenser
dans l'arbre : bouton bleu sous le médaillon du niveau, qui apparaît quand une compétence est à portée, ou bouton
**Compétences** de la fiche. Une compétence demande un niveau, un prix et parfois celle d'avant.

Chacune a **trois rangs**, montrés par les trois points au-dessus de la pastille. Le rang 2 coûte 1 point, le rang 3 en
coûte 2, et ils arrivent en général 10 et 20 niveaux après la compétence. On gagne 1 point par niveau, puis 2 à partir du 21 et 3 à
partir du 41 : au niveau 60, de quoi tout avoir au maximum. Ce qui se choisit, c'est l'ordre. Les modes qui commencent
tout en haut donnent tout d'office.

![L'arbre de compétences](docs/arbre.png)

| Le bouton dans le jeu | Une compétence apprise |
|---|---|
| ![Le bouton](docs/arbre-bouton.png) | ![Appris](docs/arbre-appris.png) |

**Un petit film par compétence.** Touche une pastille : à droite, une démonstration tourne en boucle, d'abord au rang 1,
puis au rang 3 pour voir ce que donnent les améliorations. Le bouton à presser s'affiche au bon moment, avec sa jauge
s'il faut le garder appuyé. Touche le film pour le voir en grand, et encore pour revenir.

![Un film en grand](docs/arbre-film.png)

Ils sont tournés dans le vrai jeu, sur un plateau fait pour ça, puis rangés dans `films/` (640 × 360, sans le son).
Le rang et les boutons ne sont pas dans l'image : le jeu les dessine par-dessus. Les 21 films :

![Les 21 films](docs/arbre-films.png)

**Destruction**

| Compétence | Niveau | Points | Après | Rang 1 | Rang 2 | Rang 3 |
|---|---|---|---|---|---|---|
| **Rot tonitruant** | 3 | 1 |  | Pouvoir : un souffle qui renverse tout devant lui. | Le souffle est un quart plus large et plus long. | Moitié plus large et plus long que le premier rot. |
| **Gros élan** | 4 | 1 |  | Les coups chargés se préparent 40 % plus vite. | Charge 70 % plus vite. | Charge plus de deux fois plus vite. |
| **Plongeon** | 10 | 2 | Gros élan | CASSER en l'air : plus il tombe de haut, plus ça casse. | La hauteur compte un tiers de plus. | La hauteur compte 70 % de plus. |
| **Coup de boule** | 12 | 2 | Rot tonitruant | Pouvoir : il fonce tête la première à travers ce qui se présente. | Il fonce un tiers plus loin. | Il fonce 70 % plus loin. |
| **Onde de choc** | 18 | 4 | Gros élan | Ses coups continuent tout seuls droit devant, sur deux pas de plus. | Quatre pas de plus. | Six pas de plus. |
| **Tête dure** | 20 | 3 | Coup de boule | En SPRINT, son aura devient dorée : il traverse aussi les murs. | Il traverse aussi la matière juste au-dessus de sa puissance. | Il ouvre des trous deux fois plus larges. |
| **Toupie** | 22 | 3 | Coup de boule | Pouvoir : il tourne, et tout ce qui est autour s'en va. | Un quart plus large. | Moitié plus large. |
| **Plat du ventre** | 32 | 5 | Toupie | Pouvoir : il saute très haut et s'écrase sur le quartier. | Écrase 20 % plus large. | Écrase 40 % plus large. |

**Mouvement**

| Compétence | Niveau | Points | Après | Rang 1 | Rang 2 | Rang 3 |
|---|---|---|---|---|---|---|
| **Double saut** | 2 | 1 |  | SAUT une deuxième fois, en l'air. | Le deuxième saut monte plus haut. | Le deuxième saut monte beaucoup plus haut. |
| **Roulade éclair** | 5 | 2 |  | La roulade se recharge deux fois plus vite. | Recharge trois fois plus vite. | Recharge cinq fois plus vite. |
| **Vol plané** | 7 | 2 | Double saut | Garde SAUT appuyé en l'air pour planer. | Il plane 15 % plus vite. | Il plane 30 % plus vite. |
| **Grande roulade** | 14 | 2 | Roulade éclair | Il roule 40 % plus loin, intouchable jusqu'au bout. | Il roule 65 % plus loin. | Il roule presque deux fois plus loin. |
| **Triple saut** | 16 | 4 | Double saut | Encore un saut de plus en l'air. | Quatre sauts en tout. | Cinq sauts en tout. |
| **Sprint fulgurant** | 16 | 4 | Grande roulade | Le sprint va encore un quart plus vite. | Encore plus vite, et deux tiers de l'endurance suffisent. | Il traverse N'IMPORTE QUEL bâtiment, même en acier, et se fatigue deux fois moins. |
| **Vol plané fusée** | 26 | 4 | Vol plané | Il plane moitié plus vite et deux fois plus loin. | Il descend moins vite. | Il ne descend presque plus. |

**Cataclysme**

| Compétence | Niveau | Points | Après | Rang 1 | Rang 2 | Rang 3 |
|---|---|---|---|---|---|---|
| **Vol, le vrai** | 52 | 1 |  | Garde SAUT en l'air : il vole, et monte tant que tu appuies. | Il vole 10 % plus vite. | Il vole 20 % plus vite. |
| **Turbo max** | 53 | 4 | Vol, le vrai | Le turbo passe de 400 à 550 km/h. | Le turbo va encore plus vite. | Le turbo va beaucoup trop vite. |
| **Déménagement** | 55 | 1 | Vol, le vrai | SOULEVER près d'un bâtiment, puis JETER. | Il soulève presque deux fois plus vite. | Il soulève d'un seul coup de reins. |
| **Livraison express** | 56 | 4 | Déménagement | Les bâtiments jetés vont plus loin et font plus de dégâts. | Il jette encore plus loin et plus fort. | Il jette presque deux fois plus loin. |
| **Météorite** | 58 | 1 | Vol, le vrai | PIQUER de très haut : plus il tombe de haut, plus le cratère est grand. | Il lui suffit de 15 m de haut. | Il lui suffit de 9 m de haut. |
| **Comète** | 59 | 5 | Météorite | Des cratères un quart plus grands. | Des cratères un tiers plus grands. | Des cratères presque moitié plus grands. |

Le détail des pouvoirs est plus bas, celui du Cataclysme dans « La démesure ». Une fois qu'il sait voler, garder SAUT
appuyé remplace le vol plané. Le vol plané parcourt 5 m pour 1 m perdu. Le plongeon va jusqu'à 3 fois plus de dégâts,
à partir de 15 m de haut. La tête dure ne perce que les matières à la portée de sa puissance (voir « Faucher »).

Tomber de haut ne fait jamais mal.

| Vol plané | Plongeon | Tête dure |
|---|---|---|
| ![Vol plané](docs/vol-plane.png) | ![Plongeon](docs/plongeon.png) | ![Tête dure](docs/tete-dure.png) |

### Les pouvoirs

Quatre boutons ronds apparaissent autour de CASSER. Un pouvoir se recharge **seulement en touchant quelque
chose avec l'attaque de base** : un coup normal vaut 1, un coup chargé vaut 2. Il est offert plein quand
on le débloque. Pendant un pouvoir, le héros ne craint rien.

| Pouvoir | Niveau | Recharge | Effet |
|---|---|---|---|
| **Rot tonitruant** | 3 | 6 | un cône de vent vert qui souffle tout devant lui |
| **Coup de boule** | 12 | 8 | il fonce tête la première, à travers les murs |
| **Toupie** | 22 | 11 | il tourne deux secondes, arme tendue, en se déplaçant |
| **Plat du ventre** | 32 | 15 | il saute très haut et s'écrase ; au niveau 50, il laisse un cratère |

| Rot | Toupie | Plat du ventre |
|---|---|---|
| ![Rot](docs/pouvoir-rot.png) | ![Toupie](docs/pouvoir-toupie.png) | ![Plat du ventre](docs/pouvoir-plat.png) |

### La planche volante

Elle est disponible dès le début, partout. Une route part du hameau vers l'est et mène à la **Grande
Plaine**, faite pour elle. Le bouton **Planche volante** du menu y mène tout droit.

| Le tremplin | Le Bois aux Mille Bosses |
|---|---|
| ![Tremplin](docs/planche-tremplin.png) | ![Forêt](docs/planche-foret.png) |
| **Un tuyau au-dessus des Quenottes** | **L'atelier** |
| ![Tuyau](docs/planche-tuyau.png) | ![Atelier](docs/planche-atelier.png) |

Elle a beaucoup d'élan : le nez tourne vite, la trajectoire suit avec du retard. Il faut donc tourner
avant le virage et laisser glisser.

- **◄ et ►** (pouce gauche) : tourner. Le virage s'installe en un septième de seconde, donc une petite pression corrige à peine ; on peut glisser d'une flèche à l'autre. Il n'y a pas de manche.
- **GAZ**, à la place de CASSER : accélérer. Il retombe en douceur quand on lève le pouce.
- La planche est une porte d'entrée arrachée, avec son numéro de rue, sa poignée et ses charnières, plus deux réacteurs qui
  grossissent quand le moteur est amélioré. [Avant et après](docs/planche-modele.png).
- **FREIN** : ralentir, puis reculer une fois à l'arrêt. Freiner en tournant met la planche en travers.
- **SAUT** : maintenir pour se tasser, relâcher pour bondir. Une flèche tenue en l'air fait tourner.
- **TURBO** : maintenir, ou y glisser le pouce depuis GAZ. La jauge remonte en dérapant, en sautant, en frôlant des arbres, en percutant
  des choses et en glissant sur les tuyaux rouges et blancs (il suffit de retomber dessus). Foncer dedans au ras du sol, en revanche, fait mal : ils sont solides, comme le dos et les flancs des tremplins. [En image](docs/rampe-bonk.png).
- **CASSER**, plus petit, marche aussi en roulant. Les pouvoirs attendent qu'il redescende.
- Caisses, clôtures, bottes de foin et automates s'envolent sans ralentir la planche. Un arbre part aussi,
  mais coûte plus de la moitié de la vitesse. Les rochers, eux, ne cassent pas. À partir du niveau 29, on peut
  traverser un bâtiment.

| Défi | Où | Argent | Or |
|---|---|---|---|
| Tour de la plaine | la route, 1,2 km, facile | 72 s | 55 s |
| Bois aux Mille Bosses | une ligne étroite entre les arbres, difficile | 30 s | 20 s |

Passer sous un portique jaune lance le défi. Cinq **boulons dorés** (il y en a 43) donnent un point
d'amélioration, un défi terminé en donne deux, l'or un de plus. La clé en haut à droite ouvre l'atelier :
moteur, ressorts, accroche, turbo, trois crans chacun. Même au maximum, elle continue de déraper.
Les améliorations durent le temps d'une partie ; les records des défis sont gardés.

### Les rivières et les lacs

Ils ont leur zone à eux, la **Vallée des cascades**. On y va par le portail bleu à l'ouest du hameau, après un court chargement, sauf pendant une mission.
Une rivière y descend de sa source au grand lac, avec une mare, deux cabanes, et une pompe de NORMA à démolir.

| Le portail du hameau | L'arrivée dans la vallée |
|---|---|
| ![Portail](docs/vallee-portail.png) | ![Arrivée](docs/vallee-arrivee.png) |
| **Le grand lac** | **La source** |
| ![Grand lac](docs/eau-vue-lac.png) | ![Source](docs/eau-vue-source.png) |

| La planche lévite au-dessus | Ibrek nage |
|---|---|
| ![Planche](docs/eau-planche.png) | ![Nage](docs/eau-nage.png) |
| **Il plonge** | **Un coffre au fond de chaque lac** |
| ![Plongée](docs/eau-plongee.png) | ![Coffre](docs/eau-coffre.png) |
| **Il bondit hors de l'eau** | **La rivière, vers la source** |
| ![Bond](docs/eau-bond.png) | ![Rivière](docs/eau-vue-riviere.png) |

- **En planche**, l'eau est une route de plus : même vitesse, avec un sillage et des gerbes à l'atterrissage.
- **À pied**, il marche tant qu'il a pied, puis il nage. **PLONGER** (K ou Alt au clavier) le fait descendre, **REMONTER** (saut) le ramène, et **SORTIR** le fait bondir à la surface.
- Il ne se noie pas, et les tirs de NORMA ne l'atteignent pas sous l'eau. Pas de roulade ni de pouvoirs dans l'eau.
- Le coffre d'un lac s'ouvre en plongeant jusqu'à lui : 30 pièces, une seule fois.
- Les automates de NORMA contournent l'eau. S'ils y tombent, ils grillent.

**Les cascades** : trois chutes qui sortent de la montagne, à la source de la rivière, au bord du grand lac et à l'ouest, le long du sentier. Derrière chaque rideau d'eau, une grotte.

| La cascade du grand lac | Derrière le rideau |
|---|---|
| ![Cascade](docs/cascade-bassin.png) | ![Grotte](docs/cascade-grotte.png) |
| **Le trésor** | **Dans l'éditeur** |
| ![Trésor](docs/cascade-tresor.png) | ![Cascade dans l'éditeur](docs/editeur-cascade.png) |

- On y entre à la nage, à travers la chute, ou à pied par la corniche qui longe la falaise. De l'intérieur, le rideau devient transparent.
- Le coffre donne 60 pièces, plus un point de muscle pour les trois du jeu. Tant qu'il est plein, une lueur dorée se voit à travers l'eau.
- Dans l'éditeur, une cascade posée dans un lac y tombe directement ; ailleurs, elle creuse son propre bassin, d'où une rivière peut partir.
  La montagne pousse toute seule autour d'elle (`Eau._adosse`), sauf sur les rives et les chemins.
- **Dans la vallée, rien n'arrête Ibrek avant la paroi du carton** : le relief y va jusqu'au bord, avec des passages à plat pour la toucher.
  Il est dessiné et érodé par `outils/vallee.py`. Là où ça monte fort, la roche affleure (`Sol._cherche_roche`, dès que `sol.falaise` est vrai : toutes les zones à part). Jamais sur les petits talus ni au bord des rivières.

Dans le code : `scripts/cascade.gd` et `ombrages/rideau.gdshader`. Essais : `cascades`, `captures-cascades`.

Dans le code : `cartes/zones/vallee.json` (la vallée, faite par `outils/vallee.py`, retouchable dans l'éditeur), `scripts/eau.gd` (lits, niveaux, surface, poissons, coffres), `scripts/nage.gd`, `ombrages/eau.gdshader`.
Le bord du sable et des peintures ne suit pas cette grille : chaque point porte un poids (`Eau.sable`, `Carte.couvert`), et `ombrages/sol.gdshader`
trace le bord là où il vaut un demi, au pixel près (`Formes.nappe3`). Sans cela, le bord ferait des marches de 2 m.
La surface suit la grille du sol, donc un cratère au bord d'un lac se remplit. Essais : `eau`, `captures-eau`, `vue-eau`, `captures-editeur-eau`.

### Les livraisons fragiles

Pour une fois, il ne faut rien casser. Le comptoir est à l'entrée de la Grande Plaine, à droite de la route ; le mode
**Planche volante** du menu commence juste devant. Le bouton **LIVRER** apparaît quand on s'approche.

| Le comptoir, tenu par la poule | Le choix |
|---|---|
| ![Comptoir](docs/livraisons-comptoir.png) | ![Choix](docs/livraisons-choix.png) |
| **Les œufs dans la forêt** | **La pièce montée va tomber** |
| ![Œufs](docs/livraisons-0.png) | ![Pièce montée](docs/livraisons-penche.png) |
| **NORMA ouvre son cadeau** | **Le bilan** |
| ![Explosion](docs/livraisons-norma.png) | ![Bilan](docs/livraisons-bilan.png) |

La cargaison tient en équilibre sur la tête d'Ibrek et garde son élan : accélérer, freiner, tourner, retomber ou cogner
la fait pencher. La jauge sous les icônes montre l'équilibre. Pleine, un morceau tombe, ou deux si le choc est gros.
Des flèches orange au sol montrent le chemin. À l'arrivée, il faut presque s'arrêter dans le rond jaune.

| Livraison | Cargaison | Chez | Argent | Or |
|---|---|---|---|---|
| Les œufs de Josette | 6 œufs | Huguette, dans la clairière du Bois aux Mille Bosses | 45 s | 32 s |
| La pièce montée | 5 étages, qui penchent lentement et longtemps | Berthe, au milieu des Quenottes | 30 s | 20 s |
| Un cadeau pour NORMA | une bombe à 3 mèches, très nerveuse | le guichet de NORMA, derrière le bois | 66 s | 47 s |

Le **pourboire** compte chaque morceau entier et le temps, moins 2 pièces par chose cassée en route. L'argent demande la
moitié de la cargaison, l'or demande tout intact et rien de cassé. Le premier or de chaque livraison donne un point
d'atelier. Les records sont gardés. Ranger la planche abandonne la livraison.

Le catalogue, les tracés et les réglages de balancement sont en haut de `scripts/livraisons.gd`, l'écran dans
`scripts/livraisons_vue.gd`.

### Le Tamanorme

Entre le hameau et le village, un tamanoir-aspirateur de 14 tonnes nettoie la route. On le démonte
pièce par pièce, dans l'ordre qu'on veut. Le bouton **Démonter le Tamanorme** du menu y mène tout droit.

![Le Tamanorme de près](docs/tamanorme.png)

| Il aspire | Une pièce branle : le bouton devient ARRACHER |
|---|---|
| ![Aspiration](docs/machine-aspire.png) | ![Pièce descellée](docs/machine-descellee.png) |
| **Une patte en main : LANCER** | **Les colis tombent dans les ronds rouges** |
| ![Pièce arrachée](docs/machine-arrachee.png) | ![Colis](docs/machine-colis.png) |
| **Ce qu'il y avait dedans** | **Fin du combat** |
| ![Noyau](docs/machine-noyau.png) | ![Démonté](docs/machine-fin.png) |

**Verrouiller une pièce.** Pendant le combat, cinq icônes à gauche de l'écran, disposées comme son corps,
montrent chaque pièce et sa vie (l'anneau autour). Toucher une icône verrouille la pièce : la caméra la
garde en vue, le héros tourne autour en lui faisant face, et ses coups comme ses lancers partent vers elle.
Toucher une autre icône change de cible, retoucher la même lâche le verrou. Quand une pièce est arrachée, le
verrou passe à la plus proche. Le verrou reste facultatif : sans lui, les coups vont à la pièce la plus
proche. Au clavier : A et F pour changer de pièce, V pour lâcher.

1. Taper une pièce jusqu'à ce qu'elle brille et branle : son icône devient jaune.
2. S'approcher et appuyer sur **ARRACHER**.
3. Appuyer sur **LANCER** pour la lui renvoyer : ça abîme une autre pièce, et ça l'assomme s'il ne l'a pas été juste avant.

| Pièce | Ce qu'elle lui permet | Une fois arrachée |
|---|---|---|
| Trompe | aspirer le héros, puis le recracher par la cuve | plus d'aspiration, il attaque plus souvent |
| Queue-plumeau | balayer derrière lui, garder l'équilibre | il tourne mal et s'étale après chaque charge |
| Cuve à colis | tirer des colis (ronds rouges au sol) | plus de tir, mais allégé donc plus rapide |
| Une patte | charger et piétiner | il boite et sa charge part de travers |
| Les deux pattes | | il rampe, tire plus de colis et donne des coups de boule |

Bon à savoir : sauter évite le piétinement ; une charge dans une maison l'assomme ; taper la trompe
pendant qu'il aspire fait plus mal ; lui faire avaler une de ses pièces, encore plus. Quand il n'a plus
rien, son noyau s'enfuit : un seul coup suffit, et sa batterie faiblit. Avec la camionnette, les pièces
partent toutes seules, et au niveau 50 il ne dure que quelques secondes.

### Le char mécanique

![Deux chars mécaniques](docs/char.png)

NORMA a commandé ses chars au rayon jouets : fer-blanc, gros phares ronds, canon minuscule et une clé dans le dos, qui
tourne plus vite quand il roule. Ses tirs et sa résistance n'ont pas changé.

### L'armée géante

Le bouton **Armée géante** du menu met le héros, au niveau 60, face à toute l'armée de NORMA dans la
Grande Plaine : 20 régiments de 120 automates, chacun derrière l'étendard de son service, et 6 chars.

- Un coup chargé en envoie des centaines ; sprinter dans les rangs, ou les traverser sur la planche, suffit aussi.
- Un régiment réduit à moins d'un tiers s'enfuit.
- Le sol de la plaine s'arrache, route comprise. Les trous restent jusqu'à la fin de la partie.
- L'effectif suit le réglage des débris : 1 440, 2 400 ou 3 600 automates.

![Le résultat](docs/armee-balayee.png)

### Les bâtiments à métier

![La caserne de pompiers](docs/metier-caserne.png)
![Le commissariat](docs/metier-commissariat.png)
![L'hôpital](docs/metier-hopital.png)
![L'église](docs/metier-eglise.png)
![Le garage](docs/metier-garage.png)
![La station essence](docs/metier-station.png)
![La centrale électrique](docs/metier-centrale.png)

Sept lieux se reconnaissent à leur fonction. L'église, le garage et la station essence sont au hameau, la caserne et le
commissariat au village, l'hôpital et la centrale au fond de la ville. Le commissariat et la centrale appartiennent à NORMA,
les autres aux habitants.

Ils sont faits des mêmes blocs que les maisons, donc ils cassent, basculent et s'écroulent pareil. Les tours rondes sont des
blocs tournés et ajustés un par un. Enseignes, portes, cloche et gyrophares sont accrochés à des blocs : ils se décrochent
quand plus de la moitié sont cassés, ou partent avec le pan qui les porte. Les pompes à essence explosent comme les caisses rouges.

![Le clocher bascule](docs/metier-chute-eglise.png)
![La centrale s'écroule](docs/metier-chute-centrale.png)
![L'enseigne de la police se décroche](docs/metier-chute-enseigne.png)

Tout est dans `scripts/metiers.gd` : `FICHES` (le catalogue), `PLACES` (où ils sont sur la carte), et une fonction de
construction par bâtiment. `monde.pose_metier("eglise", x, z, quart)` en pose un ; il ne tourne que par quarts de tour.

### Neuf modèles de maisons

![Un hameau fait avec les neuf modèles](docs/maisons-hameau.png)

| | | |
|---|---|---|
| ![Chaumière](docs/maison-chaumiere.png) La chaumière et son puits | ![Colombages](docs/maison-colombages.png) La maison à colombages | ![Chalet](docs/maison-chalet.png) Le chalet enneigé |
| ![Ferme](docs/maison-ferme.png) La ferme : grange et silo | ![Moulin](docs/maison-moulin.png) Le moulin, dont les ailes tournent | ![Villa](docs/maison-villa.png) La villa et sa piscine |
| ![Pilotis](docs/maison-pilotis.png) La cabane sur pilotis | ![Champignon](docs/maison-champignon.png) La maison champignon | ![Maisons de ville](docs/maison-rangee.png) Les maisons de ville |

Elles se posent dans l'éditeur : « Bâtiments », rubrique « Maisons ». Aucune n'est placée d'avance dans le monde. Elles appartiennent aux
habitants, et se cassent bloc par bloc : faucher les poteaux de la cabane la fait tomber tout entière.

![La cabane perd ses poteaux](docs/maison-chute.png)

Une fonction par modèle dans `scripts/maisons.gd`, et une fiche marquée `"maison": true` dans `Metiers.FICHES`, qui l'ajoute toute seule à la
palette. Les identifiants ne doivent plus changer : les cartes enregistrées s'y réfèrent.

### Les structures à casser

| Avant | Après un coup |
|---|---|
| ![Le château d'eau et sa vague](docs/casse-chateau_eau.png) Le château d'eau et sa vague | ![En action](docs/casse-chateau_eau-chute.png) |
| ![Les dominos géants](docs/casse-dominos.png) Les dominos géants | ![En action](docs/casse-dominos-chute.png) |
| ![Le bowling géant](docs/casse-bowling.png) Le bowling géant | ![En action](docs/casse-bowling-chute.png) |
| ![La grande roue](docs/casse-roue.png) La grande roue | ![En action](docs/casse-roue-chute.png) |
| ![Le distributeur de boules de gomme](docs/casse-distributeur.png) Le distributeur de boules de gomme | ![En action](docs/casse-distributeur-chute.png) |
| ![Le stand de feux d'artifice](docs/casse-artifices.png) Le stand de feux d'artifice | ![En action](docs/casse-artifices-chute.png) |

Elles se posent dans l'éditeur : « Bâtiments », rubrique « À casser ». Aucune n'est placée d'avance dans le monde.

![Dans l'éditeur](docs/editeur-casse.png)

- La vague pousse ennemis, objets et héros, et peut faire tomber un domino. La boule, la roue et les fusées qui se trompent de sens cassent ce qu'elles touchent.
- Les dominos tombent dans le sens du coup : l'un après l'autre, chacun attend que le précédent le touche. Le dernier mesure 16 mètres.
- La boule et la roue roulent en suivant le relief, au plus 14 secondes. Un coup les renvoie.
- Dans une partie sauvegardée, une attraction déjà partie ne se rejoue pas.

Les modèles sont dans `scripts/amusements.gd`, leurs réactions dans `scripts/surprise.gd` (avec `roulant.gd`, `vague.gd`, `billes.gd`, `feux.gd`). Pour en ajouter une :
une fiche marquée `"surprise": true` dans `Metiers.FICHES`, une fonction qui pose ses blocs, et un cas dans `Surprise`. Essais : `attractions`, `captures-attractions`.

### Les tours sur pilotis

| La tour | Ses pieds | Le dernier pied vient de lâcher |
|---|---|---|
| ![Tour de bric et de broc](docs/tour_broc.png) La tour de bric et de broc : 12 pieds en bois, 48 m | ![Ses pieds](docs/tour_broc-pieds.png) | ![Sa chute](docs/tour_broc-chute.png) |
| ![Tour de guet](docs/tour_guet.png) La tour de guet : 9 pieds en brique, 43 m | ![Ses pieds](docs/tour_guet-pieds.png) | ![Sa chute](docs/tour_guet-chute.png) |
| ![Tour des archives](docs/tour_archives.png) La tour des archives : 20 pieds en béton, 51 m | ![Ses pieds](docs/tour_archives-pieds.png) | ![Sa chute](docs/tour_archives-chute.png) |
| ![Gratte-ciel de NORMA](docs/tour_siege.png) Le gratte-ciel de NORMA : 36 pieds en acier, 74 m | ![Ses pieds](docs/tour_siege-pieds.png) | ![Sa chute](docs/tour_siege-chute.png) |

Elles se posent dans l'éditeur : « Bâtiments », rubrique « Tours sur pilotis ».

![Dans l'éditeur](docs/editeur-tours.png)

- **La tour tient tant qu'il lui reste un pied.** Un bloc cassé emporte son pied entier. Couper la base d'un grand coup horizontal ne suffit pas : seuls les pieds touchés partent. On ne peut pas non plus la soulever.
- Elle penche vers le côté où il manque des pieds, et c'est là qu'elle tombe : on choisit donc un peu où elle s'abat.
- Des gardes arrivent en parachute au premier pied, puis à chaque tiers, sept au plus autour du héros. Roquettes et mitrailleurs seulement aux niveaux élevés. `Batiment.gardes = false` les éteint, pour une base qui a déjà les siens.
- Au dernier pied : 1,3 seconde de craquements et une zone rouge au sol, puis la chute. Rester dessous blesse et projette le héros, une fois.
- La vague de fin du monde du météore balaie tous les pieds d'un coup.
- Une partie sauvegardée retient les pieds cassés.

Les modèles sont dans `scripts/perchees.gd`, la règle des pieds dans `scripts/pilotis.gd`. Pour en ajouter une : une fiche marquée `"perchee": true` dans
`Metiers.FICHES`, et une fonction qui commence par `_pattes`. `Batiment.nb_pieds()`, `pieds_debout()` et les signaux `pied_casse` et `cede` servent aux bases. Essais : `pilotis`, `captures-pilotis`.

### Les défis de destruction

Six petites cartes à part, faites pour être recommencées. On les lance par « Défis » au menu, ou au stand « CASSE-TOUT » du hameau.

| Le choix du défi | Le stand du hameau |
|---|---|
| ![Le choix](docs/defis-choix.png) | ![Le stand](docs/defis-stand.png) |
| **L'écran de chargement** | **L'annonce** |
| ![Chargement](docs/defis-chargement.png) | ![Annonce](docs/defis-annonce.png) |
| **Une médaille** | **Sans déranger personne** |
| ![Résultat](docs/defi-un-coup-resultat.png) | ![Résultat](docs/defi-voisins-resultat.png) |

| Défi | Règle | Niveau prêté | Bronze | Argent | Or |
|---|---|---|---|---|---|
| **Un seul coup** | Un coup, le reste tombe tout seul | 23 | 20 % | 55 % | 90 % |
| **Table rase** | Une minute pour faire monter la facture | 40 | 400 000 € | 700 000 € | 1 000 000 € |
| **Les voisins dorment** | Raser les six tours grises en 2 min 30, sans abîmer les maisons | 23 | 50 blocs au plus | 20 | 3 |
| **Trois bombes** | Trois bombes, pas de poings | 12 | 45 % | 70 % | 90 % |
| **Le déménageur** | Trois maisons à soulever et à jeter | 55 | 40 % | 60 % | 80 % |
| **Météorite polie** | Une seule chute : part de NORMA tombée, moins celle des voisins | 60 | 40 | 70 | 90 |

| La carte | En jeu |
|---|---|
| ![Un seul coup](docs/defi-un-coup.png) Un seul coup | ![En jeu](docs/defi-un-coup-jeu.png) |
| ![Table rase](docs/defi-table-rase.png) Table rase | ![En jeu](docs/defi-table-rase-jeu.png) |
| ![Les voisins dorment](docs/defi-voisins.png) Les voisins dorment | ![En jeu](docs/defi-voisins-jeu.png) |
| ![Trois bombes](docs/defi-trois-bombes.png) Trois bombes | ![En jeu](docs/defi-trois-bombes-jeu.png) |
| ![Le déménageur](docs/defi-demenageur.png) Le déménageur | ![En jeu](docs/defi-demenageur-jeu.png) |
| ![Météorite polie](docs/defi-meteorite.png) Météorite polie | ![En jeu](docs/defi-meteorite-jeu.png) |

- Un tour de caméra montre la carte (toucher l'écran le passe), puis « 3, 2, 1 ». « Recommencer » saute le tour.
- La force est prêtée, donc rien ne se gagne ni ne se perd pendant un défi. Un coup dans le vide ne compte pas.
- À la fin, on attend que tout ait fini de tomber : ce qui s'écroule encore compte.
- Le bronze rapporte 40 pièces, l'argent 60 de plus, l'or encore 100 et un point de muscle, une fois par partie. Le stand les paie.
- Lancé du stand, un défi range la partie et la rend telle quelle au retour.

Les cartes s'ouvrent dans l'éditeur, par le sélecteur. F5 lance le défi avec ses règles. Seul un défi retouché est gardé dans `monde.json` ; les autres suivent les mises
à jour du jeu. Un portail posé dans un défi n'y apparaît pas.

![Un défi dans l'éditeur](docs/editeur-defi.png)

Dans le code : `scripts/defis.gd` (la liste, les règles, les médailles : c'est ici qu'on règle), `terrain_defi.gd` (le déroulement), `sol_defi.gd`, `defis_vue.gd` (l'écran),
`guichet.gd` (le stand) et `chargement.gd` (l'écran de chargement, réutilisable). Pour un défi de plus : une ligne à la fin de `Defis.LISTE` et sa carte dans `cartes/defis/`.
Essais : `defis`, `defis-editeur`, `defis-mesure ID` (un robot joue de plein de façons, pour régler les médailles), `captures-defis`.

### Les arches

Une arche mène d'une carte à l'autre, avec un court chargement. On garde son niveau, ses pièces, ses muscles et ses quêtes, et chaque carte reste telle qu'on l'a laissée.

| Chutt, au bout de la forêt | La porte de Normopole, au fond des lavandes |
|---|---|
| ![Chutt](docs/arche-chutt.png) | ![Normopole](docs/arche-normopole.png) |

| Morneville, dans Normopole, près du siège | La course-poursuite, encore barrée |
|---|---|
| ![Morneville](docs/arche-morneville.png) | ![Course-poursuite](docs/arche-poursuite.png) |

| Arche | Où | Pour passer |
|---|---|---|
| Vallée des cascades | à l'ouest du hameau | rien |
| Course-poursuite | à l'entrée de la Grande Plaine | terminer les deux courses de planche |
| Chutt | au bout de la forêt des Chuchotis | ouvrir le pont |
| Normopole, la dernière région | derrière le réveil enterré, au fond des lavandes | démolir la grande antenne ; ouverte d'emblée en partant du niveau 23 ou plus |
| Morneville | à Normopole, à droite du siège de NORMA | ouvrir le grand escalier ; niveau 35 conseillé |

Les arches se déplacent dans l'éditeur. Dans le code : `Mondes` (où elles mènent), `Portail.verrou` (ce qui les barre), `Monde.accueille` (ce qui se passe en arrivant). Essais : `voyages`, `rampes`, `captures-voyages`.

### La course-poursuite

Bouton **Course-poursuite** du menu, ou l'arche à l'entrée de la Grande Plaine, barrée tant que les deux courses de planche ne sont pas terminées. On revient ensuite devant l'arche, sans avoir rien perdu. L'**Hippopotanorme**, un broyeur de NORMA haut comme un immeuble, avale la masse d'Ibrek et se lance derrière lui. Il reste la planche, et deux kilomètres et demi de route. Une course dure un peu moins de deux minutes.

| Elle arrive | Le village, vu de face |
|---|---|
| ![L'Hippopotanorme](docs/poursuite-presentation.png) | ![Le village](docs/poursuite-village.png) |
| **La forêt et ses écrous géants** | **La zone grise** |
| ![La forêt](docs/poursuite-foret.png) | ![La zone grise](docs/poursuite-zone-grise.png) |
| **Le canyon** | **Croqué !** |
| ![Le canyon](docs/poursuite-canyon.png) | ![Croqué](docs/poursuite-croque.png) |
| **Elle saute aussi** | **Le duel** |
| ![Le saut](docs/poursuite-saut.png) | ![Le duel](docs/poursuite-duel.png) |

- **Les commandes** : la planche accélère toute seule. Deux flèches, **SAUT**, **TURBO**. Sans doigt sur les flèches, elle suit doucement la route.
- **Les pièces** montrent le bon chemin et rechargent le turbo. Les chevrons jaunes le remplissent d'un coup.
- **Six tronçons** : la campagne, le village, la forêt, la zone grise, le canyon, le grand saut. Au village et dans la zone grise, la caméra se retourne et montre la bête qui broie tout ; des panneaux « ! » en bas disent d'où viennent les obstacles.
- **Ce qui freine** : voitures, bennes, troncs couchés (à sauter), et les écrous géants qu'elle crache (un disque rouge dit où ils tombent). Clôtures, caisses et bottes de paille volent en éclats sans gêner.
- **Croqué**, on repart au début du tronçon, décor remis à neuf.
- **À la fin**, elle rate son saut et reste accrochée au bord du ravin : trois coups, dont le premier lui fait recracher la masse.
- **Médailles** : or sans se faire croquer, argent jusqu'à deux fois, bronze à l'arrivée. Le meilleur temps et le plus de pièces sont gardés. Le niveau 12 est prêté, et la partie en cours n'est pas touchée.

Dans le code : `scripts/poursuite.gd` (le parcours, l'allure de la bête par tronçon, les médailles : c'est ici qu'on règle), `terrain_poursuite.gd` (le déroulement), `hippopotanorme.gd` (la bête), `camera_poursuite.gd`, `poursuite_vue.gd` (l'écran).
Essais : `poursuite`, `poursuite-mesure ADRESSE`, `captures-poursuite`.

### Les maisons habitées

Au hameau et au village, les maisons à **drapeau vert** sont habitées. Tout le reste est à NORMA : les baraques grises au
toit rouge, les antennes, la ville, le siège. Là, on casse sans remords.

| Drapeaux verts et baraque grise | Il lève sa masse au mauvais endroit |
|---|---|
| ![Le hameau et ses drapeaux](docs/voisins-drapeaux.png) | ![On y habite](docs/voisins-alerte.png) |
| **Les réparations** | **Les prix quand ils sont fâchés** |
| ![Réparations](docs/voisins-reparations.png) | ![Le magasin plus cher](docs/voisins-magasin.png) |

Abîmer une maison habitée a trois conséquences, en proportion de ce qui est cassé :

- **Des réparations** : 15 pièces pour une maison en bois, 40 pour une en brique. S'il n'a pas assez, il doit le reste, et
  les pièces suivantes y passent d'abord.
- **De la colère** : 22 points par maison, sur 100. Les prix du magasin montent de 25 % dès 10 points, 50 % dès 40 et
  100 % dès 70. Une petite tête sous la bourse montre leur humeur.
- **Rien à gagner** : ni expérience, ni pièces cachées dans les murs.

Pour se faire pardonner : renvoyer un ennemi (3 points, 9 pour un char), sauver un chaton (15), réussir une livraison fragile (10),
démonter le Tamanorme (30) ou offrir des **galettes** à l'épicerie (25). Quand un chaton attend sur le toit, le premier cinquième de la maison est
pardonné. Ce que cassent les ennemis n'est jamais reproché au héros, même quand ça s'écroule plus tard.

Tout se règle en haut de `scripts/voisinage.gd`. Un bâtiment est à NORMA sauf si `camp` vaut `Casse.Camp.VILLAGE`. Les maisons
cassées ne sont pas encore reconstruites, même réparations payées.

### Les camps de NORMA

![Un camp de NORMA](docs/camp-2.png)

Quatre camps occupent la Grande Plaine. Une machine à dépression y **avale les couleurs du pays** : herbe, terre et maisons sont
grises tout autour, et les habitants sont partis.

| Camp | Niveau conseillé | Ce qu'il y a dedans |
|---|---|---|
| Le guichet des loyers | 5 | 3 baraques en bois, 1 mirador |
| La salle d'attente | 12 | 3 bâtiments en brique, 1 mirador, une **tour de guet** sur 9 pieds |
| La scierie | 16 | 4 bâtiments en bois, 2 miradors, une tour de guet, au bord de la grande forêt |
| L'usine à gris | 20 | 4 bâtiments en béton, 2 miradors, la **tour des archives** sur 20 pieds |

- **Pour libérer un camp**, il faut raser ses bâtiments et sa machine. Les pastilles du haut de l'écran montrent ce qu'il reste.
- **La sirène** sonne cinq secondes après qu'un garde a repéré Ibrek, et appelle deux vagues de renforts. Casser les miradors
  avant l'empêche.
- **La couleur revient** par une grande vague qui part du centre. Les murs restants et les clôtures tombent, des maisons
  colorées poussent, les habitants rentrent chez eux et un arc-en-ciel se lève.
- Un camp libéré donne des pièces et des points de muscle, et devient une **borne de remontage**.

**Le défi des pilotis.** Une tour ne tombe qu'une fois tous ses pieds cassés, et dans un camp elle se défend dès le premier :
des colis tombent de ses trappes, annoncés par un rond rouge, de plus en plus vite, et des soldats sautent en parachute.
Sortir de dessous suffit pour souffler, et les pieds cassés le restent. Un colis écrase aussi les soldats, et fait valser le
carton de quelqu'un qui s'y cachait. Les pieds restants s'affichent sous les pastilles.

| Sous la tour | Elle tombe |
|---|---|
| ![Un colis arrive](docs/camp-tour-colis.png) | ![La chute](docs/camp-tour-chute.png) |

| La sirène | La vague de couleur | Le camp libéré |
|---|---|---|
| ![La sirène](docs/camp-sirene.png) | ![La vague](docs/camp-vague.png) | ![Libéré](docs/camp-libre.png) |

Les gardes sont des jouets vides, comme tous les soldats de NORMA. Les maisons qui reviennent portent le drapeau vert : les
casser fâche les habitants. Le carnet de quêtes compte les camps libérés ; ils sont de nouveau gris à la partie suivante.

La défense de la tour se règle dans `scripts/defense_tour.gd`, et sa dureté dans la case `tour` de chaque camp.

Pour ajouter un camp, une ligne suffit dans la table `LIEUX` de `scripts/camps.gd`.

### Les grands barrages

Trois barrages de NORMA ferment la suite de l'histoire : le premier devant la Grande Plaine, les deux autres à Normopole. Aucune Force ne les casse : il faut un
équipement gagné en avançant. Un panneau montre l'objet, en gris tant qu'il manque, en couleur une fois gagné.

| Barrage | Mur | Équipement | Où le gagner | Derrière |
|---|---|---|---|---|
| Le pont de la plaine | paperasse refusée | le tampon géant | raser les deux agences de NORMA, dans le vallon (étape de la première mission) | la Grande Plaine |
| Le tunnel de la ville | rideau de fer | la griffe du Tamanorme | démonter le Tamanorme | la ville |
| Le grand escalier | verre blindé | la voix de Philomène | sauver Chutt | le siège de NORMA |

L'équipement pend à la ceinture d'Ibrek. Il est gardé avec la partie, comme les barrages ouverts. Tant qu'un barrage est fermé, la suite
n'est pas sur la carte : ni saut, ni planche, ni vol, ni détour par la plaine. En jeu libre, partir du niveau 12, 23 ou 34
donne un, deux ou trois équipements ; les murs restent à ouvrir. Le Cataclysme et les modes à part ont tout ouvert.
Règles et textes : table `LIEUX` de `scripts/barrages.gd`.

| Il manque quelque chose | L'équipement fait son numéro |
|---|---|
| ![Le pont muré](docs/barrage-1.png) | ![Approuvé](docs/barrage-ouvre-1-3.png) |
| ![Le rideau de fer](docs/barrage-2.png) | ![Les coups de griffe](docs/barrage-ouvre-2-1.png) |
| ![L'escalier derrière la vitre](docs/barrage-3.png) | ![Le verre éclate](docs/barrage-ouvre-3-4.png) |

### Les grottes barrées

Cinq collines de l'ouest ont une bouche de pierre, fermée par une matière. On les voit bien avant de pouvoir y entrer : une
colonne de lumière monte derrière, et un panneau à cadenas dit en rouge ce qu'il manque, en vert qu'on peut y aller. Une fois
le mur cassé, on entre à pied. Derrière un court chargement, c'est une vraie grotte, avec une épreuve, puis une salle du
trésor et une arche qui ramène devant l'entrée.

| Grotte | Où | Matière | Ce qu'il faut | Dedans | Cadeau |
|---|---|---|---|---|---|
| Le jardin de pépé | derrière la ferme, à l'ouest | brique | Force 60 | **plateforme** : pots de fleurs, champignons qui font rebondir | 2 points de muscle |
| La réserve de jouets | à gauche du vallon | pneus | la griffe : démonter le Tamanorme | **trois vagues** de soldats jouets | 2 points de compétence, un chaton |
| La source aux canards | à gauche, au milieu du vallon | béton | Force 200 | **course en planche** sur une rivière souterraine, contre un canard mécanique | 3 points de muscle |
| Le dernier arc-en-ciel | à gauche, au fond du vallon | fadamantium | la couleur : faire tomber un étage de Morneville, ou le grand rouleau | **plateforme** : dalles qui s'allument une couleur sur deux, manège | 4 points de muscle |
| Le hangar secret | au bout du vallon | acier | Force 500 | **quatre vagues**, avec les gros modèles | 5 points de compétence |

- **Plateforme** : tomber à l'eau ne coûte pas de vie, on repart du dernier replat, celui dont la lanterne est allumée.
- **Vagues** : les grilles se ferment derrière lui et s'ouvrent à la dernière tête sautée. Un burger tombe entre deux vagues.
- **Course** : le canard met 62 secondes. Devant lui, le trésor ; sous 54 ou 46 secondes, des pièces en plus. On la recommence
  autant qu'on veut, et la planche est prêtée à qui ne l'a pas encore.
- On ne vole pas dans une grotte, et la planche reste rangée au-dessus des gouffres.

Les seuils de Force sont ceux du coup horizontal. La griffe et la couleur restent acquises d'une partie à l'autre ; les
grottes, elles, se referment à chaque nouvelle partie. Ni les explosions, ni la grimpe, ni la planche n'en passent le mur, et
on peut monter sur la colline et en faire le tour. La pause donne la liste : celles déjà trouvées par leur nom, les autres par l'endroit où chercher.

| Le jardin de pépé | Son trésor |
|---|---|
| ![De pot en champignon](docs/grotte-0.png) | ![Les haltères de pépé](docs/grotte-tresor-0.png) |
| **La réserve de jouets** | **Son trésor** |
| ![Les vagues de soldats](docs/grotte-1.png) | ![Le livre et le chaton](docs/grotte-tresor-1.png) |
| **La source aux canards** | **Son trésor** |
| ![La course contre le canard](docs/grotte-2.png) | ![Les bains](docs/grotte-tresor-2.png) |
| **Le dernier arc-en-ciel** | **Son trésor** |
| ![Les dalles de couleur](docs/grotte-3.png) | ![Le bocal](docs/grotte-tresor-3.png) |
| **Le hangar secret** | **Son trésor** |
| ![L'arène de NORMA](docs/grotte-4.png) | ![Le prototype](docs/grotte-tresor-4.png) |

| Les bouches de pierre, dehors | |
|---|---|
| ![Des légumes géants](docs/abords-1.png) | ![Des cubes géants](docs/abords-2.png) |
| ![Deux cascades](docs/abords-3.png) | ![Des cristaux](docs/abords-4.png) |
| ![Un portique de NORMA](docs/abords-5.png) | ![Le mur cassé, on entre](docs/passage-entree.png) |
| ![Les pneus renvoient le coup](docs/passage-rebond.png) | ![La liste, dans la pause](docs/passages-liste.png) |

Pour s'y retrouver dans le code : `passages.gd` (les murs, les clés, la forme des collines dans `colline`), `abords.gd` (les
bouches de pierre), `grotte.gd` (la carte d'une grotte, table `FICHES`), `caverne.gd` (sol, parois et voûte d'après un plan),
`escalade.gd`, `vagues.gd` et `glisse.gd` (les épreuves, chacune avec sa table en tête) et `tresors.gd`. Après avoir déplacé
une entrée, relancer `godot --headless --path . -- relief`.

### Chutt, le village qui chuchote

Une arche y mène, tout au bout de la Grande Plaine. Ou le bouton **Chutt** du menu, niveau 12, avec la masse. Le premier des villages coupés du monde : personne n'y parle plus fort
qu'un murmure, de peur de réveiller le **Dormeur**, là-haut sur la butte. NORMA lui a pris sa voix, et son **rouge** :
toits, lampions et fraises sont gris.

- **Casser sans bruit.** Philomène, diva à la retraite, ne parle que par ardoise. Elle glisse un oreiller sur la masse :
  les sons sont étouffés et les onomatopées chuchotent. Chaque coup remplit la jauge de **bruit**, le silence la vide.
  Le sprint et les murs qui tombent s'entendent aussi, les pouvoirs encore plus.
- **La cloche couvre tout.** Toutes les douze secondes elle sonne pendant quatre secondes : le bouton CASSER s'entoure
  d'un halo, c'est le moment de taper fort. Si le clocher tombe, plus de cloche.
- **Trop de bruit** : la couleur d'une maison est mangée, et des automates descendent voir.
- **Quatre cornets, puis deux centraux d'écoute**, et la vérité : le Dormeur est une **oreille géante** de NORMA. Là, tout
  s'inverse. Il faut faire le plus de vacarme possible : jauge pleine, elle devient sourde et souffre trois fois plus.
  Ses « CHUT ! » s'annoncent par une zone rouge ; les sacs de sable en protègent.
- **Le portrait de Norma** n'a pas de visage, et Ibrek le rate à chaque fois. Il a toujours une excuse.
- **L'horloge** du village a été réparée par quelqu'un qu'Odile connaît bien.
- À la fin, Philomène chante, le rouge revient, et tout le village hurle.

| Le village sans son rouge | La jauge de bruit et l'oreiller |
|---|---|
| ![Chutt](docs/chutt-village.png) | ![La rue](docs/chutt-rue.png) |
| **Pendant la cloche** | **Trop de bruit** |
| ![La cloche](docs/chutt-cloche.png) | ![Une couleur mangée](docs/chutt-reveil.png) |
| **Philomène et son ardoise** | **L'horloge** |
| ![Philomène](docs/chutt-ardoise.png) | ![L'horloge](docs/chutt-horloge.png) |
| **L'Oreille** | **Raté** |
| ![L'Oreille](docs/chutt-oreille.png) | ![Le portrait](docs/chutt-portrait.png) |
| **Le rouge est revenu** | **Bilan** |
| ![Le rouge](docs/chutt-fin.png) | ![Bilan](docs/chutt-bilan.png) |

### Morneville, la ville grise

Une arche y mène, à droite du siège de NORMA (niveau 35 conseillé). Ou le bouton **Morneville** du menu. NORMA y a bâti la ville idéale : quatre niveaux empilés, tout en gris, en tôle et en
béton. Il faut la faire tomber en entier.

- **On s'y sent minuscule**, comme à pied dans New York : des rues étroites au fond de canyons de vingt étages, des tours
  de plus de cent mètres à l'entrée, un plancher de ville au-dessus de la tête, et d'autres tours dans la brume. La caméra
  voit plus large et peut lever les yeux.
- **Personne n'y habite.** Les passants sont des jouets mécaniques en fer-blanc, avec un socle, un cou en ressort et une clé
  qui tourne dans le dos. Cassés, il n'en sort que des ressorts, des boulons et des engrenages.
- **On la croirait vivante**, mais ce n'est que de la tôle. Une **grande pompe** bat au milieu de chaque étage, des
  veines annelées avalent le long des façades et des piliers, la lumière des fenêtres monte en vagues au même rythme, les
  soufflets des toits respirent et les rues soufflent. Le pouls s'emballe quand un étage gronde, a des ratés quand on
  casse les pompes, et s'arrête avec le dernier étage.
- **Ce que les tours cachent n'est pas dessiné.** Chaque tour, chaque plancher bouche la vue comme un vrai mur, et le jeu
  saute ce qu'il y a derrière. Le masquage suit la casse : une tour trouée ou tombée ne cache plus rien. Une tour intacte
  fait aussi une ombre simplifiée, identique à l'œil.
- **Le fadamantium** : chaque étage repose sur quatre piliers dans ce métal si fade que rien ne l'entame. Ni les poings
  du niveau 60, ni la météorite, ni le sprint. Il lui faut de la **couleur**.
- **Les couleurs sont en haut.** Bombes de peinture (à lancer avec le bouton BOMBE, trois en poche au plus) et rouleaux
  jetables (deux coups) attendent dans les étages : la réserve « Couleurs confisquées » du troisième, l'école, le parc,
  le musée, quelques toits. Une colonne de lumière les signale. Une bombe ou un coup de rouleau casse un pilier.
  Elles reviennent après un moment, et descendent avec leur étage s'il tombe.
- **Trois piliers sur quatre**, et l'étage gronde quatre secondes. La zone rouge montre où il va tomber : cours. Il descend
  avec ses immeubles, ses bancs et ses gardes, entraîne tous les étages du dessus, et écrase ce qu'il y a dessous.
- **Tout le reste casse comme d'habitude**, planchers compris : deux plongeons au même endroit ouvrent un trou.
- **La couleur revient** dans le ciel, le sol et les ombres à chaque étage tombé.
- **On monte** par deux longues rampes, ou par six ascenseurs au milieu de l'avenue, deux par étage. Au troisième,
  ascenseur obligatoire : l'escalier plaisait. Au rez-de-chaussée le Stock, puis les Bureaux, les Logements et la
  Direction. Six salles où entrer : l'entrepôt, l'espace ouvert, le musée du gris, la cantine, l'école du silence et la réserve.
- À gauche de l'écran, la ville en petit : quatre piliers par étage, colorés quand ils sont cassés. Le point jaune, c'est toi.

Deux départs : **niveau 35**, sans couleur, pour aller la chercher ; ou **niveau 60**, avec le grand rouleau. Une fois la
ville par terre, M. Plinthe envoie la facture.

| L'arrivée | La réserve des couleurs |
|---|---|
| ![Arrivée](docs/ville-entree.png) | ![Couleurs](docs/ville-couleurs.png) |
| **Au fond du canyon** | **La grande pompe** |
| ![Avenue](docs/ville-avenue.png) | ![Pompe](docs/ville-pompe.png) |
| **Les passants, des jouets à clé** | **Ce qu'il y a dedans** |
| ![Passants](docs/ville-automates.png) | ![Ressorts](docs/ville-ressorts.png) |
| **Trois piliers cassés : cours !** | **L'étage tombe** |
| ![Cours](docs/ville-gronde.png) | ![Chute](docs/ville-chute.png) |
| **La ville par terre** | **La facture** |
| ![Fin](docs/ville-fin.png) | ![Facture](docs/ville-facture.png) |
| **Les deux départs** | **Bilan** |
| ![Menu](docs/ville-menu.png) | ![Bilan](docs/ville-victoire.png) |

### Le but

Devenir niveau 12, démonter le Tamanorme, abattre l'antenne du vallon, libérer les quatre camps, faire tomber la grande antenne, puis passer l'arche de Normopole : l'antenne du faubourg, celle de la ville, et le siège de NORMA. Une
flèche jaune montre la prochaine cible. Des chatons attendent sur certains toits : quand le bâtiment
tombe, ils descendent en ombrelle, et c'est compté. De loin, ils te suivent du regard et te font signe de la patte.

![Les chatons : trois robes, Chouquette et son grelot, l'ombrelle et la fête](docs/chats.png)

![Chouquette, le chaton de mamie Josette](docs/chouquette.png)

**Plus de vie : ressort à plat.** Ibrek ralentit tic par tic, se fige, puis tombe en pièces. L'écran se referme en rond, et
le monde **revient à la dernière sauvegarde** : ce qui a été cassé, gagné ou réussi depuis est perdu. Ses morceaux se rassemblent
alors à la dernière **borne de remontage** passée, et une main mécanique tourne sa clé. Toucher l'écran accélère la scène.

| Il tombe en pièces | On le remonte |
|---|---|
| ![Ibrek en pièces](docs/panne.png) | ![La borne tourne sa clé](docs/remontage.png) |

Les bornes s'allument quand on passe à côté : au départ, à l'entrée du village, au chantier, au centre-ville, devant le siège, dans
la plaine et au pied du mont Bobo. Chaque étage atteint à Morneville et chaque camp libéré en ajoute une.

![Une borne de remontage](docs/reprise.png)

**Les sauvegardes sont automatiques** : toutes les deux minutes, et à chaque étape. Une étape, c'est une borne allumée, un camp
libéré, une quête finie, un passage ouvert, une livraison réussie, une antenne ou le Tamanorme à terre, et dans la mission chaque
objectif, chaque baraque, chaque agence et chaque vague. Le mot « Sauvegardé » passe en bas de l'écran. Jamais pendant un
dialogue ou une cinématique.

Il y a une partie en cours par mode : première mission, jeu libre, Morneville et Chutt. **Continuer**, en haut du menu, la reprend,
même après avoir fermé le jeu. Relancer un mode déjà commencé demande avant d'écraser. L'armée géante, la planche, le duel contre le
Tamanorme et le Cataclysme se recommencent sans sauvegarde.

![Le jeu demande avant d'écraser une partie](docs/partie-en-cours.png)

Pour les développeurs : `scripts/sauvegarde.gd` explique comment ajouter une étape (`monde.sauvegarde.demande()`) ou un état à
retenir (`sauve()` et `charge(d)`). Une borne de plus : `monde.reprises.ajoute(position, "son nom")`.

**Les ennemis font mal du début à la fin.** Monter de niveau ne protège plus : seuls les points de Résistance et la
casserole comptent. Une rafale de cinq balles retire environ la moitié de la vie sans Résistance, un quart avec 8 points,
un dixième avec 25. Les bords de l'écran rougissent à chaque coup. Un seul coup ne met jamais K.-O. un héros en pleine
forme. Pour régler tout ça d'un coup : `NORMA` dans `heros.gd`.

### Réglages

Musique, bruitages, vibrations, ombres, trait d'encre, herbe épaisse, nombre de débris (140, 400 ou 600 à la fois) et
affichage des images par seconde. Si le jeu saccade : couper l'herbe épaisse, puis le trait d'encre (il fait dessiner
les objets deux fois), puis les ombres, puis réduire les débris.

### Mesurer mon téléphone

Le bouton vert du menu lance un banc d'essai de 3 minutes environ au plus. Il sert à choisir combien de
débris le jeu peut se permettre.

1. Couper l'économie d'énergie, puis toucher **Banc d'essai** et **Lancer la mesure**.
2. Ne plus toucher à rien. Les débris tombent en ville par paliers : 0, 60, 140, 260, 400, 600, 800,
   1 100, 1 500, 2 000. Chaque palier dure 9 secondes, dont 6 mesurées.
3. Le jeu recommence sans les ombres. Une série s'arrête dès que la moyenne passe sous 20 images par seconde.
4. Dans le tableau final, **Copier les chiffres** met tout dans le presse-papiers, avec le modèle du téléphone.

La **moyenne** est le nombre d'images par seconde. Le **creux** est la cadence tenue par 95 % des
images : s'il est bas alors que la moyenne est bonne, le jeu a des à-coups.

| Avant de lancer | Pendant | À la fin |
|---|---|---|
| ![Explication](docs/mesure-avant.png) | ![Mesure](docs/mesure.png) | ![Résultats](docs/mesure-resultats.png) |

Ces images viennent d'un ordinateur sans carte graphique : leurs chiffres ne disent rien d'un téléphone.

#### Mesures sur un Poco F7 (26 décembre 2026, écran à 60 Hz)

| Débris | Avec ombres : moyenne (creux) | Sans ombres : moyenne (creux) |
|---|---|---|
| 0 | 60 (50) | 60 (49) |
| 60 | 60 (50) | 60 (49) |
| 140 | 60 (50) | 60 (48) |
| 260 | 60 (46) | 60 (50) |
| 400 | 60 (49) | 60 (50) |
| 600 | 60 (46) | 60 (48) |
| 800 | 58 (39) | 60 (45) |
| 1 100 | 57 (40) | 60 (49) |
| 1 500 | 41 (28) | 46 (31) |
| 2 000 | 19 (11) | 19 (14) |

D'où les réglages du jeu : 400 débris en « normal », 600 en « énormément », 140 en « peu ».

## Limites connues

- Les dialogues n'ont pas encore été mesurés sur un vrai téléphone. Les voix sont du charabia fabriqué par le code.
- C'est un prototype : une première région entière, puis la dernière. Les régions du milieu n'existent pas encore, l'arche de Normopole les remplace.
- La première région n'a été parcourue que par des robots : sa durée est à mesurer avec de vrais joueurs, et sa fluidité sur un vrai téléphone.
- La fluidité n'a été mesurée que sur un téléphone, un Poco F7 (voir le banc d'essai).
- Le banc d'essai ne compte ni les combats ni les pans de mur qui tombent : une partie coûte un peu plus.
- La planche n'a été pilotée que par un robot, qui fait l'or sur les deux défis : les temps à battre restent à régler
  avec de vrais doigts.
- La fluidité avec le style bande dessinée n'a pas encore été mesurée sur un vrai téléphone.
- L'armée géante n'a jamais tourné sur un vrai téléphone : si elle saccade, baisser les débris réduit aussi l'effectif.
- Le vol à 300 m, les cratères géants et les bâtiments jetés n'ont pas encore été mesurés sur un vrai téléphone.
- Les soldats traversent les tremplins, les rochers et les arbres.
- Le Poco F7 a été mesuré avant l'ajout des pouvoirs, du sol arraché, de la plaine et de l'armée.
- L'équilibre entre force, résistance et vitesse n'a été essayé que par des robots.
- Chutt n'a été joué que par un robot : durée et difficulté pour un humain sont à régler.
- Morneville n'a été essayée que par des robots, et la chute d'un étage entier n'a pas été mesurée sur un vrai téléphone.
- Les défis de destruction n'ont été joués que par des robots : les médailles sont à régler avec de vrais doigts, et la fluidité de « Table rase » à mesurer sur un vrai téléphone.
- La course-poursuite n'a été courue que par un robot : sa difficulté est à régler avec de vrais pouces, et sa fluidité à mesurer sur un vrai téléphone.
- L'eau n'a été essayée que par des robots, et sa fluidité n'a pas encore été mesurée sur un vrai téléphone.
- Les ennemis ne contournent pas les bâtiments.
- La recherche n'a été essayée que par des robots : le nombre de renforts et les durées sont à régler avec de vrais doigts.
- Le Tamanorme n'a été réglé qu'avec un robot joueur, qui le démonte en 30 secondes environ sans jamais
  hésiter. Sa difficulté pour une vraie personne reste à vérifier.
- Le héros mécanique (environ 20 000 triangles) n'a pas encore été mesuré sur un vrai téléphone.
- Le Tamanorme (environ 4 600 triangles) et la nouvelle forêt non plus.
- Le nombre de débris choisi s'applique à la partie suivante.

## Développer

Le jeu utilise **Godot 4.8** (rendu Compatibility, moteur physique Jolt). Tout est construit par le
code, sauf la planche volante, les voitures, le mobilier de rue, les figurines, les arbres, le char, l'enclume, la camionnette et le Tamanorme, dessinés dans 3D Builds (`modeles/`).

| Fichier (`scripts/`) | Rôle |
|---|---|
| `puissance.gd` | les soixante niveaux, réglés sur douze crans, les armes et leur force : c'est ici qu'on règle l'équilibre |
| `garde_robe.gd` | l'écran d'équipement : essayage et comparaison (les chiffres viennent de `Heros.bilan`) |
| `carrure.gd` | les muscles, le caractère des armes, l'équipement et leurs effets |
| `batiment.gd` | blocs, solidité et calcul de ce qui n'est plus soutenu |
| `morceau.gd`, `destruction.gd` | pans qui tombent, débris, poussière, ondes de choc |
| `formes.gd` | les modèles, faits de formes simples, avec leur contour lissé pour le trait d'encre |
| `ombrages/` | le style bande dessinée : aplats et trame de points, trait d'encre, ciel, prairie et ombres de nuages, pas des soldats |
| `herbes.gd` | le gazon, les touffes et les fleurs : deux couches découpées en carrés qui suivent le héros |
| `automate.gd` | le héros mécanique : toutes ses poses, coudes et genoux, vérins, cape. `heros.gd` décide, lui dessine |
| `zones.gd` | zones d'effet : dessin au sol et volume touché |
| `montagne.gd` | le mont Bobo : plateaux, parcours, Caillou |
| `envol.gd`, `fardeau.gd` | voler et tomber en météorite ; soulever et jeter un bâtiment |
| `prises.gd`, `grimpe.gd` | échelles, grilles, lianes et cordes ; s'accrocher, grimper, se balancer |
| `grosses_attaques.gd` | obus, rafales et bombardements : annonces, durées, dégâts |
| `heros.gd`, `ennemi.gd`, `projectiles.gd`, `objet.gd` | personnages, tirs, décor cassable |
| `dialogue/repliques.gd` | les textes des scènes, les mines, les gros plans et les choix : c'est ici qu'on écrit |
| `dialogue/mines.gd` | les grimaces, une ligne de réglages chacune, et les décors des gros plans |
| `dialogue/portrait.gd`, `portrait_*.gd` | les visages : ressorts, yeux, bouche, larmes, puis un fichier par personnage |
| `dialogue/encre.gd` | le trait à l'encre, les aplats et la trame de points |
| `dialogue/scene_dialogue.gd`, `decor.gdshader` | la mise en scène : boîte de texte, cadrages, choix, fonds |
| `dialogue/illustration.gd` | les illustrations plein écran des moments imagés, dessinées par le code |
| `films_dialogue.gd` | les mêmes moments en cinématique 3D |
| `visee.gd` | le verrouillage d'une pièce |
| `machine.gd`, `piece.gd` | le Tamanorme (modèle, pièces, attaques) et les pièces qu'on porte et qu'on lance |
| `pouvoirs.gd` | les quatre pouvoirs : niveau, recharge, noms (leur effet est dans `heros.gd`) |
| `planche.gd` | la planche volante : élan, sauts, turbo, chocs, améliorations |
| `cascade.gd` | une falaise, son rideau d'eau, sa grotte et son coffre |
| `eau.gd`, `nage.gd` | les rivières et les lacs : lits, surface, poissons, coffres ; nager et plonger |
| `plaine.gd` | la Grande Plaine : relief, route, tremplins, tuyaux, forêt, boulons, défis |
| `defense_tour.gd` | la tour sur pilotis d'un camp : colis, soldats en parachute |
| `camps.gd`, `camp.gd` | les camps de NORMA : la liste, puis un camp (gardes, sirène, renforts, libération) ; `ombrages/camps.gdshaderinc` grise le sol et ramène la couleur |
| `recherche.gd`, `cachette.gd` | les étoiles, les renforts, qui voit le héros, l'oubli ; le carton pour se cacher |
| `armee.gd`, `soldat.gdshader` | l'armée géante : régiments, déroute, soldats qui marchent sur la carte graphique |
| `sol.gd` | le sol vallonné et creusable, avec un replat sous chaque bâtiment, découpé en dalles de 26 m refaites seulement si on les creuse |
| `monde.gd` | la carte, les objectifs, les chatons |
| `chaton.gd` | un chaton ou Chouquette : ses robes, ses poses et ses mouvements |
| `chutt.gd`, `sol_chutt.gd` | Chutt : plan, étapes, bruit, cloche, couleurs mangées et rendues |
| `oreille.gd`, `cornet.gd`, `chuchoteur.gd`, `poules.gd` | L'Oreille géante, les cornets, les habitants qui chuchotent, les poules en chaussons |
| `ville_grise.gd`, `sol_gris.gd` | Morneville : plan, points d'intérêt, règles, chute, pouls, couleur qui revient |
| `rouages.gd` | Ressorts, boulons et engrenages qui jaillissent des automates cassés, pour tout le jeu |
| `finesse.gd` | Ce qui est loin est dessiné plus simplement : bâtiments, trait d'encre, petits objets |
| `cachettes.gd` | Le masquage de ce que les tours et planchers de Morneville cachent, et leurs ombres simplifiées |
| `organes.gd`, `foule.gd` | Les veines, pompes et soufflets de Morneville ; ses passants (`ombrages/pouls.gdshaderinc` donne le rythme à tous) |
| `etage.gd` | un étage : dalles, rampe, ascenseur, piliers, grondement et chute |
| `couleurs.gd` | bombes et rouleaux de peinture |
| `banc.gd` | le banc d'essai : paliers, mesures, rapport |
| `modeles.gd` | voitures, caisses, mobilier et arbres venus de 3D Builds, pièce par pièce |
| `figurine.gd`, `habitant.gd` | les figurines sur socle, leurs sauts et leur balancement ; les mamies du village |
| `epaves.gd` | les pièces arrachées, qui volent et rebondissent |
| `explosions.gd` | caisses explosives, mèches et réactions en chaîne |
| `acrobaties.gd` | compétences passives |
| `butin.gd` | pièces et burgers |
| `magasin.gd`, `vitrine.gd` | les étals, le catalogue et les achats, puis les objets 3D qui tournent dans la fenêtre |
| `competences.gd`, `arbre.gd` | l'arbre de compétences : contenu et règles, puis dessin |
| `film_competence.gd`, `films_competences.gd` | le film d'une compétence avec son rang et ses boutons ; la liste des films, écrite par l'outil |
| `structure.gd`, `bombes.gd` | échafaudage, grue, monte-charge ; bombes à ramasser et à lancer |
| `balayage.gd` | trait de vitesse du coup horizontal |
| `defis.gd`, `terrain_defi.gd`, `sol_defi.gd`, `defis_vue.gd`, `guichet.gd` | les défis de destruction : liste et médailles, déroulement, terrain, écran, stand |
| `poursuite.gd`, `terrain_poursuite.gd`, `hippopotanorme.gd`, `camera_poursuite.gd`, `poursuite_vue.gd` | la course-poursuite : parcours et médailles, déroulement, la bête, caméra, écran |
| `chargement.gd` | l'écran entre deux cartes |
| `explore.gd`, `plan_region.gd`, `plan_vue.gd` | la carte de la région : ce qui est découvert, le dessin et les icônes, l'écran et le repère |
| `interface.gd`, `camera.gd` | commandes tactiles, menus, caméra |

```bash
godot --headless --path . --import                         # une fois
godot --headless --path . --fixed-fps 60 -- logique        # essais des règles
godot --headless --path . --fixed-fps 60 -- machine        # le combat contre le Tamanorme
godot --headless --path . --fixed-fps 60 -- mission        # un robot joue la première mission, trois fois
godot --path . --fixed-fps 60 -- captures-films boss 20            # des images d'une cinématique (arrivee, vagues ou boss) dans /tmp/film
godot --headless --path . --fixed-fps 60 -- defis          # les six défis : règles, fins, médailles, aller-retour
godot --headless --path . --fixed-fps 60 -- poursuite      # un robot court devant l'Hippopotanorme, du film au bilan
godot --headless --path . --fixed-fps 60 -- poursuite-mesure 0.5          # combien de fois un pouce maladroit se fait croquer
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-poursuite un       # ses images : film, un, deux, trois ou quatre
godot --headless --path . --fixed-fps 60 -- defis-editeur  # leurs cartes dans l'éditeur
godot --headless --path . --fixed-fps 60 -- defis-mesure table-rase       # des scores de robot, pour régler les médailles
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-defis     # leurs images (ou : captures-defis menu, captures-defis voisins)
godot --headless --path . --fixed-fps 60 -- eau            # rivières, lacs, planche, nage, plongée, coffres
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-eau       # leurs images (aussi : captures-editeur-eau)
godot --headless --path . --fixed-fps 60 -- casse          # le compteur de casse
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-machine   # ses images
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-tamanorme # la machine de près, dans /tmp/vues
godot --headless --path . --fixed-fps 60 -- plan           # la carte de la région
godot --headless --path . --fixed-fps 60 -- zones          # zones dessinées = zones touchées
godot --headless --path . --fixed-fps 60 -- combat         # abris et grosses attaques
godot --headless --path . --fixed-fps 60 -- acrobaties     # compétences passives
godot --headless --path . --fixed-fps 60 -- arbre          # arbre de compétences et ses films, sprint à travers l'acier
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-arbre     # ses images
godot --headless --path . --fixed-fps 60 -- butin          # endurance, pièces et burgers
godot --headless --path . --fixed-fps 60 -- magasin        # étals et achats
godot --headless --path . --fixed-fps 60 -- chutt          # Chutt : bruit, oreiller, cloche, réveil, Oreille
godot --headless --path . --fixed-fps 60 -- chutt-partie   # un robot joue tout le village
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-chutt     # ses images
godot --headless --path . --fixed-fps 60 -- ville          # Morneville : règles, rampes, salles, couleurs
godot --headless --path . --fixed-fps 60 -- barrages       # grands barrages : contournements, équipements, ouverture
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-barrages  # leurs images
godot --headless --path . --fixed-fps 60 -- passages       # passages barrés : rien ne les contourne, puis on les ouvre
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-passages  # leurs images
godot --headless --path . --fixed-fps 60 -- grottes        # un robot joue les cinq épreuves (GROTTE=2 pour une seule)
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-grottes  # leurs images
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-abords  # les limites des zones, sans interface
godot --headless --path . --fixed-fps 60 -- ville-partie   # une partie au niveau 35
godot --headless --path . --fixed-fps 60 -- ville-chute    # toute la ville par terre
godot --headless --path . --fixed-fps 60 -- finesse        # ce qui est loin est simplifié, et redevient entier de près
godot --path . --fixed-fps 60 -- mesure-champ              # avec écran : ce qui est dessiné hors du champ de la caméra
godot --path . --fixed-fps 60 -- mesure-village detail      # avec écran : ce que pèse chaque morceau du monde (« brut » : sans simplifier)
godot --headless --path . --fixed-fps 60 -- cachettes      # Morneville : le masquage suit la casse
godot --path . --fixed-fps 60 -- mesure-cachettes          # avec écran : ce que le masquage fait gagner, image par image
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-ville     # ses images
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-acrobaties # leurs images
godot --headless --path . --fixed-fps 60 -- chantier       # un robot grimpe partout et lance des bombes
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-chantier  # leurs images
godot --headless --path . --fixed-fps 60 -- montagne       # un robot de niveau 1 grimpe jusqu'au sommet
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-montagne  # ses images
godot --headless --path . --fixed-fps 60 -- demesure       # vol, météorite, bâtiments jetés
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-demesure  # leurs images
godot --headless --path . --fixed-fps 90 -- regularite     # l'image avance sans à-coups en vol
godot --path . --resolution 1280x720 --fixed-fps 60 -- mesure-vol         # ce que l'écran dessine selon l'altitude
godot --headless --path . --fixed-fps 60 -- aura           # seul le sprint casse le décor
godot --headless --path . --fixed-fps 60 -- turbo          # sprint au sol, turbo en vol
godot --headless --path . --fixed-fps 60 -- planche-partout # la planche se sort partout
godot --headless --path . --fixed-fps 60 -- objets         # voitures, caisses et mobilier perdent leurs pièces
godot --headless --path . --fixed-fps 60 -- engins         # char mécanique, enclume et camionnette
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-engins    # leurs images
godot --headless --path . --fixed-fps 60 -- garde-robe     # l'écran d'équipement
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-garde-robe   # ses images
godot --headless --path . --fixed-fps 60 -- equipement     # casques et chaussures sur le héros
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-equipement   # leurs images (créer /tmp/vues avant)
godot --headless --path . --fixed-fps 60 -- chats          # chatons et Chouquette
godot --headless --path . --fixed-fps 60 -- metiers                    # bâtiments à métier : place, enseignes, quarts de tour, chutes
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-metiers # leurs images (créer /tmp/vues avant)
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-maisons # images des modèles de maisons (créer /tmp/vues avant)
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-chats   # leurs images (créer /tmp/vues avant)
godot --headless --path . --fixed-fps 60 -- arbres         # arbres cognés, déracinés, forêt
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-arbres    # leurs images
godot --headless --path . --fixed-fps 60 -- figurines      # sauts, balancement, chute, réglage
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-figurines # leurs images
godot --headless --path . --fixed-fps 60 -- explosifs      # caisses explosives, réactions en chaîne
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-explosifs # leurs images
godot --headless --path . --fixed-fps 60 -- fauche         # coup horizontal, bascule, seuils de puissance
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-fauche   # ses images
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-panneaux  # les panneaux de signalisation
godot --headless --path . --fixed-fps 60 -- carrure        # muscles, armes, équipement
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-carrure   # leurs images
godot --headless --path . --fixed-fps 60 -- armee          # un robot balaie l'armée
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-armee   # ses images
godot --headless --path . --fixed-fps 60 -- dialogue       # la scène de dialogue, avec chacun des choix
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-dialogue   # ses images
godot --headless --path . --fixed-fps 60 -- images-dialogue   # la table cassée, en film puis en dessin
godot --path . --resolution 640x360 -- fabrique-images   # refait les planches des illustrations, puis relancer --import
godot --path . --resolution 1560x720 --fixed-fps 60 -- captures-images film   # ses images (ou dessin), dans /tmp/film
godot --headless --path . --fixed-fps 60 -- planche        # conduite, tremplins, défis par un robot pilote
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-planche   # ses images
godot --headless --path . --fixed-fps 60 -- camps        # sirène, renforts, libération, couleur
godot --headless --path . --fixed-fps 60 -- recherche    # étoiles, renforts, cachettes, carton
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-recherche   # ses images
godot --headless --path . --fixed-fps 60 -- camp-partie  # un robot libère les trois camps
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-camps   # leurs images
godot --headless --path . --fixed-fps 60 -- livraisons   # un robot fait les trois livraisons
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-livraisons   # leurs images
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures-modele    # la planche de près 
GODOT=/chemin/godot outils/films_competences.sh ROT ELAN            # retourne ces films de compétences (sans nom : les 21, une demi-heure)
python3 outils/modele_planche.py planche.json modeles/planche.glb   # refait le modèle depuis l'export de 3D Builds
python3 outils/dessin_objets.py DOSSIER                             # redessine les objets de rue, à exporter depuis 3D Builds
python3 outils/modele_objets.py objets.json modeles/objets.glb      # puis refait leur modèle
python3 outils/dessin_arbres.py DOSSIER                             # redessine les arbres, à exporter depuis 3D Builds
python3 outils/modele_arbres.py arbres.json modeles/arbres.glb      # puis refait leur modèle
python3 outils/dessin_engins.py DOSSIER                             # redessine char, enclume et camionnette
python3 outils/modele_arbres.py engins.json modeles/engins.glb      # puis refait leur modèle
python3 outils/dessin_equipement.py DOSSIER                         # redessine casques et chaussures
python3 outils/modele_arbres.py equipement.json modeles/equipement.glb  # puis refait leur modèle
python3 outils/dessin_chats.py DOSSIER                              # redessine les chatons, Chouquette et l'ombrelle
python3 outils/modele_arbres.py chats.json modeles/chats.glb        # puis refait leur modèle
python3 outils/dessin_tamanorme.py DOSSIER                          # redessine le Tamanorme, à exporter depuis 3D Builds
python3 outils/modele_tamanorme.py tamanorme.json modeles/tamanorme.glb   # puis refait son modèle
godot --headless --path . --fixed-fps 60 -- parcours       # un robot joue la partie entière
godot --headless --path . -- banc                           # banc d'essai en accéléré
godot --path . --resolution 1280x720 -- banc               # pareil, et refait ses images
godot --path . --resolution 1280x720 --fixed-fps 30 -- captures   # refait les images de docs/
python3 outils/sons.py                                     # refabrique les sons
```

Chaque modification du dossier lance `.github/workflows/i-break-you-android.yml` : essais, APK signé
avec `ibreakyou.keystore`, démarrage dans un émulateur, puis release.

Polices : Bangers et Lilita One (licence OFL, dans `polices/`).
