# RDS8 — Bộ đo tải dài và nghiệm thu

Cập nhật 01/12/2026. **Đã chuẩn bị công cụ; chưa nghiệm thu tải dài và chưa có RPS mới.** Lượt `--soak --rate=50` đã dừng ở preflight, không tạo stack đo tải và không phát request tải.

## Trạng thái thực tế

- [Preflight](runs/1796138424929/preflight.json): host còn **1.133 MiB RAM trống**, dưới mức tối thiểu **3.072 MiB** để dựng thêm stack riêng; Docker có 12 CPU và khoảng 7.761 MiB RAM.
- [Kết luận lượt thử](runs/1796138424929/acceptance.json): `blocked-before-load`, `trafficSent=false`, `certifiedRps=null`. Không lấy mục tiêu 50 RPS làm kết quả đã đạt.
- Dataset có 403 học viên, 40 lớp, 433 đăng ký/học phí, 1.869 điểm danh, 299 phiếu thu; **0 final_results, 0 payment_corrections**. Chưa đủ đại diện cho báo cáo kết quả/hoàn/hủy thu trên dữ liệu lớn.
- Sáu test bộ đánh giá/đọc diagnostics đạt: [acceptance-tests.txt](acceptance-tests.txt). Thiếu số liệu, lỗi ở biên ngưỡng, OOM, request bị bỏ, thiếu route/probe đều không được kết luận đạt.
- k6 kiểm tra biên dịch workload thành công bằng container 256 MiB **không có mạng**, không gửi HTTP: [k6-inspect.json](k6-inspect.json). Chưa kiểm chứng bộ chạy mới qua một lượt stack tải thực tế vì giới hạn RAM.

Không dừng các ứng dụng đang dùng để lấy RAM và không chuyển phép đo sang Gateway/database chính. Không thay schema/dữ liệu nghiệp vụ hoặc image ứng dụng trong giai đoạn này.

## Bộ chạy

`scripts/management/run-rds8.cjs` dùng stack riêng: MySQL + Redis + Auth + Academic + Finance + Gateway, database là bản sao nhất quán từ nguồn. Các job, bootstrap, push và thanh toán online ở bản sao đều tắt. Token/password chỉ đi qua vùng riêng trong `storage`; bằng chứng công khai không lưu secret/dữ liệu hồ sơ. Container/network/volume riêng được dọn theo label, file token/env được dọn sau lượt thử.

Mỗi lần có thư mục `runs/<timestamp>` riêng, không ghi đè bằng chứng RDS1–RDS7:

| File | Nội dung |
| --- | --- |
| `protocol.json`, `preflight.json` | Phạm vi, tiêu chí, tài nguyên thật và số dòng dataset |
| `environment.json`, `dataset.json` | Image ID, CPU/RAM/pool, dataset lúc chạy |
| `profile.json`, `sql-digests.tsv` | Đọc tuần tự, chặn anonymous/chi nhánh ngoài quyền; SQL nặng gồm SELECT và WITH |
| `stage-*.json`, `load.json` | k6, độ trễ từng API, lỗi, request hoàn tất/bị bỏ; diagnostics trước/sau từng stage ở `load.json` |
| `resources.json` | Mẫu CPU/RAM container và RAM host |
| `acceptance.json` | Kết luận; thiếu số liệu không được mặc định thành đạt |

Workload gồm sáu API tổng quan, thu, công nợ, tuyển sinh, đào tạo và chi nhánh, tỷ trọng bằng nhau; ba tài khoản quản lý đăng nhập trước. Biến đổi khóa học (tối đa 12 khóa), phạm vi chi nhánh hiện hành/toàn bộ được giao, kỳ hiện tại/trước đó và khoảng thu. Response RDS8 phải khớp cấu trúc từng loại báo cáo; HTTP 200 với JSON tùy ý không đủ. Không thay thế đối chiếu số tiền/kết quả nghiệp vụ RDS6.

Đo qua Gateway của bản sao, có xác minh phiên trực tiếp qua Auth. Không đo tải đăng nhập, ghi dữ liệu, thanh toán, teacher/staff/student hoặc upload; không suy kết quả sang toàn bộ ứng dụng.

## Chỉ số và tiêu chí

Ramp: **25 → 50 → 100 → 200 → 500 → 1.000 RPS**, mỗi mức 20 giây; dừng khi quá tải/lỗi/thiếu RAM. Ramp chỉ dùng chọn mức soak, không chứng nhận năng lực.

