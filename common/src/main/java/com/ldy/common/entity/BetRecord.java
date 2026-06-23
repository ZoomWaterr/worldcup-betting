package com.ldy.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("t_bet_record")
public class BetRecord implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long matchId;
    private Integer betOn;
    private Integer amount;
    private Integer status;
    private Integer reward;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
