# BC4–BC6 — Công nợ, tuyển sinh và đào tạo

Phạm vi bàn giao ngày 01/12/2026: tiếp nối khung báo cáo BC1–BC3 tại trang quản lý. Chỉ SUPER_ADMIN và ADMIN được dùng các API tổng hợp mới; không mở rộng quyền STAFF/TEACHER/STUDENT.

## BC4 — Công nợ hiện tại và tuổi nợ

- Tab **Công nợ** có tổng nợ, nợ quá hạn, dư có, số học phí và số học viên không trùng trong bộ lọc.
- Bộ lọc chi nhánh/phạm vi được giao, khóa gốc, tất cả/chỉ còn nợ/chỉ dư có và nhóm tuổi nợ áp dụng cho cả tổng và bảng chi tiết. Tổng tính trước phân trang.
- Nhóm tuổi nợ: chưa đến hạn/đến hạn hôm nay, quá hạn 1–30, 31–60, 61–90 và trên 90 ngày. Ngày nghiệp vụ theo `Asia/Ho_Chi_Minh`.
- Thu ròng từng học phí = tổng phiếu PAID − điều chỉnh VOID/REFUND hợp lệ cùng học phí/chi nhánh. Cộng từng nhánh độc lập để nhiều phiếu và nhiều điều chỉnh không nhân đôi số tiền.
- Còn nợ = max(phải đóng − thu ròng, 0); dư có = max(thu ròng − phải đóng, 0). Không tự bù dư có lớp này vào nợ lớp khác; loại học phí CANCELLED khỏi báo cáo này.
- Không tin trường đã đóng lưu trên học phí để tính báo cáo. Nếu trường đó lệch chứng từ, hiển thị **Cần kiểm tra**, không tự sửa và không tự tạo khoản thu.
- Bảng phân bố tuổi nợ, công nợ theo chi nhánh/khóa gốc, chi tiết từng học phí có liên kết đúng hồ sơ/học phí/chi nhánh. Số học viên là DISTINCT trong từng nhóm: không cộng các nhóm để suy ra tổng người vì một người có thể có nhiều học phí.
- Chỉ cộng VND. Có tiền tệ khác trong tập lọc: trả 409, không quy đổi hay cộng lẫn.
- Đây là số dư **hiện tại**, không phải số dư tại cuối kỳ lịch sử. Không đặt bộ chọn kỳ/so sánh vào tab công nợ để tránh tạo báo cáo lịch sử giả.

## BC5 — Tuyển sinh và chuyển đổi

Tab **Tuyển sinh** dùng kỳ và so sánh của BC2; bộ lọc khóa học và phạm vi được giữ trong URL.

| Chỉ số | Cách tính |
|---|---|
| Lead tạo trong kỳ | `leads.created_at` nằm trong kỳ, bao gồm ngày cuối đến microsecond |
| Lead của kỳ đã chuyển đổi | Trong nhóm tạo trong kỳ, hiện có trạng thái CONVERTED và liên kết học viên |
| Lead của kỳ đã mất | Trạng thái LOST hiện tại trong nhóm tạo trong kỳ |
| Chuyển đổi phát sinh trong kỳ | Ngày chuyển sang CONVERTED đầu tiên trong `lead_activities`; đếm mỗi lead một lần; có thể là lead tạo từ kỳ trước |
| Hồ sơ học viên mới | `students.registered_at` trong kỳ, theo chi nhánh hồ sơ. Khi lọc khóa, chỉ lấy người có ghi danh gốc mới thuộc khóa/phạm vi/kỳ đó |
| Lượt ghi danh mới | Ghi danh trong kỳ có billing root là chính nó hoặc chưa gán root; loại bản ghi nối do chuyển lớp |
| Học viên ghi danh mới | DISTINCT student trong tập lượt ghi danh mới |

