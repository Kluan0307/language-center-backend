**Tổng quan — tối ưu hiển thị:** thẻ số liệu rõ hơn, hàng đợi gọn ở đầu trang, biểu đồ theo role; thu tiền/công nợ dùng nguồn chứng từ cùng Báo cáo. Đã kiểm tra desktop/mobile và năm tài khoản local. [Chi tiết và kiểm chứng](docs/overview/UPDATE.md).

**BC9 — Bàn giao báo cáo:** đã đối chiếu SQL/API, kiểm tra năm tài khoản, desktop/mobile và sửa lỗi phạm vi/bộ lọc khi mở chi tiết. Hướng dẫn chung gọn hơn, overview chỉ tải ở tab Vận hành. [Tổng mục báo cáo](docs/reports/README.md), [bằng chứng và cách kiểm tra lại BC9](docs/reports/BC9.md). Nghiệm thu người dùng thật còn chờ.

**BC7–BC8 — Báo cáo:** so sánh các chi nhánh theo kỳ/phạm vi; xuất đầy đủ sổ thu, công nợ, tuyển sinh và đào tạo tại backend, tối đa 20.000 dòng/16 MB, có phân quyền và snapshot từng lần xuất. [Hướng dẫn và API](docs/reports/BC7-BC8.md).

**BC4–BC6 — Báo cáo quản lý:** bổ sung công nợ/tuổi nợ theo chứng từ, tuyển sinh theo nhóm lead và ngày chuyển đổi, đào tạo/điểm danh theo buổi thực tế và kết quả chính thức. Có so sánh kỳ, bảng chi tiết, CSV và phân quyền theo chi nhánh. [Tài liệu/API/cách dùng](docs/reports/BC4-BC6.md).

**Thông báo quản lý TB1–TB3:** đã có outbox/inbox cá nhân, API đếm và badge sidebar theo quyền/chi nhánh; số công việc độc lập với chưa đọc. Tổng quan dùng cùng hàng đợi. V034 thêm hai bảng, dữ liệu cũ đã đối chiếu nguyên vẹn; academic và web-admin local đã cập nhật. Chuông và trang inbox thuộc TB4; nguồn sự kiện còn lại thuộc TB5. [Hướng dẫn và bằng chứng](docs/management-notifications/TB1-TB3.md).

**UX7–UX8:** Tổng quan quản lý có đủ hàng đợi và hướng dẫn xử lý; báo cáo giữ phạm vi khi mở chi tiết. Đã có nghiệm thu kỹ thuật xuyên bốn service và kịch bản quan sát người dùng (chưa thực hiện với người dùng thật). [Bàn giao](docs/management-ux/UX7-UX8.md).

**UX4–UX6:** Tìm khoản thu có phân trang, theo dõi số dư sau phiếu thu, tạo lớp theo ba bước và tập trung bảng điểm theo quy chế của lớp. [Hướng dẫn và bằng chứng](docs/management-ux/UX4-UX6.md).

**UX1–UX3:** Chuẩn hóa thao tác tuyển sinh, hướng dẫn bước tiếp theo, tổng quan hồ sơ có công nợ đầy đủ và các hành động bảo lưu/tiếp tục học/chuyển lớp/ngừng học có kiểm tra ảnh hưởng. Finance bổ sung API student-summary; không cần migration. [Hướng dẫn và nghiệm thu](docs/management-ux/UX1-UX3.md).

**TB6:** Đã nghiệm thu thông báo đồng thời trên hai Academic, phục hồi worker và quyền hiện tại; bổ sung tự tải lại khi mạng trở lại, polling danh sách và xóa dữ liệu cũ khi đổi quyền. [Kết quả, benchmark local và giới hạn](docs/management-notifications/TB6.md).

**TB4–TB5:** Đã bổ sung chuông Topbar, trang thông báo và các nguồn sự kiện từ bốn service. Đọc/chưa đọc độc lập với công việc; kiểm tra lại quyền chi nhánh và phân công. Có migration V035, không xóa dữ liệu cũ. [Hướng dẫn và kiểm chứng](docs/management-notifications/TB4-TB5.md).

**Quản lý QL6:** đạt 15 nhóm nghiệm thu qua Auth/Academic/Finance/Teaching thật trên database bản sao, từ tiếp nhận đến thu phí, điểm danh, công bố điểm, hoàn thành và đóng lớp. Đối chiếu dữ liệu nguồn không đổi; tài nguyên tạm đã dọn. VNPAY/push Internet và kiểm thử tải là phạm vi riêng. [Bằng chứng và cách chạy lại](docs/management-ux/QL6.md).

**Quản lý QL4–QL5:** đã nối lớp → lịch buổi → điểm danh → bảng điểm, chuẩn hóa thao tác và đường quay lại. 139 tests, 22 UI QL4–QL5 và 22 UI hồi quy QL1–QL3 đạt; đọc kiểm tra 4 role/23 lượt màn hình. Web-admin local đã cập nhật. [Cách dùng và bằng chứng](docs/management-ux/QL4-QL5.md).

**Quản lý QL1–QL3:** đã rà soát 4 role/18 lượt màn hình, nối luồng tiếp nhận và học phí, thêm kiểm tra trước khi ghi phiếu. 134 tests/22 UI đạt; cập nhật riêng web-admin local. [Cách dùng và bằng chứng](docs/management-ux/QL1-QL3.md).

**Mobile MB6 (26/11/2026):** đã build/xác minh APK 1.2.0 (3), giữ chữ ký để cài đè bản trước. HTTPS tunnel chưa mở và chưa có thiết bị ADB; nghiệm thu native còn chờ. [APK, cài đặt và trạng thái](docs/student-app/MB6.md).

**Mobile MB4–MB5 (26/11/2026):** đã làm rõ học phí/phiếu thu/giao dịch, xử lý điều kiện thanh toán cũ, chặn tải file lặp và hủy khi rời màn hình; tối ưu badge/tiêu đề trên màn nhỏ. Source đã kiểm thử, APK mới và nghiệm thu thiết bị chờ MB6. [Chi tiết](docs/student-app/MB4-MB5.md).

**Mobile MB1–MB3 (26/11/2026):** đã rà soát APK/source, cải thiện đăng nhập/kết nối và lối vào nhanh điểm số/chuyên cần/tài liệu theo lớp. Chưa build APK mới hoặc nghiệm thu điện thoại. [Chi tiết và kiểm chứng](docs/student-app/MB1-MB3.md).

**Tiếp nhận TN3–TN4 (26/11/2026):** web đã thay modal cũ bằng Hồ sơ → Đăng ký → Xác nhận, chọn sẵn lớp mong muốn, kiểm tra hồ sơ tương tự và điều kiện, khôi phục khi mất phản hồi. Tạo lead có thể ghi nhận lớp/khung giờ ngay từ đầu. Đã kiểm thử cạnh tranh chỗ cuối và chống trùng trên MySQL; dữ liệu nghiệp vụ thật giữ nguyên. [Cách dùng và nghiệm thu](docs/intake/TN3-TN4.md).

**Tiếp nhận TN1–TN2 (26/11/2026):** bổ sung lớp/khung giờ mong muốn, liên kết lựa chọn website và lịch sử; API xem trước và xác nhận tạo/dùng hồ sơ kèm đăng ký lớp, kiểm tra đầu vào, hồ sơ tương tự và chống lặp. V033 giữ nguyên dữ liệu cũ, schema 100 bảng. Giao diện đã hoàn thiện tại TN3–TN4. [Hợp đồng API và bàn giao](docs/intake/TN1-TN2.md).

