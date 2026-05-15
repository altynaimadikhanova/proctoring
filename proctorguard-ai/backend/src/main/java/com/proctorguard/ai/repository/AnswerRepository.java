package com.proctorguard.ai.repository;

import com.proctorguard.ai.entity.Answer;
import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AnswerRepository extends JpaRepository<Answer, Long> {
    List<Answer> findBySession(ExamSession session);
    Optional<Answer> findBySessionAndQuestion(ExamSession session, Question question);
}
