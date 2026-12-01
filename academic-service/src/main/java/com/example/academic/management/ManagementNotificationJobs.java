package com.example.academic.management;
import lombok.RequiredArgsConstructor;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.*;
@Configuration @EnableScheduling @RequiredArgsConstructor
@ConditionalOnProperty(name="management.notifications.jobs.enabled",havingValue="true",matchIfMissing=true)
public class ManagementNotificationJobs {
 private static final Logger LOG=LoggerFactory.getLogger(ManagementNotificationJobs.class);
 private final JdbcTemplate jdbc;private final ManagementInboxService service;private final ManagementDueService due;
 @org.springframework.beans.factory.annotation.Value("${management.notifications.due.enabled:true}") private boolean dueEnabled;
 @Scheduled(fixedDelay=60000,initialDelay=30000) public void enqueueDue(){if(dueEnabled)due.enqueue();}
 @Scheduled(fixedDelay=5000,initialDelay=30000) public void run(){
  for(String id:jdbc.queryForList("SELECT id FROM management_event_outbox WHERE status='PENDING' ORDER BY occurred_at,id LIMIT 50",String.class))try{service.deliver(id);}catch(RuntimeException e){LOG.warn("Management delivery deferred: {}",id);}
 }
}
