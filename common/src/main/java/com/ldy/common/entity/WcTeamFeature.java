package com.ldy.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@TableName("wc_team_feature")
public class WcTeamFeature implements Serializable {

    @TableId(value = "team_id", type = IdType.INPUT)
    private String teamId;
    private Integer matchesAvailable;
    private Integer recentMatchesUsed;
    private LocalDate lastMatchDate;
    private Integer eloRating;
    private Integer formScore;
    private Integer adjustedFormScore;
    private Integer attackScore;
    private Integer defenseScore;
    private Integer recentWins;
    private Integer recentDraws;
    private Integer recentLosses;
}
