package com.ldy.match.vo;

import com.ldy.common.entity.WcHeadToHead;
import com.ldy.common.entity.WcTeamFeature;
import lombok.Data;

import java.util.List;

@Data
public class WorldCupTeamDetail {
    private WorldCupTeamView team;
    private WcTeamFeature feature;
    private WorldCupStandingView standing;
    private List<WorldCupFixtureView> fixtures;
    private List<WcHeadToHead> headToHead;
}
