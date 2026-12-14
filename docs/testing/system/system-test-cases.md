# BÁO CÁO KIỂM THỬ HỆ THỐNG BLUEMOON — ISSUE #5

## 1. Thông tin chung

| Mục | Nội dung |
|---|---|
| Người kiểm thử | Tài (staifne) |
| Ngày tổng hợp | 13/12/2026; cập nhật 14/12/2026 |
| Môi trường | Windows, Chrome, React localhost:3000, Spring Boot localhost:9090, MySQL Docker |
| Nhánh báo cáo | `feature/5-system-testing` |
| Phiên bản đích đợt retest 13/12 | `f6b97f2` (SHA thực thi lịch sử chưa xác minh riêng) |
| Phiên bản kiểm thử bổ sung 14/12 | `a43c2ecd5d0e34d77ebf2536d877afd0a4f4bdf1` (HEAD trùng origin/develop; [ảnh SHA](retest/Test-version.png)) |
| Phiên bản kiểm thử PR #84 | Nhánh `fix/bill-search`; bản sửa PR #84 (HEAD do PR công bố: `68c31203dc239494cb326b1f987a5327427e3901`); đối chiếu ảnh SHA của người kiểm thử |
| Phạm vi | Đăng nhập, đăng ký, khoản thu, hóa đơn, thu phí, đóng góp, lịch sử, hộ chưa nộp, thống kê, nhân khẩu, phương tiện và thu hộ |

PASS: đạt yêu cầu; FAIL: khác yêu cầu; BLOCKED: thiếu điều kiện thực hiện. CXN: chưa đối chiếu đủ kết quả hoặc đường đi; không đồng nghĩa NOT RUN.

## 2. Kết quả đợt kiểm thử lại và cập nhật 14/12

- Đợt 13/12: báo cáo ban đầu ghi 34/35 ca chức năng PASS, 1 FAIL (HCN08). Sau khi xác định HD-RT01 cũng lỗi trên bản cũ, hiệu chỉnh hồi tố thành 33/35 PASS, 2 FAIL; tính thêm một lượt JUnit PASS là 34/36 đầu mục (94,44%).
- Ngày 14/12 trên develop `a43c2ec`: HCN08 PASS sau PR #81, HD-RT01 FAIL (từ khóa không tồn tại vẫn hiện danh sách); 34/35 ca chức năng đạt theo kết quả gần nhất tại thời điểm đó. Sau đó kiểm thử riêng nhánh `fix/bill-search` của PR #84: HD-RT01 PASS và 7 ca bổ sung PASS theo xác nhận của người kiểm thử. Tổng hợp kết quả gần nhất của phạm vi 35 ca cũ: 35/35 PASS (100%), 0 FAIL, 0 BLOCKED; tính thêm một lượt JUnit PASS là 36/36 đầu mục. Đây là tổng hợp qua nhiều phiên bản, không phải toàn bộ được chạy lại trên một SHA. Bảy ca bổ sung được thống kê riêng.
- JUnit 14/12: **289/289 PASS**, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS lúc 11:10:35. FeeServiceTest 19/19, PaymentServiceTest 13/13 nằm trong tổng 289, không cộng dồn.

| Nhóm | PASS | FAIL |
|---|---:|---:|
| JUnit (lượt chạy) | 1 | 0 |
| Đăng nhập và OTP | 6 | 0 |
| Nhân khẩu | 5 | 0 |
| Thông báo và hóa đơn | 2 | 0 |
| Hồi quy nghiệp vụ | 6 | 0 |
| Phương tiện | 8 | 0 |
| Thu hộ | 8 | 0 |
| **Tổng** | **36** | **0** |

### Chi tiết từng đầu mục

Các kết quả 13/12 giữ theo xác nhận của người kiểm thử; các ca chạy bổ sung 14/12 được ghi rõ trong cột thực tế. Minh chứng theo đường dẫn tương đối dưới đây.

