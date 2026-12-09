# PiperOS Tool SDK

PiperOS Tool SDK supplies the AAR client for PiperOS Services. Release 1.0.0.PRE (versionCode 100) also includes a small demo app with its own icon and independently signed APK.

## Three linked repositories

- [PiperOS Tool Android](https://github.com/Phi574/PiperOSTool-Android) — main app and the trusted host for account-owned data and app operations.
- [PiperOS Tool SDK](https://github.com/Phi574/SDK_PiperOS_Tool) — this AAR and the SDK demo APK.
- [PiperOS Services](https://github.com/Phi574/Services_PiperOS_Tool) — separately signed companion background service.

The demo binds to the Services app by explicit package name and checks its signing certificate before invoking the SDK. The main app uses the same AAR client. Services only forwards approved operations to the signed PiperOS Tool host; it does not receive private account data directly from the SDK.

## Build

- Demo APK: gradlew :app:assembleRelease
- AAR: gradlew :piper-services-sdk:bundleReleaseAar
- Sign demo with this product's separate v1/v2/v3/v3.1/v3.2 lineage; the script verifies and emits its V4 `.idsig` sidecar: scripts\sign-release.ps1 -ApkPath app\build\outputs\apk\release\app-release.apk

Each Android application uses an independent signing identity. The SDK signing properties, keystores, certificates, and lineage files stay outside Git under `%USERPROFILE%\.android\PiperOS\SDK\`. The AAR is a library, not an APK; it has no Android APK signing scheme. The demo app is the independently signed SDK application.
