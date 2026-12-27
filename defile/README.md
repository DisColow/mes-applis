<img src="docs/logo.png" width="96" align="right" alt="Logo Défile">

# ⏭ Défile

Appli Android qui **passe toute seule au Short ou au Reel suivant quand la vidéo est finie**, au lieu
de la laisser tourner en boucle. Plus besoin de toucher l'écran : les vidéos s'enchaînent.

Applis gérées :

- **YouTube Shorts** ;
- **Instagram Reels** ;
- **TikTok**.

Défile **regarde l'écran** (captures analysées sur le téléphone puis oubliées aussitôt), repère la
fin de la vidéo et **glisse vers le haut à ta place**, via un service d'accessibilité. Aucune connexion
Internet, rien n'est enregistré.

Android 11 minimum.

| Écran principal | Thème sombre | Premier lancement |
|---|---|---|
| <img src="docs/ecran-principal.png" width="260"> | <img src="docs/ecran-principal-sombre.png" width="260"> | <img src="docs/a-activer.png" width="260"> |

## Installer et configurer

1. **Télécharger** `Defile.apk` depuis les
   [releases](https://github.com/DisColow/mes-applis/releases?q=defile&expanded=true) (la plus récente en
   haut, fichier dans « Assets ») et l'ouvrir sur le téléphone (autoriser l'installation depuis cette
   source). Les mises à jour s'installent par-dessus l'ancienne version.
