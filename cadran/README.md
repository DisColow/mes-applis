# Cadran

**Vos événements Google Agenda sur une horloge de 24 heures, un jour à la fois.** (Android)

Au lieu d'une liste, Cadran dessine votre journée sur un cadran qui fait le tour complet des
24 heures : on voit d'un coup d'œil quand on est occupé, quand on est libre, et où on en est
dans la journée.

| Aujourd'hui | Événement touché | Thème sombre |
|---|---|---|
| ![Aujourd'hui](docs/aujourdhui.png) | ![Événement touché](docs/evenement-touche.png) | ![Thème sombre](docs/sombre.png) |

| Un autre jour | Jour libre | Midi en haut |
|---|---|---|
| ![Demain](docs/demain.png) | ![Jour libre](docs/jour-libre.png) | ![Midi en haut](docs/midi-en-haut.png) |

| Widget sur l'écran d'accueil |
|---|
| ![Widget](docs/widget.png) |

*(Captures faites avec une journée fictive. Elles sont régénérées automatiquement par la
compilation GitHub à chaque changement de l'appli.)*

## Ce que fait l'appli

### Le cadran de 24 heures
- Le tour du cadran = une journée entière : **minuit en haut**, 6 h à droite, **midi en bas**,
  18 h à gauche (ou midi en haut, au choix dans les réglages).
- Chaque **événement est un arc de couleur** (la couleur de l'événement ou de son agenda dans
  Google Agenda), avec son titre écrit le long de l'arc quand il y a la place.
- Les événements qui **se chevauchent** sont placés sur des anneaux différents, de l'extérieur
  vers l'intérieur : rien n'est caché.
- Un événement qui commence la veille (une nuit, par exemple) ou finit le lendemain est coupé
  à minuit ; la liste l'indique avec une flèche (`← 00:00 – 07:00`).
- La **nuit (21 h – 7 h)** est légèrement teintée pour se repérer.

### Aujourd'hui
- Une **aiguille rouge** montre l'heure actuelle ; elle avance toute seule chaque minute.
- Les événements déjà terminés sont estompés.
- Au centre : l'heure, puis l'**événement en cours** ou le **prochain** (« Ensuite à 12:30 : Déjeuner »).
- À minuit, l'appli passe toute seule au jour suivant si vous regardiez « aujourd'hui ».

### Un seul jour à la fois
- **Glissez le doigt** à gauche ou à droite sur le cadran, ou touchez **‹ ›**, pour passer au
  jour suivant ou précédent.
- Touchez la **date** en haut pour choisir n'importe quel jour dans un calendrier.
- **Revenir à aujourd'hui** : le bouton bleu sous la date (ou toucher le centre du cadran).
- Pour les autres jours, le centre affiche le nombre d'événements et le temps occupé.

### Les détails d'un événement
- **Touchez un arc** : l'événement est mis en valeur et ses détails (titre, heures, durée,
  lieu) s'affichent au centre du cadran.
- **Touchez le centre** (ou à nouveau la ligne dans la liste) pour **ouvrir l'événement dans
  Google Agenda** et le modifier.
- Sous le cadran, la **liste des événements du jour** ; les événements « toute la journée »
  (anniversaires, vacances, jours fériés) sont dans des bandeaux au-dessus de la liste.
  Appui long sur une ligne : ouvre directement l'événement.

### Le widget « Cadran du jour »
- Le cadran de la journée **directement sur l'écran d'accueil** : les événements du jour,
  l'aiguille de l'heure, et au centre la date et l'événement en cours (ou le suivant).
- **Toucher le widget** ouvre l'appli.
- Il est **redimensionnable** (appui long sur le widget, puis tirer sur les bords) ; le cadran
  reste rond et s'adapte à la taille.
- Il se met à jour **toutes les 5 minutes** quand le téléphone est allumé (l'aiguille ne bouge
  que d'un degré en 5 minutes), dès que vous quittez l'appli, et au redémarrage du téléphone.
  Un événement ajouté dans Google Agenda y apparaît donc en 5 minutes au plus.
- Il suit les réglages de l'appli (agendas affichés, midi ou minuit en haut) et le thème clair
  ou sombre du téléphone.

**Ajouter le widget** : appui long sur un espace vide de l'écran d'accueil → *Widgets* →
*Cadran* → faire glisser « Cadran du jour » sur l'écran. Il faut avoir ouvert l'appli une fois
et autorisé l'accès à l'agenda.

### Réglages (⚙)
- **Agendas affichés** : cochez les agendas à montrer (par défaut, tous ceux affichés dans
  l'appli Agenda du téléphone).
- **Midi en haut / minuit en haut** du cadran.

## Installation

1. Sur le téléphone, ouvrez la page des
   [releases de Cadran](https://github.com/DisColow/mes-applis/releases?q=cadran&expanded=true)
   et téléchargez **Cadran.apk** (dans « Assets » de la version la plus récente).
2. Ouvrez le fichier. Si Android le demande, autorisez l'installation d'applis depuis le
   navigateur (ou le gestionnaire de fichiers).
3. Lancez **Cadran** et acceptez l'**accès à l'agenda**.

### Signature de l'APK
L'APK est **signé** (schémas v1, v2 et v3) avec la clé propre à Cadran, `app/cadran.keystore`,
versionnée dans le dépôt. Grâce à cette clé fixe, les mises à jour s'installent **par-dessus**
l'ancienne version, sans rien perdre : il suffit d'ouvrir le nouvel APK.
La compilation vérifie la signature avec `apksigner` et refuse de publier un APK signé avec
une autre clé. L'empreinte du certificat est indiquée dans chaque release :

```
SHA-256 : d23624aa6f2b1f7610b54e4a13294d47cea9f9da082a988e6581d6dfc7195086
```

Android affichera quand même « appli d'origine inconnue » ou une vérification Play Protect,
car l'appli n'est pas installée depuis le Play Store : c'est normal, il suffit d'accepter.

### Où l'appli trouve-t-elle mes événements ?
Cadran lit l'**agenda du téléphone**, qu'Android synchronise lui-même avec votre compte Google.
Il n'y a donc **aucun compte à configurer** ni connexion internet propre à l'appli. Il faut
simplement que la synchronisation de l'agenda soit active :
*Réglages d'Android → Comptes → (votre compte Google) → Synchronisation → Agenda*.
Un événement ajouté sur l'ordinateur apparaît dans Cadran dès que le téléphone l'a synchronisé
(l'affichage se met à jour tout seul).

L'appli n'a que la permission de **lire** l'agenda : elle ne peut rien modifier ni envoyer.

## Limites connues
- Les événements que vous avez **refusés** et les événements annulés ne sont pas affichés.
- Un événement de durée nulle (un simple rappel) est dessiné comme un petit trait de 5 minutes.
- Le titre n'est écrit sur l'arc que si l'événement est assez long ; sinon il apparaît
  en le touchant, et dans la liste.
- Avec beaucoup d'événements qui se chevauchent en même temps, les anneaux deviennent fins.
- Les heures suivent le fuseau horaire du téléphone.

## Développement

Le code est dans `app/src/main/java/fr/mesapplis/cadran/` :

| Fichier | Rôle |
|---|---|
| `DayLogic.kt` | Calculs sans Android : découpage au jour, répartition sur les anneaux, angles, textes. |
| `CalendarSource.kt` | Lecture des agendas et des événements du jour (`CalendarContract`). |
| `ClockView.kt` | Le cadran : dessin, toucher d'un arc, glissement pour changer de jour. |
| `MainActivity.kt` | L'écran : en-tête, navigation entre les jours, liste, réglages. |
| `DayWidget.kt` | Le widget : dessine le même cadran dans une image, rafraîchie toutes les 5 minutes. |
| `Prefs.kt` | Réglages enregistrés (agendas choisis, midi en haut). |

Compiler et tester (JDK 17 et SDK Android) :

```bash
./gradlew testDebugUnitTest assembleRelease
```

Régénérer les captures d'écran (dans `app/build/preview/`, avec une journée fictive) :

```bash
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'
```

Le workflow `.github/workflows/cadran-android.yml` lance les tests, compile l'APK signé avec la
clé `app/cadran.keystore` (et vérifie la signature), publie une release `Cadran.apk` et met à jour `docs/` avec les
nouvelles captures. Pour une nouvelle version, augmenter `versionCode` et `versionName` dans
`app/build.gradle.kts`.
