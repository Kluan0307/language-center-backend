> Cập nhật TB6: đã bổ sung phục hồi kết nối và nghiệm thu đồng thời/tải local. Xem [kết quả TB6](TB6.md); phần kế tiếp ở cuối tài liệu này ghi nhận thời điểm TB4–TB5.

# TB4–TB5: Chuông thông báo và các nguồn nghiệp vụ

TB4 bổ sung chuông ở đầu trang quản lý, popup năm thông báo gần nhất và trang `/notifications`. TB5 nối các nguồn sự kiện giữa Auth, Academic, Teaching và Finance. Không bổ sung email hoặc push di động trong phạm vi này.

## Sử dụng

- Chuông hiển thị số chưa đọc trong phạm vi đang làm việc; popup có nút xem tất cả và đánh dấu đã đọc.
- Trang thông báo có phân trang, lọc tất cả/chưa đọc/cần xử lý và chọn phạm vi theo quyền chi nhánh.
- Mở thông báo dẫn đến đúng hồ sơ, đăng ký, giao dịch, tài liệu, bảng điểm, buổi học hoặc yêu cầu hỗ trợ. Các liên kết giữ đường quay lại.
- Mở popup không tự đánh dấu đã đọc. Đọc thông báo không hoàn tất công việc và không làm giảm badge sidebar.
- Khi nghiệp vụ đã hoàn tất, thông báo vẫn là lịch sử với nhãn thông tin/đã xử lý. Quyền bị thu hồi hoặc đối tượng bị xóa thì thông báo không còn được trả về.
- Lỗi tải hiển thị trạng thái chưa cập nhật, không thay bằng số 0. Đổi tài khoản, chi nhánh hoặc phân công sẽ hủy dữ liệu cũ.

## Nguồn thông báo

| Nguồn | Người nhận trong phạm vi được phép |
|---|---|
| Lead mới; học viên gửi hỗ trợ | Superadmin, admin, staff |
| Đề nghị ngoại lệ đầu vào | Superadmin, admin |
| Kết quả ngoại lệ | Người đề nghị |
| Lỗi đồng bộ học phí | Superadmin, admin, staff |
| Giao dịch cần đối soát; học phí quá hạn | Superadmin, admin, staff |
| Tài liệu chờ duyệt | Superadmin, admin |
| Tài liệu được duyệt/trả lại | Người tải tài liệu |
| Bảng điểm gửi duyệt | Superadmin, admin, trừ chính người gửi |
| Bảng điểm bị trả lại | Giáo viên hiện phụ trách lớp |
| Buổi học thay đổi; buổi đến ngày cần điểm danh | Superadmin, admin và giáo viên thực tế được phân công buổi |
| Hỗ trợ nội bộ chờ phản hồi | Superadmin, admin; ticket toàn hệ thống chỉ superadmin |
| Quản lý phản hồi hỗ trợ nội bộ | Chủ ticket |

Một giáo viên dạy thay chỉ được dẫn vào buổi được phân công; thông báo không cấp thêm quyền xem cả lớp. Ticket hỗ trợ cá nhân toàn hệ thống không bị phát cho tài khoản khác.

Hàng đợi giao dịch cần kiểm tra bao gồm `REVIEW_REQUIRED` hoặc `review_code` chưa được xử lý. Giao dịch đã thu tiền nhưng còn xung đột đối soát vẫn cần được quản lý xem xét. Giáo viên cũng thấy tài liệu của mình bị trả lại trong hàng đợi tài liệu.

## Backend và API

Sự kiện được ghi vào outbox trong cùng transaction nghiệp vụ. Academic phát tới người nhận mỗi 5 giây, khóa từng sự kiện và dùng định danh người nhận ổn định để chống phát trùng. Mọi lần đọc/đánh dấu đọc đều kiểm tra lại tài khoản, role, phân công hiện tại và đối tượng nguồn. Frontend tải lại mỗi 30 giây khi tab đang hoạt động.

API dùng tiền tố `/api/v1/academic/management`:

- `GET /notifications`: `branchId`, `allAssigned`, `unreadOnly`, **`actionableOnly`**, `page`, `size` (tối đa 100).
- `PUT /notifications/{id}/read`: cùng tham số phạm vi.
- `PUT /notifications/read-all`: body `observedAt` và cùng tham số phạm vi; không đánh dấu thông báo mới đến sau mốc đã quan sát.
- `GET /work-summary`, `GET /work-items`: giữ API TB1–TB3; badge phản ánh trạng thái nghiệp vụ hiện tại.

Job đến hạn chạy mỗi 60 giây, tối đa 200 học phí và 200 buổi mỗi lượt; có khóa nguồn chống lặp. Chỉ tạo thông báo đến hạn từ ngày kích hoạt trong `management_notification_rollout`. Không đổ hàng loạt lịch sử quá hạn cũ vào inbox; công việc cũ vẫn có trong badge. Có thể tắt riêng bằng `MANAGEMENT_NOTIFICATIONS_DUE_ENABLED=false`.

## Migration và chạy local

Áp dụng V034 trước, rồi `docs/migrations/V035__management_notification_sources.sql` trước khi chạy bốn service mới. V035 cho phép chi nhánh rỗng đối với ticket toàn hệ thống và thêm bảng mốc kích hoạt. Giữ nguyên dữ liệu cũ, không xóa volume.

Docker với volume mới tự chạy lần lượt `008-management-notifications.sql` và `009-management-notification-sources.sql`. Volume đang có dữ liệu không tự chạy lại init SQL. Với stack Docker local hiện tại, helper sau tạo backup SQL riêng trong storage và đối chiếu hash toàn bộ bảng cũ:

```powershell
node .\scripts\management\apply-tb45.cjs
```

Sau khi cập nhật image/source, chạy lại Auth, Academic, Teaching, Finance và web quản lý. Gateway không đổi đường dẫn. Web quản lý local: `http://localhost:15173`.

## Kiểm chứng

```powershell
mvn -f academic-service/pom.xml test
mvn -f auth-service/pom.xml test
mvn -f teaching-service/pom.xml test
mvn -f finance-service/pom.xml test
node .\scripts\management\verify-tb45-integration.cjs
node .\scripts\management\verify-tb45-ui.cjs
```

Integration yêu cầu bốn image `language-center/{service}:tb45`, stack MySQL local và tài khoản mẫu hiện có. Script dùng bản sao DB, tắt nhà cung cấp bên ngoài, rồi dọn tài nguyên tạm. Không tạo dữ liệu thử trong DB đang sử dụng. UI dùng frontend đã build và API giả lập riêng trên localhost; không được coi kết quả UI giả lập là bằng chứng ghi nghiệp vụ thật.

Bằng chứng: [liên thông MySQL](tb45/integration.json), [tổng hợp](tb45/completion.json), [migration](tb45/migration.json), [giao diện](tb45/ui.json), [đọc kiểm tra stack local](tb45/live.json).

TB6 còn dành cho nghiệm thu mở rộng nhiều người đồng thời, reconnect dài hạn và đo hiệu năng với dữ liệu lớn. Kết quả TB4–TB5 không thay thế nghiệm thu tải hoặc nghiệm thu production.
