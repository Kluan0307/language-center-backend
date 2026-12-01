# BC1 — Quy ước chỉ số báo cáo

Phạm vi triển khai: báo cáo quản lý, BC1–BC3. Ngày bàn giao: 30/11/2026.

## Nguồn và cách đọc

| Chỉ số | Nguồn / công thức | Thời điểm | Giới hạn |
|---|---|---|---|
| Thu gốc | Tổng `payments.amount` có `status=PAID`, liên kết học phí cùng chi nhánh | `payments.paid_at` | Không bao gồm đơn VNPAY chưa có phiếu thu; không phải lợi nhuận |
| Đảo phiếu | Tổng `payment_corrections.amount` có `type=VOID` | `created_at` của điều chỉnh | Ghi âm vào dòng tiền ở ngày đảo, không xóa lịch sử thu gốc |
| Hoàn tiền | Tổng điều chỉnh `type=REFUND` | `created_at` của điều chỉnh | Có thể hoàn phiếu thu thuộc kỳ khác |
| Thu ròng | Thu gốc − đảo phiếu − hoàn tiền | Mỗi loại dùng ngày phát sinh riêng | Có thể âm; không phải doanh thu kế toán phân bổ theo buổi học |
| Số phiếu thu | Số bản ghi PAID trong kỳ | `paid_at` | Không đếm đảo/hoàn thành phiếu thu mới; không phải số học viên |
| Số sự kiện | Phiếu thu + các điều chỉnh trong kỳ | Ngày sự kiện | Dùng đối chiếu số dòng sổ thu, không phải số người |
| Công nợ / số dư có | Tổng quan tài chính hiện tại và đối soát nội bộ hiện hữu | Hiện tại khi truy vấn | Chưa có chốt số dư lịch sử; không gọi đây là công nợ cuối kỳ đã chọn |
| Học viên / lớp / khách hàng theo trạng thái | Academic overview hiện hữu | Trạng thái hiện tại | Bộ lọc thu tiền không biến thành báo cáo biến động quá khứ |
| Học viên mới tháng này | Ngày tạo/đăng ký hồ sơ học viên theo overview hiện hữu | Tháng hiện tại | Không đồng nhất với lượt ghi danh; một người có thể học nhiều lớp |
| Tỷ lệ lấp đầy | Sĩ số so với sức chứa các lớp đang được tính trong overview | Hiện tại | Không phải tỷ lệ lấp đầy lịch sử |
| Tỷ lệ chuyển đổi lead | Lead đã chuyển đổi / tổng lead trong overview | Tập dữ liệu hiện tại | Chưa là báo cáo cohort theo thời gian tuyển sinh |
| Đánh giá lớp | Workspace đánh giá từng lớp hiện hữu | Lớp được chọn | Chưa tổng hợp kết quả chính thức toàn trung tâm; không lấy trung bình IELTS với TOEIC hay thang nội bộ |

## Quy tắc dữ liệu

- Chỉ cộng VND. Nếu tập giao dịch được chọn chứa tiền tệ khác hoặc không rõ, API trả 409 để kiểm tra; không tự quy đổi hoặc bỏ giao dịch khỏi tổng.
- Phạm vi được lọc tại backend trước tổng hợp và phân trang. SUPER_ADMIN được toàn hệ thống hoặc chi nhánh chỉ định; ADMIN chỉ chi nhánh được giao, hoặc tổng các chi nhánh được giao. STAFF/TEACHER/STUDENT không có quyền hai API báo cáo thu tiền.
- Thu được gắn với khóa/chi nhánh của học phí ghi danh gốc. Chuyển lớp không tạo thêm phiếu thu và không chuyển doanh số cũ sang khóa mới.
- Điều chỉnh được đối chiếu với phiếu và học phí cùng chi nhánh. Phương thức hoàn/đảo lấy từ điều chỉnh; nếu chưa ghi thì lấy phương thức phiếu gốc.
- Sổ thu gồm số tiền chứng từ dương và số tiền đóng góp vào thu ròng có dấu. Một phiếu và một lần hoàn là hai sự kiện riêng.
- Chứng từ và điều chỉnh là nguồn báo cáo; không suy tổng thu từ trường cache `tuition.paid_amount`.
- Bộ lọc khóa học, phương thức, chi nhánh và kỳ áp dụng giống nhau cho tổng, chuỗi biểu đồ, phân nhóm và sổ thu. Tổng được tính trên toàn bộ tập lọc trước khi phân trang.
- Tổng quan và sổ thu là các lần đọc riêng. Nếu có giao dịch mới giữa hai lần đọc, chạy lại báo cáo; BC1–BC3 không phát hành báo cáo đóng dấu bất biến.

## Kỳ và so sánh

- Múi giờ nghiệp vụ: `Asia/Ho_Chi_Minh`. Ngày đầu và cuối đều được bao gồm; SQL dùng `[đầu ngày từ, đầu ngày sau ngày đến)` để không mất microsecond cuối ngày.
- Tuần bắt đầu thứ Hai; tháng/quý/năm theo lịch. Ngày trong kỳ là điểm chọn kỳ, không nhất thiết là ngày bắt đầu.
- Kỳ hiện tại chưa kết thúc được cắt đến hôm nay. Không lấy dữ liệu tương lai. Khoảng tự chọn phải đủ hai ngày và không đảo ngược, tối đa khoảng 10 năm.
- Kỳ trước: kỳ lịch đã kết thúc so với toàn kỳ trước; kỳ đang diễn ra so với số ngày đã trôi qua tương đương, giới hạn trong kỳ trước. Hai tháng có thể khác số ngày.
- Cùng kỳ năm trước: dịch ngày đầu/cuối lùi một năm, xử lý ngày 29/2 bằng quy tắc lịch. Đây là cùng khoảng ngày lịch, không đảm bảo cùng thứ trong tuần.
- Khoảng so sánh tự chọn được hiển thị nguyên ngày thực tế. Người dùng tự chịu trách nhiệm chọn khoảng có ý nghĩa so sánh; giao diện không ngầm chuẩn hóa thành doanh số/ngày.
- Chênh lệch tuyệt đối = thu ròng kỳ báo cáo − kỳ so sánh. `% = chênh lệch / thu ròng kỳ so sánh × 100` chỉ khi kỳ gốc dương. Kỳ gốc bằng 0 hoặc âm: hiển thị chênh lệch, không tính %.
- Chuỗi ngày/tháng/quý/năm bao gồm cả mốc không phát sinh với giá trị 0, tối đa 400 mốc. Khoảng dài cần nhóm theo tháng/quý/năm. Hai chuỗi được căn theo thứ tự mốc, không giả định cùng ngày lịch.

## Còn ngoài BC1–BC3

Chưa có ghi nhận doanh thu theo thời lượng dạy, chi phí/lợi nhuận, chốt công nợ lịch sử, báo cáo tuyển sinh cohort, thống kê kết quả nhiều chương trình, hay xuất toàn bộ sổ thu dung lượng lớn. Các phần này cần chỉ số và kiểm thử riêng ở các giai đoạn sau.
