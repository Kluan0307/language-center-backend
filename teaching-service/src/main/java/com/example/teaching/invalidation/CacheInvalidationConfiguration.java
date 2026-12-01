package com.example.teaching.invalidation;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.*;
import io.micrometer.core.instrument.MeterRegistry;

@Configuration(proxyBeanMethods=false) @EnableScheduling
@ConditionalOnProperty(name="app.cache-invalidation.transaction-enabled",havingValue="true")
public class CacheInvalidationConfiguration {
 @Bean CacheInvalidator cacheInvalidator(StringRedisTemplate redis,ObjectProvider<LocalReadCache> local,MeterRegistry metrics,
   @Value("${app.read-cache.namespace:lc:read:v1}") String namespace,
   @Value("${app.cache-invalidation.owners:academic-service,finance-service}") String owners){return new CacheInvalidator(redis,local.orderedStream().toList(),metrics,namespace,java.util.Arrays.stream(owners.split(",",-1)).toList());}
 @Bean public static BeanPostProcessor cacheCommitListener(ObjectProvider<CacheInvalidator> invalidator){
  return new BeanPostProcessor(){@Override public Object postProcessAfterInitialization(Object bean,String name){
   if(bean instanceof ConfigurableTransactionManager manager){
    var listeners=new ArrayList<>(manager.getTransactionExecutionListeners());
    listeners.add(new TransactionExecutionListener(){@Override public void afterCommit(TransactionExecution execution,Throwable failure){
     if(failure==null&&execution.isNewTransaction()&&!execution.isReadOnly()){
      try{invalidator.getObject().committed();}
      catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(CacheInvalidationConfiguration.class).warn("Post-commit cache invalidation unavailable: {}",e.getClass().getSimpleName());}
     }
    }});
    manager.setTransactionExecutionListeners(listeners);
   }
   return bean;
  }};
 }
}
