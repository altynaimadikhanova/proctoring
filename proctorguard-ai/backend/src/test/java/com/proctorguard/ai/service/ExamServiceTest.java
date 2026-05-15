package com.proctorguard.ai.service;

import com.proctorguard.ai.dto.ExamCreateRequest;
import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.repository.ExamRepository;
import com.proctorguard.ai.repository.QuestionRepository;
import com.proctorguard.ai.util.ExcelQuestionParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamServiceTest {
    @Mock private ExamRepository examRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private CurrentUserService currentUserService;
    @Mock private AuditLogService auditLogService;
    @Mock private ExcelQuestionParser excelQuestionParser;
    @InjectMocks private ExamService examService;

    @Test
    void shouldCreateExamForTeacher() {
        User teacher = User.builder().id(10L).role(Role.TEACHER).build();
        when(currentUserService.getCurrentUser()).thenReturn(teacher);
        when(examRepository.save(any(Exam.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Exam exam = examService.createExam(new ExamCreateRequest("Test Exam", "desc", 30, true));
        assertEquals("Test Exam", exam.getTitle());
        assertEquals(teacher.getId(), exam.getTeacher().getId());
    }
}
