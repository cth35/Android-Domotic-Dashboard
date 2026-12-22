package com.domoboard.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.ui.Alignment
import com.domoboard.app.ui.theme.AccentGreen
import com.domoboard.app.ui.theme.SurfaceVariantDark
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.domoboard.app.R
import com.domoboard.app.model.DashboardButtonColors
import com.domoboard.app.model.DashboardFont
import com.domoboard.app.model.DashboardTextAppearance
import com.domoboard.app.model.DashboardTheme
import com.domoboard.app.ui.theme.BackgroundDark
import com.domoboard.app.ui.theme.SurfaceDark
import com.domoboard.app.ui.theme.TextPrimary
import com.domoboard.app.ui.theme.TextSecondary

internal val LocalDashboardTheme = staticCompositionLocalOf { DashboardTheme() }
private val hexColor = Regex("#[0-9a-fA-F]{6}")

internal fun String.asThemeColor(default: Color): Color =
    if (hexColor.matches(this)) Color(android.graphics.Color.parseColor(this)) else default

internal fun DashboardFont.family(): FontFamily? = when (this) {
    DashboardFont.SYSTEM -> null
    DashboardFont.SANS_SERIF, DashboardFont.ROBOTO -> FontFamily.SansSerif
    DashboardFont.SERIF -> FontFamily.Serif
    DashboardFont.MONOSPACE -> FontFamily.Monospace
}

@Composable
internal fun dashboardThemePresets(): List<Pair<String, DashboardTheme>> {
    val defaultTheme = stringResource(R.string.theme_original)
    val light = stringResource(R.string.theme_light)
    val contrast = stringResource(R.string.theme_high_contrast)
    val midnight = stringResource(R.string.theme_midnight_roboto)
    val graphite = stringResource(R.string.theme_graphite_cyan)
    val neon = stringResource(R.string.theme_black_neon)
    return listOf(
        midnight to DashboardTheme(
            primary = DashboardTextAppearance("#F8F9FB", DashboardFont.ROBOTO),
            headings = DashboardTextAppearance("#F2F4F7", DashboardFont.ROBOTO),
            secondary = DashboardTextAppearance("#B9C1CD", DashboardFont.ROBOTO),
            background = "#0B1119",
            cards = "#141F29",
            cardBorder = "#526674",
            chartColor = "#79F5D4",
            buttons = DashboardButtonColors(
                activeBackground = "#47B989",
                inactiveBackground = "#283640",
                activeIcon = "#FFFFFF",
                inactiveIcon = "#B9C1CD",
                followRgbColor = false
            )
        ),
        graphite to DashboardTheme(
            primary = DashboardTextAppearance("#F5F5F6", DashboardFont.ROBOTO),
            headings = DashboardTextAppearance("#F0F0F1", DashboardFont.ROBOTO),
            secondary = DashboardTextAppearance("#C7C7CA", DashboardFont.ROBOTO),
            background = "#101012",
            cards = "#292A2D",
            cardBorder = "#505156",
            chartColor = "#80DBF6",
            buttons = DashboardButtonColors(
                activeBackground = "#80DBF6",
                inactiveBackground = "#494A4D",
                activeIcon = "#10191D",
                inactiveIcon = "#F5F5F6"
            ),
            widgetAccent = "#80DBF6"
        ),
        neon to DashboardTheme(
            primary = DashboardTextAppearance("#E4E8EB", DashboardFont.ROBOTO),
            headings = DashboardTextAppearance("#ECEFF2", DashboardFont.ROBOTO),
            secondary = DashboardTextAppearance("#AEB9C1", DashboardFont.ROBOTO),
            background = "#030405",
            cards = "#070C10",
            cardBorder = "#153647",
            chartColor = "#39E5FF",
            buttons = DashboardButtonColors(
                activeBackground = "#071218",
                inactiveBackground = "#101518",
                activeIcon = "#39E5FF",
                inactiveIcon = "#BCC5CA",
                outlined = true
            ),
            widgetAccent = "#39D8F7"
        ),
        defaultTheme to DashboardTheme(),
        light to DashboardTheme(
            primary = DashboardTextAppearance("#142235", DashboardFont.ROBOTO),
            headings = DashboardTextAppearance("#142440", DashboardFont.ROBOTO),
            secondary = DashboardTextAppearance("#4B5D72", DashboardFont.ROBOTO),
            background = "#E4EDF4",
            cards = "#FFFFFF",
            cardBorder = "#B5CDDF",
            chartColor = "#00896B",
            buttons = DashboardButtonColors(
                activeBackground = "#00866A",
                inactiveBackground = "#D3E2EC",
                activeIcon = "#FFFFFF",
                inactiveIcon = "#334556"
            )
        ),
        contrast to DashboardTheme(
            DashboardTextAppearance("#FFFFFF", DashboardFont.MONOSPACE),
            DashboardTextAppearance("#FFFF66"),
            DashboardTextAppearance("#E6E6E6"),
            "#000000", "#171717"
        )
    )
}

