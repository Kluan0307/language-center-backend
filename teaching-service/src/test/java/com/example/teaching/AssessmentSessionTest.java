package com.example.teaching;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.example.teaching.common.ApiException;
import com.example.teaching.common.RemoteApi;
import com.example.teaching.integration.AcademicDirectory;
import com.example.teaching.security.BranchScope;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class AssessmentSessionTest {
  @Test
  void refusesCancelledAndOtherClassSessions() {
    var api = mock(RemoteApi.class);
    var directory = new AcademicDirectory(api, mock(BranchScope.class));
    var date = LocalDate.of(2026, 12, 8);
    when(api.get(endsWith("/42"), eq(AcademicDirectory.ClassSession.class)))
        .thenReturn(new AcademicDirectory.ClassSession(9L, date, "CANCELLED"),
            new AcademicDirectory.ClassSession(10L, date, "SCHEDULED"),
            new AcademicDirectory.ClassSession(9L, date, "SCHEDULED"));
    assertThrows(ApiException.class, () -> directory.assessmentDate(9L, 42L));
    assertThrows(ApiException.class, () -> directory.assessmentDate(9L, 42L));
    assertEquals(date, directory.assessmentDate(9L, 42L));
  }
}
