package com.proctorguard.ai.dto;

import jakarta.validation.constraints.NotNull;

public record SessionStartRequest(@NotNull Long examId) {
}
