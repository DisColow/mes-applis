# Luciole

Pour y voir quelque chose dans les jeux trop sombres. Luciole **éclaircit l'image** (gamma, ombres,
couleurs) et **coupe le HDR** de Windows, quel que soit le jeu, et remet tout comme avant quand on la quitte.

![Fenêtre de Luciole](docs/fenetre.png)

## Installer

1. Télécharge `Luciole.exe` dans les [releases](https://github.com/DisColow/mes-applis/releases?q=luciole&expanded=true).
2. Lance-le. Il n'y a rien à installer (Windows 10 ou 11, 64 bits).
   Si Windows affiche « Windows a protégé votre ordinateur » : *Informations complémentaires* › *Exécuter quand même*.
3. Si Luciole affiche « Windows bride la correction », clique sur **Débloquer**, accepte la demande
   d'administrateur, puis redémarre le PC. C'est à faire une seule fois.

L'image s'éclaircit légèrement dès le premier lancement. Le HDR, lui, n'est coupé que si tu le demandes.

## Régler l'image

- **Modèles** : Aucun, Léger, Moyen, Fort, Vision de nuit. Le plus simple pour commencer.
- **Gamma** : éclaircit toute l'image, sans toucher au noir ni au blanc purs.
- **Ombres** : éclaircit surtout les zones noires. À monter en premier si seuls les coins sombres posent problème.
- **Couleurs** : redonne de la couleur quand l'image devient fade.
- **Mire** : 8 carrés presque noirs. Monte les réglages jusqu'à les distinguer tous.

Tout se voit en direct.

## Couper le HDR

L'interrupteur éteint le HDR **dans Windows** : les jeux repassent alors en image normale (SDR).
L'écran clignote une seconde, c'est normal.

- Sur le **réglage général**, le HDR reste coupé tant que Luciole tourne.
- Sur un **jeu**, il est coupé tant que ce jeu est ouvert, puis remis.
- Un jeu choisit souvent son mode au démarrage : s'il était déjà lancé, **relance-le**.
  S'il a sa propre option HDR et que l'image reste délavée, désactive-la aussi dans ses réglages.

## Un réglage par jeu

- **+ Ajouter un jeu** : choisis-le parmi les programmes ouverts, ou indique son fichier `.exe`.
  En jeu, Ctrl + Alt + Inser fait la même chose.
- Clique sur un jeu dans la liste pour modifier son réglage. Le point jaune montre celui qui est actif.
- **Partout** : le réglage général s'applique aussi au bureau et aux jeux hors liste.
- **Jeux de la liste** : rien ne change en dehors des jeux ajoutés.

## Raccourcis en jeu

| Touches | Effet |
|---|---|
| Ctrl + Alt + Page ↑ / Page ↓ | Gamma plus fort / moins fort |
| Ctrl + Alt + Origine (↖) | Activer / mettre en pause |
| Ctrl + Alt + Fin | Couper / laisser le HDR |
| Ctrl + Alt + Inser | Ajouter le jeu affiché à la liste |

Un message apparaît quelques instants par-dessus le jeu (invisible si le jeu est en plein écran exclusif) :

![Message en jeu](docs/message-en-jeu.png)

Fermer la fenêtre laisse Luciole active près de l'horloge. Pour l'arrêter : clic droit sur l'icône › *Quitter*.

## Comment ça marche, et l'anti-triche

Luciole agit sur l'**écran**, pas sur les jeux : elle ne modifie aucun fichier de jeu, n'injecte rien et ne lit pas leur
mémoire. Elle regarde seulement le nom du programme au premier plan. C'est le même principe que
f.lux ou le réglage de gamma du pilote. Aucun éditeur ne garantit pour autant ce qu'il accepte, et certains
règlements de compétition interdisent d'éclaircir l'image.

Deux méthodes (bouton en bas à droite, « automatique » convient presque toujours) :

- **courbe gamma** : la plus fidèle, elle passe par la carte graphique ;
- **filtre Windows** : utilisée si le HDR est allumé ou si la courbe est refusée. Moins fine : les noirs
  grisent un peu et les zones claires peuvent saturer.

## Limites connues

- « Couleurs » et la méthode « filtre » ne marchent pas en **plein écran exclusif**. Choisis « fenêtré sans bordure » dans le jeu.
- Certains jeux forcent le HDR eux-mêmes. Luciole le recoupe trois fois, puis laisse faire.
- f.lux, l'éclairage nocturne ou le panneau de la carte graphique peuvent se disputer la courbe gamma : n'en garde qu'un.
- Le réglage s'applique à tous les écrans à la fois.
- Les captures d'écran et vidéos ne montrent en général pas la courbe gamma : c'est l'écran qui est corrigé.
- Éclaircir ne recrée pas des détails que le jeu affiche en noir pur.

**L'image est restée bizarre ?** Relance Luciole puis quitte-la, ou lance `Luciole.exe --restaurer`.
Même après un plantage, elle remet l'image et le HDR d'origine au lancement suivant.

Réglages : `%APPDATA%\Luciole`.

## Développement

C# / Windows Forms sur .NET Framework 4.8 (déjà présent dans Windows).

```bash
dotnet test tests                      # calculs et choix des réglages (Linux ou Windows)
dotnet build app -c Release -o dist    # dist/Luciole.exe
```

- `app/Noyau.cs` : courbes, choix du réglage, fichiers. `app/Natif.cs` : appels à Windows. `app/Moteur.cs` : application et remise en état.
- `Luciole.exe --selftest resultat.txt` vérifie l'exe sur le PC ; `--capture dossier` refait les captures de ce README.
- Le workflow `.github/workflows/luciole-windows.yml` teste, compile, signe avec la clé fixe de `signature/` et publie la release.
