package com.example.teaching.management;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;
import com.example.teaching.common.BusinessTime;
/** Must run inside the source business transaction. Rollback removes the event too. */
public final class ManagementEvents {
 private ManagementEvents(){}
 public static void add(EntityManager em,String source,String kind,Long resource,Long branch,String title){
  add(em,source,kind,resource.toString(),branch,title);
 }
 public static void add(EntityManager em,String source,String kind,String resource,Long branch,String title){
  String id=UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8)).toString();
  if(em.find(ManagementEvent.class,id)!=null)return;
  var event=new ManagementEvent();event.setId(id);event.setSourceKey(source);event.setKind(kind);event.setResourceId(resource);event.setBranchId(branch);event.setTitle(title);event.setOccurredAt(LocalDateTime.now(BusinessTime.ZONE));em.persist(event);
 }
}
