package com.domoboard.app.ui.dashboard

import android.app.admin.DevicePolicyManager
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.domoboard.app.R
import com.domoboard.app.data.WidgetLiveState
import com.domoboard.app.data.WidgetStateEntry
import com.domoboard.app.data.domoticz.DomoticzClient
import com.domoboard.app.data.domoticz.DomoticzConfig
import com.domoboard.app.model.AppSettings
import com.domoboard.app.model.DashboardPage
import com.domoboard.app.model.WidgetConfig
import com.domoboard.app.power.ScreenPowerController
import com.domoboard.app.server.NetworkUtils
import com.domoboard.app.ui.theme.AccentGreen
import com.domoboard.app.ui.theme.AccentRed
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsDialog(
    initial: AppSettings,
    onAppearance: () -> Unit,
    appearanceSummary: String,
    pages: List<DashboardPage>,
    onManagePage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onSave: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) = DashboardModalTheme {
    val context = LocalContext.current

    var language by rememberSaveable { mutableStateOf(initial.language.takeIf { it == "fr" } ?: "en") }
    var host by rememberSaveable { mutableStateOf(initial.domoticzHost) }
    var port by rememberSaveable { mutableStateOf(initial.domoticzPort.toString()) }
    var username by rememberSaveable { mutableStateOf(initial.domoticzUsername.orEmpty()) }
    var password by rememberSaveable { mutableStateOf(initial.domoticzPassword.orEmpty()) }
    var useHttps by rememberSaveable { mutableStateOf(initial.domoticzUseHttps) }
    var authenticationExpanded by rememberSaveable {
        mutableStateOf(username.isNotBlank() || password.isNotEmpty())
    }

    var nightModeEnabled by rememberSaveable { mutableStateOf(initial.nightModeEnabled) }
    var nightStartHour by rememberSaveable { mutableStateOf(initial.nightStartHour) }
    var nightStartMinute by rememberSaveable { mutableStateOf(initial.nightStartMinute) }
    var nightEndHour by rememberSaveable { mutableStateOf(initial.nightEndHour) }
    var nightEndMinute by rememberSaveable { mutableStateOf(initial.nightEndMinute) }
    val startMinuteOfDay = nightStartHour * 60 + nightStartMinute
    val endMinuteOfDay = nightEndHour * 60 + nightEndMinute
    var nightBrightnessPercent by rememberSaveable {
        mutableStateOf(
            if (initial.nightBrightness.isNaN()) 3
            else (initial.nightBrightness * 100).coerceIn(1f, 100f).roundToInt()
        )
    }
    var nightScreenOffEnabled by rememberSaveable { mutableStateOf(initial.nightScreenOffEnabled) }
    var useRtspClientNative by rememberSaveable { mutableStateOf(initial.useRtspClientNative) }
    var widgetUpdateFlashEnabled by rememberSaveable { mutableStateOf(initial.widgetUpdateFlashEnabled) }
    var cornerRadiusDp by rememberSaveable { mutableStateOf(initial.widgetCornerRadiusDp) }
    var isAdminActive by remember { mutableStateOf(ScreenPowerController.isDeviceAdminActive(context)) }


    val scope = rememberCoroutineScope()
    val connectionSection = remember { BringIntoViewRequester() }
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }

    fun toggleSection(section: String) {
        expandedSection = if (expandedSection == section) null else section
    }
    var validationRequested by rememberSaveable { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var connectionResult by remember { mutableStateOf<Int?>(null) }
    val connectionTestSummary = when {
        testing -> stringResource(R.string.connection_testing)
        connectionResult == R.string.connection_test_success -> stringResource(R.string.connection_test_passed_short)
        connectionResult != null -> stringResource(R.string.connection_test_failed_short)
        else -> null
    }
    val connectionSummaryColor = when {
        testing -> ModalSecondaryText
        connectionResult == R.string.connection_test_success -> AccentGreen
        connectionResult != null -> AccentRed
        else -> ModalSecondaryText
    }
    val hostError = validationRequested && host.isBlank()
    val portError = validationRequested && (port.toIntOrNull()?.let { it in 1..65535 } != true)
    val hasChanges = language != initial.language ||
        host != initial.domoticzHost || port != initial.domoticzPort.toString() ||
        username != initial.domoticzUsername.orEmpty() || password != initial.domoticzPassword.orEmpty() ||
        useHttps != initial.domoticzUseHttps || nightModeEnabled != initial.nightModeEnabled ||
        nightStartHour != initial.nightStartHour || nightStartMinute != initial.nightStartMinute ||
        nightEndHour != initial.nightEndHour || nightEndMinute != initial.nightEndMinute ||
        nightBrightnessPercent != (if (initial.nightBrightness.isNaN()) 3 else
            (initial.nightBrightness * 100).coerceIn(1f, 100f).roundToInt()) ||
        nightScreenOffEnabled != initial.nightScreenOffEnabled ||
        useRtspClientNative != initial.useRtspClientNative ||
        widgetUpdateFlashEnabled != initial.widgetUpdateFlashEnabled ||
        cornerRadiusDp != initial.widgetCornerRadiusDp

    fun requestDismiss() {
        if (hasChanges) confirmDiscard = true else onDismiss()
    }

    fun validateConnection(): Boolean {
        validationRequested = true
        val valid = host.isNotBlank() && port.toIntOrNull()?.let { it in 1..65535 } == true
        if (!valid) {
            expandedSection = "connection"
            scope.launch {
                withFrameNanos { }
                connectionSection.bringIntoView()
            }
        }
        return valid
    }

    LaunchedEffect(host, port, username, password, useHttps) {
        connectionResult = null
    }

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

    Dialog(onDismissRequest = ::requestDismiss) {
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
                .background(ModalSurface)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .heightIn(max = 600.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.settings), color = ModalText, fontFamily = ModalHeadingFont, fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = ::requestDismiss) {
                        Icon(Icons.Filled.Close, stringResource(R.string.close), tint = ModalText)
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    SettingsCategory(stringResource(R.string.settings_category_interface)) {
                        SettingsRow(
                            icon = Icons.Filled.Palette,
                            title = stringResource(R.string.appearance),
                            summary = appearanceSummary,
                            trailingIcon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            onClick = onAppearance
                        )
                        SettingsCategoryDivider()
                        SettingsSection(
                            icon = Icons.Filled.Language,
                            title = stringResource(R.string.app_language),
                            summary = stringResource(if (language == "fr") R.string.language_french else R.string.language_english),
                            expanded = expandedSection == "general",
                            onToggle = { toggleSection("general") }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ModalSurfaceVariant)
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
                                            .background(if (language == code) ModalAccent else ModalSurfaceVariant)
                                            .clickable { language = code }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (language == code) ModalOnAccent else ModalText,
                                            fontSize = 13.sp,
                                            fontWeight = if (language == code) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                        SettingsCategoryDivider()
                        SettingsSection(
                            icon = Icons.Filled.NightlightRound,
                            title = stringResource(R.string.night_mode),
                            summary = if (nightModeEnabled) stringResource(
                                R.string.night_schedule_summary,
                                stringResource(R.string.settings_time, nightStartHour, nightStartMinute),
                                stringResource(R.string.settings_time, nightEndHour, nightEndMinute),
                                nightBrightnessPercent
                            ) else stringResource(R.string.inactive),
                            expanded = expandedSection == "night",
                            onToggle = { toggleSection("night") }
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.night_mode_description),
                                color = ModalSecondaryText,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(12.dp))
                            ToggleRow(label = stringResource(R.string.enable_night_mode), checked = nightModeEnabled, onCheckedChange = { nightModeEnabled = it })

                            if (nightModeEnabled) {
                                Spacer(Modifier.height(10.dp))
                                TimePickerField(
                                    label = stringResource(R.string.start),
                                    hour = nightStartHour,
                                    minute = nightStartMinute,
                                    onChange = { hour, minute -> nightStartHour = hour; nightStartMinute = minute }
                                )
                                Spacer(Modifier.height(8.dp))
                                TimePickerField(
                                    label = stringResource(R.string.end),
                                    hour = nightEndHour,
                                    minute = nightEndMinute,
                                    onChange = { hour, minute -> nightEndHour = hour; nightEndMinute = minute }
                                )
                                Spacer(Modifier.height(8.dp))
                                if (startMinuteOfDay >= endMinuteOfDay) {
                                    Text(
                                        stringResource(if (startMinuteOfDay == endMinuteOfDay)
                                            R.string.night_schedule_empty else R.string.night_schedule_overnight),
                                        color = if (startMinuteOfDay == endMinuteOfDay) AccentRed else ModalSecondaryText,
                                        fontSize = 12.sp
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                BrightnessSlider(
                                    label = stringResource(R.string.night_brightness),
                                    percent = nightBrightnessPercent,
                                    onChange = { nightBrightnessPercent = it }
                                )

                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.real_screen_off_advanced),
                                    color = ModalText,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.real_screen_off_description),
                                    color = ModalSecondaryText,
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
                        }
                        SettingsCategoryDivider()
                        SettingsSection(
                            icon = Icons.Filled.GridView,
                            title = stringResource(R.string.widget_appearance),
                            summary = stringResource(R.string.appearance_summary, cornerRadiusDp,
                                stringResource(if (widgetUpdateFlashEnabled) R.string.active else R.string.inactive)),
                            expanded = expandedSection == "appearance",
                            onToggle = { toggleSection("appearance") }
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.corner_radius_description),
                                color = ModalSecondaryText,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            RadiusStepper(label = stringResource(R.string.corner_radius), radius = cornerRadiusDp, onChange = { cornerRadiusDp = it })

                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.neon_flash_description),
                                color = ModalSecondaryText,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            ToggleRow(
                                label = stringResource(R.string.enable_global_flash),
                                checked = widgetUpdateFlashEnabled,
                                onCheckedChange = { widgetUpdateFlashEnabled = it }
                            )
                            Spacer(Modifier.height(16.dp))
                            SettingsWidgetPreview(cornerRadiusDp, widgetUpdateFlashEnabled)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SettingsCategory(stringResource(R.string.settings_category_services)) {
                        SettingsSection(
                            icon = Icons.Filled.Dns,
                            title = stringResource(R.string.domoticz_settings),
                            summary = listOfNotNull(
                                host.trim().ifBlank { stringResource(R.string.required_address) } + ":" + port,
                                connectionTestSummary
                            ).joinToString(" · "),
                            summaryColor = connectionSummaryColor,
                            expanded = expandedSection == "connection",
                            onToggle = { toggleSection("connection") },
                            modifier = Modifier.bringIntoViewRequester(connectionSection)
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.domoticz_settings_description),
                                color = ModalSecondaryText,
                                fontSize = 12.sp
                            )

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                SettingsField(
                                    label = stringResource(R.string.connection_host_label),
                                    value = host,
                                    onValueChange = { host = it },
                                    placeholder = "192.168.1.10",
                                    error = if (hostError) stringResource(R.string.required_address) else null,
                                    modifier = Modifier.weight(3f)
                                )
                                SettingsField(
                                    label = stringResource(R.string.port),
                                    value = port,
                                    onValueChange = { port = it.filter(Char::isDigit) },
                                    placeholder = "8080",
                                    keyboardType = KeyboardType.Number,
                                    error = if (portError) stringResource(R.string.port_range_error) else null,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            val authenticationState = stringResource(
                                if (authenticationExpanded) R.string.settings_section_expanded else R.string.settings_section_collapsed
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) { authenticationExpanded = !authenticationExpanded }
                                    .semantics { stateDescription = authenticationState }
                                    .heightIn(min = 48.dp)
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.connection_authentication), color = ModalText, fontSize = 14.sp)
                                    Text(
                                        stringResource(if (username.isNotBlank() || password.isNotEmpty())
                                            R.string.connection_credentials_set else R.string.connection_no_credentials),
                                        color = ModalSecondaryText, fontSize = 12.sp
                                    )
                                }
                                Icon(
                                    if (authenticationExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null, tint = ModalSecondaryText
                                )
                            }
                            if (authenticationExpanded) {
                                Spacer(Modifier.height(8.dp))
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
                            }

                            Spacer(Modifier.height(14.dp))
                            ToggleRow(label = "HTTPS", checked = useHttps, onCheckedChange = { useHttps = it })

                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                enabled = !testing,
                                onClick = {
                                    if (validateConnection()) {
                                        val testedConfig = DomoticzConfig(
                                            host.trim(), port.toInt(), useHttps,
                                            username.trim().ifBlank { null }, password.ifBlank { null }
                                        )
                                        testing = true
                                        connectionResult = null
                                        scope.launch {
                                            val client = DomoticzClient(testedConfig)
                                            try {
                                                val result = when (client.testConnection()) {
                                                    DomoticzClient.ConnectionTestResult.SUCCESS -> R.string.connection_test_success
                                                    DomoticzClient.ConnectionTestResult.AUTH_FAILED -> R.string.connection_test_auth_failed
                                                    DomoticzClient.ConnectionTestResult.INVALID_RESPONSE -> R.string.connection_test_invalid_response
                                                    DomoticzClient.ConnectionTestResult.UNREACHABLE -> R.string.connection_test_unreachable
                                                }
                                                if (testedConfig == DomoticzConfig(host.trim(), port.toIntOrNull() ?: 0,
                                                        useHttps, username.trim().ifBlank { null }, password.ifBlank { null })) {
                                                    connectionResult = result
                                                }
                                            } catch (cancelled: CancellationException) {
                                                throw cancelled
                                            } finally {
                                                client.close()
                                                testing = false
                                            }
                                        }
                                    }
                                }
                            ) {
                                Text(stringResource(if (testing) R.string.connection_testing else R.string.test_connection))
                            }
                            connectionResult?.let { result ->
                                Text(
                                    stringResource(result),
                                    color = if (result == R.string.connection_test_success) ModalAccent else AccentRed,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        SettingsCategoryDivider()
                        SettingsSection(
                            icon = Icons.Filled.Videocam,
                            title = stringResource(R.string.camera_options),
                            summary = stringResource(if (useRtspClientNative) R.string.native_player else R.string.standard_rtsp_player),
                            expanded = expandedSection == "camera",
                            onToggle = { toggleSection("camera") }
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.rtsp_fullscreen_options),
                                color = ModalSecondaryText,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            ToggleRow(
                                label = stringResource(R.string.low_latency_player_experimental),
                                checked = useRtspClientNative,
                                onCheckedChange = { useRtspClientNative = it }
                            )
                            Text(
                                text = stringResource(R.string.native_rtsp_description),
                                color = ModalSecondaryText,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        SettingsCategoryDivider()
                        SettingsSection(
                            icon = Icons.Filled.Edit,
                            title = stringResource(R.string.configuration_editor),
                            summary = stringResource(R.string.configuration_editor_summary),
                            expanded = expandedSection == "editor",
                            onToggle = { toggleSection("editor") }
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.configuration_editor_description),
                                color = ModalSecondaryText,
                                fontSize = 12.sp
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
                                    .background(ModalSurfaceVariant)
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
                                    color = ModalAccent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = ModalSecondaryText, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SettingsCategory(stringResource(R.string.settings_category_dashboard)) {
                        SettingsSection(
                            icon = Icons.Filled.Dashboard,
                            title = stringResource(R.string.page_management),
                            summary = stringResource(R.string.settings_pages_count, pages.size),
                            expanded = expandedSection == "pages",
                            onToggle = { toggleSection("pages") }
                        ) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.page_management_description),
                                color = ModalSecondaryText,
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.height(12.dp))

                            pages.forEachIndexed { index, page ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ModalSurfaceVariant)
                                        .clickable {
                                            onManagePage(index)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = page.name, color = ModalText, fontSize = 13.sp)
                                    Icon(Icons.Filled.Settings, contentDescription = null, tint = ModalSecondaryText, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ModalSurfaceVariant)
                                    .clickable { onAddPage() }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = ModalAccent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.add_page), color = ModalAccent, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = ModalSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = ::requestDismiss) {
                        Text(stringResource(R.string.cancel), color = ModalAccent)
                    }

                    Spacer(Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(percent = 50))
                            .background(ModalAccent)
                            .clickable(role = Role.Button) {
                                val portInt = port.toIntOrNull()
                                if (validateConnection()) {
                                    if (portInt != null) {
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
                                            nightStartMinute = nightStartMinute,
                                            nightEndHour = nightEndHour,
                                            nightEndMinute = nightEndMinute,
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
                        Text(stringResource(R.string.save), color = ModalOnAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_settings_title)) },
            text = { Text(stringResource(R.string.discard_settings_message)) },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; onDismiss() }) {
                    Text(stringResource(R.string.discard_changes))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) {
                    Text(stringResource(R.string.continue_editing))
                }
            },
            containerColor = ModalSurface,
            titleContentColor = ModalText,
            textContentColor = ModalSecondaryText
        )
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
        Text(text = label, color = ModalText, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ModalAccent)
        )
    }
}

