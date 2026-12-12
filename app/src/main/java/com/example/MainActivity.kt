package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.RetroAudioEngine
import com.example.auth.signOutUser
import com.example.data.GameCloudRepository
import com.example.ui.AuthScreen
import com.example.ui.CampaignViewModel
import com.example.ui.GameScreen
import com.example.ui.LeaderboardScreen
import com.example.ui.WorldMapScreen
import com.example.ui.theme.PixelPlungeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

private const val ROUTE_WORLD_MAP = "world_map"
private const val ROUTE_LEADERBOARD = "leaderboard"
private const val ROUTE_GAME = "game/{world}/{stage}"

class MainActivity : ComponentActivity() {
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

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(
            onAuthSuccess = { /* AuthStateListener updates currentUser automatically */ }
        )
    } else {
        key(user.uid) {
            AuthenticatedApp(
                currentUserId = user.uid,
                displayName = user.displayName,
                photoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    displayName: String?,
    photoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val audioEngine = remember(currentUserId) { RetroAudioEngine() }

    DisposableEffect(audioEngine) {
        onDispose { audioEngine.release() }
    }

    val campaignViewModel: CampaignViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CampaignViewModel(
                    repository = GameCloudRepository(db),
                    currentUserId = currentUserId,
                    displayName = displayName,
                    photoUrl = photoUrl,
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
                onOpenLeaderboard = {
                    navController.navigate(ROUTE_LEADERBOARD)
                },
                onSignOut = {
                    signOutUser(credentialManager, scope)
                }
            )
        }

        composable(ROUTE_LEADERBOARD) {
            LeaderboardScreen(
                viewModel = campaignViewModel,
                currentUserId = currentUserId,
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
