package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.game.PixelSprites
import com.example.ui.theme.ArcadeRed
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.PipeEmerald
import com.example.ui.theme.PipeEmeraldDark
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.WarmWhite
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope
        )
    }

    var animClock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
            last = now
            animClock += dt
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepSlate, Color(0xFF161D36), Color(0xFF0D101B))
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Animated 16-bit Pixel Art Diorama Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, CoinGold.copy(alpha = 0.7f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(SkyCerulean, Color(0xFF8CC5FF))
                        )
                    )
                    val tile = size.height / 7f
                    // Scrolling clouds
                    val cloudOffset = ((animClock * 24f) % (size.width + 160f)) - 80f
                    drawCloud(Offset(cloudOffset, tile * 1.1f), tile * 0.9f)
                    drawCloud(Offset((cloudOffset + size.width * 0.55f) % (size.width + 120f) - 60f, tile * 1.9f), tile * 0.75f)

                    // Ground
                    val groundTop = size.height - tile * 1.5f
                    drawRect(color = Color(0xFFC84C0C), topLeft = Offset(0f, groundTop), size = Size(size.width, tile * 1.5f))
                    drawRect(color = PipeEmerald, topLeft = Offset(0f, groundTop), size = Size(size.width, tile * 0.35f))

                    // Brick + Question blocks
                    val blockY = groundTop - tile * 2.5f
                    val startX = size.width * 0.22f
                    val qSprite = if ((animClock * 3f).toInt() % 2 == 0) PixelSprites.questionBlock1 else PixelSprites.questionBlock2
                    drawImage(
                        image = PixelSprites.brickBlock,
                        dstOffset = IntOffset(startX.roundToInt(), blockY.roundToInt()),
                        dstSize = IntSize(tile.roundToInt(), tile.roundToInt()),
                        filterQuality = FilterQuality.None
                    )
                    drawImage(
                        image = qSprite,
                        dstOffset = IntOffset((startX + tile).roundToInt(), blockY.roundToInt()),
                        dstSize = IntSize(tile.roundToInt(), tile.roundToInt()),
                        filterQuality = FilterQuality.None
                    )
                    drawImage(
                        image = PixelSprites.brickBlock,
                        dstOffset = IntOffset((startX + tile * 2f).roundToInt(), blockY.roundToInt()),
                        dstSize = IntSize(tile.roundToInt(), tile.roundToInt()),
                        filterQuality = FilterQuality.None
                    )
                    // Mushroom peeking above ? block
                    val mushBob = abs(sin(animClock * 3f)) * (tile * 0.18f)
                    drawImage(
                        image = PixelSprites.superMushroom,
                        dstOffset = IntOffset((startX + tile).roundToInt(), (blockY - tile * 0.95f - mushBob).roundToInt()),
                        dstSize = IntSize(tile.roundToInt(), tile.roundToInt()),
                        filterQuality = FilterQuality.None
                    )

                    // Emerald Warp Pipe
                    val pipeX = size.width * 0.72f
                    val pipeH = tile * 1.8f
                    drawRect(color = PipeEmerald, topLeft = Offset(pipeX, groundTop - pipeH), size = Size(tile * 1.4f, pipeH))
                    drawRect(color = PipeEmeraldDark, topLeft = Offset(pipeX + tile * 1.0f, groundTop - pipeH), size = Size(tile * 0.4f, pipeH))
                    drawRect(color = PipeEmerald, topLeft = Offset(pipeX - 4f, groundTop - pipeH), size = Size(tile * 1.4f + 8f, tile * 0.48f))

                    // Jumping pixel hero
                    val jumpWave = abs(sin(animClock * 2.8f))
                    val heroY = groundTop - tile * 1.35f - jumpWave * tile * 1.4f
                    val heroSprite = if (jumpWave > 0.15f) PixelSprites.heroBigJumpR else PixelSprites.heroBigRunR
                    drawImage(
                        image = heroSprite,
                        dstOffset = IntOffset((size.width * 0.48f).roundToInt(), heroY.roundToInt()),
                        dstSize = IntSize((tile * 1.05f).roundToInt(), (tile * 1.35f).roundToInt()),
                        filterQuality = FilterQuality.None
                    )

                    // Spinning coin
                    val coinFrame = when ((animClock * 8f).toInt() % 3) {
                        0 -> PixelSprites.coinFrame1
                        1 -> PixelSprites.coinFrame2
                        else -> PixelSprites.coinFrame3
                    }
                    drawImage(
                        image = coinFrame,
                        dstOffset = IntOffset((size.width * 0.60f).roundToInt(), (blockY - tile * 0.2f).roundToInt()),
                        dstSize = IntSize((tile * 0.8f).roundToInt(), (tile * 0.8f).roundToInt()),
                        filterQuality = FilterQuality.None
                    )
                }
            }

            // Title & Description
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.sign_in_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = CoinGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.sign_in_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Feature highlights
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderPixel)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureRow(
                        icon = Icons.Filled.Gamepad,
                        tint = ArcadeRed,
                        text = "3 themed worlds, 9 stages, Mushrooms & Fire Flowers"
                    )
                    FeatureRow(
                        icon = Icons.Filled.CloudSync,
                        tint = PipeEmerald,
                        text = "Automatic cloud progress & star record sync"
                    )
                    FeatureRow(
                        icon = Icons.Filled.EmojiEvents,
                        tint = CoinGold,
                        text = "Live Global Leaderboard ranked by campaign score"
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = ArcadeRed.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ArcadeRed)
                ) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Visible Interactive Google Sign-In Button
            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading && !isCheckingAutoSignIn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcadeRed,
                    contentColor = WarmWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading || isCheckingAutoSignIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = WarmWhite,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = if (isCheckingAutoSignIn) "CHECKING SESSION..." else "SIGNING IN...",
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Text(
                        text = stringResource(R.string.sign_in_button),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = SurfaceElevated,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = WarmWhite
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCloud(origin: Offset, unit: Float) {
    val c = Color.White.copy(alpha = 0.92f)
    drawCircle(c, radius = unit * 0.45f, center = Offset(origin.x, origin.y))
    drawCircle(c, radius = unit * 0.55f, center = Offset(origin.x + unit * 0.5f, origin.y - unit * 0.15f))
    drawCircle(c, radius = unit * 0.42f, center = Offset(origin.x + unit * 1.0f, origin.y))
}
