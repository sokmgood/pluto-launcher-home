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

import androidx.annotation.NonNull;

public enum LocalDevice {
    WALLPAD(0, "MY_DEVICE_WALLPAD"),
    SUBPHONE(1, "MY_DEVICE_SUBPHONE"),
    DOORPHONE(2, "MY_DEVICE_DOORPHONE");

    private final int value;
    private final String name;

    LocalDevice(int value, String name) {
        this.value = value;
        this.name = name;
    }

    public int getValue() {
        return this.value;
    }

    @NonNull
    public String toString() {
        return this.name;
    }

    public static LocalDevice valueOf(int index) {
        switch (index) {
            case 0:
            default:
                return WALLPAD;
            case 1:
                return SUBPHONE;
            case 2:
                return DOORPHONE;
        }
    }

    public static LocalDevice valueFrom(String value) {
        switch(value) {
            case "MY_DEVICE_WALLPAD":
                return WALLPAD;
            case "MY_DEVICE_SUBPHONE":
                return SUBPHONE;
            case "MY_DEVICE_DOORPHONE":
                return DOORPHONE;
        }
        return WALLPAD;
    }
}
