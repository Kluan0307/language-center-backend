package com.example.academic.management;

import com.example.academic.common.*;
import com.example.academic.security.*;
import jakarta.persistence.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service @RequiredArgsConstructor
public class ManagementInboxService {
 private final EntityManager em;
 private final NamedParameterJdbcTemplate jdbc;
 private final BranchScope scope;
 public record Message(String id,String kind,String resourceId,Long branchId,String title,LocalDateTime createdAt,LocalDateTime readAt,boolean actionable){}
 public record Inbox(List<Message> content,long totalElements,long unread,int page,int size,LocalDateTime observedAt){}
 /** Row lock + unique deterministic recipient IDs make retries/parallel workers safe. */
 @Transactional(propagation=Propagation.REQUIRES_NEW) public void deliver(String id){
  var event=em.find(ManagementEvent.class,id,LockModeType.PESSIMISTIC_WRITE);if(event==null||!event.getStatus().equals("PENDING"))return;
  if(!ManagementNotificationRules.KINDS.contains(event.getKind()))throw new IllegalStateException("Unsupported management event kind");
  var p=new MapSqlParameterSource().addValue("branch",event.getBranchId()).addValue("resource",event.getResourceId()).addValue("at",event.getOccurredAt());
  String ownGlobal=event.getKind().equals("INTERNAL_REPLY")?" OR (n.branch_id IS NULL AND EXISTS(SELECT 1 FROM internal_support_tickets i WHERE i.id=n.resource_id AND i.owner_id=a.id))":"";
  String exclude=event.getKind().equals("GRADE_SUBMITTED")?" AND NOT EXISTS(SELECT 1 FROM grading_releases g WHERE g.class_id=n.resource_id AND g.id=(SELECT MAX(x.id) FROM grading_releases x WHERE x.class_id=g.class_id) AND g.submitted_by=a.id)":"";
  var recipients=jdbc.queryForList("SELECT a.id FROM accounts a CROSS JOIN (SELECT CAST(:resource AS CHAR(80)) resource_id,CAST(:branch AS DECIMAL(19,0)) branch_id) n WHERE a.status=1 AND (a.created_at IS NULL OR a.created_at<=:at) AND ("+ManagementNotificationRules.visible(event.getKind())+") AND (a.role='SUPER_ADMIN'"+ownGlobal+" OR EXISTS(SELECT 1 FROM account_branches b JOIN branches br ON br.id=b.branch_id WHERE b.account_id=a.id AND b.branch_id=n.branch_id AND b.status=1 AND br.status='ACTIVE' AND b.assigned_at<=:at))"+exclude,p,Long.class);
  for(Long account:recipients){String nid=UUID.nameUUIDFromBytes((id+":"+account).getBytes(StandardCharsets.UTF_8)).toString();if(em.find(ManagementNotification.class,nid)!=null)continue;var n=new ManagementNotification();n.setId(nid);n.setEventId(id);n.setAccountId(account);n.setBranchId(event.getBranchId());n.setKind(event.getKind());n.setResourceId(event.getResourceId());n.setTitle(event.getTitle());n.setCreatedAt(LocalDateTime.now(BusinessTime.ZONE));em.persist(n);}
  event.setStatus("DONE");event.setDeliveredAt(LocalDateTime.now(BusinessTime.ZONE));
 }
 private record Access(String where,MapSqlParameterSource parameters){}
 private Access access(Long branch,boolean all){
  var u=Users.current();if(u.role()==Role.STUDENT)throw ApiException.forbidden();var branches=scope.selection(branch,all);var p=new MapSqlParameterSource().addValue("account",u.accountId()).addValue("role",u.role().name()).addValue("today",LocalDate.now(BusinessTime.ZONE));
  String where="n.account_id=:account";
  // Recheck both current scope and current role. Recipient rows do not grant access.
  String ownGlobal="(n.branch_id IS NULL AND n.kind='INTERNAL_REPLY' AND EXISTS(SELECT 1 FROM internal_support_tickets i WHERE i.id=n.resource_id AND i.owner_id=:account))";
  if(branches!=null){if(branches.isEmpty())where+=" AND "+ownGlobal;else{where+=" AND (n.branch_id IN (:branches) OR "+ownGlobal+")";p.addValue("branches",branches);}}
  where+=" AND EXISTS(SELECT 1 FROM accounts a WHERE a.id=n.account_id AND a.status=1 AND a.role=:role AND "+ManagementNotificationRules.visibility()+")";
  return new Access(where,p);
 }
 @Transactional(readOnly=true) public Inbox list(Long branch,boolean all,boolean unreadOnly,int page,int size){return list(branch,all,unreadOnly,false,page,size);}
 @Transactional(readOnly=true) public Inbox list(Long branch,boolean all,boolean unreadOnly,boolean actionableOnly,int page,int size){
  if(page<0||size<1||size>100||(long)page*size>1000000)throw ApiException.bad("Phân trang không hợp lệ");var a=access(branch,all);
  long unread=jdbc.queryForObject("SELECT COUNT(*) FROM management_notifications n WHERE "+a.where()+" AND n.read_at IS NULL",a.parameters(),Long.class);
  String where=a.where()+(unreadOnly?" AND n.read_at IS NULL":"")+(actionableOnly?" AND "+ManagementNotificationRules.actionable():"");long total=jdbc.queryForObject("SELECT COUNT(*) FROM management_notifications n WHERE "+where,a.parameters(),Long.class);
  a.parameters().addValue("limit",size).addValue("offset",page*size);
  String pending="CASE WHEN "+ManagementNotificationRules.actionable()+" THEN TRUE ELSE FALSE END";
  var rows=jdbc.query("SELECT n.*,"+pending+" actionable FROM management_notifications n WHERE "+where+" ORDER BY n.created_at DESC,n.id DESC LIMIT :limit OFFSET :offset",a.parameters(),(r,i)->new Message(r.getString("id"),r.getString("kind"),r.getString("resource_id"),(Long)r.getObject("branch_id"),r.getString("title"),r.getTimestamp("created_at").toLocalDateTime(),r.getTimestamp("read_at")==null?null:r.getTimestamp("read_at").toLocalDateTime(),r.getBoolean("actionable")));
  return new Inbox(rows,total,unread,page,size,LocalDateTime.now(BusinessTime.ZONE));
 }
 @Transactional public void read(String id,Long branch,boolean all){
  var a=access(branch,all);a.parameters().addValue("id",id).addValue("now",LocalDateTime.now(BusinessTime.ZONE));
  Long visible=jdbc.queryForObject("SELECT COUNT(*) FROM management_notifications n WHERE "+a.where()+" AND n.id=:id",a.parameters(),Long.class);if(visible==0)throw ApiException.missing();
  jdbc.update("UPDATE management_notifications n SET read_at=COALESCE(read_at,:now) WHERE "+a.where()+" AND n.id=:id",a.parameters());
 }
 @Transactional public void readAll(Long branch,boolean all,LocalDateTime observedAt){
  if(observedAt==null||observedAt.isAfter(LocalDateTime.now(BusinessTime.ZONE)))throw ApiException.bad("Mốc đọc không hợp lệ");var a=access(branch,all);a.parameters().addValue("cutoff",observedAt).addValue("now",LocalDateTime.now(BusinessTime.ZONE));
  jdbc.update("UPDATE management_notifications n SET read_at=:now WHERE "+a.where()+" AND n.read_at IS NULL AND n.created_at<=:cutoff",a.parameters());
 }
}
