package com.example.teaching.management;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
@Entity @Table(name="management_event_outbox",uniqueConstraints=@UniqueConstraint(name="uk_management_event_source",columnNames="source_key")) @Getter @Setter
public class ManagementEvent {
 @Id @Column(length=36) private String id;
 @Column(nullable=false,length=180) private String sourceKey;
 @Column(nullable=false,length=40) private String kind;
 @Column(nullable=false,length=80) private String resourceId;
 private Long branchId;
 @Column(nullable=false,length=160) private String title;
 @Column(nullable=false) private LocalDateTime occurredAt;
 @Column(nullable=false,length=12) private String status="PENDING";
 private LocalDateTime deliveredAt;
}
