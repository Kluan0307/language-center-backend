# TB6 — Nghiệm thu thông báo quản lý

TB6 kiểm tra xử lý đồng thời, phát lại sau gián đoạn, quyền hiện tại, phục hồi kết nối và hiệu năng local. Các lần ghi nghiệm thu chạy trong bản sao MySQL dùng một lần, không chèn dữ liệu thử vào database đang sử dụng.

## Cập nhật

- Chuông và badge sidebar tải lại khi trình duyệt phát sự kiện `online`.
- Trang thông báo đang mở tự tải lại mỗi 30 giây, khi trở lại tab, focus, có kết nối trở lại hoặc có thao tác đọc. Không cần mở lại trang.
- Tab ẩn không phát yêu cầu tải thông báo/badge từ những tác nhân trên. Trở lại tab sẽ tải dữ liệu mới.
- Danh sách được tạo lại theo tài khoản, role, chi nhánh và tập phân công. Không giữ dữ liệu thuộc quyền trước đó khi quyền thay đổi trong phiên.
- Phản hồi của thao tác cũ sau khi đổi chi nhánh không dẫn người dùng về đối tượng chi nhánh trước.

Không thêm Redis hoặc SSE. Số đếm vẫn lấy từ trạng thái nghiệp vụ hiện tại; chỉ nên thêm cache khi số đo yêu cầu và có cơ chế vô hiệu hóa phù hợp với quyền.

## Backend thật

`scripts/management/verify-tb6.cjs` tạo một Auth và hai Academic trên cùng database sao chép. Cả hai worker outbox hoạt động; các nhà cung cấp bên ngoài bị tắt.

1. Tạo 20 lead qua HTTP đồng thời; kiểm tra phát đủ và không trùng người nhận.
2. Đọc cùng thông báo 12 lần qua hai replica; không đổi trạng thái chưa đọc của người khác.
3. Hai người xử lý cùng phiên bản lead: một thành công, một xung đột 409; phiên bản chỉ tăng một.
4. Tám thao tác đọc tất cả dùng cùng mốc quan sát; thông báo đến sau vẫn chưa đọc.
5. Dừng instance chính và phát lại sự kiện qua worker còn lại; không tạo bản sao, sau đó khởi động lại instance chính.
6. Thu hồi phân công: JWT đang có không còn đọc/đánh dấu được chi nhánh đó.
7. Đối tượng chuyển chi nhánh: thông báo cũ không làm lộ dữ liệu nguồn mới.
8. Số đếm khớp danh sách hàng đợi của bốn role sau các thao tác đồng thời.
9. Từ chối vượt phạm vi, phân trang âm và kích thước trang quá giới hạn.
10. Bổ sung 10.000 thông báo cho một người nhận trong bản sao; đo 120 request, đồng thời 8, qua hai Academic, mỗi pool DB tối đa 3 kết nối.
11. Hai trang liền nhau không lặp id khi dữ liệu ổn định.

Benchmark gồm danh sách, chưa đọc, cần xử lý, trang sâu và số đếm công việc; có năm request làm nóng. Mục tiêu local đặt trước: p95 chung dưới 2.000 ms. Số đo bao gồm HTTP, xác thực qua Auth và MySQL; xem từng nhóm trong báo cáo. Không suy diễn thành SLA production.

## Trình duyệt

`scripts/management/verify-tb6-ui.cjs` dùng frontend đã build, Chrome và API giả lập riêng. Ngoài hồi quy TB4–TB5, kiểm tra lỗi dịch vụ rồi phục hồi, chu kỳ 30 giây thật, số request polling, tab ẩn/trở lại, đổi role trong phiên và chọn chi nhánh khi request cũ còn đang chờ. Bố cục cũng được kiểm tra ở 390 px.

Mất kết nối được mô phỏng bằng HTTP 503 và sự kiện online; trạng thái tab được mô phỏng để kiểm tra hành vi ứng dụng. Không coi đây là thử mất mạng vật lý nhiều giờ hoặc bằng chứng phân quyền backend thật.

## Chạy lại

Giữ Docker Desktop và stack local đang chạy. Cần tài khoản mẫu sẵn có: superadmin, admin1, admin2, staff1, teacher1.

```powershell
node .\scripts\management\verify-tb6.cjs
$env:VITE_API_BASE_URL = '/api/v1'
npm --prefix ..\..\language-center-web-frontend run build
node .\scripts\management\verify-tb6-ui.cjs
```

Không chạy hai bản của cùng script đồng thời. UI cần localhost 18778/19250 trống. Backend chọn cổng loopback ngẫu nhiên. Nếu bị ngắt, dùng `scripts/management/cleanup-ql6.cjs <timestamp>` với timestamp trong tên container nghiệm thu. Helper kiểm tra tên/nhãn trước khi xóa.

Không cần migration mới cho TB6. Build và chạy lại web-admin; backend vẫn cần V034–V035.

## Bằng chứng và giới hạn

- [Tổng hợp](tb6/completion.json)
- [Hai worker, MySQL và số đo tải](tb6/integration.json)
- [Trình duyệt](tb6/ui.json)
- [Bốn role trên stack local](tb6/live.json)
- [Docker local](tb6/docker.json)

Đây là nghiệm thu local có giới hạn. Chưa đo tải production kéo dài, hàng giờ mất mạng vật lý hoặc nhà cung cấp email/push/VNPAY. Benchmark tập trung nhóm lead để đo đường đọc inbox lớn, không đại diện cho phân bố của mọi loại sự kiện. Trước production cần chạy lại trên máy và dữ liệu đại diện.