**Điểm số ĐS7–ĐS8 (25/11/2026):** thêm ba tab nghiệp vụ, tìm/lọc bảng điểm, lịch sử từng lần thi lại và CSV cá nhân/toàn lớp; đối chiếu điểm cũ có xem trước, cùng thang và xác nhận; chốt bản công bố để liên kết hoàn thành học vụ. Migration V032 giữ nguyên dữ liệu cũ, không tự chuyển điểm hay hoàn thành đăng ký. [Cách dùng, API, chuyển đổi và vận hành](docs/grading/DS7-DS8.md).

**Điểm số ĐS4–ĐS6 (25/11/2026):** đã bổ sung tính điểm, thi lại, IELTS/TOEIC, duyệt/công bố/thu hồi có bản chụp bất biến và kết quả học viên. Giữ nguyên điểm cũ. [Hướng dẫn, API và nghiệm thu](docs/grading/DS4-DS6.md).

**Điểm số ĐS1–ĐS3 (25/11/2026):** đã thêm quy chế có phiên bản, mặc định khóa học theo chi nhánh, bản chốt cho lớp và nhập kết quả nháp theo thang điểm/nhận xét. Giữ nguyên điểm cũ, chưa tự chuyển đổi hoặc công bố kết quả mới. [Phạm vi, API và hướng dẫn](docs/grading/DS1-DS3.md).

**Dữ liệu ảnh và tài liệu mẫu (25/11/2026):** đã bổ sung ảnh minh họa cho 4 chương trình/20 khóa học và 28 tài liệu PDF đã duyệt/chia sẻ tại 4 chi nhánh trong Docker. [Nội dung, nguồn ảnh và cách xem](docs/docker/sample-learning-media.md).

**Cloudinary CL3–CL4 (25/11/2026):** đã triển khai tải/thay/gỡ ảnh và thư viện ảnh theo quyền tại Nội dung website, có lối vào từ Khóa học/Chi nhánh/Giáo viên. Metadata được lưu trong media_assets; bảo vệ ảnh còn trong nội dung/lịch sử. 48 kiểm thử backend, 19 UI/Cloudinary, 9 API và hồi quy đạt. Schema hiện có 88 bảng. [Cách dùng và bàn giao](docs/docker/cloudinary-cl3-cl4.md).

**Cloudinary CL1?CL2 (25/11/2026):** ?? th?m API upload ?nh c?ng khai ? Academic (`GET /media/config`, `POST /media/images` d??i `/api/v1/academic`), mapping env Docker v? ki?m tra role/chi nh?nh, JPEG/PNG t?i ?a 5 MiB. ?? nghi?m thu upload th?t sau khi c?p nh?t quy?n key: 8 ki?m tra ??t, ?nh t?ng h?p ?? ???c x?a. [C?u h?nh v? c?ch x? l?](docs/docker/cloudinary-cl1-cl2.md).

**OPT4?OPT6 (25/11/2026):** th?m observation API/CPU/RAM, l?ch backup 02:00 v? log; ?? ?o baseline 80 request kh?ng l?i, ch?a c?n Redis/cache. H?i quy 18 ca Chrome v? 23 API ??t; xu?t schema hi?n t?i 87 b?ng, 944 c?t, 32 FK ?? ??i chi?u t?i li?u. C?n nghi?m thu thi?t b?/provider th?t v? c?p nh?t Class Diagram/b?o c?o. [Tr?ng th?i t?ng m?c](docs/docker/optimization-roadmap.md).

**OPT1?OPT3 (25/11/2026):** audit 62 r?ng bu?c v? 23 ki?m tra HTTP ??t; b? sung index tra c?u h?c vi?n theo chi nh?nh v? h?c ph? theo h?c vi?n/ng?y ??n h?n, gi? nguy?n d? li?u. Chu?n b? c?u h?nh provider v? callback VNPAY ri?ng cho Docker. T?ch h?p th?t ch? ngrok/Expo theo l?a ch?n ng??i d?ng. [B?n giao v? ph?n c?n m?](docs/docker/opt1-opt3-handoff.md).

**Docker DCK6 (25/11/2026):** hoàn tất bộ lệnh vận hành, backup/restore DB + tài liệu, thử cập nhật/rollback hai image web và restart toàn stack. 9 container healthy; Docker hiện có 419 tài khoản, 400 học viên, 20 khóa, 40 lớp. Kiểm tra đạt: 13 backup/restore, 8 lifecycle, 23 chức năng/phân quyền và 38 HTTP/web. [Hướng dẫn vận hành](docs/docker/dck6-handoff.md).

**Docker DCK4 (24/11/2026):** đã ghép React/Nginx tại http://localhost:15173 và Next standalone tại http://localhost:13000; 9 container healthy, Gateway http://localhost:18080. 38 kiểm tra cấu hình/HTTP và 18 kiểm tra Chrome đạt. Chạy `.\scripts\docker\compose.ps1 -Action up -Web -Assistant`; MySQL Docker vẫn rỗng, DCK5 mới restore tài khoản/nội dung. [Hướng dẫn đầy đủ](docs/docker/dck4-handoff.md).

**Docker DCK3 (24/11/2026):** Compose backend + MySQL đã chạy; 7 container backend healthy tại Gateway http://localhost:18080. Có 87 bảng rỗng, tách network/secret, volume DB/tài liệu và profile Assistant. 18 kiểm tra tích hợp đạt, đã thử tạo lại container và giữ dữ liệu/file. [Hướng dẫn và báo cáo DCK3](docs/docker/dck3-handoff.md).

**Docker DCK1–DCK2 (24/11/2026):** chuẩn hóa cấu hình/container DNS, thêm profile Docker và Dockerfile chung; sáu image backend đã build. 18 kiểm tra cấu hình/probe, 26 kiểm tra image/runtime và 3 test route đạt. Gateway/Assistant chạy thử thành công; MySQL/Compose và nghiệm thu bốn service DB thuộc DCK3/DCK5. [Hướng dẫn Docker](docs/docker/README.md) · [Lộ trình](docs/docker/roadmap.md).

**Website U7 (20/11/2026):** hoàn tất nghiệm thu local với 5 service thật/MySQL bản sao, Chrome và Edge; zoom thật 200%, bàn phím và focus form đã kiểm tra. Build/TypeScript/lint đạt; nguồn DB không đổi, database tạm đã dọn. Điện thoại thật/Safari/Firefox chưa kiểm thử. [Bàn giao và kết quả](docs/course-classification/u7-handoff.md).

**Website U4–U6 (20/11/2026):** chỉnh danh sách/bộ lọc, trang chi tiết và form tư vấn; giữ ngữ cảnh khi đổi trang, sửa tải tùy chọn và retry. Build/TypeScript/lint toàn website đạt, 207 kiểm tra fixture đạt. U7 còn nghiệm thu backend/MySQL và thiết bị thật. [Bàn giao và ảnh](docs/course-classification/u4-u6-handoff.md).

**Website U1–U3 (20/11/2026):** chuẩn hóa font Việt Be Vietnam Pro local, token, header/sticky và trang chủ responsive. Build/TypeScript và lint phần sửa đạt; 55 kiểm tra UI trên cổng 3000 và 38 hồi quy fixture đạt. Lint toàn website còn lỗi cũ ở form/catalog; U4–U7 còn mở. [Bàn giao và ảnh](docs/course-classification/u1-u3-handoff.md).

**Website D5–D8 (17/11/2026):** đã xuất bản local 4 chương trình, 4 chi nhánh, 20 khóa, 4 lớp tuyển sinh và 8 giáo viên; menu theo nhóm/program và luồng tư vấn giữ ngữ cảnh. 54 kiểm tra API qua 5 service thật, 59 kiểm tra Chrome và 6 unit test đạt. Có audit/tái tạo/dry-run và kiểm chứng xuất bản lặp; chưa thử lại APK/model/VNPAY thật. [Bàn giao, cách chạy, ảnh và giới hạn kiểm chứng](docs/course-classification/d5-d8-handoff.md).

