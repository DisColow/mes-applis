# Impulsions

<img src="docs/logo.png" width="140" alt="Logo d'Impulsions">

**Impulsions** est une appli Android pour les personnes impulsives (TDAH ou pas) qui veulent arrêter un comportement
qui blesse les autres : se moquer, dire quelque chose de blessant, répondre sous le coup de l'énervement,
couper la parole…

L'idée de départ, c'est la **petite croix au stylo sur la main** pour se souvenir de quelque chose.
Impulsions, c'est cette croix, mais qui ne s'efface pas, et surtout **qui ne devient pas invisible** au bout de trois jours.

Le **logo** : une main ouverte qui porte une jeune pousse, un bouton pause et des ondes qui s'apaisent, sur un cercle
bleu sarcelle. On le retrouve sur l'icône de l'appli, en haut des écrans, sur le widget et sur le rappel plein écran ;
sa silhouette blanche sert d'icône aux notifications et à la tuile.

<img src="docs/icone.png" width="420" alt="L'icône sur un écran d'accueil (ronde, carrée arrondie, monochrome)">

La **vague** reste dans la Pause : elle monte et descend au rythme de la respiration. Pour fermer un rappel plein écran
sans répondre, on maintient le **bouton pause** du logo (voir plus bas).

> Depuis la version 1.4, tous les textes de l'appli sont rédigés en phrases complètes, et la barre de navigation
> a des icônes. Depuis la 1.5, chaque rappel nomme en titre l'impulsion à surveiller.
> Depuis la 1.6, le symbole de l'appli est une vague, et non plus une croix. Depuis la 1.8, le rappel plein écran
> range son contenu sous des étiquettes : « Mon impulsion », « Comment lutter ». Depuis la 1.9, ces étiquettes sont aussi
> sur l'accueil, la liste des impulsions, la Pause et le widget, et un bouton « Mode intensif » multiplie les rappels
> pendant 1, 2 ou 4 heures. Depuis la 2.0, l'appli a son nouveau logo, et depuis la 2.1 on ferme le plein écran
> en maintenant le bouton pause du logo. La 2.2 rend l'écran Réparer plus explicite.
> Depuis la 2.3, le rappel plein écran laisse l'écran se remettre en veille normalement.
> La 2.4 ajoute les **situations** (soirée, réunion, repas de famille…) : chacune cible ses impulsions, avec un rythme
> renforcé ou intensif, et s'active à la main ou toute seule à heures fixes. Elles remplacent les « moments à risque » :
> ceux que tu avais déjà deviennent une situation « Mes moments à risque », sans rien perdre.
> Depuis la 2.5, une situation programmée **demande avant de s'activer** : sans réponse au bout de 10 minutes
> (5, 10, 15 ou 30, au choix), elle s'active comme prévu.
> La 2.6 donne au rappel plein écran un **fond vivant** : aurores qui respirent, particules lumineuses en profondeur,
> constellations, onde sous le doigt et gerbe d'étincelles quand on a tenu bon.
> La 2.7 met ce fond vivant aussi sur la **Pause** (il respire avec la respiration guidée), et permet d'**annuler
> à l'avance la prochaine fois** d'une situation programmée.
> La 2.9 rend le plein écran plus calme et plus sûr : **pas de boutons pendant le décompte** (seulement l'impulsion
> et comment lutter), **« J'ai tenu bon » et « J'ai dérapé » se valident en gardant le doigt appuyé**, et
> **téléphone en veille, le plein écran ne reste allumé que le temps d'une notification** si on ne le touche pas.
>
> L'appli s'appelait **Croix** jusqu'à la version 1.2. La version 1.3 s'installe **par-dessus** l'ancienne
> et garde tout (impulsions, carnet, réglages). Les anciennes releases portent le nom `croix-v…`.

<p>
<img src="docs/accueil.png" width="230" alt="Accueil">
<img src="docs/pause-2-questions.png" width="230" alt="Pause : avant de parler">
<img src="docs/plein-ecran-1-decompte.png" width="230" alt="Rappel en plein écran">
</p>

