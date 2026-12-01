# BC9 — Kiểm chứng, sửa lỗi và bàn giao báo cáo

Ngày bàn giao: 01/12/2026. Phạm vi: kết thúc kiểm chứng kỹ thuật local cho BC1–BC8; không thay nghiệm thu người dùng thật hoặc kiểm thử tải production.

## Đã chỉnh sửa

1. **Không âm thầm đổi phạm vi:** URL yêu cầu chi nhánh không được giao, mã chi nhánh sai hoặc vừa chọn một chi nhánh vừa `allAssigned=true` được báo rõ trước khi tải báo cáo. Không thay bằng số liệu chi nhánh đang làm việc. Có nút khôi phục phạm vi hợp lệ.
2. **Mở chi tiết khớp số tổng:** từ so sánh chi nhánh sang thu tiền bỏ phương thức cũ vì bảng so sánh đang tính mọi phương thức; sang công nợ bỏ loại/tuổi nợ cũ vì bảng so sánh đang tính toàn bộ công nợ hiệu lực. Vẫn giữ kỳ, so sánh, khóa và chi nhánh đích.
3. **Gọn trên điện thoại:** hướng dẫn chung chuyển thành mục mở/đóng; các tab dễ tiếp cận hơn. Giữ thông tin nghiệp vụ và cảnh báo riêng của từng báo cáo.
4. **Không tải dữ liệu không dùng:** overview vận hành chỉ gọi khi mở tab Vận hành. Thời điểm tải overview chỉ xuất hiện trong tab đó; thời điểm của báo cáo thu tiền/tuyển sinh/đào tạo vẫn lấy từ đúng nguồn.

Không sửa backend nghiệp vụ, không thêm migration/index/cache hoặc xóa/chèn lại dữ liệu nguồn trong BC9. Frontend dùng Ant Design và cấu trúc hiện hữu.

## Phạm vi kiểm chứng

| Nhóm | Nội dung |
|---|---|
| Phân quyền API | 13 endpoint báo cáo/xuất, năm tài khoản thật: superadmin, hai admin, staff, teacher; kiểm tra cả hai admin truy cập chi nhánh ngoài phân công và request chưa đăng nhập |
| Thu tiền | Tổng thu gốc/đảo/hoàn/thu ròng, chuỗi thời gian và nhóm chi nhánh đối chiếu SQL phiếu/điều chỉnh độc lập |
| Công nợ | Đối chiếu từng học phí từ chứng từ; tách nợ/dư có; tuổi nợ và quá hạn tính đến ngày nghiệp vụ |
| Tuyển sinh | Lead theo ngày tạo, ghi danh gốc không đếm chuyển lớp, các tổng cộng được theo chi nhánh |
| Đào tạo | Buổi thực tế hoàn thành; cặp học viên–buổi theo lịch sử theo học; tổng điểm danh và PASS/FAIL giữa báo cáo lớp và so sánh chi nhánh |
| Chất lượng dữ liệu | Loại điều chỉnh không hợp lệ, phiếu mồ côi, điểm danh sai lớp/ngày buổi; dữ liệu cũ và lệch số đã đóng được ghi riêng |
| UI tự động | URL sai không gọi API báo cáo; bộ lọc chi tiết đúng; CSV hai kỳ/số âm; xuất vượt một trang; chặn bấm lặp; hủy tải; lỗi/rỗng; desktop, 768px, 390px |
| Trình duyệt thật | Sáu tab trên desktop/mobile cho superadmin và hai admin; staff/teacher bị chặn; hai admin nhận cảnh báo URL chi nhánh không được giao |
| Thời gian đáp ứng | Mỗi endpoint một lượt làm nóng và năm mẫu tuần tự trên dữ liệu local hiện có; ghi median/p95/max theo từng endpoint |

Các chỉ số không cộng được như số người DISTINCT được kiểm tra theo đúng phạm vi, không cộng các chi nhánh để suy ra tổng người duy nhất.

## Kết quả và bằng chứng

