const fs=require('node:fs'),path=require('node:path');
const root=path.resolve(__dirname,'../..'),app=path.resolve(root,'../../language-center-student-app');
const backendNote='**Mobile MB1–MB3 (26/11/2026):** đã rà soát APK/source, cải thiện đăng nhập/kết nối và lối vào nhanh điểm số/chuyên cần/tài liệu theo lớp. Chưa build APK mới hoặc nghiệm thu điện thoại. [Chi tiết và kiểm chứng](docs/student-app/MB1-MB3.md).';
const mobileNote='**MB1–MB3 (26/11/2026):** source có kiểm tra kết nối ở màn đăng nhập, xử lý phiên hết hạn/đăng nhập đồng thời, thông tin phiên bản ở Cá nhân và truy cập nhanh Điểm số/Chuyên cần/Tài liệu theo lớp. APK bên dưới là bản cũ, chưa chứa các thay đổi này; cần build/cài lại tại MB6. TypeScript và 119 bài kiểm thử đạt. Xem tài liệu backend `docs/student-app/MB1-MB3.md`.';
for(const [file,note] of [[path.join(root,'README.md'),backendNote],[path.join(app,'README.md'),mobileNote]]){
  let text=fs.readFileSync(file,'utf8');if(!text.includes('**Mobile MB1–MB3')&&!text.includes('**MB1–MB3'))fs.writeFileSync(file,note+'\n\n'+text);
}
// Remove an old BOM that became an internal whitespace character after adding an import.
const component=path.join(app,'src/components/SessionStatus.tsx');
fs.writeFileSync(component,fs.readFileSync(component,'utf8').replaceAll('\uFEFF',''));
console.log('MB1–MB3 documentation updated. No environment or APK changed.');
