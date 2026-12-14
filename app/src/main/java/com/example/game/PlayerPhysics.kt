/**
 * @file PlayerPhysics.kt
 * @brief Physique pure du joueur (déplacement, saut, collisions tuiles), sans effet de bord.
 *
 * Partagée par ::GameEngine (jeu) et par le test de faisabilité des niveaux,
 * afin que le test utilise exactement la même physique que le jeu.
 */
package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign

/**
 * @brief Constantes et intégration à pas fixe du mouvement du joueur.
 */
object PlayerPhysics {
    /** @brief Gravité (tuiles/s²). */
    const val GRAVITY = 30f
    /** @brief Accélération horizontale au sol (tuiles/s²). */
    const val MOVE_ACCEL = 32f
    /** @brief Accélération horizontale en l'air (tuiles/s²). */
    const val AIR_ACCEL = 22f
    /** @brief Décélération au sol sans commande (tuiles/s²). */
    const val FRICTION = 26f
    /** @brief Vitesse horizontale maximale (tuiles/s). */
    const val MAX_SPEED = 8.4f
    /** @brief Vitesse verticale initiale d'un saut (tuiles/s, négatif = vers le haut). */
    const val JUMP_VELOCITY = -14.6f
    /** @brief Vitesse de chute maximale (tuiles/s). */
    const val MAX_FALL_SPEED = 18f
    /** @brief Délai de grâce pour sauter après avoir quitté un bord (s). */
    const val COYOTE_TIME = 0.11f
    /** @brief Mémorisation d'un appui saut avant l'atterrissage (s). */
    const val JUMP_BUFFER = 0.13f
    /** @brief Seuil de vitesse montante en dessous duquel relâcher coupe le saut. */
    const val JUMP_CUT_SPEED = -5.5f
    /** @brief Facteur appliqué à la vitesse montante quand le saut est relâché. */
    const val JUMP_CUT_FACTOR = 0.62f

    /**
     * @brief Résultat d'un pas de simulation.
     * @param player     Nouvel état du joueur (fireCooldown, invulnTimer, animTimer inchangés).
     * @param jumped     true si un saut a démarré pendant ce pas.
     * @param landed     true si le joueur touche le sol à la fin du pas.
     * @param headHitRow Rangée du bloc heurté par la tête, ou -1.
     * @param died       true si le joueur est tombé dans un trou ou touche la lave.
     */
    data class StepResult(
        val player: PlayerState,
        val jumped: Boolean,
        val landed: Boolean,
        val headHitRow: Int,
        val died: Boolean
    )

    /**
     * @brief Indique si une tuile bloque le joueur.
     * @param kind Type de tuile.
     * @return true pour sol, briques, blocs, pierre et tuyaux.
     */
    fun isSolid(kind: TileKind): Boolean = when (kind) {
        TileKind.GROUND,
        TileKind.BRICK,
        TileKind.QUESTION_COIN,
        TileKind.QUESTION_POWERUP,
        TileKind.USED_BLOCK,
        TileKind.STONE,
        TileKind.PIPE_TOP_LEFT,
        TileKind.PIPE_TOP_RIGHT,
        TileKind.PIPE_BODY_LEFT,
        TileKind.PIPE_BODY_RIGHT -> true
        else -> false
    }

    /**
     * @brief Teste si un rectangle chevauche une tuile vérifiant @p predicate.
     * @param tiles Grille [colonne][rangée].
     * @param x     Bord gauche (tuiles).
     * @param y     Bord haut (tuiles).
     * @param w     Largeur (tuiles).
     * @param h     Hauteur (tuiles).
     * @param predicate Critère sur le type de tuile.
     * @return true si au moins une tuile chevauchée vérifie le critère.
     */
    fun overlaps(
        tiles: Array<Array<TileKind>>,
        x: Float, y: Float, w: Float, h: Float,
        predicate: (TileKind) -> Boolean
    ): Boolean {
        val cols = tiles.size
        val rows = tiles[0].size
        val left = x.toInt().coerceAtLeast(0)
        val right = (x + w - 0.001f).toInt().coerceAtMost(cols - 1)
        val top = y.toInt().coerceAtLeast(0)
        val bottom = (y + h - 0.001f).toInt().coerceAtMost(rows - 1)
        for (c in left..right) {
            for (r in top..bottom) {
                if (predicate(tiles[c][r])) return true
            }
        }
        return false
    }

