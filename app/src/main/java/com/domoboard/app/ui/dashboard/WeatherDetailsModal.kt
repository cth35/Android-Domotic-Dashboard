package com.domoboard.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.domoboard.app.R
import com.domoboard.app.data.WidgetLiveState
import com.domoboard.app.data.weather.WeatherCodeMapper
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
fun WeatherDetailsModal(
    state: WidgetLiveState.Weather,
    onShowForecast: () -> Unit,
    onDismiss: () -> Unit
) = DashboardModalTheme {
    val context = LocalContext.current
    val vigilanceColorName = localizedVigilanceColor(context, state.vigilanceLevel)
    val windSpeed = state.windSpeed?.let {
        NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }.format(it)
    }
    val windDirection = state.windDirection?.takeIf { it in 0.0..360.0 && state.windSpeed != 0.0 }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ModalSurface)
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.current_weather),
                    color = ModalText,
                    fontFamily = ModalHeadingFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, stringResource(R.string.close), tint = ModalText)
                }
            }

            Column(
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    WeatherIcon(code = state.weatherCode, size = 94.dp)
                    Column {
                        Text(
                            text = "${state.temperature}°",
                            color = ModalText,
                            fontFamily = ModalValueFont,
                            fontSize = 62.sp,
                            lineHeight = 66.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = stringResource(WeatherCodeMapper.resourceId(state.weatherCode)),
                            color = ModalText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.minimum_maximum, state.min, state.max),
                    color = ModalSecondaryText,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 12.dp, bottom = 18.dp)
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeatherDetailItem(
                        Icons.Filled.WaterDrop, stringResource(R.string.humidity),
                        stringResource(R.string.weather_humidity_value, state.humidity?.toString() ?: "—"),
                        ModalAccent, Modifier.weight(1f)
                    )
                    WeatherDetailItem(
                        if (windDirection == null) Icons.Filled.Air else Icons.Filled.ArrowUpward,
                        stringResource(R.string.wind),
                        stringResource(R.string.weather_wind_value, windSpeed ?: "—"),
                        ModalAccent, Modifier.weight(1f),
                        iconRotation = windDirection?.let(::windArrowRotation) ?: 0f,
                        iconDescription = windDirection?.let {
                            stringResource(R.string.weather_wind_from, it.roundToInt() % 360)
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeatherDetailItem(
                        Icons.Filled.WbSunny, stringResource(R.string.sunrise),
                        state.sunrise ?: "—", Color(0xFFE9B832), Modifier.weight(1f)
                    )
                    WeatherDetailItem(
                        Icons.Filled.WbTwilight, stringResource(R.string.sunset),
                        state.sunset ?: "—", Color(0xFFE89045), Modifier.weight(1f)
                    )
                }

                if (state.vigilanceLevel != null) {
                    Spacer(Modifier.height(20.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (state.vigilanceLevel == 1) Icons.Filled.VerifiedUser else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = when (state.vigilanceLevel) {
                                1 -> Color(0xFF4CAF50) // Green
                                2 -> Color(0xFFFFEB3B) // Yellow
                                3 -> Color(0xFFFF9800) // Orange
                                4 -> Color(0xFFF44336) // Red
                                else -> ModalSecondaryText
                            },
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.vigilance_meteo_france, vigilanceColorName),
                            color = ModalText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.vigilancePhenomenons.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = state.vigilancePhenomenons.joinToString(" · ") {
                                "${localizedVigilancePhenomenon(context, it.first)} (${localizedVigilanceColor(context, it.second)})"
                            },
                            color = ModalSecondaryText,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (state.vigilanceDetails.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ModalSurfaceVariant.copy(alpha = 0.5f))
                                .padding(12.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            state.vigilanceDetails.forEach { detail ->
                                val startFormatted = com.domoboard.app.data.weather.formatVigilanceTime(detail.startTime)
                                val endFormatted = com.domoboard.app.data.weather.formatVigilanceTime(detail.endTime)

                                if (!detail.boldText.isNullOrBlank()) {
                                    Text(
                                        text = detail.boldText,
                                        color = ModalText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                    )
                                }
                                if (startFormatted != null && endFormatted != null) {
                                    Text(
                                        text = stringResource(R.string.valid_from_to, startFormatted, endFormatted),
                                        color = ModalSecondaryText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                                detail.textLines.forEach { line ->
                                    if (line.isNotBlank()) {
                                        Text(
                                            text = line,
                                            color = ModalSecondaryText,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onShowForecast,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    stringResource(R.string.seven_day_forecast),
                    fontFamily = ModalHeadingFont, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                )
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun WeatherDetailItem(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
    iconDescription: String? = null
) {
    Row(
        modifier = modifier.heightIn(min = 66.dp)
            .background(ModalSurfaceVariant, RoundedCornerShape(12.dp)).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, contentDescription = iconDescription, tint = tint,
            modifier = Modifier.size(24.dp).rotate(iconRotation)
        )
        Column {
            Text(label, color = ModalSecondaryText, fontSize = 13.sp)
            Text(
                value, color = ModalText, fontFamily = ModalValueFont,
                fontSize = 17.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}
