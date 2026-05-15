package com.proctorguard.ai.controller;

import com.proctorguard.ai.dto.SessionStartRequest;
import com.proctorguard.ai.dto.SubmitAnswerRequest;
import com.proctorguard.ai.entity.Answer;
import com.proctorguard.ai.entity.ExamSession;
import com.proctorguard.ai.service.ExamSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class ExamSessionController {
    private final ExamSessionService examSessionService;

    @PostMapping("/start")
    public ExamSession start(@Valid @RequestBody SessionStartRequest request) {
        return examSessionService.start(request);
    }

    @PostMapping("/{id}/submit-answer")
    public Answer submitAnswer(@PathVariable Long id, @Valid @RequestBody SubmitAnswerRequest request) {
        return examSessionService.submitAnswer(id, request);
    }

    @PostMapping("/{id}/finish")
    public Map<String, Object> finish(@PathVariable Long id) {
        return examSessionService.finish(id);
    }

    @GetMapping
    public List<ExamSession> sessions() {
        return examSessionService.sessionsForCurrentUser();
    }
}