| Mã | Kịch bản / dữ liệu | Mong đợi | Thực tế | Trạng thái | Minh chứng |
|---|---|---|---|---|---|
| UT01 | mvnw.cmd test | Không failure/error/skipped | 14/12: 289 test, 0 failure/error/skipped, BUILD SUCCESS | PASS | [Kết quả mới](retest/unit-tests/UT01-retest-new.png) · [method Surefire](retest/unit-tests/JUnit-methods.txt) · [Kết quả cũ](retest/unit-tests/UT01-retest.png) |
| WB-LG04 | Sai mật khẩu; kiểm tra Network | Từ chối xác thực, không HTTP 500 | 13/12: Từ chối, không HTTP 500 | PASS | [WB-LG04-retest-network.png](retest/login/WB-LG04-retest-network.png) |
| WB-LG05 | Username không tồn tại; kiểm tra Network | Từ chối xác thực, không HTTP 500 | 13/12: Từ chối, không HTTP 500 | PASS | [WB-LG05-retest-network.png](retest/login/WB-LG05-retest-network.png) |
| LG-RT01 | Đăng nhập Admin và User đã kích hoạt | Giao diện đúng vai trò | 14/12: giao diện Admin và cư dân đúng vai trò. | PASS | [LG-RT01-admin.png](retest/login/LG-RT01-admin.png) · [LG-RT01-user.png](retest/login/LG-RT01-user.png) |
| TC23 | Dùng OTP hợp lệ lần đầu rồi dùng lại cùng mã | Lần đầu thành công, lần sau bị từ chối; mật khẩu không đổi lần hai | 13/12: Lần đầu thành công; lần sau bị từ chối | PASS | [TC23-retest-first.png](retest/account/TC23-retest-first.png) · [TC23-retest-reuse.png](retest/account/TC23-retest-reuse.png) |
| TC24 | Dùng OTP của tài khoản A cho B; kiểm chứng A và B | Từ chối với B, mật khẩu B giữ nguyên | 13/12: Từ chối; mật khẩu B giữ nguyên | PASS | [TC24-retest.png](retest/account/TC24-retest.png) · [TC24-retest-verify.png](retest/account/TC24-retest-verify.png) |
| TC25 | Đặt lại mật khẩu yếu bằng OTP hợp lệ | Từ chối; mật khẩu hiện tại không đổi | 13/12: Từ chối mật khẩu yếu | PASS | [TC25-retest.png](retest/account/TC25-retest.png) |
| NK05 | Chuyển chủ hộ A0004 sang A0005 khi còn thành viên | Từ chối; chủ hộ vẫn ở A0004 | 13/12: Từ chối chuyển chủ hộ | PASS | [NK05-retest.png](retest/residents/NK05-retest.png) · [NK05-retest-after.png](retest/residents/NK05-retest-after.png) |
| NK06 | Xóa chủ hộ A0004; tải lại danh sách | Từ chối, chủ hộ còn tồn tại | 13/12: Từ chối; chủ hộ vẫn tồn tại | PASS | [NK06-retest.png](retest/residents/NK06-retest.png) · [NK06-retest-after.png](retest/residents/NK06-retest-after.png) |
| NK07 | Gửi thông báo cho cư dân test rồi xóa | Xóa thành công, không lỗi khóa ngoại | 13/12: Xóa thành công, không lỗi khóa ngoại | PASS | [NK07-retest-before.png](retest/residents/NK07-retest-before.png) · [NK07-retest.png](retest/residents/NK07-retest.png) |
| NK08 | Ngày sinh 31/12/1899 | Từ chối dữ liệu | 13/12: Từ chối dữ liệu | PASS | [NK08-retest.png](retest/residents/NK08-retest.png) |
| NK09 | Trẻ sinh 01/01/2018, CCCD trống | Lưu dữ liệu hợp lệ | 13/12: Cho phép lưu | PASS | [NK09-retest-before.png](retest/residents/NK09-retest-before.png) · [NK09-retest.png](retest/residents/NK09-retest.png) |
| HCN08 | Admin gửi nhắc nộp phí; cư dân đúng căn hộ mở thông báo | Nhận và xem được thông báo mới | 14/12: cư dân A0001 nhận nhắc phí QA5-Phí vệ sinh, 100.000 đ, lúc 11:19. | PASS | [HCN08-retest-admin-fixed.png](retest/unpaid-households/HCN08-retest-admin-fixed.png) · [HCN08-retest-user.png](retest/unpaid-households/HCN08-retest-user.png) |
| HD-RT01 | Mở danh sách hóa đơn; tìm ZZZTEST99999 | Tải danh sách, tìm kiếm không khớp trả kết quả rỗng | Bản cũ: vẫn hiện danh sách (FAIL). PR #84: danh sách rỗng theo xác nhận kiểm thử (PASS). | PASS | [Trước sửa](retest/bills/HD-RT01-empty-search.png) · [Sau sửa](retest/bills/HD-RT01-retest-fixed.png) |
| F-RT01 | Tạo QA5-RT-Phí vệ sinh; cố định 100.000, hạn ngày 15 | Tạo thành công | 13/12: Tạo thành công | PASS | [F-RT01.png](retest/fees/F-RT01.png) |
| F-RT02 | Đơn giá cố định 100.000.001 | Từ chối vượt trần | 13/12: Từ chối vượt trần | PASS | [F-RT02.png](retest/fees/F-RT02.png) |
| F-RT03 | Sửa trường được phép của khoản thu hộ | Lưu không buộc nhập đơn giá không áp dụng | 13/12: Lưu được trường hợp lệ | PASS | [F-RT03.png](retest/fees/F-RT03.png) |
| P-RT01 | Tạo hóa đơn QA5-RT, thanh toán 100.000 cho căn test | Thành công; trạng thái đã nộp | 13/12: Thành công, hóa đơn đã nộp | PASS | [P-RT01.png](retest/payments/P-RT01.png) |
| P-RT02 | Thử thu lại cùng hóa đơn | Không ghi nhận lần hai | 13/12: Không ghi nhận lần hai | PASS | [P-RT02.png](retest/payments/P-RT02.png) |
| TK-RT01 | GET overview kỳ 2026-12, đối chiếu QA5-RT | Số liệu khớp giao dịch | 13/12: Số liệu khớp giao dịch | PASS | [TK-RT01.png](retest/statistics/TK-RT01.png) |
| GX01 | Thêm 2 xe máy, 1 ô tô cho căn có người ở | Lưu đủ 3 xe | 13/12: Lưu đủ 3 xe | PASS | [GX01.png](retest/vehicles/GX01.png) |
| GX02 | Thêm biển số đã có | Từ chối | 13/12: Từ chối | PASS | [GX02.png](retest/vehicles/GX02.png) |
| GX03 | Thêm biển số tương đương sau bỏ dấu phân cách | Từ chối | 13/12: Từ chối | PASS | [GX03.png](retest/vehicles/GX03.png) |
| GX04 | Biển số @@@ | Từ chối | 13/12: Từ chối | PASS | [GX04.png](retest/vehicles/GX04.png) |
| GX05 | Thêm xe cho căn trống | Từ chối | 13/12: Từ chối | PASS | [GX05.png](retest/vehicles/GX05.png) |
| GX06 | Tạo phí gửi xe kỳ 2026-12 | Một hóa đơn/căn/kỳ; tổng 2 xe máy + 1 ô tô | 13/12: Một hóa đơn/căn/kỳ; đúng tổng đơn giá | PASS | [GX06-before.png](retest/vehicles/GX06-before.png) · [GX06.png](retest/vehicles/GX06.png) · [GX06-bill.png](retest/vehicles/GX06-bill.png) |
| GX07 | Tạo lại phí gửi xe cùng kỳ | Không tạo trùng | 13/12: Không tạo trùng | PASS | [GX07.png](retest/vehicles/GX07.png) |
| GX08 | Xóa một xe test; kiểm tra hóa đơn cũ | Xe bị xóa, hóa đơn giữ nguyên | 13/12: Xe bị xóa, hóa đơn cũ giữ nguyên | PASS | [GX08.png](retest/vehicles/GX08.png) · [GX08-bill.png](retest/vehicles/GX08-bill.png) |
| TH01 | Điện 350.000, nước 150.000, Internet 200.000 | Tạo 3 hóa đơn tổng 700.000 | 13/12: Tạo 3 hóa đơn tổng 700.000 | PASS | [TH01-before.png](retest/utilities/TH01-before.png) · [TH01.png](retest/utilities/TH01.png) |
| TH02 | Nhập 0 | Từ chối | 13/12: Từ chối | PASS | [TH02.png](retest/utilities/TH02.png) |
| TH03 | Nhập -50.000 | Từ chối | 13/12: Từ chối | PASS | [TH03.png](retest/utilities/TH03.png) |
| TH04 | Nhập 350000.5 | Từ chối | 13/12: Từ chối | PASS | [TH04.png](retest/utilities/TH04.png) |
| TH05 | Nhập 100.000.001 | Từ chối | 13/12: Từ chối | PASS | [TH05.png](retest/utilities/TH05.png) |
| TH06 | Lưu lại cùng dữ liệu và kỳ | Không tạo trùng | 13/12: Không tạo trùng | PASS | [TH06.png](retest/utilities/TH06.png) |
| TH07 | Sửa tiền điện 350.000 thành 400.000 | Cập nhật hóa đơn hiện có | 13/12: Cập nhật hóa đơn hiện có | PASS | [TH07.png](retest/utilities/TH07.png) |
| TH08 | Thu phí điện rồi thử sửa số tiền | Không cho sửa hóa đơn đã thanh toán | 13/12: Không cho sửa | PASS | [TH08.png](retest/utilities/TH08.png) |

