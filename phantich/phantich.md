# PHÂN TÍCH NGHIỆP VỤ HỆ THỐNG ĐẶT SUẤT ĂN CÔNG NGHIỆP

> **Môn học:** INT4211  
> **Tên đề tài:** Hệ thống đặt suất ăn công nghiệp  
> **Phiên bản tài liệu:** 1.2  
> **Phạm vi:** Phân tích các luồng nghiệp vụ của Công nhân, Quản lý nhà máy và Quản trị hệ thống.

---

## 1. Mục đích và phạm vi tài liệu

Tài liệu này mô tả các luồng nghiệp vụ của hệ thống đặt suất ăn công nghiệp, được xây dựng dựa trên bốn tài liệu đầu vào:

1. `USECASE.mmd`: mô tả các tác nhân và các chức năng được mô hình hóa.
2. `ERD.mmd`: mô tả các thực thể dữ liệu, thuộc tính và mối quan hệ.
3. `schema(1).sql`: định nghĩa cấu trúc bảng, khóa chính, khóa ngoại, ràng buộc và chỉ mục trong PostgreSQL.
4. `seed(1).sql`: cung cấp dữ liệu mẫu về nhà máy, công nhân, tài khoản, món ăn, thực đơn, đăng ký suất ăn, đánh giá, phản ánh và định mức nguyên liệu.

Mục tiêu của tài liệu là làm rõ cách hệ thống cần vận hành, bao gồm:

- Ai là người thực hiện nghiệp vụ?
- Nghiệp vụ bắt đầu khi nào và cần những điều kiện gì?
- Người dùng thực hiện những thao tác nào?
- Hệ thống đọc, tạo hoặc cập nhật những dữ liệu nào?
- Hệ thống phản hồi như thế nào khi thao tác thành công?
- Những trường hợp ngoại lệ và lỗi cần được xử lý ra sao?

Tài liệu được sử dụng làm cơ sở để thống nhất nghiệp vụ, phân tích thiết kế, triển khai chức năng, kiểm thử và đánh giá mức độ hoàn thiện của hệ thống.

### 1.1. Quy ước về mức độ căn cứ

Để phân biệt giữa thông tin đã được xác định trong tài liệu nguồn và những nội dung cần nhóm thống nhất, tài liệu sử dụng các nhãn sau:

- **[ĐÃ CÓ TRONG TÀI LIỆU]:** Thông tin được thể hiện trực tiếp trong Use Case, ERD, SQL hoặc dữ liệu seed.
- **[SUY RA TỪ MÔ HÌNH]:** Quy tắc nghiệp vụ được suy ra từ cấu trúc dữ liệu, quan hệ hoặc ràng buộc hiện có. Nhóm cần xác nhận trước khi xem đây là quy tắc chính thức.
- **[CẦN THỐNG NHẤT/BỔ SUNG]:** Nội dung chưa được mô tả đầy đủ trong tài liệu nguồn, cần nhóm đưa ra quyết định nghiệp vụ hoặc bổ sung thiết kế.

**Nguyên tắc sử dụng:** Việc một nghiệp vụ được mô tả trong tài liệu này không đồng nghĩa nghiệp vụ đó đã được lập trình hoàn chỉnh. Khi đánh giá mức độ triển khai, cần đối chiếu riêng với mã nguồn Backend, Android Admin và Flutter Client.

### 1.2. Phạm vi chức năng theo tác nhân

| Tác nhân | Nhóm nghiệp vụ | Chức năng |
|---|---|---|
| Công nhân | Tài khoản và tra cứu | Đăng nhập; xem thực đơn; tra cứu lịch sử đăng ký; xem mã QR |
| Công nhân | Đặt suất ăn | Đăng ký suất ăn; hủy đăng ký suất ăn |
| Công nhân | Chất lượng dịch vụ | Đánh giá suất ăn; gửi phản ánh; xem trạng thái phản ánh |
| Quản lý nhà máy | Danh mục và nhân sự | Quản lý công nhân; quản lý món ăn |
| Quản lý nhà máy | Lập kế hoạch suất ăn | Quản lý menu |
| Quản lý nhà máy | Vận hành phục vụ | Theo dõi đăng ký suất ăn; quét mã QR và xác nhận nhận suất ăn |
| Quản lý nhà máy | Chăm sóc người dùng | Quản lý phản ánh; xem đánh giá suất ăn |
| Quản lý nhà máy | Báo cáo | Thống kê suất ăn; xuất báo cáo nhà máy |
| Quản trị hệ thống | Quản trị nền tảng | Quản lý nhà máy; quản lý tài khoản; phân quyền |
| Quản trị hệ thống | Giám sát | Xem báo cáo toàn hệ thống; theo dõi hoạt động hệ thống |

**Lưu ý:** Bảng trên thể hiện phạm vi chức năng được mô hình hóa theo Use Case. Các thao tác chi tiết, quyền truy cập và mức độ hoàn thiện thực tế cần được xác nhận bằng mã nguồn và thiết kế phân quyền.

---

## 2. Tổng quan nghiệp vụ và nguyên tắc vận hành

### 2.1. Mục tiêu nghiệp vụ

Hệ thống hỗ trợ tổ chức quy trình đăng ký, chuẩn bị và cấp phát suất ăn cho công nhân theo từng nhà máy và từng ngày áp dụng.

Quy trình nghiệp vụ chính gồm:

1. Quản trị hệ thống thiết lập thông tin nhà máy và tài khoản quản lý.
2. Quản lý nhà máy quản lý dữ liệu công nhân, danh mục món ăn và thực đơn.
3. Công nhân đăng nhập để xem thực đơn của nhà máy mình.
4. Công nhân lựa chọn loại suất ăn và đăng ký trước thời điểm chốt.
5. Hệ thống ghi nhận đăng ký và cấp mã QR tương ứng.
6. Quản lý nhà máy theo dõi số lượng đăng ký để chuẩn bị suất ăn.
7. Khi công nhân đến nhận suất, người có quyền cấp phát kiểm tra mã QR và xác nhận trạng thái đã nhận.
8. Công nhân có thể gửi đánh giá hoặc phản ánh về chất lượng suất ăn và quá trình phục vụ.
9. Quản lý nhà máy tiếp nhận, xử lý phản ánh, xem đánh giá và theo dõi số liệu vận hành.
10. Quản trị hệ thống quản lý dữ liệu và theo dõi hoạt động trên phạm vi toàn hệ thống.

### 2.2. Các nguyên tắc nghiệp vụ nền tảng

| Mã | Nguyên tắc | Căn cứ/ghi chú |
|---|---|---|
| BR-01 | Mỗi công nhân thuộc một nhà máy. | [ĐÃ CÓ TRONG TÀI LIỆU] `cong_nhan.ma_nha_may` là khóa ngoại tới `nha_may`. |
| BR-02 | Mã công nhân không được trùng trong cùng một nhà máy. | [ĐÃ CÓ TRONG TÀI LIỆU] Ràng buộc UNIQUE (`ma_nha_may`, `ma_cong_nhan`). |
| BR-03 | Một nhà máy có thể có nhiều menu ở các ngày áp dụng khác nhau. | [ĐÃ CÓ TRONG TÀI LIỆU] Quan hệ giữa `nha_may` và `menu`. |
| BR-04 | Trong cùng một nhà máy, mỗi ngày áp dụng chỉ có tối đa một menu. | [ĐÃ CÓ TRONG TÀI LIỆU] Ràng buộc UNIQUE (`ma_nha_may`, `ngay_ap_dung`). |
| BR-05 | Một menu có thể chứa nhiều món ăn và một món ăn có thể xuất hiện trong nhiều menu. | [ĐÃ CÓ TRONG TÀI LIỆU] Quan hệ nhiều-nhiều thông qua `menu_mon_an`. |
| BR-06 | Mỗi món được đưa vào menu phải được gắn với một loại suất ăn. | [ĐÃ CÓ TRONG TÀI LIỆU] `menu_mon_an.loai_suat` chỉ nhận `THUONG` hoặc `CHAY`. |
| BR-07 | Một công nhân chỉ có tối đa một bản ghi đăng ký cho một menu. | [ĐÃ CÓ TRONG TÀI LIỆU] Ràng buộc UNIQUE (`ma_cn`, `ma_menu`). |
| BR-08 | Mỗi bản ghi đăng ký thuộc về một công nhân và một menu. | [ĐÃ CÓ TRONG TÀI LIỆU] Các khóa ngoại trong `dang_ky_suat_an`. |
| BR-09 | Loại suất trong đăng ký chỉ nhận `THUONG` hoặc `CHAY`. | [ĐÃ CÓ TRONG TÀI LIỆU] CHECK trên `dang_ky_suat_an.loai_suat`. |
| BR-10 | Trạng thái đăng ký chỉ nhận `DA_DANG_KY`, `DA_HUY` hoặc `DA_NHAN`. | [ĐÃ CÓ TRONG TÀI LIỆU] CHECK trên `dang_ky_suat_an.trang_thai`. |
| BR-11 | Mã QR của các đăng ký phải duy nhất khi có giá trị. | [ĐÃ CÓ TRONG TÀI LIỆU] Ràng buộc UNIQUE trên `ma_qr`. |
| BR-12 | Một công nhân chỉ có tối đa một đánh giá cho một menu. | [ĐÃ CÓ TRONG TÀI LIỆU] Ràng buộc UNIQUE (`ma_cn`, `ma_menu`). |
| BR-13 | Điểm đánh giá là số nguyên từ 1 đến 5. | [ĐÃ CÓ TRONG TÀI LIỆU] CHECK trên `danh_gia.diem_so`. |
| BR-14 | Trạng thái phản ánh chỉ nhận một trong ba giá trị đã định nghĩa. | [ĐÃ CÓ TRONG TÀI LIỆU] `DA_TIEP_NHAN`, `DANG_XU_LY`, `DA_GIAI_QUYET`. |
| BR-15 | Định mức nguyên liệu được xác định theo món ăn và tên nguyên liệu. | [ĐÃ CÓ TRONG TÀI LIỆU] Khóa chính ghép (`ma_mon`, `ten_nguyen_lieu`). |
| BR-16 | Tài khoản được phân thành ba vai trò. | [ĐÃ CÓ TRONG TÀI LIỆU] `QUAN_TRI_HE_THONG`, `QUAN_LY_NHA_MAY`, `CONG_NHAN`. |
| BR-17 | Thông tin liên kết tài khoản phụ thuộc vào vai trò. | [ĐÃ CÓ TRONG TÀI LIỆU] Các ràng buộc trên `ma_cn`, `ma_nha_may` và `ten_dang_nhap` trong bảng `tai_khoan`. |

**Các quy tắc cần nhóm thống nhất thêm:**

- **BR-18 [CẦN THỐNG NHẤT/BỔ SUNG]:** Có cho phép công nhân đổi loại suất sau khi đã đăng ký hay không?
- **BR-19 [CẦN THỐNG NHẤT/BỔ SUNG]:** Sau khi công nhân hủy đăng ký, mã QR cũ phải mất hiệu lực và không được sử dụng để nhận suất.
- **BR-20 [CẦN THỐNG NHẤT/BỔ SUNG]:** Việc xác nhận nhận suất phải được thực hiện bằng thao tác kiểm tra QR tại Backend; không được chỉ dựa vào trạng thái hoặc dữ liệu do ứng dụng gửi lên.
- **BR-21 [CẦN THỐNG NHẤT/BỔ SUNG]:** Cần xác định điều kiện để công nhân được đánh giá menu, đặc biệt là có bắt buộc đăng ký và đã nhận suất hay không.

### 2.3. Các đối tượng dữ liệu chính

| Đối tượng | Vai trò trong nghiệp vụ | Dữ liệu đáng chú ý |
|---|---|---|
| `nha_may` | Đơn vị tổ chức hoạt động đặt và cấp phát suất ăn. | Mã nhà máy, tên, địa chỉ, số điện thoại. |
| `cong_nhan` | Người đăng ký, nhận suất ăn, đánh giá và gửi phản ánh. | Nhà máy, mã công nhân, họ tên, bộ phận, ca làm. |
| `tai_khoan` | Lưu thông tin xác thực và vai trò truy cập hệ thống. | Tên đăng nhập, mật khẩu đã băm, vai trò, trạng thái. |
| `mon_an` | Danh mục món ăn được sử dụng để xây dựng thực đơn. | Tên, mô tả, giá, ảnh, nguyên liệu, cảnh báo dị ứng. |
| `menu` | Thực đơn áp dụng tại một nhà máy vào một ngày cụ thể. | Nhà máy, ngày áp dụng, thời điểm chốt, ghi chú. |
| `menu_mon_an` | Bảng liên kết món ăn với menu và loại suất tương ứng. | Menu, món ăn, loại suất. |
| `dang_ky_suat_an` | Lưu lựa chọn suất ăn của công nhân cho một menu. | Công nhân, menu, loại suất, mã QR, thời gian, trạng thái. |
| `danh_gia` | Lưu điểm số và nhận xét của công nhân về menu. | Công nhân, menu, điểm, nhận xét, ngày đánh giá. |
| `phan_anh` | Lưu nội dung phản ánh và trạng thái xử lý. | Công nhân, tiêu đề, nội dung, ảnh, ngày gửi, trạng thái. |
| `dinh_muc` | Lưu định lượng nguyên liệu sử dụng cho từng món ăn. | Món ăn, tên nguyên liệu, số lượng, đơn vị. |

**Lưu ý về phạm vi dữ liệu:** Bảng `mon_an` và `dinh_muc` trong schema hiện tại chưa thể hiện khóa ngoại trực tiếp tới `nha_may`. Vì vậy, theo cấu trúc dữ liệu đang có, chưa thể xác định danh mục món ăn và định mức được quản lý riêng cho từng nhà máy. Nội dung này cần được nhóm thống nhất trước khi mô tả đây là chức năng quản lý món ăn độc lập theo nhà máy.

### 2.4. Quy trình tổng thể từ lập menu đến đánh giá

1. Quản trị hệ thống tạo và quản lý thông tin nhà máy, đồng thời thiết lập tài khoản quản lý nhà máy.
2. Quản lý nhà máy quản lý hồ sơ công nhân và danh mục món ăn theo phạm vi dữ liệu được hệ thống quy định.
3. Quản lý nhà máy tạo menu cho một ngày áp dụng, thiết lập thời điểm chốt và lựa chọn món cho từng loại suất.
4. Công nhân đăng nhập và xem menu thuộc nhà máy của mình.
5. Công nhân lựa chọn loại suất và gửi đăng ký trước thời điểm chốt.
6. Backend kiểm tra điều kiện đăng ký, ghi nhận dữ liệu và cấp mã QR cho đăng ký hợp lệ.
7. Quản lý nhà máy theo dõi số lượng đăng ký để chuẩn bị suất ăn.
8. Khi công nhân đến nhận suất, người được phân quyền quét hoặc kiểm tra mã QR. Backend xác minh đăng ký và cập nhật trạng thái thành `DA_NHAN` nếu hợp lệ.
9. Sau khi sử dụng suất ăn, công nhân có thể gửi đánh giá và/hoặc phản ánh theo chính sách của hệ thống.
10. Quản lý nhà máy tiếp nhận, xử lý phản ánh, xem đánh giá, thống kê và xuất báo cáo.
11. Quản trị hệ thống theo dõi số liệu tổng hợp và hoạt động trên phạm vi toàn hệ thống.

**Lưu ý về phạm vi đã xác định và nội dung cần bổ sung:**

- Các bảng dữ liệu hiện tại hỗ trợ việc lưu menu, đăng ký, trạng thái nhận suất, đánh giá và phản ánh.
- Vai trò cụ thể được phép quét QR, thời hạn đánh giá, chính sách khóa hoặc công bố menu và nhật ký thao tác chưa được thể hiện đầy đủ trong schema.
- Việc quét QR phải được Backend xác minh và cập nhật trạng thái. Ứng dụng chỉ thực hiện thao tác quét, hiển thị kết quả; không tự quyết định một đăng ký đã được nhận.
- Các nội dung chưa có trong schema cần được đánh dấu là yêu cầu bổ sung, không mô tả như chức năng đã hoàn thiện.

---



------------------------------------------------------------------------

## 3. Luồng nghiệp vụ dành cho Công nhân

## CN-01. Đăng nhập

**Mục tiêu:** Xác thực công nhân để truy cập chức năng dành cho công
nhân.

**Tác nhân chính:** Công nhân.\
**Đối tượng dữ liệu:** `tai_khoan`, `cong_nhan`, `nha_may`.\
**Mức căn cứ:** Use Case có chức năng đăng nhập; schema có cấu trúc tài
khoản, vai trò, trạng thái và liên kết công nhân.

### Điều kiện tiên quyết

-   Công nhân đã được tạo hồ sơ trong `cong_nhan`.
-   Tài khoản công nhân đã được tạo và liên kết qua `tai_khoan.ma_cn`.
-   Tài khoản có vai trò `CONG_NHAN`.
-   `tai_khoan.trang_thai = TRUE`.

### Dữ liệu đầu vào

-   Thông tin định danh đăng nhập theo cách triển khai của ứng dụng.
-   Mật khẩu.

**\[CẦN THỐNG NHẤT/BỔ SUNG\]** Schema quy định tài khoản công nhân không
có `ten_dang_nhap` và `ma_nha_may` phải NULL, nhưng Use Case không mô tả
cụ thể trường đăng nhập. Seed chỉ minh họa password hash và mã công
nhân; cần chốt hình thức đăng nhập là mã công nhân + mã nhà máy + mật
khẩu hay một định danh khác.

### Luồng chính

