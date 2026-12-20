package com.domoboard.app.ui.dashboard

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import com.domoboard.app.model.AppSettings
import com.domoboard.app.power.NightModeSchedule
import kotlinx.coroutines.delay

/**
 * Adjusts the window brightness according to the configured schedule (night
 * mode). Requires no permission — screenBrightness on window
 * attributes only applies to this activity, not the whole
 * system, so always reliable unlike actual shutdown
 * (see ScreenPowerController for this more fragile part).
 *
 * Checks on each minute boundary and immediately after settings change.
 */
@Composable
fun NightModeEffect(settings: AppSettings) {
    // LocalContext is a localized configuration context, not necessarily an Activity.
    val activity = LocalView.current.context.findActivity() ?: return

    LaunchedEffect(
        activity, settings.nightModeEnabled,
        settings.nightStartHour, settings.nightStartMinute,
        settings.nightEndHour, settings.nightEndMinute, settings.nightBrightness
    ) {
        while (true) {
            val isNight = NightModeSchedule.isNightNow(settings)
            val targetBrightness = if (isNight) {
                settings.nightBrightness.coerceIn(0.01f, 1f)
            } else {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }

            val window = activity.window
            val params = window.attributes
            if (params.screenBrightness != targetBrightness) {
                params.screenBrightness = targetBrightness
                window.attributes = params
            }

            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
