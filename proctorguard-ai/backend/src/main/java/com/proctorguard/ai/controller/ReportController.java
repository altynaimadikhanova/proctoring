package com.proctorguard.ai.controller;

import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.Report;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.repository.ExamSessionRepository;
import com.proctorguard.ai.service.CurrentUserService;
import com.proctorguard.ai.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ExamSessionRepository examSessionRepository;
    private final CurrentUserService currentUserService;
    private final ReportService reportService;

    @GetMapping("/{sessionId}/pdf")
    public ResponseEntity<Resource> pdf(@PathVariable Long sessionId) {
        User current = currentUserService.getCurrentUser();
        ExamSession session = examSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Session not found"));
        if (current.getRole() == Role.STUDENT && !session.getStudent().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your report");
        }
        if (current.getRole() == Role.TEACHER && !session.getExam().getTeacher().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your report");
        }
        Report report = reportService.getOrCreateReport(session);
        Resource file = reportService.loadReportFile(report);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"session-" + sessionId + "-report.pdf\"")
                .body(file);
    }
}
