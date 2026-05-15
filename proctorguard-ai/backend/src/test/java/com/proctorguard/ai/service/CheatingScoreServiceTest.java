package com.proctorguard.ai.service;

import com.proctorguard.ai.enums.ViolationSeverity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CheatingScoreServiceTest {
    private final CheatingScoreService cheatingScoreService = new CheatingScoreService();

    @Test
    void shouldCalculateScoreWithCap() {
        int score = cheatingScoreService.nextScore(0, ViolationSeverity.LOW);
        score = cheatingScoreService.nextScore(score, ViolationSeverity.MEDIUM);
        score = cheatingScoreService.nextScore(score, ViolationSeverity.HIGH);
        int capped = cheatingScoreService.nextScore(95, ViolationSeverity.HIGH);

        assertEquals(35, score);
        assertEquals(100, capped);
    }

    @Test
    void shouldReturnRiskLevels() {
        assertEquals("NORMAL", cheatingScoreService.riskLevel(10));
        assertEquals("SUSPICIOUS", cheatingScoreService.riskLevel(50));
        assertEquals("HIGH RISK", cheatingScoreService.riskLevel(90));
    }
}
