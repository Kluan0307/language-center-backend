package com.example.finance.performance;

import com.example.finance.stats.*;
import com.example.finance.security.*;
import com.example.finance.common.BusinessTime;
import java.time.*;import java.math.*;import java.util.*;import java.nio.file.*;
import org.junit.jupiter.api.*;import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.jdbc.core.*;import org.springframework.jdbc.core.namedparam.*;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

/** Synthetic SQL-only data in a disposable MySQL server. Never populates the application database. */
@EnabledIfEnvironmentVariable(named="RDS_MYSQL_URL",matches="jdbc:mysql:.*")
class LargeDebtMySqlTest {
 static class RecordingJdbc extends NamedParameterJdbcTemplate {String reportSql;RecordingJdbc(JdbcTemplate jdbc){super(jdbc);}@Override public <T> List<T> query(String sql,SqlParameterSource params,RowMapper<T> mapper){if(sql.startsWith("WITH balances"))reportSql=sql;return super.query(sql,params,mapper);}}
 @Test void tenThousandBillsReconcileWithIndependentReceiptSqlAndUseOneQuery()throws Exception{
  var ds=new SingleConnectionDataSource(System.getenv("RDS_MYSQL_URL"),"root",System.getenv("RDS_MYSQL_PASSWORD"),true);
  try{
   var db=new JdbcTemplate(ds);assertEquals("lc_rds456_sql",db.queryForObject("SELECT DATABASE()",String.class));db.execute("CREATE TABLE tuition(id bigint PRIMARY KEY,student_id bigint,student_name varchar(80),class_id bigint,class_name varchar(80),course_id bigint,course_name varchar(80),branch_id bigint,amount decimal(15,2),paid_amount decimal(15,2),currency varchar(10),due_date date,status varchar(20), INDEX idx_tuition_branch_status(branch_id,status))");
   db.execute("CREATE TABLE payments(id bigint PRIMARY KEY,tuition_id bigint,branch_id bigint,amount decimal(15,2),status varchar(20),INDEX idx_payment_tuition(tuition_id))");
   db.execute("CREATE TABLE payment_corrections(id bigint PRIMARY KEY,payment_id bigint,tuition_id bigint,branch_id bigint,amount decimal(15,2),type varchar(20),INDEX idx_correction_tuition(tuition_id,id),INDEX idx_correction_payment(payment_id,id))");
   var today=LocalDate.now(BusinessTime.ZONE);var bills=new ArrayList<Object[]>();var payments=new ArrayList<Object[]>();var corrections=new ArrayList<Object[]>();
   for(long i=1;i<=10000;i++){long branch=i%2==1?1:2;var due=i%11==0?today.plusDays(1):today.minusDays(i%100);long net=i%3==0?250:450;
    bills.add(new Object[]{i,(i+1)/2,branch*100+i%10,i%3==0?20:30,branch,net,due,i%10==0?"CANCELLED":"PARTIAL"});
    payments.add(new Object[]{i*2-1,i,branch,200});payments.add(new Object[]{i*2,i,branch,300});
    corrections.add(new Object[]{i,i*2,i,branch,50,"REFUND"});if(i%3==0)corrections.add(new Object[]{i+10000,i*2-1,i,branch,200,"VOID"});
   }
   db.batchUpdate("INSERT INTO tuition(id,student_id,student_name,class_id,class_name,course_id,course_name,branch_id,amount,paid_amount,currency,due_date,status) VALUES(?,?,'Synthetic student',?,'Synthetic class',?,'Synthetic course',?,1000,?,'VND',?,?)",bills);
   db.batchUpdate("INSERT INTO payments VALUES(?,?,?,?, 'PAID')",payments);db.batchUpdate("INSERT INTO payment_corrections VALUES(?,?,?,?,?,?)",corrections);
   var jdbc=new RecordingJdbc(db);var service=new DebtReportService(jdbc,new BranchScope());var filter=new DebtReportService.Filter(null,false,null,DebtReportService.View.ALL,null);
   actor(Role.SUPER_ADMIN,List.of());long started=System.nanoTime();var result=service.report(filter);double firstMs=(System.nanoTime()-started)/1e6;
   assertEquals(9000,result.totals().bills());assertEquals(5000,result.totals().students());assertEquals(0,new BigDecimal("5550000").compareTo(result.totals().debt()));assertEquals(0,new BigDecimal("3450000").compareTo(result.totals().paid()));assertEquals(0,result.totals().mismatches());
   String net="COALESCE((SELECT SUM(p.amount) FROM payments p WHERE p.tuition_id=t.id AND p.branch_id=t.branch_id AND p.status='PAID'),0)-COALESCE((SELECT SUM(c.amount) FROM payment_corrections c JOIN payments p ON p.id=c.payment_id AND p.tuition_id=c.tuition_id AND p.branch_id=c.branch_id AND p.status='PAID' WHERE c.tuition_id=t.id AND c.branch_id=t.branch_id AND c.type IN ('VOID','REFUND')),0)";
   var independent=db.queryForMap("SELECT SUM(GREATEST(amount-net,0)) debt,SUM(GREATEST(net-amount,0)) credit FROM (SELECT t.amount,("+net+") net FROM tuition t WHERE t.status<>'CANCELLED') b");
   assertEquals(0,((BigDecimal)independent.get("debt")).compareTo(result.totals().debt()));assertEquals(0,((BigDecimal)independent.get("credit")).compareTo(result.totals().credit()));
   var params=new MapSqlParameterSource().addValue("today",today).addValue("d30",today.minusDays(30)).addValue("d60",today.minusDays(60)).addValue("d90",today.minusDays(90));
   String plan=jdbc.queryForObject("EXPLAIN FORMAT=JSON "+jdbc.reportSql,params,String.class);assertNotNull(plan);
   var statementCounter=new org.springframework.jdbc.datasource.AbstractDataSource(){@Override public java.sql.Connection getConnection()throws java.sql.SQLException{return JdbcProbeConfiguration.connection(ds.getConnection());}@Override public java.sql.Connection getConnection(String u,String p)throws java.sql.SQLException{return getConnection();}};
   var counted=new DebtReportService(new NamedParameterJdbcTemplate(statementCounter),new BranchScope());var sample=RequestProbe.begin();try{counted.report(filter);assertEquals(1,sample.statements);}finally{RequestProbe.end();}
   actor(Role.ADMIN,List.of(1L));var own=service.report(new DebtReportService.Filter(1L,false,null,DebtReportService.View.ALL,null));assertEquals(5000,own.totals().bills());assertEquals(1,own.byBranch().size());assertThrows(RuntimeException.class,()->service.report(new DebtReportService.Filter(2L,false,null,DebtReportService.View.ALL,null)));
   var out=Path.of(System.getenv("RDS_SQL_OUTPUT"));Files.createDirectories(out);Files.writeString(out.resolve("debt-explain.json"),plan);
   var evidence=new LinkedHashMap<String,Object>();evidence.put("checkedAt",Instant.now().toString());evidence.put("synthetic",true);evidence.put("bills",10000);evidence.put("payments",payments.size());evidence.put("corrections",corrections.size());evidence.put("activeBills",9000);evidence.put("distinctStudents",5000);evidence.put("debt",result.totals().debt());evidence.put("paid",result.totals().paid());evidence.put("reportQueries",1);evidence.put("firstSequentialReportMs",firstMs);evidence.put("independentMoneyParity",true);evidence.put("scopeIsolation",true);evidence.put("note","SQL-only test; not an API throughput measurement");Files.writeString(out.resolve("large-debt.json"),JsonMapper.builder().build().writeValueAsString(evidence));
  }finally{ds.destroy();SecurityContextHolder.clearContext();}
 }
 void actor(Role role,List<Long> branches){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(1L,1L,branches.isEmpty()?null:branches.getFirst(),role,"test",branches),null,List.of()));}
}