**Làm mới dữ liệu D1–D4 (16/11/2026):** đã backup/phục hồi thử rồi thay dữ liệu nghiệp vụ local; giữ 419 tài khoản, nhân sự và phân quyền. Bộ mới: 20 khóa đủ phân loại, 40 lớp, 400 học viên, 432 ghi danh, 298 phiếu thu; 64 kiểm tra MySQL đạt. Phiên cũ hết hiệu lực, đăng nhập lại. Website đã được xuất bản tiếp ở D5. [Bàn giao, tài khoản mẫu và cách kiểm tra](docs/course-classification/d1-d4-handoff.md).

**Phân loại khóa G8 (16/11/2026):** sửa hiển thị chương trình cũ và snapshot lớp trên website; 362 test, 49 kiểm tra Chrome đạt. Giữ `type` để tương thích. Thiếu phân loại của 16 khóa cũ sau đó được giải quyết bằng bộ mẫu mới D4. Chưa thử APK/model thật. [Bàn giao G8](docs/course-classification/g8-handoff.md).

**Phân loại khóa G7 (16/11/2026):** chatbot/MCP tra cứu và đếm khóa theo chương trình/đối tượng chuẩn, không đếm trùng khóa nhiều đối tượng; 397 kiểm thử H2/offline đạt. Restart academic-service và assistant-service, mở hội thoại mới. Chưa thử model thật. [Bàn giao và câu hỏi mẫu](docs/course-classification/g7-handoff.md).

**Phân loại khóa G5–G6 (16/11/2026):** website/CMS và API/app học viên đã đồng bộ; 78 test backend, 38 Chrome đạt. Chưa build APK mới. [Bàn giao](docs/course-classification/g5-g6-handoff.md).

**Phân loại khóa G3–G4 (16/11/2026):** API chuẩn, chương trình/đối tượng dạng danh mục, bảo vệ policy/lớp và phiên bản phân loại; 51 test backend đạt. Cần restart academic-service và web quản lý cùng nhau. [Bàn giao](docs/course-classification/g3-g4-handoff.md).

**Phân loại khóa học G1–G2 (16/11/2026):** chuẩn hóa chương trình/đối tượng, áp dụng V026 local và gắn chương trình cho 16 khóa; đối tượng còn chờ xác nhận. [Quy tắc và lộ trình](docs/course-classification/roadmap.md) · [Bàn giao](docs/course-classification/g2-handoff.md).

**Website L8–L9:** quản trị nội dung, lịch sử và quyền nhánh; 106 test backend/35 Chrome đạt. Nghiệm thu MySQL/APK còn mở. [Bàn giao](docs/website-l8-l9.md).

**Website L6–L7:** form tư vấn → lead có đồng ý/chống trùng/phân nhân sự, giao diện khóa–lớp–chi nhánh và giáo viên công khai. [API, cấu hình và vận hành](docs/website-l6-l7.md).

**Website L4–L5:** catalog công khai và metadata xuất bản; website đọc dữ liệu đã duyệt qua gateway. [API, migration và hướng dẫn](docs/website-l4-l5.md) · [Lộ trình](docs/website-roadmap.md).



**S4–S5 hoàn thành (14/11/2026):** cài đặt theo tài khoản, thông tin trung tâm và ba mục cuối sidebar đã nối đầy đủ. V022 đã áp dụng local. [Bàn giao và kiểm tra desktop/mobile](docs/improvements/company-settings-s4-s5.md).

**Công ty/Hỗ trợ — S1–S3 (14/11/2026):** cơ cấu, chức vụ, danh bạ công việc và hỗ trợ nội bộ theo role; V021 đã áp dụng local. [Bàn giao và API](docs/improvements/company-support-s1-s3.md).

**Dữ liệu mẫu hiện tại (14/11/2026):** 4 chi nhánh, 400 học viên, 80 lead, 16 lớp; admin1 phụ trách CN01–CN02, admin2 phụ trách CN03–CN04. Mật khẩu mẫu đã đổi thành `123456`. [Tài khoản, phân công và số liệu](docs/demo/four-branches.md).

**Cập nhật G4–G6 (14/11/2026):** vòng đời nhân sự, ngày kết thúc, người giám hộ, bảo toàn lịch sử và bộ mẫu đã nạp. [Bàn giao, tài khoản mẫu và cách chạy](docs/improvements/identity-g4-g6.md).

**G1–G3 chuẩn hóa danh tính (14/11/2026):** mã HV ngắn, mã nhân sự NS/GV, chặn đổi role trực tiếp và seed chi nhánh opt-in. Migration V019 đã áp dụng local; chưa nạp dữ liệu mẫu. [Bàn giao và cách chạy](docs/improvements/identity-g1-g3.md).

**R7–R8 (13/11/2026):** R7 đã triển khai alias và hội thoại tiếp nối. R8: 120/120 ca host/MCP đạt; Gemini thật đạt 4 ca, timeout 1 ca, 115 ca chưa chạy nên **chưa đóng nghiệm thu R8**. Assistant 340 ca đạt (2 live opt-in bỏ qua), web 125 ca đạt; build/lint đạt. [Bàn giao, giới hạn và cách chạy lại](docs/assistant/r7-r8-completion.md).

**Trợ lý R5–R6 (13/11/2026):** bổ sung công nợ, dòng tiền/hủy/hoàn theo kỳ, chăm sóc/support và thống kê tổ chức theo quyền. [Bàn giao, định nghĩa metric và cách chạy](docs/assistant/r5-r6-completion.md) · [Audit 120 câu](docs/assistant/readonly-audit.md). Hiện có 278 API chính, 36 tool MCP khác nhau; R7–R8 và nghiệm thu model thật còn mở.

**Trợ lý R3–R4 (13/11/2026):** bổ sung khóa/lớp/lịch, phòng/giáo viên không trùng buổi đã lưu, sĩ số hiệu lực, chuyên cần và điểm thiếu. [Bàn giao, giới hạn và cách chạy](docs/assistant/r3-r4-completion.md). Tại mốc này có 268 API chính, 26 tool MCP khác nhau.

**Trợ lý R1–R2 (13/11/2026):** thêm tra cứu/đếm giáo viên, nhân viên, bằng cấp theo quyền và lớp/khóa được giao; cập nhật chọn người trùng tên trên web. [Bàn giao, API, kiểm thử và cách khởi động](docs/assistant/r1-r2-completion.md). Tại mốc này có 259 API chính và 17 tool MCP khác nhau.

**Khắc phục AI chậm (13/11/2026):** Google trả 503 quá tải cho Gemini 3.8; đã đổi sang gemini-3.1-flash-lite theo lựa chọn người dùng. Bốn luồng Gemini + MCP thật trên dữ liệu tổng hợp đạt, khoảng 1,3–4,8 giây/luồng; thêm timeout 10 giây và cooldown sau lỗi. 124 test assistant, 121 frontend đạt; 1 live opt-in skip trong bộ mặc định. [Bằng chứng, cấu hình và cách restart](docs/assistant/troubleshooting.md). C7 với API nghiệp vụ/MySQL thật vẫn chưa hoàn tất.

**Trợ lý — C6 (13/11/2026):** đã có drawer chat Ant Design + styled-components cho bốn role web, card/choice/phân trang, scope, điều hướng chi nhánh và xử lý lỗi/response cũ. 119 test web, 123 assistant và 10 gateway đạt tại mốc C6, 1 live opt-in skip; build web/backend đạt. [Bàn giao, ảnh UI và cách chạy C6](docs/assistant/c6-completion.md). Bản sửa model và kiểm thử bổ sung ở ghi chú phía trên.