### Kiểm thử bổ sung PR #84 (14/12/2026)

Nhánh `fix/bill-search`. Kết quả do Tài xác nhận sau thao tác trên giao diện: 8/8 PASS. HD-RT01 thuộc phạm vi cũ; HD-RT02–08 là 7 ca bổ sung. Minh chứng lưu tại `retest/bills/`.

| Mã | Kịch bản | Kết quả mong đợi | Kết quả theo xác nhận | Minh chứng |
|---|---|---|---|---|
| HD-RT01 | Từ khóa không tồn tại | Danh sách rỗng | PASS | [HD-RT01-retest-fixed.png](retest/bills/HD-RT01-retest-fixed.png) |
| HD-RT02 | Mã hóa đơn có thật | Hiển thị hóa đơn khớp mã | PASS | [HD-RT02-search-id.png](retest/bills/HD-RT02-search-id.png) |
| HD-RT03 | Mã căn hộ | Chỉ hiển thị kết quả khớp căn hộ | PASS | [HD-RT03-search-apartment.png](retest/bills/HD-RT03-search-apartment.png) |
| HD-RT04 | Mô tả | Hiển thị kết quả khớp mô tả | PASS | [HD-RT04-search-description.png](retest/bills/HD-RT04-search-description.png) |
| HD-RT05 | Trạng thái | Hiển thị kết quả khớp trạng thái | PASS | [HD-RT05-search-status.png](retest/bills/HD-RT05-search-status.png) |
| HD-RT06 | Từ khóa không dấu | Tìm được kết quả tương ứng | PASS | [HD-RT06-search-no-accent.png](retest/bills/HD-RT06-search-no-accent.png) |
| HD-RT07 | Chọn tất cả khi đang lọc | Chỉ chọn các hóa đơn thuộc kết quả lọc | PASS | [HD-RT07-select-filtered.png](retest/bills/HD-RT07-select-filtered.png) |
| HD-RT08 | Xóa từ khóa | Khôi phục danh sách | PASS | [HD-RT08-clear-search.png](retest/bills/HD-RT08-clear-search.png) |

