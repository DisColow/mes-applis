# Relance — Règles de confidentialité

*Dernière mise à jour : 14 décembre 2026*

Relance est une appli Android personnelle, sans serveur, sans publicité et sans statistiques d'usage.

## Données utilisées

- **Agenda du téléphone** (autorisations « lire » et « modifier l'agenda ») : Relance lit les événements
  pour savoir lesquels viennent de se terminer et si un événement est en cours. Quand on répond « C'est fait »,
  elle ajoute la coche ✅ au titre de l'événement. Quand on demande de « caler un créneau » pour une tâche,
  elle crée un événement dans un agenda de l'utilisateur (et le supprime si on annule ce créneau).
  Rien d'autre n'est modifié.
- **Google Tasks** (autorisation `https://www.googleapis.com/auth/tasks`) : Relance lit les tâches non
  terminées pour envoyer des rappels, et, à la demande de l'utilisateur, termine une tâche, change son
  échéance, crée une tâche (après un événement « pas fait », ou la suite tapée après « C'est fait ») ou abandonne une tâche (elle est alors
  terminée, avec la mention « Abandonnée » dans ses notes). Elle lit aussi les tâches terminées du jour
  pour le bilan du soir.
- **Réglages, historique des réponses et priorités du jour** : enregistrés uniquement sur le téléphone.
- **Lecture à voix haute** (optionnelle) : le point du matin est lu par la synthèse vocale du téléphone.

## Ce que Relance ne fait pas

- Aucune donnée n'est envoyée ailleurs qu'aux services Google de l'utilisateur (Google Agenda via le
  téléphone, l'API Google Tasks). Il n'y a aucun serveur Relance.
- Aucune donnée n'est vendue, partagée, ni utilisée à des fins publicitaires ou pour entraîner des modèles.

L'utilisation et le transfert des informations reçues des API Google respectent les
[règles relatives aux données utilisateur des services d'API Google](https://developers.google.com/terms/api-services-user-data-policy),
y compris les exigences d'utilisation limitée (*Limited Use*).

## Supprimer ses données

- Désinstaller l'appli efface ses réglages et son historique.
- L'accès à Google Tasks se retire à tout moment sur <https://myaccount.google.com/permissions>.

## Contact

Via les *issues* du dépôt : <https://github.com/DisColow/mes-applis/issues>
