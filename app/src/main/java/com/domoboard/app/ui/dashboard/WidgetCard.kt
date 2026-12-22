package com.domoboard.app.ui.dashboard

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbIncandescent
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.domoboard.app.camera.RtspThumbnailGrabber
import com.domoboard.app.R
import com.domoboard.app.data.SensorKind
import com.domoboard.app.data.WidgetLiveState
import com.domoboard.app.data.WidgetStateEntry
import com.domoboard.app.model.WidgetConfig
import com.domoboard.app.model.WidgetType
import com.domoboard.app.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * "just now" / "Xmin ago" / "Xh ago" under 24h,
 * day/month date beyond.
 */
fun formatRelativeTime(
    epochMillis: Long,
    now: Long = System.currentTimeMillis(),
    context: android.content.Context
): String {
    val diffMs = (now - epochMillis).coerceAtLeast(0)
    val diffMin = diffMs / 60_000
    val diffHour = diffMs / 3_600_000

    return when {
        diffMin < 1 -> context.getString(R.string.just_now)
        diffHour < 1 -> context.getString(R.string.minutes_ago, diffMin.toInt())
        diffHour < 24 -> context.getString(R.string.hours_ago, diffHour.toInt())
        else -> SimpleDateFormat("dd/MM", Locale.FRANCE).format(Date(epochMillis))
    }
}


fun parseWidgetBackgroundColor(hex: String?, alpha: Float?): Color? {
    if (hex.isNullOrBlank()) return null
    return runCatching {
        val formattedHex = if (hex.startsWith("#")) hex else "#$hex"
        val parsed = android.graphics.Color.parseColor(formattedHex)
        val baseColor = Color(parsed)
        if (alpha != null) {
            baseColor.copy(alpha = alpha.coerceIn(0f, 1f))
        } else {
            baseColor
        }
    }.getOrNull()
}

