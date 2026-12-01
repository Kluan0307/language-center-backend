package com.example.academic.performance;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;
import io.micrometer.core.instrument.MeterRegistry;

/** JSON values with explicit caller-owned types. Redis failures bypass cache, never authorization. */
@Component
public class RedisReadStore {
 private final StringRedisTemplate redis;private final JsonMapper json;private final MeterRegistry metrics;private final String prefix;private final boolean selected;
 private final AtomicLong retryAfter=new AtomicLong();private final Object[] locks=new Object[64];
 public RedisReadStore(StringRedisTemplate redis,JsonMapper json,MeterRegistry metrics,
   @Value("${app.read-cache.provider:caffeine}") String provider,
   @Value("${spring.application.name:academic-service}") String service,
   @Value("${app.read-cache.namespace:lc:read:v1}") String namespace){
  if(!java.util.Set.of("redis","caffeine").contains(provider))throw new IllegalArgumentException("Unknown cache provider");
  if(!namespace.matches("[a-zA-Z0-9:_-]{1,80}"))throw new IllegalArgumentException("Invalid cache namespace");
  this.redis=redis;this.json=json.rebuild().disable(tools.jackson.databind.cfg.DateTimeFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE).disable(tools.jackson.databind.cfg.DateTimeFeature.WRITE_DATES_WITH_CONTEXT_TIME_ZONE).build();this.metrics=metrics;prefix=namespace+":"+service+":";selected=provider.equals("redis");
  java.util.Arrays.setAll(locks,i->new Object());
 }
 public boolean selected(){return selected;}
 private void failure(){retryAfter.set(System.nanoTime()+Duration.ofSeconds(5).toNanos());metrics.counter("read.redis.errors").increment();}
 private String epoch(){String key=prefix+"generation";String value=redis.opsForValue().get(key);if(value==null){redis.opsForValue().setIfAbsent(key,UUID.randomUUID().toString());value=redis.opsForValue().get(key);}if(value==null)throw new IllegalStateException("No Redis generation");return value;}
 private String hash(Object key){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsString(key).getBytes(StandardCharsets.UTF_8)));}catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
 public <T> T get(Object identity,JavaType type,Duration ttl,Supplier<T> loader){
  long deadline=retryAfter.get();
  if(deadline!=0 && System.nanoTime()-deadline<0){metrics.counter("read.redis.bypass").increment();return loader.get();}
  String key;try{key=prefix+epoch()+":"+hash(identity);}catch(RuntimeException e){failure();return loader.get();}
  // Hot cache hits do not take the per-key miss lock.
  try{String raw=redis.opsForValue().get(key);if(raw!=null){T value=json.readValue(raw,type);if(value!=null){metrics.counter("read.redis.hits").increment();return value;}}}
  catch(RuntimeException e){failure();return loader.get();}
  synchronized(locks[Math.floorMod(key.hashCode(),locks.length)]){
   try{String raw=redis.opsForValue().get(key);if(raw!=null){T value=json.readValue(raw,type);if(value!=null){metrics.counter("read.redis.hits").increment();return value;}}}
   catch(RuntimeException e){failure();return loader.get();}
   metrics.counter("read.redis.misses").increment();
   T value=loader.get(); // Exceptions from the business loader must propagate, not retry or cache.
   if(value!=null)try{redis.opsForValue().set(key,json.writeValueAsString(value),ttl);}catch(RuntimeException e){failure();}
   return value;
  }
 }
 public JavaType type(Class<?> type){return json.constructType(type);}
 public JavaType listType(Class<?> element){return json.getTypeFactory().constructCollectionType(java.util.List.class,element);}
 public void invalidate(){if(selected)try{redis.opsForValue().set(prefix+"generation",UUID.randomUUID().toString());retryAfter.set(0);}catch(RuntimeException e){failure();}}
}
