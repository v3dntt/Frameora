package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.FilterCategory
import com.example.data.model.FilterPreset
import com.example.data.model.PhotoAdjustmentValues
import com.example.data.model.PhotoEntity
import com.example.data.repository.FilterCatalog
import com.example.engine.PhotoFilterEngine
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberAccentContainer
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceHigh
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.PureBlack
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale
import kotlin.math.roundToInt

private enum class EditorTab(val label: String) {
    FILTERS("Filters"),
    ADJUST("Adjust")
}

@Composable
fun EditorScreen(
    photo: PhotoEntity,
    initialPresetId: String?,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val customPresetsEntities by viewModel.customPresets.collectAsStateWithLifecycle()
    val customPresets = remember(customPresetsEntities) {
        customPresetsEntities.map { it.toFilterPreset() }
    }

    var previewSource by remember(photo.originalPath) { mutableStateOf<Bitmap?>(null) }
    var renderedPreview by remember { mutableStateOf<Bitmap?>(null) }
    var thumbBitmap by remember(photo.originalPath) { mutableStateOf<Bitmap?>(null) }

    var activeTab by remember { mutableStateOf(EditorTab.FILTERS) }
    var activeCategory by remember { mutableStateOf(FilterCategory.CINEMATIC) }

    val initialPreset = remember(initialPresetId, photo.appliedFilterId) {
        FilterCatalog.findById(initialPresetId ?: photo.appliedFilterId)
    }

    var selectedPreset by remember { mutableStateOf(initialPreset) }
    var filterIntensity by remember { mutableFloatStateOf(photo.filterIntensity.coerceIn(0f, 1f)) }
    var adjustments by remember {
        mutableStateOf(
            initialPreset?.adjustments?.scaledBy(photo.filterIntensity) ?: PhotoAdjustmentValues()
        )
    }

    var comparingOriginal by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    // Load memory-friendly preview + small thumbnail once
    LaunchedEffect(photo.originalPath) {
        val src = viewModel.photoRepository.storage.decodeSampledOrientedBitmap(
            filePath = photo.originalPath,
            maxEdgePx = 920
        )
        previewSource = src
        renderedPreview = src
        thumbBitmap = viewModel.photoRepository.storage.decodeSampledOrientedBitmap(
            filePath = photo.originalPath,
            maxEdgePx = 180
        )
    }

    // Re-render preview smoothly whenever adjustments change
    LaunchedEffect(previewSource, adjustments) {
        val src = previewSource ?: return@LaunchedEffect
        val out = PhotoFilterEngine.applyFilter(
            source = src,
            adjustments = adjustments,
            applyExpensivePixelEffects = true
        )
        renderedPreview = out
    }

    val categoryPresets = remember(activeCategory, customPresets) {
        if (activeCategory == FilterCategory.CUSTOM) customPresets
        else FilterCatalog.presetsByCategory(activeCategory)
    }

    val displayBitmap = if (comparingOriginal) previewSource else renderedPreview

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("editor_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = IvoryText
                )
            }
            Text(
                text = selectedPreset?.name ?: "Studio Edit",
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showSavePresetDialog = true },
                    modifier = Modifier.testTag("editor_save_preset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = "Save custom preset",
                        tint = IvoryText
                    )
                }
                IconButton(
                    onClick = {
                        selectedPreset = null
                        filterIntensity = 1f
                        adjustments = PhotoAdjustmentValues()
                    },
                    modifier = Modifier.testTag("editor_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Reset adjustments",
                        tint = MutedText
                    )
                }
            }
        }

        // Large Photo Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            comparingOriginal = true
                            tryAwaitRelease()
                            comparingOriginal = false
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (displayBitmap != null) {
                Image(
                    bitmap = displayBitmap.asImageBitmap(),
                    contentDescription = "Live filtered preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                CircularProgressIndicator(color = AmberAccent)
            }

            // Before/After Compare Button
            Surface(
                shape = CircleShapeOrPill(),
                color = PureBlack.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (comparingOriginal) AmberAccent else CharcoalOutline),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clickable { comparingOriginal = !comparingOriginal }
                    .testTag("editor_compare_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Compare,
                        contentDescription = stringResource(R.string.cd_compare),
                        tint = if (comparingOriginal) AmberAccent else IvoryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (comparingOriginal) "Original" else "Compare",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (comparingOriginal) AmberAccent else IvoryText
                    )
                }
            }
        }

        // Control Deck
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            border = BorderStroke(1.dp, CharcoalOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 12.dp)
            ) {
                // Tab Switcher + Save Button Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) AmberAccentContainer else CharcoalSurfaceHigh,
                                border = BorderStroke(1.dp, if (selected) AmberAccent else CharcoalOutline),
                                modifier = Modifier
                                    .clickable { activeTab = tab }
                                    .testTag("editor_tab_${tab.name.lowercase()}")
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) AmberAccent else MutedText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Button(
                        enabled = !isExporting && previewSource != null,
                        onClick = {
                            isExporting = true
                            viewModel.exportEditedPhoto(
                                photo = photo,
                                selectedPreset = selectedPreset,
                                intensity = filterIntensity,
                                adjustments = adjustments
                            ) { ok ->
                                isExporting = false
                                if (ok) onSaved()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberAccent,
                            contentColor = CharcoalBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("editor_save_copy_button")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                color = CharcoalBg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Copy", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeTab == EditorTab.FILTERS) {
                    // Intensity Slider (when preset active)
                    if (selectedPreset != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                        ) {
                            Text(
                                text = "INTENSITY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedText,
                                modifier = Modifier.width(68.dp)
                            )
                            Slider(
                                value = filterIntensity,
                                onValueChange = { value ->
                                    filterIntensity = value
                                    selectedPreset?.let { preset ->
                                        adjustments = preset.adjustments.scaledBy(value)
                                    }
                                },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AmberAccent,
                                    activeTrackColor = AmberAccent,
                                    inactiveTrackColor = CharcoalOutline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_intensity_slider")
                            )
                            Text(
                                text = "${(filterIntensity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberAccent,
                                modifier = Modifier.width(42.dp)
                            )
                        }
                    }

                    // Filter Category Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterCategory.entries.forEach { category ->
                            val selected = category == activeCategory
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) CharcoalSurfaceHigh else CharcoalBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AmberAccent else CharcoalOutline
                                ),
                                modifier = Modifier.clickable { activeCategory = category }
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) AmberAccent else MutedText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Filter Thumbnail Strip
                    if (categoryPresets.isEmpty() && activeCategory == FilterCategory.CUSTOM) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Dial in any look and tap the bookmark icon above to save your own preset.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText
                            )
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.height(112.dp)
                        ) {
                            item {
                                FilterThumbnailTile(
                                    label = "Original",
                                    bitmap = thumbBitmap,
                                    adjustments = PhotoAdjustmentValues(),
                                    selected = selectedPreset == null,
                                    onClick = {
                                        selectedPreset = null
                                        filterIntensity = 1f
                                        adjustments = PhotoAdjustmentValues()
                                    }
                                )
                            }
                            items(categoryPresets, key = { it.id }) { preset ->
                                FilterThumbnailTile(
                                    label = preset.name,
                                    bitmap = thumbBitmap,
                                    adjustments = preset.adjustments,
                                    selected = selectedPreset?.id == preset.id,
                                    onClick = {
                                        selectedPreset = preset
                                        filterIntensity = 1f
                                        adjustments = preset.adjustments
                                    }
                                )
                            }
                        }
                    }
                } else {
                    // All 12 Manual Adjustment Controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AdjustmentSliderRow("Brightness", adjustments.brightness, -1f..1f) {
                            adjustments = adjustments.copy(brightness = it)
                        }
                        AdjustmentSliderRow("Contrast", adjustments.contrast, -1f..1f) {
                            adjustments = adjustments.copy(contrast = it)
                        }
                        AdjustmentSliderRow("Saturation", adjustments.saturation, -1f..1f) {
                            adjustments = adjustments.copy(saturation = it)
                        }
                        AdjustmentSliderRow("Temperature", adjustments.temperature, -1f..1f) {
                            adjustments = adjustments.copy(temperature = it)
                        }
                        AdjustmentSliderRow("Tint", adjustments.tint, -1f..1f) {
                            adjustments = adjustments.copy(tint = it)
                        }
                        AdjustmentSliderRow("Highlights", adjustments.highlights, -1f..1f) {
                            adjustments = adjustments.copy(highlights = it)
                        }
                        AdjustmentSliderRow("Shadows", adjustments.shadows, -1f..1f) {
                            adjustments = adjustments.copy(shadows = it)
                        }
                        AdjustmentSliderRow("Exposure", adjustments.exposure, -1f..1f) {
                            adjustments = adjustments.copy(exposure = it)
                        }
                        AdjustmentSliderRow("Sharpness", adjustments.sharpness, 0f..1f) {
                            adjustments = adjustments.copy(sharpness = it)
                        }
                        AdjustmentSliderRow("Grain", adjustments.grain, 0f..1f) {
                            adjustments = adjustments.copy(grain = it)
                        }
                        AdjustmentSliderRow("Fade", adjustments.fade, 0f..1f) {
                            adjustments = adjustments.copy(fade = it)
                        }
                        AdjustmentSliderRow("Vignette", adjustments.vignette, 0f..1f) {
                            adjustments = adjustments.copy(vignette = it)
                        }
                    }
                }
            }
        }
    }

    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Save Custom Preset", color = IvoryText) },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberAccent,
                        focusedLabelColor = AmberAccent,
                        unfocusedBorderColor = CharcoalOutline,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveCustomPreset(newPresetName, adjustments)
                        newPresetName = ""
                        showSavePresetDialog = false
                        activeCategory = FilterCategory.CUSTOM
                    }
                ) {
                    Text("Save", color = AmberAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Cancel", color = MutedText)
                }
            }
        )
    }
}

