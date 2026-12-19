package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Exposure
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiSceneUiState
import com.example.camera.CameraController
import com.example.data.model.CompositionFeedback
import com.example.data.model.CompositionGuideType
import com.example.data.model.FlashPreference
import com.example.data.model.TimerSeconds
import com.example.data.repository.ChallengeCatalog
import com.example.engine.CompositionAnalyzer
import com.example.engine.HorizonReading
import com.example.engine.HorizonSensorManager
import com.example.ui.components.AiCompositionOverlay
import com.example.ui.components.CompositionOverlayCanvas
import com.example.ui.components.FrameoraMark
import com.example.ui.components.ShutterButton
import com.example.ui.components.SpecPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberAccentContainer
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.CharcoalOutline
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CharcoalSurfaceHigh
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LevelGreen
import com.example.ui.theme.MutedText
import com.example.ui.theme.PureBlack
import com.example.ui.theme.ScrimDark
import com.example.ui.theme.ScrimSoft
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    viewModel: MainViewModel,
    onOpenGallery: () -> Unit,
    onOpenChallengeDetail: (String) -> Unit,
    onOpenPhotoDetail: (Long) -> Unit,
    onOpenEditor: (Long, String?) -> Unit = { id, _ -> onOpenPhotoDetail(id) }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val capabilities by viewModel.cameraCapabilities.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val activeChallengeId by viewModel.activeChallengeId.collectAsStateWithLifecycle()
    val requestedGuide by viewModel.requestedGuide.collectAsStateWithLifecycle()
    val aiSceneState by viewModel.aiSceneState.collectAsStateWithLifecycle()
    val aiTracking by viewModel.aiTrackingResult.collectAsStateWithLifecycle()
    val recentCapture by viewModel.recentCaptureForReview.collectAsStateWithLifecycle()

    val activeChallenge = remember(activeChallengeId) { ChallengeCatalog.findById(activeChallengeId) }
    val latestPhoto = photos.firstOrNull()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) permissionDeniedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionDeniedOnce) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        CameraPermissionGate(
            permanentlyDenied = permissionDeniedOnce,
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
                context.startActivity(intent)
            },
            onOpenGallery = onOpenGallery
        )
        return
    }

    // Live camera state
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashPref by remember { mutableStateOf(FlashPreference.OFF) }
    var timerMode by remember { mutableStateOf(TimerSeconds.OFF) }
    var activeGuide by remember(settings.defaultGuide) { mutableStateOf(settings.defaultGuide) }
    var showGuidePicker by remember { mutableStateOf(false) }
    var showExposureSlider by remember { mutableStateOf(false) }
    var showHorizon by remember(settings.showHorizonLevel) { mutableStateOf(settings.showHorizonLevel) }
    var selectedZoom by remember { mutableFloatStateOf(1f) }
    var exposureIndex by remember { mutableIntStateOf(0) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var aiDetailsExpanded by remember { mutableStateOf(false) }

    var countdownRemaining by remember { mutableIntStateOf(0) }
    var isCapturing by remember { mutableStateOf(false) }
    var showCaptureFlash by remember { mutableStateOf(false) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var showPerfectHapticSent by remember { mutableStateOf(false) }

    var horizonReading by remember { mutableStateOf(HorizonReading()) }
    var compositionFeedback by remember {
        mutableStateOf(CompositionFeedback("Framing ready — tap subject to focus", true))
    }

    val latestZoom by rememberUpdatedState(selectedZoom)
    val latestMaxZoom by rememberUpdatedState(capabilities.maxZoomRatio)
    val latestMinZoom by rememberUpdatedState(capabilities.minZoomRatio)
    val latestLensFacing by rememberUpdatedState(lensFacing)
    val latestGuide by rememberUpdatedState(activeGuide)
    val latestHorizonRoll by rememberUpdatedState(
        if (horizonReading.isSensorAvailable) horizonReading.rollDegrees else 0f
    )

    // Subtle haptic cue the moment user locks "Perfect framing!"
    LaunchedEffect(aiTracking?.isPerfectFraming) {
        val perfect = aiTracking?.isPerfectFraming == true
        if (perfect && !showPerfectHapticSent && settings.enableHaptics) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            showPerfectHapticSent = true
        } else if (!perfect) {
            showPerfectHapticSent = false
        }
    }

    LaunchedEffect(requestedGuide) {
        if (requestedGuide != null) {
            activeGuide = requestedGuide!!
            viewModel.consumeRequestedGuide()
        }
    }

    val controller = remember { CameraController(context) }
    val horizonSensor = remember { HorizonSensorManager(context) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    DisposableEffect(horizonSensor) {
        horizonSensor.start { reading -> horizonReading = reading }
        onDispose { horizonSensor.stop() }
    }

    DisposableEffect(controller) {
        onDispose { controller.release() }
    }

    // Always bind analyzer when AI hints or AI target tracking are available
    val analyzer = remember {
        CompositionAnalyzer(
            guideProvider = { latestGuide },
            horizonTiltProvider = { latestHorizonRoll },
            onFeedback = { feedback -> compositionFeedback = feedback },
            tracker = viewModel.compositionTracker,
            isFrontCameraProvider = { latestLensFacing == CameraSelector.LENS_FACING_FRONT },
            currentZoomProvider = { latestZoom },
            maxZoomProvider = { latestMaxZoom },
            onTrackingResult = { tracking -> viewModel.updateAiTrackingResult(tracking) }
        )
    }

    var autoAnalysisTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner, lensFacing) {
        cameraError = null
        controller.bind(
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            lensFacing = lensFacing,
            flashPreference = flashPref,
            analyzer = analyzer,
            hasHorizonSensor = horizonSensor.isAvailable,
            onCapabilitiesReady = { caps ->
                viewModel.updateCapabilities(caps)
                selectedZoom = 1f.coerceIn(caps.minZoomRatio, caps.maxZoomRatio)
                exposureIndex = 0.coerceIn(caps.minExposureIndex, caps.maxExposureIndex)
            },
            onError = { err -> cameraError = err }
        )
    }

    // Automatically run one initial scene analysis when the live rear camera opens and stabilizes
    LaunchedEffect(hasCameraPermission, lensFacing, activeChallengeId) {
        if (hasCameraPermission && !autoAnalysisTriggered &&
            lensFacing == CameraSelector.LENS_FACING_BACK &&
            activeChallengeId == null &&
            aiSceneState is AiSceneUiState.Idle
        ) {
            delay(1400L)
            val bmp = previewView.bitmap
            if (bmp != null && bmp.width > 32 && bmp.height > 32) {
                autoAnalysisTriggered = true
                viewModel.analyzeCameraFrameForComposition(bmp)
            }
        }
    }

    LaunchedEffect(flashPref) { controller.setFlashMode(flashPref) }
    LaunchedEffect(selectedZoom) { controller.setZoomRatio(selectedZoom) }
    LaunchedEffect(exposureIndex) { controller.setExposureIndex(exposureIndex) }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1300)
            focusPoint = null
        }
    }

    fun triggerAiSceneAnalysis() {
        val frameBitmap = previewView.bitmap
        if (frameBitmap == null) {
            viewModel.notifyMessage("Camera preview is still warming up.")
            return
        }
        viewModel.dismissCaptureReview()
        aiDetailsExpanded = true
        if (settings.enableHaptics) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        viewModel.analyzeCameraFrameForComposition(frameBitmap)
    }

    fun triggerCapture() {
        if (isCapturing || countdownRemaining > 0) return
        viewModel.dismissCaptureReview()
        scope.launch {
            if (timerMode.seconds > 0) {
                for (t in timerMode.seconds downTo 1) {
                    countdownRemaining = t
                    if (settings.enableHaptics) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    delay(1000L)
                }
                countdownRemaining = 0
            }
            isCapturing = true
            showCaptureFlash = true
            if (settings.enableHaptics) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            val outputFile: File = viewModel.photoRepository.storage.createOriginalCaptureFile()
            controller.capturePhoto(
                outputFile = outputFile,
                onSaved = { file ->
                    isCapturing = false
                    showCaptureFlash = false
                    viewModel.onPhotoCaptured(file)
                },
                onError = { err ->
                    isCapturing = false
                    showCaptureFlash = false
                    viewModel.notifyMessage(err)
                }
            )
            delay(140)
            showCaptureFlash = false
        }
    }

    val density = LocalDensity.current
    val activeAiRec = (aiSceneState as? AiSceneUiState.Active)?.recommendation

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        // Real hardware CameraX Preview with tap-to-focus AND pinch-to-zoom
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        focusPoint = offset
                        controller.focusAt(previewView, offset.x, offset.y)
                        if (settings.enableHaptics) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoomChange, _ ->
                        if (abs(zoomChange - 1f) > 0.005f) {
                            val updated = (latestZoom * zoomChange)
                                .coerceIn(latestMinZoom, latestMaxZoom)
                            selectedZoom = updated
                        }
                    }
                }
                .testTag("camera_preview_view")
        )

        // Manual Composition Overlay Guides + Hardware Horizon Level
        if (activeAiRec == null) {
            CompositionOverlayCanvas(
                guideType = activeGuide,
                showHorizon = showHorizon,
                horizonRollDegrees = horizonReading.rollDegrees,
                isHorizonLevel = horizonReading.isLevel,
                isHorizonSensorAvailable = horizonReading.isSensorAvailable,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Shoot Framed AI Recommended Target Rectangle + Real-Time Tracked Subject Arrow
            AiCompositionOverlay(
                targetFrame = activeAiRec.targetFrame,
                trackingResult = aiTracking,
                modifier = Modifier.fillMaxSize()
            )
            if (showHorizon && horizonReading.isSensorAvailable) {
                CompositionOverlayCanvas(
                    guideType = CompositionGuideType.NONE,
                    showHorizon = true,
                    horizonRollDegrees = horizonReading.rollDegrees,
                    isHorizonLevel = horizonReading.isLevel,
                    isHorizonSensorAvailable = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Tap-to-focus reticle
        focusPoint?.let { pt ->
            val halfPx = with(density) { 30.dp.roundToPx() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(pt.x.roundToInt() - halfPx, pt.y.roundToInt() - halfPx) }
                    .size(60.dp)
                    .border(1.5.dp, AmberAccent, RoundedCornerShape(10.dp))
            )
        }

        // Shutter blink overlay
        AnimatedVisibility(
            visible = showCaptureFlash,
            enter = fadeIn(tween(40)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.72f))
            )
        }

        // Camera Error Banner
        cameraError?.let { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ScrimDark,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Countdown number overlay
        if (countdownRemaining > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(PureBlack.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "$countdownRemaining",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = MaterialTheme.typography.displayLarge.fontSize * 2.2f
                    ),
                    color = AmberAccent
                )
            }
        }

        // Top Control Bar (capability-aware!)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(PureBlack.copy(alpha = 0.80f), Color.Transparent)
                    )
                )
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (capabilities.hasFlashUnit) {
                    IconButton(
                        onClick = {
                            flashPref = when (flashPref) {
                                FlashPreference.OFF -> FlashPreference.AUTO
                                FlashPreference.AUTO -> FlashPreference.ON
                                FlashPreference.ON -> FlashPreference.OFF
                            }
                        },
                        modifier = Modifier.testTag("camera_flash_button")
                    ) {
                        Icon(
                            imageVector = when (flashPref) {
                                FlashPreference.OFF -> Icons.Filled.FlashOff
                                FlashPreference.AUTO -> Icons.Filled.FlashAuto
                                FlashPreference.ON -> Icons.Filled.FlashOn
                            },
                            contentDescription = stringResource(R.string.cd_flash),
                            tint = if (flashPref == FlashPreference.OFF) IvoryText else AmberAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                // Timer cycle button
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (timerMode != TimerSeconds.OFF) AmberAccentContainer else Color.Transparent,
                    modifier = Modifier
                        .clickable { timerMode = timerMode.next() }
                        .testTag("camera_timer_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = stringResource(R.string.cd_timer),
                            tint = if (timerMode != TimerSeconds.OFF) AmberAccent else IvoryText,
                            modifier = Modifier.size(18.dp)
                        )
                        if (timerMode != TimerSeconds.OFF) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = timerMode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberAccent
                            )
                        }
                    }
                }

                // Guide overlay button
                IconButton(
                    onClick = { showGuidePicker = !showGuidePicker },
                    modifier = Modifier.testTag("camera_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.GridOn,
                        contentDescription = stringResource(R.string.cd_grid),
                        tint = if (activeGuide != CompositionGuideType.NONE || showGuidePicker) AmberAccent else IvoryText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Horizon level button (only if accelerometer exists)
                if (horizonSensor.isAvailable) {
                    IconButton(
                        onClick = { showHorizon = !showHorizon },
                        modifier = Modifier.testTag("camera_horizon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Straighten,
                            contentDescription = stringResource(R.string.cd_horizon),
                            tint = when {
                                showHorizon && horizonReading.isLevel -> LevelGreen
                                showHorizon -> AmberAccent
                                else -> IvoryText
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Exposure slider toggle (only if hardware supports EV compensation)
                if (capabilities.supportsExposureCompensation) {
                    IconButton(
                        onClick = { showExposureSlider = !showExposureSlider },
                        modifier = Modifier.testTag("camera_exposure_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Exposure,
                            contentDescription = "Exposure adjustment",
                            tint = if (showExposureSlider || exposureIndex != 0) AmberAccent else IvoryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Expandable composition guide chips
            AnimatedVisibility(visible = showGuidePicker) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompositionGuideType.entries.forEach { guide ->
                        val selected = guide == activeGuide
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AmberAccentContainer else ScrimDark,
                            border = BorderStroke(
                                1.dp,
                                if (selected) AmberAccent else CharcoalOutline
                            ),
                            modifier = Modifier.clickable {
                                activeGuide = guide
                                showGuidePicker = false
                                if (activeAiRec != null) {
                                    viewModel.clearAiComposition()
                                }
                            }
                        ) {
                            Text(
                                text = guide.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) AmberAccent else IvoryText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // AI Scene State Feedback Area OR Regular Live Composition Pill
            when (val state = aiSceneState) {
                is AiSceneUiState.Analyzing -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = ScrimDark,
                            border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.7f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = AmberAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Analyzing scene for ideal framing…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IvoryText
                                )
                            }
                        }
                    }
                }

                is AiSceneUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ScrimDark,
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryText,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = { triggerAiSceneAnalysis() }) {
                                Text("Retry", color = AmberAccent)
                            }
                            IconButton(onClick = { viewModel.clearAiComposition() }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss error",
                                    tint = MutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                is AiSceneUiState.Active -> {
                    val rec = state.recommendation
                    val pct = aiTracking?.matchPercent ?: 0
                    val isPerfect = aiTracking?.isPerfectFraming == true
                    val guidanceText = aiTracking?.guidance ?: "Align ${rec.primarySubject} inside the target frame"
                    val accentColor = when {
                        isPerfect -> LevelGreen
                        pct >= 62 -> AmberAccent
                        else -> IvoryText
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Primary Match Percentage & Real-Time Guidance Pill + Live Progress Bar
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ScrimDark,
                            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { aiDetailsExpanded = !aiDetailsExpanded }
                                .testTag("ai_match_banner")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accentColor.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accentColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = guidanceText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isPerfect) LevelGreen else IvoryText,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = if (aiDetailsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = "Toggle framing details",
                                        tint = MutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { (pct / 100f).coerceIn(0f, 1f) },
                                    color = accentColor,
                                    trackColor = CharcoalOutline.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            }
                        }

                        // Expandable Scene Recommendation Card
                        AnimatedVisibility(visible = aiDetailsExpanded) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ScrimDark,
                                border = BorderStroke(1.dp, CharcoalOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${rec.sceneType.uppercase()} · ${rec.compositionRule.uppercase()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberAccent
                                            )
                                            Text(
                                                text = rec.primarySubject,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = IvoryText
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { triggerAiSceneAnalysis() }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Refresh,
                                                    contentDescription = "Analyze scene again",
                                                    tint = AmberAccent,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                            IconButton(onClick = { viewModel.clearAiComposition() }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Clear target frame",
                                                    tint = MutedText,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = rec.whatToPhotograph,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryText
                                    )
                                    Text(
                                        text = "Why it works: ${rec.compositionReason}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryText.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "Foreground: ${rec.foregroundElements} · Background: ${rec.backgroundElements}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText
                                    )
                                    Text(
                                        text = "Angle: ${rec.cameraAngle} · ${rec.distanceAdvice}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText
                                    )
                                    Text(
                                        text = "Light: ${rec.lightingNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        val clampedTargetZoom = rec.recommendedZoom
                                            .coerceIn(capabilities.minZoomRatio, capabilities.maxZoomRatio)
                                        if (capabilities.maxZoomRatio > 1.05f) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = AmberAccentContainer,
                                                border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.6f)),
                                                modifier = Modifier.clickable {
                                                    selectedZoom = clampedTargetZoom
                                                }
                                            ) {
                                                Text(
                                                    text = String.format(Locale.US, "Match %.1f× Zoom", clampedTargetZoom),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = AmberAccent,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                        SpecPill(label = rec.positioningAdvice.take(26))
                                    }
                                }
                            }
                        }
                    }
                }

                is AiSceneUiState.Idle -> {
                    if (settings.showLiveCompositionHints) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = ScrimSoft,
                                border = BorderStroke(
                                    1.dp,
                                    if (compositionFeedback.isOptimal) LevelGreen.copy(alpha = 0.55f)
                                    else AmberAccent.copy(alpha = 0.5f)
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (compositionFeedback.isOptimal) LevelGreen else AmberAccent)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = compositionFeedback.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IvoryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Challenge Mini Coach Banner (only when AI overlay isn't occupying top space)
            if (activeAiRec == null && activeChallenge != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ScrimDark,
                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clickable { onOpenChallengeDetail(activeChallenge.id) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = activeChallenge.referenceImageRes),
                            contentDescription = activeChallenge.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = activeChallenge.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IvoryText,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = activeChallenge.viewfinderHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.clearActiveChallenge() }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss challenge guide",
                                tint = MutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls Overlay
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, PureBlack.copy(alpha = 0.88f))
                    )
                )
                .padding(bottom = 16.dp, top = 12.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Post-Capture Quick Review Strip (View / Edit / Retake)
            AnimatedVisibility(
                visible = recentCapture != null,
                enter = slideInVertically { it / 2 } + fadeIn(),
                exit = slideOutVertically { it / 2 } + fadeOut()
            ) {
                recentCapture?.let { saved ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, LevelGreen.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("capture_review_strip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsyncImage(
                                model = File(saved.displayPath),
                                contentDescription = "Captured photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        viewModel.dismissCaptureReview()
                                        onOpenPhotoDetail(saved.id)
                                    }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved to gallery",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = LevelGreen
                                )
                                Text(
                                    text = if (activeAiRec != null) "Tap Edit for AI look or Retake" else "View or keep shooting",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.dismissCaptureReview()
                                    onOpenPhotoDetail(saved.id)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Visibility,
                                    contentDescription = "View captured photo",
                                    tint = IvoryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.dismissCaptureReview()
                                    onOpenEditor(saved.id, activeAiRec?.suggestedFilterId)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = "Edit captured photo",
                                    tint = AmberAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.dismissCaptureReview() }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = "Retake photo",
                                    tint = MutedText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Optional EV Compensation Slider
            AnimatedVisibility(visible = showExposureSlider && capabilities.supportsExposureCompensation) {
                val evValue = exposureIndex * capabilities.exposureStepEv
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ScrimDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%+.1f EV", evValue),
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberAccent,
                            modifier = Modifier.width(56.dp)
                        )
                        Slider(
                            value = exposureIndex.toFloat(),
                            onValueChange = { exposureIndex = it.roundToInt() },
                            valueRange = capabilities.minExposureIndex.toFloat()..capabilities.maxExposureIndex.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = AmberAccent,
                                activeTrackColor = AmberAccent,
                                inactiveTrackColor = CharcoalOutline
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // AI Frame CTA + Hardware Zoom Pills Row
            val zoomOptions = remember(capabilities.minZoomRatio, capabilities.maxZoomRatio) {
                listOf(1.0f, 1.5f, 2.0f, 3.0f).filter {
                    it >= capabilities.minZoomRatio && it <= capabilities.maxZoomRatio
                }.ifEmpty { listOf(1.0f) }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                // Shoot Framed AI Scene Analysis Trigger
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (activeAiRec != null) AmberAccent else AmberAccentContainer,
                    border = BorderStroke(1.2.dp, AmberAccent),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(enabled = aiSceneState !is AiSceneUiState.Analyzing) {
                            triggerAiSceneAnalysis()
                        }
                        .testTag("ai_frame_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Analyze scene with AI",
                            tint = if (activeAiRec != null) CharcoalBg else AmberAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (activeAiRec != null) "Re-Frame" else "AI Frame",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (activeAiRec != null) CharcoalBg else AmberAccent
                        )
                    }
                }

                if (zoomOptions.size > 1) {
                    zoomOptions.forEach { z ->
                        val active = abs(selectedZoom - z) < 0.12f
                        Surface(
                            shape = CircleShape,
                            color = if (active) AmberAccentContainer else ScrimDark,
                            border = BorderStroke(1.dp, if (active) AmberAccent else CharcoalOutline),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { selectedZoom = z }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (z % 1f == 0f) "${z.toInt()}×" else String.format(Locale.US, "%.1f×", z),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) AmberAccent else IvoryText
                                )
                            }
                        }
                    }
                }
            }

            // Shutter Row: Gallery Thumbnail | Shutter | Switch Camera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CharcoalSurfaceHigh,
                    border = BorderStroke(1.5.dp, IvoryText.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .size(54.dp)
                        .clickable {
                            if (latestPhoto != null) onOpenPhotoDetail(latestPhoto.id)
                            else onOpenGallery()
                        }
                        .testTag("camera_gallery_button")
                ) {
                    if (latestPhoto != null) {
                        AsyncImage(
                            model = File(latestPhoto.displayPath),
                            contentDescription = stringResource(R.string.cd_gallery_thumb),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_gallery_thumb),
                                tint = MutedText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                ShutterButton(
                    onClick = { triggerCapture() },
                    isBusy = isCapturing,
                    countdownActive = countdownRemaining > 0,
                    contentDescription = stringResource(R.string.cd_shutter)
                )

                if (capabilities.hasFrontCamera && capabilities.hasRearCamera) {
                    Surface(
                        shape = CircleShape,
                        color = CharcoalSurfaceHigh.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CharcoalOutline),
                        modifier = Modifier
                            .size(54.dp)
                            .clickable {
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                    CameraSelector.LENS_FACING_FRONT
                                } else {
                                    CameraSelector.LENS_FACING_BACK
                                }
                                if (activeAiRec != null) {
                                    viewModel.clearAiComposition()
                                }
                            }
                            .testTag("camera_switch_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Cameraswitch,
                                contentDescription = stringResource(R.string.cd_switch_camera),
                                tint = IvoryText,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(54.dp))
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionGate(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGallery: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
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
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(AmberAccentContainer)
                        .border(1.dp, AmberAccent.copy(alpha = 0.45f), CircleShape)
                ) {
                    FrameoraMark(size = 38.dp)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "FRAMEORA",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberAccent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.permission_camera_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.permission_camera_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberAccent,
                        contentColor = CharcoalBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("grant_camera_permission_button")
                ) {
                    Text(
                        text = stringResource(
                            if (permanentlyDenied) R.string.permission_open_settings
                            else R.string.permission_grant_camera
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenGallery,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CharcoalOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Browse Gallery & Filters",
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText
                    )
                }
            }
        }
    }
}
