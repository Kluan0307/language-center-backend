// QL6: real Auth -> Academic -> Finance -> Teaching on one disposable full DB clone.
const c=require('../docker/data-common.cjs'),crypto=require('node:crypto');
const {fs,path,root,assert}=c,stack=require('./ql6-stack.cjs')({migrations:['docs/migrations/V035__management_notification_sources.sql'],images:Object.fromEntries(['auth-service','academic-service','teaching-service','finance-service'].map(s=>[s,'language-center/'+s+':tb45'])),environment:{MANAGEMENT_NOTIFICATIONS_DUE_ENABLED:'false'}}),checks=[],evidence={};let before;
// Keep Node alive while undici sockets and AbortSignal timers are unreferenced.
const keepAlive=setInterval(()=>{},1000);
const date=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Ho_Chi_Minh',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
const reason='Nghiệm thu QL6 trên dữ liệu tạm',key=()=>crypto.randomUUID();
async function api(service,token,route,method='GET',body,status=200){const r=await fetch(stack.bases[service]+'/api/v1/'+service+route,{method,headers:{...(token?{Authorization:'Bearer '+token}:{}),'Content-Type':'application/json'},body:body===undefined?undefined:JSON.stringify(body),signal:AbortSignal.timeout(30000)});const text=await r.text();assert.equal(r.status,status,method+' '+service+route+' '+text.slice(0,450));return text?JSON.parse(text):null;}
function pass(label){checks.push(label);console.log('PASS '+label);}
async function run(){
 before=stack.digest();await stack.start();
 const tokens={};for(const name of ['superadmin','admin1','admin2','staff1','teacher1'])tokens[name]=(await api('auth',null,'/login','POST',{username:name,password:'123456'})).token;
 const sa=tokens.superadmin,admin=tokens.admin1,foreign=tokens.admin2,staff=tokens.staff1,teacher=tokens.teacher1;
 pass('Five accounts authenticate on isolated Auth; no source sessions created');
 const sample=stack.sql('SELECT c.course_id,c.teacher_id,c.room_id,c.branch_id FROM school_classes c WHERE c.branch_id=1 AND c.teacher_id=1 ORDER BY c.id LIMIT 1').trim().split('\t').map(Number);assert.equal(sample.length,4);
 const [courseId,teacherId,roomId,branchId]=sample;
 const academicBefore=await api('academic',staff,'/stats/overview?branchId='+branchId);
 const coursePolicy=(await api('academic',sa,'/courses/'+courseId+'/admission')).policy;assert.ok(coursePolicy);
 const accepted=coursePolicy.acceptedLevels[0]?.levelId??coursePolicy.outputLevel.levelId;
 const policy=(await api('academic',sa,'/courses/'+courseId+'/admission','PUT',{expectedRevision:coursePolicy.revision,mode:'REQUIRES_ASSESSMENT',programId:coursePolicy.programId,outputLevelId:coursePolicy.outputLevel.levelId,acceptedLevelIds:[accepted],reason})).policy;
 const day=new Intl.DateTimeFormat('en-US',{timeZone:'Asia/Ho_Chi_Minh',weekday:'long'}).format(new Date()).toUpperCase();
 const school=await api('academic',admin,'/classes','POST',{code:'Q6-'+Date.now().toString().slice(-8),name:'Lớp nghiệm thu Q6',courseId,teacherId,teacherName:'Nguyễn Hải Anh',roomId,branchId,startDate:date,endDate:date,maxSize:10,schedules:[{dayOfWeek:day,startTime:'04:00',endTime:'05:00'}]});
 evidence.classId=school.id;
 const plan=await api('academic',admin,'/classes/'+school.id+'/duration-plan');await api('academic',admin,'/classes/'+school.id+'/duration-plan','PUT',{expectedRevision:plan.revision,source:'CUSTOM',expectedMinutes:60,reason});
 pass('New class references real course, teacher, room, admission policy and a 60-minute duration plan');
 let lead=await api('academic',staff,'/leads','POST',{fullName:'Học viên nghiệm thu Q6',phone:'09'+String(Date.now()).slice(-8),branchId,interestedCourseId:courseId,preferredClassId:school.id,source:'ACCEPTANCE'});
 lead=await api('academic',staff,'/leads/'+lead.id+'/status','PATCH',{version:lead.version,status:'CONTACTED',note:reason});
 let selection={leadVersion:lead.version,mode:'ENROLL',classId:school.id,acknowledgeSimilarProfiles:false};
 let preview=await api('academic',staff,'/leads/'+lead.id+'/intake/preview','POST',selection);assert.ok(preview.blockers.length>0);
 const count=stack.sql('SELECT COUNT(*) FROM students');await api('academic',staff,'/leads/'+lead.id+'/intake/confirm','POST',{requestId:key(),selection,fingerprint:preview.fingerprint,reason},409);assert.equal(stack.sql('SELECT COUNT(*) FROM students'),count);
 pass('Missing entry assessment blocks admission and leaves no partial student or enrollment');
 selection={...selection,mode:'PROFILE_ONLY',classId:undefined};preview=await api('academic',staff,'/leads/'+lead.id+'/intake/preview','POST',selection);assert.deepEqual(preview.blockers,[]);
 const intakeCommand={requestId:key(),selection,fingerprint:preview.fingerprint,reason};const intake=await api('academic',staff,'/leads/'+lead.id+'/intake/confirm','POST',intakeCommand);assert.deepEqual(await api('academic',staff,'/leads/'+lead.id+'/intake/confirm','POST',intakeCommand),intake);assert.equal(intake.enrollmentId,null);evidence.studentId=intake.studentId;
 const academicAfter=await api('academic',staff,'/stats/overview?branchId='+branchId);const total=r=>Object.values(r.overall.studentsByStatus).reduce((sum,n)=>sum+Number(n),0);assert.equal(total(academicAfter)-total(academicBefore),1);assert.equal(Number(stack.sql('SELECT COUNT(*) FROM students'))-Number(count),1);
 pass('Profile-only intake creates one student; replay after lost response returns the same result');
 let assessment=await api('academic',staff,'/students/'+intake.studentId+'/assessments','POST',{programId:policy.programId,levelId:accepted,method:'INTERVIEW',assessedOn:date,assessorName:'Giáo viên nghiệm thu',source:'Phỏng vấn đầu vào trong bộ nghiệm thu',score:null,maxScore:null});
 let placement=await api('academic',staff,'/enrollments/preview','POST',{studentId:intake.studentId,classId:school.id,intent:'ENROLL'});assert.equal(placement.eligible,false);
 assessment=await api('academic',staff,'/students/'+intake.studentId+'/assessments/'+assessment.id+'/confirm','POST',{version:assessment.version,reason});
 placement=await api('academic',staff,'/enrollments/preview','POST',{studentId:intake.studentId,classId:school.id,intent:'ENROLL'});assert.equal(placement.eligible,true);
 pass('Draft assessment has no admission effect; confirmed assessment enables the correct program/class');
 let enrollment=await api('academic',staff,'/enrollments','POST',{studentId:intake.studentId,classId:school.id});evidence.enrollmentId=enrollment.id;
 await api('academic',staff,'/enrollments','POST',{studentId:intake.studentId,classId:school.id},409);
 assert.equal((await api('academic',staff,'/classes/'+school.id)).schoolClass.currentSize,1);
 assert.equal((await api('academic',staff,'/enrollments/'+enrollment.id+'/tuition/retry','POST')).status,'CREATED');
 const bills=await api('finance',staff,'/tuitions?studentId='+intake.studentId+'&classId='+school.id+'&branchId='+branchId);assert.equal(bills.content.length,1);let tuition=bills.content[0];assert.equal(tuition.enrollmentId,enrollment.id);assert.ok(tuition.amount>0);evidence.tuitionId=tuition.id;
 pass('Academic enrollment delivers exactly one linked tuition to real Finance; duplicate enrollment blocked');
 const partial=Math.floor(Number(tuition.amount)/2),paymentCommand={tuitionId:tuition.id,amount:partial,paymentMethod:'CASH',requestKey:key(),note:reason};
 const revenuePath='/stats/overview?branchId='+branchId;const revenueBefore=await api('finance',admin,revenuePath);
 const payment=await api('finance',staff,'/payments','POST',paymentCommand);const replay=await api('finance',staff,'/payments','POST',paymentCommand);assert.equal(replay.id,payment.id);
 await api('finance',staff,'/payments','POST',{...paymentCommand,amount:partial+1},409);
 tuition=await api('finance',staff,'/tuitions/'+tuition.id);assert.equal(Number(tuition.paidAmount),partial);assert.equal(Number(tuition.balance),Number(tuition.amount)-partial);
 pass('Partial collection and response-loss replay produce one receipt and the exact remaining debt');
 const correction={type:'VOID',amount:partial,version:tuition.version,requestKey:key(),reason};await api('finance',staff,'/payments/'+payment.id+'/corrections','POST',correction,403);
 await api('finance',admin,'/payments/'+payment.id+'/corrections','POST',{...correction,version:tuition.version+1,requestKey:key()},409);
 const voided=await api('finance',admin,'/payments/'+payment.id+'/corrections','POST',correction);assert.equal((await api('finance',admin,'/payments/'+payment.id+'/corrections','POST',correction)).id,voided.id);
 tuition=await api('finance',staff,'/tuitions/'+tuition.id);assert.equal(Number(tuition.paidAmount),0);assert.equal(Number(tuition.balance),Number(tuition.amount));
 pass('Only manager can void a receipt; replay is idempotent and debt returns to full amount');
 await api('finance',staff,'/payments','POST',{...paymentCommand,amount:Number(tuition.amount),requestKey:key()});tuition=await api('finance',staff,'/tuitions/'+tuition.id);assert.equal(Number(tuition.balance),0);assert.equal(Number(tuition.paidAmount),Number(tuition.amount));
 assert.equal(Number(stack.sql('SELECT SUM(p.amount)-COALESCE((SELECT SUM(pc.amount) FROM payment_corrections pc WHERE pc.tuition_id='+tuition.id+'),0) FROM payments p WHERE p.tuition_id='+tuition.id)),Number(tuition.amount));
 pass('Replacement full receipt, correction history and MySQL net cash reconcile to tuition');
 const revenueAfter=await api('finance',admin,revenuePath);assert.equal(Number(revenueAfter.collected)-Number(revenueBefore.collected),Number(tuition.amount));assert.equal(Number(revenueBefore.outstanding)-Number(revenueAfter.outstanding),Number(tuition.amount));
 pass('Real revenue/debt report agrees with receipt-minus-void SQL totals');
 await api('finance',teacher,'/tuitions/'+tuition.id,'GET',undefined,403);await api('academic',foreign,'/classes/'+school.id,'GET',undefined,404);await api('finance',foreign,'/tuitions/'+tuition.id,'GET',undefined,404);await api('teaching',staff,'/grading/templates','GET',undefined,403);
 pass('Teacher finance, unassigned admin branch and staff grade access denied by real backends');
 await api('academic',admin,'/sessions/generate','POST',{classId:school.id,from:date,to:date});const sessions=await api('academic',teacher,'/sessions?classId='+school.id);assert.equal(sessions.content.length,1);const session=sessions.content[0];evidence.sessionId=session.id;
 let sheet=await api('academic',teacher,'/attendances/sheet?sessionId='+session.id);assert.equal(sheet.records.length,1);assert.equal(sheet.records[0].enrollmentId,enrollment.id);
 const attendance={classId:school.id,sessionId:session.id,sessionDate:date,version:sheet.version,records:[{enrollmentId:enrollment.id,status:'PRESENT',hasPermission:false}]};
 sheet=await api('academic',teacher,'/attendances/bulk','POST',attendance);assert.equal(sheet.records[0].saved,true);
 const attendanceReplay=await api('academic',teacher,'/attendances/bulk','POST',attendance);assert.equal(attendanceReplay.version,sheet.version);assert.equal(attendanceReplay.records.length,1);
 const changedAttendance={...attendance,records:[{enrollmentId:enrollment.id,status:'ABSENT',hasPermission:false}],reason};await api('academic',teacher,'/attendances/bulk','POST',changedAttendance,409);await api('academic',admin,'/attendances/bulk','POST',changedAttendance,409);
 const duration=await api('academic',admin,'/classes/'+school.id+'/duration-progress');assert.equal(duration.taughtMinutes,60);assert.equal(duration.timeReadyForClosure,true);
 pass('Actual-session attendance replays without duplicates, blocks unauthorized/stale changes and reconciles 60 taught minutes');
 const templates=await api('teaching',admin,'/grading/templates'),template=templates.find(t=>t.code==='INTERNAL');assert.ok(template);
 await api('teaching',admin,'/grading/classes/'+school.id+'/binding','PUT',{templateId:template.id,expectedRevision:0,reason});
 let activity,records;
 for(const component of template.spec.components){
  activity=await api('teaching',teacher,'/grading/classes/'+school.id+'/activities','POST',{name:'Đánh giá Q6 · '+component.name,classSessionId:session.id,components:[component.code]});
  records=[{studentId:intake.studentId,component:component.code,expectedVersion:null,status:'GRADED',score:component.maxScore,level:null,comment:'Hoàn thành mục tiêu khóa học'}];
  await api('teaching',teacher,'/grading/classes/'+school.id+'/activities/'+activity.id+'/marks','PUT',{records,reason});
 }
 assert.ok(activity&&records);
 let outcome=await api('teaching',teacher,'/grading/classes/'+school.id+'/preview');assert.equal(outcome.report.students.length,1);assert.equal(outcome.report.students[0].academicStatus,'PASS');
 const action=async(actor,kind,p,expected=200)=>api('teaching',actor,'/grading/classes/'+school.id+'/workflow/'+kind,'POST',{requestId:key(),expectedRevision:p.workflow.revision,fingerprint:p.fingerprint,reason},expected);
 outcome=await action(teacher,'SUBMIT',outcome);outcome=await action(admin,'REJECT',outcome);outcome=await action(teacher,'SUBMIT',outcome);await action(teacher,'APPROVE',outcome,403);outcome=await action(admin,'APPROVE',outcome);outcome=await action(admin,'PUBLISH',outcome);assert.equal(outcome.workflow.state,'PUBLISHED');
 await api('teaching',teacher,'/grading/classes/'+school.id+'/activities/'+activity.id+'/marks','PUT',{records,reason},409);
 pass('Real grading calculates PASS; teacher submits, manager approves/publishes and published marks lock');
 const completion=await api('teaching',admin,'/grading/classes/'+school.id+'/completion/preview','POST');assert.deepEqual(completion.blockers,[]);
 const confirm={requestId:key(),fingerprint:completion.fingerprint,reason};const results=await api('teaching',admin,'/grading/classes/'+school.id+'/completion/confirm','POST',confirm);const replayResults=await api('teaching',admin,'/grading/classes/'+school.id+'/completion/confirm','POST',confirm);
 // MySQL DATETIME(6) rounds Java nanoseconds. Compare identity/revision/content,
 // and timestamp at millisecond precision rather than wire-format nanoseconds.
 const business=r=>({...r,results:r.results.map(({confirmedAt,...row})=>row)});assert.deepEqual(business(replayResults),business(results));assert.equal(Date.parse(replayResults.results[0].confirmedAt),Date.parse(results.results[0].confirmedAt));
 const result=results.results.find(r=>r.enrollmentId===enrollment.id);assert.ok(result);enrollment=await api('academic',staff,'/enrollments/'+enrollment.id);
 enrollment=await api('academic',admin,'/enrollments/'+enrollment.id+'/status','PATCH',{studyStatus:'COMPLETED',version:enrollment.version,finalResultId:result.id,finalResultRevision:result.revision,reason});assert.equal(enrollment.studyStatus,'COMPLETED');assert.equal(enrollment.completionResultId,result.id);
 assert.equal(Number((await api('finance',staff,'/tuitions/'+tuition.id)).balance),0);assert.equal((await api('academic',admin,'/classes/'+school.id)).schoolClass.currentSize,0);
 pass('Published results finalize once and Academic completion links exact result without changing financial balance');
 const closure=await api('academic',admin,'/classes/'+school.id+'/closure');const close={requestId:key(),expectedRevision:closure.revision,reason};await api('academic',staff,'/classes/'+school.id+'/close','POST',close,403);const closed=await api('academic',admin,'/classes/'+school.id+'/close','POST',close);assert.equal(closed.closed,true);assert.equal((await api('academic',admin,'/classes/'+school.id+'/close','POST',close)).revision,closed.revision);
 pass('Manager closes completed class with verified results; staff denied and close replay creates no new revision');

 async function authApi(token,path,method,body,status=200){return api('auth',token,path,method,body,status);}
 async function upload(path,fields,file){const form=new FormData();for(const [key,value]of Object.entries(fields))form.set(key,String(value));if(file)form.set('file',new Blob(['Material prepared for isolated TB45 acceptance.'],{type:'text/plain'}),'tb45.txt');const r=await fetch(stack.bases.teaching+'/api/v1/teaching'+path,{method:'POST',headers:{Authorization:'Bearer '+teacher},body:form});const text=await r.text();assert.equal(r.status,path.endsWith('/documents')?200:200,path+' '+text.slice(0,200));return JSON.parse(text);}
 // Document upload needs an open class; closure has already proved its rules above.
 // Use the course scope to exercise the same teacher's authorized materials.
 let document=await upload('/documents',{title:'TB45 learning material',courseId,branchId},true);
 document=await api('teaching',admin,'/documents/'+document.id+'/review','PATCH',{status:'REJECTED',version:document.version,reason});
 assert.ok((await api('academic',teacher,'/management/work-items?key=documents')).content.some(t=>t.resourceId===String(document.id)));
 document=await upload('/documents/'+document.id+'/resubmit',{title:'TB45 revised material',version:document.version,reason},false);
 document=await api('teaching',admin,'/documents/'+document.id+'/review','PATCH',{status:'APPROVED',version:document.version,reason});
 pass('Real document upload, rejection, resubmission and approval produce versioned manager/uploader events');
 let ticket=await authApi(teacher,'/internal-support/tickets','POST',{category:'USAGE',title:'TB45 private system support',description:'Isolated acceptance request for internal support.',branchId:null});
 await authApi(admin,'/internal-support/tickets/'+ticket.id+'/replies','POST',{version:ticket.version,message:'Not allowed outside global ticket scope',status:'RESOLVED'},404);
 await authApi(sa,'/internal-support/tickets/'+ticket.id+'/replies','POST',{version:ticket.version,message:'Resolved in disposable acceptance.',status:'RESOLVED'});
 pass('Global support reply stays private to its owner; branch admin cannot manage system-wide ticket');
 const wait=ms=>new Promise(r=>setTimeout(r,ms));
 let ownInbox;for(let i=0;i<45;i++){ownInbox=await api('academic',teacher,'/management/notifications?size=100');if(ownInbox.content.some(n=>n.kind==='INTERNAL_REPLY'&&n.resourceId===String(ticket.id))&&ownInbox.content.some(n=>n.kind==='DOCUMENT_REVIEWED'&&n.resourceId===String(document.id)))break;await wait(1000);}
 assert.ok(ownInbox.content.some(n=>n.kind==='INTERNAL_REPLY'&&n.branchId===null&&n.resourceId===String(ticket.id)));
 assert.ok(ownInbox.content.some(n=>n.kind==='DOCUMENT_REVIEWED'&&n.resourceId===String(document.id)&&!n.actionable));
 const managerInbox=await api('academic',admin,'/management/notifications?size=100');assert.ok(managerInbox.content.some(n=>n.kind==='DOCUMENT_PENDING'&&n.resourceId===String(document.id)));assert.ok(managerInbox.content.some(n=>n.kind==='GRADE_SUBMITTED'&&n.resourceId===String(school.id)));
 assert.ok(ownInbox.content.some(n=>n.kind==='GRADE_RETURNED'&&n.resourceId===String(school.id)&&!n.actionable));
 const foreignInbox=await api('academic',foreign,'/management/notifications?size=100');assert.ok(!foreignInbox.content.some(n=>n.resourceId===String(document.id)&&n.kind.startsWith('DOCUMENT_')));
 pass('Four real services dispatch to authorized accounts only and resolved work becomes non-actionable history');
 const personal=ownInbox.content.find(n=>n.kind==='DOCUMENT_REVIEWED'&&n.resourceId===String(document.id));await api('academic',teacher,'/management/notifications/'+personal.id+'/read','PUT');assert.ok((await api('academic',teacher,'/management/notifications?size=100')).content.find(n=>n.id===personal.id).readAt);
 await api('academic',staff,'/management/notifications/'+personal.id+'/read','PUT',undefined,404);
 pass('Reading a personal notification is isolated from staff and from the underlying work state');
 evidence.finalResultId=result.id;evidence.finalOutcome=result.outcome;evidence.billAmount=Number(tuition.amount);evidence.finalBalance=0;
}
(async()=>{let failure,cleaned=false,unchanged=false;try{await run();}catch(e){failure=e;stack.logs();fs.writeFileSync(path.join(stack.folder,'failure.txt'),e.stack);console.error(e.message);}finally{try{await stack.cleanup();cleaned=true;}catch(e){failure??=e;console.error('Cleanup failed: '+e.message);}try{unchanged=before===stack.digest();assert.ok(unchanged,'Source business data changed');}catch(e){failure??=e;}}
 const report={checkedAt:new Date().toISOString(),status:failure?'failed':'passed',checks,evidence,realServices:['auth','academic','teaching','finance'],syntheticApiResponses:false,isolatedFullDatabaseClone:true,externalProvidersDisabled:true,sourceBusinessTables:stack.sourceTables,sourceBusinessDataUnchanged:unchanged,temporaryResourcesCleaned:cleaned,failure:failure?.message??null};const out=path.join(root,'docs/management-notifications/tb45');fs.mkdirSync(out,{recursive:true});fs.writeFileSync(path.join(out,'integration.json'),JSON.stringify(report,null,2));console.log(JSON.stringify(report));if(failure)process.exitCode=1;
})().finally(()=>clearInterval(keepAlive));
