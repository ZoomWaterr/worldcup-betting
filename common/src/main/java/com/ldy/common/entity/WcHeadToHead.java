package com.ldy.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@TableName("wc_head_to_head")
public class WcHeadToHead implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String teamAId;
    private String teamBId;
    private Integer meetings;
    private Double effectiveSample;
    private Double weightedTeamAScore;
    private LocalDate lastMeetingDate;
    private Integer teamAWins;
    private Integer draws;
    private Integer teamBWins;
}
