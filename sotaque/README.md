# Sotaque

Appli Android pour apprendre le **portugais du Portugal**, avec un coach, Zé le coq de Barcelos, qui motive et explique comment bien apprendre, et pourquoi. (« Sotaque » veut dire « accent ».)

| La séance | Le coach | Une fiche méthode | Les progrès |
|---|---|---|---|
| ![Séance](docs/accueil.png) | ![Coach](docs/coach.png) | ![Fiche](docs/fiche.png) | ![Progrès](docs/progres.png) |

## Installer

1. Ouvre les [releases](https://github.com/DisColow/mes-applis/releases?q=sotaque&expanded=true) sur ton téléphone (Android 8 ou plus) et télécharge `Sotaque.apk`.
2. Ouvre le fichier et accepte l'installation depuis cette source.
3. Réponds aux questions de Zé : pourquoi le portugais, combien de temps par jour, à quel moment.
4. S'il manque la voix du Portugal, le téléphone la télécharge souvent seul en une ou deux minutes, avec une connexion. Sinon, l'appli te guide pour l'ajouter. Choisis « Portugais (Portugal) », pas « (Brésil) ».

| Premier lancement | S'il manque la voix |
|---|---|
| ![Bienvenue](docs/bienvenue0.png) | ![Voix absente](docs/voix_absente.png) |

## Au quotidien

Touche **Commencer** et suis les étapes. Avant chacune, Zé dit quoi faire et pourquoi. Tu peux t'arrêter après n'importe laquelle : une seule suffit pour que le jour compte.

| Étape | Ce qu'on fait |
|---|---|
| **Se rappeler** | Retrouver les phrases déjà vues avant qu'elles s'effacent, dans les deux sens. |
| **Du nouveau** | Découvrir quelques phrases, puis les retrouver aussitôt. |
| **L'oreille** | Entendre deux mots presque pareils (« avó » et « avô ») et choisir le bon. |
| **Le dialogue** | Écouter sans lire, puis en lisant, puis répondre à des questions. |
| **À voix haute** | Parler en même temps que la voix, s'enregistrer et comparer. |
| **Plus vite** | Redire des phrases connues, trois fois, de plus en plus vite. |

| Se rappeler | L'oreille | À voix haute | Le dialogue |
|---|---|---|---|
| ![Rappel](docs/etape_rappel.png) | ![Oreille](docs/etape_oreille.png) | ![Parler](docs/etape_parole.png) | ![Dialogue](docs/etape_histoire.png) |

- **Leçons** : 20 thèmes, 280 phrases, 20 dialogues. Si tu as des bases, marque une leçon comme connue.
- **Repères** : prononciation et grammaire en bref, et les mots qui changent entre le Portugal et le Brésil.
- **Coach** : que faire quand ça coince, la méthode, les idées reçues, où écouter du vrai portugais.
- **Rappel** : une notification par jour à l'heure choisie, seulement si tu n'as rien fait.

| Leçons | Brésil ou Portugal | Quand ça coince | Mode sombre |
|---|---|---|---|
| ![Leçons](docs/lecons.png) | ![Brésil](docs/bresil.png) | ![Souci](docs/popup.png) | ![Sombre](docs/accueil_sombre.png) |

![Le rappel du jour](docs/notification.png)

## La méthode et ses sources

L'appli s'appuie sur des études publiées par des chercheurs, surtout des synthèses qui en regroupent beaucoup. Chaque fiche dit à quel point les preuves sont solides, donne les liens et ce qu'il faut nuancer.

| Principe | Dans l'appli | Sources principales |
|---|---|---|
| Se tester plutôt que relire | Chercher avant de voir la réponse | Karpicke & Roediger 2008, Adesope et al. 2017 |
| Espacer | Révisions calculées pour chaque phrase (algorithme FSRS) | Kim & Webb 2022, Cepeda et al. 2008 |
| Équilibrer | Comprendre, parler, étudier, aller plus vite | Nation 2007 (avis d'expert) |
| Entraîner l'oreille | Mots proches, plusieurs voix, réponse immédiate | Uchihara et al. 2025, Zhang et al. 2021 |
| Écouter ce qu'on comprend presque | Dialogues faits des phrases de la leçon | Webb et al. 2023, van Zeeland & Schmitt 2012 |
| Parler tôt | Répéter avec la voix, s'enregistrer | Shintani et al. 2013, Lee et al. 2014 |
| Accrocher la séance à une habitude | « Après le café du matin… » | Gollwitzer & Sheeran 2006, Lally et al. 2009 |

La liste complète est dans l'appli : **Coach**, puis **Les études**. Aucune ressource conseillée n'est sponsorisée. Les liens d'intérêt des auteurs n'ont pas été vérifiés un par un.

| Idées reçues | Les études | Repères |
|---|---|---|
| ![Idées](docs/idees.png) | ![Études](docs/etudes.png) | ![Repères](docs/reperes.png) |

## Limites

- **Les phrases n'ont pas été relues par une personne portugaise.** Si l'une sonne faux, corrige-la dans `lecons.txt`.
- Les voix sont des voix de synthèse. Elles sont claires, mais moins variées que de vraies personnes.
- L'appli ne remplace pas les conversations. Zé te le rappellera.
- La vérification de ta prononciation dépend de la reconnaissance vocale du téléphone. Sans elle, tu compares à l'oreille.

## Données

L'appli n'a pas accès à internet. Tes progrès restent dans le téléphone, et dans sa sauvegarde Google si tu l'as activée. La reconnaissance vocale et les voix appartiennent au téléphone, qui peut, lui, utiliser le réseau.

![Réglages](docs/reglages.png)

## Modifier et compiler

```sh
./gradlew testDebugUnitTest assembleRelease
```

Le contenu est dans `app/src/main/assets/`, en texte simple : `lecons.txt`, `sons.txt`, `repere.txt` et `bresil.txt`. Le format est rappelé en tête de fichier. Les fiches et les messages de Zé sont dans `coeur/Methode.kt` et `coeur/Ze.kt`.

Les tests produisent les captures dans `app/build/captures/`. À chaque envoi, GitHub Actions teste, compile, ouvre l'appli dans deux émulateurs (`essais/emulateur.sh`), puis publie la release.
