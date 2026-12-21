# VM Utilities

**VM Utilities** is an offline-first, privacy-focused native Android utility app built with Kotlin, Jetpack Compose, and Material 3. It brings practical everyday tools together in one lightweight app—without fake boosters, cleaners, ads, analytics, or cloud accounts.

- **Package ID:** `com.vm.utilities`
- **Version:** `1.5.0` (`versionCode = 16`)
- **Supported OS:** Android 8.0 (API 26) and above (`minSdk 26`, `targetSdk 34`, `compileSdk 34`)
- **Languages:** Hindi (Devanagari, default on first launch) and English (in-app switch via Settings)

## Privacy & Offline Guarantee

- **Minimal network access:** `INTERNET` and `REQUEST_INSTALL_PACKAGES` are used solely by the optional **VM Apps Studio Hybrid In-App Auto-Update** checker (`https://raw.githubusercontent.com/VM-Apps-Studio/vm-app-releases/main/versions.json`). All core features work 100% offline.
- No ads, no analytics, no Firebase, no crash-reporting SDKs, no login, and no cloud sync.
- No location, contacts, SMS, call log, or phone-state permissions.
- Android auto-backup is disabled (`android:allowBackup="false"` and exclusion rules in `res/xml/`).
- Sensitive records (**My QR Wallet** payloads and **Emergency Card** content) are encrypted at rest with an **AES-GCM key stored in the Android Keystore**.

## Features

1. **Battery Hub**
   - **Battery Monitor Service:** Foreground service (`specialUse`) tracking level, state, plug type, temperature, charging sessions, and samples.
   - **Charging Alarms:** Create unlimited Charge Level, Low Battery (with +5% hysteresis re-arm), and Overheat (with −3 °C hysteresis re-arm) alarms with ringtone picker, vibration, snooze, ring duration, and full-screen lock-screen alert.
   - **Charging History:** Session list with Week/Month/Last Month/All Time filters, CSV export, session detail charts (level & temperature over time) with text sample table, and derived average charging speed (`points gained ÷ hours`, only for sessions ≥ 5 min and ≥ 2% gain).
   - **Battery Info (Live):** Real-time values reported by Android only (no guessed battery health percentage).
   - **Charger Check:** Approximate live charging current (mA), approximate power (W), rolling 10-reading average, peak reading, session tagging, and average mA comparison per tag.
2. **QR Hub (100% Offline)**
   - **QR Generator:** Text, Link, UPI Payment (`upi://pay?...`), Wi-Fi (with escaping), WhatsApp (`https://wa.me/...`), and Bank Details (plain text with warning). Powered by ZXing Core. Save PNG to gallery, share, copy, or save to Wallet.
   - **QR Scanner:** CameraX + bundled offline ML Kit Barcode Scanning model, torch toggle, gallery image scan, and type-specific bottom sheet (never auto-opens links or payments).
   - **Scan History:** Searchable local history with delete, clear all, and CSV export.
   - **My QR Wallet:** Encrypted saved QR codes with pin-to-top, full-screen brightness boost (restored on exit), `FLAG_SECURE` option for bank cards, and optional App Lock.
   - **WhatsApp Direct Chat:** Opens `https://wa.me/` without saving a contact, with phone normalization, browser fallback, Make QR, and optional recent numbers list.
3. **Smart Reminders**
   - **Medicine Reminder:** Daily/weekday/one-time schedules, dose records for today + next 7 days, Taken/Skip actions, stock tracking with low-stock warning, and adherence percentage (`taken ÷ scheduled` on past days only).
   - **Water Reminder:** Personal daily goal (editable, default 2000 ml), quick add buttons (150/250/350/500 ml + custom), Undo last, reminder window settings, and 7/30-day history with both averages labeled.
   - **Bill / Due-Date Reminder:** INR stored as integer paise, month-end safe repeating due dates (31st clamps to last day of shorter months), Mark Paid creates the next occurrence, unpaid monthly summary, paid history, and customizable categories.
4. **My Info**
   - **Emergency Card:** Encrypted personal card labeled as user-typed/unverified, blood group picker, up to 3 contacts with `ACTION_DIAL` Call buttons, optional lock-screen notification (off by default with privacy warning), and Save Card as PNG.
   - **Device & Network Info:** Read-only hardware, RAM/storage (`used = total − available`), and network details. Wi-Fi SSID is intentionally omitted because Android requires location permission to read it.
