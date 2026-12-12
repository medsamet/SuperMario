package com.example.data

import android.content.Context
import com.example.R
import com.example.game.LevelCatalog
import com.example.game.StageClearResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.max

class GameCloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDisplayName(raw: String?, uid: String): String {
        val trimmed = raw?.trim().orEmpty()
        val safe = if (trimmed.isNotBlank()) trimmed else "Player_${uid.take(4)}"
        return safe.take(50)
    }

    private fun sanitizePhotoUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isNotBlank()) trimmed.take(500) else null
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val userPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch." }

            val userRef = db.collection("users").document(uid)
            val lbRef = db.collection("leaderboard").document(uid)
            val userSnap = userRef.get().await()
            val lbSnap = lbRef.get().await()

            val safeName = sanitizeDisplayName(user.displayName, uid)
            val safePhoto = sanitizePhotoUrl(user.photoUrl?.toString())
            val batch = db.batch()
            var hasWrites = false

            if (!userSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "totalScore" to 0L,
                    "totalCoins" to 0L,
                    "totalStars" to 0,
                    "unlockedWorld" to 1,
                    "unlockedStage" to 1,
                    "soundEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(userRef, payload)
                hasWrites = true
            }

            if (!lbSnap.exists()) {
                val lbPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "totalScore" to 0L,
                    "totalStars" to 0,
                    "highestWorld" to 1,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(lbRef, lbPayload)
                hasWrites = true
            }

            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeUserProgress(userId: String): Flow<UserProgress?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$userId"
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeStageRecords(userId: String): Flow<Map<String, StageRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "users/$userId/stageRecords"
        db.collection("users").document(userId).collection("stageRecords")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associateBy { it.stageId }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User ID mismatch" }
        val path = "leaderboard"
        db.collection("leaderboard")
            .whereGreaterThanOrEqualTo("totalScore", 0L)
            .orderBy("totalScore", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun setSoundEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            db.collection("users").document(userId).update(
                mapOf(
                    "soundEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStageClear(
        userId: String,
        displayName: String?,
        photoUrl: String?,
        result: StageClearResult
    ): Result<Unit> {
        val path = "users/$userId/stageRecords/${result.stageId}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(result.stageId.matches(Regex("^[1-3]-[1-3]$"))) { "Invalid stageId" }

            val userRef = db.collection("users").document(uid)
            val stageRef = userRef.collection("stageRecords").document(result.stageId)
            val lbRef = db.collection("leaderboard").document(uid)

            val userSnap = userRef.get().await()
            val lbSnap = lbRef.get().await()
            val allStagesSnap = userRef.collection("stageRecords").get().await()

            val existingRecords = allStagesSnap.toObjects(StageRecord::class.java)
                .associateBy { it.stageId }
                .toMutableMap()

            val existingStage = existingRecords[result.stageId]
            val clampedScore = result.score.toLong().coerceIn(0L, 10_000_000L)
            val clampedCoins = result.coins.toLong().coerceIn(0L, 9999L)
            val clampedStars = result.stars.coerceIn(1, 3)

            val newBestScore = max(existingStage?.bestScore ?: 0L, clampedScore)
            val newBestCoins = max(existingStage?.bestCoins ?: 0L, clampedCoins)
            val newBestStars = max(existingStage?.stars ?: 0, clampedStars)

            existingRecords[result.stageId] = StageRecord(
                userId = uid,
                stageId = result.stageId,
                bestScore = newBestScore,
                bestCoins = newBestCoins,
                stars = newBestStars
            )

            val totalScore = existingRecords.values.sumOf { it.bestScore }.coerceIn(0L, 100_000_000L)
            val totalCoins = existingRecords.values.sumOf { it.bestCoins }.coerceIn(0L, 1_000_000L)
            val totalStars = existingRecords.values.sumOf { it.stars }.coerceIn(0, 27)

            val currentUserDoc = if (userSnap.exists()) userSnap.toObject(UserProgress::class.java) else null
            val curWorld = currentUserDoc?.unlockedWorld ?: 1
            val curStage = currentUserDoc?.unlockedStage ?: 1
            val nextPair = LevelCatalog.getNextStage(result.world, result.stage)
            val (newWorld, newStage) = if (nextPair != null) {
                val curLinear = (curWorld - 1) * 3 + curStage
                val nextLinear = (nextPair.first - 1) * 3 + nextPair.second
                if (nextLinear > curLinear) nextPair else (curWorld to curStage)
            } else {
                curWorld to curStage
            }

            val safeName = sanitizeDisplayName(displayName, uid)
            val safePhoto = sanitizePhotoUrl(photoUrl)

            val batch = db.batch()

            if (existingStage == null) {
                batch.set(
                    stageRef,
                    mapOf(
                        "userId" to uid,
                        "stageId" to result.stageId,
                        "bestScore" to newBestScore,
                        "bestCoins" to newBestCoins,
                        "stars" to newBestStars,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    stageRef,
                    mapOf(
                        "bestScore" to newBestScore,
                        "bestCoins" to newBestCoins,
                        "stars" to newBestStars,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (!userSnap.exists()) {
                val createProfile = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "totalScore" to totalScore,
                    "totalCoins" to totalCoins,
                    "totalStars" to totalStars,
                    "unlockedWorld" to newWorld.coerceIn(1, 3),
                    "unlockedStage" to newStage.coerceIn(1, 3),
                    "soundEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(userRef, createProfile)
            } else {
                val updateProfile = mapOf(
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "totalScore" to totalScore,
                    "totalCoins" to totalCoins,
                    "totalStars" to totalStars,
                    "unlockedWorld" to newWorld.coerceIn(1, 3),
                    "unlockedStage" to newStage.coerceIn(1, 3),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.update(userRef, updateProfile)
            }

            if (!lbSnap.exists()) {
                val createLb = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "totalScore" to totalScore,
                    "totalStars" to totalStars,
                    "highestWorld" to newWorld.coerceIn(1, 3),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(lbRef, createLb)
            } else {
                val updateLb = mapOf(
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "totalScore" to totalScore,
                    "totalStars" to totalStars,
                    "highestWorld" to newWorld.coerceIn(1, 3),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.update(lbRef, updateLb)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