1.  Công nhân mở ứng dụng.
2.  Hệ thống hiển thị màn hình đăng nhập.
3.  Công nhân nhập thông tin đăng nhập và mật khẩu.
4.  Ứng dụng gửi yêu cầu xác thực đến Backend qua kết nối bảo mật.
5.  Backend tìm tài khoản phù hợp với thông tin định danh.
6.  Backend kiểm tra tài khoản có tồn tại hay không.
7.  Backend kiểm tra trạng thái tài khoản.
8.  Backend kiểm tra mật khẩu bằng cách đối chiếu với `password_hash`,
    không so sánh mật khẩu dạng văn bản thuần.
9.  Backend xác định vai trò tài khoản là `CONG_NHAN`.
10. Backend lấy thông tin hồ sơ công nhân liên quan.
11. Backend tạo phiên/token xác thực theo cơ chế hệ thống đang triển
    khai.
12. Ứng dụng lưu thông tin phiên theo cách an toàn và chuyển đến Trang
    chủ công nhân.

### Luồng thay thế và ngoại lệ

-   **A1 -- Thiếu thông tin:** Hệ thống yêu cầu nhập đầy đủ trường bắt
    buộc.
-   **A2 -- Tài khoản không tồn tại:** Thông báo thông tin đăng nhập
    không hợp lệ; không tiết lộ tài khoản nào tồn tại.
-   **A3 -- Mật khẩu sai:** Từ chối đăng nhập.
-   **A4 -- Tài khoản bị khóa/vô hiệu hóa:** Từ chối đăng nhập và thông
    báo liên hệ quản lý.
-   **A5 -- Tài khoản không thuộc vai trò công nhân:** Không cấp quyền
    truy cập màn hình công nhân.
-   **A6 -- Lỗi mạng/Backend:** Thông báo không thể kết nối và cho phép
    thử lại.
-   **A7 -- Hồ sơ công nhân không còn hợp lệ:** Từ chối hoặc yêu cầu
    quản trị kiểm tra dữ liệu liên kết.

### Kết quả

-   Thành công: công nhân vào được ứng dụng với danh tính và phạm vi nhà
    máy tương ứng.
-   Thất bại: không tạo phiên truy cập.

### Quy tắc và kiểm soát

-   Không lưu mật khẩu dạng rõ.
-   Tài khoản có trạng thái `FALSE` không được đăng nhập.
-   Mỗi tài khoản công nhân liên kết tối đa một hồ sơ công nhân do
    `ma_cn` UNIQUE.
-   Không cho công nhân truy cập dữ liệu của công nhân thuộc nhà máy
    khác.

### Tiêu chí kiểm thử

1.  Đăng nhập đúng thông tin.
2.  Sai mật khẩu.
3.  Tài khoản không tồn tại.
4.  Tài khoản bị vô hiệu hóa.
5.  Tài khoản vai trò khác đăng nhập vào ứng dụng công nhân.
6.  Token hết hạn hoặc không hợp lệ khi gọi API sau đăng nhập.

------------------------------------------------------------------------

## CN-02. Xem thực đơn

**Mục tiêu:** Giúp công nhân xem các menu áp dụng tại nhà máy mình theo
ngày, bao gồm các món thuộc từng loại suất.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `cong_nhan`, `menu`, `menu_mon_an`, `mon_an`, `nha_may`.

### Điều kiện tiên quyết

-   Công nhân đã đăng nhập.
-   Hồ sơ công nhân xác định được `ma_nha_may`.
-   Menu đã được tạo cho nhà máy.

### Luồng chính

1.  Công nhân mở chức năng Xem thực đơn.
2.  Ứng dụng xác định nhà máy từ hồ sơ/token của công nhân.
3.  Ứng dụng gửi yêu cầu lấy menu, có thể kèm khoảng ngày lọc.
4.  Backend chỉ truy vấn menu thuộc nhà máy của công nhân.
5.  Backend lấy ngày áp dụng, thời điểm chốt và ghi chú từ `menu`.
6.  Backend nối `menu_mon_an` để lấy các món được cấu hình trong menu.
7.  Backend nối `mon_an` để lấy tên món, mô tả, giá, ảnh, nguyên liệu và
    cảnh báo dị ứng.
8.  Hệ thống nhóm các món theo `loai_suat`, tối thiểu gồm `THUONG` và
    `CHAY`.
9.  Ứng dụng hiển thị menu theo ngày.
10. Công nhân xem thông tin món ăn và thời điểm chốt đăng ký.

### Luồng thay thế

-   **A1 -- Không có menu:** Hiển thị thông báo chưa có thực đơn cho
    ngày/nhà máy đã chọn.
-   **A2 -- Không có món thuộc một loại suất:** Không hiển thị nhóm
    trống hoặc hiển thị thông báo phù hợp.
-   **A3 -- Bộ lọc ngày không hợp lệ:** Yêu cầu chọn lại ngày.
-   **A4 -- Menu đã quá thời điểm chốt:** Vẫn có thể hiển thị để tra cứu
    nếu chính sách cho phép, nhưng phải thể hiện trạng thái không còn
    đăng ký.
-   **A5 -- Lỗi tải ảnh:** Hiển thị ảnh thay thế, không làm hỏng toàn bộ
    danh sách.
-   **A6 -- Lỗi API:** Cho phép tải lại.

### Dữ liệu hiển thị đề xuất

-   Ngày áp dụng.
-   Tên nhà máy.
-   Thời điểm chốt.
-   Ghi chú menu.
-   Loại suất.
-   Tên món, mô tả, giá, ảnh.
-   Nguyên liệu và cảnh báo dị ứng.

### Quy tắc nghiệp vụ

-   Menu phải thuộc nhà máy của công nhân.
-   Một nhà máy không có hai menu cùng ngày áp dụng theo UNIQUE
    (`ma_nha_may`, `ngay_ap_dung`).
-   Loại suất chỉ nhận `THUONG` hoặc `CHAY`.
-   Không được suy ra rằng một món thuộc suất chay chỉ vì tên món; phải
    dựa trên bản ghi `menu_mon_an.loai_suat`.
-   Thời điểm chốt được lưu trong `menu.thoi_diem_chot`.

### Tiêu chí kiểm thử

1.  Công nhân nhà máy 1 chỉ thấy menu nhà máy 1.
2.  Công nhân nhà máy 2 chỉ thấy menu nhà máy 2.
3.  Menu có cả thường và chay.
4.  Menu chỉ có một loại suất.
5.  Không có menu trong khoảng ngày.
6.  Hiển thị đúng cảnh báo dị ứng và giá.

------------------------------------------------------------------------

## CN-03. Đăng ký suất ăn

**Mục tiêu:** Ghi nhận lựa chọn suất ăn của công nhân cho một menu cụ
thể.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `cong_nhan`, `menu`, `menu_mon_an`, `dang_ky_suat_an`.

### Điều kiện tiên quyết

-   Công nhân đã đăng nhập.
-   Menu tồn tại.
-   Menu thuộc nhà máy của công nhân.
-   Menu còn thời hạn đăng ký.
-   Loại suất được chọn có trong menu.

### Dữ liệu đầu vào

-   `ma_menu`.
-   `loai_suat` (`THUONG` hoặc `CHAY`).

### Luồng chính

1.  Công nhân mở menu của ngày muốn đặt.
2.  Hệ thống hiển thị các loại suất có sẵn.
3.  Công nhân chọn `THUONG` hoặc `CHAY`.
4.  Ứng dụng hiển thị hộp thoại xác nhận đăng ký.
5.  Công nhân xác nhận.
6.  Backend xác định danh tính công nhân từ phiên/token, không tin mã
    công nhân do client tự gửi để quyết định quyền sở hữu.
7.  Backend kiểm tra `ma_menu` hợp lệ.
8.  Backend lấy menu và kiểm tra menu tồn tại.
9.  Backend kiểm tra menu thuộc nhà máy của công nhân.
10. Backend so sánh `thoi_diem_chot` với thời điểm hiện tại.
11. Backend kiểm tra loại suất có ít nhất một món trong `menu_mon_an`.
12. Backend kiểm tra đã có bản ghi đăng ký cho cặp công nhân + menu hay
    chưa.
13. Nếu chưa có bản ghi, hệ thống tạo đăng ký mới.
14. Hệ thống sinh mã QR duy nhất cho đăng ký.
15. Hệ thống ghi thời gian đăng ký, loại suất và trạng thái
    `DA_DANG_KY`.
16. Backend xác nhận giao dịch dữ liệu.
17. Ứng dụng hiển thị thông báo đăng ký thành công.
18. Công nhân có thể mở mục Đăng ký của tôi để xem kết quả.

### Luồng đăng ký lại sau khi hủy

1.  Hệ thống tìm thấy bản ghi cũ cùng `ma_cn` và `ma_menu`.
2.  Nếu trạng thái là `DA_HUY`, hệ thống có thể cho phép đăng ký lại
    theo logic hiện được mô tả trong service.
3.  Hệ thống cập nhật loại suất, sinh mã QR mới, cập nhật thời gian đăng
    ký, xóa thời gian nhận và chuyển trạng thái về `DA_DANG_KY`.
4.  Bản ghi vẫn giữ cùng `ma_dang_ky` nếu cập nhật trên bản ghi cũ.

### Luồng thay thế và ngoại lệ

-   **A1 -- Menu không tồn tại:** Từ chối đăng ký.
-   **A2 -- Menu thuộc nhà máy khác:** Từ chối vì không đúng phạm vi.
-   **A3 -- Quá thời điểm chốt:** Từ chối đăng ký.
-   **A4 -- Loại suất không hợp lệ:** Từ chối.
-   **A5 -- Loại suất không có trong menu:** Từ chối.
-   **A6 -- Đã đăng ký và trạng thái `DA_DANG_KY`:** Báo đã đăng ký menu
    này.
-   **A7 -- Đã nhận và trạng thái `DA_NHAN`:** Không cho đăng ký lại.
-   **A8 -- Đăng ký cũ đã hủy:** Cho phép đăng ký lại nếu còn hạn và các
    điều kiện khác vẫn hợp lệ.
-   **A9 -- Hai yêu cầu đăng ký đồng thời:** Backend cần xử lý giao
    dịch/khóa và ràng buộc UNIQUE để không tạo hai đăng ký.
-   **A10 -- Lỗi khi sinh QR hoặc ghi dữ liệu:** Rollback giao dịch,
    không để bản ghi nửa chừng.

### Quy tắc nghiệp vụ

-   Một công nhân chỉ có một bản ghi đăng ký cho một menu.
-   Đăng ký chỉ hợp lệ khi menu còn hạn.
-   Loại suất phải tồn tại trong menu.
-   Mỗi đăng ký có mã QR riêng, không trùng.
-   Trạng thái khởi tạo là `DA_DANG_KY`.
-   Đăng ký lại sau hủy phải sinh QR mới.
-   **\[CẦN THỐNG NHẤT\]** Có cần giới hạn số lượng suất theo năng lực
    bếp hay không. Schema hiện không có trường sức chứa hoặc số lượng
    tối đa.
-   **\[CẦN THỐNG NHẤT\]** Có cho đổi loại suất khi đã đăng ký hay
    không. Logic service được cung cấp chỉ cho đăng ký lại khi bản ghi
    cũ `DA_HUY`, không cho sửa loại suất ở trạng thái `DA_DANG_KY`.

### Tiêu chí kiểm thử

1.  Đăng ký suất thường hợp lệ.
2.  Đăng ký suất chay hợp lệ.
3.  Đăng ký menu nhà máy khác.
4.  Đăng ký sau thời điểm chốt.
5.  Chọn loại suất không có trong menu.
6.  Đăng ký trùng.
7.  Đăng ký lại sau hủy.
8.  Thử đăng ký lại sau khi đã nhận.
9.  Gửi hai yêu cầu gần như đồng thời.
10. Kiểm tra QR mới được tạo khi đăng ký lại.

------------------------------------------------------------------------

## CN-04. Hủy đăng ký suất ăn

**Mục tiêu:** Cho phép công nhân hủy suất đã đăng ký khi còn trong thời
hạn và chưa nhận suất.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `dang_ky_suat_an`, `menu`.

### Điều kiện tiên quyết

-   Công nhân đã đăng nhập.
-   Đăng ký tồn tại và thuộc chính công nhân đó.
-   Trạng thái đăng ký là `DA_DANG_KY`.
-   Menu chưa qua thời điểm chốt.

### Luồng chính

1.  Công nhân mở Đăng ký của tôi.
2.  Hệ thống hiển thị danh sách đăng ký.
3.  Công nhân chọn một đăng ký đang ở trạng thái `DA_DANG_KY`.
4.  Công nhân nhấn Hủy đăng ký.
5.  Hệ thống hiển thị hộp thoại xác nhận.
6.  Công nhân xác nhận hủy.
7.  Backend kiểm tra đăng ký có tồn tại và thuộc công nhân đang đăng
    nhập.
8.  Backend lấy menu liên quan và khóa dữ liệu theo chiến lược giao
    dịch.
9.  Backend kiểm tra trạng thái đăng ký.
10. Backend kiểm tra thời điểm chốt chưa qua.
11. Backend cập nhật `trang_thai = 'DA_HUY'`.
12. Backend xác nhận giao dịch.
13. Ứng dụng thông báo hủy thành công.
14. Danh sách được tải lại và hiển thị trạng thái `DA_HUY`.

### Luồng thay thế và ngoại lệ

-   **A1 -- Người khác sở hữu đăng ký:** Không cho phép truy cập/hủy.
-   **A2 -- Không tìm thấy đăng ký:** Thông báo không tìm thấy.
-   **A3 -- Trạng thái `DA_NHAN`:** Không cho hủy.
-   **A4 -- Trạng thái `DA_HUY`:** Không cần hủy lần nữa; thông báo đã
    hủy.
-   **A5 -- Đã qua thời điểm chốt:** Từ chối hủy.
-   **A6 -- Hai thao tác hủy đồng thời:** Chỉ một thao tác được phép cập
    nhật hợp lệ.
-   **A7 -- Lỗi mạng:** Hiển thị lỗi; khi tải lại cần đọc trạng thái
    thật từ Backend.

### Quy tắc nghiệp vụ

-   Chỉ hủy đăng ký chưa nhận suất.
-   Chỉ hủy trước thời điểm chốt.
-   Hủy không xóa bản ghi mà đổi trạng thái thành `DA_HUY`.
-   Bản ghi hủy được giữ để tra cứu lịch sử và có thể được dùng cho đăng
    ký lại nếu còn hạn.
-   **\[CẦN THỐNG NHẤT\]** Sau khi hủy, mã QR cũ có được vô hiệu hóa
    ngay không. Khuyến nghị mã QR cũ không còn được chấp nhận; nếu đăng
    ký lại phải sinh mã mới.

### Tiêu chí kiểm thử

1.  Hủy đăng ký còn hạn.
2.  Hủy đăng ký sau thời điểm chốt.
3.  Hủy đăng ký đã nhận.
4.  Hủy đăng ký đã hủy.
5.  Hủy đăng ký của công nhân khác.
6.  Tải lại danh sách sau khi hủy và xác nhận trạng thái.

------------------------------------------------------------------------

## CN-05. Xem mã QR

**Mục tiêu:** Cho phép công nhân lấy mã QR gắn với đăng ký để xuất trình
khi nhận suất ăn.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `dang_ky_suat_an.ma_qr`, `trang_thai`, `ma_dang_ky`,
`ma_menu`.

### Điều kiện tiên quyết

-   Công nhân đã đăng nhập.
-   Có bản ghi đăng ký của chính công nhân.
-   Đăng ký có mã QR.
-   Đăng ký chưa bị hủy.

### Luồng chính

1.  Công nhân mở danh sách đăng ký.
2.  Công nhân chọn một đăng ký.
3.  Ứng dụng yêu cầu thông tin chi tiết đăng ký.
4.  Backend kiểm tra quyền sở hữu.
5.  Backend trả về thông tin đăng ký và mã QR.
6.  Ứng dụng chuyển chuỗi mã QR thành hình ảnh QR.
7.  Ứng dụng hiển thị QR cùng ngày áp dụng, loại suất và trạng thái.
8.  Công nhân xuất trình QR cho bộ phận cấp phát.

### Luồng thay thế

-   **A1 -- Không tìm thấy đăng ký:** Không hiển thị QR.
-   **A2 -- Đăng ký đã hủy:** Hiển thị trạng thái đã hủy và không cho sử
    dụng QR.
-   **A3 -- QR không tồn tại:** Thông báo cần liên hệ quản lý; ghi nhận
    đây là dữ liệu bất thường.
-   **A4 -- Đăng ký đã nhận:** Có thể hiển thị QR/lịch sử nhưng phải thể
    hiện đã nhận; không cho nhận lần nữa.

### Quy tắc và điểm cần bổ sung

-   `ma_qr` là duy nhất theo schema.
-   QR chỉ là phương tiện tra cứu/xác minh; không nên xem việc hiển thị
    QR là bằng chứng đã nhận suất.
-   **\[CẦN THỐNG NHẤT\]** QR nên mã hóa một token khó đoán hoặc chuỗi
    định danh có chữ ký, tránh chứa dữ liệu cá nhân nhạy cảm.
-   **\[CẦN BỔ SUNG\]** Cần quy định QR hết hiệu lực khi hủy hoặc sau
    khi đã nhận.
-   **\[CẦN BỔ SUNG\]** Cần có API chi tiết hoặc API xác thực QR để nhân
    viên cấp phát kiểm tra.

### Tiêu chí kiểm thử

1.  Hiển thị QR của đăng ký hợp lệ.
2.  Không xem được QR của người khác.
3.  QR đăng ký đã hủy bị từ chối khi quét.
4.  QR đã nhận không thể dùng nhận lần hai.
5.  Mã QR hiển thị đúng với giá trị lưu ở Backend.

------------------------------------------------------------------------

## CN-06. Tra cứu lịch sử đăng ký

**Mục tiêu:** Cho công nhân xem lại các lần đăng ký, bao gồm đăng ký
hiện tại, đã hủy và đã nhận.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `dang_ky_suat_an`, `menu`, `nha_may`.

