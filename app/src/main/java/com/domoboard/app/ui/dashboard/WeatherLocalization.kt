package com.domoboard.app.ui.dashboard

import android.content.Context
import com.domoboard.app.R

// Open-Meteo reports the bearing the wind comes from. The arrow shows where it goes.
internal fun windArrowRotation(direction: Double): Float = ((direction + 180.0) % 360.0).toFloat()

internal fun localizedVigilanceColor(context: Context, level: Int?): String =
    context.getString(
        when (level) {
            1 -> R.string.vigilance_green
            2 -> R.string.vigilance_yellow
            3 -> R.string.vigilance_orange
            4 -> R.string.vigilance_red
            else -> R.string.vigilance_unknown
        }
    )

internal fun localizedVigilancePhenomenon(context: Context, name: String): String {
    val resource = when (name) {
        "Vent violent" -> R.string.phenomenon_high_wind
        "Pluie-Inondation" -> R.string.phenomenon_rain_flood
        "Orages" -> R.string.phenomenon_thunderstorms
        "Inondation" -> R.string.phenomenon_flood
        "Neige-Verglas" -> R.string.phenomenon_snow_ice
        "Canicule" -> R.string.phenomenon_heatwave
        "Grand Froid" -> R.string.phenomenon_extreme_cold
        "Avalanches" -> R.string.phenomenon_avalanches
        "Vagues-Submersion" -> R.string.phenomenon_coastal_flooding
        else -> R.string.phenomenon_weather_risk
    }
    return context.getString(resource)
}
