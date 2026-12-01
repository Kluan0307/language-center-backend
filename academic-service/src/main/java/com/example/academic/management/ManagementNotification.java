package com.example.academic.management;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
@Entity @Table(name="management_notifications",uniqueConstraints=@UniqueConstraint(name="uk_management_recipient",columnNames={"event_id","account_id"})) @Getter @Setter
public class ManagementNotification {
 @Id @Column(length=36) private String id;
 @Column(nullable=false,length=36) private String eventId;
 @Column(nullable=false) private Long accountId;
 private Long branchId;
 @Column(nullable=false,length=40) private String kind;
 @Column(nullable=false,length=80) private String resourceId;
 @Column(nullable=false,length=160) private String title;
 @Column(nullable=false) private LocalDateTime createdAt;
 private LocalDateTime readAt;
}
