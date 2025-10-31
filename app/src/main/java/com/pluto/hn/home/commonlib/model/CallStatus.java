/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.commonlib.model;

public enum CallStatus {
    IDLE(0, "CALL_STATUS_IDLE"),
    INCOMING(1, "CALL_STATUS_INCOMING"),
    DIALING(2, "CALL_STATUS_DIALING"),
    RINGING(3, "CALL_STATUS_RINGING"),
    CONNECTED(4, "CALL_STATUS_CONNECTED"),
    TERMINATING(5, "CALL_STATUS_TERMINATING");

    private final int value;
    private final String name;

    CallStatus(int value, String name) {
        this.value = value;
        this.name = name;
    }

    public int getValue() {
        return this.value;
    }

    public String toString() {
        return this.name;
    }

    public static CallStatus valueOf(int index) {
        switch (index) {
            case 0:
            default:
                return IDLE;
            case 1:
                return INCOMING;
            case 2:
                return DIALING;
            case 3:
                return RINGING;
            case 4:
                return CONNECTED;
            case 5:
                return TERMINATING;
        }
    }
}
