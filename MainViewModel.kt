package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.FrameCraftApp
import com.example.ai.AiSceneRecommendation
import com.example.ai.AiSceneUiState
import com.example.ai.SceneCompositionAiRepository
import com.example.data.model.CameraCapabilities
import com.example.data.model.CameraSettings
import com.example.data.model.ChallengeProgressEntity
import com.example.data.model.ChallengeStatus
import com.example.data.model.CompositionGuideType
import com.example.data.model.CustomPresetEntity
import com.example.data.model.ExportQuality
import com.example.data.model.FilterPreset
import com.example.data.model.PhotoAdjustmentValues
import com.example.data.model.PhotoEntity
import com.example.data.model.PhotographyChallenge
import com.example.data.repository.ChallengeCatalog
import com.example.data.repository.FilterCatalog
import com.example.data.repository.PhotoRepository
import com.example.data.repository.SettingsRepository
import com.example.engine.CompositionTracker
import com.example.engine.PhotoFilterEngine
import com.example.engine.TrackingResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(
    application: Application,
    val photoRepository: PhotoRepository,
    private val settingsRepository: SettingsRepository
) : AndroidViewModel(application) {

    val photos: StateFlow<List<PhotoEntity>> = photoRepository.allPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val challengeProgressMap: StateFlow<Map<String, ChallengeProgressEntity>> =
        photoRepository.challengeProgress
            .map { list -> list.associateBy { it.challengeId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val customPresets: StateFlow<List<CustomPresetEntity>> = photoRepository.customPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<CameraSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CameraSettings())

    private val _cameraCapabilities = MutableStateFlow(CameraCapabilities())
    val cameraCapabilities: StateFlow<CameraCapabilities> = _cameraCapabilities.asStateFlow()

    private val _activeChallengeId = MutableStateFlow<String?>(null)
    val activeChallengeId: StateFlow<String?> = _activeChallengeId.asStateFlow()

    private val _requestedGuide = MutableStateFlow<CompositionGuideType?>(null)
    val requestedGuide: StateFlow<CompositionGuideType?> = _requestedGuide.asStateFlow()

    private val _currentChallengeIndex = MutableStateFlow(0)
    val currentChallengeIndex: StateFlow<Int> = _currentChallengeIndex.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    private val aiRepository = SceneCompositionAiRepository()
    val compositionTracker = CompositionTracker()

    private val _aiSceneState = MutableStateFlow<AiSceneUiState>(AiSceneUiState.Idle)
    val aiSceneState: StateFlow<AiSceneUiState> = _aiSceneState.asStateFlow()

    private val _aiTrackingResult = MutableStateFlow<TrackingResult?>(null)
    val aiTrackingResult: StateFlow<TrackingResult?> = _aiTrackingResult.asStateFlow()

    private val _recentCaptureForReview = MutableStateFlow<PhotoEntity?>(null)
    val recentCaptureForReview: StateFlow<PhotoEntity?> = _recentCaptureForReview.asStateFlow()

    init {
        refreshStorageSize()
    }

    fun analyzeCameraFrameForComposition(frameBitmap: Bitmap) {
        if (_aiSceneState.value is AiSceneUiState.Analyzing) {
            return
        }
        viewModelScope.launch {
            _aiSceneState.value = AiSceneUiState.Analyzing
            _aiTrackingResult.value = null
            val refCopy = withContext(Dispatchers.Default) {
                frameBitmap.copy(Bitmap.Config.ARGB_8888, false)
            }
            try {
                val recommendation: AiSceneRecommendation = aiRepository.analyzeFrame(refCopy)
                withContext(Dispatchers.Default) {
                    compositionTracker.setTarget(refCopy, recommendation)
                }
                _aiSceneState.value = AiSceneUiState.Active(recommendation)
            } catch (e: TimeoutCancellationException) {
                Log.e("MainViewModel", "AI scene analysis timed out", e)
                compositionTracker.clearTarget()
                _aiSceneState.value = AiSceneUiState.Error(
                    "Scene analysis timed out. Check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MainViewModel", "AI scene analysis failed", e)
                compositionTracker.clearTarget()
                _aiSceneState.value = AiSceneUiState.Error(
                    e.localizedMessage ?: "Unable to analyze scene right now."
                )
            } finally {
                if (!refCopy.isRecycled) {
                    refCopy.recycle()
                }
            }
        }
    }

    fun updateAiTrackingResult(result: TrackingResult?) {
        _aiTrackingResult.value = result
    }

    fun clearAiComposition() {
        compositionTracker.clearTarget()
        _aiTrackingResult.value = null
        _aiSceneState.value = AiSceneUiState.Idle
    }

    fun dismissCaptureReview() {
        _recentCaptureForReview.value = null
    }

    fun updateCapabilities(capabilities: CameraCapabilities) {
        _cameraCapabilities.value = capabilities
    }

    fun selectActiveChallenge(challenge: PhotographyChallenge?) {
        _activeChallengeId.value = challenge?.id
        if (challenge != null) {
            _requestedGuide.value = challenge.defaultGuide
            val idx = ChallengeCatalog.challenges.indexOfFirst { it.id == challenge.id }
            if (idx >= 0) _currentChallengeIndex.value = idx
        }
    }

    fun requestCameraGuide(guide: CompositionGuideType) {
        _requestedGuide.value = guide
    }

    fun consumeRequestedGuide() {
        _requestedGuide.value = null
    }

    fun clearActiveChallenge() {
        _activeChallengeId.value = null
    }

    fun markChallengeStatus(challengeId: String, status: ChallengeStatus) {
        viewModelScope.launch {
            photoRepository.updateChallengeStatus(challengeId, status)
            val label = when (status) {
                ChallengeStatus.COMPLETED -> "Challenge completed"
                ChallengeStatus.SKIPPED -> "Challenge skipped"
                ChallengeStatus.ACTIVE -> "Challenge active"
            }
            _toastMessage.emit(label)
        }
    }

    fun advanceChallenge() {
        val total = ChallengeCatalog.challenges.size
        if (total == 0) return
        _currentChallengeIndex.value = (_currentChallengeIndex.value + 1) % total
    }

    fun skipCurrentChallenge() {
        val current = ChallengeCatalog.challenges.getOrNull(_currentChallengeIndex.value) ?: return
        markChallengeStatus(current.id, ChallengeStatus.SKIPPED)
        advanceChallenge()
    }

    fun completeCurrentChallenge() {
        val current = ChallengeCatalog.challenges.getOrNull(_currentChallengeIndex.value) ?: return
        markChallengeStatus(current.id, ChallengeStatus.COMPLETED)
        advanceChallenge()
    }

    fun onPhotoCaptured(file: File, onSaved: (PhotoEntity) -> Unit = {}) {
        viewModelScope.launch {
            val saved = photoRepository.saveCapturedPhoto(
                file = file,
                challengeId = _activeChallengeId.value,
                copyToPublicGallery = settings.value.saveCopyToDeviceGallery
            )
            refreshStorageSize()
            _recentCaptureForReview.value = saved
            _toastMessage.emit(
                if (_activeChallengeId.value != null) "Saved for challenge" else "Photo saved"
            )
            onSaved(saved)
        }
    }

    fun importPhotoFromPicker(uri: Uri, onImported: (PhotoEntity) -> Unit) {
        viewModelScope.launch {
            val imported = photoRepository.importDevicePhoto(uri)
            if (imported != null) {
                refreshStorageSize()
                _toastMessage.emit("Photo imported into studio")
                onImported(imported)
            } else {
                _toastMessage.emit("Could not read selected image")
            }
        }
    }

    fun toggleFavorite(photo: PhotoEntity) {
        viewModelScope.launch {
            photoRepository.toggleFavorite(photo)
        }
    }

    fun deletePhoto(photo: PhotoEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            photoRepository.deletePhoto(photo)
            refreshStorageSize()
            _toastMessage.emit("Photo deleted")
            onDeleted()
        }
    }

    fun saveCustomPreset(name: String, values: PhotoAdjustmentValues) {
        viewModelScope.launch {
            photoRepository.saveCustomPreset(name, values)
            _toastMessage.emit("Saved preset \"$name\"")
        }
    }

    fun deleteCustomPreset(id: Long) {
        viewModelScope.launch {
            photoRepository.deleteCustomPreset(id)
            _toastMessage.emit("Preset removed")
        }
    }

    fun exportEditedPhoto(
        photo: PhotoEntity,
        selectedPreset: FilterPreset?,
        intensity: Float,
        adjustments: PhotoAdjustmentValues,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.Default) {
                val quality = settings.value.exportQuality
                val decodeLimit = if (quality.maxEdgePx > 0) quality.maxEdgePx else 4608
                val original = photoRepository.storage.decodeSampledOrientedBitmap(
                    filePath = photo.originalPath,
                    maxEdgePx = decodeLimit
                ) ?: return@withContext false

                val filtered = PhotoFilterEngine.applyFilter(
                    source = original,
                    adjustments = adjustments,
                    applyExpensivePixelEffects = true
                )
                if (filtered !== original) original.recycle()

                val targetFile = photoRepository.storage.createEditedOutputFile(photo.id)
                val saved = photoRepository.storage.saveBitmapAsJpeg(
                    bitmap = filtered,
                    targetFile = targetFile,
                    quality = quality
                )
                filtered.recycle()

                if (saved) {
                    photoRepository.recordEditedVersion(
                        photoId = photo.id,
                        editedFile = targetFile,
                        filterId = selectedPreset?.id,
                        filterName = selectedPreset?.name ?: if (!adjustments.isNeutral()) "Custom Edit" else "Original",
                        intensity = intensity,
                        copyToPublicGallery = settings.value.saveCopyToDeviceGallery
                    )
                }
                saved
            }
            refreshStorageSize()
            _toastMessage.emit(
                if (success) "Edited copy saved — original untouched" else "Failed to export edited image"
            )
            onComplete(success)
        }
    }

    fun getAllFilterPresets(): List<FilterPreset> {
        return FilterCatalog.allBuiltInPresets + customPresets.value.map { it.toFilterPreset() }
    }

    fun updateExportQuality(quality: ExportQuality) = viewModelScope.launch {
        settingsRepository.updateExportQuality(quality)
    }

    fun updateSaveToGallery(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.updateSaveCopyToDeviceGallery(enabled)
    }

    fun updateDefaultGuide(guide: CompositionGuideType) = viewModelScope.launch {
        settingsRepository.updateDefaultGuide(guide)
    }

    fun updateShowHorizonLevel(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.updateShowHorizonLevel(enabled)
    }

    fun updateShowLiveHints(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.updateShowLiveCompositionHints(enabled)
    }

    fun updateEnableHaptics(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.updateEnableHaptics(enabled)
    }

    fun updatePreferNaturalTones(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.updatePreferNaturalToneMode(enabled)
    }

    fun notifyMessage(msg: String) {
        viewModelScope.launch { _toastMessage.emit(msg) }
    }

    fun refreshStorageSize() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageBytes.value = photoRepository.storage.computeStorageUsedBytes()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FrameCraftApp)
                MainViewModel(
                    application = app,
                    photoRepository = app.container.photoRepository,
                    settingsRepository = app.container.settingsRepository
                )
            }
        }
    }
}
