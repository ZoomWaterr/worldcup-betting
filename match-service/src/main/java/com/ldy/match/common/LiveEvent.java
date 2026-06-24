package com.ldy.match.common;

import java.io.Serializable;

public class LiveEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private String type;      // MATCH_UPDATED, ODDS_CHANGED, BET_PLACED
    private Object payload;

    public LiveEvent() {}

    public LiveEvent(String type, Object payload) {
        this.type = type;
        this.payload = payload;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public Object getPayload() { return payload; }
    public void setPayload(Object payload) { this.payload = payload; }
}