### Luồng chính

1.  Công nhân mở Lịch sử đăng ký hoặc Đăng ký của tôi.
2.  Ứng dụng gửi yêu cầu lấy danh sách.
3.  Backend lấy `ma_cn` từ phiên xác thực.
4.  Backend truy vấn các bản ghi đăng ký của công nhân đó.
5.  Backend kết hợp thông tin menu và nhà máy.
6.  Backend sắp xếp theo ngày áp dụng giảm dần, sau đó theo thời gian
    đăng ký giảm dần.
7.  Ứng dụng hiển thị ngày áp dụng, loại suất, nhà máy, thời gian đăng
    ký, thời gian nhận và trạng thái.
8.  Công nhân có thể mở chi tiết từng bản ghi.

### Luồng thay thế

-   **A1 -- Không có dữ liệu:** Hiển thị trạng thái danh sách trống.
-   **A2 -- Dữ liệu nhiều:** Phân trang hoặc tải thêm nếu cần.
-   **A3 -- Lỗi tải dữ liệu:** Cho phép thử lại.
-   **A4 -- Một bản ghi thiếu QR:** Vẫn hiển thị thông tin còn lại, đồng
    thời không cho mở QR.

### Quy tắc

-   Chỉ trả dữ liệu thuộc công nhân đang đăng nhập.
-   Không xóa các bản ghi đã hủy khỏi lịch sử.
-   Phân biệt rõ ngày áp dụng menu và thời điểm đăng ký; hai mốc thời
    gian có ý nghĩa khác nhau.
-   Trạng thái phải được ánh xạ:
    -   `DA_DANG_KY` → Đã đăng ký.
    -   `DA_HUY` → Đã hủy.
    -   `DA_NHAN` → Đã nhận.

### Tiêu chí kiểm thử

1.  Có nhiều đăng ký ở nhiều ngày.
2.  Có cả ba trạng thái.
3.  Sắp xếp đúng thứ tự.
4.  Công nhân không nhìn thấy lịch sử của người khác.
5.  Ngày áp dụng không bị nhầm với ngày đăng ký.

------------------------------------------------------------------------

## CN-07. Đánh giá suất ăn

**Mục tiêu:** Cho công nhân gửi điểm số và nhận xét về menu/suất ăn đã
sử dụng.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `danh_gia`, `cong_nhan`, `menu`, `dang_ky_suat_an`.

### Điều kiện tiên quyết đề xuất

-   Công nhân đã đăng nhập.
-   Menu đã áp dụng.
-   Công nhân có đăng ký tương ứng và đã nhận suất (`DA_NHAN`).

**Lưu ý:** Điều kiện "đã nhận suất" là quy tắc đề xuất hợp lý nhưng
schema hiện tại không có ràng buộc bắt buộc đánh giá phải gắn với đăng
ký `DA_NHAN`. Nhóm cần thống nhất.

### Luồng chính

1.  Công nhân mở lịch sử đăng ký.
2.  Công nhân chọn menu đã sử dụng.
3.  Hệ thống kiểm tra công nhân đã có đánh giá cho menu chưa.
4.  Nếu chưa, hệ thống hiển thị biểu mẫu đánh giá.
5.  Công nhân chọn điểm từ 1 đến 5.
6.  Công nhân nhập nhận xét nếu muốn.
7.  Công nhân gửi đánh giá.
8.  Backend xác thực công nhân từ phiên.
9.  Backend kiểm tra menu tồn tại.
10. Backend kiểm tra điểm nằm trong khoảng 1--5.
11. Backend kiểm tra chưa có đánh giá của công nhân cho menu.
12. Backend lưu `ma_cn`, `ma_menu`, `diem_so`, `nhan_xet`,
    `ngay_danh_gia`.
13. Hệ thống thông báo gửi đánh giá thành công.

### Luồng thay thế

-   **A1 -- Điểm ngoài khoảng:** Từ chối; chỉ chấp nhận 1--5.
-   **A2 -- Chưa chọn điểm:** Yêu cầu chọn điểm.
-   **A3 -- Đã đánh giá:** Theo schema UNIQUE, không tạo đánh giá thứ
    hai cho cùng công nhân/menu.
-   **A4 -- Menu không tồn tại:** Từ chối.
-   **A5 -- Công nhân chưa nhận suất:** Nếu nhóm áp dụng quy tắc đề
    xuất, từ chối đánh giá.
-   **A6 -- Lỗi mạng:** Không thông báo thành công khi Backend chưa xác
    nhận.

### Quy tắc

-   Điểm từ 1 đến 5.
-   Một công nhân chỉ có một đánh giá cho một menu.
-   `nhan_xet` có thể để trống theo schema.
-   **\[CẦN THỐNG NHẤT\]** Có cho sửa đánh giá không. Schema hiện chưa
    có quy trình cập nhật nhưng không cấm UPDATE.
-   **\[CẦN THỐNG NHẤT\]** Thời hạn đánh giá sau ngày áp dụng là bao
    lâu.

### Tiêu chí kiểm thử

1.  Gửi điểm 1, 3, 5.
2.  Gửi điểm 0 hoặc 6.
3.  Đánh giá trùng menu.
4.  Đánh giá menu chưa áp dụng.
5.  Đánh giá khi chưa nhận suất (nếu có điều kiện).
6.  Hiển thị đánh giá ở màn hình quản lý.

------------------------------------------------------------------------

## CN-08. Gửi phản ánh

**Mục tiêu:** Cho công nhân gửi phản ánh về chất lượng món ăn, suất ăn
hoặc quá trình phục vụ.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `phan_anh`, `cong_nhan`.

### Điều kiện tiên quyết

-   Công nhân đã đăng nhập.
-   Có tiêu đề và nội dung phản ánh.

### Dữ liệu đầu vào

-   `tieu_de` (bắt buộc).
-   `noi_dung` (bắt buộc).
-   `anh_url` (không bắt buộc).

### Luồng chính

1.  Công nhân mở chức năng Gửi phản ánh.
2.  Hệ thống hiển thị biểu mẫu.
3.  Công nhân nhập tiêu đề.
4.  Công nhân nhập nội dung.
5.  Công nhân có thể đính kèm ảnh.
6.  Công nhân nhấn Gửi.
7.  Backend xác định công nhân từ phiên đăng nhập.
8.  Backend kiểm tra tiêu đề và nội dung không rỗng.
9.  Backend kiểm tra ảnh theo giới hạn định dạng/kích thước nếu có.
10. Backend lưu phản ánh với ngày hiện tại.
11. Trạng thái ban đầu được đặt là `DA_TIEP_NHAN`.
12. Hệ thống thông báo gửi thành công.

### Luồng thay thế

-   **A1 -- Thiếu tiêu đề:** Yêu cầu bổ sung.
-   **A2 -- Thiếu nội dung:** Yêu cầu bổ sung.
-   **A3 -- Ảnh không hợp lệ:** Từ chối ảnh hoặc yêu cầu chọn ảnh khác.
-   **A4 -- Tải ảnh thất bại:** Có thể cho gửi phản ánh không ảnh nếu
    người dùng đồng ý.
-   **A5 -- Lỗi mạng:** Giữ nội dung đã nhập để gửi lại.

### Quy tắc

-   Phản ánh phải gắn với một công nhân.
-   Trạng thái ban đầu theo schema là `DA_TIEP_NHAN`.
-   `anh_url` không bắt buộc.
-   **\[CẦN THỐNG NHẤT\]** Có cần gắn phản ánh với menu/đăng ký cụ thể
    không. Schema hiện tại không có `ma_menu` hoặc `ma_dang_ky` trong
    bảng `phan_anh`.
-   **\[CẦN BỔ SUNG\]** Quy định định dạng, dung lượng ảnh và chính sách
    lưu trữ ảnh.

### Tiêu chí kiểm thử

1.  Gửi phản ánh đủ thông tin.
2.  Thiếu tiêu đề.
3.  Thiếu nội dung.
4.  Gửi có ảnh.
5.  Gửi không ảnh.
6.  Ảnh lỗi hoặc dịch vụ lưu trữ ảnh không khả dụng.

------------------------------------------------------------------------

## CN-09. Xem trạng thái phản ánh

**Mục tiêu:** Cho công nhân theo dõi tiến độ xử lý phản ánh do chính
mình gửi.

**Tác nhân:** Công nhân.\
**Dữ liệu:** `phan_anh`.

### Luồng chính

1.  Công nhân mở danh sách phản ánh của tôi.
2.  Ứng dụng gửi yêu cầu lấy phản ánh.
3.  Backend xác định `ma_cn` từ phiên đăng nhập.
4.  Backend chỉ truy vấn phản ánh của công nhân đó.
5.  Backend trả tiêu đề, nội dung, ngày gửi và trạng thái.
6.  Ứng dụng hiển thị trạng thái theo nhãn dễ hiểu.
7.  Công nhân chọn một phản ánh để xem chi tiết.

### Ánh xạ trạng thái

-   `DA_TIEP_NHAN`: Đã tiếp nhận.
-   `DANG_XU_LY`: Đang xử lý.
-   `DA_GIAI_QUYET`: Đã giải quyết.

### Luồng thay thế

-   **A1 -- Không có phản ánh:** Hiển thị danh sách trống.
-   **A2 -- Không tìm thấy mã phản ánh:** Thông báo dữ liệu không còn
    tồn tại.
-   **A3 -- Phản ánh của người khác:** Không cho truy cập.
-   **A4 -- Lỗi tải:** Cho phép thử lại.

### Quy tắc

-   Công nhân chỉ được xem phản ánh của mình.
-   Trạng thái phải thuộc ba giá trị được schema cho phép.
-   **\[CẦN BỔ SUNG\]** Nếu cần trao đổi qua lại giữa công nhân và quản
    lý, phải bổ sung nội dung phản hồi, người phản hồi và lịch sử trao
    đổi; schema hiện tại chưa có các trường này.

### Tiêu chí kiểm thử

1.  Xem phản ánh đã tiếp nhận.
2.  Xem phản ánh đang xử lý.
3.  Xem phản ánh đã giải quyết.
4.  Không truy cập phản ánh của công nhân khác.

------------------------------------------------------------------------

## 4. Luồng nghiệp vụ dành cho Quản lý nhà máy

## QL-01. Quản lý công nhân

**Mục tiêu:** Quản lý hồ sơ công nhân thuộc nhà máy mà tài khoản quản lý
phụ trách.

**Tác nhân:** Quản lý nhà máy.\
**Dữ liệu:** `cong_nhan`, `nha_may`, có thể liên quan `tai_khoan`.

### Các thao tác

-   Xem danh sách công nhân.
-   Tìm kiếm theo mã công nhân hoặc họ tên.
-   Xem chi tiết.
-   Thêm công nhân.
-   Cập nhật hồ sơ.
-   Ngừng sử dụng hồ sơ theo chính sách.
-   Kiểm tra liên kết tài khoản công nhân.

### Luồng thêm công nhân

1.  Quản lý đăng nhập.
2.  Hệ thống xác định `ma_nha_may` của tài khoản quản lý.
3.  Quản lý mở Quản lý công nhân và chọn Thêm.
4.  Quản lý nhập mã công nhân, họ tên và thông tin hồ sơ.
5.  Backend kiểm tra trường bắt buộc.
6.  Backend gán công nhân vào nhà máy của quản lý, không lấy tùy ý nhà
    máy từ client.
7.  Backend kiểm tra mã công nhân chưa tồn tại trong cùng nhà máy.
8.  Backend lưu hồ sơ.
9.  Hệ thống thông báo thành công và cập nhật danh sách.

### Luồng cập nhật

1.  Quản lý chọn công nhân.
2.  Hệ thống kiểm tra công nhân thuộc nhà máy quản lý.
3.  Quản lý sửa thông tin được phép.
4.  Backend xác thực dữ liệu và lưu thay đổi.
5.  Hệ thống trả kết quả.

### Luồng ngoại lệ

-   Mã công nhân trùng trong cùng nhà máy.
-   Thiếu họ tên hoặc mã công nhân.
-   Quản lý cố sửa công nhân của nhà máy khác.
-   Hồ sơ đang có đăng ký/đánh giá/phản ánh liên quan; không nên xóa vật
    lý nếu làm mất lịch sử.
-   Dữ liệu tài khoản liên kết không hợp lệ.

### Quy tắc và điểm cần thống nhất

-   Mã công nhân UNIQUE theo nhà máy, không phải UNIQUE toàn hệ thống.
-   Một công nhân có tối đa một tài khoản do `tai_khoan.ma_cn` UNIQUE.
-   **\[CẦN THỐNG NHẤT\]** Schema không có cột trạng thái làm việc của
    công nhân. Nếu cần nghỉ việc/ngừng hoạt động, nên bổ sung trạng thái
    hoặc dùng quy trình khóa tài khoản riêng.
-   **\[CẦN THỐNG NHẤT\]** Quy trình tạo tài khoản công nhân sau khi tạo
    hồ sơ.

### Tiêu chí kiểm thử

1.  Thêm công nhân mới.
2.  Trùng mã trong cùng nhà máy.
3.  Cùng mã nhưng ở nhà máy khác.
4.  Cập nhật công nhân thuộc nhà máy khác.
5.  Hồ sơ có lịch sử giao dịch.

------------------------------------------------------------------------

## QL-02. Quản lý món ăn

**Mục tiêu:** Quản lý danh mục món ăn để sử dụng khi lập thực đơn.

**Tác nhân:** Quản lý nhà máy.\
**Dữ liệu:** `mon_an`, `dinh_muc`, `menu_mon_an`.

### Các thao tác

-   Xem danh sách món.
-   Tìm kiếm món.
-   Thêm món.
-   Cập nhật món.
-   Xem chi tiết nguyên liệu/cảnh báo dị ứng.
-   Quản lý định mức nguyên liệu.

### Luồng thêm món

1.  Quản lý mở Danh mục món ăn.
2.  Chọn Thêm món.
3.  Nhập tên, mô tả, giá, ảnh, nguyên liệu và cảnh báo dị ứng.
4.  Backend kiểm tra tên và giá.
5.  Backend đảm bảo giá không âm.
6.  Lưu món vào `mon_an`.
7.  Hệ thống trả mã món mới.
8.  Quản lý có thể khai báo định mức cho món.

### Luồng cập nhật

1.  Quản lý chọn món.
2.  Chỉnh thông tin.
3.  Backend kiểm tra giá không âm.
4.  Lưu thay đổi.
5.  Các menu đã sử dụng món cần được xem xét ảnh hưởng nếu dữ liệu món
    thay đổi.

### Luồng quản lý định mức

1.  Quản lý chọn món.
2.  Mở phần định mức.
3.  Nhập tên nguyên liệu, số lượng và đơn vị.
4.  Backend kiểm tra số lượng hợp lệ.
5.  Lưu theo khóa ghép món + tên nguyên liệu.
6.  Nếu cùng món và tên nguyên liệu đã tồn tại, cập nhật định mức thay
    vì tạo bản ghi trùng.

### Luồng ngoại lệ

-   Thiếu tên món.
-   Giá âm.
-   Số lượng định mức không hợp lệ.
-   Trùng nguyên liệu trong cùng món.
-   Món đang được menu cũ tham chiếu; không xóa vật lý nếu gây lỗi khóa
    ngoại.
-   URL ảnh không hợp lệ.

### Quy tắc

-   `gia >= 0`.
-   Mỗi định mức có số lượng và đơn vị.
-   Một món có thể xuất hiện ở nhiều menu.
-   Một món có thể có nhiều định mức nguyên liệu.
-   `canh_bao_di_ung` và `nguyen_lieu` cần được hiển thị rõ cho công
    nhân.
-   **\[CẦN THỐNG NHẤT\]** Phạm vi món ăn là toàn hệ thống hay riêng
    từng nhà máy. Schema `mon_an` không có `ma_nha_may`, nên theo cấu
    trúc hiện tại danh mục món là dùng chung.

### Tiêu chí kiểm thử

1.  Thêm món hợp lệ.
2.  Giá âm.
3.  Thiếu tên món.
4.  Thêm nhiều định mức cho một món.
5.  Trùng tên nguyên liệu trong một món.
6.  Hiển thị cảnh báo dị ứng trên ứng dụng công nhân.

------------------------------------------------------------------------

## QL-03. Quản lý menu

**Mục tiêu:** Lập và duy trì thực đơn theo nhà máy và ngày áp dụng.

**Tác nhân:** Quản lý nhà máy.\
**Dữ liệu:** `menu`, `menu_mon_an`, `mon_an`, `nha_may`.

### Điều kiện tiên quyết

-   Quản lý đã đăng nhập và gắn với một nhà máy.
-   Danh mục món ăn đã có dữ liệu.
-   Chưa có menu trùng nhà máy + ngày áp dụng.

### Luồng tạo menu

1.  Quản lý mở Quản lý menu.
2.  Chọn ngày áp dụng.
3.  Nhập thời điểm chốt đăng ký.
4.  Nhập ghi chú nếu có.
5.  Chọn các món cho suất thường.
6.  Chọn các món cho suất chay.
7.  Hệ thống hiển thị bản xem trước menu.
8.  Quản lý xác nhận lưu.
9.  Backend xác thực quyền và nhà máy.
10. Backend kiểm tra ngày áp dụng và thời điểm chốt.
11. Backend kiểm tra chưa có menu cùng nhà máy và ngày.
12. Backend tạo bản ghi `menu`.
13. Backend tạo các bản ghi tương ứng trong `menu_mon_an`.
14. Nếu một phần ghi dữ liệu lỗi, toàn bộ thao tác tạo menu nên
    rollback.
15. Hệ thống thông báo tạo menu thành công.

### Luồng cập nhật menu

