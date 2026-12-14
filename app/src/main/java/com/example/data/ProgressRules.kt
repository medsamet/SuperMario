/**
 * @file ProgressRules.kt
 * @brief Règles métier pures de la progression (sans Android, testables en JVM).
 */
package com.example.data

import com.example.game.LevelCatalog
import com.example.game.StageClearResult
import kotlin.math.max

/**
 * @brief Règles de calcul des records et du déblocage des niveaux.
 */
object ProgressRules {

    /** @brief Score maximal accepté pour un niveau. */
    const val MAX_STAGE_SCORE = 10_000_000L

    /** @brief Nombre maximal de pièces accepté pour un niveau. */
    const val MAX_STAGE_COINS = 9_999L

    /** @brief Format valide d'un identifiant de niveau. */
    private val STAGE_ID_REGEX = Regex("^[1-$WORLD_COUNT]-[1-$STAGES_PER_WORLD]$")

    /**
     * @brief Convertit (monde, niveau) en rang linéaire 1..9.
     * @param world Numéro du monde (1..::WORLD_COUNT).
     * @param stage Numéro du niveau (1..::STAGES_PER_WORLD).
     * @return Rang linéaire du niveau dans la campagne.
     */
    fun linearIndex(world: Int, stage: Int): Int = (world - 1) * STAGES_PER_WORLD + stage

    /**
     * @brief Indique si un identifiant de niveau est valide.
     * @param stageId Identifiant à vérifier (ex. « 2-3 »).
     * @return true si l'identifiant respecte le format « monde-niveau » (ex. « 5-3 »).
     */
    fun isValidStageId(stageId: String): Boolean = STAGE_ID_REGEX.matches(stageId)

    /**
     * @brief Fusionne un nouveau résultat avec le record existant d'un niveau.
     *
     * Chaque champ conserve indépendamment sa meilleure valeur.
     *
     * @param existing Record actuel du niveau, ou null s'il n'a jamais été terminé.
     * @param result   Résultat de la partie qui vient de se terminer.
     * @return Nouveau record du niveau.
     */
    fun mergeRecord(existing: StageRecord?, result: StageClearResult): StageRecord {
        val score = result.score.toLong().coerceIn(0L, MAX_STAGE_SCORE)
        val coins = result.coins.toLong().coerceIn(0L, MAX_STAGE_COINS)
        val stars = result.stars.coerceIn(1, 3)
        return StageRecord(
            stageId = result.stageId,
            bestScore = max(existing?.bestScore ?: 0L, score),
            bestCoins = max(existing?.bestCoins ?: 0L, coins),
            stars = max(existing?.stars ?: 0, stars)
        )
    }

    /**
     * @brief Calcule le niveau débloqué après la réussite d'un niveau.
     *
     * Le déblocage ne recule jamais : rejouer un ancien niveau ne change rien.
     *
     * @param currentWorld Monde actuellement débloqué.
     * @param currentStage Niveau actuellement débloqué.
     * @param result       Résultat du niveau réussi.
     * @return Paire (monde, niveau) débloquée.
     */
    fun nextUnlock(currentWorld: Int, currentStage: Int, result: StageClearResult): Pair<Int, Int> {
        val next = LevelCatalog.getNextStage(result.world, result.stage)
            ?: return currentWorld to currentStage
        return if (linearIndex(next.first, next.second) > linearIndex(currentWorld, currentStage)) {
            next
        } else {
            currentWorld to currentStage
        }
    }

    /**
     * @brief Construit la progression globale à partir des records.
     * @param records       Records par identifiant de niveau.
     * @param unlockedWorld Monde débloqué.
     * @param unlockedStage Niveau débloqué.
     * @param soundEnabled  État du son.
     * @return Progression agrégée.
     */
    fun buildProgress(
        records: Map<String, StageRecord>,
        unlockedWorld: Int,
        unlockedStage: Int,
        soundEnabled: Boolean
    ): UserProgress = UserProgress(
        totalScore = records.values.sumOf { it.bestScore },
        totalCoins = records.values.sumOf { it.bestCoins },
        totalStars = records.values.sumOf { it.stars }.coerceIn(0, MAX_TOTAL_STARS),
        unlockedWorld = unlockedWorld.coerceIn(1, WORLD_COUNT),
        unlockedStage = unlockedStage.coerceIn(1, STAGES_PER_WORLD),
        soundEnabled = soundEnabled
    )
}
