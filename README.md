# Video Plucker Bloody Mobile

Android-first Video Plucker client written in [Blood](https://blood-lang.org) and rendered with [Blood Native](https://github.com/erkamyaman/blood-native) on Expo SDK 58. It uses a local Expo module (`modules/pluck-engine/`) that wraps the upstream `youtubedl-android` engine for real yt-dlp downloads on Android.

CI runs `blood check`, `npm test`, `expo install --check`, `expo prebuild` and a Gradle debug build on every PR.

## Status

Early alpha. Android only. iOS is out of scope because yt-dlp extraction/execution is not supported on iOS.

## Stack

- Blood + Blood Native (native iOS/Android views, no React UI layer in app code)
- Expo SDK 58 / React Native host
- Local engine module: `modules/pluck-engine/` (Kotlin Expo Module + foreground `DownloadService`)
- Upstream engine: `youtubedl-android` 0.18.1 (GPL-3.0), bundled as AARs and called via `v.call` / `v.listen` on `requireOptionalNativeModule("PluckEngine")`

## Quick start

```sh
npm ci
npm test
npx blood check
npx blood-native doctor
npx expo start --android
```

CI is the only build authority for Android artifacts. Do not run local Gradle builds as the verification path.

## License

- App code: MIT (see `LICENSE`).
- Download engine: upstream `youtubedl-android` is GPL-3.0 (see `modules/pluck-engine/LICENSE`).
