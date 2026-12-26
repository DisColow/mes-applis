# I break you : essai de styles

Une petite appli Android à part, pour choisir le style graphique du jeu **I break you** avant de construire le vrai monde. Elle s'installe **à côté** du jeu et ne le remplace pas.

La même clairière est déclinée en cinq styles. Le terrain, l'emplacement des objets, la physique et le nombre de débris (400 au plus, comme dans le jeu) sont les mêmes partout : seuls changent les formes, les couleurs, la lumière et les matières.

| Style | De loin | Le héros | Ça casse |
|---|---|---|---|
| **Actuel** : le prototype | ![](docs/actuel.png) | ![](docs/actuel-heros.png) | ![](docs/actuel-casse.png) |
| **Aube sauvage** : doré, herbes hautes, brume | ![](docs/aube.png) | ![](docs/aube-heros.png) | ![](docs/aube-casse.png) |
| **Bande dessinée** : trait d'encre, aplats, points | ![](docs/bd.png) | ![](docs/bd-heros.png) | ![](docs/bd-casse.png) |
| **Jouets** : rond et brillant | ![](docs/jouets.png) | ![](docs/jouets-heros.png) | ![](docs/jouets-casse.png) |
| **Voxel** : tout en cubes | ![](docs/voxel.png) | ![](docs/voxel-heros.png) | ![](docs/voxel-casse.png) |

## Installer

Ouvrir `IBreakYouStyles.apk` depuis les [releases](https://github.com/DisColow/mes-applis/releases?q=i-break-you-styles&expanded=true) sur un téléphone Android 7 ou plus, 64 bits. Aucune autorisation à donner, à part les vibrations, accordées d'office.

## Utiliser

- **Flèches et pastilles du haut** : changer de style. Le héros et la caméra restent en place, pour comparer la même vue.
- **Pouce gauche** : courir. **CASSER** : un coup de masse. **SAUT** : sauter. **Glisser à droite** : tourner la caméra.
- **Reconstruire** : remet la maison, la tour, les arbres, les caisses et les vigiles.
- **En haut à gauche** : images par seconde (moyenne sur 90 images) et débris en mouvement.

## Limites

- C'est un essai de look : pas de niveaux, de pouvoirs, de planche ni de Tamanorme.
- « Actuel » reprend les couleurs, la lumière et le héros du jeu, mais dans ce décor-ci : ce n'est pas une copie exacte d'un endroit du jeu.
- Les quatre autres styles utilisent un héros redessiné, à garder ou non quel que soit le style choisi.
- La fluidité n'a pas été mesurée sur un vrai téléphone.

## Développer

Godot 4.8, rendu « Compatibilité ». Tout est construit par le code, sans modèle 3D externe.

- `scripts/styles.gd` : couleurs, lumière et ciel de chaque style.
- `scripts/formes.gd` : une même recette (boîtes, boules, cylindres) cuite à facettes, lisse ou en cubes.
- `scripts/modeles.gd` : héros, vigile, arbres, blocs, tuiles, fenêtres. `scripts/decor.gd` : terrain, herbes, lac, nuages.
- `ombrages/` : une matière par style, le trait d'encre, l'eau, le ciel, la transition.

```sh
godot --headless --path . --import
godot --headless --path . --fixed-fps 60 -- logique                       # casse tout dans chaque style
godot --path . --resolution 1280x720 --fixed-fps 60 -- captures           # refait docs/ (ou : captures bd,voxel)
```

La publication est faite par `.github/workflows/i-break-you-styles-android.yml`.
