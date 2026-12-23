# Départ

**GPS de planification pour Android** : tu indiques où tu dois être et à quelle heure, et Départ
calcule **quand commencer à te préparer**, **quand marcher jusqu'à la voiture** et **quand démarrer**,
d'après le **trafic** prévu. Il te le **rappelle** par notification, bloque les **créneaux dans ton agenda**,
annonce le prix des **péages** et la **consommation** (carburant ou électricité), puis te **guide**
à la voix jusqu'à destination en te prévenant des **priorités à droite**.

| Accueil | Un trajet | Coûts et agenda |
|---|---|---|
| ![Accueil](docs/accueil.png) | ![Trajet](docs/trajet.png) | ![Coûts et agenda](docs/trajet-suite.png) |

| Nouveau trajet | Suite du formulaire | Guidage |
|---|---|---|
| ![Nouveau trajet](docs/nouveau-trajet.png) | ![Suite du formulaire](docs/nouveau-trajet-suite.png) | ![Guidage](docs/guidage.png) |

| Notifications | Véhicule électrique | Véhicules |
|---|---|---|
| ![Notifications](docs/notifications.png) | ![Trajet en électrique](docs/trajet-electrique.png) | ![Véhicules](docs/vehicules.png) |

| Réglages | Thème sombre |
|---|---|
| ![Réglages](docs/reglages.png) | ![Sombre](docs/sombre.png) |

*Captures générées automatiquement par le workflow à partir de trajets fictifs (sur de vrais itinéraires).*

<p align="center"><img src="docs/transitions.gif" width="300" alt="Animations : ouverture d'un trajet puis retour à l'accueil"><br>
<em>Animations (version 1.2) : passage de l'accueil à un trajet, tracé de l'itinéraire, retour.</em></p>

---

## Ce que fait l'appli

### 1. Planifier un trajet à rebours

On part de l'heure où il faut **arriver** (ou de l'heure où l'on veut **monter en voiture**), et on
remonte le temps :

```
Arrivée voulue                           9 h 30
− marge (arriver un peu en avance)       5 min
− route, avec le trafic prévu à l'heure  1 h 47   → démarrer à 7 h 38
− marche jusqu'à la voiture              4 min    → partir de chez soi à 7 h 34
− préparation                            20 min   → commencer à se préparer à 7 h 14
```

- **Préparation** et **marche jusqu'à la voiture** se règlent pour chaque trajet (avec des valeurs par
  défaut dans les réglages).
- **Voiture garée** : bouton « Garée ici » sur l'accueil. Départ enregistre l'endroit, propose le temps
  de marche calculé depuis ta position (4,8 km/h, avec les détours), et **calcule la route à partir de
  la voiture**. Quand tu arrives au bout d'un guidage, la voiture est enregistrée à destination.
- **Trafic** : la durée de route dépend de l'heure de départ, qui dépend elle-même de la durée… Départ
  recalcule jusqu'à ce que l'heure de départ ne bouge plus (2 ou 3 calculs).
- **Depuis l'agenda** : choisis un événement des 7 prochains jours qui a un lieu ; la destination, l'heure
  d'arrivée et le titre sont repris.
- **Partir maintenant** : calcule tout de suite, avec le trafic actuel.
- **Éviter les péages** : au choix pour chaque trajet. Quand l'itinéraire passe par des péages, Départ
  calcule aussi la version **sans péage** et indique le temps perdu et l'argent économisé.

### 2. Coûts : péages et énergie

- **Péages** :
  - avec **Google**, le **prix exact** donné par Google (selon le véhicule) ;
  - avec **TomTom**, Départ connaît les kilomètres à péage et les multiplie par un **tarif moyen au km**
    (0,10 €/km par défaut, réglable ; × 1,5 pour la classe 2) : c'est une **estimation**, signalée par « ≈ » ;
  - **sans clé**, les longs tronçons d'autoroute (« A … ») sont comptés comme payants : estimation grossière.
  - Les tronçons à péage sont en **violet** sur la carte du trajet.
- **Consommation** : pour chaque véhicule, tu donnes la consommation à **50, 90 et 130 km/h**. Départ
  l'applique à chaque morceau de l'itinéraire selon sa vitesse moyenne (ville, route, autoroute), puis
  multiplie par le prix :
  - **thermique** (essence, gazole, GPL) : litres et euros ; en ville on compte 25 % de plus (arrêts) ;
  - **électrique** : kWh et euros, et **batterie restante à l'arrivée** (alerte si moins de 10 %).
- Plusieurs véhicules possibles (modèles de départ : citadine, berline gazole, SUV, électriques).

### 3. Rappels

Pour chaque trajet, des notifications à l'heure exacte (même téléphone en veille, et après un redémarrage) :

| Quand | Notification |
|---|---|
| 10 min avant la préparation (réglable, ou aucune) | « Dans 10 min : prépare-toi » |
| Début de la préparation | « Commence à te préparer » + heure de départ |
| Heure de partir | « C'est l'heure : va à la voiture » + durée de route, bouchons, péages, et bouton **Guider** |
| Trafic changé | « Trafic : départ avancé » (ou retardé) avec la nouvelle heure |

