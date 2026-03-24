# Build

## Signed release APK

```bash
 RELEASE_STORE_PASSWORD=<password> RELEASE_KEY_PASSWORD=<password> ./gradlew :app:assembleRelease
```

Leading space keeps the command out of zsh history (`HIST_IGNORE_SPACE`).

Output: `app/build/outputs/apk/release/app-release.apk`
