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
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;


public class RFIDService extends Service {

    private static final String TAG = RFIDService.class.getCanonicalName();
    public static final String CARD_DETECTED =  TAG + ".CARD_DETECTED";

    private NativeSerialRFID serialRFID;
    private final Handler readHandler = new Handler(Looper.myLooper());
//    private final Runnable scanCardRunnable = this::scanRFCardNumber;
    private LocalBroadcastManager localBroadcastManager;
    private boolean threadPauseFlag;
    private boolean threadStopFlag;
    private Thread rfCardScanThread;
    public static RFIDService hInstance;
    public static RFIDService getInstance() {
        return hInstance;
    }

    public RFIDService() {
    }

    @Override
    public IBinder onBind(Intent intent) {
        // TODO: Return the communication channel to the service.
        throw new UnsupportedOperationException("Not yet implemented");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        Logger.d(TAG, "service  created");
        return START_STICKY;
    }


    @Override
    public void onCreate() {
        super.onCreate();
        hInstance = this;
        localBroadcastManager = LocalBroadcastManager.getInstance(this);
        serialRFID = new NativeSerialRFID("/dev/ttyS1"); // dummy string (fixed)
        if(NativeSerialRFID.getCPtr(serialRFID)==0) {
            Logger.e(TAG, "native serial RFID creation failed");
            serialRFID = null;
            return;
        }
        if(!serialRFID.openDevice()) {
            Logger.e(TAG, "native serial RFID failed to open");
            serialRFID.delete();
            serialRFID = null;
            return;
        }
        if(!serialRFID.activateDevice()) {
            Logger.e(TAG, "native serial RFID failed to activate");
            serialRFID.delete();
            serialRFID = null;
            return;
        }
        if(!SystemInfo.isEmulator()) {
            readHandler.postDelayed(this::startRFCardScanThread, 500);
        }
    }

    public void setOnPause(boolean pause) {
        this.threadPauseFlag = pause;
    }

    @Override
    public void onDestroy() {
        hInstance = null;
        readHandler.removeCallbacksAndMessages(null);
        stopThread();
        if(serialRFID != null) {
            serialRFID.delete();
            serialRFID = null;
        }
        super.onDestroy();
        Logger.e(TAG, "service  destroyed");
    }

//    private void scanRFCardNumber() {
//        if(serialRFID != null) {
//            if (!threadPauseFlag) {
//                String cardNumber = serialRFID.readDevice(100);
//                if(!StringHelper.isEmpty(cardNumber)) {
//                    Logger.e(TAG, "CARD Read = " + cardNumber);
//                    Intent intent = new Intent(CARD_DETECTED);
//                    intent.putExtra("cardNumber", cardNumber);
//                    localBroadcastManager.sendBroadcast(intent);
//                }
//            }
//            readHandler.postDelayed(scanCardRunnable, 200);
//        }
//    }

    private void stopThread() {
        if(rfCardScanThread != null) {
            threadStopFlag = false;
            try {
                rfCardScanThread.join(2000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            rfCardScanThread = null;
        }
    }

    private void sendBroadcast(String cardNumber) {
        if(!StringHelper.isEmpty(cardNumber)) {
            readHandler.post(() -> {
                Intent intent = new Intent(CARD_DETECTED);
                intent.putExtra("cardNumber", cardNumber);
                localBroadcastManager.sendBroadcast(intent);
            });
        }
    }

    private void startRFCardScanThread() {
        threadStopFlag = true;
        rfCardScanThread = new Thread(new Runnable() {
            @Override
            public void run() {
                while(threadStopFlag) {
                    if(serialRFID != null) {
                        if (!threadPauseFlag) {
                            String cardNumber = serialRFID.readDevice(100);
                            sendBroadcast(cardNumber);
                        }
                    }
                    LauncherApp.mSleep(200);
                }
            }
        });
        rfCardScanThread.start();
    }
}