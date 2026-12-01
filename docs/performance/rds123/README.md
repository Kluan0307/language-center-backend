# RDS1–RDS3 — Bộ đo và cache Redis

> Đây là mốc RDS1–RDS3. Phần invalidation HTTP và các bước tiếp theo bên dưới mô tả trạng thái tại mốc đó. Bản cập nhật sau đã triển khai [RDS4–RDS6](../rds456/README.md): invalidation sau commit giữa bốn service, endpoint phiên gọn và SQL báo cáo. Các giới hạn nghiệm thu RPS vẫn còn hiệu lực.

Cập nhật 01/12/2026. Đã thêm bộ đo so sánh và cache Redis cho Academic/Finance. Chưa có kết quả RPS mới và chưa nghiệm thu 500–1.000 request/giây.

## RDS1 — Mốc và phép đo

- [baseline.json](baseline.json): số lượng chính xác, role, image ID và fingerprint index. Không chứa thông tin liên hệ/hồ sơ học viên.
- [workload.json](workload.json): workload RDS1-v1, ngưỡng nghiệm thu, phạm vi và các kịch bản còn phải bổ sung.
- `run-rds-benchmark.cjs` so sánh tắt cache, Caffeine và Redis trên bản sao riêng. Giữ mức CPU/RAM/pool như nhau, thay đổi bộ lọc khóa/chi nhánh để tránh chỉ đo vài khóa cache nóng. Mỗi run có thư mục riêng, thông tin mode và fingerprint dữ liệu nguồn.
- Dataset hiện có 403 học viên, 40 lớp, 433 đăng ký, 1.869 điểm danh; **0 final_results và 0 payment_corrections**. Chưa đủ đại diện cho báo cáo kết quả và hoàn/hủy thu. Chưa bổ sung dữ liệu giả vào database đang dùng. Cần tạo dữ liệu nghiệp vụ qua các luồng xác nhận kết quả/điều chỉnh thu trên bản sao trước nghiệm thu toàn hệ thống; các trường hợp này đã có trong kiểm thử nghiệp vụ nhưng chưa có trong dataset tải.
- Lượt thử Redis bị chặn ở preflight vì không đủ 3 GiB RAM trống để dựng stack riêng. Các file `runs/<timestamp>/preflight.json` ghi rõ không phát request. Không lấy unit test hoặc smoke để suy ra năng lực RPS.

```powershell
node scripts/management/capture-rds-baseline.cjs
node scripts/management/run-rds-benchmark.cjs --cache=off
node scripts/management/run-rds-benchmark.cjs --cache=caffeine
node scripts/management/run-rds-benchmark.cjs --cache=redis
```

Đo lần lượt trên cùng dữ liệu, không chạy đồng thời. Bản sao Redis có container/password/namespace riêng; không dùng Redis chính cho tải thử. Ramp 20 giây chưa phải nghiệm thu 10 phút; không coi kết quả chỉ trên ba tài khoản quản lý là năng lực của mọi role.

## RDS2 — Redis trong Docker

Redis 7.4 Alpine, mật khẩu riêng, không publish cổng ra host/Internet, healthcheck PING, giới hạn RAM container 256 MiB / dữ liệu cache 192 MiB, CPU 0,5. Eviction allkeys-lru, không bật lưu đĩa vì chỉ chứa dữ liệu cache có thể tái tạo. MySQL tiếp tục là dữ liệu gốc.

`init-env.cjs` tạo mật khẩu Redis cho cài mới. Với file môi trường Docker đã có:

```powershell
node scripts/docker/ensure-redis-env.cjs
node scripts/management/start-redis.cjs
```

Script giữ mật khẩu đã có và không in giá trị. Biến cần dùng ở Docker: `READ_CACHE_PROVIDER=redis`, `READ_CACHE_NAMESPACE=lc:read:v1`, `REDIS_HOST=redis`, `REDIS_PASSWORD`. Compose đã truyền các biến vào service. Chạy Maven trực tiếp mặc định dùng Caffeine; để chọn Redis cần cung cấp địa chỉ Redis truy cập được, mật khẩu và provider. Không cần mở Redis công khai.

## RDS3 — Cache đọc

