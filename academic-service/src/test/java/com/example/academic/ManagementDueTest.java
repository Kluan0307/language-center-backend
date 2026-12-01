package com.example.academic;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.academic.management.*;
import com.example.academic.common.BusinessTime;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
class ManagementDueTest {
 @Test void dueEventsRespectRolloutWindowAndDoNotRepeat(){
  var fixture=new ManagementWorkTest();fixture.setup();var db=fixture.db;var today=LocalDate.now(BusinessTime.ZONE);var since=today.minusDays(1);
  db.execute("CREATE TABLE management_notification_rollout(code varchar(40),enabled_at timestamp)");db.execute("CREATE TABLE management_event_outbox(source_key varchar(180))");db.update("INSERT INTO management_notification_rollout VALUES('due-events',?)",since.atStartOfDay());
  db.update("INSERT INTO school_classes VALUES(1,1,11,'ONGOING')");db.update("INSERT INTO enrollments VALUES(1,1,'CREATED',1)");db.update("INSERT INTO enrollment_periods VALUES(1,?,NULL)",since.minusDays(5));
  db.update("INSERT INTO class_sessions VALUES(1,1,11,'SCHEDULED',?),(2,1,11,'SCHEDULED',?),(3,1,11,'SCHEDULED',?)",today,since.minusDays(1),today.plusDays(1));
  db.update("INSERT INTO tuition VALUES(1,1,1,'UNPAID',?,100,0),(2,1,1,'UNPAID',?,100,0),(3,1,1,'PAID',?,100,100)",since,since.minusDays(1),since);
  var em=mock(EntityManager.class);var events=new ArrayList<ManagementEvent>();doAnswer(call->{var event=(ManagementEvent)call.getArgument(0);events.add(event);db.update("INSERT INTO management_event_outbox VALUES(?)",event.getSourceKey());return null;}).when(em).persist(any());
  var service=new ManagementDueService(new NamedParameterJdbcTemplate(db.getDataSource()),em);service.enqueue();service.enqueue();assertEquals(2,events.size());assertEquals(Set.of("ATTENDANCE_DUE","TUITION_OVERDUE"),new HashSet<>(events.stream().map(ManagementEvent::getKind).toList()));
 }
}
