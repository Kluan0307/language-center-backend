package com.example.academic;
import static org.junit.jupiter.api.Assertions.*;
import com.example.academic.management.*;
import com.example.academic.lead.Lead;
import com.example.academic.security.*;
import com.example.academic.common.ApiException;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:management-inbox;MODE=MySQL;DB_CLOSE_DELAY=-1")
class ManagementInboxTest {
 @Autowired EntityManager em;@Autowired JdbcTemplate jdbc;@Autowired PlatformTransactionManager tm;@Autowired ManagementInboxService inbox;
 void actor(long id,Role role,long branch){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(id,1L,branch,role,"actor",List.of(branch)),null,List.of()));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void outboxRollbackReplayPerAccountReadAndScopeRevocation(){
  jdbc.execute("CREATE TABLE IF NOT EXISTS accounts(id bigint PRIMARY KEY,status boolean,role varchar(30),created_at timestamp)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS account_branches(account_id bigint,branch_id bigint,status boolean,assigned_at timestamp)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS teachers(id bigint,account_id bigint)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS documents(id bigint,branch_id bigint,status varchar(30),uploaded_by bigint)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS grading_releases(id bigint,class_id bigint,state varchar(30),submitted_by bigint)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS payment_orders(id varchar(80),branch_id bigint,state varchar(30),review_code varchar(60))");
  jdbc.execute("CREATE TABLE IF NOT EXISTS tuition(id bigint,branch_id bigint,status varchar(30),due_date date,amount decimal,paid_amount decimal)");
  jdbc.execute("CREATE TABLE IF NOT EXISTS internal_support_tickets(id bigint,branch_id bigint,owner_id bigint,status varchar(30))");
  jdbc.execute("CREATE TABLE IF NOT EXISTS internal_support_replies(id bigint,ticket_id bigint,actor_id bigint)");
  jdbc.update("INSERT INTO accounts VALUES(901,true,'ADMIN','2020-01-01'),(902,true,'STAFF','2020-01-01'),(903,true,'ADMIN','2020-01-01'),(904,true,'TEACHER','2020-01-01')");
  jdbc.update("INSERT INTO account_branches VALUES(901,3,true,'2020-01-01'),(902,3,true,'2020-01-01'),(903,4,true,'2020-01-01'),(904,3,true,'2020-01-01')");
  jdbc.update("INSERT INTO branches(id,code,name,phone,status,created_at) VALUES(3,'TB03','TB 3','0900000003','ACTIVE',CURRENT_TIMESTAMP),(4,'TB04','TB 4','0900000004','ACTIVE',CURRENT_TIMESTAMP)");
  var tx=new TransactionTemplate(tm);
  tx.executeWithoutResult(s->{ManagementEvents.add(em,"rollback","LEAD_NEW",1L,3L,"Test rollback");em.flush();s.setRollbackOnly();});
  assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM management_event_outbox",Long.class));
  String event=tx.execute(s->{var lead=new Lead();lead.setBranchId(3L);lead.setFullName("Inbox test");lead.setPhone("0900000001");lead.setAssignedTo(901L);lead.setAssignedToName("Admin");em.persist(lead);em.flush();ManagementEvents.add(em,"lead:1","LEAD_NEW",lead.getId(),3L,"Khách hàng mới");ManagementEvents.add(em,"lead:1","LEAD_NEW",lead.getId(),3L,"Khách hàng mới");em.flush();return jdbc.queryForObject("SELECT id FROM management_event_outbox",String.class);});
  // Seed branches used by real delivery eligibility (academic bootstrap owns the rows).
  jdbc.update("UPDATE branches SET status='ACTIVE' WHERE id IN (3,4)");
  inbox.deliver(event);inbox.deliver(event);
  assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM management_notifications",Long.class));
  actor(901,Role.ADMIN,3);var first=inbox.list(null,false,false,0,20);assertEquals(1,first.unread());assertEquals(1,first.totalElements());assertTrue(first.content().getFirst().actionable());String id=first.content().getFirst().id();inbox.read(id,null,false);assertEquals(0,inbox.list(null,false,false,0,20).unread());
  actor(902,Role.STAFF,3);assertEquals(1,inbox.list(null,false,false,0,20).unread());assertThrows(ApiException.class,()->inbox.read(id,null,false));inbox.readAll(null,false,LocalDateTime.of(2020,1,1,0,0));assertEquals(1,inbox.list(null,false,false,0,20).unread());var own=inbox.list(null,false,false,0,20);inbox.readAll(null,false,own.observedAt());assertEquals(0,inbox.list(null,false,false,0,20).unread());
  jdbc.update("UPDATE leads SET status='CONTACTED'");assertFalse(inbox.list(null,false,false,0,20).content().getFirst().actionable());
  actor(901,Role.ADMIN,4);assertEquals(0,inbox.list(null,false,false,0,20).totalElements());assertThrows(ApiException.class,()->inbox.read(id,null,false));
  actor(904,Role.TEACHER,3);assertEquals(0,inbox.list(null,false,false,0,20).totalElements());
  actor(903,Role.ADMIN,4);assertEquals(0,inbox.list(null,false,false,0,20).unread());
 }
}