@Composable
private fun TimePickerField(label: String, hour: Int, minute: Int, onChange: (Int, Int) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ModalSecondaryText, fontSize = 13.sp)
        OutlinedButton(
            onClick = { showPicker = true },
            modifier = Modifier.semantics { contentDescription = label }
        ) {
            Text(stringResource(R.string.settings_time, hour, minute), color = ModalText)
        }
    }
    if (showPicker) {
        TimeWheelDialog(
            label = label,
            hour = hour,
            minute = minute,
            onConfirm = { selectedHour, selectedMinute ->
                onChange(selectedHour, selectedMinute)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun TimeWheelDialog(
    label: String,
    hour: Int,
    minute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val hourState = rememberLazyListState(initialFirstVisibleItemIndex = hour.coerceIn(0, 23))
    val minuteState = rememberLazyListState(initialFirstVisibleItemIndex = minute.coerceIn(0, 59))
    val selectedHour by remember(hourState, hour) {
        derivedStateOf { hourState.centeredValue(hour.coerceIn(0, 23)) }
    }
    val selectedMinute by remember(minuteState, minute) {
        derivedStateOf { minuteState.centeredValue(minute.coerceIn(0, 59)) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimeWheelColumn(
                    label = stringResource(R.string.time_hours),
                    itemCount = 24,
                    state = hourState,
                    selectedValue = selectedHour,
                    modifier = Modifier.weight(1f)
                )
                Box(Modifier.width(16.dp).height(240.dp), contentAlignment = Alignment.Center) {
                    Text(":", color = ModalText, fontSize = 28.sp)
                }
                TimeWheelColumn(
                    label = stringResource(R.string.time_minutes),
                    itemCount = 60,
                    state = minuteState,
                    selectedValue = selectedMinute,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !hourState.isScrollInProgress && !minuteState.isScrollInProgress,
                onClick = { onConfirm(selectedHour, selectedMinute) }
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        containerColor = ModalSurface,
        titleContentColor = ModalText
    )
}

private fun LazyListState.centeredValue(fallback: Int): Int {
    val layout = layoutInfo
    val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2
    return layout.visibleItemsInfo.minByOrNull {
        kotlin.math.abs(it.offset + it.size / 2 - center)
    }?.index ?: fallback
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimeWheelColumn(
    label: String,
    itemCount: Int,
    state: LazyListState,
    selectedValue: Int,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = ModalSecondaryText, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.fillMaxWidth().height(48.dp)
                    .background(ModalAccent.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                    .border(1.dp, ModalAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            )
            LazyColumn(
                state = state,
                flingBehavior = rememberSnapFlingBehavior(state),
                contentPadding = PaddingValues(vertical = 96.dp),
                modifier = Modifier.fillMaxSize().semantics { contentDescription = label }
            ) {
                items(count = itemCount, key = { it }) { candidate ->
                    val selected = candidate == selectedValue
                    Box(
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { scope.launch { state.animateScrollToItem(candidate) } }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.time_component, candidate),
                            color = if (selected) ModalText else ModalSecondaryText.copy(
                                alpha = if (kotlin.math.abs(candidate - selectedValue) == 1) 0.8f else 0.45f
                            ),
                            fontSize = if (selected) 30.sp else 22.sp,
                            lineHeight = 38.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightnessSlider(label: String, percent: Int, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.brightness_percent, percent),
            color = ModalText,
            fontSize = 13.sp
        )
        Slider(
            value = percent.toFloat().coerceIn(1f, 100f),
            onValueChange = { onChange(it.roundToInt().coerceIn(1, 100)) },
            valueRange = 1f..100f,
            steps = 98,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            colors = SliderDefaults.colors(
                thumbColor = ModalAccent,
                activeTrackColor = ModalAccent,
                inactiveTrackColor = ModalSurfaceVariant
            )
        )
    }
}

@Composable
private fun SettingsCategory(title: String, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Text(title, color = ModalAccent, fontFamily = ModalHeadingFont, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
    Column(
        Modifier.fillMaxWidth().clip(shape).border(1.dp, ModalSecondaryText.copy(alpha = 0.6f), shape),
        content = content
    )
}

@Composable
private fun SettingsCategoryDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 10.dp), color = ModalSecondaryText.copy(alpha = 0.35f))
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    summaryColor: Color = ModalSecondaryText,
    content: @Composable ColumnScope.() -> Unit
) {
    val expandedDescription = stringResource(
        if (expanded) R.string.settings_section_expanded else R.string.settings_section_collapsed
    )
    Column(modifier.fillMaxWidth()) {
        SettingsRow(
            icon = icon,
            title = title,
            summary = summary.takeUnless { expanded },
            summaryColor = summaryColor,
            trailingIcon = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            onClick = onToggle,
            modifier = Modifier.semantics { stateDescription = expandedDescription }
        )
        if (expanded) {
            Column(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, bottom = 12.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    summary: String?,
    trailingIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summaryColor: Color = ModalSecondaryText
) {
    Row(
        modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = ModalText, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = ModalText, fontFamily = ModalHeadingFont, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (summary != null) {
                Text(summary, color = summaryColor, fontSize = 13.sp, maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
        }
        Icon(trailingIcon, contentDescription = null, tint = ModalSecondaryText, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingsWidgetPreview(cornerRadiusDp: Int, flashEnabled: Boolean) {
    var lastUpdate by remember { mutableStateOf(System.currentTimeMillis()) }
    val label = stringResource(R.string.widget_preview)
    val sample = remember(label) {
        WidgetConfig(id = "settings_preview", type = "light", x = 0, y = 0, w = 1, h = 1, label = label)
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.widget_preview_description), color = ModalSecondaryText, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().background(ModalSurfaceVariant, RoundedCornerShape(12.dp)).padding(12.dp),
            contentAlignment = Alignment.Center) {
            WidgetCard(
                config = sample,
                entry = WidgetStateEntry(WidgetLiveState.Light(isOn = true), lastUpdate),
                modifier = Modifier.widthIn(max = 220.dp).fillMaxWidth().height(160.dp),
                globalFlashEnabled = flashEnabled,
                cornerRadiusDp = cornerRadiusDp
            )
        }
        OutlinedButton(
            enabled = flashEnabled,
            onClick = { lastUpdate = System.currentTimeMillis().coerceAtLeast(lastUpdate + 1) }
        ) {
            Text(stringResource(R.string.preview_flash))
        }
        if (!flashEnabled) {
            Text(stringResource(R.string.preview_flash_disabled), color = ModalSecondaryText, fontSize = 12.sp)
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
        Text(text = label, color = ModalSecondaryText, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange((radius - 2).coerceAtLeast(0)) }) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.decrease_accessibility), tint = ModalText, modifier = Modifier.size(16.dp))
            }
            Text(text = "$radius dp", color = ModalText, fontSize = 14.sp)
            IconButton(onClick = { onChange((radius + 2).coerceAtMost(32)) }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.increase_accessibility), tint = ModalText, modifier = Modifier.size(16.dp))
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
    keyboardType: KeyboardType = KeyboardType.Text,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(text = label, color = ModalSecondaryText, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = ModalText, fontFamily = ModalBodyFont, fontSize = 14.sp),
            cursorBrush = SolidColor(ModalAccent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ModalSurfaceVariant)
                .padding(10.dp),
            decorationBox = { innerTextField ->
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(text = placeholder, color = ModalSecondaryText, fontSize = 14.sp)
                }
                innerTextField()
            }
        )
        error?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, color = AccentRed, fontSize = 12.sp)
        }
    }
}
