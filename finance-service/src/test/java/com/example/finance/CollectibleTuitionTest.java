package com.example.finance;
import static org.junit.jupiter.api.Assertions.*;
import com.example.finance.tuition.*;
import com.example.finance.security.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:ux456-collectible;MODE=MySQL;DB_CLOSE_DELAY=-1") @Transactional
class CollectibleTuitionTest {
 @Autowired TuitionService service;@Autowired TuitionRepository repository;
 void bill(long branch,int amount,int paid,Tuition.Status status,String currency){var t=new Tuition();t.setStudentId(9L);t.setClassId(9L);t.setBranchId(branch);t.setAmount(BigDecimal.valueOf(amount));t.setOriginalAmount(BigDecimal.valueOf(amount));t.setPaidAmount(BigDecimal.valueOf(paid));t.setCurrency(currency);t.setStatus(status);t.setDueDate(LocalDate.now().plusDays(1));repository.saveAndFlush(t);}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void serverFiltersCollectibleBeforePaginationAndPreservesScope(){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(1L,1L,1L,Role.STAFF,"cashier"),null,List.of()));bill(1,100,0,Tuition.Status.UNPAID,"VND");bill(1,100,40,Tuition.Status.PARTIAL,"VND");bill(1,100,100,Tuition.Status.PAID,"VND");bill(1,100,0,Tuition.Status.CANCELLED,"VND");bill(1,100,0,Tuition.Status.UNPAID,"USD");bill(2,100,0,Tuition.Status.UNPAID,"VND");var page=service.list(0,1,null,null,null,null,null,null,false,true);assertEquals(2,page.totalElements());assertEquals(1,page.content().size());assertTrue(page.content().getFirst().balance().signum()>0);assertEquals(2,service.list(1,1,null,null,null,null,null,null,false,true).totalElements());assertNotEquals(page.content().getFirst().id(),service.list(1,1,null,null,null,null,null,null,false,true).content().getFirst().id());assertEquals(5,service.list(0,20,null,null,null,null,null,null,false,null).totalElements());}
}
