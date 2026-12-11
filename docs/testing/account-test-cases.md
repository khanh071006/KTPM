# BÁO CÁO KIỂM THỬ CHỨC NĂNG TÀI KHOẢN — BLUEMOON

## 1. Thông tin chung

| Mục | Thông tin |
|---|---|
| Dự án | BlueMoon — Apartment Management System |
| Công việc | Issue #19 — US14: Đăng ký tài khoản, thông tin cá nhân, đổi mật khẩu |
| Người kiểm thử | Tài |
| Sprint | Sprint 2 |
| Ngày cập nhật | 11/12/2026 |
| Pull Request | [#43](https://github.com/khanh071006/KTPM/pull/43) |
| Nhánh làm việc | `feature/19-account-tests` |
| Môi trường | Windows; Chrome; Frontend React (localhost:3000); Backend Spring Boot (localhost:9090); MySQL trên Docker |
| Gửi OTP | Gmail SMTP; thông tin xác thực được cấu hình qua biến môi trường |
| Phạm vi | Đăng ký, xác thực OTP, quên/đặt lại mật khẩu, đổi mật khẩu, xem và cập nhật thông tin cá nhân, đăng nhập bằng tài khoản mới |

Kết quả dưới đây được cập nhật theo nhận xét review ngày 11/12/2026. TC13 được điều chỉnh thành FAIL do ảnh minh chứng hiển thị "Verification Successful" với username không tồn tại. TC14 giữ kết quả PASS sau kiểm thử lại. TC09 là FAIL do thông báo OTP hết hạn (outdate) xuất hiện khi nhập sai OTP. TC16 được sửa lỗi hiển thị và kiểm thử lại ngày 11/12/2026, kết quả PASS. Các ảnh minh chứng đã được lưu, trừ TC19 và TC20.

## 2. Bảng kết quả kiểm thử

| Mã TC | Trường hợp kiểm thử | Các bước thực hiện | Kết quả mong đợi | Kết quả thực tế | Trạng thái | Minh chứng |
|---|---|---|---|---|---|---|
| TC01 | Đăng ký tài khoản hợp lệ | Mở Sign Up; nhập Username, Full name, Password, Age, Email, Gender, Phone hợp lệ; đồng ý điều khoản; nhấn Sign Up. | Chấp nhận thông tin và chuyển đến trang xác thực OTP. | Hệ thống chấp nhận thông tin đăng ký và chuyển đến bước xác thực OTP. | **PASS** | [TC01](account/TC01-register-success.png) |
| TC02 | Đăng ký bằng email đã tồn tại | Nhập username mới, email đã đăng ký và các thông tin còn lại hợp lệ; nhấn Sign Up. | Từ chối đăng ký trùng email. | Hệ thống từ chối đăng ký bằng email đã tồn tại. | **PASS** | [TC02](account/TC02-register-duplicate-email.png) |
| TC03 | Đăng ký bằng username đã tồn tại | Nhập username đã đăng ký, email khác và các thông tin hợp lệ; nhấn Sign Up. | Từ chối đăng ký trùng username. | Hệ thống từ chối đăng ký bằng username đã tồn tại. | **PASS** | [TC03](account/TC03-register-duplicate-username.png) |
| TC04 | Email sai định dạng | Nhập email thiếu ký tự @, các trường khác hợp lệ; nhấn Sign Up. | Từ chối email sai định dạng. | Hệ thống không chấp nhận email sai định dạng. | **PASS** | [TC04](account/TC04-register-invalid-email.png) |
| TC05 | Bỏ trống thông tin bắt buộc | Bỏ trống trường bắt buộc (Username); điền các trường còn lại; nhấn Sign Up. | Yêu cầu bổ sung thông tin, không tiếp tục đăng ký. | Hệ thống từ chối đăng ký khi thiếu thông tin bắt buộc. | **PASS** | [TC05](account/TC05-register-empty-fields.png) |
| TC06 | Đăng ký khi chưa đồng ý điều khoản | Nhập thông tin hợp lệ; không tích Terms and Conditions; nhấn Sign Up. | Không cho tiếp tục đăng ký khi chưa đồng ý điều khoản. | Hệ thống vẫn chuyển đến trang nhập OTP dù chưa tích đồng ý điều khoản. | **FAIL** | [TC06](account/TC06-register-no-agreement.png) |
| TC07 | Nhận OTP qua Gmail | Đăng ký tài khoản hợp lệ; kiểm tra hộp thư của email đăng ký. | Nhận được email chứa mã OTP từ hệ thống. | Người kiểm thử xác nhận nhận được OTP qua Gmail. | **PASS** | [TC07](account/TC07-receive-otp.png) |
| TC08 | Nhập đúng OTP | Nhập mã OTP chính xác còn hiệu lực; xác nhận. | Xác thực tài khoản thành công. | Hệ thống xác thực thành công khi nhập đúng OTP. | **PASS** | [TC08](account/TC08-verify-otp-success.png) |
| TC09 | Nhập sai OTP | Nhập mã OTP không khớp với mã nhận được khi OTP còn hiệu lực; xác nhận. | Từ chối mã OTP sai, không xác thực tài khoản và thông báo mã OTP không chính xác. | Hệ thống từ chối xác thực nhưng hiển thị thông báo OTP hết hạn (outdate) thay vì thông báo OTP sai, sau đó chuyển về trang đăng ký. | **FAIL** | [TC09](account/TC09-verify-otp-invalid.png) |
| TC10 | OTP hết hạn | Nhận OTP; chờ hết thời gian hiệu lực; nhập mã cũ và xác nhận. | Từ chối OTP hết hạn, không xác thực tài khoản. | Người kiểm thử xác nhận hệ thống từ chối OTP hết hạn. | **PASS** | [TC10](account/TC10-verify-otp-expired.png) |
| TC11 | Gửi lại OTP | Sử dụng chức năng gửi lại OTP; kiểm tra email. | Nhận được mã OTP gửi lại để tiếp tục xác thực. | Người kiểm thử xác nhận gửi lại OTP thành công. | **PASS** | [TC11](account/TC11-resend-otp.png) |
| TC12 | Quên mật khẩu với Username tồn tại | Chọn Forgot password?; nhập username đã đăng ký; nhấn Submit; kiểm tra email liên kết. | Tiếp nhận yêu cầu, gửi OTP đến email liên kết với tài khoản và chuyển sang bước xác thực. | Người kiểm thử xác nhận chức năng hoạt động đúng với username tồn tại. | **PASS** | [TC12](account/TC12-forgot-password-valid.png) |
| TC13 | Quên mật khẩu với Username không tồn tại | Chọn Forgot password?; nhập username chưa đăng ký; nhấn Submit; kiểm tra phản hồi và khả năng tiếp tục đặt lại mật khẩu. | Từ chối yêu cầu đặt lại mật khẩu đối với tài khoản không tồn tại, không hiển thị xác thực thành công. | Hệ thống hiển thị "Verification Successful" mặc dù username không tồn tại, theo ảnh minh chứng được reviewer đối chiếu. | **FAIL** | [TC13](account/TC13-forgot-password-invalid.png) |
| TC14 | Đặt lại mật khẩu thành công | Yêu cầu quên mật khẩu với username hợp lệ; xác thực OTP; nhập mật khẩu mới theo giao diện; thử đăng nhập bằng mật khẩu mới. | Đặt lại mật khẩu thành công và đăng nhập được bằng mật khẩu mới. | Lần thử trước có lỗi sau khi nhập OTP; sau khi kiểm tra lại, người kiểm thử xác nhận chức năng đặt lại mật khẩu hoạt động đúng. | **PASS** | [TC14](account/TC14-reset-password-success.png) |
| TC15 | Đổi mật khẩu với mật khẩu cũ đúng | Đăng nhập; mở User Profile; chọn Change password; nhập mật khẩu cũ đúng và mật khẩu mới hợp lệ; xác nhận. | Đổi mật khẩu thành công. | Người kiểm thử xác nhận đổi mật khẩu thành công với mật khẩu cũ đúng. | **PASS** | [TC15](account/TC15-change-password-success.png) |
| TC16 | Đổi mật khẩu với mật khẩu cũ sai | Mở Change password; nhập mật khẩu cũ không chính xác và mật khẩu mới hợp lệ; xác nhận; kiểm tra thông báo, thử đăng nhập bằng mật khẩu hiện tại và mật khẩu mới của lần đổi thất bại. | Từ chối yêu cầu, không đổi mật khẩu và hiển thị thông báo lỗi rõ ràng trên giao diện phù hợp. | Ban đầu xuất hiện trang lỗi đỏ. Sau khi sửa, hệ thống hiển thị “Mật khẩu cũ không chính xác!”, giữ hộp thoại hoạt động; mật khẩu hiện tại vẫn đăng nhập được, mật khẩu mới của lần đổi thất bại bị từ chối. | **PASS** | [TC16](account/TC16-change-password-invalid.png) |
| TC17 | Đăng nhập bằng mật khẩu mới | Sau khi đổi mật khẩu thành công, đăng xuất; thử đăng nhập bằng mật khẩu cũ rồi mật khẩu mới. | Mật khẩu cũ bị từ chối; mật khẩu mới đăng nhập thành công. | Người kiểm thử xác nhận ca kiểm thử đăng nhập bằng mật khẩu mới đạt yêu cầu. | **PASS** | [Mật khẩu cũ](account/TC17-old-password-rejected.png), [Mật khẩu mới](account/TC17-login-new-password.png) |
| TC18 | Xem thông tin cá nhân | Đăng nhập; chọn User Profile; đối chiếu thông tin với dữ liệu đăng ký. | Hiển thị đúng họ tên, email, số điện thoại và tuổi của tài khoản. | Trang User Profile hiển thị các thông tin cá nhân; người kiểm thử xác nhận kết quả đúng. | **PASS** | [TC18](account/TC18-view-profile.png) |
| TC19 | Cập nhật thông tin cá nhân hợp lệ | Mở User Profile; tìm chức năng chỉnh sửa; dự kiến thay đổi dữ liệu hợp lệ và lưu. | Cho phép lưu và hiển thị thông tin mới nếu chức năng cập nhật thuộc phạm vi yêu cầu. | Không tìm thấy chức năng chỉnh sửa thông tin cá nhân trên giao diện hiện tại; không thể thực hiện các bước cập nhật. | **BLOCKED** | Chưa có ảnh riêng; [giao diện tham chiếu TC18](account/TC18-view-profile.png) |
| TC20 | Cập nhật thông tin cá nhân không hợp lệ | Mở User Profile; tìm chức năng chỉnh sửa; dự kiến nhập dữ liệu sai và lưu. | Từ chối dữ liệu không hợp lệ nếu chức năng cập nhật thuộc phạm vi yêu cầu. | Không thể thực hiện vì chưa có chức năng chỉnh sửa thông tin cá nhân trên giao diện hiện tại. | **BLOCKED** | Chưa có ảnh riêng; [giao diện tham chiếu TC18](account/TC18-view-profile.png) |
| TC21 | Mật khẩu chứa chuỗi số liên tiếp | Mở Sign Up; nhập thông tin hợp lệ và mật khẩu thử nghiệm có chuỗi 12345; nhấn Sign Up. | Từ chối mật khẩu vi phạm quy tắc bảo mật hiện có. | Hệ thống từ chối chuỗi số liên tiếp không hợp lệ trong mật khẩu. | **PASS** | [TC21](account/TC21-register-weak-password.png) |
| TC22 | Đăng nhập bằng tài khoản vừa đăng ký | Hoàn tất đăng ký và xác thực OTP; mở Sign In; nhập thông tin tài khoản mới. | Đăng nhập thành công và chuyển đến User Homepage. | Người kiểm thử xác nhận đăng nhập thành công bằng tài khoản vừa tạo. | **PASS** | [TC22](account/TC22-login-new-account.png) |

## 3. Tổng hợp kết quả

| Trạng thái | Số lượng | Tỷ lệ trên tổng số ca |
|---|---:|---:|
| Tổng số test case | **22** | **100%** |
| PASS | **17** | 77,27% |
| FAIL | **3** | 13,64% |
| BLOCKED | **2** | 9,09% |
| NOT RUN | **0** | 0% |
| PASS trên số ca thực hiện được (PASS + FAIL) | **17/20** | **85%** |

- FAIL: TC06, TC09, TC13.
- BLOCKED: TC19, TC20.
- TC13: FAIL theo nhận xét reviewer; TC14: PASS sau kiểm tra lại; TC16: PASS sau sửa lỗi và kiểm thử hồi quy.

## 4. Các vấn đề phát hiện và đề xuất

| Mã vấn đề | Test case | Hiện tượng | Đề xuất |
|---|---|---|---|
| US14-B01 | TC06 | Không đồng ý điều khoản nhưng vẫn chuyển đến trang nhập OTP. | Kiểm tra điều kiện đồng ý điều khoản trước khi tiếp tục đăng ký; xác nhận yêu cầu với nhóm. |
| US14-B02 | TC16 | Nhập sai mật khẩu cũ khi đổi mật khẩu dẫn đến trang lỗi màu đỏ. | Đã sửa: chuẩn hóa dữ liệu lỗi trước khi hiển thị; kiểm thử lại đạt PASS (xem mục 4.1). |
| US14-B03 | TC19, TC20 | User Profile chỉ hiển thị thông tin cá nhân và nút Change password; không thấy chức năng chỉnh sửa. | Xác nhận phạm vi US14 với trưởng nhóm. Nếu yêu cầu cho phép cập nhật thông tin cá nhân, cần bổ sung chức năng trước khi kiểm thử lại. |
| US14-B04 | TC09 | Nhập sai OTP nhưng hệ thống hiển thị thông báo OTP hết hạn (outdate) và chuyển về trang đăng ký. | Phân biệt OTP sai với OTP hết hạn; hiển thị thông báo phù hợp với nguyên nhân từ chối. Cân nhắc cho phép nhập lại OTP với giới hạn số lần thử và thời gian hiệu lực phù hợp. Kiểm thử lại TC09 và TC10. |
| US14-B05 | TC13 | Username không tồn tại nhưng hệ thống hiển thị "Verification Successful". | Kiểm tra sự tồn tại của tài khoản và xử lý phản hồi phù hợp; không cho tiếp tục đặt lại mật khẩu của tài khoản không tồn tại. |
| US01-OBS01 | Quan sát khi kiểm thử US14 | Thông báo đăng nhập sai còn có nội dung tiếng Anh `You provided wrong information!` trên nhánh đang kiểm thử. | Theo dõi riêng ở Issue #6; kiểm tra lại sau khi đồng bộ các thay đổi Việt hóa và xử lý thông báo Backend nếu vẫn còn tiếng Anh. |

### Kết quả kiểm tra lại

- TC09: Cập nhật từ PASS sang FAIL theo kết quả người kiểm thử đính chính: thông báo hiển thị là OTP hết hạn (outdate), không phải OTP sai. Cần xác minh mã còn hiệu lực tại thời điểm nhập sai khi kiểm thử lại.
- TC13: Theo nhận xét reviewer ngày 11/12/2026, ảnh minh chứng hiển thị "Verification Successful" với username không tồn tại. Điều chỉnh kết quả từ PASS sang FAIL.
- TC14: Ban đầu nhập OTP đúng nhưng có thông báo lỗi, không đổi được mật khẩu. Người kiểm thử xác nhận PASS sau khi kiểm tra lại. Không khẳng định nguyên nhân lỗi cũ đã được sửa trong mã nguồn.

### 4.1. Sửa lỗi US14-B02 (TC16) và kiểm thử hồi quy — 11/12/2026

- **Hiện tượng ban đầu:** nhập sai mật khẩu cũ làm React hiển thị trang lỗi runtime `TypeError: error.map is not a function` tại `ChangePassModal`.
- **Nguyên nhân:** API trả HTTP 400 với trường `error` chứa mã `error_wrong_old_password`; component gọi `error.map()` khi dữ liệu lỗi không phải mảng. Backend kiểm tra mật khẩu cũ bằng `passwordEncoder.matches()` và trả lỗi trước bước lưu mật khẩu mới.
- **Giải pháp:** chuẩn hóa dữ liệu lỗi thành mảng, xử lý chuỗi và object, ánh xạ mã lỗi sang thông báo phù hợp, sử dụng `errorMessages.map()` để hiển thị. Không thay đổi logic lưu mật khẩu ở Backend.
- **File Frontend chỉnh sửa:**
  - `FrontEnd/src/views/user/profile/components/ChangePassModal.js`
  - `FrontEnd/src/views/admin/profile/components/ChangePassModal.js`

| Nội dung kiểm thử lại | Kết quả |
|---|---|
| Nhập sai mật khẩu cũ | PASS — hiển thị “Mật khẩu cũ không chính xác!” |
| Giao diện đổi mật khẩu | PASS — không còn trang lỗi đỏ, hộp thoại vẫn hoạt động |
| Đăng nhập bằng mật khẩu hiện tại sau lần đổi thất bại | PASS |
| Đăng nhập bằng mật khẩu mới của lần đổi thất bại | PASS — bị từ chối |
| Đổi mật khẩu với mật khẩu cũ đúng | PASS |
| Kiểm tra chức năng tương tự với tài khoản Admin | PASS theo xác nhận kiểm thử |

Kết quả kiểm thử hồi quy do người kiểm thử xác nhận. Minh chứng giao diện sau sửa: [TC16](account/TC16-change-password-invalid.png). Các kiểm tra hồi quy bổ sung không được tính thành test case mới trong bộ 22 ca. Trạng thái US14-B02: đã sửa và kiểm thử lại, chờ review.

## 5. Cấu hình email gửi OTP

Hệ thống sử dụng Gmail SMTP làm email gửi OTP. Email người dùng đăng ký là địa chỉ nhận OTP, không cần cấu hình App Password riêng cho người nhận.

Cấu hình sử dụng trong môi trường kiểm thử:

```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

- `MAIL_USERNAME`: địa chỉ Gmail gửi OTP của hệ thống.
- `MAIL_PASSWORD`: App Password của Gmail gửi OTP, không phải mật khẩu đăng nhập Gmail thông thường.
- Thiết lập biến môi trường trước khi khởi động Backend; không ghi giá trị thực vào tài liệu hoặc mã nguồn được commit.
- Kết quả TC07 và TC11 xác nhận khả năng nhận OTP và gửi lại OTP theo báo cáo của người kiểm thử.
- Cần rà soát riêng thay đổi cấu hình SMTP trước khi bàn giao; không đưa cấu hình MySQL/Frontend cá nhân hoặc thông tin xác thực lên GitHub.

## 6. Danh sách ảnh minh chứng

Đường dẫn ảnh tương đối từ file báo cáo là `account/`. Thư mục trên máy: `docs/testing/account/`.

| Mã TC | Tên ảnh dự kiến theo quy ước đã hướng dẫn |
|---|---|
| TC01 | `TC01-register-success.png` |
| TC02 | `TC02-register-duplicate-email.png` |
| TC03 | `TC03-register-duplicate-username.png` |
| TC04 | `TC04-register-invalid-email.png` |
| TC05 | `TC05-register-empty-fields.png` |
| TC06 | `TC06-register-no-agreement.png` |
| TC07 | `TC07-receive-otp.png` |
| TC08 | `TC08-verify-otp-success.png` |
| TC09 | `TC09-verify-otp-invalid.png` |
| TC10 | `TC10-verify-otp-expired.png` |
| TC11 | `TC11-resend-otp.png` |
| TC12 | `TC12-forgot-password-valid.png` |
| TC13 | `TC13-forgot-password-invalid.png` |
| TC14 | `TC14-reset-password-success.png` |
| TC15 | `TC15-change-password-success.png` |
| TC16 | `TC16-change-password-invalid.png` |
| TC17 | `TC17-old-password-rejected.png`; `TC17-login-new-password.png` |
| TC18 | `TC18-view-profile.png` |
| TC19 | Chưa có ảnh riêng (tham chiếu TC18) |
| TC20 | Chưa có ảnh riêng (tham chiếu TC18) |
| TC21 | `TC21-register-weak-password.png` |
| TC22 | `TC22-login-new-account.png` |

Người kiểm thử xác nhận đã lưu minh chứng cho 20 ca thực hiện được. TC17 có hai ảnh theo hướng dẫn; TC19 và TC20 dùng ảnh TC18 làm tham chiếu giao diện, không phải bằng chứng đã thực hiện cập nhật. Giữ nguyên tên và đường dẫn ảnh minh chứng. Theo xác nhận của người kiểm thử, đã che OTP trong TC11, mật khẩu trong TC17, email và số điện thoại trong TC15 và TC18. Ảnh TC16 được cập nhật sau sửa lỗi và che thông tin nhạy cảm. Ảnh cũ có thể còn trong lịch sử Git; cần thông báo trưởng nhóm và đổi mật khẩu đã lộ nếu còn sử dụng. Không đưa mật khẩu, mã OTP, token, App Password hoặc thông tin cá nhân không cần thiết lên GitHub.

## 7. Kết luận và bàn giao

Đã ghi nhận kết quả của 22 test case thuộc bộ kiểm thử US14: 17 PASS, 3 FAIL, 2 BLOCKED. Các chức năng đăng ký, xác thực OTP, quên/đặt lại mật khẩu, đổi mật khẩu với dữ liệu hợp lệ và xem thông tin cá nhân đạt yêu cầu trong các ca tương ứng theo xác nhận của người kiểm thử. Ba ca FAIL gồm TC06, TC09 và TC13. TC16 đã sửa lỗi Frontend và kiểm thử lại đạt PASS; mật khẩu không bị thay đổi khi yêu cầu thất bại theo kết quả kiểm thử hồi quy. Các lỗi TC06, TC09 và TC13 cần được nhóm xem xét; hai ca TC19 và TC20 cần xác nhận phạm vi và điều kiện thực hiện. Bộ kiểm thử không chứng minh toàn bộ hệ thống không còn lỗi.

Bàn giao báo cáo và ảnh trên nhánh `feature/19-account-tests`; đề nghị trưởng nhóm review kết quả, thống nhất hướng xử lý các vấn đề còn tồn tại và quyết định merge/đóng Issue.

---

**Issue:** [#19 — KTPM](https://github.com/khanh071006/KTPM/issues/19)
