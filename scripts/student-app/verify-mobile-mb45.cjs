// Synthetic fixtures; this runner does not connect to the project database or payment gateway.
const base=require('./verify-mobile-m456.cjs'),assert=require('node:assert/strict');
exports.outputName='student-mb45-verification';
let fixture,offline=false,clear=false,balance='5000000.00',abortedDownloads=0;
exports.setup=data=>{fixture=data;base.setup(data);};
exports.handle=async args=>{
  const {route,reply,req,res}=args;
  if(route.endsWith('/documents/1/download')){
    res.on('close',()=>{if(!res.writableEnded)abortedDownloads++;});
    setTimeout(()=>{if(!res.destroyed)reply({syntheticFile:true});},1600);return true;
  }
  if(route.endsWith('/payment-context')){
    reply(offline?{}:{tuitionId:1,action:'PAY',reason:null,message:'Có thể thanh toán',outstanding:balance,currency:'VND',order:null,sandbox:true},offline?503:200);return true;
  }
  if(offline&&(route.endsWith('/payment-contexts')||route.endsWith('/tuitions/summary')||route.endsWith('/tuitions'))){reply({},503);return true;}
  if(clear&&route.endsWith('/tuitions/summary')){
    reply({currency:'VND',coverageComplete:true,outstanding:'0.00',overdueCount:0,activeCount:0});return true;
  }
  if(route.endsWith('/payment-orders')&&req.method==='GET'){
    const template={tuitionId:1,amount:'500000.00',currency:'VND',provider:'VNPAY',environment:'SANDBOX',createdAt:fixture.today+'T09:00:00',expiresAt:fixture.tomorrow+'T09:00:00',version:1,checkoutUrl:null,className:'Giao tiếp A1',courseName:'Tiếng Anh'};
    reply(fixture.page([
      {...template,id:'11111111-1111-4111-8111-111111111111',state:'SUCCEEDED',receiptId:null,reviewRequired:false,displayCode:'GD-001'},
      {...template,id:'22222222-2222-4222-8222-222222222222',state:'SUCCEEDED',receiptId:11,reviewRequired:true,displayCode:'GD-002'},
    ],args.url));return true;
  }
  return base.handle(args);
};
exports.run=async h=>{
  const {cdp,evaluate,wait,click,check,screenshot,noOverflow,requests,checks}=h;
  const text=s=>`document.body.innerText.includes(${JSON.stringify(s)})`;
  async function go(route,expected){
    await cdp('Page.navigate',{url:'http://127.0.0.1:18765'+route});
    await wait('document.querySelectorAll("input").length===2','login');
    for(let i=0;i<2;i++){await evaluate(`document.querySelectorAll('input')[${i}].focus()`);await cdp('Input.insertText',{text:i?'synthetic-password':'ux-student'});}
    await click('Đăng nhập');await wait(text(expected),route);
  }
  async function resume(){
    await evaluate(`Object.defineProperty(document,'hidden',{configurable:true,get:()=>true});Object.defineProperty(document,'visibilityState',{configurable:true,get:()=>'hidden'});document.dispatchEvent(new Event('visibilitychange'));`);
    await evaluate(`Object.defineProperty(document,'hidden',{configurable:true,get:()=>false});Object.defineProperty(document,'visibilityState',{configurable:true,get:()=>'visible'});document.dispatchEvent(new Event('visibilitychange'));`);
  }
  await click('Học phí');await wait(text('Tổng còn phải đóng'),'fees');
  await check('fees explain receipts versus online attempts',text('Phiếu thu xác nhận khoản tiền đã ghi nhận.'));
  offline=true;await resume();await wait(text('Số dư chưa được cập nhật'),'stale summary');
  await check('stale eligibility does not offer a payment claim','![...document.querySelectorAll("[role=button]")].some(e=>e.innerText.trim()==="Thanh toán")');
  await noOverflow('stale fees fit 360px');await screenshot('fees-stale-360');
  offline=false;await click('Cập nhật số dư');await click('Cập nhật danh sách');await wait('!'+text('Số dư chưa được cập nhật'),'summary recovered');
  await go('/tuitions/1','1. Chọn số tiền');
  await click('Đóng một phần');await evaluate(`document.querySelector('[aria-label="Số tiền muốn đóng"]').focus()`);await cdp('Input.insertText',{text:'500000'});
  offline=true;await resume();await wait(text('Thanh toán đang tạm khóa'),'checkout eligibility stale');
  await check('stale checkout keeps typed amount and disables confirmation',`document.querySelector('[aria-label="Số tiền muốn đóng"]').value==='500000' && [...document.querySelectorAll('[role=button]')].some(e=>e.innerText.trim()==='Tiếp tục'&&e.getAttribute('aria-disabled')==='true')`);
  offline=false;await click('Kiểm tra lại thanh toán');await wait('!'+text('Thanh toán đang tạm khóa'),'checkout recovered');
  await click('Tiếp tục');await wait(text('2. Xác nhận thanh toán'),'confirmation');
  balance='300000.00';await resume();await wait(text('1. Chọn số tiền'),'balance changed');
  await check('new balance invalidates previous confirmation and oversized partial amount','!'+text('2. Xác nhận thanh toán')+' && [...document.querySelectorAll("[role=button]")].some(e=>e.innerText.trim()==="Tiếp tục"&&e.getAttribute("aria-disabled")==="true")');
  assert.equal(requests.filter(r=>r.method==='POST'&&r.path.endsWith('/payment-orders')).length,0);checks.push('inspection and invalid confirmation never create a payment');
  await screenshot('checkout-balance-change');
  await go('/payment-orders','Đã xác nhận, chờ phiếu thu');
  await check('order list distinguishes confirmation from receipt creation',text('Đã xác nhận, chờ phiếu thu')+' && '+text('Cần trung tâm kiểm tra'));
  await noOverflow('long order badges fit 360px');await screenshot('orders-360');
  clear=true;await go('/tuition','Không còn học phí phải đóng');
  await check('verified zero balance has an explicit clear state',text('0 đ')+' && '+text('Không còn học phí phải đóng'));
  await go('/documents?enrollmentId=1','Tài liệu giao tiếp');
  await evaluate(`(()=>{const b=[...document.querySelectorAll('[role=button]')].find(e=>e.innerText.trim()==='Mở tài liệu');b.click();b.click();})()`);
  await wait(text('Đang tải…'),'downloading');
  await click('Giao tiếp A1');await wait(text('Xem lịch lớp này'),'leave download screen');
  await wait('!document.body.innerText.includes("Đang tải…")','class without download overlay');
  assert.equal(requests.filter(r=>r.path.endsWith('/documents/1/download')).length,1);checks.push('double tap starts one download');
  for(let i=0;i<30&&!abortedDownloads;i++)await new Promise(r=>setTimeout(r,100));
  assert.ok(abortedDownloads>0);checks.push('leaving documents aborts pending file transfer');
  fixture.classes[0].className='Tiếng Anh giao tiếp dành cho người lớn trình độ cơ bản tại chi nhánh trung tâm';
  await go('/learning','Tiếng Anh giao tiếp dành cho người lớn');
  await cdp('Emulation.setDeviceMetricsOverride',{width:320,height:720,deviceScaleFactor:1,mobile:true});await noOverflow('long class names and actions fit 320px');await screenshot('learning-long-name-320');
  await go('/tuition','Không còn học phí phải đóng');await noOverflow('finance summary fits 320px');await screenshot('fees-clear-320');
  await cdp('Emulation.setDeviceMetricsOverride',{width:768,height:1024,deviceScaleFactor:1,mobile:true});await noOverflow('finance fits tablet width');
};
