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

public class NativeSerialRFID {

    public static native long new_SerialRFID(String uart);
    public static native void delete_SerialRFID(long ptr);
    public static native boolean open_SerialRFID(long ptr);
    public static native boolean activate_SerialRFID(long ptr);
    public static native String readOnce_SerialRFID(long ptr, int delay);

    protected long cPtr = 0;
    protected static long getCPtr(NativeSerialRFID obj) {
        return (obj == null)  ? 0 : obj.cPtr;
    }

    @Override
    protected void finalize() throws Throwable {
        delete();
        super.finalize();
    }

    public void delete() {
        if(cPtr != 0) {
            delete_SerialRFID(cPtr);
        }
        cPtr = 0;
    }

    public NativeSerialRFID(String uart) {
        this.cPtr = new_SerialRFID(uart);
    }

    public boolean openDevice() {
        if(cPtr != 0)
            return open_SerialRFID(cPtr);
        return false;
    }

    public boolean activateDevice() {
        if(cPtr != 0)
            return activate_SerialRFID(cPtr);
        return false;
    }

    public String readDevice(int delay) {
        if(cPtr != 0)
            return readOnce_SerialRFID(cPtr, delay);
        return "";
    }
}
