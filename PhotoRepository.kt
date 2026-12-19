package com.example.data.repository

import android.net.Uri
import com.example.data.db.ChallengeDao
import com.example.data.db.CustomPresetDao
import com.example.data.db.PhotoDao
import com.example.data.model.ChallengeProgressEntity
import com.example.data.model.ChallengeStatus
import com.example.data.model.CustomPresetEntity
import com.example.data.model.PhotoAdjustmentValues
import com.example.data.model.PhotoEntity
import com.example.data.storage.PhotoStorageManager
import kotlinx.coroutines.flow.Flow
import java.io.File

class PhotoRepository(
    private val photoDao: PhotoDao,
    private val challengeDao: ChallengeDao,
    private val customPresetDao: CustomPresetDao,
    val storage: PhotoStorageManager
) {
    val allPhotos: Flow<List<PhotoEntity>> = photoDao.observeAllPhotos()
    val challengeProgress: Flow<List<ChallengeProgressEntity>> = challengeDao.observeAllProgress()
    val customPresets: Flow<List<CustomPresetEntity>> = customPresetDao.observeCustomPresets()

    suspend fun saveCapturedPhoto(
        file: File,
        challengeId: String?,
        copyToPublicGallery: Boolean
    ): PhotoEntity {
        val (w, h) = storage.readOrientedDimensions(file.absolutePath)
        val entity = PhotoEntity(
            originalPath = file.absolutePath,
            createdAt = System.currentTimeMillis(),
            width = w,
            height = h,
            challengeId = challengeId,
            sourceLabel = if (challengeId != null) "Challenge" else "Camera"
        )
        val insertedId = photoDao.insertPhoto(entity)
        if (copyToPublicGallery) {
            storage.exportCopyToPublicGallery(file, file.name)
        }
        if (challengeId != null) {
            val prev = challengeDao.getProgress(challengeId)
            challengeDao.upsertProgress(
                ChallengeProgressEntity(
                    challengeId = challengeId,
                    status = prev?.status ?: ChallengeStatus.ACTIVE.name,
                    updatedAt = System.currentTimeMillis(),
                    completedPhotoCount = (prev?.completedPhotoCount ?: 0) + 1
                )
            )
        }
        return entity.copy(id = insertedId)
    }

    suspend fun importDevicePhoto(uri: Uri): PhotoEntity? {
        val (file, dims) = storage.importFromUri(uri) ?: return null
        val entity = PhotoEntity(
            originalPath = file.absolutePath,
            createdAt = System.currentTimeMillis(),
            width = dims.first,
            height = dims.second,
            sourceLabel = "Imported"
        )
        val id = photoDao.insertPhoto(entity)
        return entity.copy(id = id)
    }

    suspend fun getPhotoById(id: Long): PhotoEntity? = photoDao.getPhotoById(id)

    suspend fun toggleFavorite(photo: PhotoEntity) {
        photoDao.setFavorite(photo.id, !photo.isFavorite)
    }

    suspend fun deletePhoto(photo: PhotoEntity) {
        storage.deleteFileQuietly(photo.originalPath)
        storage.deleteFileQuietly(photo.editedPath)
        photoDao.deletePhotoById(photo.id)
    }

    suspend fun recordEditedVersion(
        photoId: Long,
        editedFile: File,
        filterId: String?,
        filterName: String?,
        intensity: Float,
        copyToPublicGallery: Boolean
    ) {
        photoDao.updateEditedResult(
            photoId = photoId,
            editedPath = editedFile.absolutePath,
            filterId = filterId,
            filterName = filterName,
            intensity = intensity
        )
        if (copyToPublicGallery) {
            storage.exportCopyToPublicGallery(editedFile, editedFile.name)
        }
    }

    suspend fun updateChallengeStatus(challengeId: String, status: ChallengeStatus) {
        val prev = challengeDao.getProgress(challengeId)
        challengeDao.upsertProgress(
            ChallengeProgressEntity(
                challengeId = challengeId,
                status = status.name,
                updatedAt = System.currentTimeMillis(),
                completedPhotoCount = prev?.completedPhotoCount ?: 0
            )
        )
    }

    suspend fun saveCustomPreset(name: String, values: PhotoAdjustmentValues) {
        val cleanName = name.trim().ifEmpty { "My Look" }
        customPresetDao.insertPreset(
            CustomPresetEntity(
                name = cleanName,
                brightness = values.brightness,
                contrast = values.contrast,
                saturation = values.saturation,
                temperature = values.temperature,
                tint = values.tint,
                highlights = values.highlights,
                shadows = values.shadows,
                exposure = values.exposure,
                sharpness = values.sharpness,
                grain = values.grain,
                fade = values.fade,
                vignette = values.vignette
            )
        )
    }

    suspend fun deleteCustomPreset(id: Long) {
        customPresetDao.deletePresetById(id)
    }
}
