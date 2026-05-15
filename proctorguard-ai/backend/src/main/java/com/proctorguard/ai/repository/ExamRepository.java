package com.proctorguard.ai.repository;

import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findByTeacher(User teacher);
    List<Exam> findByIsActiveTrue();
}
