# RDS4–RDS6 — Nhất quán cache, phiên đăng nhập và SQL báo cáo

Cập nhật 01/12/2026. Các thay đổi nằm trong Auth, Academic, Finance và Teaching; không cần migration hoặc thêm dữ liệu vào database đang sử dụng.

## RDS4 — Xóa hiệu lực cache sau commit

- Bốn service gắn `TransactionExecutionListener` vào transaction manager. Chỉ transaction ghi mới commit thành công mới xóa hiệu lực cache; không xóa khi rollback hoặc transaction chỉ đọc.
- Sau commit, cache local của service được xóa, hai generation key Redis của Academic/Finance được đổi. Bao gồm transaction từ job và callback VNPAY; không phụ thuộc phương thức HTTP.
- Khi bật chế độ transaction, filter invalidation HTTP cũ được tắt để tránh chạy trùng. Chế độ cũ vẫn dùng được khi tắt cờ.
- Redis lỗi không làm thất bại giao dịch đã commit. Tiến trình giữ cờ chờ và thử lại mỗi 5 giây. Có metric `read.cache.invalidations` và `read.cache.invalidation.errors`.
- Đây là invalidation rộng, ưu tiên đơn giản và đúng dữ liệu: một commit ghi có thể làm mất cache của cả hai service, kể cả đăng nhập cập nhật last_login. Tần suất ghi lớn sẽ giảm tỷ lệ cache hit; cần đo trước khi thu hẹp nhóm dữ liệu.

**Giới hạn:** cờ retry ở RAM, không phải outbox bền vững. Nếu tiến trình chết trước khi phát invalidation, dữ liệu cache còn lại tự hết hạn: báo cáo mặc định 20 giây, website 30 giây, danh mục 5 phút. Không cam kết nhất quán tức thời khi Redis/tiến trình gặp sự cố. Sửa SQL trực tiếp ngoài ứng dụng cũng chỉ được phản ánh sau TTL. Caffeine ở process khác không nhận generation Redis; muốn cache dùng chung phải chọn provider Redis.

## RDS5 — Giảm công việc xác thực lặp lại

- Auth xác minh chữ ký/hạn JWT một lần trong filter, sau đó dùng các claim đã xác minh. Vẫn đọc trạng thái tài khoản, phiên thu hồi và quyền hiện hành từ database mỗi request.
- Thêm `GET /api/v1/auth/session`, trả đúng 8 trường: `accountId`, `profileId`, `branchId`, `branchIds`, `role`, `username`, `status`, `mustChangePassword`.
- Academic, Finance và Teaching dùng endpoint nhỏ này thay `/me`. `/me` tiếp tục phục vụ hồ sơ đầy đủ; không đổi contract cũ. STUDENT cũng được gọi `/session`, kể cả khi đang buộc đổi mật khẩu; tài khoản khóa/token bị thu hồi vẫn bị chặn.
- Không thêm cache TTL cho quyết định phân quyền. Chưa loại bỏ request kiểm tra phiên giữa các service.

Smoke local với tài khoản superadmin: payload `/session` **146 byte**, so với `/me` **547 byte** (giảm khoảng 73%). Đây là kích thước response của tài khoản được kiểm tra, không đại diện cho mọi hồ sơ.

Cần cập nhật cả bốn service cùng đợt vì ba service tiêu thụ endpoint Auth mới. Script cài local giữ image cũ và rollback cả nhóm nếu readiness không đạt. Sau khi recreate các service, script restart Gateway/Assistant để làm mới DNS/kết nối tới IP container mới; tránh giữ địa chỉ cũ dẫn tới connection refused.

## RDS6 — SQL công nợ và đào tạo

- Công nợ dùng một CTE balances cho tổng, nhóm tuổi nợ, chi nhánh và khóa học. Giữ quy tắc tiền thu/hoàn/hủy, loại khoản hủy, kiểm tra tiền tệ và phạm vi quyền; báo cáo còn **1 SQL thay vì 5**. Danh sách chi tiết và CSV giữ luồng riêng.
- Tuyển sinh gom mốc chuyển đổi hợp lệ đầu tiên rồi join, giảm subquery tương quan lặp lại.
- Đào tạo lọc lớp/chi nhánh sớm trong aggregate kết quả và điểm danh cũ; giữ quy tắc phiên bản kết quả mới nhất và ngày kết thúc học có tính loại trừ.

## Bằng chứng kiểm tra

| Kiểm tra | Kết quả / bằng chứng |
| --- | --- |
| Bộ test bốn service | 868 ca: 863 đạt, 5 opt-in bỏ qua ở lượt mặc định; [tests.json](tests.json) |
| Redis thật, commit/rollback, lỗi kết nối | 3 ca tích hợp đạt; [redis-integration.json](redis-integration.json) |
| MySQL công nợ | 10.000 khoản học phí, 20.000 phiếu thu, 13.333 điều chỉnh; khớp phép tính độc lập, kiểm tra quyền và 1 query; [large-debt.json](large-debt.json), [EXPLAIN](debt-explain.json) |
| MySQL đào tạo | 10.000 học viên, 117.000 dòng điểm danh, 11.000 phiên bản kết quả; kiểm tra đào tạo/tuyển sinh và phạm vi chi nhánh; [large-training.json](large-training.json) |
| API Docker local | Đối chiếu sáu API với bản trước cập nhật, `/session` so với `/me`, invalidation từ Auth sang hai service, fingerprint dữ liệu và health; [local-smoke.json](local-smoke.json) |
| Image cài local / rollback | [install.json](install.json) |

Các test dữ liệu lớn chạy trên container MySQL tạm riêng, schema tối thiểu và dữ liệu giả lập; không phải nghiệm thu toàn bộ quy trình chấm điểm hoặc tải API. Thời gian SQL đơn lẻ trong JSON không được quy đổi sang request/giây. Chưa có mốc RPS mới, chưa xác nhận 500–1.000 RPS. Cần đủ RAM cho stack đo tải riêng và chạy lại workload nhiều bộ lọc trước khi công bố năng lực.

## Cấu hình và chạy lại

Docker mặc định truyền `CACHE_INVALIDATION_TRANSACTIONS_ENABLED=true`. Chạy Maven trực tiếp mặc định `false`; muốn bật phải cung cấp Redis truy cập được cùng mật khẩu/namespace giống nhau ở cả bốn service. Các biến provider/TTL kế thừa [RDS1–RDS3](../rds123/README.md).

```powershell
# Kiểm thử thông thường
mvn -pl auth-service,academic-service,finance-service,teaching-service test

# Test riêng tạo và dọn container tạm; cần Docker và Maven
node scripts/management/verify-rds456-sql.cjs
$env:RDS_EVIDENCE_DIR='rds456'
node scripts/management/verify-redis-integration.cjs
```

Đối chiếu trước/sau chỉ dùng cho một đợt cập nhật local có kiểm soát: chạy `verify-rds456-local.cjs --baseline` trước khi đổi image, rồi chạy script không tham số sau cập nhật. Script dùng tài khoản mẫu local superadmin/admin1 và chỉ thực hiện đăng nhập/đọc; không dùng cho môi trường production. File baseline có dữ liệu báo cáo nằm riêng trong `storage`, không đưa vào Git. Script build/install là công cụ cho đợt local này, không thay thế quy trình release thông thường.
