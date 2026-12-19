package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ExportQuality(val label: String, val jpegQuality: Int, val maxEdgePx: Int, val subtitle: String) {
    MAX("Max Quality", 98, 0, "Full sensor resolution, minimal compression"),
    HIGH("High", 94, 4096, "Sharp archival JPEG with fast processing"),
    BALANCED("Balanced", 88, 2560, "Compact file size for quick editing")
}

enum class CompositionGuideType(val label: String, val shortLabel: String) {
    NONE("Off", "Off"),
    RULE_OF_THIRDS("Rule of Thirds", "3×3"),
    CENTER("Center Align", "Center"),
    SYMMETRY("Symmetry", "Sym"),
    LEADING_LINES("Leading Lines", "Lines"),
    SUBJECT_POSITION("Subject Guide", "Subject"),
    NEGATIVE_SPACE("Negative Space", "Space")
}

enum class FlashPreference(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On")
}

enum class TimerSeconds(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE(3, "3s"),
    FIVE(5, "5s"),
    TEN(10, "10s");

    fun next(): TimerSeconds {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class FilterCategory(val label: String) {
    CINEMATIC("Cinematic"),
    FILM("Film"),
    AESTHETIC("Aesthetic"),
    STREET("Street"),
    NATURAL("Natural"),
    CUSTOM("My Presets")
}

enum class ChallengeStatus {
    ACTIVE,
    COMPLETED,
    SKIPPED
}

data class PhotoAdjustmentValues(
    val brightness: Float = 0f,     // -1f..1f
    val contrast: Float = 0f,       // -1f..1f
    val saturation: Float = 0f,     // -1f..1f
    val temperature: Float = 0f,    // -1f..1f (cool..warm)
    val tint: Float = 0f,           // -1f..1f (green..magenta)
    val highlights: Float = 0f,     // -1f..1f
    val shadows: Float = 0f,        // -1f..1f
    val exposure: Float = 0f,       // -1f..1f
    val sharpness: Float = 0f,      // 0f..1f
    val grain: Float = 0f,          // 0f..1f
    val fade: Float = 0f,           // 0f..1f
    val vignette: Float = 0f        // 0f..1f
) {
    fun scaledBy(intensity: Float): PhotoAdjustmentValues {
        val k = intensity.coerceIn(0f, 1f)
        return PhotoAdjustmentValues(
            brightness = brightness * k,
            contrast = contrast * k,
            saturation = saturation * k,
            temperature = temperature * k,
            tint = tint * k,
            highlights = highlights * k,
            shadows = shadows * k,
            exposure = exposure * k,
            sharpness = sharpness * k,
            grain = grain * k,
            fade = fade * k,
            vignette = vignette * k
        )
    }

    fun isNeutral(): Boolean {
        return brightness == 0f && contrast == 0f && saturation == 0f &&
            temperature == 0f && tint == 0f && highlights == 0f &&
            shadows == 0f && exposure == 0f && sharpness == 0f &&
            grain == 0f && fade == 0f && vignette == 0f
    }
}

data class FilterPreset(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val adjustments: PhotoAdjustmentValues,
    val isCustom: Boolean = false
)

data class PhotographyChallenge(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val difficulty: String,
    @DrawableRes val referenceImageRes: Int,
    val subjectToPhotograph: String,
    val cameraAngle: String,
    val suggestedZoom: String,
    val suggestedDistance: String,
    val subjectPositioning: String,
    val lightingSuggestion: String,
    val orientation: String,
    val compositionInstructions: String,
    val defaultGuide: CompositionGuideType,
    val recommendedFilterId: String,
    val viewfinderHint: String
)

data class CameraCapabilities(
    val hasRearCamera: Boolean = true,
    val hasFrontCamera: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val supportsExposureCompensation: Boolean = false,
    val minExposureIndex: Int = 0,
    val maxExposureIndex: Int = 0,
    val exposureStepEv: Float = 0f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 1f,
    val hasHorizonSensor: Boolean = false,
    val activeLensLabel: String = "Rear"
)

data class CameraSettings(
    val exportQuality: ExportQuality = ExportQuality.HIGH,
    val saveCopyToDeviceGallery: Boolean = true,
    val defaultGuide: CompositionGuideType = CompositionGuideType.RULE_OF_THIRDS,
    val showHorizonLevel: Boolean = true,
    val showLiveCompositionHints: Boolean = true,
    val enableHaptics: Boolean = true,
    val preferNaturalToneMode: Boolean = true
)

data class CompositionFeedback(
    val message: String,
    val isOptimal: Boolean = false,
    val luminanceMean: Float = 0.5f,
    val horizontalBalance: Float = 0f
)

@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val originalPath: String,
    val editedPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val width: Int = 0,
    val height: Int = 0,
    val isFavorite: Boolean = false,
    val challengeId: String? = null,
    val appliedFilterId: String? = null,
    val appliedFilterName: String? = null,
    val filterIntensity: Float = 1f,
    val sourceLabel: String = "Camera"
) {
    val isEdited: Boolean get() = editedPath != null
    val displayPath: String get() = editedPath ?: originalPath
}

@Entity(tableName = "challenge_progress")
data class ChallengeProgressEntity(
    @PrimaryKey val challengeId: String,
    val status: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val completedPhotoCount: Int = 0
)

@Entity(tableName = "custom_presets")
data class CustomPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val exposure: Float = 0f,
    val sharpness: Float = 0f,
    val grain: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f
) {
    fun toFilterPreset(): FilterPreset = FilterPreset(
        id = "custom_$id",
        name = name,
        category = FilterCategory.CUSTOM,
        adjustments = PhotoAdjustmentValues(
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            temperature = temperature,
            tint = tint,
            highlights = highlights,
            shadows = shadows,
            exposure = exposure,
            sharpness = sharpness,
            grain = grain,
            fade = fade,
            vignette = vignette
        ),
        isCustom = true
    )
}
