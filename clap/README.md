# Clap — montage vidéo simple et rapide pour Windows

Clap est un logiciel de montage **léger** (un seul `Clap.exe`, rien à installer) pour faire
vite un petit film : mettre des vidéos et des photos bout à bout, couper ce qui ne sert pas,
ajouter une musique et des titres, puis **exporter en vidéo (MP4…) ou seulement le son (MP3, WAV…)**.

📱 **Aussi sur Android**, avec toutes les mêmes fonctions : voir [Clap pour Android](android/README.md).

![Le montage](docs/montage.png)

## Ce que fait Clap

| Fonction | Détail |
|---|---|
| **Importer** | Bouton « + Importer » ou glisser-déposer depuis l'Explorateur (fichiers ou dossier entier). Vidéos (MP4, MOV, MKV, AVI, WMV, WebM…), photos (JPG, PNG, WebP…), sons (MP3, WAV, M4A, FLAC, OGG…). |
| **Montage automatique** | Au premier import, tout est rangé dans la frise : vidéos et photos à la suite, musique en dessous. On peut ensuite réorganiser. |
| **Sous-titres et textes liés à leur vidéo** | Un sous-titre, un texte, un bandeau, un son séparé ou la voix du mode fun est **lié à la vidéo** sur laquelle il est posé (🔗 dans la frise) : il retient le moment de la vidéo auquel il correspond. Quand on **déplace** la vidéo, qu'une vidéo placée avant change de longueur, qu'on **raccourcit son début** ou qu'on la **coupe en deux**, il suit le bon moment. Si ce moment est entièrement coupé du montage, il est masqué (et revient si on annule). Le faire glisser sur une autre vidéo le lie à celle-ci. |
| **Sélection multiple** | Dans la frise, **maintenir le clic et glisser depuis une zone vide** dessine un rectangle : tous les éléments qu'il touche sont sélectionnés (sur plusieurs pistes). **Ctrl+clic** (ou Maj+clic) ajoute ou retire un élément, **Ctrl+A** sélectionne tout, **Échap** ou un clic dans le vide désélectionne. Ensuite : **Suppr** efface toute la sélection, faire glisser un son ou un texte sélectionné décale ensemble tous les sons et textes sélectionnés, et le panneau de droite règle d'un coup le volume, le son coupé et la voix robot. |
| **Piste Vidéo** | Vidéos et photos bout à bout. On les réordonne en les faisant glisser. Une photo dure 4 s par défaut (réglable). |
| **Couper** | Placer la tête de lecture puis `S` (ou « ✂ Couper ») pour couper en deux, ou tirer les bords d'un élément pour en raccourcir le début ou la fin. Boutons « Début ici » / « Fin ici ». |
| **Piste Son** | Musiques ou voix off, posées où l'on veut. Volume, fondus d'entrée et de sortie. Une vidéo glissée sur cette piste y apporte son son. |
| **Superpositions et fond transparent** | Piste **Superpositions** (entre Textes et Vidéo) : on y pose des vidéos et des photos **par-dessus** l'image principale — logo, incrustation, personne détourée, image dans l'image. Pour en ajouter : bouton **▣** d'un média de la médiathèque (posé à la tête de lecture), ou glisser le média sur la piste Superpositions. Autant de superpositions que l'on veut, même en même temps (une ligne chacune) ; « ⬆ Devant » / « ⬇ Derrière » choisit laquelle passe au-dessus. Dans l'aperçu, on la **déplace à la souris** et on la **redimensionne** avec la poignée jaune ; dans le panneau de droite : 9 positions toutes faites, taille, **opacité**, fondus, volume (le son d'une vidéo superposée est mixé). **Le fond de chaque élément se règle indépendamment** : **Garder** (la transparence d'un PNG est respectée), **Couleur unie** (fond vert, mur blanc… : la couleur est devinée sur les bords, 🎯 pipette auto, tolérance et adoucissement des bords réglables) ou **Retirer (IA)** : un petit réseau de neurones (U²-Net, 4,6 Mo, téléchargé à la première utilisation avec le moteur des visages) détoure tout seul la personne ou l'objet principal, sur une photo comme sur une vidéo, **sur l'ordinateur**. La transparence se voit dans l'aperçu et à l'export. Une superposition est liée à la vidéo sur laquelle elle est posée (🔗) et la suit quand on la déplace. |
| **Piste Textes** | Titres et sous-titres par-dessus l'image : taille, couleur, position (haut / milieu / bas ou libre), fond sombre ou contour. **Un texte ne sort jamais de l'image** : il passe à la ligne selon la largeur réelle de la vidéo (utile en portrait 9:16), sa taille baisse seulement si un mot seul ou le nombre de lignes ne tient pas, et sa position (même collée à un bord) garde le texte et son fond à l'intérieur — à l'identique dans l'aperçu et à l'export. |
| **Son des vidéos** | Sous les vignettes de chaque vidéo de la frise, la forme d'onde de son son : on voit où l'on parle, où il y a du bruit ou du silence, pour couper au bon endroit. Elle suit l'extrait coupé et la vitesse, grandit ou rapetisse avec le volume, et devient grise quand le son est coupé. Bouton « 〰 Son des vidéos » pour l'afficher ou la masquer.|
| **Sous-titres automatiques** | Bouton « 💬 Sous-titres auto » : **Whisper** écoute le son du montage et écrit les sous-titres, calés mot à mot, **sur l'ordinateur** (rien n'est envoyé sur Internet). Cinq styles : **Phrases** (deux lignes, fond sombre), **Une ligne**, **Quelques mots** (2-3 mots en majuscules, style réseaux sociaux), **TikTok** (1-2 mots en gros majuscules au centre, contour noir, le mot prononcé s'allume en jaune) et **Un mot par sous-titre** (un seul mot à la fois, en gros, au centre). **Sous-titres animés façon TikTok** : le mot en train d'être prononcé s'allume dans la couleur choisie (case « Mot prononcé en couleur », cochée par défaut pour « Quelques mots » et « TikTok », réglable ensuite sur chaque sous-titre), à l'identique dans l'aperçu et à l'export. Langue, précision (4 modèles), position, couleur, majuscules et fond au choix. La musique de la piste Son est ignorée par défaut pour mieux entendre les voix. Les sous-titres arrivent dans la piste Textes : on corrige un mot d'un clic, « Appliquer ce style à tous » recopie la taille, la couleur et la position sur tous, et « Changer seulement le style » refait le découpage instantanément, sans relancer Whisper. |
| **Séparer le son d'une vidéo** | Bouton « 🔊 Séparer le son » d'une vidéo sélectionnée : son son passe sur la piste Son, la vidéo devient muette. On peut alors le décaler, le couper, le rallonger ou le baisser indépendamment de l'image (par exemple garder la voix sur la photo suivante). |
| **📼 Effet caméscope** | Bouton « 📼 Caméscope » : tout le montage prend l'allure d'une vieille cassette vidéo de famille — image moins nette, couleurs qui bavent, grain, lignes, vignette — avec « ● REC » qui clignote, une batterie, et la **date et l'heure** en bas à droite (au choix, par exemple une date des années 90 ; l'heure avance seconde par seconde). Curseur « Usure de la cassette » de léger à très abîmé, et **son de caméscope** (étouffé, léger souffle de bande). Les textes et sous-titres restent nets par-dessus. Même rendu dans l'aperçu et à l'export. |
| **Taille de la vidéo (la « toile »)** | Bouton **« 📐 1280 × 720 »** en haut à droite (il affiche la taille actuelle), aussi dans le panneau de droite et dans la fenêtre d'export. Il ouvre la fenêtre **Taille de la vidéo** : formats tout faits (comme la 1re vidéo, paysage 16:9, portrait 9:16 pour Shorts/Reels/TikTok, carré, 4:5, 4:3, cinéma 21:9), **taille de ton choix** (cases Largeur et Hauteur, de 16 à 3840 px, bouton ⇄ pour passer de paysage à portrait), ou la taille d'un élément de la frise. Sur chaque vidéo ou photo, « 📐 Prendre sa taille » fait la même chose. Pour chaque élément, « Dans le cadre » : **Entière** (bandes noires), **Remplir** (recadre les bords), **Étirer** ou **🎯 Suivre le visage** : l'image remplit le cadre et le recadrage suit automatiquement le visage principal, avec un mouvement de caméra lissé — idéal pour passer une vidéo paysage en portrait 9:16 (Shorts, Reels, TikTok) sans couper la personne. |
| **⛶ Recadrer une vidéo ou une photo** | Sur une vidéo ou une photo de la frise, ou sur une superposition : « ⛶ Recadrer… » ouvre une fenêtre avec l'image (la vidéo à l'instant de la tête de lecture). On **tire les coins ou les bords** du cadre, on le **déplace**, avec une grille des tiers. **Au pixel près** : pendant qu'on tire, une **loupe** montre les vrais pixels autour du coin avec la limite du cadre et sa position ; cases **Gauche, Haut, Largeur, Hauteur** en pixels (on tape la valeur, ou − / + pour 1 px, appui long pour défiler) ; « 🐢 Réglage fin » : le cadre bouge 5 fois moins vite que la souris ; **flèches du clavier** : 1 px sur le bord choisi (Maj : 10 px). Formes toutes faites : **Libre**, **Original**, **Montage** (même forme que la vidéo exportée), 16:9, 9:16, 1:1, 4:5, 4:3. La taille gardée s'affiche en pixels et l'export la respecte exactement. L'élément recadré se comporte ensuite comme une image de cette taille : « Dans le cadre » (Entière, Remplir, Étirer) et « 📐 Prendre sa taille » s'appliquent à la partie gardée, et le montage prend sa forme s'il est le premier élément. « ↺ Image entière » annule. Même rendu dans l'aperçu et à l'export. |
| **Volume des pistes** | À gauche de la frise, chaque piste qui fait du son (Vidéo et Son) a son curseur de volume (0 à 200 %) et son bouton 🔊 pour la rendre muette d'un coup, en plus du volume de chaque élément. Pratique pour baisser toute la musique sous les voix. |
| **Anonymiser : flouter des visages** | Sur une vidéo ou une photo, « 🙈 Flouter des visages » : Clap cherche les visages (8 fois par seconde), les suit quand la personne bouge, et montre une vignette de chaque visage trouvé. On coche ceux à flouter (tous, ou un seul individu), on règle la forme (**ovale qui épouse le visage**, aux bords adoucis, ou rectangle), la taille de la zone et la force du flou (fort = illisible). Le flou suit le visage dans l'aperçu et à l'export, et apparaît / disparaît avec les fondus de l'image ; il est gardé un moment si le visage disparaît brièvement (tête tournée). |
| **Anonymiser : voix déguisée** | Sur une vidéo ou un son : voix **Grave**, **Très grave** ou **Aiguë**, comme dans les reportages télé : la hauteur de la voix change (et son timbre avec elle) mais pas le débit, donc la personne devient méconnaissable tout en restant parfaitement compréhensible. Audible dans l'aperçu, appliquée à l'export. Indépendant du flou : l'un, l'autre ou les deux. Une pastille 🙈 / 🤖 le rappelle dans la frise. |
| **Mode fun : 6 genres** | Bouton « 🎬 Mode fun » (ou « Mode fun… » sur une vidéo). On choisit un genre, on écrit le texte (un exemple est proposé), le titre, la voix ; Clap fabrique tout : voix de synthèse avec le ton du genre, musique fabriquée sur place (pas de droits d'auteur), effet d'image et habillage, puis la vidéo est jouée. **🔪 Faits divers** : voix grave de reportage, musique de tension, image figée en noir et blanc avec zoom lent, bandeau façon JT. **🦁 Documentaire animalier** : voix calme et émerveillée, musique douce avec harpe, couleurs chaudes, titre élégant. **🎬 Bande-annonce** : voix très grave (« Dans un monde où… »), cuivres épiques et montée finale, bandes noires cinémascope, grand titre du film à la fin. **📺 Télé-achat** : voix enthousiaste et rapide, musique entraînante, couleurs saturées, bandeau jaune « OFFRE EXCEPTIONNELLE ». **💿 Arrêt sur image** (le mème) : un peu avant le moment choisi (tête de lecture), *scratch* de disque rayé, l'image se fige, la voix off dit « Oui, c'est moi. Vous vous demandez sûrement comment j'en suis arrivé là… », puis un carton « Quelques heures plus tôt… » et toute la vidéo repart du début. **⏸ « À suivre… »** : la vidéo se fige à la tête de lecture, passe en sépia, un riff de basse funky démarre juste avant et un bandeau « À SUIVRE… » apparaît (la suite de la vidéo est retirée ; Ctrl+Z pour annuler). Voix au choix : **voix naturelles en ligne** (Henri, Rémy, Denise, Vivienne — voix neuronales gratuites de Microsoft Edge, il faut Internet) ou **voix hors ligne** (Tom, Siwis — Piper). **L'anonymisation est conservée** (flou des visages sur l'image figée). Tout reste modifiable ensuite dans la frise. |
| **Réglages d'une vidéo** | Vitesse (×0,25 à ×4, le son suit sans devenir aigu), volume jusqu'à 200 %, couper le son, fondu depuis / vers le noir. |
| **Aperçu** | Lecture fluide du montage avec la musique et les textes, image par image avec les flèches. Les formats que l'aperçu ne lit pas (AVI, WMV, son AC3…) sont convertis en arrière-plan en copie légère, **seulement pour l'aperçu** : l'export repart toujours du fichier d'origine. |
| **Export vidéo** | MP4 (H.264/AAC, se lit partout), MKV ou WebM ; taille d'origine, 4K, 1080p, 720p ou 480p ; qualité rapide / normale / haute. Barre de progression, temps restant, annulation. |
| **Export audio** | MP3, M4A, WAV ou FLAC : le son du montage entier (vidéos + musique), même si la musique dépasse la fin de la vidéo. |
| **Projets** | Enregistrer / ouvrir un projet `.clap`. Sauvegarde automatique : le dernier montage se rouvre au lancement. Annuler / rétablir illimités. Un fichier déplacé est signalé en rouge : un clic permet de le retrouver. |

### Captures d'écran

| | |
|---|---|
| ![Premier lancement](docs/premier-lancement.png) **Premier lancement** : téléchargement de FFmpeg | ![Vide](docs/vide.png) **Fenêtre vide** : glisser les fichiers |
| ![Réglages vidéo](docs/reglages-video.png) **Une vidéo sélectionnée** : extrait, vitesse, volume, fondus ; sous chaque vidéo de la frise, son onde sonore | ![Texte](docs/texte.png) **Un texte sélectionné** : contenu, taille, position, couleur |
| ![Sous-titres](docs/sous-titres.png) **Sous-titres automatiques** : style, langue, précision | ![Reconnaissance](docs/sous-titres-en-cours.png) **Whisper au travail** |
| ![Un mot par sous-titre](docs/sous-titres-mot.png) **Style « Un mot par sous-titre »** | ![Phrases](docs/sous-titres-phrases.png) **Style « Phrases »**, un sous-titre sélectionné |
| ![Son séparé](docs/son-separe.png) **Son séparé** de la 1re vidéo, décalé sur la piste Son ; volume des pistes à gauche | ![Portrait](docs/format-portrait.png) **Format portrait 9:16**, vidéo en mode « Remplir » |
| ![Genres du mode fun](docs/mode-fun-genres.png) **Mode fun** : 5 genres, texte, habillage, voix, musique, effet | ![Reportage](docs/mode-fun-reportage.png) **Le reportage** : image figée en noir et blanc (visage toujours flouté), bandeau JT, voix et ambiance |
| ![Sous-titres animés](docs/sous-titres-anim.png) **Sous-titres animés façon TikTok** : le mot prononcé s'allume | ![Suivre le visage](docs/suivre-visage.png) **🎯 Suivre le visage** : vidéo paysage en portrait 9:16, le cadre suit la personne |
| ![Arrêt sur image](docs/fun-scratch-dialog.png) **Mode fun « Arrêt sur image »** (le mème du disque rayé) | |
| ![Effet caméscope](docs/camescope.png) **📼 Effet caméscope** : REC, batterie, date et heure, image de cassette | ![Réglages du caméscope](docs/camescope-reglages.png) **Réglages du caméscope** : usure, affichage, date, son |
| ![Recadrer](docs/recadrer.png) **⛶ Recadrer au pixel près** : loupe, cases en pixels, réglage fin | ![Photo recadrée](docs/recadre.png) **Photo recadrée en 9:16**, le montage à sa taille |
| ![Aperçus des genres](docs/mode-fun-apercus.png) **Documentaire, bande-annonce, télé-achat, « À suivre… »** | |
| ![Taille de la vidéo](docs/taille-video.png) **Taille de la vidéo** : formats tout faits ou largeur × hauteur au choix | ![Format d'un élément](docs/format-element.png) **Montage à la taille d'un élément** (640 × 480) |
| | ![Choix des visages](docs/visages-choix.png) **Flouter des visages** : on coche ceux à flouter |
| ![Sous-titres liés](docs/sous-titres-lies.png) **Sous-titres liés** (🔗) : la vidéo Plage a été déplacée à la fin, ses sous-titres l'ont suivie | |
| ![Rectangle de sélection](docs/selection-rectangle.png) **Glisser dans le vide** : rectangle de sélection | ![Sélection multiple](docs/selection-multiple.png) **7 éléments sélectionnés** : réglages communs |
| ![Anonymiser](docs/anonymiser.png) **Flou ovale qui épouse le visage** et suit la personne | ![Texte en portrait](docs/texte-portrait.png) **Long sous-titre en 9:16** : coupé en lignes, il reste dans l'image |
| ![Superpositions](docs/superpositions.png) **Superpositions** : un portrait détouré par l'IA et un logo filmé sur fond vert, par-dessus la vidéo | ![Fond de couleur](docs/superposition-couleur.png) **Fond « Couleur unie »** : le vert est retiré (pipette auto, tolérance, adoucissement) |
| ![Export](docs/export.png) **Exporter en vidéo** | ![Export audio](docs/export-audio.png) **…ou seulement le son** |
| ![Export en cours](docs/export-en-cours.png) **Export en cours** | ![Export fini](docs/export-fini.png) **Terminé** : ouvrir le fichier ou son dossier |

## Installation

1. Télécharge **Clap.exe** dans les [releases](https://github.com/DisColow/mes-applis/releases?q=clap&expanded=true)
   (la plus récente est en haut, le fichier est dans « Assets »).
2. Lance-le. S'il s'affiche « Windows a protégé votre ordinateur », clique sur
   **Informations complémentaires** puis **Exécuter quand même** (l'exe est signé avec une clé
   personnelle, pas avec un certificat acheté, donc Windows ne le connaît pas).
3. Au premier lancement, clique sur **Installer FFmpeg** : l'outil gratuit qui lit et
   exporte les vidéos est téléchargé une seule fois (~90 Mo) dans `%LOCALAPPDATA%\Clap\ffmpeg`.
   - Sans Internet : pose `ffmpeg.exe` et `ffprobe.exe` à côté de `Clap.exe` (ou mets-les dans le PATH).
4. Pour les sous-titres automatiques, la première utilisation télécharge aussi **whisper.cpp**
   (≈ 4 Mo, depuis GitHub) et le **modèle** choisi (depuis Hugging Face), une seule fois, dans
   `%LOCALAPPDATA%\Clap\whisper` :

   | Précision | Modèle | Taille | Vitesse indicative (processeur récent) |
   |---|---|---|---|
   | Très rapide | tiny | 44 Mo | ~10× plus vite que la vidéo, quelques erreurs |
   | Rapide | base | 82 Mo | ~5× plus vite que la vidéo |
   | Précis (conseillé) | small | 264 Mo | à peu près la durée de la vidéo ou moins |
   | Très précis | medium | 823 Mo | plusieurs fois la durée de la vidéo |

   Ce sont des versions allégées des modèles, presque aussi précises. Un petit détecteur de voix
   (1 Mo) fait sauter à Whisper la musique et les silences : seuls les moments où l'on parle
   sont transcrits.
5. Pour flouter des visages, la première utilisation télécharge le moteur de détection
   (OpenCV et numpy depuis PyPI, ≈ 50 Mo, plus le modèle YuNet de 230 Ko depuis GitHub), une
   seule fois, dans `%LOCALAPPDATA%\Clap\visages`. La recherche se fait sur l'ordinateur.
6. Mode fun : les voix naturelles (Henri, Rémy, Denise, Vivienne) sont fabriquées en ligne par le
   service gratuit de lecture à voix haute de Microsoft Edge (le texte lui est envoyé ; il faut
   Internet ; ce service n'est pas officiellement documenté et pourrait changer). Pour les voix
   hors ligne, la première utilisation télécharge la synthèse vocale **Piper** (≈ 20 Mo,
   depuis GitHub) et la voix choisie (« Tom » ou « Siwis », ≈ 60 Mo, depuis Hugging Face), une
   seule fois, dans `%LOCALAPPDATA%\Clap\voix`. Les reportages générés (voix et musique) sont
   rangés dans `%LOCALAPPDATA%\Clap\mode-fun`.

Prérequis : Windows 10 ou 11 (l'interface utilise WebView2, le moteur d'Edge, déjà présent).

## Utilisation au quotidien

1. **Glisse** tes vidéos, photos et musiques dans la fenêtre : elles se rangent dans la frise.
2. **Regarde** (`Espace`), **coupe** (`S` à la tête de lecture, `Suppr` pour enlever un morceau),
   **réordonne** en faisant glisser, **ajoute un titre** (`T`).
3. Clique sur **Exporter**, choisis **Vidéo** ou **Audio seulement**, puis l'emplacement.

### Raccourcis clavier

| Touche | Action |
|---|---|
| `Espace` | Lecture / pause (un clic sur l'image aussi) |
| `S` | Couper à la tête de lecture (le son ou le texte sélectionné, sinon la vidéo) |
| `Suppr` | Supprimer l'élément sélectionné (ou toute la sélection) |
| Glisser dans le vide, `Ctrl+clic`, `Ctrl+A` | Sélectionner plusieurs éléments |
| `T` | Ajouter un texte |
| `←` `→` | Image précédente / suivante (`Maj` : une seconde) |
| `Origine` / `Fin` | Début / fin du montage |
| `Maj+Origine` / `Maj+Fin` | Début / fin de l'élément sélectionné (sans sélection : de la vidéo sous la tête de lecture). Aussi avec les boutons ⇤ ⇥ près de la lecture et « Aller au début / à la fin » dans le panneau de droite |
| `Ctrl+Z` / `Ctrl+Y` | Annuler / rétablir |
| `Ctrl+D` | Dupliquer |
| `Ctrl+S` / `Ctrl+O` / `Ctrl+I` / `Ctrl+E` | Enregistrer / ouvrir / importer / exporter |
| `+` / `-`, `Ctrl+molette` | Zoom de la frise |

### Limites connues

- Pas de fondu enchaîné entre deux vidéos de la piste Vidéo (les fondus passent par le noir) ;
  pour un effet proche, poser la 2e vidéo en superposition avec un fondu d'apparition.
- Retrait du fond par IA : il marche le mieux sur une personne ou un objet bien net au premier
  plan ; les cheveux fins et les fonds chargés donnent des bords imparfaits. Le calcul prend
  environ 2 s par seconde de vidéo (le masque est calculé 15 fois par seconde, en 512 px au
  plus, puis adouci) ; l'aperçu détouré est une copie légère (640 px de large).
- Une superposition ne peut pas encore être tournée ni recadrée.
- L'aperçu des formats exotiques demande quelques secondes de préparation après l'import.
- Les tailles d'export (1080p, 720p…) fixent le petit côté de l'image : 720p donne 1280 × 720
  en paysage et 720 × 1280 en portrait.
- Un son séparé n'est plus lié à sa vidéo : si on déplace la vidéo, il faut déplacer le son
  aussi. Une vidéo accélérée ou ralentie doit repasser en vitesse normale pour séparer son son.
- Les volumes au-delà de 100 % ne s'entendent qu'à l'export (l'aperçu plafonne à 100 %).
- Les textes utilisent la police Segoe UI gras de Windows.
- Flou des visages : la détection peut rater un visage très de profil, très petit, caché ou
  dans le noir. **Regarde l'aperçu avant de publier** une vidéo anonymisée : la zone floue y est
  visible. Si un passage est raté, agrandis la zone ou coupe ce passage. La zone floue est un
  ovale (ou rectangle) de taille fixe, calée sur la plus grande taille du visage dans la vidéo.
- Voix déguisée : elle rend la voix difficile à reconnaître, mais n'est pas une garantie absolue
  (le débit, les mots et l'accent restent). « Très grave » est la plus méconnaissable.
- Mode fun : la voix de synthèse lit bien le français courant ; les noms propres, sigles et
  nombres peuvent être mal prononcés (écris-les comme ils se disent).
- Sous-titres automatiques : Whisper tourne sur le processeur (pas sur la carte graphique) ;
  le calage mot à mot est précis à environ un dixième de seconde près. Avec beaucoup de musique
  ou plusieurs personnes qui parlent en même temps, il peut se tromper : chaque sous-titre se
  corrige à la main. Les vitesses données plus haut sont des ordres de grandeur, pas des mesures.

## Fonctionnement (pour le développement)

```
clap/
├── main.py              point d'entrée (PyInstaller)
├── clap/
│   ├── app.py           fenêtre pywebview (WebView2)
│   ├── api.py           fonctions appelées par l'interface, boîtes de dialogue, projets
│   ├── server.py        serveur local 127.0.0.1 (interface + médias avec requêtes Range)
│   ├── media.py         analyse ffprobe, vignettes, formes d'onde, aperçus convertis
│   ├── export.py        construction de la commande FFmpeg (filter_complex) et progression
│   ├── project.py       format du projet .clap, durées
│   ├── ffmpeg_setup.py  téléchargement de FFmpeg au premier lancement
│   ├── subtitles.py     sous-titres Whisper : téléchargement, reconnaissance, styles
│   ├── faces.py         visages : téléchargement d'OpenCV, détection YuNet, suivi
│   ├── detour.py        superpositions : retrait du fond (couleur, ou IA U²-Net), aperçus transparents
│   ├── fun.py           mode fun : voix de synthèse Piper, ton de reportage, ambiance
│   ├── selftest.py      auto-test de l'exe compilé (Clap.exe --selftest), lancé par la CI
│   └── ui/              interface HTML/CSS/JS (aperçu, frise, réglages, export)
├── tests/               tests pytest (dont de vrais exports avec FFmpeg)
├── tools/               icône, fiche de version de l'exe, serveur de développement
├── assets/              icône
├── signature/           clé de signature fixe de l'exe
└── docs/                captures d'écran
```

L'export assemble tout en **une seule commande FFmpeg** : chaque morceau est découpé à la
lecture (`-ss`/`-t`), mis à la taille de sortie (bandes noires si besoin), à la même cadence,
avec fondus et vitesse, puis les morceaux sont mis bout à bout (`concat`), la musique est
mixée (`amix` + limiteur) et les textes dessinés (`drawtext`), après avoir été coupés en lignes
avec la largeur réelle de chaque mot dans la police utilisée (Pillow). Quand il y a beaucoup de textes
(sous-titres mot à mot), le graphe de filtres est passé à FFmpeg dans un fichier.

Les sous-titres : le son du montage est rendu en WAV 16 kHz mono, puis `whisper-cli` est lancé
avec `-ml 1 -sow -oj` (un mot par segment, sortie JSON avec les temps en millisecondes) ;
`subtitles.py` regroupe ensuite les mots selon le style (ponctuation, silences de plus de
0,7 s, longueur de ligne, durée maximale). Sur la CI Windows, un test fait dire une phrase à la
voix de synthèse de Windows et vérifie que le vrai Whisper la retrouve, mot par mot.

Les superpositions : chacune est découpée, mise à sa taille, rendue transparente puis posée
(`overlay`) par-dessus l'image, dans l'ordre d'empilement. Fond « couleur » : filtre `colorkey`.
Fond « IA » : la vidéo est lue 15 fois par seconde en 512 px au plus, chaque image passe dans
U²-Net (`u2netp.onnx`, via OpenCV DNN) qui donne un masque en niveaux de gris, enregistré une
fois pour toutes en vidéo sans perte (FFV1) ; à l'export ce masque est agrandi et appliqué
(`alphamerge`). Pour l'aperçu, une copie détourée en WebM VP9 avec couche alpha (que le lecteur
d'Edge affiche en transparence) ou en PNG est préparée en arrière-plan.

Le flou des visages : la vidéo est lue 8 images par seconde, chaque image passe dans le
détecteur YuNet (OpenCV), et les détections proches d'une image à l'autre forment des pistes
(un visage qui bouge). À l'export, chaque visage choisi est découpé (`crop`), flouté (`boxblur`),
détouré en ovale aux bords adoucis (masque `geq` + `alphamerge`) et recollé (`overlay`) ; sa position est mise à jour 15 fois par seconde par un fichier de
commandes (`sendcmd`). La voix déguisée : `asetrate` + `atempo` (hauteur changée, même débit), puis une légère compression.
Sur la CI, une vidéo de test (photo « astronaut », domaine public, qui se déplace) vérifie que
le visage est trouvé, suivi et vraiment flouté, puis l'exe compilé est lancé en auto-test
avec un dossier de données vide : il doit télécharger OpenCV lui-même, flouter et exporter. FFmpeg n'est pas inclus dans
l'exe pour qu'il reste petit (environ 20 Mo) et démarre vite.

### Lancer et tester

```bash
cd clap
pip install -r requirements.txt pytest
python -m pytest -q tests      # FFmpeg doit être dans le PATH pour les tests d'export
python main.py                 # la fenêtre (Windows) ; --debug ouvre les outils de développement
python tools/dev_server.py     # l'interface dans un navigateur, sans pywebview (captures d'écran)
```

### Compilation et release

Le workflow [`.github/workflows/clap-windows.yml`](../.github/workflows/clap-windows.yml) se
lance à chaque modification du dossier `clap/` : tests (avec FFmpeg), compilation de
`Clap.exe` avec PyInstaller (chargeur recompilé pour éviter les fausses alertes antivirus),
signature, puis **release GitHub** `clap-v<version>-<build>` dont le texte reprend le
message du dernier commit.

### Signature de l'exe

L'exe est toujours signé avec la même clé, versionnée dans `signature/clap-signature.pfx`
(certificat auto-signé « Clap (mes-applis) », mot de passe `clap-mes-applis`, valable jusqu'en 2051).
Ce n'est pas un secret : elle sert seulement à ce que toutes les versions portent la même
signature. Pour une signature reconnue par Windows (plus d'avertissement SmartScreen), ajouter
un vrai certificat de signature de code dans les secrets du dépôt : `WINDOWS_CERT_PFX` (le .pfx
en base64) et `WINDOWS_CERT_PASSWORD` ; le workflow l'utilisera à la place.
