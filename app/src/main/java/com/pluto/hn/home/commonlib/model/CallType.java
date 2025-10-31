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

public enum CallType {
    NONE(0, "CALL_TYPE_NONE"),
    DOOR(1, "CALL_TYPE_DOOR"),
    PSTN(2, "CALL_TYPE_PSTN"),
    VOIP(3, "CALL_TYPE_VOIP"),
    DOOR_VOIP(4, "CALL_TYPE_DOOR_VOIP");

    private final int value;
    private final String name;

    CallType(int value, String name) {
        this.value = value;
        this.name = name;
    }

    public int getValue() {
        return this.value;
    }

    public String toString() {
        return this.name;
    }

    public static CallType valueOf(int index) {
        switch (index) {
            case 0:
            default:
                return NONE;
            case 1:
                return DOOR;
            case 2:
                return PSTN;
            case 3:
                return VOIP;
            case 4:
                return DOOR_VOIP;
        }
    }

    public static CallType valueFrom(String value) {
        switch(value) {
            case "CALL_TYPE_NONE":
                return NONE;
            case "CALL_TYPE_DOOR":
                return DOOR;
            case "CALL_TYPE_PSTN":
                return PSTN;
            case "CALL_TYPE_VOIP":
                return VOIP;
            case "CALL_TYPE_DOOR_VOIP":
                return DOOR_VOIP;
        }
        return NONE;
    }
}
