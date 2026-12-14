# EMDR

<img src="docs/logo.png" width="96" align="right" alt="Logo">

Appli Android qui reproduit une séance d'**EMDR** (désensibilisation et retraitement par les mouvements oculaires) :
la **stimulation bilatérale** (une boule qui va de gauche à droite, un son qui passe d'une oreille à l'autre, des vibrations)
et le **déroulé du protocole** pas à pas, avec des exercices pour se stabiliser et un carnet des séances.

> ⚠️ **Ce n'est pas un thérapeute.** L'EMDR est une psychothérapie qui se pratique avec un·e professionnel·le formé·e.
> Seul·e, l'appli est faite pour des gênes légères, pour s'apaiser, ou entre des séances avec l'accord de son ou sa thérapeute.
> Pas pour un traumatisme grave, la dissociation, des idées suicidaires. Épilepsie photosensible : son seul, pas de boule.
> En cas de détresse : **3114** (gratuit, 24 h/24) ou le 15.

**Télécharger :** [EMDR.apk](https://github.com/DisColow/mes-applis/releases?q=emdr&expanded=true) (Android 8 ou plus).

| Accueil | Accueil (sombre) | Premier lancement |
|---|---|---|
| <img src="docs/accueil.png" width="250"> | <img src="docs/accueil-sombre.png" width="250"> | <img src="docs/bienvenue.png" width="250"> |

## Ce que fait l'appli

### 1. La séance guidée (le protocole en 8 phases)

Elle suit le protocole standard de Francine Shapiro, réduit à ce qu'une appli peut faire :

1. **Préparation** — vérifications (assez stable aujourd'hui, pas d'alcool, souvenir peu chargé, on peut arrêter à tout moment)
   et création du **lieu sûr** s'il n'existe pas encore.
2. **Évaluation**, en 4 écrans :
   - le **souvenir** en quelques mots et l'**image** du pire moment ;
   - la **pensée négative** sur soi (« Je suis nul(le) », « C'est de ma faute »…) — suggestions classées par thème (valeur, faute, sécurité, contrôle), ou texte libre ;
   - la **pensée positive** souhaitée (proposée automatiquement en face de la négative) et à quel point elle semble vraie, de 1 à 7 (**VOC**) ;
   - les **émotions**, la **perturbation** de 0 à 10 (**SUD**) et **où on la sent dans le corps**.
   Au-delà de 8/10, l'appli conseille de choisir un souvenir moins lourd et de travailler celui-ci avec un·e thérapeute.
3. **Désensibilisation** — des séries de mouvements. Après chaque série : « Respirez… qu'est-ce qui vient ? » (note facultative),
   puis on repart « avec ça ». Toutes les 5 séries, l'appli propose de **revenir au souvenir** et de remesurer la perturbation :
   0 → installation ; 1 → « qu'est-ce qui fait que ce n'est pas 0 ? » ; sinon on continue.
4. **Installation** — on reprend (ou corrige) la pensée positive et on la pense avec le souvenir pendant des séries courtes (12 allers-retours),
   jusqu'à ce qu'elle soit vraie à 7/7, ou à 6 sans plus bouger.
5. **Scan corporel** — parcourir le corps : s'il reste une tension, quelques séries centrées sur elle.
6. **Clôture** — bilan (perturbation et pensée positive, avant → après), la boîte et le lieu sûr pour ranger ce qui reste,
   conseils pour les jours suivants, et enregistrement dans le carnet.

À tout moment, **« Arrêter, c'est trop »** (pendant une série) ou **« C'est trop fort »** (entre deux séries) ouvre l'écran de stabilisation,
d'où l'on peut reprendre ou refermer la séance pour aujourd'hui. Après une heure ou 30 séries, l'appli propose de refermer.

| Évaluation | Pensée négative | Avant la série |
|---|---|---|
| <img src="docs/evaluation.png" width="250"> | <img src="docs/pensee-negative.png" width="250"> | <img src="docs/serie-avant.png" width="250"> |

| Série en cours | Après une série | Retour au souvenir |
|---|---|---|
| <img src="docs/serie-en-cours.png" width="250"> | <img src="docs/apres-serie.png" width="250"> | <img src="docs/retour-souvenir.png" width="250"> |

| Clôture | Se stabiliser |
|---|---|
| <img src="docs/cloture.png" width="250"> | <img src="docs/stabiliser.png" width="250"> |

### 2. La stimulation bilatérale

- **Boule** qui va et vient sur fond sombre (vitesse, couleur, taille, ralentissement aux bouts « en pendule », trajet droit ou en diagonale) ;
- **Côtés lumineux** : la moitié gauche puis droite de l'écran s'allume, pour se tapoter les épaules en rythme (« câlin papillon ») ;
- **Yeux fermés** : rien à l'écran, seulement le son et/ou les vibrations ;
- **Son stéréo** (avec un casque) : un petit « ding » dans l'oreille gauche quand la boule touche la gauche, puis à droite —
  ou un son tenu qui se déplace d'une oreille à l'autre avec la boule. Le mouvement démarre quand le son sort vraiment,
  pour qu'ils restent synchronisés. Si aucun casque n'est branché, l'appli le rappelle ;
- **Vibration** courte à chaque bout ;
- 12 à 40 allers-retours par série, compteur facultatif, **pause** à tout moment, écran maintenu allumé, plein écran.
  On peut tourner le téléphone en paysage pendant une série sans l'interrompre.

**Stimulation libre** (depuis l'accueil) : autant de séries que l'on veut, sans protocole — utile pour s'apaiser,
ou pendant une séance à distance avec son ou sa thérapeute.

| Côtés lumineux | Réglages |
|---|---|
| <img src="docs/serie-cotes.png" width="250"> | <img src="docs/reglages.png" width="250"> |

### 3. Se stabiliser

- **Lieu sûr** : on le crée (nom, ce qu'on y voit, entend, sent, un mot-clé), puis on s'y rend avec 6 allers-retours **lents** pour le renforcer.
  Si un souvenir désagréable s'y invite, l'appli conseille de ne plus ajouter de mouvements ou d'en choisir un autre.
- **Respirer** : un cercle qui grandit (inspirer 4 s) et rétrécit (expirer 6 s), six respirations par minute.
- **5-4-3-2-1** : revenir ici et maintenant par les cinq sens.
- **La boîte** : ranger ce qui reste perturbant dans un contenant imaginaire, jusqu'à la prochaine séance.

| Lieu sûr | Respirer |
|---|---|
| <img src="docs/lieu-sur.png" width="250"> | <img src="docs/respirer.png" width="250"> |

### 4. Le carnet

Chaque séance est enregistrée (même interrompue, dès la première série) : date, souvenir, mesures avant → après, statut
(complète, refermée avant la fin, interrompue), chaque série avec ce qui est venu. **« Retravailler ce souvenir »**
relance une séance sur la même cible (phase 8, réévaluation). Les données restent sur le téléphone ; l'appli ne demande pas Internet.

| Carnet | Détail d'une séance |
|---|---|
| <img src="docs/carnet.png" width="250"> | <img src="docs/detail.png" width="250"> |

## Installation

1. Sur le téléphone, ouvrez la [page des releases](https://github.com/DisColow/mes-applis/releases?q=emdr&expanded=true),
   touchez la plus récente puis **EMDR.apk** dans « Assets ».
2. Autorisez l'installation depuis le navigateur si Android le demande, puis installez.
3. Au premier lancement, lisez l'écran « Bienvenue » (ce que fait l'appli, ses limites) et touchez **J'ai compris**.
4. Conseillé : réglez la stimulation (**Réglages de la stimulation → Essayer**) et créez votre **lieu sûr** avant la première séance.

Aucune autorisation à accorder (la vibration n'en demande pas). Les mises à jour s'installent par-dessus l'ancienne version
(même clé de signature), sans perdre le carnet.

## Au quotidien

- Prévoyez 30 à 60 minutes au calme, un casque, et un peu de temps après.
- Commencez par des souvenirs **peu chargés** (5/10 ou moins).
- Une séance inachevée est normale : refermez avec la boîte et le lieu sûr, et reprenez depuis le carnet un autre jour.
- Dans les jours suivants, des souvenirs ou des rêves peuvent remonter : notez-les, et parlez-en à un·e professionnel·le si c'est difficile.

### Limites connues

- L'appli ne voit pas vos yeux ni votre état : c'est à vous de juger quand arrêter. Elle ne remplace pas l'œil d'un·e thérapeute
  (qui adapte la vitesse, change de stimulation, débloque les « boucles », repère la dissociation).
- Une seule vibration est possible (pas de vibration gauche/droite distincte, contrairement aux boîtiers de « tappers »).
- Le son peut avoir un léger décalage avec la boule sur certains casques Bluetooth ; les bips restent alors bien alternés gauche/droite.

## Développement

```
emdr/
├── app/src/main/java/com/discolow/emdr/
│   ├── bls/   Motion (le va-et-vient), Tones (le son stéréo), BlsPlayer (horloge, audio, vibrations), BlsView (dessin)
│   ├── data/  Session + Journal (carnet en JSON), Protocol (règles des phases, listes de pensées), Settings
│   └── ui/    MainActivity (pile d'écrans), écrans de la séance, de stabilisation, réglages, carnet
├── app/emdr.keystore   clé de signature fixe (mot de passe « android »)
└── docs/               captures d'écran du README
```

Interface en vues Android classiques, sans bibliothèque. Compiler et tester (JDK 17, SDK Android 35) :

```bash
cd emdr
./gradlew testDebugUnitTest      # tests : mouvement, son gauche/droite, règles du protocole, carnet
./gradlew assembleRelease        # APK signé dans app/build/outputs/apk/release/
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'   # captures d'écran → app/build/preview/
```

Le workflow `.github/workflows/emdr-android.yml` lance les tests, compile l'APK et publie une release à chaque modification du dossier.
