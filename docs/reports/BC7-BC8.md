# BC7–BC8 — So sánh chi nhánh và xuất báo cáo đầy đủ

Ngày bàn giao: 01/12/2026. Tiếp nối [BC1–BC3](BC1-BC3.md) và [BC4–BC6](BC4-BC6.md). Không cần migration hoặc thay dữ liệu nghiệp vụ.

## BC7 — So sánh chi nhánh

Tab **Báo cáo → So sánh chi nhánh** có:

- Kỳ ngày/tuần/tháng/quý/năm/tự chọn, so sánh kỳ trước/cùng kỳ năm trước/khoảng tự chọn hoặc không so sánh; lọc khóa học và giữ trong URL.
- SUPER_ADMIN xem toàn hệ thống hoặc chi nhánh chỉ định. ADMIN chỉ xem chi nhánh được giao; khi đang xem một chi nhánh có nút mở so sánh các chi nhánh được giao. URL không cấp thêm quyền.
- Bảng tuyển sinh/đào tạo: lead mới, chuyển đổi có ngày trong kỳ, ghi danh gốc mới, số học viên ghi danh không trùng trong từng chi nhánh, buổi hoàn thành, độ phủ điểm danh, tham dự, chưa ghi nhận và kết quả PASS/FAIL đã xác nhận.
- Bảng thu gốc/thu ròng từng chi nhánh trong hai kỳ và chênh lệch. Biểu đồ cột ngang giữ dấu số âm, chọn chỉ tiêu thu ròng/lead/ghi danh/buổi hoàn thành. Không tính % khi mẫu số bằng 0 hoặc âm.
- Bảng công nợ/dư có/nợ quá hạn **hiện tại**, có ngày nghiệp vụ riêng; không gọi đây là công nợ cuối kỳ đang xem.
- Chi nhánh ngừng hoạt động hiện tại vẫn có thể xuất hiện để không làm mất số liệu lịch sử. Chi nhánh được phép xem nhưng không có phát sinh có giá trị 0; không có phạm vi được giao thì hiển thị rỗng.
- Dữ liệu thiếu lịch sử điểm danh được cảnh báo tại chi nhánh. Mẫu số không có thì hiển thị **Chưa có mẫu số**. Không cộng điểm khác thang hoặc coi chưa điểm danh là vắng.
- Mở báo cáo chi tiết từng chi nhánh giữ kỳ, so sánh và khóa học, bỏ `allAssigned` và gắn đúng `branchId`.
- Xuất CSV so sánh có kỳ, múi giờ, bộ lọc, thời điểm từng nguồn và các cột kỳ báo cáo/kỳ so sánh. Người dùng nhìn được dữ liệu nào là hiện tại.

Học viên chỉ được khử trùng **trong từng chi nhánh**, không cộng các dòng chi nhánh để khẳng định tổng số người toàn hệ thống. Quy mô, thời gian hoạt động và cơ cấu khóa khác nhau: biểu đồ là so sánh giá trị, không tự xếp hạng chất lượng trung tâm.

Academic tổng hợp theo branch bằng các truy vấn GROUP BY cho từng nhóm dữ liệu, không gọi một loạt API cho từng chi nhánh. Finance bổ sung `previousByBranch` vào báo cáo thu tiền; các trường cũ được giữ nguyên.

Học vụ, thu tiền và công nợ là ba lần đọc riêng, có thời điểm cập nhật riêng. Khi một nguồn lỗi, phần đó hiển thị lỗi, không thay bằng 0 hoặc giữ số tiền cũ dưới bộ lọc mới. CSV so sánh chỉ bật khi cả ba nguồn đã tải được. Đây chưa phải bản chốt bất biến xuyên service.

## BC8 — Xuất toàn bộ dữ liệu theo bộ lọc

Nút **Xuất toàn bộ … CSV** nằm tại bảng chi tiết của từng báo cáo, bên cạnh nút xuất trang hiện hữu:

| Nơi dùng | Dữ liệu xuất |
|---|---|
| Thu tiền → sổ thu | Toàn bộ sự kiện thu/đảo/hoàn trong kỳ báo cáo, đúng khóa/phương thức/chi nhánh; giữ dấu thu ròng và định danh chứng từ |
| Công nợ → chi tiết học phí | Toàn bộ học phí theo loại/tuổi nợ/khóa/phạm vi; có số tiền theo chứng từ, số lưu trên học phí, nợ, dư có và cảnh báo đối soát |
| Tuyển sinh → chi tiết khách hàng | Đúng tập đang chọn: lead tạo trong kỳ **hoặc** chuyển đổi phát sinh trong kỳ; không gộp hai tập |
| Đào tạo → chi tiết lớp | Toàn bộ lớp trong kỳ theo khóa/phạm vi, buổi, mẫu số điểm danh, kết quả và dữ liệu cũ cần kiểm tra |

“Toàn bộ” là toàn bộ tập dữ liệu đã lọc của **kỳ báo cáo hiện tại trên màn hình**, không tự kèm chi tiết kỳ so sánh. Xuất tổng hợp hai kỳ vẫn dùng nút tổng hợp; xuất một trang vẫn ghi rõ “trang”. CSV toàn bộ không lấy `page`/`size` của bảng làm giới hạn xuất.

### Giới hạn và nhất quán

