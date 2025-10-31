/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.commonlib.helper;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.service.SocketService;

import java.util.ArrayList;
import java.util.List;

public class SocketClientHelper {
    private static final String TAG = "SocketClientHelper";
    private static SocketClientHelper instance;
    private Context applicationContext;
    private SocketService socketService;
    private boolean isServiceBound = false;
    private final List<SocketCallback> callbacks = new ArrayList<>();
    private static final int MAX_RETRY_COUNT = 3;
    private static final int RETRY_INTERVAL = 2000; // 2초
    private int retryCount = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    public interface SocketCallback {
        void onMessageReceived(String message);
        void onConnectionStateChanged(boolean isConnected);
    }
    public interface ConnectionCallback {
        void onConnectionSuccess();
        void onConnectionFailed(String reason);
    }
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            SocketService.SocketBinder binder = (SocketService.SocketBinder) service;
            socketService = binder.getService();
            isServiceBound = true;
            notifyConnectionState(true);
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            socketService = null;
            isServiceBound = false;
            notifyConnectionState(false);
        }
    };

    private final BroadcastReceiver messageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (SocketService.ACTION_SEND_MESSAGE.equals(intent.getAction())) {
                String message = intent.getStringExtra(SocketService.EXTRA_MESSAGE);
                notifyMessageReceived(message);
            } else if (SocketService.ACTION_SOCKET_STATUS.equals(intent.getAction())) {
                boolean status = intent.getBooleanExtra(SocketService.EXTRA_STATUS, false);
                notifyConnectionState(status);
            }
        }
    };

    private SocketClientHelper() {}

    public static synchronized SocketClientHelper getInstance() {
        if (instance == null) {
            instance = new SocketClientHelper();
        }
        return instance;
    }

    public void init(Context context) {
        if (applicationContext == null) {
            applicationContext = context.getApplicationContext();
            registerReceivers();
            startAndBindService();
        }
    }

    private void registerReceivers() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(SocketService.ACTION_SEND_MESSAGE);
        filter.addAction(SocketService.ACTION_SOCKET_STATUS);
        LocalBroadcastManager.getInstance(applicationContext)
                .registerReceiver(messageReceiver, filter);
    }

    private void startAndBindService() {
        Intent intent = new Intent(applicationContext, SocketService.class);
        applicationContext.startService(intent);
        applicationContext.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    public void registerCallback(SocketCallback callback) {
        if (!callbacks.contains(callback)) {
            callbacks.add(callback);
        }
    }

    public void unregisterCallback(SocketCallback callback) {
        callbacks.remove(callback);
    }

    private void notifyMessageReceived(String message) {
        for (SocketCallback callback : callbacks) {
            callback.onMessageReceived(message);
        }
    }

    private void notifyConnectionState(boolean isConnected) {
        for (SocketCallback callback : callbacks) {
            callback.onConnectionStateChanged(isConnected);
        }
    }

    public void sendElevatorDoorOpen(int floor, ConnectionCallback callback) {
        if (isServiceBound && socketService != null && isConnected()) {
            retryCount = 0;
            socketService.sendElevatorCommand(floor);
        } else {
            retryConnection(floor, callback);
        }
    }
    private void retryConnection(int floor, ConnectionCallback callback) {
        if (retryCount >= MAX_RETRY_COUNT) {
            retryCount = 0;
            callback.onConnectionFailed("연결 재시도 횟수 초과");
            return;
        }

        retryCount++;
        callback.onConnectionFailed("연결 시도 중... (" + retryCount + "/" + MAX_RETRY_COUNT + ")");

        // 재연결 시도
        startAndBindService();

        // 일정 시간 후 다시 시도
        handler.postDelayed(() -> {
            if (isServiceBound && socketService != null && isConnected()) {
                socketService.sendElevatorCommand(floor);
                callback.onConnectionSuccess();
                retryCount = 0;
            } else {
                retryConnection(floor, callback);
            }
        }, RETRY_INTERVAL);
    }
    public void sendMessage(String message) {
        if (isServiceBound && socketService != null) {
            socketService.sendMessage(message);
        } else {
            Logger.e(TAG, "Service not bound or null");
        }
    }

    public boolean isConnected() {

            return isServiceBound &&
                    socketService != null &&
                    socketService.isSocketConnected(); // SocketService에 추가 필요

    }

    public void destroy() {
        if (applicationContext != null) {
            if (isServiceBound) {
                applicationContext.unbindService(serviceConnection);
                isServiceBound = false;
            }
            LocalBroadcastManager.getInstance(applicationContext)
                    .unregisterReceiver(messageReceiver);
        }
        callbacks.clear();
    }
}
