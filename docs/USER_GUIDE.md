# DomoBoard user guide

[Back to the project overview](../README.md)

## Install and connect to Domoticz

Install the APK on an Android 7.0 (API 24) or newer device. The dashboard
device and Domoticz server must be able to reach each other on the network.

The app starts in English. Open **Settings** and choose **Français** under
**App language** to switch the interface to French; the choice is saved with
the dashboard configuration. Date and time formats are unchanged.

1. Open Settings in DomoBoard.
2. Enter the Domoticz host name or IP address and port (usually `8080`).
3. If Domoticz requires authentication, enter the username and password.
4. Enable HTTPS only if your Domoticz server is configured for it, then save.

The app uses the configured connection for device discovery and controls.
Weather and custom IP camera widgets do not require a Domoticz camera device.

## Add and arrange widgets

Enter edit mode with the pencil control. Use **+** to open the widget list:

- Select a discovered Domoticz device or scene/group to add it to the current
  page.
- Select **IP camera** to add a custom camera; its settings open immediately.
- Select **Clock & date** to add the local clock.

Drag a widget to move it. Use its resize handle to change its size; widgets
cannot overlap. The delete control removes a widget, and its edit control opens
customization settings. Normal device actions are disabled while editing.

Use the page tabs to switch dashboards. In edit mode, long-press a tab to manage
that page. Page management and grid options are available from the dashboard
controls.

### Supported Domoticz widgets

- Lights, dimmers and color lights: tap to toggle; long-press dimmers for
  brightness and color controls.
- Shutters: open/stop/close controls, or a toggle if configured that way.
- Locks, thermostats, selectors, scenes/groups and sensors.
- Binary sensors are read-only.

The add list includes Domoticz's reported measurement type (for example
current, voltage, electric power or energy) where it can be identified.

## Configure a camera

Add **IP camera** from the widget list. In the camera settings, configure one
or both of:

- **Snapshot JPEG URL**: an HTTP(S) URL returning a JPEG image. The snapshot
  refreshes at the configured interval.
- **RTSP stream URL**: a stream URL such as
  `rtsp://192.168.1.50:554/stream1`. When configured, tapping the camera opens
  the full-screen player.

Choose whether the snapshot is cropped or fitted, set its refresh interval, and
optionally choose the RTSP player. A custom camera can be added even if no
camera is exposed by Domoticz.

## Weather and forecast

Weather and forecast widgets use Open-Meteo and need latitude and longitude in
their widget configuration. The sample configuration is
[`app/src/main/assets/dashboard_config.json`](../app/src/main/assets/dashboard_config.json).
Weather cards open a details view when tapped. Weather and forecast widgets
aren't currently listed in the **+** device picker; add or configure them in
the browser editor using the sample JSON as a reference.

Météo-France vigilance information is optional. It requires a department code
on the weather widget and an API key in the dashboard configuration. The
dashboard configuration can be edited in the browser; see below.

## Appearance and widget options

The widget edit dialog can change its label, background color and opacity.
Sensor widgets can display temperature, humidity or both. Sparkline history is
available for supported sensors and thermostats when enabled in the widget
configuration.

Global settings include the widget corner radius, update-flash animation and
RTSP player choice. Individual widgets can override some display options.

### Dashboard themes

Open **Settings → Appearance → Presets** to preview a theme, then choose
**Apply** to use it across the dashboard.

#### Original DomoBoard

![DomoBoard dashboard in its original theme](images/dashboard-screenshot.png)

#### Light

![DomoBoard in the Light theme, with white cards and emerald accents](images/theme-light.png)

#### Midnight · Roboto

![DomoBoard in the Midnight Roboto theme, with dark blue cards and mint accents](images/theme-midnight-roboto.png)

### Temperature graph colors and thresholds

Temperature sensors and thermostats can color their history graphs according
to temperature. This requires available Domoticz temperature history with at
least two points. For sensor widgets, enable the graph first with
`"showSparkline": true` in the widget's existing `source` configuration.

1. Enter edit mode and open the temperature widget's customization settings.
2. Under **Sparkline gradient (temperature)**, enable **Color gradient
   (blue → red)**.
3. Set **Min. threshold (°C)** and **Max. threshold (°C)**, keeping the maximum
   greater than the minimum.
4. Save the widget settings.

The threshold fields initially suggest **16 °C** and **28 °C** when no values
have been configured. Despite the switch's blue-to-red label, the full palette
starts at white and progresses through blue, green and orange to red:

| Position in the configured range | Color | Example with 16–28 °C |
| --- | --- | --- |
| Minimum and below | White | 16 °C and below |
| 25% | Blue | 19 °C |
| 50% | Green | 22 °C |
| 75% | Orange | 25 °C |
| Maximum and above | Red | 28 °C and above |

Colors blend gradually between these points. Each graph segment uses the
average temperature of its two endpoints. The thresholds control color only;
the graph's vertical scale still follows the recorded minimum and maximum.
Disabling the gradient restores the graph's standard single color.

For configuration through the browser editor, merge these fields into the
widget's existing `source` object:

```json
{
  "showSparkline": true,
  "sparklineGradient": true,
  "sparklineMinTemp": 16,
  "sparklineMaxTemp": 28
}
```

These settings apply per widget. If a threshold is omitted from the JSON, the
renderer uses the corresponding minimum or maximum of the available history.

## Night mode

In Settings, enable night mode and set its start/end times and target
brightness. Tap a time to select hours (00–23) and minutes (00–59) using the
two wheels, then confirm. Cancel leaves that time unchanged. Save the settings
to apply the schedule.

Dimming applies to the app window and does not require special permissions.
The schedule can cross midnight (for example, 22:30 to 07:15). The start is
included and the end is excluded; identical start and end times disable the
night interval. Older configurations without minutes keep their existing
whole-hour schedules.

In the JSON settings, minutes use `nightStartMinute` and `nightEndMinute`,
alongside `nightStartHour` and `nightEndHour`. Both minute fields default to
`0` when omitted. The same times control optional screen shutdown and wake-up.

Optional **real screen shutdown** is a separate advanced setting. It requires
explicit Android Device Admin approval and may also require exact-alarm access
on Android 12 or later. Device manufacturers may restrict background alarms;
turning the screen back on may show the device lock screen.

## Edit configuration in a browser

The Settings dialog displays the configuration-editor URL. Tap it to copy it,
then open it in a browser on the same local network as the Android device. The
embedded editor runs on port `8090` and uses a token in the URL.

Treat that URL as a password: anyone with it can edit the dashboard
configuration. Do not share it publicly. Changes made through the editor are
saved to the same configuration used by the app.

## Troubleshooting

- **Domoticz devices do not appear**: check the host, port, HTTPS setting,
  credentials and network connectivity. Refresh or reopen the add-widget list.
- **“Domoticz offline” appears**: the live WebSocket connection is down. Check
  that the server is reachable and that credentials are correct.
- **Camera image is blank**: verify that the snapshot URL is reachable from the
  Android device and returns a JPEG. Confirm the RTSP URL and credentials if
  video playback is used.
- **Screen does not turn off at night**: scheduled dimming works independently;
  real shutdown needs Device Admin approval and may require exact-alarm access.
- **Screen does not wake as expected**: check manufacturer battery
  restrictions and whether a lock-screen PIN or pattern is enabled.

For JSON fields and implementation details, see the
[technical documentation](TECHNICAL.md).
