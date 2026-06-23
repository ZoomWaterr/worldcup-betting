package com.ldy.match.vo;

import lombok.Data;

@Data
public class WorldCupStandingView {
    private String groupCode;
    private WorldCupTeamView team;
    private Integer played;
    private Integer wins;
    private Integer draws;
    private Integer losses;
    private Integer goalsFor;
    private Integer goalsAgainst;
    private Integer goalDifference;
    private Integer points;
}
