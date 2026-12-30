# Priorité

Appli Android qui te prévient, en voiture, quand tu approches d'un carrefour où tu dois **céder la priorité à droite**.

> **Attention.** Priorité devine les priorités à droite à partir d'une carte. Elle peut en oublier ou se tromper.
> **Pas d'alerte ne veut jamais dire « je peux passer ».** Les panneaux, les feux et ce que tu vois passent avant l'appli.

| Accueil | Rien de proche | Alerte | Après le trajet |
|---|---|---|---|
| ![Accueil](docs/accueil.png) | ![Surveille](docs/surveille.png) | ![Alerte](docs/alerte.png) | ![Trajet](docs/trajet.png) |

## Ce qu'elle fait

- **Alerte avant le carrefour** : voix (« Priorité à droite »), ou carillon, et vibration. La musique baisse le temps de l'annonce.
- **Écran de conduite** : le carrefour vu du dessus, avec la rue de droite en rouge et la distance. Il marche aussi à l'horizontale.
- **Par-dessus Waze ou Maps** : le panneau se pose sur l'autre appli pendant l'alerte. Sans l'autorisation, une notification le remplace.
- **Vélos à contresens** : prévient quand seuls des vélos peuvent venir de droite, dans une rue à sens unique.
- **Corrections** : après le trajet, dis si chaque alerte était juste. Un « non » fait taire ce carrefour, dans ce sens.
- **Cartes gardées dans le téléphone** : elles se téléchargent en roulant, ou d'avance pour rouler sans réseau.
- **Elle dit quand elle ne sait pas** : GPS coupé, carte absente ou route inconnue s'affichent clairement.

![Alerte à l'horizontale](docs/paysage.png)

| Par-dessus une autre appli | Notification d'alerte | Pendant la conduite |
|---|---|---|
| ![Bulle](docs/bulle.png) | ![Alerte](docs/notification_alerte.png) | ![Conduite](docs/notification.png) |

## Installer

1. Ouvre les [releases](https://github.com/DisColow/mes-applis/releases?q=priorite&expanded=true) sur ton téléphone (Android 8 ou plus) et télécharge `Priorite.apk`.
2. Ouvre le fichier et accepte l'installation depuis cette source.
3. Touche **Démarrer la conduite**, lis l'avertissement, puis autorise la **position exacte** et les notifications.
4. Si tu roules avec Waze ou Maps, touche **Autoriser** sur l'accueil pour l'affichage par-dessus les autres applis.

![Avertissement](docs/avertissement.png)

## Au quotidien

1. Avant de partir, touche **Démarrer la conduite**. Tu peux ensuite ouvrir ton GPS ou éteindre l'écran.
2. À l'arrivée, touche **Arrêter**, dans l'appli ou dans la notification. Sinon, elle s'arrête seule après 30 minutes sans rouler.
3. À l'arrêt, réponds aux questions de **Dernier trajet**.

**Voir et entendre un exemple** permet de régler le volume avant de partir.

## Réglages

![Réglages](docs/reglages.png)

- **Quand prévenir** : *Presque sûr*, *Équilibré* (conseillé) ou *Au moindre doute*.
- **Combien de temps avant** : 4, 6 ou 9 secondes.
- **Son**, **vibration**, **vélos**, **affichage par-dessus les autres applis**.
- **Cartes** : préparer la zone autour de toi, ou tout effacer.

## Comment elle décide

En France, sans feu ni panneau, on cède le passage à ce qui vient de droite (article R415-5 du code de la route).
Pour chaque carrefour devant toi, l'appli lit la carte [OpenStreetMap](https://www.openstreetmap.org/copyright) :

1. Quelqu'un peut-il arriver de droite ? Les rues à sens unique qui s'éloignent sont écartées.
2. Y a-t-il un feu, un stop, un cédez-le-passage, un rond-point ou une route prioritaire ? Alors pas d'alerte.
3. Est-ce une allée privée ou un parking ? Pas d'alerte.
4. Sinon, l'importance des deux rues et la limite de vitesse disent si la priorité à droite est probable, possible ou peu probable.

## Limites

- Un panneau absent de la carte donne une alerte en trop. Une rue mal dessinée ou des travaux peuvent en faire oublier une.
- L'appli ne connaît pas ton itinéraire : elle suppose que tu vas tout droit. Juste après un virage, l'alerte peut arriver tard.
- Le GPS est imprécis en tunnel et entre de hauts immeubles.
- Les serveurs de cartes sont gratuits et parfois surchargés : prépare ta zone à l'avance.

Dans les essais simulés sur les rues de Tours, avec un GPS imprécis, elle a prévenu à 201 carrefours sur les 209 que ses
règles désignent. Cela mesure le suivi de la voiture, **pas** l'exactitude des panneaux sur la carte.

## Vie privée

Trajets, réglages et corrections restent dans le téléphone. Pour obtenir la carte, l'appli demande des carrés d'environ
2 km à un serveur OpenStreetMap public (Overpass) : il voit le quartier demandé, pas ta position exacte.

## Développement

```sh
./gradlew testDebugUnitTest assembleRelease   # tests, captures (app/build/captures) et APK
essais/emulateur.sh debug.apk release.apk captures   # trajet simulé dans un émulateur
```

- `coeur/` : carte, jugement des carrefours, suivi de la voiture (sans dépendance à Android).
- `donnees/` : téléchargement des cartes, réglages, dernier trajet.
- `conduite/` : service GPS, sons, bulle, notifications.
- `ui/` : écrans.

La carte de Tours utilisée par les tests est © les contributeurs d'OpenStreetMap, sous licence ODbL.