- Tỷ lệ chuyển đổi nhóm lead = số lead của kỳ đã chuyển đổi / số lead tạo trong kỳ. Mẫu số 0 là **Chưa có mẫu số**, không mặc định 0%.
- Đây là tỷ lệ trạng thái **hiện tại** của cohort, không là tỷ lệ lịch sử đã chốt. Các nhóm cũ/mới có thời gian nuôi dưỡng khác nhau; không diễn giải so sánh thành hiệu suất lịch sử tuyệt đối.
- Lead cũ đã chuyển đổi nhưng không có lịch sử: vẫn có thể thuộc nhóm “đã chuyển đổi hiện tại”, nhưng ngày chuyển đổi ghi **Chưa xác minh** và không đưa vào số chuyển đổi có ngày trong kỳ.
- Biểu đồ lead mới/chuyển đổi theo ngày/tháng/quý/năm, có mốc 0 và so sánh hai kỳ. Bảng phân nhóm nguồn, người phụ trách, khóa quan tâm hoặc chi nhánh dùng thông tin hiện tại; không gán doanh số cho người phụ trách lịch sử chưa được xác minh.
- Chi tiết phân trang có hai tập riêng: lead tạo trong kỳ và chuyển đổi phát sinh trong kỳ. Mỗi dòng mở đúng lead/học viên/chi nhánh.

## BC6 — Đào tạo, điểm danh và kết quả

- Tab **Đào tạo** có kỳ, so sánh, khóa và phạm vi chi nhánh; thống kê lớp, buổi hoàn thành/chưa hoàn thành/hủy, lượt cần ghi/đã ghi/chưa ghi, chuyên cần và kết quả chính thức.
- Lớp trong kỳ gồm lớp có khoảng học giao với kỳ, có buổi thực tế trong kỳ, hoặc có kết quả chính thức xác nhận trong kỳ. Chưa có buổi không được suy ra từ lịch mẫu hàng tuần.
- Mẫu số điểm danh chỉ gồm cặp học viên–buổi **COMPLETED**, có enrollment cùng lớp và có `enrollment_periods` chứa ngày học: `[active_from, active_until)`. EXISTS tránh nhân đôi do nhiều khoảng lịch sử.
- Có mặt, muộn, vắng lấy từ bản ghi gắn đúng buổi/enrollment. Chưa ghi = lượt cần ghi − đã ghi; không tự đổi thành vắng. Buổi hủy/chưa hoàn thành không nằm trong mẫu số chuyên cần.
- Độ phủ = đã ghi / cần ghi. Tỷ lệ tham dự = (PRESENT + LATE) / cần ghi. Mẫu số 0 không hiển thị 0% giả.
- Điểm danh cũ chưa gắn buổi và enrollment thiếu lịch sử theo học được báo riêng. Không suy thêm mẫu số từ sĩ số hiện tại, không tự sửa dữ liệu cũ.
- Kết quả chính thức chỉ lấy revision mới nhất theo enrollment, `state=CONFIRMED`, ngày xác nhận trong kỳ và cùng class/branch. Kết quả đã mở lại hoặc bị revision mới thay thế không được tính là kết quả hiện hành.
- Đếm quyết định PASS/FAIL, phân nhóm theo khóa và lớp. Không cộng điểm/đổi thang hoặc lấy trung bình IELTS, TOEIC, thang nội bộ. Chưa có kết quả được xác nhận không tự xem là chưa đạt.
- Các báo cáo kết quả kỳ cũ có thể đổi sau khi mở lại/xác nhận revision mới; đây là báo cáo hiện hành theo ngày xác nhận, không là bản chốt bất biến.
- Chi tiết lớp phân trang có giáo viên hiện tại, buổi, chuyên cần và PASS/FAIL; mở đúng lớp và bảng điểm. **Xem buổi học** mở danh sách buổi thực tế đúng lớp, chi nhánh và khoảng ngày báo cáo, rồi chọn buổi để điểm danh. Không mở màn hình ghi điểm danh cũ theo ngày tùy ý. Không dùng tên giáo viên hiện tại để khẳng định người thực dạy mọi buổi cũ.

## API

Tất cả là GET, chỉ đọc, kiểm tra role tại controller và service. STAFF/TEACHER/STUDENT trả 403; ADMIN yêu cầu chi nhánh không được giao trả 404. `branchId` không dùng đồng thời `allAssigned=true`.

| Endpoint | Tham số riêng |
|---|---|
| `/api/v1/finance/reports/debt` | `branchId`, `allAssigned`, `courseId`, `view=ALL|DEBT|CREDIT`, `aging=NOT_DUE|D1_30|D31_60|D61_90|D90_PLUS` |
| `/api/v1/finance/reports/debt/bills` | Như trên, thêm `page`, `size` |
| `/api/v1/academic/reports/admissions` | Kỳ/phạm vi/khóa, `grouping`, `dimension=SOURCE|ASSIGNEE|COURSE|BRANCH` |
| `/api/v1/academic/reports/admissions/leads` | Kỳ/phạm vi/khóa, `population=COHORT|CONVERSIONS`, `page`, `size` |
| `/api/v1/academic/reports/training` | Kỳ/phạm vi/khóa, `grouping` |
| `/api/v1/academic/reports/training/classes` | Kỳ/phạm vi/khóa, `page`, `size` |

