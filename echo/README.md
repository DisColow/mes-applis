# Écho

**Écho clone ta voix, puis la fait parler dans 43 langues.** Tu lis un texte à voix haute, de 20 secondes à 4 minutes, ou tu choisis des
fichiers où tu parles. Ensuite tu écris en français, l'appli traduit, et c'est ta voix qui le dit en anglais, en japonais ou en arabe.

Tout se passe dans le téléphone : ni ta voix, ni tes fichiers, ni tes textes ne sont envoyés sur internet.

📥 **[Télécharger Echo.apk](https://github.com/DisColow/mes-applis/releases?q=echo-v&expanded=true)**
(la release la plus récente est en haut, le fichier est dans « Assets »). Android 10 ou plus, 64 bits.

## Captures

| Premier lancement | Cloner : micro et fichiers | Mes voix |
|---|---|---|
| ![Premier lancement](docs/accueil.png) | ![Nouvelle voix](docs/cloner.png) | ![Mes voix](docs/voix.png) |

| Fiche d'une voix | Faire parler | Choix de la langue |
|---|---|---|
| ![Fiche](docs/fiche.png) | ![Parler](docs/parler.png) | ![Langues](docs/langues.png) |

| Texte à lire pendant l'enregistrement |
|---|
| <img src="docs/enregistrer.png" width="260" alt="Texte à lire"> |

| Créations | Thème sombre, réglages de la parole | Confirmation |
|---|---|---|
| ![Créations](docs/creations.png) | ![Thème sombre](docs/parler_sombre.png) | ![Suppression](docs/supprimer.png) |

| Notification du téléchargement | Notification pendant la parole |
|---|---|
| ![Téléchargement](docs/notif_telechargement.png) | ![Parole en préparation](docs/notif_parole.png) |

Les voix de ces captures sont des exemples.

## Installation

1. Ouvre **Echo.apk** sur le téléphone et installe-le (accepte les « sources inconnues » si Android le demande).
2. Touche **Télécharger** pour récupérer le moteur de voix : 865 Mo, une seule fois, de préférence en Wi-Fi. Tu peux quitter
   l'appli, le téléchargement continue et reprend après une coupure.
3. Le micro n'est demandé que si tu t'enregistres. Les notifications montrent l'avancement.

Aucun compte ni aucune clé ne sont nécessaires. Un téléphone récent avec 6 Go de mémoire ou plus est conseillé.

## Utilisation

### Cloner une voix

Touche **Cloner ma voix** (ou **Nouvelle voix**), puis ajoute une ou plusieurs sources :

- **M'enregistrer** : un texte de 4 minutes en 6 petites histoires t'est proposé, à faire défiler à ton rythme. Tu peux t'arrêter
  quand tu veux (20 secondes suffisent, une minute ou plus est mieux) ou dire autre chose. L'enregistrement dure 6 minutes au plus.
- **Des fichiers** : MP3, WAV, M4A, OGG, message vocal, vidéo… tout ce que le téléphone sait lire. Tu peux en choisir plusieurs
  d'un coup. Seules les 5 premières minutes de chaque fichier sont lues.
- **Partager vers Écho** depuis une autre appli (messagerie, galerie, dictaphone) marche aussi.

Écho retire les silences et signale un son saturé, bruyant ou trop court. Si un fichier contient plusieurs personnes, il garde la voix
la plus présente dans l'ensemble des sources et ignore l'autre : la fiche de la voix le dit.

Écho écoute jusqu'à 5 minutes de voix en tout, partagées entre les sources.

Pour une bonne copie : une minute ou plus, au calme, sans musique, en parlant naturellement. Sur la fiche d'une voix, tu peux
**ajouter** ou **retirer des sources**, **écouter l'original** pour comparer, la renommer ou la supprimer.

### La faire parler

1. Dans **Parler**, choisis la voix et la langue.
2. Écris ton texte. S'il n'est pas dans la langue parlée, il est traduit. **Voir la traduction d'abord** permet de la relire et de la corriger.
3. Touche **Faire parler**. Tu peux quitter l'appli pendant la préparation, une notification te prévient.

Pour dire un texte déjà écrit dans la bonne langue, mets la même langue des deux côtés. Dans **Vitesse**, tu peux ralentir, accélérer, ou
**renforcer la ressemblance** : la voix est un peu plus proche de l'original, mais parfois moins bien articulée, et deux fois plus longue à préparer.

### Garder et partager

Chaque phrase est rangée dans **Créations** : réécoute-la, **partage-la** (en M4A) ou **enregistre-la** dans `Musique/Écho`.

## Langues

Français, anglais, espagnol, allemand, italien, portugais, néerlandais, arabe, bengali, bulgare, chinois, coréen, danois, finnois, géorgien,
grec, gujarati, hébreu, hindi, hongrois, indonésien, japonais, kannada, malais, malayalam, marathi, norvégien, odia, ourdou, pendjabi,
polonais, roumain, russe, slovaque, suédois, tagalog, tamoul, tchèque, télougou, thaï, turc, ukrainien, vietnamien.

La traduction existe pour toutes sauf le malayalam, l'odia et le pendjabi : pour celles-là, écris directement dans la langue.

## Limites connues

- La voix est ressemblante, pas identique : le timbre passe bien, les tics et l'accent beaucoup moins. Une source bruyante ou très courte
  donne une copie moins fidèle.
- Le résultat change un peu à chaque texte. Si une phrase sonne mal, modifie-la légèrement et recommence.
- Le débit est réglé par la langue et la vitesse choisie, pas par ta façon de parler.
- La traduction automatique peut se tromper : relis-la quand c'est important.
- Les nombres sont écrits en lettres avant d'être dits, sauf en bengali, télougou, marathi, gujarati, kannada, malayalam, pendjabi, odia et ourdou.
- Les voix et les créations ne sont pas sauvegardées ailleurs : désinstaller l'appli les efface.
- Ne clone que ta voix, ou celle de quelqu'un qui est d'accord, et dis à ceux qui écoutent que c'est une voix de synthèse.

## Vie privée

Internet sert à télécharger le moteur et, au premier usage d'une langue, son dictionnaire de traduction (environ 30 Mo). La traduction utilise
ML Kit, de Google, qui fonctionne dans le téléphone mais envoie à Google des statistiques d'utilisation, sans les textes.
D'une voix, Écho garde son empreinte et un extrait de 10 secondes, pour la comparaison ; les enregistrements complets ne sont pas conservés.

## Comment ça marche

1. **Écoute** : chaque source est décodée, ramenée à 16 000 Hz, débarrassée de ses silences et coupée en morceaux de 6 secondes.
2. **Empreinte** : un encodeur résume chaque morceau en 192 nombres qui décrivent le timbre. Ceux qui se ressemblent sont réunis en une
   moyenne ; les autres viennent d'une autre personne et sont écartés. La forme colorée de chaque voix est dessinée à partir de ces nombres.
3. **Traduction** par ML Kit, puis nombres écrits en lettres par ICU.
4. **Parole** : ZONOS3-Mini écrit le son par petits pas à partir de l'empreinte et du texte, et ZAC-1 en fait de l'audio. Une phrase coupée,
   abandonnée en route ou qui s'emballe est refaite. La vitesse est réglée surtout sur le son fini, sans changer la hauteur de la voix. Renforcer la ressemblance calcule aussi la phrase sans la voix, et accentue la différence entre les deux.

Mesures faites sur ordinateur avec un second modèle de reconnaissance de locuteur (1 = même son, moins de 0,3 pour deux personnes différentes) et Whisper
pour relire : sur 2 voix et 12 langues, ressemblance moyenne de 0,70 et 2,4 % de lettres fausses. En renforçant la ressemblance (8 langues) :
0,75 et 5,7 %, surtout à cause du russe et de l'arabe. Plus de voix aide un peu : sur 9 lecteurs,
l'empreinte tirée de 20 secondes, 1 minute et 4 minutes ressemble à 0,91, 0,93 et 0,94 à celle d'un autre chapitre lu par la même personne.
Dans les langues peu connues de Whisper (géorgien, kannada, bengali, odia…), la prononciation n'a pas pu être vérifiée.

## Développement

Kotlin, Jetpack Compose. JDK 17 et SDK Android 36.

```bash
cd echo
./gradlew testDebugUnitTest                 # son, empreintes, nombres, découpage du texte
./gradlew assembleRelease                   # app/build/outputs/apk/release/
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*CapturesTest*'   # captures dans app/build/captures
```

- `VoixTest` clone et parle avec les vrais modèles, sur PC (variables `ECHO_MOTEUR`, `ECHO_WAV`, `ECHO_LANGUES`, `ECHO_SORTIE`, `ECHO_TEXTE`, `ECHO_VITESSE`, `ECHO_FORT`).
- **Essai complet** dans un émulateur : `./gradlew -PessaiEmulateur assembleRelease assembleReleaseAndroidTest`, puis
  `bash echo/outils/essai_emulateur.sh` depuis la racine du dépôt.
- `outils/empreinte.py` convertit l'encodeur de voix et le compare à l'original. Le workflow `echo-empreinte.yml` le publie dans la release
  `echo-empreinte-1`. Les autres fichiers du moteur sont ceux des voix naturelles de Conteur (release `conteur-voix-1`) : ne supprime aucune des deux.
- Le workflow `echo-android.yml` lance les tests et l'essai dans l'émulateur, puis publie la release. `NOUVEAUTES.md` en est le texte.
- Clé de signature fixe : `app/echo.keystore`.

Voix : [ZONOS3-Mini](https://huggingface.co/Zyphra/ZONOS3-Mini) et [ZAC-1](https://huggingface.co/Zyphra/ZAC-1), de Zyphra (Apache 2.0),
exécutés par [ONNX Runtime](https://github.com/microsoft/onnxruntime) (MIT). Traduction : [ML Kit](https://developers.google.com/ml-kit/language/translation).
Nombres : [ICU](https://icu.unicode.org/) (licence Unicode).
