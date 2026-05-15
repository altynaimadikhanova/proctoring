package com.proctorguard.ai.dto;

import com.proctorguard.ai.enums.Role;

import java.time.LocalDateTime;

public record UserMeResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        LocalDateTime createdAt
) {
}