[⬇️ Télécharger Impulsions.apk](https://github.com/DisColow/mes-applis/releases?q=impulsions&expanded=true)
(la release la plus récente est en haut, le fichier est dans « Assets »).

---

## Pour commencer, en 5 minutes

1. **Installer** : sur le téléphone, ouvrir le lien ci-dessus, toucher **Impulsions.apk**, puis « Installer »
   (Android demande d'abord d'autoriser l'installation depuis le navigateur : accepter).
2. **Ouvrir Impulsions** : quatre écrans expliquent l'idée, puis on coche ses premières impulsions à surveiller.
3. **Suivre la liste « Bien démarrer »** sur l'accueil : chaque étape est expliquée en mots simples,
   et pour la plupart, un bouton la fait à ta place (autorisations, widget, tuile…).
4. **Perdu ?** Le bouton **?** en haut de chaque écran ouvre le guide : pour chaque outil, *c'est quoi*,
   *pourquoi ça aide*, et *comment faire*, étape par étape.

<p>
<img src="docs/presentation-2-comment.png" width="230" alt="Présentation : comment ça marche">
<img src="docs/accueil-bien-demarrer.png" width="230" alt="Bien démarrer">
<img src="docs/guide-tuile.png" width="230" alt="Le guide : la tuile Pause">
</p>

---

## Pourquoi pas simplement « une notif toutes les 30 minutes » ?

C'était l'idée de départ, et elle a plusieurs défauts qu'Impulsions essaie de corriger :

| L'idée de départ | Le problème | Ce que fait Impulsions |
|---|---|---|
| Une notif | Une notification se balaie d'un geste, sans la lire. | Le rappel **prend tout l'écran**, avec un petit **carillon**, et ne peut pas être fermé pendant quelques secondes (10 par défaut). |
| Une notif à intervalle régulier | Le cerveau s'habitue très vite à ce qui est prévisible (encore plus avec un TDAH) : au bout de quelques jours, on balaie la notif sans la lire. | Des rappels à des **moments imprévisibles** (tirés au hasard, en moyenne N par jour), et **jamais deux fois la même formulation** d'affilée. |
| « Ne fais pas X » | Une interdiction ne dit pas quoi faire. Dans le feu de l'action, le cerveau a besoin d'un **plan de rechange** tout prêt. | Chaque impulsion est associée à un plan « **si** l'envie arrive, **alors** je fais ça » : *Me moquer de quelqu'un → Je fais rire les gens sans me moquer de personne. Si rien ne me vient, je me tais.* |
| Le même rappel à 9 h comme à 23 h | Les dérapages arrivent surtout dans certaines situations : en groupe, fatigué, après un verre, en fin de journée. | Des **situations** (soirée, réunion…) qui ciblent leurs impulsions, avec plus de rappels, un rappel **juste avant les rendez-vous** de l'agenda, et un carnet qui montre **à quelle heure** et **pourquoi** ça dérape. |
| Une notif ne tombe jamais au bon moment | Entre l'envie et la phrase, il y a une ou deux secondes. Aucune notif ne tombera pile dans cet intervalle. | Les rappels servent à **entraîner le réflexe en amont**. Pour le moment même, il y a la **Pause** (tuile des réglages rapides, widget, raccourci), et l'idée d'un **bracelet** : à chaque vibration, on le touche, et au bout de quelques semaines, toucher le bracelet suffit à déclencher la pause, même sans téléphone. |
| Ne compter que les échecs | La honte et le découragement font *plus* déraper, pas moins. | On note surtout les fois où on a **tenu bon**. Pas de « série de jours sans dérapage » qu'un seul faux pas remet à zéro. |
| Et quand ça a dérapé ? | Une notif ne répare rien. | Un écran **Réparer** : de l'aide pour s'excuser vite et bien (court, sincère, sans « mais »), et un rappel pour le faire plus tard. |

Impulsions aide à créer un réflexe, mais **ne remplace pas un suivi** : une thérapie cognitive et comportementale (TCC)
orientée TDAH, ou un traitement adapté, peuvent aller beaucoup plus loin.

---

## Ce que fait l'appli

### Premier lancement : la présentation

Quatre écrans courts, avant de demander quoi que ce soit : l'idée (sans jugement), comment marchent les quatre outils,
ce qui va se passer ensuite, puis le choix des premières impulsions, chacune avec ce qu'on fera à la place.

<p>
<img src="docs/presentation-1-bienvenue.png" width="190" alt="Bienvenue">
<img src="docs/presentation-2-comment.png" width="190" alt="Comment ça marche">
<img src="docs/presentation-3-la-suite.png" width="190" alt="Ce qui va se passer">
<img src="docs/presentation-4-premieres-impulsions.png" width="190" alt="Premières impulsions">
</p>

### Bien démarrer

<img src="docs/accueil-bien-demarrer.png" width="260" alt="Bien démarrer">

Sur l'accueil, une liste de ce qu'il reste à faire pour que l'appli marche bien, avec une barre de progression :
autoriser les notifications, autoriser le plein écran, empêcher le téléphone d'endormir Impulsions, poser le widget,
ajouter la tuile « Pause », mettre un bracelet, et lire « Pourquoi c'est si dur de se retenir ».
Chaque ligne ouvre son explication dans le guide. Les étapes se cochent toutes seules quand elles sont faites
(sauf le bracelet, qu'on coche soi-même). La liste disparaît quand tout est fait, ou avec « Masquer cette liste ».

### Le guide

<p>
<img src="docs/guide.png" width="230" alt="Le guide">
<img src="docs/guide-impulsions.png" width="230" alt="Mes impulsions, c'est quoi ?">
<img src="docs/guide-autorisations.png" width="230" alt="Les autorisations">
</p>

Onze sujets, sans jargon : pourquoi c'est si dur de se retenir (l'impulsivité expliquée simplement), les impulsions,
les rappels surprises en plein écran, la Pause, la tuile, le widget, le bracelet, le carnet, réparer,
les situations et les autorisations. Chaque sujet répond à trois questions, **C'est quoi ?**,
**Pourquoi ça aide ?** et **Comment faire ?** (étapes numérotées), avec quand c'est possible un bouton qui le fait pour toi :

- **Ajouter la tuile pour moi** (Android 13 et plus) et **Poser le widget pour moi** : Android ouvre une petite fenêtre, il suffit de toucher « Ajouter » ;
- **Les autorisations** : l'état de chacune (✓ ou ✗), à quoi elle sert, et un bouton qui ouvre directement le bon réglage ;
- **Essayer la Pause**, **Essayer un rappel plein écran**, **Voir mes impulsions**, **Ouvrir le carnet**…

On y accède par le bouton **?** en haut des écrans, les liens « ⓘ Comment ça marche ? » des réglages,
« Pourquoi cet écran ? » sur le rappel plein écran, et « En savoir plus dans le guide » sur l'écran Réparer.

### La barre de navigation

En bas de l'écran, quatre onglets, chacun avec une icône et son nom : **Aujourd'hui** (maison),
**Impulsions** (éclair), **Carnet** (livre) et **Réglages** (curseurs). L'onglet ouvert est écrit en bleu et en gras,
avec une pastille bleue derrière son icône.

### Aujourd'hui

<p>
<img src="docs/accueil.png" width="230" alt="Accueil">
<img src="docs/accueil-suite.png" width="230" alt="Accueil, suite : le mode intensif">
<img src="docs/accueil-mode-intensif.png" width="230" alt="Mode intensif activé">
<img src="docs/accueil-situations.png" width="230" alt="Accueil : les situations à activer">
<img src="docs/accueil-situation-en-cours.png" width="230" alt="Accueil : une situation en cours">
</p>

Chaque bloc porte une petite étiquette de couleur, pour savoir d'un coup d'œil de quoi il parle.

- **Mon impulsion du jour** (orange) et **Comment lutter** (vert) : une des impulsions actives, qui change chaque jour
  (la même que sur le widget), avec ce que tu fais à la place.
- **L'envie monte ? Pause** : ouvre l'écran de pause (voir plus bas).
- **J'ai tenu bon** / **J'ai dérapé** : pour noter ce qui vient de se passer, en un geste.
- **Situations** (sarcelle) : la liste de tes situations, chacune avec un bouton **Activer** (pour 1 heure, 2 heures,
  4 heures ou jusqu'à ce que tu l'arrêtes). Pendant une situation, la carte dit laquelle est en cours, jusqu'à quand, et sur
  quelles impulsions portent les rappels, avec un bouton **Arrêter** (une situation programmée s'arrête jusqu'à sa prochaine plage).
  Voir plus bas, « Les situations ».
- **Mode intensif** (violet) : avant un moment difficile imprévu, pour toutes tes impulsions (une soirée, un repas de famille, une réunion tendue), un bouton
  **1 heure**, **2 heures** ou **4 heures** lance deux à trois rappels par heure, **même en dehors de la plage horaire**,
  et en plein écran si le plein écran est autorisé (même en mode « Pendant une situation »). La pause en cours éventuelle
  est levée. Un bouton **Arrêter le mode intensif** le coupe à tout moment ; sinon, les rappels reprennent leur rythme
  habituel à l'heure prévue.
- **Cette semaine** : combien de fois tu as tenu bon, combien de dérapages, combien réparés.
- **Mes rappels** (actifs, en pause, mode intensif en cours…) et **le conseil du jour**.

Le mode sombre suit celui du téléphone :

<img src="docs/sombre.png" width="260" alt="Mode sombre">

### Mes impulsions (onglet « Impulsions »)

<img src="docs/mes-impulsions.png" width="260" alt="Mes impulsions">

Une impulsion = **ce que tu veux arrêter** (étiquette « Mon impulsion ») + **ce que tu fais à la place** (étiquette « Comment lutter »). Le « à la place » est le plus important :
il doit être concret et faisable en trois secondes (« je me tais et je souris », « je propose d'en reparler plus tard »).

- Toucher une impulsion pour la modifier, appui long pour la supprimer.
- L'interrupteur active ou met de côté une impulsion (les rappels ne parlent que des impulsions actives).
- « Idées » : d'autres impulsions courantes, toutes prêtes à ajouter d'un geste.
- En bas, **Mes situations** (voir ci-dessous).

### Les situations

<p>
<img src="docs/situations.png" width="230" alt="Mes situations">
<img src="docs/situation.png" width="230" alt="Modifier une situation">
<img src="docs/situation-suite.png" width="230" alt="Modifier une situation : rythme et plages horaires">
</p>

Tes impulsions dépendent du contexte : te moquer en soirée entre amis, couper la parole en réunion, être cassant à la maison
quand tu es fatigué. Une **situation** regroupe les impulsions qui reviennent dans un contexte précis.

- **Créer** : dans l'onglet « Impulsions », rubrique « Mes situations », **+ Nouvelle situation** ou une des idées proposées
  (soirée entre amis, réunion de travail, repas de famille, midi avec les collègues, fin de journée fatigué).
- **Impulsions ciblées** : on coche celles de la situation. Aucune case cochée = toutes les impulsions actives.
  Une impulsion **désactivée** peut être cochée : elle n'est alors rappelée que pendant cette situation.
- **Rythme** : **Renforcé** (deux fois plus de rappels que d'habitude) ou **Intensif** (deux à trois rappels par heure,
  même en dehors de la plage horaire).
- **Quand** : toujours **à la main** depuis l'accueil ; et, si on ajoute des **plages horaires** (tous les jours, en semaine,
  le week-end ou des jours au choix, de telle heure à telle heure, minuit compris), **pendant ces plages**,
  même en dehors de la plage horaire habituelle.
- **Elle demande avant de s'activer** : au début de chaque plage, une notification (et la carte de l'accueil) demande
  « Activer « Soirée entre amis » ? », avec **Activer** (tout de suite) et **Pas cette fois** (rien jusqu'à la fin de cette
  plage ; elle redemandera à la prochaine). **Sans réponse**, elle s'active toute seule au bout du délai choisi dans les
  réglages (5, 10, 15 ou 30 minutes, 10 par défaut), et la question disparaît. Pas de question pendant une pause, ni quand
  une autre situation a été lancée à la main.

<p>
<img src="docs/notification-situation.png" width="320" alt="La question au début d'une situation programmée">
<img src="docs/accueil-situation-question.png" width="230" alt="Accueil : la situation attend ta réponse">
<img src="docs/reglages-situations.png" width="230" alt="Réglages : délai avant l'activation">
</p>

- **Annuler à l'avance une seule fois** (depuis la 2.7) : sous chaque situation programmée, sur l'accueil et dans
  « Mes situations », une ligne indique la **prochaine fois** (« Prochaine fois : vendredi à 20:00 ») avec
  **Annuler cette fois**. Cette fois-là, elle ne demande rien et ne s'active pas ; les suivantes ne changent pas.
  **Rétablir** annule l'annulation. Pendant la plage elle-même, « Pas cette fois » (à la question) ou
  « Arrêter jusqu'à la prochaine fois » (sur l'accueil) font la même chose sur le moment.

