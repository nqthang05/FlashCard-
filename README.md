# Sổ Tay Từ Vựng (Offline-First, Kiểu Sổ Tay Ô Ly)

Ứng dụng Android native học từ vựng đa ngôn ngữ, dung lượng nhẹ, chạy hoàn toàn offline (chỉ gọi mạng khi người dùng chủ động bật tải ảnh từ URL hoặc bấm tạo ảnh AI).

## Tính năng chính

- **Giao diện Sổ tay ô ly dịu mắt (Soft Paper Grid):** Hỗ trợ Light Mode (mặc định) và Soft Dark Mode, lưới giấy ô vuông `20.dp`, viền nét bút mảnh, bóng phẳng kiểu sổ tay, điều hướng Bottom Bar 4 tab (`Trang chủ`, `Ôn tập`, `Nhập file`, `Cài đặt`).
- **Đa Project / Đa ngôn ngữ:** Tạo không giới hạn Project độc lập (`EN`, `ZH`, `JA`, `KO`, tùy chỉnh `targetLang` & `ttsCode`), theo dõi Streak và thống kê học tập riêng.
- **Flashcard 3D & TTS:** Hiệu ứng lật thẻ 3D, vuốt ngang chuyển thẻ, chế độ `Từ vựng` / `Ví dụ`, đảo chiều `EN ↔ VI`, `Tự động`, `Xáo trộn`, `Ẩn/Hiện ảnh`, đọc phát âm bằng `TextToSpeech` (tốc độ `0.75x / 1.0x / 1.25x`).
- **Thuật toán SRS SM-2 cải tiến:** 4 mức đánh giá **Quên (`10p`)** • **Khó (`12g` / `×1.2`)** • **Nhớ (`1n → 3n → interval×EF`)** • **Dễ (`4n` / `×EF×1.3`)**, hoặc chế độ học nhanh 2 nút `Chưa thuộc / Đã thuộc`.
- **6 chế độ học & Liên kết ngược về SRS:**
  1. Flashcard
  2. Trắc nghiệm (MCQ)
  3. Gõ từ (gợi ý chữ đầu + TTS)
  4. Điền từ (Word Bank + `form_hint` + nhiều đáp án cách nhau bởi `/`)
  5. Gõ lặp 3x (giảm dần gợi ý: đủ chữ → chữ đầu → chỉ hiện nghĩa)
  6. Tự đặt câu (lưu `userSentence` + đọc bằng TTS)
  - Làm sai câu Trắc nghiệm / Điền từ / Gõ từ sẽ tự động tìm `vocab_card` khớp `baseWord` trong cùng bài học và gắn `isHardFlagged = true` + `nextReviewAt = now`.
- **Import `.xlsx` / `.csv` / `.zip` siêu nhẹ (KHÔNG dùng Apache POI):**
  - Tự viết parser OOXML bằng `ZipInputStream` + `XmlPullParser`.
  - Hỗ trợ file `.csv` (UTF-8 / UTF-8 BOM), `.xlsx` tối giản 2 cột hoặc chuẩn 2 sheet (`vocab` & `exercises`), và `.zip` kèm thư mục `images/`.
  - **Bóc tách ảnh nhúng** trong Excel/WPS/LibreOffice (`xl/drawings/` → `xl/media/`, `twoCellAnchor` theo tâm dọc, `oneCellAnchor` theo `fromRow`) và best-effort ảnh *Place in Cell* (Excel 365 `xl/richData/`).
  - Màn xem trước (Preview), chọn sheet, ghép cột thủ công, gắn ảnh chưa khớp thủ công, kiểm tra trùng **chỉ trong cùng 1 `lesson`** (`Bỏ qua` / `Ghi đè` / `Gộp nghĩa`), và nút **Xuất file `.xlsx` mẫu 2 sheet**.
- **Ảnh minh họa & AI tùy chọn:** Mọi ảnh cục bộ (từ Excel, Photo Picker, URL hoặc AI) đều tự nén sang **WebP (`<= 640px`, chất lượng `80%`)** lưu trong `filesDir/images/`. API Key AI mã hóa bằng **Android Keystore (AES-256-GCM)**, hỗ trợ OpenAI Images và Gemini Imagen REST (tạo theo yêu cầu hoặc hàng loạt có nút Dừng).
- **Thông báo học ngắt quãng & Backup `.zip`:** `AlarmManager` + `BootReceiver` + Deep link mở thẳng tab Ôn tập của đúng Project, nút *Gửi thông báo thử*. Xuất/khôi phục toàn bộ 8 bảng Room kèm thư mục ảnh WebP và công cụ dọn cache ảnh thừa.

