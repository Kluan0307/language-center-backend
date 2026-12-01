# Tối ưu trang Tổng quan — 01/12/2026

## Hiển thị và luồng sử dụng

- Thẻ chỉ số có icon, màu nhấn và mô tả nguồn số liệu; desktop bốn cột, màn hình nhỏ hai cột. Giá trị chưa tải/lỗi là dấu gạch, không tự xem là 0.
- Hàng đợi **Cần xử lý** được đặt ngay sau số liệu chính và chuyển từ nhiều thẻ lặp sang các dòng gọn theo nhóm nghiệp vụ. Giữ nguyên số đếm, quyền, phạm vi và đường mở đúng hàng đợi. Không cộng các hàng đợi thành một tổng có thể trùng đối tượng.
- **Superadmin/admin:** thu ròng tháng hiện tại, công nợ hiện tại, biểu đồ cột thu ròng sáu tháng gần nhất và phân bố trạng thái khách hàng.
- **Staff:** phân bố khách hàng/học viên và hàng đợi vận hành. Không gọi API báo cáo tài chính dành cho quản lý và không hiện phê duyệt trái quyền.
- **Teacher:** chỉ số lớp/buổi, biểu đồ lịch dạy bảy ngày, công việc cần xử lý và bảng buổi dạy gọn. Buổi hủy không nằm trong lịch dạy; ngày tương lai không có thao tác điểm danh chủ động. Thao tác phụ đặt trong menu.
- Lớp và lịch giáo viên dùng rõ chi nhánh đang làm việc; đổi chi nhánh tải lại dữ liệu và đặt lại trạng thái phân trang của Tổng quan.
- Tổng quan từ chối URL phạm vi sai trước khi tải số liệu, thay vì âm thầm lấy một chi nhánh khác.
- Khi tổng hợp nhiều chi nhánh, các lối tắt nghiệp vụ được ghi rõ mở ở chi nhánh đang làm việc; liên kết báo cáo giữ phạm vi tổng hợp.

## Quy tắc số liệu và biểu đồ

- Tài chính dùng `/finance/reports/cash` và `/finance/reports/debt`, cùng nguồn chứng từ với phần Báo cáo BC1–BC9. Không dùng tổng công nợ cache từ `/finance/stats/overview` cũ.
- Thu tháng hiện tại lấy đúng bucket tháng của chuỗi sáu tháng, không lấy nhầm tổng sáu tháng. Tháng hiện tại tính đến hôm nay; các tháng trước là khoảng lịch đầy đủ.
- Công nợ là số dư hiện tại của học phí còn hiệu lực, không giới hạn tháng. Có cảnh báo khi số lưu trên học phí lệch chứng từ.
- Biểu đồ thu ròng giữ giá trị âm khi hoàn khoản thu cũ; không gọi đây là lợi nhuận. Mốc không có giao dịch có giá trị 0, còn lịch sử hoàn toàn chưa phát sinh có trạng thái rỗng riêng.
- Phân bố học viên/khách hàng là trạng thái hiện tại, không là cohort hay biểu đồ chuyển đổi theo thời gian. Tổng và tỷ lệ cùng lấy từ tập dữ liệu trong phạm vi đang xem.
- Lịch giáo viên dùng buổi thực tế, có học bù/dạy thay. Sĩ số cộng theo lớp được gọi là **lượt học viên**, không gọi là số người duy nhất.
- Biểu đồ SVG co theo kích thước vùng chứa, có nhãn, giá trị và hỗ trợ focus bàn phím. Không thêm thư viện biểu đồ, dịch vụ cache hoặc dependency mới.

## Kiểm chứng và chạy

- Frontend build và 157 unit tests đạt. Vite còn cảnh báo kích thước bundle hiện hữu.
- Kiểm tra UI tách biệt: `node scripts/management/verify-overview-ui.cjs`; có manager/staff/teacher, tháng âm/rỗng, API lỗi, đường mở đúng scope, buổi hủy/tương lai và 390px.
- Hồi quy hàng đợi/hành trình: `node scripts/management/verify-ux78-ui.cjs`. Fixture tài chính được cập nhật theo hai API mới đang dùng; không bỏ các kiểm tra cũ.
- Kết quả: 23 kiểm tra UI Tổng quan và 21 kiểm tra hồi quy đạt; 10 lượt quan sát desktop/mobile trên năm tài khoản thật đạt, không có lỗi JavaScript không được xử lý. Cả 9 container local healthy.
- Đọc kiểm tra trên web/API thật: `node scripts/management/audit-overview.cjs`, năm tài khoản demo trên desktop/mobile. Chỉ đăng nhập bình thường, không gửi form nghiệp vụ.
- Bằng chứng: [validation.json](validation.json), [browser.json](browser.json), [ui.json](ui.json). Screenshot nội bộ tại `tmp/tb6-live/overview-ui/` và `tmp/tb6-live/overview-local/`.

Mở `http://localhost:15173/dashboard`, nhấn Ctrl+F5 sau cập nhật. Không cần migration hay nạp lại dữ liệu; chỉ cập nhật web-admin Docker, backend giữ nguyên.
