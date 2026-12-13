/**
 * @file ControlsAndCameraTest.kt
 * @brief Tests unitaires du geste tactile (SwipeGestureTracker) et du cadrage caméra (CameraMath).
 */
package com.example

import com.example.game.CameraMath
import com.example.ui.SwipeGestureTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** @brief Vérifie les commandes par glissé et la caméra centrée. */
class ControlsAndCameraTest {

    private fun tracker() = SwipeGestureTracker(deadZonePx = 10f, maxRadiusPx = 50f, jumpSwipePx = 30f)

    @Test
    fun smallMovesStayInDeadZone() {
        val t = tracker()
        t.onDown(100f, 100f)
        t.onMove(108f, 102f)
        assertFalse(t.left || t.right || t.jumpHeld)
    }

    @Test
    fun slideRightThenLeftReversesImmediately() {
        val t = tracker()
        t.onDown(100f, 100f)
        t.onMove(300f, 100f)          // ancre suivie : 250
        assertTrue(t.right)
        t.onMove(235f, 100f)          // 15 px à gauche de l'ancre
        assertTrue(t.left)
        assertFalse(t.right)
    }

    @Test
    fun swipeUpJumpsAndHoldKeepsJump() {
        val t = tracker()
        t.onDown(100f, 200f)
        t.onMove(100f, 165f)
        assertTrue(t.jumpHeld)
        t.onMove(100f, 150f)
        assertTrue(t.jumpHeld)
    }

    @Test
    fun movingDownRearmsAndSecondSwipeJumpsAgain() {
        val t = tracker()
        t.onDown(100f, 200f)
        t.onMove(100f, 160f)          // saut
        t.onMove(100f, 180f)          // redescente de 20 px >= 15 : réarmé
        assertFalse(t.jumpHeld)
        t.onMove(100f, 145f)          // nouveau glissé vers le haut
        assertTrue(t.jumpHeld)
    }

    @Test
    fun diagonalSwipeMovesAndJumps() {
        val t = tracker()
        t.onDown(100f, 200f)
        t.onMove(140f, 160f)
        assertTrue(t.right)
        assertTrue(t.jumpHeld)
    }

    @Test
    fun liftingFingerReleasesEverything() {
        val t = tracker()
        t.onDown(100f, 200f)
        t.onMove(160f, 150f)
        t.onUp()
        assertFalse(t.left || t.right || t.jumpHeld || t.isActive)
    }

    @Test
    fun cameraCentresPlayerInMiddleOfLevel() {
        assertEquals(40f, CameraMath.target(playerCenterX = 50f, viewportCols = 20f, levelCols = 200), 0.001f)
    }

    @Test
    fun cameraClampsAtLevelEdges() {
        assertEquals(0f, CameraMath.target(3f, 20f, 200), 0.001f)
        assertEquals(180f, CameraMath.target(199f, 20f, 200), 0.001f)
    }

    @Test
    fun cameraStaysAtZeroWhenViewportWiderThanLevel() {
        assertEquals(0f, CameraMath.target(10f, 40f, 30), 0.001f)
    }
}
