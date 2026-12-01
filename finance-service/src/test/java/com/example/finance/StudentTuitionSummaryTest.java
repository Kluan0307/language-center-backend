package com.example.finance;
import com.example.finance.tuition.*;
import com.example.finance.security.*;
import com.example.finance.common.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
class StudentTuitionSummaryTest {
 JdbcTemplate db;StudentTuitionSummaryService service;
 @BeforeEach void setup(){db=new JdbcTemplate(new DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1","sa",""));db.execute("CREATE TABLE students(id bigint,branch_id bigint)");db.execute("CREATE TABLE tuition(student_id bigint,branch_id bigint,amount decimal(19,2),paid_amount decimal(19,2),due_date date,status varchar(20),currency varchar(3))");db.update("INSERT INTO students VALUES(1,2),(2,3)");service=new StudentTuitionSummaryService(db,new BranchScope());actor(Role.STAFF,2L);}
 void actor(Role role,Long branch){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(10L,10L,branch,role,"actor"),null,List.of()));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 void bill(long student,long branch,int amount,int paid,String state,String currency){db.update("INSERT INTO tuition VALUES(?,?,?,?,?,?,?)",student,branch,amount,paid,LocalDate.now(BusinessTime.ZONE).minusDays(1),state,currency);}
 @Test void emptyStudentHasKnownZeroNotMissing(){var s=service.get(1L,2L);assertEquals(0,s.activeBills());assertEquals(0,s.outstanding().compareTo(BigDecimal.ZERO));assertTrue(s.complete());}
 @Test void aggregateIgnoresCancelledAndDoesNotNetCreditAgainstAnotherDebt(){bill(1,2,1000,200,"PARTIAL","VND");bill(1,2,100,150,"PAID","VND");bill(1,2,900,0,"CANCELLED","VND");bill(2,3,99999,0,"UNPAID","VND");bill(1,3,99999,0,"UNPAID","VND");var s=service.get(1L,2L);assertEquals(2,s.activeBills());assertEquals(1,s.unpaidBills());assertEquals(1,s.overdueBills());assertEquals(0,s.outstanding().compareTo(new BigDecimal("800")));assertEquals(0,s.credit().compareTo(new BigDecimal("50")));}
 @Test void branchAndObjectScopeAreCheckedBeforeTotals(){assertThrows(ApiException.class,()->service.get(2L,2L));assertThrows(ApiException.class,()->service.get(1L,3L));assertThrows(ApiException.class,()->service.get(99L,2L));assertThrows(ApiException.class,()->service.get(-1L,2L));actor(Role.TEACHER,2L);assertThrows(ApiException.class,()->service.get(1L,2L));actor(Role.STUDENT,2L);assertThrows(ApiException.class,()->service.get(1L,2L));}
 @Test void managerAllSystemStillChecksRequestedBranchMatchesStudent(){actor(Role.SUPER_ADMIN,null);assertEquals(3,service.get(2L,null).branchId());assertThrows(ApiException.class,()->service.get(2L,2L));}
 @Test void unsupportedCurrencyCannotBecomePlausibleVndDebt(){bill(1,2,10,0,"UNPAID","USD");var s=service.get(1L,2L);assertFalse(s.complete());assertNull(s.outstanding());assertNull(s.credit());}
}
