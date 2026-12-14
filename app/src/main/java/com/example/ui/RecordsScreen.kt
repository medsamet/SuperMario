/**
 * @file RecordsScreen.kt
 * @brief Écran « Records » : meilleurs résultats locaux par niveau.
 *
 * Remplace l'ancien classement mondial Firestore (v1.0.0).
 */
package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.MAX_TOTAL_STARS
import com.example.data.StageRecord
import com.example.data.UiState
import com.example.data.UserProgress
import com.example.game.LevelCatalog
import com.example.game.StageDefinition
import com.example.ui.theme.ArcadeRed
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DeepSlate
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.WarmWhite

/**
 * @brief Affiche les totaux et, pour chacun des 15 niveaux, le meilleur score,
 *        les pièces et les étoiles obtenus sur cet appareil.
 * @param viewModel ViewModel de la campagne.
 * @param onBack    Retour à la carte du monde.
 */
@Composable
fun RecordsScreen(
    viewModel: CampaignViewModel,
    onBack: () -> Unit
) {
    val recordsState by viewModel.stageRecords.collectAsStateWithLifecycle()
    val progressState by viewModel.userProgress.collectAsStateWithLifecycle()
    val progress = (progressState as? UiState.Success)?.data

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepSlate, Color(0xFF141A2E))))
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("records_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_desc),
                        tint = WarmWhite
                    )
                }
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = CoinGold,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = stringResource(R.string.records_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = CoinGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.size(12.dp))

            when (val state = recordsState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = CoinGold)
                    }
                }
                is UiState.Error -> {
                    Surface(
                        color = ArcadeRed.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ArcadeRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = WarmWhite,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { TotalsCard(progress) }
                        items(LevelCatalog.stages, key = { it.stageId }) { def ->
                            StageRecordRow(stage = def, record = state.data[def.stageId])
                        }
                    }
                }
            }
        }
    }
}

/**
 * @brief Carte des totaux (score, pièces, étoiles).
 * @param progress Progression courante, ou null pendant le chargement.
 */
@Composable
private fun TotalsCard(progress: UserProgress?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TotalCell("SCORE", "${progress?.totalScore ?: 0}", WarmWhite)
            TotalCell("COINS", "${progress?.totalCoins ?: 0}", CoinGold)
            TotalCell("STARS", "${progress?.totalStars ?: 0}/$MAX_TOTAL_STARS", CoinGold)
        }
    }
}

/**
 * @brief Cellule libellé + valeur des totaux.
 * @param label Libellé affiché.
 * @param value Valeur affichée.
 * @param color Couleur de la valeur.
 */
@Composable
private fun TotalCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

/**
 * @brief Ligne de record d'un niveau ; « — » s'il n'a jamais été terminé.
 * @param stage  Définition du niveau.
 * @param record Record du niveau, ou null.
 */
@Composable
private fun StageRecordRow(stage: StageDefinition, record: StageRecord?) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("record_row_${stage.stageId}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, if (record != null) stage.theme.accentColor.copy(alpha = 0.6f) else BorderPixel)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STAGE ${stage.stageId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoinGold
                )
                Text(
                    text = stage.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = WarmWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val stars = record?.stars ?: 0
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = null,
                            tint = if (i <= stars) CoinGold else MutedSlate.copy(alpha = 0.5f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "  Coins ${record?.bestCoins ?: "—"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
            Text(
                text = record?.bestScore?.toString() ?: "—",
                style = MaterialTheme.typography.headlineSmall,
                color = if (record != null) WarmWhite else MutedSlate
            )
        }
    }
}
