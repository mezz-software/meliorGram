# meliorGram

An unofficial Telegram client for Android by Mezz Software, based on
[exteraGram](https://github.com/exteraSquad/exteraGram). The Android application ID is
`com.melior.gram`.

Thanks to the [exteraGram team and contributors](https://github.com/exteraSquad/exteraGram)
for the Android client, icon packs, and plugin engine that meliorGram builds on.

See the [changelog](CHANGELOG.md) for changes and the [roadmap](ROADMAP.md) for development plans.

## Interface and plugins

- **meliorGram Preferences** sits alongside exteraGram Preferences in Settings.
- The app supports themes, icon packs and alternate launcher icons.
- The Full build uses the existing exteraGram plugin engine and
  [Python SDK](plugins-pysdk/README.md).
- Classic mode is in development. Its reference is
  [Telegram Android 12.3.1](https://github.com/DrKLO/Telegram/commit/d7deedfa33ddfa51c72a5634d1f07ad2d7ad58a4),
  the published build before the February 2026 Android redesign.

## Editions

| Flavor | What is inside                                              | ABIs                                  |
|--------|-------------------------------------------------------------|---------------------------------------|
| `full` | Android client with the exteraGram plugin engine and Python runtime | `armeabi-v7a`, `arm64-v8a` |
| `lite` | Android client only | `armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64` |

The second flavor dimension selects an ABI. Use `arm64` for a 64-bit ARM device or
`afat` for a universal ARM build. `beta` is a universal ARM build with beta naming.

## Building

### Requirements

- Android Studio with support for Android Gradle Plugin 9.1, or just JDK 17 and the command line
- Android SDK 37, Build Tools 36.0.0 and NDK 29.0.14206865
- Python 3.11 for the `full` flavor, on `PATH` as `python3.11` or set as `python.build` in
  `local.properties`

### Steps

1. Clone the repository with its submodules:
   ```bash
   git clone --branch client --recursive --shallow-submodules https://github.com/mezz-software/meliorGram.git
   ```
   If you cloned without `--recursive`:
   ```bash
   git submodule update --init --recursive --depth=1
   ```
2. Create a file named `API_KEYS` in the repository root:
   ```
   APP_ID = 123456
   APP_HASH = "abcdef0123456789abcdef0123456789"
   MAPS_V2_API = your-google-maps-key

   SIGNING_KEY_PASSWORD = key-password
   SIGNING_KEY_ALIAS = key-alias
   SIGNING_KEY_STORE_PASSWORD = keystore-password
   ```
   Get your own `APP_ID` and `APP_HASH` at <https://core.telegram.org/api/obtaining_api_id> and a
   Maps key, if needed, in the [Google Cloud console](https://console.cloud.google.com/google/maps-apis/credentials).
   Do not ship builds with someone else's keys.
3. For release builds, [generate a signing key](https://developer.android.com/studio/publish/app-signing#generate-key)
   and save the keystore as `TMessagesProj/config/exteraGram.jks`. Debug builds use Gradle's debug key.
4. Build:
   ```bash
   ./gradlew :TMessagesProj:assembleFullArm64Debug
   ```
   For a first ARM64 build without the plugin runtime, use `:TMessagesProj:assembleLiteArm64Debug`.
   The APK appears in `TMessagesProj/build/outputs/apk/`. Other variants include
   `assembleLiteArm64Release`, `assembleFullAfatRelease` and `assembleFullBetaDebug`.

Firebase is optional. To enable Firebase services, place a `google-services.json` for
`com.melior.gram` in `TMessagesProj/`. This local file is ignored by Git.

A `full` build compiles the plugins SDK from `plugins-pysdk/` and downloads a prebuilt plugin
analyzer from GitHub; the analyzer is cached in `Tools/temp` for offline builds.

## Translations

Telegram's own strings come from the
[official translations](https://translations.telegram.org/en/android/). Strings that exist only in
exteraGram are translated on [Crowdin](https://crowdin.com/project/exteralocales).

## Thanks

- [Telegram for Android](https://github.com/DrKLO/Telegram)
- [Catogram](https://github.com/Catogram/Catogram)
- [Nekogram](https://gitlab.com/Nekogram/Nekogram)
- [OwlGram](https://github.com/OwlGramDev/OwlGram)

## License

[GNU General Public License v3.0 or later](LICENSE), with [additional terms](ADDITIONAL_TERMS.md)
about attribution and the use of the exteraGram name and logo.
