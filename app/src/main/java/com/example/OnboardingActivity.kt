package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme

class OnboardingActivity : ComponentActivity() {

    private var hasAccessibility by mutableStateOf(false)
    private var hasOverlay by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        checkPermissions()

        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    OnboardingScreen(
                        modifier = Modifier.padding(innerPadding),
                        hasAccessibility = hasAccessibility,
                        hasOverlay = hasOverlay,
                        onRequestOverlay = { requestOverlayPermission() },
                        onRequestAccessibility = { requestAccessibilityPermission() },
                        onProceed = { proceedToConfig() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
        // Micro-interaction: Auto-advance if settings were completed
        if (hasAccessibility && hasOverlay) {
            proceedToConfig()
        }
    }

    private fun checkPermissions() {
        hasAccessibility = PermissionUtils.isAccessibilityServiceEnabled(this)
        hasOverlay = PermissionUtils.isOverlayPermissionEnabled(this)
    }

    private fun requestOverlayPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }
    }

    private fun requestAccessibilityPermission() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        startActivity(intent)
    }

    private fun proceedToConfig() {
        val intent = Intent(this, ConfigurationActivity::class.java)
        startActivity(intent)
        finish()
    }
}

@Composable
fun OnboardingScreen(
    modifier: Modifier = Modifier,
    hasAccessibility: Boolean,
    hasOverlay: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onProceed: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .padding(24.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // Large Premium Title
        Text(
            text = "Gesture Navigator",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Hệ thống Điều hướng Cử chỉ Thông minh",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // Custom drawing representing gesture screen interaction
        Box(
            modifier = Modifier
                .size(160.dp)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(24.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            val primaryColor = MaterialTheme.colorScheme.primary
            val tertiaryColor = MaterialTheme.colorScheme.tertiary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val phoneW = size.width * 0.45f
                val phoneH = size.height * 0.7f

                // Draw mock screen
                drawRoundRect(
                    color = primaryColor,
                    topLeft = androidx.compose.ui.geometry.Offset(cx - phoneW / 2f, cy - phoneH / 2f),
                    size = androidx.compose.ui.geometry.Size(phoneW, phoneH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f, 16f),
                    style = Stroke(width = 4f)
                )

                // Swipe arcs representation
                drawArc(
                    color = tertiaryColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(cx - phoneW / 4f, cy + phoneH / 2.5f),
                    size = androidx.compose.ui.geometry.Size(phoneW / 2f, phoneW / 2f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )

                // Swipe line
                drawCircle(
                    color = tertiaryColor,
                    center = androidx.compose.ui.geometry.Offset(cx, cy + phoneH / 3.5f),
                    radius = 8f
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Ứng dụng cần cấp các quyền hệ thống dưới đây để kích hoạt tính năng phát hiện cử chỉ vuốt và điều hướng thay thế thanh 3 nút cũ.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Step 1: Draw Over Other Apps Permission
        PermissionCard(
            title = "1. Quyền Vẽ trên ứng dụng khác",
            description = "Cho phép ứng dụng đặt vùng chạm thông minh siêu mỏng ở cạnh dưới màn hình để bắt đầu cử chỉ vuốt.",
            isGranted = hasOverlay,
            onRequest = onRequestOverlay,
            buttonText = "Cấp quyền Overlay"
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Step 2: Accessibility Permission
        PermissionCard(
            title = "2. Dịch vụ Hỗ trợ Tiếp cận",
            description = "Yêu cầu dịch vụ này để giả lập các hành động hệ thống (Quay lại, Màn hình chính, Đa nhiệm) mà không cần Root.",
            isGranted = hasAccessibility,
            onRequest = onRequestAccessibility,
            buttonText = "Kích hoạt dịch vụ"
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Continue Button (Only shown or styled differently if active)
        AnimatedVisibility(visible = hasOverlay && hasAccessibility) {
            Button(
                onClick = onProceed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = "Bắt đầu Cấu hình",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (!(hasOverlay && hasAccessibility)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Info",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Vui lòng hoàn thành cả 2 cài đặt phía trên",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onRequest: () -> Unit,
    buttonText: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGranted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.linearGradient(
                colors = if (isGranted) {
                    listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), Color.Transparent)
                } else {
                    listOf(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f), Color.Transparent)
                }
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                if (isGranted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Đã cấp quyền",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Chưa cấp quyền",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Text(
                text = description,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
            )

            if (!isGranted) {
                Button(
                    onClick = onRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text(text = buttonText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Quyền Đã Được Cấp",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}
