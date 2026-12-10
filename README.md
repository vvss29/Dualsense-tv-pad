# DualSense TV Pad (Android Bluetooth HID Gamepad)

A native Android (Kotlin + Jetpack Compose) app that turns your phone into a **PS5 DualSense-style wireless gamepad + TV remote** over Bluetooth HID (`BluetoothHidDevice`).

## Features Included
- **Full PS5 Layout:** `L1`, `L2`, `R1`, `R2`, D-Pad with center **OK** button, `L3`/`R3` analog sticks, `Create`, `PS`, `Options`, and `△ ○ ✕ □` face buttons.
- **TV Quick Controls:** Top-bar `BACK`, `VOL -`, `VOL +`, and `MUTE` buttons via a secondary HID Consumer Control report.
- **Cloud APK Build Ready:** Includes `.github/workflows/build-apk.yml` so GitHub Actions can compile `app-debug.apk` for you automatically without needing Android Studio installed locally.