## 3. Đợt kiểm thử ban đầu và đối chiếu hồi quy

Kết quả lịch sử giữ riêng với đợt retest. Các nhóm thiếu trạng thái chi tiết không tự gán PASS; ảnh gốc được giữ tại thư mục tương ứng. Không bổ sung UT05 hoặc ảnh DG13-before không được chụp.

| Nhóm / mã | Kết quả đã xác nhận | Minh chứng / ghi chú |
|---|---|---|
| UT01–UT04 | 4/4 lượt chạy PASS (lịch sử) | `unit-tests/` |
| WB-LG01–03 | PASS (trường trống) | `login/` |
| WB-LG04–05 | FAIL ban đầu: HTTP 500; retest PASS | `login/`, #70 |
| WB-LG06–08 | PASS theo ảnh: Admin/User đúng vai trò, báo lỗi kết nối | `login/`; phân quyền retest ngày 14/12 |
| WB-LG09–11 | PASS theo tiêu chí frontend: thiếu token, token sai, role không hỗ trợ; LG11 có toast thành công trước lỗi | `login/`; mock, chưa retest riêng |
| WB-LG12–15 | PASS theo ảnh đăng nhập/giả lập HTTP 500 và JSON | `login/`; LG13–15 dùng mock |
| BB-F01–15 | 15/15 PASS theo F-RT01 và đối chiếu ảnh BB-F02–15 | `fees/` |
| BB-F16–20 | Đã thực hiện; chưa chốt trạng thái riêng | `fees/` |
| HD01–07 | Đã thực hiện; chưa chốt trạng thái riêng | `fees/` |
| BB-P01–15 | 15/15 PASS đợt ban đầu | `payments/` |
| WB-F / WB-P | 19/19 FeeServiceTest và 13/13 PaymentServiceTest PASS ngày 14/12; ánh xạ 9/10 WB-F và 7/7 WB-P; WB-F06 FIXED CXN (biến thể FREE_AMOUNT đạt) | `retest/unit-tests/`, chương 9 |
| DG01–14 | Đã thực hiện; chưa chốt trạng thái từng ca | `contributions/` |
| LS01–08 | Đã thực hiện; chưa chốt trạng thái từng ca | `payment-history/` |
| HCN01–11 | HCN08 FAIL lịch sử, PASS 14/12; HCN10 BLOCKED; các ca còn lại chưa đối chiếu riêng | `unpaid-households/` |
| TK01–12 | 12/12 PASS theo tổng hợp lịch sử | `statistics/` |
| NK01–15 | NK05, NK06, NK08, NK09 FAIL ban đầu; NK07 và NK10–15 PASS; NK01–04 cần đối chiếu | `residents/` |
| RG01–07 | Kết quả lịch sử Issue #19; không khẳng định đã retest đăng ký trên commit mới | [Báo cáo tài khoản](../account-test-cases.md) |

