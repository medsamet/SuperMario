/**
 * @file CameraMath.kt
 * @brief Calcul pur de la position de caméra horizontale (testable en JVM).
 */
package com.example.game

/**
 * @brief Règles de cadrage de la caméra.
 */
object CameraMath {

    /** @brief Largeur visible par défaut (en tuiles) avant la première mesure de l'écran. */
    const val DEFAULT_VIEWPORT_COLS = 18f

    /**
     * @brief Position de caméra centrant le joueur, bornée aux limites du niveau.
     *
     * @param playerCenterX Abscisse du centre du joueur (en tuiles).
     * @param viewportCols  Largeur visible à l'écran (en tuiles).
     * @param levelCols     Largeur totale du niveau (en tuiles).
     * @return Abscisse du bord gauche de la caméra (en tuiles), dans [0, levelCols - viewportCols].
     */
    fun target(playerCenterX: Float, viewportCols: Float, levelCols: Int): Float {
        val maxCam = (levelCols - viewportCols).coerceAtLeast(0f)
        return (playerCenterX - viewportCols / 2f).coerceIn(0f, maxCam)
    }
}