<img src="docs/accueil-situation-annulee.png" width="230" alt="Accueil : la prochaine soirée est annulée">

- Pendant une situation :
  - **huit rappels sur dix** portent sur ses impulsions ; les autres impulsions gardent une petite place, pour ne pas créer
    d'**angle mort** (elles ne respectent pas l'agenda) ;
  - les rappels restent **imprévisibles** : la situation change leur fréquence et leur sujet, pas leur régularité ;
  - la notification et le plein écran affichent **« Situation : … »** ;
  - le réglage de plein écran « Pendant une situation » ne met en plein écran que ces rappels-là (et ceux du mode intensif).
- **Une seule situation à la fois** : celle lancée à la main passe avant celle qui est programmée.
- Si les rappels imprévisibles sont désactivés, les situations programmées ne s'activent plus ; une situation lancée
  à la main fonctionne quand même, comme le mode intensif.
- Le **carnet** retient la situation en cours quand on note un moment (voir « Selon la situation » plus bas).
- Les anciens **moments à risque** (versions 2.3 et avant) deviennent automatiquement une situation « Mes moments à risque »,
  qui cible toutes les impulsions avec les mêmes plages horaires.

### Les rappels imprévisibles, en plein écran

<p>
<img src="docs/plein-ecran-1-decompte.png" width="230" alt="Plein écran : décompte">
<img src="docs/plein-ecran-2-reponse.png" width="230" alt="Plein écran : répondre">
<img src="docs/plein-ecran-3-defi.png" width="230" alt="Plein écran : avec un petit défi">
<img src="docs/plein-ecran-4-fermeture.png" width="230" alt="Plein écran : maintenir pour fermer">
<img src="docs/plein-ecran-5-situation.png" width="230" alt="Plein écran pendant une situation">
<img src="docs/plein-ecran-6-tenu-bon.png" width="230" alt="Plein écran : « J'ai tenu bon » en cours d'appui">
</p>

