# I break you

**Android** · jeu d'action et de destruction en low poly (prototype)

Il a le front bas, le cœur immense et une seule compétence : casser. La société NORMA recouvre le
monde de bâtiments tristes et d'antennes. Il va donc sauver le monde de la seule façon qu'il connaît.

[Télécharger IBreakYou.apk](https://github.com/DisColow/mes-applis/releases?q=i-break-you&expanded=true)
(la version la plus récente est en haut, le fichier est dans « Assets »).

| Menu | Début, avec le maillet de pépé |
|---|---|
| ![Menu](docs/menu.png) | ![Début](docs/debut.png) |
| **L'enclume sur un poteau** | **La camionnette sur un lampadaire** |
| ![Enclume](docs/enclume.png) | ![Camionnette](docs/camionnette.png) |
| **Une tour s'effondre** | **La fin : les poings** |
| ![Effondrement](docs/effondrement.png) | ![Cataclysme](docs/cataclysme.png) |
| **Pause** | **Réglages** |
| ![Pause](docs/pause.png) | ![Réglages](docs/reglages.png) |

## Installer

1. Ouvrir le lien ci-dessus sur le téléphone et télécharger `IBreakYou.apk`.
2. Ouvrir le fichier et accepter l'installation depuis cette source si Android le demande.

Il faut un téléphone 64 bits (ARM) sous Android 7 ou plus. Aucun compte, aucune connexion.
La seule autorisation est la vibration.

## Jouer

- **Manche à gauche** : se déplacer. Il apparaît là où le pouce se pose.
- **Glisser à droite** : tourner la caméra.
- **CASSER** : un appui donne un coup ; un appui long le charge (plus large, plus fort).
- **SAUT** : sauter. Appuyer sur CASSER en l'air pour s'écraser au sol.

Sur ordinateur : flèches ou ZQSD, J pour casser, Espace pour sauter, Échap pour la pause.

### La montée en puissance

Tout ce qu'on casse rend plus fort. Les poings nus n'arrivent qu'à la fin.

| Niveaux | Arme | Ce qu'elle casse |
|---|---|---|
| 1 et 2 | Le maillet de pépé | caisses, clôtures, maisons en bois |
| 3 et 4 | Une masse de chantier | arbres, voitures, brique |
| 5 et 6 | Une enclume sur un poteau | brique d'un coup, béton avec patience |
| 7 et 8 | Une camionnette sur un lampadaire | tours en béton, avec une onde de choc |
| 9 et 10 | **Ses poings** | tout, y compris l'acier et le quartier derrière |

### Le but

Devenir niveau 3, puis abattre l'antenne du village, celle de la ville, et le siège de NORMA. Une
flèche jaune montre la prochaine cible. Des chatons attendent sur certains toits : quand le bâtiment
tombe, ils descendent en ombrelle, et c'est compté.

Quand il n'a plus de vie, il fait une petite sieste de trois secondes et repart. On ne perd jamais.

### Réglages

Musique, bruitages, vibrations, ombres, nombre de débris (60, 140 ou 260 à la fois) et affichage
des images par seconde. Si le jeu saccade : couper les ombres d'abord, puis réduire les débris.

## Limites connues

- C'est un prototype : une seule carte, une partie courte.
- La fluidité n'a pas encore été mesurée sur un vrai téléphone.
- Les ennemis ne contournent pas les bâtiments.
- Le nombre de débris choisi s'applique à la partie suivante.

## Développer

Le jeu utilise **Godot 4.8** (rendu Compatibility, moteur physique Jolt). Tout est construit par le
code : aucun modèle 3D importé.

| Fichier (`scripts/`) | Rôle |
|---|---|
| `puissance.gd` | les dix niveaux, les armes et leur force : c'est ici qu'on règle l'équilibre |
| `batiment.gd` | blocs, solidité et calcul de ce qui n'est plus soutenu |
| `morceau.gd`, `destruction.gd` | pans qui tombent, débris, poussière, ondes de choc |
| `heros.gd`, `ennemi.gd`, `projectiles.gd`, `objet.gd` | personnages, tirs, décor cassable |
| `monde.gd` | la carte, les objectifs, les renforts, les chatons |
| `interface.gd`, `camera.gd` | commandes tactiles, menus, caméra |

```bash
godot --headless --path . --import                         # une fois
godot --headless --path . --fixed-fps 60 -- logique        # essais des règles
godot --headless --path . --fixed-fps 60 -- parcours       # un robot joue la partie entière
godot --path . --resolution 1280x720 --fixed-fps 30 -- captures   # refait les images de docs/
python3 outils/sons.py                                     # refabrique les sons
```

Chaque modification du dossier lance `.github/workflows/i-break-you-android.yml` : essais, APK signé
avec `ibreakyou.keystore`, démarrage dans un émulateur, puis release.

Polices : Bangers et Lilita One (licence OFL, dans `polices/`).
