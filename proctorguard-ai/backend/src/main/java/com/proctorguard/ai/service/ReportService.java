package com.proctorguard.ai.service;

import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.entity.Report;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.repository.ReportRepository;
import com.proctorguard.ai.repository.ViolationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {
    private final ReportRepository reportRepository;
    private final ViolationRepository violationRepository;
    private final CheatingScoreService cheatingScoreService;

    @Value("${app.reports.dir:reports}")
    private String reportsDir;

    public Report getOrCreateReport(ExamSession session) {
        return reportRepository.findBySession(session).orElseGet(() -> generate(session));
    }

    public Resource loadReportFile(Report report) {
        return new FileSystemResource(new File(report.getPdfUrl()));
    }

    private Report generate(ExamSession session) {
        try {
            Files.createDirectories(Paths.get(reportsDir));
            String fileName = "session-" + session.getId() + "-report.pdf";
            Path output = Paths.get(reportsDir, fileName).toAbsolutePath();
            List<Violation> violations = violationRepository.findBySessionOrderByTimestampAsc(session);
            String risk = cheatingScoreService.riskLevel(session.getCheatingScore());

            PdfWriter writer = new PdfWriter(output.toString());
            com.itextpdf.kernel.pdf.PdfDocument pdf = new com.itextpdf.kernel.pdf.PdfDocument(writer);
            Document document = new Document(pdf);

            document.add(new Paragraph("ProctorGuard AI - Exam Integrity Report"));
            document.add(new Paragraph("Student: " + session.getStudent().getFullName()));
            document.add(new Paragraph("Exam: " + session.getExam().getTitle()));
            document.add(new Paragraph("Exam Date: " + session.getStartedAt().toLocalDate()));
            document.add(new Paragraph("Started: " + formatDateTime(session.getStartedAt())));
            document.add(new Paragraph("Finished: " + formatDateTime(session.getFinishedAt())));
            document.add(new Paragraph("Cheating Score: " + session.getCheatingScore()));
            document.add(new Paragraph("Risk Level: " + risk));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("Violations:"));

            if (violations.isEmpty()) {
                document.add(new Paragraph("- No violations found"));
            } else {
                for (Violation v : violations) {
                    document.add(new Paragraph("- [" + formatDateTime(v.getTimestamp()) + "] " + v.getViolationType()
                            + " (" + v.getSeverity() + ") - " + (v.getDescription() == null ? "" : v.getDescription())));
                }
            }

            document.add(new Paragraph(" "));
            document.add(new Paragraph("Final Recommendation: " + risk));
            document.close();

            Report report = Report.builder()
                    .session(session)
                    .pdfUrl(output.toString())
                    .generatedAt(LocalDateTime.now())
                    .build();
            return reportRepository.save(report);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF report", e);
        }
    }

    private String formatDateTime(LocalDateTime time) {
        if (time == null) {
            return "N/A";
        }
        return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
