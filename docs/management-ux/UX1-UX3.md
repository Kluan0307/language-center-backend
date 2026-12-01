# UX1–UX3 — Thao tác, tuyển sinh và hồ sơ học viên

## UX1: Thao tác và thuật ngữ

- Các màn tuyển sinh dùng “khách hàng”, “tư vấn”, “tiếp nhận” thay nhãn Lead trong thao tác thường ngày. Nhãn lỗi đồng bộ học phí không yêu cầu nhân viên hiểu tên service Finance.
- Trong chi tiết khách hàng, một hành động chính phù hợp trạng thái được đưa ra trực tiếp; menu giữ các thao tác phụ. Không lặp lại nút Xem ngay trong màn đã xem chi tiết.
- Hai nút cùng dẫn tới lịch lớp được gộp thành đường Chọn buổi điểm danh; giữ classId, branchId và đường quay lại.
- Các hành động học vụ được đặt theo mục đích, không yêu cầu chọn từ dropdown trạng thái chung.

## UX2: Tư vấn → tiếp nhận → đăng ký → học phí

| Hiện trạng | Hành động chính |
|---|---|
| Khách hàng mới | Chăm sóc khách hàng |
| Đã liên hệ/đang tư vấn | Tiếp nhận học viên |
| Lần tiếp nhận chưa rõ kết quả | Kiểm tra tiếp nhận |
| Đã chuyển thành học viên | Xem hồ sơ học viên |
| Không tiềm năng | Cập nhật chăm sóc khi có nhu cầu trở lại |

Wizard tiếp nhận giữ ba bước Hồ sơ → Đăng ký → Xác nhận, bổ sung hướng dẫn ngắn ở từng bước. Khóa/lớp mong muốn tiếp tục được điền sẵn; lớp không còn phù hợp phải được chọn lại, không tự thay bằng lớp khác. Hồ sơ tương tự, lý do và xác nhận vẫn được kiểm tra trước khi ghi.

Thiếu đầu vào: lưu hồ sơ trước → bổ sung đánh giá → tiếp tục đăng ký với học viên/lớp đã chọn. Sau ghi danh: mở đúng khoản học phí theo đăng ký tính phí gốc. Xác nhận tiếp nhận không đồng nghĩa thu tiền. Các API kiểm tra và quyết định đầu vào hiện có vẫn quyết định cuối cùng.

## UX3: Tổng quan và vòng đời học viên

- Tổng quan hồ sơ hiển thị lớp đang học, đăng ký bảo lưu, tổng còn phải đóng, tiền đóng vượt và số khoản quá hạn.
- Tùy tình trạng, gợi ý đăng ký lớp, xem đăng ký đang học, quản lý bảo lưu hoặc cập nhật tình trạng hồ sơ.
- Bỏ lớp tab Tổng quan lồng Tổng quan. Học tập được nhóm dưới Lớp học & kết quả; giữ các khóa tab/đường dẫn cũ để liên kết đánh giá đầu vào tiếp tục hoạt động.
- Chọn Đăng ký lớp từ hồ sơ mở luôn form và giữ mã học viên, chi nhánh. Chi tiết đăng ký giữ đường quay lại sau thao tác.
- Chỉ hiển thị hành động phù hợp trạng thái thực được tải lại trước khi mở form.

| Đăng ký | Hành động |
|---|---|
| Đang học | Bảo lưu, chuyển lớp, ngừng học lớp này |
| Bảo lưu | Tiếp tục học, đổi ngày dự kiến trở lại, chuyển lớp, ngừng học lớp này |
| Đã kết thúc/chuyển lớp | Xem lịch sử và học phí; không đưa nút sửa vòng đời cũ |

Luồng thay đổi: chọn mục đích → nhập thông tin/lý do → kiểm tra ảnh hưởng → xác nhận. Chỉ lần xác nhận cuối mới gửi API ghi. Tiếp tục học và chuyển lớp vẫn kiểm tra đầu vào/sĩ số/lịch qua API. Chuyển lớp giữ học phí gốc; bảo lưu/ngừng lớp không tự hủy học phí, hoàn tiền hoặc ngừng các lớp khác. Hoàn thành học vụ vẫn dùng kết quả chính thức hiện có.

Khi không xác định được kết quả lưu, chặn gửi thao tác mới và cho kiểm tra kết quả/đóng để kiểm tra sau. Việc khôi phục không được lấy bất kỳ đăng ký Đang học nào làm bằng chứng đã bảo lưu thành công. Đối chiếu trạng thái, phiên bản, ngày dự kiến hoặc đăng ký chuyển đến cùng gốc tính phí.

Đổi tình trạng hồ sơ: tải dữ liệu mới, chỉ rõ các đăng ký cần xử lý trước. Không cho tạm ngừng/hoàn thành hồ sơ còn lớp đang học; hoàn thành hồ sơ cũng cần xử lý đăng ký bảo lưu. Backend vẫn kiểm tra lại toàn bộ điều kiện và phiên bản tại lúc lưu.

## API tổng hợp công nợ mới

`GET /api/v1/finance/tuitions/student-summary?studentId=...&branchId=...`

Role được phép: SUPER_ADMIN, ADMIN, STAFF. Kiểm tra học viên có tồn tại, thuộc đúng chi nhánh và phạm vi hiện tại trước khi tính tiền. Tổng hợp toàn bộ khoản học phí phù hợp, độc lập phân trang; loại khoản hủy. Còn nợ và tiền đóng vượt được tính riêng từng khoản rồi cộng, không tự bù giữa các khoản. Nếu có đơn vị tiền không phải VND, trả `complete=false` và các tổng tiền null; UI hiển thị chưa xác định. Lỗi tải không hiện thành 0.

Không cần migration. Cập nhật Finance cùng web quản lý để sử dụng tổng quan mới. Giữ nguyên cấu hình database, nhà cung cấp thanh toán và dữ liệu hiện có.

## Kiểm chứng

```powershell
mvn -f finance-service/pom.xml test
node .\scripts\management\verify-ux123.cjs
$env:VITE_API_BASE_URL = '/api/v1'
npm --prefix ..\..\language-center-web-frontend run build
npm --prefix ..\..\language-center-web-frontend test
node .\scripts\management\verify-ux123-ui.cjs
```

MySQL acceptance cần image `language-center/finance-service:ux123`, stack local và các tài khoản mẫu hiện có. Script dùng bản sao đầy đủ DB, tắt provider, chèn hơn 100 khoản vào bản sao rồi dọn. UI dùng frontend dist và API giả lập localhost 18779, Chrome 19253. Không chạy trùng cùng script.

Bằng chứng: [MySQL/phân quyền](ux123/integration.json), [giao diện](ux123/ui.json), [tổng hợp](ux123/completion.json), [đọc kiểm tra local](ux123/live.json).

UX4–UX8 còn là các giai đoạn tiếp theo: hợp nhất trải nghiệm tài chính sâu hơn; chuẩn bị lớp/lịch; không gian giáo viên/bảng điểm; quản lý/phê duyệt; nghiệm thu khả năng sử dụng với người dùng. Các kiểm thử tự động ở đây không thay cho quan sát người dùng thực tế.
