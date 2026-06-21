package com.example

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.data.AppDatabase
import com.example.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class GestureNavigationAccessibilityService : AccessibilityService(), GestureOverlayManager.GestureCallback {

    private lateinit var overlayManager: GestureOverlayManager
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var isServiceActive = false

    companion object {
        private const val TAG = "GestureNavService"
        var isRunning = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "onCreate()")
        overlayManager = GestureOverlayManager(this, this)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d(TAG, "onServiceConnected()")
        isRunning = true
        isServiceActive = true

        // Observe Room settings reactively and apply updates to our overlay
        val db = AppDatabase.getInstance(this)
        val repository = SettingsRepository(db.gestureSettingsDao())

        serviceScope.launch {
            repository.settingsFlow.collectLatest { settings ->
                Log.d(TAG, "New settings received: $settings")
                overlayManager.updateSettings(settings)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        // No action required on normal accessibility event tracking, we handle gestures locally
    }

    override fun onInterrupt() {
        Log.d(TAG, "onInterrupt()")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.d(TAG, "onUnbind()")
        isRunning = false
        isServiceActive = false
        overlayManager.hideOverlay()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy()")
        isRunning = false
        isServiceActive = false
        overlayManager.hideOverlay()
        serviceScope.cancel()
        super.onDestroy()
    }

    // Gesture Callbacks from Overlay Manager
    override fun onHomeAction() {
        Log.d(TAG, "Executing Home Action")
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    override fun onBackAction() {
        Log.d(TAG, "Executing Back Action")
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    override fun onRecentsAction() {
        Log.d(TAG, "Executing Recents Action")
        performGlobalAction(GLOBAL_ACTION_RECENTS)
    }
}