- Frontend: **157 tests đạt**, build thành công. Còn cảnh báo kích thước bundle hiện hữu.
- UI BC9 và hồi quy: **29 kiểm tra BC9 + 15 BC1–BC3 + 23 BC4–BC6 = 67 kiểm tra đạt**. Xem [validation.json](bc9/validation.json), [ui.json](bc9/ui.json).
- Đối chiếu SQL, phân quyền và thời gian đáp ứng: [local.json](bc9/local.json). Các số đo là mẫu tuần tự trên máy local, **không phải** thử nhiều người dùng đồng thời hoặc cam kết SLA.
- Trình duyệt dùng tài khoản/API thật: [browser.json](bc9/browser.json), gồm 40 lượt quan sát và tình trạng 9 container.
- Đợt đo cuối ghi nhận p95 cao nhất 70 ms trong năm mẫu tuần tự mỗi endpoint trên dữ liệu local hiện có. Không suy con số này thành p95 khi nhiều người dùng hoặc khi database lớn hơn.
- Backend không đổi trong BC9. Kết quả 390 Academic + 158 Finance tests và 22 kịch bản MySQL clone của BC7–BC8 được giữ làm bằng chứng nền tại [bc78-validation.json](bc78-validation.json), không ghi là chạy lại toàn bộ backend trong BC9.
- Dữ liệu nghiệp vụ và quyền tài khoản được đối chiếu không đổi. Đăng nhập thử vẫn cập nhật `accounts.last_login`/metadata phiên bình thường; các trường này được loại rõ khỏi fingerprint nghiệp vụ, không tuyên bố mọi bảng tuyệt đối không thay đổi.
- Không có cơ sở từ phép đo local để thêm Redis/index mới trong BC9. Chỉ tối ưu phần tải API không cần thiết đã quan sát được. Cần đo lại với dữ liệu/tải thực trước khi chọn tối ưu hạ tầng.

## Cách mở và chạy lại

Docker local: `http://localhost:15173` → **Báo cáo**. Nhấn Ctrl+F5 sau cập nhật web-admin.

Điều kiện chạy kiểm tra: Docker stack và bộ tài khoản demo local đang hoạt động; Node, Chrome, dependencies frontend đã cài. Java/Maven chỉ cần khi chạy unit backend. Không tự đặt lại mật khẩu tài khoản nếu bạn đã đổi.

Tại backend root, lần đầu trên checkout mới:

```powershell
.\scripts\management\run-report-acceptance.ps1 -BuildFrontend -UnitTests
```

Các lần kiểm tra lại local sau đó, khi frontend/dist và bằng chứng build/test đã có:

```powershell
.\scripts\management\run-report-acceptance.ps1
```

Runner dừng khi bước kiểm tra thất bại, khôi phục working directory và biến `VITE_API_BASE_URL` của phiên gọi. Không tự build/cài Docker: cần cập nhật stack local trước để kiểm tra bản đang dùng.

Tùy chọn `-WithClone` chạy thêm nghiệm thu MySQL tách biệt của BC7–BC8, yêu cầu ảnh `language-center/academic-service:bc78`, `language-center/finance-service:bc78`. Đây là ảnh kiểm chứng của đợt đó; nếu sửa backend sau này cần build lại ảnh kiểm thử tương ứng trước khi dùng làm bằng chứng cho mã mới. Clone chứa dữ liệu thử, được dọn sau khi kiểm tra; không reset database nguồn.

Lệnh riêng:

```powershell
node scripts/management/verify-bc9-local.cjs
node scripts/management/verify-bc9-ui.cjs
node scripts/management/audit-bc9.cjs
node scripts/management/report-bc9.cjs
```

Ảnh chụp và file tải thử nằm trong `tmp/tb6-live/bc9-ui/`, `tmp/tb6-live/bc9-local/`; dùng để kiểm tra nội bộ, không nhúng dữ liệu hồ sơ thật vào tài liệu công khai.

## Trạng thái bàn giao

BC1–BC9 đạt phạm vi **kiểm chứng kỹ thuật local**. Biên bản quan sát người dùng thật: [BC9-USER-ACCEPTANCE.md](BC9-USER-ACCEPTANCE.md), còn chờ thực hiện. Không có công nợ lịch sử đã chốt, doanh thu kế toán phân bổ, PDF/XLSX riêng, job xuất không giới hạn hoặc nghiệm thu production trong phạm vi này. Xuất CSV toàn bộ vẫn giới hạn 20.000 dòng/16 MB.
