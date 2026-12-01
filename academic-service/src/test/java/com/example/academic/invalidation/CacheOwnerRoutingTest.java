package com.example.academic.invalidation;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
import java.util.*;import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;import org.springframework.data.redis.core.*;import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
class CacheOwnerRoutingTest {
 @Test @SuppressWarnings("unchecked") void emptyOwnersOnlyClearLocalCache(){var redis=mock(StringRedisTemplate.class);var local=new AtomicInteger();var invalidator=new CacheInvalidator(redis,List.of(local::incrementAndGet),new SimpleMeterRegistry(),"test:owners",List.of());invalidator.committed();assertEquals(1,local.get());assertFalse(invalidator.pending());verifyNoInteractions(redis);}
 @Test @SuppressWarnings("unchecked") void rotatesOnlyConfiguredOwner(){var redis=mock(StringRedisTemplate.class);var values=mock(ValueOperations.class);when(redis.opsForValue()).thenReturn(values);var invalidator=new CacheInvalidator(redis,List.of(),new SimpleMeterRegistry(),"test:owners",List.of(" finance-service ","finance-service"));invalidator.committed();verify(values).set(eq("test:owners:finance-service:generation"),anyString());verify(values,never()).set(eq("test:owners:academic-service:generation"),anyString());}
 @Test void rejectsUnknownOwner(){assertThrows(IllegalArgumentException.class,()->new CacheInvalidator(mock(StringRedisTemplate.class),List.of(),new SimpleMeterRegistry(),"test:owners",List.of("auth-service")));}
}
