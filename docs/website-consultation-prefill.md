# Tự chọn khóa học khi đăng ký tư vấn — 26/11/2026

Đã sửa `src/components/consultation-form.tsx` và `src/app/tu-van/page.tsx` trong website.

Nguyên nhân: khóa học dùng chung chi nhánh có `branchSlug=null`. Trang chi tiết đã truyền slug khóa/chương trình đúng, nhưng form chỉ tải và giữ khóa sau khi có cả chương trình lẫn chi nhánh. Khi chọn chi nhánh, handler còn xóa khóa ngay cả khi khóa đó dùng được tại chi nhánh mới.

Thay đổi:

- Có thể tải/chọn khóa theo chương trình trước khi chọn chi nhánh. Khóa từ nút Đăng ký tư vấn được chọn sẵn.
- Chọn chi nhánh sẽ lọc lại khóa nhưng giữ lựa chọn nếu còn phù hợp; lớp vẫn được đặt lại và chỉ tải theo khóa/chi nhánh đã chọn.
- Form có key theo context đã được server xác minh, tránh giữ state lựa chọn cũ khi chuyển URL tư vấn trong client.
- Chi nhánh vẫn bắt buộc trước khi gửi. Giữ kiểm tra khóa/lớp đã công bố và quan hệ chương trình/chi nhánh ở backend, không tự chọn chi nhánh thay người dùng.

Đã qua Next typegen/TypeScript và build image website. Đã cập nhật riêng website Docker local tại http://localhost:13000; không đổi backend hoặc dữ liệu.

9 kiểm tra trình duyệt đạt: chọn khóa trước chi nhánh, chương trình tương ứng, giữ khóa khi chọn chi nhánh, chuyển sang form chung, chọn khóa khác, độ rộng mobile, giữ khóa/chi nhánh/lớp khi tư vấn lớp, slug không hợp lệ và không có lỗi runtime. Không gửi lead. [Kết quả](website-consultation-prefill-validation.json).

Chạy lại kiểm tra từ backend: `node scripts/website/verify-consultation-prefill.cjs`.