/**
 * Displays the content of a widget according to its type. Icons use
 * Material Icons here as a placeholder; they will be replaced by
 * Android-Iconics + FontAwesome in a following step (same
 * call location, identical signature).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetCard(
    config: WidgetConfig,
    entry: WidgetStateEntry?,
    modifier: Modifier = Modifier,
    sparkline: List<Float>? = null,
    sunrise: String? = null,
    sunset: String? = null,
    globalFlashEnabled: Boolean = false,
    cornerRadiusDp: Int = 12,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onShutterOpen: (() -> Unit)? = null,
    onShutterStop: (() -> Unit)? = null,
    onShutterClose: (() -> Unit)? = null,
    onSelectorLevelChange: ((Int) -> Unit)? = null
) {
    val state = entry?.state
    val light = state as? WidgetLiveState.Light
    val scene = state as? WidgetLiveState.Scene
    val shutter = state as? WidgetLiveState.Shutter
    val lock = state as? WidgetLiveState.Lock

    // We stay on a uniform dark background like HomeHabit, except for
    // custom background color or specific feedback (e.g., lock alert).
    val customBg = parseWidgetBackgroundColor(config.backgroundColor, config.backgroundAlpha)
    val theme = LocalDashboardTheme.current
    val cardBorder = theme.cardBorder.asThemeColor(Color.Transparent)
    val themedCard = theme.cards.asThemeColor(SurfaceDark)
    val backgroundColor = when {
        config.widgetType == WidgetType.LOCK && lock?.isLocked == false -> AccentRedSurface
        cardBorder != Color.Transparent -> themedCard
        else -> customBg ?: themedCard
    }
    val lightCard = cardBorder != Color.Transparent && backgroundColor.luminance() > 0.6f
    val cardBackground = if (cardBorder != Color.Transparent && backgroundColor == themedCard) {
        val bottom = if (lightCard) {
            lerp(backgroundColor, cardBorder, 0.10f)
        } else {
            lerp(backgroundColor, Color.Black, 0.24f)
        }
        Brush.verticalGradient(listOf(backgroundColor, bottom))
    } else {
        SolidColor(backgroundColor)
    }

    val widgetFlashEnabled = config.updateFlashEnabled ?: true
    val isFlashEnabled = globalFlashEnabled && widgetFlashEnabled

    var flashAlpha by remember { mutableStateOf(0f) }
    val initialLastUpdate = remember { entry?.lastUpdate }

    LaunchedEffect(entry?.lastUpdate) {
        val currentUpdate = entry?.lastUpdate
        if (isFlashEnabled && currentUpdate != null && currentUpdate != initialLastUpdate) {
            flashAlpha = 1f
            val startTime = System.currentTimeMillis()
            val duration = 1500L
            while (true) {
                val elapsed = System.currentTimeMillis() - startTime
                if (elapsed >= duration) {
                    flashAlpha = 0f
                    break
                }
                flashAlpha = (1f - (elapsed.toFloat() / duration)).coerceIn(0f, 1f)
                kotlinx.coroutines.delay(16)
            }
        }
    }

    val glowColor = parseWidgetBackgroundColor(config.backgroundColor, 1f) ?: AccentBlue

    val cardShape = RoundedCornerShape(cornerRadiusDp.dp)

    Box(
        modifier = modifier
            .then(if (lightCard) Modifier.shadow(2.dp, cardShape) else Modifier)
            .clip(cardShape)
            .background(cardBackground)
            .then(if (cardBorder == Color.Transparent) Modifier else Modifier.border(1.dp, cardBorder, cardShape))
            .let {
                if (flashAlpha > 0f) {
                    it.border(2.dp, glowColor.copy(alpha = flashAlpha), RoundedCornerShape(cornerRadiusDp.dp))
                } else it
            }
            .let {
                if (onClick != null || onLongClick != null) {
                    it.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                } else it
            }
    ) {
        // Camera Overlay: takes all space
        if (config.widgetType == WidgetType.CAMERA || config.widgetType == WidgetType.CLOCK) {
            when (config.widgetType) {
                WidgetType.CAMERA -> CameraContent(config, state as? WidgetLiveState.Camera)
                WidgetType.CLOCK -> ClockContent(sunrise, sunset)
                else -> {}
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Custom label or Domoticz name fallback
                Text(
                    text = config.label.takeIf { !it.isNullOrBlank() } ?: entry?.fallbackName ?: "",
                    fontFamily = LocalDashboardTheme.current.headings.font.family(),
                    color = LocalDashboardTheme.current.headings.color.asThemeColor(TextPrimary),
                    fontSize = 16.sp,
                    lineHeight = if (config.widgetType == WidgetType.WEATHER) 20.sp else TextUnit.Unspecified,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (entry != null) {
                    RelativeTimeBadge(entry.lastUpdate, compact = config.widgetType == WidgetType.WEATHER)
                }

                Spacer(Modifier.height(2.dp))
                Spacer(Modifier.weight(0.5f))

                // Central content
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when (config.widgetType) {
                        WidgetType.WEATHER -> WeatherContent(state as? WidgetLiveState.Weather)
                        WidgetType.FORECAST -> ForecastContent(state as? WidgetLiveState.Forecast)
                        WidgetType.LIGHT, WidgetType.DIMMER, WidgetType.COLOR_LIGHT ->
                            LightContent(config, light)
                        WidgetType.THERMOSTAT -> ThermostatContent(config, state as? WidgetLiveState.Thermostat, sparkline)
                        WidgetType.SHUTTER -> if (config.source?.shutterStyle == "toggle") {
                            ShutterToggleContent(state as? WidgetLiveState.Shutter)
                        } else {
                            ShutterButtonsContent(
                                state = state as? WidgetLiveState.Shutter,
                                onOpen = { onShutterOpen?.invoke() },
                                onStop = { onShutterStop?.invoke() },
                                onClose = { onShutterClose?.invoke() }
                            )
                        }
                        WidgetType.LOCK -> LockContent(state as? WidgetLiveState.Lock)
                        WidgetType.SENSOR -> SensorContent(config, state as? WidgetLiveState.Sensor, sparkline)
                        WidgetType.SCENE -> SceneContent(state as? WidgetLiveState.Scene)
                        WidgetType.SELECTOR -> SelectorContent(
                            config,
                            state as? WidgetLiveState.Selector,
                            onSelectorLevelChange
                        )
                        WidgetType.BINARY_SENSOR -> BinarySensorContent(state as? WidgetLiveState.BinarySensor)
                        else -> EmptyContent()
                    }
                }

                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ClockContent(sunrise: String? = null, sunset: String? = null) {
    val locale = LocalConfiguration.current.locales[0]
    var time by remember(locale) { mutableStateOf("") }
    var date by remember(locale) { mutableStateOf("") }

    LaunchedEffect(locale) {
        val timeFormat = SimpleDateFormat("HH:mm", locale)
        val dateFormat = SimpleDateFormat("EEEE d MMMM", locale)
        while (true) {
            val now = Date()
            time = timeFormat.format(now)
            date = dateFormat.format(now).replaceFirstChar { it.titlecase(locale) }
            delay(1000L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = time,
            fontFamily = LocalDashboardTheme.current.primary.font.family(),
            color = LocalDashboardTheme.current.primary.color.asThemeColor(TextPrimary),
            fontSize = 75.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 56.sp,
            letterSpacing = (-1).sp
        )
        Text(
            text = date,
            fontFamily = LocalDashboardTheme.current.headings.font.family(),
            color = LocalDashboardTheme.current.headings.color.asThemeColor(TextSecondary),
            fontSize = 23.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (sunrise != null || sunset != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (sunrise != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WbSunny,
                            contentDescription = null,
                            tint = LocalDashboardTheme.current.widgetAccent.asThemeColor(AccentOrange),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = sunrise,
                            fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                            color = LocalDashboardTheme.current.secondary.color.asThemeColor(TextSecondary),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (sunset != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WbTwilight,
                            contentDescription = null,
                            tint = LocalDashboardTheme.current.widgetAccent.asThemeColor(AccentOrange),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = sunset,
                            fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                            color = LocalDashboardTheme.current.secondary.color.asThemeColor(TextSecondary),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BinarySensorContent(state: WidgetLiveState.BinarySensor?) {
    val isOn = state?.isOn == true
    val isContact = state?.isContact == true

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = when {
                    isContact && isOn -> Icons.Filled.DoorBack
                    isContact && !isOn -> Icons.Filled.DoorFront
                    isOn -> Icons.AutoMirrored.Filled.DirectionsWalk
                    else -> Icons.AutoMirrored.Filled.DirectionsWalk
                },
                contentDescription = null,
                tint = if (isOn) AccentOrange else TextSecondary,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    isContact && isOn -> stringResource(R.string.open).uppercase()
                    isContact && !isOn -> stringResource(R.string.closed).uppercase()
                    isOn -> stringResource(R.string.movement).uppercase()
                    else -> stringResource(R.string.no_movement).uppercase()
                },
                fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                color = LocalDashboardTheme.current.secondary.color.asThemeColor(if (isOn) TextPrimary else TextSecondary),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RelativeTimeBadge(lastUpdate: Long, compact: Boolean = false) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    Text(
        text = formatRelativeTime(lastUpdate, now, context),
        fontFamily = LocalDashboardTheme.current.secondary.font.family(),
        color = LocalDashboardTheme.current.secondary.color.asThemeColor(TextSecondary),
        fontSize = 12.sp,
        lineHeight = if (compact) 16.sp else TextUnit.Unspecified,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeatherContent(state: WidgetLiveState.Weather?) {
    val context = LocalContext.current
    val code = state?.weatherCode
    val vigilanceLevel = state?.vigilanceLevel
    val vigilanceColorName = localizedVigilanceColor(context, vigilanceLevel)
    val vigilancePhenomenons = state?.vigilancePhenomenons
        ?.map { localizedVigilancePhenomenon(context, it.first) }
        .orEmpty()
    val vigilanceColor = when (vigilanceLevel) {
        1 -> Color(0xFF4CAF50) // Green
        2 -> Color(0xFFFFEB3B) // Yellow
        3 -> Color(0xFFFF9800) // Orange
        4 -> Color(0xFFF44336) // Red
        else -> TextSecondary
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Keep the main weather reading compact so vigilance remains visible in a 1x1 card.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeatherIcon(
                code = code,
                size = 32.dp
            )
            Text(
                text = state?.let { "${it.temperature}°" } ?: "--",
                fontFamily = LocalDashboardTheme.current.primary.font.family(),
                color = LocalDashboardTheme.current.primary.color.asThemeColor(TextPrimary),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 32.sp
            )
        }
        Text(
            text = state?.let {
                "${stringResource(com.domoboard.app.data.weather.WeatherCodeMapper.resourceId(it.weatherCode))} · ${it.min}°/${it.max}°"
            } ?: stringResource(R.string.loading),
            fontFamily = LocalDashboardTheme.current.secondary.font.family(),
            color = LocalDashboardTheme.current.secondary.color.asThemeColor(TextSecondary),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        
        if (state != null && state.vigilanceLevel != null && state.vigilanceLevel > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = vigilanceColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (vigilancePhenomenons.isNotEmpty()) {
                        "$vigilanceColorName : ${vigilancePhenomenons.distinct().joinToString(" · ")}"
                    } else {
                        "${context.getString(R.string.vigilance_label)} $vigilanceColorName"
                    },
                    fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                    color = vigilanceColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clipToBounds()
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 1_500,
                            delayMillis = 2_000,
                            velocity = 24.dp
                        )
                )
            }
        }
    }
}

/**
 * 7-day forecast, in a horizontally scrollable line (works
 * regardless of the widget size, even narrow — recommended in
 * width w=4 in the JSON example to see several days without having
 * to swipe). Not tested on real device: horizontal scroll
 * inside a widget could conflict with the page swipe of the
 * HorizontalPager outside of edit mode — to be validated.
 */
