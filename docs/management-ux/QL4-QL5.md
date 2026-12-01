# QL4–QL5: Lớp, lịch, điểm danh và bảng điểm

Đã cập nhật web quản lý và container `web-admin` local. Không đổi schema, điểm đã lưu, phân quyền backend hoặc cấu hình thanh toán. [QL6 đã đạt kiểm tra xuyên service trên database tạm](QL6.md).

## QL4 — Nối các công việc giảng dạy

| Điểm bắt đầu | Cách sử dụng sau cập nhật |
|---|---|
| Hồ sơ lớp | **Chọn buổi điểm danh** mở lịch đúng lớp và chi nhánh. **Bảng điểm** mở lớp đã chọn. Bài kiểm tra, tài liệu, sửa lớp được gom vào menu phụ. |
| Bước tiếp theo của lớp | Kiểm tra số buổi thực tế qua API. Nếu chưa có, hướng dẫn quản lý chuẩn bị lịch; nếu đã có, hướng dẫn chọn đúng buổi, gồm học bù và dạy thay. Lịch tuần mẫu trống không đồng nghĩa chưa có buổi thực tế. |
| Điểm danh từ sidebar | Bắt đầu bằng **Chọn buổi để điểm danh**. Giáo viên đi tới lịch dạy cá nhân; role vận hành đi tới lịch học. Lịch sử/tổng hợp theo lớp có lối riêng; đường cũ theo lớp/ngày vẫn truy cập được. |
| Điểm danh một buổi | Giữ `sessionId`, kiểm tra thay đổi chưa lưu khi quay lại/tải lại, chặn gửi trùng trong lúc lưu. Chỉ báo đã ghi nhận khi có dữ liệu đã lưu; sửa lại sẽ báo chưa lưu. |
| Sau điểm danh | Có **Mở bảng điểm lớp** khi backend cho phép xem lịch sử toàn lớp và role được phép xem điểm. Giáo viên chỉ dạy thay một buổi và STAFF không có nút này. |
| Bảng điểm | Lớp có quy chế mặc định mở **Đánh giá theo quy chế**; lớp chưa có giữ bảng theo bài kiểm tra. Link có `examId` vẫn mở điểm cũ; tab cũ có nhãn riêng. Không chuyển đổi điểm hoặc gán quy chế tự động. |
| Nhập kết quả | Chờ xác minh trạng thái thực từ API. Chỉ bản nháp/đã trả lại cho chỉnh; lỗi tải hoặc đang duyệt/đã công bố không mặc định là bản nháp. Có nút xem trạng thái duyệt. Bài tương lai giải thích chưa đến ngày đánh giá. |
| Tải lại bảng điểm | Tải lại cả quy chế, bài đánh giá và trạng thái tổng hợp đang mở. Không chỉ tải bảng điểm cũ. |

Buổi tương lai chưa mở điểm danh; buổi hủy không nhận điểm danh. Quyền sửa buổi, sửa điểm danh, duyệt/công bố và phạm vi chi nhánh vẫn do backend quyết định.

## QL5 — Chuẩn hóa thao tác và ngữ cảnh

- Đường lớp → lịch/điểm/tài liệu mang `classId` và `branchId`; đường buổi → hồ sơ lớp giữ chi nhánh.
- Nút quay lại ghi rõ tổng quan, lớp học, lịch dạy, học viên… theo trang nguồn, giữ bộ lọc và giới hạn URL nội bộ.
- Chọn bài kiểm tra cũ giữ `returnTo` và các tham số ngữ cảnh; đổi lớp/chi nhánh bỏ lựa chọn bài/tab của lớp trước.
- Header phân biệt phạm vi danh sách với chi nhánh đang làm việc khi ADMIN xem chi nhánh khác được phân công. Không tự đổi chi nhánh tài khoản hay mở thêm quyền.
- Hàng đợi giao dịch dùng nhãn **Đối soát giao dịch** cho quản lý, **Xem giao dịch cần kiểm tra** cho STAFF. Dùng số liệu/API đã có.
- Các thao tác ít dùng trong hồ sơ lớp được gom cùng menu hiện có; thao tác chính giữ hiển thị trực tiếp.

## Xác minh

- Build production (TypeScript + Vite) đạt; còn cảnh báo kích thước bundle của dự án.
- 139 kiểm thử frontend đạt, gồm chọn bảng điểm, liên kết lớp/chi nhánh, chặn phạm vi không được phân công, nhãn quay lại và buổi tương lai/hủy.
- 22 tình huống Chrome cho QL4–QL5: [kết quả](ql45/ui-acceptance.json). Kiểm tra buổi thực tế, lớp chưa có buổi, bảng điểm cũ/mới, lỗi API, trạng thái chờ duyệt, quyền dạy thay, STAFF, giữ ngữ cảnh, xác nhận bỏ thay đổi và chặn lưu trùng. Có kiểm tra màn hình 390px.
- 22 tình huống tuyển sinh/ghi danh/thu phí QL1–QL3 chạy lại đạt. Các form ghi trong kiểm thử trình duyệt chỉ dùng API giả lập cô lập.
- Container quản lý healthy, image đang chạy khớp image vừa build, `http://localhost:15173` trả HTTP 200. Chỉ cập nhật `web-admin`.
- Kiểm tra đọc trên local với bốn role: [báo cáo](ql45/after-live.json). Đăng nhập tạo phiên xác thực bình thường; không gửi form nghiệp vụ thật.

Chạy lại kiểm thử từ backend:

```powershell
node .\scripts\management\verify-ql45.cjs
node .\scripts\management\verify-ql123.cjs
node .\scripts\management\audit-ql45.cjs
```

Hai script verify cần frontend đã build với `VITE_API_BASE_URL=/api/v1`, Chrome và các cổng localhost 18772/18773, 19240/19241 trống. Script audit đọc web Docker 15173 bằng tài khoản local có sẵn; không dùng nó với môi trường production.

## Nghiệm thu tiếp nối — QL6

[Đã chạy QL6](QL6.md) qua Auth, Academic, Finance và Teaching thật trên database bản sao: tiếp nhận → đầu vào → ghi danh → học phí/phiếu thu → lịch → điểm danh → nhập/duyệt/công bố điểm → hoàn thành học vụ → đóng lớp. Đối chiếu số học viên, sĩ số, thời lượng, công nợ, doanh thu và quyền từng role/chi nhánh. Kiểm tra đảo phiếu và gửi lại request; dữ liệu nguồn không đổi. Fixture trình duyệt QL1–QL5 và kiểm thử API/SQL QL6 là hai loại bằng chứng riêng.
