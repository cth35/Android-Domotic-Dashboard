package com.domoboard.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import com.domoboard.app.data.domoticz.DiscoveredDomoticzDevice
import com.domoboard.app.data.domoticz.DiscoveredDomoticzScene
import com.domoboard.app.model.WidgetType
import com.domoboard.app.R
import com.domoboard.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddWidgetDialog(
    devices: List<DiscoveredDomoticzDevice>,
    scenes: List<DiscoveredDomoticzScene>,
    onSelect: (DiscoveredDomoticzDevice) -> Unit,
    onSelectScene: (DiscoveredDomoticzScene) -> Unit,
    onAddCamera: () -> Unit,
    onDismiss: () -> Unit
) = DashboardModalTheme {
    var searchQuery by remember { mutableStateOf("") }

    val filteredDevices = remember(devices, searchQuery) {
        if (searchQuery.isBlank()) devices
        else devices.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                listOfNotNull(it.raw.Type, it.raw.SubType, it.raw.SensorUnit)
                    .any { detail -> detail.contains(searchQuery, ignoreCase = true) }
        }
    }

    val filteredScenes = remember(scenes, searchQuery) {
        if (searchQuery.isBlank()) scenes
        else scenes.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(ModalSurface)
                .heightIn(max = 540.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    fontFamily = ModalHeadingFont, text = stringResource(R.string.add_widget),
                    color = ModalText,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.search_device), color = ModalSecondaryText, fontSize = 13.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ModalAccent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = ModalAccent,
                        focusedTextColor = ModalText,
                        unfocusedTextColor = ModalText,
                        focusedContainerColor = ModalSurfaceVariant,
                        unfocusedContainerColor = ModalSurfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ModalSecondaryText, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear), tint = ModalSecondaryText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                )

                LazyColumn(modifier = Modifier.weight(1f)) {
                    item {
                        val clockName = stringResource(R.string.clock)
                        Text(
                            text = stringResource(R.string.system),
                            color = ModalSecondaryText,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelect(DiscoveredDomoticzDevice(
                                        idx = "system_clock",
                                        name = clockName,
                                        widgetType = WidgetType.CLOCK,
                                        raw = com.domoboard.app.data.domoticz.DomoticzDeviceDto(idx = "0")
                                    ))
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = ModalAccent, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.clock_date), color = ModalText, fontSize = 13.sp)
                                Text(text = stringResource(R.string.clock_description), color = ModalSecondaryText, fontSize = 10.sp)
                            }
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add), tint = ModalSecondaryText, modifier = Modifier.size(16.dp))
                        }
                    }

                    item {
                        Text(
                            text = stringResource(R.string.custom_camera),
                            color = ModalSecondaryText,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onAddCamera)
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = null, tint = ModalAccent, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = stringResource(R.string.ip_camera), color = ModalText, fontSize = 13.sp)
                                Text(text = stringResource(R.string.camera_configure_description), color = ModalSecondaryText, fontSize = 10.sp)
                            }
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add), tint = ModalSecondaryText, modifier = Modifier.size(16.dp))
                        }
                    }

                    if (filteredScenes.isEmpty() && filteredDevices.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) stringResource(R.string.no_domoticz_devices)
                                    else stringResource(R.string.no_search_results, searchQuery),
                                    color = ModalSecondaryText,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    if (filteredScenes.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.scenes_groups, filteredScenes.size),
                                color = ModalSecondaryText,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                        items(filteredScenes, key = { "scene_${it.idx}" }) { scene ->
                            SceneRow(scene = scene, onClick = { onSelectScene(scene) })
                        }
                    }

                    if (filteredDevices.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.devices_count, filteredDevices.size),
                                color = ModalSecondaryText,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                        items(filteredDevices, key = { "device_${it.idx}" }) { device ->
                            DeviceRow(device = device, onClick = { onSelect(device) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceRow(device: DiscoveredDomoticzDevice, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(iconFor(device), contentDescription = null, tint = colorFor(device), modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = device.name, color = ModalText, fontSize = 13.sp)
            Text(
                text = deviceDescription(device),
                color = ModalSecondaryText,
                fontSize = 10.sp
            )
        }
        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add), tint = ModalSecondaryText, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun SceneRow(scene: DiscoveredDomoticzScene, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = scene.name, color = ModalText, fontSize = 13.sp)
            Text(
                text = if (scene.isGroup) stringResource(R.string.group_on_off) else stringResource(R.string.scene_trigger),
                color = ModalSecondaryText,
                fontSize = 10.sp
            )
        }
        Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add), tint = ModalSecondaryText, modifier = Modifier.size(16.dp))
    }
}

