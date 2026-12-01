package com.example.finance.performance;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.data.redis.core.*;
import org.springframework.data.redis.RedisConnectionFailureException;
import tools.jackson.databind.json.JsonMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
class RedisReadStoreTest {
 public record Payload(LocalDate date,Map<String,Long> counts){}
 StringRedisTemplate template;ValueOperations<String,String> values;Map<String,String> data;RedisReadStore a,b;
 @BeforeEach @SuppressWarnings("unchecked") void setup(){
  template=mock(StringRedisTemplate.class);values=mock(ValueOperations.class);data=new HashMap<>();
  when(template.opsForValue()).thenReturn(values);when(values.get(anyString())).thenAnswer(i->data.get(i.getArgument(0)));
  when(values.setIfAbsent(anyString(),anyString())).thenAnswer(i->data.putIfAbsent(i.getArgument(0),i.getArgument(1))==null);
  doAnswer(i->{data.put(i.getArgument(0),i.getArgument(1));return null;}).when(values).set(anyString(),anyString());
  doAnswer(i->{data.put(i.getArgument(0),i.getArgument(1));return null;}).when(values).set(anyString(),anyString(),any(Duration.class));
  a=store();b=store();
 }
 RedisReadStore store(){return new RedisReadStore(template,JsonMapper.builder().build(),new SimpleMeterRegistry(),"redis","test","lc:test");}
 Payload payload(){return new Payload(LocalDate.of(2026,12,1),Map.of("students",40L));}
 @Test void recordsDatesAndNumericMapsRoundTripAcrossInstances(){var calls=new AtomicInteger();var type=a.type(Payload.class);Payload first=a.get(List.of("branch",1),type,Duration.ofSeconds(20),()->{calls.incrementAndGet();return payload();});Payload second=b.get(List.of("branch",1),type,Duration.ofSeconds(20),()->{throw new AssertionError("must be Redis hit");});assertEquals(first,second);assertEquals(1,calls.get());verify(values).set(anyString(),anyString(),eq(Duration.ofSeconds(20)));}
 @Test void invalidationIsSharedBetweenInstances(){a.get("x",a.type(Payload.class),Duration.ofSeconds(20),this::payload);b.invalidate();var calls=new AtomicInteger();a.get("x",a.type(Payload.class),Duration.ofSeconds(20),()->{calls.incrementAndGet();return payload();});assertEquals(1,calls.get());}
 @Test void distinctIdentitiesNeverReuseData(){a.get("account1",a.type(Payload.class),Duration.ofSeconds(20),this::payload);var other=new Payload(LocalDate.now(),Map.of("students",2L));assertEquals(other,b.get("account2",b.type(Payload.class),Duration.ofSeconds(20),()->other));}
 @Test void redisFailureFallsBackAndBusinessErrorsDoNotRetry(){when(values.get(anyString())).thenThrow(new RedisConnectionFailureException("offline"));var calls=new AtomicInteger();assertEquals(payload(),a.get("x",a.type(Payload.class),Duration.ofSeconds(20),()->{calls.incrementAndGet();return payload();}));assertEquals(1,calls.get());assertThrows(IllegalStateException.class,()->a.get("x",a.type(Payload.class),Duration.ofSeconds(20),()->{throw new IllegalStateException("business failure");}));}
 @Test void loaderErrorsAndNullAreNotStored(){assertThrows(IllegalStateException.class,()->a.get("x",a.type(Payload.class),Duration.ofSeconds(20),()->{throw new IllegalStateException();}));assertNull(a.get("x",a.type(Payload.class),Duration.ofSeconds(20),()->null));verify(values,never()).set(anyString(),anyString(),any(Duration.class));}
}
