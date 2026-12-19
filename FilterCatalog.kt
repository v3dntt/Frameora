package com.example.data.repository

import com.example.data.model.FilterCategory
import com.example.data.model.FilterPreset
import com.example.data.model.PhotoAdjustmentValues

object FilterCatalog {

    val allBuiltInPresets: List<FilterPreset> = listOf(
        // --- CINEMATIC (5) ---
        FilterPreset(
            id = "cinematic_warm",
            name = "Cinematic Warm",
            category = FilterCategory.CINEMATIC,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.04f,
                contrast = 0.18f,
                saturation = -0.06f,
                temperature = 0.24f,
                tint = 0.04f,
                highlights = -0.14f,
                shadows = 0.12f,
                fade = 0.08f,
                vignette = 0.22f
            )
        ),
        FilterPreset(
            id = "cinematic_cool",
            name = "Cinematic Cool",
            category = FilterCategory.CINEMATIC,
            adjustments = PhotoAdjustmentValues(
                exposure = -0.04f,
                contrast = 0.20f,
                saturation = -0.12f,
                temperature = -0.26f,
                tint = -0.06f,
                highlights = -0.10f,
                shadows = 0.10f,
                fade = 0.06f,
                vignette = 0.25f
            )
        ),
        FilterPreset(
            id = "moody_cinema",
            name = "Moody Cinema",
            category = FilterCategory.CINEMATIC,
            adjustments = PhotoAdjustmentValues(
                exposure = -0.12f,
                contrast = 0.28f,
                saturation = -0.24f,
                temperature = -0.08f,
                tint = 0.02f,
                highlights = -0.22f,
                shadows = -0.10f,
                fade = 0.16f,
                grain = 0.18f,
                vignette = 0.36f
            )
        ),
        FilterPreset(
            id = "teal_and_orange",
            name = "Teal & Orange",
            category = FilterCategory.CINEMATIC,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.24f,
                saturation = 0.10f,
                temperature = 0.20f,
                tint = -0.12f,
                highlights = -0.12f,
                shadows = 0.16f,
                vignette = 0.28f
            )
        ),
        FilterPreset(
            id = "golden_cinema",
            name = "Golden Cinema",
            category = FilterCategory.CINEMATIC,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.06f,
                contrast = 0.16f,
                saturation = 0.08f,
                temperature = 0.34f,
                tint = 0.06f,
                highlights = -0.18f,
                shadows = 0.18f,
                fade = 0.10f,
                vignette = 0.20f
            )
        ),

        // --- FILM (5) ---
        FilterPreset(
            id = "classic_film",
            name = "Classic Film",
            category = FilterCategory.FILM,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.14f,
                saturation = -0.10f,
                temperature = 0.10f,
                highlights = -0.16f,
                shadows = 0.18f,
                fade = 0.18f,
                grain = 0.24f,
                vignette = 0.18f
            )
        ),
        FilterPreset(
            id = "warm_analog",
            name = "Warm Analog",
            category = FilterCategory.FILM,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.04f,
                contrast = 0.10f,
                saturation = -0.04f,
                temperature = 0.26f,
                tint = 0.08f,
                shadows = 0.14f,
                fade = 0.20f,
                grain = 0.30f,
                vignette = 0.22f
            )
        ),
        FilterPreset(
            id = "soft_film",
            name = "Soft Film",
            category = FilterCategory.FILM,
            adjustments = PhotoAdjustmentValues(
                brightness = 0.05f,
                contrast = -0.08f,
                saturation = -0.14f,
                temperature = 0.12f,
                highlights = -0.20f,
                shadows = 0.24f,
                fade = 0.22f,
                grain = 0.16f
            )
        ),
        FilterPreset(
            id = "vintage_fade",
            name = "Vintage Fade",
            category = FilterCategory.FILM,
            adjustments = PhotoAdjustmentValues(
                contrast = -0.06f,
                saturation = -0.26f,
                temperature = 0.22f,
                tint = 0.10f,
                shadows = 0.26f,
                fade = 0.36f,
                grain = 0.28f,
                vignette = 0.30f
            )
        ),
        FilterPreset(
            id = "film_grain",
            name = "Film Grain",
            category = FilterCategory.FILM,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.18f,
                saturation = -0.16f,
                temperature = 0.04f,
                highlights = -0.10f,
                shadows = 0.12f,
                fade = 0.12f,
                grain = 0.48f,
                vignette = 0.24f
            )
        ),

        // --- AESTHETIC (6) ---
        FilterPreset(
            id = "dreamy",
            name = "Dreamy",
            category = FilterCategory.AESTHETIC,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.10f,
                brightness = 0.06f,
                contrast = -0.12f,
                saturation = -0.08f,
                temperature = 0.16f,
                tint = 0.12f,
                highlights = 0.12f,
                shadows = 0.22f,
                fade = 0.20f
            )
        ),
        FilterPreset(
            id = "soft_glow",
            name = "Soft Glow",
            category = FilterCategory.AESTHETIC,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.08f,
                brightness = 0.08f,
                contrast = -0.10f,
                saturation = 0.04f,
                temperature = 0.18f,
                highlights = 0.18f,
                shadows = 0.20f,
                fade = 0.14f
            )
        ),
        FilterPreset(
            id = "pastel",
            name = "Pastel",
            category = FilterCategory.AESTHETIC,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.10f,
                contrast = -0.14f,
                saturation = -0.18f,
                temperature = -0.06f,
                tint = 0.14f,
                shadows = 0.28f,
                fade = 0.24f
            )
        ),
        FilterPreset(
            id = "muted_tones",
            name = "Muted Tones",
            category = FilterCategory.AESTHETIC,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.06f,
                saturation = -0.34f,
                temperature = 0.06f,
                highlights = -0.18f,
                shadows = 0.16f,
                fade = 0.18f,
                vignette = 0.16f
            )
        ),
        FilterPreset(
            id = "golden_hour",
            name = "Golden Hour",
            category = FilterCategory.AESTHETIC,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.06f,
                contrast = 0.12f,
                saturation = 0.16f,
                temperature = 0.38f,
                tint = 0.08f,
                highlights = -0.12f,
                shadows = 0.18f,
                vignette = 0.16f
            )
        ),
        FilterPreset(
            id = "clean_minimal",
            name = "Clean Minimal",
            category = FilterCategory.AESTHETIC,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.08f,
                contrast = 0.08f,
                saturation = -0.20f,
                temperature = -0.06f,
                highlights = 0.08f,
                shadows = 0.14f,
                sharpness = 0.16f
            )
        ),

        // --- STREET (5) ---
        FilterPreset(
            id = "urban_contrast",
            name = "Urban Contrast",
            category = FilterCategory.STREET,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.36f,
                saturation = -0.18f,
                temperature = -0.08f,
                highlights = -0.12f,
                shadows = -0.14f,
                sharpness = 0.28f,
                vignette = 0.28f
            )
        ),
        FilterPreset(
            id = "noir",
            name = "Noir",
            category = FilterCategory.STREET,
            adjustments = PhotoAdjustmentValues(
                exposure = -0.06f,
                contrast = 0.44f,
                saturation = -1.0f,
                highlights = 0.06f,
                shadows = -0.22f,
                grain = 0.26f,
                vignette = 0.42f
            )
        ),
        FilterPreset(
            id = "monochrome",
            name = "Monochrome",
            category = FilterCategory.STREET,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.20f,
                saturation = -1.0f,
                highlights = -0.10f,
                shadows = 0.14f,
                fade = 0.10f,
                grain = 0.14f
            )
        ),
        FilterPreset(
            id = "night_city",
            name = "Night City",
            category = FilterCategory.STREET,
            adjustments = PhotoAdjustmentValues(
                exposure = -0.04f,
                contrast = 0.28f,
                saturation = 0.12f,
                temperature = -0.28f,
                tint = 0.10f,
                highlights = -0.18f,
                shadows = 0.12f,
                grain = 0.22f,
                vignette = 0.34f
            )
        ),
        FilterPreset(
            id = "desaturated_street",
            name = "Desaturated Street",
            category = FilterCategory.STREET,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.24f,
                saturation = -0.50f,
                temperature = -0.06f,
                highlights = -0.14f,
                shadows = 0.08f,
                fade = 0.12f,
                grain = 0.20f,
                vignette = 0.24f
            )
        ),

        // --- NATURAL (4) ---
        FilterPreset(
            id = "natural_warmth",
            name = "Natural Warmth",
            category = FilterCategory.NATURAL,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.03f,
                contrast = 0.08f,
                saturation = 0.04f,
                temperature = 0.14f,
                shadows = 0.10f,
                sharpness = 0.10f
            )
        ),
        FilterPreset(
            id = "soft_green",
            name = "Soft Green",
            category = FilterCategory.NATURAL,
            adjustments = PhotoAdjustmentValues(
                contrast = 0.06f,
                saturation = -0.06f,
                temperature = -0.04f,
                tint = -0.18f,
                highlights = -0.10f,
                shadows = 0.14f,
                fade = 0.08f
            )
        ),
        FilterPreset(
            id = "natural_portrait",
            name = "Natural Portrait",
            category = FilterCategory.NATURAL,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.05f,
                contrast = 0.06f,
                saturation = -0.02f,
                temperature = 0.10f,
                tint = 0.06f,
                highlights = -0.14f,
                shadows = 0.18f,
                fade = 0.06f
            )
        ),
        FilterPreset(
            id = "golden_light",
            name = "Golden Light",
            category = FilterCategory.NATURAL,
            adjustments = PhotoAdjustmentValues(
                exposure = 0.06f,
                contrast = 0.10f,
                saturation = 0.10f,
                temperature = 0.24f,
                tint = 0.04f,
                highlights = -0.08f,
                shadows = 0.14f
            )
        )
    )

    fun presetsByCategory(category: FilterCategory): List<FilterPreset> {
        return allBuiltInPresets.filter { it.category == category }
    }

    fun findById(id: String?): FilterPreset? {
        if (id == null) return null
        return allBuiltInPresets.firstOrNull { it.id == id }
    }
}
