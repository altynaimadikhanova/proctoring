package com.proctorguard.ai.controller;

import com.proctorguard.ai.service.TeacherDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherController {
    private final TeacherDashboardService teacherDashboardService;

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return teacherDashboardService.dashboard();
    }
}
