package com.proctorguard.ai.controller;

import com.proctorguard.ai.dto.ViolationCreateRequest;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.service.ViolationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/violations")
@RequiredArgsConstructor
public class ViolationController {
    private final ViolationService violationService;

    @PostMapping
    public Map<String, Object> create(@Valid @RequestBody ViolationCreateRequest request) {
        return violationService.create(request);
    }

    @GetMapping("/session/{sessionId}")
    public List<Violation> bySession(@PathVariable Long sessionId) {
        return violationService.bySession(sessionId);
    }
}
