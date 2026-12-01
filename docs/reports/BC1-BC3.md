# BC1–BC3 — Báo cáo quản lý và thu tiền

## Đã triển khai

- **BC1:** kiểm kê nguồn dữ liệu và chốt cách tính tại [BC1-METRICS.md](BC1-METRICS.md). Phân biệt hiện trạng vận hành, dòng tiền theo kỳ và đánh giá từng lớp.
- **BC2:** khung báo cáo giữ bộ lọc trong URL, phạm vi chi nhánh, kỳ ngày/tuần/tháng/quý/năm/tự chọn, so sánh kỳ trước/năm trước/tự chọn hoặc không so sánh. Có trạng thái tải/lỗi/rỗng, thời điểm tạo báo cáo và ngày thực tế được áp dụng.
- **BC3:** tổng thu gốc/đảo/hoàn/thu ròng/số phiếu, biểu đồ hai kỳ, bảng theo mốc, phân nhóm khóa gốc/chi nhánh/phương thức, sổ thu phân trang và liên kết phiếu/học viên/học phí đúng chi nhánh. Nút chạy lại cũng tải lại sổ thu.

Giao diện dùng Ant Design và cấu trúc trang hiện hữu; biểu đồ SVG thích ứng kích thước, hỗ trợ focus bàn phím. Không thêm thư viện biểu đồ hoặc dịch vụ hạ tầng.

## Cách sử dụng

1. Đăng nhập quản lý tại `http://localhost:15173` (Docker local).
2. Mở **Báo cáo → Thu tiền & tài chính**.
3. Chọn chi nhánh/phạm vi, kỳ, ngày trong kỳ và cách so sánh. Có thể lọc khóa hoặc phương thức. Dữ liệu tải theo lựa chọn; **Chạy lại báo cáo** dùng để cập nhật giao dịch mới.
4. Kiểm tra ngày báo cáo và ngày so sánh thực tế trên màn hình. Rê chuột hoặc dùng Tab trên biểu đồ để xem giá trị.
5. Dùng sổ thu để mở chứng từ gốc. **Xuất tổng hợp CSV** xuất toàn bộ tổng và chuỗi của hai kỳ; **Xuất trang sổ thu CSV** chỉ xuất trang đang xem và ghi rõ số trang/số dòng. Không nhầm thành xuất toàn bộ sổ thu.
6. Nút tổng quan công nợ hiện tại/đối soát mở công cụ hiện hữu. Bộ lọc thời gian không tạo công nợ lịch sử.

Ví dụ URL lưu/chia sẻ nội bộ: `/reports?tab=finance&cashPeriod=MONTH&anchor=2025-01-15&comparison=PREVIOUS&branchId=1`. Người nhận vẫn bị kiểm tra quyền; URL không cấp quyền truy cập.

## API mới

| API GET | Kết quả |
|---|---|
| `/api/v1/finance/reports/cash` | Kỳ thực tế, tổng hai kỳ, chênh lệch, hai chuỗi, phân nhóm, múi giờ và thời điểm tạo |
| `/api/v1/finance/reports/cash/ledger` | Các sự kiện có dấu, định danh phiếu/điều chỉnh/học phí/học viên/lớp/chi nhánh, phân trang |

Tham số chung:

- `period=DAY|WEEK|MONTH|QUARTER|YEAR|CUSTOM`, mặc định MONTH.
- `anchor=YYYY-MM-DD`: ngày trong kỳ lịch; mặc định hôm nay.
- `from`, `to`: bắt buộc khi CUSTOM; không gửi cho kỳ lịch.
- `comparison=NONE|PREVIOUS|YEAR|CUSTOM`, mặc định PREVIOUS. `compareFrom`, `compareTo` chỉ dùng và bắt buộc với CUSTOM.
- `branchId` hoặc `allAssigned=true` cho ADMIN; không gửi đồng thời. `courseId` và `method=CASH|BANK_TRANSFER|CARD|WALLET` là bộ lọc bổ sung.
- Báo cáo: `grouping=DAY|MONTH|QUARTER|YEAR`, mặc định DAY. Frontend mặc định MONTH cho kỳ quý/năm.
- Sổ thu: `page=0`, `size=20`, size tối đa 100.

API chỉ đọc; kiểm tra quyền tại controller và service. Không đổi hợp đồng `/finance/stats/overview` cũ, không cần migration hay xóa/chèn lại dữ liệu.

## Kiểm chứng

- Frontend: 147/147 unit tests; build TypeScript/Vite thành công. Vite còn cảnh báo kích thước bundle hiện hữu.
- Finance: 145/145 tests; có kiểm thử kỳ năm nhuận/cuối tháng, phần kỳ đang diễn ra, hoàn khoản thu cũ, thu ròng âm, tiền tệ, bộ lọc và phân trang.
- Kiểm thử Auth + Finance thật trên MySQL clone: [bc123-integration.json](bc123-integration.json). Dữ liệu nghiệp vụ nguồn không đổi; stack và database tạm được dọn sau kiểm tra.
- Trình duyệt với API tổng hợp: `node scripts/management/verify-bc123-ui.cjs`; kiểm tra biểu đồ, URL, nguồn chứng từ, tải lại sổ thu, mobile 390px, trạng thái lỗi/rỗng. Bằng chứng tại `tmp/tb6-live/bc123-ui/`.
- Kết quả cuối: 15 kiểm tra UI báo cáo, 12 kịch bản MySQL, 98 kiểm tra UI hồi quy và 15 kiểm tra API qua web/Gateway với năm tài khoản đều đạt. [Tổng hợp kiểm chứng](bc123-validation.json), [UI báo cáo](bc123-ui.json), [Docker local](bc123-local.json).
- Finance và web-admin Docker local đã cập nhật bằng ảnh `:bc123` được gắn tag `:local`; cả 9 container healthy. Không có container kiểm thử tạm còn chạy. Không commit/push.

Lệnh kiểm tra backend: `mvn -f finance-service/pom.xml test`. Lệnh frontend tại thư mục frontend: `npm test`, `npm run build`.

## Tiếp theo

Các báo cáo công nợ, tuyển sinh, đào tạo/điểm danh/kết quả được tiếp nối tại [BC4–BC6](BC4-BC6.md). So sánh chi nhánh và xuất toàn bộ tập lọc có giới hạn được bổ sung tại [BC7–BC8](BC7-BC8.md). Chốt số dư lịch sử và xuất không giới hạn vẫn cần phạm vi riêng. Không coi kiểm chứng kỹ thuật là nghiệm thu người dùng thực tế.
