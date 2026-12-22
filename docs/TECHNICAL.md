# DomoBoard technical documentation

[Back to the project overview](../README.md) ·
[User guide](USER_GUIDE.md)

## Project and build

- Android application: Kotlin, Jetpack Compose, Material 3.
- `minSdk = 24`, `compileSdk = 34`, Java/Kotlin target 17.
- Gradle wrapper 8.7; open the repository root in Android Studio.
- Build a debug APK with `./gradlew assembleDebug`.

Run `./gradlew :app:testDebugUnitTest` for the local unit tests.
`NightModeScheduleTest` covers minute boundaries, overnight and empty ranges,
alarm dates, and JSON compatibility with older configurations.

## Architecture

- `model/DashboardConfig.kt`: serializable app settings, pages, grids, widgets
  and widget sources.
- `data/ConfigRepository.kt`: persisted configuration and shared config flow.
- `engine/GridEngine.kt`: placement, collision checking and free-slot search.
- `ui/dashboard/DashboardScreen.kt`: paged dashboard and edit interactions.
- `ui/dashboard/WidgetCard.kt`: widget rendering.
- `ui/dashboard/DashboardViewModel.kt`: device, weather and camera state
  orchestration.
- `data/domoticz/`: Domoticz API client, WebSocket client, repository and
  device-type mapping.
- `data/weather/`: Open-Meteo and Météo-France clients and mappers.
- `server/ConfigHttpServer.kt`: embedded browser-based configuration editor.

`DomoBoardApp` creates the shared configuration repository, starts the
configuration server and schedules any enabled screen-power alarms.

## Localization

The persisted `settings.language` value defaults to `en`; the UI currently
offers `en` and `fr`. Android string resources live in `res/values` and
`res/values-fr`, and `MainActivity` provides a locale-configured context to
Compose. Add future languages as resource directories and language choices.
Date and time formatting remains unchanged and is not driven by this setting.

## Dashboard configuration

The root JSON object has `settings` and a list of `pages`. Each page has an id,
name, grid and widgets. A widget has an id, type, grid rectangle (`x`, `y`,
`w`, `h`), optional label, appearance overrides and a type-specific `source`.
The example is in
[`app/src/main/assets/dashboard_config.json`](../app/src/main/assets/dashboard_config.json).

Widget sources commonly use:

- Domoticz: `provider: "domoticz"` and `deviceId: "idx:<number>"`.
- Weather: `provider: "open-meteo"` with `latitude`, `longitude`, and
  optionally a Météo-France `department`.
- Camera: `provider: "camera"` with `url` for a JPEG snapshot and/or `rtspUrl`
  for video.
- Sensor display options: `sensorMode`, sparkline and gradient options.
- Camera options: `refreshSeconds`, `imageScale`, per-camera player choice,
  `triggerId` and `autoCloseSeconds`.

Most fields have defaults so older configurations can omit newly introduced
options. **Migration note:** the old pre-multipage root format with top-level
`grid` and `widgets` is not migrated automatically. The parser ignores unknown
keys, so an old file may load as a default page and the old widgets will not be
preserved. Back up the configuration before manually changing its format.

`WidgetConfig.widgetType` is derived from its serialized `type`. Domoticz
device types are inferred from `Type`, `SubType` and `SwitchType` by
`DomoticzTypeMapper`; the add-widget list also presents these values for
measurement-specific descriptions.

## Domoticz integration

`DomoticzClient` communicates with `/json.htm` for initial device reads and
commands. Reads use `type=command&param=getdevices`; the older
`type=devices` endpoint was removed in Domoticz 2025.1. The client supports
optional HTTP Basic authentication.

### Live device updates

Device changes (except scenes) use a Domoticz WebSocket connection at
`ws(s)://<host>:<port>/json` with the `domoticz` subprotocol. The client sends
Basic auth during the handshake when configured, uses OkHttp ping frames every
30 seconds and reconnects with exponential backoff (1 to 30 seconds).

`DomoticzRepository` seeds widget state with a bulk REST fetch because the
WebSocket sends changes rather than an initial snapshot. It maps subsequent
pushes through the same device-state mapping helpers. Scenes/groups are still
refreshed with a 5-second REST poll.

