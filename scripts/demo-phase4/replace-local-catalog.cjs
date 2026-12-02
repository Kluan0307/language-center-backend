const { mysql, compose, fs, path, root, assert, identifier, sha } = require('../docker/data-common.cjs');
const plan = require('./plan-class-refresh.cjs');
const read = sql => mysql(sql).split(/\r?\n/).filter(Boolean).map(line => line.split('\t'));
const str = value => value == null ? 'NULL' : typeof value === 'number' ? String(value)
  : "CONVERT(X'" + Buffer.from(value, 'utf8').toString('hex') + "' USING utf8mb4)";
const reset = new Set(`assessment_events attendance_changes attendances class_admission_events
class_closure_events class_closures class_duration_plans class_result_barriers class_sessions
course_admission_levels course_admission_policies course_audiences course_duration_plans courses
document_events document_sharing_events documents enrollment_admissions enrollment_periods enrollments
evaluation_policies evaluation_policy_exams evaluation_states exam_candidates exams final_results
grade_changes grade_publications grades grading_activities grading_candidates grading_class_bindings
grading_completion_batches grading_conversions grading_course_defaults grading_events grading_legacy_imports
grading_marks grading_releases lead_activities lead_intake_receipts leads learning_events
management_event_outbox management_notifications payment_corrections payment_orders payment_outbox
payment_provider_events payment_provider_transactions payment_reconcile_operations payments
placement_assessments placement_exceptions published_grades result_reopens schedules school_classes
session_events student_account_provisionings student_notification_outbox student_notification_preferences
student_notifications student_push_deliveries student_push_devices student_support_messages
student_support_operations student_support_requests student_support_status_events students tuition
tuition_adjustments website_inquiries`.split(/\s+/));
const tables = new Set(read('SHOW TABLES').flat());
const foreignKeys = read(`SELECT DISTINCT TABLE_NAME,REFERENCED_TABLE_NAME FROM information_schema.KEY_COLUMN_USAGE
 WHERE TABLE_SCHEMA=DATABASE() AND REFERENCED_TABLE_SCHEMA=DATABASE() ORDER BY TABLE_NAME`);
for (const [child,parent] of foreignKeys) assert.ok(!reset.has(parent) || reset.has(child), child+' refers to '+parent);
const pending = new Set(reset);
const order = [];
while (pending.size) {
  const table = [...pending].find(parent => !foreignKeys.some(([child,p]) => p===parent && child!==p && pending.has(child)));
  assert.ok(table, 'Foreign key cycle');
  assert.ok(tables.has(table), table);
  pending.delete(table);
  order.push(table);
}
const [actor] = read("SELECT id,username FROM accounts WHERE role='SUPER_ADMIN' AND status=1 ORDER BY id LIMIT 1");
assert.ok(actor);
const [actorId, actorName] = [+actor[0],actor[1]];
const branches = new Map(read('SELECT code,id FROM branches').map(([code,id])=>[code,+id]));
const targetBranches = [...new Set(plan.rows.map(row=>branches.get(row.branch)))];
assert.equal(targetBranches.length,4);
const programs = new Map(read('SELECT code,id,name FROM programs').map(([code,id,name])=>[code,{id:+id,name}]));
const levels = new Map(read('SELECT program_id,code,id,name FROM program_levels').map(([p,code,id,name])=>[p+':'+code,{id:+id,name}]));
const audiences = new Map(read('SELECT code,id FROM audience_groups').map(([code,id])=>[code,+id]));
const rooms = new Map(read('SELECT code,id,name FROM rooms').map(([code,id,name])=>[code,{id:+id,name}]));
const teachers = new Map(read('SELECT id,full_name FROM teachers').map(([id,name])=>[+id,name]));
const staff = read(`SELECT b.code,a.id,s.full_name FROM staffs s JOIN accounts a ON a.id=s.account_id
 JOIN account_branches ab ON ab.account_id=a.id JOIN branches b ON b.id=ab.branch_id
 WHERE ab.status=1 AND a.status=1 AND s.work_status='ACTIVE' ORDER BY a.id`);
