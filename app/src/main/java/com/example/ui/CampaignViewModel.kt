/**
 * @file CampaignViewModel.kt
 * @brief ViewModel partagé : progression, records et préférences audio (stockage local).
 */
package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroAudioEngine
import com.example.data.LocalProgressRepository
import com.example.data.StageRecord
import com.example.data.UiState
import com.example.data.UserProgress
import com.example.game.StageClearResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * @brief ViewModel de la campagne, partagé par la carte, le jeu et l'écran Records.
 *
 * @param repository  Dépôt local de la progression.
 * @param audioEngine Moteur audio rétro, synchronisé avec la préférence « son ».
 */
class CampaignViewModel(
    private val repository: LocalProgressRepository,
    val audioEngine: RetroAudioEngine
) : ViewModel() {

    private val _syncMessage = MutableStateFlow<String?>(null)

    /** @brief Message d'erreur de sauvegarde à afficher (null si aucun). */
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    /** @brief Progression globale du joueur. */
    val userProgress: StateFlow<UiState<UserProgress>> = repository.observeUserProgress()
        .onEach { audioEngine.soundEnabled = it.soundEnabled }
        .asUiState("Failed to load progress")

    /** @brief Records par niveau (niveaux terminés uniquement). */
    val stageRecords: StateFlow<UiState<Map<String, StageRecord>>> = repository.observeStageRecords()
        .asUiState("Failed to load records")

    /**
     * @brief Active ou coupe les effets sonores et sauvegarde le choix.
     * @param enabled true pour activer le son.
     */
    fun toggleSound(enabled: Boolean) {
        audioEngine.soundEnabled = enabled
        viewModelScope.launch {
            repository.setSoundEnabled(enabled).onFailure { err ->
                Log.w(TAG, "Could not save audio setting", err)
                _syncMessage.value = "Could not save audio setting"
            }
        }
    }

    /**
     * @brief Sauvegarde la réussite d'un niveau.
     * @param result Résultat fourni par le moteur de jeu.
     */
    fun saveStageClear(result: StageClearResult) {
        viewModelScope.launch {
            _syncMessage.value = null
            repository.recordStageClear(result).onFailure { err ->
                Log.w(TAG, "Could not save stage ${result.stageId}", err)
                _syncMessage.value = "Save failed: ${err.localizedMessage ?: "unknown error"}"
            }
        }
    }

    /** @brief Efface le message d'erreur affiché. */
    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    /**
     * @brief Convertit un flux de données en StateFlow d'UiState.
     * @param errorMessage Message affiché si la lecture échoue.
     * @return StateFlow démarrant à UiState.Loading.
     */
    private fun <T> Flow<T>.asUiState(errorMessage: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                Log.w(TAG, errorMessage, error)
                emit(UiState.Error(error.localizedMessage ?: errorMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "CampaignVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
