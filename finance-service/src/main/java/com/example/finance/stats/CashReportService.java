package com.example.finance.stats;

import com.example.finance.common.*;
import com.example.finance.security.*;
import java.math.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class CashReportService {
 private final NamedParameterJdbcTemplate jdbc;private final BranchScope scope;
 public enum Grouping { DAY,MONTH,QUARTER,YEAR }
 public record Filter(Long branchId,boolean allAssigned,Long courseId,String method){}
 public record Totals(BigDecimal gross,BigDecimal voided,BigDecimal refunded,BigDecimal net,long receipts,long events){}
 public record Change(BigDecimal absolute,BigDecimal percent,String basis){}
 public record Bucket(String key,LocalDate from,LocalDate to,BigDecimal gross,BigDecimal voided,BigDecimal refunded,BigDecimal net){}
 public record Breakdown(String key,BigDecimal gross,BigDecimal voided,BigDecimal refunded,BigDecimal net,long events){}
 public record Report(ReportPeriod.Selection selection,String currency,String timezone,OffsetDateTime generatedAt,Grouping grouping,Totals current,Totals previous,Change netChange,List<Bucket> series,List<Bucket> previousSeries,List<Breakdown> byBranch,List<Breakdown> byCourse,List<Breakdown> byMethod,List<Breakdown> previousByBranch){}
 public record Entry(String id,String type,Long paymentId,Long correctionId,String receiptNo,Long tuitionId,Long studentId,String studentName,Long classId,String className,Long courseId,String courseName,Long branchId,LocalDateTime occurredAt,String method,BigDecimal amount,BigDecimal signedAmount,String actor,String reference,String description){}
 private record Query(String sql,MapSqlParameterSource params){}
 private Query query(Filter f,ReportPeriod.Window w){
  var user=Users.current();if(user.role()!=Role.ADMIN&&user.role()!=Role.SUPER_ADMIN)throw ApiException.forbidden();
  if(f.courseId()!=null&&f.courseId()<=0)throw ApiException.bad("Khóa học không hợp lệ");
  if(f.method()!=null&&!Set.of("CASH","BANK_TRANSFER","CARD","WALLET").contains(f.method()))throw ApiException.bad("Phương thức không hợp lệ");
  var branches=scope.selection(f.branchId(),f.allAssigned());var params=new MapSqlParameterSource().addValue("from",w.from().atStartOfDay()).addValue("until",w.to().plusDays(1).atStartOfDay());
  String branch="",course="",method="";
  if(branches!=null){if(branches.isEmpty())branch=" AND 1=0";else{branch=" AND t.branch_id IN (:branches)";params.addValue("branches",branches);}}
  if(f.courseId()!=null){course=" AND t.course_id=:course";params.addValue("course",f.courseId());}
  if(f.method()!=null){method=" AND x.method=:method";params.addValue("method",f.method());}
  String source="SELECT CONCAT('PAYMENT:',p.id) id,'RECEIPT' type,p.id payment_id,CAST(NULL AS SIGNED) correction_id,p.receipt_no,t.id tuition_id,t.student_id,t.student_name,t.class_id,t.class_name,t.course_id,t.course_name,t.branch_id,p.paid_at occurred_at,p.payment_method method,p.amount,p.amount signed_amount,p.recorded_by_name actor,p.reference_code reference_code,p.note description,t.currency FROM payments p JOIN tuition t ON t.id=p.tuition_id AND t.branch_id=p.branch_id WHERE p.status='PAID' AND p.paid_at>=:from AND p.paid_at<:until"+branch+course+
   " UNION ALL SELECT CONCAT('CORRECTION:',c.id),c.type,p.id,c.id,p.receipt_no,t.id,t.student_id,t.student_name,t.class_id,t.class_name,t.course_id,t.course_name,t.branch_id,c.created_at,COALESCE(c.payment_method,p.payment_method),c.amount,-c.amount,c.recorded_by_name,c.reference_code,c.reason,t.currency FROM payment_corrections c JOIN payments p ON p.id=c.payment_id AND p.tuition_id=c.tuition_id AND p.branch_id=c.branch_id JOIN tuition t ON t.id=c.tuition_id AND t.branch_id=c.branch_id WHERE p.status='PAID' AND c.created_at>=:from AND c.created_at<:until"+branch+course;
  return new Query(" FROM ("+source+") x WHERE 1=1"+method,params);
 }
 private void currency(Query q){if(jdbc.queryForObject("SELECT COUNT(*)"+q.sql()+" AND (x.currency IS NULL OR x.currency<>'VND')",q.params(),Long.class)>0)throw ApiException.conflict("Có giao dịch không phải VND. Cần kiểm tra trước khi cộng báo cáo");}
 private LocalDate bucket(LocalDate d,Grouping grouping){return switch(grouping){case DAY->d;case MONTH->d.withDayOfMonth(1);case QUARTER->LocalDate.of(d.getYear(),((d.getMonthValue()-1)/3)*3+1,1);case YEAR->d.withDayOfYear(1);};}
 private LocalDate next(LocalDate d,Grouping grouping){return switch(grouping){case DAY->d.plusDays(1);case MONTH->d.plusMonths(1);case QUARTER->d.plusMonths(3);case YEAR->d.plusYears(1);};}
 private String label(LocalDate d,Grouping grouping){return switch(grouping){case DAY->d.toString();case MONTH->d.toString().substring(0,7);case QUARTER->d.getYear()+"-Q"+((d.getMonthValue()-1)/3+1);case YEAR->String.valueOf(d.getYear());};}
 private record Fact(LocalDate date,String type,String branch,String course,String method,BigDecimal amount,BigDecimal signed,long events){}
 private List<Fact> facts(Filter filter,ReportPeriod.Window window){var q=query(filter,window);
  // One grouped scan supplies totals, all breakdowns and the chart. No student/receipt details are retained.
  return jdbc.query("SELECT CAST(x.occurred_at AS DATE) d,x.type,x.branch_id,x.course_id,x.method,SUM(x.amount) amount,SUM(x.signed_amount) signed,COUNT(*) events,SUM(CASE WHEN x.currency IS NULL OR x.currency<>'VND' THEN 1 ELSE 0 END) invalid_currency"+q.sql()+" GROUP BY CAST(x.occurred_at AS DATE),x.type,x.branch_id,x.course_id,x.method",q.params(),(r,n)->{
   if(r.getLong("invalid_currency")>0)throw ApiException.conflict("Có giao dịch không phải VND. Cần kiểm tra trước khi cộng báo cáo");
   return new Fact(r.getDate("d").toLocalDate(),r.getString("type"),r.getString("branch_id"),r.getString("course_id"),r.getString("method"),r.getBigDecimal("amount"),r.getBigDecimal("signed"),r.getLong("events"));});
 }
 private Totals factTotals(List<Fact> facts){BigDecimal gross=BigDecimal.ZERO,voided=BigDecimal.ZERO,refunded=BigDecimal.ZERO,net=BigDecimal.ZERO;long receipts=0,events=0;
  for(var f:facts){if(f.type().equals("RECEIPT")){gross=gross.add(f.amount());receipts+=f.events();}else if(f.type().equals("VOID"))voided=voided.add(f.amount());else if(f.type().equals("REFUND"))refunded=refunded.add(f.amount());net=net.add(f.signed());events+=f.events();}return new Totals(gross,voided,refunded,net,receipts,events);
 }
 private List<Breakdown> factBreakdown(List<Fact> facts,java.util.function.Function<Fact,String> field){var groups=new TreeMap<String,List<Fact>>();for(var f:facts){String key=field.apply(f);groups.computeIfAbsent(key==null?"UNASSIGNED":key,k->new ArrayList<>()).add(f);}return groups.entrySet().stream().map(e->{var t=factTotals(e.getValue());return new Breakdown(e.getKey(),t.gross(),t.voided(),t.refunded(),t.net(),t.events());}).toList();}
 private List<Bucket> factSeries(List<Fact> facts,ReportPeriod.Window window,Grouping grouping){var groups=new HashMap<LocalDate,List<Fact>>();for(var f:facts)groups.computeIfAbsent(bucket(f.date(),grouping),k->new ArrayList<>()).add(f);var out=new ArrayList<Bucket>();
  for(var d=bucket(window.from(),grouping);!d.isAfter(window.to());d=next(d,grouping)){if(out.size()>=400)throw ApiException.bad("Quá nhiều mốc biểu đồ; chọn nhóm theo tháng/quý/năm");var t=factTotals(groups.getOrDefault(d,List.of()));var last=next(d,grouping).minusDays(1);out.add(new Bucket(label(d,grouping),d.isBefore(window.from())?window.from():d,last.isAfter(window.to())?window.to():last,t.gross(),t.voided(),t.refunded(),t.net()));}return out;
 }
 public Report report(Filter filter,ReportPeriod.Selection selection,Grouping grouping){
  var currentFacts=facts(filter,selection.current());var current=factTotals(currentFacts);List<Fact> prior=selection.previous()==null?List.of():facts(filter,selection.previous());var previous=selection.previous()==null?null:factTotals(prior);
  Change change=null;if(previous!=null){var diff=current.net().subtract(previous.net());change=new Change(diff,previous.net().signum()>0?diff.multiply(BigDecimal.valueOf(100)).divide(previous.net(),2,RoundingMode.HALF_UP):null,previous.net().signum()==0?"ZERO_BASE":previous.net().signum()<0?"NEGATIVE_BASE":"POSITIVE_BASE");}
  return new Report(selection,"VND",BusinessTime.ZONE.getId(),OffsetDateTime.now(BusinessTime.ZONE),grouping,current,previous,change,factSeries(currentFacts,selection.current(),grouping),selection.previous()==null?List.of():factSeries(prior,selection.previous(),grouping),factBreakdown(currentFacts,Fact::branch),factBreakdown(currentFacts,Fact::course),factBreakdown(currentFacts,Fact::method),selection.previous()==null?List.of():factBreakdown(prior,Fact::branch));
 }
 public PageResponse<Entry> ledger(Filter filter,ReportPeriod.Window window,int page,int size){return ledger(filter,window,page,size,false);}
 public PageResponse<Entry> ledgerForExport(Filter filter,ReportPeriod.Window window){return ledger(filter,window,0,ReportCsv.MAX_ROWS,true);}
 private PageResponse<Entry> ledger(Filter filter,ReportPeriod.Window window,int page,int size,boolean exporting){
  if(page<0||size<1||size>(exporting?ReportCsv.MAX_ROWS:100)||(long)page*size>1000000)throw ApiException.bad("Phân trang không hợp lệ");var q=query(filter,window);currency(q);long total=jdbc.queryForObject("SELECT COUNT(*)"+q.sql(),q.params(),Long.class);if(exporting&&total>ReportCsv.MAX_ROWS)throw ApiException.bad("Quá 20.000 dòng; hãy thu hẹp bộ lọc trước khi xuất toàn bộ");q.params().addValue("limit",size).addValue("offset",page*size);
  var rows=jdbc.query("SELECT x.*"+q.sql()+" ORDER BY x.occurred_at DESC,x.id DESC LIMIT :limit OFFSET :offset",q.params(),(r,n)->new Entry(r.getString("id"),r.getString("type"),r.getLong("payment_id"),(Long)r.getObject("correction_id"),r.getString("receipt_no"),r.getLong("tuition_id"),r.getLong("student_id"),r.getString("student_name"),r.getLong("class_id"),r.getString("class_name"),(Long)r.getObject("course_id"),r.getString("course_name"),r.getLong("branch_id"),r.getTimestamp("occurred_at").toLocalDateTime(),r.getString("method"),r.getBigDecimal("amount"),r.getBigDecimal("signed_amount"),r.getString("actor"),r.getString("reference_code"),r.getString("description")));
  return new PageResponse<>(rows,page,size,total,(int)((total+size-1)/size));
 }
}
