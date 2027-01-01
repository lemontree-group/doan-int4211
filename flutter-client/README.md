# INT4211 – Flutter Client

Ứng dụng di động dành cho công nhân trong hệ thống quản lý và đăng ký suất ăn công nghiệp **INT4211 – Lemon Tree**.

Flutter Client cho phép công nhân đăng nhập, theo dõi thực đơn theo ngày, lựa chọn món ăn, đăng ký suất ăn, quản lý phiếu đăng ký, tra cứu mã QR, đánh giá suất ăn và gửi phản ánh đến hệ thống.

## 1. Giới thiệu

Flutter Client là một thành phần của hệ thống quản lý suất ăn công nghiệp INT4211, được phát triển bằng Flutter và Dart.

Ứng dụng giao tiếp với Backend thông qua RESTful API để xử lý dữ liệu tài khoản, thực đơn, đăng ký suất ăn, đánh giá và phản ánh.

**Đối tượng sử dụng:** Công nhân tại các nhà máy thuộc hệ thống.

**Phạm vi chức năng:**

- Đăng nhập và quản lý phiên đăng nhập.
- Xem thực đơn theo ngày.
- Lựa chọn món ăn thường và món chay.
- Đăng ký, cập nhật và hủy đăng ký suất ăn.
- Theo dõi danh sách và trạng thái phiếu đăng ký.
- Xem chi tiết phiếu và mã QR.
- Đánh giá suất ăn sau khi nhận.
- Gửi phản ánh đến hệ thống.
- Xem thông tin tài khoản và đăng xuất.

## 2. Công nghệ sử dụng

| Công nghệ / thư viện | Vai trò |
|---|---|
| Flutter | Phát triển giao diện ứng dụng di động |
| Dart | Ngôn ngữ lập trình |
| Material Design | Xây dựng giao diện người dùng |
| `http` | Gửi HTTP request đến Backend |
| `shared_preferences` | Lưu trữ token và thông tin phiên đăng nhập |
| `qr_flutter` | Hiển thị mã QR của phiếu đăng ký |
| `flutter_test` | Kiểm thử ứng dụng |
| `flutter_lints` | Kiểm tra chất lượng mã nguồn |

**Môi trường phát triển và kiểm thử:**

- Flutter SDK: 3.50.2
- Dart SDK: 3.14.2
- Android Emulator: Android 14 (API 34)

Phiên bản SDK Dart được khai báo trong `pubspec.yaml` là `^3.13.7`.

## 3. Cấu trúc thư mục

```text
flutter-client/
├── lib/
│   ├── main.dart
│   │
│   ├── screens/
│   │   ├── login_screen.dart
│   │   ├── main_navigation_screen.dart
│   │   ├── home_screen.dart
│   │   ├── menu_screen.dart
│   │   ├── registration_screen.dart
│   │   ├── registration_detail_screen.dart
│   │   ├── account_screen.dart
│   │   └── feedback_screen.dart
│   │
│   ├── services/
│   │   ├── api_client.dart
│   │   ├── auth_service.dart
│   │   ├── menu_service.dart
│   │   ├── registration_service.dart
│   │   ├── review_service.dart
│   │   └── feedback_service.dart
│   │
│   └── utils/
│       └── api_config.dart
│
├── test/
│   ├── services/
│   │   ├── api_client_test.dart
│   │   └── auth_service_test.dart
│   └── widget_test.dart
│
├── android/
├── ios/
├── linux/
├── macos/
├── windows/
├── web/
│
├── pubspec.yaml
├── pubspec.lock
└── README.md
```

### Vai trò các thành phần

**`screens/` – Giao diện**

Chứa các màn hình và thành phần giao diện phục vụ người dùng.

**`services/` – Xử lý nghiệp vụ và giao tiếp API**

- `ApiClient`: Xử lý HTTP request, response, timeout và lỗi API.
- `AuthService`: Đăng nhập, khôi phục phiên và đăng xuất.
- `MenuService`: Lấy dữ liệu thực đơn.
- `RegistrationService`: Xử lý đăng ký, cập nhật, hủy và tra cứu phiếu.
- `ReviewService`: Giao tiếp API đánh giá suất ăn.
- `FeedbackService`: Gửi phản ánh đến Backend.

**`utils/` – Cấu hình dùng chung**

Chứa cấu hình kết nối Backend và các đường dẫn API.

**`test/` – Kiểm thử**

Chứa các bài kiểm thử cho API Client, xác thực và giao diện.

## 4. Chức năng chính

### 4.1. Đăng nhập và quản lý phiên

- Đăng nhập bằng mã công nhân, mã nhà máy và mật khẩu.
- Chuẩn hóa mã công nhân theo mã nhà máy.
- Lưu token và thông tin người dùng bằng SharedPreferences.
- Khôi phục phiên đăng nhập thông qua API xác thực.
- Xử lý trường hợp token hết hạn hoặc không hợp lệ.
- Đăng xuất và xóa thông tin phiên trên thiết bị.

### 4.2. Trang chủ

