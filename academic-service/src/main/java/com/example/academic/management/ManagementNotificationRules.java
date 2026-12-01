package com.example.academic.management;

import java.util.*;
/** Same resource/role rules are used for delivery and every subsequent inbox read. */
public final class ManagementNotificationRules {
 private ManagementNotificationRules(){}
 private static final String OPS="a.role IN ('SUPER_ADMIN','ADMIN','STAFF')",MGR="a.role IN ('SUPER_ADMIN','ADMIN')";
 private static String resource(String table,String alias,String extra){String id=table.equals("payment_orders")?"CAST("+alias+".id AS BINARY(80))=CAST(n.resource_id AS BINARY(80))":alias+".id=n.resource_id";return "EXISTS(SELECT 1 FROM "+table+" "+alias+" WHERE "+id+" AND ("+alias+".branch_id=n.branch_id OR ("+alias+".branch_id IS NULL AND n.branch_id IS NULL))"+(extra.isEmpty()?"":" AND "+extra)+")";}
 private static String school(String extra){return resource("school_classes","c",extra);}
 private static String teacher(String ref){return "EXISTS(SELECT 1 FROM teachers t WHERE t.id="+ref+" AND t.account_id=a.id)";}
 private static String session(String extra){return "EXISTS(SELECT 1 FROM class_sessions s JOIN school_classes c ON c.id=s.class_id WHERE s.id=n.resource_id AND c.branch_id=n.branch_id"+(extra.isEmpty()?"":" AND "+extra)+")";}
 public static final Set<String> KINDS=Set.of("LEAD_NEW","SUPPORT_WAITING","PLACEMENT_REQUESTED","PLACEMENT_DECIDED","BILLING_FAILED","PAYMENT_REVIEW","TUITION_OVERDUE","DOCUMENT_PENDING","DOCUMENT_REVIEWED","GRADE_SUBMITTED","GRADE_RETURNED","SESSION_CHANGED","ATTENDANCE_DUE","INTERNAL_WAITING","INTERNAL_REPLY");
 public static String visible(String kind){return switch(kind){
  case "LEAD_NEW" -> OPS+" AND "+resource("leads","l","");
  case "SUPPORT_WAITING" -> OPS+" AND "+resource("student_support_requests","s","");
  case "PLACEMENT_REQUESTED" -> MGR+" AND "+resource("placement_exceptions","p","");
  case "PLACEMENT_DECIDED" -> OPS+" AND "+resource("placement_exceptions","p","p.requested_by=a.id");
  case "BILLING_FAILED" -> OPS+" AND EXISTS(SELECT 1 FROM enrollments e JOIN school_classes c ON c.id=e.class_id WHERE e.id=n.resource_id AND c.branch_id=n.branch_id)";
  case "PAYMENT_REVIEW" -> OPS+" AND "+resource("payment_orders","o","");
  case "TUITION_OVERDUE" -> OPS+" AND "+resource("tuition","t","");
  case "DOCUMENT_PENDING" -> MGR+" AND "+resource("documents","d","");
  case "DOCUMENT_REVIEWED" -> "a.role IN ('SUPER_ADMIN','ADMIN','TEACHER') AND "+resource("documents","d","d.uploaded_by=a.id");
  case "GRADE_SUBMITTED" -> MGR+" AND "+school("");
  case "GRADE_RETURNED" -> "a.role='TEACHER' AND "+school(teacher("c.teacher_id"));
  case "SESSION_CHANGED","ATTENDANCE_DUE" -> "("+MGR+" AND "+session("")+" OR a.role='TEACHER' AND "+session(teacher("s.teacher_id"))+")";
  case "INTERNAL_WAITING" -> MGR+" AND "+resource("internal_support_tickets","i","");
  case "INTERNAL_REPLY" -> "a.role IN ('SUPER_ADMIN','ADMIN','STAFF','TEACHER') AND "+resource("internal_support_tickets","i","i.owner_id=a.id");
  default -> "1=0";
 };}
 private static String latest(String condition){return school("c.status<>'FINISHED' AND EXISTS(SELECT 1 FROM grading_releases g WHERE g.class_id=c.id AND g.id=(SELECT MAX(x.id) FROM grading_releases x WHERE x.class_id=c.id) AND "+condition+")");}
 public static String pending(String kind){return switch(kind){
  case "LEAD_NEW" -> resource("leads","l",ManagementWorkService.LEAD_PENDING);
  case "SUPPORT_WAITING" -> resource("student_support_requests","s","s.status IN ('OPEN','IN_PROGRESS') AND (SELECT m.sender FROM student_support_messages m WHERE m.request_id=s.id AND m.internal_note=0 ORDER BY m.id DESC LIMIT 1)='STUDENT'");
  case "PLACEMENT_REQUESTED" -> resource("placement_exceptions","p","p.status='REQUESTED'");
  case "BILLING_FAILED" -> "EXISTS(SELECT 1 FROM enrollments e WHERE e.id=n.resource_id AND e.tuition_delivery IN ('PENDING','FAILED'))";
  case "PAYMENT_REVIEW" -> resource("payment_orders","o","(o.state='REVIEW_REQUIRED' OR o.review_code IS NOT NULL)");
  case "TUITION_OVERDUE" -> resource("tuition","t","t.status<>'CANCELLED' AND t.due_date<:today AND t.amount>t.paid_amount");
  case "DOCUMENT_PENDING" -> resource("documents","d","d.status='PENDING'");
  case "DOCUMENT_REVIEWED" -> resource("documents","d","d.status='REJECTED'");
  case "GRADE_SUBMITTED" -> latest("g.state='SUBMITTED' AND g.submitted_by<>:account");
  case "GRADE_RETURNED" -> latest("g.state='REJECTED'");
  case "ATTENDANCE_DUE" -> session("s.status='SCHEDULED' AND s.session_date<=:today AND c.status<>'FINISHED' AND EXISTS(SELECT 1 FROM enrollments e JOIN enrollment_periods p ON p.enrollment_id=e.id WHERE e.class_id=c.id AND p.active_from<=s.session_date AND (p.active_until IS NULL OR p.active_until>s.session_date))");
  case "INTERNAL_WAITING" -> resource("internal_support_tickets","i","i.status IN ('OPEN','IN_PROGRESS') AND (NOT EXISTS(SELECT 1 FROM internal_support_replies r WHERE r.ticket_id=i.id) OR (SELECT r.actor_id FROM internal_support_replies r WHERE r.ticket_id=i.id ORDER BY r.id DESC LIMIT 1)=i.owner_id)");
  default -> "1=0";
 };}
 public static String visibility(){return KINDS.stream().sorted().map(k->"(n.kind='"+k+"' AND ("+visible(k)+"))").collect(java.util.stream.Collectors.joining(" OR ","(",")"));}
 public static String actionable(){return KINDS.stream().sorted().map(k->"(n.kind='"+k+"' AND ("+pending(k)+"))").collect(java.util.stream.Collectors.joining(" OR ","(",")"));}
}