`DashboardViewModel` starts and restarts the initial fetch, scene poll and
WebSocket stream when Domoticz settings or widget lists change. It refreshes
device state after reconnect and merges updates with a 2-second clock-skew
margin to avoid replacing newer state with an older snapshot. A connection
badge appears after an 8-second grace period when the WebSocket is offline;
it does not report scene-poll failures.

**Protocol limitation:** Domoticz does not publish a stable schema for
WebSocket payloads. Parsing is best-effort and based on the official web
client and Dashticz. Unknown JSON keys are ignored; inspect debug Logcat output
on the target Domoticz version when diagnosing payload incompatibility.

## Weather and camera

- Open-Meteo current weather and 7-day forecasts require no API key and are
  polled every five minutes.
- Météo-France vigilance uses its current text bulletins, a configured API key
  and the widget's department code.
- Camera snapshots are refreshed by the UI image loader. `CameraRepository`
  emits periodic live-state timestamps; it does not poll the camera.
- RTSP playback supports libVLC (default) and the experimental native client.
  The RTSP player is released when the full-screen modal closes. A snapshot can
  be used as its poster image.

## Other dashboard behavior

- Grid coordinates are free-form with gaps allowed. Additions use the first
  free slot; widgets cannot overlap and the grid does not automatically
  rearrange other widgets.
- Pages are swipeable. Live state collection covers widgets on all pages.
- Domoticz controls include lights/dimmers/color lights, shutters, locks,
  thermostats, selectors and scenes/groups. Binary sensors are read-only.
- Optional 24-hour sparklines use Domoticz graph data for supported sensor and
  thermostat widgets. Temperature gradients have configurable thresholds.
- Update-flash animation can be enabled globally and overridden per widget.
- The app sets `FLAG_KEEP_SCREEN_ON` for wall-display operation.

## Night mode and screen power

`NightModeSchedule` is a pure Kotlin helper with minute precision and supports
schedules that cross midnight. Settings use `nightStartHour` /
`nightStartMinute` and `nightEndHour` / `nightEndMinute`; minutes default to
zero for compatibility with existing configurations. The start is inclusive,
the end is exclusive, and equal start/end times produce an empty interval.

`NightModeEffect` applies the configured brightness to the current activity
window immediately after settings change and at each minute boundary; it does
not need device-admin privileges. Screen off/on alarms use the same hour and
minute values; an empty interval cancels both alarms.

Actual screen shutdown uses `AlarmManager` plus
`DevicePolicyManager.lockNow()`, so it is best-effort and requires explicit
Device Admin approval. Exact alarms may require user approval on Android 12+.
Alarms are scheduled on app start, settings save and device boot. Receivers
reschedule the next occurrence after each trigger. Manufacturer background
restrictions or a configured lock screen may prevent the expected shutdown or
wake behavior.

## Embedded configuration editor

The Ktor CIO server listens on port `8090` and exposes `GET /`, `GET /config`
and `POST /config`. The URL shown in app settings includes a token; the browser
editor and app share the same `ConfigRepository`.

The editor uses token authentication. The token is part of the URL and should
be treated as a credential. The server is intended for a trusted local
network; it is not an HTTPS service by default.

## CI and release

The GitHub Actions workflow is
[`build-apk.yml`](../.github/workflows/build-apk.yml). Manual workflow dispatch
builds signed release APK artifacts; pushing a version tag publishes them to
GitHub Releases. The workflow builds with Java 17 and Gradle 8.7 and publishes
three files: `DomoBoard-armeabi-v7a.apk`, `DomoBoard-arm64-v8a.apk`, and
`DomoBoard-universal.apk`. The universal APK includes both ARM and both x86
architectures. Debug builds are available locally for development.

Use `./gradlew :app:assembleRelease -PreleaseAbiSplits=true` to reproduce the
ABI splits locally. Gradle also emits individual x86 and x86_64 APKs with
this option; GitHub distributes those architectures via the universal APK.

Release signing uses repository Actions secrets: `ANDROID_KEYSTORE_BASE64`,
`ANDROID_KEY_ALIAS`, `ANDROID_KEYSTORE_PASSWORD` and `ANDROID_KEY_PASSWORD`.
Use the same signing key for future updates to an installed release. Do not
commit keystores or signing passwords. Local release builds remain unsigned
unless the local signing environment variables are configured.
