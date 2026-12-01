package com.example.academic.performance;

import com.example.academic.stats.*;import com.example.academic.security.*;import com.example.academic.common.BusinessTime;
import java.time.*;import java.util.*;import java.nio.file.*;
import org.junit.jupiter.api.*;import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.jdbc.core.*;import org.springframework.jdbc.core.namedparam.*;import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

/** Synthetic report-population fixture, not student grades produced by the grading workflow. */
@EnabledIfEnvironmentVariable(named="RDS_TRAINING_URL",matches="jdbc:mysql:.*")
class LargeTrainingMySqlTest {
 @Test void largeRosterAndLatestResultRevisionsReconcile()throws Exception{
  var ds=new SingleConnectionDataSource(System.getenv("RDS_TRAINING_URL"),"root",System.getenv("RDS_MYSQL_PASSWORD"),true);
  try{var db=new JdbcTemplate(ds);assertEquals("lc_rds456_training",db.queryForObject("SELECT DATABASE()",String.class));
   for(String ddl:List.of(
    "CREATE TABLE branches(id bigint PRIMARY KEY,code varchar(20),name varchar(80),status varchar(20))",
    "CREATE TABLE courses(id bigint PRIMARY KEY,name varchar(80))",
    "CREATE TABLE students(id bigint PRIMARY KEY,branch_id bigint,registered_at date,INDEX idx_student_registered(registered_at,branch_id))",
    "CREATE TABLE school_classes(id bigint PRIMARY KEY,code varchar(20),name varchar(80),teacher_name varchar(80),branch_id bigint,course_id bigint,start_date date,end_date date)",
    "CREATE TABLE enrollments(id bigint PRIMARY KEY,student_id bigint,class_id bigint,billing_enrollment_id bigint,enrolled_at timestamp,INDEX idx_enrollment_class(class_id),INDEX idx_enrolled(enrolled_at,class_id,student_id))",
    "CREATE TABLE enrollment_periods(id bigint PRIMARY KEY,enrollment_id bigint,active_from date,active_until date,INDEX idx_period(enrollment_id,active_from,active_until))",
    "CREATE TABLE class_sessions(id bigint PRIMARY KEY,class_id bigint,session_date date,status varchar(20),INDEX idx_session(status,session_date,class_id))",
    "CREATE TABLE attendances(id bigint PRIMARY KEY,enrollment_id bigint,class_session_id bigint,session_date date,status varchar(20),INDEX idx_attendance(class_session_id,enrollment_id,status))",
    "CREATE TABLE final_results(id bigint PRIMARY KEY,class_id bigint,branch_id bigint,enrollment_id bigint,revision bigint,state varchar(20),outcome varchar(20),confirmed_at timestamp,UNIQUE KEY uk_revision(enrollment_id,revision),INDEX idx_confirmed(state,confirmed_at,class_id,branch_id))",
    "CREATE TABLE leads(id bigint PRIMARY KEY,full_name varchar(80),branch_id bigint,created_at timestamp,status varchar(20),source varchar(80),assigned_to bigint,assigned_to_name varchar(80),interested_course_id bigint,converted_student_id bigint,INDEX idx_created(branch_id,created_at,status))",
    "CREATE TABLE lead_activities(id bigint PRIMARY KEY,lead_id bigint,occurred_at timestamp,new_status varchar(20),old_status varchar(20),INDEX idx_conversion(lead_id,new_status,occurred_at,old_status))"))db.execute(ddl);
   db.update("INSERT INTO branches VALUES(1,'TEST1','Synthetic branch 1','ACTIVE'),(2,'TEST2','Synthetic branch 2','ACTIVE')");db.update("INSERT INTO courses VALUES(20,'Synthetic course 1'),(30,'Synthetic course 2')");
   int year=LocalDate.now(BusinessTime.ZONE).getYear()-1;var from=LocalDate.of(year,1,1);var to=LocalDate.of(year,11,30);
   var classes=new ArrayList<Object[]>();var sessions=new ArrayList<Object[]>();for(long id=1;id<=100;id++){long branch=id%2==1?1:2;classes.add(new Object[]{id,"TEST"+id,"Synthetic class "+id,branch,branch==1?20:30,from,to});for(int n=1;n<=14;n++){var date=n<=11?LocalDate.of(year,n,1):n==12?to:LocalDate.of(year,11,n==13?15:16);sessions.add(new Object[]{id*100+n,id,date,n<=12?"COMPLETED":n==13?"CANCELLED":"SCHEDULED"});}}
   db.batchUpdate("INSERT INTO school_classes VALUES(?,?,?,'Synthetic teacher',?,?,?,?)",classes);db.batchUpdate("INSERT INTO class_sessions VALUES(?,?,?,?)",sessions);
   var students=new ArrayList<Object[]>();var enrollments=new ArrayList<Object[]>();var periods=new ArrayList<Object[]>();var results=new ArrayList<Object[]>();var attendance=new ArrayList<Object[]>();long attendanceId=0;
   for(long id=1;id<=10000;id++){long classId=(id-1)%100+1,branch=classId%2==1?1:2;students.add(new Object[]{id,branch,from});enrollments.add(new Object[]{id,id,classId,id,from.atStartOfDay()});var until=id%10==0?to:to.plusDays(1);periods.add(new Object[]{id,id,from,until});
    for(int n=1;n<=12;n++){var date=n<=11?LocalDate.of(year,n,1):to;if(id%10!=1&&date.isBefore(until))attendance.add(new Object[]{++attendanceId,id,classId*100+n,date,id%10==2?"LATE":id%10==3?"ABSENT":"PRESENT"});}
    attendance.add(new Object[]{++attendanceId,id,null,from.plusDays(14),"PRESENT"});results.add(new Object[]{id,classId,branch,id,1,"CONFIRMED",id%5==0?"FAIL":"PASS",to.atTime(18,0)});
    if(id%10==0)results.add(new Object[]{id+10000,classId,branch,id,2,"REOPENED","FAIL",null});
   }
   db.batchUpdate("INSERT INTO students VALUES(?,?,?)",students);db.batchUpdate("INSERT INTO enrollments VALUES(?,?,?,?,?)",enrollments);db.batchUpdate("INSERT INTO enrollment_periods VALUES(?,?,?,?)",periods);db.batchUpdate("INSERT INTO attendances VALUES(?,?,?,?,?)",attendance);db.batchUpdate("INSERT INTO final_results VALUES(?,?,?,?,?,?,?,?)",results);
   var leads=new ArrayList<Object[]>();var activities=new ArrayList<Object[]>();for(long id=1;id<=2000;id++){long branch=id%2==1?1:2;leads.add(new Object[]{id,branch,from.plusDays(1).atStartOfDay(),id%3==0?"CONVERTED":"NEW",branch==1?20:30,id%3==0?id:null});if(id%3==0){activities.add(new Object[]{id,id,from.plusMonths(1).atStartOfDay(),"CONVERTED","NEW"});activities.add(new Object[]{id+2000,id,from.plusMonths(2).atStartOfDay(),"CONVERTED","CONVERTED"});}}
   db.batchUpdate("INSERT INTO leads VALUES(?,'Synthetic lead',?,?,?,'WEB',1,'Synthetic staff',?,?)",leads);db.batchUpdate("INSERT INTO lead_activities VALUES(?,?,?,?,?)",activities);
   var service=new PeriodReportService(new NamedParameterJdbcTemplate(db),new BranchScope());actor(Role.SUPER_ADMIN,List.of());var window=ReportPeriod.resolve(ReportPeriod.Kind.CUSTOM,null,from,to,ReportPeriod.Compare.NONE,null,null,LocalDate.now(BusinessTime.ZONE));var filter=new PeriodReportService.Filter(null,false,null);
   long start=System.nanoTime();var training=service.trainingReport(filter,window,PeriodReportService.Grouping.MONTH);double trainingMs=(System.nanoTime()-start)/1e6;
   assertEquals(100,training.current().get("classes"));assertEquals(1200,training.current().get("completed"));assertEquals(100,training.current().get("scheduled"));assertEquals(100,training.current().get("cancelled"));assertEquals(119000,training.current().get("expected"));assertEquals(107000,training.current().get("recorded"));assertEquals(12000,training.current().get("unrecorded"));assertEquals(10000,training.current().get("legacy"));assertEquals(8000,training.current().get("passed"));assertEquals(1000,training.current().get("failed"));
   var admissions=service.admissionReport(filter,window,PeriodReportService.Grouping.MONTH,PeriodReportService.Dimension.BRANCH);assertEquals(2000,admissions.current().get("leads"));assertEquals(666,admissions.current().get("conversions"));assertEquals(10000,admissions.current().get("enrollments"));
   var branches=service.branchReport(filter,window);assertEquals(2,branches.branches().size());assertEquals(119000,branches.branches().stream().mapToLong(r->r.current().get("expected")).sum());
   actor(Role.ADMIN,List.of(1L));var own=service.trainingReport(new PeriodReportService.Filter(1L,false,null),window,PeriodReportService.Grouping.MONTH);assertEquals(50,own.current().get("classes"));assertEquals(60000,own.current().get("expected"));assertThrows(RuntimeException.class,()->service.trainingReport(new PeriodReportService.Filter(2L,false,null),window,PeriodReportService.Grouping.MONTH));
   var evidence=new LinkedHashMap<String,Object>();evidence.put("checkedAt",Instant.now().toString());evidence.put("syntheticSqlOnly",true);evidence.put("students",10000);evidence.put("classes",100);evidence.put("sessions",1400);evidence.put("attendanceRows",attendance.size());evidence.put("finalResultRows",results.size());evidence.put("latestConfirmedPass",8000);evidence.put("latestConfirmedFail",1000);evidence.put("expectedRoster",119000);evidence.put("recordedRoster",107000);evidence.put("unrecordedRoster",12000);evidence.put("trainingSequentialMs",trainingMs);evidence.put("scopeIsolation",true);evidence.put("note","Report SQL population test; not grading-policy or API-throughput acceptance");var output=Path.of(System.getenv("RDS_SQL_OUTPUT"));Files.createDirectories(output);Files.writeString(output.resolve("large-training.json"),JsonMapper.builder().build().writeValueAsString(evidence));
  }finally{ds.destroy();SecurityContextHolder.clearContext();}
 }
 void actor(Role role,List<Long> ids){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(1L,1L,ids.isEmpty()?null:ids.getFirst(),role,"test",ids),null,List.of()));}
}
