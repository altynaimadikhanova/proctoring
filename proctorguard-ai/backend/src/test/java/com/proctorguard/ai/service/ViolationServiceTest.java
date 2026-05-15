package com.proctorguard.ai.service;

import com.proctorguard.ai.dto.ViolationCreateRequest;
import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.enums.SessionStatus;
import com.proctorguard.ai.enums.ViolationSeverity;
import com.proctorguard.ai.enums.ViolationType;
import com.proctorguard.ai.repository.ExamSessionRepository;
import com.proctorguard.ai.repository.ViolationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ViolationServiceTest {
    @Mock private ViolationRepository violationRepository;
    @Mock private ExamSessionRepository examSessionRepository;
    @Mock private CurrentUserService currentUserService;
    @Mock private CheatingScoreService cheatingScoreService;
    @Mock private AuditLogService auditLogService;
    @InjectMocks private ViolationService violationService;

    @Test
    void shouldCreateViolationAndIncreaseScore() {
        User student = User.builder().id(1L).role(Role.STUDENT).build();
        ExamSession session = ExamSession.builder()
                .id(2L)
                .student(student)
                .exam(Exam.builder().id(3L).teacher(User.builder().id(10L).build()).build())
                .status(SessionStatus.IN_PROGRESS)
                .cheatingScore(10)
                .build();
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(2L)).thenReturn(Optional.of(session));
        when(violationRepository.save(any(Violation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(cheatingScoreService.nextScore(10, ViolationSeverity.HIGH)).thenReturn(30);
        when(cheatingScoreService.riskLevel(30)).thenReturn("NORMAL");
        when(violationRepository.countBySessionAndSeverity(session, ViolationSeverity.HIGH)).thenReturn(1L);

        var result = violationService.create(new ViolationCreateRequest(
                2L, ViolationType.DEVTOOLS_ATTEMPT, "attempted dev tools", null, ViolationSeverity.HIGH
        ));

        assertEquals(30, result.get("cheatingScore"));
    }
}