**Trợ lý — C5 (13/11/2026):** đã tăng cường kiểm chủ đề/scope, dữ liệu chứa injection, body chunked/JSON, link điều hướng, quota theo account và audit không lộ nội dung. 123 test assistant đạt, 1 live opt-in skip. [Bàn giao C5 và hạn mức](docs/assistant/c5-completion.md). C5 không đổi database/web/mobile; C6 phía trên bổ sung UI.

**Trợ lý — C4 (13/11/2026):** đã có backend Gemini + MCP, 3 API assistant, hội thoại theo phiên/scope, chọn thực thể trùng tên và kết quả từ dữ liệu nguồn. 61 test assistant và 9 gateway đạt tại mốc C4; 1 live smoke skip trong bộ mặc định. Gemini thật chưa nghiệm thu do timeout/503. [Bàn giao C4 và cách cấu hình](docs/assistant/c4-completion.md).

**Trợ lý — C3 (13/11/2026):** thêm assistant-service và MCP nội bộ chỉ đọc bằng SDK Java 2.0.0; 24 test cùng JAR smoke đạt tại mốc C3. [Bàn giao C3, schema và cách chạy](docs/assistant/c3-completion.md). C4 phía trên bổ sung HTTP chat và Gemini.


**Trợ lý — C2 (13/11/2026):** đã bổ sung 13 API chỉ đọc, lọc tiền khóa học, truy vấn học viên/lớp/điểm danh/điểm và ưu tiên lead theo quyền. 470 test ba service thay đổi đạt (28 test C2 mới). [Bàn giao, API và cách chạy](docs/assistant/c2-completion.md). Khởi động lại academic/finance/teaching; không có migration mới, chưa gọi Gemini hoặc triển khai MCP/chat UI.

**Trợ lý Gemini + MCP — C1 (13/11/2026):** đã hoàn thành khảo sát, phạm vi nghiệp vụ, ma trận quyền, danh mục công cụ và bộ nghiệm thu dự kiến. [Kế hoạch C1–C7 và tài liệu C1](docs/assistant/README.md). Chưa triển khai runtime chatbot hoặc gọi model; bước tiếp theo là C2.


**Web W6–W8 (13/11/2026):** đã triển khai học vụ/giảng dạy, dashboard theo role và chuẩn hóa UI. 518 test backend, 109 web, 81 mobile đạt. [Bàn giao, ảnh, cách chạy và nghiệm thu còn lại](docs/improvements/web-w6-w7-w8-completion.md). Khởi động lại academic/finance; không có migration mới. UI tự động dùng fixtures; chưa nghiệm thu APK trên điện thoại và hệ thống thật cho đợt này.


**Web W3–W5 (13/11/2026):** đã cập nhật tìm kiếm/liên kết tài chính, hỗ trợ gắn UUID giao dịch và hồ sơ học viên. [Bàn giao, API, migration và cách chạy bản mới](docs/improvements/web-w3-w4-w5-completion.md). Cần chạy lại academic/finance/teaching; không tạo lại database. [Lộ trình web](docs/improvements/web-management-upgrade-roadmap-2026-11-13.md).

**Giai đoạn 6 hoàn thành (11/11/2026):** [Báo cáo và ZIP bàn giao](docs/reviews/2026-11-11-phase-6-completion.md). Đúng gói release đạt 86 ca tích hợp, UI 4 role và backup/restore; ZIP 990 file đã đối chiếu hash. Còn thông tin khảo sát và hồ sơ nộp cần bổ sung.

**Cập nhật giai đoạn 5 (11/11/2026):** [Nghiệm thu bản hiện tại và backup/restore](docs/reviews/2026-11-11-phase-5-completion.md):335 BE,96 FE,86 ca tích hợp,12 UI bổ sung trước/sau restore. F13/V011 đã sửa trên database gốc sau backup, dữ liệu/tài khoản giữ nguyên. Bản ZIP mới thuộc giai đoạn6.


**Cập nhật giai đoạn 4 (11/11/2026):** [Bộ demo qua API thật:40 API+8SQL+4UI](docs/reviews/2026-11-11-phase-4-completion.md), [lệnh mở/tái tạo](scripts/demo-phase4/README.md). Database nguồn giữ nguyên; phát hiện F13 cần đối chiếu migration V011 của schema nguồn.


**Cập nhật giai đoạn 3 (11/11/2026):** [Time-grid: URL, bộ lọc và tách nguồn tải dữ liệu](docs/reviews/2026-11-11-phase-3-completion.md); 96 tests FE đạt, browser với API giả lập.


**Cập nhật giai đoạn 2 (11/11/2026):** [Lịch sử trước/sau, trang chương trình và dọn code cũ](docs/reviews/2026-11-11-phase-2-completion.md); 89 tests FE đạt, chưa nghiệm thu lại full-stack.


**Rà soát hiện trạng 11/11/2026:** [Giai đoạn 1 — ma trận yêu cầu, 12 công việc và lộ trình sửa](docs/reviews/2026-11-11-phase-1-current-state.md). Phân biệt source hiện tại, fixture xem UI và bằng chứng G20 trước cập nhật; chưa nghiệm thu lại toàn hệ thống.


**Nghiệm thu lại G17–G18 ngày 10/11/2026:** 86 kiểm tra API/MySQL/Edge thật đạt trên schema riêng; source database không đổi. [Hướng dẫn chạy/demo](deployment/acceptance-g17-g18.md) · [G17](docs/thesis-progress/G17.md) · [G18](docs/thesis-progress/G18.md). G15–G16 đã sửa theo source; [G19](docs/thesis-progress/G19.md) đã đồng bộ bản thảo/demo/slide và số liệu. [G20](docs/thesis-progress/G20.md) đã đạt release local900artifact,86ca, restore và demo4role; bản nộp/production còn checklist.

Backend quản lý trung tâm ngoại ngữ nhiều chi nhánh, gồm **4 service nghiệp vụ và 1 API Gateway**.
[Mở demo release đã phục hồi](deployment/defense-rehearsal-checklist.md) · [Hồ sơ bàn giao](docs/thesis-progress/G20.md).

Bản thảo khóa luận: [mục lục](docs/thesis/report/index.md) · [demo](docs/thesis/report/kich-ban-demo.md) · [nội dung slide/hỏi đáp](docs/thesis/report/slide-va-cau-hoi-bao-ve.md).

Stack hiện tại: Java 21, Spring Boot 4.1.1, Maven, MySQL; kiểm thử dùng H2/mock/HTTP stub.
Ngày nghiệp vụ dùng múi giờ `Asia/Ho_Chi_Minh`.

## Cập nhật: cải thiện giai đoạn 1–2

Đã hỗ trợ Admin/Teacher nhiều chi nhánh, Staff tối đa một chi nhánh; Super Admin phân công và xem lịch sử.
Sidebar có bộ chọn chi nhánh; dashboard/báo cáo Admin có chế độ tất cả chi nhánh được giao.
Áp dụng migration V001 trước khi chạy bản mới. Database local đã chuyển dữ liệu, không cần tạo lại.
Chi tiết: [Quyền, API, migration và hướng dẫn](docs/improvements/phase-one-multi-branch.md).

Đã hoàn thiện đổi/cấp lại mật khẩu, bắt buộc đổi mật khẩu tạm, đăng xuất tất cả phiên và sửa liên hệ cá nhân. Áp dụng thêm migration V002; mật khẩu tài khoản local hiện có được giữ nguyên.
Hướng dẫn: [Cải thiện giai đoạn 2](docs/improvements/phase-two-account-security.md).

## Tra cứu nhanh

