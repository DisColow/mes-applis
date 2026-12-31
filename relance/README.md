# Relance

Appli Android qui :

1. **À la fin de chaque événement de ton agenda**, t'envoie une notification
   « *Réunion X ?* — As-tu fait ce que tu avais à faire ? » avec la description de l'événement et trois boutons :
   - **C'est fait**
   - **Pas fait → tâche** : crée une tâche Google Tasks pour aujourd'hui (titre de l'événement + description),
     qui sera relancée comme les autres. Si l'événement est un créneau calé pour une tâche, le bouton
     devient **Pas fait** : la tâche existe déjà et continue d'être relancée ;
   - **Autre…** ouvre un petit choix :
     - **Dans 1 h** : la question revient une heure plus tard ;
     - **N'a pas eu lieu** : réunion annulée, rendez-vous déplacé… La réponse est notée à part et ne
       compte pas dans ton score ;
     - **Ne plus me demander** : pour les événements qui reviennent sans rien à faire (repas, trajet, sport…).
       Plus aucune question pour **tous les événements portant ce titre**. La liste se trouve dans
       *Réglages → Je ne demande plus pour*, avec un bouton *Redemander*.
2. **Aux heures que tu choisis** (par défaut 9h et 18h), te relance sur **toutes** tes tâches Google Tasks,
   **une notification par tâche**, chacune avec les boutons *C'est fait*, *Demain*, *Planifier*
   (voir [Caler un créneau](#caler-un-créneau) ; *Dans 1 semaine* reste dans le menu de la tâche, dans l'appli) :
   en retard ⚠️, du jour 📌, à venir ou plus tard 📅, et sans date 💭 (réglable).
   Les notifications s'affichent en haut de l'écran et la relance sonne une fois.
   *(Au-delà de 40 tâches, limite d'Android, les tâches datées passent en premier et les tâches sans date
   tournent d'une relance à l'autre.)*
3. **Il insiste** : entre deux relances, **toutes les 2 heures** (réglable, 0 = jamais), il refait sonner
   les tâches **en retard** ou **du jour**, et repose les questions **sans réponse** des 3 derniers jours,
   tant que ce n'est pas traité (*C'est fait*, *Demain*…). Une notification balayée revient donc à la
   prochaine insistance. Tes **priorités du jour** ⭐ insistent aussi, et passent en premier.

   Tu choisis **les listes Google Tasks** (tes catégories : Perso, Travail, Courses…) dont tu veux les relances,
   en les cochant dans l'appli. Par défaut, toutes les listes sont rappelées.

**Ce qui est fait est coché partout** :
- « C'est fait » sur un événement ajoute **✅ devant son titre dans l'agenda** (seulement cette occurrence
  si l'événement se répète) et **termine dans Google Tasks** la tâche correspondante : celle créée après
  un « Pas fait », et toute tâche ouverte qui porte le même titre (sans tenir compte des majuscules,
  accents et ponctuation).
- Quand tu termines une tâche créée après un « Pas fait » (depuis Relance ou directement dans Google Tasks),
  l'événement d'origine reçoit sa coche ✅.
- Un événement déjà coché ✅ (par l'appli ou à la main) ne déclenche plus de question.
- La coche n'est possible que sur les événements que tu peux modifier : ceux d'un agenda à toi dont tu es
  l'organisateur (ou dont les invités peuvent modifier l'événement). Pour une invitation d'une autre personne,
  la réponse est seulement enregistrée dans l'appli.

**Jamais quand tu es occupé·e** : les questions et les relances n'arrivent qu'**en journée**
(8h – 21h par défaut, réglable) et quand **ton agenda est libre** — aucun événement en cours ni qui
commence dans les 5 minutes (les événements refusés, annulés, « journée entière » ou marqués « disponible »
ne comptent pas). Sinon elles attendent le prochain moment libre : par exemple, après deux réunions
enchaînées, les deux questions arrivent à la fin de la seconde ; une relance de 18h tombée pendant
un rendez-vous arrive quand il se termine ; ce qui tombe le soir arrive le lendemain matin.
Les boutons « Revoir les événements » et « Me relancer maintenant » de l'appli, eux, agissent tout de suite.

## Et ensuite ?

<img src="docs/suite.png" width="260" align="right" alt="Et ensuite ? : écrire la prochaine étape après une tâche terminée">

Quand tu réponds **C'est fait** (à une tâche ou à un événement), une **pop-up** aux couleurs de l'appli
s'ouvre : « Bravo, c'est fait ! — Et ensuite ? ». Tu tapes la prochaine étape (« Relancer Martin pour la
signature ») et tu choisis **Pour aujourd'hui** ou **Sans date** : elle devient une tâche Google Tasks.
*Non, rien d'autre* (ou toucher à côté) ferme la pop-up.

Elle s'ouvre partout où l'on peut dire « C'est fait » :
- depuis le bouton **C'est fait** d'une **notification** (la pop-up s'ouvre par-dessus l'écran en cours ;
  écran verrouillé, Android demande d'abord de déverrouiller). La réponse est enregistrée dès le bouton
  touché, même si tu fermes la pop-up sans rien écrire ;
- dans l'appli (case d'une tâche, *À faire le point*), le point du matin, le bilan du soir, la revue du dimanche et l'escalade.

La suite d'une tâche va **dans la même liste** ; celle d'un événement va dans ta liste Google Tasks par défaut.
Ses notes rappellent d'où elle vient (« Suite de « … » »). Sans réseau, elle est créée dès que la connexion
revient. Se coupe dans *Réglages → Après les événements → C'est fait → « Et ensuite ? »*.
<br clear="right">

## Caler un créneau

Une tâche qui traîne, c'est souvent une tâche qui n'a pas de moment pour elle. Le bouton **Planifier**
(sur la notification) ou **Caler un créneau** (menu « ⋮ » de la tâche dans l'appli) lui en trouve un :

- Relance cherche dans tes agendas surveillés le **premier trou libre** d'au moins la durée choisie
  (30 min par défaut, de 15 min à 2 h dans les réglages), en journée (tes heures « quand me déranger »),
  avec 5 min de marge avant et après les autres rendez-vous, sur les 7 prochains jours ;
- elle **crée l'événement dans ton agenda** (ton agenda principal s'il est surveillé), avec le titre de la
  tâche, et met l'échéance de la tâche à ce jour-là ;
- une notification confirme : « Calée demain à 9h · 30 min », avec un bouton **Annuler le créneau**.

Tant que le créneau est à venir, la tâche **n'est plus relancée** (elle a son moment). À la fin du créneau,
tu reçois la question habituelle : *C'est fait* termine la tâche, *Pas fait* la laisse ouverte et elle repart
dans les relances. Dans l'appli, la tâche porte le badge « Calée demain à 9h ».

## Tâches zombies 🧟

Relance compte combien de fois une tâche a été **repoussée** (son échéance avancée à une date plus lointaine,
depuis Relance ou depuis Google Tasks). À partir de **3 reports**, elle devient une tâche zombie :

- sa notification l'annonce (« 🧟 Repoussée 3 fois ») et propose **C'est fait**, **Planifier** et
  **Abandonner** à la place de *Demain* ;
- dans l'appli, elle porte le badge rouge « Repoussée ×3 ».

**Abandonner** termine la tâche dans Google Tasks en ajoutant « Abandonnée le … (Relance) » au début de ses
notes : elle ne te relance plus, mais tu gardes une trace. Abandonner est aussi possible depuis le menu de
chaque tâche.

## Les rituels

<p>
<img src="docs/soir.png" width="260" alt="Bilan du soir : ta journée, bilans en attente">
<img src="docs/soir-bas.png" width="260" alt="Bilan du soir : encore ouvert et 3 priorités pour demain">
<img src="docs/revue.png" width="260" alt="Revue du dimanche : le récap de la semaine à venir">
</p>

### Le bilan du soir 🌙

À **20h30** (réglable), le bilan s'ouvre **en plein écran**, comme le point du matin, et il est
**obligatoire** (par défaut) :

- il s'ouvre à l'heure du bilan, puis **à chaque déverrouillage** et toutes les 45 min, jusqu'à ce qu'il
  soit fait (au plus tard minuit) ;
- il ne se ferme qu'avec **Bonne nuit 🌙**, une fois parcouru **jusqu'en bas** (jusqu'aux priorités de
  demain ; le bouton affiche « Va jusqu'en bas ↓ » avant, et y descend si on le touche). *Retour* ne fait
  rien ; si tu en sors avec le bouton *Accueil*, il revient (3 fois au plus, puis au prochain déverrouillage) ;
- jamais pendant un appel ni pendant un événement de l'agenda, et aucune autre notification de Relance
  tant qu'il est à l'écran ;
- même bon voisinage avec Impulsions que le point du matin : si un rappel d'Impulsions s'ouvre par-dessus,
  le bilan attend en dessous ;
- il faut l'autorisation de **s'afficher par-dessus les autres applis** (la même que pour le point du matin) ;
  sans elle, Android ne permet qu'une notification plein écran à toucher.

En désactivant *Réglages → Rituels → Obligatoire*, le bilan redevient une simple notification
(toutes les 45 min pendant un peu plus de 2 h, seulement quand ton agenda est libre).

L'écran du bilan montre :

- **Ta journée** : les tâches terminées aujourd'hui et les événements faits ;
- **Bilans en attente** : les événements du jour sans réponse (*C'est fait*, *Pas fait*, *N'a pas eu lieu*) ;
- **Encore ouvert** : les tâches en retard ou du jour, avec *C'est fait*, *Demain*, *Plus tard* (dans 7 jours)
  et *Abandonner* ;
- **Tes 3 priorités pour demain** : touche l'étoile ☆ de 3 tâches au plus.

*Bonne nuit 🌙* enregistre tes priorités. Le lendemain, elles ouvrent le point du matin (carte « ⭐ Tes
priorités »), passent en tête de la liste de l'appli avec le badge « ★ Priorité », et insistent en premier.
Tu peux aussi marquer une priorité du jour à tout moment dans le menu d'une tâche.

### La revue du dimanche ☀️

Le **dimanche à 18h** (jour et heure réglables), la revue s'ouvre **en plein écran** et elle est
**obligatoire** (par défaut), exactement comme le bilan du soir : elle revient à chaque déverrouillage et
toutes les 45 min jusqu'à ce qu'elle soit faite (au plus tard minuit), et ne se ferme qu'avec
**Revue terminée ✓**, une fois parcourue jusqu'en bas (le bouton affiche « Va jusqu'en bas ↓ » avant).
Jamais pendant un appel ni un événement, et même cohabitation avec Impulsions. Le dimanche soir, le
**bilan du soir attend que la revue soit faite**, puis prend la suite. En désactivant
*Réglages → Rituels → Revue du dimanche → Obligatoire*, elle redevient une simple notification.

La revue contient :

1. **Ta semaine à venir**, jour par jour du lundi au dimanche : tes rendez-vous (avec l'heure) et tes tâches
   prévues, avec en tête ce qui est **à rattraper** (en retard ou pour aujourd'hui). Les jours vides sont
   marqués *Libre 🌿*, les jours avec 6 choses ou plus *journée chargée*. Touche une tâche pour la marquer
   **faite**, la **changer de jour** (pour équilibrer ta semaine) ou l'**abandonner**.
2. **Tes tâches sans date**, une par une : **Lui donner une date** (calendrier), **Garder sans date**,
   **C'est fait** ou **Abandonner** (avec *← Précédente* pour revenir en arrière). Une tâche datée ici
   apparaît aussitôt dans la semaine. Les tâches gardées sans date **continuent de tourner** dans les
   relances, comme avant.

<p>
<img src="docs/revue-bas.png" width="260" alt="Revue du dimanche : la fin de la semaine et le tri des tâches sans date">
</p>

### L'escalade 🚨

<img src="docs/escalade.png" width="260" align="right" alt="Escalade : une tâche en retard depuis 9 jours">

Une tâche **en retard depuis 7 jours ou plus** (réglable de 2 à 30) et sans créneau calé déclenche, une fois
par jour, après une relance, un **écran plein écran** (rouge) qu'on ne peut pas balayer : pour chaque tâche
concernée, il faut choisir **C'est fait**, **Je la cale dans mon agenda**, **Je l'abandonne** ou
**Pas aujourd'hui**. *Retour* ne fait rien tant que tout n'est pas tranché.

Comme le point du matin, il s'ouvre tout seul si Relance a le droit de s'afficher par-dessus les autres
applis (sinon, une notification plein écran), jamais pendant un appel ni pendant un rendez-vous.

Les trois rituels s'activent ou se coupent dans *Réglages → Rituels*, qui permet aussi de les lancer
tout de suite.
<br clear="right">

## L'appli

Deux onglets, aux couleurs de l'aube comme le point du matin.

<p>
<img src="docs/accueil.png" width="260" alt="Onglet Aujourd'hui : en-tête, résumé, bilans en attente, agenda">
<img src="docs/accueil-bas.png" width="260" alt="Onglet Aujourd'hui : tâches et derniers bilans">
<img src="docs/reglages.png" width="260" alt="Onglet Réglages">
<img src="docs/reglages-rituels.png" width="260" alt="Réglages : rituels du soir, du dimanche et escalade">
</p>

**Aujourd'hui** : tout ce qui compte maintenant, en un coup d'œil.
- En-tête « Bonjour / Bon après-midi / Bonsoir » avec la date et l'état du moment
  (« Je peux te notifier » ou « En pause : réunion en cours », et le nombre de questions en attente).
- Trois tuiles : tâches **en retard**, tâches **du jour**, **rendez-vous** du jour. Toucher une tuile
  filtre la liste des tâches.
- **Bien démarrer** (seulement s'il manque quelque chose) : les autorisations, la connexion Google Tasks,
  les réveils précis, la batterie et l'ouverture automatique du point du matin, avec une barre de progression
  et un bouton pour chaque étape.
- **À faire le point** : les événements terminés sans réponse, avec *C'est fait*, *Pas fait → tâche* et
  *Autre…* (*N'a pas eu lieu*, *Ne plus me demander*). Après *C'est fait*, « Et ensuite ? » propose la suite.
- **Point du matin**, **Bilan du soir**, **Revue du dimanche** : des bandeaux pour les ouvrir quand c'est l'heure.
- **Ton agenda** : la journée en frise ; ce qui est passé s'estompe, ce qui est en cours ressort.
- **Mes tâches** : filtres (Tout, En retard, Aujourd'hui, À venir, Sans date) ; une case ronde à toucher
  pour terminer une tâche (elle se coche puis disparaît), des badges (★ Priorité, Calée…, Repoussée ×N) et
  le menu « ⋮ » : *Caler un créneau* (ou l'annuler), *Priorité du jour*, *Demain*, *Dans 1 semaine*,
  *Abandonner*. Les priorités du jour passent en tête. La dernière liste connue s'affiche tout de suite,
  puis se met à jour en ligne.
- **Derniers bilans** : tes réponses récentes et le score de la semaine (les « n'a pas eu lieu » ne comptent pas).

**Réglages**, regroupés par thème, avec des interrupteurs, une horloge pour choisir les heures et des
boutons − / + pour les nombres : Google Tasks (compte, listes à rappeler), relances des tâches (heures,
insistance, tâches sans date, horizon « à venir », durée d'un créneau), après les événements (question,
création de tâche, « Et ensuite ? », agendas surveillés, événements pour lesquels je ne demande plus), quand me déranger
(début et fin de journée, attendre un agenda libre), point du matin (dont la lecture à voix haute), rituels
(bilan du soir, revue du dimanche, escalade), et fiabilité (réveils précis, batterie, dernière vérification et prochain réveil).

## Le point du matin

Le matin, **la première fois que tu déverrouilles ton téléphone** (entre 5h et 12h par défaut), toute ta
journée s'affiche **en plein écran** : tes **priorités** choisies la veille au bilan du soir, tes rendez-vous
du jour, les bilans en attente, et **toutes** tes tâches (en retard, aujourd'hui, cette semaine, plus tard,
sans date).

**Tes priorités du jour ⭐** : chaque tâche a une **étoile**. Touche-la pour en faire une priorité du jour
(3 au plus) : elle monte dans la carte *Tes priorités*, passe en tête dans l'appli et insiste en premier.
Retouche-la pour la retirer, y compris une priorité choisie la veille au bilan du soir.

**Une tâche déjà faite ?** Touche son rond (ou sa ligne) : elle se coche, se barre, et la pop-up
« Et ensuite ? » propose la suite. Tu as encore **4 secondes** après la pop-up pour la décocher si tu t'es
trompé·e ; ensuite elle est terminée dans Google Tasks (tout de suite si tu quittes l'écran).

Le bouton **🔊 Écouter mon point** le lit à voix haute (synthèse vocale du téléphone, en français) : priorités,
rendez-vous, nombre de tâches en retard et du jour. Pour qu'il se lise tout seul à l'ouverture, active
*Réglages → Point du matin → Le lire à voix haute* (désactivé par défaut).

<p>
<img src="docs/matin-haut.png" width="300" alt="Le point du matin, en haut : agenda, bilans en attente, tâches en retard">
<img src="docs/matin-bas.png" width="300" alt="Le point du matin, en bas : cette semaine, plus tard, sans date, et le bouton J'ai tout lu">
</p>

**Pour le fermer, il faut l'avoir lu** : le bouton *J'ai tout lu ✓* ne s'active qu'une fois la page
**défilée jusqu'en bas** et après un **temps de lecture** (10 s + 2 s par élément, entre 15 et 90 s), qui ne
s'écoule que quand la page est à l'écran. Avant ça, *Retour* ne fait rien, et si tu en sors avec le bouton
*Accueil*, il revient (3 fois au plus ; ensuite il attend ton prochain déverrouillage). Tant qu'il n'est pas lu,
il revient à chaque déverrouillage jusqu'à la fin de la plage du matin.

Pour qu'il s'ouvre tout seul, autorise Relance à **« s'afficher par-dessus les autres applis »** (bouton dans
l'appli, section *Point du matin*). Sans cette autorisation, Android ne permet qu'une notification à toucher.
Pendant la plage du matin, tant que le point n'est pas lu, une petite notification discrète
*« Point du matin prêt »* (ou *« Bilan du soir à faire »* le soir) indique que l'appli attend ton déverrouillage (Android l'exige pour pouvoir le détecter).

**Bon voisinage avec Impulsions** (et toute appli qui ouvre un écran d'elle-même) :
- le point ne repasse devant que si **toi** tu l'as quitté (bouton Accueil) : quand un rappel d'Impulsions
  s'ouvre par-dessus, Android ne le signale pas comme un départ, donc le point attend sagement en dessous
  et tu le retrouves en fermant le rappel ;
- son temps de lecture est en pause tant qu'il est caché par un autre écran ;
- il attend ~1 s après le déverrouillage, ne fait **aucun son**, ne s'ouvre jamais pendant un appel, et
  Relance n'envoie aucune autre notification tant qu'il est affiché ;
- si un rappel d'Impulsions était déjà à l'écran au moment du déverrouillage, le point s'ouvre par-dessus ;
  le rappel reste en dessous, et tu le retrouves en fermant le point.

## Comment ça marche

- **Agenda** : lu directement sur le téléphone (l'agenda Android synchronisé avec Google Agenda),
  sans connexion supplémentaire. Sont ignorés : les événements « journée entière », ceux que tu as refusés,
  les annulés, et par défaut les agendas en lecture seule (jours fériés, anniversaires…). Tu peux cocher/décocher
  les agendas dans l'appli. Les créneaux calés pour une tâche y sont créés directement et remontent
  vers Google Agenda par la synchronisation du téléphone.
- **Google Tasks** : via l'API officielle, avec ton compte Google.
- **Réveils à l'heure** : l'appli programme un réveil précis au prochain moment utile (fin du prochain
  événement, heure de relance, début de journée, question remise à plus tard), et au moins toutes les 30 min.
  Une vérification toutes les 15 min sert en plus de filet de sécurité. Elle se reprogramme après un
  redémarrage du téléphone.
- **Pas de rafale** : seuls les événements terminés depuis moins de 6 h donnent une notification. Après
  une coupure (téléphone éteint, appli endormie), les plus anciens attendent dans l'appli, section
  **« À faire le point »**, avec les boutons *C'est fait* / *Pas fait*. Quand plusieurs questions ou
  relances arrivent ensemble, elles sont rangées dans **un seul paquet qui ne sonne qu'une fois**.
- Certains téléphones (Samsung, Xiaomi, Huawei…) endorment quand même les applis peu ouvertes. Dans l'appli,
  section **« Recevoir les rappels à l'heure »**, touche **« Ne pas restreindre la batterie pour Relance »**
  (et, si le bouton apparaît, **« Autoriser les réveils à l'heure précise »**). La même section affiche
  la dernière vérification et le prochain réveil.

## Installation

1. Sur ton téléphone, ouvre la page **Releases** du dépôt GitHub et télécharge le dernier `Relance.apk`
   (release `relance-v…`). Ouvre-le pour l'installer (autorise « sources inconnues » si demandé).
2. Ouvre Relance, accepte l'accès à l'agenda et aux notifications.

À ce stade, les questions après les événements fonctionnent déjà.

## Connecter Google Tasks (une seule fois, ~10 min)

Google n'autorise une appli à lire tes tâches que si elle est déclarée dans un projet Google Cloud.
C'est gratuit et ne sert qu'à toi.

1. Va sur <https://console.cloud.google.com/> avec ton compte Google, crée un projet (ex. « Relance »).
2. **API et services → Bibliothèque** : cherche **Google Tasks API** et clique sur **Activer**.
3. **API et services → Écran de consentement OAuth** (« Google Auth Platform ») :
   - type d'utilisateur **Externe**, nom de l'appli « Relance », ton adresse e-mail ;
   - dans **Audience**, clique sur **Publier l'application** (passer « En production »).
     Pas besoin de validation Google pour un usage perso : tu verras juste un écran
     « Google n'a pas validé cette application » → *Paramètres avancés* → *Accéder à Relance*.
     *(Si tu restes en mode « Test », ajoute ton adresse dans « Utilisateurs test », mais Google
     te déconnectera tous les 7 jours.)*
4. **API et services → Identifiants → Créer des identifiants → ID client OAuth** :
   - type d'application : **Android** ;
   - nom du package : `fr.mesapplis.relance`
   - empreinte SHA-1 : `1D:A0:A7:4A:97:E9:4D:FE:7D:02:FC:CA:4E:49:94:52:5A:5C:C8:54`

   (Ces deux valeurs sont aussi affichées dans l'appli, avec un bouton « Copier ».)
5. Dans Relance, touche **Se connecter à Google Tasks** et choisis ton compte.

Pas besoin de copier de clé ou d'identifiant dans l'appli : Google reconnaît l'appli grâce au package et à la SHA-1.

## Développement

- Kotlin, sans bibliothèque d'interface ; WorkManager pour l'arrière-plan, Play Services pour l'autorisation Google.
- `app/relance.keystore` est la clé de signature de l'appli, **versionnée exprès** : elle garde la même SHA-1
  à chaque compilation (nécessaire pour Google Tasks et pour installer les mises à jour par-dessus).
  Ne la change pas, sinon il faudra mettre à jour la SHA-1 dans Google Cloud et réinstaller l'appli.
- Tests : `./gradlew testDebugUnitTest` · APK : `./gradlew assembleRelease`
- Captures d'écran du README (rendues sur PC avec Robolectric, journée fictive) :
  `PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'` → `app/build/preview/`, à copier dans `docs/`.
  Si Maven Central refuse le téléchargement (erreur 429), ajouter
  `ROBOLECTRIC_REPO=https://maven-central.storage-download.googleapis.com/maven2`.
- L'APK est compilé et publié automatiquement par `.github/workflows/relance-android.yml`
  à chaque modification du dossier `relance/`.
