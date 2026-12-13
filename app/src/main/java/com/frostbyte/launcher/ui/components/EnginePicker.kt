package com.frostbyte.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostbyte.launcher.core.launch.EngineType
import com.frostbyte.launcher.ui.theme.AccretionGold
import com.frostbyte.launcher.ui.theme.AccretionOrange
import com.frostbyte.launcher.ui.theme.GlassBorder
import com.frostbyte.launcher.ui.theme.GlassSurface
import com.frostbyte.launcher.ui.theme.IceBlue
import com.frostbyte.launcher.ui.theme.IceCyan
import com.frostbyte.launcher.ui.theme.TextSecondary
import com.frostbyte.launcher.ui.theme.CosmicViolet

/**
 * Engine selection card for profile creation/editing.
 * Shows available engines with visual indicators for platform support.
 */
@Composable
fun EnginePicker(
    selectedEngine: EngineType,
    onEngineSelected: (EngineType) -> Unit,
    modifier: Modifier = Modifier,
    showDescriptions: Boolean = true
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Game Engine",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = selectedEngine.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = IceBlue
            )
        }

        // Engine options
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EngineOptionCard(
                engine = EngineType.JAVA_VANILLA,
                isSelected = selectedEngine == EngineType.JAVA_VANILLA,
                onClick = { onEngineSelected(EngineType.JAVA_VANILLA) },
                showDescription = showDescriptions
            )
            EngineOptionCard(
                engine = EngineType.TORCH_RUST,
                isSelected = selectedEngine == EngineType.TORCH_RUST,
                onClick = { onEngineSelected(EngineType.TORCH_RUST) },
                showDescription = showDescriptions
            )
            EngineOptionCard(
                engine = EngineType.HORIZON_RUST,
                isSelected = selectedEngine == EngineType.HORIZON_RUST,
                onClick = { onEngineSelected(EngineType.HORIZON_RUST) },
                showDescription = showDescriptions,
                isAvailable = false // Not on Android yet
            )
        }
    }
}

@Composable
private fun EngineOptionCard(
    engine: EngineType,
    isSelected: Boolean,
    onClick: () -> Unit,
    showDescription: Boolean,
    isAvailable: Boolean = true
) {
    val (surfaceColor, borderColor, textColor, accentColor) = when {
        !isAvailable -> {
            val disabledSurface = GlassSurface.copy(alpha = 0.2f)
            val disabledBorder = GlassBorder.copy(alpha = 0.15f)
            val disabledText = TextSecondary.copy(alpha = 0.5f)
            disabledSurface to disabledBorder to disabledText to TextSecondary.copy(alpha = 0.4f)
        }
        isSelected -> GlassSurface to IceBlue to MaterialTheme.colorScheme.onSurface to IceBlue
        else -> GlassSurface.copy(alpha = 0.5f) to GlassBorder to MaterialTheme.colorScheme.onSurface to TextSecondary
    }

    val engineIcon = when (engine) {
        EngineType.JAVA_VANILLA -> Icons.Filled.Coffee
        EngineType.TORCH_RUST -> Icons.Filled.FlashOn
        EngineType.HORIZON_RUST -> Icons.Filled.RocketLaunch
    }

    val accentGradient = when (engine) {
        EngineType.JAVA_VANILLA -> listOf(IceBlue, IceCyan)
        EngineType.TORCH_RUST -> listOf(AccretionOrange, AccretionGold)
        EngineType.HORIZON_RUST -> listOf(CosmicViolet, AccretionPink)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        surfaceColor.copy(alpha = if (isSelected) 0.6f else 0.35f),
                        surfaceColor.copy(alpha = if (isSelected) 0.4f else 0.2f)
                    )
                )
            )
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                brush = if (isSelected)
                    androidx.compose.ui.graphics.Brush.horizontalGradient(colors = accentGradient)
                else
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        colors = listOf(borderColor.copy(alpha = 0.6f), borderColor.copy(alpha = 0.15f))
                    ),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
            .clickable(enabled = isAvailable, onClick = onClick)
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Icon + Info
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Engine icon with accent background
                Box(
                    modifier = Modifier.size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(colors = accentGradient)
                        )
                ) {
                    androidx.compose.material.Icon(
                        imageVector = engineIcon,
                        contentDescription = null,
                        tint = Color(0xFF04040C),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                    )
                }

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = engine.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = textColor
                        )
                        if (!isAvailable) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .background(Color.Unspecified, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Desktop Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary.copy(alpha = 0.7f)
                                )
                            }
                        }
                        if (isSelected) {
                            androidx.compose.material.Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = IceBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (showDescription) {
                        Text(
                            text = engine.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = textColor.copy(alpha = if (isAvailable) 0.8f else 0.5f),
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right: Selection indicator
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(colors = accentGradient)
                        )
                ) {
                    androidx.compose.material.Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color(0xFF04040C),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact engine badge for profile cards/lists.
 */
@Composable
fun EngineBadge(
    engine: EngineType,
    modifier: Modifier = Modifier
) {
    val (accentColor, bgColor) = when (engine) {
        EngineType.JAVA_VANILLA -> IceBlue to IceBlue.copy(alpha = 0.15f)
        EngineType.TORCH_RUST -> AccretionOrange to AccretionOrange.copy(alpha = 0.15f)
        EngineType.HORIZON_RUST -> CosmicViolet to CosmicViolet.copy(alpha = 0.15f)
    }

    val icon = when (engine) {
        EngineType.JAVA_VANILLA -> Icons.Filled.Coffee
        EngineType.TORCH_RUST -> Icons.Filled.FlashOn
        EngineType.HORIZON_RUST -> Icons.Filled.RocketLaunch
    }

    Box(
        modifier = modifier
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .background(bgColor, RoundedCornerShape(100.dp))
            .border(1.dp, accentColor, RoundedCornerShape(100.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            androidx.compose.material.Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = engine.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
        }
    }
}