<p>
<img src="docs/plein-ecran-anime.gif" width="300" alt="Le fond animé : dérive des particules, onde sous le doigt, gerbe d'étincelles">
</p>

**Le fond vivant** (depuis la 2.6), dessiné image par image, sans vidéo ni bibliothèque :

- un ciel de nuit en dégradé, et trois **aurores** aux couleurs du logo (sarcelle, violet, saumon) qui dérivent lentement ;
- tout **respire** sur un cycle de 8 secondes (4 s d'inspiration, 4 s d'expiration) : les aurores et le **halo du logo**
  grandissent puis diminuent, pour donner le rythme d'une respiration lente pendant le décompte ;
- 150 **particules lumineuses** sur trois plans de profondeur : les lointaines sont petites et lentes, les proches plus
  grosses et plus vives (effet de parallaxe). Elles montent doucement en ondulant et scintillent ;
- les particules proches sont reliées par de fines **constellations** qui se font et se défont ;
- **le doigt** écarte les particules, qui reviennent en place avec un ressort amorti, et laisse une **onde** vert d'eau ;
- pendant **« Maintiens pour fermer »**, les particules sont **aspirées en spirale** vers le bouton, de plus en plus fort ;
  à la fermeture, elles éclatent en une petite gerbe ;
- **« J'ai tenu bon »** fait jaillir une **gerbe d'étincelles** vert d'eau et or depuis le bouton, avant que l'écran s'efface ;
- à l'ouverture, les cartes **apparaissent l'une après l'autre** en remontant légèrement ; à la fin du décompte,
  les boutons montent à leur tour.

