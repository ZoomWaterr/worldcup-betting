package com.ldy.match.consumer;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ldy.match.client.UserServiceClient;
import com.ldy.match.common.SettleMessage;
import com.ldy.match.config.RabbitMqConfig;
import com.ldy.match.predict.EloPredictor;
import com.ldy.match.predict.PredictionResult;
import com.ldy.match.repository.MatchMapper;
import com.ldy.common.entity.BetRecord;
import com.ldy.match.repository.BetRecordMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class SettleConsumer {

    @Resource
    private BetRecordMapper betRecordMapper;

    @Resource
    private MatchMapper matchMapper2;

    @Resource
    private UserServiceClient userServiceClient;

    @RabbitListener(queues = RabbitMqConfig.QUEUE)
    public void handleSettle(SettleMessage msg) {
        Long matchId = msg.getMatchId();
        Integer winner = msg.getWinner();

        // load match to get team names for dynamic odds calc
        com.ldy.common.entity.Match match = matchMapper2 != null
                ? matchMapper2.selectById(matchId) : null;
        String teamA = match != null ? match.getTeamA() : null;
        String teamB = match != null ? match.getTeamB() : null;

        // dynamic odds: 1 / prob * 0.9 margin
        double oddsWinA = 1.8, oddsWinB = 1.8, oddsDraw = 3.0;

        if (teamA != null && teamB != null) {
            PredictionResult p = EloPredictor.predict(teamA, teamB);
            oddsWinA = Math.max(1.1, Math.round(1.0 / p.getWinA() * 0.9 * 100.0) / 100.0);
            oddsWinB = Math.max(1.1, Math.round(1.0 / p.getWinB() * 0.9 * 100.0) / 100.0);
            oddsDraw = Math.max(1.1, Math.round(1.0 / p.getDraw() * 0.9 * 100.0) / 100.0);
        }

        List<BetRecord> winners;
        double rewardMultiplier;

        if (winner == 0) {
            // draw
            winners = betRecordMapper.selectList(
                    new LambdaQueryWrapper<BetRecord>()
                            .eq(BetRecord::getMatchId, matchId)
                            .eq(BetRecord::getBetOn, 0)
                            .eq(BetRecord::getStatus, 0));
            rewardMultiplier = oddsDraw;
        } else {
            winners = betRecordMapper.selectList(
                    new LambdaQueryWrapper<BetRecord>()
                            .eq(BetRecord::getMatchId, matchId)
                            .eq(BetRecord::getBetOn, winner)
                            .eq(BetRecord::getStatus, 0));
            rewardMultiplier = winner == 1 ? oddsWinA : oddsWinB;
        }

        for (BetRecord r : winners) {
            int reward = (int) (r.getAmount() * rewardMultiplier);
            r.setStatus(1);
            r.setReward(reward);
            betRecordMapper.updateById(r);

            Map<String, Object> body = new HashMap<>();
            body.put("userId", r.getUserId());
            body.put("delta", reward);
            userServiceClient.addPoints(body);
        }

        List<BetRecord> losers = betRecordMapper.selectList(
                new LambdaQueryWrapper<BetRecord>()
                        .eq(BetRecord::getMatchId, matchId)
                        .ne(BetRecord::getBetOn, winner)
                        .eq(BetRecord::getStatus, 0));
        for (BetRecord r : losers) {
            r.setStatus(2);
            r.setReward(0);
            betRecordMapper.updateById(r);
        }

        // ---- Elo update after settlement ----
        if (match != null && teamA != null && teamB != null) {
            EloPredictor.updateElo(teamA, teamB, winner);
        }
    }
}
