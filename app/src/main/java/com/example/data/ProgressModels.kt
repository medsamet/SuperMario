/**
 * @file ProgressModels.kt
 * @brief Modèles de données de la progression locale du joueur.
 *
 * Ces modèles remplacent les anciens documents Firestore (v1.0.0).
 * Ils sont purement locaux et ne dépendent d'aucun SDK réseau.
 */
package com.example.data

import com.example.game.LevelCatalog

/** @brief Nombre de mondes de la campagne. */
const val WORLD_COUNT = LevelCatalog.WORLD_COUNT

/** @brief Nombre de niveaux par monde. */
const val STAGES_PER_WORLD = LevelCatalog.STAGES_PER_WORLD

/** @brief Nombre maximal d'étoiles (3 par niveau). */
const val MAX_TOTAL_STARS = WORLD_COUNT * STAGES_PER_WORLD * 3

/**
 * @brief État générique d'un flux de données exposé à l'UI.
 * @tparam T Type de la donnée chargée.
 */
sealed interface UiState<out T> {
    /** @brief Chargement en cours. */
    data object Loading : UiState<Nothing>

    /**
     * @brief Donnée disponible.
     * @param data Donnée chargée.
     */
    data class Success<T>(val data: T) : UiState<T>

    /**
     * @brief Erreur de lecture.
     * @param message Message lisible par l'utilisateur.
     */
    data class Error(val message: String) : UiState<Nothing>
}

/**
 * @brief Meilleur résultat obtenu sur un niveau.
 *
 * @param stageId   Identifiant du niveau au format « M-N » (ex. « 1-1 »).
 * @param bestScore Meilleur score obtenu.
 * @param bestCoins Plus grand nombre de pièces ramassées.
 * @param stars     Meilleure note obtenue (1 à 3 étoiles).
 */
data class StageRecord(
    val stageId: String,
    val bestScore: Long = 0L,
    val bestCoins: Long = 0L,
    val stars: Int = 0
)

/**
 * @brief Progression globale du joueur, calculée à partir des records.
 *
 * @param totalScore    Somme des meilleurs scores de chaque niveau.
 * @param totalCoins    Somme des meilleurs nombres de pièces.
 * @param totalStars    Somme des étoiles (0 à ::MAX_TOTAL_STARS).
 * @param unlockedWorld Monde le plus avancé débloqué (1 à ::WORLD_COUNT).
 * @param unlockedStage Niveau débloqué dans ce monde (1 à ::STAGES_PER_WORLD).
 * @param soundEnabled  Effets sonores activés.
 */
data class UserProgress(
    val totalScore: Long = 0L,
    val totalCoins: Long = 0L,
    val totalStars: Int = 0,
    val unlockedWorld: Int = 1,
    val unlockedStage: Int = 1,
    val soundEnabled: Boolean = true
)
