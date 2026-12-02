// Read-only preview for the next intake. Dates and room/teacher choices are checked
// against the current Docker database. This tool does not create or delete records.
const { mysql, assert } = require('../docker/data-common.cjs');

const plans = [
  ['CN01', ['GT01', 'MG02', 'TH01', 'TH03', 'CS06', 'MG01', 'IEL40', 'IEL55']],
  ['CN02', ['MG03', 'TH02', 'TH04', 'CS07', 'CS08', 'GT02', 'IEL60', 'IEL65']],
  ['CN03', ['TH05', 'CS09', 'GT03', 'TC450', 'TC550', 'TC650', 'IEL70']],
  ['CN04', ['MG04', 'GT04', 'GT05', 'TC750', 'TC900', 'TC0', 'IEL75']],
];
const catalog = {
  MG01: ['Mẫu giáo 1 – Làm quen', 'GE', 960, 12],
  MG02: ['Mẫu giáo 2 – Nghe và nói', 'GE', 960, 12],
  MG03: ['Mẫu giáo 3 – Từ vựng qua trò chơi', 'GE', 1200, 12],
  MG04: ['Mẫu giáo 4 – Chuẩn bị vào lớp 1', 'GE', 1200, 12],
  TH01: ['Tiếng Anh tiểu học lớp 1', 'GE', 1500, 16],
  TH02: ['Tiếng Anh tiểu học lớp 2', 'GE', 1500, 16],
  TH03: ['Tiếng Anh tiểu học lớp 3', 'GE', 1800, 16],
  TH04: ['Tiếng Anh tiểu học lớp 4', 'GE', 1800, 16],
  TH05: ['Tiếng Anh tiểu học lớp 5', 'GE', 1800, 16],
  CS06: ['Tiếng Anh THCS lớp 6', 'GE', 1800, 18],
  CS07: ['Tiếng Anh THCS lớp 7', 'GE', 1800, 18],
  CS08: ['Tiếng Anh THCS lớp 8', 'GE', 1800, 18],
  CS09: ['Tiếng Anh THCS lớp 9', 'GE', 2160, 18],
  GT01: ['Giao tiếp A1 – Người mới bắt đầu', 'GE', 1440, 16],
  GT02: ['Giao tiếp A2 – Tình huống hằng ngày', 'GE', 1800, 16],
  GT03: ['Giao tiếp B1 – Công việc', 'GE', 1800, 16],
  GT04: ['Giao tiếp – Phỏng vấn', 'GE', 1080, 14],
  GT05: ['Giao tiếp – Du lịch', 'GE', 1080, 14],
  IEL40: ['IELTS nền tảng 4.0', 'IELTS', 1800, 16],
  IEL55: ['IELTS mục tiêu 5.5', 'IELTS', 2160, 16],
  IEL60: ['IELTS mục tiêu 6.0', 'IELTS', 2160, 16],
  IEL65: ['IELTS mục tiêu 6.5', 'IELTS', 2520, 16],
  IEL70: ['IELTS mục tiêu 7.0', 'IELTS', 2520, 14],
  IEL75: ['IELTS mục tiêu 7.5', 'IELTS', 2880, 14],
  TC0: ['TOEIC nền tảng', 'TOEIC', 1440, 18],
  TC450: ['TOEIC mục tiêu 450', 'TOEIC', 1800, 18],
  TC550: ['TOEIC mục tiêu 550', 'TOEIC', 2160, 18],
  TC650: ['TOEIC mục tiêu 650', 'TOEIC', 2160, 18],
  TC750: ['TOEIC mục tiêu 750', 'TOEIC', 2520, 18],
  TC900: ['TOEIC mục tiêu 900', 'TOEIC', 2880, 14],
};
const query = sql => mysql(sql).split(/\r?\n/).filter(Boolean).map(line => line.split('\t'));
const branches = new Map(query('SELECT code,id FROM branches').map(([code,id]) => [code,+id]));
const rooms = query("SELECT branch_id,id,code,capacity FROM rooms WHERE status='AVAILABLE' ORDER BY id");
const teachers = query(`SELECT ab.branch_id,t.id,t.specialization
 FROM teachers t JOIN accounts a ON a.id=t.account_id JOIN account_branches ab ON ab.account_id=a.id
 WHERE a.status=b'1' AND a.role='TEACHER' AND ab.status=b'1' AND t.work_status='ACTIVE'
 AND (t.end_date IS NULL OR t.end_date >= '2027-06-30')
 ORDER BY (a.branch_id=ab.branch_id) DESC,t.id`);
const [[today]] = query('SELECT CURRENT_DATE()');
const date = value => new Date(value + 'T00:00:00Z');
const iso = value => value.toISOString().slice(0,10);
const addDays = (value,days) => new Date(value.valueOf()+days*86400000);
const now = date(today);
const start = addDays(now, -((now.getUTCDay()+6)%7));

