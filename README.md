<p align="center">
  <img src="docs/aegis-icon.svg" width="96" height="96" alt="Aegis App Icon" />
</p>

<h1 align="center">Aegis</h1>

<p align="center">
  <strong>Universal Android System Privacy &amp; Telemetry Shield (No Root Required)</strong><br />
  Built with Kotlin, Jetpack Compose, and Shizuku (<code>UID 2000</code>).
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-32D74B.svg?style=flat-square" alt="MIT License" /></a>
  <img src="https://img.shields.io/badge/Min%20SDK-Android%2010%20(API%2029)-0A84FF.svg?style=flat-square" alt="Android 10+" />
  <img src="https://img.shields.io/badge/Shizuku-UID%202000-1E1E22.svg?style=flat-square" alt="Shizuku UID 2000" />
  <img src="https://img.shields.io/badge/100%25%20Local-Zero%20Analytics-32D74B.svg?style=flat-square" alt="Zero Analytics" />
</p>

---

## Why Aegis?

Modern Android phones ship with background OEM telemetry agents, always-on hotword/screen readers, unencrypted ISP DNS, and bloatware services that consume RAM and leak behavioral data.

**Aegis** gives everyday Android users a clean, reversible, 1-tap privacy control center—without unlocking the bootloader, rooting the device, or risking bootloops and broken banking/UPI apps.

---

## Key Features

### 1. Universal Multi-OEM Support & Onboarding
- Automatically detects hardware & skin on launch and lets you confirm or switch profiles anytime:
  - **Samsung** (`One UI`)
  - **Xiaomi / POCO / Redmi** (`HyperOS / MIUI`)
  - **OnePlus / OPPO / Realme** (`OxygenOS / ColorOS`)
  - **Vivo / iQOO** (`Funtouch / OriginOS`)
  - **Google Pixel / Motorola / Nothing / Stock Android** (`AOSP`)

### 2. Five Granular Protection Modules
1. **Listening & Screen Shield:** Blocks always-on background hotword listening (`RECORD_AUDIO_HOTWORD` -> `ignore`), disables `assist_structure_enabled` / `assist_screenshot_enabled`, and unbinds `GsaNotificationListenerService` while leaving your standalone Gemini app (`com.google.android.apps.bard`) working.
2. **OEM & Google Telemetry Blocker:** Safely checks which telemetry/adware packages exist on your device and suspends them (`pm disable-user --user 0`) with an expandable inline audit drawer.
3. **AdGuard Encrypted Private DNS:** Configures `private_dns_mode = hostname` with `dns.adguard-dns.com` to block system-wide ads and tracker domains.
4. **Speed & Standby Optimizer:** Sets animation scales (`window`, `transition`, `animator`) to `0.5x`, trims caches (`pm trim-caches 512M`), and places heavy non-critical social/shopping apps into the `rare` standby bucket.
5. **Live Mic & Location Audit Sheet:** Scans user-installed apps holding `RECORD_AUDIO` or `ACCESS_BACKGROUND_LOCATION` and lets you revoke individual sensor permissions in 1 tap (`pm revoke`).

### 3. SafetyGuard & Atomic Baseline Rollback
- **Immutable Protected Whitelist (`SafetyGuard.kt`):** Every shell command checks `SafetyGuard.isProtected(pkg)` immediately before executing—hard-blocking mutations to:
  - Core Android (`android`, `com.android.systemui`, `com.android.settings`, `com.android.providers.*`)
  - OEM Launchers & Safety Frameworks (`One UI Home`, `MIUI Home`/`SecurityCenter`, `ColorOS`, `Pixel Launcher`, OEM cameras & dialers)
  - Telephony, SMS/OTP, Biometrics & Keystore (`phone`, `telecom`, `telephony`, `ims`, `stk`, `mms`, `biometric`, `fingerprint`, `keystore`, `gatekeeper`)
  - Play Store, Play Services, WebView, and Gemini (`com.google.android.apps.bard`)
  - Banking, UPI & Government essentials (`SBI`, `PhonePe`, `Paytm`, `GPay`, `BHIM`, `CRED`, `DigiLocker`, plus `upi`, `bank`, `pay`, `wallet` guards)
