package com.ldy.user.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserStatsVO {
    private Long userId;
    private String username;
    private Integer points;
    private Integer rank;
    private Integer totalBets;
    private Integer correctBets;
    private Integer settledBets;
    private Integer currentStreak;
    private Double accuracy;
    private Double upsetRate;
    private Integer totalBetsCount;
    private Map<String, Double> radar;
}
