package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "gesture_settings")
data class GestureSettings(
    @PrimaryKey val id: Int = 1,
    val isActive: Boolean = true,
    val barHeightDp: Int = 24,       // Rest height of bottom overlay
    val sensitivityPx: Int = 60,     // Swipe distance in pixels to trigger gesture
    val leftRatio: Float = 0.3f,     // Left zone ratio (Back action)
    val rightRatio: Float = 0.3f,    // Right zone ratio (Back action)
    val vibrationEnabled: Boolean = true,
    val vibrationDurationMs: Int = 30,
    val colorHex: String = "#39FF14", // Neon bright green by default for visibility
    val showIndicators: Boolean = true
)