## Công nghệ & Cấu trúc

- **Stack:** Kotlin • Jetpack Compose (Material 3) • Compose BOM `2025.12.00` • AGP `9.1.1` • Gradle `9.3.1` • KSP `2.3.6` • Room `2.7.2` • DataStore `1.1.7` • `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`.
- **Kiến trúc:** MVVM + Repository
  - `data/`: `local/` (Room 8 bảng, DAO, DB), `parser/` (OOXML `.xlsx`/`.csv`/`.zip` + writer mẫu), `media/` (nén WebP + AI generator), `prefs/` (DataStore + Android Keystore), `backup/` (Backup/Restore `.zip`), `tts/`, `repository/`.
  - `domain/`: `model/`, `srs/` (`SrsScheduler`), `exercise/` (`ExerciseGenerator`, `AnswerMatcher`), `validation/`.
  - `ui/`: `theme/`, `components/`, `navigation/`, `screens/` (`onboarding`, `home`, `deck`, `flashcard`, `study`, `review`, `importdata`, `settings`).
  - `notification/`: `NotificationHelper`, `ReminderScheduler`, `ReminderReceiver`, `BootReceiver`.

### Dung lượng APK tham khảo
- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk` (~`12.99 MB`)
- **Release APK (R8 minify + shrink resources):** `app/build/outputs/apk/release/app-release-unsigned.apk` (~`1.55 MB`)

## Yêu cầu môi trường & Thư viện cần cài (chạy trên mọi máy)

Nếu copy/clone dự án sang máy tính khác (Windows / macOS / Linux), hãy chuẩn bị các thành phần sau:

### 1. Phần mềm bắt buộc
| Thành phần | Phiên bản khuyến nghị | Ghi chú |
|---|---|---|
| **Android Studio** | Bản ổn định mới nhất hỗ trợ **AGP `9.1.1`** (2025/2026+) | Tích hợp sẵn JetBrains Runtime (JDK) và SDK Manager |
| **JDK** | **JDK 17 trở lên** (đã test tốt với **JDK 25**) | Có thể dùng JDK tích hợp sẵn trong Android Studio (`jbr`) |
| **Gradle** | **`9.3.1`** (khai báo trong `gradle/wrapper/gradle-wrapper.properties`) | Dùng khi build bằng dòng lệnh hoặc tạo Gradle wrapper |
| **Kết nối Internet** | Cần cho **lần Sync / build đầu tiên** | Để Gradle tự tải thư viện AndroidX, Compose, Room, KSP, DataStore |

### 2. Thành phần Android SDK cần cài (*Android Studio → Settings → Languages & Frameworks → Android SDK*)
- **SDK Platforms:**
  - `Android 16.0 (API 36)` (`compileSdk = 36`, `targetSdk = 36`)
- **SDK Tools:**
  - `Android SDK Build-Tools` (`36.0.0` hoặc `36.1.0`)
  - `Android SDK Platform-Tools` (chứa `adb`)
  - `Android Emulator` (nếu test trên máy ảo)
  - `Google USB Driver` (trên Windows, nếu test bằng máy thật qua cáp USB)

### 3. Thư viện của dự án (Gradle tự tải — KHÔNG cần cài thủ công)
Toàn bộ thư viện đã khai báo tập trung trong `gradle/libs.versions.toml` và `app/build.gradle.kts`, Gradle sẽ tự tải về ở lần Sync đầu tiên:
- **Android Gradle Plugin (AGP):** `9.1.1` (built-in Kotlin)
- **Kotlin Compose Compiler Plugin:** `2.2.10`
- **KSP:** `2.3.6`
- **Jetpack Compose BOM:** `2025.12.00` (`ui`, `foundation`, `material3`, `ui-tooling-preview`)
- **AndroidX Core / Activity / Lifecycle / Navigation:** `core-ktx:1.16.0`, `activity-compose:1.10.1`, `lifecycle:2.9.1`, `navigation-compose:2.9.1`
- **Room:** `2.7.2` (`room-runtime`, `room-ktx`, `room-compiler` qua KSP)
- **DataStore Preferences:** `1.1.7`
- **Kotlinx Coroutines Android:** `1.10.2`

*(Không dùng Apache POI, không dùng `material-icons-extended`, không cần cài thư viện bên ngoài nào khác.)*

## Hướng dẫn cài đặt & chạy trên máy mới

### Bước 1: Mở dự án & cấu hình `local.properties`
1. Copy/clone thư mục dự án về máy mới.
2. **Xóa hoặc cập nhật file `local.properties`** (file này chứa đường dẫn SDK riêng của từng máy). Android Studio sẽ tự tạo lại khi mở dự án, hoặc bạn tự tạo file `local.properties` tại thư mục gốc:
   - **Windows:**
     ```properties
     sdk.dir=C:\\Users\\<TEN_USER>\\AppData\\Local\\Android\\Sdk
     ```
     *(Escape dấu `\\` hoặc dùng dấu `/` như `C:/Users/<TEN_USER>/AppData/Local/Android/Sdk`.)*
   - **macOS:**
     ```properties
     sdk.dir=/Users/<TEN_USER>/Library/Android/sdk
     ```
   - **Linux:**
     ```properties
     sdk.dir=/home/<TEN_USER>/Android/Sdk
     ```
3. Mở **Android Studio → Open** → chọn thư mục gốc dự án → chọn **Trust Project** nếu được hỏi.

### Bước 2: Thiết lập Gradle & tải thư viện
1. Vào **File → Settings → Build, Execution, Deployment → Build Tools → Gradle** (macOS: *Android Studio → Settings...*):
   - **Gradle JDK:** chọn JDK 17+ (hoặc *Embedded JDK / jbr* đi kèm Android Studio).
   - **Use Gradle from:** mặc định chọn **'gradle-wrapper.properties' file**.
     - *Lưu ý:* Nếu repo trên máy mới chưa có `gradle-wrapper.jar` / `gradlew`, hãy chọn **Specified location** trỏ tới thư mục cài Gradle `9.3.1` trên máy đó, **hoặc** tạo wrapper một lần (xem Bước 4).
2. Nhấn **Sync Project with Gradle Files** (biểu tượng con voi góc trên phải) và đảm bảo máy đang có mạng để Gradle tải đầy đủ thư viện về cache (`~/.gradle/caches`).
3. Sau khi Sync xong lần đầu, các lần build sau có thể thêm `--offline` để chạy nhanh khi không có mạng.

### Bước 3: Chọn thiết bị & chạy ứng dụng
- **Máy ảo (Emulator):** Mở **Device Manager** → tạo/khởi động máy ảo Android **8.0+** (`minSdk = 26`; khuyến nghị **Android 13/14+** để test đầy đủ quyền thông báo `POST_NOTIFICATIONS` và Photo Picker).
- **Máy thật Android:** Bật **Tùy chọn nhà phát triển** → bật **Gỡ lỗi USB (USB Debugging)** → cắm cáp USB → cho phép gỡ lỗi trên màn hình điện thoại → chọn thiết bị trên thanh công cụ.
- Nhấn **Run** (`Shift + F10`, biểu tượng tam giác xanh).

### Bước 4: Build bằng dòng lệnh (Windows / macOS / Linux)

#### Tạo Gradle Wrapper (khuyến nghị làm 1 lần khi chia sẻ repo sang máy khác)
Nếu trên máy đã cài sẵn lệnh `gradle` (`9.3.1`):
```bash
gradle wrapper --gradle-version 9.3.1
```

#### Build APK Debug & Release
- **Nếu đã có `gradlew` / `gradlew.bat`:**
  ```powershell
  # Windows (PowerShell)
  .\gradlew.bat assembleDebug
  .\gradlew.bat assembleRelease
  ```
  ```bash
  # macOS / Linux
  chmod +x gradlew
  ./gradlew assembleDebug
  ./gradlew assembleRelease
  ```
- **Nếu dùng trực tiếp lệnh `gradle` `9.3.1` đã cài trên máy:**
  ```bash
  gradle assembleDebug --no-daemon
  gradle assembleRelease --no-daemon
  ```

#### Cài nhanh APK Debug qua `adb`
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> Bản `app-release-unsigned.apk` cần được ký bằng keystore trước khi cài đặt hoặc phát hành (*Android Studio → Build → Generate Signed App Bundle / APK*).

## Ghi chú cấu hình máy phát triển hiện tại (tham khảo)
- Thư mục dự án: `D:\APP Eng Plashcash`
- SDK: `E:\Android SDK` (đã ghi sẵn trong `local.properties`)
- JDK: `E:\JDK` (JDK `25.0.2`)
- Gradle `9.3.1` đã tải sẵn:
  ```powershell
  & "C:\Users\ThangPro\.gradle\wrapper\dists\gradle-9.3.1-bin\23ovyewtku6u96viwx3xl3oks\gradle-9.3.1\bin\gradle.bat" assembleDebug --no-daemon
  ```

## Xử lý lỗi thường gặp khi chạy trên máy khác

| Lỗi thường gặp | Nguyên nhân | Cách xử lý |
|---|---|---|
| `SDK location not found` | Chưa có hoặc sai đường dẫn trong `local.properties` | Cập nhật `sdk.dir=...` trỏ đúng thư mục Android SDK trên máy mới hoặc mở lại bằng Android Studio để tự sinh |
| `Unsupported Gradle / AGP version` | Android Studio quá cũ chưa hỗ trợ AGP `9.1.1` | Cập nhật Android Studio lên bản mới nhất, hoặc hạ `agp` trong `gradle/libs.versions.toml` và `distributionUrl` trong `gradle/wrapper/gradle-wrapper.properties` cho khớp |
| `Could not find gradle-wrapper.jar` | Chưa sinh file wrapper trong dự án | Chọn **Specified location** trỏ tới Gradle `9.3.1` trong Android Studio, hoặc chạy `gradle wrapper --gradle-version 9.3.1` |
| `No cached version ... available for offline mode` | Chưa tải đủ thư viện (đặc biệt `lintVitalAnalyzeRelease`) | Tắt chế độ **Offline Work** trong Gradle settings / bỏ cờ `--offline` rồi build lại khi có mạng |
| `JAVA_HOME is not set` hoặc lỗi phiên bản Java | Thiếu JDK 17+ hoặc trỏ sai JDK cũ (Java 8/11) | Trỏ `JAVA_HOME` và **Gradle JDK** sang JDK 17–25 (hoặc JDK đi kèm Android Studio) |
| App không hiện thông báo trên máy thật | Chưa cấp quyền `POST_NOTIFICATIONS` (Android 13+) hoặc bị tối ưu pin | Vào *Cài đặt → Thông báo* bấm *Gửi thông báo thử* để cấp quyền; trên Xiaomi/Oppo/Samsung/Vivo bật *Không hạn chế pin* & *Tự khởi chạy* |

## Checklist test nhanh tính năng

1. **Onboarding & Trang chủ:** Tạo Project mới (VD: `Tiếng Anh TOEIC`), tick tùy chọn tạo kèm bộ thẻ mẫu 3 từ → kiểm tra dropdown đổi Project, Streak, danh sách bộ thẻ.
2. **Flashcard 3D & TTS:** Mở bộ thẻ `Day 01 — Làm quen` → **Học Flashcard** → thử lật thẻ, vuốt ngang trái/phải, bấm loa TTS, đổi `Từ vựng / Ví dụ`, `EN → VI / VI → EN`, `Xáo trộn`, `Tự động`, và bật/tắt `Chế độ Học nhanh` ↔ `4 nút SRS`.
3. **Thêm/Sửa thẻ & Ảnh WebP:** Trong màn Chi tiết bộ thẻ → **Thêm từ** → chọn ảnh từ thư viện → kiểm tra ảnh hiển thị ở mặt trước thẻ.
4. **Import `.xlsx` mẫu có ảnh nhúng:** Vào tab **Nhập file** → bấm **Xuất file .xlsx mẫu (2 sheet chuẩn)** → mở bằng Excel/WPS/Google Sheets và chèn thử ảnh vào cột ảnh → quay lại app chọn file → kiểm tra Preview, ghép cột, gắn ảnh chưa khớp và bấm **Xác nhận nhập**.
5. **6 Chế độ học & Phạt SRS:** Luyện lần lượt **Trắc nghiệm → Điền từ (Word Bank) → Gõ từ → Gõ lặp 3x → Tự đặt câu**. Cố tình làm sai 1 câu ở Trắc nghiệm/Điền từ → quay lại tab **Ôn tập** kiểm tra từ đó đã bị gắn cờ cần ôn sớm.
6. **Cài đặt, Thông báo & Backup ZIP:** Vào tab **Cài đặt** → bật **Chế độ tối dịu mắt**, đổi tốc độ TTS, bấm **Gửi thông báo thử** (chạm vào thông báo để kiểm tra deep link về tab Ôn tập), thử **Xuất Backup `.zip`** và **Xóa cache ảnh không dùng**.
