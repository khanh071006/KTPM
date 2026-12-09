# BÁO CÁO KIỂM THỬ CHỨC NĂNG ĐĂNG NHẬP — BLUEMOON

## 1. Thông tin chung

| Mục | Thông tin |
|---|---|
| Dự án | BlueMoon — Apartment Management System |
| Công việc | Issue #6 — Kiểm thử chức năng đăng nhập |
| Người kiểm thử | Tài |
| Ngày ghi nhận | 09/12/2026 |
| Môi trường | Windows; trình duyệt Chrome; Frontend React (localhost:3000); Backend Spring Boot (localhost:9090); MySQL trên Docker (cổng máy 3307) |
| Tài khoản kiểm thử | `admin` (không lưu mật khẩu trong báo cáo) |
| Kết quả người kiểm thử xác nhận | 9/9 test case PASS |
## 2. Bảng kết quả kiểm thử

| Mã TC | Trường hợp kiểm thử | Các bước thực hiện | Kết quả mong đợi | Kết quả thực tế do người kiểm thử xác nhận | Trạng thái | Minh chứng |
|---|---|---|---|---|---|---|
| TC01 | Đăng nhập đúng tài khoản admin | Mở trang đăng nhập; nhập tài khoản admin và mật khẩu hợp lệ; chọn **Sign In**. | Đăng nhập thành công, chuyển đến Admin Dashboard. | Đăng nhập thành công và hiển thị Admin Dashboard. | **PASS** | [TC01](evidence/TC01-login-success.png) |
| TC02 | Đăng nhập sai mật khẩu | Nhập `admin` và mật khẩu không đúng; chọn **Sign In**. | Từ chối đăng nhập, có phản hồi lỗi phù hợp. | Người kiểm thử xác nhận hệ thống từ chối đăng nhập sai mật khẩu theo yêu cầu. | **PASS** | [TC02](evidence/TC02-wrong-password.png) |
| TC03 | Tên đăng nhập không tồn tại | Nhập tên đăng nhập không có trong hệ thống và một mật khẩu; chọn **Sign In**. | Không cho đăng nhập. | Người kiểm thử xác nhận hệ thống không cho đăng nhập bằng tài khoản không tồn tại. | **PASS** | [TC03](evidence/TC03-invalid-username.png) |
| TC04 | Bỏ trống Username | Để trống **Username**, điền **Password**, chọn **Sign In**. | Yêu cầu nhập tên đăng nhập; không đăng nhập. | Người kiểm thử xác nhận hệ thống xử lý đúng trường Username bỏ trống. | **PASS** | [TC04](evidence/TC04-empty-username.png) |
| TC05 | Bỏ trống Password | Điền **Username**, để trống **Password**, chọn **Sign In**. | Yêu cầu nhập mật khẩu; không đăng nhập. | Người kiểm thử xác nhận hệ thống xử lý đúng trường Password bỏ trống. | **PASS** | [TC05](evidence/TC05-empty-password.png) |
| TC06 | Bỏ trống cả hai trường | Để trống **Username** và **Password**, chọn **Sign In**. | Không cho đăng nhập; yêu cầu bổ sung dữ liệu. | Người kiểm thử xác nhận hệ thống không cho đăng nhập khi cả hai trường trống. | **PASS** | [TC06](evidence/TC06-empty-fields.png) |
| TC07 | Hiện/ẩn mật khẩu | Nhập mật khẩu; nhấn biểu tượng con mắt và nhấn lại. | Mật khẩu chuyển đúng giữa chế độ ẩn/hiện mà không thay đổi giá trị. | Người kiểm thử xác nhận nút hiện/ẩn mật khẩu hoạt động đúng. | **PASS** | [TC07](evidence/TC07-show-hide-password.png) |
| TC08 | Đăng xuất | Đăng nhập thành công; chọn **Log Out**. | Kết thúc phiên đăng nhập. | Người kiểm thử xác nhận thao tác đăng xuất hoạt động đúng. | **PASS** | [TC08](evidence/TC08-logout.png) |
| TC09 | Mở trang quản trị sau đăng xuất | Đăng nhập và sao chép URL quản trị; đăng xuất; truy cập lại URL đó. | Người chưa xác thực không truy cập được dữ liệu quản trị. | Người kiểm thử xác nhận không truy cập được trang/dữ liệu quản trị theo tiêu chí kiểm thử sau khi đăng xuất. | **PASS** | [TC09](evidence/TC09-access-after-logout.png) |

## 3. Tổng hợp kết quả

| Trạng thái | Số lượng |
|---|---:|
| Tổng số test case | **9** |
| PASS | **9** |
| FAIL | **0** |
| BLOCKED | **0** |
| NOT RUN | **0** |
| Tỷ lệ PASS trong phạm vi 9 ca đã ghi nhận | **100%** |

## 4. Danh sách ảnh minh chứng

Tất cả ảnh được đặt trong thư mục `docs/testing/evidence/` của dự án:

1. `TC01-login-success.png`
2. `TC02-wrong-password.png`
3. `TC03-invalid-username.png`
4. `TC04-empty-username.png`
5. `TC05-empty-password.png`
6. `TC06-empty-fields.png`
7. `TC07-show-hide-password.png`
8. `TC08-logout.png`
9. `TC09-access-after-logout.png`

## 5. Kết luận và giới hạn

Theo bảng theo dõi do người kiểm thử cung cấp, cả **9/9 test case đăng nhập** đã được đánh dấu **PASS**. Điều này cho thấy các tình huống được chọn đáp ứng tiêu chí mong đợi trong phạm vi kiểm thử được ghi nhận; không đồng nghĩa toàn bộ hệ thống đã được kiểm thử hay không còn lỗi.

Báo cáo này chỉ tổng hợp **kiểm thử chức năng đăng nhập**. Các yêu cầu khác của Issue #6, nếu có như Việt hóa thông báo, sửa lỗi phát hiện và kiểm tra phân quyền ở API, cần được theo dõi riêng theo mô tả issue và kết quả thực hiện.

---

**Issue:** [#6 — KTPM](https://github.com/khanh071006/KTPM/issues/6)  
**Nhánh :** `feature/6-test-login`
