package com.proctorguard.ai.service;

import com.proctorguard.ai.dto.ViolationCreateRequest;
import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.enums.SessionStatus;
import com.proctorguard.ai.repository.ExamSessionRepository;
import com.proctorguard.ai.repository.ViolationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ViolationService {
    private final ViolationRepository violationRepository;
    private final ExamSessionRepository examSessionRepository;
    private final CurrentUserService currentUserService;
    private final CheatingScoreService cheatingScoreService;
    private final AuditLogService auditLogService;

    @Transactional
    public Map<String, Object> create(ViolationCreateRequest request) {
        User current = currentUserService.getCurrentUser();
        ExamSession session = examSessionRepository.findById(request.sessionId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Session not found"));

        if (current.getRole() == Role.STUDENT && !session.getStudent().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your session");
        }
        if (current.getRole() == Role.TEACHER && !session.getExam().getTeacher().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your student session");
        }

        Violation violation = Violation.builder()
                .session(session)
                .user(current)
                .violationType(request.violationType())
                .description(request.description())
                .timestamp(LocalDateTime.now())
                .screenshotUrl(request.screenshotUrl())
                .severity(request.severity())
                .build();
        violationRepository.save(violation);

        int updatedScore = cheatingScoreService.nextScore(session.getCheatingScore(), request.severity());
        session.setCheatingScore(updatedScore);

        long highCount = violationRepository.countBySessionAndSeverity(session, com.proctorguard.ai.enums.ViolationSeverity.HIGH);
        if (highCount >= 3) {
            session.setStatus(SessionStatus.LOCKED);
        }
        examSessionRepository.save(session);
        auditLogService.log(current, "VIOLATION_CREATED", "Violation " + request.violationType() + " in session " + session.getId());

        return Map.of(
                "violation", violation,
                "cheatingScore", updatedScore,
                "riskLevel", cheatingScoreService.riskLevel(updatedScore),
                "sessionStatus", session.getStatus()
        );
    }

    public List<Violation> bySession(Long sessionId) {
        User current = currentUserService.getCurrentUser();
        ExamSession session = examSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Session not found"));

        if (current.getRole() == Role.STUDENT && !session.getStudent().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your session");
        }
        if (current.getRole() == Role.TEACHER && !session.getExam().getTeacher().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your student session");
        }
        return violationRepository.findBySessionOrderByTimestampAsc(session);
    }
}
