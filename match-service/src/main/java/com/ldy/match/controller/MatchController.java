package com.ldy.match.controller;

import com.ldy.common.Result;
import com.ldy.common.entity.BetRecord;
import com.ldy.common.entity.Match;
import com.ldy.match.predict.DarkHorseDetector;
import com.ldy.match.predict.PredictionResult;
import com.ldy.match.service.MatchService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
public class MatchController {

    @Resource
    private MatchService matchService;

    // ============ Match ============

    @PostMapping("/match/create")
    public Result<Match> createMatch(@RequestBody Map<String, Object> body) {
        String title = (String) body.get("title");
        String teamA = (String) body.get("teamA");
        String teamB = (String) body.get("teamB");
        String startTimeStr = (String) body.get("startTime");
        LocalDateTime startTime = LocalDateTime.parse(startTimeStr);
        Match m = matchService.createMatch(title, teamA, teamB, startTime);
        return Result.success(m);
    }

    @GetMapping("/match/list")
    public Result<List<Match>> listMatches() {
        return Result.success(matchService.listMatches());
    }

    @PostMapping("/match/predict")
    public Result<PredictionResult> predict(@RequestBody Map<String, String> body) {
        String teamA = body.get("teamA");
        String teamB = body.get("teamB");
        return Result.success(matchService.predict(teamA, teamB));
    }

    @GetMapping("/match/dark-horses")
    public Result<List<com.ldy.match.predict.DarkHorseDetector.DarkHorseEntry>> darkHorses() {
        return Result.success(com.ldy.match.predict.DarkHorseDetector.detect());
    }

    @PostMapping("/match/settle/{matchId}")
    public Result<String> settleMatch(@PathVariable Long matchId, @RequestBody Map<String, Integer> body) {
        Integer winner = body.get("winner");
        if (winner == null || (winner != 0 && winner != 1 && winner != 2)) {
            return Result.error("winner 必须为 0(平局)、1(A赢) 或 2(B赢)");
        }
        matchService.settleMatch(matchId, winner);
        return Result.success("开奖成功");
    }

    // ============ Bet ============

    @PostMapping("/bet/place")
    @com.alibaba.csp.sentinel.annotation.SentinelResource(
            value = "placeBet",
            fallback = "placeBetFallback")
    public Result<String> placeBet(@RequestBody Map<String, Object> body,
                                   @RequestHeader(value = "Authorization", required = false) String token) {
        Long userId = extractUserId(token);
        if (userId == null) return Result.error("未登录");

        Long matchId = Long.valueOf(body.get("matchId").toString());
        Integer betOn = (Integer) body.get("betOn");
        Integer amount = (Integer) body.get("amount");
        return matchService.placeBet(userId, matchId, betOn, amount);
    }

    public Result<String> placeBetFallback(Map<String, Object> body, String token, Throwable t) {
        return Result.error("下注繁忙，请稍后重试");
    }

    @GetMapping("/bet/records/{userId}")
    public Result<List<BetRecord>> getBetRecords(@PathVariable Long userId) {
        return Result.success(matchService.getBetRecords(userId));
    }

    // ---- JWT helper ----
    private Long extractUserId(String token) {
        if (token == null || token.isEmpty()) return null;
        try {
            if (token.startsWith("Bearer ")) {
                token = token.substring(7);
            }
            String[] parts = token.split("\\.");
            if (parts.length < 2) return null;
            String payload = new String(java.util.Base64.getDecoder().decode(parts[1]));
            Map<String, Object> map = new com.fasterxml.jackson.databind.ObjectMapper().readValue(payload, Map.class);
            Object id = map.get("userId");
            if (id == null) id = map.get("id");
            return id instanceof Number ? ((Number) id).longValue() : Long.valueOf(id.toString());
        } catch (Exception e) {
            return null;
        }
    }
}
