# CampusRide (Android Java)

Application mobile Android (Java + XML + Material 3) de covoiturage universitaire en Tunisie.

## Fonctionnalités principales
- **Connexion Google & profil étudiant** : authentification Firebase Auth avec vérification du domaine universitaire (`.rnu.tn`, `.edu`, `.edu.tn`, `utm.tn`, `ucar.tn`, `iset`), création/édition du profil dans Firestore (`/users_public`, `/users_private`).
- **Recherche & publication de trajets** : filtres multi-critères (départ, arrivée, date, places min, prix max), sélecteur de campus tunisiens et Places SDK (New), trajets hebdomadaires récurrents (`Lun`–`Dim`).
- **Cartographie & itinéraires** : aperçu Google Maps (`SupportMapFragment`) et calcul d'itinéraire / distance / durée via Routes API (`computeRoutes`).
- **Réservations, coordination & avis** : gestion des demandes conducteur, annulation atomique passager avec restauration des places, messagerie temps réel et numéro de téléphone révélé après acceptation, notation 1–5 étoiles.
- **Assistant IA CampusRide** : conseiller intégré via Gemini (`gemini-4-hydrogen`) avec contexte temps réel des trajets ouverts et application directe de filtres de recherche.
- **Notifications & modération** : centre de notifications temps réel et console administrateur (suspension d'utilisateurs et annulation de trajets).

## Configuration requise
1. Ajoutez votre fichier `app/google-services.json` depuis la console Firebase (package `fm.mrc.campusride`) pour activer la connexion Google OAuth sur Android.
2. Renseignez `.env` à partir de `.env.example` (`MAPS_API_KEY`, `GEMINI_API_KEY`).
