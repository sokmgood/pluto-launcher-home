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

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.RemoteCallbackList;
import android.os.RemoteException;


import com.pluto.hn.home.IAudioService;
import com.pluto.hn.home.IAudioServiceCallback;
import com.pluto.hn.home.commonlib.utils.Logger;

public class AudioService extends Service {

    private static final String TAG = "Core/Audio";

    public static native void setAudioDefaultMixerVolume();
    public static native void setAudioH323MixerVolume();
    public static native void setMicMute(boolean mute);

    private final RemoteCallbackList<IAudioServiceCallback> mCallbacks = new RemoteCallbackList<>();

    private final IAudioService.Stub mBinder = new IAudioService.Stub() {
        @Override
        public boolean registerCallback(IAudioServiceCallback callback) {
            if(callback != null) {
                return mCallbacks.register(callback);
            }
            return false;
        }

        @Override
        public boolean unregisterCallback(IAudioServiceCallback callback) {
            if(callback != null) {
                return mCallbacks.unregister(callback);
            }
            return false;
        }

        @Override
        public boolean setConfiguration(int index) throws RemoteException {
            //Logger.d(TAG, "setConfiguration(" + index + ")");
            try {
                int id = mCallbacks.beginBroadcast();
                for(int i=0; i<id; i++) {
                    mCallbacks.getBroadcastItem(i).onPathChanged(index);
                }
                mCallbacks.finishBroadcast();
            }
            catch(IllegalStateException|RemoteException e) {
                e.printStackTrace();
            }
            return true;
        }

        @Override
        public boolean setBridge(int index) {
            return true;
        }

        @Override
        public int getConfiguration() {
            return 0;
        }

        @Override
        public int getBridge() {
            return 0;
        }

        @Override
        public int readReg(int address) {
            return 0;
        }

        @Override
        public int writeReg(int address, int value) {
            return 0;
        }

        @Override
        public void speakerCtrl(boolean onoff) {

        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        if(IAudioService.class.getCanonicalName().equals(intent.getAction())) {
            return mBinder;
        }
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        Logger.d(TAG, "service created");
        setAudioDefaultMixerVolume();
        return START_STICKY;
    }

    @Override
    public void onCreate() {
        super.onCreate();
    }

    @Override
    public void onDestroy() {
        mCallbacks.kill();
        super.onDestroy();
        Logger.e(TAG, "service  destroyed");
    }
}