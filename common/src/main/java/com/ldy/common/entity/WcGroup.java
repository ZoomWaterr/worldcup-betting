package com.ldy.common.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

@Data
@TableName("wc_group")
public class WcGroup implements Serializable {

    @TableId(value = "group_code", type = IdType.INPUT)
    private String groupCode;
    private Integer strength;
    private Integer closeness;
    private String favoriteTeamId;
    private String darkHorseTeamId;
    private String summary;
}
