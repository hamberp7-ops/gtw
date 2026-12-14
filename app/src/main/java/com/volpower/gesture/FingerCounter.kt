package com.volpower.gesture

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

enum class DetectedGesture {
    NONE,
    ONE_FINGER,
    TWO_FINGERS
}

class FingerCounter {
    private var lastCandidate: DetectedGesture = DetectedGesture.NONE
    private var consecutiveCount: Int = 0

    fun reset() {
        lastCandidate = DetectedGesture.NONE
        consecutiveCount = 0
    }

    fun processLandmarks(landmarks: List<NormalizedLandmark>): DetectedGesture {
        if (landmarks.size < 21) {
            reset()
            return DetectedGesture.NONE
        }

        val indexUp = landmarks[8].y() < landmarks[6].y() - 0.02f
        val middleUp = landmarks[12].y() < landmarks[10].y() - 0.02f
        val ringDown = landmarks[16].y() > landmarks[14].y()
        val pinkyDown = landmarks[20].y() > landmarks[18].y()

        val candidate = when {
            indexUp && !middleUp && ringDown && pinkyDown -> DetectedGesture.ONE_FINGER
            indexUp && middleUp && ringDown && pinkyDown -> DetectedGesture.TWO_FINGERS
            else -> DetectedGesture.NONE
        }

        if (candidate == DetectedGesture.NONE) {
            reset()
            return DetectedGesture.NONE
        }

        if (candidate == lastCandidate) {
            consecutiveCount++
        } else {
            lastCandidate = candidate
            consecutiveCount = 1
        }

        return if (consecutiveCount >= GestureConfig.REQUIRED_CONSECUTIVE_FRAMES) {
            candidate
        } else {
            DetectedGesture.NONE
        }
    }
}
