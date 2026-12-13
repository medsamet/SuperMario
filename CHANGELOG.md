# Changelog

Toutes les modifications notables de ce projet sont consignées dans ce fichier.
Format : [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) — versionnage : [SemVer](https://semver.org/lang/fr/).

## [1.2.0] - 2026-12-13

### Modifié
- Caméra : Mario est centré horizontalement quelle que soit la largeur de l'écran
  (bornée aux bords du niveau). Auparavant la vue supposait 18 tuiles et Mario
  se retrouvait collé au bord droit.
- Écran de jeu forcé en paysage (la carte du monde et les Records restent libres).
- Commandes : les boutons gauche, droite et saut sont remplacés par un geste à un doigt,
  n'importe où sur l'écran — glisser à gauche/droite pour avancer, glisser vers le haut
  pour sauter (doigt maintenu = saut plus haut).
- Bouton boule de feu affiché uniquement avec la fleur de feu.
- CI : actions GitHub mises à jour (checkout v7, setup-java v6, setup-gradle v6,
  upload-artifact v7) pour quitter Node 20, déprécié.
- Version 1.2.0 (versionCode 3).

### Ajouté
- `CameraMath` et `SwipeGestureTracker` (logique pure) + tests `ControlsAndCameraTest`.

## [1.1.0] - 2026-12-13

### Supprimé (rupture de compatibilité)
- Firebase (Auth + Firestore), connexion Google, écran de connexion et bouton de déconnexion.
- Classement mondial en ligne.
- Dépendances Coil, Credential Manager, Google ID et plugin google-services.
- Permissions `INTERNET` et `ACCESS_NETWORK_STATE`.
- Fichiers Firebase : `firebase.json`, `firebase-blueprint.json`, `firestore.rules`,
  `firestore.test.js`, `firebase_applet_config.xml`.

### Ajouté
- Sauvegarde locale de la progression avec Jetpack DataStore (`LocalProgressRepository`).
- Règles de progression pures et testées (`ProgressRules`, `ProgressRulesTest`).
- Écran « Records » : totaux et meilleurs score / pièces / étoiles par niveau.
- CI GitHub Actions (`.github/workflows/android-ci.yml`) : APK debug en artefact
  à chaque push sur `main`, puis tests unitaires avec rapports en artefact (JDK 21,
  requis par Robolectric pour le SDK 36).
- Documentation : README, manuel utilisateur HTML (`docs/manuel-utilisateur.html`),
  commentaires Doxygen et `Doxyfile`.

### Modifié
- L'application s'ouvre directement sur la carte du monde, sans compte.
- Bouton « RANKS » renommé « RECORDS ».
- Version 1.1.0 (versionCode 2).

### Corrigé
- `ExampleRobolectricTest` : nom d'application attendu (« Pixel Plunge »).

### Migration
- La progression de la v1.0.0, stockée dans Firestore, n'est pas reprise.

## [1.0.0] - 2026-12-12

### Ajouté
- Version initiale générée avec Google AI Studio (« Pixel Plunge ») : 3 mondes × 3 niveaux,
  authentification Google, progression et classement Firestore.
