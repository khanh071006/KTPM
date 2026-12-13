# BÁO CÁO KIỂM THỬ HỆ THỐNG BLUEMOON — ISSUE #5

## 1. Thông tin chung

| Mục | Nội dung |
|---|---|
| Người kiểm thử | Tài (staifne) |
| Ngày tổng hợp | 13/12/2026 |
| Môi trường | Windows, Chrome, React localhost:3000, Spring Boot localhost:9090, MySQL Docker |
| Nhánh | `feature/5-system-testing` |
| Phiên bản đích đợt kiểm thử lại | `f6b97f2` (đối chiếu HEAD local trước khi nộp) |
| Phạm vi | Đăng nhập, đăng ký, khoản thu, hóa đơn, thu phí, đóng góp, lịch sử, hộ chưa nộp, thống kê, nhân khẩu, phương tiện và thu hộ |
| Nguồn kết quả | Người kiểm thử xác nhận kết quả và đã lưu ảnh cho cả 36 đầu mục retest. |

PASS: đạt yêu cầu; FAIL: khác yêu cầu; BLOCKED: thiếu điều kiện thực hiện. Chưa đối chiếu: chưa có kết quả từng ca trong dữ liệu tổng hợp, không đồng nghĩa NOT RUN.

## 2. Kết quả đợt kiểm thử lại

**36 đầu mục (1 lượt chạy bộ JUnit và 35 ca chức năng); 35 PASS, 1 FAIL, 0 BLOCKED; tỷ lệ PASS 97,22%.** Đây không phải số test method JUnit hay tỷ lệ toàn hệ thống.

| Nhóm | PASS | FAIL |
|---|---:|---:|
| JUnit | 1 | 0 |
| Đăng nhập và OTP | 6 | 0 |
| Nhân khẩu | 5 | 0 |
| Thông báo và hóa đơn | 1 | 1 |
| Hồi quy nghiệp vụ | 6 | 0 |
| Phương tiện | 8 | 0 |
| Thu hộ | 8 | 0 |
| Tổng | 35 | 1 |

Tên ảnh dưới đây theo quy ước hướng dẫn; người kiểm thử cần đối chiếu file thực tế trước khi nộp. Không khẳng định đã kiểm tra từng ảnh hoặc số lượng test method JUnit. Hai ca WB-LG04/05 chỉ sử dụng ảnh Network trong lần retest.