| Cần tìm | Tài liệu |
|---|---|
| Lộ trình hoàn thiện theo đề cương khóa luận (07/11/2026) | **[Kế hoạch T1–T6 và tiêu chí nghiệm thu](docs/thesis-completion-roadmap.md)** |
| G01: yêu cầu, quy tắc và bàn giao triển khai | [Bộ tài liệu khóa luận](docs/thesis/README.md) · [Bàn giao G01](docs/thesis-progress/G01.md) |
| Toàn bộ endpoint, method, quyền và query | **[Danh sách 173 API hiện có](docs/api-list.md)** |
| Body mẫu, response, trạng thái và quy tắc gọi API | [Hợp đồng API](docs/api-contracts.md) |
| Lý do chọn các quy tắc nghiệp vụ | [Quyết định triển khai](docs/implementation-decisions.md) |
| Sơ đồ class theo service | [Domain model — PlantUML](docs/domain-model.puml) |
| Chạy với dữ liệu MySQL cũ | [Migration](docs/migrations/README.md) |
| Kết quả kiểm thử và giới hạn đã xác minh | [Verification](docs/verification.md) |
| Frontend giai đoạn 1: Chi nhánh, Tài khoản và phiên đăng nhập | [Giai đoạn 1](../../language-center-web-frontend/docs/phase-one.md) |
| Frontend giai đoạn 2: Khóa học, Phòng, Lớp và Lịch | [Giai đoạn 2](../../language-center-web-frontend/docs/phase-two.md) |

Tài liệu trong `docs/api-list.md` và `docs/api-contracts.md` mô tả code hiện tại.
Những tài liệu có nhãn **Historical reference** và collection Postman academic cũ chỉ để tham khảo.

## 1. Kiến trúc và cổng

Frontend gọi `http://localhost:8080/api/v1/...`. Khi kiểm tra riêng service, đổi cổng và giữ nguyên path.

| Service | Cổng | Prefix | Trách nhiệm | API chính |
|---|---:|---|---|---:|
| auth-service | 8081 | `/api/v1/auth` | Đăng nhập, tài khoản, phân công chi nhánh, hồ sơ nhân sự, danh sách giáo viên | 24 |
| academic-service | 8082 | `/api/v1/academic` | Chi nhánh, Lead, học viên, khóa, phòng, lớp, lịch, đăng ký, điểm danh, thống kê vận hành | 135 |
| teaching-service | 8083 | `/api/v1/teaching` | Bài kiểm tra, điểm, lịch sử sửa điểm, tài liệu và đánh giá | 37 |
| finance-service | 8084 | `/api/v1/finance` | Học phí, phiếu thu, công nợ và báo cáo doanh thu | 17 |
| api-gateway | 8080 | Cả 4 prefix trên | Định tuyến, CORS, chuyển tiếp JWT | Không có controller nghiệp vụ |

Tổng hiện tại: **213 API chính**, thêm 3 alias học phí cũ và 2 endpoint chẩn đoán trực tiếp service.
Gateway giữ nguyên đường dẫn, không bỏ `/api/v1`.

```mermaid
flowchart LR
  FE["Frontend :5173"] --> GW["API Gateway :8080"]
  GW --> AU["Auth :8081"]
  GW --> AC["Academic :8082"]
  GW --> TE["Teaching :8083"]
  GW --> FI["Finance :8084"]
  AU --> DB[("MySQL language_center_db")]
  AC --> DB
  TE --> DB
  FI --> DB
```

Dùng chung database nhưng mỗi service chỉ truy cập bảng mình sở hữu.
Tham chiếu sang service khác dùng ID, DTO/snapshot và HTTP, không tạo quan hệ JPA xuyên service.
Finance giữ tên bảng cũ `tuition`; API chính dùng `/tuitions`.

| Service gọi | Service nhận | Mục đích |
|---|---|---|
| Auth | Academic | Kiểm tra chi nhánh khi tạo tài khoản |
| Academic | Auth | Xác minh giáo viên và lấy tên chính xác |
| Academic | Finance | Tạo học phí sau khi commit đăng ký |
| Finance | Academic | Đọc đăng ký và giá học phí đã chốt |
| Teaching | Academic | Kiểm tra quyền lớp, khóa học và học viên |

Các lời gọi này chuyển tiếp JWT của người đang thao tác.

## 2. Chạy dự án

### Yêu cầu

- JDK 21; Maven để chạy lệnh ở root, hoặc Maven Wrapper trong từng service.
- MySQL và database `language_center_db`; mặc định kết nối `localhost:3308`.
- Database cũ cần được đối chiếu theo [hướng dẫn migration](docs/migrations/README.md).
- Chạy lệnh dưới đây từ thư mục chứa README này.

### Cấu hình môi trường

Tạo `.env.local` từ [mẫu cấu hình](.env.example) nếu chưa có:

```powershell
if (-not (Test-Path .env.local)) {
    Copy-Item .env.example .env.local
}
```

Điền các biến chính:

| Biến | Ý nghĩa / mặc định |
|---|---|
| `DB_URL` | Một database dùng chung; mặc định MySQL 3308/language_center_db |
| `DB_USERNAME` | Mặc định root |
| `DB_PASSWORD` | Bắt buộc điền |
| `JWT_SECRET` | Bắt buộc, ít nhất 32 byte UTF-8; **cùng một giá trị ở cả 4 service** |
| `JWT_EXPIRATION` | Mặc định 86400000 ms = 24 giờ |
| `DDL_AUTO` | Mặc định update khi phát triển; sau migration đã kiểm chứng nên dùng validate |
| `AUTH_URL / ACADEMIC_URL / TEACHING_URL / FINANCE_URL` | Địa chỉ service; mặc định localhost theo bảng cổng |
| `DOCUMENT_STORAGE` | Tùy chọn; mặc định storage/documents bên trong thư mục chạy teaching |
| `AUTH_BOOTSTRAP_ENABLED` | Mặc định false; khởi tạo SA một lần khi bảng accounts rỗng |

Các file `application.properties` tự import `.env.local` dạng `KEY=value` ở thư mục root
hoặc thư mục service; không cần đặt dấu nháy quanh giá trị. `.env.local` đã được gitignore.
`run-service.ps1` cũng nạp file cấu hình vào tiến trình trước khi chạy Maven.

### Khởi động

Mở **mỗi lệnh trong một terminal riêng**, theo thứ tự:

```powershell
.\scripts\run-service.ps1 academic-service
.\scripts\run-service.ps1 auth-service
.\scripts\run-service.ps1 finance-service
.\scripts\run-service.ps1 teaching-service
.\scripts\run-service.ps1 api-gateway
```

Có thể truyền `-EnvFile <đường-dẫn>` để dùng file cấu hình khác.
Cả 5 service có thể được phát triển/chạy riêng; các thao tác gọi liên service cần service phụ thuộc đang hoạt động.
Academic seed hai chi nhánh ID 1 và 2 khi bảng branches rỗng.

Để dùng Maven cài trên máy thay cho script, mở terminal ở thư mục service và chạy:

```powershell
cd auth-service
mvn spring-boot:run
```

Import `.env.local` được khai báo trong `application.properties`; Maven không tự đọc file này.

### Tài khoản đầu tiên

Nếu bảng `accounts` rỗng, đặt trong `.env.local`:

```dotenv
AUTH_BOOTSTRAP_ENABLED=true
AUTH_BOOTSTRAP_USERNAME=<ten-dang-nhap>
AUTH_BOOTSTRAP_PASSWORD=<mat-khau-rieng>
```

Tên đăng nhập dùng 3–50 ký tự chữ/số hoặc `_.@-`. Mật khẩu bootstrap ít nhất 12 ký tự,
không quá 72 byte UTF-8. Khởi động auth một lần, sau đó tắt bootstrap.
Nếu đã có tài khoản, bootstrap không tạo thêm và không ghi đè.

