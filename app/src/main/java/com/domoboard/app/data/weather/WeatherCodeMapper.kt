package com.domoboard.app.data.weather

import com.domoboard.app.R

/**
 * Open-Meteo returns a "weather_code" following the WMO (World
 * Meteorological Organization) table, standard but not really readable
 * as is. This function translates the most common values in
 * France; unlisted codes fall back to a generic label
 * rather than crashing or displaying a raw number.
 */
object WeatherCodeMapper {

    fun resourceId(code: Int?): Int = when (code) {
        0 -> R.string.clear_sky
        1 -> R.string.mostly_clear
        2 -> R.string.partly_cloudy
        3 -> R.string.overcast
        45, 48 -> R.string.fog
        51, 53, 55 -> R.string.drizzle
        56, 57 -> R.string.freezing_drizzle
        61, 63, 65 -> R.string.rain_condition
        66, 67 -> R.string.freezing_rain
        71, 73, 75 -> R.string.snow
        77 -> R.string.snow_grains
        80, 81, 82 -> R.string.showers
        85, 86 -> R.string.snow_showers
        95 -> R.string.thunderstorm
        96, 99 -> R.string.thunderstorm_hail
        else -> R.string.unknown_weather
    }

    fun label(code: Int?): String = when (code) {
        0 -> "Ciel degage"
        1 -> "Peu nuageux"
        2 -> "Partiellement nuageux"
        3 -> "Couvert"
        45, 48 -> "Brouillard"
        51, 53, 55 -> "Bruine"
        56, 57 -> "Bruine verglacante"
        61, 63, 65 -> "Pluie"
        66, 67 -> "Pluie verglacante"
        71, 73, 75 -> "Neige"
        77 -> "Grains de neige"
        80, 81, 82 -> "Averses"
        85, 86 -> "Averses de neige"
        95 -> "Orage"
        96, 99 -> "Orage avec grele"
        else -> "Conditions inconnues"
    }
}