**Le trafic est revérifié deux fois** (15 min avant le premier rappel, et 8 min avant de partir). Si l'heure
de départ bouge de 3 minutes ou plus, les rappels **et les créneaux d'agenda** sont décalés, et une
notification prévient. Les petits écarts ne dérangent pas.

### 4. Créneaux dans l'agenda (au choix, pour chaque trajet)

Option **« Mettre le trajet dans l'agenda »** dans le formulaire du trajet, et interrupteur
**« Dans l'agenda »** sur sa fiche pour l'ajouter ou le retirer après coup (l'accès à l'agenda est demandé
la première fois). Dans l'agenda choisi dans les réglages (synchronisé avec Google Agenda), trois
événements « occupé » sont ajoutés :
**🚗 Se préparer — destination**, **🚗 Marcher jusqu'à la voiture**, **🚗 Route vers destination**,
avec la distance, les bouchons, les péages et la consommation dans la description. Modifier ou supprimer
le trajet met à jour ou retire ces créneaux.

### 5. Guidage (GPS)

« Guider jusqu'à destination » (ou le bouton **Guider** de la notification) ouvre le guidage de Départ :

- **bandeau** de la prochaine manœuvre (flèche, distance, rue), et « Puis … » quand deux manœuvres se suivent ;
- **voix** en français : à l'avance (« Dans 300 mètres, tourne à droite sur rue Madame de Sévigné ») puis au
  moment de tourner ; sur voie rapide, une annonce supplémentaire à 1 ou 2 km ;
- carte dessinée qui suit la position, **orientée dans le sens de la marche**, zoom selon la vitesse ;
- **heure d'arrivée**, distance et temps restants, vitesse ;
- **recalcul automatique** si tu sors de l'itinéraire (avec le trafic actuel) ;
- l'écran reste allumé ; bouton pour couper la voix.

Tu peux aussi préférer **Waze** ou **Google Maps** (réglage « Guidage », ou boutons sur la fiche du trajet).

### Animations

Depuis la version 1.2, l'appli est animée :

- **transitions entre écrans** : l'écran ouvert glisse depuis la droite pendant que le précédent recule
  et s'efface ; le bouton retour fait l'inverse ;
- les **cartes arrivent en cascade**, l'une après l'autre, et le bouton du bas remonte en place ;
- sur la fiche d'un trajet, l'**itinéraire se dessine** du départ vers l'arrivée, puis le point d'arrivée apparaît ;
- boutons, puces et tuiles **s'enfoncent légèrement** quand on les touche ; la valeur changée par **+ / −**
  ou la puce choisie fait un petit **« pop »** ; les interrupteurs finissent de glisser avant que l'écran se mette à jour ;
- pendant le calcul, une **roue de chargement** remplace le sablier ;
- en guidage, la carte **avance et tourne en douceur** entre deux positions GPS (au lieu de sauter chaque seconde),
  le bandeau **glisse** quand la manœuvre change et l'alerte de carrefour **tombe puis pulse**.

Les animations suivent le réglage Android *Options pour les développeurs → Échelle d'animation* :
à 0, elles sont désactivées.

### 6. Alertes priorité à droite

Pendant le guidage, Départ télécharge au fur et à mesure (par tranches de 3 km) les rues autour de
l'itinéraire depuis **OpenStreetMap** et analyse chaque carrefour :

- une rue **arrive par la droite**, **sans stop ni cédez-le-passage** de son côté, **sans feu** et hors
  **rond-point**, et tu n'es pas sur une **route principale** → **« Attention, priorité à droite dans 100 mètres »**
  (bip + voix + bandeau orange, triangle sur la carte) ;
- un **stop** ou un **cédez-le-passage** de ton côté → « Stop dans 150 mètres » / « Cédez le passage… » ;
- sont ignorés : sens uniques qui partent du carrefour, sorties de parking et voies privées, routes
  nationales/principales et départementales hors agglomération (où les rues qui arrivent ont un stop).

L'alerte arrive assez tôt pour ralentir (environ 9 secondes avant, entre 70 et 200 m).
**C'est une aide** : les données OpenStreetMap peuvent être incomplètes (panneau non saisi) ; les panneaux
sur place font toujours foi. L'alerte se désactive dans les réglages.

---

## Installation