const accounts = read(`SELECT branch_id,id,username FROM accounts WHERE role='STUDENT' AND status=1
 ORDER BY (username='0977777777') DESC,id`);
const days = ['SUNDAY','MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY'];
const sql = ['CREATE TEMPORARY TABLE refresh_check (label VARCHAR(120), ok INT NOT NULL CHECK(ok=1));','START TRANSACTION;'];
const check = (label, condition) => sql.push(`INSERT INTO refresh_check VALUES (${str(label)}, IF((${condition}),1,0));`);
const ids = new Map(read(`SELECT table_name,AUTO_INCREMENT FROM information_schema.tables WHERE table_schema=DATABASE()
 AND AUTO_INCREMENT IS NOT NULL`).map(([table,id])=>[table,+id-1]));
const reserveId = table => {
  assert.ok(ids.has(table), table);
  const id = ids.get(table)+1;
  ids.set(table,id);
  return id;
};
function insert(table, row, generatedId = true) {
  const id = generatedId ? reserveId(table) : null;
  const data = generatedId ? {id,...row} : row;
  sql.push(`INSERT INTO ${identifier(table)} (${Object.keys(data).map(identifier).join(',')}) VALUES (${Object.values(data).map(str).join(',')});`);
  return id;
}
const today = plan.today;
const stamp = today + ' 00:00:00';
const dateAdd = (date, days) => new Date(Date.parse(date+'T00:00:00Z')+days*86400000).toISOString().slice(0,10);
const old = Object.fromEntries(read([...reset].map(t=>`SELECT '${t}',COUNT(*) FROM ${identifier(t)};`).join('\n')).map(([t,n])=>[t,+n]));
check('exclusive transaction', "GET_LOCK('language-center:replace-local-catalog',0)=1");
for (const table of order) {
  check('original '+table, `(SELECT COUNT(*) FROM ${identifier(table)})=${old[table]}`);
  sql.push(`DELETE FROM ${identifier(table)};`);
}
sql.push("DELETE FROM website_edit_events WHERE kind IN ('COURSE','CLASS');",
  "DELETE FROM website_publications WHERE kind IN ('COURSE','CLASS');");
