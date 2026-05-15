package com.proctorguard.ai.service;

import com.proctorguard.ai.dto.SessionStartRequest;
import com.proctorguard.ai.dto.SubmitAnswerRequest;
import com.proctorguard.ai.entity.*;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.enums.SessionStatus;
import com.proctorguard.ai.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.*;

@Service
@RequiredArgsConstructor
public class ExamSessionService {
    private final ExamSessionRepository examSessionRepository;
    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final AnswerRepository answerRepository;
    private final CurrentUserService currentUserService;
    private final AuditLogService auditLogService;
    private final ReportService reportService;

    public ExamSession start(SessionStartRequest request) {
        User current = currentUserService.getCurrentUser();
        if (current.getRole() != Role.STUDENT) {
            throw new ResponseStatusException(FORBIDDEN, "Only student can start session");
        }
        Exam exam = examRepository.findById(request.examId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Exam not found"));
        if (!exam.isActive()) {
            throw new ResponseStatusException(BAD_REQUEST, "Exam is not active");
        }
        ExamSession session = ExamSession.builder()
                .exam(exam)
                .student(current)
                .startedAt(LocalDateTime.now())
                .status(SessionStatus.IN_PROGRESS)
                .cheatingScore(0)
                .build();
        examSessionRepository.save(session);
        auditLogService.log(current, "SESSION_START", "Session " + session.getId() + " started");
        return session;
    }

    @Transactional
    public Answer submitAnswer(Long sessionId, SubmitAnswerRequest request) {
        User current = currentUserService.getCurrentUser();
        ExamSession session = examSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Session not found"));
        enforceSessionOwnership(current, session);
        if (session.getStatus() != SessionStatus.IN_PROGRESS) {
            throw new ResponseStatusException(BAD_REQUEST, "Session is not active");
        }

        Question question = questionRepository.findById(request.questionId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Question not found"));
        if (!question.getExam().getId().equals(session.getExam().getId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Question does not belong to this exam");
        }

        String selected = request.selectedAnswer().toUpperCase();
        boolean correct = question.getCorrectAnswer().equalsIgnoreCase(selected);
        Answer answer = answerRepository.findBySessionAndQuestion(session, question)
                .orElse(Answer.builder().session(session).question(question).build());
        answer.setSelectedAnswer(selected);
        answer.setIsCorrect(correct);
        answer.setAnsweredAt(LocalDateTime.now());
        Answer saved = answerRepository.save(answer);
        auditLogService.log(current, "ANSWER_SUBMITTED", "Session " + session.getId() + ", question " + question.getId());
        return saved;
    }

    public Map<String, Object> finish(Long sessionId) {
        User current = currentUserService.getCurrentUser();
        ExamSession session = examSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Session not found"));
        enforceSessionOwnership(current, session);
        if (session.getStatus() == SessionStatus.FINISHED) {
            return Map.of("session", session, "reportUrl", reportService.getOrCreateReport(session).getPdfUrl());
        }
        session.setStatus(SessionStatus.FINISHED);
        session.setFinishedAt(LocalDateTime.now());
        examSessionRepository.save(session);
        var report = reportService.getOrCreateReport(session);
        auditLogService.log(current, "SESSION_FINISHED", "Session " + session.getId() + " finished");
        return Map.of("session", session, "reportUrl", report.getPdfUrl());
    }

    public List<ExamSession> sessionsForCurrentUser() {
        User current = currentUserService.getCurrentUser();
        if (current.getRole() == Role.STUDENT) {
            return examSessionRepository.findByStudent(current);
        }
        if (current.getRole() == Role.TEACHER) {
            return examSessionRepository.findByExam_Teacher(current);
        }
        return examSessionRepository.findAll();
    }

    private void enforceSessionOwnership(User current, ExamSession session) {
        if (current.getRole() == Role.STUDENT && !session.getStudent().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your session");
        }
        if (current.getRole() == Role.TEACHER && !session.getExam().getTeacher().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your student session");
        }
    }
}
