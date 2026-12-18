# Stellar

Offline landscape dashboard for Android 9 and later. The app hosts the editor while its activity is visible. You can disconnect the laptop after editing. No account or internet connection is required for operation.

## Using the admin panel in 2.3

Open http://127.0.0.1:18080/ with Stellar Link running. Refresh an existing tab after updating. Home shows the tablet preview, profile, tasks and timer. Use the menu on narrow screens or search the navigation to find a setting.

Choose a date in Calendar to add an event or task for that day. In Layout Editor, add an Event widget and pick its countdown by name. Repeat for each countdown. Use Undo or Redo to adjust changes before applying them. Save settings before leaving a page or disconnecting. If another editor changed the same settings, reload the latest values before trying again.

## Install the debug build

1. Copy dist/Stellar-debug.apk to the tablet. Open it with Files and allow installation from that source if prompted. Alternatively use Android Studio Run or `adb install -r dist/Stellar-debug.apk` with a single authorized device.
2. Open Stellar. Set a unique 12–128 character password on the tablet. On older tablets password setup and login may take about a minute. Wait for completion before retrying. Four example countdowns and four tasks are stored locally. Tap a task to toggle it.
3. Connect the tablet to Windows with a USB data cable, unlock it and open Stellar. Enable USB debugging in Android Developer options. Authorize only a trusted computer. ADB grants broad device access, so revoke authorization when the PC is no longer trusted. Install Android SDK Platform-Tools on PATH if needed. No Wi-Fi or tethering is necessary.
4. Stellar Link is already installed on the paired PC. Open http://127.0.0.1:18080/ or double-click the Stellar tray icon. No CMD file is needed. Leave this tab open when switching between cable and Wi-Fi.
5. Edit an item and save. Changes appear through the same Room-backed state that drives the tablet. Browser status polls every three seconds. A newer save or tablet tap can invalidate an open form. Cancel it and reopen to get the current version.

## Automatic connection on Windows

Stellar Link starts when you sign in. It keeps the browser at http://127.0.0.1:18080/ and prefers the authorized tablet over USB. It recreates ADB forwarding automatically. When USB is unavailable it connects to that tablet over Wi-Fi using the certificate learned over USB. The paired Windows helper signs you in automatically while connected by USB. Anyone with access to that PC while the tablet is connected can manage the dashboard. Unplugging requires the Stellar admin password to continue a USB-only session. Reconnecting the cable signs you in again. Password changes and factory reset still require your current password. A switch normally takes a few seconds. If the cable is removed during a save, check whether the change arrived before trying again. The helper does not automatically repeat a write.

Hold the tablet clock for three seconds and enable Wi-Fi fallback while connected by USB. On a new installation this switch starts off. The PC and tablet must be able to reach each other on the same trusted private network. Keep Stellar open. If the tablet changes Wi-Fi addresses while unplugged, reconnect the cable once to refresh pairing. If both routes are offline the page retries. The tray menu opens the dashboard or quits the helper until the next sign-in.

### One-time installation on another PC

1. Install Node.js 22 or newer, Android SDK Platform-Tools and the Windows .NET Framework 4.8 runtime. Ensure node.exe and adb.exe are on PATH.
2. Connect one authorized USB tablet with Stellar 2.2 running. From the source project in PowerShell run .\windows\Install.ps1. The optional -Serial argument selects a tablet. The installer builds the tray app and adds a shortcut to the current user's Startup folder. No administrator account is required.
3. The helper uses local port 18080, an ADB forward from 18081 to tablet port 18080, and tablet TLS port 18443 (18444 when 18443 is reserved by direct Wi-Fi access). It does not store the admin password or session. Pairing data under %LOCALAPPDATA%\StellarLink includes the tablet serial, address and public certificate.
4. To uninstall, quit the tray app, open shell:startup in Explorer, remove the Stellar Link shortcut and delete the StellarLink folder under %LOCALAPPDATA%. Use adb -s SERIAL forward --remove tcp:18081 to remove the rule, replacing SERIAL with your tablet serial.

