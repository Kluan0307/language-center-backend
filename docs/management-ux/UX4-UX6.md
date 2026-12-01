# UX4–UX6 — Thu tiền, chuẩn bị lớp và giảng dạy

## UX4: Học phí → phiếu thu → số dư

Chọn Thu tiền từ Phiếu thu mở màn tìm khoản còn phải đóng theo chi nhánh, tên học viên, lớp hoặc khóa học. Server phân trang 10 khoản; không tải toàn bộ công nợ vào dropdown. Đổi trang hoặc từ khóa xóa lựa chọn cũ. Chỉ khoản chưa hủy, tiền VND, còn số phải đóng mới xuất hiện.

Các điểm vào thu tiền tiếp tục dùng chung PaymentFlow/PaymentForm: nhập khoản thu → kiểm tra và xác nhận đã nhận tiền → phiếu thu và số dư. Kiểm tra số dư/phiên bản ngay trước gửi và requestKey chống thu trùng vẫn được giữ nguyên. Không tự đánh dấu giao dịch VNPAY thành công.

Sau thu và khi xem phiếu, ReceiptFollowUp tải đúng học phí của phiếu, xác minh id/chi nhánh rồi hiển thị số dư hiện tại, tiền đóng vượt và liên kết về hồ sơ/học phí. Số dư không suy ra chỉ từ số tiền trên phiếu; có thể bao gồm các lần thu, hoàn hoặc điều chỉnh khác. Lỗi đọc lại không có nghĩa phiếu chưa ghi nhận, không tạo phiếu mới để khắc phục lỗi tải.

API hiện có `GET /api/v1/finance/tuitions` thêm tham số tùy chọn `collectible=true`. Điều kiện được áp dụng trước phân trang và trong cùng phạm vi phân quyền. Không truyền tham số thì hành vi cũ giữ nguyên. Không cần migration.

## UX5: Tạo lớp → chuẩn bị lịch → buổi học

Tạo lớp được chia thành ba bước:

1. Thông tin lớp, khóa học, giáo viên, phòng, sĩ số, thời gian.
2. Lịch tuần ban đầu tùy chọn; STAFF chỉ tạo thông tin lớp, quản lý thiết lập lịch sau.
3. Kiểm tra thông tin/phân công/lịch trước khi xác nhận tạo.

Xung đột được kiểm tra khi xem trước và kiểm tra lại khi lưu. Xung đột mới phát sinh đưa người dùng về bước sửa lịch, giữ thông tin đã nhập. Nhấn Enter ở bước trước không được bỏ qua xem trước. Chặn bấm lặp trong khi gửi. Đóng biểu mẫu có thay đổi yêu cầu xác nhận bỏ dữ liệu.

Sau tạo thành công mở chi tiết đúng lớp vừa tạo. Bước tiếp theo dựa trên số buổi thực tế từ API: có lịch tuần chưa đồng nghĩa đã có các buổi được xếp. Quản lý có đường Thiết lập lịch tuần và mở lịch thực tế. Trên lịch, đổi nhãn Sinh buổi thành Tạo buổi học từ lịch tuần cho dễ hiểu. Việc tạo buổi vẫn chỉ thêm buổi còn thiếu, không ghi đè buổi đã sửa/hủy/điểm danh.

## UX6: Giảng dạy → điểm danh → đánh giá

- Tổng quan giáo viên có hàng đợi buổi cần điểm danh, bảng điểm được trả lại và tài liệu cần bổ sung; dùng số liệu/phạm vi đã có của ManagementWorkProvider.
- Điểm danh vẫn theo buổi thực tế; buổi tương lai/hủy bị chặn, giáo viên dạy thay không được cấp quyền toàn lớp.
- Lớp có quy chế mặc định chỉ hiện Đánh giá theo quy chế và Kết quả chính thức. Lớp chưa có quy chế mặc định dùng Điểm theo bài kiểm tra và Kết quả chính thức.
- Nút Các cách đánh giá khác mở các màn cũ/thiết lập. Thu gọn trở lại cách mặc định đúng lớp. Link có examId/view cũ vẫn mở chính xác màn yêu cầu; không chuyển đổi hoặc cộng điểm cũ vào quy chế mới.
- Hướng dẫn phân biệt giáo viên nhập/gửi duyệt và quản lý thiết lập/duyệt/công bố. Trạng thái bảng điểm vẫn lấy từ API, không coi lỗi tải là bản nháp được sửa.

## Kiểm thử và chạy lại

```powershell
mvn -f finance-service/pom.xml test
node .\scripts\management\verify-ux456.cjs
$env:VITE_API_BASE_URL = '/api/v1'
npm --prefix ..\..\language-center-web-frontend run build
npm --prefix ..\..\language-center-web-frontend test
node .\scripts\management\verify-ux456-ui.cjs
node .\scripts\management\verify-ux123-ui.cjs
```

MySQL acceptance cần `language-center/finance-service:ux456`, stack local và tài khoản mẫu hiện có. Script sao chép đầy đủ DB, kiểm tra Auth/Finance thật, rồi dọn bản sao. UI dùng API giả lập và Chrome riêng, cổng localhost 18780/19255. Không chạy hai bản cùng script đồng thời.

Đã kiểm tra lọc trước khi phân trang, hơn 100 khoản, quyền chi nhánh, khoản hủy/ngoại tệ; giao diện có kiểm tra 390 px, xung đột lịch mới, bấm lặp, chọn lại khoản thu, link điểm cũ và các luồng tuyển sinh/thu phí trước đó. Các thao tác ghi UI chạy trên fixture; không coi đó là bằng chứng giao dịch production.

Bằng chứng: [tổng hợp](ux456/completion.json), [MySQL](ux456/integration.json), [UI](ux456/ui.json), [hồi quy UX1–UX3](ux456/admissions-regression.json), [đọc kiểm tra local](ux456/live.json), [Docker](ux456/docker.json).

Cập nhật Finance và web-admin cùng nhau; không xóa volume, không thay cấu hình provider. Web local: http://localhost:15173. UX7–UX8 còn là quản lý/phê duyệt và nghiệm thu khả năng sử dụng với người dùng thực tế. Chưa có nghiên cứu người dùng hoặc kiểm thử tải production trong phạm vi này.