- Tối đa **20.000 dòng dữ liệu** và **16 MB** mỗi tệp. Vượt giới hạn trả lỗi rõ ràng để thu hẹp bộ lọc; không trả tệp thiếu, không tự chuyển sang xuất trang đầu.
- Backend kiểm tra lại role/phạm vi/khóa/kỳ/tiền tệ. Không dựa vào việc frontend có hiện nút hay không. Giới hạn phân trang tương tác vẫn tối đa 100, không tăng public page size lên 20.000.
- Mỗi export chạy trong transaction chỉ đọc `REPEATABLE_READ`, timeout 30 giây: đếm và đọc các dòng cùng snapshot MySQL của lần xuất đó. Không gọi lần lượt nhiều trang HTTP trên trình duyệt.
- Toàn bộ tệp được dựng có giới hạn trước khi trả response. Lỗi không gửi file nửa chừng. Response `text/csv; charset=UTF-8`, attachment, `Cache-Control: no-store`, `nosniff`.
- CSV dùng UTF-8 BOM, CRLF, escape dấu nháy/phẩy/xuống dòng. Chuỗi giống công thức bảng tính được thêm dấu nháy đơn để tránh tự chạy công thức; số âm dạng Number/BigDecimal vẫn giữ giá trị số.
- Tệp có bộ lọc, ngày thực tế, múi giờ, thời điểm tạo và số dòng. Không tự quy đổi tiền tệ hoặc đoán ngày chuyển đổi bị thiếu.
- Giao diện có trạng thái tải, chặn bấm lặp và đọc được lỗi JSON dù request tải Blob. Đổi bộ lọc/đóng tab/hủy component sẽ hủy request, không tải nhầm file của phạm vi trước. Nếu server đã bắt đầu xử lý, hủy phía trình duyệt không bảo đảm truy vấn server dừng tức thì; timeout và giới hạn vẫn áp dụng.
- CSV mở được bằng Excel nhưng không phải định dạng `.xlsx`; chưa thêm xuất PDF, gửi email hay job xuất không giới hạn.

## API mới / mở rộng

| GET | Quyền và tham số |
|---|---|
| `/api/v1/academic/reports/branches` | SUPER_ADMIN/ADMIN; kỳ/so sánh, `branchId` hoặc `allAssigned`, `courseId` |
| `/api/v1/finance/reports/cash/export` | Như báo cáo thu tiền; `method` nếu có; xuất chi tiết kỳ báo cáo |
| `/api/v1/finance/reports/debt/export` | Như báo cáo công nợ: `view`, `aging`, `courseId`, phạm vi |
| `/api/v1/academic/reports/admissions/export` | Kỳ/phạm vi/khóa; `population=COHORT|CONVERSIONS` |
| `/api/v1/academic/reports/training/export` | Kỳ/phạm vi/khóa |

Các API GET được bảo vệ tại controller và service. STAFF/TEACHER/STUDENT không có quyền. ADMIN truy cập chi nhánh không được giao trả 404; role không được phép trả 403. Khoảng ngày/enum sai trả 400; tiền tệ không tương thích trả 409.

`/finance/reports/cash` có thêm `previousByBranch`; không thay đổi ý nghĩa `byBranch` hiện hữu. Cách tính các chỉ số theo [từ điển BC1](BC1-METRICS.md) và [quy tắc BC4–BC6](BC4-BC6.md).

## Kiểm chứng và chạy

Kết quả: **390 Academic + 158 Finance + 152 frontend tests đạt**; build frontend thành công (còn cảnh báo kích thước bundle hiện hữu). 20 kiểm tra UI BC7–BC8, 15 hồi quy BC1–BC3 và 23 hồi quy BC4–BC6 đạt. MySQL strict mode qua 22 kịch bản trên bản sao riêng; kiểm tra local qua Gateway gồm 25 lượt với năm tài khoản. Không thay dữ liệu nguồn, không thêm migration.

Bằng chứng: [tổng hợp](bc78-validation.json), [MySQL](bc78-integration.json), [UI](bc78-ui.json), [Docker/API local](bc78-local.json). Academic, Finance và web-admin Docker local đã cập nhật; cả 9 container healthy; không còn container acceptance tạm. Không commit/push.

Mở `http://localhost:15173` → **Báo cáo → So sánh chi nhánh**, nhấn Ctrl+F5. Nút **Xuất toàn bộ … CSV** nằm trong phần bảng chi tiết của bốn báo cáo tương ứng.

- Backend: `mvn -f academic-service/pom.xml test`, `mvn -f finance-service/pom.xml test`.
- Frontend: `npm test`, `npm run build`.
- `node scripts/management/verify-bc78.cjs`: Auth/Academic/Finance thật trên MySQL clone; giữ strict mode, tạo dữ liệu nhiều hơn một trang, đối chiếu tổng CSV, role/branch và giới hạn 20.000 dòng; dọn clone và đối chiếu dữ liệu nguồn không đổi.
- `node scripts/management/verify-bc78-ui.cjs`: Chrome với API tổng hợp, tải file thực vào thư mục kiểm thử, hai lần bấm chỉ có một request, lỗi/hủy tải, số âm, scope và 390px.
- `node scripts/management/check-bc78-local.cjs`: kiểm tra đọc qua web/Gateway thật với năm tài khoản và trạng thái Docker.

Đây là kiểm chứng kỹ thuật local, chưa thay nghiệm thu người dùng thật, kiểm thử tải đông người hoặc triển khai Internet. Các báo cáo vẫn không cung cấp công nợ lịch sử đã chốt hay doanh thu kế toán phân bổ theo buổi học.
