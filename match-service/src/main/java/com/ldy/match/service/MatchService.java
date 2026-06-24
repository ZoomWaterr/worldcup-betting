package com.ldy.match.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ldy.common.Result;
import com.ldy.common.entity.BetRecord;
import com.ldy.common.entity.Match;
import com.ldy.match.client.UserServiceClient;
import com.ldy.match.common.SettleMessage;
import com.ldy.match.common.LiveEvent;
import com.ldy.match.config.RabbitMqConfig;
import com.ldy.match.predict.EloPredictor;
import com.ldy.match.predict.PredictionResult;
import com.ldy.match.repository.BetRecordMapper;
import com.ldy.match.repository.MatchMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class MatchService {

    @Resource
    private MatchMapper matchMapper;

    @Resource
    private BetRecordMapper betRecordMapper;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private RabbitTemplate rabbitTemplate;

    @Resource
    private UserServiceClient userServiceClient;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ---------- Match ----------

    public Match createMatch(String title, String teamA, String teamB, LocalDateTime startTime) {
        PredictionResult p = EloPredictor.predict(teamA, teamB);

        Match m = new Match();
        m.setTitle(title);
        m.setTeamA(teamA);
        m.setTeamB(teamB);
        m.setAiPredictA(BigDecimal.valueOf(p.getWinA()));
        m.setAiPredictB(BigDecimal.valueOf(p.getWinB()));
        m.setConfidence(p.getConfidence());
        m.setUpsetRisk(String.valueOf(p.getUpsetRisk()));
        m.setStatus(0);
        m.setStartTime(startTime);
        matchMapper.insert(m);

        redisTemplate.delete("match:list");
        return m;
    }

    @SuppressWarnings("unchecked")
    public List<Match> listMatches() {
        String key = "match:list";
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return (List<Match>) cached;
        }
        List<Match> list = matchMapper.selectList(
                new LambdaQueryWrapper<Match>().orderByAsc(Match::getStartTime));
        redisTemplate.opsForValue().set(key, list, 60, TimeUnit.SECONDS);
        return list;
    }

    public PredictionResult predict(String teamA, String teamB) {
        String key = "predict:" + teamA + ":" + teamB;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return objectMapper.convertValue(cached, PredictionResult.class);
        }
        PredictionResult r = EloPredictor.predict(teamA, teamB);
        redisTemplate.opsForValue().set(key, r, 600, TimeUnit.SECONDS);
        return r;
    }

    public void settleMatch(Long matchId, Integer winner) {
        Match m = matchMapper.selectById(matchId);
        if (m == null) return;
        m.setStatus(1);
        m.setWinner(winner);
        matchMapper.updateById(m);

        SettleMessage msg = new SettleMessage(matchId, winner);
        rabbitTemplate.convertAndSend(RabbitMqConfig.EXCHANGE, RabbitMqConfig.ROUTING_KEY, msg);

        // Broadcast live event
        LiveEvent live = new LiveEvent("MATCH_UPDATED",
                Map.of("matchId", matchId, "winner", winner, "status", 1));
        rabbitTemplate.convertAndSend(RabbitMqConfig.FANOUT_EXCHANGE, "", live);

        redisTemplate.delete("match:list");
    }

    // ---------- Bet ----------

    public Result<String> placeBet(Long userId, Long matchId, Integer betOn, Integer amount) {
        Match m = matchMapper.selectById(matchId);
        if (m == null) return Result.error("赛事不存在");
        if (m.getStatus() != null && m.getStatus() != 0) return Result.error("赛事已结束");

        Result<Map<String, Object>> userR = userServiceClient.getUser(userId);
        if (userR.getCode() != 200 || userR.getData() == null) {
            return Result.error("用户不存在");
        }
        Object ptsObj = userR.getData().get("points");
        int points = ptsObj instanceof Number ? ((Number) ptsObj).intValue() : 0;
        if (points < amount) {
            return Result.error("积分不足");
        }

        Map<String, Object> deductBody = new HashMap<>();
        deductBody.put("userId", userId);
        deductBody.put("delta", -amount);
        Result<Void> deductR = userServiceClient.addPoints(deductBody);
        if (deductR.getCode() != 200) {
            return Result.error("扣减积分失败");
        }

        BetRecord record = new BetRecord();
        record.setUserId(userId);
        record.setMatchId(matchId);
        record.setBetOn(betOn);
        record.setAmount(amount);
        record.setStatus(0);
        record.setReward(0);
        betRecordMapper.insert(record);

        // Broadcast live event
        LiveEvent live = new LiveEvent("BET_PLACED",
                Map.of("matchId", matchId, "betOn", betOn, "amount", amount));
        rabbitTemplate.convertAndSend(RabbitMqConfig.FANOUT_EXCHANGE, "", live);

        return Result.success("下注成功");
    }

    public List<BetRecord> getBetRecords(Long userId) {
        return betRecordMapper.selectList(
                new LambdaQueryWrapper<BetRecord>()
                        .eq(BetRecord::getUserId, userId)
                        .orderByDesc(BetRecord::getCreatedAt));
    }
}
