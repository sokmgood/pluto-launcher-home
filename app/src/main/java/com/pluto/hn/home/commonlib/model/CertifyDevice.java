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

public enum CertifyDevice {
    RF(0, "rfcard"),
    PWD(1, "password"),
    QR(2, "qrscanner"),
    BLE(3, "bluetooth"),
    ARS(4, "ars");


    private final int value;
    private final String name;

    CertifyDevice(int value, String name) {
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

    public static CertifyDevice valueOf(int index) {
        switch (index) {
            case 0:
            default:
                return RF;
            case 1:
                return PWD;
            case 2:
                return QR;
            case 3:
                return BLE;
            case 4:
                return ARS;
        }
    }

    public static CertifyDevice valueFrom(String value) {
        switch(value) {
            case "rfcard":
                return RF;
            case "password":
                return PWD;
            case "qrscanner":
                return QR;
            case "bluetooth":
                return BLE;
            case "ars":
                return ARS;
        }
        return RF;
    }
}