const weekday = ['CN','T2','T3','T4','T5','T6','T7'];
const patterns = {
  preschool: [[[6,0],540,60],[[6,0],630,60],[[2,4],990,60],[[1,3],990,60],[[3,5],990,60],[[6,0],900,60]],
  primary: [[[2,4],1035,75],[[1,3],1035,75],[[6,0],630,75],[[6,0],870,75],[[6,0],960,75],
    [[3,5],1035,90],[[2,4],1035,90],[[6,0],630,90],[[6,0],870,90]],
  exam: [[[1,3],1080,90],[[2,4],1080,90],[[1,3],1185,90],[[2,4],1185,90],[[5,0],1080,90],[[6,0],840,90],[[6,0],945,90],[[3,5,0],1155,90]],
};
const reserved = new Map();
const free = (key, day, from, to, branch) => !(reserved.get(key+day)||[]).some(([a,b,otherBranch]) => {
  const buffer = branch===otherBranch ? 10 : 45;
  return from < b+buffer && a < to+buffer;
});
const reserve = (key, day, from, to, branch) => {
  const resource=key+day;
  reserved.set(resource,[...(reserved.get(resource)||[]),[from,to,branch]]);
};
const rows=[];
for(const [branchCode,codes] of plans){
  const branch=branches.get(branchCode);
  assert.ok(branch,branchCode);
  for(const code of codes){
    const course=catalog[code];
    assert.ok(course,code);
    const [name,program,minutes,courseLimit]=course;
    const category=code.startsWith('MG')?'preschool':/^TH\d+$/.test(code)?'primary':'exam';
    const desired=Math.min(courseLimit,category==='preschool'?12:category==='primary'?16:18);
    const subject=program==='GE'?'Tiếng Anh tổng quát':program;
    const staff=teachers.filter(([b,,specialization])=>+b===branch&&specialization.includes(subject));
    const availableRooms=rooms.filter(([b,,,capacity])=>+b===branch&&+capacity>=desired);
    let slot;
    for(const [days,from,length] of patterns[category]){
      if(minutes%length!==0)continue;
      const to=from+length;
      const teacher=staff.find(([,id])=>days.every(day=>free('t'+id,day,from,to,branch)));
      const room=availableRooms.find(([,id])=>days.every(day=>free('r'+id,day,from,to,branch)));
      if(teacher&&room){slot={days,from,to,length,teacher:teacher[1],room:room[1],roomCode:room[2]};break;}
    }
    assert.ok(slot,'No suitable timetable for '+branchCode+'/'+code);
    const {days,from,to,length,teacher,room,roomCode}=slot;
    for(const day of days){reserve('t'+teacher,day,from,to,branch);reserve('r'+room,day,from,to,branch);}
    const sessions=[];
    for(let d=addDays(start,7*(rows.length%4));sessions.length<minutes/length;d=addDays(d,1)){
      const day=iso(d);
      if(days.includes(d.getUTCDay())&&!['01-01','04-30','05-01'].includes(day.slice(5))
        && !(day>='2027-02-05'&&day<='2027-02-12'))sessions.push(day);
    }
    const hhmm=m=>String(Math.floor(m/60)).padStart(2,'0')+':'+String(m%60).padStart(2,'0');
    rows.push({code:branchCode+'-'+code+'-01',name,course:code,program,branch:branchCode,
      teacherId:+teacher,room:roomCode,capacity:desired,minutes,weekly:days.map(d=>weekday[d]).join('/')+' '+hhmm(from)+'–'+hhmm(to),
      firstDate:sessions[0],lastDate:sessions.at(-1),sessionCount:sessions.length,sessionDates:sessions,
      days,startTime:hhmm(from)+':00',endTime:hhmm(to)+':00'});
  }
}
assert.equal(rows.length,30);
assert.equal(new Set(rows.map(row=>row.course)).size,30);
const surnames = ['Nguyễn', 'Trần', 'Lê', 'Phạm', 'Hoàng', 'Võ', 'Đặng', 'Bùi', 'Đỗ', 'Hồ', 'Vũ', 'Ngô'];
const middleNames = ['Minh', 'Bảo', 'Thanh', 'Gia', 'Ngọc'];
const givenNames = ['An', 'Anh', 'Linh', 'Khang', 'Hà'];
const leads = [];
const students = [];
for (const [branch] of plans) {
  const classes = rows.filter(row => row.branch === branch);
  for (let index = 0; index < 75; index++) {
    const serial = leads.length + students.length;
    const fullName = [surnames[serial % 12], middleNames[Math.floor(serial / 60)],
      givenNames[Math.floor(serial / 12) % 5]].join(' ');
    if (index < 25) {
      const target = classes[index % classes.length];
      leads.push({fullName, branch, phone: '0389000' + String(serial).padStart(3, '0'),
        interestedCourse: target.course, preferredClass: target.code, status: 'NEW'});
    } else {
      const target = classes[(index - 25) % classes.length];
      let birthYear = 1990 + serial % 17;
      if (target.course.startsWith('MG')) birthYear = 2024 - Number(target.course.slice(2));
      if (target.course.startsWith('TH') || target.course.startsWith('CS')) {
        birthYear = 2020 - Number(target.course.slice(2)) + 1;
      }
      students.push({fullName, branch, phone: '0399000' + String(serial).padStart(3, '0'),
        dateOfBirth: birthYear + '-01-' + String(1 + serial % 28).padStart(2, '0'),
        ...(birthYear > 2009 && {
          guardianName: surnames[serial % 12] + ' Thanh Bình',
          guardianPhone: '0379000' + String(serial).padStart(3, '0'),
        }),
        classCode: target.code});
    }
  }
  assert.equal(leads.filter(lead => lead.branch === branch).length, 25);
  assert.equal(students.filter(student => student.branch === branch).length, 50);
}
assert.equal(new Set([...leads, ...students].map(person => person.phone)).size, 300);
for (const row of rows) {
  const size = students.filter(student => student.classCode === row.code).length;
  assert.ok(size > 0 && size <= row.capacity, 'Invalid planned class size: ' + row.code);
}
const plan={mode:'preview',today,courses:30,classes:rows.length,
  sessions:rows.reduce((sum,row)=>sum+row.sessionCount,0),rows,leads,students};
if(require.main===module)console.log(JSON.stringify(plan,null,2));
module.exports=plan;