1.  Quản lý chọn menu.
2.  Hệ thống kiểm tra menu thuộc nhà máy quản lý.
3.  Quản lý sửa ghi chú, thời điểm chốt hoặc danh sách món.
4.  Backend kiểm tra menu đã có đăng ký hay chưa.
5.  Backend áp dụng chính sách chỉnh sửa.
6.  Hệ thống lưu và hiển thị menu mới.

### Luồng thay thế/ngoại lệ

-   **A1 -- Menu trùng ngày:** Từ chối do UNIQUE nhà máy + ngày.
-   **A2 -- Không chọn món:** Cần thống nhất có cho phép menu rỗng hay
    không; khuyến nghị không cho công bố menu rỗng.
-   **A3 -- Loại suất không hợp lệ:** Từ chối.
-   **A4 -- Món không tồn tại:** Từ chối.
-   **A5 -- Quản lý sửa menu nhà máy khác:** Từ chối.
-   **A6 -- Thời điểm chốt không hợp lệ:** Từ chối.
-   **A7 -- Đã có người đăng ký:** Không nên thay đổi loại suất hoặc món
    theo cách làm sai lệch nội dung công nhân đã đăng ký; cần chính sách
    rõ ràng.
-   **A8 -- Lỗi lưu một món trong menu:** Rollback toàn bộ giao dịch.

### Quy tắc

-   Mỗi nhà máy chỉ có một menu cho một ngày.
-   Menu có thời điểm chốt bắt buộc.
-   Một menu có nhiều món qua bảng liên kết.
-   Loại suất được gắn ở quan hệ menu--món.
-   **\[CẦN THỐNG NHẤT\]** Có cần trạng thái menu như NHAP, CONG_BO,
    DA_CHOT không. Schema hiện chưa có cột trạng thái.
-   **\[CẦN THỐNG NHẤT\]** Có cho sửa menu sau khi đã công bố hoặc đã có
    đăng ký không.
-   **\[CẦN THỐNG NHẤT\]** Thời điểm chốt phải trước ngày áp dụng bao
    lâu.

### Tiêu chí kiểm thử

1.  Tạo menu mới.
2.  Tạo menu trùng ngày cùng nhà máy.
3.  Tạo menu cùng ngày ở nhà máy khác.
4.  Menu có cả hai loại suất.
5.  Menu chỉ có một loại suất.
6.  Thời điểm chốt đã qua.
7.  Sửa menu đã có đăng ký.
8.  Lỗi khi lưu danh sách món.

------------------------------------------------------------------------

## QL-04. Theo dõi đăng ký suất ăn

**Mục tiêu:** Giúp quản lý biết số lượng công nhân đã đăng ký theo menu
và loại suất để chuẩn bị cấp phát.

**Tác nhân:** Quản lý nhà máy.\
**Dữ liệu:** `dang_ky_suat_an`, `cong_nhan`, `menu`, `menu_mon_an`.

### Luồng chính

1.  Quản lý mở Theo dõi đăng ký.
2.  Chọn ngày hoặc menu.
3.  Backend xác định nhà máy của quản lý.
4.  Backend chỉ lấy đăng ký thuộc menu của nhà máy đó.
5.  Backend nối công nhân để lấy mã và họ tên.
6.  Backend nhóm theo menu, loại suất và trạng thái.
7.  Hệ thống hiển thị tổng số đăng ký, số suất thường, số suất chay, số
    đã hủy và số đã nhận.
8.  Quản lý có thể lọc danh sách theo trạng thái hoặc loại suất.
9.  Quản lý xem chi tiết một đăng ký khi cần.

### Quy tắc thống kê

-   Tổng đăng ký hợp lệ để chuẩn bị suất cần được xác định rõ có loại
    trừ `DA_HUY` hay không.
-   Số suất cần chuẩn bị thông thường nên tính `DA_DANG_KY` và có thể
    đối chiếu `DA_NHAN` tùy thời điểm báo cáo.
-   `DA_HUY` không được tính vào số suất cần cấp.
-   `DA_NHAN` là số đã cấp thực tế.

### Luồng ngoại lệ

-   Không có đăng ký.
-   Menu không thuộc nhà máy quản lý.
-   Dữ liệu đăng ký có trạng thái không hợp lệ (schema CHECK ngăn trường
    hợp này).
-   Lọc ngày không hợp lệ.
-   Dữ liệu thay đổi trong lúc đang xem; cần tải lại để có số mới nhất.

### Điểm cần bổ sung

-   Schema chưa có bảng chốt số lượng hoặc snapshot báo cáo.
-   Nếu cần xuất số liệu chính xác tại thời điểm chốt, cần xác định thời
    điểm khóa danh sách và cách lưu số liệu.

### Tiêu chí kiểm thử

1.  Menu có nhiều công nhân đăng ký.
2.  Có đủ thường/chay.
3.  Có đăng ký đã hủy.
4.  Có đăng ký đã nhận.
5.  Quản lý không thấy dữ liệu nhà máy khác.
6.  Tổng số khớp với dữ liệu chi tiết.

------------------------------------------------------------------------

## QL-05. Quét mã QR và xác nhận nhận suất ăn

**Mục tiêu:** Xác minh đăng ký của công nhân tại điểm cấp phát và ghi
nhận suất đã được nhận.

**Tác nhân:** Quản lý nhà máy hoặc nhân viên được phân quyền.\
**Dữ liệu:** `dang_ky_suat_an`, `menu`, `cong_nhan`.

### Điều kiện tiên quyết

-   Người quét đã đăng nhập và có quyền xác nhận nhận suất.
-   Đăng ký tồn tại.
-   QR hợp lệ.
-   Đăng ký thuộc nhà máy đang cấp phát.
-   Trạng thái đăng ký là `DA_DANG_KY`.

### Luồng chính

1. Nhân viên mở chức năng Quét QR.
2. Ứng dụng yêu cầu quyền camera.
3. Nhân viên hướng camera vào mã QR của công nhân.
4. Ứng dụng giải mã QR.
5. Ứng dụng gửi giá trị QR lên Backend để xác minh.
6. Backend tìm đăng ký suất ăn theo giá trị `ma_qr`.
7. Backend kiểm tra đăng ký có tồn tại và mã QR còn hợp lệ hay không.
8. Backend lấy thông tin công nhân, menu và nhà máy liên quan đến đăng ký.
9. Backend xác định vai trò và phạm vi nhà máy của người thao tác từ tài khoản đã xác thực (JWT); không tin `ma_nha_may` do ứng dụng client tự gửi lên.
10. Backend kiểm tra người thao tác có quyền xác nhận nhận suất tại nhà máy tương ứng.
11. Backend kiểm tra trạng thái đăng ký:
    - Nếu `DA_DANG_KY`: tiếp tục xử lý.
    - Nếu `DA_HUY`: từ chối xác nhận.
    - Nếu `DA_NHAN`: thông báo suất ăn đã được nhận.
12. Backend kiểm tra thời gian cấp phát theo chính sách của nhà máy, nếu có quy định.
13. Backend cập nhật trạng thái có điều kiện, chỉ cho phép chuyển từ `DA_DANG_KY` sang `DA_NHAN`; đồng thời cập nhật `thoi_gian_nhan = CURRENT_TIMESTAMP`.
14. Backend bảo đảm chỉ một yêu cầu có thể xác nhận thành công nếu nhiều thiết bị quét cùng QR đồng thời.
15. Backend trả kết quả xác nhận về ứng dụng.
16. Ứng dụng hiển thị thông tin công nhân, loại suất, ngày áp dụng và kết quả nhận suất dựa trên phản hồi từ Backend.
17. Quản lý có thể tiếp tục quét mã tiếp theo.

### Luồng thay thế và ngoại lệ

-   **A1 -- QR không đọc được:** Yêu cầu quét lại.
-   **A2 -- QR không tồn tại:** Báo mã không hợp lệ.
-   **A3 -- QR thuộc đăng ký đã hủy:** Từ chối cấp suất.
-   **A4 -- QR đã được sử dụng:** Báo đã nhận suất, không cập nhật lần
    hai.
-   **A5 -- QR thuộc nhà máy khác:** Từ chối.
-   **A6 -- Người thao tác không có quyền:** Từ chối.
-   **A7 -- Ngoài khung giờ nhận:** Xử lý theo chính sách nhà máy.
-   **A8 -- Mạng mất sau khi quét:** Không tự hiển thị thành công khi
    chưa nhận xác nhận từ Backend; cho phép kiểm tra lại trạng thái.
-   **A9 -- Hai thiết bị quét cùng QR đồng thời:** Backend phải bảo đảm
    chỉ một giao dịch chuyển trạng thái thành `DA_NHAN`.

### Quy tắc

-   Mỗi đăng ký chỉ được xác nhận nhận suất một lần.
-   Chỉ trạng thái `DA_DANG_KY` được chuyển sang `DA_NHAN`.
-   Khi nhận thành công, ghi `thoi_gian_nhan`.
-   Không cho QR đã hủy hoặc đã nhận sử dụng lại.
-   **\[CẦN BỔ SUNG\]** Use Case có `Quét mã QR`, nhưng schema không có
    bảng nhật ký quét. Nếu cần lưu ai quét, thiết bị nào, thời điểm nào,
    kết quả ra sao thì cần bảng log riêng.
-   **\[CẦN THỐNG NHẤT\]** Schema chưa có tài khoản nhân viên cấp phát
    riêng; có thể dùng vai trò quản lý nhà máy hoặc bổ sung vai trò nhân
    viên.
-   **\[CẦN THỐNG NHẤT\]** Khung giờ nhận suất và quy trình xử lý trường
    hợp công nhân mất QR.

### Tiêu chí kiểm thử

1.  Quét QR hợp lệ.
2.  Quét QR không tồn tại.
3.  Quét QR đã hủy.
4.  Quét QR đã nhận.
5.  Quét QR nhà máy khác.
6.  Hai thiết bị quét cùng QR gần như đồng thời.
7.  Kiểm tra `thoi_gian_nhan` và `trang_thai` sau khi nhận.

------------------------------------------------------------------------

## QL-06. Quản lý phản ánh

**Mục tiêu:** Tiếp nhận, phân loại và cập nhật tiến độ xử lý phản ánh từ công nhân.

**Tác nhân:** Quản lý nhà máy.  
**Dữ liệu:** `phan_anh`, `cong_nhan`, `nha_may`.

### Luồng chính

1. Quản lý mở chức năng Quản lý phản ánh.
2. Backend xác định nhà máy thuộc phạm vi quản lý của tài khoản đã xác thực.
3. Backend lấy danh sách phản ánh của công nhân thuộc nhà máy đó.
4. Hệ thống hiển thị tiêu đề, nội dung, ảnh đính kèm, ngày gửi và trạng thái phản ánh.
5. Quản lý chọn một phản ánh.
6. Hệ thống hiển thị chi tiết nội dung và ảnh đính kèm.
7. Quản lý chọn trạng thái cần cập nhật:
   - `DANG_XU_LY` khi bắt đầu xử lý phản ánh đang ở trạng thái `DA_TIEP_NHAN`.
   - `DA_GIAI_QUYET` khi hoàn tất xử lý phản ánh đang ở trạng thái `DANG_XU_LY`.
8. Backend kiểm tra quyền quản lý đối với nhà máy chứa phản ánh.
9. Backend kiểm tra trạng thái hiện tại và trạng thái đích có hợp lệ theo quy trình nghiệp vụ hay không.
10. Nếu hợp lệ, Backend cập nhật trạng thái phản ánh.
11. Hệ thống thông báo kết quả cập nhật cho quản lý.
12. Công nhân có thể xem trạng thái mới của phản ánh.

### Luồng thay thế

- Phản ánh đã ở trạng thái `DA_GIAI_QUYET`: không tiếp tục xử lý nếu chưa có quy trình mở lại.
- Phản ánh không thuộc nhà máy quản lý: Backend từ chối truy cập.
- Ảnh không tải được: hệ thống vẫn hiển thị nội dung văn bản và thông tin phản ánh.
- Quản lý cập nhật trạng thái không hợp lệ: Backend từ chối và trả thông báo phù hợp.
- Lỗi mạng hoặc lỗi lưu dữ liệu: không hiển thị cập nhật thành công; trạng thái cũ được giữ nguyên nếu giao dịch cập nhật thất bại.

### Quy tắc

- Trạng thái phản ánh gồm `DA_TIEP_NHAN`, `DANG_XU_LY`, `DA_GIAI_QUYET`.
- Quản lý chỉ được xem và xử lý phản ánh thuộc nhà máy mình phụ trách.
- Trạng thái được chuyển theo trình tự:
  - `DA_TIEP_NHAN` → `DANG_XU_LY`.
  - `DANG_XU_LY` → `DA_GIAI_QUYET`.
- Không tự ý chuyển từ `DA_GIAI_QUYET` về `DANG_XU_LY`. Việc mở lại phản ánh cần có quy trình và quyền riêng được nhóm thống nhất.
- **[CẦN BỔ SUNG]** Schema hiện tại chưa có đầy đủ trường lưu người xử lý, thời điểm bắt đầu xử lý, thời điểm giải quyết và nội dung phản hồi. Nếu cần quản lý lịch sử xử lý chi tiết, nhóm cần bổ sung trường hoặc bảng tương ứng.

### Tiêu chí kiểm thử

1. Xem danh sách phản ánh mới thuộc nhà máy.
2. Chuyển phản ánh từ `DA_TIEP_NHAN` sang `DANG_XU_LY`.
3. Chuyển phản ánh từ `DANG_XU_LY` sang `DA_GIAI_QUYET`.
4. Thử cập nhật trạng thái không hợp lệ.
5. Quản lý nhà máy A không được xem hoặc sửa phản ánh thuộc nhà máy B.
6. Kiểm tra phản ánh vẫn hiển thị nội dung khi ảnh đính kèm không tải được.
7. Kiểm tra trạng thái không bị thay đổi khi cập nhật thất bại.

------------------------------------------------------------------------

## QL-07. Xem đánh giá suất ăn

**Mục tiêu:** Giúp quản lý theo dõi mức độ hài lòng của công nhân theo
menu.

**Tác nhân:** Quản lý nhà máy.\
**Dữ liệu:** `danh_gia`, `cong_nhan`, `menu`.

### Luồng chính

1.  Quản lý mở chức năng Đánh giá suất ăn.
2.  Chọn menu hoặc khoảng ngày.
3.  Backend xác định nhà máy quản lý.
4.  Backend truy vấn đánh giá thuộc menu của nhà máy.
5.  Backend hiển thị điểm, nhận xét, thời gian đánh giá và công nhân
    (theo quyền).
6.  Hệ thống tính điểm trung bình và phân bố số lượng đánh giá theo
    điểm.
7.  Quản lý lọc theo menu hoặc điểm.
8.  Quản lý sử dụng kết quả để đánh giá chất lượng bữa ăn.

### Quy tắc thống kê

-   Điểm hợp lệ 1--5.
-   Mỗi công nhân chỉ có một đánh giá cho một menu.
-   Điểm trung bình = tổng điểm / số đánh giá hợp lệ.
-   Không có đánh giá thì hiển thị "Chưa có đánh giá", không chia cho 0.
-   Chỉ thống kê menu thuộc nhà máy quản lý.

### Luồng ngoại lệ

-   Không có đánh giá.
-   Menu không thuộc nhà máy.
-   Nhận xét trống.
-   Bộ lọc ngày không hợp lệ.

### Tiêu chí kiểm thử

1.  Menu có nhiều đánh giá.
2.  Menu không có đánh giá.
3.  Điểm ở biên 1 và 5.
4.  Tính trung bình chính xác.
5.  Không xem đánh giá nhà máy khác.

------------------------------------------------------------------------

## QL-08. Thống kê suất ăn

**Mục tiêu:** Tổng hợp số liệu đăng ký và cấp phát để nhà máy lập kế hoạch nguyên liệu, nhân sự và vận hành.

**Tác nhân:** Quản lý nhà máy.  
**Dữ liệu:** `menu`, `menu_mon_an`, `dang_ky_suat_an`, `mon_an`, `dinh_muc`.

### Các chiều thống kê đề xuất

- Theo ngày áp dụng.
- Theo menu.
- Theo loại suất (`THUONG`, `CHAY`).
- Theo trạng thái (`DA_DANG_KY`, `DA_HUY`, `DA_NHAN`).
- Theo bộ phận hoặc ca làm việc nếu cần, dựa trên `cong_nhan.bo_phan`, `cong_nhan.ca_lam_viec` (nếu các thuộc tính này tồn tại trong schema thực tế).

### Luồng chính

1. Quản lý mở chức năng Thống kê suất ăn.
2. Quản lý chọn khoảng ngày hoặc menu cần thống kê.
3. Backend xác định nhà máy từ tài khoản quản lý đã xác thực.
4. Backend truy vấn các menu và đăng ký thuộc nhà máy trong phạm vi thời gian được chọn.
5. Backend nhóm số liệu theo ngày, loại suất và trạng thái đăng ký.
6. Hệ thống tính số đăng ký đang hiệu lực, số đã hủy, số đã nhận và số chưa nhận.
7. Nếu có đầy đủ dữ liệu món ăn và định mức, hệ thống ước tính nhu cầu nguyên liệu theo số suất dự kiến.
8. Hệ thống hiển thị kết quả dưới dạng bảng hoặc biểu đồ.
9. Quản lý có thể chuyển sang chức năng xuất báo cáo.

### Công thức tham khảo

- `Số đăng ký đang chờ nhận` = số bản ghi `DA_DANG_KY`.
- `Số đã nhận` = số bản ghi `DA_NHAN`.
- `Số đã hủy` = số bản ghi `DA_HUY`.
- `Tổng bản ghi đăng ký` = tổng số bản ghi thuộc cả ba trạng thái.
- `Số đăng ký còn hiệu lực` = số bản ghi `DA_DANG_KY` + số bản ghi `DA_NHAN`.
- `Số chưa nhận` = số bản ghi `DA_DANG_KY`.
- `Số suất cần chuẩn bị` được xác định theo số đăng ký còn hiệu lực tại thời điểm chốt danh sách theo chính sách vận hành của nhà máy. Không tính các đăng ký đã hủy.

