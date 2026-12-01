# UX7–UX8 — Công việc quản lý và nghiệm thu hành trình

## UX7: Quản lý và phê duyệt

Tổng quan quản lý hiển thị đủ chín hàng đợi đã có thay vì chỉ bốn nhóm cũ:

| Nhóm | Công việc |
|---|---|
| Duyệt và xác nhận | Bảng điểm gửi duyệt; tài liệu chờ duyệt hoặc tài liệu của mình bị trả lại |
| Vận hành và hỗ trợ | Ngoại lệ đầu vào/đồng bộ học phí; khách hàng cần tiếp nhận; hỗ trợ học viên; điểm danh; hỗ trợ nội bộ |
| Tài chính cần theo dõi | Khoản quá hạn; giao dịch cần kiểm tra |

Staff chỉ có các hàng đợi vận hành/tài chính được phép; không thêm phê duyệt bảng điểm/tài liệu, ngoại lệ hoặc xử lý ticket quản lý. Giáo viên tiếp tục dùng tổng quan giảng dạy UX6. Các số đếm và danh sách dùng chung API hiện có, không suy ra từ số thông báo chưa đọc. Lỗi tải hiện trạng thái chưa xác định, không biến thành 0.

Mỗi dòng hàng đợi giải thích hành động tiếp theo: kiểm tra đầu vào trước khi duyệt ngoại lệ, đồng bộ học phí thay vì ghi danh lại, đối soát dựa trên bằng chứng, bổ sung tài liệu bị trả lại. Bảng điểm SUBMITTED mở thẳng Tổng hợp & công bố của đúng lớp; bảng bị trả lại vẫn dẫn tới nhập kết quả. Không có thao tác tự duyệt hoặc thay đổi dữ liệu khi mở hàng đợi.

Dashboard đưa chi nhánh đang xem vào liên kết. Reports chấp nhận chi nhánh khác mà admin được phân công, thay vì luôn quay về chi nhánh đang làm việc. Từ báo cáo có đường tra cứu học viên/lớp/khách hàng; bảng so sánh chi nhánh mở đúng báo cáo chi nhánh. Tài chính dẫn tới khoản quá hạn, giao dịch cần kiểm tra và phiếu thu.

Danh sách học viên/lớp/phiếu thu chưa hỗ trợ phạm vi tổng hợp của admin thì không tạo link giả giữ allAssigned. Người dùng chọn chi nhánh cụ thể để tra cứu. Hàng đợi và khách hàng hỗ trợ tổng hợp vẫn giữ allAssigned. Các liên kết tra cứu không giả vờ áp dụng khoảng ngày báo cáo; có giải thích rõ hiện trạng và khoảng kỳ thu.

Tài khoản và trang nhân sự có hướng dẫn ngắn: hồ sơ chuyên môn/công việc và quyền đăng nhập là hai phần khác nhau. Khóa tài khoản không tự chuyển lịch, lớp hoặc phân công nhân sự. Không thay quy tắc backend và không tự xử lý phân công khi khóa người dùng.

## UX8: Phần đã thực hiện

- Build frontend và chạy toàn bộ unit tests, gồm ma trận hàng đợi theo role và link phạm vi.
- Trình duyệt giả lập kiểm tra dashboard quản lý/staff, link duyệt đúng bảng điểm, báo cáo chi nhánh được giao, phạm vi tổng hợp, lỗi API, hàng đợi, bố cục di động.
- Chạy lại các kịch bản tuyển sinh → ghi danh → thu phí, bảo lưu/tiếp tục học, chuẩn bị lớp, lịch/điểm danh, bảng điểm. Các thao tác ghi trong UI dùng API fixture riêng.
- Chạy Auth/Academic/Finance/Teaching thật trên cùng bản sao đầy đủ MySQL: tiếp nhận → đầu vào → đăng ký → thu một phần → đảo phiếu → thu đủ → báo cáo → điểm danh → nhập/gửi/trả lại/gửi lại/duyệt/công bố điểm → kết quả chính thức → hoàn thành → đóng lớp. Có kiểm tra tài liệu, hỗ trợ riêng và thông báo. Đối chiếu SQL và số liệu; dọn dữ liệu/container tạm.
- Đọc kiểm tra bản Docker local bằng bốn role; không gửi form nghiệp vụ vào database đang sử dụng.

Không cần migration. Chỉ build và chạy lại web-admin cho UX7. Backend hiện có và dữ liệu giữ nguyên. Tài liệu và README ghi rõ bằng chứng riêng giữa API thật và UI giả lập.

## Chạy kiểm tra lại

```powershell
$env:VITE_API_BASE_URL = '/api/v1'
npm --prefix ..\..\language-center-web-frontend run build
npm --prefix ..\..\language-center-web-frontend test
node .\scripts\management\verify-ux78-ui.cjs
node .\scripts\management\verify-ux123-ui.cjs
node .\scripts\management\verify-ux456-ui.cjs
node .\scripts\management\verify-ux78.cjs
```

UI cần Chrome, bản dist cấu hình API tương đối và các cổng riêng của từng script còn trống; UX78 dùng localhost 18781/19257. Chạy từng bản script một. API thật cần stack Docker local và tài khoản mẫu hiện có; tạo database sao chép và user hạn chế, không gọi provider bên ngoài. Script dùng image của các container hiện đang chạy để kiểm tra bản local thực tế.

## Bằng chứng

- [Tổng hợp](ux78/completion.json)
- [Liên thông bốn service và MySQL](ux78/integration.json)
- [Dashboard, hàng đợi và báo cáo](ux78/ui.json)
- [Hồi quy tuyển sinh/tài chính](ux78/admissions-regression.json)
- [Hồi quy lớp/lịch/giảng dạy](ux78/teaching-regression.json)
- [Bốn role local](ux78/live.json)
- [Docker và quyền API](ux78/docker.json)
- [Kịch bản nghiệm thu với người dùng](UX8-USER-ACCEPTANCE.md)

## Giới hạn nghiệm thu

Chưa tổ chức quan sát người dùng thật và chưa đo thời gian thao tác hay mức hài lòng. Kết quả tự động/agent walkthrough không thay thế nghiên cứu khả năng sử dụng. Phần kỹ thuật UX7–UX8 được kiểm tra trong phạm vi local; thử người dùng thực tế là bước chờ thực hiện theo biểu mẫu riêng. Không suy ra SLA production hoặc xác nhận thanh toán/email/push bên ngoài từ các phép thử này.
