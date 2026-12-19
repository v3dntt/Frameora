package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.repository.ChallengeCatalog
import com.example.ui.components.FrameCraftBottomBar
import com.example.ui.components.FrameCraftNavRail
import com.example.ui.navigation.AppRoutes
import com.example.ui.navigation.TopTab
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.ChallengeDetailScreen
import com.example.ui.screens.ChallengesScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.PhotoDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.FrameCraftTheme
import com.example.ui.theme.PureBlack
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            FrameCraftTheme {
                FrameCraftRoot()
            }
        }
    }
}

@Composable
private fun FrameCraftRoot(
    viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val photos by viewModel.photos.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val topLevelRoutes = remember { TopTab.entries.map { it.route }.toSet() }
    val showPrimaryNav = currentRoute in topLevelRoutes
    val isCameraActive = currentRoute == TopTab.CAMERA.route

    fun switchTab(tab: TopTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = if (isCameraActive) PureBlack else CharcoalBg,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showPrimaryNav && !useNavRail) {
                    FrameCraftBottomBar(
                        currentRoute = currentRoute,
                        onSelectTab = ::switchTab,
                        isCameraActive = isCameraActive
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (showPrimaryNav && !useNavRail) innerPadding.calculateBottomPadding() else 0.dp)
            ) {
                if (showPrimaryNav && useNavRail) {
                    FrameCraftNavRail(
                        currentRoute = currentRoute,
                        onSelectTab = ::switchTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = TopTab.CAMERA.route
                    ) {
                        composable(TopTab.CAMERA.route) {
                            CameraScreen(
                                viewModel = viewModel,
                                onOpenGallery = { switchTab(TopTab.GALLERY) },
                                onOpenChallengeDetail = { id ->
                                    navController.navigate(AppRoutes.challengeDetail(id))
                                },
                                onOpenPhotoDetail = { photoId ->
                                    navController.navigate(AppRoutes.photoDetail(photoId))
                                },
                                onOpenEditor = { photoId, presetId ->
                                    navController.navigate(AppRoutes.editor(photoId, presetId))
                                }
                            )
                        }

                        composable(TopTab.DISCOVER.route) {
                            DiscoverScreen(
                                onOpenChallenge = { challenge ->
                                    navController.navigate(AppRoutes.challengeDetail(challenge.id))
                                },
                                onLaunchCameraWithGuide = { guide ->
                                    viewModel.requestCameraGuide(guide)
                                    switchTab(TopTab.CAMERA)
                                },
                                onOpenChallengesTab = { switchTab(TopTab.CHALLENGES) }
                            )
                        }

                        composable(TopTab.CHALLENGES.route) {
                            ChallengesScreen(
                                viewModel = viewModel,
                                onOpenDetail = { challenge ->
                                    navController.navigate(AppRoutes.challengeDetail(challenge.id))
                                },
                                onShootChallenge = { challenge ->
                                    viewModel.selectActiveChallenge(challenge)
                                    switchTab(TopTab.CAMERA)
                                }
                            )
                        }

                        composable(TopTab.GALLERY.route) {
                            GalleryScreen(
                                viewModel = viewModel,
                                onOpenPhoto = { photo ->
                                    navController.navigate(AppRoutes.photoDetail(photo.id))
                                },
                                onEditPhoto = { photo ->
                                    navController.navigate(AppRoutes.editor(photo.id))
                                },
                                onOpenCamera = { switchTab(TopTab.CAMERA) }
                            )
                        }

                        composable(TopTab.SETTINGS.route) {
                            SettingsScreen(viewModel = viewModel)
                        }

                        composable(
                            route = AppRoutes.CHALLENGE_DETAIL,
                            arguments = listOf(navArgument("challengeId") { type = NavType.StringType })
                        ) { entry ->
                            val challengeId = entry.arguments?.getString("challengeId")
                            val challenge = ChallengeCatalog.findById(challengeId)
                                ?: ChallengeCatalog.challenges.first()
                            ChallengeDetailScreen(
                                challenge = challenge,
                                onBack = { navController.popBackStack() },
                                onShootNow = { selected ->
                                    viewModel.selectActiveChallenge(selected)
                                    switchTab(TopTab.CAMERA)
                                },
                                onMarkStatus = { status ->
                                    viewModel.markChallengeStatus(challenge.id, status)
                                },
                                onNextChallenge = {
                                    val all = ChallengeCatalog.challenges
                                    val idx = all.indexOfFirst { it.id == challenge.id }
                                    val next = all[(idx + 1) % all.size]
                                    navController.navigate(AppRoutes.challengeDetail(next.id)) {
                                        popUpTo(AppRoutes.CHALLENGE_DETAIL) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(
                            route = AppRoutes.PHOTO_DETAIL,
                            arguments = listOf(navArgument("photoId") { type = NavType.LongType })
                        ) { entry ->
                            val photoId = entry.arguments?.getLong("photoId") ?: return@composable
                            val photo = photos.firstOrNull { it.id == photoId }
                            if (photo != null) {
                                PhotoDetailScreen(
                                    photo = photo,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenEditor = { p ->
                                        navController.navigate(AppRoutes.editor(p.id, p.appliedFilterId))
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(
                            route = AppRoutes.EDITOR,
                            arguments = listOf(
                                navArgument("photoId") { type = NavType.LongType },
                                navArgument("presetId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val photoId = entry.arguments?.getLong("photoId") ?: return@composable
                            val presetId = entry.arguments?.getString("presetId")
                            val photo = photos.firstOrNull { it.id == photoId }
                            if (photo != null) {
                                EditorScreen(
                                    photo = photo,
                                    initialPresetId = presetId,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onSaved = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }
}
