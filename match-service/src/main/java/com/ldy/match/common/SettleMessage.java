package com.ldy.match.common;

import java.io.Serializable;

public class SettleMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long matchId;
    private Integer winner;

    public SettleMessage() {}

    public SettleMessage(Long matchId, Integer winner) {
        this.matchId = matchId;
        this.winner = winner;
    }

    public Long getMatchId() { return matchId; }
    public void setMatchId(Long matchId) { this.matchId = matchId; }
    public Integer getWinner() { return winner; }
    public void setWinner(Integer winner) { this.winner = winner; }
}
