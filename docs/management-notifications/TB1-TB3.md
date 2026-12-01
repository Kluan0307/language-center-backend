> Cập nhật TB4–TB5: chuông, inbox và các nguồn sự kiện còn lại đã được triển khai. Xem [tài liệu mới](TB4-TB5.md); các mục “chưa triển khai” dưới đây ghi nhận thời điểm hoàn tất TB1–TB3.

# TB1–TB3 — Thông báo nhân sự và badge công việc

## TB1: Quy tắc đã chốt

Badge sidebar là **số công việc chưa xử lý**, không phải số thông báo chưa đọc. Mỗi Lead, yêu cầu, lớp, buổi hoặc khoản thu chỉ được tính một lần trong đúng nhóm của nó. Nhấn số mở hàng đợi dùng cùng truy vấn với số đếm; nhấn tên chức năng vẫn mở danh sách đầy đủ.

| Key / menu | Đơn vị đếm và điều kiện | Quyền |
|---|---|---|
| `leads` / Khách hàng tiềm năng | Lead NEW, hoặc Lead CONTACTED/CONSULTING vừa có tương tác cuối là WEBSITE_INQUIRY chưa được nhân viên tiếp nhận tiếp. Nhiều yêu cầu website của cùng Lead vẫn là một công việc. | Superadmin, Admin, Staff |
| `support` / Hỗ trợ học viên | Yêu cầu OPEN/IN_PROGRESS có tin công khai cuối từ STUDENT. Ghi chú nội bộ không làm mất việc chờ phản hồi. | Superadmin, Admin, Staff |
| `enrollment` / Đăng ký & xếp lớp | Ngoại lệ REQUESTED (quản lý), cộng đăng ký tính phí gốc có đồng bộ học phí PENDING/FAILED (vận hành). Không đếm lần nữa các đăng ký chuyển lớp dùng chung gốc. | Quản lý; Staff chỉ nhóm đồng bộ |
| `online` / Thanh toán trực tuyến | Đơn REVIEW_REQUIRED; không đếm lại đơn đã kết thúc chỉ vì còn mã kiểm tra lịch sử. | Superadmin, Admin, Staff; Staff theo dõi, không tự đối soát |
| `tuition` / Học phí & công nợ | Khoản chưa hủy, đã quá hạn theo ngày nghiệp vụ Việt Nam, số đã thu nhỏ hơn phải thu. | Superadmin, Admin, Staff |
| `documents` / Tài liệu | Tài liệu PENDING thuộc phạm vi duyệt. | Superadmin, Admin |
| `grades` / Bảng điểm | Chỉ phiên bản trạng thái mới nhất của mỗi lớp chưa đóng: SUBMITTED cho quản lý khác người gửi; REJECTED cho giáo viên chính của lớp. | Quản lý hoặc đúng giáo viên |
| `attendance` / Điểm danh | Buổi SCHEDULED đã đến ngày, lớp chưa đóng và còn roster có hiệu lực theo enrollment_periods. Giáo viên xét theo người dạy thực tế của buổi, gồm dạy thay. | Quản lý hoặc đúng giáo viên; không gắn badge xử lý cho Staff |
| `internal-support` / Thêm → Hỗ trợ | Ticket OPEN/IN_PROGRESS chưa có phản hồi hoặc phản hồi cuối từ người gửi. Ticket toàn hệ thống không có chi nhánh chỉ nằm trong phạm vi Superadmin. | Superadmin, Admin |

Thông báo chưa đọc được lưu **riêng từng tài khoản**. Đọc/đánh dấu tất cả đã đọc không sửa trạng thái nghiệp vụ. Công việc đã xong vẫn giữ thông báo lịch sử, với `actionable=false`.

Phạm vi mặc định: Superadmin toàn hệ thống; các role khác là chi nhánh đang làm việc. API hỗ trợ `branchId` hợp lệ hoặc `allAssigned=true` cho quản lý; không kết hợp hai tham số. Không lấy phạm vi quyền từ frontend. Giáo viên còn được lọc theo đúng lớp/buổi được giao.

## TB2: Backend

Migration thêm hai bảng, không sửa dữ liệu cũ: [V034](../migrations/V034__management_notifications.sql).

- `management_event_outbox`: sự kiện ghi trong cùng transaction nghiệp vụ; rollback không có thông báo. Source key duy nhất và id xác định để chống trùng.
- `management_notifications`: một bản cho từng người nhận, unique `(event_id, account_id)`, `read_at` độc lập.
- Worker xử lý tối đa 50 sự kiện mỗi lượt, mỗi sự kiện một transaction có row lock; lưu notification và đánh dấu DONE cùng transaction. Lỗi để lại PENDING để thử lại sau 5 giây; không gửi ra provider ngoài.
- Người nhận phải đang hoạt động và có quyền tại chi nhánh sự kiện. Không phát cho tài khoản hoặc phân công chi nhánh được tạo sau sự kiện. Khi đọc vẫn kiểm tra lại tài khoản, role, chi nhánh hiện hành và tài nguyên nguồn.
- Không backfill thông báo từ dữ liệu cũ. Badge vẫn tính backlog hiện tại.