@Composable
private fun ForecastContent(state: WidgetLiveState.Forecast?) {
    val days = state?.days.orEmpty()

    if (days.isEmpty()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WidgetIcon(Icons.Filled.Cloud, TextSecondary)
            Text(
                text = stringResource(R.string.seven_day_forecast),
                fontFamily = LocalDashboardTheme.current.headings.font.family(),
                color = LocalDashboardTheme.current.headings.color.asThemeColor(TextSecondary),
                fontSize = 11.sp
            )
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.take(7).forEach { day ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = day.dayLabel,
                    fontFamily = LocalDashboardTheme.current.headings.font.family(),
                    color = LocalDashboardTheme.current.headings.color.asThemeColor(TextSecondary),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                WeatherIcon(
                    code = day.weatherCode,
                    size = 32.dp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${day.tempMax}°",
                    fontFamily = LocalDashboardTheme.current.primary.font.family(),
                    color = LocalDashboardTheme.current.primary.color.asThemeColor(TextPrimary),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun LightContent(config: WidgetConfig, state: WidgetLiveState.Light?) {
    val isOn = state?.isOn == true

    // We display the color/shade if available in the state,
    // regardless of the widget type (RGB or WW).
    val swatchColor = if (isOn) {
        state?.colorHex?.let { hex ->
            runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
        }
    } else null

    val isColorLight = config.widgetType == WidgetType.COLOR_LIGHT && state?.isColor == true
    val buttons = LocalDashboardTheme.current.buttons
    val accent = swatchColor ?: AccentGreen
    val deviceColor = swatchColor.takeIf { buttons.followRgbColor }
    val activeIcon = deviceColor ?: buttons.activeIcon.asThemeColor(accent)
    val activeBackground = deviceColor?.copy(alpha = 0.3f)
        ?: buttons.activeBackground.asThemeColor(accent.copy(alpha = 0.3f))
    val glowColor = if (buttons.outlined) activeIcon else deviceColor ?: buttons.activeBackground.asThemeColor(activeIcon)
    val iconColor = if (isOn) activeIcon else buttons.inactiveIcon.asThemeColor(TextSecondary)
    val buttonBackground = if (isOn) activeBackground else buttons.inactiveBackground.asThemeColor(SurfaceVariantDark)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(44.dp)
                // We remove the clip here to allow the glow to overflow
                .drawBehind {
                    if (isOn) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(alpha = 0.6f),
                                    glowColor.copy(alpha = 0.2f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.8f
                            ),
                            radius = size.minDimension * 0.8f
                        )
                    }
                }
                .clip(CircleShape)
                .background(buttonBackground)
                .then(
                    if (buttons.outlined) {
                        Modifier.border(1.dp, iconColor.copy(alpha = if (isOn) 1f else 0.45f), CircleShape)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.PowerSettingsNew,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(28.dp)
            )
        }

        if (isColorLight && isOn) {
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable { /* Click handled by the parent via onLongClick */ }
            ) {
                listOf("#4A90D9", "#A8D67A", "#E8B26A", "#E35B5B").forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(android.graphics.Color.parseColor(hex)))
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        val appearance = LocalDashboardTheme.current.secondary
        val status = stringResource(if (isOn) R.string.on else R.string.off).uppercase()
        val brightness = state?.brightness?.takeIf { isOn }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                text = buildAnnotatedString {
                    append(status)
                    if (brightness != null) {
                        withStyle(SpanStyle(
                            color = appearance.color.asThemeColor(TextSecondary),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal
                        )) {
                            append(" ($brightness%)")
                        }
                    }
                },
                textAlign = TextAlign.Center,
                fontFamily = appearance.font.family(),
                color = appearance.color.asThemeColor(if (isOn) TextPrimary else TextSecondary),
                // Directional marks in localized labels must have no advance.
                letterSpacing = 0.sp,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ThermostatContent(config: WidgetConfig, state: WidgetLiveState.Thermostat?, sparkline: List<Float>?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = state?.let { String.format(Locale.US, "%.1f", it.temperature).replace(".", ",") + "°" } ?: "--",
                fontFamily = LocalDashboardTheme.current.primary.font.family(),
                color = LocalDashboardTheme.current.primary.color.asThemeColor(TextPrimary),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )
            state?.trend?.let {
                TrendArrow(it, Modifier.padding(start = 4.dp))
            }
        }
        if (sparkline != null && sparkline.size >= 2) {
            Spacer(Modifier.height(2.dp))
            Sparkline(
                values = sparkline,
                color = AccentOrange,
                gradient = config.source?.sparklineGradient == true,
                minTemp = config.source?.sparklineMinTemp,
                maxTemp = config.source?.sparklineMaxTemp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            )
        }
    }
}

