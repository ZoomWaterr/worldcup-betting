package com.ldy.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

@Data
@TableName("wc_team")
public class WcTeam implements Serializable {

    @TableId(value = "team_id", type = IdType.INPUT)
    private String teamId;
    private String sourceName;
    private String nameZh;
    private String flagEmoji;
    private String groupCode;
    private Integer fifaRank;
    private Integer seedElo;
}
