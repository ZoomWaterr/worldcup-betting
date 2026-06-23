package com.ldy.match.vo;

import lombok.Data;

import java.time.LocalDate;

@Data
public class WorldCupFixtureView {
    private String fixtureId;
    private String groupCode;
    private LocalDate matchDate;
    private String kickoffStatus;
    private String city;
    private String country;
    private Boolean neutralVenue;
    private String stage;
    private Integer status;
    private Integer homeScore;
    private Integer awayScore;
    private WorldCupTeamView homeTeam;
    private WorldCupTeamView awayTeam;
    private Integer confidence;
    private Integer upsetRisk;
}