@Composable
private fun ShutterButtonsContent(
    state: WidgetLiveState.Shutter?,
    onOpen: () -> Unit,
    onStop: () -> Unit,
    onClose: () -> Unit
) {
    val iconColor = LocalDashboardTheme.current.buttons.inactiveIcon.asThemeColor(TextPrimary)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val percent = state?.percentOpen ?: 0
        val textColor = when (percent) {
            0 -> TextSecondary
            100 -> openShutterColor()
            else -> AccentOrange
        }
        Text(
            text = when (percent) {
                0 -> stringResource(R.string.closed).uppercase()
                100 -> stringResource(R.string.open).uppercase()
                else -> "$percent%"
            },
            fontFamily = LocalDashboardTheme.current.secondary.font.family(),
            color = textColor,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LocalIconButton(onClick = onOpen, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.KeyboardArrowUp, null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            LocalIconButton(onClick = onStop, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Stop, null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            LocalIconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = iconColor, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun openShutterColor(): Color {
    val theme = LocalDashboardTheme.current
    val fallback = if (theme.cards.asThemeColor(SurfaceDark).luminance() > 0.6f) {
        Color(0xFF007E65)
    } else {
        AccentGreen
    }
    return theme.widgetAccent.asThemeColor(fallback)
}

@Composable
private fun ShutterToggleContent(state: WidgetLiveState.Shutter?) {
    val percent = state?.percentOpen ?: 0
    val isOpen = percent > 50
    val color = when (percent) {
        0 -> TextSecondary
        100 -> openShutterColor()
        else -> AccentOrange
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = if (isOpen) Icons.Filled.Blinds else Icons.Filled.BlindsClosed,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = "$percent%",
            fontFamily = LocalDashboardTheme.current.secondary.font.family(),
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LockContent(state: WidgetLiveState.Lock?) {
    val locked = state?.isLocked == true
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = if (locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
            contentDescription = null,
            tint = if (locked) TextSecondary else AccentRed,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = stringResource(if (locked) R.string.locked else R.string.unlocked).uppercase(),
            fontFamily = LocalDashboardTheme.current.secondary.font.family(),
            color = if (locked) TextSecondary else AccentRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SensorContent(config: WidgetConfig, state: WidgetLiveState.Sensor?, sparkline: List<Float>?) {
    val sensorMode = config.source?.sensorMode ?: "temp"
    val isTemp = state?.kind == SensorKind.TEMPERATURE

    // Determine main display values
    val (mainValue, mainUnit, showTrend) = when {
        isTemp && sensorMode == "humidity" && state?.humidityValue != null -> {
            Triple(String.format(Locale.US, "%.0f", state.humidityValue), "%", false)
        }
        isTemp && (sensorMode == "temp" || sensorMode == "both") && state?.tempValue != null -> {
            Triple(String.format(Locale.US, "%.1f", state.tempValue), "°", true)
        }
        else -> {
            val (v, u) = splitValueAndUnit(state?.displayValue ?: "--")
            val resolvedUnit = state?.unit?.takeIf { it.isNotBlank() } ?: u
            val unitForMain = if (resolvedUnit == "°" || resolvedUnit == "%") resolvedUnit else ""
            Triple(v, unitForMain, isTemp)
        }
    }

    val humidityVal = state?.humidityValue
    val showBothHumidity = isTemp && sensorMode == "both" && humidityVal != null

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Digits only
            Text(
                text = mainValue.replace(".", ","),
                fontFamily = LocalDashboardTheme.current.primary.font.family(),
                color = LocalDashboardTheme.current.primary.color.asThemeColor(TextPrimary),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible
            )
            // Unit + trend arrow (top row), humidity overlaid at the bottom-start
            if (mainUnit.isNotBlank() || showTrend) {
                Box {
                    Row(
                        verticalAlignment = if (showBothHumidity) Alignment.Top else Alignment.CenterVertically
                    ) {
                        if (mainUnit.isNotBlank()) {
                            Text(
                                text = mainUnit,
                                fontFamily = LocalDashboardTheme.current.primary.font.family(),
                                color = LocalDashboardTheme.current.primary.color.asThemeColor(TextPrimary),
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                        }
                        if (showTrend) {
                            state?.trend?.let {
                                TrendArrow(
                                    it,
                                    Modifier.padding(
                                        start = 4.dp,
                                        top = if (showBothHumidity) 6.dp else 0.dp
                                    )
                                )
                            }
                        }
                    }
                    if (showBothHumidity && humidityVal != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                .padding(bottom = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = LocalDashboardTheme.current.widgetAccent.asThemeColor(AccentBlueMuted),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "${humidityVal.toInt()}%",
                                fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                                color = LocalDashboardTheme.current.secondary.color.asThemeColor(TextSecondary),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Secondary display (unit label) when humidity is not shown in the right column
        if (!showBothHumidity && config.source?.showSparkline != true) {
            val (v, u) = splitValueAndUnit(state?.displayValue ?: "--")
            val resolvedUnit = state?.unit?.takeIf { it.isNotBlank() } ?: u
            val kindUnit = when (state?.kind) {
                SensorKind.TEMPERATURE -> ""
                SensorKind.HUMIDITY -> "PERCENT"
                else -> resolvedUnit?.uppercase() ?: ""
            }
            if (kindUnit.isNotBlank() && kindUnit != "°" && kindUnit != "%") {
                Text(
                    text = kindUnit,
                    fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                    color = LocalDashboardTheme.current.secondary.color.asThemeColor(TextSecondary),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (sparkline != null && sparkline.size >= 2) {
            Spacer(Modifier.height(2.dp))
            Sparkline(
                values = sparkline,
                color = tintForSensorKind(state?.kind ?: SensorKind.GENERIC),
                gradient = config.source?.sparklineGradient == true,
                minTemp = config.source?.sparklineMinTemp,
                maxTemp = config.source?.sparklineMaxTemp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            )
        }
    }
}

@Composable
private fun SelectorContent(
    config: WidgetConfig,
    state: WidgetLiveState.Selector?,
    onLevelChange: ((Int) -> Unit)?
) {
    if (config.source?.selectorStyle == "buttons") {
        SelectorButtonsContent(config, state, onLevelChange)
    } else {
        SelectorDefaultContent(state)
    }
}

@Composable
private fun SelectorDefaultContent(state: WidgetLiveState.Selector?) {
    val levelIdx = (state?.currentLevel ?: 0) / 10
    val levelName = state?.levels?.getOrNull(levelIdx) ?: stringResource(R.string.off)
    val isOn = (state?.currentLevel ?: 0) > 0

    val buttons = LocalDashboardTheme.current.buttons
    val buttonBackground = if (isOn) buttons.activeBackground.asThemeColor(AccentGreen.copy(alpha = 0.3f))
        else buttons.inactiveBackground.asThemeColor(SurfaceVariantDark)
    val iconColor = if (isOn) buttons.activeIcon.asThemeColor(AccentGreen)
        else buttons.inactiveIcon.asThemeColor(TextSecondary)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(buttonBackground)
                .then(
                    if (buttons.outlined) {
                        Modifier.border(1.dp, iconColor.copy(alpha = if (isOn) 1f else 0.45f), CircleShape)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.List,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = levelName.uppercase(),
            fontFamily = LocalDashboardTheme.current.secondary.font.family(),
            color = LocalDashboardTheme.current.secondary.color.asThemeColor(if (isOn) TextPrimary else TextSecondary),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SelectorButtonsContent(
    config: WidgetConfig,
    state: WidgetLiveState.Selector?,
    onLevelChange: ((Int) -> Unit)?
) {
    val buttons = LocalDashboardTheme.current.buttons
    val allLevels = state?.levels ?: emptyList()
    val whitelist = config.source?.selectorLevels
    val icons = config.source?.selectorIcons ?: emptyMap()

    // Filter levels based on whitelist if present
    val levelsToShow = allLevels.mapIndexedNotNull { index, name ->
        val level = index * 10
        if (whitelist == null || level in whitelist) {
            level to name
        } else null
    }

    val currentLevel = state?.currentLevel ?: 0
    val showStatus = config.source?.showStatus != false

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (showStatus) {
            val currentIdx = currentLevel / 10
            val currentName = allLevels.getOrNull(currentIdx) ?: stringResource(R.string.off)
            Text(
                text = currentName.uppercase(),
                fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                color = if (currentLevel > 0) AccentGreen else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Logic for layout: up to 3 icons in one row, then 2 rows for up to 6
        // For 1x1, we try to stay on one row of 3, or use overflow
        val maxButtonsPerRow = if (config.w > 1) 4 else 3
        val rows = levelsToShow.chunked(maxButtonsPerRow)

        // Show max 2 rows or max 6 buttons total in small widgets
        val rowsToShow = if (config.w == 1 && config.h == 1) rows.take(1) else rows.take(2)
        val highlightActive = config.source?.highlightActive != false

        rowsToShow.forEach { rowLevels ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                rowLevels.forEach { (level, name) ->
                    val isSelected = highlightActive && level == currentLevel
                    val iconColor = if (isSelected) buttons.activeIcon.asThemeColor(AccentGreen)
                        else buttons.inactiveIcon.asThemeColor(TextPrimary)
                    val iconName = icons[level.toString()]
                    val icon = WidgetIcons.fromName(iconName)

                    LocalIconButton(
                        onClick = { onLevelChange?.invoke(level) },
                        modifier = Modifier.size(36.dp),
                        backgroundColor = if (isSelected) buttons.activeBackground.asThemeColor(AccentGreen.copy(alpha = 0.2f))
                            else buttons.inactiveBackground.asThemeColor(SurfaceVariantDark),
                        borderColor = if (isSelected) iconColor else Color.Transparent
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = name,
                                tint = iconColor,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            // Fallback to text if no icon
                            Text(
                                text = name.take(3).uppercase(),
                                fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                                color = iconColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = SurfaceVariantDark,
    borderColor: Color = Color.Transparent,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Show highlight color during press even if it's not the selected state
    val effectiveBg = if (isPressed) AccentGreen.copy(alpha = 0.4f) else backgroundColor
    val effectiveBorder = if (isPressed) AccentGreen else borderColor

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(effectiveBg)
            .drawBehind {
                if (effectiveBorder != Color.Transparent) {
                    drawCircle(color = effectiveBorder, style = Stroke(width = 1.dp.toPx()))
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Custom visual feedback via background change
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun SceneContent(state: WidgetLiveState.Scene?) {
    val isOn = state?.isOn == true
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = if (isOn) AccentGreen else TextSecondary,
            modifier = Modifier.size(28.dp)
        )
        if (state?.isGroup == true) {
            Text(
                text = stringResource(if (isOn) R.string.active else R.string.inactive).uppercase(),
                fontFamily = LocalDashboardTheme.current.secondary.font.family(),
                color = LocalDashboardTheme.current.secondary.color.asThemeColor(TextSecondary),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun temperatureColorForFraction(fraction: Float): Color {
    val stops = listOf(
        0.0f to Color.White,
        0.25f to Color(0xFF3B82F6), // Blue
        0.5f to Color(0xFF10B981),  // Green (comfort)
        0.75f to Color(0xFFF59E0B), // Orange
        1.0f to Color(0xFFEF4444)   // Red
    )

    val clamped = fraction.coerceIn(0f, 1f)
    if (clamped <= stops.first().first) return stops.first().second
    if (clamped >= stops.last().first) return stops.last().second

    for (i in 0 until stops.size - 1) {
        val (pos1, col1) = stops[i]
        val (pos2, col2) = stops[i + 1]
        if (clamped in pos1..pos2) {
            val localFraction = (clamped - pos1) / (pos2 - pos1)
            return androidx.compose.ui.graphics.lerp(col1, col2, localFraction)
        }
    }
    return Color(0xFF10B981)
}

@Composable
private fun Sparkline(
    values: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    gradient: Boolean = false,
    minTemp: Float? = null,
    maxTemp: Float? = null
) {
    if (values.size < 2) return

    val minValue = values.min()
    val maxValue = values.max()
    val range = (maxValue - minValue).takeIf { it > 0.01f } ?: 1f

    val themeChartColor = LocalDashboardTheme.current.chartColor.asThemeColor(Color.Unspecified)
    Canvas(modifier = modifier) {
        val stepX = size.width / (values.size - 1)

        if (gradient && themeChartColor == Color.Unspecified) {
            val tMin = minTemp ?: minValue
            val tMax = maxTemp ?: maxValue
            val tRange = (tMax - tMin).takeIf { it > 0.01f } ?: range

            for (i in 0 until values.size - 1) {
                val v1 = values[i]
                val v2 = values[i + 1]
                val avgV = (v1 + v2) / 2f
                val fraction = ((avgV - tMin) / tRange).coerceIn(0f, 1f)

                val segmentColor = temperatureColorForFraction(fraction)

                val x1 = i * stepX
                val y1 = size.height - (((v1 - minValue) / range) * size.height)
                val x2 = (i + 1) * stepX
                val y2 = size.height - (((v2 - minValue) / range) * size.height)

                drawLine(
                    color = segmentColor,
                    start = androidx.compose.ui.geometry.Offset(x1, y1),
                    end = androidx.compose.ui.geometry.Offset(x2, y2),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        } else {
            val path = Path()
            values.forEachIndexed { index, value ->
                val x = index * stepX
                val normalized = (value - minValue) / range
                val y = size.height - (normalized * size.height)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            if (themeChartColor != Color.Unspecified) {
                val area = Path().apply {
                    addPath(path)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(themeChartColor.copy(alpha = 0.25f), Color.Transparent)))
            }
            drawPath(
                path = path,
                color = if (themeChartColor == Color.Unspecified) color else themeChartColor,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

private fun tintForSensorKind(kind: SensorKind): Color = when (kind) {
    SensorKind.TEMPERATURE -> AccentOrange
    SensorKind.HUMIDITY -> AccentBlueMuted
    SensorKind.RAIN -> AccentBlueMuted
    SensorKind.WIND -> TextPrimary
    SensorKind.UV -> AccentOrange
    SensorKind.BAROMETER -> TextPrimary
    SensorKind.PERCENTAGE -> AccentGreen
    SensorKind.ENERGY -> AccentOrange
    SensorKind.GENERIC -> TextSecondary
}

@Composable
private fun CameraContent(config: WidgetConfig, state: WidgetLiveState.Camera?) {
    val snapshotUrl = config.source?.url?.takeIf { it.isNotBlank() }
    val rtspUrl = config.source?.rtspUrl?.takeIf { it.isNotBlank() }
    val refreshMs = ((config.source?.refreshSeconds ?: 30).coerceAtLeast(5)) * 1000L
    val contentScale = if (config.source?.imageScale == "fit") ContentScale.Fit else ContentScale.Crop

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            snapshotUrl != null -> SnapshotImage(snapshotUrl, refreshMs, contentScale)
            rtspUrl != null -> RtspFallbackThumbnail(rtspUrl, refreshMs, contentScale)
            else -> CameraPlaceholder()
        }

        Text(
            text = state?.label?.takeIf { it.isNotBlank() }
                ?: config.label?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.camera),
            fontFamily = LocalDashboardTheme.current.headings.font.family(),
            color = Color.White,
            fontSize = 11.sp,
            modifier = Modifier.align(Alignment.BottomStart)
                .padding(6.dp)
                .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

/** HTTP Snapshot, periodically refreshed (simple cache-busting on the url). */
@Composable
private fun SnapshotImage(url: String, refreshMs: Long, contentScale: ContentScale) {
    var tick by remember(url) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(url, refreshMs) {
        while (true) {
            delay(refreshMs)
            tick = System.currentTimeMillis()
        }
    }
    val bustedUrl = remember(url, tick) {
        if (url.contains("?")) "$url&_t=$tick" else "$url?_t=$tick"
    }

    // We keep the last successful painter to use as background while
    // the new image loads, guaranteeing a refresh
    // without any flickering (zero flash).
    var lastSuccessPainter by remember(url) { mutableStateOf<Painter?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (lastSuccessPainter != null) {
            Image(
                painter = lastSuccessPainter!!,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(bustedUrl)
                .memoryCacheKey(url) // Stable key for sharing with the modal
                .diskCacheKey(url)
                .memoryCachePolicy(CachePolicy.WRITE_ONLY)
                .diskCachePolicy(CachePolicy.DISABLED)
                .crossfade(false)
                .build(),
            contentDescription = null,
            contentScale = contentScale,
            onSuccess = { state ->
                lastSuccessPainter = state.painter
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Best-effort fallback when no url_snapshot is configured: attempts
 * to capture a frame from the RTSP stream. More costly than a simple HTTP GET
 * (opens a real RTSP connection), so the actual interval is at least
 * 30s regardless of refreshSeconds. In case of failure (device too
 * old, stream unavailable...) we simply fall back to the placeholder,
 * it's not blocking.
 */
@Composable
private fun RtspFallbackThumbnail(rtspUrl: String, refreshMs: Long, contentScale: ContentScale) {
    val context = LocalContext.current
    var thumbnail by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(rtspUrl) {
        val grabber = RtspThumbnailGrabber(context)
        val effectiveInterval = refreshMs.coerceAtLeast(5_000L)
        while (true) {
            val bitmap = runCatching { grabber.capture(rtspUrl) }.getOrNull()
            if (bitmap != null) thumbnail = bitmap
            delay(effectiveInterval)
        }
    }

    val bitmap = thumbnail
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = contentScale,
            modifier = Modifier
                .fillMaxSize()
        )
    } else {
        CameraPlaceholder()
    }
}

@Composable
private fun CameraPlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceVariantDark),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TextPrimary)
    }
}

@Composable
private fun EmptyContent() {
    Icon(Icons.Filled.QuestionMark, contentDescription = null, tint = TextMuted)
}

@Composable
private fun LocalIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val border = LocalDashboardTheme.current.cardBorder.asThemeColor(Color.Transparent)
    val shape = if (border == Color.Transparent) CircleShape else RoundedCornerShape(8.dp)
    val customBackground = LocalDashboardTheme.current.buttons.inactiveBackground.asThemeColor(Color.Unspecified)
    val background = if (customBackground != Color.Unspecified) {
        SolidColor(customBackground)
    } else if (border == Color.Transparent) {
        SolidColor(SurfaceVariantDark)
    } else {
        Brush.verticalGradient(listOf(Color(0xFF34434F), Color(0xFF202C35)))
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .then(if (border == Color.Transparent) Modifier else Modifier.border(1.dp, border.copy(alpha = 0.55f), shape))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun splitValueAndUnit(displayValue: String): Pair<String, String?> {
    val trimmed = displayValue.trim()
    val firstSpace = trimmed.indexOf(' ')
    if (firstSpace != -1) {
        val value = trimmed.substring(0, firstSpace)
        val unit = trimmed.substring(firstSpace + 1).trim()
        return value to unit
    }
    // Special case for joined values like "25C" or "60%"
    val lastDigit = trimmed.indexOfLast { it.isDigit() }
    if (lastDigit != -1 && lastDigit < trimmed.length - 1) {
        return trimmed.substring(0, lastDigit + 1) to trimmed.substring(lastDigit + 1)
    }
    return trimmed to null
}

@Composable
private fun WidgetIcon(icon: ImageVector, tint: androidx.compose.ui.graphics.Color) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
}

@Composable
private fun TrendArrow(trend: WidgetLiveState.Trend, modifier: Modifier = Modifier) {
    if (trend == WidgetLiveState.Trend.STABLE) return

    val icon = if (trend == WidgetLiveState.Trend.UP) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown
    val color = if (trend == WidgetLiveState.Trend.UP) AccentRed else AccentBlueMuted

    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = color,
        modifier = modifier.size(16.dp)
    )
}