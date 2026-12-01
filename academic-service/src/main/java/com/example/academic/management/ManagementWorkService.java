package com.example.academic.management;

import com.example.academic.common.*;
import com.example.academic.security.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Shared-schema read model. Counts and item pages are built from the same query. */
@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class ManagementWorkService {
 static final String LEAD_PENDING="(l.status='NEW' OR (l.status IN ('CONTACTED','CONSULTING') AND (SELECT a.action FROM lead_activities a WHERE a.lead_id=l.id ORDER BY a.id DESC LIMIT 1)='WEBSITE_INQUIRY'))";
 private final NamedParameterJdbcTemplate jdbc;
 private final BranchScope scope;
 public record Task(String type,String resourceId,Long branchId,Long classId,String label,String state){}
 public record Queue(String key,long count){}
 public record Summary(List<Queue> queues,LocalDate businessDate,OffsetDateTime observedAt){}
 public record Items(String key,List<Task> content,long totalElements,int page,int size){}
 record Query(String sql,MapSqlParameterSource params){}
 private boolean manager(){return Set.of(Role.SUPER_ADMIN,Role.ADMIN).contains(Users.current().role());}
 private boolean operations(){return manager()||Users.current().role()==Role.STAFF;}
 private static String row(String type,String id,String branch,String school,String label,String state){return "SELECT '"+type+"' type,CAST("+id+" AS CHAR) resource_id,"+branch+" branch_id,"+school+" class_id,'"+label+"' label,"+state+" state ";}
 private String source(String key){
  var user=Users.current();boolean teacher=user.role()==Role.TEACHER;
  return switch(key){
   case "leads" -> operations()?row("LEAD","l.id","l.branch_id","NULL","Yêu cầu tư vấn cần tiếp nhận","l.status")+"FROM leads l WHERE "+LEAD_PENDING:null;
   case "support" -> operations()?row("SUPPORT","r.id","r.branch_id","NULL","Yêu cầu chờ phản hồi","r.status")+"FROM student_support_requests r WHERE r.status IN ('OPEN','IN_PROGRESS') AND (SELECT m.sender FROM student_support_messages m WHERE m.request_id=r.id AND m.internal_note=0 ORDER BY m.id DESC LIMIT 1)='STUDENT'":null;
   case "enrollment" -> operations()? (manager()?row("PLACEMENT","p.id","p.branch_id","p.class_id","Ngoại lệ chờ duyệt","p.status")+"FROM placement_exceptions p WHERE p.status='REQUESTED' UNION ALL ":"")+row("BILLING","e.id","c.branch_id","c.id","Đăng ký chưa đồng bộ học phí","e.tuition_delivery")+"FROM enrollments e JOIN school_classes c ON c.id=e.class_id WHERE e.tuition_delivery IN ('PENDING','FAILED') AND (e.billing_enrollment_id IS NULL OR e.billing_enrollment_id=e.id)":null;
   case "online" -> operations()?row("ORDER","o.id","o.branch_id","NULL","Giao dịch cần kiểm tra","o.state")+"FROM payment_orders o WHERE (o.state='REVIEW_REQUIRED' OR o.review_code IS NOT NULL)":null;
   case "tuition" -> operations()?row("TUITION","t.id","t.branch_id","t.class_id","Khoản học phí quá hạn","t.status")+"FROM tuition t WHERE t.status<>'CANCELLED' AND t.due_date<:today AND t.amount>t.paid_amount":null;
   case "documents" -> manager()||teacher?row("DOCUMENT","d.id","d.branch_id","d.class_id","Tài liệu cần xử lý","d.status")+"FROM documents d WHERE "+(manager()?"(d.status='PENDING' OR d.status='REJECTED' AND d.uploaded_by=:account)":"d.status='REJECTED' AND d.uploaded_by=:account"):null;
   case "grades" -> manager()||teacher?row("GRADE","g.class_id","c.branch_id","c.id",teacher?"Bảng điểm bị trả lại":"Bảng điểm chờ duyệt","g.state")+"FROM grading_releases g JOIN school_classes c ON c.id=g.class_id WHERE g.id=(SELECT MAX(x.id) FROM grading_releases x WHERE x.class_id=g.class_id) AND "+(teacher?"g.state='REJECTED' AND c.teacher_id=:profile":"g.state='SUBMITTED' AND g.submitted_by<>:account")+" AND c.status<>'FINISHED'":null;
   case "attendance" -> manager()||teacher?row("SESSION","s.id","c.branch_id","c.id","Buổi chưa điểm danh","s.status")+"FROM class_sessions s JOIN school_classes c ON c.id=s.class_id WHERE s.status='SCHEDULED' AND s.session_date<=:today AND c.status<>'FINISHED' AND EXISTS(SELECT 1 FROM enrollments e JOIN enrollment_periods p ON p.enrollment_id=e.id WHERE e.class_id=c.id AND p.active_from<=s.session_date AND (p.active_until IS NULL OR p.active_until>s.session_date))"+(teacher?" AND s.teacher_id=:profile":""):null;
   case "internal-support" -> manager()?row("INTERNAL","t.id","t.branch_id","NULL","Hỗ trợ nội bộ chờ xử lý","t.status")+"FROM internal_support_tickets t WHERE t.status IN ('OPEN','IN_PROGRESS') AND (NOT EXISTS(SELECT 1 FROM internal_support_replies r WHERE r.ticket_id=t.id) OR (SELECT r.actor_id FROM internal_support_replies r WHERE r.ticket_id=t.id ORDER BY r.id DESC LIMIT 1)=t.owner_id)":null;
   default -> null;
  };
 }
 Query query(String key,Long branchId,boolean allAssigned){
  if(Users.current().role()==Role.STUDENT)throw ApiException.forbidden();
  var branches=scope.selection(branchId,allAssigned);String source=source(key);if(source==null)throw ApiException.forbidden();
  var p=new MapSqlParameterSource().addValue("today",LocalDate.now(BusinessTime.ZONE)).addValue("profile",Users.current().profileId()).addValue("account",Users.current().accountId());
  String where=branches==null?"":" WHERE q.branch_id IN (:branches)";
  if(branches!=null){if(branches.isEmpty())where=" WHERE 1=0";else p.addValue("branches",branches);}
  return new Query(" FROM ("+source+") q"+where,p);
 }
 public Summary summary(Long branch,boolean all){
  scope.selection(branch,all);
  var result=new ArrayList<Queue>();for(String key:List.of("leads","support","enrollment","online","tuition","documents","grades","attendance","internal-support")){if(source(key)==null)continue;var q=query(key,branch,all);result.add(new Queue(key,jdbc.queryForObject("SELECT COUNT(*)"+q.sql(),q.params(),Long.class)));}
  return new Summary(result,LocalDate.now(BusinessTime.ZONE),OffsetDateTime.now(BusinessTime.ZONE));
 }
 public Items items(String key,Long branch,boolean all,int page,int size){
  if(page<0||size<1||size>100||(long)page*size>1000000)throw ApiException.bad("Phân trang không hợp lệ");
  var q=query(key,branch,all);long total=jdbc.queryForObject("SELECT COUNT(*)"+q.sql(),q.params(),Long.class);q.params().addValue("limit",size).addValue("offset",page*size);
  var rows=jdbc.query("SELECT q.*"+q.sql()+" ORDER BY q.branch_id,q.type,q.resource_id LIMIT :limit OFFSET :offset",q.params(),(r,n)->new Task(r.getString("type"),r.getString("resource_id"),(Long)r.getObject("branch_id"),(Long)r.getObject("class_id"),r.getString("label"),r.getString("state")));
  return new Items(key,rows,total,page,size);
 }
}