5. **Settings, Reliability & Backup**
   - Instant blink-free language switch (Hindi / English), Modern UI Engine v2.0 Theme (System / Light / Dark, 6 accent palettes + Android 12+ dynamic color, AMOLED pure black), 12/24-hour time, °C/°F unit, optional App Lock (`androidx.biometric` / system device credential).
   - **Make alarms reliable:** Live status checklist for notification permission, exact alarm permission, full-screen alert permission, battery optimization exemption, and Battery Monitor service status, plus Test Alarm and Test Notification buttons.
   - **Export / Backup / Restore:** Unencrypted JSON backup via Storage Access Framework (with option to exclude My QR Wallet and Emergency Card), validated restore preview, per-module CSV export, and Erase All Data confirmation.

## Architecture & Tech Stack

The project follows a clean, modular MVVM layout with calculation rules separated from UI:

- `domain/` — Pure Kotlin rules (`BatteryRules.kt`, `QrUtils.kt`, `ReminderRules.kt`) with zero UI dependencies.
- `data/db/` — Room entities, DAOs, and `VmDatabase.kt`.
- `data/repository/` — Repositories bridging Room, DataStore, and `CryptoManager`.
- `core/` — Theme, i18n/formatting, encryption, DataStore preferences, notifications, permissions, scheduling, App Lock, CSV/JSON/image export, and navigation routes.
- `service/` — `BatteryMonitorService`, `AlarmRingingController`, `AlarmRingingActivity`.
- `feature/` — Screens and ViewModels organized by feature (`home`, `battery`, `qr`, `reminders`, `info`, `settings`).

### Library Versions (`gradle/libs.versions.toml`)

| Component | Version |
| :--- | :--- |
| JDK / Gradle | JDK 17 / Gradle `8.7` |
| Android Gradle Plugin | `8.5.2` |
| Kotlin / Compose Plugin | `2.0.21` |
| KSP | `2.0.21-1.0.27` |
| Compose BOM | `2024.10.01` |
| Core KTX / AppCompat / Activity Compose | `1.13.1` / `1.7.0` / `1.9.3` |
| Lifecycle / Navigation Compose | `2.8.7` / `2.8.3` |
| Room | `2.6.1` |
| DataStore Preferences | `1.1.1` |
| Biometric | `1.1.0` |
| CameraX | `1.4.0` |
| ML Kit Barcode Scanning (bundled offline) | `17.3.0` |
| ZXing Core | `3.5.3` |
| JUnit / Coroutines Test | `4.13.2` / `1.8.1` |

## Building the APK via GitHub Actions

No `gradle-wrapper.jar` is needed. The workflow at `.github/workflows/android-build.yml` uses Node.js 24-native GitHub Actions (`actions/checkout@v7`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, and `actions/upload-artifact@v7`), sets up JDK 17 and Gradle `8.7`, runs unit tests, builds the APK, and uploads it as a downloadable artifact.

1. Extract this repository into a folder and push it to GitHub (`main` or `master` branch).
2. Open your repository on GitHub → **Actions** tab → select the latest **Build VM Utilities APK** workflow run.
3. Under **Artifacts**, download either `vm-utilities-release-apk` (if signing secrets are configured) or `vm-utilities-debug-apk`.
4. Transfer or open the downloaded `.apk` on your Android phone, allow **Install unknown apps** for your browser or file manager when prompted, and install.

## Automated Dependency & Action Updates (Dependabot)

This repository includes:
- `.github/dependabot.yml` — checks weekly (Monday, 09:00 IST) for updates to both **GitHub Actions** and **Gradle** dependencies. Minor and patch Gradle updates are grouped together.
- `.github/workflows/auto-update.yml` — uses `dependabot/fetch-metadata@v3` (Node.js 24) to auto-approve and enable squash auto-merge **only for patch and minor updates** after CI passes. Major version updates stay open as PRs for manual review so breaking changes do not silently break the app.

### One-Time GitHub Repository Setup for Auto-Merge

1. Open **GitHub Repository → Settings → General** and enable **Allow auto-merge**.
2. Open **Settings → Actions → General → Workflow permissions**, select **Read and write permissions**, and check **Allow GitHub Actions to create and approve pull requests**.
3. (Recommended) Add a branch protection rule for `main` requiring the **build** check (`Build VM Utilities APK`) to pass before merging, so GitHub waits for unit tests and APK compilation before completing any auto-merge.

