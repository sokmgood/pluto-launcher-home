package com.pluto.pjsip2.stack.event;

public enum InviteEventTypes {
    INCOMING(0),
    RINGING(1),
    CONNECTED(2),
    TERMINATED(3);

    private final int value;

    InviteEventTypes(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }
}