const publication = (kind,id,slug,program,summary) => insert('website_publications',{
  kind,source_id:id,slug,program_id:program,state:'PUBLISHED',summary,show_tuition:1,
  updated_at:stamp,updated_by:actorId,version:0,
});
const catalog = new Map();
for (const [index,row] of plan.rows.entries()) {
  const {course,name,capacity,minutes,sessionCount,branch,teacherId} = row;
  const group = course.startsWith('MG')?'PRESCHOOL':course.startsWith('TH')?'PRIMARY':
    course.startsWith('CS')?'SECONDARY':'ADULT';
  const programCode = course.startsWith('GT') ? 'COMMUNICATION' : row.program;
  const program = programs.get(programCode);
  const branchId = branches.get(branch);
  const room = rooms.get(row.room);
  const teacherName = teachers.get(teacherId);
  const branchStaff = staff.filter(([code])=>code===branch);
  assert.ok(branchStaff.length && room && teacherName && program && branchId);
  const fee = sessionCount * (group==='PRESCHOOL'?120000:programCode==='IELTS'?225000:155000);
  const target = course.replace(/^(IEL|TC)/,'');
  const levelCode = programCode==='IELTS' ? target[0]+'.'+target[1] :
    programCode==='TOEIC' ? (target==='0'?'BASIC':target) :
    programCode==='COMMUNICATION' ? (['GT01','GT02','GT05'].includes(course)?'BASIC':'ADVANCED') :
    group==='PRESCHOOL' ? (['MG01','MG02'].includes(course)?'PRE1':'PRE2') :
    group==='PRIMARY' ? (['TH01','TH02','TH03'].includes(course)?'A1':'A2') :
    (['CS06','CS07'].includes(course)?'A2':'B1');
  const levelKey = program.id+':'+levelCode;
  if (!levels.has(levelKey)) {
    const levelName='Mục tiêu '+levelCode;
    const levelId=insert('program_levels',{program_id:program.id,code:levelCode,name:levelName,
      sort_order:100+index,active:1,version:0});
    levels.set(levelKey,{id:levelId,name:levelName});
  }
  const level=levels.get(levelKey);
  const courseId = insert('courses',{branch_id:branchId,code:course,name,program_id:program.id,
    status:'OPEN',max_students:capacity,tuition_fee:fee,expected_minutes:minutes,level:levelCode,
    duration_revision:1,classification_revision:1,content:`${sessionCount} buổi, tổng ${minutes} phút.`,
    entry_requirement:'Tư vấn trình độ và mục tiêu trước khi ghi danh.'});
  insert('course_audiences',{course_id:courseId,audience_group_id:audiences.get(group)},false);
  insert('course_duration_plans',{course_id:courseId,revision:1,expected_minutes:minutes,
    actor_id:actorId,actor_name:actorName,occurred_at:stamp,reason:'Thời lượng khóa học'});
  const policyId = insert('course_admission_policies',{course_id:courseId,revision:1,mode:'OPEN_ENTRY',
    program_id:program.id,program_code:programCode,program_name:program.name,confirmed_by:actorId,
    output_level_id:level.id,output_level_code:levelCode,output_level_name:level.name,
    confirmed_by_name:actorName,confirmed_at:stamp,reason:'Tư vấn và xác nhận lớp phù hợp'});
  const size = plan.students.filter(student=>student.classCode===row.code).length;
  const classId=insert('school_classes',{branch_id:branchId,code:row.code,name,current_size:size,
    max_size:capacity,start_date:row.firstDate,end_date:row.lastDate,status:row.firstDate>today?'UPCOMING':'ONGOING',
    status_manually_set:0,teacher_id:teacherId,teacher_name:teacherName,room_id:room.id,course_id:courseId,
    session_end_date:row.lastDate,sessions_initialized:1,admission_policy_id:policyId,admission_revision:1,
    duration_revision:1,expected_minutes:minutes});
  insert('class_duration_plans',{class_id:classId,course_id:courseId,course_revision:1,revision:1,
    expected_minutes:minutes,source:'COURSE',actor_id:actorId,actor_name:actorName,occurred_at:stamp,
    reason:'Theo thời lượng khóa học'});
  const schedule = new Map(row.days.map(day=>[day,insert('schedules',{class_id:classId,
    day_of_week:days[day],start_time:row.startTime,end_time:row.endTime})]));
  for (const date of row.sessionDates) {
    insert('class_sessions',{class_id:classId,session_date:date,start_time:row.startTime,end_time:row.endTime,
      room_id:room.id,room_name:room.name,teacher_id:teacherId,teacher_name:teacherName,
      planned_teacher_id:teacherId,planned_teacher_name:teacherName,status:date<today?'COMPLETED':'SCHEDULED',
      kind:'REGULAR',source_date:date,source_schedule_id:schedule.get(new Date(date+'T00:00:00Z').getUTCDay()),
      customized:0,version:0,created_at:stamp,updated_at:stamp});
  }
  publication('COURSE',courseId,course.toLowerCase(),program.id,name);
  publication('CLASS',classId,row.code.toLowerCase(),program.id,name);
  const [,ownerId,ownerName] = branchStaff[index%branchStaff.length];
  catalog.set(row.code,{...row,courseId,classId,branchId,policyId,fee,programId:program.id,levelCode,ownerId:+ownerId,ownerName});
}
const selectedAccounts = new Set();
for (const student of plan.students) {
  const cl = catalog.get(student.classCode);
  const account = accounts.find(([branch,id])=>+branch===cl.branchId&&!selectedAccounts.has(+id));
  assert.ok(account, 'Student account unavailable for '+student.branch);
  const [, id, username] = account;
  selectedAccounts.add(+id);
  const number = reserveId('student_code_numbers');
  sql.push(`INSERT INTO student_code_numbers (id) VALUES (${number});`);
  const demo = username==='0977777777';
  const fullName = demo ? 'Học viên Demo' : student.fullName;
  const phone = demo ? username : student.phone;
  const studentId=insert('students',{account_id:+id,branch_id:cl.branchId,student_code:'HV'+String(number).padStart(4,'0'),
    full_name:fullName,phone,date_of_birth:student.dateOfBirth,guardian_name:student.guardianName,
    guardian_phone:student.guardianPhone,registered_at:today,status:'STUDYING',version:0});
  const activeFrom = cl.firstDate<today ? today : cl.firstDate;
  const enrollment=insert('enrollments',{student_id:studentId,class_id:cl.classId,enrolled_at:stamp,
    study_status:'STUDYING',registered_by:cl.ownerId,registered_by_name:cl.ownerName,tuition_delivery:'CREATED',
    tuition_fee:cl.fee,version:0});
  insert('enrollment_periods',{enrollment_id:enrollment,active_from:activeFrom});
  insert('enrollment_admissions',{enrollment_id:enrollment,student_id:studentId,class_id:cl.classId,
    class_revision:1,policy_id:cl.policyId,academic_status:'ELIGIBLE',intent:'ENROLL',
    fingerprint:sha('catalog-refresh-'+enrollment),
    policy_snapshot:JSON.stringify({mode:'OPEN_ENTRY',policyId:cl.policyId,programId:cl.programId,outputLevelCode:cl.levelCode}),
    assessment_snapshot:'{}',actor_id:cl.ownerId,actor_name:cl.ownerName,accepted_at:stamp});
  insert('tuition',{student_id:studentId,student_name:fullName,class_id:cl.classId,class_name:cl.name,
    course_id:cl.courseId,course_name:cl.name,branch_id:cl.branchId,enrollment_id:enrollment,currency:'VND',
    original_amount:cl.fee,amount:cl.fee,discount_amount:0,paid_amount:0,due_date:dateAdd(activeFrom,7),
    status:'UNPAID',version:0});
}
sql.push(`UPDATE accounts SET status=IF(id IN (${[...selectedAccounts].join(',')}),1,0),
 session_version=session_version+1 WHERE role='STUDENT';`);
