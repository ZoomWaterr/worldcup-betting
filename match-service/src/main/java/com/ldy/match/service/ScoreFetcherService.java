package com.ldy.match.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ldy.common.entity.WcFixture;
import com.ldy.match.client.WorldCupApiClient;
import com.ldy.match.repository.WcFixtureMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 定时从 worldcup26.ir 拉取世界杯实时比分。
 * 通过 fifa_code → team_id 精确匹配，无需队名模糊匹配。
 * 赛期每分钟拉取，休赛期降低频次。
 */
@Service
public class ScoreFetcherService {

    private static final Logger log = LoggerFactory.getLogger(ScoreFetcherService.class);

    @Resource
    private WcFixtureMapper fixtureMapper;

    @Resource
    private WorldCupService worldCupService;

    @Resource
    private WorldCupApiClient apiClient;

    /** 10080 分钟 = 7 天。在此期间每个 fixture 最多只更新一次 */
    private static final long DEDUP_WINDOW_MS = 10080 * 60 * 1000L;
    private volatile long dedupWindowStart = System.currentTimeMillis();

    @Scheduled(fixedRateString = "${score.fetch.interval-ms:60000}")
    public void fetchAndUpdate() {
        try {
            Map<String, String> teamCodeMap = apiClient.getTeamCodeMap();
            List<Map<String, Object>> games = apiClient.getGames();
            if (games == null || games.isEmpty()) {
                log.debug("未拉取到比分数据");
                return;
            }

            // 拉全部数据库赛程
            List<WcFixture> allFixtures = fixtureMapper.selectList(null);
            int updated = 0;

            for (WcFixture fixture : allFixtures) {
                if (fixture.getStatus() != null && fixture.getStatus() == 1
                        && fixture.getHomeScore() != null && fixture.getAwayScore() != null) {
                    continue;
                }

                Map<String, Object> match = findApiMatch(fixture, games, teamCodeMap);
                if (match == null) continue;

                String finished = String.valueOf(match.getOrDefault("finished", ""));
                String timeElapsed = String.valueOf(match.getOrDefault("time_elapsed", ""));
                if (!"finished".equals(timeElapsed) && !"TRUE".equalsIgnoreCase(finished)) {
                    continue;
                }

                Integer homeScore = toInt(match.get("home_score"));
                Integer awayScore = toInt(match.get("away_score"));
                if (homeScore == null || awayScore == null) continue;

                log.info("比分更新: {} {}-{} (group {})",
                        fixture.getFixtureId(), homeScore, awayScore, fixture.getGroupCode());
                worldCupService.updateFixtureScore(fixture.getFixtureId(), homeScore, awayScore);
                updated++;
            }

            if (updated > 0) {
                log.info("本轮更新了 {} 场比赛", updated);
                dedupWindowStart = System.currentTimeMillis();
            }
        } catch (Exception e) {
            log.error("自动拉取比分失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 用 worldcup26.ir 的 team id → fifa_code 映射，精确匹配 wc_team.team_id。
     */
    private Map<String, Object> findApiMatch(WcFixture fixture,
                                              List<Map<String, Object>> games,
                                              Map<String, String> codeMap) {
        String homeTeamId = fixture.getHomeTeamId().toLowerCase();
        String awayTeamId = fixture.getAwayTeamId().toLowerCase();

        for (Map<String, Object> m : games) {
            String apiHomeCode = codeMap.get(String.valueOf(m.get("home_team_id")));
            String apiAwayCode = codeMap.get(String.valueOf(m.get("away_team_id")));

            if (apiHomeCode != null && apiAwayCode != null
                    && apiHomeCode.equals(homeTeamId) && apiAwayCode.equals(awayTeamId)) {
                return m;
            }
        }
        return null;
    }

    private Integer toInt(Object v) {
        if (v == null) return null;
        if (v instanceof Number) return ((Number) v).intValue();
        try {
            return Integer.parseInt(v.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
