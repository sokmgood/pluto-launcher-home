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


package com.pluto.hn.home.service;

import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import java.util.ArrayList;
import java.util.List;

public class NativeSensors {

    private static final String TAG = NativeSensors.class.getSimpleName();

    public interface OnStatusChangedListener {
        void changed(String sensor_name, int sensor_status); // "door_status", 0
    }

    public interface OnNativeStatusChangedListener {
        void changedNative(String sensor_name, int sensor_status); // "door_status", 0
    }

    private static native int gpio_getPortNumber(String port);
    private static native int gpio_getValue(int port);
    private static native int gpio_setValue(int port, int value);
    private static native void gpio_addStatusChangeListener(OnNativeStatusChangedListener listener);
    private static native void gpio_removeStatusChangeListeners();
    private static native void gpio_setDirection(int port, boolean input);
    private static native long sensor_getIRSensorValue();
    private static native void gpio_startPolling();
    private static native void gpio_stopPolling();

    private static NativeSensors singleInstance = null;

    public NativeSensors() {

    }

    private void invalidate() {
        // stub
    }

    public static void initialize(OnNativeStatusChangedListener listener) {
        if (singleInstance == null) {
            singleInstance = new NativeSensors();
            if(listener != null) {
                Logger.d(TAG, "listener != null");
                gpio_addStatusChangeListener(listener);
            }
            gpio_startPolling();
        }
    }

    public static void terminate() {
        if (singleInstance != null) {
            gpio_removeStatusChangeListeners();
            gpio_stopPolling();
            singleInstance.invalidate();
            singleInstance = null;
        }
    }

    public static int read(int port) {
        return gpio_getValue(port);
    }

    public static int write(int port, int value) {
        return gpio_setValue(port, value == 0 ? 0 : 1);
    }

    public static int port(String name) {
        return gpio_getPortNumber(name);
    }

    public static int read(String port) {
        int portNumber = gpio_getPortNumber(port);
        return gpio_getValue(portNumber);
    }

    public static int write(String port, int value) {
        int portNumber = gpio_getPortNumber(port);
        return gpio_setValue(portNumber, value == 0 ? 0 : 1);
    }

    public static void setDirection(int port, boolean input) {
        gpio_setDirection(port, input);
    }

    public static int readIRSensor() {
        if(SystemInfo.isEmulator()) return 0;
        return (int)(sensor_getIRSensorValue() & 0xfff);
    }
}


