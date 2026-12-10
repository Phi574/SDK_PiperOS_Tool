# PiperOS Tool SDK

PiperOS SDK provides a separately installed runtime service, with a thin AAR client used by PiperOS Tool and PiperOS Services. Release 1.0.3.PRE (versionCode 103) exposes a private Binder health and identity endpoint to the independently signed Services package and runs a low-frequency WorkManager signer audit. Its dashboard is opened from Tool Settings and it has no launcher icon. WorkManager records a low-frequency local signer audit for the separately installed components. The SDK app targets Android 17 QPR2 (API 37.2) and supports Android 11 (API 30) and newer.

## Three linked repositories

- [PiperOS Tool Android](https://github.com/Phi574/PiperOSTool-Android) — main app and the trusted host for account-owned data and app operations.
- [PiperOS Tool SDK](https://github.com/Phi574/SDK_PiperOS_Tool) — this AAR and the SDK demo APK.
- [PiperOS Services](https://github.com/Phi574/Services_PiperOS_Tool) — separately signed companion background service.

The SDK runtime APK exposes a private Binder health and identity endpoint to the independently signed Services package and has no launcher entry. The main app and Services use the same AAR client, which checks package signing lineage and binds to explicit components. Services forwards approved operations to the signed PiperOS Tool host; it does not receive private account data directly from the SDK.

## Build

- Runtime APK: gradlew :app:assembleRelease
- AAR: gradlew :piper-services-sdk:bundleReleaseAar
- Sign demo with this product's separate v1/v2/v3/v3.1/v3.2 lineage; the script verifies and emits its V4 `.idsig` sidecar: scripts\sign-release.ps1 -ApkPath app\build\outputs\apk\release\app-release.apk

Each Android application uses an independent signing identity. The SDK signing properties, keystores, certificates, and lineage files stay outside Git under `%USERPROFILE%\.android\PiperOS\SDK\`. The AAR is a library, not an APK; it has no Android APK signing scheme. The launcher-hidden SDK runtime APK is signed with the SDK lineage.
