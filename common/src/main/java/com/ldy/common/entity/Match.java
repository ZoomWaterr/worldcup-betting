package com.ldy.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("t_match")
public class Match implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String teamA;
    private String teamB;
    private BigDecimal aiPredictA;
    private BigDecimal aiPredictB;
    private Integer confidence;
    private String upsetRisk;
    private Integer status;
    private Integer winner;
    private LocalDateTime startTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
