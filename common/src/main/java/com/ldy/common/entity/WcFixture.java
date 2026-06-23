package com.ldy.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@TableName("wc_fixture")
public class WcFixture implements Serializable {

    @TableId(value = "fixture_id", type = IdType.INPUT)
    private String fixtureId;
    private String groupCode;
    private String homeTeamId;
    private String awayTeamId;
    private LocalDate matchDate;
    private String kickoffStatus;
    private String city;
    private String country;
    private Boolean neutralVenue;
    private String stage;
    private Integer homeScore;
    private Integer awayScore;
    private Integer status;
}
