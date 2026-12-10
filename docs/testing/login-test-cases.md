# BÁO CÁO KIỂM THỬ CHỨC NĂNG ĐĂNG NHẬP — BLUEMOON

## 1. Thông tin chung

| Mục | Thông tin |
|---|---|
| Dự án | BlueMoon — Apartment Management System |
| Công việc | Issue #6 — Kiểm thử chức năng đăng nhập |
| Người kiểm thử | Tài |
| Ngày kiểm thử ban đầu | 09/12/2026 |
| Ngày cập nhật | 10/12/2026 |
| Môi trường ban đầu | Windows; Chrome; React (localhost:3000); Spring Boot (localhost:9090); MySQL trên Docker (cổng máy 3307) |
| Tài khoản kiểm thử | `admin` (không lưu mật khẩu trong báo cáo) |
| Nhánh | `feature/6-test-login` |
| Pull Request | [#35](https://github.com/khanh071006/KTPM/pull/35) |

## 2. Bảng kết quả kiểm thử

TC01–TC09 giữ kết quả PASS đã được người kiểm thử xác nhận ngày 09/12. Ngày 10/12, người kiểm thử đã chụp lại ảnh theo yêu cầu Việt hóa và bổ sung hai ảnh TC07. Cần đối chiếu nội dung ảnh mới với kết quả mong đợi trước khi xác nhận kết quả kiểm thử lại. TC10 đã được thực hiện ngày 10/12 trên tài khoản admin; kết quả truy vấn phù hợp định dạng BCrypt.

| Mã TC | Trường hợp kiểm thử | Các bước thực hiện | Kết quả mong đợi sau cập nhật | Kết quả thực tế đã ghi nhận | Trạng thái | Minh chứng |
|---|---|---|---|---|---|---|
| TC01 | Đăng nhập đúng tài khoản admin | Nhập tài khoản admin và mật khẩu hợp lệ; chọn **Sign In**. | Hiển thị "Đăng nhập thành công!", "Đang chuyển trang..." và chuyển đến Admin Dashboard. | Đăng nhập thành công và hiển thị Admin Dashboard. | **PASS** | [TC01](evidence/TC01-login-success.png) |
| TC02 | Đăng nhập sai mật khẩu | Nhập `admin` và mật khẩu không đúng; chọn **Sign In**. | Từ chối đăng nhập; hiển thị "Tên đăng nhập hoặc mật khẩu không đúng!". | Hệ thống từ chối đăng nhập sai mật khẩu. | **PASS** | [TC02](evidence/TC02-login-wrong-password.png) |
| TC03 | Tên đăng nhập không tồn tại | Nhập tên đăng nhập không tồn tại và một mật khẩu; chọn **Sign In**. | Từ chối đăng nhập; hiển thị thông báo lỗi bằng tiếng Việt phù hợp. | Hệ thống không cho đăng nhập bằng tài khoản không tồn tại. | **PASS** | [TC03](evidence/TC03-invalid-username.png) |
| TC04 | Bỏ trống Username | Để trống **Username**, điền **Password**, chọn **Sign In**. | Hiển thị "Tên đăng nhập và mật khẩu không được để trống."; không đăng nhập. | Hệ thống xử lý đúng trường Username bỏ trống. | **PASS** | [TC04](evidence/TC04-empty-username.png) |
| TC05 | Bỏ trống Password | Điền **Username**, để trống **Password**, chọn **Sign In**. | Hiển thị "Tên đăng nhập và mật khẩu không được để trống."; không đăng nhập. | Hệ thống xử lý đúng trường Password bỏ trống. | **PASS** | [TC05](evidence/TC05-empty-password.png) |
| TC06 | Bỏ trống cả hai trường | Để trống **Username** và **Password**, chọn **Sign In**. | Hiển thị "Tên đăng nhập và mật khẩu không được để trống."; không đăng nhập. | Hệ thống không cho đăng nhập khi cả hai trường trống. | **PASS** | [TC06](evidence/TC06-empty-fields.png) |
| TC07 | Hiện/ẩn mật khẩu | Nhập mật khẩu thử nghiệm; quan sát trạng thái ẩn; nhấn biểu tượng con mắt để hiện mật khẩu; nhấn lại để ẩn. | Mật khẩu chuyển đúng giữa hai trạng thái mà không thay đổi giá trị. | Chức năng hiện/ẩn mật khẩu hoạt động đúng; đã bổ sung ảnh hai trạng thái. | **PASS** | [Mật khẩu ẩn](evidence/TC07-password-hidden.png), [Mật khẩu hiện](evidence/TC07-password-visible.png) |
| TC08 | Đăng xuất | Đăng nhập thành công; chọn **Log Out**. | Hiển thị "Đăng xuất thành công!", "Đang chuyển trang..."; kết thúc phiên và quay lại trang đăng nhập. | Thao tác đăng xuất hoạt động đúng. | **PASS** | [TC08](evidence/TC08-logout.png) |
| TC09 | Mở trang quản trị sau đăng xuất | Đăng nhập và sao chép URL quản trị; đăng xuất; truy cập lại URL đó. | Không cho truy cập dữ liệu quản trị; chuyển về trang đăng nhập. Nếu AuthGuard hiển thị cảnh báo, nội dung là "Phiên đăng nhập đã hết hạn!", "Vui lòng đăng nhập lại!". | Không truy cập được trang/dữ liệu quản trị theo tiêu chí kiểm thử sau đăng xuất. | **PASS** | [TC09](evidence/TC09-access-after-logout.png) |
| TC10 | Kiểm tra bảo mật mật khẩu trong CSDL | Truy cập MySQL; chọn `bluemoon_db`; truy vấn tiền tố và độ dài cột `password` của tài khoản `admin` trong bảng `users`. | Mật khẩu được băm bằng cơ chế phù hợp, không lưu dưới dạng văn bản gốc. | Truy vấn trả về 1 bản ghi: tiền tố `$2a$10$`, độ dài 60 ký tự, phù hợp định dạng BCrypt (cost 10). | **PASS** | [TC10](evidence/TC10-password-hashed.png) |

### Minh chứng truy vấn TC10

```sql
USE bluemoon_db;
SELECT name, LEFT(password, 7) AS hash_prefix,
       CHAR_LENGTH(password) AS hash_length
FROM users
WHERE name = 'admin';
```

| name | hash_prefix | hash_length |
|---|---|---:|
| admin | `$2a$10$` | 60 |

Truy vấn trả về 1 bản ghi và không hiển thị toàn bộ chuỗi băm.

## 3. Tổng hợp kết quả

| Trạng thái | Số lượng |
|---|---:|
| Tổng số test case | **10** |
| PASS | **10** |
| FAIL | **0** |
| BLOCKED | **0** |
| NOT RUN | **0** |
| Tỷ lệ PASS trên tổng số ca | **100%** |
| Tỷ lệ PASS trên số ca đã ghi nhận kết quả | **100%** |

## 4. Danh sách ảnh minh chứng

Ảnh được lưu trong `docs/testing/evidence/`:

1. `TC01-login-success.png`
2. `TC02-login-wrong-password.png`
3. `TC03-invalid-username.png`
4. `TC04-empty-username.png`
5. `TC05-empty-password.png`
6. `TC06-empty-fields.png`
7. `TC07-password-hidden.png`
8. `TC07-password-visible.png`
9. `TC08-logout.png`
10. `TC09-access-after-logout.png`
11. `TC10-password-hashed.png`

Không để lộ mật khẩu thật, token hoặc toàn bộ giá trị hash trong ảnh minh chứng. Các liên kết ảnh phải khớp chính xác tên file thực tế, kể cả chữ hoa và chữ thường.

## 5. Cập nhật theo nhận xét Sprint 1 (10/12/2026)

- Việt hóa thông báo đăng nhập trong `FrontEnd/src/views/auth/signIn/index.jsx`.
- Việt hóa thông báo hết hạn phiên trong `FrontEnd/src/authguard/AuthGuard.js`.
- Việt hóa thông báo đăng xuất trong `FrontEnd/src/components/navbar/NavbarLinksAdmin.js`.
- Giữ nguyên nút, nhãn và menu thuộc Issue #3.
- Chụp lại ảnh các ca có thông báo; sửa đường dẫn TC02 và bổ sung hai ảnh TC07.
- Hoàn thành TC10 kiểm tra định dạng mật khẩu lưu trong CSDL; bổ sung ảnh minh chứng.

## 6. Kết luận và giới hạn

Bộ 9 test case ban đầu đã được người kiểm thử xác nhận PASS. Báo cáo đã cập nhật tiêu chí thông báo tiếng Việt và danh sách ảnh theo phản hồi Sprint 1. TC10 đạt tiêu chí kiểm tra định dạng lưu trữ đối với tài khoản admin. Tổng cộng 10/10 ca được ghi nhận PASS (TC01–TC09 theo kết quả ban đầu, TC10 theo truy vấn ngày 10/12). Cần đối chiếu ảnh kiểm thử lại trước khi xác nhận hoàn tất Issue #6. TC10 chưa xác minh trực tiếp mã nguồn Backend hoặc các tài khoản khác. Kết quả chỉ áp dụng cho phạm vi kiểm thử được ghi nhận, không khẳng định toàn bộ hệ thống không có lỗi.

Bàn giao các thay đổi bằng commit có tiền tố phù hợp, push lên nhánh `feature/6-test-login` để cập nhật PR #35. Việc merge và đóng Issue do trưởng nhóm thực hiện.

---

**Issue:** [#6 — KTPM](https://github.com/khanh071006/KTPM/issues/6)
