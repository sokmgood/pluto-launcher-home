package com.pluto.h323.stack.event;

public enum InviteEventTypes {
    INCOMING(0),
    RINGING(1),
    CONNECTED(2),
    TERMINATED(3),
    DOOROPEN(100);

    private final int value;

    InviteEventTypes(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }
}
