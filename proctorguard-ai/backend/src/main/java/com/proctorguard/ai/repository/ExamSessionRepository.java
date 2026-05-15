package com.proctorguard.ai.repository;

import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.enums.SessionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamSessionRepository extends JpaRepository<ExamSession, Long> {
    List<ExamSession> findByStudent(User student);
    List<ExamSession> findByExam_Teacher(User teacher);
    List<ExamSession> findByStatus(SessionStatus status);
    long countByExamAndStatus(Exam exam, SessionStatus status);
}
