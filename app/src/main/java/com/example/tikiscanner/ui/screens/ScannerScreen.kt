package com.example.tikiscanner.ui.screens

import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.NetworkTransport
import com.example.tikiscanner.data.model.PermissionSummary
import com.example.tikiscanner.data.preferences.UserPreferences
import com.example.tikiscanner.ui.components.GlassSurface
import com.example.tikiscanner.ui.components.NetworkStatusIndicator
import com.example.tikiscanner.ui.components.PremiumButton
import com.example.tikiscanner.ui.components.PremiumButtonStyle
import com.example.tikiscanner.ui.components.ScannerOverlay
import com.example.tikiscanner.ui.theme.TikiColors
import com.example.tikiscanner.ui.theme.TikiTextStyles
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ScannerScreen(
    telemetry: LiveTelemetryState,
    orientationFlow: StateFlow<Triple<Float, Float, Float>>,
    permissions: PermissionSummary,
    preferences: UserPreferences,
    onRequestCameraPermission: () -> Unit,
    onSavePoint: (locationLabel: String, notes: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    val (pitchDeg, rollDeg, azimuthDeg) = orientationFlow.collectAsStateWithLifecycle().value

    var isScanning by remember { mutableStateOf(true) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var locationLabel by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }

    val tierColor = telemetry.primaryTier.themedColor()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A101C))
    ) {
        if (permissions.cameraGranted) {
            CameraPreviewSurface(
                preferBackCamera = preferences.preferBackCamera,
                onCameraReady = { cam ->
                    boundCamera = cam
                    cameraError = null
                },
                onCameraError = { err -> cameraError = err },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                palette.neonBlue.copy(alpha = 0.25f),
                                Color(0xFF0D1422)
                            )
                        )
                    )
            )
        }

        // Light top/bottom gradient scrim for readable overlays without hiding camera
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x66080B12),
                            Color(0x0A080B12),
                            Color(0x88080B12)
                        )
                    )
                )
        )

        ScannerOverlay(
            isScanning = isScanning,
            tier = telemetry.primaryTier,
            showGrid = preferences.cameraReticleGrid,
            rollDeg = rollDeg,
            pitchDeg = pitchDeg
        )

        // Top HUD Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NetworkStatusIndicator(
                transport = telemetry.activeTransport,
                tier = telemetry.primaryTier
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = telemetry.arCoreStatus.uppercase(),
                    style = TikiTextStyles.TechLabel.copy(
                        fontSize = 9.sp,
                        color = if (telemetry.arCoreSupported) palette.electricCyan else palette.textPrimary
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.secondaryBackground.copy(alpha = 0.88f))
                        .border(0.8.dp, palette.glassBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )

                if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                    IconButton(
                        onClick = {
                            torchEnabled = !torchEnabled
                            boundCamera?.cameraControl?.enableTorch(torchEnabled)
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.secondaryBackground.copy(alpha = 0.9f))
                            .border(0.8.dp, palette.glassBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = "Toggle Flashlight",
                            tint = if (torchEnabled) palette.signalMedium else palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Camera permission / error card
        if (!permissions.cameraGranted || cameraError != null) {
            GlassSurface(
                accentTint = palette.neonBlue,
                elevated = true,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = palette.neonBlue,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = if (!permissions.cameraGranted) "Camera Optical HUD" else "Camera Unavailable",
                        style = MaterialTheme.typography.headlineMedium.copy(color = palette.textPrimary)
                    )
                    Text(
                        text = cameraError ?: "Enable camera access to overlay real-time RF telemetry onto your physical environment.",
                        color = palette.textSecondary,
                        fontSize = 13.sp
                    )
                    if (!permissions.cameraGranted) {
                        PremiumButton(
                            text = "Enable Camera",
                            onClick = onRequestCameraPermission,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Bottom Floating Signal Panel + Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassSurface(
                accentTint = tierColor,
                elevated = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isScanning) "SCANNING ACTIVE" else "HOLD MODE",
                                style = TikiTextStyles.TechLabel.copy(
                                    color = if (isScanning) tierColor else palette.textMuted
                                )
                            )
                            Text(
                                text = "• ${azimuthDeg.toInt()}° AZ",
                                style = TikiTextStyles.TechLabel.copy(color = palette.textMuted)
                            )
                        }
                        Text(
                            text = telemetry.primarySourceLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                        val detailLine = when (telemetry.activeTransport) {
                            NetworkTransport.WIFI ->
                                "${telemetry.wifi.bandLabel} · ${telemetry.wifi.wifiStandard}"
                            NetworkTransport.CELLULAR ->
                                "${telemetry.cellular.networkType} · ${telemetry.cellular.simStateLabel}"
                            NetworkTransport.NONE -> "Connect Wi-Fi or Cellular to sample"
                        }
                        Text(
                            text = detailLine,
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = telemetry.primaryDbm?.let { "$it" } ?: "--",
                            style = TikiTextStyles.MetricLarge.copy(
                                color = tierColor,
                                fontSize = 30.sp
                            )
                        )
                        Text(
                            text = "dBm · ${telemetry.primaryQualityPercent}%",
                            style = TikiTextStyles.TechLabel.copy(
                                color = palette.textSecondary,
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PremiumButton(
                    text = if (isScanning) "Pause Radar" else "Start Scan",
                    icon = if (isScanning) Icons.Rounded.Stop else Icons.Rounded.Radar,
                    style = PremiumButtonStyle.SECONDARY,
                    onClick = { isScanning = !isScanning },
                    modifier = Modifier.weight(1f)
                )
                PremiumButton(
                    text = "Save Point",
                    icon = Icons.Rounded.AddLocationAlt,
                    style = PremiumButtonStyle.PRIMARY,
                    onClick = {
                        locationLabel = ""
                        notesText = ""
                        showSaveDialog = true
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    AnimatedVisibility(visible = showSaveDialog, enter = fadeIn(), exit = fadeOut()) {
        val quickZones = listOf("Workspace", "Living Room", "Hallway", "Bedroom", "Corner", "Balcony")
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = palette.secondaryBackground,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            title = {
                Text(
                    text = "Tag Signal Coordinate",
                    style = MaterialTheme.typography.headlineMedium
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Reading: ${telemetry.primaryDbm?.let { "$it dBm" } ?: "Offline"} (${telemetry.primaryQualityPercent}%)",
                        color = tierColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickZones.take(3).forEach { zone ->
                            QuickZoneChip(
                                label = zone,
                                selected = locationLabel == zone,
                                onClick = { locationLabel = zone },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickZones.drop(3).forEach { zone ->
                            QuickZoneChip(
                                label = zone,
                                selected = locationLabel == zone,
                                onClick = { locationLabel = zone },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = locationLabel,
                        onValueChange = { locationLabel = it },
                        label = { Text("Location Label") },
                        placeholder = { Text("e.g. North Desk") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.neonBlue,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.neonBlue,
                            unfocusedBorderColor = palette.glassBorder,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSavePoint(
                            locationLabel.ifBlank { "Captured Point" },
                            notesText
                        )
                        showSaveDialog = false
                    }
                ) {
                    Text("SAVE POINT", color = palette.neonBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("CANCEL", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun QuickZoneChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TikiColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) palette.neonBlue.copy(alpha = 0.16f)
                else palette.elevatedSurface
            )
            .border(
                0.8.dp,
                if (selected) palette.neonBlue else palette.hairlineDivider,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (selected) palette.neonBlue else palette.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun CameraPreviewSurface(
    preferBackCamera: Boolean,
    onCameraReady: (Camera) -> Unit,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, preferBackCamera) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var provider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val desiredSelector = if (preferBackCamera) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }
                val selector = if (provider?.hasCamera(desiredSelector) == true) {
                    desiredSelector
                } else if (provider?.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) == true) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }

                provider?.unbindAll()
                val camera = provider?.bindToLifecycle(lifecycleOwner, selector, preview)
                if (camera != null) onCameraReady(camera)
            } catch (e: Exception) {
                onCameraError(e.localizedMessage ?: "Camera initialization failed")
            }
        }, executor)

        onDispose {
            runCatching { provider?.unbindAll() }
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
