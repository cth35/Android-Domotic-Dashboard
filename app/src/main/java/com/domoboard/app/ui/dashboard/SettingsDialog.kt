package com.domoboard.app.ui.dashboard

import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.domoboard.app.model.AppSettings
import com.domoboard.app.model.DashboardPage
import com.domoboard.app.R
import com.domoboard.app.power.ScreenPowerController
import com.domoboard.app.server.NetworkUtils
import com.domoboard.app.ui.theme.AccentBlue
import com.domoboard.app.ui.theme.AccentRed
import com.domoboard.app.ui.theme.SurfaceDark
import com.domoboard.app.ui.theme.SurfaceVariantDark
import com.domoboard.app.ui.theme.TextPrimary
import com.domoboard.app.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    initial: AppSettings,
    pages: List<DashboardPage>,
    onManagePage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onSave: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var language by remember { mutableStateOf(initial.language.takeIf { it == "fr" } ?: "en") }
    var host by remember { mutableStateOf(initial.domoticzHost) }
    var port by remember { mutableStateOf(initial.domoticzPort.toString()) }
    var username by remember { mutableStateOf(initial.domoticzUsername.orEmpty()) }
    var password by remember { mutableStateOf(initial.domoticzPassword.orEmpty()) }
    var useHttps by remember { mutableStateOf(initial.domoticzUseHttps) }
    var error by remember { mutableStateOf<String?>(null) }

    var nightModeEnabled by remember { mutableStateOf(initial.nightModeEnabled) }
    var nightStartHour by remember { mutableStateOf(initial.nightStartHour) }
    var nightEndHour by remember { mutableStateOf(initial.nightEndHour) }
    var nightBrightnessPercent by remember {
        mutableStateOf(
            if (initial.nightBrightness.isNaN()) 3
            else (initial.nightBrightness * 100).coerceIn(1f, 100f).roundToInt()
        )
    }
    var nightScreenOffEnabled by remember { mutableStateOf(initial.nightScreenOffEnabled) }
    var useRtspClientNative by remember { mutableStateOf(initial.useRtspClientNative) }
    var widgetUpdateFlashEnabled by remember { mutableStateOf(initial.widgetUpdateFlashEnabled) }
    var cornerRadiusDp by remember { mutableStateOf(initial.widgetCornerRadiusDp) }
    var isAdminActive by remember { mutableStateOf(ScreenPowerController.isDeviceAdminActive(context)) }

    val adminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isAdminActive = ScreenPowerController.isDeviceAdminActive(context)
        nightScreenOffEnabled = isAdminActive
    }

    fun requestDeviceAdmin() {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, ScreenPowerController.deviceAdminComponent(context))
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                context.getString(R.string.device_admin_explanation)
            )
        }
        runCatching { adminLauncher.launch(intent) }
    }

    Dialog(onDismissRequest = onDismiss) {
        val view = LocalView.current
        val dialogWindow = (view as? DialogWindowProvider)?.window
            ?: (view.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceDark)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .heightIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = stringResource(R.string.app_language),
                        color = TextPrimary,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SurfaceVariantDark)
                            .padding(3.dp)
                    ) {
                        listOf(
                            "en" to stringResource(R.string.language_english),
                            "fr" to stringResource(R.string.language_french)
                        ).forEach { (code, label) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (language == code) AccentBlue else SurfaceVariantDark)
                                    .clickable { language = code }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (language == code) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))

                    Text(text = stringResource(R.string.domoticz_settings), color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.domoticz_settings_description),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    Spacer(Modifier.height(16.dp))
                    SettingsField(
                        label = stringResource(R.string.host_address),
                        value = host,
                        onValueChange = { host = it },
                        placeholder = "192.168.1.10"
                    )

                    Spacer(Modifier.height(10.dp))
                    SettingsField(
                        label = stringResource(R.string.port),
                        value = port,
                        onValueChange = { port = it.filter(Char::isDigit) },
                        placeholder = "8080",
                        keyboardType = KeyboardType.Number
                    )

                    Spacer(Modifier.height(10.dp))
                    SettingsField(
                        label = stringResource(R.string.username_optional),
                        value = username,
                        onValueChange = { username = it }
                    )

                    Spacer(Modifier.height(10.dp))
                    SettingsField(
                        label = stringResource(R.string.password_optional),
                        value = password,
                        onValueChange = { password = it },
                        isPassword = true
                    )

                    Spacer(Modifier.height(14.dp))
                    ToggleRow(label = "HTTPS", checked = useHttps, onCheckedChange = { useHttps = it })

                    Spacer(Modifier.height(24.dp))
                    Text(text = stringResource(R.string.configuration_editor), color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.configuration_editor_description),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))

                    val clipboardManager = LocalClipboardManager.current
                    val fullUrl = remember(initial.httpAuthToken) {
                        "http://${NetworkUtils.getLocalIpAddress() ?: "?"}:8090/?token=${initial.httpAuthToken}"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceVariantDark)
                            .clickable {
                                clipboardManager.setText(AnnotatedString(fullUrl))
                                Toast.makeText(context, R.string.url_copied, Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = fullUrl,
                            color = AccentBlue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    }

                    Spacer(Modifier.height(24.dp))
                    Text(text = stringResource(R.string.night_mode), color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.night_mode_description),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    Spacer(Modifier.height(12.dp))
                    ToggleRow(label = stringResource(R.string.enable_night_mode), checked = nightModeEnabled, onCheckedChange = { nightModeEnabled = it })

                    if (nightModeEnabled) {
                        Spacer(Modifier.height(10.dp))
                        HourStepper(label = stringResource(R.string.start), hour = nightStartHour, onChange = { nightStartHour = it })
                        Spacer(Modifier.height(8.dp))
                        HourStepper(label = stringResource(R.string.end), hour = nightEndHour, onChange = { nightEndHour = it })
                        Spacer(Modifier.height(8.dp))
                        PercentStepper(
                            label = stringResource(R.string.night_brightness),
                            percent = nightBrightnessPercent,
                            onChange = { nightBrightnessPercent = it }
                        )

                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.real_screen_off_advanced),
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.real_screen_off_description),
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        ToggleRow(
                            label = stringResource(if (isAdminActive) R.string.real_screen_off_enabled else R.string.enable_request_permissions),
                            checked = nightScreenOffEnabled,
                            onCheckedChange = { checked ->
                                if (checked && !isAdminActive) {
                                    requestDeviceAdmin()
                                } else {
                                    nightScreenOffEnabled = checked
                                }
                            }
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                    Text(text = stringResource(R.string.camera_options), color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.rtsp_fullscreen_options),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        label = stringResource(R.string.low_latency_player_experimental),
                        checked = useRtspClientNative,
                        onCheckedChange = { useRtspClientNative = it }
                    )
                    Text(
                        text = stringResource(R.string.native_rtsp_description),
                        color = TextSecondary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Spacer(Modifier.height(24.dp))
                    Text(text = stringResource(R.string.widget_animations), color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.neon_flash_description),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        label = stringResource(R.string.enable_global_flash),
                        checked = widgetUpdateFlashEnabled,
                        onCheckedChange = { widgetUpdateFlashEnabled = it }
                    )

                    Spacer(Modifier.height(24.dp))
                    Text(text = stringResource(R.string.widget_appearance), color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.corner_radius_description),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    RadiusStepper(label = stringResource(R.string.corner_radius), radius = cornerRadiusDp, onChange = { cornerRadiusDp = it })

                    Spacer(Modifier.height(24.dp))
                    Text(text = stringResource(R.string.page_management), color = TextPrimary, fontSize = 16.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.page_management_description),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(12.dp))

                    pages.forEachIndexed { index, page ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceVariantDark)
                                .clickable { 
                                    onDismiss()
                                    onManagePage(index) 
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = page.name, color = TextPrimary, fontSize = 13.sp)
                            Icon(Icons.Filled.Settings, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceVariantDark)
                            .clickable { onAddPage() }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_page), color = AccentBlue, fontSize = 13.sp)
                        }
                    }

                    error?.let { message ->
                        Spacer(Modifier.height(8.dp))
                        Text(text = message, color = AccentRed, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SurfaceVariantDark)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(stringResource(R.string.cancel), color = TextSecondary, fontSize = 13.sp)
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AccentBlue)
                            .clickable {
                                val portInt = port.toIntOrNull()
                                when {
                                    host.isBlank() -> error = context.getString(R.string.required_address)
                                    portInt == null -> error = context.getString(R.string.invalid_port)
                                    else -> {
                                        val newSettings = AppSettings(
                                            language = language,
                                            domoticzHost = host.trim(),
                                            domoticzPort = portInt,
                                            domoticzUseHttps = useHttps,
                                            domoticzUsername = username.trim().ifBlank { null },
                                            domoticzPassword = password.ifBlank { null },
                                            meteoFranceApiKey = initial.meteoFranceApiKey,
                                            httpAuthToken = initial.httpAuthToken,
                                            nightModeEnabled = nightModeEnabled,
                                            nightStartHour = nightStartHour,
                                            nightEndHour = nightEndHour,
                                            nightBrightness = (nightBrightnessPercent / 100f).coerceIn(0.01f, 1f),
                                            nightScreenOffEnabled = nightScreenOffEnabled,
                                            useRtspClientNative = useRtspClientNative,
                                            widgetUpdateFlashEnabled = widgetUpdateFlashEnabled,
                                            widgetCornerRadiusDp = cornerRadiusDp
                                        )
                                        ScreenPowerController.scheduleAlarms(context, newSettings)
                                        onSave(newSettings)
                                    }
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(stringResource(R.string.save), color = TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AccentBlue)
        )
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(((hour - 1) + 24) % 24) }) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.decrease_accessibility), tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
            Text(text = "%02dh".format(hour), color = TextPrimary, fontSize = 14.sp)
            IconButton(onClick = { onChange((hour + 1) % 24) }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.increase_accessibility), tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PercentStepper(label: String, percent: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((percent - 5).coerceAtLeast(1)) }) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.decrease_accessibility), tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
            Text(text = "$percent%", color = TextPrimary, fontSize = 14.sp)
            IconButton(onClick = { onChange((percent + 5).coerceAtMost(100)) }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.increase_accessibility), tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun RadiusStepper(label: String, radius: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 11.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((radius - 2).coerceAtLeast(0)) }) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.decrease_accessibility), tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
            Text(text = "$radius dp", color = TextPrimary, fontSize = 14.sp)
            IconButton(onClick = { onChange((radius + 2).coerceAtMost(32)) }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.increase_accessibility), tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SettingsField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Column {
        Text(text = label, color = TextSecondary, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
            cursorBrush = SolidColor(AccentBlue),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SurfaceVariantDark)
                .padding(10.dp),
            decorationBox = { innerTextField ->
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(text = placeholder, color = TextSecondary, fontSize = 14.sp)
                }
                innerTextField()
            }
        )
    }
}
