package com.proctorguard.ai.service;

import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.enums.SessionStatus;
import com.proctorguard.ai.repository.ExamRepository;
import com.proctorguard.ai.repository.ExamSessionRepository;
import com.proctorguard.ai.repository.ViolationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.FORBIDDEN;

@Service
@RequiredArgsConstructor
public class TeacherDashboardService {
    private final CurrentUserService currentUserService;
    private final ExamRepository examRepository;
    private final ExamSessionRepository examSessionRepository;
    private final ViolationRepository violationRepository;

    public Map<String, Object> dashboard() {
        User current = currentUserService.getCurrentUser();
        if (current.getRole() == Role.STUDENT) {
            throw new ResponseStatusException(FORBIDDEN, "Only teacher/admin allowed");
        }

        List<Exam> exams = current.getRole() == Role.TEACHER
                ? examRepository.findByTeacher(current)
                : examRepository.findAll();

        List<ExamSession> sessions = current.getRole() == Role.TEACHER
                ? examSessionRepository.findByExam_Teacher(current)
                : examSessionRepository.findAll();

        List<Violation> recentViolations = violationRepository.findTop10ByOrderByTimestampDesc();

        long activeSessions = sessions.stream()
                .filter(s -> s.getStatus() == SessionStatus.IN_PROGRESS)
                .count();

        return Map.of(
                "activeExams", exams.stream().filter(Exam::isActive).count(),
                "activeSessions", activeSessions,
                "sessions", sessions,
                "recentViolations", recentViolations
        );
    }
}
