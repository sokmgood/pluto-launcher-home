package com.pluto.pjsip2.stack.event;

public enum StackEventTypes {
    START_OK(0),
    START_NOK(1),
    STOP_OK(2),
    STOP_NOK(3);

    private final int value;

    StackEventTypes(int value) {
        this.value = value;
    }

    public int getValue() {
        return this.value;
    }
}
