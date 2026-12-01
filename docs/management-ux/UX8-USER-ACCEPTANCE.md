# UX8 — Phiếu nghiệm thu với người dùng

Trạng thái: **Chưa thực hiện với người dùng thực tế**. Người chạy automation không điền thay kết quả quan sát. Thực hiện trên DB thử có backup hoặc bản sao; không thử ghi giao dịch mẫu vào dữ liệu vận hành.

Cho người thử mục tiêu bên dưới, không chỉ vị trí nút trước. Ghi điểm bắt đầu, kết thúc, số lần cần trợ giúp, bước bị lạc và lỗi dữ liệu/quyền nếu có. Thời gian mục tiêu chỉ được thống nhất sau một lượt thử ban đầu; không có số đo thực tế thì để trống.

| Vai trò | Mục tiêu thử | Kết quả mong đợi | Trạng thái |
|---|---|---|---|
| Staff | Tiếp nhận khách từ website đã chọn lớp | Không chọn lại hồ sơ/lớp không cần thiết; xem trước rồi xác nhận | Chưa thử |
| Staff | Tiếp nhận người chưa đủ đầu vào | Biết lưu hồ sơ trước, bổ sung đầu vào và quay lại đúng lớp | Chưa thử |
| Staff | Thu một phần học phí và xem lại phiếu | Đúng học viên/khoản thu, còn nợ chính xác, không thu lặp | Chưa thử |
| Staff | Bảo lưu rồi tiếp tục học | Hiểu ảnh hưởng đến lớp và việc học phí không tự hủy | Chưa thử |
| Admin | Mở lớp, thêm lịch tuần và kiểm tra buổi thực tế | Phân biệt lịch tuần với buổi có thể điểm danh; sửa được xung đột | Chưa thử |
| Teacher | Xác định buổi hôm nay, điểm danh và nhập điểm | Không phải hiểu cấu hình nâng cao, không mở tài chính | Chưa thử |
| Teacher | Bổ sung bảng điểm bị trả lại, gửi lại quản lý | Tìm được lý do, sửa đúng lớp/bài và gửi lại | Chưa thử |
| Admin | Từ tổng quan duyệt bảng điểm/tài liệu/ngoại lệ | Mở đúng đối tượng, kiểm tra trước khi quyết định | Chưa thử |
| Admin | So báo cáo của hai chi nhánh được giao | Nhận biết phạm vi, mở chi tiết đúng chi nhánh | Chưa thử |
| Superadmin | Kiểm tra nhân sự và phân công chi nhánh | Phân biệt hồ sơ, quyền đăng nhập và phân công giảng dạy | Chưa thử |
| Các role | Đổi chi nhánh, lỗi mạng rồi thử lại | Không hiển thị dữ liệu phạm vi cũ, không tạo bản ghi trùng | Chưa thử |

Mẫu ghi từng lượt:

```text
Người thử / role (không ghi mật khẩu):
Ngày / phiên bản / thiết bị:
Tình huống:
Thời gian bắt đầu / kết thúc:
Hoàn thành không trợ giúp / có trợ giúp / không hoàn thành:
Các bước khó hiểu và lời người thử:
Lỗi dữ liệu hoặc vượt quyền:
Ảnh minh họa đã che dữ liệu cá nhân:
Đề xuất sửa / mức ưu tiên / người xác nhận:
```

Điều kiện đề xuất để ký nghiệm thu: không còn lỗi sai tiền, mất dữ liệu, ghi trùng hoặc vượt quyền; các tình huống trọng tâm hoàn thành được; những điểm cần trợ giúp lặp lại có kế hoạch sửa và thử lại. Người phụ trách trung tâm xác nhận kết quả sau khi thử, không tự đánh dấu đạt chỉ vì tests chạy xanh.
