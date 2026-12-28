# Changelog

## [0.2.0]

### Changed
- Engine is vendored inside `modules/pluck-engine` (payload-path init + progress from
  video-plucker-android); the APK drops from ~410 MB to stubs + the arm64-v8a payload.
- First launch reports engine unpack progress as `progress` events with id `engine`;
  the Settings engine card shows a live prep meter.
- Transfer and prep meters animate with springs; splash and tab icons match Crimson & Ash.

### Fixed
- Splash-screen hang triage: engine prepare now surfaces failures as a visible notice
  instead of staying on the splash; payload layout no longer depends on the CDN.


## 0.1.0 - 2026-12-27

- Scaffolded an Android-first Blood Native app (Expo SDK 58, Blood Native 0.2.1) for Video Plucker Bloody.
- Added the local `modules/pluck-engine/` Expo module wrapping upstream `youtubedl-android` 0.18.1 (GPL-3.0) with a Kotlin bridge and foreground `DownloadService`.
- Implemented the Crimson & Ash UI in `src/` (Blood): link intake, quality picker, live transfer cards, and a files tab.
