# Je veux

**Un petit « je veux » par jour, pour desserrer les « il faut ».**

Je veux est une appli Android pour celles et ceux qui vivent sous un tas de « il faut », « je dois »,
« je devrais ». Chaque jour, elle propose **un petit défi** (une première fois, une envie suivie sur
le moment, un truc fait imparfaitement exprès, un pas vers les autres, un plaisir pris sans le
mériter) et des outils pour **attraper ses « il faut » au vol, les démonter et les réécrire**.

Elle ne suppose jamais ce que tu veux : les défis sont ouverts (« un plat que tu n'as jamais goûté »,
pas « mange des sushis »), et ce sont tes envies à toi qu'on découpe en marches.

<img src="docs/logo.png" width="96" alt="Logo de Je veux">

| Accueil | Le défi du jour | Attraper un « il faut » |
|---|---|---|
| <img src="docs/accueil.png" width="260"> | <img src="docs/defi.png" width="260"> | <img src="docs/capture.png" width="260"> |

**Télécharger :** [JeVeux.apk, dans les releases](https://github.com/DisColow/mes-applis/releases?q=jeveux&expanded=true)
(la plus récente est en haut, le fichier est dans « Assets »). Android 8 minimum.

---

## Ce qui compte avant tout

- **Rien ne sort du téléphone.** Pas de compte, pas d'accès à internet (la permission est retirée),
  pas de pistage, pas de publicité. Les données sont dans une base **chiffrée (SQLCipher)** dont la
  clé est protégée par le téléphone (Android Keystore). La sauvegarde Android est désactivée.
- **Verrouillage** par empreinte (ou visage), avec un **code de secours** de 4 à 8 chiffres.
  L'appli se reverrouille après 30 secondes en arrière-plan.
- **Jamais culpabilisant.** « Pas aujourd'hui » est un bouton comme un autre, pas un échec.
  Pas de série à ne pas casser, pas de score, pas de niveau à atteindre.
- **Deux tons**, au choix et modifiables à tout moment :
  **Doux** (des propositions, jamais d'ordres) ou **Coach** (on te bouscule un peu, avec le sourire).
- **Deux modes** : **Express** (le défi et un bilan d'une ligne le soir) ou **Approfondi**
  (en plus : la fiche de la semaine, le journal de la peur, le démontage des « il faut »).
- **« Besoin d'en parler ? »** est accessible depuis **chaque écran** (icône en haut à droite),
  même depuis l'écran de verrouillage.

| Bienvenue et réglages de départ | Verrouillage | Réglages |
|---|---|---|
| <img src="docs/bienvenue.png" width="260"> | <img src="docs/verrou.png" width="260"> | <img src="docs/reglages.png" width="260"> |

## Les fonctions, une par une

### Le défi du jour

Chaque matin, un défi tiré d'une banque de **165 défis**, chacun avec un **niveau de 1 à 5**,
une **catégorie** et **deux formulations** (douce et coach) :

| Catégorie | Exemple (version douce) |
|---|---|
| Première fois | Prends un chemin différent pour un trajet que tu fais souvent, même juste une rue. |
| Envie spontanée | Là, maintenant : qu'est-ce qui te ferait envie en 2 minutes ? Fais-le. |
| Droit d'être imparfait | Envoie un message sans le relire trois fois. |
| Oser vers les autres | Dis bonjour en premier à quelqu'un que tu croises souvent sans lui parler. |
| Plaisir | Mets-toi au soleil ou à la fenêtre 5 minutes, juste pour la sensation. |

- **Je le fais** : l'appli demande (en mode approfondi) ta **peur prévue, de 0 à 10**.
  **C'est fait** : la **peur réelle**, et un mot sur ce que tu ressens. Petite pluie de confettis.
- **Un autre** : un nouveau tirage, sans pénalité.
- **Pas aujourd'hui** : on le **garde pour demain**, ou on passe à **autre chose demain**.
- Le niveau s'adapte tout seul : plus tu fais de défis, plus il en propose d'un cran au-dessus,
  et il redescend si tu en passes plusieurs. Un défi ne revient pas avant 45 jours.

### Attraper un « il faut » (le bouton « Il faut… »)

Le bouton violet « Il faut… » est en bas de chaque écran (et sur le widget). On tape la phrase
telle qu'elle est venue, en deux secondes, sans réfléchir. On la démontera plus tard.

**Le démontage**, en 3 questions puis une réécriture :

1. **Qui a dit ça ?** Moi, ma famille, le regard des autres, la société, je ne sais pas.
2. **Que se passe-t-il vraiment si je ne le fais pas ?**
3. **Qu'est-ce que je veux, moi ?**

L'appli propose ensuite des réécritures : « Je veux… », « Je choisis de… », « Rien ne m'oblige à… »,
ou pour un « il ne faut pas » : « J'ai le droit de…, et je choisis si je le fais ». On garde celle
qui sonne juste, ou on écrit la sienne.

| Mes « il faut » | Le démontage |
|---|---|
| <img src="docs/il-faut.png" width="260"> | <img src="docs/demontage.png" width="260"> |

### Premières fois

Un compteur de **premières fois** (lieu, activité, plat, trajet, autre), et une **banque d'idées**
(57 idées ouvertes, du « un rayon du supermarché où tu ne vas jamais » au « un sport que tu n'as
jamais essayé ») quand l'inspiration manque. Un défi « Première fois » réussi s'ajoute tout seul.

### Le bilan du soir et le journal

Le soir, une seule question : **« Qu'as-tu osé aujourd'hui ? »**. Une ligne suffit ; « rien » est
une réponse honnête. Le **journal** (optionnel) reprend jour par jour le défi, la peur prévue et la
peur réelle : on voit, noir sur blanc, que la peur d'avant est presque toujours plus grosse que celle
du moment.

| Premières fois | Bilan du soir | Journal |
|---|---|---|
| <img src="docs/premieres-fois.png" width="260"> | <img src="docs/bilan.png" width="260"> | <img src="docs/journal.png" width="260"> |

### Le programme de 8 semaines

Un thème par semaine, avec une **fiche courte** (trois phrases et un geste concret) qui s'affiche
le premier jour de la semaine. Les défis du jour suivent le thème.

| Semaine | Thème | Le but |
|---|---|---|
| 1 | Observer | Capter un maximum de « il faut » et voir d'où ils viennent. |
| 2 | Petites permissions | S'autoriser des choses banales : être fatigué, prendre son temps, faire un truc juste par envie. |
| 3 | Premières fois | Casser la routine : au moins 3 nouveautés cette semaine. |
| 4 | Encore une première fois | Toujours 3 nouveautés, un cran plus loin. |
| 5 | Oser vers les autres | Demander, donner son avis, engager une conversation. |
| 6 | Dire non, dire oui | Dire non sans se justifier, demander ce qu'on veut. |
| 7 | La grande envie | Choisir une envie qui fait peur et la découper en marches. |
| 8 | La première marche | Franchir la première marche. |

Ensuite, **mode libre** : tous les thèmes, au niveau où tu en es. On peut recommencer le
programme ou passer en mode libre à tout moment dans les réglages.

| Le programme | La fiche de la semaine |
|---|---|
| <img src="docs/programme.png" width="260"> | <img src="docs/fiche.png" width="260"> |

### Grandes envies, en marches

Une envie qui fait un peu peur (privée : personne ne la voit), découpée en **5 à 10 marches**
de la plus facile à la plus dure. On les réordonne, on les coche ; l'appli met en avant
**la prochaine marche**, et un petit escalier montre où on en est.

### Cartes « J'ai le droit »

Un paquet de **50 cartes** à tirer (« J'ai le droit de changer d'avis. », « J'ai le droit de ne pas savoir. »…), à lire à voix haute. On peut écrire les siennes : elles rejoignent le paquet.

### Ma carte des libertés

Un point de couleur par liberté prise : défis faits, premières fois, « il faut » démontés, marches
franchies. D'où viennent ses « il faut », ce qu'on a osé par catégorie, et la moyenne
**peur prévue / peur vécue**. Pas de score : juste ce qui a eu lieu.

| Grandes envies | Les marches | J'ai le droit | Carte des libertés |
|---|---|---|---|
| <img src="docs/envies.png" width="200"> | <img src="docs/marches.png" width="200"> | <img src="docs/j-ai-le-droit.png" width="200"> | <img src="docs/carte-des-libertes.png" width="200"> |

### « Besoin d'en parler ? »

L'appli n'est pas un soin. Cet écran rappelle, sans dramatiser, vers qui se tourner :
le **3114** (prévention du suicide, 24 h/24, gratuit), le **15** et le **112**, un médecin ou un psy
(avec le dispositif *Mon soutien psy*), **SOS Amitié** (09 72 39 40 50). Un appui sur un numéro
ouvre le composeur, sans appeler tout seul.

<img src="docs/besoin-d-en-parler.png" width="260">

### Notifications

- **Le matin** (8 h par défaut) : le défi du jour.
- **Le soir** (20 h 30 par défaut) : « Qu'as-tu osé aujourd'hui ? ».
- **Une relance douce** si l'appli n'a pas été ouverte depuis 3 jours (une seule, pas de harcèlement).

Heures réglables ; matin, soir et relance se désactivent séparément (dans l'appli ou dans les
réglages Android, ce sont trois canaux distincts). Sur l'écran verrouillé, le texte est masqué
(« Un petit mot t'attend dans l'appli »).

### Widget

Sur l'écran d'accueil : **le défi du jour** et un bouton **« Il faut… »** qui ouvre directement la
saisie. Il se met à jour quand on accepte, fait ou change le défi.

| Notifications | Widget |
|---|---|
| <img src="docs/notifications.png" width="300"> | <img src="docs/widget.png" width="300"> |

### Sauvegarde chiffrée

Dans les réglages, **à la demande uniquement** : un fichier `.jvx` chiffré (AES-256-GCM, clé tirée
d'un mot de passe par PBKDF2) que l'on range où l'on veut. Sans le mot de passe, il est illisible.
La restauration remplace tout le contenu de l'appli (le verrou et le code actuels sont gardés).
Pratique pour changer de téléphone.

---

## Pour les curieux : comment c'est fait

- **Kotlin, Jetpack Compose, Material 3**, thème clair et coloré maison (corail, soleil, turquoise,
  violet), police Nunito. Architecture **MVVM** (ViewModels + `Repo`), navigation Compose.
- **Room + SQLCipher** pour la base chiffrée, **DataStore** pour les réglages,
  **BiometricPrompt** pour l'empreinte, **WorkManager** pour les notifications,
  **Glance** pour le widget.
- Les contenus sont dans `app/src/main/assets/` : `defis.json` (165 défis),
  `premieres_fois.json` (57 idées), `droits.json` (50 cartes).
- **Tests** (`app/src/test`) : réécriture des « il faut », contenu des banques (nombre, variété,
  aucune phrase culpabilisante ni « new age »), tirage du défi, programme, sauvegarde chiffrée.
  Les tests d'interface (Robolectric, dossier `robo/`) parcourent l'appli de bout en bout ;
  ils tournent avec `ROBO=1 ./gradlew testDebugUnitTest`.
- **Captures d'écran** de ce README : `PREVIEW=1 ROBO=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'`,
  puis les images sont dans `app/build/preview/`.
- **Release** : le workflow `.github/workflows/jeveux-android.yml` teste, compile et publie
  `JeVeux.apk` à chaque changement du dossier `jeveux/`. L'APK est signé avec la clé fixe
  `app/jeveux.keystore`, pour que chaque mise à jour s'installe par-dessus la précédente.

## Versions

- **2.0** : grandes envies en marches, cartes « J'ai le droit », carte des libertés, widget,
  sauvegarde chiffrée.
- **1.0** : défi du jour (165 défis), capteur et démontage des « il faut », premières fois,
  notifications matin et soir, bilan et journal de la peur, programme de 8 semaines,
  « Besoin d'en parler ? », verrouillage par empreinte.
