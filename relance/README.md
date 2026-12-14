# Relance

Appli Android qui :

1. **À la fin de chaque événement de ton agenda**, t'envoie une notification
   « *Réunion X ?* — As-tu fait ce que tu avais à faire ? » avec la description de l'événement et trois boutons :
   - **C'est fait**
   - **Pas fait → tâche** : crée une tâche Google Tasks pour aujourd'hui (titre de l'événement + description),
     qui sera relancée comme les autres ;
   - **Dans 1 h** : la question revient une heure plus tard.
2. **Aux heures que tu choisis** (par défaut 9h et 18h), te relance sur **toutes** tes tâches Google Tasks,
   **une notification par tâche**, chacune avec les boutons *C'est fait*, *Demain*, *Dans 1 semaine* :
   en retard ⚠️, du jour 📌, à venir ou plus tard 📅, et sans date 💭 (réglable).
   Les notifications s'affichent en haut de l'écran et la relance sonne une fois.
   *(Au-delà de 40 tâches, limite d'Android, les tâches datées passent en premier et les tâches sans date
   tournent d'une relance à l'autre.)*
3. **Il insiste** : entre deux relances, **toutes les 2 heures** (réglable, 0 = jamais), il refait sonner
   les tâches **en retard** ou **du jour**, et repose les questions **sans réponse** des 3 derniers jours,
   tant que ce n'est pas traité (*C'est fait*, *Demain*…). Une notification balayée revient donc à la
   prochaine insistance.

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

## L'appli

Deux onglets, aux couleurs de l'aube comme le point du matin.

<p>
<img src="docs/accueil.png" width="260" alt="Onglet Aujourd'hui : en-tête, résumé, bilans en attente, agenda">
<img src="docs/accueil-bas.png" width="260" alt="Onglet Aujourd'hui : tâches et derniers bilans">
<img src="docs/reglages.png" width="260" alt="Onglet Réglages">
</p>

**Aujourd'hui** : tout ce qui compte maintenant, en un coup d'œil.
- En-tête « Bonjour / Bon après-midi / Bonsoir » avec la date et l'état du moment
  (« Je peux te notifier » ou « En pause : réunion en cours », et le nombre de questions en attente).
- Trois tuiles : tâches **en retard**, tâches **du jour**, **rendez-vous** du jour. Toucher une tuile
  filtre la liste des tâches.
- **Bien démarrer** (seulement s'il manque quelque chose) : les autorisations, la connexion Google Tasks,
  les réveils précis, la batterie et l'ouverture automatique du point du matin, avec une barre de progression
  et un bouton pour chaque étape.
- **À faire le point** : les événements terminés sans réponse, avec *C'est fait* et *Pas fait → tâche*.
- **Point du matin** : un bandeau pour le (re)voir à tout moment.
- **Ton agenda** : la journée en frise ; ce qui est passé s'estompe, ce qui est en cours ressort.
- **Mes tâches** : filtres (Tout, En retard, Aujourd'hui, À venir, Sans date) ; une case ronde à toucher
  pour terminer une tâche (elle se coche puis disparaît), et le menu « ⋮ » pour la repousser à demain ou
  à dans une semaine. La dernière liste connue s'affiche tout de suite, puis se met à jour en ligne.
- **Derniers bilans** : tes réponses récentes et le score de la semaine.

**Réglages**, regroupés par thème, avec des interrupteurs, une horloge pour choisir les heures et des
boutons − / + pour les nombres : Google Tasks (compte, listes à rappeler), relances des tâches (heures,
insistance, tâches sans date, horizon « à venir »), après les événements (question, création de tâche,
agendas surveillés), quand me déranger (début et fin de journée, attendre un agenda libre), point du matin,
et fiabilité (réveils précis, batterie, dernière vérification et prochain réveil).

## Le point du matin

Le matin, **la première fois que tu déverrouilles ton téléphone** (entre 5h et 12h par défaut), toute ta
journée s'affiche **en plein écran** : tes rendez-vous du jour, les bilans en attente, et **toutes** tes tâches
(en retard, aujourd'hui, cette semaine, plus tard, sans date).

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
*« Point du matin prêt »* indique que l'appli attend ton déverrouillage (Android l'exige pour pouvoir le détecter).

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
  les agendas dans l'appli.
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
