package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.StageRecord
import com.example.data.UiState
import com.example.data.UserProgress
import com.example.game.LevelCatalog
import com.example.game.StageDefinition
import com.example.game.WorldTheme
import com.example.ui.theme.ArcadeRed
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PipeEmerald
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.WarmWhite

@Composable
fun WorldMapScreen(
    viewModel: CampaignViewModel,
    onPlayStage: (Int, Int) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onSignOut: () -> Unit
) {
    val progressState by viewModel.userProgress.collectAsStateWithLifecycle()
    val recordsState by viewModel.stageRecords.collectAsStateWithLifecycle()
    val syncMessage by viewModel.syncMessage.collectAsStateWithLifecycle()

    val progress = (progressState as? UiState.Success)?.data
    val records = (recordsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(DeepSlate, Color(0xFF13192D)))
            )
            .safeDrawingPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWide = maxWidth >= 680.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    TopPlayerHeader(
                        progress = progress,
                        isLoading = progressState is UiState.Loading,
                        onToggleSound = { enabled -> viewModel.toggleSound(enabled) },
                        onOpenLeaderboard = onOpenLeaderboard,
                        onSignOut = onSignOut
                    )
                }

                if (syncMessage != null) {
                    item {
                        Surface(
                            color = CoinGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = syncMessage!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmWhite,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { viewModel.clearSyncMessage() },
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated)
                                ) {
                                    Text("OK")
                                }
                            }
                        }
                    }
                }

                if (progressState is UiState.Error) {
                    item {
                        Surface(
                            color = ArcadeRed.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ArcadeRed)
                        ) {
                            Text(
                                text = (progressState as UiState.Error).message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmWhite,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                items(WorldTheme.entries) { worldTheme ->
                    val worldStages = LevelCatalog.stages.filter { it.world == worldTheme.worldNumber }
                    WorldSectionCard(
                        theme = worldTheme,
                        stages = worldStages,
                        unlockedWorld = progress?.unlockedWorld ?: 1,
                        unlockedStage = progress?.unlockedStage ?: 1,
                        records = records,
                        isWide = isWide,
                        onPlayStage = onPlayStage
                    )
                }
            }
        }
    }
}

@Composable
private fun TopPlayerHeader(
    progress: UserProgress?,
    isLoading: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onSignOut: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderPixel)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (!progress?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = progress?.photoUrl,
                            contentDescription = "Player avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = ArcadeRed,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (progress?.displayName?.firstOrNull() ?: 'P').uppercase(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = WarmWhite
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.world_map_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = CoinGold
                        )
                        Text(
                            text = progress?.displayName ?: "Loading...",
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val soundOn = progress?.soundEnabled ?: true
                    IconButton(
                        onClick = { onToggleSound(!soundOn) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (soundOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                            contentDescription = stringResource(
                                if (soundOn) R.string.sound_on_desc else R.string.sound_off_desc
                            ),
                            tint = if (soundOn) PipeEmerald else MutedSlate
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.sign_out_button),
                            tint = MutedSlate
                        )
                    }
                }
            }

            if (isLoading && progress == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = CoinGold)
                    Text("Syncing cloud progress...", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatPill(
                        label = "SCORE",
                        value = "${progress?.totalScore ?: 0}",
                        accent = WarmWhite,
                        modifier = Modifier.weight(1f)
                    )
                    StatPill(
                        label = "STARS",
                        value = "${progress?.totalStars ?: 0}/27",
                        accent = CoinGold,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onOpenLeaderboard,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoinGold,
                            contentColor = DeepSlate
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("leaderboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Open Global Leaderboard",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("RANKS", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderPixel)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent)
        }
    }
}

@Composable
private fun WorldSectionCard(
    theme: WorldTheme,
    stages: List<StageDefinition>,
    unlockedWorld: Int,
    unlockedStage: Int,
    records: Map<String, StageRecord>,
    isWide: Boolean,
    onPlayStage: (Int, Int) -> Unit
) {
    val unlockedLinear = (unlockedWorld - 1) * 3 + unlockedStage

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.5.dp, theme.accentColor.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(theme.skyTop, theme.skyBottom.copy(alpha = 0.8f))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "WORLD ${theme.worldNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoinGold
                    )
                    Text(
                        text = theme.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = WarmWhite
                    )
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmWhite.copy(alpha = 0.85f)
                    )
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    stages.forEach { def ->
                        val stageLinear = (def.world - 1) * 3 + def.stage
                        val isUnlocked = stageLinear <= unlockedLinear
                        StageTileCard(
                            stage = def,
                            record = records[def.stageId],
                            unlocked = isUnlocked,
                            onPlay = { onPlayStage(def.world, def.stage) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    stages.forEach { def ->
                        val stageLinear = (def.world - 1) * 3 + def.stage
                        val isUnlocked = stageLinear <= unlockedLinear
                        StageTileCard(
                            stage = def,
                            record = records[def.stageId],
                            unlocked = isUnlocked,
                            onPlay = { onPlayStage(def.world, def.stage) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageTileCard(
    stage: StageDefinition,
    record: StageRecord?,
    unlocked: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (unlocked) {
                    Modifier.clickable(onClick = onPlay)
                } else {
                    Modifier
                }
            )
            .testTag("stage_card_${stage.stageId}"),
        color = if (unlocked) SurfaceElevated else Color(0xFF141826),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) stage.theme.accentColor.copy(alpha = 0.7f) else BorderPixel.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "STAGE ${stage.stageId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unlocked) CoinGold else MutedSlate
                )
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (unlocked) WarmWhite else MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val stars = record?.stars ?: 0
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = null,
                            tint = if (i <= stars) CoinGold else MutedSlate.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (record != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Best ${record.bestScore}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
            }

            if (unlocked) {
                Surface(
                    color = ArcadeRed,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "${stringResource(R.string.play_stage)} ${stage.stageId}",
                            tint = WarmWhite
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.stage_locked),
                    tint = MutedSlate.copy(alpha = 0.6f),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}
