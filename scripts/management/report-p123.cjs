const c=require('../docker/data-common.cjs'),{fs,path,root,assert}=c,out=path.join(root,'docs/performance/p123');
const read=f=>JSON.parse(fs.readFileSync(path.join(out,f),'utf8').replace(/^\uFEFF/,'')),base=read('baseline/profile.json'),p2=read('p2/profile.json'),p3=read('p3/profile.json');assert.equal(p2.semanticParityWithBaseline,true);assert.equal(p3.semanticParityWithBaseline,true);
const tests=read('tests.json');assert.ok(tests.every(t=>t.failures===0&&t.errors===0));
let text=`# P1–P3 — Tối ưu request (01/12/2026)

Đã bổ sung chẩn đoán, tối ưu SQL/index và cache Caffeine trong Academic/Finance. Không thêm Redis hoặc dịch vụ mới. Phạm vi xác thực phiên vẫn giữ nguyên; mỗi request nghiệp vụ còn gọi Auth thật.

## Thay đổi

- **P1:** chẩn đoán opt-in cho báo cáo JSON: thời gian xử lý, SQL, lấy connection, gọi Auth và số statement. Header Server-Timing không chứa SQL, token hoặc tham số. Profile riêng dùng MySQL performance_schema và EXPLAIN; không bật log SQL trên hệ thống chính. SQL timer đo thực thi JDBC, không bao gồm toàn bộ quá trình đọc ResultSet.
- **P2:** V036 bổ sung 9 index cho báo cáo, giữ nguyên dữ liệu. Báo cáo thu tiền chỉ lấy facts tổng hợp một lần/kỳ để tính tổng, biểu đồ và breakdown; tính tiền bằng BigDecimal. Đào tạo tái sử dụng tập kết quả hiện tại để nhóm theo khóa; lọc chi nhánh sớm trong tập lịch/điểm danh. Tổng quan không tính lại cùng chi nhánh và công suất lớp. Công nợ tổng hợp phiếu/điều chỉnh độc lập để tránh nhân bản tiền khi join.
- **P3:** cache Caffeine trong process, giới hạn số entry, single-flight cho một khóa. Quyền/chi nhánh được kiểm tra trước cache lookup; khóa có account, role, chi nhánh đang chọn, danh sách chi nhánh được giao, bộ lọc và ngày nghiệp vụ. Chỉ cache phản hồi thành công. Generation trong khóa ngăn tác vụ đang tính dở đưa kết quả cũ trở lại sau invalidation.

| Dữ liệu | TTL / chính sách |
| --- | --- |
| Tổng quan, tuyển sinh, đào tạo, so sánh chi nhánh, báo cáo thu | 20 giây; tối đa 512 entry/service |
| Danh mục phân loại khóa học | 5 phút; tối đa 64 entry |
| Danh mục website công khai (audiences, danh sách/chi tiết khóa/chương trình/chi nhánh/lớp) | 30 giây; tối đa 256 entry |
| Công nợ, phiếu thu chi tiết, thanh toán, xuất CSV | Không cache |

HTTP POST/PUT/PATCH/DELETE thành công làm mất hiệu lực cache trong service tương ứng sau khi controller/service trả về. Thay đổi từ service khác hoặc background job dùng TTL; không cam kết cập nhật tức thì giữa các service. Không dùng số tiền trong báo cáo cache để quyết định thu tiền: luồng giao dịch vẫn đọc/kiểm tra dữ liệu hiện hành. Caffeine phù hợp một instance/service hiện tại; khi mở rộng nhiều instance cần thiết kế invalidation dùng chung.

Callback VNPAY IPN dùng GET cũng được phản ánh trong báo cáo theo TTL tối đa 20 giây; callback và dữ liệu giao dịch không dùng cache báo cáo.

## SQL trước/sau

Mẫu superadmin, đọc lặp cùng khoảng đầu năm đến ngày hiện tại. Số SELECT lấy từ performance_schema trên database riêng, **bao gồm SELECT của Auth**. Đây là chẩn đoán tuần tự, không phải benchmark RPS.

| API | Trước | P2 không cache | P3 cache nóng |
| --- | ---: | ---: | ---: |
`;
for(const r of base.records.filter(r=>r.actor===0&&r.repeat===1)){const match=p=>p.records.find(x=>x.actor===0&&x.repeat===1&&x.route===r.route);text+=`| ${r.service}${r.route} | ${r.sqlStatements} | ${match(p2).sqlStatements} | ${match(p3).sqlStatements} |\n`;}
text+=`\nỞ lần cache nóng, 5 SELECT còn lại của các API được cache thuộc Auth; số statement trong service nghiệp vụ bằng 0. Công nợ vẫn truy vấn trực tiếp. Số dòng được xét không giảm ở mọi truy vấn: ví dụ công nợ tổng hợp theo tập có thể đọc nhiều dòng hơn trên dataset nhỏ; không suy luận mọi thay đổi đều nhanh hơn chỉ từ index hoặc số câu SQL.

## Đo tải lại

Giữ cùng cấu hình giới hạn CPU/RAM/pool như lần trước; cùng 6 API đọc, ba tài khoản quản lý, 20 giây/nấc, k6 tối đa 150 VU. P2 và P3 bật diagnostics trong bản sao nên có thêm overhead; hệ thống sử dụng bình thường mặc định tắt. Source MySQL và các container chính không nhận tải thử.

| Bản | Mức đặt (req/s) | Request hoàn thành | RPS k6 | p95 (ms) | HTTP lỗi | Lượt bỏ | Hoàn thành nấc |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
`;
for(const variant of ['p2','p3']){const run=read(variant+'/load.json');assert.equal(run.sourceBusinessUnchanged,true);for(const s of run.stages)text+=`| ${variant.toUpperCase()} | ${s.targetRps} | ${s.requests} | ${s.requestRate?.toFixed(2)} | ${Math.ceil(s.duration?.['p(95)']||0)} | ${((s.failedRate||0)*100).toFixed(2)}% | ${s.dropped||0} | ${s.exitCode===0?'Có':'Dừng sớm'} |\n`;}
text+=`\nRPS là metric gốc của k6; cột mức đặt không đồng nghĩa tải thực đạt hoặc số người dùng. Lượt bị hủy chưa chạy đủ 20 giây; HTTP lỗi 0% không tính request chưa phát hoặc đang chạy khi hủy. Các lượt có p95 trên 500 ms chưa đáp ứng mục tiêu độ trễ đề xuất dù có thể hoàn thành nấc. Ngưỡng dừng tự động p95 1.500 ms / lỗi 2%, hoặc p95 cuối nấc >1.000 ms / bỏ lượt >5% / thiếu RAM.

Đây là bài đo ngắn local, chưa nghiệm thu 500–1.000 request/giây trong 10 phút. Chỉ ba tài khoản và một nhóm bộ lọc lặp nên tỷ lệ cache hit thuận lợi; cần thêm dữ liệu lớn, nhiều người/bộ lọc, cache lạnh/hết hạn, tải ghi và máy phát tải riêng. Kết quả không đại diện login, chatbot, upload hoặc thanh toán.

So với [lượt trước](../README.md), p95 tại mức đặt 50/s giảm từ khoảng 2.300 ms (dừng sớm) xuống 109 ms (hoàn thành, không bỏ lượt). Đây là các lượt ngắn khác thời điểm; không dùng để tuyên bố tốc độ toàn hệ thống tăng một hệ số cố định.

Tại mức đặt 100/s của P3, bộ đo bên service ghi nhận thời gian gọi Auth trung bình khoảng 342 ms, p95 1.207 ms; SQL nghiệp vụ trung bình 2,67 ms, p95 14,9 ms; chờ connection trung bình 0,018 ms. Điều này cho thấy chờ Auth là phần chi phối sau khi cache báo cáo. Các percentile đo riêng không được cộng/trừ để suy ra percentile tổng. P2 có mẫu Auth chạm khoảng 104% CPU trong giới hạn 1 CPU. Đây là lý do ưu tiên P4 thay vì chỉ tăng pool hoặc thêm Redis cho báo cáo.

## Kiểm chứng và vận hành

- ${tests.map(t=>t.tests+' test '+t.service).join(', ')} không có failure/error; bao gồm tiền thu/hoàn/hủy, công nợ, kỳ báo cáo, phân quyền và 14 test cache/JDBC mới. Bộ Academic đầy đủ ban đầu phát hiện thiếu bean cache trong cấu hình test WebsiteSecurityTest; đã sửa cấu hình và chạy lại 6 test đó thành công.
- Cả P2/P3 giữ nguyên nội dung 18 phản hồi báo cáo của ba tài khoản so với baseline (bỏ duy nhất generatedAt). Kiểm tra lặp website công khai, API không đăng nhập và chi nhánh ngoài quyền trên bản sao thật đều đạt.
- V036 chỉ thêm index, có thể chạy lại; 010 tương ứng trong Docker init cho database mới. Không reset database để lấy index.
- Tài liệu JSON: [test](tests.json), [baseline](baseline/profile.json), [P2 profile](p2/profile.json), [P3 profile](p3/profile.json), [P2 tải](p2/load.json), [P3 tải](p3/load.json). Mỗi thư mục có environment, resources, SQL digest chuẩn hóa và EXPLAIN.
- Đã áp dụng V036 hai lần thành công và giữ nguyên checksum các bảng nghiệp vụ được kiểm tra: [migration](migration.json). Đã cập nhật hai service Docker local với cache bật, diagnostics tắt: [image/rollback](install.json). Kiểm tra sau cài đặt có 11 kiểm tra API đạt, 9 container healthy, không còn container/network/token/env tạm của bài đo: [smoke](local-smoke.json).

Chạy migration trên database Docker hiện tại:

\`\`\`powershell
node .\\scripts\\management\\apply-report-indexes.cjs
\`\`\`

Nếu chạy MySQL trực tiếp ngoài Docker, chọn database đúng trong Workbench rồi chạy docs/migrations/V036__report_performance_indexes.sql bằng tài khoản migration. Không dùng tài khoản runtime để cấp quyền DDL.

Cấu hình có sẵn trong .env.example, .env.docker.example và compose.yaml:

\`\`\`dotenv
READ_CACHE_ENABLED=true
READ_CACHE_REPORT_TTL_SECONDS=20
READ_CACHE_MAXIMUM_SIZE=512
PERFORMANCE_DIAGNOSTICS_ENABLED=false
\`\`\`

TTL báo cáo hợp lệ 1–60 giây; số entry 1–10.000, nên giữ mặc định và theo dõi bộ nhớ. Khởi động lại service sau khi đổi cấu hình. Tắt cache bằng READ_CACHE_ENABLED=false; không cần thay đổi frontend. Chỉ bật diagnostics tạm thời khi chẩn đoán.

Chạy lại bản thử (Maven package trước, sau đó build candidate):

\`\`\`powershell
node .\\scripts\\management\\build-perf-candidates.cjs
$env:PERF_VARIANT='p2' # không cache; p3 = có cache
$env:PERF_RATES='10,25,50,100,200,500,1000'
node .\\scripts\\management\\run-report-load.cjs
\`\`\`

Baseline dùng các image đang chạy chính: tạo baseline trước khi cài bản mới. Script đối chiếu dùng snapshot storage/p123-baseline-reports.json; nếu dữ liệu nguồn thay đổi phải tạo lại baseline. Không trộn các lượt có nguồn dữ liệu khác nhau. Các file JSON kiểm thử ghi đè khi chạy lại, README này ghi nhận lượt ngày nêu trên.

Bước tiếp theo theo lộ trình là P4: giảm chi phí Auth /me mỗi request nhưng giữ cơ chế khóa tài khoản/thu hồi quyền; rồi P5 giảm gọi API trùng từ frontend và P6 cân đối tài nguyên, nghiệm thu tải dài. Chưa tăng pool hoặc thêm Redis để che nút thắt.
`;
fs.writeFileSync(path.join(out,'README.md'),text);console.log('P1-P3 evidence report generated');
