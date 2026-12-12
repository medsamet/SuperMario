package com.example

import com.example.audio.RetroAudioEngine
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.InputState
import com.example.game.LevelCatalog
import com.example.game.PowerState
import com.example.game.TileKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineUnitTest {

    private fun quietAudio(): RetroAudioEngine = RetroAudioEngine().apply { soundEnabled = false }

    @Test
    fun allNineStagesParseWithFlagpoleAndGround() {
        assertEquals(9, LevelCatalog.stages.size)
        for (def in LevelCatalog.stages) {
            val parsed = LevelCatalog.parse(def)
            var hasFlag = false
            for (c in 0 until parsed.cols) {
                for (r in 0 until parsed.rows) {
                    if (parsed.tiles[c][r] == TileKind.FLAG_POLE) {
                        hasFlag = true
                    }
                }
            }
            assertTrue("Stage ${def.stageId} missing flagpole", hasFlag)
            assertTrue("Stage ${def.stageId} missing enemies", parsed.initialEnemies.isNotEmpty())
        }
    }

    @Test
    fun playerCanRunAndJumpInStageOne() {
        val engine = GameEngine(LevelCatalog.getStage(1, 1), quietAudio())
        val dt = 1f / 60f

        // Settle on ground
        repeat(10) { engine.step(dt, InputState()) }
        val startX = engine.snapshot().player.x

        // Run right safely (before reaching enemy)
        repeat(45) { engine.step(dt, InputState(right = true)) }
        val afterRunX = engine.snapshot().player.x
        assertTrue("Player should move right", afterRunX > startX + 2f)

        // Jump upward and verify upward rise
        val beforeJumpY = engine.snapshot().player.y
        engine.step(dt, InputState(jumpHeld = true, jumpPressedEdge = true))
        repeat(12) { engine.step(dt, InputState(jumpHeld = true)) }
        assertTrue("Player should rise on jump", engine.snapshot().player.y < beforeJumpY - 1.2f)
        assertEquals(GamePhase.PLAYING, engine.snapshot().phase)
        assertEquals(PowerState.SMALL, engine.snapshot().player.powerState)
    }

    @Test
    fun pauseAndResumeTogglePhase() {
        val engine = GameEngine(LevelCatalog.getStage(1, 1), quietAudio())
        assertEquals(GamePhase.PLAYING, engine.snapshot().phase)
        engine.togglePause()
        assertEquals(GamePhase.PAUSED, engine.snapshot().phase)
        engine.togglePause()
        assertEquals(GamePhase.PLAYING, engine.snapshot().phase)
    }
}