Côté technique : aucune allocation pendant le dessin, halos pré-calculés, mélange additif pour la lumière. L'animation
s'arrête dès que l'écran s'éteint, et si les animations sont **désactivées dans les réglages d'accessibilité** d'Android,
le fond reste immobile.

Par défaut, chaque rappel **prend tout l'écran**, téléphone en main comme posé à côté de soi, avec un petit
**carillon** de deux notes.

**Téléphone verrouillé** (depuis la 2.9), le rappel allume l'écran en grand, mais **ne le garde pas allumé jusqu'à la
mise en veille habituelle** (qui peut être de plusieurs minutes) : si on ne le touche pas, il s'efface au bout de
**12 secondes**, comme une notification de message. L'écran de verrouillage revient et le téléphone se remet en veille.
Une notification ordinaire, silencieuse, reste alors dans le volet pour répondre plus tard. Dès qu'on touche l'écran,
le rappel reste affiché normalement.

- Le contenu est rangé dans des cartes, chacune avec une étiquette de couleur :
  **Mon impulsion** (orange) pour ce qu'on veut arrêter, **Comment lutter** (vert) pour ce qu'on fait à la place,
  et parfois **Le mot du moment** (bleu) pour un petit défi, une question ou un progrès de la semaine.
- **Impossible de le fermer pendant 10 secondes** (5, 10, 20 ou 30, au choix) : le bouton « retour » ne fait rien
  et **il n'y a aucun bouton**. L'écran ne montre que l'impulsion, comment lutter, et un petit décompte discret qui
  invite à relire et à respirer une fois. Rien d'autre ne réclame l'attention.
- Ensuite, les boutons montent doucement, l'un après l'autre. **J'ai tenu bon** et **J'ai dérapé** se valident
  en **gardant le doigt appuyé une seconde** : la couleur remplit le bouton de gauche à droite, avec un reflet sur le
  bord qui avance et une petite vibration à chaque tiers. Relâcher avant la fin annule. Plus de réponse par erreur
  en touchant l'écran. (Avec TalkBack, un double appui suffit.)
- Ou **maintenir le bouton « Maintiens pour fermer »** une seconde et demie pour fermer sans répondre :
  les deux barres saumon du logo sur un rond sarcelle ; un anneau vert en fait le tour et la pilule se remplit
  pendant qu'on appuie, puis une petite vibration confirme.
  Ce geste est voulu : c'est le même que toucher son bracelet.