private fun iconFor(type: WidgetType): ImageVector = when (type) {
    WidgetType.LIGHT -> Icons.Filled.Lightbulb
    WidgetType.THERMOSTAT -> Icons.Filled.Thermostat
    WidgetType.SHUTTER -> Icons.Filled.Blinds
    WidgetType.LOCK -> Icons.Filled.Lock
    WidgetType.CAMERA -> Icons.Filled.Videocam
    WidgetType.WEATHER -> Icons.Filled.Cloud
    WidgetType.FORECAST -> Icons.Filled.Cloud
    WidgetType.DIMMER -> Icons.Filled.Lightbulb
    WidgetType.COLOR_LIGHT -> Icons.Filled.Palette
    WidgetType.SENSOR -> Icons.Filled.ShowChart
    WidgetType.SCENE -> Icons.Filled.AutoAwesome
    WidgetType.CLOCK -> Icons.Default.Schedule
    else -> Icons.Filled.QuestionMark
}

private fun iconFor(device: DiscoveredDomoticzDevice): ImageVector {
    if (device.widgetType != WidgetType.SENSOR) return iconFor(device.widgetType)

    return when (sensorMeasurement(device)) {
        SensorMeasurement.CURRENT -> Icons.Filled.ElectricBolt
        SensorMeasurement.VOLTAGE -> Icons.Filled.PowerSettingsNew
        SensorMeasurement.ENERGY -> Icons.Filled.BatteryChargingFull
        SensorMeasurement.POWER -> Icons.Filled.Bolt
        SensorMeasurement.TEMPERATURE -> Icons.Filled.Thermostat
        SensorMeasurement.HUMIDITY, SensorMeasurement.RAIN -> Icons.Filled.WaterDrop
        SensorMeasurement.WIND -> Icons.Filled.Air
        SensorMeasurement.UV -> Icons.Filled.WbSunny
        SensorMeasurement.PRESSURE -> Icons.Filled.Speed
        SensorMeasurement.OTHER -> Icons.Filled.ShowChart
    }
}

@Composable
private fun colorFor(type: WidgetType): androidx.compose.ui.graphics.Color = when (type) {
    WidgetType.LIGHT -> AccentGreen
    WidgetType.DIMMER -> AccentGreen
    WidgetType.COLOR_LIGHT -> AccentOrange
    WidgetType.THERMOSTAT -> AccentOrange
    WidgetType.SHUTTER -> ModalText
    WidgetType.LOCK -> ModalText
    WidgetType.SENSOR -> ModalAccent
    WidgetType.SCENE -> AccentGreen
    WidgetType.FORECAST -> ModalAccent
    WidgetType.CLOCK -> ModalAccent
    else -> ModalSecondaryText
}

@Composable
private fun colorFor(device: DiscoveredDomoticzDevice): androidx.compose.ui.graphics.Color {
    if (device.widgetType != WidgetType.SENSOR) return colorFor(device.widgetType)

    return when (sensorMeasurement(device)) {
        SensorMeasurement.CURRENT, SensorMeasurement.POWER,
        SensorMeasurement.TEMPERATURE, SensorMeasurement.UV -> AccentOrange
        SensorMeasurement.ENERGY -> AccentGreen
        SensorMeasurement.HUMIDITY, SensorMeasurement.RAIN,
        SensorMeasurement.VOLTAGE, SensorMeasurement.PRESSURE -> ModalAccent
        SensorMeasurement.WIND, SensorMeasurement.OTHER -> ModalSecondaryText
    }
}