**Công thức ước tính nhu cầu nguyên liệu:**

Nhu cầu nguyên liệu của từng loại nguyên liệu được tính bằng tổng định mức nguyên liệu của các món cấu thành một suất ăn, nhân với số suất dự kiến tương ứng.

Ví dụ: Nếu suất thường gồm cơm, canh, món mặn và rau thì phải cộng định mức nguyên liệu của cả bốn món. Không lấy tổng số đăng ký nhân với định mức của một món đơn lẻ để suy ra toàn bộ nhu cầu nguyên liệu.

### Luồng ngoại lệ

- Khoảng ngày không hợp lệ: hệ thống yêu cầu chọn lại khoảng thời gian.
- Không có dữ liệu: hiển thị thông báo chưa có số liệu thống kê.
- Định mức thiếu cho một số món: hiển thị cảnh báo và không coi kết quả ước tính là đầy đủ.
- Đăng ký thay đổi trong lúc thống kê: Backend cần xác định thời điểm lấy dữ liệu và bảo đảm các số liệu trong cùng một báo cáo được tính nhất quán.
- Dữ liệu lớn: sử dụng phân trang, giới hạn khoảng thời gian hoặc tối ưu truy vấn phù hợp.

### Điểm cần thống nhất

- Định mức hiện gắn với từng món ăn, trong khi một loại suất có thể gồm nhiều món. Nhóm cần xác định danh sách món cấu thành một suất và cách cộng định mức.
- Schema hiện chưa có bảng lưu số liệu chốt. Báo cáo có thể được tính bằng truy vấn tại thời điểm xem.
- Cần xác định thời điểm chốt danh sách đăng ký chính thức để lập kế hoạch nguyên liệu.
- Cần thống nhất cách xử lý đăng ký bị hủy hoặc đăng ký lại sau thời điểm chốt.

### Tiêu chí kiểm thử

1. Thống kê suất ăn trong một ngày.
2. Thống kê suất ăn trong nhiều ngày.
3. Nhóm số liệu theo suất thường và suất chay.
4. Phân biệt đăng ký đang chờ nhận, đã hủy và đã nhận.
5. Tính nhu cầu nguyên liệu khi có đầy đủ định mức.
6. Cảnh báo khi món ăn thiếu định mức.
7. Kiểm tra số liệu không bao gồm dữ liệu của nhà máy khác.
8. Kiểm tra tính nhất quán khi có đăng ký thay đổi trong lúc thống kê.

------------------------------------------------------------------------

## QL-09. Xuất báo cáo nhà máy

**Mục tiêu:** Tổng hợp và xuất báo cáo hoạt động suất ăn của nhà máy, hỗ trợ quản lý theo dõi tình hình đăng ký, cấp phát và vận hành.

**Tác nhân:** Quản lý nhà máy.  
**Dữ liệu:** `nha_may`, `menu`, `dang_ky_suat_an`, `cong_nhan` và các bảng nghiệp vụ liên quan.

### Luồng chính

1. Quản lý mở chức năng Xuất báo cáo nhà máy.
2. Quản lý chọn loại báo cáo, khoảng thời gian và các tiêu chí thống kê được hệ thống hỗ trợ.
3. Backend xác định nhà máy theo tài khoản quản lý đã xác thực. Quản lý chỉ được xem và xuất báo cáo thuộc nhà máy mình phụ trách.
4. Backend kiểm tra quyền truy cập và phạm vi nhà máy trước khi truy xuất dữ liệu báo cáo.
5. Backend truy vấn và tổng hợp dữ liệu nghiệp vụ theo khoảng thời gian và các tiêu chí đã chọn.
6. Hệ thống hiển thị kết quả báo cáo dưới dạng bảng hoặc biểu đồ phù hợp.
7. Quản lý kiểm tra kết quả và chọn chức năng xuất báo cáo.
8. Hệ thống tạo tệp báo cáo theo định dạng được hỗ trợ.
9. Quản lý tải và sử dụng tệp báo cáo.

### Luồng thay thế

- Khoảng thời gian không hợp lệ: hệ thống yêu cầu quản lý chọn lại khoảng thời gian.
- Không có dữ liệu trong khoảng thời gian được chọn: hệ thống thông báo chưa có dữ liệu báo cáo.
- Quản lý truy cập dữ liệu ngoài nhà máy được phân công: Backend từ chối truy cập.
- Dữ liệu thống kê không đầy đủ: hệ thống hiển thị cảnh báo tương ứng, không tự suy diễn các giá trị còn thiếu.
- Lỗi truy vấn hoặc tạo tệp: hệ thống thông báo xuất báo cáo thất bại và cho phép thực hiện lại.
- Tệp báo cáo được tạo thành công nhưng không tải được: hệ thống thông báo lỗi tải tệp và cho phép tải lại.

### Quy tắc

- Quản lý nhà máy chỉ được xem và xuất báo cáo thuộc nhà máy mình phụ trách.
- Phạm vi nhà máy phải được xác định từ tài khoản đã xác thực, không tin tưởng mã nhà máy do ứng dụng gửi lên.
- Backend phải kiểm tra quyền trước khi truy vấn dữ liệu báo cáo.
- Dữ liệu báo cáo phải được giới hạn theo khoảng thời gian và tiêu chí được hỗ trợ.
- Số liệu báo cáo cần tuân thủ các quy tắc thống kê đã định nghĩa tại chức năng tương ứng.
- Không cung cấp thông tin định danh cá nhân vượt quá phạm vi quyền được cấp.
- Việc xuất báo cáo không được làm thay đổi dữ liệu nghiệp vụ gốc.

### Tiêu chí kiểm thử

1. Xuất báo cáo theo một ngày áp dụng.
2. Xuất báo cáo trong một khoảng thời gian.
3. Kiểm tra số liệu báo cáo khớp với dữ liệu nghiệp vụ.
4. Quản lý nhà máy A không được xem hoặc xuất báo cáo của nhà máy B.
5. Kiểm tra trường hợp không có dữ liệu báo cáo.
6. Kiểm tra lỗi khi truy vấn hoặc tạo tệp báo cáo.
7. Kiểm tra tệp báo cáo được tạo đúng định dạng và có thể tải xuống.

------------------------------------------------------------------------

## 5. Luồng nghiệp vụ dành cho Quản trị hệ thống

## QT-01. Quản lý nhà máy

**Mục tiêu:** Quản lý thông tin, trạng thái hoạt động và phạm vi vận hành của các nhà máy trong hệ thống.

**Tác nhân:** Quản trị hệ thống.  
**Dữ liệu:** `nha_may`, `tai_khoan` và các bảng nghiệp vụ liên quan.

### Luồng chính

1. Quản trị hệ thống đăng nhập và mở chức năng Quản lý nhà máy.
2. Hệ thống hiển thị danh sách nhà máy hiện có.
3. Quản trị chọn một nhà máy để xem chi tiết hoặc thực hiện thao tác quản lý.
4. Quản trị có thể thêm mới, cập nhật thông tin hoặc thay đổi trạng thái hoạt động của nhà máy theo quyền được cấp.
5. Backend kiểm tra dữ liệu đầu vào và quyền thực hiện thao tác.
6. Nếu dữ liệu hợp lệ, Backend lưu thay đổi.
7. Hệ thống thông báo kết quả thao tác cho quản trị.

### Luồng thay thế

- Thông tin nhà máy không hợp lệ hoặc thiếu dữ liệu bắt buộc: hệ thống yêu cầu nhập lại.
- Mã nhà máy đã tồn tại: Backend từ chối tạo mới.
- Nhà máy không tồn tại: hệ thống thông báo không tìm thấy dữ liệu.
- Quản trị không có quyền thực hiện thao tác: Backend từ chối truy cập.
- Lỗi lưu dữ liệu: hệ thống thông báo thao tác thất bại và giữ nguyên dữ liệu trước đó.

### Quy tắc

- Chỉ Quản trị hệ thống được phép quản lý thông tin và trạng thái nhà máy.
- Mã nhà máy phải bảo đảm tính duy nhất.
- Không được xóa nhà máy nếu việc xóa làm mất tính toàn vẹn dữ liệu nghiệp vụ liên quan.
- Đối với nhà máy đã phát sinh dữ liệu nghiệp vụ như tài khoản, thực đơn, đăng ký suất ăn hoặc lịch sử nhận suất, nên ưu tiên chuyển nhà máy sang trạng thái ngừng hoạt động thay vì xóa vật lý.
- Việc ngừng hoạt động nhà máy cần bảo đảm:
  - Không làm mất dữ liệu lịch sử đã phát sinh.
  - Không cho phép phát sinh nghiệp vụ mới tại nhà máy đã ngừng hoạt động, nếu chính sách hệ thống quy định như vậy.
  - Các báo cáo và dữ liệu lịch sử vẫn có thể được truy xuất bởi người có thẩm quyền.
- Việc kích hoạt lại nhà máy phải tuân theo quyền quản trị và chính sách vận hành của hệ thống.

**Lưu ý về mô hình dữ liệu:** Schema hiện tại cần được kiểm tra để xác định đã có trường trạng thái hoạt động của nhà máy hay chưa. Nếu chưa có, việc quản lý trạng thái hoạt động là đề xuất thay đổi cơ sở dữ liệu, chưa phải chức năng đã được hỗ trợ.

### Tiêu chí kiểm thử

1. Xem danh sách nhà máy.
2. Thêm mới nhà máy với dữ liệu hợp lệ.
3. Thử tạo nhà máy có mã trùng.
4. Cập nhật thông tin nhà máy.
5. Kiểm tra quyền quản lý nhà máy.
6. Kiểm tra việc ngừng hoạt động không làm mất dữ liệu lịch sử.
7. Kiểm tra nhà máy đã ngừng hoạt động không phát sinh nghiệp vụ mới nếu chính sách hệ thống quy định như vậy.


------------------------------------------------------------------------

## QT-02. Quản lý tài khoản

**Mục tiêu:** Tạo, cập nhật, khóa/mở khóa và quản lý tài khoản của ba nhóm vai trò.

**Tác nhân:** Quản trị hệ thống.  
**Dữ liệu:** `tai_khoan`, `cong_nhan`, `nha_may`.

### Các nhóm tài khoản theo schema

| Vai trò | `ma_cn` | `ma_nha_may` | `ten_dang_nhap` |
|---|---|---|---|
| `QUAN_TRI_HE_THONG` | NULL | NULL | Bắt buộc |
| `QUAN_LY_NHA_MAY` | NULL | Bắt buộc | Bắt buộc |
| `CONG_NHAN` | Bắt buộc | NULL | NULL |

### Luồng tạo tài khoản quản lý nhà máy

1. Quản trị hệ thống mở chức năng Quản lý tài khoản.
2. Chọn tạo tài khoản quản lý nhà máy.
3. Chọn nhà máy cần cấp tài khoản.
4. Nhập tên đăng nhập và mật khẩu ban đầu.
5. Backend kiểm tra nhà máy tồn tại và đang ở trạng thái được phép cấp tài khoản.
6. Backend kiểm tra tên đăng nhập chưa được sử dụng.
7. Backend băm mật khẩu trước khi lưu.
8. Backend tạo tài khoản với vai trò `QUAN_LY_NHA_MAY`, gán `ma_nha_may` tương ứng và để `ma_cn = NULL`.
9. Tài khoản được kích hoạt theo chính sách quản lý tài khoản.
10. Quản trị thông báo thông tin đăng nhập ban đầu cho người được cấp theo quy trình bảo mật.

### Luồng tạo tài khoản công nhân

**[CẦN THỐNG NHẤT]** Quyền tạo tài khoản công nhân thuộc Quản trị hệ thống hay được giao cho Quản lý nhà máy?

Luồng nghiệp vụ đề xuất:

1. Người có quyền tạo tài khoản công nhân mở chức năng quản lý tài khoản công nhân.
2. Chọn công nhân đã có hồ sơ trong hệ thống.
3. Backend kiểm tra hồ sơ công nhân tồn tại và thuộc phạm vi nhà máy được phép quản lý.
4. Backend kiểm tra công nhân chưa có tài khoản, căn cứ vào ràng buộc UNIQUE trên `ma_cn`.
5. Backend kiểm tra thông tin cấp mật khẩu ban đầu theo chính sách.
6. Backend băm mật khẩu trước khi lưu.
7. Backend tạo tài khoản `CONG_NHAN`, liên kết `ma_cn`; để `ma_nha_may` và `ten_dang_nhap` là NULL theo mô hình dữ liệu hiện tại.
8. Công nhân nhận thông tin đăng nhập theo quy trình cấp phát đã thống nhất.

### Luồng khóa/mở khóa

1. Quản trị chọn tài khoản cần thay đổi trạng thái.
2. Chọn khóa hoặc mở khóa.
3. Backend kiểm tra quyền thực hiện thao tác.
4. Backend cập nhật `trang_thai`.
5. Tài khoản bị khóa không được phép đăng nhập.
6. Backend cần kiểm tra trạng thái tài khoản khi xác thực các yêu cầu tiếp theo, không chỉ kiểm tra tại thời điểm đăng nhập.

### Luồng thay thế

- Tên đăng nhập đã tồn tại: từ chối tạo tài khoản.
- Công nhân đã có tài khoản: từ chối tạo tài khoản thứ hai.
- Nhà máy không tồn tại hoặc không được phép hoạt động: từ chối cấp tài khoản quản lý.
- Thiếu mật khẩu hoặc thông tin bắt buộc: yêu cầu nhập đầy đủ.
- Vai trò không hợp lệ: từ chối tạo tài khoản.
- Tổ hợp `ma_cn`, `ma_nha_may`, `ten_dang_nhap` không phù hợp với vai trò: cơ sở dữ liệu từ chối theo ràng buộc đã định nghĩa.

### Quy tắc

- Vai trò chỉ thuộc ba giá trị: `QUAN_TRI_HE_THONG`, `QUAN_LY_NHA_MAY`, `CONG_NHAN`.
- Mật khẩu phải được lưu dưới dạng hash, không lưu mật khẩu gốc.
- `trang_thai` mặc định TRUE theo schema hiện tại.
- `ma_cn` và `ten_dang_nhap` phải tuân thủ các ràng buộc UNIQUE tương ứng trong schema.
- Tài khoản công nhân liên kết với hồ sơ công nhân thông qua `ma_cn`.
- Tài khoản quản lý nhà máy liên kết với nhà máy thông qua `ma_nha_may`.
- Tài khoản quản trị hệ thống không liên kết trực tiếp với nhà máy hoặc công nhân.
- **[CẦN THỐNG NHẤT]** Cơ chế đặt lại mật khẩu, đổi mật khẩu lần đầu và khôi phục tài khoản.
- **[CẦN THỐNG NHẤT]** Quyền tạo tài khoản công nhân và quy trình cấp mật khẩu ban đầu.

### Tiêu chí kiểm thử

1. Tạo tài khoản quản trị theo quy trình được cấp quyền.
2. Tạo tài khoản quản lý nhà máy.
3. Tạo tài khoản công nhân.
4. Thử tạo tài khoản với tên đăng nhập trùng.
5. Thử tạo tài khoản thứ hai cho cùng một công nhân.
6. Thử tạo tài khoản với tổ hợp vai trò và khóa ngoại không hợp lệ.
7. Khóa tài khoản và thử đăng nhập.
8. Khóa tài khoản khi token cũ vẫn còn hiệu lực và kiểm tra Backend từ chối yêu cầu tiếp theo.
9. Kiểm tra mật khẩu trong cơ sở dữ liệu đã được băm.


------------------------------------------------------------------------

## QT-03. Phân quyền

**Mục tiêu:** Đảm bảo mỗi người dùng chỉ sử dụng chức năng và truy cập dữ liệu thuộc phạm vi được cấp.

**Tác nhân:** Quản trị hệ thống; hệ thống thực thi kiểm tra quyền.  
**Dữ liệu:** `tai_khoan.vai_tro`, `tai_khoan.ma_nha_may`, `tai_khoan.ma_cn`.

### Ma trận quyền nghiệp vụ đề xuất theo Use Case

Ma trận dưới đây là đề xuất phân quyền nghiệp vụ. Quyền cụ thể phải được nhóm thống nhất và triển khai kiểm tra tại Backend. Việc một chức năng xuất hiện trên giao diện không đồng nghĩa người dùng có quyền gọi API tương ứng.

| Chức năng | Công nhân | Quản lý nhà máy | Quản trị hệ thống |
|---|---|---|---|
| Đăng nhập | Có | Có | Có |
| Xem thực đơn | Xem thực đơn thuộc nhà máy của mình | Xem thực đơn nhà máy phụ trách | Theo phạm vi được nhóm quy định |
| Đăng ký/hủy suất ăn | Chỉ của mình | Không theo Use Case hiện tại | Không theo Use Case hiện tại |
| Xem mã QR | Xem mã QR của mình | Hỗ trợ xác minh khi cấp phát | Không phải tác nhân vận hành chính |
| Tra cứu lịch sử đăng ký | Chỉ của mình | Theo dõi dữ liệu nhà máy phụ trách | Theo phạm vi được cấp |
| Đánh giá suất ăn | Gửi và xem đánh giá của mình | Xem đánh giá thuộc nhà máy phụ trách | Xem thống kê tổng hợp theo quyền được cấp |
| Gửi/xem phản ánh | Gửi và xem phản ánh của mình | Xem và xử lý phản ánh thuộc nhà máy phụ trách | Giám sát theo phạm vi được cấp |
| Quản lý công nhân | Không | Công nhân thuộc nhà máy phụ trách | Theo phạm vi quản trị được quy định |
| Quản lý món ăn/menu | Không | Theo phạm vi nghiệp vụ được thống nhất | Theo phạm vi quản trị được quy định |
| Theo dõi đăng ký | Không | Theo dõi đăng ký thuộc nhà máy phụ trách | Theo phạm vi được cấp |
| Quét/xác nhận QR | Không | Có theo Use Case hiện tại | Không phải tác nhân vận hành chính |
| Thống kê/xuất báo cáo | Không | Báo cáo nhà máy phụ trách | Báo cáo tổng hợp theo quyền được cấp |
| Quản lý nhà máy | Không | Không | Có |
| Quản lý tài khoản/phân quyền | Không | Theo quyền được nhóm thống nhất | Có |
| Theo dõi hoạt động hệ thống | Không | Không theo Use Case hiện tại | Có |

