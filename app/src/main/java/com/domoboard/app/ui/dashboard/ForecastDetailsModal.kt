package com.domoboard.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.domoboard.app.R
import com.domoboard.app.data.ForecastDay
import com.domoboard.app.data.ForecastPeriod
import com.domoboard.app.data.WidgetLiveState
import com.domoboard.app.data.weather.WeatherCodeMapper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private const val DayColumnWeight = 0.82f

@Composable
fun ForecastDetailsModal(
    label: String,
    state: WidgetLiveState.Forecast?,
    onDismiss: () -> Unit,
    loading: Boolean = false,
    onRetry: (() -> Unit)? = null,
) = DashboardModalTheme {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                .widthIn(max = 520.dp).fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ModalSurface)
                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    color = ModalText,
                    fontFamily = ModalHeadingFont,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, stringResource(R.string.close), tint = ModalText)
                }
            }

            if (state == null || state.days.isEmpty()) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.padding(vertical = 22.dp))
                } else {
                    Text(
                        stringResource(R.string.forecast_unavailable), color = ModalSecondaryText,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(12.dp)
                    )
                    if (onRetry != null) {
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.forecast_retry)) }
                    }
                }
            } else {
                ForecastColumnHeaders()
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    itemsIndexed(state.days, key = { _, day -> day.dateIso }) { index, day ->
                        ForecastDayRow(day, highlight = index == 0)
                        if (index < state.days.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForecastColumnHeaders() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.forecast_day), color = ModalSecondaryText,
            fontSize = 12.sp, modifier = Modifier.weight(DayColumnWeight)
        )
        listOf(R.string.forecast_morning, R.string.forecast_afternoon, R.string.forecast_evening).forEach { label ->
            Text(
                stringResource(label), color = ModalSecondaryText, fontSize = 12.sp,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ForecastDayRow(day: ForecastDay, highlight: Boolean) {
    val locale = Locale.getDefault()
    val dayLabel = remember(day.dateIso, day.dayLabel, locale) {
        runCatching {
            val parsed = SimpleDateFormat("yyyy-MM-dd", locale).parse(day.dateIso)
                ?: return@runCatching day.dayLabel
            SimpleDateFormat("EEE", locale).format(parsed).replaceFirstChar { it.titlecase(locale) }
        }.getOrDefault(day.dayLabel)
    }
    val darkByEvening = day.sunset?.takeIf { it.length == 5 }?.let { it <= "21:00" } == true

    Row(
        Modifier.fillMaxWidth()
            .background(if (highlight) ModalSurfaceVariant else ModalSurface, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(DayColumnWeight)) {
            Text(
                dayLabel, color = ModalText, fontFamily = ModalHeadingFont,
                fontSize = 16.sp, fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.forecast_temperature_range, day.tempMin, day.tempMax),
                color = ModalSecondaryText, fontFamily = ModalValueFont, fontSize = 12.sp
            )
        }

        repeat(3) { index ->
            ForecastPeriodCell(
                period = day.periods.getOrNull(index),
                isNight = index == 2 && darkByEvening,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ForecastPeriodCell(period: ForecastPeriod?, isNight: Boolean, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (period == null) {
            Text("—", color = ModalSecondaryText, fontSize = 14.sp)
        } else {
            val condition = stringResource(WeatherCodeMapper.resourceId(period.weatherCode))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isNight && period.weatherCode in listOf(0, 1)) {
                    Icon(Icons.Filled.NightlightRound, condition, tint = ModalText, modifier = Modifier.size(22.dp))
                } else {
                    WeatherIcon(
                        period.weatherCode, size = 22.dp,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = condition }
                    )
                }
                Text(
                    "${period.temp}°", color = ModalText, fontFamily = ModalValueFont,
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val rain = period.precipProb?.let {
                    NumberFormat.getPercentInstance().format(it / 100.0)
                } ?: "—"
                Icon(Icons.Filled.WaterDrop, stringResource(R.string.rain), tint = ModalAccent, modifier = Modifier.size(10.dp))
                Text(rain, color = ModalSecondaryText, fontSize = 10.sp, maxLines = 1)

                val speed = period.windSpeed?.roundToInt()?.toString()
                val direction = period.windDirection?.takeIf { it in 0.0..360.0 && period.windSpeed != 0.0 }
                val windLabel = if (direction != null) {
                    stringResource(R.string.weather_wind_from, direction.roundToInt() % 360)
                } else {
                    stringResource(R.string.wind)
                }
                val windSpeedLabel = speed?.let { stringResource(R.string.weather_wind_value, it) } ?: "—"
                Row(
                    Modifier.clearAndSetSemantics { contentDescription = "$windLabel · $windSpeedLabel" },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (direction == null) Icons.Filled.Air else Icons.Filled.ArrowUpward,
                        contentDescription = null, tint = ModalAccent,
                        modifier = Modifier.size(12.dp).rotate(direction?.let(::windArrowRotation) ?: 0f)
                    )
                    Text(speed ?: "—", color = ModalAccent, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
    }
}
