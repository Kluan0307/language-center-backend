package com.example.academic.management;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.academic.common.BusinessTime;
@Service @RequiredArgsConstructor
public class ManagementDueService {
 private final NamedParameterJdbcTemplate jdbc;private final EntityManager em;
 /** New due dates since rollout only; old work remains in badges without inbox backfill. */
 @Transactional public void enqueue(){
  var enabled=jdbc.queryForList("SELECT enabled_at FROM management_notification_rollout WHERE code='due-events'",new MapSqlParameterSource(),java.sql.Timestamp.class);if(enabled.isEmpty())return;
  var p=new MapSqlParameterSource().addValue("since",enabled.getFirst().toLocalDateTime().toLocalDate()).addValue("today",LocalDate.now(BusinessTime.ZONE));
  var tuition=jdbc.queryForList("SELECT t.id,t.branch_id,t.due_date FROM tuition t WHERE t.due_date>=:since AND t.due_date<:today AND t.status<>'CANCELLED' AND t.paid_amount<t.amount AND NOT EXISTS(SELECT 1 FROM management_event_outbox e WHERE e.source_key=CONCAT('due:tuition:',t.id,':',t.due_date)) ORDER BY t.due_date,t.id LIMIT 200",p);
  for(var row:tuition){long id=((Number)row.get("id")).longValue();ManagementEvents.add(em,"due:tuition:"+id+":"+row.get("due_date"),"TUITION_OVERDUE",id,((Number)row.get("branch_id")).longValue(),"Có khoản học phí quá hạn cần theo dõi");}
  var sessions=jdbc.queryForList("SELECT s.id,c.branch_id,s.session_date FROM class_sessions s JOIN school_classes c ON c.id=s.class_id WHERE s.session_date>=:since AND s.session_date<=:today AND s.status='SCHEDULED' AND c.status<>'FINISHED' AND EXISTS(SELECT 1 FROM enrollments en JOIN enrollment_periods ep ON ep.enrollment_id=en.id WHERE en.class_id=c.id AND ep.active_from<=s.session_date AND (ep.active_until IS NULL OR ep.active_until>s.session_date)) AND NOT EXISTS(SELECT 1 FROM management_event_outbox e WHERE e.source_key=CONCAT('due:session:',s.id,':',s.session_date)) ORDER BY s.session_date,s.id LIMIT 200",p);
  for(var row:sessions){long id=((Number)row.get("id")).longValue();ManagementEvents.add(em,"due:session:"+id+":"+row.get("session_date"),"ATTENDANCE_DUE",id,((Number)row.get("branch_id")).longValue(),"Có buổi học đến ngày cần điểm danh");}
 }
}