### Luồng kiểm tra quyền

1. Người dùng đăng nhập.
2. Backend xác thực thông tin tài khoản và kiểm tra trạng thái tài khoản.
3. Backend xác định vai trò và phạm vi nhà máy/công nhân từ tài khoản đã xác thực.
4. Khi người dùng gọi API, middleware kiểm tra tính hợp lệ của token.
5. Middleware kiểm tra vai trò có được phép thực hiện chức năng hay không.
6. Service/controller kiểm tra quyền sở hữu bản ghi hoặc phạm vi nhà máy.
7. Nếu hợp lệ, Backend tiếp tục xử lý nghiệp vụ.
8. Nếu không hợp lệ, Backend trả lỗi xác thực hoặc từ chối truy cập phù hợp.

### Nguyên tắc bảo mật

- Không chỉ ẩn nút trên giao diện; Backend phải kiểm tra quyền thực tế.
- Không tin `ma_nha_may` hoặc `ma_cn` do client gửi nếu thông tin đó có thể xác định từ tài khoản đã xác thực.
- Quản lý nhà máy A không được truy vấn hoặc sửa dữ liệu nhà máy B.
- Công nhân A không được xem hoặc hủy đăng ký, xem phản ánh của công nhân B.
- Quản trị hệ thống có phạm vi quản trị rộng nhưng vẫn phải xác thực và ghi nhận các thao tác quan trọng.
- Cần phân biệt quyền xem số liệu thống kê tổng hợp với quyền truy cập thông tin định danh cá nhân.
- Khi tài khoản bị khóa, Backend phải từ chối các yêu cầu tiếp theo theo chính sách xác thực, kể cả khi client vẫn còn lưu token cũ.

### Điểm cần thống nhất

- Use Case hiện có ba vai trò nhưng chưa mô tả chi tiết quyền trên từng API.
- Cần thống nhất quyền quản lý món ăn: dùng chung toàn hệ thống hay phân theo nhà máy.
- Cần xác định có vai trò nhân viên cấp phát riêng hay Quản lý nhà máy trực tiếp quét QR.
- Cần xác định phạm vi xem dữ liệu cá nhân của Quản trị hệ thống.
- Cần thống nhất quyền tạo tài khoản công nhân.

### Tiêu chí kiểm thử

1. Mỗi vai trò gọi API đúng phạm vi quyền.
2. Công nhân thử gọi API dành cho quản lý.
3. Quản lý thử truy cập dữ liệu nhà máy khác.
4. Công nhân thử truy cập dữ liệu của công nhân khác.
5. Gọi API bằng token hết hạn.
6. Khóa tài khoản khi token cũ còn tồn tại và kiểm tra yêu cầu tiếp theo bị từ chối.
7. Kiểm tra Backend không tin mã nhà máy hoặc mã công nhân giả mạo từ client.

------------------------------------------------------------------------

## QT-04. Xem báo cáo toàn hệ thống

**Mục tiêu:** Cung cấp góc nhìn tổng quan về hoạt động của tất cả nhà
máy.

**Tác nhân:** Quản trị hệ thống.\
**Dữ liệu:** `nha_may`, `cong_nhan`, `menu`, `dang_ky_suat_an`,
`danh_gia`, `phan_anh`.

### Luồng chính

1.  Quản trị đăng nhập.
2.  Mở Báo cáo toàn hệ thống.
3.  Chọn khoảng thời gian hoặc nhà máy cần xem.
4.  Backend xác thực vai trò `QUAN_TRI_HE_THONG`.
5.  Backend tổng hợp dữ liệu trên phạm vi toàn hệ thống.
6.  Hệ thống hiển thị số lượng nhà máy, công nhân, menu, đăng ký và các
    chỉ số liên quan.
7.  Quản trị lọc theo nhà máy hoặc thời gian.
8.  Quản trị xem chi tiết khi cần.

### Chỉ số đề xuất

-   Tổng số nhà máy.
-   Tổng số công nhân.
-   Số menu đã tạo.
-   Số đăng ký theo trạng thái.
-   Tỷ lệ nhận suất = số đã nhận / số đăng ký hợp lệ theo định nghĩa báo
    cáo.
-   Điểm đánh giá trung bình.
-   Số phản ánh theo trạng thái.

### Luồng ngoại lệ

-   Không có dữ liệu trong khoảng thời gian.
-   Khoảng ngày không hợp lệ.
-   Truy vấn quá lớn.
-   Quản lý nhà máy cố gọi API báo cáo toàn hệ thống.

### Công thức tính tỷ lệ nhận suất

Đối với một menu hoặc một ngày áp dụng tại thời điểm chốt báo cáo, tỷ lệ nhận suất được tính theo công thức:

\[
\text{Tỷ lệ nhận suất}
=
\frac{\text{Số đăng ký đã nhận}}
{\text{Số đăng ký hợp lệ}}
\times 100\%
\]

Trong đó:

- **Số đăng ký đã nhận:** Số bản ghi có trạng thái `DA_NHAN`.
- **Số đăng ký hợp lệ:** Tổng số bản ghi có trạng thái `DA_DANG_KY` và `DA_NHAN` thuộc cùng menu hoặc ngày áp dụng.
- Các bản ghi có trạng thái `DA_HUY` không được tính vào mẫu số.

Nếu không có đăng ký hợp lệ, hệ thống không thực hiện phép chia và hiển thị tỷ lệ là `0%` hoặc ký hiệu không có dữ liệu theo quy ước báo cáo.

**Lưu ý về thời điểm chốt báo cáo:**

Cần thống nhất thời điểm chốt báo cáo. Nếu đăng ký bị hủy sau thời điểm chốt, nhóm phải quy định rõ báo cáo sử dụng dữ liệu tại thời điểm chốt hay dữ liệu trạng thái hiện tại.

Công thức này đo tỷ lệ nhận trong số đăng ký còn hiệu lực, không phải tỷ lệ nhận trên tổng số suất đã lên kế hoạch chuẩn bị.

### Điểm cần thống nhất

-   Định nghĩa chính xác từng KPI.
-   Có cho xem dữ liệu định danh công nhân ở cấp hệ thống hay chỉ số
    liệu tổng hợp.
-   Có cần so sánh giữa các nhà máy hay không.

### Tiêu chí kiểm thử

1.  Tổng hợp nhiều nhà máy.
2.  Lọc một nhà máy.
3.  Lọc khoảng thời gian.
4.  Số liệu tổng hợp khớp truy vấn chi tiết.
5.  Vai trò quản lý không được truy cập báo cáo toàn hệ thống.

------------------------------------------------------------------------

## QT-05. Theo dõi hoạt động hệ thống

**Mục tiêu:** Hỗ trợ quản trị phát hiện lỗi, theo dõi vận hành và kiểm tra các thao tác quan trọng.

**Tác nhân:** Quản trị hệ thống.  
**Dữ liệu hiện có:** `tai_khoan`, các bảng nghiệp vụ.  
**Tình trạng mô hình:** Use Case có chức năng theo dõi hoạt động hệ thống nhưng ERD/schema hiện chưa có bảng nhật ký hoạt động chuyên biệt.

### Luồng nghiệp vụ đề xuất

1. Backend ghi nhận các sự kiện quan trọng trong quá trình xử lý nghiệp vụ như đăng nhập thành công/thất bại, tạo menu, đăng ký, hủy, xác nhận nhận suất, khóa tài khoản và xử lý phản ánh.
2. Mỗi sự kiện lưu các thông tin cần thiết như thời điểm, người thực hiện, vai trò, loại hành động, đối tượng bị tác động và kết quả.
3. Quản trị mở màn hình Nhật ký hoạt động.
4. Quản trị lọc nhật ký theo người dùng, nhà máy, loại hành động và khoảng thời gian.
5. Hệ thống truy vấn và hiển thị các sự kiện phù hợp với điều kiện lọc.
6. Quản trị xem chi tiết sự kiện để phục vụ kiểm tra và xử lý sự cố.

### Trường dữ liệu đề xuất nếu bổ sung bảng nhật ký

- Mã nhật ký.
- Mã tài khoản/người thao tác.
- Vai trò tại thời điểm thực hiện.
- Nhà máy liên quan, nếu có.
- Hành động.
- Loại đối tượng.
- ID đối tượng.
- Thời điểm thực hiện.
- Kết quả thành công/thất bại.
- Thông tin lỗi đã được làm sạch.
- Địa chỉ IP hoặc thông tin thiết bị nếu chính sách bảo mật cho phép.

### Lưu ý bảo mật

- Nhật ký phải được ghi nhận tại Backend, không phụ thuộc vào việc ứng dụng Flutter hoặc Android Admin gửi yêu cầu ghi log.
- Không ghi mật khẩu, JWT, mã xác thực hoặc dữ liệu bí mật vào log.
- Chỉ người có quyền mới được xem nhật ký.
- Không cho người dùng thông thường sửa hoặc xóa nhật ký.
- Cần quy định thời gian lưu trữ và chính sách sao lưu nhật ký.
- Thông tin lỗi cần được làm sạch để tránh lưu dữ liệu nhạy cảm hoặc thông tin xác thực.

### Điểm cần bổ sung

- Cần thiết kế bảng `nhat_ky_hoat_dong` hoặc tích hợp dịch vụ logging phù hợp.
- Cần xác định các sự kiện bắt buộc ghi nhận.
- Cần thống nhất quyền xem nhật ký và thời gian lưu trữ.
- Cần xác định cách ghi nhận các thao tác thất bại, đặc biệt là đăng nhập thất bại và truy cập trái phép.

### Tiêu chí kiểm thử

1. Ghi nhận đăng nhập thành công và thất bại.
2. Ghi nhận thao tác đăng ký, hủy và xác nhận nhận suất.
3. Ghi nhận thao tác khóa tài khoản và xử lý phản ánh.
4. Lọc nhật ký theo khoảng thời gian.
5. Người không có quyền không xem được nhật ký.
6. Kiểm tra nhật ký không chứa mật khẩu, token hoặc thông tin bí mật.
7. Kiểm tra nhật ký vẫn được ghi nhận khi thao tác được thực hiện từ Flutter hoặc Android Admin.

------------------------------------------------------------------------

## 6. Các luồng liên chức năng và quy tắc chuyển trạng thái

### 6.1. Vòng đời đăng ký suất ăn

Theo schema, trạng thái đăng ký có ba giá trị:

  -----------------------------------------------------------------------
  Trạng thái              Ý nghĩa                 Hành động tiếp theo hợp
                                                  lệ theo nghiệp vụ mục
                                                  tiêu
  ----------------------- ----------------------- -----------------------
  `DA_DANG_KY`            Đăng ký đang có hiệu    Có thể hủy nếu còn hạn;
                          lực, chưa nhận suất     có thể được xác nhận
                                                  nhận suất

  `DA_HUY`                Công nhân đã hủy đăng   Có thể đăng ký lại nếu
                          ký                      menu còn hạn; không
                                                  được nhận suất bằng QR
                                                  cũ

  `DA_NHAN`               Suất ăn đã được xác     Không được hủy hoặc
                          nhận cấp cho công nhân  nhận lần hai
  -----------------------------------------------------------------------

Sơ đồ trạng thái mục tiêu:

``` text
                 đăng ký mới
       [Chưa có] -------------> DA_DANG_KY
                                    |   |
                         hủy hợp lệ|   |quét QR hợp lệ
                                    v   v
                                  DA_HUY DA_NHAN
                                    |
                                    | đăng ký lại trước hạn
                                    v
                               DA_DANG_KY
```

**Lưu ý:** Schema cho phép ba trạng thái nhưng không tự định nghĩa toàn
bộ chuyển trạng thái. Quy tắc chuyển trạng thái phải được kiểm tra ở
Backend/service. Đăng ký lại sau hủy là hành vi được thể hiện trong
service đã cung cấp; chuyển `DA_DANG_KY` sang `DA_NHAN` thuộc Use Case
xác nhận nhận suất.

### Quy tắc đăng ký và đăng ký lại suất ăn

Mỗi công nhân chỉ có một bản ghi đăng ký tương ứng với một menu, căn cứ theo ràng buộc `UNIQUE` trên cặp `(ma_cn, ma_menu)` của bảng `dang_ky_suat_an`.

Khi công nhân đăng ký suất ăn lần đầu:

- Backend kiểm tra tài khoản và quyền đăng ký.
- Backend kiểm tra menu tồn tại và còn trong thời hạn đăng ký.
- Backend kiểm tra công nhân chưa có đăng ký hợp lệ cho menu đó.
- Nếu hợp lệ, hệ thống tạo bản ghi đăng ký với trạng thái `DA_DANG_KY`.
- Hệ thống sinh mã QR tương ứng với đăng ký.

Khi công nhân hủy đăng ký:

- Backend kiểm tra quyền sở hữu bản ghi đăng ký.
- Backend kiểm tra trạng thái hiện tại và thời hạn cho phép hủy.
- Nếu hợp lệ, hệ thống chuyển trạng thái đăng ký thành `DA_HUY`.
- Mã QR của lần đăng ký đó phải bị vô hiệu hóa và không được chấp nhận khi xác nhận nhận suất.

Khi công nhân đăng ký lại sau khi hủy:

- Do bảng `dang_ky_suat_an` có ràng buộc `UNIQUE` trên cặp `(ma_cn, ma_menu)`, hệ thống cập nhật bản ghi hiện có, không tạo thêm bản ghi thứ hai cho cùng công nhân và menu.
- Chỉ cho phép đăng ký lại khi bản ghi hiện tại có trạng thái `DA_HUY`.
- Backend kiểm tra menu vẫn trong thời hạn đăng ký.
- Khi đăng ký lại thành công, chuyển trạng thái từ `DA_HUY` về `DA_DANG_KY`.
- Sinh mã QR mới cho lần đăng ký lại.
- Cập nhật thời điểm đăng ký.
- Mã QR cũ phải tiếp tục bị vô hiệu hóa và không được chấp nhận khi xác nhận nhận suất.
- Không cho phép đăng ký lại nếu suất ăn đã ở trạng thái `DA_NHAN`.

### Quy tắc quản lý trạng thái

- `DA_DANG_KY`: Công nhân đã đăng ký suất ăn và đang chờ nhận.
- `DA_HUY`: Công nhân đã hủy đăng ký.
- `DA_NHAN`: Công nhân đã được xác nhận nhận suất ăn.

Các trạng thái phải được chuyển theo quy trình nghiệp vụ hợp lệ. Không được chuyển một đăng ký đã nhận suất (`DA_NHAN`) về trạng thái đăng ký hoặc hủy nếu chưa có quy trình xử lý riêng được nhóm thống nhất.

### Quy tắc bảo đảm tính nhất quán

- Mỗi công nhân không có nhiều bản ghi đăng ký cho cùng một menu.
- Mã QR phải tương ứng với lần đăng ký hiện hành.
- Backend phải kiểm tra trạng thái đăng ký trước khi chấp nhận mã QR.
- Việc đăng ký, hủy và đăng ký lại phải được xử lý nhất quán để tránh phát sinh nhiều thao tác đồng thời làm sai trạng thái dữ liệu.

### 6.2. Vòng đời phản ánh

``` text
DA_TIEP_NHAN -> DANG_XU_LY -> DA_GIAI_QUYET
```

Schema kiểm soát tập giá trị nhưng chưa áp đặt thứ tự chuyển trạng thái.
Backend cần xác định có cho phép mở lại phản ánh đã giải quyết hay
không.

### 6.3. Vòng đời menu

Use Case và schema thể hiện menu có ngày áp dụng, thời điểm chốt và ghi
chú, nhưng chưa có trường trạng thái menu.

Có thể mô tả trạng thái nghiệp vụ ở mức khái niệm:

``` text
Đang soạn -> Đã công bố -> Đã chốt -> Đã áp dụng
```

Đây là **đề xuất**, không phải trạng thái đã tồn tại trong schema. Nếu
nhóm cần quản lý chặt quy trình, nên bổ sung `trang_thai` hoặc bảng lịch
sử trạng thái.

### 6.4. Quy tắc thời gian

Các mốc thời gian không được nhầm lẫn:

  Trường                                Ý nghĩa
  ------------------------------------- -------------------------------------
  `menu.ngay_ap_dung`                   Ngày công nhân sử dụng suất ăn
  `menu.thoi_diem_chot`                 Hạn cuối đăng ký/hủy theo nghiệp vụ
  `dang_ky_suat_an.thoi_gian_dang_ky`   Thời điểm công nhân đăng ký
  `dang_ky_suat_an.thoi_gian_nhan`      Thời điểm xác nhận đã nhận suất
  `danh_gia.ngay_danh_gia`              Thời điểm gửi đánh giá
  `phan_anh.ngay_phan_anh`              Thời điểm gửi phản ánh

------------------------------------------------------------------------

### Quy tắc lưu trữ thời gian

- Đối với các trường sử dụng kiểu `TIMESTAMPTZ`, nên lưu thời điểm theo chuẩn UTC.
- Khi hiển thị cho người dùng hoặc áp dụng quy tắc nghiệp vụ theo giờ địa phương, chuyển đổi sang múi giờ Việt Nam (`Asia/Ho_Chi_Minh`).
- Các thành phần Flutter Client, Android Admin và Backend cần thống nhất cách trao đổi dữ liệu thời gian, ưu tiên sử dụng định dạng ISO 8601 có thông tin múi giờ.

