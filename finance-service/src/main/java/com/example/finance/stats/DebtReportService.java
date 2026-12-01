package com.example.finance.stats;

import com.example.finance.common.*;
import com.example.finance.security.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Current receivables, reconciled from receipts. Never presented as historical closing debt. */
@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class DebtReportService {
 private final NamedParameterJdbcTemplate jdbc; private final BranchScope scope;
 public enum View { DEBT,CREDIT,ALL }
 public record Filter(Long branchId,boolean allAssigned,Long courseId,View view,String aging){}
 public record Summary(long bills,long students,BigDecimal charged,BigDecimal paid,BigDecimal debt,BigDecimal credit,BigDecimal overdue,long mismatches){}
 public record Group(String key,Summary totals){}
 public record Report(LocalDate businessDate,OffsetDateTime generatedAt,String currency,Summary totals,List<Group> byAging,List<Group> byBranch,List<Group> byCourse){}
 public record Row(long id,long studentId,String studentName,long classId,String className,Long courseId,String courseName,long branchId,LocalDate dueDate,String aging,BigDecimal charged,BigDecimal paid,BigDecimal cachedPaid,BigDecimal debt,BigDecimal credit,boolean mismatch){}
 private record Query(String sql,MapSqlParameterSource params){}
 private Query query(Filter f,LocalDate today){
  var u=Users.current();if(u.role()!=Role.ADMIN&&u.role()!=Role.SUPER_ADMIN)throw ApiException.forbidden();
  if(f.courseId()!=null&&f.courseId()<=0)throw ApiException.bad("Khóa học không hợp lệ");
  if(f.aging()!=null&&!Set.of("NOT_DUE","D1_30","D31_60","D61_90","D90_PLUS").contains(f.aging()))throw ApiException.bad("Nhóm tuổi nợ không hợp lệ");
  var p=new MapSqlParameterSource().addValue("today",today).addValue("d30",today.minusDays(30)).addValue("d60",today.minusDays(60)).addValue("d90",today.minusDays(90));
  var ids=scope.selection(f.branchId(),f.allAssigned());String where=" WHERE t.status<>'CANCELLED'";
  if(ids!=null){if(ids.isEmpty())where+=" AND 1=0";else{where+=" AND t.branch_id IN (:branches)";p.addValue("branches",ids);}}
  if(f.courseId()!=null){where+=" AND t.course_id=:course";p.addValue("course",f.courseId());}
  // Aggregate each child independently: joining raw receipts to corrections would multiply money.
  String paid="COALESCE(pr.paid,0)-COALESCE(cr.corrected,0)";
  String receipts="SELECT tuition_id,branch_id,SUM(amount) paid FROM payments WHERE status='PAID' GROUP BY tuition_id,branch_id";
  String corrections="SELECT c.tuition_id,c.branch_id,SUM(c.amount) corrected FROM payment_corrections c JOIN payments p ON p.id=c.payment_id AND p.tuition_id=c.tuition_id AND p.branch_id=c.branch_id AND p.status='PAID' WHERE c.type IN ('VOID','REFUND') GROUP BY c.tuition_id,c.branch_id";
  String base="SELECT t.*, "+paid+" receipt_paid,CASE WHEN t.due_date>=:today THEN 'NOT_DUE' WHEN t.due_date>=:d30 THEN 'D1_30' WHEN t.due_date>=:d60 THEN 'D31_60' WHEN t.due_date>=:d90 THEN 'D61_90' ELSE 'D90_PLUS' END aging FROM tuition t LEFT JOIN ("+receipts+") pr ON pr.tuition_id=t.id AND pr.branch_id=t.branch_id LEFT JOIN ("+corrections+") cr ON cr.tuition_id=t.id AND cr.branch_id=t.branch_id"+where;
  String normalized="SELECT b.*,GREATEST(b.amount-b.receipt_paid,0) debt,GREATEST(b.receipt_paid-b.amount,0) credit,CASE WHEN COALESCE(b.paid_amount,0)<>b.receipt_paid THEN 1 ELSE 0 END mismatch FROM ("+base+") b";
  String sql=" FROM ("+normalized+") x WHERE 1=1";
  if(f.view()==View.DEBT)sql+=" AND x.debt>0";if(f.view()==View.CREDIT)sql+=" AND x.credit>0";
  if(f.aging()!=null){sql+=" AND x.aging=:aging";p.addValue("aging",f.aging());}
  return new Query(sql,p);
 }
 private static final String SUMS="COUNT(*) bills,COUNT(DISTINCT x.student_id) students,COALESCE(SUM(x.amount),0) charged,COALESCE(SUM(x.receipt_paid),0) paid,COALESCE(SUM(x.debt),0) debt,COALESCE(SUM(x.credit),0) credit,COALESCE(SUM(CASE WHEN x.due_date<:today THEN x.debt ELSE 0 END),0) overdue,COALESCE(SUM(x.mismatch),0) mismatches";
 private Summary summary(java.sql.ResultSet r)throws java.sql.SQLException{return new Summary(r.getLong("bills"),r.getLong("students"),r.getBigDecimal("charged"),r.getBigDecimal("paid"),r.getBigDecimal("debt"),r.getBigDecimal("credit"),r.getBigDecimal("overdue"),r.getLong("mismatches"));}
 private void currency(Query q){if(jdbc.queryForObject("SELECT COUNT(*)"+q.sql()+" AND (x.currency IS NULL OR x.currency<>'VND')",q.params(),Long.class)>0)throw ApiException.conflict("Có học phí không phải VND; kiểm tra tiền tệ trước khi cộng báo cáo");}
 private record Aggregate(String dimension,String key,Summary totals,long invalidCurrency){}
 public Report report(Filter f){
  var today=LocalDate.now(BusinessTime.ZONE);var q=query(f,today);
  // Reuse the same normalized bill population for totals and all independent dimensions.
  // NO_MERGE keeps MySQL from recalculating receipt/correction aggregates for each reference.
  String cte="WITH balances AS (SELECT x.student_id,x.branch_id,x.course_id,x.due_date,x.amount,x.receipt_paid,x.debt,x.credit,x.mismatch,x.aging,x.currency"+q.sql()+") ";
  String currency=",COALESCE(SUM(CASE WHEN x.currency IS NULL OR x.currency<>'VND' THEN 1 ELSE 0 END),0) invalid_currency";
  String sql=cte+"SELECT /*+ NO_MERGE(x) */ 'TOTAL' dimension,'ALL' group_key,"+SUMS+currency+" FROM balances x";
  for(String field:List.of("aging","branch_id","course_id"))sql+=" UNION ALL SELECT /*+ NO_MERGE(x) */ '"+field+"' dimension,COALESCE(CAST(x."+field+" AS CHAR(80)),'UNASSIGNED') group_key,"+SUMS+currency+" FROM balances x GROUP BY x."+field;
  var aggregates=jdbc.query(sql,q.params(),(r,n)->new Aggregate(r.getString("dimension"),r.getString("group_key"),summary(r),r.getLong("invalid_currency")));
  if(aggregates.stream().anyMatch(a->a.invalidCurrency()>0))throw ApiException.conflict("Có học phí không phải VND; kiểm tra tiền tệ trước khi cộng báo cáo");
  var totals=aggregates.stream().filter(a->a.dimension().equals("TOTAL")).findFirst().orElseThrow().totals();
  return new Report(today,OffsetDateTime.now(BusinessTime.ZONE),"VND",totals,aggregateGroups(aggregates,"aging"),aggregateGroups(aggregates,"branch_id"),aggregateGroups(aggregates,"course_id"));
 }
 private List<Group> aggregateGroups(List<Aggregate> aggregates,String dimension){return aggregates.stream().filter(a->a.dimension().equals(dimension)).map(a->new Group(a.key(),a.totals())).sorted(Comparator.comparing(Group::key)).toList();}

 public PageResponse<Row> rows(Filter f,int page,int size){return rows(f,page,size,false);}
 public PageResponse<Row> rowsForExport(Filter f){return rows(f,0,ReportCsv.MAX_ROWS,true);}
 private PageResponse<Row> rows(Filter f,int page,int size,boolean exporting){if(page<0||size<1||size>(exporting?ReportCsv.MAX_ROWS:100)||(long)page*size>1000000)throw ApiException.bad("Phân trang không hợp lệ");var q=query(f,LocalDate.now(BusinessTime.ZONE));currency(q);long total=jdbc.queryForObject("SELECT COUNT(*)"+q.sql(),q.params(),Long.class);if(exporting&&total>ReportCsv.MAX_ROWS)throw ApiException.bad("Quá 20.000 dòng; hãy thu hẹp bộ lọc trước khi xuất toàn bộ");q.params().addValue("limit",size).addValue("offset",page*size);var rows=jdbc.query("SELECT x.*"+q.sql()+" ORDER BY x.due_date,x.id LIMIT :limit OFFSET :offset",q.params(),(r,n)->new Row(r.getLong("id"),r.getLong("student_id"),r.getString("student_name"),r.getLong("class_id"),r.getString("class_name"),(Long)r.getObject("course_id"),r.getString("course_name"),r.getLong("branch_id"),r.getDate("due_date").toLocalDate(),r.getString("aging"),r.getBigDecimal("amount"),r.getBigDecimal("receipt_paid"),r.getBigDecimal("paid_amount"),r.getBigDecimal("debt"),r.getBigDecimal("credit"),r.getInt("mismatch")==1));return new PageResponse<>(rows,page,size,total,(int)((total+size-1)/size));}
}
