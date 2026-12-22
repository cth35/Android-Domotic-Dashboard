package com.domoboard.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class DashboardFont { SYSTEM, SANS_SERIF, SERIF, MONOSPACE, ROBOTO }

@Serializable
data class DashboardTextAppearance(
    val color: String = "",
    val font: DashboardFont = DashboardFont.SYSTEM
)

@Serializable
data class DashboardTheme(
    val primary: DashboardTextAppearance = DashboardTextAppearance(),
    val headings: DashboardTextAppearance = DashboardTextAppearance(),
    val secondary: DashboardTextAppearance = DashboardTextAppearance(),
    val background: String = "",
    val cards: String = "",
    val cardBorder: String = "",
    val chartColor: String = "",
    val buttons: DashboardButtonColors = DashboardButtonColors(),
    val updateFlashEnabled: Boolean? = null,
    val widgetAccent: String = ""
)

@Serializable
data class DashboardButtonColors(
    val activeBackground: String = "",
    val inactiveBackground: String = "",
    val activeIcon: String = "",
    val inactiveIcon: String = "",
    val followRgbColor: Boolean = false,
    val outlined: Boolean = false
)
