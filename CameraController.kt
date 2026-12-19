package com.example.camera

import android.content.Context
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.data.model.CameraCapabilities
import com.example.data.model.FlashPreference
import com.example.engine.CompositionAnalyzer
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class CameraController(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var activeCamera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    var currentLensFacing: Int = CameraSelector.LENS_FACING_BACK
        private set

    fun bind(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        lensFacing: Int,
        flashPreference: FlashPreference,
        analyzer: CompositionAnalyzer?,
        hasHorizonSensor: Boolean,
        onCapabilitiesReady: (CameraCapabilities) -> Unit,
        onError: (String) -> Unit
    ) {
        currentLensFacing = lensFacing
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            runCatching {
                val provider = future.get()
                cameraProvider = provider

                val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)

                val selectedFacing = when {
                    lensFacing == CameraSelector.LENS_FACING_FRONT && hasFront -> CameraSelector.LENS_FACING_FRONT
                    hasBack -> CameraSelector.LENS_FACING_BACK
                    hasFront -> CameraSelector.LENS_FACING_FRONT
                    else -> {
                        onError("No physical camera sensor detected on this device.")
                        return@addListener
                    }
                }
                currentLensFacing = selectedFacing

                val selector = CameraSelector.Builder()
                    .requireLensFacing(selectedFacing)
                    .build()

                val aspectStrategy = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY

                val preview = Preview.Builder()
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setAspectRatioStrategy(aspectStrategy)
                            .build()
                    )
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val captureResSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(aspectStrategy)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .build()

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setJpegQuality(97)
                    .setResolutionSelector(captureResSelector)
                    .setFlashMode(mapFlashMode(flashPreference))
                    .build()

                val useCases = mutableListOf<androidx.camera.core.UseCase>(preview, capture)

                if (analyzer != null) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setResolutionSelector(
                            ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(320, 240),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                        )
                        .build()
                        .also { it.setAnalyzer(analysisExecutor, analyzer) }
                    imageAnalysis = analysis
                    useCases.add(analysis)
                } else {
                    imageAnalysis?.clearAnalyzer()
                    imageAnalysis = null
                }

                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    *useCases.toTypedArray()
                )
                activeCamera = camera
                imageCapture = capture

                val info = camera.cameraInfo
                val expState = info.exposureState
                val zoomState = info.zoomState.value

                val capabilities = CameraCapabilities(
                    hasRearCamera = hasBack,
                    hasFrontCamera = hasFront,
                    hasFlashUnit = info.hasFlashUnit(),
                    supportsExposureCompensation = expState.isExposureCompensationSupported,
                    minExposureIndex = expState.exposureCompensationRange.lower,
                    maxExposureIndex = expState.exposureCompensationRange.upper,
                    exposureStepEv = expState.exposureCompensationStep.toFloat(),
                    minZoomRatio = zoomState?.minZoomRatio ?: 1f,
                    maxZoomRatio = (zoomState?.maxZoomRatio ?: 1f).coerceAtLeast(1f),
                    hasHorizonSensor = hasHorizonSensor,
                    activeLensLabel = if (selectedFacing == CameraSelector.LENS_FACING_FRONT) "Front" else "Rear"
                )
                onCapabilitiesReady(capabilities)
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Unable to start the camera viewfinder.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun setFlashMode(preference: FlashPreference) {
        imageCapture?.flashMode = mapFlashMode(preference)
    }

    fun setZoomRatio(ratio: Float) {
        val camera = activeCamera ?: return
        val state = camera.cameraInfo.zoomState.value ?: return
        val clamped = ratio.coerceIn(state.minZoomRatio, state.maxZoomRatio)
        camera.cameraControl.setZoomRatio(clamped)
    }

    fun setExposureIndex(index: Int) {
        val camera = activeCamera ?: return
        val state = camera.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) return
        val clamped = index.coerceIn(
            state.exposureCompensationRange.lower,
            state.exposureCompensationRange.upper
        )
        camera.cameraControl.setExposureCompensationIndex(clamped)
    }

    fun focusAt(previewView: PreviewView, x: Float, y: Float) {
        val camera = activeCamera ?: return
        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
        ).setAutoCancelDuration(3, TimeUnit.SECONDS).build()
        camera.cameraControl.startFocusAndMetering(action)
    }

    fun capturePhoto(
        outputFile: File,
        onSaved: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError("Camera is still initializing.")
            return
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    onSaved(outputFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    onError(exception.localizedMessage ?: "Photo capture failed.")
                }
            }
        )
    }

    fun release() {
        runCatching { imageAnalysis?.clearAnalyzer() }
        runCatching { cameraProvider?.unbindAll() }
        analysisExecutor.shutdownNow()
    }

    private fun mapFlashMode(preference: FlashPreference): Int = when (preference) {
        FlashPreference.OFF -> ImageCapture.FLASH_MODE_OFF
        FlashPreference.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashPreference.ON -> ImageCapture.FLASH_MODE_ON
    }
}