Soak: một mức được chọn, **600 giây** sau warmup; mặc định 50 RPS. Chỉ đạt khi:

- k6 hoàn tất, không bị hủy/OOM; host không kích hoạt memory guard.
- Request hoàn tất ≥99% dự kiến và achieved RPS ≥99% mục tiêu.
- HTTP lỗi <0,1%, JSON/cấu trúc lỗi <0,1%, request bị bỏ <1%.
- p95 chung <500 ms; có p99 và p95/p99 cho đủ sáu route.
- Có probe thời gian SQL/Auth/lấy kết nối và số query qua `Server-Timing`, snapshot SQL/Redis trước/sau, fingerprint dữ liệu nguồn giữ nguyên.

Ghi SQL statement/time/rows examined, kết nối MySQL, Redis keyspace hit/miss/eviction và thời gian lấy kết nối ở business service. **Redis INFO hit/miss bao gồm truy vấn generation key, không phải tỷ lệ hit riêng của báo cáo**. Không mở Actuator metrics của hệ thống chính. Chưa có chuỗi active/pending Hikari theo thời gian; không suy độ bão hòa pool chỉ từ số kết nối MySQL.

Giữ giới hạn mặc định: mỗi Java service 1 CPU/640 MiB, MySQL 1 CPU/768 MiB, Redis 0,5 CPU/256 MiB; k6 2 CPU/512 MiB, tối đa 150 VU. Image/pool/TTL thực tế được ghi mỗi run; không tăng pool/CPU ngầm. Nếu 150 VU không đủ thì dropped iterations phải tính là không đạt.

## Chạy khi đủ RAM

Đóng bớt ứng dụng không cần thiết hoặc dùng máy đủ tài nguyên, giữ tối thiểu 3 GiB RAM trống trước khi bắt đầu. Không hạ ngưỡng bảo vệ để ép chạy. Cổng tải riêng chỉ bind loopback; không đổi host web/mobile.

```powershell
# Từ thư mục backend; Docker đang chạy
node scripts/management/run-rds8.cjs --preflight

# Nếu preflight báo thiếu image
docker pull grafana/k6:1.4.2

# Tìm vùng tải phù hợp
node scripts/management/run-rds8.cjs --ramp

# Chọn mức đã vượt ramp; ví dụ 50 RPS trong 10 phút
node scripts/management/run-rds8.cjs --soak --rate=50

# Chỉ thử 500/1.000 khi ramp và tài nguyên cho phép
# node scripts/management/run-rds8.cjs --soak --rate=500

node --test scripts/management/rds8-acceptance.test.cjs scripts/management/rds8-diagnostics.test.cjs
```

Chạy tuần tự, mỗi lần dựng lại bản sao. Guard vẫn kiểm tra RAM lúc startup và trong tải; preflight đạt không đảm bảo soak đạt. Exit code 1 khi bị chặn/không đạt là có chủ đích. `--preflight` chỉ kiểm tra nguồn/tài nguyên, không phát tải.

## Dataset và kết luận

Không tự thêm dữ liệu giả vào database chính. Để đo báo cáo lớn, cần nguồn benchmark riêng có tối thiểu 1.000 học viên, nhiều kỳ/bộ lọc, xác nhận/mở lại kết quả, hoàn/hủy thu qua luồng nghiệp vụ hợp lệ. Điều kiện đếm dòng chỉ là kiểm tra sơ bộ, không chứng minh phân bố đã đại diện. Fixture SQL RDS6 không thay dataset end-to-end.

- `blocked-before-load`: chưa phát tải, không có RPS được nghiệm thu.
- `ramp-only`: khảo sát ngắn.
- `not-passed` / `incomplete`: không lấy mục tiêu làm năng lực.
- `passed-limited-dataset`: đủ tiêu chí 600 giây trên dataset nhỏ/thiếu tình huống; chỉ áp dụng workload và dataset đó.
- `passed-report-workload`: đủ tiêu chí báo cáo và kiểm tra đếm dòng sơ bộ; vẫn cần đối chiếu phân bố, không nghiệm thu mọi chức năng/SLA production.

RDS8 còn chờ **RAM đủ và lượt soak thực tế**. Mốc tải cũ không được nâng lên chỉ vì thêm Redis/công cụ.
