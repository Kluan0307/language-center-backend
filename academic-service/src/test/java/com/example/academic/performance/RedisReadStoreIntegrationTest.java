package com.example.academic.performance;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import static org.junit.jupiter.api.Assertions.*;
import java.time.*;import java.util.*;import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
@EnabledIfEnvironmentVariable(named="REDIS_IT_PORT",matches="[0-9]+")
class RedisReadStoreIntegrationTest {
 public record Value(LocalDate date,Map<String,Long> metrics){}
 @Test void committedDatabaseWriteInvalidatesBothCacheOwnersButRollbackDoesNot(){
  var config=new RedisStandaloneConfiguration("127.0.0.1",Integer.parseInt(System.getenv("REDIS_IT_PORT")));config.setPassword(System.getenv("REDIS_IT_PASSWORD"));var factory=new LettuceConnectionFactory(config);
  try{factory.afterPropertiesSet();factory.start();var redis=new StringRedisTemplate(factory);var namespace="lc:commit-it:"+UUID.randomUUID();var metrics=new SimpleMeterRegistry();var mapper=JsonMapper.builder().build();
   var academic=new RedisReadStore(redis,mapper,metrics,"redis","academic-service",namespace);var finance=new RedisReadStore(redis,mapper,metrics,"redis","finance-service",namespace);var value=new Value(LocalDate.now(),Map.of("count",1L));academic.get("key",academic.type(Value.class),Duration.ofSeconds(20),()->value);finance.get("key",finance.type(Value.class),Duration.ofSeconds(20),()->value);
   var ds=new org.springframework.jdbc.datasource.DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID()+";DB_CLOSE_DELAY=-1","sa","");var db=new org.springframework.jdbc.core.JdbcTemplate(ds);db.execute("CREATE TABLE business(id int)");var invalidator=new com.example.academic.invalidation.CacheInvalidator(redis,List.of(),metrics,namespace);var beans=new org.springframework.beans.factory.support.StaticListableBeanFactory();beans.addBean("invalidator",invalidator);var manager=new org.springframework.jdbc.datasource.DataSourceTransactionManager(ds);com.example.academic.invalidation.CacheInvalidationConfiguration.cacheCommitListener(beans.getBeanProvider(com.example.academic.invalidation.CacheInvalidator.class)).postProcessAfterInitialization(manager,"tx");var tx=new org.springframework.transaction.support.TransactionTemplate(manager);
   tx.executeWithoutResult(status->{db.update("INSERT INTO business VALUES(1)");status.setRollbackOnly();});assertEquals(value,academic.get("key",academic.type(Value.class),Duration.ofSeconds(20),()->{throw new AssertionError("rollback invalidated cache");}));
   tx.executeWithoutResult(status->db.update("INSERT INTO business VALUES(2)"));var calls=new AtomicInteger();academic.get("key",academic.type(Value.class),Duration.ofSeconds(20),()->{calls.incrementAndGet();return value;});finance.get("key",finance.type(Value.class),Duration.ofSeconds(20),()->{calls.incrementAndGet();return value;});assertEquals(2,calls.get());assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM business",Integer.class));
  }finally{factory.destroy();}
 }
 @Test void unavailableRedisConnectionFallsBackWithoutFailingBusinessRead(){
  var options=io.lettuce.core.ClientOptions.builder().socketOptions(io.lettuce.core.SocketOptions.builder().connectTimeout(Duration.ofMillis(200)).build()).build();
  var client=LettuceClientConfiguration.builder().commandTimeout(Duration.ofMillis(200)).clientOptions(options).build();
  var factory=new LettuceConnectionFactory(new RedisStandaloneConfiguration("127.0.0.1",1),client);
  try{factory.afterPropertiesSet();factory.start();var store=new RedisReadStore(new StringRedisTemplate(factory),JsonMapper.builder().build(),new SimpleMeterRegistry(),"redis","academic","lc:offline");var calls=new AtomicInteger();var value=new Value(LocalDate.now(),Map.of("count",1L));
   for(int i=0;i<2;i++)assertEquals(value,store.get("key",store.type(Value.class),Duration.ofSeconds(20),()->{calls.incrementAndGet();return value;}));assertEquals(2,calls.get());
  }finally{factory.destroy();}
 }
 @Test void realRedisSharesJsonAndInvalidationBetweenClients(){
  var config=new RedisStandaloneConfiguration("127.0.0.1",Integer.parseInt(System.getenv("REDIS_IT_PORT")));config.setPassword(System.getenv("REDIS_IT_PASSWORD"));
  var first=new LettuceConnectionFactory(config);var second=new LettuceConnectionFactory(config);
  try{
   first.afterPropertiesSet();first.start();second.afterPropertiesSet();second.start();
   var namespace="lc:integration:"+UUID.randomUUID();var a=new RedisReadStore(new StringRedisTemplate(first),JsonMapper.builder().build(),new SimpleMeterRegistry(),"redis","academic",namespace);var b=new RedisReadStore(new StringRedisTemplate(second),JsonMapper.builder().build(),new SimpleMeterRegistry(),"redis","academic",namespace);
   var value=new Value(LocalDate.of(2026,12,1),Map.of("count",43L));var calls=new AtomicInteger();
   assertEquals(value,a.get("key",a.type(Value.class),Duration.ofSeconds(20),()->value));
   assertEquals(value,b.get("key",b.type(Value.class),Duration.ofSeconds(20),()->{throw new AssertionError("Cross-client cache miss");}));
   b.invalidate();assertEquals(value,a.get("key",a.type(Value.class),Duration.ofSeconds(20),()->{calls.incrementAndGet();return value;}));assertEquals(1,calls.get());
  }finally{first.destroy();second.destroy();}
 }
}
