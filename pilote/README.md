# Pilote

<img src="docs/icone.png" width="96" align="right" alt="Icône de Pilote">

**Pilote prend les commandes de ton téléphone Android pour faire ce que tu lui demandes**, à la voix
ou par écrit : « Envoie “j'arrive dans 10 minutes” à Marie sur WhatsApp », « Mets un réveil à 7 h »,
« Active le mode avion », « Cherche une pizzeria ouverte sur Maps »…

Il s'affiche **par-dessus n'importe quelle appli**, comme le partage d'écran de Gemini : un liseré lumineux
fait le tour de l'écran pendant qu'il travaille, et un panneau en bas montre ce qu'il fait et ce qu'il va faire.

- **Il dit ce qu'il va faire avant de le faire** : un plan au départ, puis pour chaque action ce qu'il voit (👀) et
  ce qu'il compte faire (💭).
- **Pas à pas** : il propose chaque action (le bouton visé est encadré à l'écran) et attend ton « Faire ».
- **Autonome** : il enchaîne les actions seul, en annonçant chacune 2 secondes avant (tu peux la refuser),
  avec un bouton **Stop** toujours visible.
- **Hybride** : une IA tourne **sur le téléphone** (Gemma 4, gratuite, rien ne sort du téléphone).
  Si elle bloque, **Claude** (en ligne, avec ta clé API) prend le relais.

📥 **[Télécharger Pilote.apk](https://github.com/DisColow/mes-applis/releases?q=pilote&expanded=true)**
(la release la plus récente est en haut, le fichier est dans « Assets »). Android 11 ou plus.

## Captures

| Accueil du panneau | Dictée | Le plan, avant de commencer |
|---|---|---|
| ![Panneau](docs/panneau.png) | ![Dictée](docs/ecoute.png) | ![Plan](docs/plan.png) |

| Pas à pas | Autonome : action annoncée | Question de l'IA |
|---|---|---|
| ![Validation d'une action](docs/pas_a_pas.png) | ![Autonome](docs/autonome.png) | ![Question](docs/question.png) |

| Tâche terminée | Mémoire des erreurs | Mode debug | Journal d'une tâche |
|---|---|---|---|
| ![Terminé](docs/fini.png) | ![Mémoire](docs/memoire.png) | ![Mode debug](docs/debug.png) | ![Journal](docs/journal.png) |

Les captures ci-dessus sont rendues sur une fausse appli de messagerie, pour l'exemple.

| Réglages | Réglages (thème sombre) |
|---|---|
| ![Réglages](docs/reglages.png) | ![Réglages, thème sombre](docs/reglages_sombre.png) |

## Installation

1. Ouvre **Pilote.apk** sur le téléphone et installe-le.
2. Ouvre Pilote et touche **Activer Pilote**. Dans *Accessibilité*, choisis **Pilote** et active-le.
   Si Android affiche « Paramètre restreint » : *Infos de l'appli* → **⋮** (en haut à droite) →
   **Autoriser les paramètres restreints**, puis réessaie. C'est normal pour une appli installée hors du Play Store.
3. Autorise le **micro** pour la commande vocale.
4. Choisis le **cerveau** (voir plus bas) :
   - pour l'IA sur le téléphone, touche **Télécharger** sur un modèle Gemma 4 (2,6 ou 3,7 Go, en Wi-Fi de préférence).
     La progression s'affiche dans l'appli et en notification ; on peut mettre en pause et reprendre, et le
     téléchargement reprend tout seul après une coupure de réseau. Une fois fini, **Tester l'IA locale** charge le
     modèle et dit combien de temps il met à répondre (ou affiche l'erreur exacte) ;
   - pour Claude, colle ta **clé API** Anthropic (console.anthropic.com → *API Keys*), puis **Tester**.

## Utilisation

**Ouvrir Pilote**, au choix :
- toucher la **bulle flottante** (déplaçable, elle se colle au bord) ;
- le **bouton d'accessibilité** (barre de navigation ou geste), réglable dans *Accessibilité → Pilote → Raccourci* ;
- la **tuile « Pilote »** des réglages rapides (bouton *Ajouter la tuile* dans l'appli) ;
- le gros bouton **Parler à Pilote** de l'appli.

Le bouton d'accessibilité et la tuile ouvrent le panneau **et écoutent tout de suite**.

**Donner un ordre** : touche le micro 🎙 et parle, ou écris dans le champ puis ➤. Par défaut, la tâche part dès la fin
de la dictée. Les dernières demandes sont proposées en raccourcis.

**Avant de commencer**, Pilote écrit (et dit) son **plan** en quelques étapes. En pas à pas, tu l'acceptes
(**C'est parti**), tu le laisses de côté (**Sans plan**) ou tu passes en autonome (**Tout seul**).

**Pendant la tâche**, le panneau affiche ce que Pilote regarde, pense et fait. Avant chaque action :
- 👀 **ce qu'il voit** (« La conversation avec Marie est ouverte, le champ Message est vide ») ;
- 💭 **ce qu'il compte faire et pourquoi** (« écrire le message dans le champ ») ;
- en **autonome**, l'action est annoncée **2 secondes avant** d'être faite (« Dans 2 s : Écrire… ») :
  **Faire maintenant**, **Passer** (l'IA cherche autre chose) ou **Stop**. Réglable, et on peut lui faire dire
  chaque action à voix haute ;
- en **pas à pas**, l'action prévue est écrite en haut du panneau et l'élément visé est encadré à l'écran :
  **Faire**, **Passer** (l'IA propose autre chose) ou **Tout seul** (passe en autonome pour la suite) ;
- la pastille **Pas à pas / Autonome** change de mode à tout moment ;
- **Stop** arrête tout, immédiatement ;
- si une information manque (« Quelle Marie ? »), Pilote pose la question à voix haute et **écoute la réponse**.
  Tu peux aussi l'écrire.

**Pilote ne se voit jamais lui-même** : quand il lit l'écran, il ignore ses propres fenêtres (panneau, bulle,
liseré) et le clavier ouvert pour son champ de saisie, et lit l'appli qui est dessous, même si c'est le panneau qui
avait la main. Pour la capture d'écran envoyée à Claude, il se rend invisible le temps de la prendre.

Le panneau monte en haut de l'écran quand il cache le bouton visé. Il devient invisible et laisse passer
les touchers pendant chaque geste et chaque capture d'écran, pour ne pas se gêner lui-même.

### Mémoire : il apprend de ses erreurs

Quand une tâche s'est mal passée (action en échec, écran qui ne change pas, action refusée avec **Passer**, boucle,
IA locale qui abandonne, tâche ratée), Pilote demande à la fin à l'IA la plus forte disponible (Claude en hybride) ce
qu'il faut retenir : **1 à 3 leçons courtes et concrètes**, rangées par appli (« Paramètres : le mode avion est dans
Connexion et partage, pas dans Wi-Fi ») ou valables partout. Le panneau affiche « 🧠 Retenu pour la prochaine fois ».

Aux tâches suivantes, les leçons de l'appli à l'écran, des applis citées dans la demande et les leçons générales
(8 au plus) sont **rappelées à l'IA** avant chaque décision et pour le plan ; le panneau affiche « 📚 Je me souviens ».
Une tâche qui se passe bien n'ajoute rien.

- **« Retiens que … »** (à la voix ou par écrit, aussi « N'oublie pas que … ») : la phrase est gardée telle quelle,
  sans lancer de tâche. Exemple : « Retiens que mon WhatsApp est WhatsApp Business ».
- Carte **Mémoire** dans l'appli : la liste des leçons (et combien de fois chacune a servi), **Oublier** une leçon,
  **Tout oublier**, ou désactiver l'apprentissage.
- Les leçons restent sur le téléphone (80 au plus : les plus anciennes jamais utilisées partent d'abord, jamais celles
  que tu as dictées). Une leçon en double n'est pas ajoutée.
- Tirer les leçons coûte un appel de plus à l'IA, seulement après une tâche difficile. Si tu lances une autre tâche
  pendant ce temps, Pilote laisse tomber et passe à ta demande.

### Mode debug et consommation de tokens

**Mode debug** (réglage *Consommation et debug*) : Pilote note **tout ce qu'il pense et fait**.
- Dans le panneau, en plus du reste, une ligne 🔧 par appel à une IA : laquelle (et sur GPU ou processeur), pour quoi
  (plan, étape, 2e essai), la durée, les tokens envoyés → reçus et le coût ; puis sa **réponse brute** (🔧 ↳).
- Un **journal complet** par tâche, gardé sur le téléphone (les 30 dernières tâches) : réglages utilisés, consignes
  système, et pour chaque étape l'**écran lu** (la liste exacte des éléments), le **texte exact envoyé** à l'IA (avec ou
  sans capture), sa **réponse brute**, la décision (vu, intention, action), le résultat, les changements d'écran, les
  boucles, les passages à Claude, les erreurs. Bouton **📄 Journal complet** à la fin de la tâche, ou *Voir les
  journaux* dans l'appli ; on peut le **partager** (mail, Drive…) ou le copier.
- Attention : le journal contient le texte des écrans lus (messages, noms…). Il ne quitte le téléphone que si tu le
  partages.

**Consommation** : à chaque tâche, le total s'affiche à la fin (« Σ 9 appels aux IA · 37 200 → 640 tokens (31 000
en cache) · 2,51 ¢ »). Dans l'appli, la carte *Consommation et debug* montre les tokens de Claude **ce mois-ci** et
**depuis le début**, avec le coût estimé d'après les prix publics de l'API (Opus 5.5 : 4 $ / 20 $ le million de tokens
envoyés / reçus ; Sonnet 5.5 : 2 $ / 10 $ ; Haiku 5.5 : 0,10 $ / 0,50 $ ; les consignes, identiques à chaque étape,
sont mises en cache et coûtent 20 fois moins). L'IA locale est gratuite : ses tokens sont comptés (exactement si
LiteRT-LM les donne, sinon estimés, marqués « ≈ ») mais pas facturés. Le montant réel fait foi sur
console.anthropic.com.

### Sécurité

- **Payer, acheter, envoyer, publier, supprimer, appeler…** : Pilote demande toujours confirmation, **même en mode
  autonome** (réglage *Toujours demander avant…*, activé par défaut).
- Il **ne saisit jamais de mot de passe ni de code bancaire** : il te demande de le faire.
- **Rien depuis l'écran de verrouillage** : tant que le téléphone est verrouillé (ou l'écran éteint), Pilote
  n'affiche ni bulle ni panneau, n'écoute pas, ne lit pas l'écran et n'agit pas. Le bouton d'accessibilité est
  ignoré, et la tuile des réglages rapides demande d'abord de déverrouiller. Si le téléphone se verrouille pendant une
  tâche, elle s'arrête aussitôt ; la bulle revient après le déverrouillage.
- Nombre d'actions limité par tâche (10, 20 ou 40 ; 20 par défaut).
- **Anti-boucle** : s'il refait la même action sur le même écran 3 fois, ou répète un petit cycle (A, B, A, B), il
  change d'approche (et passe à Claude en hybride) ; si ça recommence, il s'arrête : « Je tourne en rond, j'arrête. »
- Il vérifie à chaque étape si le but est déjà atteint, et s'arrête au lieu de « vérifier » en touchant au hasard.
- Les champs mot de passe sont masqués (« •••• ») dans ce qui est envoyé à l'IA.

## Les cerveaux

| Mode | Comment | Pour qui |
|---|---|---|
| **Hybride** (par défaut) | Gemma 4 sur le téléphone d'abord ; Claude prend le relais si l'IA locale abandonne, répond n'importe quoi ou tourne en rond (l'écran ne change plus). | Le meilleur des deux |
| **Sur le téléphone** | Gemma 4 E4B (3,7 Go, **recommandé**, plus fiable) ou E2B (2,6 Go, plus rapide mais se perd plus), sur le **GPU** via LiteRT-LM de Google (repli sur le processeur). Gratuit, hors ligne, rien ne sort du téléphone. | Tâches simples, confidentialité |
| **En ligne** | Claude Opus 5.5 (le plus fiable), Sonnet 5.5 (plus rapide, moins cher) ou Haiku 5.5 (très rapide, très peu cher). Ta clé API, payée à l'usage : quelques centimes par tâche au plus. | Tâches longues ou compliquées |

On peut aussi **importer un autre modèle** au format `.litertlm` (par exemple depuis
[litert-community sur Hugging Face](https://huggingface.co/litert-community)).

**Capture d'écran** : par défaut, Claude reçoit la liste des éléments de l'écran **et** une capture où chaque élément
est encadré avec son numéro. L'IA locale ne reçoit que la liste, ce qui est bien plus rapide. Les deux réglages se
changent dans l'appli.

**Quel modèle choisir ?** Sur le téléphone, **Gemma 4 E4B** est le meilleur qui tienne (les modèles locaux plus
gros, comme Qwen 4 35B, pèsent près de 30 Go). Pour que les tâches aboutissent vraiment, le plus efficace est le mode
**hybride avec Claude** : Sonnet 5.5 est un bon compromis, Opus 5.5 le plus fiable, Haiku 5.5 le moins cher.

Ce qu'un petit modèle local sait faire : ouvrir une appli, écrire et envoyer un message, régler un réveil, activer un
réglage, chercher quelque chose. Il se perd plus souvent sur les tâches longues (plus de 10 à 15 étapes) ou dans les
interfaces chargées : c'est là que le mode hybride sert.

## Comment ça marche

```
   Ta demande (voix ou texte)
            │
            ▼
   0. Plan en quelques étapes (écrit et dit)
            │
            ▼
 ┌───────────────────────┐   1. Regarder : arbre d'accessibilité de l'appli au premier plan
 │      Agent (boucle)   │      → éléments numérotés « [12] bouton « Envoyer » (980,2210) »
 │                       │      (+ capture annotée pour les IA qui voient)
 │  regarder → décider → │   2. Décider : l'IA choisit UNE action (toucher, écrire, défiler,
 │  (valider) → agir     │      ouvrir une appli, retour, question, terminé…)
 │                       │   3. Valider : en pas à pas, ou si l'action est sensible
 └───────────────────────┘   4. Agir : clic d'accessibilité, geste, saisie, action globale
            │                5. Vérifier : l'écran a-t-il changé ? tourne-t-il en rond ? Sinon, passer à Claude / s'arrêter
            ▼
   « Terminé : message envoyé à Marie. »  (lu à voix haute)
```

- **Service d'accessibilité** (`service/PiloteService.kt`) : lit l'écran (`ScreenReader`), agit (`Executor` :
  clic sur l'élément, sinon geste au bon endroit ; `ACTION_SET_TEXT` pour écrire ; Entrée du clavier pour valider),
  capture l'écran (`Screenshots`, avec les numéros dessinés dessus).
- **Agent** (`agent/Agent.kt`) : la boucle, indépendante d'Android, testée avec un faux téléphone.
- **Cerveaux** (`brain/`) : `LocalBrain` (LiteRT-LM, réponse en JSON) et `CloudBrain` (API Claude, une action =
  un outil, consignes mises en cache, effort bas pour répondre vite, repli automatique si Claude refuse).
- **Surimpression** (`overlay/`) : fenêtres « overlay d'accessibilité » (aucune permission en plus) : liseré animé,
  cadre de l'élément visé, onde des touchers, bulle, panneau.
- **Voix** (`voice/`) : reconnaissance vocale du téléphone en français, synthèse vocale pour les questions et
  les résultats. Si le téléphone refuse le micro au service en arrière-plan, un écran de dictée transparent prend
  le relais.

## Limites connues

- Les **jeux**, vidéos et applis dessinées sans éléments d'accessibilité (certaines applis en Flutter ou Unity)
  sont mal lisibles. Claude, qui voit la capture, s'en sort mieux que l'IA locale.
- Les applis **bancaires** bloquent souvent les captures d'écran (écran noir) ; la liste des éléments reste lisible.
- Pilote ne peut pas **déverrouiller** le téléphone, et ne fonctionne pas sur l'écran de verrouillage (voulu).
- Une appli ouverte par Pilote peut reprendre sur son dernier écran (un sous-menu par exemple) : Pilote le sait,
  regarde où il est, et revient en arrière si besoin. Une appli déjà ouverte n'est pas comptée comme un échec.
- Le premier chargement de l'IA locale prend quelques secondes ; elle reste ensuite en mémoire.
- Le modèle est téléchargé par Pilote lui-même, pas par le gestionnaire de téléchargements du téléphone : celui de
  HyperOS (Xiaomi) bloquait les fichiers de plusieurs Go.
- La clé API est stockée dans les données privées de l'appli (non chiffrée).

## Développement

```bash
cd pilote
./gradlew testDebugUnitTest          # tests
./gradlew assembleRelease            # APK signé (clé fixe app/pilote.keystore)
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'   # captures du README dans app/build/preview
```

Le workflow `.github/workflows/pilote-android.yml` lance les tests, compile l'APK et publie une release à chaque
modification du dossier `pilote/`.

**Signature** : l'APK est toujours signé avec `app/pilote.keystore` (mot de passe `android`, alias `pilote`), pour
que chaque nouvelle version s'installe par-dessus l'ancienne.
