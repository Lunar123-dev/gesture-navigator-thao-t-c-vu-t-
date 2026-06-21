package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GestureSettings
import com.example.ui.SettingsViewModel
import com.example.ui.theme.MyApplicationTheme

class ConfigurationActivity : ComponentActivity() {

    private val viewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
                    ConfigurationScreen(
                        modifier = Modifier.padding(innerPadding),
                        settings = settings,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onResetSettings = { viewModel.updateSettings(GestureSettings()) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-route if permission was revoked in system settings while app was backgrounded
        val hasAccessibility = PermissionUtils.isAccessibilityServiceEnabled(this)
        val hasOverlay = PermissionUtils.isOverlayPermissionEnabled(this)
        if (!hasAccessibility || !hasOverlay) {
            val intent = Intent(this, OnboardingActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationScreen(
    modifier: Modifier = Modifier,
    settings: GestureSettings,
    onUpdateSettings: (GestureSettings) -> Unit,
    onResetSettings: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val presetColors = listOf(
        "#39FF14" to "Neon Lime",    // Bright electric green
        "#00E5FF" to "Cyan Blue",    // Radiant tech blue
        "#FF007F" to "Hot Pink",     // Bold pink
        "#FFC107" to "Amber Gold",   // High-contrast gold
        "#D0BCFF" to "Lavender"      // Royal purple
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        // App Title Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Cài đặt Cử chỉ",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Điều chỉnh các thông số và diện mạo",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            IconButton(
                onClick = onResetSettings,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset về mặc định",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Active Toggle card with haptic glow color
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (settings.isActive) "Cử chỉ: ĐANG BẬT" else "Cử chỉ: ĐANG TẮT",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (settings.isActive) {
                            Color(AndroidColor.parseColor(settings.colorHex))
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Text(
                        text = "Kích hoạt vùng quét thông minh ở cạnh đáy",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = settings.isActive,
                    onCheckedChange = { onUpdateSettings(settings.copy(isActive = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(AndroidColor.parseColor(settings.colorHex)),
                        checkedTrackColor = Color(AndroidColor.parseColor(settings.colorHex)).copy(alpha = 0.4f)
                    )
                )
            }
        }

        // 1. Gesture Zones Preview (Visual representation of left/middle/right)
        Text(
            text = "Bản đồ phân vùng Cử chỉ",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            textAlign = TextAlign.Start
        )

        // Custom drawn bar that previews left, middle, and right ratios
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(settings.leftRatio)
                            .background(Color(0xFFFF5252).copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Trái", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1.0f - settings.leftRatio - settings.rightRatio)
                            .background(Color(AndroidColor.parseColor(settings.colorHex)).copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Giữa", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(settings.rightRatio)
                            .background(Color(0xFFFF5252).copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Phải", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Quay lại (Back)", fontSize = 11.sp, color = Color(0xFFFF5252), fontWeight = FontWeight.SemiBold)
                Text("Trang chủ / Đa nhiệm (Home/Recents)", fontSize = 11.sp, color = Color(AndroidColor.parseColor(settings.colorHex)), fontWeight = FontWeight.SemiBold)
                Text("Quay lại (Back)", fontSize = 11.sp, color = Color(0xFFFF5252), fontWeight = FontWeight.SemiBold)
            }
        }

        // 2. Adjustments Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Điều chỉnh thông số",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Slider 1: barHeightDp
                Text(
                    text = "Chiều cao vùng quét: ${settings.barHeightDp} dp",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.barHeightDp.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(barHeightDp = it.toInt())) },
                    valueRange = 16f..48f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color(AndroidColor.parseColor(settings.colorHex)),
                        thumbColor = Color(AndroidColor.parseColor(settings.colorHex))
                    ),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Slider 2: sensitivityPx
                Text(
                    text = "Độ nhạy cử chỉ vuốt: ${settings.sensitivityPx} px",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.sensitivityPx.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(sensitivityPx = it.toInt())) },
                    valueRange = 30f..140f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color(AndroidColor.parseColor(settings.colorHex)),
                        thumbColor = Color(AndroidColor.parseColor(settings.colorHex))
                    ),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Slider 3: Left side ratio
                Text(
                    text = "Tỷ lệ khu vực Trái: ${(settings.leftRatio * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.leftRatio,
                    onValueChange = { onUpdateSettings(settings.copy(leftRatio = it)) },
                    valueRange = 0.15f..0.45f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color(AndroidColor.parseColor(settings.colorHex)),
                        thumbColor = Color(AndroidColor.parseColor(settings.colorHex))
                    ),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Slider 4: Right side ratio
                Text(
                    text = "Tỷ lệ khu vực Phải: ${(settings.rightRatio * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.rightRatio,
                    onValueChange = { onUpdateSettings(settings.copy(rightRatio = it)) },
                    valueRange = 0.15f..0.45f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = Color(AndroidColor.parseColor(settings.colorHex)),
                        thumbColor = Color(AndroidColor.parseColor(settings.colorHex))
                    )
                )
            }
        }

