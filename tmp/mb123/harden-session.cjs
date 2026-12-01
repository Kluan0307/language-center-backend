const fs=require('fs'),path=require('path');const p=path.resolve(__dirname,'../../../../language-center-student-app/src/lib/session/manager.ts');let s=fs.readFileSync(p,'utf8');
const begin=s.indexOf('    onUnauthorized: (rejected) => {'),end=s.indexOf('\n  });',begin);
s=s.slice(0,begin)+`    onUnauthorized: (rejected) => {
      if(token===rejected)void expireSession('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');
    },`+s.slice(end);
s=s.replace('  async function restore() {',`  async function expireSession(message:string){
    const clearing=clearLocalSession(message),attempt=generation;
    try{await clearing;}catch{if(attempt===generation&&token===null)set({status:'error',identity:null,message:'Không thể xóa phiên đã lưu. Vui lòng thử lại.'});}
  }
  async function restore() {`);
s=s.replace('await clearLocalSession(\'Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.\')','await expireSession(\'Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.\')').replace('await clearLocalSession("Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.")','await expireSession("Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.")');
s=s.replace('await clearLocalSession();\n        return;','await expireSession("Phiên không thuộc tài khoản học viên hợp lệ. Vui lòng đăng nhập lại.");\n        return;').replace('await clearLocalSession(); return;','await expireSession("Thông tin phiên đã thay đổi. Vui lòng đăng nhập lại."); return;');fs.writeFileSync(p,s);
