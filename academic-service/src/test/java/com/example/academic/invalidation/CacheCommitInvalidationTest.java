package com.example.academic.invalidation;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.redis.core.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.support.TransactionTemplate;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
class CacheCommitInvalidationTest {
 @Test @SuppressWarnings("unchecked") void onlyCommittedWritesInvalidateAndRedisFailureDoesNotRollbackBusiness(){
  var ds=new DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID()+";DB_CLOSE_DELAY=-1","sa","");var db=new JdbcTemplate(ds);db.execute("CREATE TABLE business(id int PRIMARY KEY)");
  var redis=mock(StringRedisTemplate.class);var values=mock(ValueOperations.class);when(redis.opsForValue()).thenReturn(values);
  var versions=new HashMap<String,String>();var offline=new AtomicBoolean();doAnswer(i->{if(offline.get())throw new org.springframework.data.redis.RedisConnectionFailureException("offline");versions.put(i.getArgument(0),i.getArgument(1));return null;}).when(values).set(anyString(),anyString());
  var invalidations=new AtomicInteger();var metrics=new SimpleMeterRegistry();var invalidator=new CacheInvalidator(redis,List.of(invalidations::incrementAndGet),metrics,"test:commit");
  var beans=new StaticListableBeanFactory();beans.addBean("invalidator",invalidator);
  var manager=new DataSourceTransactionManager(ds);CacheInvalidationConfiguration.cacheCommitListener(beans.getBeanProvider(CacheInvalidator.class)).postProcessAfterInitialization(manager,"tx");
  var tx=new TransactionTemplate(manager);
  tx.executeWithoutResult(status->{db.update("INSERT INTO business VALUES(1)");assertEquals(0,invalidations.get());assertTrue(versions.isEmpty());});
  assertEquals(1,invalidations.get());assertEquals(2,versions.size());var afterFirst=new HashMap<>(versions);
  tx.executeWithoutResult(status->{db.update("INSERT INTO business VALUES(2)");status.setRollbackOnly();});assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM business",Integer.class));assertEquals(afterFirst,versions);
  var readOnly=new TransactionTemplate(manager);readOnly.setReadOnly(true);readOnly.executeWithoutResult(status->db.queryForObject("SELECT COUNT(*) FROM business",Integer.class));assertEquals(1,invalidations.get());
  assertThrows(IllegalStateException.class,()->tx.executeWithoutResult(status->{db.update("INSERT INTO business VALUES(3)");throw new IllegalStateException();}));assertEquals(afterFirst,versions);
  offline.set(true);tx.executeWithoutResult(status->db.update("INSERT INTO business VALUES(4)"));assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM business",Integer.class));assertTrue(invalidator.pending());assertEquals(2,invalidations.get());
  offline.set(false);invalidator.retry();assertFalse(invalidator.pending());assertNotEquals(afterFirst,versions);assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM business",Integer.class));
 }
}
