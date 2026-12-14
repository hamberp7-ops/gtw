package com.volpower.gesture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraGestureEngine(
    private val context: Context,
    private val onGestureDetected: (DetectedGesture) -> Unit
) : LifecycleOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private var cameraProvider: ProcessCameraProvider? = null
    private var handLandmarker: HandLandmarker? = null
    private var analysisExecutor: ExecutorService? = null
    private val fingerCounter = FingerCounter()

    @Volatile
    private var isRunning = false
    private var lastFrameAnalyzedMs = 0L

    fun start(): Boolean {
        if (isRunning) return true
        return try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(GestureConfig.HAND_MODEL_ASSET)
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.6f)
                .setMinHandPresenceConfidence(0.6f)
                .build()

            handLandmarker = HandLandmarker.createFromOptions(context, options)
            analysisExecutor = Executors.newSingleThreadExecutor()
            fingerCounter.reset()

            lifecycleRegistry.currentState = Lifecycle.State.CREATED
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED

            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    cameraProvider = provider

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()

                    val executor = analysisExecutor ?: return@addListener
                    imageAnalysis.setAnalyzer(executor) { imageProxy ->
                        analyzeFrame(imageProxy)
                    }

                    provider.unbindAll()
                    provider.bindToLifecycle(
                        this,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        imageAnalysis
                    )
                    isRunning = true
                } catch (e: Exception) {
                    Log.e(TAG, "Gagal membuka kamera depan", e)
                    stop()
                }
            }, ContextCompat.getMainExecutor(context))

            true
        } catch (e: Exception) {
            Log.e(TAG, "Gagal inisialisasi MediaPipe HandLandmarker", e)
            stop()
            false
        }
    }

    private fun analyzeFrame(imageProxy: ImageProxy) {
        try {
            val now = SystemClock.uptimeMillis()
            if (now - lastFrameAnalyzedMs < GestureConfig.FRAME_INTERVAL_MS) {
                return
            }
            lastFrameAnalyzedMs = now

            val landmarker = handLandmarker ?: return
            val bitmap = imageProxyToRotatedBitmap(imageProxy)
            val mpImage = BitmapImageBuilder(bitmap).build()
            val result = landmarker.detect(mpImage)

            val firstHand = result.landmarks().firstOrNull()
            if (firstHand != null) {
                val gesture = fingerCounter.processLandmarks(firstHand)
                if (gesture != DetectedGesture.NONE) {
                    onGestureDetected(gesture)
                }
            } else {
                fingerCounter.reset()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error analisis frame", e)
        } finally {
            imageProxy.close()
        }
    }

    private fun imageProxyToRotatedBitmap(imageProxy: ImageProxy): Bitmap {
        val rawBitmap = imageProxy.toBitmap()
        val rotation = imageProxy.imageInfo.rotationDegrees
        if (rotation == 0) return rawBitmap

        val matrix = Matrix().apply {
            postRotate(rotation.toFloat())
            postScale(-1f, 1f)
        }
        return Bitmap.createBitmap(
            rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
        )
    }

    fun stop() {
        isRunning = false
        try {
            cameraProvider?.unbindAll()
        } catch (_: Exception) { }
        cameraProvider = null

        try {
            handLandmarker?.close()
        } catch (_: Exception) { }
        handLandmarker = null

        analysisExecutor?.shutdownNow()
        analysisExecutor = null

        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED &&
            lifecycleRegistry.currentState != Lifecycle.State.INITIALIZED
        ) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        fingerCounter.reset()
    }

    companion object {
        private const val TAG = "CameraGestureEngine"
    }
}