## Using the admin panel

Home shows the dashboard and quick actions. All sidebar groups are visible, and search matches the plain-language field names. Open Edit for the full set of controls. Day and night layouts are selected by name. Pick a date example or write your own format. Use weekday buttons to choose reset days. Backups includes data file download and restore.
## Phase 2

Install the new signed debug APK over the previous debug build to keep local data. A different signing certificate prevents an in-place update. Export a JSON copy before changing versions. Room keeps the same Snapshot table. The version 2 document migration fills missing fields in older records, retains credentials separately in DataStore and creates profiles and sample habits. The previous one-slot backup appears as Original Stellar backup if present. New snapshots have timestamp IDs and a versioned JSON envelope. No session tokens or password hashes enter the exported document.

### Profiles and layouts

Start in Dashboard Profiles. Standard arranges 13 widgets, including four event positions. Minimal, Study, Night and Event have independent layouts. Switch activates a profile. The tablet menu offers the same profile choices. Design selects a profile for editing. Edit changes the name, brightness, color and motion. Light zero follows the global display schedule. The clock retains a separate clock color when the profile inherits the default text color.

Layout Editor includes the widget library. Drag to move, drag the lower-right handle to resize, or use Edit widget for exact integer percentages, styling, layering and visibility. Coordinates are percentages of the usable area. A full Standard layout needs room before you add a widget. Hide or shrink one, or consciously enable overlap. Select hidden widgets from the numbered list. Undo and redo retain up to 50 recent edits. Save layout commits a draft. Discard unsaved changes reloads the saved layout. Go back to starting layout loads the layout from when you opened the editor. Apply that revision to restore it. Live saves on release. A profile that is not active can be edited without switching the tablet. Adjusting the original column width, clock height or event count rebuilds Standard after confirmation. Duplicate a custom layout before changing these values. Event countdowns automatically take different visible events. Adding or duplicating an event widget asks which event to show. Pick a name and select Add countdown. Cancel leaves the layout unchanged. Hidden, expired and already assigned events are marked unavailable. Select a widget and use Event to show to keep one named event in that widget, then Save layout. Automatic widgets skip explicitly selected events. Deleting an assigned event returns the widget to automatic mode.

The browser previews current tablet data, including status and timer readings. It uses DOM and canvas with the tablet aspect ratio. Font metrics, animation frames, pagination timing and text wrapping may differ. Day and Night preview controls change the presentation without writing to the tablet. Settings search filters sidebar sections by name or field.

### Daily use

