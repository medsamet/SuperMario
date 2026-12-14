package com.example.game

import androidx.compose.ui.graphics.Color

enum class WorldTheme(
    val worldNumber: Int,
    val title: String,
    val subtitle: String,
    val skyTop: Color,
    val skyBottom: Color,
    val hillBack: Color,
    val hillFront: Color,
    val groundTop: Color,
    val groundDirt: Color,
    val accentColor: Color
) {
    SUNNY_MEADOWS(
        worldNumber = 1,
        title = "Sunny Meadows",
        subtitle = "Lush pixel hills & classic brick paths",
        skyTop = Color(0xFF4A86F7),
        skyBottom = Color(0xFF8CC5FF),
        hillBack = Color(0xFF3DA64C),
        hillFront = Color(0xFF2B883A),
        groundTop = Color(0xFF43B047),
        groundDirt = Color(0xFFC84C0C),
        accentColor = Color(0xFF43B047)
    ),
    TWILIGHT_CAVERNS(
        worldNumber = 2,
        title = "Twilight Caverns",
        subtitle = "Crystal grottos & patrolling shells",
        skyTop = Color(0xFF14112B),
        skyBottom = Color(0xFF282252),
        hillBack = Color(0xFF37316D),
        hillFront = Color(0xFF26204E),
        groundTop = Color(0xFF6B7CFF),
        groundDirt = Color(0xFF3E4575),
        accentColor = Color(0xFF7B8BFF)
    ),
    EMBER_FORTRESS(
        worldNumber = 3,
        title = "Ember Fortress",
        subtitle = "Volcanic battlements & magma leaps",
        skyTop = Color(0xFF230A14),
        skyBottom = Color(0xFF4D1824),
        hillBack = Color(0xFF61212B),
        hillFront = Color(0xFF3E121B),
        groundTop = Color(0xFFB54132),
        groundDirt = Color(0xFF54282C),
        accentColor = Color(0xFFFF5A1F)
    ),
    /** @brief Monde 4 : sommets glacés (v1.3.0). */
    FROZEN_PEAKS(
        worldNumber = 4,
        title = "Frozen Peaks",
        subtitle = "Icy ridges & snowy crevasses",
        skyTop = Color(0xFF7FB8E6),
        skyBottom = Color(0xFFDDF1FF),
        hillBack = Color(0xFFCFE4F4),
        hillFront = Color(0xFFA9CBE6),
        groundTop = Color(0xFFF7FBFF),
        groundDirt = Color(0xFF6F9CC4),
        accentColor = Color(0xFF4FC3F7)
    ),
    /** @brief Monde 5 : royaume des nuages (v1.3.0). */
    SKY_KINGDOM(
        worldNumber = 5,
        title = "Sky Kingdom",
        subtitle = "Cloud bridges high above the storm",
        skyTop = Color(0xFF3A6FD8),
        skyBottom = Color(0xFFFFD9A8),
        hillBack = Color(0xFFF1F4FF),
        hillFront = Color(0xFFDCE4F8),
        groundTop = Color(0xFFFFFFFF),
        groundDirt = Color(0xFFC7D3EA),
        accentColor = Color(0xFFFFC94D)
    );

    companion object {
        fun fromWorld(world: Int): WorldTheme = entries.firstOrNull { it.worldNumber == world } ?: SUNNY_MEADOWS
    }
}

enum class TileKind {
    EMPTY,
    GROUND,
    BRICK,
    QUESTION_COIN,
    QUESTION_POWERUP,
    USED_BLOCK,
    STONE,
    PIPE_TOP_LEFT,
    PIPE_TOP_RIGHT,
    PIPE_BODY_LEFT,
    PIPE_BODY_RIGHT,
    LAVA,
    FLAG_POLE,
    FLAG_TOP
}

enum class PowerState {
    SMALL,
    BIG,
    FIRE
}

enum class EnemyKind {
    SHROOMLING,
    SHELLBACK
}

enum class ShellState {
    WALKING,
    IDLE_SHELL,
    SLIDING_SHELL
}

enum class PowerUpKind {
    SUPER_MUSHROOM,
    FIRE_FLOWER
}

enum class GamePhase {
    PLAYING,
    PAUSED,
    DYING,
    STAGE_CLEAR,
    GAME_OVER
}

data class PlayerState(
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val width: Float = 0.78f,
    val height: Float = 0.92f,
    val facingRight: Boolean = true,
    val onGround: Boolean = false,
    val powerState: PowerState = PowerState.SMALL,
    val invulnTimer: Float = 0f,
    val coyoteTimer: Float = 0f,
    val jumpBufferTimer: Float = 0f,
    val animTimer: Float = 0f,
    val fireCooldown: Float = 0f
)

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float = 0f,
    val width: Float = 0.85f,
    val height: Float = 0.88f,
    val shellState: ShellState = ShellState.WALKING,
    val squishedTimer: Float = -1f,
    val alive: Boolean = true
)

data class PowerUpEntity(
    val id: Int,
    val kind: PowerUpKind,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val emergeOffset: Float = 0.8f
)

data class FireballEntity(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float = 3.5f
)

data class ParticleEntity(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float = 0.22f,
    val life: Float = 0.6f
)

data class FloatingPopup(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float = 0.85f
)

data class CoinSpinEffect(
    val x: Float,
    val y: Float,
    val vy: Float = -7.5f,
    val life: Float = 0.45f
)

data class BumpedBlockEffect(
    val col: Int,
    val row: Int,
    val timer: Float = 0.16f
)

data class InputState(
    val left: Boolean = false,
    val right: Boolean = false,
    val jumpHeld: Boolean = false,
    val jumpPressedEdge: Boolean = false,
    val firePressedEdge: Boolean = false
)

data class StageClearResult(
    val stageId: String,
    val world: Int,
    val stage: Int,
    val score: Int,
    val coins: Int,
    val timeBonus: Int,
    val stars: Int
)

data class GameWorldSnapshot(
    val stageId: String,
    val stageTitle: String,
    val world: Int,
    val stage: Int,
    val theme: WorldTheme,
    val cols: Int,
    val rows: Int,
    val tiles: Array<Array<TileKind>>,
    val coinPickups: Set<Long>,
    val player: PlayerState,
    val enemies: List<EnemyEntity>,
    val powerUps: List<PowerUpEntity>,
    val fireballs: List<FireballEntity>,
    val particles: List<ParticleEntity>,
    val popups: List<FloatingPopup>,
    val coinEffects: List<CoinSpinEffect>,
    val bumpedBlocks: List<BumpedBlockEffect>,
    val cameraX: Float,
    val score: Int,
    val coins: Int,
    val timeRemaining: Int,
    val phase: GamePhase,
    val elapsedTime: Float,
    val flagSlideProgress: Float,
    val clearResult: StageClearResult? = null
) {
    companion object {
        fun tileKey(col: Int, row: Int): Long = (col.toLong() shl 32) or (row.toLong() and 0xFFFFFFFFL)
    }
}