### Đăng nhập và kiểm tra JWT

Thay hai giá trị minh họa bằng tài khoản thực tế:

```powershell
$baseUrl = "http://localhost:8080"
$loginBody = @{
    username = "<ten-dang-nhap>"
    password = "<mat-khau>"
} | ConvertTo-Json

$login = Invoke-RestMethod -Method Post -Uri "$baseUrl/api/v1/auth/login" `
    -ContentType "application/json" -Body $loginBody
$headers = @{ Authorization = "Bearer $($login.token)" }

Invoke-RestMethod -Uri "$baseUrl/api/v1/auth/me" -Headers $headers
```

Frontend dev origin được cấu hình là `http://localhost:5173`.
Khi gọi qua gateway, gateway xử lý CORS; các service vẫn hỗ trợ gọi trực tiếp khi phát triển.

## 3. Vai trò và quy tắc cần nhớ

| Vai trò | Phạm vi | Quyền chính |
|---|---|---|
| SUPER_ADMIN | Toàn chuỗi | Quản lý chi nhánh, tạo Admin, vận hành và báo cáo toàn hệ thống |
| ADMIN | Một hoặc nhiều chi nhánh được phân công | Quản lý nghiệp vụ, tạo Staff/Teacher, điều chỉnh học phí, sửa điểm có lý do, duyệt tài liệu |
| STAFF | Một chi nhánh | Lead, học viên, lớp và đăng ký, điểm danh, thu tiền; không xem báo cáo doanh thu |
| TEACHER | Một hoặc nhiều chi nhánh; chỉ lớp được giao | Xem lớp/lịch, điểm danh, kiểm tra/điểm, đăng tài liệu; không truy cập tài chính |

- `teacherId` của lớp là **profileId giáo viên**, không phải accountId.
- `recordedBy/enteredBy/uploadedBy` là accountId của người thao tác.
- Phạm vi A/S/T lấy từ phân công hiện tại trong Auth. `X-Branch-Id` chọn chi nhánh làm việc; query/body chỉ được chọn chi nhánh đã phân công. `branchId` của tài khoản là chi nhánh chính.
- SA chọn branchId khi tạo dữ liệu theo chi nhánh; khóa học chung là ngoại lệ với branchId=null.
- Số điện thoại học viên có thể trùng; server sinh studentCode.
- S không tạo khóa học/đổi giá, không sửa lịch; khi sửa lớp phải giữ teacher/room/course/dates.
- Một lớp tối đa một slot cho mỗi ngày trong tuần; sĩ số và xung đột lịch được kiểm tra khi đăng ký/đổi lịch.
- Trạng thái lớp: UPCOMING/ONGOING/FINISHED. Trường `full` thể hiện đủ chỗ; không PATCH FULL.
- Chuyển lớp cùng khóa/cùng chi nhánh giữ billingEnrollmentId và học phí gốc.
- Payment chỉ được thêm; retry dùng lại requestKey, khoản thu không được vượt số dư.
- A/SA chỉ sửa điểm đã có và phải ghi reason; người nhập ban đầu được giữ.
- S chỉ xem/tải tài liệu APPROVED; T chỉ xem/tải tài liệu mình đăng.
- JWT mặc định hết hạn sau 24 giờ. Các service đọc phiên hiện tại từ Auth mỗi request; khóa tài khoản và thu hồi phân công có hiệu lực ở yêu cầu tiếp theo.

Quyền chi tiết và các ngoại lệ có tại [danh sách API](docs/api-list.md).

## 4. Luồng nghiệp vụ để đọc lại nhanh

| Bước | Thao tác |
|---|---|
| Chuẩn bị | SA tạo A; A tạo S/T. Tạo khóa học → phòng → lớp → lịch học. |
| Tư vấn | Tạo Lead → CONTACTED/CONSULTING → POST /leads/{id}/convert → lấy Student ID. |
| Xếp lớp | POST /enrollments với studentId và classId; kiểm tra cùng chi nhánh, sĩ số, lịch. |
| Học phí | Sau commit, academic gọi finance. Nếu lỗi, đăng ký vẫn còn; dùng /enrollments/{id}/tuition/retry. |
| Thu tiền | Tra Tuition → POST /payments cho từng đợt, mỗi khoản thu dùng requestKey riêng. |
| Học tập | Lấy sheet → gửi điểm danh cả lớp. Tạo Exam → PUT Grade. Upload tài liệu → A duyệt. |
| Báo cáo | Academic: vận hành; Finance: doanh thu/công nợ; Teaching: đánh giá học viên. |

Các ID trong body mẫu phải thay bằng ID thực tế từ response; không mặc định fixture có sẵn.
Hợp đồng request/response và ví dụ đầy đủ nằm trong [API contracts](docs/api-contracts.md).

## 5. Kiểm thử

```powershell
mvn clean test
```

Chạy một service hoặc một lớp test:

```powershell
mvn -f finance-service/pom.xml test
mvn -f finance-service/pom.xml "-Dtest=FinanceTransactionTest" test
```

Kết quả xác minh code gần nhất: **29 test đạt** — Auth 6, Academic 7, Finance 6, Teaching 7, Gateway 3.
Đây là baseline backend ngày 02/11/2026. Đợt giai đoạn 1 ngày 04/11/2026 đã chạy lại toàn bộ
Auth với **10 test đạt**, frontend 18 test và 25 kiểm tra trình duyệt trên luồng tổ chức/tài khoản;
xem chi tiết phạm vi trong verification.
Test dùng H2 trong bộ nhớ, mock hoặc HTTP stub, không kết nối MySQL đang dùng.
Bao gồm kiểm tra quyền, lịch sử điểm danh, finance lỗi sau commit, chuyển lớp giữ học phí,
thu tiền đồng thời/chống gửi lặp, truy vấn báo cáo, bảo vệ file và CORS.
Chi tiết tại [verification](docs/verification.md).

## 6. Cấu trúc và vị trí đọc code

```text
pom.xml                         # Maven root: chạy kiểm thử cả 5 project
auth-service/                   # controller, service, entity, repository, security
academic-service/               # package theo từng tính năng vận hành
finance-service/                # tuition, payment, stats
teaching-service/               # exam, grade, document, integration
api-gateway/                    # route properties và reactive security
scripts/run-service.ps1         # nạp .env.local và chạy một service
docs/api-list.md                # endpoint hiện có
docs/api-contracts.md           # body, response và hành vi
docs/domain-model.puml          # mô hình class cập nhật
docs/migrations/                # preflight, chuẩn bị schema, hướng dẫn đối soát
```

Mỗi tính năng thường có Controller → Service → Repository, Entity và DTO.
Đọc security/BranchScope trước khi thay đổi quyền; đọc DTO trước khi nối frontend.

## 7. Lỗi thường gặp và giới hạn hiện tại

| Hiện tượng | Điểm cần kiểm tra |
|---|---|
| Không khởi động vì thiếu cấu hình | DB_PASSWORD/JWT_SECRET; dùng run-service.ps1 để nạp .env.local |
| Login được nhưng gọi service khác 401 | JWT_SECRET ở các tiến trình có giống nhau; token có hết hạn không |
| 403 hoặc không thấy dữ liệu | role, branchId, profileId và quyền lớp/tài liệu |
| Tạo lớp thất bại | Giáo viên hoạt động đúng chi nhánh, phòng dùng được, khóa mở và các giới hạn sĩ số/lịch |
| Đăng ký còn nhưng chưa có học phí | tuitionDelivery; kiểm tra finance rồi retry. Học phí cũ chưa gắn Enrollment phải đối soát trước. |
| 409 khi thu tiền | Số dư còn lại, requestKey trùng khác nội dung hoặc dữ liệu đang được cập nhật |
| Lỗi schema khi dùng database cũ | Thực hiện migration trên bản sao; không coi ddl-auto=update là quy trình chuyển dữ liệu đầy đủ |