| Mã | Nội dung | Thao tác / dữ liệu | Mong đợi | Thực tế | Trạng thái | Minh chứng |
|---|---|---|---|---|---|---|
| UT01 | Chạy toàn bộ JUnit | mvnw.cmd test | Không có failure/error; kiểm tra số skipped | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [UT01-retest.png](retest/unit-tests/UT01-retest.png) |
| WB-LG04 | Sai mật khẩu | Đăng nhập tài khoản thử nghiệm với mật khẩu sai; Network | Từ chối xác thực, không HTTP 500 | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [WB-LG04-retest-network.png](retest/login/WB-LG04-retest-network.png) |
| WB-LG05 | Username không tồn tại | Đăng nhập username chưa tồn tại; Network | Từ chối xác thực, không HTTP 500 | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [WB-LG05-retest-network.png](retest/login/WB-LG05-retest-network.png) |
| LG-RT01 | Đăng nhập và phân quyền | Đăng nhập Admin và User đã kích hoạt | Vào đúng giao diện theo vai trò | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [LG-RT01-admin.png](retest/login/LG-RT01-admin.png), [LG-RT01-user.png](retest/login/LG-RT01-user.png) |
| TC23 | Sử dụng lại OTP | Dùng OTP hợp lệ lần đầu rồi dùng lại cùng mã | Lần đầu thành công; lần sau từ chối; mật khẩu không đổi lần hai | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TC23-retest-first.png](retest/account/TC23-retest-first.png), [TC23-retest-reuse.png](retest/account/TC23-retest-reuse.png) |
| TC24 | OTP khác tài khoản | Dùng OTP của tài khoản test A cho B; kiểm chứng A và B | Từ chối với B; mật khẩu B giữ nguyên | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TC24-retest.png](retest/account/TC24-retest.png), [TC24-retest-verify.png](retest/account/TC24-retest-verify.png) |
| TC25 | Mật khẩu yếu | Đặt lại mật khẩu thành 1 với OTP hợp lệ | Từ chối mật khẩu yếu; mật khẩu hiện tại không đổi | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TC25-retest.png](retest/account/TC25-retest.png) |
| NK05 | Chuyển chủ hộ | Chuyển chủ hộ A0004 sang A0005 khi còn thành viên | Từ chối; chủ hộ vẫn ở A0004 | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [NK05-retest.png](retest/residents/NK05-retest.png), [NK05-retest-after.png](retest/residents/NK05-retest-after.png) |
| NK06 | Xóa chủ hộ khi còn thành viên | Xóa chủ hộ A0004; tải lại danh sách | Từ chối; chủ hộ vẫn tồn tại | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [NK06-retest.png](retest/residents/NK06-retest.png), [NK06-retest-after.png](retest/residents/NK06-retest-after.png) |
| NK07 | Xóa cư dân có thông báo | Gửi thông báo cho cư dân test rồi xóa; kiểm tra lại | Xóa thành công, không lỗi khóa ngoại | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [NK07-retest-before.png](retest/residents/NK07-retest-before.png), [NK07-retest.png](retest/residents/NK07-retest.png) |
| NK08 | Ngày sinh trước 1900 | Thêm cư dân có ngày sinh 31/12/1899 | Từ chối dữ liệu | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [NK08-retest.png](retest/residents/NK08-retest.png) |
| NK09 | Trẻ em không CCCD | Thêm cư dân sinh 01/01/2018, CCCD trống | Cho phép lưu dữ liệu hợp lệ | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [NK09-retest-before.png](retest/residents/NK09-retest-before.png), [NK09-retest.png](retest/residents/NK09-retest.png) |
| HCN08 | Thông báo nhắc nộp | Admin gửi nhắc nộp; đăng nhập cư dân đúng căn hộ và mở thông báo | Cư dân nhận và xem được thông báo | Cư dân vẫn không thấy thông báo; lỗi tái hiện. Xem #78; chưa kết luận nguyên nhân gốc. | FAIL | [HCN08-retest-admin.png](retest/unpaid-households/HCN08-retest-admin.png), [HCN08-retest-user.png](retest/unpaid-households/HCN08-retest-user.png), [HCN08-retest-network.png](retest/unpaid-households/HCN08-retest-network.png) |
| HD-RT01 | Hiển thị hóa đơn | Mở danh sách hóa đơn và tìm tên không tồn tại | Tải được danh sách, xử lý kết quả tìm kiếm rỗng | Người kiểm thử xác nhận PASS; chưa xác minh lại trường hợp API trả [] trên database không có hóa đơn. | PASS | [HD-RT01.png](retest/bills/HD-RT01.png), [HD-RT01-empty-search.png](retest/bills/HD-RT01-empty-search.png) |
| F-RT01 | Tạo khoản thu | Tạo QA5-RT-Phí vệ sinh, cố định 100.000, ngày 15 | Tạo thành công | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [F-RT01.png](retest/fees/F-RT01.png) |
| F-RT02 | Giới hạn đơn giá | Nhập đơn giá cố định 100.000.001 | Từ chối vượt trần | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [F-RT02.png](retest/fees/F-RT02.png) |
| F-RT03 | Sửa khoản thu hệ thống | Sửa trường được phép của khoản thu hộ | Lưu được mà không buộc nhập đơn giá không áp dụng | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [F-RT03.png](retest/fees/F-RT03.png) |
| P-RT01 | Thu phí | Tạo hóa đơn QA5-RT và thanh toán 100.000 cho căn test | Thanh toán thành công, trạng thái đã nộp | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [P-RT01.png](retest/payments/P-RT01.png) |
| P-RT02 | Không thanh toán trùng | Thử thu lại cùng hóa đơn | Không ghi nhận lần hai | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [P-RT02.png](retest/payments/P-RT02.png) |
| TK-RT01 | Thống kê | GET overview kỳ 2026-12; đối chiếu khoản QA5-RT | Số liệu khớp giao dịch | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TK-RT01.png](retest/statistics/TK-RT01.png) |
| GX01 | Thêm phương tiện | Thêm 2 xe máy và 1 ô tô cho căn có người ở | Lưu đủ 3 xe | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX01.png](retest/vehicles/GX01.png) |
| GX02 | Trùng biển số | Thêm lại biển số đã có | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX02.png](retest/vehicles/GX02.png) |
| GX03 | Trùng biển số khác định dạng | Thêm biển số tương đương sau bỏ dấu phân cách | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX03.png](retest/vehicles/GX03.png) |
| GX04 | Biển số không hợp lệ | Nhập @@@ | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX04.png](retest/vehicles/GX04.png) |
| GX05 | Căn hộ trống | Thêm xe cho căn đang trống | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX05.png](retest/vehicles/GX05.png) |
| GX06 | Tạo hóa đơn | Tạo phí gửi xe kỳ 2026-12 | Một hóa đơn/căn/kỳ, số tiền = 2 x đơn giá xe máy + đơn giá ô tô | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX06-before.png](retest/vehicles/GX06-before.png), [GX06.png](retest/vehicles/GX06.png), [GX06-bill.png](retest/vehicles/GX06-bill.png) |
| GX07 | Tạo trùng hóa đơn | Tạo lại phí gửi xe cùng kỳ | Không tạo trùng | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX07.png](retest/vehicles/GX07.png) |
| GX08 | Xóa xe | Xóa 1 xe thử nghiệm; kiểm tra hóa đơn đã lập | Xe bị xóa, hóa đơn cũ giữ nguyên | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [GX08.png](retest/vehicles/GX08.png), [GX08-bill.png](retest/vehicles/GX08-bill.png) |
| TH01 | Nhập tiền hợp lệ | Nhập điện 350.000, nước 150.000, Internet 200.000 | Tạo 3 hóa đơn tổng 700.000 | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH01-before.png](retest/utilities/TH01-before.png), [TH01.png](retest/utilities/TH01.png) |
| TH02 | Số tiền 0 | Nhập 0 | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH02.png](retest/utilities/TH02.png) |
| TH03 | Số tiền âm | Nhập -50.000 | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH03.png](retest/utilities/TH03.png) |
| TH04 | Số tiền thập phân | Nhập 350000.5 | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH04.png](retest/utilities/TH04.png) |
| TH05 | Vượt giới hạn | Nhập 100.000.001 | Từ chối | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH05.png](retest/utilities/TH05.png) |
| TH06 | Lưu trùng | Lưu lại cùng dữ liệu và kỳ | Không tạo trùng hóa đơn | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH06.png](retest/utilities/TH06.png) |
| TH07 | Sửa hóa đơn chưa nộp | Sửa tiền điện 350.000 thành 400.000 | Cập nhật hóa đơn hiện có | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH07.png](retest/utilities/TH07.png) |
| TH08 | Khóa hóa đơn đã nộp | Thu phí tiền điện rồi thử sửa số tiền | Không cho sửa hóa đơn đã thanh toán | Người kiểm thử xác nhận đạt yêu cầu. | PASS | [TH08.png](retest/utilities/TH08.png) |

