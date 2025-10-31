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

public class SensorStatus {

    public final static int SENSOR_INFRARED = 0;
    public final static int DOOR_STATUS = 1;
    public final static int EMERGENCY_DOOR = 2;
    public final static int EXTERNAL_DOOR_OPEN = 3;
    public final static int AUTO_DOOR = 4;

    public int id;
    public int gpioNum;
    public int status;

    public SensorStatus(int id, int status) {
        this.id = id;
        this.status = status;
    }

    public SensorStatus(int id, int gpioNum, int defaultStatus) {
        this.id = id;
        this.gpioNum = gpioNum;
        this.status = defaultStatus;
    }
}
