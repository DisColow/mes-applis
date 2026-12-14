# Mes applis

Les applis de ce dépôt, une par dossier (et une branche par appli).

## Les applis

| Appli | Plateforme | Description | Télécharger |
|---|---|---|---|
| **Relance** | Android | Après chaque événement de l'agenda, demande si c'est fait (et coche l'événement) ; rappelle chaque tâche Google Tasks par sa propre notification et insiste sur ce qui est en retard, en journée quand l'agenda est libre. Le matin, au premier déverrouillage, affiche toute la journée en plein écran, à lire jusqu'au bout. | [Relance.apk](https://github.com/DisColow/mes-applis/releases?q=relance&expanded=true) |
| **VoxTune** | Android | Auto-tune en temps réel : on chante dans le micro et on entend sa voix corrigée dans le casque, avec un mode Studio pour enregistrer puis réécouter corrigé. | [VoxTune.apk](https://github.com/DisColow/mes-applis/releases?q=voxtune&expanded=true) |
| **MicBoard** | Windows | Envoie des sons (jeux, fichiers audio) dans le micro, mélangés à la voix, pour Discord, les jeux ou OBS. | [MicBoard.exe](https://github.com/DisColow/mes-applis/releases?q=micboard&expanded=true) |
| **Cadeaux GO** | Android | Pour Pokémon GO : ouvre les cadeaux reçus et en envoie à tes amis, et transfère les Pokémon 0, 1 et 2 étoiles en gardant les spéciaux (shiny, légendaires, favoris…), en touchant l'écran à ta place. | [CadeauxGO.apk](https://github.com/DisColow/mes-applis/releases?q=cadeaux-go&expanded=true) |
| **Cadran** | Android | Affiche les événements de Google Agenda sur une horloge de 24 h, un jour à la fois : chaque événement est un arc de couleur, avec l'aiguille de l'heure actuelle. Widget pour l'écran d'accueil. | [Cadran.apk](https://github.com/DisColow/mes-applis/releases?q=cadran&expanded=true) |
| **Clap** | Windows | Montage vidéo léger et rapide : vidéos et photos bout à bout, coupes, musique, titres, vitesse et fondus, superpositions avec fond transparent (couleur unie ou détourage par IA), son séparable et volume par piste, taille de vidéo libre, sous-titres automatiques avec Whisper (dont « un mot par sous-titre »), anonymisation (flou des visages, voix déguisée), mode fun avec voix de synthèse (faux reportage, documentaire animalier, bande-annonce, télé-achat, arrêt sur image, « À suivre… »), sous-titres animés façon TikTok, recadrage qui suit le visage, puis export en vidéo (MP4, MKV, WebM) ou seulement en audio (MP3, WAV, M4A, FLAC). | [Clap.exe](https://github.com/DisColow/mes-applis/releases?q=clap&expanded=true) |
| **Clap** | Android | La même appli de montage vidéo sur le téléphone, avec toutes ses fonctions (superpositions détourées, sous-titres Whisper, flou des visages, voix déguisée, mode fun…), adaptée au tactile ; export dans la Galerie et partage direct. | [Clap.apk](https://github.com/DisColow/mes-applis/releases?q=clap-android&expanded=true) |
| **Impulsions** (ex-Croix) | Android | Pour freiner les impulsions qui blessent les autres (se moquer, dire quelque chose de blessant…) : rappels en plein écran (avec un carillon, impossibles à fermer pendant quelques secondes) à des moments imprévisibles, avec quoi faire à la place, bouton Pause pour le moment où l'envie monte, carnet des fois où on a tenu bon ou dérapé, et aide pour réparer. Widget « impulsion du jour ». Tout est expliqué pas à pas, sans jargon, avec un guide intégré. | [Impulsions.apk](https://github.com/DisColow/mes-applis/releases?q=impulsions&expanded=true) |
| **Miaou** | Android | Traducteur humain → chat : on parle (ou on écrit), l'appli devine l'intention de la phrase (bonjour, faim, câlin, colère, peur…) et la rejoue avec des enregistrements de vrais chats (miaous, trilles, ronrons, feulements…) choisis d'après les études sur la communication du chat, prononcés par un chat animé. | [Miaou.apk](https://github.com/DisColow/mes-applis/releases?q=miaou&expanded=true) |

Chaque lien ouvre les releases de l'appli : la plus récente est en haut, le fichier est dans « Assets ».
Les explications détaillées de chaque appli sont dans le README de son dossier, sur sa branche.

## Règle pour les branches

**Chaque branche doit porter un nom explicite** : en lisant son nom, on doit comprendre
de quelle appli elle parle et ce qu'elle change, sans avoir à l'ouvrir.

Forme conseillée : `<appli>/<ce-que-ça-fait>`, en minuscules, avec des tirets.

| ✅ Explicite | ❌ Pas explicite |
|---|---|
| `micboard/premiere-version` | `test` |
| `voxtune/mode-studio` | `claude/zealous-galileo-05acwz` |
| `voxtune/corrige-compilation-apk` | `ccr-5bace72c-s0n1bl` |

Les noms générés automatiquement (suite de lettres et de chiffres, noms aléatoires…) sont à
renommer avant de travailler dessus.

## Règle pour les applis Android : une release avec l'APK

**Chaque appli Android doit avoir son workflow GitHub Actions** (`.github/workflows/<appli>-android.yml`)
qui, à chaque modification du dossier de l'appli :

1. lance les tests et compile l'APK ;
2. **publie une release GitHub** contenant l'APK (`<Appli>.apk`), pour pouvoir l'installer
   directement depuis le téléphone (page *Releases* du dépôt).

**La release doit indiquer brièvement ce qu'elle contient** : quelques lignes sur les nouveautés
ou corrections de cette version (par exemple le message du dernier commit), en plus de la version
et de la branche d'où elle a été compilée.

Pour que les mises à jour s'installent par-dessus l'ancienne version, l'APK doit toujours être
signé avec la même clé (clé de signature versionnée dans le dossier de l'appli).

## Règle pour ce README : tenir la liste des applis à jour

**Ce README doit être mis à jour régulièrement** pour recenser toutes les applis du dépôt :
à chaque nouvelle appli (ou quand une appli change de nom, de rôle ou de plateforme),
ajouter ou corriger sa ligne dans le tableau « Les applis » ci-dessus, avec :

- son **nom** et sa **plateforme** ;
- une **courte description** (une ou deux phrases : ce qu'elle fait, pour qui) ;
- un **lien de téléchargement** vers ses releases
  (`https://github.com/DisColow/mes-applis/releases?q=<appli>&expanded=true`).

## Règle pour chaque appli : un README détaillé, avec captures d'écran

**Chaque branche doit contenir un README détaillé de son appli** (`<appli>/README.md`), qui explique :

- à quoi sert l'appli et ce qu'elle fait, fonction par fonction ;
- comment l'installer et la configurer, étape par étape (autorisations, comptes, réglages…) ;
- comment l'utiliser au quotidien, et ses limites connues ;
- comment la compiler et la tester (pour le développement).

Le README doit comporter des **captures d'écran** des écrans principaux (et des notifications, s'il y en a),
rangées dans le dossier de l'appli (par exemple `<appli>/docs/`) et affichées dans le README.
Il est mis à jour en même temps que l'appli, dès qu'une fonction change.
