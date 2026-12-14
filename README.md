# BlueMoon – Phần mềm quản lý thu phí chung cư

Bài tập lớn học phần Kỹ thuật phần mềm, Nhóm 7, lớp 171199, Đại học Bách khoa Hà Nội. Giảng viên: Trần Nhật Hóa.

Ứng dụng web giúp Ban quản lý chung cư BlueMoon quản lý các khoản thu (phí dịch vụ, phí quản lý, gửi xe, điện, nước, internet, đóng góp tự nguyện), sinh hóa đơn hàng loạt, ghi nhận nộp tiền, theo dõi công nợ và thống kê; đồng thời quản lý căn hộ, nhân khẩu, biến đổi nhân khẩu và phương tiện. Dự án phát triển từ project mẫu của môn học.

Bản phát hành: [v1.0](https://github.com/khanh071006/KTPM/releases/tag/v1.0), [v2.0](https://github.com/khanh071006/KTPM/releases/tag/v2.0) (bản mới nhất, trên nhánh `main`).

## Thành viên

| Họ tên | MSSV | GitHub | Vai trò |
|---|---|---|---|
| Đồng Gia Khánh | 202416950 | khanh071006 | Trưởng nhóm, Scrum Master |
| Hoàng Bình Phương | 202417010 | retrograderz25 | Backend chính |
| Đỗ Trí An | 202416838 | DOTRIAN | Frontend chính |
| Đỗ Lê Thanh Tùng | 202417070 | tungkmdvd | Backend phụ, phân tích |
| Nguyễn Văn Tài | 202417027 | staifne | Kiểm thử |

## Chức năng chính

- **Năm vai trò:** Quản trị hệ thống (quản lý tài khoản), Ban quản lý, Thu ngân, Quản lý nhà xe, Cư dân. Menu và quyền gọi API theo từng vai trò.
- **Khoản thu và hóa đơn:** tạo khoản thu bắt buộc, tự nguyện; cấu hình đơn giá theo quy định (phí dịch vụ 2.500 – 16.500 đ/m², phí quản lý từ 7.000 đ/m², xe máy 70.000 đ, ô tô 1.200.000 đ); sinh hóa đơn hàng loạt cho mọi căn hộ.
- **Thu phí:** ghi nhận nộp tiền, quầy thu ngân (thu nhiều hóa đơn, in phiếu thu, báo cáo thu trong ngày); cư dân báo đã chuyển khoản (kèm mã VietQR nếu cấu hình tài khoản), thu ngân xác nhận.
- **Đóng góp tự nguyện, thống kê:** đợt đóng góp, thống kê tình hình thu, danh sách hộ chưa nộp, nhắc nộp.
- **Hộ gia đình:** căn hộ, chủ hộ, nhân khẩu, tạm trú, tạm vắng, biến đổi nhân khẩu, tra cứu.
- **Phương tiện:** thẻ xe, khu và chỗ đỗ, phí gửi xe.
- **Tài khoản:** đăng ký bằng OTP qua email, quên mật khẩu, đổi mật khẩu; xác thực bằng JWT.
- **Phản ánh:** cư dân gửi phản ánh, Ban quản lý trả lời.

## Công nghệ

- Backend: Java 17, Spring Boot 3.4.3, Spring Security (JWT), Spring Data JPA, Maven (có sẵn `mvnw`).
- Frontend: React 18 (Create React App), Chakra UI. Node.js 18 trở lên.
- Cơ sở dữ liệu: MySQL 8 (chạy bằng Docker hoặc cài trực tiếp).

## Cấu trúc thư mục

```
Backend/    mã nguồn Spring Boot (API, cổng mặc định 9090)
FrontEnd/   mã nguồn React (cổng 3000)
mysql/      docker-compose.yml chạy MySQL
docs/       thiết kế CSDL, test case, báo cáo kiểm thử, Chương 5 và 9
```

## Cài đặt và chạy

### 1. Cơ sở dữ liệu

Cài Docker và Docker Compose, tạo thư mục `mysql/data`, rồi trong thư mục `mysql` chạy:

```
docker compose up -d
```

Tạo database:

```
docker exec -it mysql mysql -u root -p
CREATE DATABASE bluemoon_db;
```

Mật khẩu root đặt ở `MYSQL_ROOT_PASSWORD` trong `mysql/docker-compose.yml` và phải khớp với `spring.datasource.password` trong `Backend/src/main/resources/application.properties`. Nếu dùng MySQL cài sẵn trên máy thì sửa `spring.datasource.url`, `username`, `password` trong file này cho đúng.

Khi backend chạy lần đầu, Hibernate tự tạo các bảng (`ddl-auto=update`).

### 2. Biến môi trường của backend

Thông tin bí mật không ghi trong mã nguồn mà đọc từ biến môi trường:

| Biến | Bắt buộc | Ý nghĩa |
|---|---|---|
| `MAIL_USERNAME` | Có, để gửi OTP | Địa chỉ Gmail dùng gửi mã OTP |
| `MAIL_PASSWORD` | Có, để gửi OTP | App password của Gmail (không phải mật khẩu đăng nhập), tạo tại https://myaccount.google.com/apppasswords |
| `JWT_SECRET` | Nên đặt | Khóa ký JWT, chuỗi Base64 dài tối thiểu 32 byte. Để trống thì mỗi lần khởi động sinh khóa ngẫu nhiên, token cũ hết hiệu lực |
| `JWT_EXPIRATION_MS` | Không | Thời hạn token (mili giây), mặc định 3600000 (1 giờ) |
| `PAYMENT_BANK_ID`, `PAYMENT_ACCOUNT_NO`, `PAYMENT_ACCOUNT_NAME` | Không | Tài khoản nhận chuyển khoản để hiện mã VietQR cho cư dân. Để trống thì chỉ hiện nội dung chuyển khoản |
| `DEMO_STAFF_PASSWORD` | Không | Nếu đặt, lần chạy đầu tạo sẵn ba tài khoản nhân viên `quanly`, `thungan`, `nhaxe` với mật khẩu này để demo phân quyền |

Ví dụ trên PowerShell:

```powershell
$env:MAIL_USERNAME = "ten.ban@gmail.com"
$env:MAIL_PASSWORD = "app-password-cua-ban"
$env:JWT_SECRET = "<chuỗi Base64 dài tối thiểu 32 byte>"
```

Trên Linux, macOS dùng `export MAIL_USERNAME=...`.

Không commit các giá trị này lên GitHub.

### 3. Chạy backend

```
cd Backend
./mvnw clean install
./mvnw spring-boot:run
```

Trên Windows dùng `mvnw.cmd`. Backend chạy ở http://localhost:9090. Chạy riêng bộ test JUnit: `./mvnw test`.

Lần chạy đầu, backend tự tạo tài khoản quản trị `admin` (xem `Backend/src/main/java/com/example/demo/config/AdminUserInitializer.java`). Nên đổi mật khẩu tài khoản này sau khi đăng nhập.

### 4. Chạy frontend

```
cd FrontEnd
npm install
```

Đặt địa chỉ backend cho frontend qua biến `REACT_APP_API_BASE_URL` (một số màn hình đọc trực tiếp biến này), rồi chạy:

```powershell
$env:REACT_APP_API_BASE_URL = "http://localhost:9090"
npm start
```

Mở http://localhost:3000. Backend chỉ cho phép frontend gọi từ các địa chỉ khai báo trong `Backend/src/main/java/com/example/demo/security/HomeSecurity.java` (có `http://localhost:3000`); chạy frontend ở cổng khác thì cần thêm địa chỉ vào danh sách này.

## Quy trình làm việc

- Nhánh `develop` là nhánh phát triển, mọi thay đổi đi qua Pull Request; `main` chỉ nhận bản phát hành, gắn tag `v1.0`, `v2.0`.
- Tiêu đề commit, PR dùng tiền tố `feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`.
- Product Backlog, Sprint Backlog quản lý bằng Issues, Milestone và bảng GitHub Projects "BlueMoon Scrum".

## Ghi nhận

Dự án xây dựng trên project mẫu của học phần Kỹ thuật phần mềm, Đại học Bách khoa Hà Nội.
