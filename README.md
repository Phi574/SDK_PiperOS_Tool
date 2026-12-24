# PiperOS SDK

## ⬇️ Tải bản mới nhất

### [**Tải PiperOS SDK bản mới nhất**](https://github.com/Phi574/SDK_PiperOS_Tool/releases/latest)

PiperOS gồm **3 ứng dụng phải cài đủ**: **Tool** (ứng dụng chính) + **SDK** (lớp trung gian, repo này) + **Services** (dịch vụ nền). Cài theo thứ tự **SDK → Services → Tool**, cài đè lên bản cũ và **không gỡ ứng dụng cũ**.

| Thứ tự cài | Ứng dụng | Tải bản mới nhất |
|---|---|---|
| 1 | PiperOS SDK | [Tải SDK](https://github.com/Phi574/SDK_PiperOS_Tool/releases/latest) |
| 2 | PiperOS Services | [Tải Services](https://github.com/Phi574/Services_PiperOS_Tool/releases/latest) |
| 3 | PiperOS Tool | [Tải Tool](https://github.com/Phi574/PiperOSTool-Android/releases/latest) |

**Bản mới nhất: SDK 1.0.7** (versionCode 107), đi kèm PiperOS Tool 4.0.6 và Services 1.0.7. Yêu cầu **Android 11 trở lên**. Đã có PiperOS trên máy thì cập nhật ngay trong app (**PiperOS Tool → Cài đặt → Cập nhật**) là dễ nhất — app tự cài đủ cả ba theo đúng thứ tự.

Trong mục **Assets** của trang phát hành, file cần cài là `.apk`; file `.apk.idsig` là chữ ký V4 đi kèm và `.apk.sha256` để kiểm tra tính nguyên vẹn, không cần bấm cài.

## SDK là gì?

PiperOS SDK là lớp trung gian bắt buộc giữa PiperOS Tool và PiperOS Services (kiến trúc **Tool → SDK → Services**), kèm thư viện AAR mỏng mà Tool và Services dùng để kết nối. SDK kiểm tra danh tính/chữ ký của hai ứng dụng còn lại và cấp quyền theo từng thao tác trước khi chuyển yêu cầu sang Services.

- SDK không có biểu tượng ở màn hình chính; bảng điều khiển Material 3 Expressive (trạng thái kết nối, quyền, nhật ký tiến trình) mở từ **PiperOS Tool → Cài đặt**.
- SDK API 2; hỗ trợ Android 11 (API 30) trở lên, target Android 17 QPR2 (API 37.2).
- PiperOS Tool 4.0.6 yêu cầu SDK **1.0.7 trở lên**.

## Ba repository liên kết

- [PiperOS Tool Android](https://github.com/Phi574/PiperOSTool-Android) — ứng dụng chính, nơi giữ dữ liệu tài khoản và thao tác ứng dụng.
- [PiperOS SDK](https://github.com/Phi574/SDK_PiperOS_Tool) — repo này: AAR và APK runtime của SDK.
- [PiperOS Services](https://github.com/Phi574/Services_PiperOS_Tool) — dịch vụ nền đi kèm, ký chứng chỉ riêng.

Ứng dụng chính và Services dùng chung AAR client, kiểm tra lineage chữ ký của package và bind tới component tường minh. Services chuyển các thao tác đã được phê duyệt về PiperOS Tool; SDK không đưa dữ liệu tài khoản riêng tư trực tiếp cho Services.

## Build

- Runtime APK: `gradlew :app:assembleRelease`
- AAR: `gradlew :piper-services-sdk:bundleReleaseAar`
- Ký APK bằng lineage riêng của SDK (v1/v2/v3/v3.1/v3.2), script kiểm chứng và xuất chữ ký V4 `.idsig`: `scripts\sign-release.ps1 -ApkPath app\build\outputs\apk\release\app-release.apk`

Mỗi ứng dụng PiperOS dùng một danh tính ký độc lập. Signing properties, keystore, chứng chỉ và lineage của SDK nằm ngoài Git tại `%USERPROFILE%\.android\PiperOS\SDK\`. AAR là thư viện, không phải APK, nên không có scheme ký APK; APK runtime của SDK được ký bằng lineage của SDK.