### Quy tắc kiểm tra thời hạn

- Thời điểm bắt đầu và kết thúc đăng ký phải được kiểm tra tại Backend.
- Việc xác định đăng ký còn hạn hay đã hết hạn phải dựa trên thời điểm chuẩn và múi giờ đã thống nhất.
- Không nên so sánh thời điểm chốt đăng ký bằng chuỗi ngày giờ tự định dạng ở phía ứng dụng.
- Không chỉ dựa vào đồng hồ trên thiết bị người dùng để quyết định một thao tác có còn hợp lệ hay không.
- Các thao tác đăng ký, hủy và đăng ký lại phải tuân thủ thời điểm chốt đăng ký của menu.

### Quy tắc hiển thị

- Thời gian hiển thị cho người dùng được chuyển đổi sang múi giờ Việt Nam.
- Ngày giờ phải được định dạng thống nhất giữa Flutter Client và Android Admin.
- Việc chuyển đổi múi giờ chỉ phục vụ hiển thị và xử lý nghiệp vụ; không được làm thay đổi thời điểm thực tế đã lưu trong cơ sở dữ liệu.

## 7. Ma trận liên kết Use Case -- Bảng dữ liệu

  -------------------------------------------------------------------------
  Use Case                Bảng chính                Bảng liên quan
  ----------------------- ------------------------- -----------------------
  Đăng nhập               `tai_khoan`               `cong_nhan`, `nha_may`

  Xem thực đơn            `menu`                    `menu_mon_an`,
                                                    `mon_an`, `nha_may`

  Đăng ký suất ăn         `dang_ky_suat_an`         `menu`, `menu_mon_an`,
                                                    `cong_nhan`

  Hủy đăng ký             `dang_ky_suat_an`         `menu`

  Xem mã QR               `dang_ky_suat_an`         `menu`, `cong_nhan`

  Tra cứu lịch sử đăng ký `dang_ky_suat_an`         `menu`, `nha_may`

  Đánh giá suất ăn        `danh_gia`                `cong_nhan`, `menu`, có
                                                    thể `dang_ky_suat_an`

  Gửi phản ánh            `phan_anh`                `cong_nhan`

  Xem trạng thái phản ánh `phan_anh`                `cong_nhan`

  Quản lý công nhân       `cong_nhan`               `nha_may`, `tai_khoan`

  Quản lý menu            `menu`, `menu_mon_an`     `mon_an`, `nha_may`

  Quản lý món ăn          `mon_an`                  `dinh_muc`,
                                                    `menu_mon_an`

  Theo dõi đăng ký        `dang_ky_suat_an`         `cong_nhan`, `menu`,
                                                    `menu_mon_an`

  Xác nhận nhận suất      `dang_ky_suat_an`         `menu`, `cong_nhan`

  Quản lý phản ánh        `phan_anh`                `cong_nhan`

  Xem đánh giá            `danh_gia`                `cong_nhan`, `menu`

  Thống kê suất ăn        `dang_ky_suat_an`         `menu`, `menu_mon_an`,
                                                    `mon_an`, `dinh_muc`

  Xuất báo cáo nhà máy    Nhiều bảng nghiệp vụ      `nha_may`

  Quản lý nhà máy         `nha_may`                 `cong_nhan`, `menu`,
                                                    `tai_khoan`

  Quản lý tài khoản       `tai_khoan`               `cong_nhan`, `nha_may`

  Phân quyền              `tai_khoan`               ---

  Báo cáo toàn hệ thống   Nhiều bảng nghiệp vụ      `nha_may`

  Theo dõi hoạt động hệ   Chưa có bảng log          Cần bổ sung
  thống                                             

  Sinh mã QR              `dang_ky_suat_an.ma_qr`   ---

  Quét mã QR              `dang_ky_suat_an`         `menu`, `cong_nhan`
  -------------------------------------------------------------------------

------------------------------------------------------------------------

## 8. Quy tắc kiểm tra dữ liệu và ràng buộc cần lưu ý

### 8.1. Ràng buộc định danh

-   Mã nhà máy không trùng.
-   Mã công nhân không trùng trong cùng nhà máy.
-   Tên đăng nhập không trùng.
-   Mỗi công nhân liên kết tối đa một tài khoản.
-   Một công nhân không đăng ký cùng menu nhiều bản ghi.

### 8.2. Ràng buộc giá trị

-   Vai trò chỉ nhận ba giá trị đã định nghĩa.
-   Loại suất chỉ là `THUONG` hoặc `CHAY`.
-   Trạng thái đăng ký chỉ là `DA_DANG_KY`, `DA_HUY`, `DA_NHAN`.
-   Điểm đánh giá từ 1 đến 5.
-   Trạng thái phản ánh chỉ thuộc ba giá trị cho phép.
-   Giá món ăn không âm.

### 8.3. Ràng buộc tham chiếu

-   Công nhân phải thuộc nhà máy tồn tại.
-   Tài khoản công nhân phải liên kết công nhân tồn tại.
-   Tài khoản quản lý phải liên kết nhà máy tồn tại.
-   Menu phải thuộc nhà máy tồn tại.
-   Món trong menu phải tồn tại.
-   Đăng ký phải tham chiếu công nhân và menu tồn tại.
-   Đánh giá phải tham chiếu công nhân và menu tồn tại.
-   Phản ánh phải tham chiếu công nhân tồn tại.
-   Định mức phải tham chiếu món tồn tại.

### 8.4. Tính nhất quán giao dịch

Các thao tác có nhiều bước ghi dữ liệu nên dùng transaction: - Tạo menu
và các món trong menu. - Đăng ký suất ăn và sinh QR. - Đăng ký lại sau
hủy. - Xác nhận nhận suất. - Cập nhật trạng thái phản ánh nếu có nhiều
bản ghi liên quan.

Đối với thao tác quét QR, cần khóa hoặc cập nhật có điều kiện để tránh
hai thiết bị cùng xác nhận một suất.

------------------------------------------------------------------------

## 9. Các điểm thiếu hoặc cần nhóm xác nhận trước khi chốt đặc tả

Đây là danh sách quan trọng để tránh tài liệu phân tích vượt quá khả
năng của ERD/schema hiện tại.

  -------------------------------------------------------------------------------
                    STT Vấn đề           Hiện trạng trong  Đề xuất cần quyết định
                                         nguồn             
  --------------------- ---------------- ----------------- ----------------------
                      1 Hình thức đăng   Schema công nhân  Chốt mã công nhân + mã
                        nhập công nhân   không có          nhà máy + mật khẩu
                                         username; tài     hoặc cơ chế khác
                                         khoản công nhân   
                                         để                
                                         `ten_dang_nhap`   
                                         NULL              

                      2 Nhân viên quét   Use Case ghi quản Quản lý trực tiếp quét
                        QR               lý xác nhận nhận  hay bổ sung vai trò
                                         suất; chưa có vai 
                                         trò nhân viên cấp 
                                         phát              

                      3 API/quy trình    Use Case có sinh  Xác định endpoint xác
                        xác thực QR      và quét QR;       thực QR và cách sinh
                                         schema chỉ lưu    token
                                         `ma_qr`           

                      4 Nhật ký quét QR  Không có bảng log Bổ sung nếu cần kiểm
                                                           toán

                      5 Trạng thái menu  Không có cột      Có cần
                                         trạng thái        NHAP/CONG_BO/DA_CHOT
                                                           không

                      6 Sửa menu sau     Chưa có quy tắc   Cấm sửa món/loại suất
                        đăng ký                            sau khi có đăng ký hay
                                                           cho phép có kiểm soát

                      7 Số lượng suất    Không có sức chứa Có giới hạn suất
                        tối đa                             thường/chay hay không

                      8 Đổi loại suất    Service chỉ cho   Có cho đổi loại trước
                                         đăng ký lại sau   hạn hay không
                                         hủy               

                      9 QR khi hủy/đăng  Service sinh QR   Quy định QR cũ bị vô
                        ký lại           mới khi đăng ký   hiệu hóa
                                         lại               

                     10 Điều kiện đánh   Bảng đánh giá gắn Có bắt buộc trạng thái
                        giá              công nhân + menu  `DA_NHAN` không

                     11 Sửa đánh giá     Chưa có quy trình Cho sửa trong thời hạn
                                                           nào

                     12 Phản ánh gắn     Bảng phản ánh     Có cần liên kết phản
                        menu             không có          ánh với menu/đăng ký
                                         `ma_menu`         

                     13 Trao đổi phản    Chỉ có trạng thái Có cần phản hồi hai
                        ánh              và nội dung ban   chiều và lịch sử xử lý
                                         đầu               

                     14 Trạng thái công  Không có cột      Có cần nghỉ việc/ngừng
                        nhân             trạng thái trong  hoạt động
                                         `cong_nhan`       

                     15 Trạng thái nhà   Không có cột      Có cần tạm ngưng nhà
                        máy              trạng thái        máy

                     16 Nhật ký hệ thống Use Case có nhưng Bổ sung bảng log hoặc
                                         schema chưa có    dịch vụ logging
                                         bảng log          

                     17 Xuất báo cáo     Use Case có,      Chốt định dạng và nội
                                         schema không lưu  dung
                                         file/báo cáo      

                     18 Định mức theo    Định mức gắn món, Chốt cách cộng định
                        suất             menu loại suất có mức cho một suất
                                         nhiều món         

                     19 Phân quyền danh  `mon_an` không    Xác nhận danh mục món
                        mục món          gắn nhà máy       dùng chung hay phân
                                                           nhà máy

                     20 Xóa dữ liệu      Các bảng có nhiều Ưu tiên khóa/ngừng sử
                                         FK lịch sử        dụng thay vì xóa vật
                                                           lý
  -------------------------------------------------------------------------------

------------------------------------------------------------------------

## 10. Danh sách kịch bản kiểm thử nghiệp vụ tổng thể

### 10.1. Kịch bản thành công xuyên suốt

1.  Quản trị tạo nhà máy.
2.  Quản trị tạo tài khoản quản lý cho nhà máy.
3.  Quản lý thêm công nhân.
4.  Quản lý tạo tài khoản công nhân.
5.  Quản lý tạo món ăn và định mức.
6.  Quản lý tạo menu cho một ngày.
7.  Công nhân đăng nhập.
8.  Công nhân xem menu.
9.  Công nhân đăng ký suất thường hoặc chay.
10. Hệ thống tạo QR.
11. Công nhân xem QR.
12. Quản lý theo dõi danh sách đăng ký.
13. Quản lý quét QR và xác nhận nhận suất.
14. Hệ thống cập nhật trạng thái `DA_NHAN` và thời gian nhận.
15. Công nhân đánh giá menu.
16. Công nhân gửi phản ánh.
17. Quản lý xử lý phản ánh.
18. Công nhân xem trạng thái phản ánh.
19. Quản lý thống kê và xuất báo cáo.
20. Quản trị xem báo cáo toàn hệ thống.

### 10.2. Kịch bản đăng ký và hủy

1.  Công nhân đăng ký trước hạn.
2.  Kiểm tra trạng thái `DA_DANG_KY`.
3.  Hủy trước hạn.
4.  Kiểm tra trạng thái `DA_HUY`.
5.  Đăng ký lại trước hạn.
6.  Kiểm tra QR được sinh mới và trạng thái trở về `DA_DANG_KY`.
7.  Thử hủy sau hạn.
8.  Thử đăng ký lại sau hạn.
9.  Thử hủy khi đã `DA_NHAN`.

### 10.3. Kịch bản phân quyền

1.  Công nhân A xem đăng ký của A.
2.  Công nhân A thử xem đăng ký của B.
3.  Quản lý nhà máy 1 xem đăng ký nhà máy 1.
4.  Quản lý nhà máy 1 thử xem menu nhà máy 2.
5.  Quản lý nhà máy 1 thử cập nhật phản ánh nhà máy 2.
6.  Quản trị xem báo cáo toàn hệ thống.
7.  Tài khoản bị khóa gọi API bằng token cũ.

### 10.4. Kịch bản dữ liệu biên

-   Không có menu.
-   Menu không có món.
-   Menu chỉ có suất thường.
-   Menu chỉ có suất chay.
-   Giá món bằng 0.
-   Giá món âm.
-   Điểm đánh giá 1 và 5.
-   Điểm đánh giá 0 và 6.
-   Tiêu đề phản ánh rỗng.
-   Nội dung phản ánh rỗng.
-   Mã QR rỗng hoặc không tồn tại.
-   Đăng ký đã hủy.
-   Đăng ký đã nhận.
-   Hai yêu cầu cùng lúc.

------------------------------------------------------------------------

## 11. Đề xuất thứ tự triển khai theo mức độ ưu tiên

  -----------------------------------------------------------------------
  Ưu tiên                 Nhóm chức năng          Lý do
  ----------------------- ----------------------- -----------------------
  P0                      Đăng nhập, phân quyền,  Nền tảng bảo mật và
                          quản lý nhà máy/tài     phạm vi dữ liệu
                          khoản                   

  P0                      Quản lý công nhân, món  Tạo dữ liệu đầu vào cho
                          ăn, menu                nghiệp vụ đặt suất

  P0                      Xem menu, đăng ký, hủy, Luồng nghiệp vụ cốt lõi
                          lịch sử                 của công nhân

  P0                      Sinh QR, quét QR, xác   Hoàn thành vòng đời
                          nhận nhận suất          đăng ký và cấp phát

  P1                      Theo dõi đăng ký, thống Hỗ trợ nhà máy chuẩn bị
                          kê suất ăn              và vận hành

  P1                      Đánh giá, gửi phản ánh, Kiểm soát chất lượng và
                          xử lý phản ánh          cải tiến dịch vụ

  P1                      Xuất báo cáo nhà máy,   Hỗ trợ quản lý
                          báo cáo toàn hệ thống   

  P2                      Nhật ký hoạt động, báo  Tăng khả năng giám sát
                          cáo nâng cao            và kiểm toán

  P2                      Quản lý trạng thái      Tăng tính chặt chẽ của
                          menu, lịch sử thay đổi  vận hành
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 12. Bảng phân công nhiệm vụ các thành viên

### 12.1. Nguyên tắc phân công

Bảng dưới đây là phương án phân công theo các mảng công việc đã thể hiện
trong lịch sử và phạm vi triển khai của repository `doan-int4211`. Tên
được ghi theo GitHub username để tránh tự suy đoán họ tên đầy đủ. Nhóm
cần rà soát và xác nhận lại người phụ trách thực tế trước khi dùng bảng
này làm biên bản phân công chính thức.

- Mỗi thành viên chịu trách nhiệm chính về một phân hệ, tự quản lý tiến
  độ, kiểm thử và tài liệu của phần mình.
- Các phân hệ phải thống nhất API, cấu trúc dữ liệu, quy ước đặt tên,
  định dạng phản hồi và quy tắc phân quyền.
- Không tự ý sửa trực tiếp phần việc của thành viên khác nếu chưa trao
  đổi; các thay đổi liên phân hệ cần được thống nhất trước.
- Mỗi nhiệm vụ phải có sản phẩm bàn giao và tiêu chí nghiệm thu cụ thể.
- Thành viên cập nhật tiến độ thường xuyên và tạo các commit có nội dung
  rõ ràng, phản ánh từng phần công việc thực chất.

### 12.2. Phân công chính theo thành viên

| Thành viên (GitHub) | Phân hệ phụ trách chính | Nhiệm vụ chi tiết | Sản phẩm bàn giao |
|---|---|---|---|
| `HTham326` | Flutter Client – ứng dụng công nhân | Xây dựng giao diện và điều hướng ứng dụng công nhân; đăng nhập; lưu và gửi JWT; hiển thị thông tin tài khoản; gọi API xem thực đơn; lọc thực đơn theo ngày; hiển thị món ăn, giá, nguyên liệu và cảnh báo dị ứng; đăng ký suất thường/suất chay; xem danh sách đăng ký; xem chi tiết đăng ký; hủy đăng ký theo điều kiện Backend; hiển thị trạng thái và thông báo lỗi; kiểm thử giao diện và luồng API trên thiết bị/emulator. | Mã nguồn trong `flutter-client/`; các màn hình đăng nhập, trang chủ, thực đơn, đăng ký của tôi và các màn hình liên quan; các service gọi API; cấu hình endpoint; kết quả `flutter analyze`, `flutter test` và minh chứng chạy ứng dụng. |
| `tuanvu254` | Phân tích nghiệp vụ và cơ sở dữ liệu (theo các đóng góp tài liệu/cơ sở dữ liệu đã thấy trong lịch sử repository) | Hoàn thiện Use Case và mô tả nghiệp vụ; rà soát ERD; thiết kế và cập nhật schema PostgreSQL; xác định khóa chính, khóa ngoại, UNIQUE, CHECK và chỉ mục; chuẩn bị dữ liệu mẫu; kiểm tra tính nhất quán giữa Use Case, ERD, schema và API; ghi nhận các quyết định nghiệp vụ cần nhóm thống nhất. | Tài liệu Use Case; ERD; `database/schema.sql`; `database/seed.sql`; tài liệu mô tả cơ sở dữ liệu và các thay đổi đã được nhóm duyệt. |
| `haruestia0613-sudo` | Backend – API và xử lý nghiệp vụ (theo các đóng góp Backend đã thấy trong lịch sử repository) | Xây dựng API bằng Node.js/Express; xác thực JWT và kiểm tra vai trò; xử lý đăng nhập; quản lý dữ liệu công nhân, nhà máy, món ăn và thực đơn; cung cấp API tra cứu thực đơn; xử lý đăng ký, đăng ký lại, hủy đăng ký; sinh và kiểm tra mã QR; xác nhận nhận suất ăn; xử lý đánh giá và phản ánh; thống kê và báo cáo; kiểm tra quyền truy cập và tính nhất quán giao dịch; triển khai và kiểm tra API trên môi trường máy chủ. | Mã nguồn trong `backend/`; danh sách endpoint và tài liệu API; các API hoạt động; kiểm thử API; cấu hình triển khai; URL Backend và minh chứng các endpoint chạy thành công. |
| `TranLoc246` | Android Admin – ứng dụng quản trị | Xây dựng ứng dụng Android bằng Java/XML; thiết kế giao diện và điều hướng; triển khai đăng nhập, phân quyền; quản lý công nhân, món ăn và thực đơn; theo dõi đăng ký suất ăn; quét mã QR và xác nhận nhận suất; tiếp nhận, xử lý phản ánh; xem đánh giá, thống kê và báo cáo; tích hợp API Backend và kiểm thử ứng dụng. | Mã nguồn trong `android-admin/` ; các màn hình quản trị; chức năng tích hợp API; chức năng quét và xác nhận QR; kết quả kiểm thử và minh chứng chạy ứng dụng. |

