package com.ldy.match.vo;

import lombok.Data;

@Data
public class WorldCupTeamView {
    private String teamId;
    private String sourceName;
    private String nameZh;
    private String flagEmoji;
    private String groupCode;
    private Integer fifaRank;
    private Integer eloRating;
    private Integer formScore;
    private Integer adjustedFormScore;
    private Integer attackScore;
    private Integer defenseScore;
    private Integer recentMatchesUsed;
}
