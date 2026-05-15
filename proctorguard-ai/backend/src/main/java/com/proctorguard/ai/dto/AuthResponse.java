package com.proctorguard.ai.dto;

import com.proctorguard.ai.enums.Role;

public record AuthResponse(
        String token,
        String fullName,
        String email,
        Role role
) {
}