@Composable
private fun FilterThumbnailTile(
    label: String,
    bitmap: Bitmap?,
    adjustments: PhotoAdjustmentValues,
    selected: Boolean,
    onClick: () -> Unit
) {
    val matrix = remember(adjustments) {
        ColorMatrix(PhotoFilterEngine.buildColorMatrix(adjustments).array)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) AmberAccent else CharcoalOutline,
                    shape = RoundedCornerShape(12.dp)
                )
                .background(CharcoalSurfaceHigh)
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    colorFilter = ColorFilter.colorMatrix(matrix),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) AmberAccent else MutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AdjustmentSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = IvoryText,
            modifier = Modifier.width(86.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AmberAccent,
                activeTrackColor = AmberAccent,
                inactiveTrackColor = CharcoalOutline
            ),
            modifier = Modifier.weight(1f)
        )
        val formatted = if (range.start < 0f) {
            String.format(Locale.US, "%+d", (value * 100f).roundToInt())
        } else {
            String.format(Locale.US, "%d", (value * 100f).roundToInt())
        }
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelMedium,
            color = if (kotlin.math.abs(value) > 0.01f) AmberAccent else MutedText,
            modifier = Modifier.width(38.dp)
        )
    }
}

private fun CircleShapeOrPill() = RoundedCornerShape(20.dp)