**Chưa xác minh migration và toàn luồng trên MySQL thực tế.** Code cũ có các mapping trùng
và dữ liệu tài chính chưa đủ ràng buộc; xem [migration](docs/migrations/README.md) trước khi chạy với dữ liệu đó.

Ngoài phạm vi hiện tại: Student Portal, VNPay, refresh token, khôi phục mật khẩu tự động qua email/OTP,
hoàn tiền, chuyển lớp khác khóa/chi nhánh, Expense/Invoice/Promotion/Facility.
Chưa tích hợp Swagger/OpenAPI UI. Không có tài khoản/mật khẩu mặc định hoặc endpoint đăng ký công khai.

## Cải thiện 3: buổi học thực tế

Đã triển khai lịch theo ngày, nghỉ/học bù, đổi phòng/dạy thay, điểm danh theo buổi và audit sửa điểm danh. Xem [hướng dẫn và migration](docs/improvements/phase-three-class-sessions.md). Khởi động lại các service và tải lại frontend sau nâng cấp.

## Cải thiện 4: vòng đời học viên

Bảo lưu có ngày dự kiến, cập nhật kế hoạch, học lại/chuyển lớp giữ học phí, lịch sử có lý do/phiên bản. Bảng điểm dùng roster tại ngày thi, chốt khi bắt đầu nhập điểm. [Hướng dẫn và V004](docs/improvements/phase-four-learning-lifecycle.md).

## Cải thiện 5: sổ tài chính

Điều chỉnh có audit/version/requestKey; tiền dư, đảo phiếu thu nhầm và hoàn tiền; báo cáo thu gốc/đảo/hoàn/ròng và đối soát nội bộ. [Hướng dẫn/V005](docs/improvements/phase-five-finance-ledger.md). Khởi động lại finance-service và tải lại frontend.

## Cải thiện 6: chăm sóc lead và revision tài liệu

Đã hoàn thành lịch hẹn/lịch sử/bàn giao lead, gửi lại tài liệu có phiên bản, bảo vệ cập nhật đồng thời và form chưa lưu. **115 API chính**, 166 backend tests / 72 frontend tests / 41 kiểm tra tích hợp và UI. [Hướng dẫn, giới hạn và V006](docs/improvements/phase-six-care-documents-experience.md). Khởi động lại Auth/Academic/Teaching/Finance và tải lại frontend.

## Cải thiện 7: triển khai và backup/restore

Đã bổ sung profile `prod`, Actuator health, CORS theo môi trường, log request ID, backup SQL/file có checksum và restore diễn tập trên database riêng. Có công cụ đóng gói release FE/JAR và cấu hình reverse proxy mẫu. Xem [runbook giai đoạn 7](docs/improvements/phase-seven-deployment.md) trước triển khai; không chạy production bằng `ddl-auto=update`. Chưa publish hoặc cấu hình máy chủ/domain/TLS.

## Hoàn thiện G02–G03: giáo viên

Đã có sửa hồ sơ/version/audit, tìm theo họ tên, trạng thái làm việc và danh sách bàn giao lớp/buổi; giữ khóa đăng nhập riêng. [G02](docs/thesis-progress/G02.md) · [G03](docs/thesis-progress/G03.md). V007 chỉ đã áp dụng trên bản sao thử, cần sao lưu và áp dụng cho database đang dùng trước Auth mới; khởi động Academic mới trước Auth rồi tải lại FE. Không reset dữ liệu.

## G04–G05 đã triển khai — 08/11/2026

Chương trình/thang trình độ; điều kiện đầu vào tách mục tiêu đầu ra, phiên bản bất biến và snapshot của lớp; hồ sơ đánh giá đầu vào theo chương trình, xác nhận/thay thế/thu hồi có lịch sử. FE dùng các trang Khóa học, Lớp học và tab Đánh giá đầu vào trong hồ sơ Học viên. [Bàn giao G04](docs/thesis-progress/G04.md) · [G05](docs/thesis-progress/G05.md).

**Trước khi chạy Academic mới:** backup SQL/file, đối soát và áp dụng V007 (nếu thiếu), V008, V009 theo [migration](docs/migrations/README.md), rồi restart Academic. Mới diễn tập trên database restore riêng; chưa nâng schema database nguồn. Không reset dữ liệu hoặc tự map text trình độ cũ. Bước tiếp: G06 — kiểm tra phù hợp/gợi ý lớp; chưa thay đổi điều kiện ghi danh trong G04/G05.

## G06–G07 hoàn thành — 08/11/2026

Ghi danh/chuyển/học lại có kiểm tra phù hợp theo điều kiện lớp và assessment, gợi ý có lý do và snapshot căn cứ. Staff đề nghị, SA/Admin duyệt ngoại lệ; không nới sĩ số/lịch/chi nhánh. Retry cùng approval trả cùng đăng ký. FE hoàn thiện trong trang Đăng ký & xếp lớp. [G06](docs/thesis-progress/G06.md) · [G07](docs/thesis-progress/G07.md).

Trước Academic mới: backup và áp dụng các migration còn thiếu đến **V010** theo [hướng dẫn](docs/migrations/README.md), restart Academic và tải lại FE. Database chính chưa nâng V007–V010; chỉ bản sao đã kiểm chứng. Tiếp G08 về đơn vị thời lượng, không suy diễn duration cũ.

## G08–G09 hoàn thành — 08/11/2026

Thời lượng chuẩn lưu phút, giữ duration cũ chưa rõ đơn vị. Khóa/lớp có kế hoạch phiên bản/audit, lớp giữ snapshot; tổng giờ đã xếp/đã học lấy từ session thật, hủy/bù/thiếu giờ có cảnh báo. UI khóa/lớp/lịch đã nối; đóng lớp chưa đủ thời lượng bị chặn. [G08](docs/thesis-progress/G08.md) · [G09](docs/thesis-progress/G09.md).

Backup/apply migration còn thiếu đến **V011** theo [hướng dẫn](docs/migrations/README.md) trước Academic mới. Chỉ schema diễn tập đã nâng; database chính giữ nguyên. Tiếp G10 quy tắc đánh giá, G11 kết quả cuối khóa; đủ giờ chưa là PASS.

## G10 hoàn thành — 08/11/2026

Quy tắc riêng từng lớp có bài bắt buộc/trọng số/ngưỡng/chuyên cần và lịch sử. Đánh giá theo enrollment/ngày học, phân biệt chưa đủ dữ liệu/đạt tạm/chưa đạt tạm; không còn tự dùng chuẩn50%. UI bài kiểm tra/bảng điểm/báo cáo đã đồng bộ. [G10](docs/thesis-progress/G10.md).

Backup/apply migration còn thiếu đến V012 theo [hướng dẫn](docs/migrations/README.md), nâng Academic có context trước/cùng Teaching rồi tải lại FE. Database chính chưa nâng V012 trong đợt này. Tiếp G11 chốt/khóa/mở lại kết quả và đồng bộ học vụ; G10 không tự COMPLETED/FINISHED.

## G11–G12 hoàn thành — 08/11/2026

Đã có chốt/khóa/mở lại kết quả theo enrollment với snapshot, phiên bản/lý do/lịch sử; đồng bộ COMPLETED riêng và đối soát đóng/mở lớp. Hồ sơ học viên nối đầu vào, lớp/khoảng học, chuyên cần, điểm tạm, kết quả chính thức và các liên kết đúng quyền. Admin quản lý kết quả, Staff xem summary để đồng bộ, Teacher chỉ xem lớp chính.

