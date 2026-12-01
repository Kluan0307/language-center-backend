// Isolated business UI acceptance. Serves the built frontend plus synthetic APIs only.
const fs=require('node:fs'),path=require('node:path'),http=require('node:http'),assert=require('node:assert/strict'),{spawn}=require('node:child_process');
const root=path.resolve(__dirname,'../..'),dist=path.resolve(root,'../../language-center-web-frontend/dist'),out=path.join(root,'tmp/ql45-browser');fs.mkdirSync(out,{recursive:true});
const base='http://127.0.0.1:18773',today=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Ho_Chi_Minh',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
const branch={id:2,code:'CN02',name:'Chi nhánh 2',status:'ACTIVE',address:'Địa chỉ kiểm thử'};
const school={id:8,code:'L08',name:'Giao tiếp tối',courseId:6,courseName:'Giao tiếp cơ bản',teacherId:20,teacherName:'Giáo viên mẫu',roomId:1,roomName:'P01',startDate:'2026-01-01',endDate:'2030-12-31',status:'ONGOING',branchId:2,maxSize:20,currentSize:5,full:false,closed:false};
const student=id=>({id,version:0,studentCode:'HV00'+id,fullName:id===4?'Học viên cần đầu vào':'Học viên kiểm tra',phone:'0900000003',dateOfBirth:'2000-01-01',email:null,address:null,currentLevel:null,status:'STUDYING',branchId:2,registeredAt:today,guardianName:null,guardianPhone:null});
const enrollment=id=>({id,version:0,studentId:3,studentName:student(3).fullName,currentLevel:null,classId:8,classCode:'L08',className:school.name,enrolledAt:today,studyStatus:'STUDYING',branchId:2,billingEnrollmentId:id===12?7:id,tuitionDelivery:id===13?'PENDING':'CREATED',tuitionDeliveryError:null});
const state={role:'STAFF',amount:1000000,paid:0,version:0,payments:new Map(),paymentBodies:[],dropped:false,dropNext:false,leadResults:new Map(),intakes:[],lookups:[],denied:false};

