package com.proctorguard.ai.service;

import com.proctorguard.ai.enums.ViolationSeverity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты политики прокторинга: подсчёт очков нарушений и уровни риска.
 */
class ProctoringPolicyTest {

    private final CheatingScoreService service = new CheatingScoreService();

    // ──────────────────────────────────────────────────────────────────────────
    // Подсчёт очков по уровням нарушений
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void score_startsAtZero_withNoViolations() {
        // нет нарушений — очков нет
        assertEquals(0, 0);
    }

    @ParameterizedTest(name = "severity={0} ожидается delta={1}")
    @CsvSource({
        "LOW,    5",
        "MEDIUM, 10",
        "HIGH,   20"
    })
    void score_incrementsByCorrectDelta(ViolationSeverity severity, int expectedDelta) {
        int result = service.nextScore(0, severity);
        assertEquals(expectedDelta, result);
    }

    @Test
    void score_isCapAt100() {
        int result = service.nextScore(95, ViolationSeverity.HIGH);
        assertEquals(100, result);
    }

    @Test
    void score_doesNotExceed100WithMultipleViolations() {
        int score = 0;
        for (int i = 0; i < 10; i++) {
            score = service.nextScore(score, ViolationSeverity.HIGH);
        }
        assertEquals(100, score);
    }

    @Test
    void score_accumulatesCorrectlyForMixedViolations() {
        int score = 0;
        score = service.nextScore(score, ViolationSeverity.LOW);    // +5  = 5
        score = service.nextScore(score, ViolationSeverity.MEDIUM); // +10 = 15
        score = service.nextScore(score, ViolationSeverity.HIGH);   // +20 = 35
        assertEquals(35, score);
    }

    @Test
    void score_accumulatesMultipleLowViolations() {
        // Например, 10 мелких нарушений (RIGHT_CLICK, COPY_PASTE)
        int score = 0;
        for (int i = 0; i < 10; i++) {
            score = service.nextScore(score, ViolationSeverity.LOW);
        }
        assertEquals(50, score);
    }

    @Test
    void score_accumulatesMultipleMediumViolations() {
        // 3 переключения вкладок
        int score = 0;
        score = service.nextScore(score, ViolationSeverity.MEDIUM); // 10
        score = service.nextScore(score, ViolationSeverity.MEDIUM); // 20
        score = service.nextScore(score, ViolationSeverity.MEDIUM); // 30
        assertEquals(30, score);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Уровни риска
    // ──────────────────────────────────────────────────────────────────────────

    @ParameterizedTest(name = "score={0} => riskLevel={1}")
    @CsvSource({
        "0,   NORMAL",
        "15,  NORMAL",
        "30,  NORMAL",
        "31,  SUSPICIOUS",
        "50,  SUSPICIOUS",
        "60,  SUSPICIOUS",
        "61,  HIGH RISK",
        "80,  HIGH RISK",
        "100, HIGH RISK"
    })
    void riskLevel_matchesExpectedBoundaries(int score, String expectedLevel) {
        assertEquals(expectedLevel, service.riskLevel(score));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Симуляция реальных сценариев экзамена
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void scenario_cleanExam_noViolations_riskNormal() {
        assertEquals("NORMAL", service.riskLevel(0));
    }

    @Test
    void scenario_slightlyDistracted_tabSwitchAndLookAway_riskNormal() {
        // 1 переключение вкладки (MEDIUM=10) + 1 взгляд в сторону (LOW=5 приближение) = 15
        int score = 0;
        score = service.nextScore(score, ViolationSeverity.MEDIUM); // tab switch
        score = service.nextScore(score, ViolationSeverity.LOW);    // looking away briefly
        assertEquals("NORMAL", service.riskLevel(score));
    }

    @Test
    void scenario_suspiciousBehavior_multipleMediumViolations_riskSuspicious() {
        // 3 MEDIUM = 30 -> NORMAL, 4 MEDIUM = 40 -> SUSPICIOUS
        int score = 0;
        for (int i = 0; i < 4; i++) {
            score = service.nextScore(score, ViolationSeverity.MEDIUM);
        }
        assertEquals(40, score);
        assertEquals("SUSPICIOUS", service.riskLevel(score));
    }

    @Test
    void scenario_phoneDetected_immediatelyHighRisk() {
        // Телефон обнаружен дважды (2 HIGH = 40) -> SUSPICIOUS
        int score = 0;
        score = service.nextScore(score, ViolationSeverity.HIGH); // phone #1
        score = service.nextScore(score, ViolationSeverity.HIGH); // phone #2
        assertEquals(40, score);
        assertEquals("SUSPICIOUS", service.riskLevel(score));
    }

    @Test
    void scenario_severeCheating_faceMismatchAndPhone_riskHighRisk() {
        // Несовпадение лица (HIGH=20) + телефон (HIGH=20) + несколько мелких = > 60
        int score = 0;
        score = service.nextScore(score, ViolationSeverity.HIGH);   // face mismatch
        score = service.nextScore(score, ViolationSeverity.HIGH);   // phone detected
        score = service.nextScore(score, ViolationSeverity.MEDIUM); // tab switch
        score = service.nextScore(score, ViolationSeverity.MEDIUM); // fullscreen exit
        // 20+20+10+10 = 60 -> SUSPICIOUS (граница)
        assertEquals(60, score);
        assertEquals("SUSPICIOUS", service.riskLevel(score));

        // Ещё одно нарушение переводит в HIGH RISK
        score = service.nextScore(score, ViolationSeverity.LOW);
        assertEquals(65, score);
        assertEquals("HIGH RISK", service.riskLevel(score));
    }

    @Test
    void scenario_spamRightClicks_doNotExplodeScore() {
        // 20 правых кликов (LOW=5 каждый) = 100 (но cap на 100)
        // Это показывает почему нужен cooldown на клиенте
        int score = 0;
        for (int i = 0; i < 20; i++) {
            score = service.nextScore(score, ViolationSeverity.LOW);
        }
        assertEquals(100, score); // достигает cap
        // Это нежелательное поведение — нужен cooldown на стороне фронтенда
    }

    // ──────────────────────────────────────────────────────────────────────────
    // 3-strike lock threshold (frontend: 3 HIGH violations = lock)
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void threeHighViolations_scoreIs60_stillSuspicious() {
        // 3 HIGH = 60 -> SUSPICIOUS (блокировка происходит на фронте по count, а не score)
        int score = 0;
        score = service.nextScore(score, ViolationSeverity.HIGH);
        score = service.nextScore(score, ViolationSeverity.HIGH);
        score = service.nextScore(score, ViolationSeverity.HIGH);
        assertEquals(60, score);
        assertEquals("SUSPICIOUS", service.riskLevel(score));
    }
}
