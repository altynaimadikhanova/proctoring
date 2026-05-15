package com.proctorguard.ai.service;

import com.proctorguard.ai.enums.ViolationSeverity;
import org.springframework.stereotype.Service;

@Service
public class CheatingScoreService {

    public int nextScore(int current, ViolationSeverity severity) {
        int delta = switch (severity) {
            case LOW -> 5;
            case MEDIUM -> 10;
            case HIGH -> 20;
        };
        return Math.min(100, current + delta);
    }

    public String riskLevel(int score) {
        if (score <= 30) {
            return "NORMAL";
        }
        if (score <= 60) {
            return "SUSPICIOUS";
        }
        return "HIGH RISK";
    }
}
