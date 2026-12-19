package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.PhotoEntity
import com.example.data.repository.ChallengeCatalog
import com.example.ui.components.SpecPill
import com.example.ui.components.SubtleBadge
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.PureBlack
import com.example.ui.theme.ScrimDark
import com.example.ui.viewmodel.MainViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhotoDetailScreen(
    photo: PhotoEntity,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenEditor: (PhotoEntity) -> Unit
) {
    val context = LocalContext.current
    var showOriginal by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val activeFile = if (showOriginal || !photo.isEdited) {
        File(photo.originalPath)
    } else {
        File(photo.editedPath!!)
    }

    val challenge = remember(photo.challengeId) { ChallengeCatalog.findById(photo.challengeId) }
    val dateLabel = remember(photo.createdAt) {
        SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(photo.createdAt))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        AsyncImage(
            model = activeFile,
            contentDescription = "Full resolution photograph",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 86.dp)
                .pointerInput(photo.isEdited) {
                    if (photo.isEdited) {
                        detectTapGestures(
                            onPress = {
                                showOriginal = true
                                tryAwaitRelease()
                                showOriginal = false
                            }
                        )
                    }
                }
        )

        // Top Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = ScrimDark) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("photo_detail_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = IvoryText
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (photo.isEdited) {
                    SubtleBadge(
                        text = if (showOriginal) "ORIGINAL" else (photo.appliedFilterName ?: "EDITED"),
                        backgroundColor = if (showOriginal) ScrimDark else AmberAccent,
                        textColor = if (showOriginal) IvoryText else CharcoalBg
                    )
                }
                if (challenge != null) {
                    SubtleBadge(text = challenge.title)
                }
            }
            Surface(shape = CircleShape, color = ScrimDark) {
                IconButton(
                    onClick = { viewModel.toggleFavorite(photo) },
                    modifier = Modifier.testTag("photo_favorite_button")
                ) {
                    Icon(
                        imageVector = if (photo.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite),
                        tint = if (photo.isFavorite) AmberAccent else IvoryText
                    )
                }
            }
        }

        // Bottom Metadata & Actions Bar
        Surface(
            color = CharcoalSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, CharcoalOutline),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = IvoryText
                        )
                        val res = if (photo.width > 0 && photo.height > 0) {
                            "${photo.width} × ${photo.height} px"
                        } else {
                            photo.sourceLabel
                        }
                        Text(
                            text = "$res · Original preserved offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedText
                        )
                    }
                    if (photo.isEdited) {
                        SpecPill(label = "Hold photo: Compare")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (photo.isEdited) {
                        IconButton(
                            onClick = { showOriginal = !showOriginal },
                            modifier = Modifier.testTag("photo_compare_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Compare,
                                contentDescription = stringResource(R.string.cd_compare),
                                tint = if (showOriginal) AmberAccent else IvoryText
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val shareUri = viewModel.photoRepository.storage.getShareUri(photo.displayPath)
                            if (shareUri != null) {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/jpeg"
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share photograph"))
                            } else {
                                viewModel.notifyMessage("Unable to share this file")
                            }
                        },
                        modifier = Modifier.testTag("photo_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share),
                            tint = IvoryText
                        )
                    }
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("photo_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = AlertRed
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = { onOpenEditor(photo) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberAccent,
                            contentColor = CharcoalBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("photo_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Studio", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = CharcoalSurface,
            title = { Text("Delete photograph?", color = IvoryText) },
            text = {
                Text(
                    "This removes both the original and any edited copy stored inside FRAMEORA.",
                    color = MutedText
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deletePhoto(photo, onDeleted = onBack)
                    }
                ) {
                    Text("Delete", color = AlertRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = IvoryText)
                }
            }
        )
    }
}