Kỳ và so sánh dùng cùng quy tắc với [BC1–BC3](BC1-BC3.md): DAY/WEEK/MONTH/QUARTER/YEAR/CUSTOM; so sánh NONE/PREVIOUS/YEAR/CUSTOM; default MONTH/PREVIOUS. Khoảng dài cần nhóm thô hơn để không quá 400 mốc. Phân trang mặc định 20, tối đa 100. Bộ chọn tự chọn kế thừa ngày thực tế đang xem để không gửi thiếu ngày.

Academic đọc `final_results` chỉ để tổng hợp trên kiến trúc **shared MySQL schema hiện tại**; không viết bảng Teaching hoặc gọi LLM. Nếu chuyển sang database riêng từng service, cần thay phần đọc này bằng API/read model có hợp đồng, không giữ truy vấn xuyên database như hiện tại.

## Xuất và độ nhất quán

Cập nhật sau BC4–BC6: [BC7–BC8](BC7-BC8.md) đã bổ sung so sánh chi nhánh và xuất toàn bộ tập lọc có giới hạn, ngoài hai kiểu xuất ban đầu dưới đây.

- Nút **Xuất tổng hợp** xuất toàn bộ tổng và chuỗi theo kỳ/phạm vi/bộ lọc đang áp dụng; tuyển sinh/đào tạo có cả bảng phân nhóm và chuỗi so sánh.
- Nút **Xuất trang** chỉ xuất trang chi tiết đang xem, ghi rõ trang/tổng dòng/bộ lọc. Chưa phải xuất hàng loạt toàn bộ dữ liệu.
- Chạy lại báo cáo cũng tải lại bảng chi tiết. Tổng và bảng chi tiết là các lần đọc riêng: giao dịch hoặc trạng thái thay đổi đồng thời có thể khiến số liệu khác nhau; cần chạy lại. Chưa cung cấp snapshot chốt bất biến.
- Không thêm migration, không xóa/chèn dữ liệu nghiệp vụ nguồn. Dữ liệu acceptance được tạo trong MySQL clone và dọn sau kiểm thử.

## Kiểm chứng và chạy lại

Kết quả kiểm chứng kỹ thuật: **382 Academic + 150 Finance + 150 frontend tests đạt**; 23 kiểm tra UI mới, 15 hồi quy báo cáo thu tiền và 21 hồi quy quản lý đạt. MySQL strict mode qua 13 kịch bản trên bản sao riêng; kiểm tra qua Gateway gồm 30 lượt trên năm tài khoản. Không sửa dữ liệu nguồn, không cần migration. Frontend còn cảnh báo kích thước bundle hiện hữu.

Bằng chứng: [tổng hợp](bc456-validation.json), [MySQL thật](bc456-integration.json), [UI](bc456-ui.json), [Docker/API local](bc456-local.json). Bộ kiểm thử Academic toàn bộ được chạy, sau sửa truy vấn SQL chạy lại riêng `PeriodReportTest`; các báo cáo kiểm thử lưu kết quả mới nhất của từng suite.

Mở `http://localhost:15173` → **Báo cáo** → **Công nợ / Tuyển sinh / Đào tạo**, nhấn Ctrl+F5 sau cập nhật. Các bộ lọc theo kỳ của tuyển sinh/đào tạo được giữ trong URL; đổi phạm vi không sử dụng dữ liệu cũ của chi nhánh trước.

- `mvn -f finance-service/pom.xml test`
- `mvn -f academic-service/pom.xml test`
- Frontend: `npm test`, `npm run build`.
- MySQL thực: `node scripts/management/verify-bc456.cjs` (cần stack Docker local đang chạy và ảnh `academic-service:bc456`, `finance-service:bc456`).
- UI tách biệt: `node scripts/management/verify-bc456-ui.cjs` (dist frontend build với `VITE_API_BASE_URL=/api/v1`, Chrome).

Nghiệm thu người dùng thực tế, chốt công nợ lịch sử, xuất dữ liệu dung lượng lớn và triển khai Internet là các công việc riêng, không được coi là hoàn thành chỉ vì BC4–BC6 đã qua kiểm tra kỹ thuật.
