package com.proctorguard.ai.repository;

import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    Optional<Report> findBySession(ExamSession session);
}
