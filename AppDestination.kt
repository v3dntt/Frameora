package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CAMERA(
        route = "camera",
        label = "Camera",
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt
    ),
    DISCOVER(
        route = "discover",
        label = "Discover",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore
    ),
    CHALLENGES(
        route = "challenges",
        label = "Challenges",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    GALLERY(
        route = "gallery",
        label = "Gallery",
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
}

object AppRoutes {
    const val CHALLENGE_DETAIL = "challenge_detail/{challengeId}"
    const val PHOTO_DETAIL = "photo_detail/{photoId}"
    const val EDITOR = "editor/{photoId}?presetId={presetId}"

    fun challengeDetail(challengeId: String) = "challenge_detail/$challengeId"
    fun photoDetail(photoId: Long) = "photo_detail/$photoId"
    fun editor(photoId: Long, presetId: String? = null): String {
        return if (presetId.isNullOrBlank()) {
            "editor/$photoId"
        } else {
            "editor/$photoId?presetId=$presetId"
        }
    }
}