## 3. Đợt kiểm thử ban đầu và đối chiếu hồi quy

Kết quả ban đầu phải giữ riêng với đợt retest. Bảng dưới ghi những kết quả có xác nhận trong trao đổi; các nhóm còn thiếu kết quả chi tiết không được tự gán PASS. Ảnh gốc giữ tại các thư mục tương ứng. Không đưa DG13-before vào báo cáo vì ảnh này không được chụp. Không bổ sung UT05.

| Nhóm / mã | Kết quả đã xác nhận | Minh chứng / ghi chú |
|---|---|---|
| UT01–UT04 | 4/4 lượt chạy PASS | `unit-tests/` |
| WB-LG01–03 | PASS (kiểm tra trường trống, LG03 đã xác nhận) | `login/` |
| WB-LG04–05 | FAIL: trả HTTP 500 khi thông tin đăng nhập sai | `login/` |
| WB-LG06–10 | Giao diện/nhánh xử lý theo ảnh đã gửi; LG09–10 dùng mock phía FE | `login/`; không suy rộng sang xác thực backend |
| WB-LG11 | Nhánh từ chối role không hỗ trợ đã chạy; có toast thành công trước lỗi | `login/`; mock, chưa retest riêng |
| WB-LG12–15 | Đã thực hiện; LG12 xác nhận đăng nhập, LG13–15 có ảnh xử lý lỗi/JSON | `login/`; LG13–15 dùng mock phản hồi |
| BB-F01–20 | Đã thực hiện; chưa có danh sách trạng thái từng ca trong dữ liệu tổng hợp | `fees/` |
| HD01–07 | Đã thực hiện; chưa có danh sách trạng thái từng ca | `fees/` |
| BB-P01–15 | 15/15 PASS | `payments/` |
| WB-F / WB-P | UT01–UT04 PASS; cần đối chiếu kết quả từng method nếu báo cáo phủ đường đi | `unit-tests/` |
| DG01–14 | Đã thực hiện; chưa chốt trạng thái từng ca trong dữ liệu tổng hợp | `contributions/` |
| LS01–08 | Đã thực hiện; chưa chốt trạng thái từng ca | `payment-history/` |
| HCN01–11 | HCN08 FAIL, HCN10 BLOCKED; các ca còn lại chưa đối chiếu trạng thái riêng | `unpaid-households/` |
| TK01–12 | 12/12 PASS theo tổng hợp trước đó | `statistics/` |
| NK01–15 | NK05, NK06, NK08, NK09 FAIL; NK07 và NK10–15 PASS; NK01–04 cần đối chiếu | `residents/` |
| RG01–07 | Dùng minh chứng lịch sử của Issue #19; không khẳng định đã retest đăng ký trên commit mới | [Báo cáo tài khoản](../account-test-cases.md) |

