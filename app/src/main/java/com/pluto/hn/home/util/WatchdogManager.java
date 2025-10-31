/*
 * Copyright (c) 2023-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */


package com.pluto.hn.home.util;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.europa.watchdog.IProcessWatchdogService;

import java.util.Calendar;

public class WatchdogManager extends Thread {
    
    private static final String TAG = WatchdogManager.class.getCanonicalName();
    private static final int CALL_COUNT_MAX = 20000;
    private final Handler handler
            = new Handler(Looper.getMainLooper());

    private static WatchdogManager singletonInstance;
    private int pid;
    private String packageName;

    private boolean interrupt;
    private IProcessWatchdogService watchdogService = null;
    private final ServiceConnection watchdogServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            handler.removeCallbacksAndMessages(null);
            watchdogService = IProcessWatchdogService.Stub.asInterface(service);
            start();
        }
        
        @Override
        public void onServiceDisconnected(ComponentName name) {
            handler.removeCallbacksAndMessages(null);
            watchdogService = null;
            handler.postDelayed(WatchdogManager.this::connectService, 5000);
        }
    };
    

    private void connectService() {
        Intent intent = new Intent();
        intent.setClassName("com.europa.watchdog",
                "com.europa.watchdog.ProcessWatchdogService");
        intent.setAction(IProcessWatchdogService.class.getCanonicalName());
        LauncherApp.getInstance().bindService(intent, watchdogServiceConnection, Context.BIND_AUTO_CREATE);
    }
    
    public void setPid(int pid) {
        this.pid = pid;
    }
    
    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }
    
    private WatchdogManager() {
        if(SystemInfo.isEmulator()) {
            this.handler.postDelayed(this::start, 3000);
        } else {
            this.handler.postDelayed(this::connectService, 3000);
        }
    }

    public void stopThread() {
        interrupt = true;
        try {
            join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        while(!interrupt) {
            try {
                //Logger.e(TAG, "watchdog heart beat test = " + pid + "(" + packageName + ")");
                if(watchdogService != null)
                    watchdogService.sendHeartbeat(pid, packageName);

                Calendar calendar = Calendar.getInstance();
                if(calendar.get(Calendar.HOUR_OF_DAY) == 3) {
                    // 3 AM inspect the current call count
                    if(LauncherApp.getInstance().isScreenOff()) {
                        int callCount = (int) SettingsHelper.get(SettingsHelper.PHONE__CALL_TOTAL, 0);
                        Log.d(TAG, "---------------3AM - Call Count = [" + callCount +"]------------------");
                        if(callCount > CALL_COUNT_MAX) {
                            Log.wtf(TAG, "system call count reaches over " + CALL_COUNT_MAX);
                            SettingsHelper.set(SettingsHelper.PHONE__CALL_TOTAL, 0); // set back to zero
                            System.exit(0);
                        }
                    }
                }

            } catch (RemoteException e) {
                Logger.e(TAG, "service not ready");
            }
            try {
                Thread.sleep(5000);
            } catch(InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    public static WatchdogManager create(int pid, String packageName) {
        if(singletonInstance == null) {
            singletonInstance = new WatchdogManager();
        }
        singletonInstance.setPid(pid);
        singletonInstance.setPackageName(packageName);
        return singletonInstance;
    }
    
}
