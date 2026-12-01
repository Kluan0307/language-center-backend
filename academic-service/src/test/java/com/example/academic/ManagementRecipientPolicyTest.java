package com.example.academic;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.academic.management.*;
import com.example.academic.security.*;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
class ManagementRecipientPolicyTest {
 JdbcTemplate db;EntityManager em;ManagementInboxService inbox;
 @BeforeEach void setup(){var fixture=new ManagementWorkTest();fixture.setup();db=fixture.db;em=mock(EntityManager.class);inbox=new ManagementInboxService(em,new NamedParameterJdbcTemplate(db.getDataSource()),new BranchScope());
  for(String sql:List.of("CREATE TABLE accounts(id bigint,status boolean,role varchar(30),created_at timestamp)","CREATE TABLE account_branches(account_id bigint,branch_id bigint,status boolean,assigned_at timestamp)","CREATE TABLE branches(id bigint,status varchar(20))","CREATE TABLE teachers(id bigint,account_id bigint)","CREATE TABLE management_notifications(id varchar(36),event_id varchar(36),account_id bigint,branch_id bigint,kind varchar(40),resource_id varchar(80),title varchar(160),created_at timestamp,read_at timestamp)"))db.execute(sql);
  db.update("INSERT INTO accounts VALUES(100,true,'ADMIN','2020-01-01'),(904,true,'TEACHER','2020-01-01'),(905,true,'TEACHER','2020-01-01'),(906,true,'STAFF','2020-01-01')");db.update("INSERT INTO teachers VALUES(11,904),(12,905)");db.update("INSERT INTO branches VALUES(3,'ACTIVE')");db.update("INSERT INTO account_branches VALUES(100,3,true,'2020-01-01'),(904,3,true,'2020-01-01'),(905,3,true,'2020-01-01'),(906,3,true,'2020-01-01')");db.update("INSERT INTO school_classes VALUES(1,3,11,'ONGOING'),(2,3,12,'ONGOING')");db.update("INSERT INTO class_sessions VALUES(101,1,12,'SCHEDULED',CURRENT_DATE)");db.update("INSERT INTO documents VALUES(1,3,1,'REJECTED',904)");db.update("INSERT INTO grading_releases VALUES(1,1,'REJECTED',904)");db.update("INSERT INTO internal_support_tickets VALUES(7,NULL,904,'RESOLVED')");
 }
 void actor(long id,Role role){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(id,id==904?11L:12L,3L,role,"actor",List.of(3L)),null,List.of()));}
 void notification(String id,long account,String kind,String resource,Long branch){db.update("INSERT INTO management_notifications VALUES(?,?,?,?,?,?,?,CURRENT_TIMESTAMP,NULL)",id,id,account,branch,kind,resource,"Thông báo thử");}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void currentResourceAssignmentsProtectTeacherInbox(){notification("a",904,"GRADE_RETURNED","1",3L);notification("b",905,"GRADE_RETURNED","1",3L);notification("c",904,"SESSION_CHANGED","101",3L);notification("d",905,"SESSION_CHANGED","101",3L);notification("e",904,"DOCUMENT_REVIEWED","1",3L);notification("f",905,"DOCUMENT_REVIEWED","1",3L);
  actor(904,Role.TEACHER);assertEquals(Set.of("a","e"),new HashSet<>(inbox.list(null,false,false,0,20).content().stream().map(ManagementInboxService.Message::id).toList()));
  actor(905,Role.TEACHER);assertEquals(List.of("d"),inbox.list(null,false,false,0,20).content().stream().map(ManagementInboxService.Message::id).toList());
  db.update("UPDATE school_classes SET teacher_id=12 WHERE id=1");actor(904,Role.TEACHER);assertEquals(List.of("e"),inbox.list(null,false,false,0,20).content().stream().map(ManagementInboxService.Message::id).toList());
 }
 @Test void globalInternalReplyIsPrivateToOwner(){notification("a",904,"INTERNAL_REPLY","7",null);notification("b",905,"INTERNAL_REPLY","7",null);actor(904,Role.TEACHER);assertEquals(1,inbox.list(null,false,false,0,20).totalElements());actor(905,Role.TEACHER);assertEquals(0,inbox.list(null,false,false,0,20).totalElements());}
 @Test void handledResourcesRemainVisibleButNotActionable(){notification("a",904,"DOCUMENT_REVIEWED","1",3L);actor(904,Role.TEACHER);assertEquals(1,inbox.list(null,false,false,true,0,20).totalElements());db.update("UPDATE documents SET status='APPROVED'");assertEquals(1,inbox.list(null,false,false,0,20).totalElements());assertEquals(0,inbox.list(null,false,false,true,0,20).totalElements());}
 @Test void paymentUuidComparisonUsesExactIdentity(){String id="12ab9012-1234-4567-8912-123456789012";db.update("INSERT INTO payment_orders VALUES(?,3,'REVIEW_REQUIRED',NULL)",id);notification("pay",906,"PAYMENT_REVIEW",id,3L);actor(906,Role.STAFF);assertEquals(1,inbox.list(null,false,false,true,0,20).totalElements());actor(904,Role.TEACHER);assertEquals(0,inbox.list(null,false,false,0,20).totalElements());}
 @Test void deliveryFindsActualTeacherAndNoUnrelatedTeacher(){var event=new ManagementEvent();event.setId("event");event.setKind("SESSION_CHANGED");event.setResourceId("101");event.setBranchId(3L);event.setTitle("Lịch dạy đổi");event.setOccurredAt(LocalDateTime.now());when(em.find(ManagementEvent.class,"event",LockModeType.PESSIMISTIC_WRITE)).thenReturn(event);var recipients=new ArrayList<Long>();doAnswer(call->{if(call.getArgument(0) instanceof ManagementNotification n)recipients.add(n.getAccountId());return null;}).when(em).persist(any());inbox.deliver("event");assertEquals(Set.of(100L,905L),new HashSet<>(recipients));assertEquals("DONE",event.getStatus());}
}
