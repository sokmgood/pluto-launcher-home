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

package com.pluto.hn.home.service;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.socket.ElevatorParser;
import com.pluto.hn.home.socket.MessageParser;
import com.pluto.hn.home.socket.SocketClient;
import android.os.Looper;
import java.io.IOException;

public class SocketService extends Service {
    private static final String TAG = "SocketService";
    public static final String ACTION_SEND_MESSAGE = "com.example.action.SEND_MESSAGE";
    public static final String ACTION_SOCKET_STATUS = "com.example.action.SOCKET_STATUS";
    public static final String EXTRA_MESSAGE = "extra_message";
    public static final String EXTRA_STATUS = "extra_status";

    private static final String SERVER_HOST = "your_server_host";
    private static final int SERVER_PORT = 8080;
    private static final SocketClient.Encoding DEFAULT_ENCODING = SocketClient.Encoding.UTF16LE;

    private SocketClient socketClient;
    private final IBinder binder = new SocketBinder();
    private boolean isConnected = false;
    private MessageParser messageParser;

    public class SocketBinder extends Binder {
        public SocketService getService() {
            return SocketService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        messageParser = new ElevatorParser();
        connectSocket();
    }

    private void connectSocket() {
        try {
            socketClient = new SocketClient(
                    SERVER_HOST,
                    SERVER_PORT,
                    new SocketClient.SocketCallback() {
                        @Override
                        public void onMessageReceived(Object message) {
                            if (message instanceof ElevatorParser.ElevatorResponse) {
                                ElevatorParser.ElevatorResponse response =
                                        (ElevatorParser.ElevatorResponse) message;

                                Intent intent = new Intent(ACTION_SEND_MESSAGE);
                                intent.putExtra(EXTRA_MESSAGE, response.isSuccess() ?
                                        "SUCCESS" : "FAILED: " + response.getReason());
                                LocalBroadcastManager.getInstance(SocketService.this)
                                        .sendBroadcast(intent);
                            }
                        }

                        @Override
                        public void onConnectionStateChanged(boolean isConnected) {
                            SocketService.this.isConnected = isConnected;
                            broadcastStatus(isConnected);
                        }

                        @Override
                        public void onError(String error) {
                            Logger.e(TAG, "Socket error: " + error);
                            reconnect();
                        }
                    },
                    messageParser,
                    DEFAULT_ENCODING
            );
            socketClient.startReading();
            isConnected = true;
            broadcastStatus(true);
        } catch (Exception e) {
            Log.e(TAG, "Connection error: " + e.getMessage());
            reconnect();
        }
    }

    private void reconnect() {
        isConnected = false;
        broadcastStatus(false);
        if (socketClient != null) {
            socketClient.close();
        }
        new Handler(Looper.getMainLooper()).postDelayed(this::connectSocket, 5000);
    }

    public void sendElevatorCommand(int floor) {
        if (socketClient != null && isConnected) {
            ElevatorParser.ElevatorCommand command =
                    new ElevatorParser.ElevatorCommand("elevatorCall", floor);
            socketClient.sendMessage(command);
        }
    }

    public void sendMessage(String message) {
        if (socketClient != null && isConnected) {
            socketClient.sendMessage(message);
        }
    }

    private void broadcastStatus(boolean status) {
        Intent intent = new Intent(ACTION_SOCKET_STATUS);
        intent.putExtra(EXTRA_STATUS, status);
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }
    public boolean isSocketConnected() {
        return socketClient != null && isConnected;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (socketClient != null) {
            socketClient.close();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
