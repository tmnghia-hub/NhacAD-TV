# NhacAD-TV

Ứng dụng nghe nhạc từ Google Drive cho Android TV và điện thoại Android (Jetpack Compose, Media3, Hilt).

## Build

- CI (`.github/workflows/android.yml`) build **release** (R8 + baseline profile) và đăng lên GitHub Releases.
- Local: sao chép `local.properties.example` thành `local.properties`, rồi chạy `./gradlew assembleRelease`.
- Nếu bản release bị crash do R8, tạm đặt `isMinifyEnabled = false` trong `app/build.gradle.kts`
  và dùng file `mapping.txt` (artifact `r8-mapping` của CI) để giải mã stacktrace.

## Lưu ý hiệu năng

- Tiến độ phát (`PlaybackProgress`) tách khỏi `PlaybackState`; chỉ thanh tiến độ / lời bài hát / hẹn giờ đọc nó.
- Danh sách bài Drive lưu ở `filesDir/drive_tracks_v1.json`, không nằm trong DataStore.
- Tìm kiếm dùng chỉ mục đã bỏ dấu sẵn + debounce.
