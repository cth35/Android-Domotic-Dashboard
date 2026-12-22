<h1><img src="app/src/main/res/mipmap-nodpi/ic_launcher.png" alt="" width="40" valign="middle"> DomoBoard</h1>

An Android wall dashboard for Domoticz, built with Kotlin and Jetpack Compose.
It combines a configurable widget grid, live device updates, weather and
camera views, and optional night-time screen dimming.

![DomoBoard dashboard running on an Android device](docs/images/theme-midnight-roboto.png)

## Documentation

- [User guide](docs/USER_GUIDE.md): installation, Domoticz setup, widgets,
  cameras, weather, [theme screenshots](docs/USER_GUIDE.md#dashboard-themes)
  and night mode.
- [Technical documentation](docs/TECHNICAL.md): architecture, configuration
  format, integrations, build and release pipeline.

## Quick start

1. Install a release APK using the table below, or open this repository in Android Studio.
2. In the app settings, enter the Domoticz host and port (default `8080`),
   then save.
3. Enter edit mode to add Domoticz devices, a custom IP camera, or arrange the
   dashboard. See the [user guide](docs/USER_GUIDE.md) for details.

| APK | Choose this for |
| --- | --- |
| `DomoBoard-armeabi-v7a.apk` | 32-bit ARM devices, including the Samsung Galaxy Tab A 10.5 (SM-T590) on its stock firmware |
| `DomoBoard-arm64-v8a.apk` | Android devices whose OS supports 64-bit ARM apps |
| `DomoBoard-universal.apk` | x86 or x86_64 devices, or when the device architecture is unknown |

The app requires Android 7.0 (API 24) or later. Gradle wrapper: 8.7.

## Main features

- Resizable, multi-page dashboard with configurable widgets.
- Domoticz control and real-time device updates.
- Open-Meteo weather and forecast, optional Météo-France vigilance.
- Custom IP camera snapshots and optional RTSP playback.
- Optional scheduled night dimming or screen shutdown.

## Development

Open the repository root in Android Studio. Build a debug APK with:

```shell
./gradlew assembleDebug
```

See the [technical documentation](docs/TECHNICAL.md) for architecture,
configuration details and release setup.
