package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.PhotoEntity
import com.example.data.repository.ChallengeCatalog
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberAccentContainer
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.PureBlack
import com.example.ui.viewmodel.MainViewModel
import java.io.File

private enum class GalleryFilter(val label: String) {
    ALL("All"),
    EDITED("Edited"),
    FAVORITES("Favorites"),
    CHALLENGES("By Challenge")
}

@Composable
fun GalleryScreen(
    viewModel: MainViewModel,
    onOpenPhoto: (PhotoEntity) -> Unit,
    onEditPhoto: (PhotoEntity) -> Unit,
    onOpenCamera: () -> Unit
) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    var activeFilter by remember { mutableStateOf(GalleryFilter.ALL) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importPhotoFromPicker(uri) { imported ->
                onEditPhoto(imported)
            }
        }
    }

    val filteredPhotos = remember(photos, activeFilter) {
        when (activeFilter) {
            GalleryFilter.ALL -> photos
            GalleryFilter.EDITED -> photos.filter { it.isEdited }
            GalleryFilter.FAVORITES -> photos.filter { it.isFavorite }
            GalleryFilter.CHALLENGES -> photos.filter { it.challengeId != null }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        StudioSectionHeader(
            eyebrow = "100% Offline Vault",
            title = "Personal Gallery",
            trailing = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberAccentContainer,
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("gallery_import_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Import existing photo",
                            tint = AmberAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Import",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberAccent
                        )
                    }
                }
            },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GalleryFilter.entries.forEach { filter ->
                val selected = filter == activeFilter
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) AmberAccentContainer else CharcoalSurface,
                    border = BorderStroke(1.dp, if (selected) AmberAccent else CharcoalOutline),
                    modifier = Modifier
                        .clickable { activeFilter = filter }
                        .testTag("gallery_filter_${filter.name.lowercase()}")
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) AmberAccent else MutedText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredPhotos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, CharcoalOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(AmberAccentContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = AmberAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (photos.isEmpty()) "Your darkroom is empty" else "No matching photographs",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Capture shots with the guided camera or import an existing photo from your phone to grade it offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedText
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onOpenCamera,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberAccent,
                                contentColor = CharcoalBg
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Camera", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, CharcoalOutline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Import from Phone", color = IvoryText, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredPhotos, key = { it.id }) { photo ->
                    val challengeTitle = remember(photo.challengeId) {
                        ChallengeCatalog.findById(photo.challengeId)?.categoryLabel
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(0.8.dp, CharcoalOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.82f)
                            .clickable { onOpenPhoto(photo) }
                            .testTag("gallery_photo_${photo.id}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = File(photo.displayPath),
                                contentDescription = "Photograph ${photo.id}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (photo.isFavorite) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(CircleShape)
                                        .background(PureBlack.copy(alpha = 0.65f))
                                        .padding(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Favorite,
                                        contentDescription = "Favorite",
                                        tint = AmberAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (photo.isEdited) {
                                    SubtleBadge(
                                        text = "EDITED",
                                        backgroundColor = AmberAccentContainer.copy(alpha = 0.92f),
                                        textColor = AmberAccent
                                    )
                                } else if (challengeTitle != null) {
                                    SubtleBadge(
                                        text = challengeTitle.uppercase(),
                                        textColor = IvoryText
                                    )
                                }
                                if (photo.challengeId != null && photo.isEdited) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Challenge photo",
                                        tint = AmberAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
