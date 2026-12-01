package com.example.academic.performance;

import com.example.academic.security.*;
import com.example.academic.common.*;
import com.github.benmanes.caffeine.cache.*;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Bounded process-local read cache. Authorization is re-evaluated before every lookup. */
@Component
public class ReadCache implements com.example.academic.invalidation.LocalReadCache {
  private final boolean enabled;
  private final BranchScope scope;
  private long reportSeconds;
  private RedisReadStore redis;
  @org.springframework.beans.factory.annotation.Autowired(required=false)
  public void redisStore(RedisReadStore store){this.redis=store;}
  private boolean useRedis(){return redis!=null&&redis.selected();}
  private final Cache<Object,Object> reports;
  private final Cache<Object,Object> reference;
  private final Cache<Object,Object> publicCatalog=Caffeine.newBuilder().maximumSize(256).expireAfterWrite(Duration.ofSeconds(30)).build();
  private final java.util.concurrent.atomic.AtomicLong generation=new java.util.concurrent.atomic.AtomicLong();
  public ReadCache(BranchScope scope, MeterRegistry metrics,
      @Value("${app.read-cache.enabled:true}") boolean enabled,
      @Value("${app.read-cache.report-ttl-seconds:20}") long seconds,
      @Value("${app.read-cache.maximum-size:512}") long maximumSize) {
    if(seconds<1 || seconds>60 || maximumSize<1 || maximumSize>10000)
      throw new IllegalArgumentException("Invalid read cache limits");
    this.scope=scope; this.enabled=enabled;reportSeconds=seconds;
    reports=Caffeine.newBuilder().maximumSize(maximumSize).expireAfterWrite(Duration.ofSeconds(seconds)).recordStats().build();
    reference=Caffeine.newBuilder().maximumSize(64).expireAfterWrite(Duration.ofMinutes(5)).recordStats().build();
    io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics.monitor(metrics,reports,"read-reports");
    io.micrometer.core.instrument.binder.cache.CaffeineCacheMetrics.monitor(metrics,reference,"read-reference");
  }
  private record Key(long generation,Long account,Role role,Long active,List<Long> memberships,List<Long> selected,LocalDate day,String kind,List<?> filters) {}
  @SuppressWarnings("unchecked")
  public <T> T scoped(String kind,Long branch,boolean allAssigned,List<?> filters,Supplier<T> loader) {
    var user=Users.current();
    if(user.role()!=Role.SUPER_ADMIN && user.role()!=Role.ADMIN
        && !(kind.equals("overview") && user.role()==Role.STAFF)) throw ApiException.forbidden();
    var selected=scope.selection(branch,allAssigned);
    var key=new Key(useRedis()?0:generation.get(),user.accountId(),user.role(),user.branchId(),user.branchIds().stream().sorted().toList(),
        selected==null?null:selected.stream().sorted().toList(),LocalDate.now(BusinessTime.ZONE),kind,
        Collections.unmodifiableList(new ArrayList<>(filters)));
    if(enabled&&useRedis()){Class<?> type=switch(kind){case "overview"->com.example.academic.stats.StatsDto.Response.class;case "admissions","training"->com.example.academic.stats.PeriodReportService.Report.class;case "branches"->com.example.academic.stats.PeriodReportService.BranchReport.class;default->throw new IllegalArgumentException("Unknown report cache");};return redis.get(key,redis.type(type),Duration.ofSeconds(reportSeconds),loader);}
    return enabled?(T)reports.get(key,k->loader.get()):loader.get();
  }
  @SuppressWarnings("unchecked")
  public <T> T reference(String kind,Supplier<T> loader) {
    if(enabled&&useRedis()){if(!kind.equals("classification-catalog"))throw new IllegalArgumentException("Unknown catalog");return redis.get(kind,redis.type(com.example.academic.course.CourseClassificationService.Catalog.class),Duration.ofMinutes(5),loader);}
    return enabled?(T)reference.get(List.of(generation.get(),kind),k->loader.get()):loader.get();
  }
  @SuppressWarnings("unchecked")
  public <T> T publicCatalog(List<?> filters,Supplier<T> loader){
    var key=Arrays.asList(generation.get(),Collections.unmodifiableList(new ArrayList<>(filters)));
    if(enabled&&useRedis()){var type=switch(String.valueOf(filters.getFirst())){case "audiences"->redis.listType(com.example.academic.course.CourseClassificationView.Audience.class);case "list"->redis.type(com.example.academic.website.WebsiteDto.Page.class);case "detail"->redis.type(com.example.academic.website.WebsiteDto.Item.class);default->throw new IllegalArgumentException("Unknown public catalog");};return redis.get(filters,type,Duration.ofSeconds(30),loader);}
    return enabled?(T)publicCatalog.get(key,k->loader.get()):loader.get();
  }
  public void invalidate(){if(redis!=null)redis.invalidate();invalidateLocal();}
  @Override public void invalidateLocal(){generation.incrementAndGet();reports.invalidateAll();reference.invalidateAll();publicCatalog.invalidateAll();}
}
