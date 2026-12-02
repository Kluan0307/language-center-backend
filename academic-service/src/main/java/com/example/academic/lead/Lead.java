package com.example.academic.lead;

import com.example.academic.common.BaseEntity;
import com.example.academic.course.Course;
import com.example.academic.student.Student;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(
    name = "leads",
    indexes = @Index(name = "idx_lead_followup", columnList = "branch_id,status,next_contact_at"),
    uniqueConstraints = @UniqueConstraint(name = "uk_leads_phone", columnNames = "phone"))
@Getter
@Setter
public class Lead extends BaseEntity {
  @Version private long version;
  private LocalDateTime nextContactAt;
  private LocalDateTime updatedAt =
      LocalDateTime.now(com.example.academic.common.BusinessTime.ZONE);

  public enum FollowUp {
    OVERDUE,
    TODAY,
    UPCOMING,
    UNSCHEDULED
  }

  public boolean active() {
    return status != Status.CONVERTED && status != Status.LOST;
  }

  @Column(nullable = false)
  private String fullName;

  @Column(nullable = false)
  private String phone;

  private String email;
  private String source;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "interested_course_id")
  private Course interestedCourse;

  private String desiredLevel;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="preferred_class_id")
  private com.example.academic.schoolclass.SchoolClass preferredClass;
  @Column(length=500) private String preferredTime;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Status status = Status.NEW;

  @Column(columnDefinition = "longtext")
  private String note;

  @Column(nullable = false)
  private Long assignedTo;

  @Column(nullable = false)
  private String assignedToName;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "converted_student_id")
  private Student convertedStudent;

  @Column(nullable = false, updatable = false)
  private LocalDateTime createdAt =
      LocalDateTime.now(com.example.academic.common.BusinessTime.ZONE);

  private LocalDateTime lastContactedAt;

  @Column(nullable = false)
  private Long branchId;

  public enum Status {
    NEW,
    CONTACTED,
    CONSULTING,
    CONVERTED,
    LOST
  }
}
