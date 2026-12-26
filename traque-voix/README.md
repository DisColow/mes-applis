# Traque-voix

**Retrouve une voix dans tous tes fichiers.** Tu montres à l'appli la voix d'une personne dans un extrait, tu lui donnes des vidéos et des
sons, et elle produit un seul fichier audio avec tous les moments où cette personne parle ou chante. La musique est retirée.

Tout se passe dans le téléphone : l'appli n'a même pas l'autorisation d'aller sur internet.

📥 **[Télécharger TraqueVoix.apk](https://github.com/DisColow/mes-applis/releases?q=traque-voix&expanded=true)**
(la release la plus récente est en haut, le fichier est dans « Assets »). Android 10 ou plus, 64 bits.

## Captures

| Premier lancement | Choisir la bonne voix dans l'extrait | Ou montrer un passage |
|---|---|---|
| ![Accueil](docs/accueil.png) | ![Extrait](docs/extrait.png) | ![Passage](docs/passage.png) |

| La personne et ses extraits | Nouvelle traque | Écoute en cours |
|---|---|---|
| ![Personne](docs/personne.png) | ![Nouvelle traque](docs/nouvelle.png) | ![Écoute](docs/ecoute.png) |

| Résultat | Passages d'un fichier | Thème sombre |
|---|---|---|
| ![Résultat](docs/traque.png) | ![Piste](docs/piste.png) | ![Sombre](docs/piste_sombre.png) |

| Réglages | Mes traques | Notification pendant l'écoute |
|---|---|---|
| ![Réglages](docs/reglages.png) | ![Traques](docs/traques.png) | ![Notification](docs/notification.png) |

Les noms et les fichiers de ces captures sont des exemples.

## Installation

1. Ouvre **TraqueVoix.apk** sur le téléphone et installe-le (accepte les « sources inconnues » si Android le demande).
2. Accepte les notifications à la première traque : elles montrent l'avancement et préviennent quand c'est fini.

Pas de compte, pas de téléchargement : les modèles sont dans l'APK. Un téléphone récent avec 6 Go de mémoire ou plus est conseillé.

## Utilisation

### 1. Montrer la voix

Touche **Commencer par un extrait** (ou l'onglet **Voix**, puis **Nouvelle voix**) et choisis un son ou une vidéo où la personne parle ou chante :
10 secondes de sa voix ou plus. L'appli retire la musique et sépare les personnes entendues. Ensuite, au choix :

- **Choisir sa voix** : écoute les voix trouvées et coche la bonne. La même personne peut apparaître deux fois (elle parle, puis elle chante) : coche les deux.
- **Montrer un passage** : règle le début et la fin d'un moment où on n'entend qu'elle.

**Pour retrouver aussi ses chansons, ajoute un extrait où elle chante** (sur sa fiche, **Ajouter un extrait**). C'est ce qui change le plus le résultat.

### 2. Lancer la traque

**Nouvelle traque**, choisis la personne et les fichiers (autant que tu veux), puis **Lancer la traque**. Tu peux quitter l'appli.
**Partager vers Traque-voix** depuis la galerie ou une messagerie marche aussi.

### 3. Vérifier

Pour chaque fichier, une piste montre la voix trouvée au surligneur jaune. Touche-la pour voir les passages :

- **Est-ce Camille ?** : une question par voix douteuse. « Oui » garde tous ses passages et l'ajoute à ce que l'appli sait de la personne, ce qui améliore aussi les autres fichiers. « Non » les écarte.
- L'interrupteur de chaque passage le garde ou l'écarte, un par un.

### 4. Récupérer le fichier

**Créer le fichier audio**, puis **Enregistrer** (dans `Musique/Traque-voix`) ou **Partager**. Si tu changes des passages, l'appli propose de le mettre à jour.

Dans les réglages de la traque : l'exigence (plus de passages ou moins d'erreurs), le silence entre les passages, le même volume partout, M4A ou WAV.

## Limites connues

- **Voix superposées** : la musique est retirée, pas les autres voix. Si deux personnes parlent en même temps, on entend les deux (le passage l'indique).
- **Chant sans extrait chanté** : avec un extrait seulement parlé, une partie des chansons peut être manquée.
- Des voix très proches (frères et sœurs, imitations), les chœurs et les voix très transformées peuvent tromper l'appli.
- La séparation peut laisser un reste de musique ou étouffer un peu la voix, surtout sur des morceaux très chargés.
- **Durée** : l'analyse a pris environ un cinquième de la durée du fichier sur un ordinateur à 4 cœurs. Un téléphone est plus lent ; l'appli affiche le temps restant.
- **Place** : la voix isolée occupe environ 5 Mo par minute de média, tant que la traque existe.
- Si l'écoute est interrompue, le fichier en cours reprend du début ; les fichiers terminés sont gardés.
- Désinstaller l'appli efface les voix et les traques, mais pas les sons enregistrés.

## Comment ça marche

1. **Séparation** : le son est lu en 44 100 Hz, par tranches de 6 secondes, et un modèle MDX-Net n'en garde que la voix.
2. **Activité** : la musique partie, le volume suffit à dire quand il y a de la voix.
3. **Qui** : dans chaque fenêtre de 10 secondes, pyannote distingue jusqu'à trois personnes. Les fenêtres se recouvrent et votent.
4. **Empreinte** : WeSpeaker résume chaque voix en 256 nombres. Les morceaux qui se ressemblent sont réunis, puis chaque passage est
   réécouté seul et change de voix s'il ressemble nettement plus à une autre.
5. **Comparaison** : la ressemblance d'un passage avec les extraits compte pour 60 % sa voix entière et pour 40 % le passage lui-même. À partir de 0,5 il est
   retenu, entre 0,3 et 0,5 il est à vérifier.
6. **Assemblage** : passages dans l'ordre, volume égalisé, débuts et fins adoucis.

Mesures sur 9 scènes fabriquées de 2 à 5 minutes, où une personne est mêlée à trois autres (parole, chant, ou les deux, avec une musique parfois
aussi forte que la voix) :

| Extraits donnés | Précision de ce qui est retenu | Voix retrouvée toute seule | Voix retrouvée, avec les « à vérifier » |
|---|---|---|---|
| Un parlé et un chanté | 95 % | 88 % | 95 % |
| Un parlé seulement | 88 % | 77 % | 83 % |

Le résultat varie d'une scène à l'autre : avec les deux extraits, la précision dépasse 95 % sur huit scènes, mais tombe à 58 % sur une où deux ténors se ressemblent ;
avec un extrait seulement parlé, un chanteur a été manqué. Ce sont des voix propres, mélangées par ordinateur : de vrais films ou concerts seront plus difficiles.

## Développement

Kotlin, Jetpack Compose. JDK 17 et SDK Android 36. Les modèles (62 Mo) sont téléchargés à la compilation, avec vérification de leur somme.

```bash
cd traque-voix
./gradlew testDebugUnitTest                 # calculs sur le son, jugement des passages, silence de bout en bout
./gradlew assembleRelease                   # app/build/outputs/apk/release/
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*CapturesTest*'   # captures dans app/build/captures
```

- `ScenesTest` mesure toute la chaîne sur des scènes préparées (`TRAQUE_SCENES`, `TRAQUE_NUMEROS`).
- `outils/scenes.py` fabrique ces scènes à partir de GTSinger (non versionné : licence non commerciale).
- **Essai complet** dans un émulateur : `./gradlew -PessaiEmulateur assembleRelease assembleReleaseAndroidTest`, puis
  `bash traque-voix/outils/essai_emulateur.sh` depuis la racine du dépôt.
- Le workflow `traque-voix-android.yml` lance les tests et l'essai dans l'émulateur, puis publie la release. `NOUVEAUTES.md` en est le texte.
- Clé de signature fixe : `app/traquevoix.keystore`.

Modèles : séparation [UVR MDX-Net](https://github.com/Anjok07/ultimatevocalremovergui) d'Anjok07 et aufr33 (MIT),
[pyannote segmentation 3.0](https://huggingface.co/pyannote/segmentation-3.0) d'Hervé Bredin, CNRS (MIT),
[WeSpeaker ResNet34-LM](https://github.com/wenet-e2e/wespeaker) (CC BY 4.0), exécutés par [ONNX Runtime](https://github.com/microsoft/onnxruntime) (MIT).
Voix des essais : [LibriSpeech](https://www.openslr.org/12) (CC BY 4.0) et la voix d'essai d'Écho.
