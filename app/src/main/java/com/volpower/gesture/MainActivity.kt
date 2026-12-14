package com.volpower.gesture

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var switchStatus: MaterialSwitch

    private var requestedCameraThisSession = false
    private var openedAccessibilityThisSession = false

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            promptAccessibilityIfNeeded()
        } else {
            Toast.makeText(
                this,
                "Izin kamera diperlukan agar gestur angka 1 & 2 bisa bekerja.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        switchStatus = findViewById(R.id.switchStatus)

        // Switch sengaja tidak bisa dipencet
        switchStatus.isEnabled = false
        switchStatus.isClickable = false
        switchStatus.isFocusable = false

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AppState.isGestureActive.collect { isActive ->
                    updateStatusUi(isActive)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Langsung minta izin otomatis saat app dibuka tanpa tombol tambahan di UI
        if (!hasCameraPermission()) {
            if (!requestedCameraThisSession) {
                requestedCameraThisSession = true
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        } else {
            promptAccessibilityIfNeeded()
        }
    }

    private fun promptAccessibilityIfNeeded() {
        if (!isAccessibilityEnabled() && !openedAccessibilityThisSession) {
            openedAccessibilityThisSession = true
            Toast.makeText(
                this,
                "Aktifkan 'VolPower Volume Trigger' di menu Aksesibilitas",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    private fun updateStatusUi(isActive: Boolean) {
        switchStatus.isChecked = isActive
        tvStatus.text = getString(if (isActive) R.string.status_on else R.string.status_off)
        tvStatus.setTextColor(
            if (isActive) Color.parseColor("#4ADE80") else Color.parseColor("#666666")
        )
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expectedComponent = "$packageName/${VolumeTriggerAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