- Hiển thị thông tin tổng quan dành cho công nhân.
- Điều hướng nhanh đến chức năng xem thực đơn.
- Hỗ trợ chuyển đến thực đơn của ngày hiện tại.

### 4.3. Xem thực đơn

- Xem thực đơn theo ngày.
- Lọc và chuyển đổi ngày cần xem.
- Hiển thị các món ăn thuộc nhóm THƯỜNG và CHAY.
- Hiển thị thông tin món ăn và cảnh báo dị ứng khi có dữ liệu.
- Hỗ trợ lựa chọn nhiều món ăn trong cùng một ngày.
- Hiển thị thông tin thời hạn đăng ký.

Ứng dụng công nhân không hiển thị giá món ăn hoặc giá suất ăn.

### 4.4. Đăng ký và quản lý suất ăn

- Đăng ký nhiều món ăn trong cùng một ngày.
- Quản lý một phiếu đăng ký cho mỗi ngày ăn.
- Cập nhật danh sách món ăn trên phiếu khi còn thời hạn.
- Hủy đăng ký khi đáp ứng điều kiện nghiệp vụ.
- Theo dõi trạng thái phiếu.
- Lọc phiếu theo trạng thái.
- Hiển thị thời điểm đăng ký ban đầu và thời điểm cập nhật danh sách món gần nhất.

### 4.5. Chi tiết phiếu và mã QR

- Xem thông tin chi tiết phiếu đăng ký.
- Hiển thị mã QR và mã phiếu.
- Xem danh sách món ăn đã đăng ký.
- Theo dõi lịch sử thay đổi trạng thái và thông tin phiếu.
- Hiển thị thời điểm đăng ký, cập nhật, hủy hoặc nhận suất ăn khi có dữ liệu.

### 4.6. Đánh giá suất ăn

- Chỉ cho phép đánh giá sau khi phiếu được xác nhận đã nhận suất ăn.
- Chấm điểm từ 1 đến 5 sao.
- Cho phép nhập nội dung nhận xét.
- Xem lại đánh giá đã gửi.
- Đồng bộ dữ liệu đánh giá thông qua Backend.

### 4.7. Gửi phản ánh

- Nhập nội dung phản ánh.
- Lựa chọn mức độ: thấp, trung bình, cao hoặc khẩn cấp.
- Kiểm tra nội dung trước khi gửi.
- Thông báo kết quả gửi phản ánh.

### 4.8. Tài khoản

- Hiển thị thông tin công nhân.
- Hiển thị mã công nhân, nhà máy, ca làm việc và vai trò khi có dữ liệu.
- Hướng dẫn sử dụng.
- Truy cập chức năng gửi phản ánh.
- Xem thông tin ứng dụng.
- Đăng xuất.

## 5. Kiến trúc ứng dụng

Ứng dụng tổ chức mã nguồn theo hướng phân tách giao diện, xử lý nghiệp vụ và giao tiếp API.

```text
┌──────────────────────────────┐
│          Screens             │
│  Login / Home / Menu / ...   │
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│          Services            │
│ Auth / Menu / Registration   │
│ Review / Feedback            │
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│           ApiClient          │
│ HTTP / JSON / Timeout / Error│
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│        Backend API           │
│       Node.js / Express      │
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│          Database            │
└──────────────────────────────┘
```

### Nguyên tắc tổ chức

- Giao diện không trực tiếp xử lý các request HTTP phức tạp.
- Các service chịu trách nhiệm giao tiếp với API tương ứng.
- `ApiClient` tập trung xử lý request, response và lỗi HTTP.
- Token xác thực được gửi trong header Authorization khi API yêu cầu.
- Cấu hình URL và endpoint được tập trung tại `ApiConfig`.

## 6. Kết nối Backend

### 6.1. Địa chỉ Backend

Backend hiện được cấu hình tại:

```text
https://doan-int4211-api.onrender.com
```

File cấu hình:

```text
lib/utils/api_config.dart
```

Các endpoint được khai báo:

| Hằng số | Endpoint | Chức năng |
|---|---|---|
| `workerLogin` | `/api/auth/worker/login` | Đăng nhập công nhân |
| `currentUser` | `/api/auth/me` | Lấy thông tin tài khoản hiện tại |
| `menus` | `/api/menus` | Lấy thực đơn |
| `registration` | `/api/registrations` | Quản lý phiếu đăng ký |
| `feedback` | `/api/feedback` | Gửi phản ánh |

Các API đánh giá và những API chi tiết khác được triển khai thông qua các service tương ứng.

### 6.2. Xác thực

Các API yêu cầu đăng nhập sử dụng JWT.

Header xác thực:

```http
Authorization: Bearer <access_token>
```

Token được lưu trữ cục bộ bằng SharedPreferences và được sử dụng trong các request cần xác thực.

### 6.3. Thay đổi địa chỉ Backend

Khi cần kết nối Backend ở môi trường khác, cập nhật:

```dart
static const String baseUrl = 'https://doan-int4211-api.onrender.com';
```

trong `lib/utils/api_config.dart`.

Đảm bảo Backend tương ứng đang hoạt động và có đầy đủ các endpoint mà ứng dụng sử dụng.