1. Sur le téléphone (Android 10 ou plus), ouvre la page
   [Releases](https://github.com/DisColow/mes-applis/releases?q=depart&expanded=true), télécharge
   **Depart.apk** (dans « Assets ») et ouvre-le. Autorise l'installation depuis le navigateur si demandé.
2. Au premier lancement, accepte :
   - la **localisation** (point de départ, voiture garée, guidage) ;
   - les **notifications** (rappels).
3. Au premier trajet, accepte l'accès à l'**agenda** (créneaux et « Depuis l'agenda »). L'agenda utilisé
   se choisit dans les réglages (ou « Aucun agenda »).
4. Sur Android 12, si les rappels arrivent en retard, utilise « Autoriser les rappels à l'heure exacte »
   dans les réglages (automatique à partir d'Android 13).

### Avoir le trafic : une clé TomTom (gratuite) ou Google

Sans clé, les itinéraires sont calculés **sans trafic** (serveur public OSRM). Pour le trafic :

- **TomTom** (conseillé, gratuit) : crée un compte sur *developer.tomtom.com*, copie la clé
  (« API Key ») de ton tableau de bord et colle-la dans **Réglages → Clé TomTom**. Le niveau gratuit
  permet 2 500 calculs par jour (un trajet en utilise 3 à 6, plus 1 par recalcul).
- **Google** (prix exact des péages) : dans la console Google Cloud, active **Routes API**, crée une clé
  et colle-la dans **Réglages → Clé Google Routes**. Google offre un volume gratuit chaque mois puis facture.

« Automatique » utilise TomTom si sa clé est remplie, sinon Google, sinon le calcul sans clé.

### Réglages

| Réglage | Par défaut |
|---|---|
| Service d'itinéraire, clés | Automatique |
| Temps de préparation | 15 min |
| Marche jusqu'à la voiture | 3 min |
| Marge pour arriver en avance | 5 min |
| Tarif moyen des autoroutes (estimation) | 0,10 €/km |
| Adresse de la maison (départ si la position est introuvable) | — |
| Prévenir avant la préparation | 10 min |
| Revérifier le trafic avant de partir | oui |
| Agenda des créneaux | premier agenda Google |
| Guidage | celui de Départ (ou Waze, Google Maps) |
| Voix, alertes priorité à droite | oui |

---

## Au quotidien

1. **＋ Nouveau trajet** : cherche la destination, choisis « Arriver à » et l'heure, ajuste la préparation
   et la marche, le véhicule, les péages et l'agenda, puis **Calculer et planifier** (bouton toujours visible
   en bas de l'écran ; toucher les boutons du formulaire ne fait plus remonter la page).
2. La fiche du trajet montre la carte, les horaires, les coûts en tuiles et l'interrupteur d'agenda. L'accueil
   affiche le prochain départ en grand dans le bandeau, avec un compte à rebours (« 19 min avant de commencer
   à te préparer »).
3. Laisse les notifications te dire quand te préparer et partir ; touche **Guider** pour lancer le GPS.
4. En arrivant, la voiture est mémorisée à destination pour le retour.

### Limites connues

- Pas de fond de carte (rues et bâtiments) : la carte dessine l'itinéraire et les rues voisines seulement.
  Pour une vraie carte, utilise Waze ou Google Maps depuis la fiche.
- Le guidage s'arrête si l'écran est éteint ou si l'appli est fermée (l'écran reste allumé pendant le guidage).
- Les péages TomTom et sans clé sont des **estimations** au kilomètre ; seul Google donne le prix exact.
- Pas de bornes de recharge sur le trajet (seulement l'alerte batterie trop juste).
- Les priorités à droite dépendent de la qualité d'OpenStreetMap ; il faut internet pendant le guidage.
- Le trafic des trajets lointains (plusieurs jours) est une prévision (trafic habituel à cette heure).

---

## Développement

```
depart/
├── app/src/main/java/fr/mesapplis/depart/
│   ├── MainActivity.kt   écrans : accueil, nouveau trajet, fiche, véhicules, réglages
│   ├── NavActivity.kt    guidage GPS (voix, bandeau, carte, recalcul, carrefours)
│   ├── Navigator.kt      suivi de la position et annonces (sans Android, testé)
│   ├── Priority.kt       analyse des carrefours OpenStreetMap (priorité à droite, stop…)
│   ├── Routing.kt        TomTom, Google Routes, OSRM ; itinéraire pour une heure d'arrivée
│   ├── Planner.kt        horaires à rebours, consommation, péages, mise en forme
│   ├── Trips.kt          calcul complet d'un trajet, agenda et rappels
│   ├── Reminders.kt      rappels (AlarmManager) et revérification du trafic
│   ├── CalendarSync.kt   créneaux dans l'agenda
│   ├── Places.kt         recherche d'adresse, position, événements de l'agenda
│   ├── MapView.kt        carte dessinée et flèches de manœuvre
│   ├── Anim.kt           animations (transitions, cascade, appui, pop)
│   ├── Model.kt, Store.kt, Geo.kt, Ui.kt
├── app/src/test/          tests (logique, itinéraires, carrefours, guidage, rappels) et captures
└── app/depart.keystore    clé de signature fixe (mises à jour par-dessus l'ancienne version)
```

Compiler et tester (JDK 17, SDK Android) :

```
cd depart
./gradlew testDebugUnitTest          # tests
./gradlew assembleRelease            # APK signé : app/build/outputs/apk/release/
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'   # captures dans app/build/preview
```

Le test `animationImages` enregistre aussi les images successives d'une transition dans
`app/build/preview/anim/` ; `docs/transitions.gif` en est l'assemblage (300 px de large, 40 ms par image).

Le workflow `.github/workflows/depart-android.yml` lance les tests, compile l'APK, vérifie sa signature,
publie une **release** `depart-v<version>-<build>` avec **Depart.apk** et le résumé du dernier commit,
puis met à jour les captures de `docs/`.
