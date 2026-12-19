package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CompositionGuideType
import com.example.data.model.ExportQuality
import com.example.ui.components.FrameoraWordmark
import com.example.ui.components.SpecPill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberAccentContainer
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LevelGreen
import com.example.ui.theme.MutedText
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val capabilities by viewModel.cameraCapabilities.collectAsStateWithLifecycle()
    val storageBytes by viewModel.storageBytes.collectAsStateWithLifecycle()
    var showDiagnostics by remember { mutableStateOf(false) }

    val storageLabel = if (storageBytes < 1024 * 1024) {
        String.format(Locale.US, "%.0f KB", storageBytes / 1024f)
    } else {
        String.format(Locale.US, "%.1f MB", storageBytes / (1024f * 1024f))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            StudioSectionHeader(
                eyebrow = "Photography Preferences",
                title = "Studio Settings"
            )
        }

        // Export Quality Selector
        item {
            SettingsCard(title = "Export Quality") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportQuality.entries.forEach { quality ->
                        val selected = quality == settings.exportQuality
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) AmberAccentContainer else CharcoalBg,
                            border = BorderStroke(1.dp, if (selected) AmberAccent else CharcoalOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.updateExportQuality(quality) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = quality.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) AmberAccent else IvoryText
                                    )
                                    Text(
                                        text = quality.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText
                                    )
                                }
                                SpecPill(
                                    label = "Q${quality.jpegQuality}",
                                    accent = selected
                                )
                            }
                        }
                    }
                }
            }
        }

        // Default Composition Guide
        item {
            SettingsCard(title = "Default Viewfinder Guide") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompositionGuideType.entries.forEach { guide ->
                        val selected = guide == settings.defaultGuide
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AmberAccentContainer else CharcoalBg,
                            border = BorderStroke(1.dp, if (selected) AmberAccent else CharcoalOutline),
                            modifier = Modifier.clickable { viewModel.updateDefaultGuide(guide) }
                        ) {
                            Text(
                                text = guide.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) AmberAccent else MutedText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Preferences Toggles
        item {
            SettingsCard(title = "Camera & Guidance") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsSwitchRow(
                        title = "Save copies to DCIM/FRAMEORA",
                        subtitle = "Keep captured and edited photos accessible in your gallery",
                        checked = settings.saveCopyToDeviceGallery,
                        onCheckedChange = viewModel::updateSaveToGallery
                    )
                    SettingsSwitchRow(
                        title = "Horizon level guide",
                        subtitle = "Show real-time level indicator in the viewfinder",
                        checked = settings.showHorizonLevel,
                        onCheckedChange = viewModel::updateShowHorizonLevel
                    )
                    SettingsSwitchRow(
                        title = "Live framing guidance",
                        subtitle = "Continuous visual balance and composition coaching",
                        checked = settings.showLiveCompositionHints,
                        onCheckedChange = viewModel::updateShowLiveHints
                    )
                    SettingsSwitchRow(
                        title = "Natural skin-tone rendering",
                        subtitle = "Subtle filmic tone curve without artificial HDR",
                        checked = settings.preferNaturalToneMode,
                        onCheckedChange = viewModel::updatePreferNaturalTones
                    )
                    SettingsSwitchRow(
                        title = "Haptic shutter feedback",
                        subtitle = "Subtle vibration on focus lock, frame match, and capture",
                        checked = settings.enableHaptics,
                        onCheckedChange = viewModel::updateEnableHaptics
                    )
                }
            }
        }

        // Local Vault & Privacy Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, CharcoalOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = AmberAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Photo Vault Storage: $storageLabel",
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = LevelGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Photos stay on your device. Original captures remain untouched when you apply filters or export edits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    }
                }
            }
        }

        // Collapsed troubleshooting-only diagnostics (hidden by default to avoid unnecessary specs)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, CharcoalOutline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDiagnostics = !showDiagnostics }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Troubleshooting Diagnostics",
                            style = MaterialTheme.typography.titleSmall,
                            color = MutedText
                        )
                        Icon(
                            imageVector = if (showDiagnostics) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle diagnostics",
                            tint = MutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    AnimatedVisibility(visible = showDiagnostics) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DiagnosticRow("Lenses", "${if (capabilities.hasRearCamera) "Rear" else "—"} / ${if (capabilities.hasFrontCamera) "Front" else "—"}")
                            DiagnosticRow("Flash", if (capabilities.hasFlashUnit) "Available" else "Unavailable")
                            DiagnosticRow(
                                "Zoom",
                                String.format(Locale.US, "%.1f× – %.1f×", capabilities.minZoomRatio, capabilities.maxZoomRatio)
                            )
                            DiagnosticRow(
                                "EV Control",
                                if (capabilities.supportsExposureCompensation) "Supported" else "Auto"
                            )
                            DiagnosticRow(
                                "Level Sensor",
                                if (capabilities.hasHorizonSensor) "Active" else "Unavailable"
                            )
                        }
                    }
                }
            }
        }

        // Minimal FRAMEORA Footer Branding
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FrameoraWordmark(
                    showTagline = true,
                    centered = true,
                    markSize = 22.dp
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, CharcoalOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = AmberAccent
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = IvoryText)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MutedText)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CharcoalBg,
                checkedTrackColor = AmberAccent,
                uncheckedThumbColor = MutedText,
                uncheckedTrackColor = CharcoalBg,
                uncheckedBorderColor = CharcoalOutline
            )
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MutedText)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = IvoryText)
    }
}
