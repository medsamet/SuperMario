package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RetroAudioEngine
import com.example.data.GameCloudRepository
import com.example.data.LeaderboardEntry
import com.example.data.StageRecord
import com.example.data.UiState
import com.example.data.UserProgress
import com.example.game.StageClearResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CampaignViewModel(
    private val repository: GameCloudRepository,
    private val currentUserId: String,
    private val displayName: String?,
    private val photoUrl: String?,
    val audioEngine: RetroAudioEngine
) : ViewModel() {

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    val userProgress: StateFlow<UiState<UserProgress>> = repository.observeUserProgress(currentUserId)
        .map<UserProgress?, UiState<UserProgress>> { progress ->
            val resolved = progress ?: UserProgress(
                userId = currentUserId,
                displayName = displayName?.takeIf { it.isNotBlank() } ?: "Player",
                photoUrl = photoUrl
            )
            audioEngine.soundEnabled = resolved.soundEnabled
            UiState.Success(resolved)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user progress", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val stageRecords: StateFlow<UiState<Map<String, StageRecord>>> = repository.observeStageRecords(currentUserId)
        .map<Map<String, StageRecord>, UiState<Map<String, StageRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing stage records", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load stage records"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val leaderboard: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard(currentUserId)
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing leaderboard", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load leaderboard"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        val currentUser = Firebase.auth.currentUser
        if (currentUser != null && currentUser.uid == currentUserId) {
            viewModelScope.launch {
                repository.ensureUserProfile(currentUser).onFailure { err ->
                    _syncMessage.value = "Offline mode: ${err.localizedMessage ?: "Cloud sync paused"}"
                }
            }
        }
    }

    fun toggleSound(enabled: Boolean) {
        audioEngine.soundEnabled = enabled
        viewModelScope.launch {
            repository.setSoundEnabled(currentUserId, enabled).onFailure { err ->
                _syncMessage.value = err.localizedMessage ?: "Could not save audio setting"
            }
        }
    }

    fun saveStageClear(result: StageClearResult) {
        viewModelScope.launch {
            _syncMessage.value = null
            repository.recordStageClear(
                userId = currentUserId,
                displayName = displayName,
                photoUrl = photoUrl,
                result = result
            ).onFailure { err ->
                _syncMessage.value = "Score sync issue: ${err.localizedMessage ?: "Retry later"}"
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    private companion object {
        const val TAG = "CampaignVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
