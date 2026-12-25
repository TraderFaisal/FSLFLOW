# FSLFLOW — Voice Flow AI (Upgrade Pack)

A native Android voice-dictation app built with Kotlin + Jetpack Compose.

## What changed
- Premium dark/neon Compose dashboard with clearer setup steps and live permission status.
- Permission checks before starting the microphone foreground service.
- Explicit microphone start/stop state in the floating bubble.
- Safer SpeechRecognizer lifecycle cleanup and clearer error feedback.
- Improved accessibility text insertion fallback and password-field protection.
- Fixed the secondary APK workflow so it does not depend on a missing Gradle wrapper or ZIP.
- Kept the app's core workflow: tap floating bubble → speak → insert into focused text field.

## Build
The repository currently has no Gradle wrapper. Use a machine with Gradle 8.13 and Android SDK:
```bash
gradle testDebugUnitTest assembleDebug
```
Or run GitHub Actions using `.github/workflows/debug.yml`.

## Android permissions
The app asks for microphone permission, overlay permission, and Accessibility Service enablement.
Accessibility is used only to insert dictated text into the currently focused editable field.
It does not read notifications, send messages, or press Send/Search automatically.

## Important
Speech recognition availability and language quality depend on the Android speech recognition provider installed on the device.
