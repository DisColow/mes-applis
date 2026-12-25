# Conteur

**Conteur lit tes livres à voix haute.** Tu filmes un livre papier en tournant les pages, ou tu importes un PDF,
et l'appli retrouve le texte, comprend qui parle et te le lit, avec un narrateur et une voix différente pour chaque personnage.

Tout se passe dans le téléphone : ni la vidéo, ni le PDF, ni les pages, ni le texte ne sont envoyés sur internet.

📥 **[Télécharger Conteur.apk](https://github.com/DisColow/mes-applis/releases?q=conteur&expanded=true)**
(la release la plus récente est en haut, le fichier est dans « Assets »). Android 10 ou plus, 64 bits.

## Captures

| Bibliothèque | Un livre, ses vidéos et ses PDF | Écoute |
|---|---|---|
| ![Bibliothèque](docs/bibliotheque.png) | ![Livre](docs/livre.png) | ![Écoute](docs/lecteur.png) |

| Personnages | Choix de la voix | Correction d'un passage |
|---|---|---|
| ![Personnages](docs/personnages.png) | ![Fiche d'un personnage](docs/personnage.png) | ![Correction](docs/corriger.png) |

| Options de lecture | Thème sombre | Réglages |
|---|---|---|
| ![Options](docs/options.png) | ![Thème sombre](docs/lecteur_sombre.png) | ![Réglages](docs/reglages.png) |

| Décodage d'une page : l'image lue, le texte brut | Ce que l'IA a reçu et répondu |
|---|---|
| ![Décodage](docs/decodage.png) | ![Échanges avec l'IA](docs/decodage_ia.png) |

| Ajouter une vidéo ou un PDF | Changer de méthode de lecture |
|---|---|
| ![Livre vide : filmer, choisir une vidéo, importer un PDF](docs/ajouter.png) | ![Choix de la méthode : PaddleOCR seul, relu par l'IA, tout par l'IA](docs/methode.png) |

| Une pièce de théâtre |
|---|
| ![Pièce : le nom de chaque personnage à sa couleur](docs/theatre.png) |

| Notification pendant la lecture d'une vidéo | Notification pendant l'écoute |
|---|---|
| ![Notification de lecture de vidéo](docs/notification_video.png) | ![Notification d'écoute](docs/notification_lecture.png) |

Les livres et les personnages de ces captures sont des exemples.

## Installation

1. Ouvre **Conteur.apk** sur le téléphone et installe-le (accepte les « sources inconnues » si Android le demande).
2. Ouvre **Réglages** (la roue, en haut de la bibliothèque) et télécharge :
   - les **voix naturelles** (820 Mo, conseillées, 6 Go de mémoire ou plus) ou les **voix légères** (145 Mo). Sans elles, c'est la voix du téléphone qui lit, et les personnages se ressemblent ;
   - un modèle d'**IA locale**, facultatif : **Gemma 4 E2B** (2,5 Go, conseillé, 6 Go de mémoire ou plus) ou **E4B**
     (3,5 Go, plus fin mais plus lent, pour les téléphones de 12 Go). Un seul suffit.

   Prends le Wi-Fi. Le téléchargement continue écran éteint, se met en pause et reprend où il en était. Ensuite, l'appli marche hors ligne.
3. Accepte les **notifications** quand l'appli le demande : elles montrent l'avancement et les commandes d'écoute.

Aucun compte, aucune clé et aucune autre autorisation ne sont nécessaires.

## Utilisation

### Filmer

- Pose le livre à plat, dans une lumière vive et sans reflet.
- Tiens le téléphone au-dessus, **en largeur**, pour que les deux pages remplissent l'image.
- Garde l'**objectif normal (1x)**, pas le grand angle, et filme en **4K** si possible : c'est la taille des lettres dans
  l'image qui compte le plus. L'appli te prévient quand elles sont trop petites.
- Reste **une à deux secondes sur chaque double page**, doigts hors du texte, puis tourne.
- Garde les **numéros de page** visibles : ils servent à ranger les pages et à repérer les oublis.

### Un livre, plusieurs vidéos

1. Touche **Nouveau livre**, donne son titre et sa langue (français ou anglais).
2. Dans le livre, touche **Filmer la suite**, ou choisis une vidéo de la galerie. Tu peux aussi partager une vidéo vers
   Conteur depuis une autre appli.
3. L'appli travaille en arrière-plan : elle lit les pages, corrige les mots, puis cherche qui parle.
4. Un autre jour, filme la suite dans le même livre. Les pages se rangent d'après leur numéro, les personnages gardent
   leur voix, et une page déjà lue n'est pas ajoutée deux fois. Les **pages sautées** sont signalées : filme-les à part.

### Choisir comment les pages sont lues

Il y a trois méthodes :

- **PaddleOCR seul** : rapide, rien à télécharger.
- **PaddleOCR, relu par l'IA** : l'IA relit ensuite le texte et corrige les mots qui n'ont pas de sens.
- **Tout par l'IA** : Gemma regarde elle-même les photos des pages, par bandes de quelques lignes. Plus sûr près de la
  reliure et sur les petites lettres, mais nettement plus long. Il faut un modèle d'IA installé.

Pour les nouvelles vidéos, choisis dans **Réglages > IA locale**. Pour un livre déjà lu, l'écran du livre **indique la méthode
utilisée** : touche **Relire ce livre avec l'IA**, ou **Changer de méthode** sous une vidéo ou un PDF. L'appli repart des photos
des pages, donc sans le fichier d'origine, et garde tes corrections à la main. Tu peux aussi revenir à PaddleOCR seul : le texte
d'avant l'IA est conservé (en partie seulement pour les livres relus avant la version 2.3). Un PDF qui contient déjà son texte
n'a pas de méthode : il est repris tel quel.

**Relire la vidéo** (ou **Relire le PDF**), sur l'écran du livre, repart du fichier lui-même avec la même méthode, par exemple pour
profiter d'une version plus récente de l'appli. Le fichier doit encore être sur le téléphone, et les corrections faites à la main sur ces pages sont perdues.
Une vidéo filmée depuis l'appli est effacée une fois lue : elle ne peut pas être relue.

### Voir ce qui a été transmis

La loupe à côté du numéro de page (ou **appui long** sur un passage, puis **Voir le décodage**) montre, pour cette page :
l'image exacte donnée à lire, le texte brut avec les mots incertains, chaque demande envoyée à l'IA avec sa réponse, et le texte
final. C'est là qu'on voit si une erreur vient de l'image, de la lecture ou de l'IA. Rien ne quitte le téléphone.

### Importer un PDF

- Dans un livre, touche **Importer un PDF** (ou partage le fichier vers Conteur : le titre est déjà rempli). Tu peux
  mélanger PDF et vidéos dans un même livre, par exemple pour finir un livre commencé sur papier.
- **PDF de texte** : le texte est repris tel quel, sans OCR, donc sans mot mal lu. Un roman entier est lu rapidement.
- **PDF scanné** (des images) : chaque page passe par l'OCR, comme une vidéo. C'est plus long. Les doubles pages sont séparées.
- Les titres courants et les numéros répétés ne sont pas lus à voix haute. Les pages gardent leur numéro imprimé ; s'il n'y
  en a pas, c'est leur place dans le PDF.
- Un PDF protégé par un mot de passe est refusé : enregistre-le d'abord sans protection.

Sur un livre entier, l'IA locale peut mettre longtemps à chercher qui parle. Tu peux écouter sans attendre : les voix sont
d'abord attribuées par des règles, puis affinées par blocs de 30 pages. Si tu l'arrêtes, elle reprendra où elle en était.

### Écouter

- Le texte défile et la phrase lue est surlignée. Touche une phrase pour reprendre à cet endroit.
- Les répliques sont **jouées comme le dit le texte** : « soupira Taylor », « chuchota-t-elle », « cria Marc », « dit-il en riant »,
  « d'une voix tremblante »… Pour garder un ton égal : Réglages > Voix > **Jouer les répliques**.
- Vitesse, taille du texte, **minuterie de sommeil**, et **Une seule voix** si tu préfères un narrateur unique.
- L'écoute continue écran éteint, avec les commandes dans la notification et sur le casque. L'appli retient où tu en es.

### Corriger

- Les mots dont l'appli doute sont soulignés. **Appui long** sur un passage pour corriger le texte, voir la **photo de la
  page**, ou dire **qui parle**.
- Dans **Personnages**, écoute et change la voix de chacun, renomme-le, ou réunis deux fiches qui désignent la même
  personne. Tes corrections ne sont jamais écrasées par l'IA.
- Un mot changé par l'IA est indiqué quand tu ouvres le passage (appui long), avec un bouton pour **remettre ce qui était lu**.

## Comment ça marche

1. **PDF** : si le fichier contient du texte correct, il est utilisé directement et les étapes 2 à 4 sont sautées. Sinon, l'image
   de la page passe par l'OCR.
2. **Images** : l'appli garde les images les plus nettes de la vidéo, au moment où la page ne bouge pas.
3. **OCR** : ML Kit repère les pages dans l'image et leur sens. Chaque page est alors découpée, remise à plat (les lignes se
   courbent vers la reliure), agrandie si les lettres sont petites, puis lue par **PaddleOCR** (PP-OCRv5, livré dans l'appli).
   Chaque page est lue sur plusieurs images et les lectures **votent** mot par mot : un reflet ou un doigt est rattrapé.
   Avec **Tout par l'IA**, Gemma lit en plus la meilleure image de chaque page. Son texte l'emporte, sauf sur les vrais mots que
   PaddleOCR a lus sans hésiter, et sauf si elle s'écarte trop de ce qui est écrit.
4. **Mots difficiles** : un dictionnaire corrige les confusions de lettres et les accents perdus, et les noms souvent vus dans le livre
   réparent leurs mauvaises lectures. S'il reste un doute, l'**IA locale** choisit
   d'après la phrase. Ce qui reste incertain est souligné.
   L'IA **relit ensuite chaque passage en entier**, avec son contexte, pour repérer les vrais mots qui n'ont aucun sens dans
   la phrase (« affin Paul » pour « affirma Paul »). Une correction n'est gardée que si elle ressemble à ce qui a été
   lu : l'IA ne réécrit pas l'auteur. Le texte repris tel quel d'un PDF et les passages corrigés à la main ne sont pas relus.
5. **Qui parle** : d'abord ce que dit le texte (« murmura Yann »), et l'incise revient au narrateur, comme le récit
   qui la suit ; puis l'IA locale pour le reste. Elle décrit aussi
   chaque personnage (genre, âge, caractère) pour lui attribuer une voix qui lui va, différente des autres.
   Les **pièces de théâtre et scénarios** sont reconnus à leur forme : « LINA, bas. — Bonsoir », « PAUL (à Zoé) : Non », ou le
   nom seul sur sa ligne. Qui parle est alors écrit : pas besoin d'IA. Le narrateur lit les indications de jeu, qui donnent aussi le
   ton, et dit le nom d'un personnage à sa première réplique. Avec « Une seule voix », il le dit à chaque fois. La liste des
   personnages au début sert à deviner leur genre et leur âge.
6. **Voix**, dans le téléphone : 30 timbres, dont la hauteur et le débit changent selon le personnage. Au choix, les **voix
   naturelles** (une IA, ZONOS3-Mini, qui invente l'intonation à partir de la phrase) ou les **voix légères** (Supertonic 3).
   Avant de parler, l'appli écrit le texte comme il se dit : « 4x4 » devient « quatre-quatre », « 130 km/h », « 12,50 € » ou
   « le 14/07/1789 » sont lus en toutes lettres.
   Le modèle s'arrête parfois avant la fin d'une réplique : l'appli vérifie que le son s'éteint, et redit la phrase sinon.
7. **Ton** : l'appli le cherche dans l'incise (« soupira », « en riant ») ou dans la phrase qui annonce la réplique. Il y en a
   huit : soupir, murmure, chuchotement, cri, colère, tristesse, joie, peur. Les voix naturelles changent alors vraiment de
   jeu ; les autres voix changent seulement de débit, de hauteur et de volume.

## Limites connues

- Le résultat dépend de la vidéo : flou, reflets, police très petite ou pages tournées trop vite donnent des mots faux ou
  des pages manquantes.
- Prévu pour les romans : les tableaux, BD, notes de bas de page et mises en page à plusieurs colonnes sont mal lus.
  L'écriture manuscrite n'est pas prise en charge.
- Dans un PDF, la table des matières, les notes de bas de page et les pages de garde sont lues comme le reste.
- Livres en français ou en anglais seulement.
- Dans une pièce, une réplique dite par plusieurs (« PAUL et LINA ») est lue par le premier nommé.
- L'IA se trompe parfois de personnage. Sans IA, l'auteur de certaines répliques reste inconnu : elles sont lues par le
  narrateur, d'un ton un peu plus haut.
- Le ton n'est joué que si le texte l'indique, et c'est une approximation : pas de vrais soupirs, rires ou sanglots.
- Les voix de synthèse peuvent mal prononcer un nom propre ou un mot rare.
- Les voix naturelles demandent plus de calcul et de batterie. Si le téléphone ne va pas assez vite, l'appli attend d'avoir
  un peu d'avance avant de parler, au lieu de couper entre les phrases. Les voix légères restent là pour ces cas.
- L'IA locale demande un téléphone récent, chauffe et vide la batterie : branche-le pour une longue vidéo.
- Les livres ne sont pas sauvegardés ailleurs : désinstaller l'appli les efface.

## Développement

Kotlin, Jetpack Compose. JDK 17 et SDK Android 36.

```bash
cd conteur
./gradlew testDebugUnitTest                 # mise en page, vote, correction, dialogues, prononciation
./gradlew assembleRelease                   # app/build/outputs/apk/release/
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*CapturesTest*'   # captures dans app/build/captures
```

- **Essai complet** dans un émulateur (trois vidéos et trois PDF d'essai → pages → voix → écoute) :
  `./gradlew -PessaiEmulateur assembleRelease assembleReleaseAndroidTest`, puis `bash conteur/outils/essai_emulateur.sh`
  depuis la racine du dépôt.
- `outils/video_essai.py` fabrique une vidéo de livre qu'on feuillette, `outils/video_dure.py` une vidéo difficile (pages bombées, lettres minuscules, flou), `outils/pdf_essai.py` un PDF de texte ou scanné, `outils/hunspell.py` et `outils/dictionnaire.py` les dictionnaires.
- `RejeuTest` rejoue sur PC ce que le vrai OCR a lu dans ces deux vidéos (`REJEU_VOIR=1` affiche le texte obtenu).
- `BancTest` compare des lectures d'OCR enregistrées à un texte de référence (variables `BANC`, `BANC_V`, `BANC_M`, `BANC_REF`).
- `OeilTest` mesure PaddleOCR et la lecture par l'IA sur de vraies images (variables `OEIL`, `OEIL_V`, `OEIL_IA`).
- `outils/onnx_java.py` prépare `app/libs/onnxruntime-java.jar` et `libonnxruntime4j_jni.so`, pour partager la bibliothèque ONNX Runtime de sherpa-onnx.
- `PdfTest` vérifie que le texte d'un PDF est retrouvé à l'identique (`PDF_LIVRE=livre.pdf`, avec `livre.txt` à côté, pour un livre entier).
- `VoixNaturelleTest` fait parler les voix naturelles sur PC (variable `VOIX` : dossier des fichiers de la release `conteur-voix-1`).
  Ces fichiers sont fabriqués, essayés sur un processeur ARM et publiés par `.github/workflows/conteur-voix.yml`.
- `MethodeTest` vérifie le changement de méthode et le retour au texte d'avant l'IA.
- `VraieIaTest` essaie l'attribution des répliques et la relecture avec un vrai modèle, lancé sur PC (variables `IA_CMD`, `RELECTURE`).
- Le workflow `.github/workflows/conteur-android.yml` lance les tests et l'essai dans l'émulateur, puis publie la release.
- `NOUVEAUTES.md` est le texte de la release : à mettre à jour avec la version.
- Clé de signature fixe : `app/conteur.keystore`.

Voix naturelles : [ZONOS3-Mini](https://huggingface.co/Zyphra/ZONOS3-Mini) et [ZAC-1](https://huggingface.co/Zyphra/ZAC-1) de Zyphra (Apache 2.0),
convertis par `outils/voix_ia.py`. Leurs timbres viennent des livres audio de [CML-TTS](https://huggingface.co/kyutai/tts-voices) (CC BY 4.0, extraits
nettoyés par Kyutai), mélangés deux à deux par `outils/voix_timbres.py` : ce ne sont les voix de personne.
Leurs tons (`outils/voix_tons.py`) viennent de l'écart moyen entre voix neutres et voix jouées par 48 acteurs de
[CREMA-D](https://github.com/CheyneyComputerScience/CREMA-D) (licence ODbL).
Voix légères : [Supertonic 3](https://huggingface.co/Supertone) avec [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx).
OCR : [PaddleOCR](https://github.com/PaddlePaddle/PaddleOCR) PP-OCRv5 (Apache 2.0), modèles ONNX de
[RapidOCR](https://github.com/RapidAI/RapidOCR) (Apache 2.0), exécutés par [ONNX Runtime](https://github.com/microsoft/onnxruntime) (MIT).
PDF : [PdfBox-Android](https://github.com/TomRoush/PdfBox-Android) (Apache 2.0). IA : [Gemma 4](https://huggingface.co/litert-community) avec LiteRT-LM. Fréquence des mots :
[FrequencyWords](https://github.com/hermitdave/FrequencyWords) (CC BY-SA 4.0). Formes françaises :
[Grammalecte](https://grammalecte.net/) (MPL 2.0).
