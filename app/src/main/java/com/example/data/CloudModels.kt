package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProgress(
    val userId: String = "",
    val displayName: String = "Player",
    val photoUrl: String? = null,
    val totalScore: Long = 0L,
    val totalCoins: Long = 0L,
    val totalStars: Int = 0,
    val unlockedWorld: Int = 1,
    val unlockedStage: Int = 1,
    val soundEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StageRecord(
    val userId: String = "",
    val stageId: String = "",
    val bestScore: Long = 0L,
    val bestCoins: Long = 0L,
    val stars: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    val userId: String = "",
    val displayName: String = "Player",
    val photoUrl: String? = null,
    val totalScore: Long = 0L,
    val totalStars: Int = 0,
    val highestWorld: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
