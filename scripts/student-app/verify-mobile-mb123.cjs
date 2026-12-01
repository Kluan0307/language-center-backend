// Isolated UI acceptance with synthetic student data; never uses the real backend.
const base = require('./verify-mobile-m456.cjs');
const path = require('node:path');
const appVersion = require(path.resolve(__dirname,'../../../../language-center-student-app/app.json')).expo.version;
exports.outputName = 'student-mb123-verification';
exports.setup = base.setup;
exports.handle = async args => {
  if (args.route === '/auth/me' && !args.req.headers.authorization) {
    args.reply({message:'Unauthorized'},401); return true;
  }
  if (args.route.endsWith('/grading-result')) {
    args.reply({state:'PENDING',result:null,rules:[]}); return true;
  }
  return base.handle(args);
};
exports.run = async h => {
  const {cdp,evaluate,wait,click,check,screenshot,noOverflow}=h;
  const text = value => `document.body.innerText.includes(${JSON.stringify(value)})`;
  async function login(){
    await wait('document.querySelectorAll("input").length === 2','login');
    for(let i=0;i<2;i++){
      await evaluate(`document.querySelectorAll('input')[${i}].focus()`);
      await cdp('Input.insertText',{text:i?'synthetic-password':'ux-student'});
    }
    await click('Đăng nhập');
  }
  async function go(route,expected){
    await cdp('Page.navigate',{url:'http://127.0.0.1:18765'+route});
    await login();await wait(text(expected),route);
  }
  await check('home provides three study shortcuts',text('Truy cập nhanh')+' && '+text('Chuyên cần')+' && '+text('Tài liệu'));
  await noOverflow('home fits 360px');await screenshot('home-360');
  const targets=[['điểm số','điểm và kết quả','/grades/1','0 / 10'],['chuyên cần','chuyên cần','/attendance/1','Chưa cập nhật'],['tài liệu','tài liệu','/documents','Tài liệu giao tiếp']];
  for(const [action,title,path,expected] of targets){
    if(action!=='điểm số')await go('/','Truy cập nhanh');
    await click('Xem '+action);await wait(text('Chọn lớp để xem '+title),'class chooser');
    await click('Chọn lớp Giao tiếp A1 để xem '+title);await wait(text(expected),path);
    await check(action+' opens the selected enrollment directly',`location.pathname === ${JSON.stringify(path)}`+(action==='tài liệu'?' && location.search.includes("enrollmentId=1")':''));
    await evaluate('history.back()');await wait(text('Xem điểm số lớp Giao tiếp A1')+' || '+text('Lớp hiện tại'),'back to classes');
    await check('chooser intent cleared after '+action,'!location.search.includes("open=")');
  }
  await go('/learning','Lớp hiện tại');
  await click('Xem chuyên cần lớp Giao tiếp A1');await wait(text('Chưa cập nhật'),'direct class shortcut');
  await check('class shortcut preserves class identity','location.pathname === "/attendance/1"');
  await go('/learning?open=documents&group=CURRENT&page=0','Chọn lớp để xem tài liệu');
  await check('login preserves intended class chooser','location.search.includes("open=documents")');
  await click('Xem thông tin các lớp');await wait('!location.search.includes("open=")','exit chooser');
  await click('Lịch sử học');await wait(text('Chưa có lớp trong mục này'),'empty history');
  await check('empty history has a contact route',text('Liên hệ trung tâm'));
  await go('/profile','HV001');await wait(text('Phiên bản '+appVersion),'app version');await check('profile displays app version',text('Phiên bản '+appVersion));await screenshot('profile-version-360');
  await cdp('Page.navigate',{url:'http://127.0.0.1:18765/welcome'});
  await wait('document.querySelectorAll("input").length === 2','welcome');
  await click('Kiểm tra kết nối');await wait(text('Đã kết nối máy chủ đăng nhập'),'connection response');
  await check('anonymous connectivity check never authenticates','document.querySelectorAll("input").length === 2 && !'+text('Buổi học tiếp theo'));
  await cdp('Emulation.setDeviceMetricsOverride',{width:320,height:720,deviceScaleFactor:1,mobile:true});
  await noOverflow('login and connectivity feedback fit 320px');await screenshot('connection-320');
  await login();await wait(text('Truy cập nhanh'),'login after connectivity check');await noOverflow('home shortcuts fit 320px');await screenshot('home-320');
};
