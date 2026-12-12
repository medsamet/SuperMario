package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.UiState
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.InputState
import com.example.game.LevelCatalog
import com.example.game.PowerState
import com.example.ui.theme.ArcadeRed
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.LavaOrange
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PipeEmerald
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.WarmWhite

@Composable
fun GameScreen(
    world: Int,
    stage: Int,
    viewModel: CampaignViewModel,
    onExitToMap: () -> Unit,
    onNavigateStage: (Int, Int) -> Unit
) {
    val progressState by viewModel.userProgress.collectAsStateWithLifecycle()
    val soundEnabled = (progressState as? UiState.Success)?.data?.soundEnabled
        ?: viewModel.audioEngine.soundEnabled

    var restartToken by remember { mutableIntStateOf(0) }
    val stageDef = remember(world, stage) { LevelCatalog.getStage(world, stage) }
    val engine = remember(world, stage, restartToken) {
        GameEngine(stageDef, viewModel.audioEngine)
    }

    var snapshot by remember(engine) { mutableStateOf(engine.snapshot()) }
    var stageSaved by remember(engine) { mutableStateOf(false) }

    // Multi-touch & keyboard input state
    var touchLeft by remember { mutableStateOf(false) }
    var touchRight by remember { mutableStateOf(false) }
    var touchJump by remember { mutableStateOf(false) }
    var touchFire by remember { mutableStateOf(false) }

    var keyLeft by remember { mutableStateOf(false) }
    var keyRight by remember { mutableStateOf(false) }
    var keyJump by remember { mutableStateOf(false) }
    var keyFire by remember { mutableStateOf(false) }

    var prevJumpHeld by remember { mutableStateOf(false) }
    var prevFireHeld by remember { mutableStateOf(false) }

    BackHandler {
        if (snapshot.phase == GamePhase.PLAYING) {
            engine.togglePause()
            snapshot = engine.snapshot()
        } else {
            onExitToMap()
        }
    }

    LaunchedEffect(engine) {
        var lastNanos = withFrameNanos { it }
        var accumulator = 0f
        val fixedDt = 1f / 60f

        while (true) {
            val now = withFrameNanos { it }
            val frameDt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            accumulator += frameDt

            while (accumulator >= fixedDt) {
                val jumpHeld = touchJump || keyJump
                val fireHeld = touchFire || keyFire
                val input = InputState(
                    left = touchLeft || keyLeft,
                    right = touchRight || keyRight,
                    jumpHeld = jumpHeld,
                    jumpPressedEdge = jumpHeld && !prevJumpHeld,
                    firePressedEdge = fireHeld && !prevFireHeld
                )
                prevJumpHeld = jumpHeld
                prevFireHeld = fireHeld

                engine.step(fixedDt, input)
                accumulator -= fixedDt
            }

            val latest = engine.snapshot()
            snapshot = latest
            if (latest.phase == GamePhase.STAGE_CLEAR && !stageSaved) {
                latest.clearResult?.let { clearResult ->
                    stageSaved = true
                    viewModel.saveStageClear(clearResult)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate)
            .focusable()
            .onPreviewKeyEvent { ev ->
                val pressed = ev.type == KeyEventType.KeyDown
                when (ev.key) {
                    Key.DirectionLeft, Key.A -> {
                        keyLeft = pressed; true
                    }
                    Key.DirectionRight, Key.D -> {
                        keyRight = pressed; true
                    }
                    Key.Spacebar, Key.W, Key.DirectionUp -> {
                        keyJump = pressed; true
                    }
                    Key.Z, Key.J, Key.Enter -> {
                        keyFire = pressed; true
                    }
                    else -> false
                }
            }
    ) {
        // Full-bleed 16-bit Canvas
        GameCanvas(
            snapshot = snapshot,
            modifier = Modifier.fillMaxSize()
        )

        // Safe-area HUD & Ergonomic Multi-touch Controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Arcade HUD
            ArcadeTopHud(
                stageId = snapshot.stageId,
                score = snapshot.score,
                coins = snapshot.coins,
                timeRemaining = snapshot.timeRemaining,
                powerState = snapshot.player.powerState,
                soundEnabled = soundEnabled,
                onToggleSound = { viewModel.toggleSound(!soundEnabled) },
                onTogglePause = {
                    engine.togglePause()
                    snapshot = engine.snapshot()
                }
            )

            // Bottom Multi-touch Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // D-Pad Left / Right
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TouchGameButton(
                        isPressed = touchLeft,
                        onPressedChange = { touchLeft = it },
                        backgroundColor = SurfaceDark.copy(alpha = 0.72f),
                        borderColor = WarmWhite.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("control_left")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Move Left",
                            tint = WarmWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    TouchGameButton(
                        isPressed = touchRight,
                        onPressedChange = { touchRight = it },
                        backgroundColor = SurfaceDark.copy(alpha = 0.72f),
                        borderColor = WarmWhite.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("control_right")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Move Right",
                            tint = WarmWhite,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Action Buttons: Fireball (B) + Jump (A)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val hasFire = snapshot.player.powerState == PowerState.FIRE
                    TouchGameButton(
                        isPressed = touchFire,
                        onPressedChange = { touchFire = it },
                        backgroundColor = if (hasFire) LavaOrange.copy(alpha = 0.85f) else SurfaceDark.copy(alpha = 0.45f),
                        borderColor = if (hasFire) CoinGold else BorderPixel,
                        modifier = Modifier
                            .size(62.dp)
                            .testTag("control_fire")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Throw Fireball",
                            tint = if (hasFire) WarmWhite else MutedSlate.copy(alpha = 0.5f),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    TouchGameButton(
                        isPressed = touchJump,
                        onPressedChange = { touchJump = it },
                        backgroundColor = ArcadeRed.copy(alpha = 0.85f),
                        borderColor = CoinGold,
                        modifier = Modifier
                            .size(76.dp)
                            .testTag("control_jump")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = "Jump",
                            tint = WarmWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
        }

        // Overlays: Pause, Stage Clear, Game Over
        when (snapshot.phase) {
            GamePhase.PAUSED -> {
                PauseOverlay(
                    stageTitle = "${snapshot.stageId} ${snapshot.stageTitle}",
                    onResume = {
                        engine.togglePause()
                        snapshot = engine.snapshot()
                    },
                    onRetry = { restartToken++ },
                    onExit = onExitToMap
                )
            }
            GamePhase.STAGE_CLEAR -> {
                val result = snapshot.clearResult
                val nextStage = LevelCatalog.getNextStage(world, stage)
                if (result != null) {
                    StageClearOverlay(
                        stageTitle = "${snapshot.stageId} ${snapshot.stageTitle}",
                        score = result.score,
                        coins = result.coins,
                        timeBonus = result.timeBonus,
                        stars = result.stars,
                        hasNextStage = nextStage != null,
                        onNextStage = {
                            if (nextStage != null) {
                                onNavigateStage(nextStage.first, nextStage.second)
                            }
                        },
                        onRetry = { restartToken++ },
                        onExit = onExitToMap
                    )
                }
            }
            GamePhase.GAME_OVER -> {
                GameOverOverlay(
                    stageTitle = "${snapshot.stageId} ${snapshot.stageTitle}",
                    score = snapshot.score,
                    onRetry = { restartToken++ },
                    onExit = onExitToMap
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun ArcadeTopHud(
    stageId: String,
    score: Int,
    coins: Int,
    timeRemaining: Int,
    powerState: PowerState,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onTogglePause: () -> Unit
) {
    Surface(
        color = DeepSlate.copy(alpha = 0.78f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderPixel.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            HudStat("SCORE", score.toString().padStart(5, '0'), WarmWhite)
            HudStat("COINS", "x$coins", CoinGold)
            HudStat("STAGE", stageId, PipeEmerald)
            HudStat(
                "TIME",
                timeRemaining.toString(),
                if (timeRemaining <= 30) LavaOrange else WarmWhite
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = when (powerState) {
                        PowerState.SMALL -> SurfaceElevated
                        PowerState.BIG -> ArcadeRed
                        PowerState.FIRE -> LavaOrange
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = powerState.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmWhite,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                        contentDescription = stringResource(
                            if (soundEnabled) R.string.sound_on_desc else R.string.sound_off_desc
                        ),
                        tint = WarmWhite
                    )
                }
                IconButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Pause game",
                        tint = CoinGold
                    )
                }
            }
        }
    }
}

@Composable
private fun HudStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun TouchGameButton(
    isPressed: Boolean,
    onPressedChange: (Boolean) -> Unit,
    backgroundColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Press -> onPressedChange(true)
                        PointerEventType.Release -> onPressedChange(false)
                        PointerEventType.Exit -> onPressedChange(false)
                        else -> Unit
                    }
                }
            }
        },
        shape = CircleShape,
        color = if (isPressed) backgroundColor.copy(alpha = 0.98f) else backgroundColor,
        border = BorderStroke(if (isPressed) 3.dp else 2.dp, borderColor),
        shadowElevation = if (isPressed) 2.dp else 6.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun PauseOverlay(
    stageTitle: String,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(2.dp, CoinGold)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.paused_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = CoinGold
                )
                Text(
                    text = stageTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmWhite,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = PipeEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("resume_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.resume_button), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, BorderPixel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = WarmWhite)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.retry_button), color = WarmWhite, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.dp, BorderPixel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.world_map_button), color = MutedSlate, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StageClearOverlay(
    stageTitle: String,
    score: Int,
    coins: Int,
    timeBonus: Int,
    stars: Int,
    hasNextStage: Boolean,
    onNextStage: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(2.dp, PipeEmerald)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.stage_clear_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = CoinGold
                )
                Text(
                    text = stageTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmWhite
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = null,
                            tint = if (i <= stars) CoinGold else MutedSlate,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScoreLine("TOTAL SCORE", "$score")
                        ScoreLine("COINS", "$coins")
                        ScoreLine("TIME BONUS", "+$timeBonus")
                    }
                }
                if (hasNextStage) {
                    Button(
                        onClick = onNextStage,
                        colors = ButtonDefaults.buttonColors(containerColor = PipeEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("next_stage_button")
                    ) {
                        Text(stringResource(R.string.next_stage_button), style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, BorderPixel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.retry_button), color = WarmWhite, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.dp, BorderPixel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.world_map_button), color = MutedSlate, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    stageTitle: String,
    score: Int,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(2.dp, ArcadeRed)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.game_over_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = ArcadeRed
                )
                Text(
                    text = stageTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmWhite
                )
                Text(
                    text = "Score: $score",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CoinGold
                )
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.retry_button), style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.dp, BorderPixel),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.world_map_button), color = MutedSlate, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ScoreLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = CoinGold)
    }
}
