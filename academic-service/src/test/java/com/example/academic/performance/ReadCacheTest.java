package com.example.academic.performance;
import com.example.academic.security.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.mock.web.*;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class ReadCacheTest {
 ReadCache cache;AtomicInteger calls;
 @BeforeEach void setup(){cache=new ReadCache(new BranchScope(),new SimpleMeterRegistry(),true,1,8);calls=new AtomicInteger();actor(1L,Role.ADMIN,1L,List.of(1L,2L));}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 void actor(Long id,Role role,Long active,List<Long> branches){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new CurrentUser(id,id,active,role,"actor",branches),null,List.of()));}
 int load(Long branch,List<?> args){return cache.scoped("cash",branch,false,args,calls::incrementAndGet);}
 @Test void hitsAreScopedByIdentityRoleActiveBranchMembershipAndFilters(){
  assertEquals(1,load(1L,List.of("Jan")));assertEquals(1,load(1L,List.of("Jan")));
  assertEquals(2,load(2L,List.of("Jan")));assertEquals(3,load(1L,List.of("Feb")));
  actor(2L,Role.ADMIN,1L,List.of(1L,2L));assertEquals(4,load(1L,List.of("Jan")));
  actor(1L,Role.ADMIN,2L,List.of(1L,2L));assertEquals(5,load(1L,List.of("Jan")));
  actor(1L,Role.ADMIN,1L,List.of(1L));assertEquals(6,load(1L,List.of("Jan")));
  actor(1L,Role.SUPER_ADMIN,1L,List.of(1L));assertEquals(7,load(1L,List.of("Jan")));
 }
 @Test void currentAuthorizationIsCheckedEvenOnWarmKeys(){
  assertEquals(1,load(1L,List.of()));actor(1L,Role.ADMIN,2L,List.of(2L));
  assertThrows(RuntimeException.class,()->load(1L,List.of()));
  actor(1L,Role.TEACHER,1L,List.of(1L));assertThrows(RuntimeException.class,()->load(1L,List.of()));
  assertThrows(RuntimeException.class,()->cache.scoped("cash",1L,true,List.of(),calls::incrementAndGet));
 }
 @Test void failuresAreNotCachedAndDisabledModeBypassesCache(){
  assertThrows(IllegalStateException.class,()->cache.scoped("cash",1L,false,List.of(),()->{throw new IllegalStateException();}));
  assertEquals(1,load(1L,List.of()));
  cache=new ReadCache(new BranchScope(),new SimpleMeterRegistry(),false,20,8);
  assertEquals(2,load(1L,List.of()));assertEquals(3,load(1L,List.of()));
 }
 @Test void expiryAndSuccessfulWriteInvalidate()throws Exception{
  assertEquals(1,load(1L,List.of()));Thread.sleep(1100);assertEquals(2,load(1L,List.of()));
  var filter=new ReadCacheInvalidationFilter(cache);
  filter.doFilter(new MockHttpServletRequest("POST","/api/v1/academic/change"),new MockHttpServletResponse(),(req,res)->((jakarta.servlet.http.HttpServletResponse)res).setStatus(400));
  assertEquals(2,load(1L,List.of()));
  filter.doFilter(new MockHttpServletRequest("PATCH","/api/v1/academic/change"),new MockHttpServletResponse(),(req,res)->((jakarta.servlet.http.HttpServletResponse)res).setStatus(200));
  assertEquals(3,load(1L,List.of()));
 }
 @Test void concurrentMissesUseOneComputation()throws Exception{
  try(var pool=Executors.newFixedThreadPool(8)){var start=new CountDownLatch(1);var futures=new ArrayList<Future<Integer>>();
   for(int i=0;i<8;i++)futures.add(pool.submit(()->{actor(1L,Role.ADMIN,1L,List.of(1L));try{start.await();return load(1L,List.of());}finally{clear();}}));
   start.countDown();for(var f:futures)assertEquals(1,f.get(5,TimeUnit.SECONDS));assertEquals(1,calls.get());
  }
 }
 @Test void invalidatedInFlightLoadsCannotBecomeVisibleToNewReaders()throws Exception{
  var loading=new CountDownLatch(1);var release=new CountDownLatch(1);
  try(var pool=Executors.newSingleThreadExecutor()){
   var old=pool.submit(()->{actor(1L,Role.ADMIN,1L,List.of(1L,2L));try{return cache.scoped("cash",1L,false,List.of(),()->{loading.countDown();try{release.await(5,TimeUnit.SECONDS);}catch(InterruptedException e){throw new RuntimeException(e);}return 99;});}finally{clear();}});
   assertTrue(loading.await(5,TimeUnit.SECONDS));cache.invalidate();release.countDown();assertEquals(99,old.get(5,TimeUnit.SECONDS));assertEquals(1,load(1L,List.of()));
  }
 }
 @Test void jdbcProbeCountsExecutionsAndPreservesSqlExceptions()throws Exception{
  var ds=new DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID(),"sa","");
  var sample=RequestProbe.begin();
  try(var conn=JdbcProbeConfiguration.connection(ds.getConnection());var st=conn.createStatement()){
   st.execute("CREATE TABLE probe(id int)");try(var ps=conn.prepareStatement("INSERT INTO probe VALUES (?)")){ps.setInt(1,1);assertEquals(1,ps.executeUpdate());}
   assertThrows(java.sql.SQLException.class,()->st.execute("SELECT * FROM missing"));
   try(var rs=st.executeQuery("SELECT COUNT(*) FROM probe")){assertTrue(rs.next());assertEquals(1,rs.getInt(1));}
   assertEquals(4,sample.statements);assertTrue(sample.sqlNanos>0);
  }finally{RequestProbe.end();}
 }
}
