package com.ldy.user.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import org.springframework.context.annotation.Configuration;
import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class SentinelConfig {

    @PostConstruct
    public void initRules() {
        List<FlowRule> rules = new ArrayList<>();

        // /user/rank 接口限流：QPS <= 20
        FlowRule rankRule = new FlowRule();
        rankRule.setResource("/user/rank");
        rankRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        rankRule.setCount(20);
        rules.add(rankRule);

        FlowRuleManager.loadRules(rules);
    }
}
