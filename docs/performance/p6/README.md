# P6 — Cấu hình tài nguyên và nghiệm thu tải

Ngày cập nhật: 01/12/2026. Đã hoàn thiện cấu hình và bộ chạy nghiệm thu. **Chưa nghiệm thu tải 500–1.000 request/giây:** preflight local dừng trước khi gửi request do thiếu RAM. Xem thư mục mang timestamp bên dưới để đọc acceptance.json thực tế. Không có số RPS mới từ lượt này.

## Cấu hình tùy chọn

`compose.performance.yaml` tăng giới hạn CPU, giữ nguyên volume, bộ nhớ và pool hiện tại:

| Thành phần | CPU trước | CPU tùy chọn | RAM | Pool |
| --- | ---: | ---: | ---: | ---: |
| MySQL | 1 | 2 | 768 MiB | max_connections 100 |
| Auth | 1 | 2 | 640 MiB | 5 |
| Academic | 1 | 1,5 | 640 MiB | 5 |
| Finance | 1 | 2 | 640 MiB | 5 |
| Gateway | 1 | 1 | 640 MiB | Không dùng DB |

Chưa áp dụng cấu hình CPU mới lên hệ thống chính vì chưa có benchmark xác nhận. Các mẫu P3 ghi nhận thời gian chờ connection thấp; tăng pool đồng loạt lúc này chưa có cơ sở. Tổng pool của các service dùng chung database phải nằm dưới giới hạn MySQL và chừa kết nối cho vận hành/backup. Không tăng thread/pool lên hàng trăm để ép throughput.

Sau khi có đủ tài nguyên và đo được cải thiện, có thể áp dụng cấu hình tùy chọn từ backend:

```powershell
.\scripts\docker\compose.ps1 -Action up -Web -Assistant -Performance
```

Chạy lại lệnh không có `-Performance` để trở về giới hạn mặc định. Không dùng down -v hoặc xóa volume. Chuyển cấu hình có thể tạo lại container, vì vậy thực hiện lúc phù hợp với phiên làm việc local.

## Chạy đo

Docker phải hoạt động, stack chính healthy và Windows còn ít nhất **3 GiB RAM trống** trước khi dựng bản sao. Máy hiện có khoảng 16 GB RAM, Docker khoảng 8 GiB; sau khi khởi động Docker chỉ còn khoảng 500 MB trống tại thời điểm kiểm tra. Cần đóng ứng dụng không dùng hoặc dùng máy có đủ RAM. Không tự đóng ứng dụng của người dùng để giải phóng RAM.

```powershell
# Tăng tải ngắn: 50 → 100 → 200 → 500 → 1.000/s
node .\scripts\management\run-p6.cjs

# Chỉ chạy khi các nấc ngắn đạt yêu cầu
node .\scripts\management\run-p6.cjs --soak --rate=500
node .\scripts\management\run-p6.cjs --soak --rate=1000
```

Bộ đo dùng image các service đang chạy, database/network/volume riêng, giới hạn CPU theo cấu hình P6. Không cần các tag candidate cũ. Mỗi lần chạy lưu riêng tại `docs/performance/p6/<timestamp>` để giữ kết quả P3/P4. Script không áp dụng cấu hình CPU mới lên stack chính.

Nghiệm thu chạy đủ 600 giây, p95 <500 ms, HTTP lỗi và nội dung lỗi <0,1%, lượt bỏ <1%, số request hoàn thành và RPS ghi nhận ít nhất 99% mức đặt. Lượt bị dừng, thiếu RAM, thiếu VU hoặc chỉ hoàn thành ramp không được đánh dấu nghiệm thu thành công. Bộ phát tải giới hạn 150 VU/2 CPU/512 MiB; các giới hạn này cũng có thể cản trở mục tiêu và phải được xem xét cùng số liệu resource, không quy mọi lượt bỏ cho backend.

Trong lúc chạy, bộ đo giữ ngưỡng dừng thiếu RAM và tự dọn stack riêng khi kết thúc bình thường. Không tắt cưỡng bức tiến trình giữa lượt; nếu bị ngắt, kiểm tra các container/network có nhãn `lc.acceptance=perf` và dùng cleanup-report-load.cjs với đúng prefix.

## Giới hạn phạm vi

Workload hiện tại gồm sáu API Tổng quan/Báo cáo đọc, ba tài khoản quản lý đã đăng nhập và các bộ lọc lặp. Không đại diện đăng nhập, ghi điểm, thanh toán, upload hay chatbot. Cache nóng với ba tài khoản có lợi hơn nhiều người dùng/bộ lọc khác nhau. Trước khi tuyên bố khả năng toàn hệ thống, cần thêm dữ liệu lớn có final_results, cache lạnh/hết hạn, nhiều role/chi nhánh, luồng ghi và máy phát tải tách riêng.

P5 giảm số request từ trình duyệt; bài tải API trực tiếp không đo lợi ích này. Chưa đo phiên trình duyệt thực tế trước/sau P5. Không dùng việc frontend gọi ít hơn để tuyên bố backend đạt 500–1.000 request/giây.
