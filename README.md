<div align="center">
  <img src="TMessagesProj/src/main/res/mipmap-xxxhdpi/melior_launcher.png" width="96" height="96" alt="meliorGram">
  <h1>meliorGram</h1>
  <p>An unofficial Telegram client for Android by Mezz Software.</p>
  <p><a href="#features">Features</a> · <a href="#building">Build from source</a> · <a href="CHANGELOG.md">Changelog</a> · <a href="ROADMAP.md">Roadmap</a></p>
</div>

## Features

Open **Settings → meliorGram Preferences** alongside exteraGram Preferences.

| Area | What you can customize |
| --- | --- |
| Interface | Classic and modern layouts, Material You, settings density, launcher icons and icon packs |
| Chats | Composer height, send animation, draft character counter, and folder labels |
| Motion | Direction and strength of scroll blur, fade time, and the height and duration of typing effects |
| Shortcuts | Saved Messages in Settings, its icon in the modern layout, and a dedicated account picker |
| Privacy | Tap-to-reveal phone number, username and numeric ID |
| Playground | Shake the screen, bounce Shvin, try visual glitches, and set the mascot as your profile photo |
| Plugins | exteraGram’s existing plugin engine and [Python SDK](plugins-pysdk/README.md) in the Full build |

The Android application ID is `com.melior.gram`. For the milestones and current platform status, see the [roadmap](ROADMAP.md).

## Profile badges

A .mbadge certificate contains a Telegram user ID, a role and an expiration date. The client
checks the signature against Mezz Software's public key and matches the displayed profile's
numeric ID before showing the badge. Importing the file leaves the Telegram account and its
permissions unchanged.

Each viewer imports the certificate on their own device in meliorGram Preferences. Importing it
does not broadcast the badge to Telegram users, other meliorGram users or your other devices.
The certificate can be copied and read. Sharing it reveals the assigned user ID, role and
expiry. A copied certificate still shows the badge only on its original profile. A different
ID, role or expiry requires a new signature. Offline certificates expire locally and the
current client has no online revocation check.

The private roster and signing key are stored separately from the APK and public repository.

## Melior Network

Melior Network is planned. Badge certificates currently live on the device.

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

- [exteraGram](https://github.com/exteraSquad/exteraGram) for the Android client, icon packs, and plugin engine
- [Telegram for Android](https://github.com/DrKLO/Telegram)
- [Catogram](https://github.com/Catogram/Catogram)
- [Nekogram](https://gitlab.com/Nekogram/Nekogram)
- [OwlGram](https://github.com/OwlGramDev/OwlGram)

The Android layout and motion work references [KernelSU Manager](https://github.com/tiann/KernelSU/tree/main/manager), [Miuix](https://github.com/compose-miuix-ui/miuix), [Fossify Gallery](https://github.com/FossifyOrg/Gallery) and [MargyT](https://git.narez.xyz/narezany/MargyT). meliorGram adapts those patterns to its Telegram UI components.

## License

[GNU General Public License v3.0 or later](LICENSE), with [additional terms](ADDITIONAL_TERMS.md)
about attribution and the use of the exteraGram name and logo.
