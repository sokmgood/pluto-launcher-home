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
package com.pluto.hn.home.commonlib.helper;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

public abstract class ServiceClient {

    protected static final String TAG = ServiceClient.class.getCanonicalName();
    public static final String SERVICE_CLIENT_DESTROYED = TAG + ".SERVICE_CLIENT_DESTROYED";
    public static final String SERVICE_PACKAGE_NAME = "com.pluto.hn.home";
    protected final Context context;
    protected String serviceName;
    protected final Handler connectionHandler;
    protected final LocalBroadcastManager localBroadcastManager;
    
    /**
     * retrying service connection..
     */
    protected final Runnable connectServiceTask = this::connectService;

    public ServiceClient(Context context, String serviceName) {
        this.context = context;
        this.serviceName = serviceName;
        this.localBroadcastManager = LocalBroadcastManager.getInstance(context);
        this.connectionHandler = new Handler(Looper.myLooper());
    }
    
    protected void reconnect(int delayInMillis) {
        disconnectService();
        connectionHandler.removeCallbacks(connectServiceTask);
        connectionHandler.postDelayed(connectServiceTask, delayInMillis);
    }

    public void sendConnectionEvent(String action, boolean connected) {
        Intent intent = new Intent(action);
        intent.putExtra("connected", connected);
        localBroadcastManager.sendBroadcast(intent);
    }
    
    @Override
    protected void finalize() throws Throwable {
        
        Intent intent = new Intent(SERVICE_CLIENT_DESTROYED);
        intent.putExtra("name", this.serviceName);
        localBroadcastManager.sendBroadcast(intent);
        
        if(context != null) {
            disconnectService();
        }
        super.finalize();
    }

    public abstract boolean isConnected();
    public abstract void connectService();
    public abstract void disconnectService();
}
