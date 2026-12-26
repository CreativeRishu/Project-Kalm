# Kalm — Calm Focus Timer & App Guard (Android 13+)

**Desktop Preview Site:** [https://creativerishu.github.io/Project-Kalm/](https://creativerishu.github.io/Project-Kalm/)  
*(Enable GitHub Pages in **Settings → Pages → Deploy from branch `main` / `/docs`** to host it live.)*

## Features
- **3 Focus Modes**: Deep Study **Stopwatch** (multi-hour), fully adjustable **Timer**, and custom **Pomodoro Sequence** (adjustable study time, break time, and rounds).
- **Kalm Focus Guard**: Blocks YouTube Shorts, non-whitelisted YouTube channels, and any user-selected apps while studying; allows blocked apps during Pomodoro breaks; and enforces daily leisure limits with **1–6× "+5 min" extensions per day**.
- **Educational Channels Unlimited**: Search-to-add YouTube channels (no manual handles needed); whitelisted study channels never count toward your leisure limit.
- **60-Second End-Study Sequence**: Mindful check-in reminder + 60-second cooldown before ending Focus early.
- **Gmail Account Sync & History**: Sign in with `@gmail.com` + password to save settings and streaks, plus a YPT-style 10-minute timeline, 28-day heatmap, and distraction attempt counter.

---

## Complete Download & Installation Sequence

### 1. Download the APK
1. Open the [Latest Release](https://github.com/CreativeRishu/Project-Kalm/releases/latest).
2. Download `app-release.apk`.

### 2. Allow Unknown Apps & Bypass Google Play Protect Warning
Because Kalm is distributed directly via GitHub Releases (not the Play Store):
1. Tap `app-release.apk` in your Downloads or browser.
2. When prompted, enable **Allow from this source** for your browser / Files app.
3. If **Google Play Protect** shows *"Unsafe app blocked"* or *"App scan recommended"*:
   - Tap **More details → Install anyway**.
   - If the option is hidden on your device, open **Google Play Store → Profile icon → Play Protect → Gear icon (Settings) → turn OFF "Scan apps with Play Protect"**, install `app-release.apk`, and turn Play Protect back ON afterward.

### 3. Fix Android 13+ "Restricted Setting" (If Accessibility Is Greyed Out)
Android 13+ blocks Accessibility for sideloaded APKs until you explicitly allow it:
1. Open **Settings → Apps → See all apps → Kalm**.
2. Tap the **3-dot menu (⋮)** in the top-right corner.
3. Tap **Allow restricted settings** and verify with your PIN/fingerprint.
4. Return to Kalm's onboarding wizard and enable **Kalm Focus Guard**.

### 4. Grant All 4 Permissions + OEM Tips (OnePlus / Samsung)
- **Notifications**: Shows the live Focus countdown.
- **Accessibility Service**: Powers YouTube & App Guard.
- **Display Over Other Apps**: Shows the dark-tinted guard popup.
- **Unrestricted Battery**:
  - **OnePlus (Nord CE4 / Nord 5G / OxygenOS)**: Set Battery usage to **Allow background activity** and lock Kalm in Recents if needed.
  - **Samsung (Galaxy Tab S6 Lite / OneUI)**: Set Battery to **Unrestricted** under **Settings → Apps → Kalm → Battery**.

### 5. Updating Without Losing Data
Always install new signed `app-release.apk` updates **over** the existing app (tap **Update**). Do **not** uninstall first, or your local database will be cleared.
