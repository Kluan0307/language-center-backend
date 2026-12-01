package com.example.finance.tuition;

import com.example.finance.common.*;
import com.example.finance.security.BranchScope;
import java.math.BigDecimal;
import java.time.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Whole-student balance, independent from list pagination. Shared-schema read model. */
@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class StudentTuitionSummaryService {
 private final JdbcTemplate jdbc;
 private final BranchScope scope;
 public record Summary(Long studentId,Long branchId,long activeBills,long unpaidBills,long overdueBills,
   String currency,BigDecimal outstanding,BigDecimal credit,boolean complete,OffsetDateTime observedAt){}
 public Summary get(Long student,Long requestedBranch){
  if(!java.util.Set.of(com.example.finance.security.Role.SUPER_ADMIN,com.example.finance.security.Role.ADMIN,com.example.finance.security.Role.STAFF).contains(com.example.finance.security.Users.current().role()))throw ApiException.forbidden();
  if(student==null||student<=0)throw ApiException.bad("Mã học viên không hợp lệ");
  Long selected=scope.filter(requestedBranch);
  var branches=jdbc.queryForList("SELECT branch_id FROM students WHERE id=?",Long.class,student);
  if(branches.size()!=1)throw ApiException.missing();Long actual=branches.getFirst();scope.check(actual);
  if(selected!=null&&!selected.equals(actual))throw ApiException.missing();
  return jdbc.queryForObject("SELECT COUNT(*) active_bills,COALESCE(SUM(CASE WHEN amount>paid_amount THEN 1 ELSE 0 END),0) unpaid_bills,COALESCE(SUM(CASE WHEN amount>paid_amount AND due_date<? THEN 1 ELSE 0 END),0) overdue_bills,COALESCE(SUM(GREATEST(amount-paid_amount,0)),0) outstanding,COALESCE(SUM(GREATEST(paid_amount-amount,0)),0) credit,COALESCE(SUM(CASE WHEN currency='VND' THEN 0 ELSE 1 END),0) unsupported FROM tuition WHERE student_id=? AND branch_id=? AND status<>'CANCELLED'",
    (r,n)->{boolean complete=r.getLong("unsupported")==0;return new Summary(student,actual,r.getLong("active_bills"),r.getLong("unpaid_bills"),r.getLong("overdue_bills"),"VND",complete?r.getBigDecimal("outstanding"):null,complete?r.getBigDecimal("credit"):null,complete,OffsetDateTime.now(BusinessTime.ZONE));},LocalDate.now(BusinessTime.ZONE),student,actual);
 }
}
