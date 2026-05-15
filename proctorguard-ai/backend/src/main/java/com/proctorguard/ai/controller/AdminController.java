package com.proctorguard.ai.controller;

import com.proctorguard.ai.entity.AuditLog;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService adminService;

    @GetMapping("/audit-logs")
    public List<AuditLog> auditLogs() {
        return adminService.auditLogs();
    }

    @GetMapping("/users")
    public List<User> users() {
        return adminService.users();
    }

    @GetMapping("/violations")
    public List<Violation> violations() {
        return adminService.violations();
    }
}