Danh sách nhiệm vụ của từng thành viên mô tả phạm vi phụ trách và mục tiêu bàn giao của từng phân hệ, không mặc định tất cả chức năng được liệt kê đã hoàn thành tại thời điểm lập tài liệu.

Tiến độ thực hiện từng chức năng cần được cập nhật riêng dựa trên mã nguồn, kết quả kiểm thử và minh chứng bàn giao thực tế.

Việc đánh giá mức độ hoàn thành cần căn cứ vào các tiêu chí:

- Chức năng đã được triển khai trong mã nguồn.
- Chức năng đã tích hợp với các thành phần liên quan.
- Chức năng đã được kiểm thử với dữ liệu phù hợp.
- Có minh chứng kết quả chạy thực tế hoặc kết quả kiểm thử.
- Có tài liệu hướng dẫn hoặc thông tin bàn giao cần thiết.

### 12.3. Hạng mục cần nhóm xác nhận người phụ trách

| Hạng mục | Công việc cần thực hiện | Người phụ trách | Người phối hợp | Tiêu chí bàn giao |
|---|---|---|---|---|
| Android Admin | Xây dựng ứng dụng Android cho Quản lý nhà máy/Quản trị hệ thống; đăng nhập và phân quyền; quản lý công nhân, món ăn, thực đơn; theo dõi đăng ký; quét QR/xác nhận nhận suất; xử lý phản ánh; xem thống kê và báo cáo. | Thành viên 3 | Backend; Cơ sở dữ liệu | Ứng dụng Android chạy được, gọi API thật, hoàn thành các luồng quản trị được nhóm ưu tiên. |
| Flutter Client | Xây dựng ứng dụng Flutter dành cho công nhân; triển khai đăng nhập và xác thực JWT; hiển thị thông tin tài khoản; xem và lọc thực đơn theo ngày; xem thông tin món ăn, giá, nguyên liệu và cảnh báo dị ứng; đăng ký suất thường/suất chay; xem danh sách, chi tiết và hủy đăng ký; hiển thị trạng thái và thông báo lỗi. | `HTham326` | Backend; Cơ sở dữ liệu | Ứng dụng Flutter chạy được trên Android emulator hoặc thiết bị Android, gọi API thật, hoàn thành các luồng công nhân được nhóm ưu tiên; có kết quả kiểm thử và minh chứng. |
| Tích hợp Backend – Flutter | Thống nhất endpoint, phương thức HTTP, query/body, JSON response, mã lỗi và quy tắc xác thực; kiểm thử các luồng đăng nhập, menu, đăng ký, xem đăng ký và hủy. | Thành viên 2 và 4 | Cơ sở dữ liệu | Các luồng công nhân chạy xuyên suốt từ giao diện đến cơ sở dữ liệu; lỗi được hiển thị đúng. |
| Tích hợp Backend – Android Admin | Thống nhất API dành cho quản lý; kiểm tra vai trò, phạm vi nhà máy và dữ liệu trả về. | Thành viên 2 và 3 | Cơ sở dữ liệu | Các luồng quản trị chạy trên dữ liệu thật và không truy cập chéo nhà máy. |
| Kiểm thử tích hợp và nghiệm thu | Lập test case theo Use Case; chuẩn bị tài khoản/dữ liệu mẫu; kiểm thử luồng thành công, luồng ngoại lệ, phân quyền và dữ liệu biên; ghi nhận lỗi và kết quả sửa lỗi. | Cả nhóm; phân công người tổng hợp | Tất cả phân hệ | Có bảng test case, kết quả Pass/Fail, minh chứng và danh sách lỗi đã xử lý/còn tồn tại. |
| Báo cáo và thuyết trình | Tổng hợp kiến trúc, nghiệp vụ, thiết kế dữ liệu, công nghệ, chức năng, kết quả kiểm thử và hạn chế; chuẩn bị demo thống nhất. | Chưa cập nhật | Cả nhóm | Báo cáo đúng mẫu môn học; slide và kịch bản demo; các thành viên nắm được phần việc của mình. |

### 12.4. Ma trận trách nhiệm theo phân hệ

Ký hiệu:

- **C** – Chịu trách nhiệm chính, trực tiếp thực hiện và bàn giao.
- **P** – Phối hợp, cung cấp thông tin hoặc tích hợp.
- **N** – Nhóm cùng tham gia kiểm thử/nghiệm thu.
- **CXN** – Chưa xác định, nhóm cần thống nhất người phụ trách.

| Công việc/phân hệ | `HTham326` – Flutter | `tuanvu254` – Phân tích/DB | `haruestia0613-sudo` – Backend | `TranLoc246` - Android Admin |
|---|:---:|:---:|:---:|:---:|
| Phân tích Use Case, luồng nghiệp vụ | P | C | P | P |
| Thiết kế ERD, schema, dữ liệu mẫu | P | C | P | P |
| API đăng nhập, JWT, phân quyền | P | P | C | P |
| Flutter – ứng dụng công nhân | C | P | P | — |
| Backend – xử lý nghiệp vụ và API | P | P | C | P |
| Android Admin – ứng dụng quản lý | — | P | P | P |
| Tích hợp API với Flutter | C | P | C | — |
| Tích hợp API với Android Admin | — | P | C | P |
| Kiểm thử cơ sở dữ liệu và API | P | C | C | P |
| Kiểm thử ứng dụng Flutter | C | P | P | — |
| Kiểm thử ứng dụng Android Admin | — | P | P | N |
| Kiểm thử tích hợp toàn hệ thống | N | N | N | N |
| Báo cáo, slide và demo cuối kỳ | N | N | N | N |

### 12.5. Quy trình phối hợp và bàn giao giữa các thành viên

1. **Phân tích nghiệp vụ và dữ liệu:** thành viên phụ trách phân tích/DB
   thống nhất Use Case, ERD, schema và dữ liệu mẫu; Backend và hai ứng
   dụng rà soát để bảo đảm dữ liệu đáp ứng các luồng cần triển khai.
2. **Thống nhất hợp đồng API:** Backend công bố endpoint, phương thức,
   tham số, cấu trúc JSON, mã HTTP, yêu cầu JWT và quyền truy cập. Flutter
   và Android Admin tích hợp theo hợp đồng đã thống nhất.
3. **Triển khai độc lập theo phân hệ:** mỗi thành viên làm trong thư mục
   được phân công; không ghi đè hoặc chỉnh sửa tùy tiện mã nguồn của
   thành viên khác.
4. **Kiểm thử đơn vị/phân hệ:** từng thành viên tự kiểm tra phần việc,
   sửa lỗi và cung cấp minh chứng trước khi tích hợp.
5. **Kiểm thử tích hợp:** cả nhóm kiểm tra luồng xuyên suốt, từ giao diện
   qua API đến cơ sở dữ liệu; xác minh cả trường hợp thành công và thất
   bại.
6. **Nghiệm thu và cập nhật tài liệu:** chỉ đánh dấu hoàn thành khi có
   sản phẩm bàn giao, kết quả kiểm thử và xác nhận của nhóm.

### 12.6. Tiêu chí đánh giá hoàn thành nhiệm vụ

| Tiêu chí | Yêu cầu nghiệm thu |
|---|---|
| Đúng phạm vi | Hoàn thành các chức năng được giao, không tự ý bỏ qua Use Case đã thống nhất. |
| Đúng nghiệp vụ | Luồng chính, luồng thay thế và ngoại lệ được xử lý theo quy tắc đã thống nhất. |
| Đúng dữ liệu | Dữ liệu được lưu/đọc đúng; khóa và ràng buộc được tôn trọng; không phát sinh dữ liệu sai lệch. |
| Đúng phân quyền | Người dùng chỉ thao tác trên dữ liệu thuộc phạm vi vai trò/công nhân/nhà máy được phép. |
| Tích hợp được | Phân hệ giao tiếp được với các phân hệ liên quan qua API hoặc giao diện đã thống nhất. |
| Có kiểm thử | Có test case, kết quả kiểm thử và minh chứng; các lỗi nghiêm trọng được xử lý trước nghiệm thu. |
| Có tài liệu | Có hướng dẫn chạy, mô tả chức năng/API/cấu trúc dữ liệu và ghi nhận các giới hạn còn tồn tại. |
| Có lịch sử đóng góp | Commit có nội dung cụ thể, phản ánh phần việc thực tế; không gom nhiều tuần công việc thành một commit hình thức. |

------------------------------------------------------------------------

## 13. Kết luận

Hệ thống đặt suất ăn công nghiệp được tổ chức quanh ba nhóm tác nhân:
Công nhân, Quản lý nhà máy và Quản trị hệ thống. Luồng nghiệp vụ cốt lõi
là:

**Quản lý dữ liệu nhà máy và công nhân → lập thực đơn → công nhân xem
menu → đăng ký suất ăn → sinh QR → quản lý xác nhận nhận suất → công
nhân đánh giá/gửi phản ánh → quản lý thống kê và báo cáo.**

ERD và schema hiện tại đã cung cấp nền tảng dữ liệu cho phần lớn luồng
chính: nhà máy, công nhân, tài khoản, món ăn, menu, đăng ký, đánh giá,
phản ánh và định mức. Use Case đã mô hình hóa thêm các hành vi quản trị,
QR, báo cáo và giám sát.

**Nguyên tắc quan trọng:** mọi thao tác ảnh hưởng dữ liệu phải được xác
thực ở Backend; mọi truy vấn phải giới hạn đúng công nhân/nhà máy; các
thao tác đăng ký, hủy và xác nhận nhận suất phải bảo đảm tính nhất quán
khi có yêu cầu đồng thời.


# PHỤ LỤC A - USE CASE DIAGRAM

Sơ đồ tổng quan tác nhân và chức năng mô tả các nhóm người dùng chính của hệ thống và những chức năng tương ứng mà mỗi nhóm có thể thực hiện.

Sơ đồ được xây dựng bằng Mermaid với dạng `flowchart LR`, thể hiện mối liên hệ tổng quan giữa tác nhân và các nhóm chức năng. Đây là sơ đồ tổng quan nghiệp vụ, không phải sơ đồ Use Case UML chuẩn.

```mermaid
flowchart LR
    CN[👷 Công nhân]
    QL[🏭 Quản lý nhà máy]
    QT[👨‍💼 Quản trị hệ thống]

    UC01((Đăng nhập))
    UC02((Xem menu))
    UC03((Đăng ký suất ăn))
    UC04((Hủy đăng ký suất ăn))
    UC05((Xem mã QR))
    UC06((Xem lịch sử đăng ký))
    UC07((Đánh giá suất ăn))
    UC08((Gửi phản ánh))
    UC09((Xem trạng thái phản ánh))
    UC10((Quản lý công nhân))
    UC11((Quản lý món ăn))
    UC12((Quản lý menu))
    UC13((Theo dõi đăng ký))
    UC14((Xác nhận nhận suất))
    UC15((Quản lý phản ánh))
    UC16((Xem đánh giá))
    UC17((Thống kê suất ăn))
    UC18((Xuất báo cáo))
    UC19((Quản lý nhà máy))
    UC20((Quản lý tài khoản))
    UC21((Phân quyền))
    UC22((Báo cáo toàn hệ thống))
    UC23((Theo dõi hoạt động))

    CN --> UC01
    CN --> UC02
    CN --> UC03
    CN --> UC04
    CN --> UC05
    CN --> UC06
    CN --> UC07
    CN --> UC08
    CN --> UC09
    QL --> UC10
    QL --> UC11
    QL --> UC12
    QL --> UC13
    QL --> UC14
    QL --> UC15
    QL --> UC16
    QL --> UC17
    QL --> UC18
    QT --> UC19
    QT --> UC20
    QT --> UC21
    QT --> UC22
    QT --> UC23
```


# PHỤ LỤC B - ERD

```mermaid
erDiagram
NHA_MAY ||--o{ CONG_NHAN : quan_ly
NHA_MAY ||--o{ MENU : co
NHA_MAY ||--o{ TAI_KHOAN : quan_ly
CONG_NHAN o|--o| TAI_KHOAN : so_huu
MENU ||--o{ MENU_MON_AN : gom
MON_AN ||--o{ MENU_MON_AN : thuoc
CONG_NHAN ||--o{ DANG_KY_SUAT_AN : dang_ky
MENU ||--o{ DANG_KY_SUAT_AN : duoc_dang_ky
CONG_NHAN ||--o{ DANH_GIA : viet
MENU ||--o{ DANH_GIA : duoc_danh_gia
CONG_NHAN ||--o{ PHAN_ANH : gui
MON_AN ||--o{ DINH_MUC : co
```

### Ghi chú về quan hệ giữa nhà máy và tài khoản

Quan hệ giữa `NHA_MAY` và `TAI_KHOAN` chỉ áp dụng cho tài khoản có vai trò `QUAN_LY_NHA_MAY`.

- Tài khoản `QUAN_LY_NHA_MAY` liên kết với nhà máy thông qua `ma_nha_may`.
- Tài khoản `QUAN_TRI_HE_THONG` không liên kết trực tiếp với nhà máy hoặc công nhân.
- Tài khoản `CONG_NHAN` liên kết với thông tin công nhân thông qua `ma_cn`.

Các quan hệ và ràng buộc cụ thể cần được đối chiếu với SQL Schema thực tế để bảo đảm ERD phản ánh đúng mô hình dữ liệu đã triển khai.

# PHỤ LỤC C - SQL SCHEMA

SQL Schema của hệ thống được quản lý trong tệp `database/schema.sql` thuộc repository của dự án.

Tệp này định nghĩa cấu trúc cơ sở dữ liệu PostgreSQL, bao gồm các bảng, khóa chính, khóa ngoại, ràng buộc dữ liệu và các thành phần liên quan.

# PHỤ LỤC B2 - ERD ĐẦY ĐỦ THUỘC TÍNH

```mermaid
erDiagram
NHA_MAY {
    INT ma_nha_may PK
    VARCHAR ma_nha_may_code UK
    VARCHAR ten_nha_may
    TEXT dia_chi
    VARCHAR so_dien_thoai
}
CONG_NHAN {
    INT ma_cn PK
    INT ma_nha_may FK
    VARCHAR ma_cong_nhan
    VARCHAR ho_ten
    VARCHAR gioi_tinh
    DATE ngay_sinh
    VARCHAR bo_phan
    VARCHAR ca_lam_viec
}
TAI_KHOAN {
    INT ma_tk PK
    INT ma_cn FK
    INT ma_nha_may FK
    VARCHAR ten_dang_nhap
    VARCHAR password_hash
    VARCHAR vai_tro
    BOOLEAN trang_thai
}
MON_AN {
    INT ma_mon PK
    VARCHAR ten_mon
    TEXT mo_ta
    NUMERIC gia
    TEXT anh_url
    TEXT nguyen_lieu
    TEXT canh_bao_di_ung
}
MENU {
    INT ma_menu PK
    INT ma_nha_may FK
    DATE ngay_ap_dung
    TIMESTAMPTZ thoi_diem_chot
    TEXT ghi_chu
}
MENU_MON_AN {
    INT ma_menu PK
    INT ma_mon PK
    VARCHAR loai_suat PK
}
DANG_KY_SUAT_AN {
    INT ma_dang_ky PK
    INT ma_cn FK
    INT ma_menu FK
    VARCHAR loai_suat
    VARCHAR ma_qr
    TIMESTAMPTZ thoi_gian_dang_ky
    TIMESTAMPTZ thoi_gian_nhan
    VARCHAR trang_thai
}
DANH_GIA {
    INT ma_danh_gia PK
    INT ma_cn FK
    INT ma_menu FK
    INT diem_so
    TEXT nhan_xet
    TIMESTAMPTZ ngay_danh_gia
}
PHAN_ANH {
    INT ma_phan_anh PK
    INT ma_cn FK
    VARCHAR tieu_de
    TEXT noi_dung
    TEXT anh_url
    TIMESTAMPTZ ngay_phan_anh
    VARCHAR trang_thai
}
DINH_MUC {
    INT ma_mon PK
    VARCHAR ten_nguyen_lieu PK
    NUMERIC so_luong
    VARCHAR don_vi
}
NHA_MAY ||--o{ CONG_NHAN : quan_ly
NHA_MAY ||--o{ MENU : co
NHA_MAY ||--o{ TAI_KHOAN : quan_ly
CONG_NHAN o|--o| TAI_KHOAN : so_huu
MENU ||--o{ MENU_MON_AN : gom
MON_AN ||--o{ MENU_MON_AN : thuoc
CONG_NHAN ||--o{ DANG_KY_SUAT_AN : dang_ky
MENU ||--o{ DANG_KY_SUAT_AN : duoc_dang_ky
CONG_NHAN ||--o{ DANH_GIA : viet
MENU ||--o{ DANH_GIA : duoc_danh_gia
CONG_NHAN ||--o{ PHAN_ANH : gui
MON_AN ||--o{ DINH_MUC : co
```
