# MicBoard — des sons de jeux dans ton micro (Windows)

MicBoard envoie des sons dans ton micro, mélangés à ta voix, pour Discord, les jeux, OBS…
Il est prévu pour les sons de **Wolfenstein: Enemy Territory**, des **ouvriers de Warcraft III**
(Paysan, Péon, Acolyte, Feu follet) et de **Counter-Strike: Source**, mais il lit n'importe quel
`.wav`, `.ogg`, `.flac` ou `.mp3`.

> Les sons des jeux appartiennent à leurs éditeurs : ils ne sont **pas** fournis avec l'appli.
> MicBoard les copie depuis **tes propres jeux installés** (*Importer depuis mes jeux*).

## Comment ça marche (à lire en premier)

Windows ne laisse pas une appli parler à la place de ton micro. L'astuce, c'est un **câble virtuel** :
un faux micro gratuit (VB-Audio Virtual Cable). MicBoard y envoie ta voix **et** les sons, et Discord
ou ton jeu écoute ce faux micro au lieu du vrai.

```
Ton micro ──► MicBoard (+ les sons) ──► CABLE Input ═══ câble virtuel ═══► CABLE Output ──► Discord / jeu
```

**La seule chose à retenir :** MicBoard envoie dans **CABLE Input**, et Discord ou ton jeu écoute
**CABLE Output**. Les deux noms se ressemblent : c'est l'entrée et la sortie du même câble.

## Démarrage pas à pas

Au premier lancement, MicBoard ouvre un **assistant** qui refait ces étapes avec toi et vérifie
chacune : câble détecté, voix qui arrive, son de test envoyé. On le relance depuis **Aide ›
Relancer l'assistant**.

### 1. Installer le câble virtuel (une seule fois)

1. Va sur <https://vb-audio.com/Cable/> et télécharge **VBCABLE_Driver_Pack** (gratuit).
2. Clic droit sur le `.zip` téléchargé › **Extraire tout…**
3. Dans le dossier extrait, clic droit sur `VBCABLE_Setup_x64.exe` › **Exécuter en tant
   qu'administrateur**, puis **Install Driver**.
4. **Redémarre le PC.**

### 2. Télécharger et lancer MicBoard

1. Sur la page du dépôt GitHub, ouvre **Releases** (colonne de droite), prends la plus récente
   « MicBoard (build …) » et clique sur **MicBoard.exe** dans *Assets*.
2. Lance-le. Si Windows affiche « Windows a protégé votre ordinateur » : clique sur
   **Informations complémentaires**, puis **Exécuter quand même** (MicBoard n'est pas signé
   numériquement, d'où l'avertissement).

### 3. Choisir tes appareils

L'assistant les choisit pour toi ; vérifie-les (ou plus tard dans **Réglages**, en bas à gauche) :
- **Ton vrai micro** : celui dans lequel tu parles. *Pas* « CABLE Output ».
- **Sortie vers le câble** : toujours **CABLE Input**.
- **Ton casque** (facultatif) : pour entendre les sons toi aussi et les pré-écouter.

### 4. Activer et tester

Clique sur **Micro hors ligne** en haut à gauche : il passe à **En direct**. Parle : la barre du
bouton micro (en bas) doit bouger. L'étape *Tester* de l'assistant envoie aussi un son de test.

### 5. Régler Discord ou ton jeu

- **Discord** : Paramètres utilisateur › **Voix et vidéo** › Périphérique d'entrée = **CABLE Output
  (VB-Audio Virtual Cable)**. Désactive la **suppression du bruit** (Krisp), sinon Discord coupe les
  sons. En Push-to-talk, les sons ne passent que pendant que tu appuies sur ta touche.
