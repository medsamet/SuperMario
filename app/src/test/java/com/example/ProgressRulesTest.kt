/**
 * @file ProgressRulesTest.kt
 * @brief Tests unitaires des règles de progression locale (ProgressRules).
 */
package com.example

import com.example.data.ProgressRules
import com.example.data.StageRecord
import com.example.game.StageClearResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** @brief Vérifie fusion des records, déblocage et agrégation des totaux. */
class ProgressRulesTest {

    /** @brief Fabrique un résultat de niveau. */
    private fun clear(world: Int, stage: Int, score: Int, coins: Int, stars: Int) =
        StageClearResult("$world-$stage", world, stage, score, coins, timeBonus = 0, stars = stars)

    @Test
    fun firstClearCreatesRecord() {
        val r = ProgressRules.mergeRecord(null, clear(1, 1, 3000, 12, 2))
        assertEquals(StageRecord("1-1", 3000L, 12L, 2), r)
    }

    @Test
    fun mergeKeepsBestOfEachField() {
        val old = StageRecord("1-1", bestScore = 5000L, bestCoins = 5L, stars = 3)
        val r = ProgressRules.mergeRecord(old, clear(1, 1, 4000, 20, 1))
        assertEquals(5000L, r.bestScore)
        assertEquals(20L, r.bestCoins)
        assertEquals(3, r.stars)
    }

    @Test
    fun mergeClampsOutOfRangeValues() {
        val r = ProgressRules.mergeRecord(null, clear(1, 1, -10, 99_999, 7))
        assertEquals(0L, r.bestScore)
        assertEquals(ProgressRules.MAX_STAGE_COINS, r.bestCoins)
        assertEquals(3, r.stars)
    }

    @Test
    fun clearingLastStageOfWorldUnlocksNextWorld() {
        assertEquals(2 to 1, ProgressRules.nextUnlock(1, 3, clear(1, 3, 1, 0, 1)))
    }

    @Test
    fun replayingOldStageNeverRegressesUnlock() {
        assertEquals(2 to 2, ProgressRules.nextUnlock(2, 2, clear(1, 1, 1, 0, 1)))
    }

    @Test
    fun clearingFinalStageKeepsUnlock() {
        assertEquals(5 to 3, ProgressRules.nextUnlock(5, 3, clear(5, 3, 1, 0, 1)))
    }

    @Test
    fun clearingWorldThreeUnlocksWorldFour() {
        assertEquals(4 to 1, ProgressRules.nextUnlock(3, 3, clear(3, 3, 1, 0, 1)))
    }

    @Test
    fun buildProgressSumsRecords() {
        val records = mapOf(
            "1-1" to StageRecord("1-1", 1000L, 10L, 3),
            "1-2" to StageRecord("1-2", 2500L, 4L, 1)
        )
        val p = ProgressRules.buildProgress(records, 1, 3, soundEnabled = false)
        assertEquals(3500L, p.totalScore)
        assertEquals(14L, p.totalCoins)
        assertEquals(4, p.totalStars)
        assertEquals(1, p.unlockedWorld)
        assertEquals(3, p.unlockedStage)
        assertFalse(p.soundEnabled)
    }

    @Test
    fun stageIdValidation() {
        assertTrue(ProgressRules.isValidStageId("3-3"))
        assertTrue(ProgressRules.isValidStageId("5-3"))
        assertFalse(ProgressRules.isValidStageId("6-1"))
        assertFalse(ProgressRules.isValidStageId("1-1x"))
    }
}
