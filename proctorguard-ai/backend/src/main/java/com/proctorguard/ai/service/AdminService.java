package com.proctorguard.ai.service;

import com.proctorguard.ai.entity.AuditLog;
import com.proctorguard.ai.entity.User;
import com.proctorguard.ai.entity.Violation;
import com.proctorguard.ai.enums.Role;
import com.proctorguard.ai.repository.AuditLogRepository;
import com.proctorguard.ai.repository.UserRepository;
import com.proctorguard.ai.repository.ViolationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.FORBIDDEN;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final CurrentUserService currentUserService;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final ViolationRepository violationRepository;

    private void ensureAdmin() {
        User current = currentUserService.getCurrentUser();
        if (current.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(FORBIDDEN, "Admin only");
        }
    }

    public List<User> users() {
        ensureAdmin();
        return userRepository.findAll();
    }

    public List<AuditLog> auditLogs() {
        ensureAdmin();
        return auditLogRepository.findTop100ByOrderByTimestampDesc();
    }

    public List<Violation> violations() {
        ensureAdmin();
        return violationRepository.findAll();
    }
}
