# Backend API

Backend của hệ thống quản lý suất ăn, xây dựng bằng Node.js, Express và PostgreSQL.

## Công nghệ

- Node.js, Express
- PostgreSQL, kết nối qua `pg`
- JWT để xác thực; `bcrypt` để xử lý mật khẩu
- `cors` và `dotenv`

## Cấu trúc thư mục

```text
backend/
├── server.js                    # Nạp cấu hình và khởi chạy HTTP server
├── package.json                 # Dependencies và lệnh chạy
├── .env.example                 # Mẫu biến môi trường
├── generate-password-hash.js    # Tiện ích tạo password hash
├── src/
│   ├── app.js                   # Khởi tạo Express, middleware và mount API
│   ├── config/
│   │   └── db.js                # PostgreSQL connection pool
│   ├── controllers/             # Nhận request, trả response
│   ├── middleware/              # JWT, phân quyền, xử lý 404 và lỗi
│   ├── routes/                  # Khai báo endpoint và middleware truy cập
│   └── services/                # Nghiệp vụ và truy vấn dữ liệu
└── test/                        # Các bài kiểm thử backend
```

Các controller/service hiện có: xác thực, thực đơn, đăng ký suất ăn, phiếu ăn, tài khoản, nhà máy, ca ăn, món ăn, định mức, báo cáo, đánh giá, phản ánh và thông báo.

Định nghĩa dữ liệu và script SQL nằm ở thư mục `../database/` của repository, gồm `schema.sql`, `seed.sql`, `queries_admin.sql` và `notifications.sql`.

## Cài đặt và chạy

Yêu cầu Node.js và một PostgreSQL database đã được cấu hình.

```powershell
cd backend
npm install
Copy-Item .env.example .env
```

Điền các giá trị phù hợp vào `.env`, sau đó chạy:

```powershell
npm run dev
```

Chạy chế độ thông thường bằng `npm start`. Mặc định server chạy tại `http://localhost:3000`; có thể đổi cổng bằng biến `PORT`.

## Cấu hình môi trường

| Biến | Bắt buộc | Ý nghĩa |
| --- | --- | --- |
| `PORT` | Không | Cổng HTTP; mặc định `3000`. |
| `DATABASE_URL` | Có | PostgreSQL connection string. |
| `JWT_SECRET` | Có | Secret dùng ký và xác minh JWT. |
| `JWT_EXPIRES_IN` | Không | Thời hạn JWT; mặc định `1d`. |

Không commit `.env` hoặc đưa credentials vào tài liệu/mã nguồn. Kết nối database local dùng SSL tắt; kết nối không local được cấu hình SSL.

## API

Tất cả endpoint dùng tiền tố `/api`. Endpoint được bảo vệ yêu cầu header:

```http
Authorization: Bearer <token>
```

Vai trò được dùng trong token và middleware:

- `CONG_NHAN`: công nhân.
- `NHAN_VIEN_CAN_TIN`: nhân viên căn tin.
- `QUAN_LY_NHA_MAY`: quản lý nhà máy.
- `QUAN_TRI_HE_THONG`: quản trị hệ thống.

### Kiểm tra trạng thái

| Method | Endpoint | Quyền | Chức năng |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Công khai | Kiểm tra backend đang hoạt động. |

### Xác thực — `/api/auth`

| Method | Endpoint | Quyền | Chức năng |
| --- | --- | --- | --- |
| `POST` | `/worker/login` | Công khai | Đăng nhập công nhân. |
| `POST` | `/staff/login` | Công khai | Đăng nhập nhân viên/quản lý. |
| `PATCH`, `PUT` | `/worker/change-password` | Công nhân | Đổi mật khẩu. |
| `PATCH`, `PUT` | `/worker/password` | Công nhân | Alias đổi mật khẩu. |
| `GET` | `/me` | Đã đăng nhập | Lấy thông tin người dùng trong token. |
| `GET` | `/admin-only` | Quản trị hệ thống | Kiểm tra quyền quản trị hệ thống. |

### Thực đơn — `/api/menus`

| Method | Endpoint | Quyền | Chức năng |
| --- | --- | --- | --- |
| `GET` | `/` | Công nhân | Xem thực đơn. |

### Đăng ký suất ăn — `/api/registrations`

Toàn bộ endpoint yêu cầu tài khoản công nhân.

| Method | Endpoint | Chức năng |
| --- | --- | --- |
| `POST` | `/` | Tạo đăng ký suất ăn. |
| `GET` | `/` | Xem danh sách đăng ký. |
| `GET` | `/:id` | Xem chi tiết đăng ký. |
| `PUT` | `/:id/items` | Cập nhật danh sách món trong đăng ký. |
| `DELETE` | `/:id` | Hủy đăng ký. |
| `POST` | `/:id/restore` | Khôi phục đăng ký đã hủy. |

### Phiếu ăn — `/api/receipts`

Các endpoint yêu cầu đăng nhập. Tra cứu dành cho nhân viên căn tin hoặc quản lý nhà máy; xác nhận dành cho nhân viên căn tin; điều chỉnh xác nhận dành cho quản lý nhà máy.

