package com.proctorguard.ai.repository;

import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.enums.ViolationSeverity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ViolationRepository extends JpaRepository<Violation, Long> {
    List<Violation> findBySessionOrderByTimestampAsc(ExamSession session);
    long countBySessionAndSeverity(ExamSession session, ViolationSeverity severity);
    List<Violation> findTop10ByOrderByTimestampDesc();
}