## 7. Hướng dẫn cài đặt

### 7.1. Yêu cầu môi trường

Cài đặt các công cụ:

- Flutter SDK.
- Dart SDK tương thích với phiên bản Flutter.
- Android Studio hoặc VS Code.
- Android SDK và Android Emulator, hoặc thiết bị Android thật.
- Git.

Kiểm tra môi trường:

```bash
flutter doctor
```

### 7.2. Clone dự án

```bash
git clone https://github.com/lemontree-group/doan-int4211.git
```

Di chuyển vào thư mục Flutter Client:

```bash
cd doan-int4211/flutter-client
```

### 7.3. Cài đặt thư viện

```bash
flutter pub get
```

### 7.4. Kiểm tra thiết bị

```bash
flutter devices
```

Đảm bảo emulator hoặc thiết bị Android đã được kết nối.

## 8. Chạy ứng dụng

Chạy ứng dụng:

```bash
flutter run
```

Nếu có nhiều thiết bị, chỉ định thiết bị cần chạy:

```bash
flutter run -d <device_id>
```

Kiểm tra danh sách thiết bị bằng:

```bash
flutter devices
```

## 9. Kiểm thử và phân tích mã nguồn

### 9.1. Phân tích mã nguồn

```bash
flutter analyze
```

### 9.2. Chạy toàn bộ kiểm thử

```bash
flutter test
```

### 9.3. Chạy một nhóm kiểm thử

Kiểm thử API Client:

```bash
flutter test test/services/api_client_test.dart
```

Kiểm thử xác thực:

```bash
flutter test test/services/auth_service_test.dart
```

Các kiểm thử hiện có tập trung vào:

- HTTP GET, POST, PUT, DELETE.
- Gửi header và JSON body.
- Giải mã JSON response.
- Xử lý HTTP 204.
- Xử lý lỗi HTTP 400, 401, 403, 429 và 500.
- Xử lý timeout và response không hợp lệ.
- Đăng nhập và lưu phiên.
- Khôi phục phiên đăng nhập.
- Xóa phiên khi token không hợp lệ.
- Giữ phiên khi Backend gặp lỗi máy chủ.

## 10. Một số quy tắc nghiệp vụ quan trọng

| Nội dung | Quy tắc |
|---|---|
| Thời hạn đăng ký | Khóa trước ngày ăn 2 ngày, lúc 16:00 |
| Múi giờ | Asia/Ho_Chi_Minh |
| Lựa chọn món | Có thể chọn nhiều món trong một ngày |
| Phiếu đăng ký | Một phiếu cho mỗi ngày ăn |
| Cập nhật món | Chỉ thực hiện khi còn thời hạn và phiếu hợp lệ |
| Hủy đăng ký | Phụ thuộc trạng thái và thời hạn cho phép |
| Đánh giá | Chỉ sau khi đã nhận suất ăn |
| Giá suất ăn | Không hiển thị trong Flutter Client |

Khi đăng ký lại một phiếu đã hủy, Backend xử lý khôi phục phiếu cũ, giữ nguyên mã phiếu và mã QR, đồng thời ghi nhận lịch sử thay đổi. Flutter Client sử dụng API đăng ký để thực hiện luồng này.

Các quy tắc về xác nhận nhận suất ăn, điều chỉnh xác nhận và quản lý nhà máy thuộc phạm vi nghiệp vụ Backend và ứng dụng quản trị tương ứng.

## 11. Phạm vi phát triển

Flutter Client phụ trách trải nghiệm sử dụng của công nhân.

Các chức năng quản trị nhà máy, quản lý tài khoản, quản lý thực đơn ở phía quản trị, xác nhận nhận suất ăn và báo cáo quản lý thuộc phạm vi các thành phần khác của hệ thống INT4211.

Việc trao đổi dữ liệu giữa Flutter Client và Backend được thực hiện thông qua API thống nhất.

## 12. Thông tin dự án và thành viên phụ trách

- **Tên dự án:** Hệ thống quản lý suất ăn công nghiệp INT4211.
- **Nhóm phát triển:** Lemon Tree.
- **Thành phần:** Flutter Client.
- **Nền tảng:** Flutter / Dart.
- **Repository:** https://github.com/lemontree-group/doan-int4211

### Thành viên phụ trách Flutter Client

- **Họ và tên:** Nguyễn Thị Hồng Thắm.
- **GitHub:** [HTham326](https://github.com/HTham326).
- **Vai trò:** Thành viên 4 – Flutter Client.
- **Phạm vi phụ trách:** Phát triển giao diện và chức năng ứng dụng di động dành cho công nhân; tích hợp RESTful API với Backend; quản lý đăng nhập, thực đơn, đăng ký suất ăn, mã QR, đánh giá và phản ánh; kiểm thử và hoàn thiện ứng dụng.
---

*Tài liệu mô tả phần Flutter Client theo cấu trúc và chức năng hiện tại của dự án. Khi API, cấu trúc mã nguồn hoặc nghiệp vụ thay đổi, README cần được cập nhật tương ứng.*