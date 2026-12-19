package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ChallengeProgressEntity
import com.example.data.model.CustomPresetEntity
import com.example.data.model.PhotoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY createdAt DESC")
    fun observeAllPhotos(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE id = :photoId LIMIT 1")
    suspend fun getPhotoById(photoId: Long): PhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PhotoEntity): Long

    @Update
    suspend fun updatePhoto(photo: PhotoEntity)

    @Query("DELETE FROM photos WHERE id = :photoId")
    suspend fun deletePhotoById(photoId: Long)

    @Query("UPDATE photos SET isFavorite = :favorite WHERE id = :photoId")
    suspend fun setFavorite(photoId: Long, favorite: Boolean)

    @Query(
        "UPDATE photos SET editedPath = :editedPath, appliedFilterId = :filterId, " +
            "appliedFilterName = :filterName, filterIntensity = :intensity WHERE id = :photoId"
    )
    suspend fun updateEditedResult(
        photoId: Long,
        editedPath: String,
        filterId: String?,
        filterName: String?,
        intensity: Float
    )
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM challenge_progress")
    fun observeAllProgress(): Flow<List<ChallengeProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: ChallengeProgressEntity)

    @Query("SELECT * FROM challenge_progress WHERE challengeId = :challengeId LIMIT 1")
    suspend fun getProgress(challengeId: String): ChallengeProgressEntity?
}

@Dao
interface CustomPresetDao {
    @Query("SELECT * FROM custom_presets ORDER BY createdAt DESC")
    fun observeCustomPresets(): Flow<List<CustomPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CustomPresetEntity): Long

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)
}
