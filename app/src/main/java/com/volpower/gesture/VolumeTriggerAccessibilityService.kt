package com.volpower.gesture

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat

class VolumeTriggerAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastVolUpTimeMs = 0L
    private var lastActionTimeMs = 0L

    private var cameraEngine: CameraGestureEngine? = null
    private var blackOverlayView: View? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Tidak memproses event UI apa pun agar 0 beban di latar belakang
    }

    override fun onInterrupt() {
        deactivateGestureMode()
    }

    override fun onDestroy() {
        deactivateGestureMode()
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP && event.action == KeyEvent.ACTION_DOWN) {
            val now = SystemClock.uptimeMillis()
            if (now - lastVolUpTimeMs <= GestureConfig.DOUBLE_PRESS_WINDOW_MS) {
                lastVolUpTimeMs = 0L
                toggleGestureMode()
                return true
            } else {
                lastVolUpTimeMs = now
            }
        }
        return super.onKeyEvent(event)
    }

    private fun toggleGestureMode() {
        if (AppState.isGestureActive.value) {
            deactivateGestureMode()
        } else {
            activateGestureMode()
        }
    }

    private fun activateGestureMode() {
        val hasCamera = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCamera) return

        mainHandler.post {
            val engine = CameraGestureEngine(this) { gesture ->
                handleGesture(gesture)
            }
            val started = engine.start()
            if (started) {
                cameraEngine = engine
                AppState.setGestureActive(true)
                vibratePattern(longArrayOf(0, 70))
            }
        }
    }

    private fun deactivateGestureMode() {
        mainHandler.post {
            cameraEngine?.stop()
            cameraEngine = null
            hideBlackScreenOverlay()
            AppState.setGestureActive(false)
            vibratePattern(longArrayOf(0, 50, 60, 50))
        }
    }

    private fun handleGesture(gesture: DetectedGesture) {
        val now = SystemClock.uptimeMillis()
        if (now - lastActionTimeMs < GestureConfig.ACTION_COOLDOWN_MS) return

        when (gesture) {
            DetectedGesture.ONE_FINGER -> {
                if (!AppState.isScreenBlackedOut.value) {
                    lastActionTimeMs = now
                    mainHandler.post { turnScreenOffOrLock() }
                }
            }
            DetectedGesture.TWO_FINGERS -> {
                if (AppState.isScreenBlackedOut.value) {
                    lastActionTimeMs = now
                    mainHandler.post { wakeScreenUp() }
                }
            }
            DetectedGesture.NONE -> Unit
        }
    }

    private fun turnScreenOffOrLock() {
        if (GestureConfig.USE_HARD_LOCK_ON_GESTURE_ONE) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            showBlackScreenOverlay()
        }
    }

    private fun showBlackScreenOverlay() {
        if (blackOverlayView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val overlay = View(this).apply {
            setBackgroundColor(Color.BLACK)
            keepScreenOn = true
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE
        ).apply {
            screenBrightness = 0.01f
        }

        try {
            wm.addView(overlay, params)
            blackOverlayView = overlay
            AppState.setScreenBlackedOut(true)
        } catch (_: Exception) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }
    }

    private fun hideBlackScreenOverlay() {
        val view = blackOverlayView ?: return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        try {
            wm.removeViewImmediate(view)
        } catch (_: Exception) { }
        blackOverlayView = null
        AppState.setScreenBlackedOut(false)
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenUp() {
        hideBlackScreenOverlay()
        try {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            val wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "VolPowerGesture:WakeLock"
            )
            wakeLock.acquire(1500L)
        } catch (_: Exception) { }
    }

    private fun vibratePattern(timings: LongArray) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        } catch (_: Exception) { }
    }
}
