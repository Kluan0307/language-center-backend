# Mobile MB4–MB5 — 26/11/2026

## Phạm vi

MB4 tối ưu học phí/thanh toán/phiếu thu. MB5 cải thiện trạng thái dữ liệu, tải tài liệu/bảng điểm và khả năng hiển thị trên màn nhỏ. Tiếp nối [MB1–MB3](MB1-MB3.md), giữ cấu trúc React Native + TypeScript + Expo hiện có, không thêm thư viện hoặc thay API backend.

Đã cập nhật source. Không build APK, không đổi env, không chỉnh dữ liệu thật hay cấu hình VNPAY/push. Điện thoại đang cài APK cũ chưa nhận các thay đổi này. Build/cài và nghiệm thu thiết bị thuộc MB6.

## MB4 — Học phí và thanh toán

| Trường hợp | Cách hiển thị/hành động |
|---|---|
| Số dư đã xác minh bằng 0 | “Không còn học phí phải đóng” |
| Tổng công nợ chưa đủ dữ liệu | “Tổng học phí đang được xác minh”, không thay số chưa biết bằng 0 |
| Tải lại tổng học phí thất bại | Giữ lần tải trước, ghi rõ số dư chưa được cập nhật và có nút cập nhật |
| Điều kiện thanh toán cũ/mất mạng | Không quảng bá thao tác Thanh toán trên danh sách; cho mở chi tiết để kiểm tra |
| Checkout tải lại điều kiện thất bại | Khóa tiếp tục/xác nhận, giải thích tại chỗ và có nút kiểm tra lại; giữ số tiền đang nhập |
| Số dư đổi trong lúc xác nhận | Quay về chọn số tiền và kiểm tra lại giới hạn trước khi tạo giao dịch |
| Thành công nhưng chưa có phiếu thu | “Đã xác nhận, chờ phiếu thu” |
| Giao dịch có yêu cầu đối soát | Badge cảnh báo “Cần trung tâm kiểm tra”, kể cả đã có phiếu thu |

Học phí là khoản phải đóng; phiếu thu là tiền được trung tâm ghi nhận; giao dịch online là phiên thanh toán qua VNPAY. Giao diện giải thích ba khái niệm ngay trong phần tổng hợp học phí. Thông tin phiếu thu/giao dịch tải lại thất bại cũng có cảnh báo và thử lại tại chỗ.

Giữ nguyên kiểm tra số dư mới trước POST, requestId chống lặp, phục hồi giao dịch khi mất phản hồi, xác nhận từ backend và việc chờ phiếu thu. Mở hoặc quay lại cổng thanh toán không tự đánh dấu đã trả tiền.

## MB5 — Trạng thái và thao tác

- Tài liệu và CSV bảng điểm dùng cùng cơ chế chặn thao tác tải đồng thời.
- Rời màn hình hoặc đổi tài khoản/lớp hủy request tải đang chạy. Phản hồi cũ không được mở chia sẻ file hoặc giải phóng khóa của request mới.
- Kiểm tra hủy tiếp tục được thực hiện khi native đang nạp thư viện và kiểm tra khả năng chia sẻ; tránh ghi file/mở share sheet từ thao tác đã hủy.
- Share sheet đã được hệ điều hành mở không thể tự đóng bằng AbortSignal; người dùng đóng theo UI hệ điều hành.
- Badge dài có giới hạn chiều rộng và xuống dòng. Tiêu đề phần/nút bên phải có thể co/xuống dòng, giữ vùng chạm tối thiểu hiện có.
- Không thêm polling, request Trang chủ hoặc cache mới; giữ phân trang 20 hàng, cache riêng tài khoản và cảnh báo dữ liệu cũ của MB1–MB3.

Các file chính trong mobile: `features/finance/{FeeOverview,presentation,FinanceList,FinanceDetail,components}`, `features/online/{Checkout,Orders}`, `features/documents/{transfer,downloads}`, `app/documents`, `features/progress/GradingPublishedResult`, `components/{Details,ui}`.

## Kiểm chứng

- TypeScript đạt; **127/127** bài kiểm thử đạt, gồm 8 bài bổ sung về trạng thái tài chính và vòng đời tải/chia sẻ file.
- Expo export web đạt; 15 kiểm tra giao diện MB4–MB5 đạt với fixture tổng hợp: số dư cũ, mất mạng, đổi số dư lúc xác nhận, trạng thái phiếu thu, chặn tải lặp, hủy khi rời màn hình và độ rộng 320/360/768 px.
- 35 kiểm tra hồi quy học tập/thanh toán/hỗ trợ và 11 kiểm tra cache/mất mạng/đổi tài khoản đạt trên source cuối cùng.
- Kết quả bàn giao: [completion.json](mb45/completion.json). Kịch bản: `scripts/student-app/verify-mobile-mb45.cjs` chạy cùng `verify-mobile-ux.cjs` ở backend.
- Browser dùng server giả lập riêng, không kết nối DB hoặc tạo giao dịch tại nhà cung cấp. Kiểm thử mô phỏng native không thay thế thử trên điện thoại thật.

## Chạy và bước kế tiếp

Từ `language-center-student-app`:

```powershell
npm run typecheck
npm test
npm run start:go -- --port 8085
```

MB6: chốt Gateway HTTPS thực tế, tăng phiên bản/build number, build/ký APK, cài lên máy và nghiệm thu đăng nhập, back Android, font theo cài đặt hệ thống, tải/chia sẻ, thanh toán và push. Không dùng việc sửa `.env.local` để kỳ vọng APK cũ tự đổi địa chỉ API.