- **Garde-fous**, pour ne pas finir par désinstaller l'appli :
  - jamais pendant un **appel téléphonique** (c'est alors une simple notification) ;
  - le mode **« Ne pas déranger »** est respecté (notification à la place) ;
  - le **mode silencieux** coupe le son, le **mode vibreur** le remplace par une vibration ;
  - au choix, plein écran **à chaque rappel**, **un sur deux** (au hasard : encore moins prévisible), **seulement pendant une situation** (ou le mode intensif),
    ou **jamais** (notification classique).
- Le bouton « Accueil » du téléphone, lui, ne peut pas être bloqué : Android ne le permet à aucune appli
  (heureusement, sinon un téléphone pourrait être pris en otage).

<img src="docs/reglages-plein-ecran.png" width="260" alt="Réglages du plein écran">

Le rappel en notification classique (mode « Notification », ou pendant un appel) :

<img src="docs/notification-rappels.png" width="320" alt="Rappels en notification">

- En moyenne **4, 8, 14 ou 22 rappels par jour** (Discret, Normal, Soutenu, Très soutenu), à des instants **tirés au hasard**,
  seulement dans la plage horaire choisie (8 h – 22 h par défaut), **jamais à moins de 15 minutes** d'écart.
- Plusieurs sortes de rappels, mélangés : **tes impulsions** et quoi faire à la place (sous plusieurs formulations), des **questions**
  (« Qui est autour de toi ? »), des **petits défis** (« Fais un compliment sincère à la prochaine personne à qui tu parles »),
  les **signaux du corps**, et de temps en temps **tes progrès** (« Cette semaine, tu as tenu bon 12 fois »).
  Les 12 derniers rappels envoyés ne reviennent pas.
- **Chaque rappel nomme l'impulsion à surveiller** dans son titre (« À surveiller : me moquer de quelqu'un »), même quand
  c'est une question, un défi ou un message sur tes progrès : on sait toujours de quoi il s'agit.
- Deux petites vibrations courtes : la « tape sur l'épaule ».
- Boutons : **J'ai tenu bon** (noté directement), **J'ai dérapé** (ouvre l'écran pour noter et réparer),
  **Pause 1 h** (plus de rappel pendant une heure).

### Les autres notifications

<img src="docs/notification-autres.png" width="320" alt="Avant un rendez-vous, bilan du soir, penser à réparer">

- **Avant un rendez-vous** (facultatif, demande l'accès à l'agenda) : 5, 10, 15 ou 30 minutes avant chaque
  événement de l'agenda qui a une heure (sauf ceux qu'on a refusés), l'impulsion à garder en tête pour ce moment.
- **Bilan du soir** : à l'heure de fin de la plage, le résumé de la journée, et la question « Il reste quelque chose à réparer ? ».
- **Penser à réparer** : le rappel qu'on s'est programmé depuis l'écran Réparer, avec un bouton « C'est fait ».

### La Pause : le moment où l'envie monte

<p>
<img src="docs/pause-1-respirer.png" width="230" alt="Pause : respirer">
<img src="docs/pause-2-questions.png" width="230" alt="Pause : avant de parler">
<img src="docs/pause-3-bravo.png" width="230" alt="Pause : bien joué">
</p>

1. **Stop.** Deux respirations lentes guidées (4 s d'inspiration, 6 s d'expiration), environ 20 secondes. On peut passer.
2. **Avant de parler** : est-ce vrai ? gentil ? utile ? est-ce que ça peut attendre ? Un seul « non », et ça peut attendre.
   Avec l'impulsion du jour en rappel.
3. **J'ai tenu bon** → « Bien joué », avec le compte de la semaine. **Je l'ai dit quand même** → écran pour noter et réparer.

Depuis la 2.7, la Pause a le même **fond vivant** que le rappel plein écran. Pendant les deux respirations, il suit
le souffle : les aurores et le halo gonflent à l'inspiration et les lumières se rassemblent doucement vers la vague,
puis se relâchent à l'expiration. Le ✓ de « Bien joué » fait jaillir une gerbe d'étincelles.

Le but n'est pas de lire : c'est de **gagner les quelques secondes où l'impulsion retombe**.
La Pause s'ouvre depuis l'accueil, et surtout en un geste depuis :

- la **tuile « Pause »** des réglages rapides (glisser deux fois du haut de l'écran, ✎, puis ajouter la tuile Pause) ;
  elle marche même téléphone verrouillé ;
- le **widget** (toucher le logo ou le bouton Pause) ;
- l'**appui long sur l'icône** d'Impulsions (raccourcis « Pause » et « J'ai dérapé »).

### J'ai dérapé : noter, puis réparer

<p>
<img src="docs/derapage.png" width="260" alt="Noter un dérapage">
<img src="docs/reparer.png" width="260" alt="Réparer">
<img src="docs/reparer-suite.png" width="260" alt="Réparer, suite : le message d'excuse">
</p>

