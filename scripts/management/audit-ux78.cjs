// Read-only business UI audit. Login creates normal sessions; no business form is submitted.
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict'),{spawn}=require('node:child_process');
const root=path.resolve(__dirname,'../..'),out=path.join(root,'tmp/tb6-live/ux78-local');fs.mkdirSync(out,{recursive:true});
let child,ws,id=0;const pending=new Map(),rows=[],errors=[];const delay=ms=>new Promise(r=>setTimeout(r,ms));
function send(method,params={}){return new Promise((resolve,reject)=>{const key=++id;const timer=setTimeout(()=>{pending.delete(key);reject(Error('CDP timeout'));},15000);pending.set(key,{resolve,reject,timer});ws.send(JSON.stringify({id:key,method,params}));});}
async function ev(expression){const r=await send('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});if(r.exceptionDetails)throw Error(r.exceptionDetails.text);return r.result.value;}
async function wait(expression){for(let i=0;i<100;i++){if(await ev(expression))return;await delay(100);}throw Error('UI wait failed: '+expression);}
async function run(){
 child=spawn('C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',['--headless=new','--disable-gpu','--no-first-run','--remote-debugging-port=19258','--user-data-dir='+path.join(out,'chrome-profile'),'about:blank'],{windowsHide:true,stdio:'ignore'});
 let page;for(let i=0;i<100;i++){try{page=(await(await fetch('http://127.0.0.1:19258/json/list')).json()).find(t=>t.type==='page');if(page)break;}catch{}await delay(100);}assert.ok(page,'Chrome ready');
 ws=new WebSocket(page.webSocketDebuggerUrl);ws.onmessage=e=>{const m=JSON.parse(e.data);if(m.id){const p=pending.get(m.id);pending.delete(m.id);if(p){clearTimeout(p.timer);m.error?p.reject(Error(m.error.message)):p.resolve(m.result);}}else if(m.method==='Runtime.exceptionThrown')errors.push(m.params.exceptionDetails.exception?.description||m.params.exceptionDetails.text);};await new Promise((r,j)=>{ws.onopen=r;ws.onerror=j;});await send('Runtime.enable');await send('Page.enable');
 for(const username of ['superadmin','admin1','staff1','teacher1']){
   const response=await fetch('http://127.0.0.1:15173/api/v1/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({username,password:'123456'})});
   if(!response.ok){rows.push({actor:username,status:'login-not-available',http:response.status});continue;}
   const login=await response.json();if(!login.token)throw Error('Missing login token');
   await send('Page.navigate',{url:'http://127.0.0.1:15173/login'});await wait('document.readyState==="complete"');
   await ev('localStorage.clear();sessionStorage.clear();sessionStorage.setItem("token",'+JSON.stringify(login.token)+')');
   const role=login.role;
   const responseClasses=await fetch('http://127.0.0.1:15173/api/v1/academic/classes?size=1',{headers:{Authorization:'Bearer '+login.token}});
   const first=responseClasses.ok?(await responseClasses.json()).content?.[0]:null;
   const paths=role==='TEACHER'?['/dashboard','/my-classes','/my-schedule','/attendance','/grades']:['/dashboard','/classes','/schedule','/payments','/tuition',role==='TEACHER'?'/attendance?workQueue=attendance':'/leads?workQueue=leads',role==='TEACHER'?'/grades?workQueue=grades':'/support-requests?workQueue=support'];
   if(first){paths.push((role==='TEACHER'?'/my-classes':'/classes')+'?classId='+first.id+'&branchId='+first.branchId);if(role!=='STAFF')paths.push('/grades?classId='+first.id+'&branchId='+first.branchId);}
   if(role!=='TEACHER'){const rs=await fetch('http://127.0.0.1:15173/api/v1/academic/students?size=1',{headers:{Authorization:'Bearer '+login.token}});const first=rs.ok?(await rs.json()).content?.[0]:null;if(first)paths.push('/students?studentId='+first.id+'&branchId='+first.branchId);}
   if(role==='SUPER_ADMIN'||role==='ADMIN')paths.push('/reports','/reports?allAssigned=true','/accounts',role==='SUPER_ADMIN'?'/administrators':'/teachers','/grades?workQueue=grades','/documents?workQueue=documents','/enrollment?workQueue=enrollment');
   for(const route of paths){
     await send('Page.navigate',{url:'http://127.0.0.1:15173'+route});await wait('!!document.querySelector("main h1,main h2,.ant-result-title")');await delay(1300);
     const data=await ev(`({route:location.pathname,heading:document.querySelector('main h1,main h2,.ant-result-title')?.textContent,rows:document.querySelectorAll('tbody tr[data-row-key]').length,badges:[...document.querySelectorAll('a.work-badge')].filter(e=>e.getBoundingClientRect().width>0).map(e=>e.getAttribute('aria-label')),visiblePrimaryButtons:[...document.querySelectorAll('main button.ant-btn-primary')].filter(e=>e.getBoundingClientRect().width>0).map(e=>e.innerText),overflow:document.documentElement.scrollWidth>innerWidth+1,loadErrors:[...document.querySelectorAll('main .ant-alert-error')].map(e=>e.innerText)})`);
     rows.push({role,requestedRoute:route,...data});
   }
 }
 const reportFile='live.json';
 fs.mkdirSync(path.join(root,'docs/management-ux/ux78'),{recursive:true});fs.writeFileSync(path.join(root,'docs/management-ux/ux78',reportFile),JSON.stringify({checkedAt:new Date().toISOString(),rows,errors,businessFormsSubmitted:false,notes:'Existing local accounts used once for read-only UI audit. No password/config changed.'},null,2));console.log(JSON.stringify({roles:4,observations:rows.length,errors:errors.length,report:reportFile}));
}
run().catch(e=>{console.error(e.message);process.exitCode=1;}).finally(async()=>{if(ws?.readyState===WebSocket.OPEN){try{await send('Browser.close');}catch{}ws.close();}if(child&&!child.killed)child.kill();});