| Dữ liệu | TTL |
| --- | --- |
| Tổng quan, tuyển sinh, đào tạo, chi nhánh, báo cáo thu | 20 giây, cấu hình được 1–60 giây |
| Danh mục phân loại | 5 phút |
| Website công khai: danh sách/chi tiết, audiences | 30 giây |
| Công nợ, phiếu thu chi tiết, thanh toán, xuất CSV, xác thực | Không dùng cache Redis này |

Chọn một provider cho mỗi process: Redis hoặc Caffeine. Không đọc/ghi hai tầng cho cùng dữ liệu. `READ_CACHE_MAXIMUM_SIZE` chỉ điều khiển Caffeine; Redis dùng giới hạn maxmemory và eviction của container.

Quyền được kiểm tra trước lookup. Khóa riêng theo namespace, service, tài khoản, role, chi nhánh đang chọn, các chi nhánh được giao, bộ lọc và ngày nghiệp vụ. Phần nhận diện được hash SHA-256; không lưu token. Giá trị là JSON, kiểu đọc do code định nghĩa, không dùng type hint từ Redis hoặc Java native serialization. Giữ nguyên kiểu số/ngày và offset thời gian báo cáo.

Generation UUID dùng chung trong Redis giúp các instance của cùng service nhận hiệu lực invalidation. Nếu một lượt tính cũ hoàn thành sau invalidation, nó chỉ ghi vào generation cũ. Khi generation bị eviction, tạo UUID mới để tránh dùng lại dữ liệu cũ. Hit không khóa; cache miss được gộp theo khóa trong cùng process, chưa có khóa tính toán phân tán giữa các instance.

HTTP ghi thành công vẫn làm mất hiệu lực cache trong service tương ứng. **Chưa triển khai đầy đủ RDS4:** thay đổi giữa Academic/Teaching/Finance, callback GET VNPAY và background job có thể chỉ phản ánh khi hết TTL. Không dùng báo cáo cache để quyết định số tiền thu hoặc quyền truy cập.

Redis lỗi/timeout hoặc JSON lỗi: đọc trực tiếp từ MySQL, không chuyển sang Caffeine. Timeout kết nối/lệnh 300 ms; sau lỗi bỏ qua Redis 5 giây để giảm request lỗi lặp. Lỗi nghiệp vụ từ loader được trả về, không retry/cache. Kết quả null không được lưu. Metrics: `read.redis.hits`, `.misses`, `.errors`, `.bypass`; generation không chứa hồ sơ/quyền.

## Kiểm chứng và tiếp tục

Đã kiểm thử các kiểu JSON ngày/số, offset +07:00, phạm vi quyền trên cache nóng, mất Redis, không cache lỗi/null và invalidation giữa hai client. Redis thật được chạy trong container tạm, hai kết nối độc lập đọc chung dữ liệu và nhận hiệu lực invalidation; container/mật khẩu tạm đã dọn. Xem [redis-integration.json](redis-integration.json), [tests.json](tests.json).

Các kiểm thử Academic/Finance được chạy lại sau khi cập nhật. Đã sửa cấu hình test tối giản để cache Redis là dependency tùy chọn và làm sạch TestSecurityContextHolder trước kiểm tra anonymous; không đổi quy tắc bảo mật của API.

Đã cập nhật hai service trên Docker local với provider Redis: [install.json](install.json). Kiểm tra sau cập nhật có 11 kiểm tra API đạt, từng endpoint được cache có Redis hit, 10 container healthy: [local-smoke.json](local-smoke.json). Kết quả API giữ nguyên cả offset thời gian +07:00. [after.json](after.json) xác nhận số dòng và fingerprint index không đổi so với baseline; chỉ bổ sung container Redis và thay image ứng dụng. Kiểm thử kết nối Redis không hoạt động cũng đã xác nhận đọc nghiệp vụ trả về qua loader.

Image trước cập nhật được giữ ở `:before-rds123`. Có thể chọn `READ_CACHE_PROVIDER=caffeine` rồi tạo lại các service để quay về Caffeine. Không xóa MySQL hoặc volume dữ liệu khi thay provider. Khi đổi định dạng DTO/cache qua các phiên bản triển khai, tăng phiên bản namespace để tránh đọc nhầm schema JSON cũ.

Tiếp theo là RDS4: invalidation sau transaction và giữa các service; sau đó RDS5 xác thực, RDS6 truy vấn/dữ liệu lớn, RDS7 lỗi/đồng thời, RDS8 nghiệm thu tải dài trên môi trường đủ tài nguyên.
