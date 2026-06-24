package com.ldy.match.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * worldcup26.ir 开源 API 客户端。
 * /get/teams 每 24h 拉一次，/get/games 每次调用实时拉取。
 * 通过 fifa_code 映射你的 wc_team.team_id，实现精确匹配。
 */
@Component
public class WorldCupApiClient {

    private static final Logger log = LoggerFactory.getLogger(WorldCupApiClient.class);
    private static final String BASE_URL = "https://worldcup26.ir";

    private final RestTemplate restTemplate = new RestTemplate();

    private volatile Map<String, String> teamCodeMap = Collections.emptyMap();
    private long teamCodeMapFetchedAt = 0;
    private static final long TEAM_CACHE_TTL = 24 * 60 * 60 * 1000L;

    /**
     * @return API 数字 ID → fifa_code 小写（= 你的 wc_team.team_id）
     */
    public Map<String, String> getTeamCodeMap() {
        if (System.currentTimeMillis() - teamCodeMapFetchedAt > TEAM_CACHE_TTL) {
            refreshTeamCodes();
        }
        return teamCodeMap;
    }

    private synchronized void refreshTeamCodes() {
        if (System.currentTimeMillis() - teamCodeMapFetchedAt <= TEAM_CACHE_TTL) return;
        try {
            Map<String, Object> resp = restTemplate.exchange(
                    BASE_URL + "/get/teams",
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            ).getBody();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> teams = (List<Map<String, Object>>) resp.get("teams");
            if (teams == null) return;

            Map<String, String> map = new HashMap<>();
            for (Map<String, Object> t : teams) {
                String id = String.valueOf(t.get("id"));
                String fifaCode = String.valueOf(t.get("fifa_code")).toLowerCase(Locale.ROOT);
                map.put(id, fifaCode);
            }
            this.teamCodeMap = map;
            this.teamCodeMapFetchedAt = System.currentTimeMillis();
            log.info("Loaded {} team codes from worldcup26.ir", map.size());
        } catch (Exception e) {
            log.error("Failed to refresh team codes: {}", e.getMessage());
        }
    }

    public List<Map<String, Object>> getGames() {
        try {
            Map<String, Object> resp = restTemplate.exchange(
                    BASE_URL + "/get/games",
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            ).getBody();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> games = (List<Map<String, Object>>) resp.get("games");
            return games != null ? games : Collections.emptyList();
        } catch (Exception e) {
            log.error("Failed to fetch games: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
