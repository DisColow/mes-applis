# Néant

Appli Android (13 ou plus) qui envoie le son du téléphone **dans le néant** : plus rien ne sort du
haut-parleur ni du casque, mais **l'enregistreur d'écran continue de capter le son**.
Pensée pour le POCO F7 (HyperOS), sans root.

| Son normal | Son avalé | Aide |
|---|---|---|
| ![Accueil](docs/accueil.png) | ![Actif](docs/actif.png) | ![Aide](docs/aide.png) |

| Préparer Shizuku | En cas de problème |
|---|---|
| ![Shizuku](docs/shizuku.png) | ![Popup](docs/erreur.png) |

## Installer

1. Ouvre la [dernière release](https://github.com/DisColow/mes-applis/releases?q=neant&expanded=true) sur le
   téléphone et installe **Neant.apk**.
2. Ouvre Néant, touche le cercle, accepte la notification.
3. Facultatif : modifie les réglages rapides (volet du haut) et ajoute le bouton **Néant**.

## Les deux modes

| | Simple | Néant |
|---|---|---|
| Ce qu'il fait | rend muet le volume « Média » | envoie le son dans une sortie vide |
| À installer | rien | [Shizuku](https://shizuku.rikka.app/), gratuit |
| Volume vu par les applis | coupé | inchangé |

**Commence par le mode Simple.** Android copie le son vers l'enregistreur avant d'appliquer le volume, donc
la vidéo garde le son. Si la vidéo est muette quand même (l'enregistreur du constructeur ou l'appli
filmée peut réagir au volume coupé), passe au mode Néant.

Dans les deux modes, les **alarmes, la sonnerie, les notifications et les appels s'entendent toujours**.

## Préparer Shizuku (mode Néant)

1. Installe Shizuku depuis le Play Store.
2. *Paramètres › À propos du téléphone* : touche 7 fois « Version OS ».
3. *Paramètres › Paramètres supplémentaires › Options pour les développeurs* : active « Débogage USB »,
   « Débogage USB (paramètres de sécurité) » et « Débogage sans fil ».
4. Dans Shizuku, « Démarrer via le débogage sans fil » : fais l'association, puis « Démarrer ».
5. Dans Néant, *Préparer Shizuku › Autoriser*.

Le nom exact des menus peut changer d'une version de HyperOS à l'autre. Shizuku est à redémarrer après
chaque redémarrage du téléphone.

## Enregistrer

1. Active Néant.
2. Dans les réglages de l'enregistreur d'écran, choisis le **son du système** comme source, pas le micro.
3. Enregistre. Pour vérifier, l'écran *Enregistrer avec le son* joue une petite mélodie d'essai.

Pendant ce temps, une notification reste affichée, avec un bouton **Rétablir le son**.

![Notification](docs/notification.png)

## Limites

- Certaines applis (musique, films protégés) interdisent l'enregistrement de leur son : il manque alors
  dans la vidéo, avec ou sans Néant.
- En mode Simple, monter le volume est sans effet tant que Néant est actif : l'appli recoupe aussitôt.
- En mode Néant, si une appli jouait déjà et s'entend encore, mets-la en pause puis relance-la.
- Si l'appli est arrêtée de force, le mode Néant rend le son tout seul. En mode Simple, le volume reste
  coupé : rouvre Néant ou monte le volume.
- Éteins Néant quand tu n'en as plus besoin : le mode Néant garde une capture ouverte, qui use un peu la batterie.
- Le son capté n'est ni gardé ni envoyé : il est lu puis oublié. L'appli n'a pas accès à Internet.

## Développement

```
cd neant
./gradlew testDebugUnitTest assembleRelease
```

- `son/Politique.kt` : la redirection (classes cachées `AudioPolicy`, comme scrcpy). Elle tourne dans un
  processus lancé par Shizuku (`ServiceVide`) ; si ce processus meurt, Android la retire.
- `son/VolumeCoupe.kt` : le mode Simple.
- Les tests affichent chaque écran et l'enregistrent dans `app/build/apercus/`.
- `essais/emulateur.sh` : lancé par GitHub Actions sur Android 15 et 16. Il joue un son, mesure ce que reçoit
  un enregistreur dans les deux modes (`Banc.kt`), puis essaie l'appli avec le vrai Shizuku. La release
  n'est publiée que si tout passe.
