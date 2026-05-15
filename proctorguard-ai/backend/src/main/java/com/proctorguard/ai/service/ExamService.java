package com.proctorguard.ai.service;

import com.proctorguard.ai.dto.ExamCreateRequest;
import com.proctorguard.ai.dto.QuestionCreateRequest;
import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.Question;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.repository.ExamRepository;
import com.proctorguard.ai.repository.QuestionRepository;
import com.proctorguard.ai.util.ExcelQuestionParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ExamService {
    private final ExamRepository examRepository;
    private final QuestionRepository questionRepository;
    private final CurrentUserService currentUserService;
    private final AuditLogService auditLogService;
    private final ExcelQuestionParser excelQuestionParser;

    public Exam createExam(ExamCreateRequest request) {
        User current = currentUserService.getCurrentUser();
        if (current.getRole() == Role.STUDENT) {
            throw new ResponseStatusException(FORBIDDEN, "Only teacher/admin can create exam");
        }
        Exam exam = Exam.builder()
                .title(request.title())
                .description(request.description())
                .durationMinutes(request.durationMinutes())
                .teacher(current)
                .createdAt(LocalDateTime.now())
                .isActive(request.isActive() == null || request.isActive())
                .build();
        examRepository.save(exam);
        auditLogService.log(current, "EXAM_CREATED", "Exam " + exam.getTitle());
        return exam;
    }

    public List<Exam> listExams() {
        User current = currentUserService.getCurrentUser();
        if (current.getRole() == Role.STUDENT) {
            return examRepository.findByIsActiveTrue();
        }
        if (current.getRole() == Role.TEACHER) {
            return examRepository.findByTeacher(current);
        }
        return examRepository.findAll();
    }

    public Map<String, Object> getExamById(Long examId) {
        User current = currentUserService.getCurrentUser();
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Exam not found"));
        if (current.getRole() == Role.TEACHER && !exam.getTeacher().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your exam");
        }
        if (current.getRole() == Role.STUDENT && !exam.isActive()) {
            throw new ResponseStatusException(FORBIDDEN, "Exam is not active");
        }

        List<Question> questions = questionRepository.findByExam(exam);
        return Map.of(
                "exam", exam,
                "questions", questions.stream().map(q -> Map.of(
                        "id", q.getId(),
                        "questionText", q.getQuestionText(),
                        "optionA", q.getOptionA(),
                        "optionB", q.getOptionB(),
                        "optionC", q.getOptionC(),
                        "optionD", q.getOptionD()
                )).toList()
        );
    }

    public List<Question> addQuestions(Long examId, List<QuestionCreateRequest> requests) {
        User current = currentUserService.getCurrentUser();
        if (current.getRole() == Role.STUDENT) {
            throw new ResponseStatusException(FORBIDDEN, "Only teacher/admin can add questions");
        }
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Exam not found"));
        if (current.getRole() == Role.TEACHER && !exam.getTeacher().getId().equals(current.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your exam");
        }
        requests.forEach(this::validateQuestionRequest);
        List<Question> questions = requests.stream()
                .map(req -> Question.builder()
                        .exam(exam)
                        .questionText(req.questionText())
                        .optionA(req.optionA())
                        .optionB(req.optionB())
                        .optionC(req.optionC())
                        .optionD(req.optionD())
                        .correctAnswer(req.correctAnswer().toUpperCase())
                        .build())
                .toList();
        questionRepository.saveAll(questions);
        auditLogService.log(current, "QUESTION_ADDED", "Questions added to exam " + examId);
        return questions;
    }

    public List<Question> uploadExcel(Long examId, MultipartFile file) {
        try {
            List<QuestionCreateRequest> parsed = excelQuestionParser.parse(file);
            return addQuestions(examId, parsed);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid excel file");
        }
    }

    private void validateQuestionRequest(QuestionCreateRequest request) {
        if (isBlank(request.questionText()) || isBlank(request.optionA()) || isBlank(request.optionB())
                || isBlank(request.optionC()) || isBlank(request.optionD())) {
            throw new ResponseStatusException(BAD_REQUEST, "Question and options must not be blank");
        }
        String answer = request.correctAnswer() == null ? "" : request.correctAnswer().trim().toUpperCase();
        if (!List.of("A", "B", "C", "D").contains(answer)) {
            throw new ResponseStatusException(BAD_REQUEST, "correctAnswer must be one of A, B, C, D");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