- **Noter** (dix secondes) : quelle impulsion, ce qui a joué (fatigue, faim, énervement, ennui, pour faire rire, en groupe,
  alcool, stress, réseaux, traitement oublié), et deux mots pour soi. Le ton est volontairement sans jugement.
- **Réparer** : une phrase explique ce que veut dire « réparer », puis une carte « Comment bien s'excuser » donne
  quatre conseils, chacun avec un titre et un exemple (s'excuser vite ; ne pas dire « pardon, mais… » ; parler de ce que
  la personne a ressenti, pas de son TDAH ; faire court et sincère). Ensuite, un **message d'excuse préparé** à partir du prénom et de ce qui a été dit,
  à modifier avec ses propres mots, à **envoyer** (n'importe quelle messagerie) ou **copier**, ou à garder comme antisèche pour le dire en face.
- **Pas maintenant ?** Un rappel dans 1 h, ce soir ou demain matin.
- **C'est réparé** : le dérapage passe en violet dans le carnet.

### Carnet

<p>
<img src="docs/carnet.png" width="260" alt="Carnet">
<img src="docs/carnet-suite.png" width="260" alt="Carnet, suite">
<img src="docs/carnet-situations.png" width="260" alt="Carnet : selon la situation">
</p>

- La part des moments difficiles où tu as **tenu bon** cette semaine.
- **Les 7 derniers jours** : tenu bon (vert) et dérapages (orange) jour par jour.
- **Les heures où ça dérape**, et un bouton pour créer d'un geste une **situation** autour de l'heure la plus fréquente.
- **Selon la situation** : pour chaque situation, combien de fois tu as tenu bon et dérapé, puis en dehors des situations.
- **Ce qui fait déraper** : les déclencheurs les plus fréquents.
- **Historique** : chaque ligne (avec la situation en cours à ce moment-là), avec un lien « Réparer → » pour les dérapages pas encore réparés. Appui long pour effacer une ligne.

### Widget « Impulsion du jour »

<img src="docs/widget.png" width="320" alt="Widget">

L'impulsion du jour sur l'écran d'accueil (4 × 2 cases, redimensionnable), avec ses deux étiquettes
« Mon impulsion du jour » et « Comment lutter » : on la voit à chaque déverrouillage, c'est la vraie « croix sur la main ». Toucher le logo ou **Pause** ouvre la Pause ; toucher le reste ouvre l'appli.

### Réglages

<img src="docs/reglages.png" width="260" alt="Réglages">

- **Comment ?** Notification, plein écran, un sur deux, ou plein écran pendant une situation ; durée pendant laquelle on ne peut pas fermer ; son ;
  et le bouton **Essayer le plein écran**.
- Rappels imprévisibles : marche/arrêt, **combien** (Discret ≈ 4/jour, Normal ≈ 8, Soutenu ≈ 14, Très soutenu ≈ 22), **quand** (plage horaire, qui peut passer minuit).
- **Situations** : combien tu en as, le **délai avant qu'une situation programmée s'active sans réponse** (5, 10, 15 ou 30 min),
  et un bouton qui mène à « Mes situations ».
- **Avant mes rendez-vous** (agenda), **Bilan du soir**, **Discret sur l'écran verrouillé** (n'affiche que « Impulsions — petit rappel »).
- **Faire une pause** : 1 heure, jusqu'à demain, reprendre ; et **envoyer un rappel maintenant** pour essayer.
- Si le téléphone endort l'appli : bouton pour l'autoriser à fonctionner en arrière-plan.

---

## Installation

