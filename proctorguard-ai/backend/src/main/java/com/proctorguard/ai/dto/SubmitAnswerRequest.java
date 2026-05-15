package com.proctorguard.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SubmitAnswerRequest(
        @NotNull Long questionId,
        @NotBlank @Pattern(regexp = "[ABCDabcd]", message = "selectedAnswer must be A, B, C or D") String selectedAnswer
) {
}
