package com.ldy.match.predict;

/**
 * Pre-computed head-to-head record between two teams.
 */
public class HeadToHead {
    public final double weightedHomeScore;   // 0–1, time-decayed
    public final double effectiveSample;      // effective sample size after 2.5y half-life
    public final int homeWins;
    public final int draws;
    public final int awayWins;
    public final int meetings;
    public final String description;

    public HeadToHead(double weightedHomeScore, double effectiveSample,
                      int homeWins, int draws, int awayWins, int meetings,
                      String description) {
        this.weightedHomeScore = weightedHomeScore;
        this.effectiveSample = effectiveSample;
        this.homeWins = homeWins;
        this.draws = draws;
        this.awayWins = awayWins;
        this.meetings = meetings;
        this.description = description;
    }
}