1. Sur le téléphone (Android 10 ou plus), ouvrir la [page des releases d'Impulsions](https://github.com/DisColow/mes-applis/releases?q=impulsions&expanded=true)
   et télécharger **Impulsions.apk** (dans « Assets »).
2. L'ouvrir. Android demande d'autoriser l'installation depuis le navigateur : accepter.
3. Ouvrir Impulsions, choisir ses impulsions, toucher **C'est parti**, puis **autoriser les notifications**.
4. Dans **Réglages → Comment ?**, toucher **Autoriser** et activer **« Afficher par-dessus les autres applis »** pour Impulsions :
   sans cela, le plein écran ne s'ouvre que lorsque le téléphone est verrouillé ou en veille
   (quand on est en train de s'en servir, Android le remplace par une notification en haut de l'écran).
   Puis **Essayer le plein écran**.
5. Conseillé :
   - ajouter la **tuile Pause** dans les réglages rapides ;
   - poser le **widget** sur l'écran d'accueil ;
   - dans Réglages, si le bouton apparaît, **autoriser Impulsions en arrière-plan** (sinon certains téléphones, Xiaomi,
     Huawei, Samsung…, retardent ou suppriment les rappels) ;
   - porter un **bracelet ou un élastique** au poignet, et le toucher à chaque vibration de l'appli.

Les mises à jour s'installent par-dessus l'ancienne version (même clé de signature), sans perdre le carnet.

### Autorisations

| Autorisation | Pourquoi |
|---|---|
| Notifications | Les rappels. |
| Notifications plein écran | Ouvrir le rappel en plein écran quand le téléphone est verrouillé ou en veille. |
| Afficher par-dessus les autres applis (à donner à la main) | Ouvrir le rappel en plein écran pendant qu'on utilise le téléphone. |
| Alarmes exactes | Envoyer le rappel à l'instant tiré au sort, même téléphone en veille. |
| Démarrage du téléphone | Reprogrammer les rappels après un redémarrage. |
| Agenda (lecture, facultatif) | Seulement si « Avant mes rendez-vous » est activé. |
| Ignorer l'optimisation de la batterie (facultatif) | Pour que les rappels ne soient pas retardés. |

**Pas d'accès à Internet** : tout (impulsions, carnet, notes) reste sur le téléphone.

---

## Limites connues

- Le plein écran ne peut pas empêcher d'appuyer sur « Accueil » pendant le décompte (Android l'interdit à toutes les applis).
- Sans l'autorisation « Afficher par-dessus les autres applis », le plein écran n'apparaît que téléphone verrouillé ou en veille.
- Après les 12 secondes, c'est Android qui remet l'écran en veille : sur la plupart des téléphones, l'écran de
  verrouillage s'éteint en quelques secondes, mais certains le laissent allumé un peu plus longtemps.
- Les rappels « Penser à réparer » programmés sont perdus si le téléphone redémarre (le dérapage reste dans le carnet, avec son lien « Réparer → »).
- Le rappel avant un rendez-vous concerne tous les événements avec une heure, y compris ceux où l'on est seul.
- Le carnet n'est pas exportable, et il est sauvegardé par la sauvegarde Android du téléphone (si elle est activée).
- Les textes sont au masculin/neutre quand c'est possible (« tu as tenu bon », « j'ai dérapé ») ; le message d'excuse est à adapter.

---

## Développement

Projet Android natif en Kotlin, sans bibliothèque externe (vues Android simples).

```
impulsions/
├── app/impulsions.keystore     clé de signature fixe (alias croix, mot de passe : croix-android)
├── app/src/main/java/fr/mesapplis/croix/
│   ├── Model.kt                impulsion (classe Croix), ligne du carnet, situation, plage horaire
│   ├── Content.kt              textes : impulsions proposées, rappels, questions, excuses
│   ├── Planner.kt              tirage des instants des rappels (processus de Poisson, situations)
│   ├── Stats.kt                chiffres du carnet
│   ├── Store.kt                stockage sur le téléphone
│   ├── Reminders.kt            alarmes, notifications, boutons des notifications
│   ├── MainActivity.kt         Aujourd'hui, Mes impulsions, Carnet, Réglages
│   ├── Guide.kt                textes du guide (c'est quoi ? pourquoi ? comment ?)
│   ├── GuideActivity.kt        le guide, « Bien démarrer », boutons « fais-le pour moi »
│   ├── Interrupt.kt            rappel plein écran, carillon, « garder le doigt pour fermer »
│   ├── Ambient.kt              fond animé du plein écran (aurores, particules, constellations, gerbes)
│   ├── PauseActivity.kt        la Pause
│   ├── RepairActivity.kt       noter un dérapage, réparer
│   ├── SituationActivity.kt    créer ou modifier une situation
│   ├── CroixWidget.kt          widget
│   ├── PauseTile.kt            tuile des réglages rapides
│   └── Ui.kt                   couleurs, logo, étiquettes, vague au stylo, graphiques
└── app/src/test/…              LogicTest (tirage, choix des rappels, stats), PreviewTest (captures)
```

Le code garde son nom d'origine (paquet `fr.mesapplis.croix`, classes `Croix…`) : l'identifiant de l'appli
ne doit pas changer, sinon la mise à jour ne s'installerait pas par-dessus l'ancienne version.

```bash
cd impulsions
./gradlew testDebugUnitTest      # tests
./gradlew assembleRelease        # APK signé : app/build/outputs/apk/release/app-release.apk
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'   # captures dans app/build/preview
PREVIEW=1 PREVIEW_ANIM=1 ./gradlew testDebugUnitTest --tests '*pleinEcranAnime*'   # images du GIF dans app/build/preview/anim
```

Le workflow `.github/workflows/impulsions-android.yml` lance les tests, compile l'APK, vérifie sa signature,
publie une release `impulsions-v<version>-<build>` avec **Impulsions.apk**, puis met à jour les captures de `docs/`.
