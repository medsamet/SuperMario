package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.EnemyKind
import com.example.game.GamePhase
import com.example.game.GameWorldSnapshot
import com.example.game.PixelSprites
import com.example.game.PowerState
import com.example.game.PowerUpKind
import com.example.game.ShellState
import com.example.game.TileKind
import com.example.game.WorldTheme
import com.example.ui.theme.CoinGold
import com.example.ui.theme.LavaOrange
import com.example.ui.theme.PipeEmerald
import com.example.ui.theme.PipeEmeraldDark
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameCanvas(
    snapshot: GameWorldSnapshot,
    modifier: Modifier = Modifier
) {
    val popupPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
        }
    }

    Canvas(modifier = modifier) {
        val tilePx = size.height / snapshot.rows.toFloat()
        val camX = snapshot.cameraX
        val theme = snapshot.theme

        // 1. Sky gradient
        drawRect(
            brush = Brush.verticalGradient(listOf(theme.skyTop, theme.skyBottom))
        )

        // 2. Parallax clouds / cave crystals & distant hills
        drawParallaxScenery(theme, camX, tilePx, snapshot.elapsedTime)

        // 3. Visible Tile Grid
        val startCol = floor(camX).toInt().coerceAtLeast(0)
        val endCol = ceil(camX + size.width / tilePx).toInt().coerceAtMost(snapshot.cols - 1)
        val qFrame = ((snapshot.elapsedTime * 3.2f).toInt() % 2) == 0

        for (c in startCol..endCol) {
            for (r in 0 until snapshot.rows) {
                val kind = snapshot.tiles[c][r]
                if (kind == TileKind.EMPTY) continue

                val bumpOffset = snapshot.bumpedBlocks
                    .firstOrNull { it.col == c && it.row == r }
                    ?.let { -sin((it.timer / 0.16f) * Math.PI).toFloat() * tilePx * 0.25f } ?: 0f

                val sx = (c - camX) * tilePx
                val sy = r * tilePx + bumpOffset
                val dstPos = IntOffset(sx.roundToInt(), sy.roundToInt())
                val dstSize = IntSize(ceil(tilePx).toInt() + 1, ceil(tilePx).toInt() + 1)

                when (kind) {
                    TileKind.GROUND -> {
                        val isSurface = r > 0 && snapshot.tiles[c][r - 1] != TileKind.GROUND
                        drawRect(color = theme.groundDirt, topLeft = Offset(sx, sy), size = Size(tilePx + 1f, tilePx + 1f))
                        if (isSurface) {
                            drawRect(color = theme.groundTop, topLeft = Offset(sx, sy), size = Size(tilePx + 1f, tilePx * 0.30f))
                        } else {
                            // Subtle pixel brick texture inside dirt
                            drawRect(
                                color = Color.Black.copy(alpha = 0.14f),
                                topLeft = Offset(sx + tilePx * 0.2f, sy + tilePx * 0.35f),
                                size = Size(tilePx * 0.25f, tilePx * 0.2f)
                            )
                        }
                    }
                    TileKind.BRICK -> {
                        drawImage(PixelSprites.brickBlock, dstOffset = dstPos, dstSize = dstSize, filterQuality = FilterQuality.None)
                    }
                    TileKind.QUESTION_COIN, TileKind.QUESTION_POWERUP -> {
                        val sprite = if (qFrame) PixelSprites.questionBlock1 else PixelSprites.questionBlock2
                        drawImage(sprite, dstOffset = dstPos, dstSize = dstSize, filterQuality = FilterQuality.None)
                    }
                    TileKind.USED_BLOCK -> {
                        drawImage(PixelSprites.usedBlock, dstOffset = dstPos, dstSize = dstSize, filterQuality = FilterQuality.None)
                    }
                    TileKind.STONE -> {
                        drawImage(PixelSprites.stoneBlock, dstOffset = dstPos, dstSize = dstSize, filterQuality = FilterQuality.None)
                    }
                    TileKind.PIPE_TOP_LEFT, TileKind.PIPE_TOP_RIGHT -> {
                        val isLeft = kind == TileKind.PIPE_TOP_LEFT
                        drawRect(color = PipeEmerald, topLeft = Offset(sx, sy), size = Size(tilePx + 1f, tilePx + 1f))
                        drawRect(
                            color = if (isLeft) Color(0xFF75EA68) else PipeEmeraldDark,
                            topLeft = Offset(sx + if (isLeft) tilePx * 0.18f else tilePx * 0.55f, sy),
                            size = Size(tilePx * 0.26f, tilePx + 1f)
                        )
                        drawRect(
                            color = Color(0xFF102414),
                            topLeft = Offset(sx, sy),
                            size = Size(tilePx + 1f, tilePx * 0.12f)
                        )
                        drawRect(
                            color = Color(0xFF102414),
                            topLeft = Offset(sx, sy + tilePx * 0.88f),
                            size = Size(tilePx + 1f, tilePx * 0.12f)
                        )
                    }
                    TileKind.PIPE_BODY_LEFT, TileKind.PIPE_BODY_RIGHT -> {
                        val isLeft = kind == TileKind.PIPE_BODY_LEFT
                        val inset = tilePx * 0.08f
                        drawRect(
                            color = PipeEmerald,
                            topLeft = Offset(sx + if (isLeft) inset else 0f, sy),
                            size = Size(tilePx - inset + 1f, tilePx + 1f)
                        )
                        drawRect(
                            color = if (isLeft) Color(0xFF75EA68) else PipeEmeraldDark,
                            topLeft = Offset(sx + if (isLeft) tilePx * 0.24f else tilePx * 0.55f, sy),
                            size = Size(tilePx * 0.22f, tilePx + 1f)
                        )
                    }
                    TileKind.LAVA -> {
                        val pulse = sin(snapshot.elapsedTime * 5f + c) * tilePx * 0.08f
                        drawRect(color = Color(0xFFB31B18), topLeft = Offset(sx, sy), size = Size(tilePx + 1f, tilePx + 1f))
                        drawRect(color = LavaOrange, topLeft = Offset(sx, sy + pulse.coerceAtLeast(0f)), size = Size(tilePx + 1f, tilePx * 0.45f))
                    }
                    TileKind.FLAG_POLE -> {
                        drawRect(
                            color = Color(0xFFE0E6F0),
                            topLeft = Offset(sx + tilePx * 0.44f, sy),
                            size = Size(tilePx * 0.14f, tilePx + 1f)
                        )
                        if (r == 5) {
                            val slideOffset = snapshot.flagSlideProgress * tilePx * 5.2f
                            val pennant = Path().apply {
                                moveTo(sx + tilePx * 0.44f, sy + slideOffset)
                                lineTo(sx - tilePx * 0.75f, sy + slideOffset + tilePx * 0.45f)
                                lineTo(sx + tilePx * 0.44f, sy + slideOffset + tilePx * 0.9f)
                                close()
                            }
                            drawPath(pennant, color = Color(0xFFE52521))
                        }
                    }
                    TileKind.FLAG_TOP -> {
                        drawRect(
                            color = Color(0xFFE0E6F0),
                            topLeft = Offset(sx + tilePx * 0.44f, sy + tilePx * 0.5f),
                            size = Size(tilePx * 0.14f, tilePx * 0.52f)
                        )
                        drawCircle(
                            color = CoinGold,
                            radius = tilePx * 0.26f,
                            center = Offset(sx + tilePx * 0.51f, sy + tilePx * 0.45f)
                        )
                    }
                    TileKind.EMPTY -> Unit
                }
            }
        }

        // 4. Floating Coins
        val coinSprite = when ((snapshot.elapsedTime * 8f).toInt() % 3) {
            0 -> PixelSprites.coinFrame1
            1 -> PixelSprites.coinFrame2
            else -> PixelSprites.coinFrame3
        }
        snapshot.coinPickups.forEach { key ->
            val col = (key shr 32).toInt()
            val row = key.toInt()
            if (col in startCol..endCol) {
                val sx = (col - camX + 0.1f) * tilePx
                val sy = (row + 0.1f) * tilePx
                drawImage(
                    image = coinSprite,
                    dstOffset = IntOffset(sx.roundToInt(), sy.roundToInt()),
                    dstSize = IntSize((tilePx * 0.8f).roundToInt(), (tilePx * 0.8f).roundToInt()),
                    filterQuality = FilterQuality.None
                )
            }
        }

        // 5. Coin Block Popups
        snapshot.coinEffects.forEach { ce ->
            val sx = (ce.x - camX + 0.12f) * tilePx
            val sy = ce.y * tilePx
            drawImage(
                image = coinSprite,
                dstOffset = IntOffset(sx.roundToInt(), sy.roundToInt()),
                dstSize = IntSize((tilePx * 0.76f).roundToInt(), (tilePx * 0.76f).roundToInt()),
                filterQuality = FilterQuality.None
            )
        }

        // 6. Power-Up Items
        snapshot.powerUps.forEach { pu ->
            val sx = (pu.x - camX) * tilePx
            val sy = (pu.y + pu.emergeOffset) * tilePx
            val sprite = if (pu.kind == PowerUpKind.SUPER_MUSHROOM) PixelSprites.superMushroom else PixelSprites.fireFlower
            drawImage(
                image = sprite,
                dstOffset = IntOffset(sx.roundToInt(), sy.roundToInt()),
                dstSize = IntSize((tilePx * 0.9f).roundToInt(), (tilePx * 0.9f).roundToInt()),
                filterQuality = FilterQuality.None
            )
        }

        // 7. Enemies
        val enemyAnim = (snapshot.elapsedTime * 5f).toInt() % 2 == 0
        snapshot.enemies.forEach { e ->
            if (!e.alive) return@forEach
            val sx = (e.x - camX) * tilePx
            val sy = e.y * tilePx
            val sprite = when (e.kind) {
                EnemyKind.SHROOMLING -> when {
                    e.squishedTimer >= 0f -> PixelSprites.shroomSquished
                    enemyAnim -> PixelSprites.shroomWalk1
                    else -> PixelSprites.shroomWalk2
                }
                EnemyKind.SHELLBACK -> when (e.shellState) {
                    ShellState.WALKING -> if (e.vx >= 0f) PixelSprites.shellWalkR else PixelSprites.shellWalkL
                    ShellState.IDLE_SHELL, ShellState.SLIDING_SHELL -> PixelSprites.shellTucked
                }
            }
            drawImage(
                image = sprite,
                dstOffset = IntOffset(sx.roundToInt(), sy.roundToInt()),
                dstSize = IntSize((e.width * tilePx * 1.05f).roundToInt(), (e.height * tilePx * 1.05f).roundToInt()),
                filterQuality = FilterQuality.None
            )
        }

        // 8. Fireballs
        snapshot.fireballs.forEach { fb ->
            val cx = (fb.x - camX + 0.19f) * tilePx
            val cy = (fb.y + 0.19f) * tilePx
            drawCircle(color = Color(0xFFFF5A1F), radius = tilePx * 0.22f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFFFEA47), radius = tilePx * 0.12f, center = Offset(cx, cy))
        }

        // 9. Player Hero
        val p = snapshot.player
        val showPlayer = p.invulnTimer <= 0f || ((p.invulnTimer * 14f).toInt() % 2 == 0)
        if (showPlayer) {
            val isMoving = kotlin.math.abs(p.vx) > 0.35f
            val runToggle = (p.animTimer.toInt() % 2) == 0
            val heroSprite = when (p.powerState) {
                PowerState.SMALL -> when {
                    !p.onGround || snapshot.phase == GamePhase.DYING -> if (p.facingRight) PixelSprites.heroSmallJumpR else PixelSprites.heroSmallJumpL
                    isMoving && runToggle -> if (p.facingRight) PixelSprites.heroSmallRunR else PixelSprites.heroSmallRunL
                    else -> if (p.facingRight) PixelSprites.heroSmallIdleR else PixelSprites.heroSmallIdleL
                }
                PowerState.BIG -> when {
                    !p.onGround || snapshot.phase == GamePhase.DYING -> if (p.facingRight) PixelSprites.heroBigJumpR else PixelSprites.heroBigJumpL
                    isMoving && runToggle -> if (p.facingRight) PixelSprites.heroBigRunR else PixelSprites.heroBigRunL
                    else -> if (p.facingRight) PixelSprites.heroBigIdleR else PixelSprites.heroBigIdleL
                }
                PowerState.FIRE -> when {
                    !p.onGround || snapshot.phase == GamePhase.DYING -> if (p.facingRight) PixelSprites.heroFireJumpR else PixelSprites.heroFireJumpL
                    isMoving && runToggle -> if (p.facingRight) PixelSprites.heroFireRunR else PixelSprites.heroFireRunL
                    else -> if (p.facingRight) PixelSprites.heroFireIdleR else PixelSprites.heroFireIdleL
                }
            }
            val drawW = (p.width * tilePx * 1.15f).roundToInt()
            val drawH = (p.height * tilePx * 1.04f).roundToInt()
            val drawX = ((p.x - camX - 0.05f) * tilePx).roundToInt()
            val drawY = (p.y * tilePx).roundToInt()
            drawImage(
                image = heroSprite,
                dstOffset = IntOffset(drawX, drawY),
                dstSize = IntSize(drawW, drawH),
                filterQuality = FilterQuality.None
            )
        }

        // 10. Particles
        snapshot.particles.forEach { pt ->
            val sx = (pt.x - camX) * tilePx
            val sy = pt.y * tilePx
            val sz = pt.size * tilePx
            drawRect(color = pt.color, topLeft = Offset(sx, sy), size = Size(sz, sz))
        }

        // 11. Floating Score Popups
        popupPaint.textSize = tilePx * 0.42f
        snapshot.popups.forEach { pop ->
            popupPaint.color = pop.color.toArgb()
            val sx = (pop.x - camX + 0.4f) * tilePx
            val sy = pop.y * tilePx
            drawContext.canvas.nativeCanvas.drawText(pop.text, sx, sy, popupPaint)
        }
    }
}

