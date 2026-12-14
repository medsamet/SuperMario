/**
 * @file LevelSolvabilityTest.kt
 * @brief Vérifie que chaque niveau peut être terminé avec la physique réelle du jeu.
 *
 * Un solveur explore, à partir de chaque position où Mario est posé au sol, un
 * ensemble de manœuvres (marcher, sauter plus ou moins longtemps, corriger en l'air)
 * simulées avec ::PlayerPhysics, celle du moteur. Le niveau est faisable si une
 * suite de manœuvres atteint le mât du drapeau.
 *
 * Hypothèses prudentes : Mario petit, sans power-up, ennemis ignorés (ils ne
 * peuvent qu'aider via un rebond, plus faible qu'un saut).
 */
package com.example

import com.example.game.InputState
import com.example.game.LevelCatalog
import com.example.game.PlayerPhysics
import com.example.game.PlayerState
import com.example.game.StageDefinition
import com.example.game.TileKind
import com.example.game.WorldTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

/** @brief Tests de faisabilité des niveaux et auto-test du solveur. */
class LevelSolvabilityTest {

    /** @brief Manœuvre élémentaire partant d'un état posé au sol. */
    private data class Macro(
        val jump: Boolean,
        val dir: Int,          // -1 gauche, 0 aucune, +1 droite
        val frames: Int,       // marche : durée ; saut : durée d'appui sur « saut »
        val steer: Int         // saut : 0 garder la direction, 1 lâcher, 2 inverser (après 20 images)
    )

    private val dt = 1f / 60f

    private val macros: List<Macro> = buildList {
        for (d in listOf(-1, 1)) {
            for (w in listOf(6, 15)) add(Macro(jump = false, dir = d, frames = w, steer = 0))
            for (hold in listOf(1, 6, 12, 30)) {
                for (steer in 0..2) add(Macro(jump = true, dir = d, frames = hold, steer = steer))
            }
        }
        for (hold in listOf(6, 30)) add(Macro(jump = true, dir = 0, frames = hold, steer = 0))
    }

    /**
     * @brief Simule une manœuvre.
     * @return État posé au sol à l'arrivée, ou null (mort ou pas d'atterrissage).
     */
    private fun runMacro(start: PlayerState, m: Macro, tiles: Array<Array<TileKind>>): PlayerState? {
        var cur = start
        if (!m.jump) {
            repeat(m.frames) {
                val r = PlayerPhysics.step(cur, InputState(left = m.dir < 0, right = m.dir > 0), dt, tiles)
                if (r.died) return null
                cur = r.player
            }
            return if (cur.onGround) cur else null
        }
        var prevHeld = false
        var leftGround = false
        for (f in 0 until 240) {
            val held = f < m.frames
            val d = when {
                f < 20 || m.steer == 0 -> m.dir
                m.steer == 1 -> 0
                else -> -m.dir
            }
            val input = InputState(
                left = d < 0,
                right = d > 0,
                jumpHeld = held,
                jumpPressedEdge = held && !prevHeld
            )
            prevHeld = held
            val r = PlayerPhysics.step(cur, input, dt, tiles)
            if (r.died) return null
            cur = r.player
            if (!cur.onGround) leftGround = true else if (leftGround) return cur
        }
        return null
    }

    /**
     * @brief Recherche en largeur sur les états posés au sol.
     * @param def Niveau à analyser.
     * @return Abscisse maximale atteinte et colonne du drapeau.
     */
    private fun solve(def: StageDefinition): Pair<Float, Int> {
        val parsed = LevelCatalog.parse(def)
        val tiles = Array(parsed.cols) { c -> parsed.tiles[c].copyOf() }
        val flagCol = (0 until parsed.cols).first { c -> tiles[c].any { it == TileKind.FLAG_POLE } }

        // Laisse Mario se poser au point de départ.
        var start = PlayerState(x = parsed.spawnX, y = parsed.spawnY)
        repeat(30) { start = PlayerPhysics.step(start, InputState(), dt, tiles).player }

        fun key(p: PlayerState) = Triple((p.x * 10).roundToInt(), (p.y * 4).roundToInt(), p.vx.roundToInt())

        val seen = hashSetOf(key(start))
        var frontier = listOf(start)
        var best = start.x
        while (frontier.isNotEmpty() && best + start.width < flagCol) {
            val next = ArrayList<PlayerState>()
            for (s in frontier) {
                for (m in macros) {
                    val landed = runMacro(s, m, tiles) ?: continue
                    if (seen.add(key(landed))) {
                        next.add(landed)
                        if (landed.x > best) best = landed.x
                    }
                }
            }
            frontier = next
        }
        return best to flagCol
    }

    @Test
    fun everyStageCanBeFinished() {
        val failures = LevelCatalog.stages.mapNotNull { def ->
            val (best, flagCol) = solve(def)
            if (best + 0.78f >= flagCol) null else "${def.stageId} bloqué vers x=${"%.1f".format(best)} (drapeau en $flagCol)"
        }
        assertTrue("Niveaux impossibles : $failures", failures.isEmpty())
    }

    /** @brief Construit un niveau minimal avec un mur de @p wallHeight tuiles. */
    private fun wallStage(wallHeight: Int): StageDefinition {
        val rows = Array(15) { CharArray(40) { '.' } }
        for (c in 0 until 40) { rows[13][c] = 'G'; rows[14][c] = 'G' }
        rows[12][3] = 'H'
        for (h in 1..wallHeight) { rows[13 - h][15] = 'S'; rows[13 - h][16] = 'S' }
        rows[4][30] = 'F'
        return StageDefinition(
            stageId = "test", world = 1, stage = 1, title = "wall $wallHeight",
            theme = WorldTheme.SUNNY_MEADOWS, timeLimitSeconds = 100,
            threeStarScore = 1, twoStarScore = 1, rows = rows.map { String(it) }
        )
    }

    @Test
    fun solverClimbsThreeTileWall() {
        val (best, flagCol) = solve(wallStage(3))
        assertTrue(best + 0.78f >= flagCol)
    }

    @Test
    fun solverDetectsFourTileWallAsImpossible() {
        val (best, flagCol) = solve(wallStage(4))
        assertFalse(best + 0.78f >= flagCol)
    }
}
