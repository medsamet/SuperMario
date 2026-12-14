# Pixel Plunge (dépôt SuperMario)

[![Android CI](https://github.com/medsamet/SuperMario/actions/workflows/android-ci.yml/badge.svg)](https://github.com/medsamet/SuperMario/actions/workflows/android-ci.yml)

Jeu de plateforme rétro 16 bits pour Android, 100 % hors-ligne.
5 mondes × 3 niveaux, power-ups, ennemis, étoiles et records locaux.

- **Version :** 1.3.0 (versionCode 4) — voir [CHANGELOG.md](CHANGELOG.md)
- **Manuel utilisateur :** [docs/manuel-utilisateur.html](docs/manuel-utilisateur.html)

## Fonctionnalités

- 15 niveaux : Sunny Meadows, Twilight Caverns, Ember Fortress, Frozen Peaks, Sky Kingdom.
- Super champignon, fleur de feu, boules de feu, lave, drapeau de fin.
- Note de 1 à 3 étoiles par niveau selon le score.
- Jeu en paysage, caméra centrée sur Mario.
- Commandes à un doigt : glisser à gauche/droite pour avancer, vers le haut pour sauter.
- Progression, records et réglage du son sauvegardés sur l'appareil (Jetpack DataStore).
- Aucune connexion, aucun compte, aucune permission réseau.

## Stack technique

| Élément | Choix |
|---|---|
| Langage | Kotlin 2.4 |
| UI | Jetpack Compose (Material 3), Navigation Compose |
| Architecture | MVVM : `CampaignViewModel` + `LocalProgressRepository` |
| Persistance | DataStore Preferences |
| Moteur | Maison (`game/GameEngine.kt`), pas fixe 60 Hz |
| Audio | Synthèse chiptune temps réel (`AudioTrack`) |
| Build | AGP 9.1, Gradle 9.3, JDK 21 |
| SDK | minSdk 24, targetSdk 36 |

## Structure

```
app/src/main/java/com/example/
├── MainActivity.kt            Entrée + navigation (carte, records, jeu)
├── audio/RetroAudioEngine.kt  Effets sonores synthétisés
├── data/
│   ├── ProgressModels.kt      UserProgress, StageRecord, UiState
│   ├── ProgressRules.kt       Règles pures (records, déblocage, totaux)
│   └── LocalProgressRepository.kt  Persistance DataStore
├── game/                      Moteur, physique (PlayerPhysics), caméra, niveaux, sprites
└── ui/                        Écrans Compose, geste tactile (SwipeGestureTracker), thème
```

## Compiler

### Via GitHub Actions (recommandé)

Chaque push sur `main` lance `.github/workflows/android-ci.yml` :

1. compile l'APK debug ;
2. le publie en artefact `pixel-plunge-debug-<n>` (30 jours) ;
3. exécute les tests unitaires (rapports en artefact), dont `LevelSolvabilityTest`
   qui vérifie que chaque niveau peut être terminé avec la physique réelle du jeu.

Récupération : onglet **Actions** → dernière exécution → **Artifacts**.

### En local

```bash
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US"   # une seule fois
./gradlew assembleDebug          # APK : app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # tests unitaires
```

## Documentation du code

Le code est commenté au format Doxygen. Générer la documentation HTML :

```bash
doxygen Doxyfile   # sortie : docs/api/html/index.html
```

## Données stockées

Fichier DataStore `pixel_plunge_progress` (stockage privé de l'application) :
niveau débloqué, préférence son, meilleur score / pièces / étoiles par niveau.
Désinstaller l'application ou vider ses données remet la progression à zéro.

## Licence

À définir.