- **Jeux** (Counter-Strike: Source…) : ils utilisent le micro par défaut de Windows. Panneau Son
  de Windows › onglet **Enregistrement** › clic droit sur **CABLE Output** › *Définir en tant que
  périphérique par défaut* (l'assistant a un bouton qui ouvre ce panneau). MicBoard continue
  d'écouter ton vrai micro.
- **OBS** : Sources › + › *Capture audio d'entrée* › **CABLE Output**, et retire ton micro habituel.

### 6. Ajouter des sons

*Importer depuis mes jeux*, *Importer un dossier* ou *Chercher sur mon PC* (détails plus bas).
Ensuite : un clic sur un son le joue dans le micro, **Échap** arrête tout.

## Dépannage

| Problème | Solution |
|---|---|
| Les autres n'entendent rien | Le bouton en haut à gauche doit afficher **En direct** ; Discord/le jeu doit utiliser **CABLE Output** ; désactive la suppression du bruit de Discord ; en Push-to-talk, appuie sur ta touche. |
| Ils entendent les sons mais pas ma voix | Réglages › **Mon vrai micro** = ton micro ; le bouton micro en bas ne doit pas être barré. |
| Je n'entends pas les sons | Réglages › **Retour casque** = ton casque, et monte le curseur casque. |
| « CABLE Input » n'apparaît pas | Installe VB-Cable puis **redémarre le PC** ; dans l'assistant, « J'ai installé le câble : vérifier ». |
| Son haché, appareil qui refuse de s'ouvrir | Réglages › **Pilote audio** = MME. |
| Raccourcis inactifs en jeu | Si le jeu tourne en administrateur, lance MicBoard en administrateur aussi. |

## Utilisation au quotidien

Le bouton micro du lecteur (en bas) coupe ou rétablit ta voix ; sa barre montre qu'elle passe.
Les curseurs règlent séparément le volume des sons, de ta voix et du casque (de 0 à 150 %, valeur affichée
à côté). **Molette** au-dessus d'un curseur : 5 % par cran ; **Maj + molette** : 1 % par cran.

### Naviguer dans les dossiers

La bibliothèque est rangée en dossiers, comme sur le disque. Dans la barre latérale, l'arbre se
déplie avec les petites flèches ; un clic sur un dossier l'ouvre. Dans la page, les sous-dossiers
apparaissent en tuiles au-dessus des sons, et le fil d'Ariane (Bibliothèque › … › dossier) permet
de remonter. **Retour arrière** remonte d'un dossier.

### Noms des sons

Si un fichier audio contient un **titre** dans ses métadonnées (balises ID3 des MP3, Vorbis des OGG/FLAC,
bloc INFO des WAV), c'est ce titre qui s'affiche ; sinon son **commentaire** ; sinon le nom du fichier,
rendu lisible (« PeasantYes1 » devient « Peasant Yes 1 »). Le nom du fichier reste écrit en petit sous le
titre, et la recherche trouve le son par l'un comme par l'autre. Les métadonnées sont lues en arrière-plan
au premier lancement, puis gardées en cache (`%APPDATA%\MicBoard\tags.json`).

### Détails d'un son, emplacement, suppression

Au survol d'un son : 🎧 (écouter dans le casque), ⭐ (favori) et ⓘ **Détails** — aussi au **clic droit**.
Le panneau de détails s'ouvre sur le côté, sans cacher la liste, et regroupe tout ce qu'on peut faire
sur le son : sa **réplique** (modifiable directement, Entrée pour enregistrer), son **emplacement**,
le fichier, son raccourci clavier, ses collections, *Déplacer…*, *Explorateur* et **Supprimer**.

- **Afficher dans son emplacement** : depuis le panneau (bouton *Afficher dans son dossier*) ou depuis le
  lecteur en bas pendant qu'un son joue (bouton 📍). MicBoard ouvre son dossier, fait défiler jusqu'à lui
  et le fait briller : pratique après l'avoir trouvé par la recherche, pour retrouver les sons voisins.
- **Supprimer** : le fichier part dans la **corbeille de Windows** (récupérable), après confirmation ; sa
  réplique, son raccourci, sa place dans les favoris et les collections sont oubliés. Plusieurs sons à la
  fois : sélectionne-les (Ctrl + clic) puis *Supprimer* dans la barre du bas.

### Ranger ses sons : dossiers et collections

- **Dossiers** (de vrais dossiers sur le disque) : **Ajouter › Nouveau sous-dossier** en haut d'un dossier,
  et **⋯** pour le renommer ou le supprimer (seulement s'il est vide).
- **Collections** (dossiers virtuels) : section *Collections* de la barre latérale, bouton **+**. Une
  collection regroupe des sons sans déplacer les fichiers, et un même son peut être dans plusieurs
  (« Pour Discord », « Les meilleurs »…).
- **Ranger un son** : panneau de détails › *Déplacer…* (ou *Ajouter à une collection*) : choisis un dossier où le
  déplacer et/ou coche des collections. Les fichiers déplacés gardent leur réplique, leur raccourci,
  leur place dans les favoris et dans les collections.
- **Plusieurs sons à la fois** : **Ctrl + clic** (ou Maj + clic) sur les sons pour les sélectionner, puis
  *Ranger…* dans la barre qui apparaît. **Échap** désélectionne.
- **Glisser-déposer** : glisse un son (ou la sélection) sur un dossier de la barre latérale pour l'y
  déplacer, ou sur une collection pour l'y ajouter.

Les collections sont gardées dans `%APPDATA%\MicBoard\collections.json`.

### Répliques

La **réplique**, c'est ce qui est dit dans le son. Quand tu l'écris, elle s'affiche à la place du nom
du fichier (et du titre des métadonnées), et la recherche la trouve.
- **À l'import** : après chaque import, MicBoard propose de renseigner les répliques des nouveaux sons.
- **Pour tout un dossier** : bouton **Répliques** en haut du dossier. Les sons sans réplique défilent un
  par un : chacun se joue dans ton casque, tu tapes la phrase, **Entrée**, et on passe au suivant
  (« Passer » pour sauter un son, **Ctrl+Espace** pour le réécouter).
- **Pour un son** : le crayon, au survol du son.

Les répliques sont gardées par MicBoard (`%APPDATA%\MicBoard\repliques.json`) : tes fichiers audio ne
sont pas modifiés. Effacer une réplique fait revenir le titre ou le nom du fichier.

### Grille ou liste

Le bouton à deux icônes, en haut de chaque dossier, choisit l'affichage :
- **Grille** : compacte, beaucoup de sons à l'écran ;
- **Liste** : une ligne par son, avec la phrase **entière** en gros, sur plusieurs lignes si besoin.
  Pratique quand le titre du fichier est la transcription de ce qui est dit. Le commentaire, s'il y en
  a un en plus du titre, s'affiche en italique dessous.

Le choix est retenu d'une fois sur l'autre.

### Rechercher un son

Tape dans la barre de recherche (touche **/** pour y aller) : les résultats s'affichent pendant la
frappe. La recherche ignore les majuscules et les accents, accepte les mots dans le désordre
(« yes peasant »), comprend les noms collés (« PeasantYes1 ») et pardonne les petites fautes
(« peasnat »). Elle cherche aussi dans les noms de dossiers (« radio », « orc »…).
Elle porte sur le dossier ouvert et ses sous-dossiers (« chercher partout » pour élargir) ; un clic
sur le dossier affiché sous un résultat y emmène.

| Touche | Action |
|---|---|
| **Entrée** | jouer le premier résultat (ou celui sélectionné) dans le micro |
| **Maj + Entrée** | l'écouter dans le casque seulement |
| **↑ ↓ ← →** | se déplacer entre les sons |
| **Échap** | effacer la recherche, puis tout arrêter |

Au survol d'un son : pré-écoute 🎧, favori ⭐ (gros bouton en haut de la bibliothèque) et ⓘ (ou clic droit) pour ses détails,
**raccourci clavier global** ⌨ (marche même en plein jeu ; si le jeu est lancé en administrateur,
lance MicBoard en administrateur aussi) et ouverture du dossier. Les raccourcis sont enregistrés par
touche physique : ils marchent quelle que soit la disposition du clavier (AZERTY, QWERTY, QWERTZ…), et
leur nom est affiché d'après ton clavier.

### Importer un dossier

**Importer un dossier** (en haut de chaque dossier, ou dans *Importer depuis mes jeux*) copie un dossier
du PC dans le dossier ouvert, **avec tous ses sous-dossiers** : l'arborescence d'origine est gardée telle
quelle et reste navigable. Seuls les fichiers audio sont copiés ; réimporter le même dossier ne crée
pas de doublons. Depuis la racine de la bibliothèque, le dossier importé devient une nouvelle catégorie.

### Importer des vidéos

**Importer des vidéos** (fenêtre d'import) ou le bouton **Fichiers** d'un dossier acceptent les vidéos
(MP4, MKV, WebM, AVI, MOV, FLV, WMV…) et les formats audio que MicBoard ne lit pas directement (M4A, AAC,
WMA, Opus…) : leur son est extrait et enregistré en **MP3** dans le dossier ouvert (le titre de la vidéo
est gardé). Réglages › *Vidéos converties en* pour choisir OGG, FLAC ou WAV à la place. Les vidéos
trouvées dans un dossier importé sont converties aussi, à leur place dans l'arborescence. Une barre de
progression suit la conversion, puis MicBoard propose de renseigner les répliques.

### Chercher des sons sur le PC

**Chercher sur mon PC** fouille ton dossier utilisateur, tes disques ou les dossiers de ton choix à la
recherche de fichiers audio. Écoute-les au casque, coche ceux qui te plaisent et ajoute-les au dossier
choisi de ta bibliothèque, ou importe d'un clic tout le dossier d'un résultat avec ses sous-dossiers.

## Importer les sons

| Jeu | Menu | Ce qu'il faut choisir |
|---|---|---|
| Wolfenstein: Enemy Territory (ou ET: Legacy) | *Importer › Wolfenstein* | le dossier du jeu (ou son `etmain`) |
| Counter-Strike: Source | *Importer › Counter-Strike* | `Steam\steamapps\common\Counter-Strike Source\cstrike\cstrike_pak_dir.vpk` |
| Warcraft III | *Importer › Warcraft III* | un dossier extrait (voir ci-dessous) |

Pour ET et CS:S, MicBoard propose d'importer seulement les voix (chat vocal d'ET, radio et bots de CS:S)
ou tous les sons du jeu.

**Warcraft III** range ses sons dans une archive qu'il faut d'abord extraire :
- *Reforged* : ouvre le dossier du jeu avec [CascView](http://www.zezula.net/en/casc/main.html) et
  extrais les dossiers `units` **et** `sound` ;
- *version classique (1.26 ou avant)* : ouvre `War3.mpq` avec
  [MPQ Editor](http://www.zezula.net/en/mpq/download.html) et extrais `Units` **et** `Sound`.

Puis choisis le dossier où tu les as mis, avec l'un des deux boutons :
- **Ouvriers et alertes** : les voix du Paysan, du Péon, de l'Acolyte et du Feu follet, dans
  l'arborescence du jeu (`Human/Peasant`, `Orc/Peon`…), et les **messages d'alerte** de l'interface
  (« inventaire plein », « pas assez d'or »…), qui sont dans `sound` : dossier *Messages d'alerte* ;
- **Tous les sons** : en plus, toutes les autres unités, musiques et bruitages (*Autres sons du jeu*).

À la fin, MicBoard dit combien de sons ont été laissés de côté. Réimporter avec « Tous les sons » ajoute
seulement ceux qui manquent.

Pour Wolfenstein ET et CS:S aussi, les sons gardent les dossiers du jeu (`chat/allies`, `radio`, `bot`…).

Les sons sont copiés dans `Documents\MicBoard\sons\<catégorie>\…` : tu peux aussi y ranger tes fichiers
et dossiers à la main, ils apparaissent au prochain lancement.

## Fenêtre

MicBoard dessine sa propre barre de titre : on déplace la fenêtre en la tirant par cette barre,
double-clic pour l'agrandir (sans recouvrir la barre des tâches), et on la redimensionne par ses bords.
**Alt+F4** ferme toujours la fenêtre.

## Zone de notification et lancement avec Windows

- La **croix** (et Alt+F4) demande à chaque fois : **Réduire dans la zone de notification** (MicBoard reste
  actif, tes raccourcis marchent toujours) ou **Quitter MicBoard**. Le menu de l'icône près de l'horloge
  permet aussi de quitter directement.

- **Réduire** (barre de titre) range MicBoard dans la **zone de notification**, près de l'horloge : la
  fenêtre disparaît mais l'appli tourne toujours, et tes raccourcis clavier continuent de marcher. Un
  clic sur l'icône la rouvre ; clic droit pour activer ou couper le micro, tout arrêter ou quitter.
  (Réglages › *Réduire près de l'horloge* pour réduire plutôt dans la barre des tâches.)
- Réglages › **Lancer avec Windows** : MicBoard démarre à l'ouverture de ta session, directement caché
  dans la zone de notification. Si tu déplaces MicBoard.exe, l'entrée est remise à jour au prochain
  lancement.
- Réglages › **Micro actif au lancement** : le micro passe *En direct* tout seul à l'ouverture. Utile
  avec le lancement avec Windows : tes raccourcis sont prêts sans rien ouvrir.

## Windows Defender et SmartScreen

Deux protections différentes peuvent se plaindre :
- **SmartScreen** (« Windows a protégé votre ordinateur ») : il bloque tout exe qui n'est pas **signé
  numériquement** et qu'il ne connaît pas encore. Clique sur *Informations complémentaires* › *Exécuter
  quand même*.
- **Defender** (fichier mis en quarantaine) : une fausse alerte fréquente avec les exe faits avec
  PyInstaller, dont le chargeur standard est aussi utilisé par des logiciels malveillants. La compilation
  recompile donc ce chargeur à partir de ses sources, et l'exe porte une icône et une fiche de version
  (nom, éditeur, version), ce qui réduit ces alertes sans pouvoir les supprimer à coup sûr. Si Defender
  bloque quand même MicBoard, on peut signaler la fausse alerte à Microsoft :
  <https://www.microsoft.com/wdsi/filesubmission>.

L'empreinte SHA-256 de chaque exe est indiquée dans sa release, pour vérifier qu'il n'a pas été modifié.

### Signature de l'exe

Seule une signature numérique fait disparaître ces avertissements durablement. Elle demande un
**certificat de signature de code** délivré à ton nom après vérification d'identité : ça ne se
fabrique pas soi-même. Pistes possibles :
- **SignPath Foundation** : gratuit pour les projets open source (dépôt public, licence open source,
  compilation automatique) ; le certificat est au nom de la fondation ;
- **Azure Artifact Signing** (ex-Trusted Signing) de Microsoft : environ 10 $ par mois, mais ouvert aux
  particuliers seulement dans certains pays (à vérifier pour la France au moment de s'inscrire) ;
- un certificat classique acheté auprès d'une autorité de certification (quelques centaines d'euros par an).

Une fois le certificat obtenu (fichier `.pfx`), la compilation le prend en charge toute seule : ajoute
dans le dépôt GitHub, *Settings › Secrets and variables › Actions*, les secrets `WINDOWS_CERT_PFX`
(le fichier `.pfx` encodé en base64) et `WINDOWS_CERT_PASSWORD`. Les exe suivants seront signés.

## Développement

```bash
pip install -r requirements.txt pytest
python -m pytest -q tests
python main.py            # python main.py --debug pour ouvrir les outils de développement
```

- `micboard/audio.py` : mélangeur (micro + sons, pré-écoute, niveaux) et flux audio (sounddevice / PortAudio) ;
- `micboard/search.py` : moteur de recherche de la bibliothèque et recherche de fichiers sur le disque ;
- `micboard/library.py` : dossiers de sons, chargement et rééchantillonnage à 48 kHz ;
- `micboard/convert.py` : extraction du son des vidéos (PyAV) ; `micboard/selftest.py` : autotest de l'exe ;
- `micboard/importers.py` : extraction depuis les `.pk3` d'ET, le `.vpk` de CS:S et un dossier WC3 ;
- `micboard/api.py` : fonctions appelées par l'interface ;
- `micboard/ui/` : interface (HTML, CSS, JavaScript), affichée par pywebview avec le moteur d'Edge (WebView2) ;
- `micboard/system.py` : zone de notification et lancement avec Windows ; `micboard/hotkeys.py` : raccourcis
  indépendants de la disposition du clavier ;
- `micboard/app.py` : création de la fenêtre ; `micboard/winframe.py` : agrandir et redimensionner la
  fenêtre sans cadre ;
- `tools/make_icon.py` : fabrique `assets/micboard.ico` à partir du logo ; `tools/version_file.py` : fiche
  de version de l'exe.