    /**
     * @brief Avance le joueur d'un pas : commandes, saut, gravité, collisions, mort.
     * @param p     État courant du joueur.
     * @param input Commandes du pas.
     * @param dt    Durée du pas (s).
     * @param tiles Grille du niveau [colonne][rangée].
     * @return Résultat du pas (le joueur n'est pas modifié s'il meurt).
     */
    fun step(p: PlayerState, input: InputState, dt: Float, tiles: Array<Array<TileKind>>): StepResult {
        val cols = tiles.size
        val rows = tiles[0].size
        var vx = p.vx
        var vy = p.vy
        var facing = p.facingRight

        val accel = if (p.onGround) MOVE_ACCEL else AIR_ACCEL
        if (input.left && !input.right) {
            vx -= accel * dt
            facing = false
        } else if (input.right && !input.left) {
            vx += accel * dt
            facing = true
        } else if (p.onGround) {
            vx = if (abs(vx) <= FRICTION * dt) 0f else vx - sign(vx) * FRICTION * dt
        } else {
            vx *= (1f - 1.5f * dt)
        }
        vx = vx.coerceIn(-MAX_SPEED, MAX_SPEED)

        var coyote = if (p.onGround) COYOTE_TIME else max(0f, p.coyoteTimer - dt)
        var jumpBuf = if (input.jumpPressedEdge) JUMP_BUFFER else max(0f, p.jumpBufferTimer - dt)
        var jumped = false
        if (jumpBuf > 0f && coyote > 0f) {
            vy = JUMP_VELOCITY
            jumpBuf = 0f
            coyote = 0f
            jumped = true
        }

        // Variable jump height: cut when the jump input is released early.
        if (!input.jumpHeld && vy < JUMP_CUT_SPEED) {
            vy *= JUMP_CUT_FACTOR
        }

        vy = min(MAX_FALL_SPEED, vy + GRAVITY * dt)

        // Horizontal move & tile collisions
        var nx = (p.x + vx * dt).coerceAtLeast(0f)
        if (nx + p.width > cols) {
            nx = cols - p.width
            vx = 0f
        }
        if (overlaps(tiles, nx, p.y, p.width, p.height, ::isSolid)) {
            if (vx > 0f) {
                val rightCol = ((nx + p.width) - 0.001f).toInt()
                nx = rightCol - p.width - 0.001f
            } else if (vx < 0f) {
                nx = nx.toInt() + 1.001f
            }
            vx = 0f
        }

        // Vertical move & tile collisions
        var ny = p.y + vy * dt
        var landed = false
        var headHitRow = -1
        if (overlaps(tiles, nx, ny, p.width, p.height, ::isSolid)) {
            if (vy > 0f) {
                val bottomRow = ((ny + p.height) - 0.001f).toInt()
                ny = bottomRow - p.height - 0.001f
                vy = 0f
                landed = true
            } else if (vy < 0f) {
                headHitRow = ny.toInt()
                ny = headHitRow + 1.001f
                vy = 0f
            }
        }

        val died = ny + p.height > rows + 0.5f ||
            overlaps(tiles, nx, ny, p.width, p.height) { it == TileKind.LAVA }
        if (died) {
            return StepResult(p, jumped, landed = false, headHitRow = headHitRow, died = true)
        }

        return StepResult(
            player = p.copy(
                x = nx,
                y = ny,
                vx = vx,
                vy = vy,
                facingRight = facing,
                onGround = landed,
                coyoteTimer = if (landed) COYOTE_TIME else coyote,
                jumpBufferTimer = jumpBuf
            ),
            jumped = jumped,
            landed = landed,
            headHitRow = headHitRow,
            died = false
        )
    }
}
