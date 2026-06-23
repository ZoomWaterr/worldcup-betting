package com.ldy.user.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RankItem {
    private Long userId;
    private String username;
    private Integer points;
    private Integer rank;
}
