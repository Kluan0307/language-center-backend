# Mobile MB6 — APK nội bộ và nghiệm thu

Ngày: 26/11/2026. Đã build và xác minh **1.2.0 (3)**, package `com.languagecenter.student`, Android ARM64. **Nghiệm thu điện thoại còn chờ.**

APK: `LanguageCenter-1.2.0-sandbox-arm64-20261126074713.apk` (~28,8 MB) trong `language-center-student-app/artifacts/`.

## Phạm vi

Đóng gói source MB1–MB5 cùng các cập nhật trước đó thành APK mới. Giữ tên package và khóa ký local để có thể cài đè APK cũ cùng chữ ký. Đây là bản nội bộ dùng signing sẵn có, chưa phải phát hành Google Play.

Không đổi `.env.local`, dữ liệu hoặc cấu hình thanh toán. URL phát hành dùng tên miền HTTPS đã có trong metadata APK trước, trỏ tới `/api/v1`; không dùng URL LAN cổng 8080 của cấu hình phát triển.

## Kết nối hiện tại

- Gateway Docker chạy tại `http://localhost:18080`; các container đang healthy tại lúc kiểm tra.
- Đã sửa đường HTTP host bị đóng kết nối bằng cách tái tạo riêng Gateway với image/cấu hình hiện có. Bốn route auth/academic/finance/teaching qua cổng 18080 trả 401 khi chưa đăng nhập; đường API qua web local cũng hoạt động. Không đổi dữ liệu hoặc cấu hình cổng.
- URL APK: `https://subsystem-handwork-subscript.ngrok-free.dev/api/v1`.
- URL này đang trả 404 với `ERR_NGROK_3200`: tunnel chưa hoạt động. Build thành công không có nghĩa đăng nhập từ điện thoại đã sẵn sàng.
- Bộ duyệt tự động từ chối agent tự mở ngrok vì sẽ công khai Gateway/API. Agent không mở tunnel. Người dùng cần đồng ý rõ việc mở tunnel hoặc tự chạy lệnh bên dưới.
- ADB chưa thấy điện thoại; chưa cài APK và chưa nghiệm thu trên thiết bị thật.

## Chạy hệ thống cho APK

1. Giữ Docker Desktop hoạt động và Gateway Docker ở cổng 18080.
2. Trong terminal của bạn, chạy:

   ```powershell
   ngrok http 18080
   ```

3. Giữ terminal đó mở. Địa chỉ HTTPS ngrok phải khớp tên miền đã nhúng trong APK. Nếu ngrok cấp tên miền khác, cần build lại bằng URL mới; sửa `.env.local` không cập nhật APK đã cài.
4. Trong app, dùng **Kiểm tra kết nối** trước khi đăng nhập. Phản hồi kết nối không đảm bảo mọi service/provider đều hoạt động.

Mở tunnel làm API Gateway có thể truy cập công khai qua HTTPS; backend vẫn kiểm tra xác thực/quyền. Không cần công khai MySQL hoặc các cổng service riêng.

## Cài và nghiệm thu

Lấy APK từ `language-center-student-app/artifacts/latest-android.json`; đối chiếu phiên bản và SHA-256 với `latest-android-verification.json`. Không lấy nhầm APK 1.1.0 ngày 15/11.

Với USB debugging đã bật:

```powershell
adb devices -l
adb install -r "<duong-dan-APK-1.2.0>"
```

Hoặc chép file APK sang điện thoại rồi chọn cập nhật. Ưu tiên cài đè để giữ dữ liệu; nếu báo chữ ký không khớp, dừng và kiểm tra APK đang cài thay vì tự gỡ ứng dụng.

| Ca kiểm tra trên điện thoại | Kỳ vọng | Trạng thái |
|---|---|---|
| Cài đè và mở khi không có Metro | App mở độc lập, Cá nhân hiển thị 1.2.0 (3) | Chờ thiết bị |
| Kiểm tra kết nối và đăng nhập STUDENT | Thấy dữ liệu thuộc tài khoản; sai mật khẩu có lỗi dễ hiểu | Chờ tunnel/thiết bị |
| Back Android, bàn phím và font hệ thống lớn | Không thoát nhầm, không che nút, nhãn xuống dòng | Chờ thiết bị |
| Điểm số/chuyên cần/tài liệu từ Trang chủ | Chọn đúng lớp và quay lại đúng danh sách | Chờ thiết bị |
| Mất mạng, khôi phục và đổi tài khoản | Có cảnh báo dữ liệu cũ; không lẫn dữ liệu tài khoản | Chờ thiết bị |
| Tải PDF/CSV; rời màn hình trong lúc tải | Không tải lặp hoặc mở chia sẻ từ request đã hủy | Chờ thiết bị |
| Thanh toán VNPAY sandbox | Xác nhận số tiền, quay lại app, đợi backend xác nhận/phiếu thu | Chờ thiết bị/provider |
| Thông báo trong app và push | Inbox đúng người; push chỉ nghiệm thu khi EAS/Firebase sẵn sàng | Chờ thiết bị/cấu hình |

Không dùng tiền thật để nghiệm thu VNPAY sandbox. Không tự bật provider hoặc thay callback trong MB6. Ngrok URL trùng tên miền không chứng minh IPN/Return/push đã được nghiệm thu.

## Build lại

Trong thư mục mobile, dùng URL HTTPS thực tế:

```powershell
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
$env:EXPO_PUBLIC_API_BASE_URL='https://<ten-mien-gateway>/api/v1'
npm run typecheck
npm test
npm run check:release
npm run build:android:local
```

Build script đồng bộ native version/package, giới hạn worker/RAM trên Windows và tạo `artifacts/latest-android.json`. Không in hoặc nhúng DB/JWT/VNPAY secret. Kiểm tra APK bằng script backend:

```powershell
.\scripts\student-app\verify-apk.ps1 -AppRoot 'D:\hoctap\KLTN\language-center\language-center-student-app'
```

## Bàn giao

TypeScript, 127/127 bài kiểm thử và kiểm tra cấu hình phát hành đạt. Gradle build thành công; đã xác minh chữ ký khớp APK trước, không debuggable, native/Expo version và build number đúng, API HTTPS trong config/bundle khớp metadata và không có endpoint giả lập.

Kết quả build và xác minh: [completion.json](mb6/completion.json). Nghiệm thu thiết bị và kết nối HTTPS được đánh dấu riêng, không suy ra từ unit test hoặc từ việc Gradle tạo được APK.
