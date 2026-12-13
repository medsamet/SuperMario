/**
 * @file MainActivity.kt
 * @brief Point d'entrée de l'application et graphe de navigation.
 *
 * Depuis la v1.1.0 le jeu est 100 % hors-ligne : aucun écran de connexion,
 * la carte du monde s'ouvre directement.
 */
package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.RetroAudioEngine
import com.example.data.LocalProgressRepository
import com.example.data.progressDataStore
import com.example.ui.CampaignViewModel
import com.example.ui.GameScreen
import com.example.ui.RecordsScreen
import com.example.ui.WorldMapScreen
import com.example.ui.theme.PixelPlungeTheme

/** @brief Route de la carte du monde (écran d'accueil). */
private const val ROUTE_WORLD_MAP = "world_map"

/** @brief Route de l'écran des records locaux. */
private const val ROUTE_RECORDS = "records"

/** @brief Route d'un niveau, paramétrée par monde et niveau. */
private const val ROUTE_GAME = "game/{world}/{stage}"

/**
 * @brief Activité unique de l'application (Jetpack Compose).
 */
class MainActivity : ComponentActivity() {

    /**
     * @brief Initialise l'affichage bord à bord et le contenu Compose.
     * @param savedInstanceState État sauvegardé de l'activité.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelPlungeTheme {
                AppNavigation()
            }
        }
    }
}

/**
 * @brief Crée les dépendances (audio, ViewModel) et le graphe de navigation.
 */
@Composable
fun AppNavigation() {
    val audioEngine = remember { RetroAudioEngine() }

    DisposableEffect(audioEngine) {
        onDispose { audioEngine.release() }
    }

    val campaignViewModel: CampaignViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                CampaignViewModel(
                    repository = LocalProgressRepository(app.progressDataStore),
                    audioEngine = audioEngine
                )
            }
        }
    )

    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_WORLD_MAP
    ) {
        composable(ROUTE_WORLD_MAP) {
            WorldMapScreen(
                viewModel = campaignViewModel,
                onPlayStage = { world, stage ->
                    navController.navigate("game/$world/$stage")
                },
                onOpenRecords = {
                    navController.navigate(ROUTE_RECORDS)
                }
            )
        }

        composable(ROUTE_RECORDS) {
            RecordsScreen(
                viewModel = campaignViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = ROUTE_GAME,
            arguments = listOf(
                navArgument("world") { type = NavType.IntType },
                navArgument("stage") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val world = backStackEntry.arguments?.getInt("world") ?: 1
            val stage = backStackEntry.arguments?.getInt("stage") ?: 1
            GameScreen(
                world = world,
                stage = stage,
                viewModel = campaignViewModel,
                onExitToMap = {
                    navController.popBackStack(ROUTE_WORLD_MAP, inclusive = false)
                },
                onNavigateStage = { nextWorld, nextStage ->
                    navController.navigate("game/$nextWorld/$nextStage") {
                        popUpTo(ROUTE_WORLD_MAP) { inclusive = false }
                    }
                }
            )
        }
    }
}
