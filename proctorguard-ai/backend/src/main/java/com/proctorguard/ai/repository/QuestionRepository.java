package com.proctorguard.ai.repository;

import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByExam(Exam exam);
}