        // 3. Colors selection
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Màu sắc Chỉ hướng & Phản hồi",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    presetColors.forEach { (hex, name) ->
                        val itemColor = Color(AndroidColor.parseColor(hex))
                        val isSelected = settings.colorHex.equals(hex, ignoreCase = true)

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(itemColor)
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { onUpdateSettings(settings.copy(colorHex = hex)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = name,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Show resting instructions guide toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hiển thị vạch dẫn hướng",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Hiển thị 3 vạch mờ ở đáy màn hình khi nghỉ",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    Switch(
                        checked = settings.showIndicators,
                        onCheckedChange = { onUpdateSettings(settings.copy(showIndicators = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(AndroidColor.parseColor(settings.colorHex))
                        )
                    )
                }
            }
        }

        // 4. Haptics Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rung phản hồi (Haptic)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Rung nhẹ khi cử chỉ được thực hiện thành công",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = settings.vibrationEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(vibrationEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(AndroidColor.parseColor(settings.colorHex))
                        )
                    )
                }

                AnimatedVisibility(visible = settings.vibrationEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = "Thời gian rung: ${settings.vibrationDurationMs} ms",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = settings.vibrationDurationMs.toFloat(),
                            onValueChange = { onUpdateSettings(settings.copy(vibrationDurationMs = it.toInt())) },
                            valueRange = 10f..100f,
                            colors = SliderDefaults.colors(
                                activeTrackColor = Color(AndroidColor.parseColor(settings.colorHex)),
                                thumbColor = Color(AndroidColor.parseColor(settings.colorHex))
                            )
                        )
                    }
                }
            }
        }

        // 5. Hide System Navigation Bar Guide (ADB terminal look!)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = "ADB",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hướng dẫn Ẩn Thanh 3 nút của Hệ thống",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Để tối ưu hoá trải nghiệm vuốt toàn màn hình mượt mà của Gesture Navigator, bạn nên ẩn thanh điều hướng gốc của máy. Có hai cách để kích hoạt:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                )

                // Method A: Built in
                Text(
                    text = "Cách A: Cài đặt hệ thống (Khuyên dùng)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "Đi tới Cài đặt máy -> Hiển thị -> Thanh điều hướng -> Chọn 'Cử chỉ vuốt' hoặc 'Ẩn thanh điều hướng'.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Method B: ADB Command
                Text(
                    text = "Cách B: Sử dụng Lệnh ADB qua máy tính",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "Kết nối máy tính và chạy lệnh dưới đây để ép ẩn thanh điều hướng qua immersive mode:",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                // Terminal command display
                val adbHideCmd = "adb shell settings put global policy_control immersive.navigation=*"
                val adbRestoreCmd = "adb shell settings put global policy_control null"

                TerminalBox(command = adbHideCmd, title = "Câu lệnh ẩn")
                Spacer(modifier = Modifier.height(8.dp))
                TerminalBox(command = adbRestoreCmd, title = "Câu lệnh khôi phục lại")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun TerminalBox(command: String, title: String) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1E1E1E), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.LightGray,
                fontFamily = FontFamily.Monospace
            )

            Text(
                text = "SAO CHÉP",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("ADB Command", command)
                        clipboard.setPrimaryClip(clip)
                        Toast
                            .makeText(context, "Đã sao chép lệnh!", Toast.LENGTH_SHORT)
                            .show()
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = command,
            fontSize = 11.sp,
            color = Color(0xFF39FF14), // Neon green terminal text
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.fillMaxWidth(),
            lineHeight = 15.sp
        )
    }
}
