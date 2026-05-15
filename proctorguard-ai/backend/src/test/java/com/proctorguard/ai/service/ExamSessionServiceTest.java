package com.proctorguard.ai.service;

import com.proctorguard.ai.dto.SessionStartRequest;
import com.proctorguard.ai.dto.SubmitAnswerRequest;
import com.proctorguard.ai.entity.*;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.enums.SessionStatus;
import com.proctorguard.ai.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExamSessionServiceTest {

    @Mock private ExamSessionRepository examSessionRepository;
    @Mock private ExamRepository examRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private AnswerRepository answerRepository;
    @Mock private CurrentUserService currentUserService;
    @Mock private AuditLogService auditLogService;
    @Mock private ReportService reportService;
    @InjectMocks private ExamSessionService examSessionService;

    private User student;
    private User teacher;
    private Exam activeExam;
    private ExamSession inProgressSession;

    @BeforeEach
    void setUp() {
        teacher = User.builder().id(99L).role(Role.TEACHER).email("teacher@test.com").build();
        student = User.builder().id(1L).role(Role.STUDENT).email("student@test.com").build();
        activeExam = Exam.builder()
                .id(10L)
                .title("Test Exam")
                .durationMinutes(30)
                .isActive(true)
                .teacher(teacher)
                .createdAt(LocalDateTime.now())
                .build();
        inProgressSession = ExamSession.builder()
                .id(5L)
                .exam(activeExam)
                .student(student)
                .startedAt(LocalDateTime.now())
                .status(SessionStatus.IN_PROGRESS)
                .cheatingScore(0)
                .build();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // start()
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void start_shouldCreateSessionForStudent() {
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examRepository.findById(10L)).thenReturn(Optional.of(activeExam));
        when(examSessionRepository.save(any(ExamSession.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ExamSession result = examSessionService.start(new SessionStartRequest(10L));

        assertNotNull(result);
        assertEquals(SessionStatus.IN_PROGRESS, result.getStatus());
        assertEquals(0, result.getCheatingScore());
        assertEquals(student, result.getStudent());
        assertEquals(activeExam, result.getExam());
        verify(examSessionRepository).save(any());
        verify(auditLogService).log(any(), eq("SESSION_START"), any());
    }

    @Test
    void start_shouldForbidTeacher() {
        when(currentUserService.getCurrentUser()).thenReturn(teacher);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> examSessionService.start(new SessionStartRequest(10L)));

        assertEquals(403, ex.getStatusCode().value());
    }

    @Test
    void start_shouldForbidAdmin() {
        User admin = User.builder().id(3L).role(Role.ADMIN).build();
        when(currentUserService.getCurrentUser()).thenReturn(admin);

        assertThrows(ResponseStatusException.class,
                () -> examSessionService.start(new SessionStartRequest(10L)));
    }

    @Test
    void start_shouldRejectInactiveExam() {
        Exam inactive = Exam.builder().id(11L).isActive(false).teacher(teacher).build();
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examRepository.findById(11L)).thenReturn(Optional.of(inactive));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> examSessionService.start(new SessionStartRequest(11L)));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void start_shouldReturn404ForUnknownExam() {
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> examSessionService.start(new SessionStartRequest(999L)));

        assertEquals(404, ex.getStatusCode().value());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // submitAnswer()
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void submitAnswer_shouldSaveCorrectAnswer() {
        Question question = Question.builder()
                .id(20L).exam(activeExam).correctAnswer("B").build();
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));
        when(questionRepository.findById(20L)).thenReturn(Optional.of(question));
        when(answerRepository.findBySessionAndQuestion(inProgressSession, question))
                .thenReturn(Optional.empty());
        when(answerRepository.save(any(Answer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Answer result = examSessionService.submitAnswer(5L, new SubmitAnswerRequest(20L, "B"));

        assertTrue(result.getIsCorrect());
        assertEquals("B", result.getSelectedAnswer());
    }

    @Test
    void submitAnswer_shouldSaveIncorrectAnswer() {
        Question question = Question.builder()
                .id(20L).exam(activeExam).correctAnswer("A").build();
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));
        when(questionRepository.findById(20L)).thenReturn(Optional.of(question));
        when(answerRepository.findBySessionAndQuestion(inProgressSession, question))
                .thenReturn(Optional.empty());
        when(answerRepository.save(any(Answer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Answer result = examSessionService.submitAnswer(5L, new SubmitAnswerRequest(20L, "C"));

        assertFalse(result.getIsCorrect());
        assertEquals("C", result.getSelectedAnswer());
    }

    @Test
    void submitAnswer_shouldUpsertExistingAnswer() {
        Question question = Question.builder()
                .id(20L).exam(activeExam).correctAnswer("D").build();
        Answer existing = Answer.builder()
                .session(inProgressSession).question(question)
                .selectedAnswer("A").isCorrect(false).build();

        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));
        when(questionRepository.findById(20L)).thenReturn(Optional.of(question));
        when(answerRepository.findBySessionAndQuestion(inProgressSession, question))
                .thenReturn(Optional.of(existing));
        when(answerRepository.save(any(Answer.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Answer result = examSessionService.submitAnswer(5L, new SubmitAnswerRequest(20L, "D"));

        assertTrue(result.getIsCorrect());
        assertEquals("D", result.getSelectedAnswer());
        // Должен обновить тот же объект, а не создавать новый
        assertSame(existing, result);
    }

    @Test
    void submitAnswer_shouldRejectAnswerToFinishedSession() {
        inProgressSession.setStatus(SessionStatus.FINISHED);
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> examSessionService.submitAnswer(5L, new SubmitAnswerRequest(20L, "A")));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void submitAnswer_shouldForbidOtherStudentSession() {
        User anotherStudent = User.builder().id(2L).role(Role.STUDENT).build();
        when(currentUserService.getCurrentUser()).thenReturn(anotherStudent);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> examSessionService.submitAnswer(5L, new SubmitAnswerRequest(20L, "A")));

        assertEquals(403, ex.getStatusCode().value());
    }

    @Test
    void submitAnswer_shouldRejectQuestionFromAnotherExam() {
        Exam otherExam = Exam.builder().id(99L).teacher(teacher).build();
        Question foreignQuestion = Question.builder().id(77L).exam(otherExam).build();

        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));
        when(questionRepository.findById(77L)).thenReturn(Optional.of(foreignQuestion));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> examSessionService.submitAnswer(5L, new SubmitAnswerRequest(77L, "A")));

        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void submitAnswer_shouldNormalizeLowercaseAnswer() {
        Question question = Question.builder()
                .id(20L).exam(activeExam).correctAnswer("C").build();
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));
        when(questionRepository.findById(20L)).thenReturn(Optional.of(question));
        when(answerRepository.findBySessionAndQuestion(any(), any())).thenReturn(Optional.empty());
        when(answerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Answer result = examSessionService.submitAnswer(5L, new SubmitAnswerRequest(20L, "c"));

        assertEquals("C", result.getSelectedAnswer());
        assertTrue(result.getIsCorrect());
    }

    // ──────────────────────────────────────────────────────────────────────────
    // finish()
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void finish_shouldMarkSessionAsFinished() {
        Report report = Report.builder().pdfUrl("/reports/session-5-report.pdf").build();
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));
        when(examSessionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(reportService.getOrCreateReport(inProgressSession)).thenReturn(report);

        Map<String, Object> result = examSessionService.finish(5L);

        assertEquals(SessionStatus.FINISHED, inProgressSession.getStatus());
        assertNotNull(inProgressSession.getFinishedAt());
        assertEquals("/reports/session-5-report.pdf", result.get("reportUrl"));
    }

    @Test
    void finish_shouldBeIdempotentForAlreadyFinishedSession() {
        inProgressSession.setStatus(SessionStatus.FINISHED);
        inProgressSession.setFinishedAt(LocalDateTime.now().minusMinutes(5));
        Report report = Report.builder().pdfUrl("/reports/session-5-report.pdf").build();
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));
        when(reportService.getOrCreateReport(inProgressSession)).thenReturn(report);

        Map<String, Object> result = examSessionService.finish(5L);

        // Не должен сохранять повторно
        verify(examSessionRepository, never()).save(any());
        assertNotNull(result.get("reportUrl"));
    }

    @Test
    void finish_shouldForbidOtherStudentToFinishSession() {
        User anotherStudent = User.builder().id(7L).role(Role.STUDENT).build();
        when(currentUserService.getCurrentUser()).thenReturn(anotherStudent);
        when(examSessionRepository.findById(5L)).thenReturn(Optional.of(inProgressSession));

        assertThrows(ResponseStatusException.class,
                () -> examSessionService.finish(5L));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // sessionsForCurrentUser()
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void sessionsForCurrentUser_studentSeesOnlyOwnSessions() {
        when(currentUserService.getCurrentUser()).thenReturn(student);
        when(examSessionRepository.findByStudent(student))
                .thenReturn(List.of(inProgressSession));

        List<ExamSession> result = examSessionService.sessionsForCurrentUser();

        assertEquals(1, result.size());
        verify(examSessionRepository).findByStudent(student);
        verify(examSessionRepository, never()).findAll();
    }

    @Test
    void sessionsForCurrentUser_teacherSeesOwnStudentSessions() {
        when(currentUserService.getCurrentUser()).thenReturn(teacher);
        when(examSessionRepository.findByExam_Teacher(teacher))
                .thenReturn(List.of(inProgressSession));

        List<ExamSession> result = examSessionService.sessionsForCurrentUser();

        assertEquals(1, result.size());
        verify(examSessionRepository).findByExam_Teacher(teacher);
    }

    @Test
    void sessionsForCurrentUser_adminSeesAll() {
        User admin = User.builder().id(100L).role(Role.ADMIN).build();
        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(examSessionRepository.findAll()).thenReturn(List.of(inProgressSession));

        List<ExamSession> result = examSessionService.sessionsForCurrentUser();

        assertEquals(1, result.size());
        verify(examSessionRepository).findAll();
    }
}
