package com.ldy.match.consumer;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ldy.match.client.UserServiceClient;
import com.ldy.match.common.SettleMessage;
import com.ldy.match.config.RabbitMqConfig;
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
    private UserServiceClient userServiceClient;

    @RabbitListener(queues = RabbitMqConfig.QUEUE)
    public void handleSettle(SettleMessage msg) {
        Long matchId = msg.getMatchId();
        Integer winner = msg.getWinner();

        List<BetRecord> winners = betRecordMapper.selectList(
                new LambdaQueryWrapper<BetRecord>()
                        .eq(BetRecord::getMatchId, matchId)
                        .eq(BetRecord::getBetOn, winner)
                        .eq(BetRecord::getStatus, 0));
        for (BetRecord r : winners) {
            int reward = (int) (r.getAmount() * 1.8);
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
    }
}
