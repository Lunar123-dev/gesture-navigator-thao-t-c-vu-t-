package com.example

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.example.data.AppDatabase
import com.example.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class GestureNavigationTileService : TileService() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        private const val TAG = "GestureNavTile"
    }

    override fun onStartListening() {
        super.onStartListening()
        Log.d(TAG, "onStartListening")
        updateTileState()
    }

    override fun onStopListening() {
        Log.d(TAG, "onStopListening")
        super.onStopListening()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val isServiceEnabled = PermissionUtils.isAccessibilityServiceEnabled(this)

        serviceScope.launch {
            val db = AppDatabase.getInstance(applicationContext)
            val repository = SettingsRepository(db.gestureSettingsDao())
            val settings = repository.getSettings()

            launch(Dispatchers.Main) {
                if (!isServiceEnabled) {
                    tile.state = Tile.STATE_INACTIVE
                    tile.label = "Cử chỉ: Chưa cấp quyền"
                } else if (!settings.isActive) {
                    tile.state = Tile.STATE_INACTIVE
                    tile.label = "Cử chỉ: Đang Tắt"
                } else {
                    tile.state = Tile.STATE_ACTIVE
                    tile.label = "Cử chỉ: Đang Bật"
                }
                tile.updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        Log.d(TAG, "onClick")
        val isServiceEnabled = PermissionUtils.isAccessibilityServiceEnabled(this)

        if (!isServiceEnabled) {
            // Service not enabled in system Settings. Route to Onboarding / main config so they can permit it
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(intent)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } else {
            // Service is active, toggle local overlay activity status
            serviceScope.launch {
                val db = AppDatabase.getInstance(applicationContext)
                val repository = SettingsRepository(db.gestureSettingsDao())
                val settings = repository.getSettings()
                val newActiveState = !settings.isActive
                repository.saveSettings(settings.copy(isActive = newActiveState))

                launch(Dispatchers.Main) {
                    updateTileState()
                }
            }
        }
    }
}
