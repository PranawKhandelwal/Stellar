# Stellar

Turn an Android tablet into a wall clock, calendar and daily planner. Arrange widgets in a browser, then unplug the computer. The tablet keeps the schedule and renders the dashboard.

[Live showcase](https://pranawkhandelwal.github.io/Stellar/) · [User guide](GUIDE.md) · [Installation](#installation) · [Contributing](#contributing)

[![Download Android APK](docs/assets/android.svg)](https://github.com/PranawKhandelwal/Stellar/releases/download/v2.4.0/Stellar-2.4.0.apk) [![Download Windows companion ZIP](docs/assets/windows.svg)](https://github.com/PranawKhandelwal/Stellar/releases/download/v2.4.0/Stellar-Link-Windows-2.4.0.zip)

[Stellar 2.4.0 release notes and checksums](https://github.com/PranawKhandelwal/Stellar/releases/tag/v2.4.0) · Android 9+ · Optional Windows companion

![Stellar Home with the tablet preview, focus controls and upcoming events](docs/assets/screenshots/overview.webp)

*The screenshots show the bundled browser editor with sample data.*

## What you can do

- Build separate layouts for work, study and night. Drag widgets into place, resize them and undo changes.
- Pick a named event for each countdown. Add tasks and deadlines from the calendar.
- Check off habits, start focus intervals and track study time.
- Adjust screen brightness, flip animations and display schedules. Enable weather only if you want it.
- Back up locally and export a JSON copy before changing devices.

| Layout editor | Tasks | Study timer |
| --- | --- | --- |
| ![Widget placement](docs/assets/screenshots/layout.webp) | ![Task list](docs/assets/screenshots/tasks.webp) | ![Focus controls](docs/assets/screenshots/study.webp) |

## Installation

**Install the release.** Download the APK on the tablet, open it and allow installation from that source if prompted. Open Stellar and set a password. For Windows, extract the entire companion ZIP and run the [USB setup](#windows-usb-and-automatic-wi-fi-fallback) from the extracted folder.

**Switching from a debug APK?** Export your dashboard first. Android requires removing the differently signed build before installing this release. Uninstalling deletes local data. Restore from the export after setup.

### Build from source instead

Use Android Studio, JDK 17 or 21, Android SDK Platform 35 and Build Tools 34.0.0. Use a tablet or emulator running Android 9 (API 28) or later.

~~~sh
git clone https://github.com/PranawKhandelwal/Stellar.git
cd Stellar
./gradlew assembleDebug testDebugUnitTest
~~~

In Windows PowerShell use `.\gradlew.bat assembleDebug testDebugUnitTest`. Configure the SDK in Android Studio or set `ANDROID_HOME`. Gradle downloads dependencies on the first build.

1. Open the repository root in Android Studio, select the target device and press **Run**. Alternatively, with one authorized test device and Android Platform-Tools installed, run `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
2. Open Stellar and set your own 12–128 character password. Keep the app in the foreground.
3. Hold the clock for three seconds to open connection settings. Choose a connection below. Open **Layout Editor**, add an Event widget, select a countdown by name and apply the layout.

### Windows USB and automatic Wi-Fi fallback

Install Node.js 22+, .NET Framework 4.8 and Android Platform-Tools. Put Node and ADB on PATH. Enable USB debugging, connect one tablet with a data cable and authorize only a trusted computer. From the extracted ZIP folder or repository root in PowerShell run `.\windows\Install.ps1` once. It adds a tray app that starts at sign-in.

Open [Stellar Link](http://127.0.0.1:18080/). Anyone using that PC can manage the dashboard over paired USB without entering the password. ADB itself grants broad access. Revoke authorization on computers you stop trusting. Enable Wi-Fi fallback on the tablet to continue through the same browser address when unplugged. Enter the password when prompted.

### Direct Wi-Fi

Without the Windows helper, enable Wi-Fi in the tablet menu and open the displayed address on the same trusted network. Direct HTTP is unencrypted. Never expose the admin server to the internet. See [network and security](GUIDE.md#network-and-security).

## Architecture and database

| Component | Implementation |
| --- | --- |
| Android dashboard | Kotlin, Jetpack Compose and Material 3 in [app/src/main/java/stellar](app/src/main/java/stellar) |
| Browser editor | NanoHTTPD serves [HTML, CSS, JavaScript and the shared schema](app/src/main/assets) from the tablet. Saves carry a revision to prevent stale overwrites. |
| Local storage | Room creates a private SQLite database on first launch. Store.kt defines the Snapshot table. DataStore keeps private preferences including salted PBKDF2 password verification data. |
| Windows companion | [C# tray app and Node.js helper](windows) use ADB forwarding and certificate-pinned Wi-Fi fallback. |
| Showcase | [Static HTML, CSS and JavaScript](docs) independent of the tablet and its admin API. |

No hosted database, environment file, API key or manual SQL migration is required. Each install starts with its own example data. Stellar fills missing fields when upgrading earlier documents. Optional weather sends configured coordinates to Open-Meteo. Keep backups private.

## Limitations

The editor depends on the tablet activity being visible. Direct Wi-Fi is for trusted networks only. Automatic USB switching requires Windows and the companion. Test sleep, charging and brightness on your hardware before wall mounting. A debug APK is for development. Export your data before changing signing keys.

## Contributing

Fork this repository, clone your fork instead of the upstream URL and create a branch with `git switch -c my-change`. Run the unit tests above. Use `./gradlew connectedDebugAndroidTest` only with an isolated test device or emulator. Document changes and open a pull request with test results and sample-only screenshots.

Open [docs/index.html](docs/index.html) directly in a browser to preview the showcase. GitHub Pages serves the `docs/` directory on `main`. Keep asset paths relative.

## License

No project license is specified.
