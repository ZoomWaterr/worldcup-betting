package com.ldy.match.predict;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EloPredictorProfileTest {

    @Test
    void predictsFromDatabaseBackedTeamProfiles() {
        TeamProfile home = new TeamProfile("Brazil", 1911, 0.50, 0.58, 0.58, "C");
        TeamProfile away = new TeamProfile("Haiti", 1627, 0.50, 0.80, 0.46, "C");
        HeadToHead headToHead = new HeadToHead(0.5, 0, 0, 0, 0, 0, "暂无直接交锋记录");

        PredictionResult result = EloPredictor.predict(home, away, headToHead);

        assertEquals("Brazil", result.getTeamAName());
        assertEquals("Haiti", result.getTeamBName());
        assertTrue(result.getWinA() > result.getWinB());
        assertTrue(result.getDraw() > 0);
        assertTrue(result.getUpsetRisk() >= 0 && result.getUpsetRisk() <= 100);
        assertNotNull(result.getScoreScenarios());
        assertEquals(3, result.getScoreScenarios().length);
    }
}
