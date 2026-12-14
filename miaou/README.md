# Miaou

**Android** · traducteur humain → chat

Tu parles, ton téléphone miaule. Miaou écoute ta phrase, devine son **intention** (bonjour, faim,
câlin, colère, peur…) et la « traduit » avec les sons qu'un chat utiliserait dans cette situation,
d'après les études scientifiques sur la communication du chat : miaous qui montent ou qui descendent,
trille, ronronnement, grognement, feulement, claquètement… Un chat dessiné les « prononce » en même temps.

[Télécharger Miaou.apk](https://github.com/DisColow/mes-applis/releases?q=miaou&expanded=true)
(la plus récente est en haut, le fichier est dans « Assets »).

| Accueil | Pendant l'écoute | « J'ai faim » |
|---|---|---|
| ![Accueil](docs/accueil.png) | ![Écoute](docs/ecoute.png) | ![Faim](docs/traduction-faim.png) |

| « Arrête, dégage ! » | « Je t'aime » | Une question |
|---|---|---|
| ![Colère](docs/traduction-colere.png) | ![Affection](docs/traduction-amour.png) | ![Question](docs/traduction-question.png) |

## Ce que fait l'appli

### Traduire (premier onglet)

1. **Appuie sur le micro et parle** (ou écris ta phrase et touche « Miaou ! »).
   Ce que le téléphone entend s'affiche en direct sous le micro.
2. Miaou **joue la traduction** : le chat ouvre la bouche au rythme des miaous, plaque ses oreilles
   quand il grogne ou feule, ferme les yeux quand il ronronne ou fait un clignement lent.
   Des ondes de la couleur du son sortent de sa tête.
3. La traduction s'écrit aussi en toutes lettres, par exemple
   *miaaou ↗ miaaou ↗ rrr-iii… rrr-iii…* (↗ : la mélodie monte, ↘ : elle descend).
4. La carte **« Ce que ton chat comprend »** explique l'intention trouvée et comment un chat la
   ferait passer, puis liste **les sons utilisés** : touche un son pour l'écouter seul.
5. **Rejouer** rejoue la traduction ; **Envoyer** partage le son (fichier `miaou.wav`) et sa
   transcription par messagerie, mail…
6. **Voix** : *Chaton* (aigu et court), *Chat* ou *Gros matou* (grave et plus long). Le choix est retenu.
7. **Déjà dit** : les dernières phrases, à retraduire d'une touche.

![Suite de la traduction](docs/traduction-faim-suite.png)

### Les sons (deuxième onglet)

Le dictionnaire des sons du chat : pour chacun, l'onomatopée, **quand** le chat l'utilise et
**ce que disent les études**, avec un bouton pour l'écouter (le clignement lent se « voit » sur le chat).

| Les sons | Suite |
|---|---|
| ![Les sons](docs/les-sons.png) | ![Les sons, suite](docs/les-sons-suite.png) |

### Comment ça marche (troisième onglet)

Les étapes de la traduction, une mise au point honnête sur ce qu'une telle appli peut faire,
et la liste des études utilisées.

| Comment ça marche | Les études |
|---|---|
| ![Comment ça marche](docs/comment-ca-marche.png) | ![Les études](docs/les-etudes.png) |

Le thème sombre suit celui du téléphone :

![Thème sombre](docs/sombre.png)

## Comment Miaou traduit

Un chat ne comprend pas les mots : il réagit à l'intention, à l'émotion et à la **mélodie** de la voix.
Miaou ne fait donc pas du mot à mot, il traduit **ce que la phrase veut dire** :

| Intention (mots repérés, par exemple) | Ce que « dit » le chat | Pourquoi |
|---|---|---|
| **Bonjour** (bonjour, coucou, salut…) | trille *brrrp ↗* puis petit miaou qui monte | la trille est le son de salutation et de contact amical |
| **J'ai faim** (faim, manger, croquettes…) | miaous montants de plus en plus insistants, puis le ronron qui réclame | miaous montants dans le contexte « nourriture » (Schötz) ; ronronnement de sollicitation avec un cri caché (McComb, 2009) |
| **Je veux quelque chose** (ouvre, porte, sortir, s'il te plaît…) | miaous montants répétés, de plus en plus aigus | miaou de demande, la mélodie monte |
| **Je t'aime** (aime, câlin, mignon, merci…) | clignement lent, ronronnement, trille douce | le clignement lent est un signal positif entre chats et humains (Humphrey, 2020) |
| **On joue ?** (jouer, souris, oiseau, balle…) | claquètement *ek-ek-ek*, pépiements, trille | sons d'excitation de chasse |
| **Laisse-moi tranquille** (non, arrête, dégage…) | grognement puis feulement | sons d'avertissement et de menace, bouche ouverte |
| **J'ai peur / j'ai mal** (peur, mal, vétérinaire…) | longs miaulements qui descendent | les miaous descendent et s'allongent dans les situations stressantes (Schötz) |
| **Calme et sommeil** (dodo, nuit, fatigué…) | ronronnement lent, petit *mrrm* | |
| **Bavardage** (tout le reste) | des miaous au rythme de la phrase | le chat « répond » quand on lui parle |

Ensuite :

- **une longue phrase** donne plus de miaous, et **de longs mots** des miaous plus longs ;
- **une question** (« ? » ou « est-ce que… ») se termine par une mélodie qui monte ;
- **les points d'exclamation et les MAJUSCULES** font parler le chat plus fort ;
- **la même phrase donne toujours la même traduction** (les petites variations sont tirées au sort
  à partir de la phrase elle-même).

### Les sons sont calculés, pas enregistrés

Il n'y a aucun enregistrement de chat dans l'appli : chaque son est fabriqué à partir de la physique
de la voix (`Synthe.kt`), comme en phonétique :

- **miaou** : une voix faite d'harmoniques (vers 560 Hz pour un chat adulte), filtrée par la « bouche »
  du chat, qui s'ouvre puis se referme ; les voyelles glissent de *i* à *a* puis *ou*, et la mélodie
  fait un arc qui finit en montant ou en descendant ;
- **trille** : bouche fermée, le volume vibre environ 27 fois par seconde (le « rrr ») ;
- **ronronnement** : bouffées de bruit grave environ 25 fois par seconde, à l'expiration puis à
  l'inspiration ; celui qui réclame cache en plus un petit cri aigu ;
- **grognement** : voix très grave, instable et rauque ; **feulement** : souffle sans voix, au départ explosif ;
- **claquètement** : petits cris très rapides avec le « clic » des dents ; **pépiement** : cri court qui monte.

### Les études utilisées

- Schötz S. (2018). *The Secret Language of Cats*. HarperCollins.
- Schötz S., van de Weijer J., Eklund R. (2019). *Melody matters: an acoustic study of domestic cat meows
  in six contexts and four mental states*. PeerJ Preprints.
- Nicastro N. (2004). *Perceptual and acoustic evidence for species-level differences in meow vocalizations
  by domestic cats and African wild cats*. Journal of Comparative Psychology.
- McComb K., Taylor A. M., Wilson C., Charlton B. D. (2009). *The cry embedded within the purr*. Current Biology.
- Humphrey T., Proops L., Forman J., Spooner R., McComb K. (2020). *The role of cat eye narrowing movements
  in cat–human communication*. Scientific Reports.
- Ntalampiras S., Ludovico L. A., Presti G. et coll. (2019). *Automatic classification of cat vocalizations
  emitted in different contexts*. Animals.
- Bradshaw J., Cameron-Beaumont C. (2000). *The signalling repertoire of the domestic cat and its
  undomesticated relatives*. In *The Domestic Cat: The Biology of its Behaviour*. Cambridge University Press.
- Tavernier C., Ahmed S., Houpt K. A., Yeon S. C. (2020). *Feline vocal communication*. Journal of Veterinary Science.
- Peters G. (2002). *Purring and similar vocalizations in mammals*. Mammal Review.

## Installer

1. Sur le téléphone (Android 10 ou plus), ouvre la page des
   [releases de Miaou](https://github.com/DisColow/mes-applis/releases?q=miaou&expanded=true)
   et touche **Miaou.apk** dans « Assets ».
2. Ouvre le fichier téléchargé. La première fois, Android demande d'autoriser l'installation
   depuis le navigateur : accepte.
3. Au premier appui sur le micro, Miaou demande l'autorisation d'**utiliser le micro** : accepte.
   (Sans elle, tu peux quand même écrire tes phrases.)

Les mises à jour s'installent par-dessus l'ancienne version (même clé de signature) : la voix choisie
et les phrases récentes sont gardées.

## Limites

- **Ce n'est pas une vraie traduction** : il n'existe pas de dictionnaire mot à mot du langage chat.
  Miaou traduit l'intention de la phrase avec des sons de chat cohérents avec les études. Ton chat
  réagira peut-être (surtout à la trille et aux miaous qui montent)… ou pas du tout.
- L'intention est trouvée avec une liste de mots-clés en français : une phrase ironique ou une
  négation (« je n'ai pas faim ») peut être mal comprise.
- La reconnaissance vocale est celle du téléphone (souvent celle de Google) : sur certains
  téléphones, elle a besoin d'Internet. Miaou lui-même n'a pas besoin d'Internet et n'envoie rien.
- Le haut-parleur d'un téléphone rend mal les sons très graves : le ronronnement s'entend mieux
  avec un casque ou une enceinte.

## Pour le développement

Projet Gradle classique (Kotlin, sans bibliothèque externe), dans ce dossier :

| Fichier | Rôle |
|---|---|
| `Traducteur.kt` | phrase → intention → liste de notes (son, durée, mélodie, volume) |
| `Synthe.kt` | notes → son (PCM 16 bits, 22 050 Hz), export WAV |
| `Sons.kt` | le répertoire des sons du chat, leur sens et les sources |
| `ChatView.kt` | le chat dessiné et animé pendant la lecture |
| `MainActivity.kt` | écrans, reconnaissance vocale, lecture, partage |
| `Fichiers.kt` | donne le son à l'appli choisie pour le partage |

```sh
./gradlew testDebugUnitTest                 # tests (traduction et synthèse)
WAV=1 ./gradlew testDebugUnitTest           # + écrit des exemples de sons dans app/build/wav
PREVIEW=1 ./gradlew testDebugUnitTest --tests '*PreviewTest*'   # captures d'écran dans app/build/preview
./gradlew assembleRelease                   # APK signé avec app/miaou.keystore
```

Le workflow `.github/workflows/miaou-android.yml` lance les tests, compile l'APK, vérifie sa signature,
publie une release avec `Miaou.apk` à chaque modification du dossier `miaou/`, puis met à jour les
captures d'écran de `docs/`.
