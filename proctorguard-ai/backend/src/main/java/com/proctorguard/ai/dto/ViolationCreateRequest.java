package com.proctorguard.ai.dto;

import com.proctorguard.ai.enums.ViolationSeverity;
import com.proctorguard.ai.enums.ViolationType;
import jakarta.validation.constraints.NotNull;

public record ViolationCreateRequest(
        @NotNull Long sessionId,
        @NotNull ViolationType violationType,
        String description,
        String screenshotUrl,
        @NotNull ViolationSeverity severity
) {
}
