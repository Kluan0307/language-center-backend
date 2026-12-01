# Mobile MB1–MB3 — 26/11/2026

## Trạng thái

Hoàn thiện source cho MB1 rà soát, MB2 đăng nhập/kết nối, MB3 điều hướng học tập. Giữ năm tab và các API nghiệp vụ hiện có. Không thay dữ liệu hay luồng thanh toán.

Người dùng dùng APK nhưng chưa rõ phiên bản. APK local ngày 12/11 và 15/11 cũ hơn những thay đổi điểm số và MB này. Chưa build APK mới, chưa nghiệm thu thiết bị. Build/ký/cài đặt và nghiệm thu thuộc MB6. Source vẫn 1.1.0/code 2; chưa tăng số phiên bản phát hành.

## MB1 — Rà soát

- [Inventory](mb123/inventory.json) ghi phiên bản, dấu vân tay source, SHA-256 APK local và tính hợp lệ cấu hình API; không ghi secret hoặc URL riêng.
- Cache đã tách tài khoản/xóa khi đăng xuất, lưu token native đã có hàng đợi; giữ nguyên các cơ chế tốt này.
- Bổ sung `grading-result` vào chính sách luôn kiểm tra lại bản công bố; kiểm thử cả thu hồi kết quả.
- Xác định và sửa bất nhất 403 lúc khôi phục phiên, đăng nhập đồng thời và đường đi vòng qua chi tiết lớp.

Chạy lại audit từ backend: `node scripts/student-app/audit-mb1.cjs`.

## MB2 — Đăng nhập/kết nối

- Nút **Kiểm tra kết nối** trên màn đăng nhập, timeout 8 giây và phản hồi tiếng Việt. 401 từ `/auth/me` không token xác nhận máy chủ xác thực có phản hồi; không xác nhận mật khẩu đúng hay toàn bộ service khỏe.
- Kiểm tra kết nối không đăng nhập hoặc cấp quyền. Không lộ cấu hình kỹ thuật trên giao diện.
- Xóa phiên không hợp lệ và yêu cầu đăng nhập lại; phân biệt với mất mạng tạm thời.
- Chặn đăng nhập đồng thời tại session manager, hủy đăng nhập bỏ dở và ngăn phản hồi cũ ghi đè tài khoản mới; bao gồm lỗi xóa token.
- Khôi phục phiên chậm trên 10 giây có lựa chọn bỏ phiên để đăng nhập lại; lỗi có kiểm tra kết nối/thử lại.
- Cá nhân hiển thị phiên bản; mã build hiển thị khi runtime cung cấp.

## MB3 — Điều hướng học tập

- Trang chủ: **Điểm số / Chuyên cần / Tài liệu** → chọn lớp → mở đúng đăng ký học. Giảm một thao tác so với đi qua tổng quan lớp, không tạo thêm request Trang chủ.
- Học tập có ba thao tác trực tiếp trên mỗi lớp, giữ đường vào chi tiết lớp.
- Quay lại thoát chế độ chọn nhiệm vụ; có nút **Xem thông tin các lớp** để thoát ngay.
- Giữ Lớp hiện tại/Lịch sử học, phân trang, liên hệ khi trống; không tự chọn lớp thay người dùng.
- Giữ mục đích qua đăng nhập, kiểm tra tham số và ID, từ chối đích ngoài ứng dụng.

## Kiểm chứng

- TypeScript đạt; 119/119 bài kiểm thử đạt: 108 hồi quy, 11 bổ sung.
- Expo export web đạt. Kiểm tra trình duyệt với dữ liệu tổng hợp, không gọi backend thật hoặc tạo giao dịch.
- 16 kiểm tra giao diện mới và 11 kiểm tra hồi quy cache/mất mạng/đổi tài khoản đạt. Bộ giả lập cũ được bổ sung phản hồi `grading-result` để khớp API hiện tại.
- Báo cáo UI/ảnh/request: `tmp/student-mb123-verification/result.json`; hồi quy cache/đổi tài khoản: `tmp/student-m78-verification/result.json`.
- [Kết quả bàn giao lưu lâu dài](mb123/completion.json).
- Chưa kiểm thử native: bàn phím, back Android, SecureStore, chia sẻ file, thanh toán và push cần điện thoại.

Tại thư mục mobile:

```powershell
npm run typecheck
npm test
npm run start:go -- --port 8085
```

Điện thoại dùng IP LAN máy tính khi phát triển. Gateway Maven thường là 8080; Gateway Docker dự án là 18080. APK giữ URL nhúng lúc build: sửa `.env.local` không cập nhật bản cài. Không dùng localhost điện thoại để trỏ máy tính.

## Tiếp theo

MB4–MB5 tiếp tục tối ưu tính năng/trạng thái theo kế hoạch, rồi MB6 build và nghiệm thu APK mới. Đợt này không tự bật provider, thay env, URL thanh toán hay phát hành app.