**Nguồn đã nối trong TB2:** tạo Lead, yêu cầu tư vấn website (kể cả bổ sung vào Lead cũ), học viên tạo yêu cầu hỗ trợ/phản hồi lại. Các nguồn tài liệu, điểm, lịch, tài chính và hỗ trợ nội bộ sẽ nối sự kiện ở **TB5**. Badge của chúng đã đọc trạng thái thật ở TB3; chưa khẳng định chúng đã có thông báo inbox.

API qua Gateway hiện tại:

| Method / endpoint dưới `/api/v1/academic/management` | Công dụng |
|---|---|
| GET `/work-summary` | Số công việc theo menu trong phạm vi được phép |
| GET `/work-items?key=...&page=0&size=20` | Danh sách cùng điều kiện với badge; phân trang tối đa 100 |
| GET `/notifications?unreadOnly=false&page=0&size=20` | Inbox cá nhân, unread count và observedAt; có actionable |
| PUT `/notifications/{id}/read` | Đánh dấu thông báo của chính mình đã đọc; tài khoản khác nhận 404 |
| PUT `/notifications/read-all` | Body `{ "observedAt": "<mốc từ GET inbox>" }`; chỉ đánh dấu tới mốc đó trong phạm vi hiện tại |

Các API cùng nhận `branchId` hoặc `allAssigned` khi được phép. Không có tham số `accountId` cho người dùng tự chọn người nhận.

Worker mặc định bật. Có thể tắt khi kiểm thử bằng `MANAGEMENT_NOTIFICATIONS_JOBS_ENABLED=false`. Tắt worker không tắt số đếm công việc.

## TB3: Frontend

- Provider dùng chung cho toàn app, chỉ một chu kỳ tải số đếm mỗi 30 giây; ngừng tải khi tab ẩn, tải lại khi focus và sau thao tác ghi thành công (gộp sự kiện 250ms).
- Đổi tài khoản/role/chi nhánh/phân công hủy request cũ và không hiển thị dữ liệu phạm vi trước.
- Số 0 ẩn; trên 99 hiển thị `99+`; lỗi hiển thị `—` với giải thích, không giả thành 0.
- Badge riêng cạnh menu mở hàng đợi có phân trang; có nút về danh sách đầy đủ. Hỗ trợ nội bộ hiển thị ở menu Thêm và mục Hỗ trợ.
- Từ công việc mở đúng Lead, yêu cầu hỗ trợ, tài liệu, đăng ký, giao dịch, buổi hoặc lớp. Đề nghị ngoại lệ và ticket nội bộ có đường mở chi tiết theo id riêng.
- Mục Cần xử lý trên tổng quan dùng cùng định nghĩa và liên kết hàng đợi với badge. Cùng phạm vi thì dùng chung dữ liệu provider; phạm vi tổng hợp khác được tải riêng.
- **Chưa thêm chuông, popup hoặc trang inbox**: đó là TB4.

## Chạy và kiểm tra

Đã áp dụng V034 vào Docker local: sao lưu SQL riêng trong storage, xác minh dữ liệu của 100 bảng cũ không đổi và thêm hai bảng. Với database có sẵn khác, áp dụng V034 trước academic-service mới. Docker mới với volume rỗng tự chạy `deployment/docker/mysql/008-management-notifications.sql`. Migration chỉ CREATE TABLE IF NOT EXISTS; không xóa bảng hoặc tài khoản.

```powershell
mvn -f academic-service/pom.xml test
node .\scripts\management\verify-tb123.cjs
node .\scripts\management\verify-tb123-ui.cjs
```

Áp dụng migration có backup/đối chiếu trên Docker local: `node .\scripts\management\apply-tb123.cjs`. Đừng xóa volume để áp dụng migration.

Script MySQL cần image `language-center/academic-service:tb123` và stack local. Nó tạo bản sao DB, user hạn chế và container tạm, rồi dọn. Script UI cần frontend đã build với `VITE_API_BASE_URL=/api/v1`, Chrome và các cổng localhost 18776/19246 trống; chỉ ghi vào API fixture.

Bằng chứng: [MySQL và hai service thật](tb123-integration.json), [trình duyệt](tb123-ui.json), [tổng hợp](completion.json), [đọc kiểm tra bốn role local](live/after-live.json). Không coi fixture UI là nghiệm thu ghi dữ liệu thật.

## Tiếp theo

- **TB4:** chuông Topbar, popup, trang inbox và thao tác đọc.
- **TB5:** nối các sự kiện còn lại, xử lý thông báo đích đã hoàn tất/thu hồi quyền, tinh chỉnh bộ lọc phạm vi.
- **TB6:** nghiệm thu xuyên các nguồn sự kiện, nhiều người xử lý đồng thời, reconnect và hiệu năng.
