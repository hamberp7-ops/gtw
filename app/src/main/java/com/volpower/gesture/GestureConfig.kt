package com.volpower.gesture

object GestureConfig {
    const val DOUBLE_PRESS_WINDOW_MS = 450L
    const val FRAME_INTERVAL_MS = 200L
    const val REQUIRED_CONSECUTIVE_FRAMES = 3
    const val ACTION_COOLDOWN_MS = 1500L
    const val HAND_MODEL_ASSET = "hand_landmarker.task"

    /**
     * false (DEFAULT): Gestur "1" memakai layar hitam penuh (Black Screen Sleep Overlay)
     *                  kecerahan minimum sehingga kamera depan tetap bisa mendeteksi
     *                  gestur "2" untuk menghidupkan layar kembali.
     * true           : Gestur "1" langsung mengunci layar lewat GLOBAL_ACTION_LOCK_SCREEN
     *                  (Android otomatis memblokir kamera saat layar hardware mati).
     */
    const val USE_HARD_LOCK_ON_GESTURE_ONE = false
}
