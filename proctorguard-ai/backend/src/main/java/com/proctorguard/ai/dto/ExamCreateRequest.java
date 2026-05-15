package com.proctorguard.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ExamCreateRequest(
        @NotBlank String title,
        String description,
        @NotNull Integer durationMinutes,
        Boolean isActive
) {
}