- **Atomic Baseline Snapshot (`SnapshotManager.kt`):** Before modifying anything, Aegis atomically writes `aegis_baseline_snapshot.json` (`.tmp` + `fd.sync()` + rename) so **Restore Baseline** strictly restores only what was originally enabled/configured.

### 4. Built-In Official Shizuku Installer & Audit-Only Fallback
- If Shizuku (`moe.shizuku.privileged.api`) is not installed, Aegis still works immediately in **Audit Mode** and includes a built-in downloader that fetches the latest official APK from [`RikkaApps/Shizuku`](https://github.com/RikkaApps/Shizuku/releases/latest), verifies its package ID before launching Android's installer, and connects over Shizuku `UID 2000`.
- If Shizuku stops mid-session, `ShizukuShellExecutor` catches `DeadObjectException` / `IllegalStateException` and downgrades smoothly back to Audit Mode without crashing.

---

## Getting Started (For Users)

1. **Download & Install Aegis:** Grab the latest APK from [GitHub Releases](https://github.com/jakemusicartist-stack/Aegis/releases/latest), or build `./gradlew assembleDebug` below.
2. **Connect System Privilege (`UID 2000`):**
   - If **Shizuku** is not installed yet, tap **Install Official Shizuku** inside Aegis to download & install the official GitHub release.
   - Open the **Shizuku** app and tap **Start via Wireless Debugging** (one-time setup using Android Developer Options—no PC required).
   - Return to Aegis and tap **Authorize Shizuku**.
3. **Harden Your Device:** Tap **Activate All Shields** (or toggle individual modules) and inspect **Mic & Location Audit**.
4. **Restore Anytime:** Tap **Restore Baseline** in the hero card to revert changes back to your saved baseline snapshot.

*(Note: If you ever connect to public Wi-Fi with a captive login portal that fails to load, temporarily toggle **AdGuard Encrypted DNS** off until logged in.)*

---

## Project Architecture

```text
app/src/main/java/com/shivam/aegis/
├── MainActivity.kt                  # Edge-to-edge Compose host, Shizuku lifecycle & Dashboard
├── PrivacyViewModel.kt              # MVVM StateFlow state & guarded async actions
├── safety/
│   ├── SafetyGuard.kt               # Immutable multi-OEM Core/Banking/Gemini whitelist
│   ├── OemTelemetryCatalog.kt       # Hardware auto-detection & OEM-tailored target lists
│   ├── SnapshotManager.kt           # Atomic JSON baseline backup & restore state
│   └── CommandVerifier.kt           # Live post-action verification & shield scoring
├── shizuku/
│   ├── ShizukuShellExecutor.kt      # UID 2000 process runner + DeadObjectException recovery
│   ├── ShizukuInstaller.kt          # Official GitHub APK fetcher & FileProvider installer
│   └── PrivacyRepository.kt         # Dispatchers.IO execution & SafetyGuard enforcement
└── ui/
    ├── theme/                       # OLED palette, tabular typography, 1.6dp hairline icons
    └── components/                  # ScoreRing, AppleToggleSwitch, Onboarding, AuditSheet
```

---

## Building from Source

### Prerequisites
- **JDK 17** (or JDK 21)
- **Android SDK** (`compileSdk = 35`, `minSdk = 29`, `targetSdk = 35`)

### Build Debug APK
```bash
git clone https://github.com/jakemusicartist-stack/Aegis.git
cd Aegis
./gradlew assembleDebug
```
On Windows PowerShell / CMD:
```cmd
gradlew.bat assembleDebug
```
The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## License

Released under the [MIT License](LICENSE). Free and open source for everyone.
