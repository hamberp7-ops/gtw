package com.volpower.gesture

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppState {
    private val _isGestureActive = MutableStateFlow(false)
    val isGestureActive: StateFlow<Boolean> = _isGestureActive.asStateFlow()

    private val _isScreenBlackedOut = MutableStateFlow(false)
    val isScreenBlackedOut: StateFlow<Boolean> = _isScreenBlackedOut.asStateFlow()

    fun setGestureActive(active: Boolean) {
        _isGestureActive.value = active
    }

    fun setScreenBlackedOut(blackedOut: Boolean) {
        _isScreenBlackedOut.value = blackedOut
    }
}