| Mã | Trước cập nhật | Sau cập nhật | PR / Issue |
|---|---|---|---|
| WB-LG04/05 | FAIL | PASS | #70 |
| TC23 | BLOCKED (HTTP 500; kịch bản cũ thiếu trường email) | PASS | #70 |
| TC24 | PASS | PASS | #70 |
| TC25 | FAIL | PASS | #70 |
| NK05/06/08/09 | FAIL | PASS | #62 |
| HCN08 | FAIL ngày 13/12 | PASS ngày 14/12 | #78 / #81 |
| HD-RT01 | FAIL (hiệu chỉnh kết quả cũ) | PASS trên fix/bill-search (14/12) | [PR #84](https://github.com/khanh071006/KTPM/pull/84) |

## 4. Lỗi và kiểm thử sau sửa

**HCN08 — [Issue #78](https://github.com/khanh071006/KTPM/issues/78).** Admin gửi nhắc nộp phí nhưng cư dân không nhận được thông báo ở đợt 13/12. PR #81 bổ sung NotificationController, sửa giao dịch và URL thông báo. Ngày 14/12, ảnh xác nhận Admin gửi thành công và cư dân căn A0001 nhận nhắc nộp phí QA5-Phí vệ sinh 100.000 đồng lúc 11:19:34. PASS trong kịch bản đã kiểm tra. Giữ [ảnh Admin cũ](retest/unpaid-households/HCN08-retest-admin.png) và [ảnh Network cũ](retest/unpaid-households/HCN08-retest-network.png) để đối chiếu lịch sử.

**HD-RT01 — tìm kiếm hóa đơn không khớp.** Bản cũ vẫn hiển thị danh sách khi nhập từ khóa không tồn tại; nguyên nhân theo PR #84 là `searchTerm` chưa được dùng để lọc bảng. PR #84 sửa `BillTable.js` bằng `matchesSearch`, hỗ trợ mã hóa đơn, căn hộ, tên, mô tả, loại và trạng thái, không phân biệt dấu và hoa thường; chọn tất cả theo kết quả lọc. Người kiểm thử xác nhận 8/8 ca hồi quy PASS trên nhánh sửa ngày 14/12. Giữ ảnh FAIL cũ để đối chiếu. Trường hợp API trả [] khi CSDL thực sự rỗng vẫn chưa được kiểm tra riêng.

## 5. Giới hạn và kết luận

- JUnit ngày 14/12: 289/289 PASS trên phiên bản đã ghi; kết quả từng method của FeeServiceTest và PaymentServiceTest được lưu riêng, không phải số ca thủ công.
- Chưa retest riêng WB-LG11 với mock; toast thành công trước lỗi cần theo dõi. Chưa xác nhận đường đi FIXED thiếu ngày ở WB-F06; không suy ra độ phủ 100%.
- Kiểm thử thu hộ chỉ gồm nhập trực tiếp, chưa xác nhận import Excel; chưa kiểm thử tải/đồng thời.
- Kết quả lịch sử của đăng ký và các nhóm chưa chốt không thay thế kiểm thử hồi quy mới.
- Kết quả gần nhất của phạm vi cũ: 35/35 ca thủ công PASS; tính cả một lượt JUnit là 36/36 đầu mục. PR #84: 8/8 ca đạt theo xác nhận, gồm HD-RT01 và 7 ca mới, không cộng trùng HD-RT01. HCN08 và HD-RT01 đạt sau sửa trong phạm vi đã kiểm thử. WB-F06 FIXED vẫn CXN; chưa khẳng định toàn hệ thống hết lỗi.
