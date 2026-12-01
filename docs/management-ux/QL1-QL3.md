# QL1–QL3: Tuyển sinh → ghi danh → thu học phí

## Trạng thái

Đã thực hiện rà soát, chỉnh sửa source và kiểm thử. Tập trung luồng vận hành web quản lý; không đổi quy tắc xét đầu vào, quyền chi nhánh, cấu trúc database hoặc cấu hình provider. [QL4–QL5 đã cập nhật](QL4-QL5.md); [QL6 đã đạt luồng API xuyên service trên database tạm](QL6.md).

## QL1 — Hiện trạng và điểm cần sửa

Đã mở trực tiếp 18 tổ hợp role/trang bằng bốn tài khoản local có sẵn: SUPER_ADMIN/ADMIN/STAFF mỗi role 5 trang (tổng quan, lead, đăng ký, học phí, phiếu thu); TEACHER 3 trang (tổng quan, lịch dạy, kiểm tra chặn tài chính). Không gửi form nghiệp vụ, không đổi mật khẩu. Đăng nhập tạo phiên xác thực bình thường. [Bằng chứng baseline](ql123/baseline.json).

| Điểm thấy trong luồng | Xử lý |
|---|---|
| Sau tiếp nhận, nút thu phí dẫn tới danh sách của học viên; nhân viên tự đối chiếu đăng ký | Mở không gian học phí theo đăng ký, tra đúng đăng ký tính phí gốc |
| Chuyển lớp có thể dùng học phí gốc của đăng ký trước | Giữ lớp đang học trong phần ngữ cảnh; đối chiếu tiền với đăng ký/lớp gốc, không đoán theo học viên |
| Thiếu đầu vào khiến người dùng phải tự tìm trang đánh giá rồi chọn lại lớp | Có đường hồ sơ → đánh giá → tiếp tục đăng ký, giữ student/class/branch và kiểm tra lại đầu vào |
| Nhu cầu từ website hiển thị slug khóa/lớp | Hiển thị tên theo danh mục công khai hiện tại; không thay lịch sử hoặc tự ghi đè nhu cầu đã xác nhận |
| Thu trực tiếp ghi phiếu ngay từ form nhập | Thêm kiểm tra phiếu thu và xác nhận đã nhận tiền, kiểm tra lại số dư trước POST |
| Bộ kiểm thử sidebar còn giả định thông tin tài khoản ở sidebar | Đồng bộ fixture với Topbar/menu tiện ích; vẫn kiểm đủ ma trận role và route |

## QL2 — Tiếp nhận và ghi danh

- Giữ wizard ba bước, kiểm tra hồ sơ tương tự, xác nhận và khôi phục khi mất phản hồi.
- Sau ghi danh, hành động chính là **Kiểm tra và thu học phí**; đường dẫn mang đúng enrollmentId, studentId, branchId.
- Nếu chưa đủ điều kiện, có **Chọn lại lớp đăng ký** hoặc **Chỉ lưu hồ sơ trước**. Đây chỉ đổi lựa chọn trên form; người dùng vẫn phải xem trước và xác nhận mới ghi dữ liệu.
- Sau khi chỉ lưu hồ sơ, có **Bổ sung đầu vào và đăng ký lớp** và đường đăng ký trực tiếp. Việc mở đánh giá không tự tạo hoặc xác nhận đánh giá.
- Màn đánh giá có **Tiếp tục đăng ký lớp**. Khi quay lại, mở form ghi danh với học viên/lớp đã chọn; đầu vào vẫn được backend xét lại. Return URL được giới hạn nội bộ và khớp học viên.
- Đường từ kiểm tra đầu vào trong form ghi danh cũng dẫn tới đúng hồ sơ đánh giá.

## QL3 — Học phí và phiếu thu

`/tuition?enrollmentId=...` hiện có không gian xử lý riêng. Client đọc đăng ký và snapshot tính phí gốc, lọc danh sách đúng học viên/chi nhánh/lớp gốc rồi đối chiếu **enrollmentId gốc**. Sau đó đọc lại chi tiết học phí và kiểm tra quan hệ trước khi cung cấp nút thu. Không cần endpoint hoặc migration mới.

