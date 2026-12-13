package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.RetroAudioEngine
import com.example.audio.SoundEffect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class GameEngine(
    stageDef: StageDefinition,
    private val audio: RetroAudioEngine
) {
    private val parsed = LevelCatalog.parse(stageDef)
    private val cols = parsed.cols
    private val rows = parsed.rows
    private val tiles: Array<Array<TileKind>> = Array(cols) { c ->
        Array(rows) { r -> parsed.tiles[c][r] }
    }
    private val coinPickups = parsed.coinPickups.toMutableSet()

    private var player = PlayerState(
        x = parsed.spawnX,
        y = parsed.spawnY,
        width = 0.78f,
        height = 0.92f
    )
    private val enemies = parsed.initialEnemies.toMutableList()
    private val powerUps = mutableListOf<PowerUpEntity>()
    private val fireballs = mutableListOf<FireballEntity>()
    private val particles = mutableListOf<ParticleEntity>()
    private val popups = mutableListOf<FloatingPopup>()
    private val coinEffects = mutableListOf<CoinSpinEffect>()
    private val bumpedBlocks = mutableListOf<BumpedBlockEffect>()

    private var nextEntityId = 100
    private var cameraX = 0f

    /** @brief Largeur visible à l'écran, en tuiles (mise à jour par l'UI). */
    private var viewportCols = CameraMath.DEFAULT_VIEWPORT_COLS
    private var viewportMeasured = false
    private var score = 0
    private var coins = 0
    private var timeAccumulator = 0f
    private var timeRemaining = stageDef.timeLimitSeconds
    private var phase = GamePhase.PLAYING
    private var elapsedTime = 0f
    private var flagSlideProgress = 0f
    private var dyingTimer = 0f
    private var stompCombo = 0
    private var clearResult: StageClearResult? = null

    private companion object {
        const val GRAVITY = 30f
        const val MOVE_ACCEL = 32f
        const val AIR_ACCEL = 22f
        const val FRICTION = 26f
        const val MAX_SPEED = 8.4f
        const val JUMP_VELOCITY = -14.6f
        const val COYOTE_TIME = 0.11f
        const val JUMP_BUFFER = 0.13f
    }

    /**
     * @brief Indique au moteur la largeur visible à l'écran pour centrer la caméra.
     *
     * À la première mesure, la caméra est placée directement (sans lissage).
     *
     * @param cols Largeur visible en tuiles (largeur écran / taille d'une tuile).
     */
    fun setViewportCols(cols: Float) {
        if (cols <= 0f || cols.isNaN()) return
        viewportCols = cols
        if (!viewportMeasured) {
            viewportMeasured = true
            cameraX = CameraMath.target(player.x + player.width / 2f, viewportCols, this.cols)
        }
    }

    fun togglePause() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
        } else if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
        }
    }

    fun snapshot(): GameWorldSnapshot {
        return GameWorldSnapshot(
            stageId = parsed.definition.stageId,
            stageTitle = parsed.definition.title,
            world = parsed.definition.world,
            stage = parsed.definition.stage,
            theme = parsed.definition.theme,
            cols = cols,
            rows = rows,
            tiles = tiles,
            coinPickups = coinPickups.toSet(),
            player = player,
            enemies = enemies.toList(),
            powerUps = powerUps.toList(),
            fireballs = fireballs.toList(),
            particles = particles.toList(),
            popups = popups.toList(),
            coinEffects = coinEffects.toList(),
            bumpedBlocks = bumpedBlocks.toList(),
            cameraX = cameraX,
            score = score,
            coins = coins,
            timeRemaining = timeRemaining,
            phase = phase,
            elapsedTime = elapsedTime,
            flagSlideProgress = flagSlideProgress,
            clearResult = clearResult
        )
    }

    fun step(dt: Float, input: InputState) {
        elapsedTime += dt
        if (phase == GamePhase.PAUSED || phase == GamePhase.GAME_OVER) return

        updateEffects(dt)

        if (phase == GamePhase.DYING) {
            dyingTimer -= dt
            player = player.copy(
                y = player.y + player.vy * dt,
                vy = player.vy + GRAVITY * dt
            )
            if (dyingTimer <= 0f) {
                phase = GamePhase.GAME_OVER
            }
            return
        }

        if (phase == GamePhase.STAGE_CLEAR) {
            flagSlideProgress = min(1f, flagSlideProgress + dt * 1.4f)
            return
        }

        // Countdown timer
        timeAccumulator += dt
        if (timeAccumulator >= 1f) {
            timeAccumulator -= 1f
            timeRemaining = max(0, timeRemaining - 1)
            if (timeRemaining == 0) {
                triggerDeath()
                return
            }
        }

        updatePlayer(dt, input)
        updatePowerUps(dt)
        updateFireballs(dt)
        updateEnemies(dt)
        checkCoinPickups()
        checkFlagpole()

        // Smooth camera tracking: player centred horizontally, clamped to level bounds
        val targetCam = CameraMath.target(player.x + player.width / 2f, viewportCols, cols)
        cameraX += (targetCam - cameraX) * min(1f, dt * 8f)
    }

    private fun updatePlayer(dt: Float, input: InputState) {
        var vx = player.vx
        var vy = player.vy
        var facing = player.facingRight
        val invuln = max(0f, player.invulnTimer - dt)
        val fireCd = max(0f, player.fireCooldown - dt)

        val accel = if (player.onGround) MOVE_ACCEL else AIR_ACCEL
        if (input.left && !input.right) {
            vx -= accel * dt
            facing = false
        } else if (input.right && !input.left) {
            vx += accel * dt
            facing = true
        } else if (player.onGround) {
            if (abs(vx) <= FRICTION * dt) {
                vx = 0f
            } else {
                vx -= kotlin.math.sign(vx) * FRICTION * dt
            }
        } else {
            vx *= (1f - 1.5f * dt)
        }
        vx = vx.coerceIn(-MAX_SPEED, MAX_SPEED)

        val coyote = if (player.onGround) COYOTE_TIME else max(0f, player.coyoteTimer - dt)
        val jumpBuf = if (input.jumpPressedEdge) JUMP_BUFFER else max(0f, player.jumpBufferTimer - dt)

        var newJumpBuf = jumpBuf
        var newCoyote = coyote
        var onGround = player.onGround

        if (newJumpBuf > 0f && newCoyote > 0f) {
            vy = JUMP_VELOCITY
            onGround = false
            newJumpBuf = 0f
            newCoyote = 0f
            stompCombo = 0
            audio.play(SoundEffect.JUMP)
        }

        // Variable jump height cut when jump button released early
        if (!input.jumpHeld && vy < -5.5f) {
            vy *= 0.62f
        }

        // Fireball throw
        var updatedFireCd = fireCd
        if (input.firePressedEdge && player.powerState == PowerState.FIRE && fireCd <= 0f && fireballs.size < 2) {
            val dir = if (facing) 1f else -1f
            fireballs.add(
                FireballEntity(
                    id = nextEntityId++,
                    x = player.x + if (facing) player.width else -0.35f,
                    y = player.y + player.height * 0.4f,
                    vx = dir * 13.5f,
                    vy = 1.5f
                )
            )
            updatedFireCd = 0.28f
            audio.play(SoundEffect.FIREBALL)
        }

        vy = min(18f, vy + GRAVITY * dt)

        // Move horizontally & resolve tile collisions
        var nx = (player.x + vx * dt).coerceAtLeast(0f)
        if (nx + player.width > cols) {
            nx = cols - player.width
            vx = 0f
        }
        if (collidesSolid(nx, player.y, player.width, player.height)) {
            if (vx > 0f) {
                val rightCol = ((nx + player.width) - 0.001f).toInt()
                nx = rightCol - player.width - 0.001f
            } else if (vx < 0f) {
                val leftCol = nx.toInt()
                nx = leftCol + 1.001f
            }
            vx = 0f
        }

        // Move vertically & resolve tile collisions
        var ny = player.y + vy * dt
        var landed = false
        if (collidesSolid(nx, ny, player.width, player.height)) {
            if (vy > 0f) {
                val bottomRow = ((ny + player.height) - 0.001f).toInt()
                ny = bottomRow - player.height - 0.001f
                vy = 0f
                landed = true
                stompCombo = 0
            } else if (vy < 0f) {
                val topRow = ny.toInt()
                ny = topRow + 1.001f
                vy = 0f
                onHeadHitBlocks(nx, player.width, topRow)
            }
        }

        // Lava or pit fall check
        if (ny + player.height > rows + 0.5f || touchesLava(nx, ny, player.width, player.height)) {
            triggerDeath()
            return
        }

        val animTimer = if (abs(vx) > 0.3f && landed) player.animTimer + dt * (abs(vx) * 1.4f) else 0f

        player = player.copy(
            x = nx,
            y = ny,
            vx = vx,
            vy = vy,
            facingRight = facing,
            onGround = landed,
            invulnTimer = invuln,
            coyoteTimer = if (landed) COYOTE_TIME else newCoyote,
            jumpBufferTimer = newJumpBuf,
            animTimer = animTimer,
            fireCooldown = updatedFireCd
        )
    }

    private fun onHeadHitBlocks(px: Float, pw: Float, row: Int) {
        if (row !in 0 until rows) return
        val centerCol = ((px + pw * 0.5f)).toInt().coerceIn(0, cols - 1)
        val leftCol = px.toInt().coerceIn(0, cols - 1)
        val rightCol = (px + pw - 0.01f).toInt().coerceIn(0, cols - 1)
        val hitCol = if (isInteractiveBlock(tiles[centerCol][row])) {
            centerCol
        } else if (isInteractiveBlock(tiles[leftCol][row])) {
            leftCol
        } else if (isInteractiveBlock(tiles[rightCol][row])) {
            rightCol
        } else {
            return
        }

        val kind = tiles[hitCol][row]
        bumpedBlocks.add(BumpedBlockEffect(hitCol, row))
        bumpEnemiesAboveBlock(hitCol, row)

        when (kind) {
            TileKind.QUESTION_COIN -> {
                tiles[hitCol][row] = TileKind.USED_BLOCK
                coins += 1
                addScore(100, hitCol + 0.2f, row - 0.4f, Color(0xFFFBD000))
                coinEffects.add(CoinSpinEffect(hitCol.toFloat(), row - 0.8f))
                audio.play(SoundEffect.COIN)
            }
            TileKind.QUESTION_POWERUP -> {
                tiles[hitCol][row] = TileKind.USED_BLOCK
                val spawnKind = if (player.powerState == PowerState.SMALL) {
                    PowerUpKind.SUPER_MUSHROOM
                } else {
                    PowerUpKind.FIRE_FLOWER
                }
                powerUps.add(
                    PowerUpEntity(
                        id = nextEntityId++,
                        kind = spawnKind,
                        x = hitCol + 0.08f,
                        y = row - 0.9f,
                        vx = if (spawnKind == PowerUpKind.SUPER_MUSHROOM) 2.8f else 0f,
                        vy = 0f
                    )
                )
                audio.play(SoundEffect.BLOCK_BUMP)
            }
            TileKind.BRICK -> {
                if (player.powerState != PowerState.SMALL) {
                    tiles[hitCol][row] = TileKind.EMPTY
                    addScore(50, hitCol + 0.2f, row.toFloat(), Color(0xFFFFB74D))
                    spawnBrickDebris(hitCol, row)
                    audio.play(SoundEffect.BRICK_BREAK)
                } else {
                    audio.play(SoundEffect.BLOCK_BUMP)
                }
            }
            else -> Unit
        }
    }

    private fun bumpEnemiesAboveBlock(col: Int, row: Int) {
        val bx = col.toFloat()
        val by = (row - 1).toFloat()
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.alive || e.squishedTimer >= 0f) continue
            if (rectsOverlap(bx, by, 1f, 1f, e.x, e.y, e.width, e.height)) {
                enemies[i] = e.copy(alive = false)
                addScore(100, e.x, e.y, Color.White)
                spawnParticles(e.x + 0.4f, e.y + 0.4f, Color(0xFFD97236), 6)
                audio.play(SoundEffect.STOMP)
            }
        }
    }

    private fun updatePowerUps(dt: Float) {
        val iter = powerUps.listIterator()
        while (iter.hasNext()) {
            var p = iter.next()
            if (p.emergeOffset > 0f) {
                val emerge = max(0f, p.emergeOffset - dt * 2.5f)
                p = p.copy(emergeOffset = emerge)
                iter.set(p)
                continue
            }

            if (p.kind == PowerUpKind.SUPER_MUSHROOM) {
                var vx = p.vx
                var vy = min(15f, p.vy + GRAVITY * dt)
                var nx = p.x + vx * dt
                if (nx < 0f || nx + 0.85f > cols || collidesSolid(nx, p.y, 0.85f, 0.85f)) {
                    vx = -vx
                    nx = p.x
                }
                var ny = p.y + vy * dt
                if (collidesSolid(nx, ny, 0.85f, 0.85f)) {
                    if (vy > 0f) {
                        val bottomRow = ((ny + 0.85f) - 0.001f).toInt()
                        ny = bottomRow - 0.85f - 0.001f
                        vy = 0f
                    }
                }
                p = p.copy(x = nx, y = ny, vx = vx, vy = vy)
                if (ny > rows + 1f) {
                    iter.remove()
                    continue
                }
                iter.set(p)
            }

            if (rectsOverlap(player.x, player.y, player.width, player.height, p.x, p.y, 0.85f, 0.85f)) {
                iter.remove()
                applyPowerUp(p.kind)
            }
        }
    }

    private fun applyPowerUp(kind: PowerUpKind) {
        audio.play(SoundEffect.POWER_UP)
        addScore(1000, player.x, player.y - 0.4f, Color(0xFF75EA68))
        when (kind) {
            PowerUpKind.SUPER_MUSHROOM -> {
                if (player.powerState == PowerState.SMALL) {
                    val newHeight = 1.45f
                    val deltaH = newHeight - player.height
                    player = player.copy(
                        y = player.y - deltaH,
                        height = newHeight,
                        powerState = PowerState.BIG
                    )
                }
            }
            PowerUpKind.FIRE_FLOWER -> {
                val newHeight = 1.45f
                val deltaH = newHeight - player.height
                player = player.copy(
                    y = player.y - deltaH,
                    height = newHeight,
                    powerState = PowerState.FIRE
                )
            }
        }
    }

    private fun updateFireballs(dt: Float) {
        val iter = fireballs.listIterator()
        while (iter.hasNext()) {
            val f = iter.next()
            val life = f.life - dt
            if (life <= 0f) {
                iter.remove()
                continue
            }
            val nx = f.x + f.vx * dt
            if (nx < 0f || nx > cols || collidesSolid(nx, f.y, 0.38f, 0.38f)) {
                spawnParticles(f.x, f.y, Color(0xFFFF7043), 5)
                iter.remove()
                continue
            }
            var vy = min(14f, f.vy + GRAVITY * 0.8f * dt)
            var ny = f.y + vy * dt
            if (collidesSolid(nx, ny, 0.38f, 0.38f)) {
                if (vy > 0f) {
                    val bottomRow = ((ny + 0.38f) - 0.001f).toInt()
                    ny = bottomRow - 0.38f - 0.001f
                    vy = -9.2f
                } else {
                    spawnParticles(nx, ny, Color(0xFFFF7043), 5)
                    iter.remove()
                    continue
                }
            }
            if (ny > rows) {
                iter.remove()
                continue
            }

            // Check enemy hits
            var hitEnemy = false
            for (i in enemies.indices) {
                val e = enemies[i]
                if (!e.alive || e.squishedTimer >= 0f) continue
                if (rectsOverlap(nx, ny, 0.38f, 0.38f, e.x, e.y, e.width, e.height)) {
                    enemies[i] = e.copy(alive = false)
                    addScore(200, e.x, e.y, Color(0xFFFF9B19))
                    spawnParticles(e.x + 0.4f, e.y + 0.4f, Color(0xFFFF9B19), 7)
                    audio.play(SoundEffect.STOMP)
                    hitEnemy = true
                    break
                }
            }
            if (hitEnemy) {
                iter.remove()
            } else {
                iter.set(f.copy(x = nx, y = ny, vy = vy, life = life))
            }
        }
    }

    private fun updateEnemies(dt: Float) {
        for (i in enemies.indices) {
            var e = enemies[i]
            if (!e.alive) continue

            if (e.squishedTimer >= 0f) {
                val rem = e.squishedTimer - dt
                enemies[i] = if (rem <= 0f) e.copy(alive = false) else e.copy(squishedTimer = rem)
                continue
            }

            // Only simulate enemies near or inside active camera region
            if (abs(e.x - player.x) > max(22f, viewportCols / 2f + 4f)) continue

            var vx = e.vx
            var vy = min(16f, e.vy + GRAVITY * dt)
            var nx = e.x + vx * dt

            if (nx < 0f || nx + e.width > cols || collidesSolid(nx, e.y, e.width, e.height)) {
                vx = -vx
                nx = e.x
                if (e.shellState == ShellState.SLIDING_SHELL) {
                    audio.play(SoundEffect.BLOCK_BUMP)
                }
            } else if (e.shellState == ShellState.WALKING && e.vy == 0f) {
                // Reverse at cliff edges for walking patrols when safe
                val probeX = if (vx > 0f) nx + e.width else nx
                val probeCol = probeX.toInt().coerceIn(0, cols - 1)
                val belowRow = (e.y + e.height + 0.15f).toInt()
                if (belowRow in 0 until rows && !isSolid(tiles[probeCol][belowRow])) {
                    vx = -vx
                    nx = e.x
                }
            }

            var ny = e.y + vy * dt
            if (collidesSolid(nx, ny, e.width, e.height)) {
                if (vy > 0f) {
                    val bottomRow = ((ny + e.height) - 0.001f).toInt()
                    ny = bottomRow - e.height - 0.001f
                    vy = 0f
                }
            }

            if (ny > rows + 1f || touchesLava(nx, ny, e.width, e.height)) {
                enemies[i] = e.copy(alive = false)
                continue
            }

            e = e.copy(x = nx, y = ny, vx = vx, vy = vy)

            // Sliding shell knocks out other enemies
            if (e.shellState == ShellState.SLIDING_SHELL) {
                for (j in enemies.indices) {
                    if (i == j) continue
                    val other = enemies[j]
                    if (!other.alive || other.squishedTimer >= 0f) continue
                    if (rectsOverlap(e.x, e.y, e.width, e.height, other.x, other.y, other.width, other.height)) {
                        enemies[j] = other.copy(alive = false)
                        addScore(200, other.x, other.y, Color(0xFFFBD000))
                        spawnParticles(other.x + 0.4f, other.y + 0.4f, Color(0xFF75EA68), 6)
                        audio.play(SoundEffect.SHELL_KICK)
                    }
                }
            }

            // Player vs Enemy collision
            if (rectsOverlap(player.x, player.y, player.width, player.height, e.x, e.y, e.width, e.height)) {
                val playerBottom = player.y + player.height
                val isStomp = player.vy > 0.5f && playerBottom - player.vy * dt <= e.y + 0.45f

                if (e.kind == EnemyKind.SHELLBACK && e.shellState == ShellState.IDLE_SHELL) {
                    val kickDir = if (player.x + player.width * 0.5f < e.x + e.width * 0.5f) 1f else -1f
                    e = e.copy(
                        shellState = ShellState.SLIDING_SHELL,
                        vx = kickDir * 11.5f,
                        x = e.x + kickDir * 0.25f
                    )
                    if (isStomp) {
                        player = player.copy(vy = -9.5f)
                    }
                    addScore(150, e.x, e.y, Color(0xFF75EA68))
                    audio.play(SoundEffect.SHELL_KICK)
                } else if (isStomp) {
                    stompCombo += 1
                    val pts = 100 * stompCombo
                    player = player.copy(vy = -10.5f)
                    if (e.kind == EnemyKind.SHROOMLING) {
                        e = e.copy(vx = 0f, squishedTimer = 0.35f)
                        addScore(pts, e.x, e.y, Color.White)
                        audio.play(SoundEffect.STOMP)
                    } else {
                        e = e.copy(
                            shellState = ShellState.IDLE_SHELL,
                            vx = 0f,
                            height = 0.78f,
                            y = e.y + 0.1f
                        )
                        addScore(pts, e.x, e.y, Color(0xFF75EA68))
                        audio.play(SoundEffect.STOMP)
                    }
                } else if (player.invulnTimer <= 0f) {
                    hurtPlayer()
                }
            }

            enemies[i] = e
        }
    }

    private fun hurtPlayer() {
        if (player.powerState != PowerState.SMALL) {
            val newHeight = 0.92f
            val delta = player.height - newHeight
            player = player.copy(
                y = player.y + delta,
                height = newHeight,
                powerState = PowerState.SMALL,
                invulnTimer = 1.8f,
                vy = -6f
            )
            audio.play(SoundEffect.SHRINK)
        } else {
            triggerDeath()
        }
    }

    private fun triggerDeath() {
        if (phase == GamePhase.DYING) return
        phase = GamePhase.DYING
        dyingTimer = 1.1f
        player = player.copy(vx = 0f, vy = -11f)
        audio.play(SoundEffect.GAME_OVER)
    }

    private fun checkCoinPickups() {
        val left = player.x.toInt().coerceIn(0, cols - 1)
        val right = (player.x + player.width).toInt().coerceIn(0, cols - 1)
        val top = player.y.toInt().coerceIn(0, rows - 1)
        val bottom = (player.y + player.height).toInt().coerceIn(0, rows - 1)
        for (c in left..right) {
            for (r in top..bottom) {
                val key = GameWorldSnapshot.tileKey(c, r)
                if (coinPickups.remove(key)) {
                    coins += 1
                    addScore(100, c.toFloat(), r.toFloat(), Color(0xFFFBD000))
                    audio.play(SoundEffect.COIN)
                }
            }
        }
    }

    private fun checkFlagpole() {
        val left = player.x.toInt().coerceIn(0, cols - 1)
        val right = (player.x + player.width).toInt().coerceIn(0, cols - 1)
        val top = player.y.toInt().coerceIn(0, rows - 1)
        val bottom = (player.y + player.height).toInt().coerceIn(0, rows - 1)
        for (c in left..right) {
            for (r in top..bottom) {
                if (tiles[c][r] == TileKind.FLAG_POLE || tiles[c][r] == TileKind.FLAG_TOP) {
                    val timeBonus = timeRemaining * 25
                    val finalScore = score + timeBonus
                    score = finalScore
                    val stars = when {
                        finalScore >= parsed.definition.threeStarScore -> 3
                        finalScore >= parsed.definition.twoStarScore -> 2
                        else -> 1
                    }
                    clearResult = StageClearResult(
                        stageId = parsed.definition.stageId,
                        world = parsed.definition.world,
                        stage = parsed.definition.stage,
                        score = finalScore,
                        coins = coins,
                        timeBonus = timeBonus,
                        stars = stars
                    )
                    phase = GamePhase.STAGE_CLEAR
                    audio.play(SoundEffect.STAGE_CLEAR)
                    return
                }
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val pt = pIter.next()
            val rem = pt.life - dt
            if (rem <= 0f) pIter.remove()
            else pIter.set(
                pt.copy(
                    x = pt.x + pt.vx * dt,
                    y = pt.y + pt.vy * dt,
                    vy = pt.vy + GRAVITY * 0.7f * dt,
                    life = rem
                )
            )
        }

        val popIter = popups.listIterator()
        while (popIter.hasNext()) {
            val pop = popIter.next()
            val rem = pop.life - dt
            if (rem <= 0f) popIter.remove()
            else popIter.set(pop.copy(y = pop.y - 1.4f * dt, life = rem))
        }

        val coinIter = coinEffects.listIterator()
        while (coinIter.hasNext()) {
            val ce = coinIter.next()
            val rem = ce.life - dt
            if (rem <= 0f) coinIter.remove()
            else coinIter.set(ce.copy(y = ce.y + ce.vy * dt, vy = ce.vy + 22f * dt, life = rem))
        }

        val bumpIter = bumpedBlocks.listIterator()
        while (bumpIter.hasNext()) {
            val b = bumpIter.next()
            val rem = b.timer - dt
            if (rem <= 0f) bumpIter.remove()
            else bumpIter.set(b.copy(timer = rem))
        }
    }

    private fun addScore(points: Int, x: Float, y: Float, color: Color) {
        score += points
        popups.add(FloatingPopup(x, y, "+$points", color))
    }

    private fun spawnBrickDebris(col: Int, row: Int) {
        val cx = col + 0.5f
        val cy = row + 0.5f
        val c = Color(0xFFC84C0C)
        particles.add(ParticleEntity(cx - 0.2f, cy - 0.2f, -3.5f, -9f, c))
        particles.add(ParticleEntity(cx + 0.2f, cy - 0.2f, 3.5f, -9f, c))
        particles.add(ParticleEntity(cx - 0.2f, cy + 0.2f, -2.5f, -6f, c))
        particles.add(ParticleEntity(cx + 0.2f, cy + 0.2f, 2.5f, -6f, c))
    }

    private fun spawnParticles(x: Float, y: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * 6.28f
            particles.add(
                ParticleEntity(
                    x = x,
                    y = y,
                    vx = kotlin.math.cos(angle) * 4.5f,
                    vy = kotlin.math.sin(angle) * 4.5f - 3f,
                    color = color,
                    life = 0.4f
                )
            )
        }
    }

    private fun collidesSolid(x: Float, y: Float, w: Float, h: Float): Boolean {
        val left = x.toInt().coerceAtLeast(0)
        val right = (x + w - 0.001f).toInt().coerceAtMost(cols - 1)
        val top = y.toInt().coerceAtLeast(0)
        val bottom = (y + h - 0.001f).toInt().coerceAtMost(rows - 1)
        for (c in left..right) {
            for (r in top..bottom) {
                if (isSolid(tiles[c][r])) return true
            }
        }
        return false
    }

    private fun touchesLava(x: Float, y: Float, w: Float, h: Float): Boolean {
        val left = x.toInt().coerceAtLeast(0)
        val right = (x + w - 0.001f).toInt().coerceAtMost(cols - 1)
        val top = y.toInt().coerceAtLeast(0)
        val bottom = (y + h - 0.001f).toInt().coerceAtMost(rows - 1)
        for (c in left..right) {
            for (r in top..bottom) {
                if (tiles[c][r] == TileKind.LAVA) return true
            }
        }
        return false
    }

    private fun isSolid(kind: TileKind): Boolean = when (kind) {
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

    private fun isInteractiveBlock(kind: TileKind): Boolean = when (kind) {
        TileKind.BRICK,
        TileKind.QUESTION_COIN,
        TileKind.QUESTION_POWERUP -> true
        else -> false
    }

    private fun rectsOverlap(
        ax: Float,
        ay: Float,
        aw: Float,
        ah: Float,
        bx: Float,
        by: Float,
        bw: Float,
        bh: Float
    ): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }
}
