package com.proctorguard.ai.controller;

import com.proctorguard.ai.dto.ExamCreateRequest;
import com.proctorguard.ai.dto.QuestionCreateRequest;
import com.proctorguard.ai.entity.Exam;
import com.proctorguard.ai.entity.Question;
import com.proctorguard.ai.service.ExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
public class ExamController {
    private final ExamService examService;

    @PostMapping
    public Exam create(@Valid @RequestBody ExamCreateRequest request) {
        return examService.createExam(request);
    }

    @GetMapping
    public List<Exam> all() {
        return examService.listExams();
    }

    @GetMapping("/{id}")
    public Map<String, Object> byId(@PathVariable Long id) {
        return examService.getExamById(id);
    }

    @PostMapping("/{id}/questions")
    public List<Question> addQuestions(@PathVariable Long id, @Valid @RequestBody List<@Valid QuestionCreateRequest> requests) {
        return examService.addQuestions(id, requests);
    }

    @PostMapping("/{id}/upload-excel")
    public List<Question> uploadExcel(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return examService.uploadExcel(id, file);
    }
}