private enum class SensorMeasurement {
    CURRENT,
    VOLTAGE,
    ENERGY,
    POWER,
    TEMPERATURE,
    HUMIDITY,
    RAIN,
    WIND,
    UV,
    PRESSURE,
    OTHER
}

private fun sensorMeasurement(device: DiscoveredDomoticzDevice): SensorMeasurement {
    val type = device.raw.Type.orEmpty()
    val subType = device.raw.SubType.orEmpty()

    return when {
        type.equals("General", ignoreCase = true) &&
            subType.equals("Current", ignoreCase = true) -> SensorMeasurement.CURRENT
        type.equals("General", ignoreCase = true) &&
            subType.equals("Voltage", ignoreCase = true) -> SensorMeasurement.VOLTAGE
        type.equals("General", ignoreCase = true) &&
            subType.equals("kWh", ignoreCase = true) -> SensorMeasurement.ENERGY
        type.equals("Usage", ignoreCase = true) &&
            subType.equals("Electric", ignoreCase = true) -> SensorMeasurement.POWER
        type.contains("Temp", ignoreCase = true) -> SensorMeasurement.TEMPERATURE
        type.contains("Humidity", ignoreCase = true) -> SensorMeasurement.HUMIDITY
        type.contains("Rain", ignoreCase = true) -> SensorMeasurement.RAIN
        type.contains("Wind", ignoreCase = true) -> SensorMeasurement.WIND
        type.contains("UV", ignoreCase = true) -> SensorMeasurement.UV
        type.contains("Barometer", ignoreCase = true) ||
            type.contains("Pressure", ignoreCase = true) -> SensorMeasurement.PRESSURE
        else -> SensorMeasurement.OTHER
    }
}

@Composable
private fun labelFor(type: WidgetType): String = stringResource(when (type) {
    WidgetType.LIGHT -> R.string.light_outlet
    WidgetType.DIMMER -> R.string.dimmable_light
    WidgetType.COLOR_LIGHT -> R.string.color_light
    WidgetType.THERMOSTAT -> R.string.thermostat
    WidgetType.SHUTTER -> R.string.shutter
    WidgetType.LOCK -> R.string.lock_contact
    WidgetType.CAMERA -> R.string.camera
    WidgetType.WEATHER -> R.string.weather
    WidgetType.FORECAST -> R.string.seven_day_forecast
    WidgetType.SENSOR -> R.string.sensor_generic
    WidgetType.SCENE -> R.string.scene_group
    WidgetType.CLOCK -> R.string.clock
    else -> R.string.unknown_type
})

@Composable
private fun sensorMeasurementLabel(device: DiscoveredDomoticzDevice): String = stringResource(when (sensorMeasurement(device)) {
    SensorMeasurement.CURRENT -> R.string.current
    SensorMeasurement.VOLTAGE -> R.string.voltage
    SensorMeasurement.ENERGY -> R.string.electric_energy
    SensorMeasurement.POWER -> R.string.electric_power
    SensorMeasurement.TEMPERATURE -> R.string.temperature
    SensorMeasurement.HUMIDITY -> R.string.humidity
    SensorMeasurement.RAIN -> R.string.rain
    SensorMeasurement.WIND -> R.string.wind_measurement
    SensorMeasurement.UV -> R.string.uv_index
    SensorMeasurement.PRESSURE -> R.string.atmospheric_pressure
    SensorMeasurement.OTHER -> R.string.sensor_generic
})

@Composable
private fun deviceDescription(device: DiscoveredDomoticzDevice): String {
    val typeDetails = listOfNotNull(device.raw.Type, device.raw.SubType)
        .filter { it.isNotBlank() }
        .joinToString(" / ")
    if (device.widgetType == WidgetType.SENSOR) {
        return listOfNotNull(
            sensorMeasurementLabel(device),
            device.raw.SensorUnit?.takeIf { it.isNotBlank() },
            typeDetails.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" · ")
    }
    return listOf(labelFor(device.widgetType), typeDetails)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")
}