private fun DrawScope.drawParallaxScenery(
    theme: WorldTheme,
    camX: Float,
    tilePx: Float,
    elapsed: Float
) {
    val bgOffsetSlow = -(camX * tilePx * 0.25f)
    val bgOffsetMed = -(camX * tilePx * 0.45f)

    // Clouds or cavern crystal glows
    val cloudColor = when (theme) {
        WorldTheme.SUNNY_MEADOWS -> Color.White.copy(alpha = 0.85f)
        WorldTheme.TWILIGHT_CAVERNS -> Color(0xFF6B7CFF).copy(alpha = 0.25f)
        WorldTheme.EMBER_FORTRESS -> Color(0xFFFF6D3B).copy(alpha = 0.20f)
        WorldTheme.FROZEN_PEAKS -> Color.White.copy(alpha = 0.75f)
        WorldTheme.SKY_KINGDOM -> Color.White.copy(alpha = 0.92f)
    }

    val span = tilePx * 11f
    for (i in 0..8) {
        val baseX = (i * span + bgOffsetSlow + elapsed * 6f) % (span * 8) - tilePx * 3f
        val y = tilePx * (1.8f + (i % 3) * 1.1f)
        drawCircle(cloudColor, radius = tilePx * 0.65f, center = Offset(baseX, y))
        drawCircle(cloudColor, radius = tilePx * 0.80f, center = Offset(baseX + tilePx * 0.7f, y - tilePx * 0.2f))
        drawCircle(cloudColor, radius = tilePx * 0.60f, center = Offset(baseX + tilePx * 1.4f, y))
    }

    // Parallax hills
    val hillSpan = tilePx * 14f
    val groundY = tilePx * 13f
    for (i in 0..7) {
        val hx = ((i * hillSpan + bgOffsetMed) % (hillSpan * 7)) - tilePx * 5f
        val hillW = tilePx * (5.5f + (i % 2) * 2.5f)
        val hillH = tilePx * (2.8f + (i % 3) * 1.0f)
        drawOval(
            color = if (i % 2 == 0) theme.hillBack else theme.hillFront,
            topLeft = Offset(hx, groundY - hillH * 0.55f),
            size = Size(hillW, hillH * 1.1f)
        )
    }
}
