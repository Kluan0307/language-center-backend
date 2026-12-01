# P4 — Giảm truy vấn xác thực (01/12/2026)

Đã cập nhật Auth trên Docker local; 109 test Auth không lỗi và 11 kiểm tra API sau cập nhật đạt, chín container healthy.

## Cách thực hiện

- `AccountRepository.findByUsername` dùng EntityGraph để tải tài khoản và phân công chi nhánh cùng một truy vấn.
- `AccountPrincipal` giữ snapshot tài khoản chỉ trong request hiện tại; trường này transient, không serialize cùng principal.
- `/auth/me` tái sử dụng tài khoản mà JWT filter vừa xác thực nếu username khớp. Trường hợp gọi ngoài request/principal khác vẫn tải qua repository như trước.
- Giữ nguyên xác minh JWT, trạng thái tài khoản, sessionVersion, yêu cầu đổi mật khẩu và dữ liệu hồ sơ. Không cache phiên/quyền giữa các request; không thêm Redis hoặc TTL làm chậm thu hồi quyền.

Spring Security hiện dùng STATELESS. Mỗi request mới vẫn tải tài khoản/phân công hiện hành. Tái sử dụng snapshot chỉ trong request; không thay đổi các luồng ghi dữ liệu dùng getCaller hoặc khóa tài khoản trong transaction.

## Kiểm chứng

109 test của Auth chạy thành công, gồm AccountSecurityTest và AuthSecurityUnitTest. Sau cập nhật, kiểm tra báo cáo, cache, API không đăng nhập và chi nhánh ngoài quyền vẫn đạt.

Trong mẫu đọc `/auth/me` tuần tự trên database local dùng chung, ghi nhận 11 SELECT cho 5 request, trung bình 2,2 SELECT/request; trước P4 profile tách biệt ghi nhận khoảng 5 SELECT/request. Mẫu local có thể bị ảnh hưởng bởi request/job đồng thời, không dùng để khẳng định chính xác số truy vấn cho mọi role. Chi tiết: [queries.json](queries.json).

Lượt dựng stack riêng để đo tải đã dừng vì thiếu RAM trước khi phát tải: [load.json](load.json). **Chưa có kết quả RPS P4; chưa chứng minh đạt 500–1.000 request/giây.** Kết quả P3 gốc được giữ ở ../p123/p3.

## Đo lại khi đủ RAM

```powershell
$env:PERF_VARIANT='p3'
$env:PERF_AUTH_P4='true'
$env:PERF_RATES='50,100,200,500,1000'
node .\scripts\management\run-report-load.cjs
```

Script chọn image Auth `language-center/auth-service:p4`, dùng database riêng và ghi vào docs/performance/p4. Không tăng CPU/pool và không thay đổi giới hạn an toàn để ép đạt RPS. Image trước cập nhật còn ở `language-center/auth-service:before-p4` để khôi phục khi cần.