[Bàn giao G11](docs/thesis-progress/G11.md) · [G12](docs/thesis-progress/G12.md) · [Hướng dẫn](deployment/learning-results-user-guide.md) · [API173](docs/api-list.md). Backend335/FE82, 51 kiểm tra runtime, ops9/health19 đạt; lint/build đạt. T4 hoàn tất, tiếp **G13 — Use Case/khảo sát**.

Trước chạy bản mới: backup/apply migration còn thiếu đến [V013](docs/migrations/README.md), restart Academic/Teaching và FE. Hai service dùng cùng MySQL schema cho metadata khóa kết quả. Database chính chưa nâng trong lượt này; không tự tạo PASS hoặc xác nhận legacy. Các mục G10 ở trên là bản ghi lịch sử, trạng thái mới nhất theo đoạn này.


## G13–G14 — tài liệu phân tích/thiết kế đã cập nhật 08/11/2026

[Bộ tài liệu](docs/thesis/README.md) có18 nhóm Use Case, quyền theo bốn role, luồng/ngoại lệ và khảo sát tách giả định khỏi chứng cứ thật. [Nguồn sơ đồ và SVG](docs/thesis/diagrams/README.md) có22 sơ đồ; [thiết kế/từ điển](docs/thesis/design/README.md) bao phủ53bảng/625cột và52lớp entity, phân biệt FK SQL với ID/HTTP/JPA.

[Bàn giao G13](docs/thesis-progress/G13.md) · [G14](docs/thesis-progress/G14.md). Chỉ đọc metadata: database hiện tại33bảng còn khác target V013; chưa chạy migration/DDL hoặc sửa code nghiệp vụ. Khảo sát thực tế **CẦN BỔ SUNG**. Tiếp **G15 — Activity/Sequence**; các mục G11/G12 trước đó là lịch sử, chưa nghiệm thu toàn đồ án/production.


**Student App — giai đoạn 1 (11/11/2026):** [Thiết kế nghiệp vụ, quyền, API dự kiến và lộ trình](docs/student-app/README.md). Đã chốt phạm vi bản cơ bản; chưa thêm endpoint/migration hoặc thay release web.

**Student App — giai đoạn 2:** [Điều hướng, UI native, API client và phiên](docs/student-app/phase-2-completion.md). 13 tests/9 browser UI checks đạt, bundle Android xuất được; còn kiểm chứng thiết bị thật. Backend và dữ liệu không thay đổi.


**Student App G3:** [Tài khoản STUDENT và hồ sơ cá nhân](docs/student-app/phase-3-completion.md) · [Hướng dẫn V014/cấp tài khoản/chạy app](docs/student-app/account-user-guide.md). 356 tests BE,96 web,22 app và API/UI thật trên schema riêng đạt. Chưa áp dụng V014 vào database gốc; giữ nguyên bản ZIP trước đây.

**Student App G4:** [Lớp và lịch cá nhân](docs/student-app/phase-4-completion.md). 369tests BE,34mobile,63checks API và15luồng UI thật đạt; chưa kiểm chứng thiết bị Android thật. Không thay schema/dữ liệu gốc hoặc ZIP release cũ.



**Student App G5 (12/11/2026):** [Điểm công bố, kết quả cuối khóa, chuyên cần cá nhân và V015](docs/student-app/phase-5-completion.md). Web có công bố/thu hồi và nhận xét học viên riêng. Chưa áp dụng migration vào database nguồn; bản release ZIP cũ giữ nguyên.


**Student App G6 (12/11/2026):** [Tài liệu chia sẻ và hỗ trợ học viên — V016, API và nghiệm thu](docs/student-app/phase-6-completion.md). 407tests BE,43app,96web;56checks API G6 và12luồng UI thật đạt. Database nguồn chưa áp dụng V016; tiếp theo G7 học phí/phiếu thu.


**Student App G7 (12/11/2026):** [Học phí, công nợ, phiếu thu và đối soát](docs/student-app/phase-7-completion.md). 428tests BE,48app,96web;52checks API G7 và11luồng UI thật đạt. Không migration mới (cần schema đến V016), database nguồn giữ nguyên. Tiếp theo G8 thanh toán online có xác thực/đối soát.


## Student App G8

[Thanh toán VNPAY sandbox: sử dụng và cấu hình](docs/student-app/phase-8-completion.md). Code/local protocol đã kiểm chứng; VNPAY thật chưa nghiệm thu vì thiếu merchant/HTTPS. Mặc định không tạo đơn online; không cần cấu hình ngân hàng để chạy phần còn lại.


## Student App G9

[Thông báo, trang chủ và cấu hình Expo/FCM](docs/student-app/phase-9-completion.md). Inbox/local đã kiểm chứng, push thật chờ project/credentials/thiết bị; mặc định tắt. V018 chưa áp dụng database nguồn.

**Website L10:** chuẩn bị standalone/Docker/HTTPS, readiness và preflight. Chưa triển khai Internet. [Hướng dẫn](docs/website-l10.md).
**BC1–BC3 — Báo cáo:** đã bổ sung kỳ ngày/tuần/tháng/quý/năm, so sánh hai kỳ, biểu đồ thu ròng và sổ thu có phân quyền. Quy ước chỉ số, API và hướng dẫn sử dụng: [BC1–BC3](docs/reports/BC1-BC3.md), [từ điển chỉ số](docs/reports/BC1-METRICS.md).

**P1–P3 — Hiệu năng:** chẩn đoán SQL/Auth, migration V036 cho index báo cáo và cache Caffeine có phân quyền. Cấu hình, giới hạn dữ liệu cache, kiểm thử và kết quả đo tải: [P1–P3](docs/performance/p123/README.md). Với database Docker cũ, chạy `node scripts/management/apply-report-indexes.cjs`; không xóa dữ liệu để khởi tạo lại.

**P4–P6:** [P4 xác thực](docs/performance/p4/README.md), [P5 giảm request frontend](docs/performance/P5.md), [P6 cấu hình và nghiệm thu tải](docs/performance/p6/README.md). P6 có Compose override CPU và bộ đo 10 phút; lượt local hiện dừng trước khi phát tải do thiếu RAM, chưa xác nhận 500–1.000 request/giây.

**RDS1–RDS3:** [baseline, Redis và cache dùng chung](docs/performance/rds123/README.md). Redis dùng mạng Docker riêng, không mở cổng host; Academic/Finance có thể chọn Redis hoặc Caffeine. Với môi trường Docker cũ, chạy `node scripts/docker/ensure-redis-env.cjs` trước khi dùng Compose mới. Chưa có nghiệm thu RPS mới; dataset tải còn thiếu kết quả cuối khóa và điều chỉnh thu.

**RDS4–RDS6:** [invalidation sau commit, phiên đăng nhập gọn và SQL báo cáo](docs/performance/rds456/README.md). Có kiểm thử Redis thật và MySQL dữ liệu giả lập lớn trên container riêng. Không thêm cache phân quyền, không thay dữ liệu nghiệp vụ đang dùng; chưa xác nhận mốc RPS mới.

**RDS7:** [kiểm thử lỗi và xử lý đồng thời](docs/performance/rds7/README.md). 53 ca đạt, gồm 16 ca Redis thật: stop/start, timeout, cache hỏng, generation khi truy vấn đang chạy và 32 request cùng khóa. Kiểm tra Auth lỗi/thu hồi quyền và đối chiếu API local đạt; chưa phải nghiệm thu RPS.

**RDS8:** [bộ đo tải dài, tiêu chí và cách chạy](docs/performance/rds8/README.md). Đã chuẩn bị ramp/soak 600 giây, diagnostics và đánh giá tự động. Lượt thử bị chặn trước tải: chỉ còn 1.133 MiB RAM trống; chưa có RPS mới được nghiệm thu.
