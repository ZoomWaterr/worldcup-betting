package com.ldy.match.vo;

import lombok.Data;

import java.util.List;

@Data
public class WorldCupGroupView {
    private String groupCode;
    private Integer strength;
    private Integer closeness;
    private String summary;
    private WorldCupTeamView favorite;
    private WorldCupTeamView darkHorse;
    private List<WorldCupTeamView> teams;
    private List<WorldCupStandingView> standings;
    private List<WorldCupFixtureView> fixtures;
}