for (const lead of plan.leads) {
  const cl=catalog.get(lead.preferredClass);
  const id=insert('leads',{branch_id:cl.branchId,full_name:lead.fullName,phone:lead.phone,status:'NEW',
    source:'REFERRAL',interested_course_id:cl.courseId,preferred_class_id:cl.classId,preferred_time:cl.weekly,
    assigned_to:cl.ownerId,assigned_to_name:cl.ownerName,next_contact_at:dateAdd(today,1)+' 10:00:00',
    created_at:stamp,updated_at:stamp,version:0});
  insert('lead_activities',{lead_id:id,action:'CREATED',note:'Khách hàng quan tâm lịch khai giảng.',
    new_status:'NEW',assignee_id:cl.ownerId,assignee_name:cl.ownerName,actor_id:cl.ownerId,
    actor_name:cl.ownerName,occurred_at:stamp});
}
for(const [table,count] of Object.entries({courses:30,school_classes:30,class_sessions:plan.sessions,
  students:200,leads:100,enrollments:200,tuition:200,payments:0})) {
  check(table,`(SELECT COUNT(*) FROM ${identifier(table)})=${count}`);
}
check('no finished classes',"NOT EXISTS (SELECT 1 FROM school_classes WHERE status='FINISHED' OR end_date<CURDATE())");
check('unique lead phone','(SELECT COUNT(DISTINCT phone) FROM leads)=100');
check('equal branch distribution',`NOT EXISTS (SELECT 1 FROM branches b WHERE b.id IN (${targetBranches.join(',')})
 AND ((SELECT COUNT(*) FROM leads l WHERE l.branch_id=b.id)<>25 OR (SELECT COUNT(*) FROM students s WHERE s.branch_id=b.id)<>50))`);
