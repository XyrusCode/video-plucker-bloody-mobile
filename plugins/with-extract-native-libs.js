const { withAndroidManifest } = require('expo/config-plugins')

// The engine loader stubs must exist as real files in nativeLibraryDir (SELinux only
// permits execve from there), and the bundled arm64-v8a payloads are read as plain zip
// files from that directory. Expo's default manifest sets extractNativeLibs=false,
// which keeps native libs inside the APK and leaves nativeLibraryDir empty.
module.exports = (config) =>
  withAndroidManifest(config, (mod) => {
    mod.modResults.manifest.$['android:extractNativeLibs'] = 'true'
    return mod
  })