| Mã | Trước cập nhật | Sau cập nhật | PR / Issue |
|---|---|---|---|
| WB-LG04/05 | FAIL | PASS | #70 |
| TC23 | BLOCKED ở lần đầu (HTTP 500; yêu cầu kiểm thử khi đó thiếu trường email) | PASS | #70 |
| TC24 | PASS | PASS | #70 |
| TC25 | FAIL | PASS | #70 |
| NK05/06/08/09 | FAIL | PASS | #62 |
| HCN08 | FAIL | FAIL | [#78](https://github.com/khanh071006/KTPM/issues/78) |

## 4. Lỗi còn tồn tại

**HCN08 — [Issue #78](https://github.com/khanh071006/KTPM/issues/78).** Admin gửi nhắc nộp, cư dân không thấy thông báo. Tái hiện sau cập nhật. Phụ trách đề xuất: Tùng (Issue #14). Chưa kết luận nguyên nhân gốc; cần đối chiếu API gửi, lưu và lấy thông báo. Không tạo trùng Issue cho lỗi đã retest PASS.

## 5. Giới hạn và kết luận

- Chưa retest riêng WB-LG11 với mock và trường hợp API danh sách hóa đơn thực sự trả `[]` trên database rỗng; HD-RT01 không chứng minh trường hợp đó đã được sửa.
- Kiểm thử thu hộ chỉ bao gồm nhập trực tiếp, chưa xác nhận import Excel; không kiểm thử tải/đồng thời trong đợt này.
- Chưa có số test method JUnit từ báo cáo Surefire trong dữ liệu tổng hợp; 1 PASS ở đây là một lượt chạy.
- Kết quả đăng ký lịch sử không thay thế kiểm thử hồi quy mới. Xem báo cáo tài khoản riêng.
- Các trạng thái chi tiết còn thiếu trong mục 3 cần đối chiếu ảnh gốc/bảng theo dõi trước khi coi báo cáo toàn hệ thống là hoàn chỉnh.
- Kết luận đợt retest: 35/36 đầu mục đạt yêu cầu; HCN08 cần xử lý tiếp. Đề nghị review minh chứng và báo cáo.
