const fs=require('fs'),path=require('path');const app=path.resolve(__dirname,'../../../../language-center-student-app');const p=path.join(app,'src/lib/session/manager.ts');let s=fs.readFileSync(p,'utf8');
s=s.replace('  const clearLocalSession = async () => {','  let loginController:AbortController|null=null;\n  const clearLocalSession = async (message?:string) => {\n    loginController?.abort();loginController=null;');s=s.replace('set({ status: "anonymous", identity: null });\n    await options.storage.clear();','set({ status: "anonymous", identity: null, message });\n    await options.storage.clear();');
const start=s.indexOf('    onUnauthorized: (rejected) => {'),end=s.indexOf('\n  });',start);if(start<0||end<0)throw Error('Unauthorized handler anchor');
s=s.slice(0,start)+`    onUnauthorized: (rejected) => {
      if(token!==rejected)return;
      const clearing=clearLocalSession('Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.');const attempt=generation;
      void clearing.catch(()=>{if(attempt===generation&&token===null)set({status:'error',identity:null,message:'Không thể xóa phiên đã lưu. Vui lòng thử lại.'});});
    },`+s.slice(end);
s=s.replace('  async function restore() {\n    const attempt', '  async function restore() {\n    loginController?.abort();loginController=null;\n    const attempt');
s=s.replace('      token = null;\n      set({\n        status: "error",',`      if(error instanceof ApiError&&(error.status===401||error.status===403)){await clearLocalSession('Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.');return;}
      token = null;
      set({
        status: "error",`);
s=s.replace('await clearLocalSession(); return;\n        }','await clearLocalSession("Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại."); return;\n        }');
s=s.replace('    const attempt = ++generation;\n    if (state.status === "authenticated")','    if (state.status === "authenticated")');
s=s.replace('    const response = await api<unknown>("/auth/login", {',`    if(loginController)throw new ApiError('http','Đang đăng nhập. Vui lòng chờ.',409);
    const controller=new AbortController();loginController=controller;const attempt=++generation;
    try{
    const response = await api<unknown>("/auth/login", {`);
s=s.replace('      authenticated: false,\n      body:', '      authenticated: false,\n      signal:controller.signal,\n      body:');s=s.replace('    const me = await probe<unknown>("/auth/me");','    const me = await probe<unknown>("/auth/me",{signal:controller.signal});');
s=s.replace('    set({ status: "authenticated", identity: me });\n  }\n  async function logoutAll()', '    set({ status: "authenticated", identity: me });\n    }finally{if(loginController===controller)loginController=null;}\n  }\n  async function logoutAll()');
fs.writeFileSync(p,s);console.log('Session restoration, unauthorized handling and duplicate login guard updated.');