- Calendar arrows change the month locally. Tap the month to return to today. Underlined dates contain events or deadlines. Use Calendar in the browser to edit source entries. Compact shortens the month label. Sunday switches the first weekday.
- Tap a habit cell to toggle a day in the current week. The browser shows history, current and best streaks and weekly and monthly totals. Recurring tasks accept an interval and optional weekday buttons. Set a repeating type and first reset. Selected weekdays take priority over the interval after the initial reset. Task history is grouped by local completion date. Deleting an entry deletes its history.
- Study Timer controls shared Focus, Countdown and Stopwatch state. Add widgets for the latter two as needed. Multiple instances of the same kind share a timer. The wall clock anchors elapsed time across process restarts. Manual system clock changes can affect elapsed time. Focus sessions split logged minutes at local midnight. Pausing logs the active segment. Reset ends the current segment. Short and long break selection follows the cycle count.
- Weather is optional and disabled initially. Enable it and enter decimal coordinates. These are sent over HTTPS to [Open-Meteo](https://open-meteo.com/en/docs) for current conditions, daily extrema and local solar times. Select C or F. Cached readings remain visible with a stale marker if refresh fails. Set the dashboard zone to the weather location for solar scheduling. Temperature in the system strip is battery temperature. No CPU reading is inferred.
- Screen and schedule supports cross-midnight schedules. Choose daytime and nighttime profiles by name and enable automatic switching. A manual switch overrides the schedule for the configured number of minutes. Resume schedule clears the override. Pixel shifting reserves margins. Protection controls shifting, idle dimming and screensaver. Ordinary night dimming and scheduled blackout also operate independently. Touch the screen to wake the screensaver. Software cannot guarantee prevention of panel wear.
- Alarms and Messages supports dated or repeating notices, snooze and dismissal. Enable Alert on a task or event for a deadline or arrival reminder. Save the announcement settings before sending. For an indefinite message add a Text widget. Sounds use media audio at a relative volume. Silent mode and system volume can affect playback. The app checks alarms in its running process. It does not request exact-alarm access or guarantee delivery when suspended, stopped or powered off. One foreground notice is shown at a time.
- Backups stores private copies on the configured interval while the app runs. Zero disables new automatic copies. Download a copy, or use Export in the local menu to choose an Android document destination. Restore replaces dashboard state, including the timer state, zone and admin port. Confirm before proceeding. Weather cache is local and is refreshed separately.

## Wall installation

Use **Pin screen** in the local menu for Android screen pinning where enabled. Android controls the confirmation, unpin gesture and system bars. For stronger restrictions use a managed device with a device-owner policy. **Exit full screen** restores system bars. **Home app** opens Android's home picker. Choosing Stellar as the default home app lets it appear after boot and unlock on supported devices. To undo this choose your previous launcher. There is no background boot launch or lock-screen bypass.

Keep **Keep the screen awake** enabled to prevent idle sleep while visible. Turning it off allows Android's configured timeout. Brightness changes apply to this window only. Night and blackout intervals use the dashboard time zone, support midnight crossings and are disabled by equal endpoints. Blackout renders black at minimum app brightness. It cannot guarantee backlight power-off. The server stops when the activity stops, so actual sleep, switching apps or system process termination can interrupt access. Keep Stellar visible for remote access. The app periodically checks Wi-Fi and rebinds after changes. Low battery and overheating indicators use Android's reported data.

## Editing

- Events use local dates and times in the selected zone. Device follows Android, or enter an IANA name such as Asia/Kolkata. Changing zones reinterprets the entered wall times. Counters use whole elapsed 24-hour units, so less than 24 hours shows zero days. Enable details for the remainder. Progress measures elapsed time since creation toward the current target.
- **Keep** displays the arrival message. **Hide** and **Archive** exclude past entries from the dashboard. Archive labels them in the manager. Edit the date or expiry policy to recover them. Select a repeat interval and **Advance** for the next occurrence. Monthly and yearly dates remain anchored to the original day and clamp in shorter months. Pinning takes priority over nearest-first and manual order. Use drag and drop or arrows. Extra cards and tasks rotate automatically.
- For recurring tasks, set a first reset time and repeat interval. Missed resets are caught up automatically. A deadline moves with the reset date. Clearing completed items deletes recurring definitions too. The checklist bar measures the current list.
- Appearance supports Android system fonts and date patterns such as EEEE, d MMMM yyyy or dd/MM/yyyy. Use E, d, M, y or u with spaces and simple separators. Clock size and card scale are percentages. Very long labels truncate. Decrease cards per page or text size on small screens. Star size uses tenths of a dp. Set pixel shift to zero to disable it.
- System offers a retained series of dated on-tablet backups, JSON import/export, password change, server restart and dashboard reload. Export before resetting. Backups include settings, events, tasks and port. Credentials are excluded. Factory reset removes all Room records and the password and requires tablet setup again. If you forget the password, clearing Android app storage also erases all data. Restore a previously exported file after setup.

## Network and security

Use only a trusted private Wi-Fi network. Direct HTTP is unencrypted. Anyone able to intercept traffic could read or change the password, dashboard content, previews or bearer token. The direct Wi-Fi URL and QR code use plain HTTP. The Windows helper uses certificate-verified TLS for the Wi-Fi part of its connection. Do not forward the port. The optional Wi-Fi listener binds to a private Wi-Fi IPv4 address, checks peer, Host and Origin, and requires a custom header plus an in-memory bearer token for authenticated commands. USB-only access uses a separate temporary ticket issued to the authorized ADB shell. Wi-Fi cannot use that ticket. The direct HTTP Wi-Fi listener has a separate session. Sessions expire in one hour and are lost on browser refresh or server restart. Login attempts are throttled. Passwords use PBKDF2-HMAC-SHA256 with 600,000 iterations and a random 32-byte salt in private DataStore. Use a unique password. JSON exports contain personal data in plain text.

Optional mDNS advertises Stellar as an HTTP DNS-SD service. Android assigns the host. Use the numeric address in the menu even when discovered. No fixed stellar.local alias is guaranteed.

If the Wi-Fi fallback cannot connect, check these points.

1. Return to Stellar and check the menu again. Wi-Fi reconnection or restoring settings can change the IP or port. Use the local port 8080 recovery button if needed.
2. Avoid guest networks, client isolation, VPN routing and HTTPS-only upgrades. Both devices need a route to each other. IPv6-only and public-address Wi-Fi networks are unsupported.
3. In Windows PowerShell run `Test-NetConnection 192.168.1.105 -Port 8080` with the displayed address and port substituted. If TCP fails, check router isolation and local network permissions. Internet access is unnecessary.
4. If login fails, wait several seconds and try again from one tab. Refresh after a password or port change. If preview is missing, close tablet menus and leave Stellar visible.

## Build and test

Open the folder containing settings.gradle in Android Studio. Use JDK 17 or 21 and Android SDK platform 35 with build tools 34.0.0. Configure the SDK through Android Studio or ANDROID_HOME. Gradle 8.14.3, AGP 8.7.3 and Kotlin 2.0.21 are pinned. Initial dependency downloads need internet access.

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest assembleDebugAndroidTest
.\gradlew.bat connectedDebugAndroidTest
```

The second command installs and runs device tests on connected test devices. Use a dedicated emulator or test tablet. The APK is in app/build/outputs/apk/debug/app-debug.apk. JVM results appear in app/build/reports/tests/testDebugUnitTest/index.html. Use -PqaTablet with the Gradle commands to build an isolated .phaseqa test package, leaving the main application data untouched. Only run one copy in the foreground to prevent a port conflict. Tests cover migration, timers crossing midnight, automatic profile selection, backup validation, weekday resets, DST, leap years, monthly resets, validation, password hashing and HTTP login, update, conflict and logout. Instrumentation tests cover reopening Room and shared state updates. Before permanent deployment, exercise the target tablet through sleep, rotation, Wi-Fi loss, power cycling, overnight dimming and a 24-hour run. Use Android Studio's Generate Signed Bundle / APK with your own backed-up release key for distribution. Debug and release signatures differ. Export data before changing signing keys.

## Code and API

Kotlin sources are in app/src/main/java/stellar. Main.kt handles activity, setup, clock, display and stars. Panels.kt renders lists. Model.kt implements validation and recurrence. Store.kt owns Room, credentials and networking. Web.kt serves the local API and files under app/src/main/assets. schema.json provides field defaults, bounds and choices to both clients. Data is limited to 100 records per list and under 850,000 UTF-8 bytes per dashboard snapshot.

GET / serves the sign-in page. Send POST requests with application/json and X-Stellar set to 1. POST /login takes a password field and returns schema and session. Send the full session value in Authorization. POST /state accepts an optional rev and returns status plus data when changed. POST /save requires current rev and complete data. HTTP 409 indicates a stale revision. POST /control accepts timer, send, snooze and dismiss commands. POST /backups lists IDs, /download accepts an id and /restore accepts id and rev. Other commands are /backup, /restore (rev), /reload, /restart, /password (current and password), /factory (current), and /logout. Send an empty JSON object for commands without parameters.