## Signing Setup (Recommended for Updating Without Data Loss)

Debug builds created in CI use a **different temporary signing key** each time. Installing a newer debug APK over an older one will fail unless you uninstall the previous version—which **deletes all app data** (use JSON backup first if uninstalling).

To build consistently signed **release APKs** that update cleanly in place, generate one keystore once (works in Termux or any terminal with JDK):

```bash
keytool -genkeypair -v -keystore vm-utilities-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 -alias vm_utilities
```

Convert it to base64:

```bash
base64 -w 0 vm-utilities-release.jks
```

Add these four secrets under **GitHub Repository → Settings → Secrets and variables → Actions**:

- `KEYSTORE_BASE64` — single-line base64 string of the `.jks` file
- `KEYSTORE_PASSWORD` — keystore password
- `KEY_ALIAS` — `vm_utilities`
- `KEY_PASSWORD` — key password

**Important:** Never commit `vm-utilities-release.jks` or any passwords to GitHub. Keep a safe offline backup of both the keystore file and passwords.

## Post-Install Reliability Setup

1. Open **VM Utilities → Settings → Make alarms reliable**.
2. Grant Notification, Exact Alarm, Full-Screen Alert permissions, and disable Battery Optimization for VM Utilities.
3. Turn on **Battery Monitor** on the Battery Hub if you use charging alarms or charging history.
4. On phones from Xiaomi, Oppo, Vivo, Realme, Samsung, and similar brands, also allow **Auto-start / Unrestricted background usage** in system settings if alarms are stopped in the background.
5. Use **Test alarm now** and **Test notification** to verify alerts work on your device.

## Limitations

- This codebase was audited statically and has not been compiled locally in a full Android SDK environment. Run the GitHub Actions workflow to verify compilation, unit tests, and APK packaging.
- Charging current (`BATTERY_PROPERTY_CURRENT_NOW`), charge counter, cycle count (`EXTRA_CYCLE_COUNT`), and time remaining depend entirely on hardware/OEM Android support; unsupported values display **"Not available on this phone"**.
- Background alarms and foreground services depend on Android and OEM battery management policies.
- Wi-Fi network name (SSID) is intentionally omitted to avoid requiring location permission.

## v1.6.0 Highlights
- **Soft-Fill Hero Battery Card**: Animated horizontal fill bar displaying live level, voltage, temperature, plug type, and charging ETA.
- **Smart Battery Check-up Pills**: At-a-glance temperature, charging speed, and alarm readiness indicators linking directly to Battery Info, Charger Check, and Reliability Checklist.
- **24-Hour Live Area Chart**: Real usage and charging trend graph powered by a lightweight local JSON ring buffer (no Room migration needed).
- **Unified Safe Zone Alarm Range**: Quick inline `-` / `+` steppers and toggles for Low and Full charge alarms right on Battery Hub.
- **Offline Voice Alert & Battery-Friendly Monitor**: Optional built-in Android TTS spoken alerts (Hindi/English) plus throttled foreground notification updates to minimize background drain.

## v1.7.0 Highlights
- **New Universal Brand Logo (4-Tile Bento Utility Grid)**: Replaced the battery-only launcher icon with a balanced adaptive vector icon (`ic_launcher_foreground.xml`), deep emerald-teal gradient background, Android 13+ monochrome themed icon, clean status-bar notification icon (`ic_stat_vm_utilities.xml`), and in-app brand badge.
- **Scalable `ToolRegistry` Dashboard**: Refactored `HomeScreen` to render dynamically from a central `ToolRegistry` organized into categories (`Power & Device`, `QR & Links`, `Daily Reminders`, `Personal & Safety`), complete with instant live tool search.

## v1.8.0 Highlights
- **Universal Modern Grouped UI System**: Added reusable `SectionHeader`, `GroupedCard`, and `GroupedRow` components to `SoftUi.kt`.
- **Consistent Borderless Hub Design**: Migrated `BatteryHubScreen`, `QrHubScreen`, `MyInfoScreen`, and `DeviceNetworkInfoScreen` to clean grouped surface cards with accent-bar headers and inline hairline dividers.
