package com.example.academic;
import static org.junit.jupiter.api.Assertions.*;
import com.example.academic.management.*;
import com.example.academic.security.*;
import com.example.academic.common.ApiException;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
class ManagementWorkTest {
 JdbcTemplate db;ManagementWorkService service;
 @BeforeEach void setup(){
  var ds=new DriverManagerDataSource("jdbc:h2:mem:tb"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1","sa","");db=new JdbcTemplate(ds);service=new ManagementWorkService(new NamedParameterJdbcTemplate(ds),new BranchScope());
  for(String sql:List.of(
   "CREATE TABLE leads(id bigint,branch_id bigint,status varchar(30))",
   "CREATE TABLE lead_activities(id bigint,lead_id bigint,action varchar(30))",
   "CREATE TABLE student_support_requests(id bigint,branch_id bigint,status varchar(30))",
   "CREATE TABLE student_support_messages(id bigint,request_id bigint,sender varchar(20),internal_note boolean)",
   "CREATE TABLE placement_exceptions(id bigint,branch_id bigint,class_id bigint,status varchar(30),requested_by bigint)",
   "CREATE TABLE enrollments(id bigint,class_id bigint,tuition_delivery varchar(30),billing_enrollment_id bigint)",
   "CREATE TABLE school_classes(id bigint,branch_id bigint,teacher_id bigint,status varchar(30))",
   "CREATE TABLE payment_orders(id varchar(36),branch_id bigint,state varchar(30),review_code varchar(60))",
   "CREATE TABLE tuition(id bigint,branch_id bigint,class_id bigint,status varchar(30),due_date date,amount decimal(15,2),paid_amount decimal(15,2))",
   "CREATE TABLE documents(id bigint,branch_id bigint,class_id bigint,status varchar(30),uploaded_by bigint)",
   "CREATE TABLE grading_releases(id bigint,class_id bigint,state varchar(30),submitted_by bigint)",
   "CREATE TABLE class_sessions(id bigint,class_id bigint,teacher_id bigint,status varchar(30),session_date date)",
   "CREATE TABLE enrollment_periods(enrollment_id bigint,active_from date,active_until date)",
   "CREATE TABLE internal_support_tickets(id bigint,branch_id bigint,owner_id bigint,status varchar(30))",
   "CREATE TABLE internal_support_replies(id bigint,ticket_id bigint,actor_id bigint)"))db.execute(sql);
  actor(Role.ADMIN,1L,List.of(1L,2L),11L);
 }
 void actor(Role role,Long branch,List<Long> branches,Long profile){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(100L,profile,branch,role,"tester",branches),null,List.of()));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void countsAndPagesUseExactlySameBranchPredicate(){db.update("INSERT INTO leads VALUES(1,1,'NEW'),(2,2,'NEW'),(3,3,'NEW'),(4,1,'CONTACTED')");var summary=service.summary(null,true);assertEquals(2,summary.queues().stream().filter(q->q.key().equals("leads")).findFirst().orElseThrow().count());var page=service.items("leads",null,true,1,1);assertEquals(2,page.totalElements());assertEquals(1,page.content().size());assertEquals(1,service.items("leads",null,false,0,20).totalElements());assertThrows(ApiException.class,()->service.items("leads",3L,false,0,20));}
 @Test void staffAndTeacherCannotEscalateQueues(){actor(Role.STAFF,1L,List.of(1L),11L);assertThrows(ApiException.class,()->service.summary(null,true));assertThrows(ApiException.class,()->service.items("grades",null,false,0,20));actor(Role.TEACHER,1L,List.of(1L),11L);assertThrows(ApiException.class,()->service.items("leads",null,false,0,20));actor(Role.STUDENT,1L,List.of(1L),11L);assertThrows(ApiException.class,()->service.summary(null,false));}
 @Test void existingLeadWithNewWebsiteInquiryReturnsToQueueOnce(){db.update("INSERT INTO leads VALUES(1,1,'CONSULTING')");db.update("INSERT INTO lead_activities VALUES(1,1,'WEBSITE_INQUIRY'),(2,1,'WEBSITE_INQUIRY')");assertEquals(1,service.items("leads",null,false,0,20).totalElements());db.update("INSERT INTO lead_activities VALUES(3,1,'CONTACT_LOG')");assertEquals(0,service.items("leads",null,false,0,20).totalElements());}
 @Test void supportWaitsForPublicStudentMessageNotInternalNotes(){db.update("INSERT INTO student_support_requests VALUES(1,1,'OPEN'),(2,1,'IN_PROGRESS')");db.update("INSERT INTO student_support_messages VALUES(1,1,'STUDENT',false),(2,2,'STUDENT',false),(3,2,'STAFF',false),(4,1,'STAFF',true)");assertEquals(1,service.items("support",null,false,0,20).totalElements());db.update("INSERT INTO student_support_messages VALUES(5,2,'STUDENT',false)");assertEquals(2,service.items("support",null,false,0,20).totalElements());}
 @Test void gradesCountLatestStateAndExcludeOwnSubmission(){db.update("INSERT INTO school_classes VALUES(1,1,11,'ONGOING'),(2,1,12,'ONGOING')");db.update("INSERT INTO grading_releases VALUES(1,1,'SUBMITTED',8),(2,1,'APPROVED',100),(3,2,'SUBMITTED',100)");assertEquals(0,service.items("grades",null,false,0,20).totalElements());db.update("INSERT INTO grading_releases VALUES(4,1,'REJECTED',100)");actor(Role.TEACHER,1L,List.of(1L),11L);assertEquals(1,service.items("grades",null,false,0,20).totalElements());actor(Role.TEACHER,1L,List.of(1L),12L);assertEquals(0,service.items("grades",null,false,0,20).totalElements());}
 @Test void attendanceUsesActualTeacherEffectiveRosterAndDate(){var today=java.time.LocalDate.now(com.example.academic.common.BusinessTime.ZONE);db.update("INSERT INTO school_classes VALUES(1,1,11,'ONGOING')");db.update("INSERT INTO enrollments VALUES(1,1,'CREATED',1)");db.update("INSERT INTO enrollment_periods VALUES(1,?,NULL)",today);db.update("INSERT INTO class_sessions VALUES(1,1,12,'SCHEDULED',?),(2,1,11,'CANCELLED',?),(3,1,11,'SCHEDULED',?)",today,today,today.plusDays(1));actor(Role.TEACHER,1L,List.of(1L),11L);assertEquals(0,service.items("attendance",null,false,0,20).totalElements());actor(Role.TEACHER,1L,List.of(1L),12L);assertEquals(1,service.items("attendance",null,false,0,20).totalElements());}
 @Test void overdueAndReconciliationStopCountingResolvedItems(){db.update("INSERT INTO tuition VALUES(1,1,1,'PAID',DATEADD('DAY',-1,CURRENT_DATE),100,100),(2,1,1,'UNPAID',DATEADD('DAY',-1,CURRENT_DATE),100,0),(3,1,1,'CANCELLED',DATEADD('DAY',-1,CURRENT_DATE),100,0)");db.update("INSERT INTO payment_orders VALUES('a',1,'REVIEW_REQUIRED',NULL),('b',1,'SUCCEEDED','TRANSACTION_CONFLICT')");assertEquals(1,service.items("tuition",null,false,0,20).totalElements());assertEquals(2,service.items("online",null,false,0,20).totalElements());db.update("UPDATE payment_orders SET review_code=NULL WHERE id='b'");assertEquals(1,service.items("online",null,false,0,20).totalElements());assertThrows(ApiException.class,()->service.items("leads",null,false,-1,20));}
}
