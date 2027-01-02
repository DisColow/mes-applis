# Clap pour Android — le montage vidéo dans la poche

La version Android de [Clap](../README.md) fait **tout ce que fait la version Windows**, sur le
téléphone et **sans Internet** (sauf les voix naturelles du mode fun) : mettre des vidéos et des
photos bout à bout, couper, ajouter musique, titres et superpositions détourées, sous-titres
automatiques Whisper, flou des visages, voix déguisée, mode fun… puis **exporter en vidéo (MP4…)
ou seulement le son (MP3…)**.

C'est le **même programme** que sous Windows (le même code Python et la même interface), adapté
au tactile : les panneaux deviennent des feuilles qui montent du bas de l'écran.

| ![Montage](docs/montage.png) | ![Médias](docs/medias.png) | ![Réglages](docs/reglages.png) |
|---|---|---|
| **Le montage** : aperçu, frise, barre du bas | **🎞 Médias** : importer, ajouter à la frise (+) ou en superposition (▣) | **⚙ Réglages** de l'élément choisi |

## Installation

1. Sur le téléphone, ouvre les [releases de Clap Android](https://github.com/DisColow/mes-applis/releases?q=clap-android&expanded=true)
   et télécharge **Clap.apk** (dernière version).
2. Ouvre le fichier téléchargé. La première fois, Android demande d'**autoriser l'installation
   d'applis depuis le navigateur** (ou le gestionnaire de fichiers) : accepte, puis « Installer ».
3. Au premier lancement, Clap demande l'accès aux **photos, vidéos et sons** : c'est ce qui lui
   permet d'ouvrir tes fichiers sans les recopier.

Il faut **Android 10 ou plus** et un téléphone 64 bits (presque tous depuis 2017).
Les mises à jour s'installent **par-dessus** l'ancienne version (même clé de signature) :
tes projets et réglages sont gardés.

## Utilisation

| Geste | Effet |
|---|---|
| **Glisser** dans la frise | La faire défiler (gauche/droite, haut/bas) |
| **Toucher** un élément | Le sélectionner (il s'entoure de jaune) |
| **Glisser** un élément **sélectionné** | Le déplacer ; tirer ses bords pour couper le début ou la fin |
| **Toucher deux fois** un élément | Ouvrir ses réglages |
| **Toucher** la règle ou le vide | Placer la tête de lecture |
| Bouton **Retour** d'Android | Ferme la fenêtre ou la feuille ouverte |

- **Importer** : 🎞 Médias → « + Importer » ouvre le sélecteur d'Android (vidéos, photos, sons,
  plusieurs d'un coup). On peut aussi **partager** des vidéos vers Clap depuis la Galerie.
  Au premier import, tout est rangé dans la frise automatiquement.
- **Google Photos** : le bouton « Google Photos » (à côté de « + Importer ») ouvre directement
  Google Photos pour choisir plusieurs photos et vidéos, **même celles qui ne sont que dans le
  cloud** : Clap les télécharge (progression dans une notification) et les garde sur le téléphone.
  Les éléments déjà sur le téléphone sont utilisés sans copie. Sans l'appli Google Photos, c'est
  le sélecteur de photos d'Android qui s'ouvre. On peut aussi, dans Google Photos, faire
  « Partager → Clap ».
- **Couper** : place la tête de lecture puis « ✂ Couper ».
- **Exporter** : bouton jaune en haut. Les vidéos vont dans **Films/Clap**, les sons dans
  **Musique/Clap** : elles apparaissent tout de suite dans la Galerie. « Partager » les envoie
  directement (WhatsApp, YouTube, Drive…).
- **Projets** : 💾 enregistre dans **Documents/Clap/projets** ; 📂 rouvre un projet `.clap`
  (aussi ceux faits sous Windows, si les vidéos sont sur le téléphone). Le montage en cours est
  sauvegardé automatiquement quand on quitte l'appli.
- En **paysage**, l'écran ressemble à celui de l'ordinateur (panneaux à gauche et à droite).

| ![Sélection](docs/selection.png) | ![Export](docs/export.png) | ![Google Photos](docs/google-photos.png) |
|---|---|---|
| **Un clip sélectionné**, une superposition ajoutée | **Exporter** en vidéo ou en son | **Importer** depuis le téléphone ou **Google Photos** |

| ![Paysage](docs/paysage.png) |
|---|
| **En paysage** |

### Sous-titres, visages, mode fun

| ![Sous-titres](docs/soustitres.png) | ![En arrière-plan](docs/arriere-plan.png) | ![Notification](docs/notification.png) |
|---|---|---|
| **Sous-titres automatiques** : cinq styles, dont **TikTok** | **On peut quitter Clap** pendant le travail | **La progression dans les notifications** (ici deux travaux en même temps, capture de l'émulateur de la CI) |

| ![Recadrer](docs/recadrer.png) | ![Photo recadrée](docs/recadre.png) |
|---|---|
| **⛶ Recadrer** une vidéo, une photo ou une superposition : au pixel près : loupe sous le doigt, cases en pixels, réglage fin | **La photo recadrée** en 9:16, le montage à sa taille |

| ![Mode fun](docs/fun.png) | ![Effet caméscope](docs/camescope.png) | ![Sur l'émulateur](docs/emulateur.png) |
|---|---|---|
| **Mode fun** : 6 genres, voix au choix | **📼 Effet caméscope** : REC, date et heure, image de cassette | **Premier lancement**, capture de l'APK sur l'émulateur Android 14 de la CI |

- **Travaux en arrière-plan** : pendant les sous-titres, le mode fun, un export, la recherche
  des visages ou le détourage, on peut **quitter Clap** et utiliser son téléphone. La progression
  s'affiche dans une **notification** (barre et texte, ou la liste si plusieurs travaux tournent).
  Quand c'est fini et que Clap n'est pas à l'écran, une notification « terminé » prévient ;
  la toucher rouvre Clap, qui applique le résultat (les sous-titres arrivent dans la piste Textes
  avec le style choisi). Clap demande l'autorisation d'afficher des notifications au premier lancement.
- **Sous-titres automatiques** : Whisper tourne **sur le téléphone**. Cinq styles, dont
  **TikTok** : un ou deux mots à la fois, en gros majuscules au centre, le mot prononcé s'allume
  en jaune. Le modèle est téléchargé
  une seule fois (« Rapide » 82 Mo, choisi par défaut sur téléphone ; « Précis » 264 Mo, environ 3 fois plus lent).
  Compter environ le temps de la vidéo sur un téléphone récent avec le modèle rapide.
- **⛶ Recadrer** (panneau Réglages d'une vidéo, d'une photo ou d'une superposition) : on garde
  seulement une partie de l'image en tirant les coins ou les bords du cadre au doigt, ou avec une
  forme toute faite (Original, Montage, 16:9, 9:16, 1:1, 4:5, 4:3). **Au pixel près** : une loupe
  montre les pixels sous le doigt, cases Gauche / Haut / Largeur / Hauteur avec − / + (1 px, appui long
  pour défiler) et « 🐢 Réglage fin » (le cadre bouge 5 fois moins vite que le doigt). Même rendu dans l'aperçu et à l'export.
- **📼 Effet caméscope** (bouton dans la barre au-dessus de la frise, la faire glisser) : tout le
  montage prend l'allure d'une vieille cassette vidéo, avec « ● REC », batterie, date et heure
  au choix, usure réglable et son étouffé. Les textes et sous-titres restent nets.
- **Flouter des visages / 🎯 Suivre le visage** : le petit détecteur de visages (YuNet, 230 Ko)
  est téléchargé à la première utilisation, l'analyse se fait sur le téléphone.
- **Retirer le fond (IA)** des superpositions : U²-Net (4,6 Mo), aussi sur le téléphone.
- **Voix du mode fun** : les voix naturelles **Henri, Rémy, Denise, Vivienne** (Internet), ou
  **« Voix du téléphone »** (homme / femme, **hors ligne**) qui utilisent la synthèse vocale
  d'Android (celle de Google si elle est installée — Réglages → Synthèse vocale).

### Limites

- L'export est plus lent que sur un ordinateur (environ 1 à 3 fois la durée de la vidéo en 1080p
  sur un téléphone récent). Il continue écran éteint ou dans une autre appli.
- Les sous-titres d'un long film prennent du temps, même optimisés : Whisper utilise la version
  la plus rapide adaptée au processeur du téléphone, seulement ses gros cœurs, et ne transcrit que
  les moments où l'on parle (un petit détecteur de voix saute la musique et les silences).
  Les modèles « Précis » et « Très précis » restent nettement plus lents que « Rapide ».
- Clap ne fonctionne pas sur les vieux téléphones 32 bits.

## Fonctionnement (pour le développement)

```
clap/
├── clap/                  code Python commun Windows / Android (+ interface HTML/JS dans ui/)
│   └── android.py         démarrage sur Android, sélecteurs de fichiers, auto-test
└── android/
    ├── app/
    │   ├── build.gradle.kts   Chaquopy (Python 3.12) + OpenCV ; copie ../../clap dans l'APK
    │   ├── clap.keystore      clé de signature fixe (mot de passe clap-android, alias clap)
    │   └── src/main/java/fr/mesapplis/clap/
    │       ├── MainActivity.kt  WebView plein écran, permissions, partage vers Clap, Retour
    │       └── Host.kt          appelé depuis Python : sélecteur, dossiers publics, partage,
    │                            synthèse vocale Android, OpenCV (visages, détourage)
    ├── native/build.sh    compile FFmpeg 8.1 (x264, VP9, Opus, MP3, freetype) et whisper.cpp
    │                      avec le NDK, en bibliothèques lib*.so pour l'APK
    └── tools/test-emulateur.sh   auto-test de l'APK sur un émulateur
```

- **Python sur Android** : [Chaquopy](https://chaquo.com/chaquopy/) embarque Python 3.12 et le
  paquet `clap` (le même que sous Windows), avec Pillow et edge-tts.
- **Interface** : la même page HTML que sous Windows, affichée dans une WebView et servie par le
  petit serveur HTTP local de Clap (qui sert aussi les vidéos à l'aperçu). Le CSS `body.mobile`
  réorganise l'écran quand il est étroit (feuilles du bas, barre 🎞 Médias / ⚙ Réglages).
- **FFmpeg et Whisper** : compilés pour Android par `native/build.sh` et rangés dans l'APK comme
  bibliothèques (`libffmpeg.so`, `libwhisper-cli.so`…) : Android les installe dans un dossier
  exécutable, et Clap les lance exactement comme sous Windows.
- **Visages et détourage** : sous Windows, OpenCV pour Python ; sur Android, OpenCV pour Android
  (mêmes modèles YuNet et U²-Net), appelé par `Host.kt`.
- **Voix hors ligne** : Piper sous Windows, synthèse vocale d'Android sur le téléphone.

### Compilation, test et release

Tout se fait dans GitHub Actions (`.github/workflows/clap-android.yml`), à chaque changement
dans `clap/` :

1. **Outils natifs** : FFmpeg et whisper.cpp compilés pour arm64 (téléphones) et x86_64
   (émulateur), mis en cache tant que `build.sh` ne change pas.
2. **APK** : tests du code Python commun, puis `./gradlew assembleRelease -Pabis=arm64-v8a`
   (APK signé avec `app/clap.keystore`, signature vérifiée), plus un APK de test x86_64.
3. **Auto-test sur émulateur Android 14** : l'appli est lancée en mode test sur une vidéo avec un
   visage qui bouge et une phrase enregistrée. Elle vérifie les encodeurs FFmpeg, trouve et suit
   le visage, exporte une vidéo floutée avec voix déguisée et texte, détoure une image avec l'IA
   et fait les sous-titres avec le vrai Whisper. Résultats (`selftest.json`, journal, capture)
   dans l'artefact `resultats-emulateur`. Puis l'appli est relancée normalement : le test vérifie
   que l'interface s'affiche et met sa capture dans le journal.
4. **Release** `clap-android-v<version>-<build>` avec **Clap.apk**, seulement si tout est passé.

Pour compiler à la main : lancer `native/build.sh arm64-v8a native/libs/arm64-v8a` (NDK requis),
puis `./gradlew assembleRelease` dans `clap/android`.
