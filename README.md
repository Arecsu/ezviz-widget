# EZVIZ Widget

Android home screen widget for toggling EZVIZ camera security features without opening the official app.

One widget per camera, three independent toggles:
- **Armed** — motion detection armed/disarmed
- **Sound** — alarm sound (intense mode)
- **Light** — light notification (flash on detection)

Tap any column to toggle. Tap the refresh icon to sync with the current cloud state.

## Features

- Optimistic UI — instant visual feedback, rolls back on failure
- Material 3 dynamic color theming
- Periodic background sync (every 15 min via WorkManager)
- On-device credential storage (Android Keystore-backed EncryptedSharedPreferences)
- Multi-language: English, Spanish
- Password manager autofill support

## How it works

The app calls the unofficial EZVIZ cloud REST API directly from your phone. No backend server needed.

1. Open the app → sign in with your EZVIZ account
2. Name your cameras and choose which to enable
3. Add widgets to your home screen → pick a camera

## Build

Requires Android SDK with Java 17.

```bash
# Generate a signing key (one-time)
keytool -genkey -v -keystore release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias ezviz

# Build signed APK
RELEASE_STORE_PASSWORD=<pw> RELEASE_KEY_PASSWORD=<pw> ./gradlew :app:assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk`

## Tech stack

- Kotlin, Jetpack Compose, Material 3
- Jetpack Glance (home screen widgets)
- OkHttp (API calls)
- WorkManager (background sync + toggle jobs)
- DataStore (camera config)
- EncryptedSharedPreferences (credentials)

## Credits

API reverse-engineering based on [pyezvizapi](https://github.com/RenierM26/pyezvizApi) by RenierM26.

## Disclaimer

This app uses an unofficial, reverse-engineered EZVIZ API. It is not affiliated with or endorsed by EZVIZ/Hikvision. Use at your own risk.
