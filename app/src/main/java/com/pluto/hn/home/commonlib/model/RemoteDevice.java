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

public enum RemoteDevice {
    INTERPHONE(0, "interphone"),
    DOORPHONE(1, "doorphone"),
    GUARDPHONE(2, "guardphone"),
    OFFICEPHONE(3, "officephone"),
    LOBBYPHONE(4, "lobbyphone"),
    PSTNPHONE(5, "pstnphone");
    private final int value;
    private final String name;

    RemoteDevice(int value, String name) {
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

    public static RemoteDevice valueOf(int index) {
        switch (index) {
            case 0:
            default:
                return INTERPHONE;
            case 1:
                return DOORPHONE;
            case 2:
                return GUARDPHONE;
            case 3:
                return OFFICEPHONE;
            case 4:
                return LOBBYPHONE;
            case 5:
                return PSTNPHONE;
        }
    }

    public static RemoteDevice valueFrom(String value) {
        switch(value) {
            case "interphone":
                return INTERPHONE;
            case "doorphone":
                return DOORPHONE;
            case "guardphone":
                return GUARDPHONE;
            case "officephone":
                return OFFICEPHONE;
            case "lobbyphone":
                return LOBBYPHONE;
            case "pstnphone":
                return PSTNPHONE;
        }
        return INTERPHONE;
    }
}
