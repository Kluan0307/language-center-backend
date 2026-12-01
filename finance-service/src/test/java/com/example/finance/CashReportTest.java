package com.example.finance;
import com.example.finance.stats.*;
import com.example.finance.security.*;
import com.example.finance.common.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.jdbc.core.*;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CashReportTest {
 JdbcTemplate db;CashReportService service;CashReportService.Filter filter=new CashReportService.Filter(2L,false,null,null);
 @BeforeEach void setup(){db=new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1","sa",""));
 db.execute("CREATE TABLE tuition(id bigint,branch_id bigint,student_id bigint,student_name varchar(80),class_id bigint,class_name varchar(80),course_id bigint,course_name varchar(80),currency varchar(10))");
 db.execute("CREATE TABLE payments(id bigint,tuition_id bigint,branch_id bigint,status varchar(20),receipt_no varchar(40),paid_at timestamp,payment_method varchar(30),amount decimal(15,2),recorded_by_name varchar(80),reference_code varchar(80),note varchar(80))");
 db.execute("CREATE TABLE payment_corrections(id bigint,payment_id bigint,tuition_id bigint,branch_id bigint,type varchar(20),created_at timestamp,payment_method varchar(30),amount decimal(15,2),recorded_by_name varchar(80),reference_code varchar(80),reason varchar(80))");
 db.update("INSERT INTO tuition VALUES(1,2,10,'An',20,'L01',30,'IELTS','VND'),(2,3,11,'Binh',21,'L02',31,'TOEIC','VND')");
 service=new CashReportService(new NamedParameterJdbcTemplate(db),new BranchScope());actor(Role.ADMIN,List.of(2L,3L));
 payment(1,1,2,"2025-01-01T00:00:00",100,"CASH");payment(2,1,2,"2025-01-31T23:59:59",200,"BANK_TRANSFER");payment(3,1,2,"2025-02-01T00:00:00",500,"CASH");payment(4,2,3,"2025-01-15T12:00:00",999,"CASH");
 db.update("INSERT INTO payment_corrections VALUES(1,1,1,2,'REFUND','2025-02-03 12:00:00',NULL,40,'Manager',NULL,'Hoan')");
 }
 void actor(Role role,List<Long> branches){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(1L,1L,2L,role,"actor",branches),null,List.of()));}
 void payment(long id,long tuition,long branch,String date,int amount,String method){db.update("INSERT INTO payments VALUES(?,?,?,'PAID',?,?,?,?,'Cashier',NULL,NULL)",id,tuition,branch,"PT"+id,LocalDateTime.parse(date),method,amount);}
 ReportPeriod.Selection range(String from,String to){return ReportPeriod.resolve(ReportPeriod.Kind.CUSTOM,null,LocalDate.parse(from),LocalDate.parse(to),ReportPeriod.Compare.NONE,null,null,LocalDate.of(2026,11,30));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void fullLedgerExportKeepsAllFilteredRowsAndNormalPageLimit(){var w=range("2025-01-01","2025-01-31").current();assertEquals(2,service.ledgerForExport(filter,w).content().size());assertThrows(ApiException.class,()->service.ledger(filter,w,0,101));actor(Role.STAFF,List.of(2L));assertThrows(ApiException.class,()->service.ledgerForExport(filter,w));}
 @Test void oversizedFullLedgerFailsBeforeReturningTruncatedData(){db.update("INSERT INTO payments SELECT x+100,1,2,'PAID','PTX','2025-01-10','CASH',1,'Cashier',NULL,NULL FROM SYSTEM_RANGE(1,20001)");assertThrows(ApiException.class,()->service.ledgerForExport(filter,range("2025-01-01","2025-01-31").current()));}
 @Test void boundariesDenseSeriesAndLedgerAgree(){var r=service.report(filter,range("2025-01-01","2025-01-31"),CashReportService.Grouping.DAY);assertEquals(0,r.current().net().compareTo(new BigDecimal("300")));assertEquals(31,r.series().size());assertEquals(0,r.series().get(1).net().signum());assertEquals(2,r.current().receipts());var page=service.ledger(filter,r.selection().current(),0,1);assertEquals(2,page.totalElements());assertEquals(2,page.content().getFirst().paymentId());assertEquals(0,r.series().stream().map(CashReportService.Bucket::net).reduce(BigDecimal.ZERO,BigDecimal::add).compareTo(r.current().net()));assertEquals(2,r.byMethod().size());}
 @Test void refundOfOldReceiptIsCountedOnRefundDateNotOriginalDate(){var r=service.report(filter,range("2025-02-03","2025-02-03"),CashReportService.Grouping.DAY);assertEquals(0,r.current().gross().signum());assertEquals(0,r.current().refunded().compareTo(new BigDecimal("40")));assertEquals(0,r.current().net().compareTo(new BigDecimal("-40")));assertEquals("CASH",service.ledger(filter,r.selection().current(),0,20).content().getFirst().method());}
 @Test void filtersApplyToTotalsSeriesBreakdownAndPages(){var f=new CashReportService.Filter(2L,false,30L,"BANK_TRANSFER");var r=service.report(f,range("2025-01-01","2025-01-31"),CashReportService.Grouping.MONTH);assertEquals(0,r.current().net().compareTo(new BigDecimal("200")));assertEquals(1,service.ledger(f,r.selection().current(),0,20).totalElements());assertEquals(1,r.byCourse().size());assertEquals("BANK_TRANSFER",r.byMethod().getFirst().key());}
 @Test void exactBranchAllAssignedAndRoleChecks(){var range=range("2025-01-01","2025-01-31");assertEquals(0,service.report(new CashReportService.Filter(null,true,null,null),range,CashReportService.Grouping.MONTH).current().net().compareTo(new BigDecimal("1299")));assertThrows(ApiException.class,()->service.report(new CashReportService.Filter(2L,true,null,null),range,CashReportService.Grouping.MONTH));actor(Role.ADMIN,List.of(2L));assertThrows(ApiException.class,()->service.report(new CashReportService.Filter(3L,false,null,null),range,CashReportService.Grouping.MONTH));for(var role:List.of(Role.STAFF,Role.TEACHER,Role.STUDENT)){actor(role,List.of(2L));assertThrows(ApiException.class,()->service.report(filter,range,CashReportService.Grouping.MONTH));}}
 @Test void noPercentWhenComparisonBaseIsZeroOrNegative(){var s=ReportPeriod.resolve(ReportPeriod.Kind.CUSTOM,null,LocalDate.of(2025,2,3),LocalDate.of(2025,2,3),ReportPeriod.Compare.PREVIOUS,null,null,LocalDate.of(2026,1,1));var r=service.report(filter,s,CashReportService.Grouping.DAY);assertEquals("ZERO_BASE",r.netChange().basis());assertNull(r.netChange().percent());var negative=ReportPeriod.resolve(ReportPeriod.Kind.CUSTOM,null,LocalDate.of(2025,2,4),LocalDate.of(2025,2,4),ReportPeriod.Compare.PREVIOUS,null,null,LocalDate.of(2026,1,1));assertEquals("NEGATIVE_BASE",service.report(filter,negative,CashReportService.Grouping.DAY).netChange().basis());}
 @Test void invalidCurrencyAndPaginationFailExplicitly(){db.update("UPDATE tuition SET currency='USD' WHERE id=1");assertThrows(ApiException.class,()->service.report(filter,range("2025-01-01","2025-01-31"),CashReportService.Grouping.MONTH));assertThrows(ApiException.class,()->service.ledger(filter,range("2025-01-01","2025-01-31").current(),0,101));}
 @Test void controllerParsesSelectionAndRejectsInvalidDates()throws Exception{var mvc=MockMvcBuilders.standaloneSetup(new CashReportController(service,new com.example.finance.performance.ReadCache(new BranchScope(),new io.micrometer.core.instrument.simple.SimpleMeterRegistry(),false,20,512))).setControllerAdvice(new GlobalExceptionHandler()).build();mvc.perform(get("/api/v1/finance/reports/cash").param("period","CUSTOM").param("from","2025-01-01").param("to","2025-01-31").param("comparison","NONE").param("branchId","2")).andExpect(status().isOk());mvc.perform(get("/api/v1/finance/reports/cash/ledger").param("period","CUSTOM").param("from","2025-01-01").param("to","2025-01-31").param("comparison","NONE").param("branchId","2")).andExpect(status().isOk());mvc.perform(get("/api/v1/finance/reports/cash").param("period","CUSTOM").param("from","2025-02-01").param("to","2025-01-31")).andExpect(status().isBadRequest());}
}