@Composable
internal fun AppearanceDialog(
    active: DashboardTheme,
    saved: Map<String, DashboardTheme>,
    defaultUpdateFlashEnabled: Boolean,
    onSave: (String, DashboardTheme) -> Unit,
    onDelete: (String) -> Unit,
    onApply: (DashboardTheme) -> Unit,
    onDismiss: () -> Unit
) = DashboardModalTheme {
    var draft by remember(active) { mutableStateOf(active) }
    var name by remember { mutableStateOf("") }
    var themeToDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var textTab by rememberSaveable { mutableIntStateOf(0) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    val buttons = draft.buttons
    val updateFlashEnabled = draft.updateFlashEnabled ?: defaultUpdateFlashEnabled
    val valid = listOf(
        draft.primary.color, draft.headings.color, draft.secondary.color, draft.background, draft.cards,
        buttons.activeBackground, buttons.inactiveBackground, buttons.activeIcon, buttons.inactiveIcon
    )
        .all { it.isEmpty() || hexColor.matches(it) }
    val presets = dashboardThemePresets()
    AlertDialog(
        containerColor = ModalSurface,
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.appearance), modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close))
                }
            }
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val selectedPreset = presets.firstOrNull { it.second == draft }
                ThemeMenu(
                    label = stringResource(R.string.theme_presets),
                    value = selectedPreset?.first ?: stringResource(R.string.theme_custom),
                    options = presets
                ) { draft = it }
                val previewShape = RoundedCornerShape(10.dp)
                Row(
                    Modifier.fillMaxWidth()
                        .background(draft.background.asThemeColor(BackgroundDark), previewShape)
                        .padding(3.dp)
                        .background(draft.cards.asThemeColor(SurfaceDark), previewShape)
                        .border(1.dp, draft.cardBorder.asThemeColor(MaterialTheme.colorScheme.outlineVariant), previewShape)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.theme_preview_date),
                            color = draft.headings.color.asThemeColor(TextPrimary),
                            fontFamily = draft.headings.font.family()
                        )
                        Text(
                            stringResource(R.string.theme_preview_values),
                            fontSize = 28.sp,
                            color = draft.primary.color.asThemeColor(TextPrimary),
                            fontFamily = draft.primary.font.family()
                        )
                        Text(
                            stringResource(R.string.theme_preview_humidity),
                            color = draft.secondary.color.asThemeColor(TextSecondary),
                            fontFamily = draft.secondary.font.family()
                        )
                    }
                    Icon(
                        Icons.Filled.WbCloudy, contentDescription = null,
                        tint = draft.widgetAccent.asThemeColor(
                            draft.chartColor.asThemeColor(draft.primary.color.asThemeColor(TextPrimary))
                        ),
                        modifier = Modifier.size(36.dp)
                    )
                }
                ThemeTextTabs(textTab) { textTab = it }
                val appearance = when (textTab) {
                    0 -> draft.primary
                    1 -> draft.headings
                    else -> draft.secondary
                }
                TextAppearanceFields(appearance) {
                    draft = when (textTab) {
                        0 -> draft.copy(primary = it)
                        1 -> draft.copy(headings = it)
                        else -> draft.copy(secondary = it)
                    }
                }
                TextButton(onClick = {
                    draft = DashboardTheme()
                }) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.theme_reset))
                }
                TextButton(onClick = { showMore = !showMore }) {
                    Text(stringResource(if (showMore) R.string.theme_hide_options else R.string.theme_more_options))
                }
                if (showMore) {
                    ColorField(stringResource(R.string.theme_dashboard_background), draft.background) {
                        draft = draft.copy(background = it)
                    }
                    ColorField(stringResource(R.string.theme_card_background), draft.cards) {
                        draft = draft.copy(cards = it)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(stringResource(R.string.neon_flash_effect))
                            Text(
                                stringResource(R.string.neon_flash_description),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = updateFlashEnabled,
                            onCheckedChange = { draft = draft.copy(updateFlashEnabled = it) }
                        )
                    }
                    Text(stringResource(R.string.theme_widget_buttons))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ButtonColorPreview(
                            stringResource(R.string.active),
                            buttons.activeBackground.asThemeColor(AccentGreen.copy(alpha = 0.3f)),
                            buttons.activeIcon.asThemeColor(AccentGreen)
                        )
                        ButtonColorPreview(
                            stringResource(R.string.inactive),
                            buttons.inactiveBackground.asThemeColor(SurfaceVariantDark),
                            buttons.inactiveIcon.asThemeColor(TextSecondary)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.theme_follow_rgb),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = buttons.followRgbColor,
                            onCheckedChange = { draft = draft.copy(buttons = buttons.copy(followRgbColor = it)) }
                        )
                    }
                    ColorField(stringResource(R.string.theme_active_background), buttons.activeBackground) {
                        draft = draft.copy(buttons = buttons.copy(activeBackground = it))
                    }
                    ColorField(stringResource(R.string.theme_active_icon), buttons.activeIcon) {
                        draft = draft.copy(buttons = buttons.copy(activeIcon = it))
                    }
                    ColorField(stringResource(R.string.theme_inactive_background), buttons.inactiveBackground) {
                        draft = draft.copy(buttons = buttons.copy(inactiveBackground = it))
                    }
                    ColorField(stringResource(R.string.theme_inactive_icon), buttons.inactiveIcon) {
                        draft = draft.copy(buttons = buttons.copy(inactiveIcon = it))
                    }
                    if (saved.isNotEmpty()) {
                        ThemeMenu(
                            label = stringResource(R.string.theme_saved),
                            options = saved.toList(),
                            onDelete = { themeToDelete = it }
                        ) { draft = it }
                    }
                    OutlinedTextField(
                        value = name, onValueChange = { name = it }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.theme_name)) }
                    )
                    TextButton(
                        enabled = valid && name.isNotBlank() && name.trim() !in saved,
                        onClick = {
                            onSave(name.trim(), draft.copy(updateFlashEnabled = updateFlashEnabled))
                            name = ""
                        }
                    ) { Text(stringResource(R.string.theme_save_as)) }
                    if (name.trim() in saved) {
                        Text(stringResource(R.string.theme_name_in_use))
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = valid, onClick = { onApply(draft) }) {
                Text(stringResource(R.string.theme_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )

    themeToDelete?.takeIf { it in saved }?.let { themeName ->
        AlertDialog(
            onDismissRequest = { themeToDelete = null },
            containerColor = ModalSurface,
            title = { Text(stringResource(R.string.theme_delete_title)) },
            text = { Text(stringResource(R.string.theme_delete_message, themeName)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(themeName)
                    themeToDelete = null
                }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { themeToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun ThemeTextTabs(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val labels = listOf(
        stringResource(R.string.theme_values_tab),
        stringResource(R.string.theme_titles_tab),
        stringResource(R.string.theme_info_tab)
    )
    val shape = CircleShape
    Row(Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, shape).selectableGroup()) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                Modifier.weight(1f)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
                    .selectable(selected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun TextAppearanceFields(appearance: DashboardTextAppearance, onChange: (DashboardTextAppearance) -> Unit) {
    ColorField(stringResource(R.string.theme_color), appearance.color) { onChange(appearance.copy(color = it)) }
    val fonts = listOf(
        stringResource(R.string.theme_font_system) to DashboardFont.SYSTEM,
        stringResource(R.string.theme_font_roboto) to DashboardFont.ROBOTO,
        stringResource(R.string.theme_font_sans_serif) to DashboardFont.SANS_SERIF,
        stringResource(R.string.theme_font_serif) to DashboardFont.SERIF,
        stringResource(R.string.theme_font_monospace) to DashboardFont.MONOSPACE
    )
    ThemeMenu(
        label = stringResource(R.string.theme_font_label),
        value = fonts.first { it.second == appearance.font }.first,
        options = fonts
    ) { onChange(appearance.copy(font = it)) }
}

@Composable
private fun ButtonColorPreview(label: String, background: Color, icon: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(44.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PowerSettingsNew, contentDescription = null, tint = icon)
        }
        Text(label)
    }
}

@Composable
private fun ColorField(label: String, value: String, onChange: (String) -> Unit) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val swatch = value.asThemeColor(Color.Transparent)
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.trim()) }, singleLine = true,
        label = { Text(label) }, placeholder = { Text(stringResource(R.string.theme_hex_placeholder)) },
        isError = value.isNotEmpty() && !hexColor.matches(value),
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Box(contentAlignment = Alignment.Center) {
                    Box(Modifier.size(32.dp).background(swatch, CircleShape))
                    Icon(
                        Icons.Filled.Palette,
                        contentDescription = stringResource(R.string.theme_pick_color, label),
                        tint = if (swatch == Color.Transparent) {
                            MaterialTheme.colorScheme.onSurface
                        } else if (swatch.luminance() > 0.4f) Color.Black else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
    if (showPicker) {
        ThemeColorPicker(
            label = label,
            initialColor = value.asThemeColor(MaterialTheme.colorScheme.primary),
            onConfirm = { chosen ->
                onChange(chosen)
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun ThemeColorPicker(
    label: String,
    initialColor: Color,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor.toArgb(), it) }
    }
    var hue by rememberSaveable { mutableStateOf(initialHsv[0]) }
    var saturation by rememberSaveable { mutableStateOf(initialHsv[1]) }
    var brightness by rememberSaveable { mutableStateOf(initialHsv[2]) }
    val color = Color.hsv(hue, saturation, brightness)
    val hex = String.format(java.util.Locale.ROOT, "#%06X", color.toArgb() and 0xFFFFFF)

    AlertDialog(
        containerColor = ModalSurface,
        onDismissRequest = onDismiss,
        title = { Text(label) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.fillMaxWidth().height(52.dp).background(color, MaterialTheme.shapes.small),
                    contentAlignment = Alignment.Center
                ) {
                    Text(hex, color = if (color.luminance() > 0.4f) Color.Black else Color.White)
                }
                ThemeColorSlider(
                    stringResource(R.string.theme_color_hue), hue, 0f..360f,
                    listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { Color.hsv(it, 1f, 1f) }
                ) { hue = it }
                ThemeColorSlider(
                    stringResource(R.string.theme_color_saturation), saturation, 0f..1f,
                    listOf(Color.hsv(hue, 0f, brightness), Color.hsv(hue, 1f, brightness))
                ) { saturation = it }
                ThemeColorSlider(
                    stringResource(R.string.brightness), brightness, 0f..1f,
                    listOf(Color.Black, Color.hsv(hue, saturation, 1f))
                ) { brightness = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(hex) }) { Text(stringResource(R.string.theme_apply)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun ThemeColorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    colors: List<Color>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label)
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.horizontalGradient(colors), CircleShape))
        Slider(
            value = value, onValueChange = onChange, valueRange = range,
            modifier = Modifier.semantics { contentDescription = label }
        )
    }
}

@Composable
private fun <T> ThemeMenu(
    label: String,
    value: String? = null,
    options: List<Pair<String, T>>,
    onDelete: ((String) -> Unit)? = null,
    onSelect: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(label, modifier = Modifier.weight(1f))
            if (value != null) Text(value)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (name, value) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                    trailingIcon = onDelete?.let { delete ->
                        {
                            IconButton(onClick = {
                                expanded = false
                                delete(name)
                            }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.theme_delete_item, name),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
