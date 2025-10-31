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

import com.pluto.hn.home.IAudioService;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

public class NativeCx2070xAudio {

    public static native void setDeviceEmulatorFlag(boolean flag);
    private static native long audioDevice_create(int hw_rev);
    private static native void audioDevice_terminate(long ptr);
    private static native boolean audioDevice_setAudioPath(long ptr, int pathIndex);
    private static native int audioDevice_getAudioPath(long ptr);
    private static native void audioDevice_sleep(long ptr);
    private static native void audioDevice_wakeUp(long ptr);
    private static native int audioDevice_readRegister(long ptr, int address);
    private static native int audioDevice_writeRegister(long ptr, int address, int value);
    private static native int audioDevice_setBridge(long ptr, int index);
    
    private long cPtr = 0;
    private int currentAudioPath;
    private NativeCx2070xAudio() {
        this.cPtr = audioDevice_create(LauncherApp.getHwRevision());
    }
    
    protected static long getCPtr(NativeCx2070xAudio obj) {
        return (obj == null)  ? 0 : obj.cPtr;
    }
    
    private static NativeCx2070xAudio singletonInstance;
    public static void initialize() {
        if(singletonInstance == null) {
            singletonInstance = new NativeCx2070xAudio();
            setDeviceEmulatorFlag(SystemInfo.isEmulator());
        }
    }
    
    public static boolean setPath(int audioPathIndex) {
        if(singletonInstance != null) {
            return audioDevice_setAudioPath(getCPtr(singletonInstance), audioPathIndex);
        }
        return false;
    }

    public static boolean setBridge(int index) {
        if(singletonInstance != null) {
            return audioDevice_setBridge(getCPtr(singletonInstance), index)==0;
        }
        return false;
    }
    
    public static int getPath() {
        if(singletonInstance != null) {
            return audioDevice_getAudioPath(getCPtr(singletonInstance));
        }
        return IAudioService.CONFIG_NONE;
    }
    
    public static void sleep() {
        if(singletonInstance != null) {
            audioDevice_sleep(getCPtr(singletonInstance));
        }
    }
    
    public static void wakeUp() {
        if(singletonInstance != null) {
            audioDevice_wakeUp(getCPtr(singletonInstance));
        }
    }
    
    public static int readRegister(int address) {
        if(singletonInstance != null) {
            return audioDevice_readRegister(getCPtr(singletonInstance), address);
        }
        return -1;
    }
    
    public static int writeRegister(int address, int value) {
        if(singletonInstance != null) {
            return audioDevice_writeRegister(getCPtr(singletonInstance), address, value);
        }
        return -1;
    }
    
    @Override
    protected void finalize() {
        try {
            delete();
            singletonInstance = null;
            super.finalize();
        } catch (Throwable throwable) {
            throwable.printStackTrace();
        }
    }
    
    public void delete() {
        if(cPtr != 0) {
            audioDevice_terminate(cPtr);
        }
        cPtr = 0;
    }
    
}