Object.assign(state,{role:'ADMIN',bound:true,bindingFail:false,workflow:'DRAFT',saved:false,classHistory:true,noSessions:false,attendanceWrites:[]});
const spec={kind:'INTERNAL',components:[{code:'FINAL',name:'Cuối khóa',required:true,minScore:0,maxScore:10,step:0.1,weight:100}],passPercent:50,minAttendancePercent:null};
const binding={classId:8,branchId:2,courseId:6,revision:1,templateId:'INTERNAL:1',name:'Đánh giá giao tiếp',spec,locked:true,assignedAt:today};
const session=()=>({id:101,version:0,classId:8,classCode:'L08',className:school.name,branchId:2,sessionDate:today,startTime:'18:00',endTime:'19:30',teacherName:'Giáo viên mẫu',teacherId:20,roomName:'P01',status:'SCHEDULED',kind:'REGULAR',canAttend:true,classClosed:false});
const sheet=()=>({sessionId:101,version:state.saved?1:0,sessionStatus:'SCHEDULED',classId:8,className:school.name,sessionDate:today,startTime:'18:00',endTime:'19:30',teacherName:'Giáo viên mẫu',canEdit:!state.saved,correctionRequired:false,canViewClassHistory:state.classHistory,records:[{enrollmentId:7,studentId:3,studentName:student(3).fullName,status:'PRESENT',hasPermission:false,saved:state.saved,recordedByName:state.saved?'Giáo viên mẫu':null}]});
const tuition=()=>({id:50,version:state.version,enrollmentId:7,studentId:3,studentName:student(3).fullName,classId:4,className:'Giao tiếp lớp gốc',courseId:6,courseName:school.courseName,originalAmount:1000000,discountAmount:1000000-state.amount,amount:state.amount,paidAmount:state.paid,balance:state.amount-state.paid,currency:'VND',dueDate:'2030-12-31',status:state.paid?'PARTIAL':'UNPAID',overdue:false,branchId:2,credit:0});
const lead=id=>({id,version:0,fullName:id===402?student(4).fullName:student(3).fullName,phone:'0900000003',email:null,source:'WEBSITE',interestedCourseId:6,interestedCourseName:school.courseName,preferredClassId:8,preferredClassName:school.name,preferredTime:'Tối thứ 2, 4, 6',desiredLevel:null,status:state.leadResults.has(id)?'CONVERTED':'CONSULTING',assignedTo:5,assignedToName:'Nhân viên mẫu',branchId:2,note:null,createdAt:today+'T09:00:00',lastContactedAt:null,nextContactAt:null,convertedStudent:state.leadResults.has(id)?student(state.leadResults.get(id).studentId):null});
const paged=items=>({content:items,page:0,size:100,totalElements:items.length,totalPages:items.length?1:0});
async function body(req){let text='';for await(const p of req)text+=p;return text?JSON.parse(text):{};}
const unhandled=[],requests=[],checks=[],errors=[];let browser,ws,seq=0;const pending=new Map(),delay=ms=>new Promise(r=>setTimeout(r,ms));
const server=http.createServer(async(req,res)=>{
 const url=new URL(req.url,base),route=url.pathname.replace(/^\/api\/v1/,'');
 function reply(data,status=200){res.writeHead(status,{'Content-Type':'application/json','Cache-Control':'no-store'});res.end(JSON.stringify(data));}
 if(url.pathname.startsWith('/api/v1/')){
  requests.push({method:req.method,path:route+url.search});
  if(route==='/academic/management/work-summary')return reply({queues:[],businessDate:today,observedAt:new Date().toISOString()});
  if(route==='/academic/management/notifications')return reply({content:[],totalElements:0,unread:0,page:0,size:5,observedAt:new Date().toISOString()});
  if(route==='/auth/me')return reply({accountId:5,profileId:5,username:'fixture-staff',fullName:'Nhân viên mẫu',role:state.role,branchId:2,branchIds:[2],status:true,mustChangePassword:false});
  if(route==='/auth/settings/preferences')return reply({accountId:5,version:0,compactTables:false,pageSize:10,calendarView:'week',defaultBranchId:2});
  if(route==='/academic/branches')return reply(paged([branch]));if(route==='/academic/branches/2')return reply(branch);

  if(route==='/academic/classes/8/students')return reply([student(3)]);
  if(route==='/academic/sessions')return reply(paged(state.noSessions?[]:[session()]));
  if(route==='/academic/sessions/101')return reply(session());
  if(route==='/academic/sessions/101/history'||route==='/academic/sessions/101/attendance-changes')return reply([]);
  if(route==='/academic/attendances/sheet')return reply(sheet());
  if(route==='/academic/attendances/bulk'){const command=await body(req);state.attendanceWrites.push(command);state.saved=true;return reply(sheet());}
  if(route==='/teaching/grading/templates')return reply([{id:'INTERNAL:1',code:'INTERNAL',revision:1,name:'Đánh giá giao tiếp',spec}]);
  if(route==='/teaching/grading/conversions')return reply([]);
  if(route==='/teaching/grading/classes/8/binding')return state.bindingFail?reply({message:'Không thể xác minh quy chế'},503):reply(state.bound?binding:null);
  if(route==='/teaching/grading/classes/8/activities')return reply([]);
  if(route==='/teaching/grading/classes/8/preview'){await delay(state.previewDelay||0);return state.previewFail?reply({message:'Chưa lấy được trạng thái'},503):reply({report:{classId:8,templateId:'INTERNAL:1',schemeName:'Đánh giá giao tiếp',spec,calculationVersion:'1',asOf:today,students:[],rules:[]},workflow:{state:state.workflow,revision:1,sourceChanged:false},fingerprint:'synthetic'});}
  if(route.startsWith('/teaching/grading/classes/8/')&&route.endsWith('/history'))return reply([]);
  if(route==='/teaching/exams')return reply(paged([{id:55,classId:8,name:'Kiểm tra cũ',examDate:today,maxScore:10,weight:1}]));
  if(route==='/teaching/exams/55')return reply({id:55,classId:8,name:'Kiểm tra cũ',examDate:today,maxScore:10,weight:1});
  if(route==='/teaching/exams/55/roster')return reply({students:[],frozen:false});
  if(route==='/teaching/grades')return reply(paged([]));
  if(route==='/teaching/exams/55/student-publication')return reply({state:'DRAFT',revision:0});
  if(route==='/academic/classes')return reply(paged([school]));if(route==='/academic/classes/8')return reply({schoolClass:school,schedules:[{id:1,classId:8,dayOfWeek:'MONDAY',startTime:'18:00',endTime:'19:30'}]});
  if(route==='/academic/students')return reply(paged([student(3),student(4)]));
  if(/^\/academic\/students\/[34]$/.test(route))return reply({student:student(Number(route.split('/').pop())),enrollments:[]});
  if(route.endsWith('/assessments/current'))return reply([]);if(route.endsWith('/assessments'))return reply(paged([]));
  if(route==='/academic/programs')return reply([{id:1,code:'GE',name:'Tiếng Anh giao tiếp',active:true,version:0}]);
  if(route==='/academic/enrollments')return reply(paged(url.searchParams.get('studentId')==='4'?[]:[enrollment(12)]));
  if(/^\/academic\/enrollments\/\d+$/.test(route)){const id=Number(route.split('/').pop());return reply(id===14?{message:'Bạn không có quyền truy cập.'}:enrollment(id),id===14?403:200);}
  if(route.endsWith('/billing')){const id=Number(route.split('/').at(-2));return reply({enrollmentId:id===12?7:id,branchId:2,studentId:3,studentName:student(3).fullName,classId:id===12?4:8,className:'Giao tiếp lớp gốc',courseId:6,courseName:school.courseName,tuitionFee:1000000,dueDate:'2030-12-31'});}
  if(route.endsWith('/tuition/retry'))return reply({enrollmentId:13,status:'PENDING',error:null});
  if(route==='/academic/enrollments/preview'){const command=await body(req);return reply({context:command,academicStatus:'MISSING_ASSESSMENT',eligible:false,canRequestException:false,blockers:[],policy:{mode:'REQUIRES_ASSESSMENT',programName:'Tiếng Anh giao tiếp',acceptedLevels:[]},assessment:null,classRevision:1,fingerprint:'synthetic-placement',studentName:student(command.studentId).fullName,currentSize:5,maxSize:20});}
  if(route==='/academic/placement-exceptions')return reply(paged([]));if(route==='/academic/enrollments/suggestions')return reply(paged([]));
  if(route==='/finance/tuitions'){state.lookups.push(Object.fromEntries(url.searchParams));const data=url.searchParams.get('classId')==='8'?[]:[{...tuition(),id:51,enrollmentId:99,className:'Khoản học phí khác'},tuition()];return reply(paged(data));}
  if(route==='/finance/tuitions/50')return reply(tuition());
  if(route==='/finance/payments'&&req.method==='POST'){
   const command=await body(req);state.paymentBodies.push(command);
   if(!state.payments.has(command.requestKey)){assert.equal(command.tuitionId,50);const receipt={id:9000+state.payments.size,receiptNo:'PT-QL'+(state.payments.size+1),tuitionId:50,amount:command.amount,availableAmount:command.amount,voidedAmount:0,refundedAmount:0,paymentMethod:command.paymentMethod,source:'DIRECT',status:'PAID',branchId:2,paidAt:today+'T10:00:00',recordedByName:'Nhân viên mẫu'};state.payments.set(command.requestKey,receipt);state.paid+=command.amount;state.version++;}
   if(state.dropNext){state.dropNext=false;state.dropped=true;return reply({message:'Mất phản hồi sau khi máy chủ ghi nhận'},503);}
   return reply(state.payments.get(command.requestKey));
  }
  if(route==='/finance/payments')return reply(paged([...state.payments.values()]));
  if(route==='/academic/leads')return reply(paged([lead(401),lead(402)]));
  if(/^\/academic\/leads\/\d+$/.test(route))return reply(lead(Number(route.split('/').pop())));
  if(route.endsWith('/preferences')&&route.startsWith('/academic/leads/'))return reply({current:lead(Number(route.split('/').at(-2))),websiteChoices:[{programSlug:'ge',courseSlug:'gt1',classSlug:'l08',submittedAt:today+'T09:00:00'}]});
  if(route.endsWith('/history'))return reply([]);
  if(route.startsWith('/academic/public/catalog/'))return reply({name:route.includes('/CLASS/')?school.name:route.includes('/COURSE/')?school.courseName:'Tiếng Anh giao tiếp'});
  if(route.endsWith('/intake/preview')){const selection=await body(req),id=Number(route.split('/')[3]);return reply({lead:lead(id),selection,profile:selection.profile,similarProfiles:[],target:selection.mode==='ENROLL'?{...school,tuitionFee:1000000}:null,placement:{academicStatus:id===402?'MISSING_ASSESSMENT':'ELIGIBLE'},blockers:id===402&&selection.mode==='ENROLL'?['MISSING_ASSESSMENT']:[],notices:[],fingerprint:'synthetic-preview'});}
  if(route.endsWith('/intake/confirm')){const command=await body(req),id=Number(route.split('/')[3]),result={leadId:id,studentId:id===402?4:3,enrollmentId:command.selection.mode==='ENROLL'?12:null,mode:command.selection.mode,createdStudent:true};state.intakes.push(command);state.leadResults.set(id,result);return reply(result);}
  unhandled.push(route);return reply({message:'No fixture for '+route},404);
 }
 let file=path.resolve(dist,'.'+decodeURIComponent(url.pathname));if(!file.startsWith(dist+path.sep)&&file!==dist){res.writeHead(403);return res.end();}if(!fs.existsSync(file)||!fs.statSync(file).isFile())file=path.join(dist,'index.html');res.setHeader('Content-Type',({'.js':'text/javascript','.css':'text/css','.html':'text/html','.svg':'image/svg+xml','.png':'image/png'})[path.extname(file)]||'application/octet-stream');fs.createReadStream(file).pipe(res);
});
function send(method,params={}){return new Promise((resolve,reject)=>{const id=++seq,timer=setTimeout(()=>{pending.delete(id);reject(Error('CDP timeout '+method));},15000);pending.set(id,{resolve,reject,timer});ws.send(JSON.stringify({id,method,params}));});}
async function ev(expression){const r=await send('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});if(r.exceptionDetails)throw Error(r.exceptionDetails.exception?.description||r.exceptionDetails.text);return r.result.value;}
async function wait(expression,label){for(let i=0;i<120;i++){if(await ev(expression))return;await delay(100);}throw Error('Timeout '+label+'\n'+await ev('document.body.innerText'));}
const text=s=>'!!document.body?.innerText.includes('+JSON.stringify(s)+')';
async function click(label,scope='document'){await wait(`!![...${scope}.querySelectorAll('button,a,[role=menuitem],[role=tab]')].find(e=>e.getBoundingClientRect().width>0&&(e.innerText.trim()===${JSON.stringify(label)}||e.getAttribute('aria-label')===${JSON.stringify(label)}))`,'action '+label);await ev(`(()=>{const e=[...${scope}.querySelectorAll('button,a,[role=menuitem],[role=tab]')].find(e=>e.getBoundingClientRect().width>0&&(e.innerText.trim()===${JSON.stringify(label)}||e.getAttribute('aria-label')===${JSON.stringify(label)}));e.click();})()`);await delay(150);}
async function visit(route,expected){await send('Page.navigate',{url:base+route});await wait(text(expected),route);}
async function fill(selector,value){await ev(`(()=>{const e=document.querySelector(${JSON.stringify(selector)});e.focus();e.select();})()`);await send('Input.insertText',{text:value});}
async function check(name,expression){const result=await ev(expression);if(!result){fs.writeFileSync(path.join(out,'failed-ui.json'),JSON.stringify(await ev('({text:document.body.innerText,amounts:[...document.querySelectorAll("#amount")].map(e=>({value:e.value,width:e.getBoundingClientRect().width}))})'),null,2));await screenshot('failed-ui');}assert.ok(result,name);checks.push(name);}
async function screenshot(name){await delay(450);const shot=await send('Page.captureScreenshot',{format:'png'});fs.writeFileSync(path.join(out,name+'.png'),Buffer.from(shot.data,'base64'));}
async function openIntake(id){await visit('/leads?leadId='+id,'Khách hàng tiềm năng');await wait('!!document.querySelector(".ant-drawer-body")','lead drawer');await click('Tiếp nhận học viên','document.querySelector(".ant-drawer-body")');await wait('!!document.querySelector("[data-intake-wizard]")','intake wizard');await click('Tiếp tục đăng ký');await wait(text('Nhu cầu từ website'),'website choice names');await check('website choices display names instead of raw slugs',`document.querySelector('[data-intake-wizard]').innerText.includes('Giao tiếp cơ bản')&&!document.querySelector('[data-intake-wizard]').innerText.includes('gt1')`);await click('Xem trước tiếp nhận');}
async function confirmIntake(){await fill('[aria-label="Lý do tiếp nhận"]','Đã kiểm tra nhu cầu và hồ sơ');await ev(`[...document.querySelectorAll('[data-intake-wizard] .ant-checkbox-wrapper')].find(e=>e.innerText.includes('Tôi đã kiểm tra hồ sơ')).querySelector('input').click()`);await click('Xác nhận tiếp nhận');}
async function run(){
 await new Promise((r,j)=>{server.once('error',j);server.listen(18773,'127.0.0.1',r);});browser=spawn('C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',['--headless=new','--disable-gpu','--no-first-run','--remote-debugging-port=19241','--user-data-dir='+path.join(out,'chrome-profile'),'about:blank'],{windowsHide:true,stdio:'ignore'});
 let target;for(let i=0;i<100;i++){try{target=(await(await fetch('http://127.0.0.1:19241/json/list')).json()).find(t=>t.type==='page');if(target)break;}catch{}await delay(100);}assert.ok(target,'Chrome ready');
 ws=new WebSocket(target.webSocketDebuggerUrl);ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id){const p=pending.get(m.id);pending.delete(m.id);if(p){clearTimeout(p.timer);m.error?p.reject(Error(m.error.message)):p.resolve(m.result);}}else if(m.method==='Runtime.exceptionThrown')errors.push(m.params.exceptionDetails.exception?.description||m.params.exceptionDetails.text);};await new Promise((r,j)=>{ws.onopen=r;ws.onerror=j;});await send('Runtime.enable');await send('Page.enable');await send('Emulation.setDeviceMetricsOverride',{width:1440,height:1000,deviceScaleFactor:1,mobile:false});
 await send('Page.navigate',{url:base+'/login'});await wait('location.pathname==="/login"','origin');const token='eyJhbGciOiJIUzI1NiJ9.'+Buffer.from(JSON.stringify({accountId:5,exp:Math.floor(Date.now()/1000)+3600})).toString('base64url')+'.synthetic';await ev('sessionStorage.setItem("token",'+JSON.stringify(token)+')');

 await visit('/attendance','Chọn buổi để điểm danh');await check('attendance entry guides users to actual schedule',"[...document.querySelectorAll('a')].some(a=>a.innerText==='Chọn buổi để điểm danh'&&a.href.includes('/schedule?date='))");
 await visit('/classes?classId=8&branchId=2','Bước tiếp theo của lớp');await wait(text('Lịch buổi thực tế đã có'),'session check');
 await check('class attendance selects actual session, retains class and branch',"[...document.querySelectorAll('.ant-drawer a')].some(a=>a.innerText==='Chọn buổi điểm danh'&&a.href.includes('/schedule?classId=8&branchId=2'))");
 await check('class secondary actions are grouped',"!!document.querySelector('[aria-label=\"Thao tác khác của lớp\"]')");await screenshot('class-next-steps');
 state.noSessions=true;await visit('/classes?classId=8&branchId=2','Chưa có buổi học thực tế');checks.push('class with no real sessions explains preparation instead of recording by date');state.noSessions=false;
 await visit('/grades?classId=8&branchId=2&returnTo=%2Fclasses%3FclassId%3D8','Tạo bài đánh giá');await wait("[...document.querySelectorAll('button')].some(b=>b.innerText==='Tạo bài đánh giá'&&!b.disabled)",'draft enables');
 await check('bound class defaults to scheme and hides legacy exam picker',"document.querySelector('[role=tab][aria-selected=true]').innerText.includes('quy chế') && !document.body.innerText.includes('Chọn bài kiểm tra')");
 await check('return label identifies class workspace',text('Quay lại lớp học'));await screenshot('scheme-default');
 state.previewFail=true;state.previewDelay=400;await visit('/grades?classId=8&branchId=2','Tạo bài đánh giá');await check('entry disabled before confirmed workflow',"[...document.querySelectorAll('button')].some(b=>b.innerText==='Tạo bài đánh giá'&&b.disabled)");await click('Xem trạng thái');await click('Xem trạng thái');await wait(text('Dịch vụ đang gặp sự cố'),'preview failure');await click('Nhập kết quả');await click('Nhập kết quả');await check('preview failure keeps entry disabled',"[...document.querySelectorAll('button')].some(b=>b.innerText==='Tạo bài đánh giá'&&b.disabled)");state.previewFail=false;state.previewDelay=0;
 state.workflow='SUBMITTED';await visit('/grades?classId=8','Bảng điểm đang duyệt hoặc đã công bố');await check('submitted workflow explains disabled mutations',"[...document.querySelectorAll('button')].some(b=>b.innerText==='Tạo bài đánh giá'&&b.disabled)");await click('Xem trạng thái');await wait(text('Tổng hợp và công bố kết quả'),'workflow tab');checks.push('locked entry links to workflow without changing it');state.workflow='DRAFT';
 state.bound=false;await visit('/grades?classId=8','Chọn bài kiểm tra');await check('unbound class retains legacy grade board',"document.querySelector('[role=tab][aria-selected=true]').innerText==='Điểm theo bài kiểm tra'");state.bound=true;
 state.bindingFail=true;await visit('/grades?classId=8','Chưa xác minh được quy chế');await check('binding failure does not silently select legacy board',"!document.querySelector('[role=tab][aria-selected=true]')");state.bindingFail=false;
 await visit('/grades?classId=8&view=grades&returnTo=%2Fclasses%3FclassId%3D8','Chọn bài kiểm tra');await ev("[...document.querySelectorAll('.ant-select')].find(e=>e.innerText.includes('Chọn bài kiểm tra')).querySelector('input').focus()");await send('Input.dispatchKeyEvent',{type:'keyDown',key:'ArrowDown',code:'ArrowDown',windowsVirtualKeyCode:40});await send('Input.dispatchKeyEvent',{type:'keyDown',key:'Enter',code:'Enter',windowsVirtualKeyCode:13});await wait('location.search.includes("examId=55")','legacy exam chosen');await check('exam selection preserves return context',"location.search.includes('returnTo=')&&location.search.includes('view=grades')");
 await visit('/attendance?sessionId=101&returnTo=%2Fdashboard','Kiểm tra danh sách trước khi lưu');await check('attendance return identifies dashboard',text('Quay lại tổng quan'));
 await click('Tất cả có mặt');await click('Quay lại tổng quan');await wait(text('Bỏ thay đổi điểm danh chưa lưu?'),'dirty confirmation');await click('Tiếp tục sửa','document.querySelector(".ant-modal")');assert.equal(state.attendanceWrites.length,0);checks.push('dirty attendance return requires confirmation and creates no record');
 await ev("(()=>{const b=[...document.querySelectorAll('button')].find(b=>b.innerText==='Lưu điểm danh');b.click();b.click()})()");await wait(text('Đã ghi nhận điểm danh.'),'saved sheet');assert.equal(state.attendanceWrites.length,1);assert.equal(state.attendanceWrites[0].sessionId,101);checks.push('double save records one actual-session attendance');await check('authorized manager can continue from saved attendance to grades',text('Mở bảng điểm lớp'));await screenshot('attendance-saved');
 state.role='TEACHER';await visit('/attendance','Chọn buổi để điểm danh');await check('teacher attendance entry opens personal teaching schedule',"[...document.querySelectorAll('a')].some(a=>a.innerText==='Chọn buổi để điểm danh'&&a.href.includes('/my-schedule?date='))");state.classHistory=false;await visit('/attendance?sessionId=101','Buổi này chỉ được xem');await check('substitute with session-only permission has no whole-class grade link','!'+text('Mở bảng điểm lớp'));
 state.role='STAFF';state.classHistory=true;await visit('/attendance?sessionId=101','Buổi này chỉ được xem');await check('staff attendance does not expose grade action','!'+text('Mở bảng điểm lớp'));
 await send('Emulation.setDeviceMetricsOverride',{width:390,height:844,deviceScaleFactor:1,mobile:true});await check('attendance page fits 390px','document.documentElement.scrollWidth<=innerWidth+1');await screenshot('attendance-mobile');
 assert.equal(errors.length,0,errors.join('\n'));assert.equal(unhandled.length,0,'Missing fixtures: '+unhandled.join(', '));checks.push('no uncaught browser errors or unhandled fixture APIs');

}
run().then(()=>{fs.writeFileSync(path.join(out,'result.json'),JSON.stringify({status:'passed',checks,errors,unhandled,syntheticOnly:true,paymentRequests:state.paymentBodies.length,uniqueReceipts:state.payments.size},null,2));console.log(JSON.stringify({status:'passed',count:checks.length,checks,unhandled}));}).catch(e=>{fs.writeFileSync(path.join(out,'result.json'),JSON.stringify({status:'failed',error:e.stack,checks,errors,unhandled,requests},null,2));console.error(e.stack);process.exitCode=1;}).finally(async()=>{if(ws?.readyState===WebSocket.OPEN){try{await send('Browser.close');}catch{}ws.close();}if(browser&&!browser.killed)browser.kill();server.close();});