| Method | Endpoint | Chức năng |
| --- | --- | --- |
| `GET` | `/lookup` | Tra cứu phiếu. |
| `POST` | `/:id/confirm` | Xác nhận đã nhận suất ăn. |
| `POST` | `/:id/adjustment` | Điều chỉnh xác nhận phiếu. |

### Quản trị — yêu cầu đăng nhập

| Nhóm endpoint | Quyền | Các endpoint |
| --- | --- | --- |
| `/api/admin/accounts` | Quản trị hệ thống hoặc quản lý nhà máy | `GET /`, `POST /`, `GET /:id`, `PUT /:id`, `DELETE /:id`, `PATCH /:id/password` |
| `/api/admin/menus` | Quản trị hệ thống hoặc quản lý nhà máy | `GET /`, `POST /`, `GET /:id`, `PUT /:id`, `DELETE /:id` |
| `/api/admin/factories` | Quản trị hệ thống | `GET /`, `POST /`, `GET /:id`, `PUT /:id`, `DELETE /:id` |
| `/api/admin/shifts` | Quản trị hệ thống hoặc quản lý nhà máy | `GET /`, `POST /`, `GET /:id`, `PUT /:id`, `DELETE /:id` |
| `/api/admin/dishes` | Quản trị hệ thống | `GET /`, `POST /`, `GET /:id`, `PUT /:id`, `DELETE /:id` |
| `/api/admin/norms` | Quản trị hệ thống | `GET /`, `POST /`, `GET /:monAnId`, `PUT /:monAnId/:nguyenLieu`, `DELETE /:monAnId/:nguyenLieu` |

### Báo cáo — `/api/reports`

Yêu cầu tài khoản quản lý nhà máy hoặc quản trị hệ thống.

| Method | Endpoint | Chức năng |
| --- | --- | --- |
| `GET` | `/summary` | Xem báo cáo tổng hợp. |
| `GET` | `/ingredients` | Xem tổng hợp nguyên liệu. |

### Đánh giá — `/api/reviews`

| Method | Endpoint | Quyền | Chức năng |
| --- | --- | --- | --- |
| `POST` | `/` | Công nhân | Gửi đánh giá. |
| `GET` | `/my` | Công nhân | Xem đánh giá của mình. |
| `GET` | `/` | Quản lý nhà máy hoặc quản trị hệ thống | Xem các đánh giá. |
| `GET` | `/summary` | Quản lý nhà máy hoặc quản trị hệ thống | Xem tổng hợp đánh giá. |

### Phản ánh — `/api/feedback`

| Method | Endpoint | Quyền | Chức năng |
| --- | --- | --- | --- |
| `POST` | `/` | Công nhân | Gửi phản ánh. |
| `GET` | `/` | Quản lý nhà máy hoặc quản trị hệ thống | Xem phản ánh. |
| `PATCH` | `/:id/status` | Quản lý nhà máy hoặc quản trị hệ thống | Cập nhật trạng thái phản ánh. |
| `PATCH` | `/:id` | Quản lý nhà máy hoặc quản trị hệ thống | Alias cập nhật trạng thái. |
| `PUT` | `/:id/status` | Quản lý nhà máy hoặc quản trị hệ thống | Alias cập nhật trạng thái. |

### Thông báo — `/api/notifications`

Các endpoint dưới đây yêu cầu đăng nhập. API tương tự cũng được mount tại `/api/thong-bao`.

| Method | Endpoint | Quyền | Chức năng |
| --- | --- | --- | --- |
| `GET` | `/` | Đã đăng nhập | Lấy thông báo. |
| `POST` | `/` | Quản lý nhà máy hoặc quản trị hệ thống | Tạo thông báo. |
| `PATCH` | `/read-all` | Đã đăng nhập | Đánh dấu đã đọc tất cả thông báo. |
| `PATCH`, `PUT` | `/:id/read` | Đã đăng nhập | Đánh dấu một thông báo đã đọc. |

## Phản hồi và lỗi

Các API thường trả JSON có trường `success`, kèm `message` và/hoặc `data`. Middleware xác thực trả `401` khi thiếu hoặc token không hợp lệ; middleware phân quyền trả `403` khi vai trò không đủ quyền. Đường dẫn không tồn tại trả `404`; lỗi không được xử lý trả `500` hoặc status code được chỉ định.

## Kiểm thử

Thư mục `test/` hiện có các bộ kiểm thử cho quản lý admin, thông báo và khôi phục đăng ký (`admin-management.test.js`, `notification.test.js`, `registration-restore.test.js`). `package.json` hiện chưa khai báo script test.

### Thành viên phụ trách Backend Node.js, Express, REST API

- **Họ và tên:** Lê Huỳnh Thành Đạt.
- **GitHub:** [haruestia0613-sudo](https://github.com/haruestia0613-sudo).
- **Vai trò:** Thành viên 2 - Backend Node.js, Express, REST API.
- **Phạm vi phụ trách:** Xây dựng Node.js/Express REST API; kết nối PostgreSQL bằng pg; đăng nhập JWT, mã hóa mật khẩu bcrypt, phân quyền; triển khai Render; xử lý quy tắc nghiệp vụ.

---
