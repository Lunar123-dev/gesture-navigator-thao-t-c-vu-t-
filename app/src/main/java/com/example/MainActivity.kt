package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        routeDestination()
    }

    override fun onResume() {
        super.onResume()
        routeDestination()
    }

    private fun routeDestination() {
        val hasAccessibility = PermissionUtils.isAccessibilityServiceEnabled(this)
        val hasOverlay = PermissionUtils.isOverlayPermissionEnabled(this)

        if (hasAccessibility && hasOverlay) {
            val intent = Intent(this, ConfigurationActivity::class.java)
            startActivity(intent)
        } else {
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
        }
        finish()
    }
}

