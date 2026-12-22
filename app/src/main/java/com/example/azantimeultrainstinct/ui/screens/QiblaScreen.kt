package com.example.azantimeultrainstinct.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.azantimeultrainstinct.data.model.AppStrings
import com.example.azantimeultrainstinct.sensors.QiblaCompassManager
import com.example.azantimeultrainstinct.ui.PrayerTimeViewModel
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun QiblaScreen(
    viewModel: PrayerTimeViewModel,
    modifier: Modifier = Modifier
) {
    val azimuth by viewModel.azimuth.collectAsState()
    val qiblaBearing by viewModel.qiblaBearing.collectAsState()
    val userLocation by viewModel.userLocation.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val strings = AppStrings.get(appLanguage)

    DisposableEffect(Unit) {
        viewModel.startCompass()
        onDispose {
            viewModel.stopCompass()
        }
    }

    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()

    // Smooth rotation angle animation
    val animatedAzimuth by animateFloatAsState(targetValue = azimuth, label = "azimuth")

    // Relative angle in [-180, 180] range where 0 means pointed straight at Qibla
    val diff = (qiblaBearing - animatedAzimuth + 360) % 360
    val deltaAngle = if (diff > 180) diff - 360 else diff
    val isAligned = abs(deltaAngle) <= 6f

    // Trigger haptic feedback vibration when user aligns with Qibla
    LaunchedEffect(isAligned) {
        if (isAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // High-contrast, theme-aware success colors
    val alignedGreen = if (isDark) Color(0xFF66BB6A) else Color(0xFF2E7D32)
    val alignedCardBackground = if (isDark) Color(0xFF1E3A2B) else Color(0xFFE8F5E9)
    val alignedTextColor = if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)

    val primaryColor = MaterialTheme.colorScheme.primary
    val ringColor by animateColorAsState(
        targetValue = if (isAligned) alignedGreen else primaryColor,
        label = "ringColor"
    )

    val distanceKm = remember(userLocation.latitude, userLocation.longitude) {
        QiblaCompassManager.calculateDistanceToMecca(
            userLocation.latitude,
            userLocation.longitude
        )
    }

    val topIndicatorPath = remember { Path() }
    val labelPaint = remember(isDark) {
        android.graphics.Paint().apply {
            color = if (isDark) android.graphics.Color.LTGRAY else android.graphics.Color.DKGRAY
            textSize = 30f
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header & Instruction Banner
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = strings.qiblaCompassTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Interactive Turn Guidance Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isAligned) alignedCardBackground else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    val icon = when {
                        isAligned -> Icons.Default.CheckCircle
                        deltaAngle > 0 -> Icons.AutoMirrored.Filled.RotateRight
                        else -> Icons.AutoMirrored.Filled.RotateLeft
                    }
                    val iconTint = if (isAligned) alignedGreen else MaterialTheme.colorScheme.primary

                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        val mainInstruction = when {
                            isAligned -> strings.facingQibla
                            deltaAngle > 0 -> strings.turnRight(deltaAngle.toInt())
                            else -> strings.turnLeft(abs(deltaAngle).toInt())
                        }
                        val subInstruction = when {
                            isAligned -> strings.directlyAligned
                            deltaAngle > 0 -> strings.rotateClockwise
                            else -> strings.rotateCounterClockwise
                        }

                        Text(
                            text = mainInstruction,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = subInstruction,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isAligned) alignedTextColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Compass Rose & Target Pointer
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(280.dp)
        ) {
            // Straight-Ahead Device Top Indicator (12 o'clock marker)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerTop = Offset(size.width / 2, 8.dp.toPx())
                topIndicatorPath.reset()
                topIndicatorPath.moveTo(centerTop.x, centerTop.y + 12.dp.toPx())
                topIndicatorPath.lineTo(centerTop.x - 10.dp.toPx(), centerTop.y)
                topIndicatorPath.lineTo(centerTop.x + 10.dp.toPx(), centerTop.y)
                topIndicatorPath.close()
                drawPath(
                    path = topIndicatorPath,
                    color = if (isAligned) ringColor else Color.Red
                )
            }

            // GPU-accelerated Outer Compass Dial (rotates inverse of device azimuth without relayout)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = -animatedAzimuth }
            ) {
                val center = Offset(size.width / 2, size.height / 2)
                val radius = size.width / 2 - 24.dp.toPx()

                // Outer Dial Ring
                drawCircle(
                    color = ringColor.copy(alpha = 0.25f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 10.dp.toPx())
                )

                for (i in 0 until 360 step 15) {
                    val angleRad = Math.toRadians((i - 90).toDouble())
                    val isCardinal = i % 90 == 0
                    val innerR = if (isCardinal) radius - 16.dp.toPx() else radius - 8.dp.toPx()
                    val outerR = radius - 2.dp.toPx()

                    val startX = center.x + innerR * cos(angleRad).toFloat()
                    val startY = center.y + innerR * sin(angleRad).toFloat()
                    val endX = center.x + outerR * cos(angleRad).toFloat()
                    val endY = center.y + outerR * sin(angleRad).toFloat()

                    drawLine(
                        color = if (i == 0) Color.Red else ringColor.copy(alpha = 0.5f),
                        start = Offset(startX, startY),
                        end = Offset(endX, endY),
                        strokeWidth = if (isCardinal) 3.5.dp.toPx() else 1.5.dp.toPx()
                    )

                    if (isCardinal) {
                        val label = when (i) {
                            0 -> "N"
                            90 -> "E"
                            180 -> "S"
                            270 -> "W"
                            else -> ""
                        }
                        labelPaint.color = if (i == 0) {
                            android.graphics.Color.RED
                        } else if (isDark) {
                            android.graphics.Color.LTGRAY
                        } else {
                            android.graphics.Color.DKGRAY
                        }
                        val textR = radius - 30.dp.toPx()
                        val textX = center.x + textR * cos(angleRad).toFloat()
                        val textY = center.y + textR * sin(angleRad).toFloat() + 10f
                        drawContext.canvas.nativeCanvas.drawText(label, textX, textY, labelPaint)
                    }
                }
            }

            // Direction Arrow pointing to Qibla (GPU-accelerated rotation)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = diff },
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = "Qibla Direction",
                        tint = ringColor,
                        modifier = Modifier.size(50.dp)
                    )
                }
            }

            // Center Kaaba Icon
            KaabaIcon(isAligned = isAligned)
        }

        // Details & Sensor Calibration Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isAligned) alignedCardBackground else MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Qibla Angle Column
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.targetQibla,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAligned) alignedTextColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${qiblaBearing.toInt()}° ${getCompassDirection(qiblaBearing)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Divider Line
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .width(1.dp)
                            .background(
                                color = (if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.3f)
                            )
                    )

                    // Phone Heading Column
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.phoneHeading,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAligned) alignedTextColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${animatedAzimuth.toInt()}° ${getCompassDirection(animatedAzimuth)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Divider Line
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .width(1.dp)
                            .background(
                                color = (if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.3f)
                            )
                    )

                    // Distance to Mecca Column
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.distanceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAligned) alignedTextColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$distanceKm ${strings.kmSuffix}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Compass Accuracy & Flatness Note
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CompassCalibration,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = (if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.holdFlatNotice,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = (if (isAligned) alignedTextColor else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

fun getCompassDirection(bearing: Float): String {
    val normalized = (bearing % 360 + 360) % 360
    return when {
        normalized >= 337.5 || normalized < 22.5 -> "N"
        normalized >= 22.5 && normalized < 67.5 -> "NE"
        normalized >= 67.5 && normalized < 112.5 -> "E"
        normalized >= 112.5 && normalized < 157.5 -> "SE"
        normalized >= 157.5 && normalized < 202.5 -> "S"
        normalized >= 202.5 && normalized < 247.5 -> "SW"
        normalized >= 247.5 && normalized < 292.5 -> "W"
        normalized >= 292.5 && normalized < 337.5 -> "NW"
        else -> "N"
    }
}

@Composable
fun KaabaIcon(
    modifier: Modifier = Modifier,
    isAligned: Boolean = false
) {
    val goldColor = Color(0xFFFFD700)
    val cubeColor = Color(0xFF1E1E1E)
    val glowColor = Color(0xFF4CAF50)

    Box(
        modifier = modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(if (isAligned) glowColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
            .border(
                width = 3.dp,
                color = if (isAligned) glowColor else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(36.dp)) {
            val w = size.width
            val h = size.height

            // Main Black Cube Body of Kaaba
            drawRoundRect(
                color = cubeColor,
                size = Size(w, h),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Golden Kiswa Band near top
            drawRect(
                color = goldColor,
                topLeft = Offset(0f, h * 0.22f),
                size = Size(w, h * 0.14f)
            )

            // Golden Bab al-Kaaba (Door) on lower right
            drawRoundRect(
                color = goldColor,
                topLeft = Offset(w * 0.58f, h * 0.48f),
                size = Size(w * 0.26f, h * 0.42f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}
