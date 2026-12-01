# RDS7 — Kiểm thử lỗi và xử lý đồng thời

Cập nhật 01/12/2026. Đã bổ sung bộ kiểm tra cho các cơ chế RDS1–RDS6. Các tình huống được kiểm tra đã đạt với code runtime hiện tại; đợt này chỉ thêm test, công cụ và tài liệu, không cần rebuild image, migration hoặc chèn dữ liệu nghiệp vụ.

## Phạm vi đã kiểm chứng

| Tình huống | Kết quả |
| --- | --- |
| 32 request đồng thời vào cùng khóa lạnh | Một lần chạy loader cho mỗi process/cache instance; các request nhận cùng kết quả |
| Loader cũ còn chạy khi generation thay đổi | Kết quả cũ chỉ có thể ghi vào generation cũ; lượt đọc mới giữ kết quả mới |
| Loader ném lỗi hoặc trả null | Không cache lỗi/null; lỗi nghiệp vụ không bị chạy lại như lỗi Redis |
| TTL hết hạn | Chạy lại loader |
| JSON cache hỏng | Đọc qua loader, không trả dữ liệu hỏng; các lượt trong cửa sổ bypass không tiếp tục thử Redis |
| Redis chậm | Lệnh vượt timeout 300 ms chuyển sang loader; lượt tiếp theo bypass Redis |
| Redis thực sự dừng | Đọc fixture database được; transaction ghi vẫn commit; invalidation giữ trạng thái chờ |
| Redis thực sự khởi động lại | Cùng process JVM kết nối lại; retry invalidation thành công, cache lại phục vụ hit |
| Commit đến trong lúc đang phát invalidation | Commit mới không mất cờ chờ; hai lượt publish hoàn tất |
| Redis chỉ cập nhật được một owner | Giữ retry; lần sau đổi generation của cả Academic và Finance |
| Auth lỗi sau lần xác minh thành công | Trả 503, không tái sử dụng principal trước đó |
| Tài khoản khóa / phiên bị thu hồi | Trả 401; không gọi chuỗi xử lý nghiệp vụ |
| Chi nhánh bị thu hồi | Trả 403; cache không bỏ qua kiểm tra quyền |

Các trường hợp Redis chạy cho **cả implementation Academic và Finance**. Các trường hợp session chạy cho Academic/Finance/Teaching. Kiểm tra invalidator đồng thời chạy cho cả bốn service. Kiểm tra cache hiện có tiếp tục đối chiếu tài khoản, role, chi nhánh đang làm việc, membership và bộ lọc trước khi lookup.

## Bằng chứng

- **53 ca đạt, 0 thất bại, 0 bỏ qua** trong phạm vi RDS7: [tests.json](tests.json). Gồm 36 ca mới và 17 ca hồi quy cache/commit.
- **16 ca Redis thật**: [redis-resilience.json](redis-resilience.json). Redis riêng bị stop/start hai lần, lần lượt cho Academic và Finance; có thêm `CLIENT PAUSE` để kiểm tra timeout. Giao dịch dữ liệu gốc dùng fixture H2, không dùng MySQL nghiệp vụ đang chạy.
- **6 API báo cáo** giữ kết quả trước/sau; `/session` tương thích `/me`, quyền chi nhánh được chặn, dữ liệu nghiệp vụ đối chiếu giữ fingerprint và **10 container healthy**: [local-smoke.json](local-smoke.json).
- Log chi tiết nằm trong `storage/lc-rds7-<timestamp>/maven.log`, được Git ignore; bằng chứng công khai không chứa mật khẩu hay token.

Container Redis tạm chỉ publish cổng loopback cố định trong suốt đợt thử, dùng mật khẩu ngẫu nhiên và label `lc.acceptance=rds7`. Script chỉ dừng/xóa container đúng tên và label của chính đợt thử. Container và file mật khẩu tạm được dọn trong `finally`; Redis chính không bị dừng hoặc xóa dữ liệu.

## Chạy lại

Từ thư mục backend, cần Docker và Maven hoạt động:

```powershell
# Quyền, cache local và commit/rollback
mvn -pl academic-service,finance-service,teaching-service '-Dtest=SessionFailureTest,ReadCacheTest,CacheCommitInvalidationTest' test

# Hai commit đồng thời và publish một phần
mvn -pl auth-service,academic-service,finance-service,teaching-service '-Dtest=CacheInvalidatorConcurrencyTest' test

# Redis thật: tự tạo container riêng, chạy 16 ca rồi dọn
node scripts/management/verify-rds7-resilience.cjs
```

Chạy lần lượt. Các test Redis cần biến do script cấp; Maven thông thường sẽ skip test opt-in này nếu không có cấu hình. Không tự truyền thông tin Redis thật vào test fault injection.

Smoke API local có thể chạy trước/sau một đợt thử, dùng tài khoản mẫu local và chỉ đăng nhập/đọc:

```powershell
$env:RDS_EVIDENCE_DIR='rds7'
node scripts/management/verify-rds456-local.cjs --baseline
# Chạy bộ thử ở trên
node scripts/management/verify-rds456-local.cjs
Remove-Item Env:RDS_EVIDENCE_DIR
```

## Giới hạn và bước tiếp theo

- 32 request ở đây kiểm tra tính đúng đắn của cache trong một process, **không phải 32 RPS**, cũng không chứng minh 500–1.000 RPS. Hai process/service vẫn có thể cùng chạy loader; chưa có distributed lock.
- Redis lỗi thì đọc trực tiếp database, không coalescing toàn cụm. Tải DB có thể tăng; chưa nghiệm thu khả năng chịu tải trong thời gian Redis ngừng. Các test Auth lỗi dùng mock phản hồi phía client; không dừng Auth chính.
- Invalidation retry vẫn ở RAM, không bền vững qua process crash; TTL giới hạn độ cũ như [RDS4–RDS6](../rds456/README.md). Truy vấn đã bắt đầu trước commit có thể hoàn tất với snapshot cũ; test xác nhận nó không làm bẩn generation mới.
- Chưa kiểm tra lỗi mạng nhiều nút, Redis Cluster/HA hoặc toàn bộ luồng nghiệp vụ đồng thời. Không thay kết quả kiểm tra này cho kiểm thử thanh toán/xếp lớp/chấm điểm hiện có.
- **RDS8:** đo tải dài trên stack riêng đủ RAM, gồm nhiều bộ lọc, quyền và dataset đại diện; ghi p95/p99, tỷ lệ lỗi, request bị bỏ, SQL/pool và Redis hit/miss. Chỉ công bố RPS sau khi đo đạt ngưỡng.
