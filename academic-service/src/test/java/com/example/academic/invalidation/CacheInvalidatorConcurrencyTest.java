package com.example.academic.invalidation;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;import org.springframework.data.redis.core.*;import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
class CacheInvalidatorConcurrencyTest {
 @Test @SuppressWarnings("unchecked") void commitArrivingDuringPublishIsNotLost()throws Exception{
  var redis=mock(StringRedisTemplate.class);var values=mock(ValueOperations.class);when(redis.opsForValue()).thenReturn(values);var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var writes=new AtomicInteger();
  doAnswer(i->{if(writes.incrementAndGet()==1){entered.countDown();assertTrue(release.await(10,TimeUnit.SECONDS));}return null;}).when(values).set(anyString(),anyString());var metrics=new SimpleMeterRegistry();var invalidator=new CacheInvalidator(redis,List.of(),metrics,"test:rds7");
  try(var pool=Executors.newSingleThreadExecutor()){
   var first=pool.submit(invalidator::committed);try{assertTrue(entered.await(10,TimeUnit.SECONDS));invalidator.committed();assertTrue(invalidator.pending());}finally{release.countDown();}first.get(10,TimeUnit.SECONDS);
  }
  assertFalse(invalidator.pending());assertEquals(4,writes.get());assertEquals(2,metrics.counter("read.cache.invalidations").count());
 }
 @Test @SuppressWarnings("unchecked") void partialPublishRetainsRetryForBothOwners(){
  var redis=mock(StringRedisTemplate.class);var values=mock(ValueOperations.class);when(redis.opsForValue()).thenReturn(values);var writes=new AtomicInteger();var versions=new HashMap<String,String>();
  doAnswer(i->{if(writes.incrementAndGet()==2)throw new org.springframework.data.redis.RedisConnectionFailureException("second owner unavailable");versions.put(i.getArgument(0),i.getArgument(1));return null;}).when(values).set(anyString(),anyString());var invalidator=new CacheInvalidator(redis,List.of(),new SimpleMeterRegistry(),"test:rds7");invalidator.committed();assertTrue(invalidator.pending());assertEquals(1,versions.size());var old=versions.get("test:rds7:academic-service:generation");invalidator.retry();assertFalse(invalidator.pending());assertEquals(2,versions.size());assertNotEquals(old,versions.get("test:rds7:academic-service:generation"));
 }
}