check('no room or teacher overlap',`NOT EXISTS (SELECT 1 FROM class_sessions a JOIN class_sessions b
 ON a.id<b.id AND a.session_date=b.session_date AND a.start_time<b.end_time AND b.start_time<a.end_time
 AND (a.room_id=b.room_id OR a.teacher_id=b.teacher_id))`);
check('class totals and capacity',`NOT EXISTS (SELECT 1 FROM school_classes c WHERE c.max_size<c.current_size
 OR c.current_size<>(SELECT COUNT(*) FROM enrollments e WHERE e.class_id=c.id)
 OR c.expected_minutes<>(SELECT SUM((TIME_TO_SEC(s.end_time)-TIME_TO_SEC(s.start_time))/60) FROM class_sessions s WHERE s.class_id=c.id))`);
check('lead branch and class consistency',`NOT EXISTS (SELECT 1 FROM leads l JOIN school_classes c
 ON c.id=l.preferred_class_id WHERE l.branch_id<>c.branch_id OR l.interested_course_id<>c.course_id)`);
check('enrollment branch consistency',`NOT EXISTS (SELECT 1 FROM enrollments e JOIN students s ON s.id=e.student_id
 JOIN school_classes c ON c.id=e.class_id WHERE s.branch_id<>c.branch_id)`);
sql.push('COMMIT;');

const mode = process.argv[2];
assert.ok(['--preview','--apply'].includes(mode));
if (mode==='--preview') {
  console.log(JSON.stringify({old,courses:plan.courses,classes:plan.classes,leads:plan.leads.length,
    students:plan.students.length,sessions:plan.sessions},null,2));
} else {
  const backupDir=path.join(root,'storage','local-backups');
  fs.mkdirSync(backupDir,{recursive:true});
  const backup=path.join(backupDir,'before-catalog-'+Date.now()+'.sql');
  const dump=compose(['exec','-T','mysql','sh','-c',
    'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" exec mysqldump -uroot --single-transaction --no-tablespaces --default-character-set=utf8mb4 --set-gtid-purged=OFF "$MYSQL_DATABASE"']);
  assert.ok(dump.includes('Dump completed') && dump.includes('CREATE TABLE `school_classes`'));
  fs.writeFileSync(backup,dump+'\n',{flag:'wx'});
  console.log('Backup: '+backup);
  const batch=sql.join('\n');
  try { mysql(batch); }
  catch(error) {
    const line=Number(String(error.stderr).match(/at line (\d+)/)?.[1]);
    const statement=batch.split('\n')[line-2];
    const label=statement?.match(/refresh_check VALUES \(CONVERT\(X'([a-f0-9]+)'/i)?.[1];
    if(label) throw new Error('Transaction rolled back: '+Buffer.from(label,'hex').toString('utf8'),{cause:error});
    throw error;
  }
  const indexed = +mysql("SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='leads' AND index_name='uk_leads_phone'");
  if (!indexed) mysql('ALTER TABLE leads ADD UNIQUE INDEX uk_leads_phone (phone);');
  console.log(mysql(`SELECT status,COUNT(*) FROM school_classes GROUP BY status;
    SELECT b.code,(SELECT COUNT(*) FROM courses WHERE branch_id=b.id),
    (SELECT COUNT(*) FROM students WHERE branch_id=b.id),(SELECT COUNT(*) FROM leads WHERE branch_id=b.id)
    FROM branches b WHERE b.id IN (${targetBranches.join(',')}) ORDER BY b.code;
    SELECT COUNT(*) AS sessions FROM class_sessions;`));
}
