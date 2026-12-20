package com.domoboard.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.domoboard.app.R
import com.domoboard.app.ui.theme.AccentBlue
import com.domoboard.app.ui.theme.SurfaceDark
import com.domoboard.app.ui.theme.SurfaceVariantDark
import com.domoboard.app.ui.theme.TextPrimary
import com.domoboard.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Preset palette rather than a real HSV color picker: sufficient for
 * a Hue, easier to use with a finger on a wall screen.
 */
private val COLOR_PRESETS = listOf(
    "#FF3B30", "#FF9500", "#FFD60A", "#34C759", "#0A84FF", "#AF52DE", "#FF2D9B"
)

private val WHITE_PRESETS = listOf(
    "#FFAE00", "#FFD27D", "#FFE9C6", "#F5F8FF", "#D1EAFF"
)

/** Inactivity delay before automatic closure, after the last action (brightness or color). */
private const val AUTO_CLOSE_DELAY_MS = 10_000L

@Composable
fun LightAdjustDialog(
    label: String,
    isColorLight: Boolean,
    isWhiteTunable: Boolean,
    currentBrightness: Int,
    currentColorHex: String?,
    onBrightnessChange: (Int) -> Unit,
    onColorChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var brightness by remember { mutableStateOf(currentBrightness.coerceIn(0, 100)) }

    var lastActionAt by remember { mutableStateOf(0L) }
    LaunchedEffect(lastActionAt) {
        if (lastActionAt > 0L) {
            delay(AUTO_CLOSE_DELAY_MS)
            onDismiss()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = label, color = TextPrimary, fontSize = 14.sp)

                Spacer(Modifier.height(16.dp))
                Text(text = stringResource(R.string.brightness), color = TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                ) {
                    Slider(
                        value = brightness.toFloat(),
                        onValueChange = { 
                            brightness = it.roundToInt()
                            onBrightnessChange(brightness)
                            lastActionAt = System.currentTimeMillis()
                        },
                        valueRange = 0f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = AccentBlue,
                            activeTrackColor = AccentBlue,
                            inactiveTrackColor = SurfaceVariantDark
                        )
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(text = "$brightness%", color = TextPrimary, fontSize = 18.sp, modifier = Modifier.width(45.dp))
                }

                if (isWhiteTunable) {
                    Spacer(Modifier.height(20.dp))
                    Text(text = stringResource(R.string.white_shades), color = TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WHITE_PRESETS.forEach { hex ->
                            ColorPresetButton(hex, currentColorHex) {
                                onColorChange(hex)
                                lastActionAt = System.currentTimeMillis()
                            }
                        }
                    }
                }

                if (isColorLight) {
                    Spacer(Modifier.height(20.dp))
                    Text(text = stringResource(R.string.colors), color = TextSecondary, fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        COLOR_PRESETS.forEach { hex ->
                            ColorPresetButton(hex, currentColorHex) {
                                onColorChange(hex)
                                lastActionAt = System.currentTimeMillis()
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceVariantDark)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(stringResource(R.string.close), color = TextPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ColorPresetButton(
    hex: String,
    currentHex: String?,
    onClick: () -> Unit
) {
    val isSelected = hex.equals(currentHex, ignoreCase = true)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(android.graphics.Color.parseColor(hex)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = stringResource(R.string.selected),
                tint = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
