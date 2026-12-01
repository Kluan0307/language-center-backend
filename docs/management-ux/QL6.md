# QL6 — Nghiệm thu luồng quản lý xuyên service

**Đã đạt 15 nhóm kiểm tra xuyên service**, gồm hoàn thành đăng ký và đóng lớp. Kết quả nguồn của 18 bảng nghiệp vụ không đổi; tài nguyên nghiệm thu đã dọn. Không cần sửa logic backend sau bộ kiểm tra này. Các giới hạn về provider, tải và thao tác trình duyệt được nêu cuối tài liệu.

## Phạm vi

Chạy Auth, Academic, Teaching và Finance thật, dùng các image Docker local hiện tại. Database nghiệm thu là một bản sao nhất quán của `language_center_db`; các dữ liệu phát sinh được ghi vào bản sao, không vào database nguồn. Không dùng phản hồi API giả lập cho luồng này.

[Kết quả lần chạy gần nhất](ql6/integration.json) là nguồn xác nhận trạng thái, các bước đạt và việc dọn tài nguyên. Bằng chứng UI của QL1–QL5 vẫn nằm trong [QL1–QL3](QL1-QL3.md) và [QL4–QL5](QL4-QL5.md).

## Các tiêu chí nghiệm thu

| Luồng | Điều cần đối chiếu |
|---|---|
| Đăng nhập | Superadmin, admin quản lý chi nhánh, admin ngoài phạm vi, staff và teacher đăng nhập vào Auth bản sao. |
| Chuẩn bị lớp | Lớp mới tham chiếu khóa học, giáo viên, phòng, chi nhánh thật trong bản sao. Có chính sách đầu vào và kế hoạch 60 phút. |
| Tiếp nhận | Lead chọn lớp nhưng thiếu đánh giá không được ghi danh; xác nhận thất bại không tạo hồ sơ dở dang. |
| Hồ sơ trước | Chỉ lưu hồ sơ không sinh đăng ký/học phí; gửi lại cùng request trả về đúng kết quả cũ. Số học viên trong SQL và báo cáo tăng đúng một. |
| Đầu vào | Đánh giá nháp chưa có hiệu lực. Sau xác nhận, đúng chương trình/trình độ mới được ghi danh. |
| Ghi danh | Sĩ số tăng một; ghi danh trùng bị chặn; Academic gọi Finance sinh đúng một khoản học phí gắn với đăng ký. |
| Thu phí | Thu một phần làm giảm đúng công nợ; gửi lại request chỉ có một phiếu; đổi nội dung cùng request bị chặn. |
| Đảo phiếu | STAFF không được đảo; quản lý được đảo với lý do và version hiện hành. Gửi lại không đảo hai lần; công nợ trở lại đúng giá trị. |
| Đối chiếu tài chính | Thu đủ bằng phiếu thay thế; số dư bằng 0. Tổng thu trừ đảo phiếu trong SQL phải khớp học phí và thay đổi doanh thu/công nợ trên API thống kê. |
| Phân quyền | Teacher không truy cập tài chính, admin ngoài chi nhánh không đọc lớp/khoản thu, STAFF không mở API bảng điểm. |
| Lịch và điểm danh | Chọn buổi thực tế của lớp, roster theo ngày học khớp đăng ký. Gửi lại cùng điểm danh không sinh bản ghi trùng; sửa sai quyền hoặc version bị chặn. |
| Thời lượng | Buổi hoàn tất khớp 60 phút đã dạy và đủ điều kiện thời lượng. |
| Điểm | Mỗi bài nội bộ thuộc một thành phần quy chế. Các thành phần hợp lệ tính ra kết quả; giáo viên gửi duyệt, quản lý duyệt/công bố. Bản công bố khóa ghi điểm. |
| Hoàn thành | Chốt kết quả đúng enrollment, gửi lại không chốt hai lần. Academic hoàn thành đăng ký bằng đúng id/revision kết quả; công nợ không thay đổi. |
| Đóng lớp | Chỉ quản lý đóng lớp sau khi đã đủ thời lượng và có kết quả xác minh; gửi lại cùng request không tăng revision lần nữa. |

## Cách chạy lại

Từ thư mục backend chứa `compose.yaml`, khi Docker và stack local đang chạy:

```powershell
node .\scripts\management\verify-ql6.cjs
```

Script dùng các tài khoản dữ liệu local có sẵn (`superadmin`, `admin1`, `admin2`, `staff1`, `teacher1`, mật khẩu demo hiện tại). Nếu bộ dữ liệu đã đổi tài khoản/quan hệ, cần cập nhật dữ liệu nghiệm thu tương ứng; không tự đặt lại tài khoản nguồn.

Script tạo:

- Database `lc_dck6_restore_<timestamp>` và user chỉ có quyền DML trên database đó.
- Network/container có label `lc.acceptance=ql6`, cổng ngẫu nhiên chỉ bind `127.0.0.1`.
- JWT riêng, URL các service trỏ vào stack tạm. Tắt VNPAY, push và các job gửi thông báo/thanh toán.
- Kết quả công khai ở `docs/management-ux/ql6/integration.json`; log chẩn đoán ở `storage/ql6-<timestamp>` đã được gitignore.

Khi xong hoặc gặp lỗi, script dừng/xóa container tạm, tháo network tạm khỏi MySQL, xóa network/database/user nghiệm thu. Trước và sau chạy, đối chiếu SHA-256 dữ liệu của 18 bảng nghiệp vụ được ghi rõ trong báo cáo. Đây không phải dấu vân tay tất cả các bảng kỹ thuật của hệ thống.

Nếu tiến trình bị tắt cưỡng bức, lấy timestamp từ tên container/log và dọn đúng lần chạy:

```powershell
node .\scripts\management\cleanup-ql6.cjs <timestamp>
```

Lệnh dọn kiểm tra timestamp, tên và label tài nguyên; không nhận tên database nguồn làm đối số. Không dùng `docker compose down -v` để dọn nghiệm thu.

## Giới hạn

- Bộ này kiểm tra giao dịch và liên kết service thật trên dữ liệu tạm. Không thu tiền hay ghi điểm cho học viên đang vận hành.
- Nhánh mất phản hồi được xác minh bằng gửi lại cùng request sau khi backend đã ghi nhận; không mô phỏng mất mạng ở mọi thời điểm của distributed transaction.
- VNPAY qua ngân hàng, IPN/ngrok Internet, push điện thoại và đo tải đồng thời cần các đợt kiểm thử riêng. QL6 không tự mở tunnel hoặc gửi dữ liệu ra provider.
- Các thao tác ghi UI dùng fixture đã kiểm ở QL1–QL5; nghiệm thu QL6 này tập trung API, database và liên kết service. Không đồng nhất nó với kiểm thử toàn bộ thao tác trình duyệt trên backend thật.