2. **Activer le service** : ouvrir Défile → « Ouvrir les réglages d'accessibilité » → Défile (parfois dans
   « Applis téléchargées ») → activer.
   - Si c'est grisé (« paramètre restreint », Android 13+) : Réglages → Applis → Défile → menu ⋮ →
     *Autoriser les paramètres restreints*, puis recommencer.
   - Conseillé : batterie « Non restreinte » pour Défile (Infos de l'appli → Batterie), sinon le
     téléphone peut couper le service.
3. **Optionnel** : ajouter la tuile **Défile** aux réglages rapides (volet des notifications → crayon
   → glisser la tuile). Elle met Défile en marche ou en pause d'un geste.

## Utilisation

Ouvre les Shorts, les Reels ou TikTok et regarde : à la fin de chaque vidéo, Défile passe à la suivante.

- **Interrupteur « Défilement automatique »** (ou la tuile des réglages rapides) : marche / pause.
- **Applis** : choisir dans quelles applis Défile agit. Il n'agit que sur le **lecteur plein écran**
  (pas sur l'accueil de YouTube ni sur le fil d'Instagram).
- **Attendre après la fin** (Non, 1, 2, 3 ou 5 s) : le temps de lire la fin ou de liker.
- **Durée maximale d'une vidéo** (Jamais, 30 s, 1 min, 90 s, 3 min) : passe quand même à la suivante
  au bout de ce temps. Utile pour les vidéos faites d'une image fixe, dont on ne peut pas voir la fin.
- **État** : ce que Défile voit en direct (« YouTube Shorts : vidéo à 64 % »…) et le nombre de vidéos
  passées aujourd'hui.
- **Journal** : les dernières actions (« la vidéo recommence → vidéo suivante »…), pour comprendre ce
  qui s'est passé.

Mettre la vidéo **en pause** (toucher l'écran) suffit à arrêter Défile : une vidéo en pause n'avance
pas, donc ne finit pas. Faire défiler soi-même est sans risque : Défile repart de zéro sur la nouvelle
vidéo.

> 💡 Instagram et TikTok ont parfois leur propre réglage de défilement automatique ; Défile fonctionne
> aussi sans, et de la même façon dans les trois applis.

## Comment Défile sait que c'est fini

Environ 2,5 fois par seconde, Défile vérifie que le lecteur plein écran est affiché, prend une capture
d'écran et cherche, dans l'ordre :

1. **La barre de progression**, quand l'appli l'expose à l'accessibilité (avancement exact).
2. **La barre de progression dessinée** en bas de la vidéo : une ligne fine, unie (ou en léger
   dégradé) depuis le bord gauche pour la partie vue, puis d'une autre couleur jusqu'au bord droit.
   - YouTube Shorts : ligne rouge qui vire au rose vers son bout, sur fond gris, juste au-dessus des
     onglets du bas ;
   - Instagram Reels : ligne claire sur fond sombre, juste au-dessus de « Ajoutez un commentaire… ».

   Elle n'est retenue que si elle **avance régulièrement** sur plusieurs captures (ce qui écarte les
   lignes du décor). Défile en déduit l'heure de fin et glisse au bon moment ; si la barre repart de 0,
   c'est fini aussi.
3. **Le retour au début** : les Shorts, Reels et TikTok tournent en boucle. Défile mémorise une
   empreinte des 4 premières secondes (luminosité de 18 × 28 cases du centre de l'écran) ; quand ces
   mêmes images repassent **dans le même ordre et au même rythme**, 3 fois de suite, la vidéo a
   bouclé → vidéo suivante (environ 1,5 s après le retour au début). Seules les cases **qui bougent**
   comptent : dans un Short au format paysage (bande au milieu, titre fixe au-dessus), le titre et le
   fond sont ignorés. Une vidéo presque immobile (image fixe, pause) ne déclenche jamais ce cas, pour
   ne pas passer une vidéo trop tôt : c'est à ça que sert la « durée maximale ».

Les réglages ont été vérifiés sur de **vraies captures vidéo** de YouTube Shorts et d'Instagram Reels
(avec un filtre d'écran rouge, type confort des yeux), rejouées dans les tests.

Pour passer à la suivante : un glissement vers le haut de 70 % à 28 % de la hauteur de l'écran, en
0,22 s, un peu à gauche du centre (loin des boutons j'aime / commentaires).

## Limites connues

- **Reconnaissance du lecteur** : YouTube et Instagram sont reconnus par les identifiants de leurs vues
  (`reel_…`/`shorts…` pour YouTube, `clips_…` pour Instagram) qui occupent tout l'écran. Si une mise à
  jour de ces applis les renomme, l'état affiche « … ouvert, mais pas sur le lecteur de vidéos » :
  il faudra mettre Défile à jour. Le journal note alors une fois les noms des vues affichées
  (« écran sans lecteur reconnu (vues : …) ») : les envoyer suffit pour corriger. Pour TikTok, toute
  l'appli est considérée comme un fil de vidéos.
- **Vidéos sans barre de progression** : la fin est repérée au retour au début, donc avec ~1,5 s de
  la vidéo qui recommence.
- **Images fixes** (diaporama sans mouvement, texte sur fond uni) : pas de fin repérable, sauf avec
  la « durée maximale ».
- **Publicités** dans le fil : traitées comme des vidéos ordinaires.
- Facebook Reels et Snapchat ne sont pas gérés.
- Pas encore testé sur un vrai téléphone dans toutes les applis : le journal aide à signaler un souci.

## Développement

Projet Gradle dans ce dossier (Kotlin, sans bibliothèque) :

- `vision/Vision.kt` : les détecteurs, en Kotlin pur (testables sur PC) — `Fingerprint` et
  `LoopDetector` (retour au début), `BarScanner` et `ProgressTracker` (barre de progression) ;
- `service/ScrollService.kt` : le service d'accessibilité (reconnaissance du lecteur, captures, geste) ;
- `service/ToggleTile.kt` : la tuile des réglages rapides ; `service/Prefs.kt` : réglages et journal ;
- `ui/` : l'écran principal ;
- `app/src/test/resources/shorts` et `reels` : images de vraies captures vidéo (YouTube Shorts,
  Instagram Reels) à 2,5 images par seconde, comme le service, utilisées par `RealShortsTest` et
  `RealReelsTest`.

```sh
./gradlew testDebugUnitTest            # tests : vraies captures de Shorts et de Reels, fausses vidéos…
./gradlew assembleRelease              # APK signé avec app/defile.keystore (clé fixe, versionnée)
PREVIEW=1 ./gradlew testDebugUnitTest  # captures d'écran du README dans app/build/preview (Robolectric)
```

Le workflow `.github/workflows/defile-android.yml` lance les tests, compile l'APK et publie une release
`Defile.apk` à chaque modification du dossier.
