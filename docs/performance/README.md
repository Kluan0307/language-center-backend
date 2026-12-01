# Đo tải local — 01/12/2026

Đã đo bằng k6 trên bản sao các image Docker đang chạy và bản sao dữ liệu MySQL. Mức đặt 25 request/giây hoàn thành lượt thử ngắn không lỗi; mức đặt 50 request/giây vượt ngưỡng độ trễ nên dừng sớm. **Chưa đo được 100–1.000 request/giây; chưa xác định công suất tối đa của hệ thống.**

| Mức đặt | Request hoàn thành | RPS k6 ghi nhận | p95 | p99 | HTTP lỗi / nội dung lỗi | Lượt không phát được | Kết quả |
| --- | ---: | ---: | ---: | ---: | --- | ---: | --- |
| 10/s, 20 giây | 201 | 10,73 | 85 ms | 137 ms | 0% / 0% | 0 | Hoàn thành |
| 25/s, 20 giây | 501 | 26,77 | 91 ms | 132 ms | 0% / 0% | 0 | Hoàn thành |
| 50/s, dừng sớm | 379 | 43,45 | 2.301 ms | 3.785 ms | 0% / 0% | 48 | Không đạt độ trễ |

RPS là metric `http_reqs.rate` do k6 xuất, không phải số người dùng. Lượt 50/s bị hủy theo threshold sau khoảng 9 giây chạy tải (10,687 giây tính cả vòng đời Docker/giám sát), không chạy đủ 20 giây. 0% HTTP lỗi chỉ áp dụng các request đã ghi nhận; không tính lượt bị bỏ hoặc công việc đang chạy khi hủy. p95 nghĩa là khoảng 95% request có thời gian phản hồi không vượt giá trị đó. Không lấy 379 chia cho 20 giây để tính RPS của lượt đã hủy.

## Phạm vi

Một iteration là một GET có token thật, đi qua Gateway thật → Academic/Finance thật → Auth thật → MySQL thật. Sáu API được phân bổ đều, luân phiên ba tài khoản quản lý đã đăng nhập trước khi đo:

- Academic: `/stats/overview`.
- Finance: `/reports/cash` cho sáu tháng, nhóm theo tháng; `/reports/debt` hiện tại.
- Academic: `/reports/admissions`, `/reports/training`, `/reports/branches` cho tháng trước, so sánh kỳ trước.

Không đo BCrypt/đăng nhập, ghi dữ liệu, upload, xuất CSV, thanh toán, chatbot, mobile hoặc tải tài nguyên giao diện. Không thêm cache hay thay đổi mã nghiệp vụ để đo. Mỗi response được kiểm tra HTTP 200 và JSON, chưa đối soát từng con số trong bài tải này.

Máy local: i5-11400H, 12 logical processors, RAM khoảng 16 GB; Docker được cấp khoảng 7,58 GiB. MySQL giới hạn 1 CPU/768 MiB; mỗi app 1 CPU/640 MiB; pool DB của Auth/Academic/Finance đều 5. k6 giới hạn 2 CPU/512 MiB, tối đa 150 VU. Các app chính vẫn chạy trên cùng máy nên có tranh chấp tài nguyên. Đây là phép đo local ngắn, không phải SLA hoặc soak test.

Dữ liệu sao chép có khoảng 403 học viên, 40 lớp, 82 lead, 299 phiếu thu, 1.869 bản ghi điểm danh; `final_results` trống. Số lượng lấy từ thống kê MySQL là xấp xỉ. Tải báo cáo có dữ liệu lớn hơn hoặc nhiều kết quả cuối khóa có thể khác.

## Nhận định và bước tiếp theo

Ở lượt 50/s, mẫu CPU MySQL đạt khoảng 104% trong giới hạn 1 CPU; Auth khoảng 56%, Academic 65%, Finance 50%. Đây là dấu hiệu MySQL có thể là điểm nghẽn, chưa phải bằng chứng duy nhất: chưa có slow-query trace hoặc đo thời gian chờ pool. Các API Academic có p95 khoảng 2,2–3,3 giây trong khi hai API Finance khoảng 0,8–0,9 giây. Không có bằng chứng máy chỉ thiếu RAM ở lượt đo cuối: RAM Windows trống tại mẫu tải cao khoảng 806 MiB, không kích hoạt ngưỡng dừng RAM.

Ưu tiên thu thập truy vấn chậm/EXPLAIN và số truy vấn trên request, kiểm tra index và cách tính báo cáo. `SessionDirectory` hiện gọi Auth `/me` cho mỗi request nghiệp vụ; cần đo chi phí này trước khi cân nhắc cache phiên. Nếu cache số liệu tổng hợp, phải phân khóa theo quyền/chi nhánh/bộ lọc và có thời hạn hoặc cơ chế làm mới phù hợp. Không cache công nợ hoặc quyền truy cập một cách tùy tiện.

Sau tối ưu, đo lại workload giống nhau trên máy có đủ tài nguyên hoặc tách máy phát tải, tăng 10 → 25 → 50 → 100 → 200 → 500 → 1.000/s, chỉ tăng khi nấc trước đạt yêu cầu. Thêm bài chạy dài và nhóm API khác trước khi kết luận khả năng triển khai thực tế.

## Chạy lại và chứng cứ

Chạy từ thư mục backend với Docker Desktop hoạt động và stack chính đang healthy:

```powershell
node .\scripts\management\run-report-load.cjs
```

Có thể giới hạn lượt thử, ví dụ:

```powershell
$env:PERF_RATES = '10,25,50'
$env:PERF_SECONDS = '20'
node .\scripts\management\run-report-load.cjs
```

Script sao chép dữ liệu sang MySQL riêng, network riêng và volume ẩn danh riêng; không tạo tải vào Gateway chính. Tự dừng khi lỗi/độ trễ, thiếu VU hoặc thiếu RAM; tự xóa container và volume thử khi kết thúc bình thường. File môi trường/token tạm được xóa. Không ngắt cưỡng bức tiến trình giữa lượt; nếu bị ngắt, dùng `cleanup-report-load.cjs` với đúng prefix được in trong tên container và kiểm tra container k6 riêng còn sót. Chạy lại sẽ ghi đè bộ JSON trong thư mục này; README này ghi kết quả ngày nêu trên.

Các bảng nghiệp vụ được đối chiếu checksum trước/sau: students, leads, enrollments, class_sessions, attendances, tuition, payments, payment_corrections, final_results. Kết quả không thay đổi. Sau đo, chín container chính đều healthy; không còn container/network gắn nhãn `lc.acceptance=perf`.

- [Kết quả các nấc](load.json), [cấu hình/image](environment.json), [dữ liệu](dataset.json), [CPU/RAM](resources.json).
- [k6 nấc 10](stage-10.json), [nấc 25](stage-25.json), [nấc 50](stage-50.json).
- Cách đọc lượt bị bỏ: [k6 dropped iterations](https://grafana.com/docs/k6/latest/using-k6/scenarios/concepts/dropped-iterations/).
