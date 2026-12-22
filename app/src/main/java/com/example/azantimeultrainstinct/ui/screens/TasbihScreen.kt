package com.example.azantimeultrainstinct.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.azantimeultrainstinct.data.model.AppStrings
import com.example.azantimeultrainstinct.ui.PrayerTimeViewModel

enum class DhikrPreset(val target: Int?) {
    SUBHANALLAH(33),
    ALHAMDULILLAH(33),
    ALLAHUAKBAR(33),
    UNNAMED(null);

    fun label(strings: com.example.azantimeultrainstinct.data.model.StringMap): String = when (this) {
        SUBHANALLAH -> strings.subhanallah
        ALHAMDULILLAH -> strings.alhamdulillah
        ALLAHUAKBAR -> strings.allahuakbar
        UNNAMED -> ""
    }
}

@Composable
fun TasbihScreen(
    viewModel: PrayerTimeViewModel,
    modifier: Modifier = Modifier
) {
    val appLanguage by viewModel.appLanguage.collectAsState()
    val strings = AppStrings.get(appLanguage)
    val haptic = LocalHapticFeedback.current

    var activePreset by rememberSaveable { mutableStateOf(DhikrPreset.SUBHANALLAH) }
    var presetCount by rememberSaveable { mutableIntStateOf(0) }
    val freeTasbihCount by viewModel.freeTasbihCount.collectAsState()
    var isPressed by remember { mutableStateOf(false) }

    val isUnnamed = activePreset == DhikrPreset.UNNAMED
    val displayCount = if (isUnnamed) freeTasbihCount else presetCount
    val target = activePreset.target

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = spring(dampingRatio = 0.4f),
        label = "btnScale"
    )

    val targetReached = target != null && displayCount >= target

    val primaryColor = MaterialTheme.colorScheme.primary
    val activeColor by animateColorAsState(
        targetValue = if (targetReached) Color(0xFF4CAF50) else primaryColor,
        label = "activeColor"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header & Dhikr Selector Chips
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = strings.tasbihTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Preset Phrase Chips: SubhanAllah (33), Alhamdulillah (33), Allahu Akbar (33), Unnamed persistent counter
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DhikrPreset.entries.forEach { preset ->
                    val isSelected = preset == activePreset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (preset != activePreset) {
                                activePreset = preset
                                if (preset != DhikrPreset.UNNAMED) {
                                    presetCount = 0
                                }
                            }
                        },
                        label = {
                            if (preset == DhikrPreset.UNNAMED) {
                                Icon(
                                    imageVector = Icons.Default.AllInclusive,
                                    contentDescription = strings.tasbihTitle,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = preset.label(strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    )
                }
            }
        }

        // Active Dhikr Title & Target Badge (hidden for the unnamed counter)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.height(60.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (!isUnnamed) {
                Text(
                    text = activePreset.label(strings),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = activeColor
                )

                Spacer(modifier = Modifier.height(6.dp))

                AnimatedVisibility(visible = targetReached) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.dhikrCompleted,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
            }
        }

        // Counter area (with a small reset button directly above the unnamed counter)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (isUnnamed) {
                IconButton(
                    onClick = {
                        viewModel.resetFreeTasbih()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = strings.resetCounter,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Large Interactive Tap Counter Circle
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(240.dp)
            ) {
                // Background Pulse Circle
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .clip(CircleShape)
                        .background(activeColor.copy(alpha = 0.15f))
                )

                // Main Interactive Button
                Surface(
                    modifier = Modifier
                        .size(190.dp)
                        .scale(scale)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (isUnnamed) {
                                viewModel.incrementFreeTasbih()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else {
                                presetCount++
                                if (target != null && presetCount % target == 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        },
                    shape = CircleShape,
                    color = activeColor,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayCount.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        if (target != null) {
                            Text(
                                text = "/ $target",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
