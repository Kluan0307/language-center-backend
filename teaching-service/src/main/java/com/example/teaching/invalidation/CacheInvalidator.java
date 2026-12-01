package com.example.teaching.invalidation;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import io.micrometer.core.instrument.MeterRegistry;

/** Conservative invalidation of both report owners after committed writes, including jobs/IPN. */
public final class CacheInvalidator {
 private static final java.util.Set<String> ALLOWED_OWNERS=java.util.Set.of("academic-service","finance-service");
 private final StringRedisTemplate redis;private final List<LocalReadCache> local;private final MeterRegistry metrics;private final String namespace;private final List<String> owners;
 private final AtomicBoolean pending=new AtomicBoolean(),publishing=new AtomicBoolean();
 public CacheInvalidator(StringRedisTemplate redis,List<LocalReadCache> local,MeterRegistry metrics,String namespace){this(redis,local,metrics,namespace,List.of("academic-service","finance-service"));}
 public CacheInvalidator(StringRedisTemplate redis,List<LocalReadCache> local,MeterRegistry metrics,String namespace,List<String> owners){
  if(!namespace.matches("[a-zA-Z0-9:_-]{1,80}"))throw new IllegalArgumentException("Invalid cache namespace");
  var normalized=owners.stream().map(String::trim).filter(v->!v.isEmpty()).distinct().toList();
  if(!ALLOWED_OWNERS.containsAll(normalized))throw new IllegalArgumentException("Invalid cache owner");
  this.redis=redis;this.local=List.copyOf(local);this.metrics=metrics;this.namespace=namespace;this.owners=normalized;
 }
 public void committed(){local.forEach(LocalReadCache::invalidateLocal);if(owners.isEmpty())return;pending.set(true);retry();}
 @Scheduled(fixedDelayString="${app.cache-invalidation.retry-ms:5000}",initialDelayString="${app.cache-invalidation.retry-ms:5000}")
 public void retry(){
  if(!pending.get()||!publishing.compareAndSet(false,true))return;
  try{for(int i=0;i<2&&pending.getAndSet(false);i++){
   try{for(String service:owners)redis.opsForValue().set(namespace+":"+service+":generation",UUID.randomUUID().toString());metrics.counter("read.cache.invalidations").increment();}
   catch(RuntimeException e){pending.set(true);metrics.counter("read.cache.invalidation.errors").increment();break;}
  }}finally{publishing.set(false);}
 }
 public boolean pending(){return pending.get();}
}
