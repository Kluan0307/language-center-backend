package com.example.academic.performance;
import static org.junit.jupiter.api.Assertions.*;
import java.time.*;import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.*;import java.nio.file.*;
import org.junit.jupiter.api.*;import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.*;import org.springframework.data.redis.connection.lettuce.*;import org.springframework.data.redis.core.*;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;import tools.jackson.databind.json.JsonMapper;
@EnabledIfEnvironmentVariable(named="RDS7_REDIS_PORT",matches="[0-9]+")
class RedisResilienceTest {
 public record Value(int count){}
 LettuceConnectionFactory factory;StringRedisTemplate redis;RedisReadStore store,peer;String namespace;SimpleMeterRegistry metrics;
 @BeforeEach void setup(){
  var config=new RedisStandaloneConfiguration("127.0.0.1",Integer.parseInt(System.getenv("RDS7_REDIS_PORT")));config.setPassword(System.getenv("RDS7_REDIS_PASSWORD"));
  var options=io.lettuce.core.ClientOptions.builder().socketOptions(io.lettuce.core.SocketOptions.builder().connectTimeout(Duration.ofMillis(300)).build()).build();
  factory=new LettuceConnectionFactory(config,LettuceClientConfiguration.builder().commandTimeout(Duration.ofMillis(300)).clientOptions(options).build());factory.afterPropertiesSet();factory.start();
  redis=new StringRedisTemplate(factory);namespace="lc:rds7:"+UUID.randomUUID();metrics=new SimpleMeterRegistry();store=new RedisReadStore(redis,JsonMapper.builder().build(),metrics,"redis","academic-service",namespace);peer=new RedisReadStore(redis,JsonMapper.builder().build(),metrics,"redis","academic-service",namespace);
 }
 @AfterEach void cleanup(){factory.destroy();metrics.close();}
 Value get(String key,java.util.function.Supplier<Value> loader){return store.get(key,store.type(Value.class),Duration.ofSeconds(20),loader);}
 @Test void concurrentColdMissesComputeOncePerProcess()throws Exception{
  var calls=new AtomicInteger();var start=new CountDownLatch(1);
  try(var pool=Executors.newFixedThreadPool(32)){var futures=new ArrayList<Future<Value>>();for(int i=0;i<32;i++)futures.add(pool.submit(()->{assertTrue(start.await(10,TimeUnit.SECONDS));return get("same",()->{calls.incrementAndGet();try{Thread.sleep(50);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}return new Value(7);});}));start.countDown();for(var f:futures)assertEquals(new Value(7),f.get(15,TimeUnit.SECONDS));assertEquals(1,calls.get());}
 }
 @Test void lateOldLoadCannotPoisonNewGeneration()throws Exception{
  var loading=new CountDownLatch(1);var release=new CountDownLatch(1);
  try(var pool=Executors.newSingleThreadExecutor()){
   var old=pool.submit(()->get("race",()->{loading.countDown();try{assertTrue(release.await(10,TimeUnit.SECONDS));}catch(InterruptedException e){throw new RuntimeException(e);}return new Value(1);}));
   try{assertTrue(loading.await(10,TimeUnit.SECONDS));peer.invalidate();assertEquals(new Value(2),peer.get("race",peer.type(Value.class),Duration.ofSeconds(20),()->new Value(2)));}finally{release.countDown();}
   assertEquals(new Value(1),old.get(10,TimeUnit.SECONDS));assertEquals(new Value(2),get("race",()->{throw new AssertionError("Old loader overwrote current generation");}));
  }
 }
 @Test void loaderExceptionIsNeitherRetriedNorCached(){var calls=new AtomicInteger();assertThrows(IllegalStateException.class,()->get("business-failure",()->{calls.incrementAndGet();throw new IllegalStateException("business");}));assertEquals(1,calls.get());assertEquals(new Value(2),get("business-failure",()->new Value(2)));}
 @Test void expiryReloadsAndNullIsNotCached()throws Exception{
  store.get("short",store.type(Value.class),Duration.ofMillis(100),()->new Value(1));Thread.sleep(160);assertEquals(new Value(2),store.get("short",store.type(Value.class),Duration.ofSeconds(20),()->new Value(2)));
  assertNull(get("null",()->null));assertEquals(new Value(3),get("null",()->new Value(3)));
 }
 @Test void separateIdentitiesAndServicesDoNotShareValues(){
  assertEquals(new Value(1),get("account:1:branch:1",()->new Value(1)));assertEquals(new Value(2),get("account:2:branch:1",()->new Value(2)));assertEquals(new Value(3),get("account:1:branch:2",()->new Value(3)));
  var other=new RedisReadStore(redis,JsonMapper.builder().build(),metrics,"redis","other-service",namespace);assertEquals(new Value(4),other.get("account:1:branch:1",other.type(Value.class),Duration.ofSeconds(20),()->new Value(4)));
 }
 @Test void actualRedisStopCommitAndRestartRecoverInSameProcess()throws Exception{
  var coord=Path.of(System.getenv("RDS7_COORD"),"academic");Files.createDirectories(coord);
  var ds=new org.springframework.jdbc.datasource.DriverManagerDataSource("jdbc:h2:mem:"+UUID.randomUUID()+";DB_CLOSE_DELAY=-1","sa","");var db=new org.springframework.jdbc.core.JdbcTemplate(ds);db.execute("CREATE TABLE business(id int)");db.update("INSERT INTO business VALUES(1)");
  assertEquals(new Value(1),get("outage",()->new Value(db.queryForObject("SELECT COUNT(*) FROM business",Integer.class))));
  Files.writeString(coord.resolve("stop.request"),"ready");await(coord.resolve("stop.ready"));
  var invalidator=new com.example.academic.invalidation.CacheInvalidator(redis,List.of(),metrics,namespace);var beans=new org.springframework.beans.factory.support.StaticListableBeanFactory();beans.addBean("invalidator",invalidator);var manager=new org.springframework.jdbc.datasource.DataSourceTransactionManager(ds);com.example.academic.invalidation.CacheInvalidationConfiguration.cacheCommitListener(beans.getBeanProvider(com.example.academic.invalidation.CacheInvalidator.class)).postProcessAfterInitialization(manager,"tx");
  new org.springframework.transaction.support.TransactionTemplate(manager).executeWithoutResult(status->db.update("INSERT INTO business VALUES(2)"));assertTrue(invalidator.pending());assertEquals(2,db.queryForObject("SELECT COUNT(*) FROM business",Integer.class));
  var calls=new AtomicInteger();for(int i=0;i<2;i++)assertEquals(new Value(2),get("outage",()->{calls.incrementAndGet();return new Value(db.queryForObject("SELECT COUNT(*) FROM business",Integer.class));}));assertEquals(2,calls.get());
  Files.writeString(coord.resolve("start.request"),"ready");await(coord.resolve("start.ready"));
  long until=System.nanoTime()+Duration.ofSeconds(15).toNanos();do{invalidator.retry();if(!invalidator.pending())break;Thread.sleep(200);}while(System.nanoTime()<until);assertFalse(invalidator.pending());
  Thread.sleep(5200);assertEquals(new Value(2),get("outage",()->new Value(2)));assertEquals(new Value(2),get("outage",()->{throw new AssertionError("Cache did not recover");}));assertTrue(metrics.counter("read.redis.errors").count()>0);
 }
 @Test void corruptJsonFallsBackToCurrentDatabaseValue(){
  assertEquals(new Value(1),get("corrupt",()->new Value(1)));var keys=redis.keys(namespace+":academic-service:*:*");assertNotNull(keys);assertEquals(1,keys.size());redis.opsForValue().set(keys.iterator().next(),"invalid-json",Duration.ofSeconds(20));var calls=new AtomicInteger();
  for(int i=0;i<2;i++)assertEquals(new Value(2),get("corrupt",()->{calls.incrementAndGet();return new Value(2);}));assertEquals(2,calls.get());assertEquals(1,metrics.counter("read.redis.errors").count());
 }
 @Test void slowRedisCommandsTimeOutAndBypassCache()throws Exception{
  get("slow",()->new Value(1));redis.execute((org.springframework.data.redis.core.RedisCallback<Object>)c->c.execute("CLIENT","PAUSE".getBytes(java.nio.charset.StandardCharsets.UTF_8),"1200".getBytes(java.nio.charset.StandardCharsets.UTF_8),"ALL".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
  try{assertEquals(new Value(2),get("slow",()->new Value(2)));assertTrue(metrics.counter("read.redis.errors").count()>0);assertEquals(new Value(3),get("slow",()->new Value(3)));}finally{Thread.sleep(1400);}
 }
 void await(Path file)throws Exception{long until=System.nanoTime()+Duration.ofSeconds(35).toNanos();while(!Files.exists(file)&&System.nanoTime()<until)Thread.sleep(100);assertTrue(Files.exists(file),"Missing coordinator acknowledgement: "+file.getFileName());}
}
