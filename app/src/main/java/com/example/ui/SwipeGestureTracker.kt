/**
 * @file SwipeGestureTracker.kt
 * @brief Interprétation d'un geste à un doigt en commandes de jeu (sans Android, testable).
 *
 * - Glisser à gauche / à droite depuis le point de contact : déplacement.
 * - Glisser vers le haut : saut ; garder le doigt posé prolonge le saut.
 * - Pour ressauter : redescendre un peu le doigt, ou le relever.
 */
package com.example.ui

/**
 * @brief Machine d'état d'un geste tactile à un doigt.
 *
 * Toutes les distances sont en pixels, axe Y vers le bas (convention écran).
 *
 * @param deadZonePx  Déplacement horizontal minimal avant de marcher.
 * @param maxRadiusPx Écart horizontal maximal ; au-delà, l'ancre suit le doigt
 *                    pour qu'un changement de sens soit immédiat.
 * @param jumpSwipePx Course verticale vers le haut déclenchant un saut.
 */
class SwipeGestureTracker(
    private val deadZonePx: Float,
    private val maxRadiusPx: Float,
    private val jumpSwipePx: Float
) {
    /** @brief true tant que le geste demande d'aller à gauche. */
    var left: Boolean = false
        private set

    /** @brief true tant que le geste demande d'aller à droite. */
    var right: Boolean = false
        private set

    /** @brief true pendant un saut maintenu (doigt posé après le glissé vers le haut). */
    var jumpHeld: Boolean = false
        private set

    /** @brief true si un doigt est posé. */
    var isActive: Boolean = false
        private set

    private var anchorX = 0f
    private var lowestY = 0f
    private var highestY = 0f
    private var jumpArmed = true

    /**
     * @brief Début du geste.
     * @param x Abscisse du doigt.
     * @param y Ordonnée du doigt.
     */
    fun onDown(x: Float, y: Float) {
        isActive = true
        anchorX = x
        lowestY = y
        highestY = y
        jumpArmed = true
        left = false
        right = false
        jumpHeld = false
    }

    /**
     * @brief Mouvement du doigt.
     * @param x Abscisse du doigt.
     * @param y Ordonnée du doigt.
     */
    fun onMove(x: Float, y: Float) {
        if (!isActive) return

        // Horizontal : ancre « élastique » bornée à maxRadiusPx.
        if (x - anchorX > maxRadiusPx) anchorX = x - maxRadiusPx
        if (anchorX - x > maxRadiusPx) anchorX = x + maxRadiusPx
        val dx = x - anchorX
        left = dx < -deadZonePx
        right = dx > deadZonePx

        // Vertical : saut sur glissé vers le haut, réarmement sur redescente.
        if (jumpArmed) {
            if (y > lowestY) lowestY = y
            if (lowestY - y >= jumpSwipePx) {
                jumpHeld = true
                jumpArmed = false
                highestY = y
            }
        } else {
            if (y < highestY) highestY = y
            if (y - highestY >= jumpSwipePx / 2f) {
                jumpHeld = false
                jumpArmed = true
                lowestY = y
            }
        }
    }

    /** @brief Fin du geste (doigt relevé ou geste annulé). */
    fun onUp() {
        isActive = false
        left = false
        right = false
        jumpHeld = false
        jumpArmed = true
    }
}
