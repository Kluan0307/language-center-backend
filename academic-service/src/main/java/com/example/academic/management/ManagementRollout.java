package com.example.academic.management;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="management_notification_rollout")
public class ManagementRollout {
 @Id @Column(length=40) private String code;
 @Column(nullable=false) private LocalDateTime enabledAt;
}
