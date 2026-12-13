/**
 * @file LocalProgressRepository.kt
 * @brief Persistance locale de la progression avec Jetpack DataStore (Preferences).
 *
 * Remplace GameCloudRepository (Firestore) depuis la v1.1.0.
 * Toutes les données restent sur l'appareil ; aucune connexion réseau n'est requise.
 */
package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.LevelCatalog
import com.example.game.StageClearResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** @brief Nom du fichier DataStore sur l'appareil. */
private const val DATASTORE_NAME = "pixel_plunge_progress"

/** @brief Instance DataStore unique, attachée au contexte applicatif. */
val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(name = DATASTORE_NAME)

/**
 * @brief Dépôt local de la progression du joueur.
 *
 * Clés stockées :
 * - `unlocked_world`, `unlocked_stage` : déblocage courant ;
 * - `sound_enabled` : préférence audio ;
 * - `stage_<id>_score`, `stage_<id>_coins`, `stage_<id>_stars` : record de chaque niveau.
 *
 * @param dataStore DataStore Preferences utilisé pour la persistance.
 */
class LocalProgressRepository(private val dataStore: DataStore<Preferences>) {

    /** @brief Clés DataStore. */
    private object Keys {
        val UNLOCKED_WORLD = intPreferencesKey("unlocked_world")
        val UNLOCKED_STAGE = intPreferencesKey("unlocked_stage")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")

        /** @brief Clé du meilleur score d'un niveau. */
        fun score(stageId: String) = longPreferencesKey("stage_${stageId}_score")

        /** @brief Clé du meilleur nombre de pièces d'un niveau. */
        fun coins(stageId: String) = longPreferencesKey("stage_${stageId}_coins")

        /** @brief Clé des étoiles d'un niveau. */
        fun stars(stageId: String) = intPreferencesKey("stage_${stageId}_stars")
    }

    /**
     * @brief Flux des préférences ; une erreur de lecture disque renvoie un état vide.
     */
    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    /**
     * @brief Observe les records de tous les niveaux déjà terminés.
     * @return Flux d'une table stageId → record (niveaux jamais terminés absents).
     */
    fun observeStageRecords(): Flow<Map<String, StageRecord>> = safeData.map(::readRecords)

    /**
     * @brief Observe la progression globale (totaux, déblocage, son).
     * @return Flux de la progression agrégée.
     */
    fun observeUserProgress(): Flow<UserProgress> = safeData.map { prefs ->
        ProgressRules.buildProgress(
            records = readRecords(prefs),
            unlockedWorld = prefs[Keys.UNLOCKED_WORLD] ?: 1,
            unlockedStage = prefs[Keys.UNLOCKED_STAGE] ?: 1,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true
        )
    }

    /**
     * @brief Enregistre la préférence audio.
     * @param enabled true pour activer les effets sonores.
     * @return Succès, ou l'exception d'écriture.
     */
    suspend fun setSoundEnabled(enabled: Boolean): Result<Unit> = runCatching {
        dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
        Unit
    }

    /**
     * @brief Enregistre la réussite d'un niveau (transaction atomique).
     *
     * Met à jour le record du niveau et débloque le niveau suivant si besoin.
     *
     * @param result Résultat du niveau réussi.
     * @return Succès, ou l'exception (identifiant invalide, erreur disque).
     */
    suspend fun recordStageClear(result: StageClearResult): Result<Unit> = runCatching {
        require(ProgressRules.isValidStageId(result.stageId)) { "Invalid stageId: ${result.stageId}" }
        dataStore.edit { prefs ->
            val merged = ProgressRules.mergeRecord(readRecord(prefs, result.stageId), result)
            prefs[Keys.score(merged.stageId)] = merged.bestScore
            prefs[Keys.coins(merged.stageId)] = merged.bestCoins
            prefs[Keys.stars(merged.stageId)] = merged.stars

            val (world, stage) = ProgressRules.nextUnlock(
                currentWorld = prefs[Keys.UNLOCKED_WORLD] ?: 1,
                currentStage = prefs[Keys.UNLOCKED_STAGE] ?: 1,
                result = result
            )
            prefs[Keys.UNLOCKED_WORLD] = world
            prefs[Keys.UNLOCKED_STAGE] = stage
        }
        Unit
    }

    /**
     * @brief Lit le record d'un niveau.
     * @param prefs   Préférences courantes.
     * @param stageId Identifiant du niveau.
     * @return Record, ou null si le niveau n'a jamais été terminé.
     */
    private fun readRecord(prefs: Preferences, stageId: String): StageRecord? {
        val stars = prefs[Keys.stars(stageId)] ?: return null
        return StageRecord(
            stageId = stageId,
            bestScore = prefs[Keys.score(stageId)] ?: 0L,
            bestCoins = prefs[Keys.coins(stageId)] ?: 0L,
            stars = stars
        )
    }

    /**
     * @brief Lit les records de tous les niveaux du catalogue.
     * @param prefs Préférences courantes.
     * @return Table stageId → record.
     */
    private fun readRecords(prefs: Preferences): Map<String, StageRecord> =
        LevelCatalog.stages
            .mapNotNull { readRecord(prefs, it.stageId) }
            .associateBy { it.stageId }
}