- Có học phí đúng: hiển thị học viên, lớp hiện tại, khóa, chi nhánh, phải thu/đã đóng/còn phải đóng và nút thu tiền.
- Chưa đồng bộ: hiển thị **Đã ghi danh, đang chờ đồng bộ học phí**, cho kiểm tra lại/thử đồng bộ bằng API đã có. Không ghi danh hoặc tạo khoản bất kỳ khác.
- Dữ liệu cũ chưa liên kết/mâu thuẫn hoặc nhiều khoản cùng tham chiếu: yêu cầu kiểm tra; không suy đoán khoản thu theo tên/học viên.
- Đường đăng ký sai hoặc bị từ chối quyền: không chuyển ngầm về danh sách khoản tiền khác.
- Yêu cầu thu/điều chỉnh đang chờ tiếp tục được giữ và phục hồi; chặn bắt đầu thu mới khi còn yêu cầu chưa xử lý.

Thu trực tiếp: **Nhập số tiền/phương thức → Kiểm tra phiếu thu → Xác nhận đã nhận tiền → Ghi nhận → Phiếu thu và số dư mới**.

Trước POST mới, app đọc lại học phí. Nếu phiên bản/số dư đổi hoặc khoản không thể thu, giữ số tiền đã nhập, tải số dư mới và yêu cầu kiểm tra lại. Yêu cầu đã gửi được phục hồi bằng cùng requestKey, không áp dụng kiểm tra số dư mới để cản việc lấy lại phiếu đã commit. Giữ nguyên kiểm tra cuối cùng và transaction/idempotency ở backend.

Sau ghi nhận, hiển thị phiếu thu và tải lại khoản nợ. Đóng form sau khi có thay đổi cũng tải lại danh sách/chi tiết. Không thêm xử lý in phiếu hoặc sửa nghiệp vụ VNPAY trong giai đoạn này.

## Kiểm chứng và giới hạn

- TypeScript/Vite build đạt; toàn bộ 134 bài kiểm thử web đạt (8 bài mới về hành trình/canonical billing).
- 22 kiểm tra UI tổng hợp đạt, gồm bố cục trang học phí, xác nhận phiếu thu và quay lại ghi danh ở 390 px. Sau cập nhật web-admin Docker, đã mở lại 18 tổ hợp role/trang trên hệ thống local; không có lỗi JavaScript chưa xử lý. [Kiểm tra sau cập nhật](ql123/after-live.json).
- Kiểm tra UI viết dữ liệu dùng server/ledger tổng hợp trong bộ nhớ, không kết nối backend hay DB thật. Bao gồm thu một phần, bấm lặp, đổi số dư, lỗi 503 sau commit và thử lại cùng mã, thiếu đầu vào, chuyển lớp, pending delivery, điều hướng và chặn TEACHER.
- [Báo cáo bàn giao](ql123/completion.json). Script `scripts/management/verify-ql123.cjs` phục vụ bản `dist` với API giả lập cô lập; không đóng gói fixture vào app.
- Source chính: `services/enrollmentBillingService`, `utils/admissionJourney`, `pages/TuitionManagement/EnrollmentTuition`, wizard tiếp nhận, form ghi danh/đánh giá và `PaymentManagement/PaymentForm`.
- Nghiệm thu ghi dữ liệu thật trọn luồng nhiều service, đối chiếu báo cáo và VNPAY vẫn thuộc QL6. Không suy các kiểm thử UI giả lập là chứng nhận vận hành production.

## Cách thử

Mở web quản lý `http://localhost:15173`, tải lại trang:

1. Tiếp nhận lead có lớp phù hợp → xác nhận → **Kiểm tra và thu học phí**.
2. Hồ sơ chưa đủ đầu vào → chọn **Chỉ lưu hồ sơ trước**, xác nhận → bổ sung đầu vào → **Tiếp tục đăng ký lớp**.
3. Từ chi tiết một đăng ký → **Kiểm tra và thu học phí**. Kiểm tra thông tin trước khi ghi nhận thu trực tiếp.

Các bước xác nhận trên UI thật tạo dữ liệu nghiệp vụ; dùng đúng hồ sơ và số tiền cần xử lý. QL4–QL5 đã nối lớp/lịch/điểm danh/điểm và chuẩn hóa thao tác; QL6 đã xác minh luồng API xuyên service trên bản sao database. Xem giới hạn nghiệm thu tại tài liệu QL6.
