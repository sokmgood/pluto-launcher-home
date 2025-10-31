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
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.model.BleData;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import org.json.JSONException;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;


public class BLEService extends Service {

    private static final String TAG = BLEService.class.getCanonicalName();
    public static final String CARD_DETECTED =  TAG + ".CARD_DETECTED";
    public static final String BLE_DETECTED =  TAG + ".BLE_DETECTED";
    public static final String NEAR_DETECTED =  TAG + ".NEAR_DETECTED";
    public static final String AUTODOOR_DETECTED =  TAG + ".AUTODOOR_DETECTED";
    public static final String STATE_DETECTED =  TAG + ".STATE_DETECTED";

    private NativeSerialBLE serialBLE;
    private final Handler readHandler = new Handler(Looper.myLooper());
//    private final Runnable scanCardRunnable = this::scanRFCardNumber;
    private LocalBroadcastManager localBroadcastManager;
    private boolean threadPauseFlag;
    private boolean threadStopFlag;
    private Thread rfCardScanThread;
    public static BLEService hInstance;
    public static BLEService getInstance() {
        return hInstance;
    }
    private DataCallback callback;

    public BleData bleData;

    public interface DataCallback {
        void onDataProcessed(String resulCommand, String result);
        void onError(String errorMessage);
    }

    private final IBinder binder  = new LocalBinder();
    public class LocalBinder extends Binder {
        public BLEService getService() {
            return BLEService.this;
        }
    }

    public void setCallback(DataCallback callback) {
        this.callback = callback;
    }

    public void sendCommand(BleData data, String command) {
        if(serialBLE != null) {
            //data 전송
            serialBLE.sendMessage(data, command);
            Logger.e(TAG, "sendCommand = " + command);

            //리턴 값 확인
            //callback.onDataProcessed("setupReceive","99,99,01,01,01,03,05,10,00,01,07,02,31,21,A4,5E,60,1A,2B,3C");
        }
    }

    public void removeCallback() {
        this.callback = null;
    }


    public BLEService() {
    }

    @Override
    public IBinder onBind(Intent intent) {
        // TODO: Return the communication channel to the service.
        //throw new UnsupportedOperationException("Not yet implemented for blue");
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        Logger.d(TAG, "service  created for ble");
        return START_STICKY;
    }


    @Override
    public void onCreate() {
        Logger.d(TAG, "service  created for ble");
        super.onCreate();
        hInstance = this;
        localBroadcastManager = LocalBroadcastManager.getInstance(this);
        serialBLE = new NativeSerialBLE("/dev/ttyS3"); // dummy string (fixed)
        if(NativeSerialBLE.getCPtr(serialBLE)==0) {
            Logger.e(TAG, "native serial BLE creation failed");
            serialBLE = null;
            return;
        }
        if(!serialBLE.openDevice()) {
            Logger.e(TAG, "native serial BLE failed to open");
            //serialBLE.delete();
            //serialBLE = null;
            //return;
        }
        if(!serialBLE.activateDevice()) {
            Logger.e(TAG, "native serial BLE failed to activate");
            //serialBLE.delete();
            //serialBLE = null;
            //return;
        }
        if(!SystemInfo.isEmulator()) {
            sendBroadcastConnectInformation("localBroadcastListener");
            Logger.e(TAG, "Module 이 정상적으로 연결 되었습니다.");
            readHandler.postDelayed(this::startRFCardScanThread, 5000);
        }

        bleData = new BleData();
    }

    public void setOnPause(boolean pause) {
        this.threadPauseFlag = pause;
    }

    @Override
    public void onDestroy() {
        hInstance = null;
        readHandler.removeCallbacksAndMessages(null);
        stopThread();
        if(serialBLE != null) {
            serialBLE.delete();
            serialBLE = null;
        }
        removeCallback();
        super.onDestroy();
        Logger.e(TAG, "service  destroyed for ble");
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

    private void sendBroadCastWakeup() {
        Logger.d(TAG, "sendBroadCastWakeup called");
        readHandler.post(() -> {
            Intent intent = new Intent(LauncherApp.ACTION_MOTION_DETECTED);
            localBroadcastManager.sendBroadcast(intent);
        });
    }

    private void sendBroadcast(String action, String key, String value) {
        if (!StringHelper.isEmpty(value)) {
            if( action != STATE_DETECTED) {
                sendBroadCastWakeup();
            }

            readHandler.post(() -> {
                Intent intent = new Intent(action);
                intent.putExtra(key, value);
                localBroadcastManager.sendBroadcast(intent);
            });
        }
    }
    private void sendBroadcastCard(String cardNumber) {
        sendBroadcast(CARD_DETECTED, "cardNumber", cardNumber);

    }

    private void sendBroadcastBle(String openFlag) {
        sendBroadcast(BLE_DETECTED, "openFlag", openFlag);
    }

    private void sendBroadcastDetect(String openFlag) {
        if( (boolean)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_USE, false)) {
            sendBroadcast(AUTODOOR_DETECTED, "openFlag", openFlag);
        } else {
            sendBroadcast(NEAR_DETECTED, "openFlag", openFlag);
        }
    }

    private void sendBroadcastConnectInformation(String isConnect) {
        sendBroadcast(STATE_DETECTED, "isConnect", isConnect);
    }

    private void sendStateInformation(String state)  {
        if (!StringHelper.isEmpty(state)) {
            readHandler.post(() -> {
                // 예시: state = "52,4C,01,30,31,30,30,30,30"
                String[] stateArray = state.split(",");
                String verSion = StringHelper.nexToString(stateArray[2]);

                // 인덱스 3~6에 해당하는 에러 메시지 배열
                String[] errorTypes = {"read-err", "ble-err", "detect-err", "senser-err"};

                // 반복문을 통해 각 상태값 확인
                Context context = getApplicationContext();
                String buildingNumber = String.valueOf(SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, ""));

                for (int i = 0; i < errorTypes.length; i++) {
                    // stateArray의 인덱스 3+i가 "31"이면 알람 전송
                    //Logger.d(TAG, "stateArray[" + (3 + i) + "] = " + stateArray[3 + i]);
                    if (stateArray[i + 3].equals("31")) {
                        try {
                            RestFulApiRequestHelper.getInstance(context)
                                    .sendAlarm(buildingNumber, errorTypes[i], verSion, "bleModule");
                        } catch (JSONException e) {
                            Logger.e(TAG, "send module alarm error"+ e.getMessage());
                        }
                    }
                }
            });
        }
    }
    long lastAliveTime = 0; // alive 신호 마지막 전송 시간
    boolean isAliveMode = true;

    private static final long ALIVE_INTERVAL_MS = 20_000;
    private static final long SETUP_INTERVAL_MS =  300_000;
    private static final int MAX_ALIVE_FAIL_COUNT = 2;

    private void startRFCardScanThread() {
        threadStopFlag = false;  // 가독성을 위해 false로 초기화
        lastAliveTime = 0;

        AtomicInteger aliveFailCount = new AtomicInteger(0);
        AtomicBoolean isErrorState = new AtomicBoolean(false);

        rfCardScanThread = new Thread(() -> {
            while (!threadStopFlag) {
                if (serialBLE != null && !threadPauseFlag) {
                    try {
                        if (!serialBLE.isOpen()) {
                            if (serialBLE.openDevice()) {
                                serialBLE.activateDevice();
                            }
                            LauncherApp.mSleep(1000);
                            continue;
                        }

                        long currentTime = System.currentTimeMillis();
                        String moduleData = serialBLE.readDevice(2000);
                        boolean isBleMode = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_BLUETOOTH, true);
                        boolean isBleMotion = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR, true);
                        if( !moduleData.isEmpty() ) {
                            Logger.e(TAG, "read moduleData = " + moduleData+", read isBleMode = " + isBleMode);
                        }
                        if (!StringHelper.isEmpty(moduleData) ) {
                            String[] cardNumberArray = moduleData.split(",");
                            String prefix = StringHelper.nexToString(cardNumberArray[0]);

                            switch (prefix) {
                                case "R":
                                    if( true ) {
                                        Logger.d(TAG, "blue card detected");
                                        String rCardNumber = StringHelper.mergeRange(cardNumberArray, 2, 9);
                                        sendBroadcastCard(rCardNumber);
                                    } else {
                                        Logger.d(TAG, "blue card detected but not use");
                                    }
                                    break;

                                case "B":
                                    if( true ) {
                                        String command = StringHelper.nexToString(cardNumberArray[1]);
                                        switch (command) {
                                            case "E":
                                                Logger.d(TAG, "blue authen detected");
                                                String bCardNumber = StringHelper.mergeRange(cardNumberArray, 2, 2);
                                                sendBroadcastBle(bCardNumber);
                                                break;
                                            case "s":
                                                Logger.d(TAG, "blue setup end");
                                                isAliveMode = true;
                                                callback.onDataProcessed("SetupEnd", cardNumberArray[2]);
                                                break;
                                            case "S":
                                                Logger.d(TAG, "blue setup start");
                                                isAliveMode = false;
                                                callback.onDataProcessed("SetupStart", cardNumberArray[2]);
                                                break;
                                            case "w":
                                                Logger.d(TAG, "blue setting SettingWrite");
                                                callback.onDataProcessed("SettingWrite", cardNumberArray[2]);
                                                break;
                                            case "W":
                                                Logger.d(TAG, "blue setting SettingRead ");
                                                callback.onDataProcessed("SettingRead", moduleData);
                                                break;
                                            case "U":
                                                Logger.d(TAG,"blue setting ble auth ON");
                                                callback.onDataProcessed("SettingON", moduleData);
                                                break;
                                            case "u":
                                                Logger.d(TAG, "blue setting ble auth OFF");
                                                callback.onDataProcessed("SettingOFF", moduleData);
                                                break;
                                        }
                                    } else {
                                        Logger.d(TAG, "blue ble detected but not use");
                                    }
                                    break;

                                case "A":
                                    // Alive 응답 정상 수신
                                    if( isBleMode ) {
                                        if (isErrorState.get()) {
                                            Logger.e(TAG, "Module Alive 회신이 다시 정상적으로 수신되었습니다.");
                                            isErrorState.set(false);
                                            sendBroadcastConnectInformation("connection_ok");
                                        }
                                        aliveFailCount.set(0);
                                        sendStateInformation(moduleData);
                                    } else {
                                        Logger.d(TAG, "blue Alive detected but not use");
                                    }
                                    break;

                                case "C":
                                    Logger.d(TAG, "blue near sensor detected");
                                    String cCardNumber = StringHelper.mergeRange(cardNumberArray, 2, 2);
                                    sendBroadcastDetect(cCardNumber);
                                    break;

                                case "S":
                                    // TODO: S 명령 처리 필요 시 구현
                                    Logger.d(TAG, "blue setup detected");
                                    break;
                            }

                        } else {
                            // 응답 없음 → alive ping 전송
                            if( isBleMode ) {
                                if (currentTime - lastAliveTime >= SETUP_INTERVAL_MS) {
                                    isAliveMode = true;
                                }
                                if (isAliveMode && currentTime - lastAliveTime >= ALIVE_INTERVAL_MS) {
                                    Logger.e(TAG, "send module alive()");
                                    serialBLE.alive_fromLOBBY();
                                    lastAliveTime = currentTime;

                                    int fails = aliveFailCount.incrementAndGet();
                                    if (fails >= MAX_ALIVE_FAIL_COUNT && !isErrorState.get()) {
                                        Logger.e(TAG, "Error: Module Alive 회신이 2회 이상 수신되지 않았습니다.");
                                        isErrorState.set(true);
                                        sendBroadcastConnectInformation("connection_fail");
                                    } else {
                                        sendBroadcastConnectInformation("connection_ok");
                                    }
                                }
                            } else {
                                //Logger.d(TAG, "blue connection check detected but not use");
                                sendBroadcastConnectInformation("connection_fail");
                            }
                        }

                    } catch (Exception e) {
                        Logger.e(TAG, "Exception in RFCardScanThread: " + e.getMessage(),e);
                        e.printStackTrace();
                    }
                }

                LauncherApp.mSleep(200); // CPU 점유율 최소화
            }
        });

        rfCardScanThread.start();
    }
    private void startRFCardScanThread_old() {
        threadStopFlag = true;
        lastAliveTime = 0;
        // Alive 회신 없음 카운터 및 에러 상태 변수 추가
        final int[] aliveFailCount = {0};
        final boolean[] isErrorState = {false};
        rfCardScanThread = new Thread(new Runnable() {
            @Override
            public void run() {
                while(threadStopFlag) {
                    if(serialBLE != null) {
                        if (!threadPauseFlag) {

                            if(!serialBLE.isOpen()) {
                                if(serialBLE.openDevice())
                                    serialBLE.activateDevice();
                                LauncherApp.mSleep(1000);
                                continue;
                            }
                            long currentTime = System.currentTimeMillis();
                            //카드만가져오냐?

                            String moduleData = serialBLE.readDevice(2000);
                            Logger.e(TAG, "read moduleData = " + moduleData);
                            if(!StringHelper.isEmpty(moduleData)) {
                                String[] cardNumberArray = moduleData.split(",");
                                String prefix = StringHelper.nexToString(cardNumberArray[0]);

                                switch (prefix) {

                                }
                                if( StringHelper.nexToString(cardNumberArray[0]).equals("R")) {
                                    String cardNumber = StringHelper.mergeRange(cardNumberArray,2,9);
                                    //Logger.e(TAG, "cardNumber = " + cardNumber);
                                    if( (boolean)SettingsHelper.get(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR, true)) {
                                        sendBroadcastCard(cardNumber);
                                    }
                                } else if( StringHelper.nexToString(cardNumberArray[0]).equals("B")) {
                                    String command = StringHelper.nexToString(cardNumberArray[1]);
                                    switch (command) {
                                        case "E":
                                            String cardNumber = StringHelper.mergeRange(cardNumberArray, 2, 2);
                                            //Logger.e(TAG, "blue Auth = " + cardNumber);
                                            sendBroadcastBle(cardNumber);
                                            break;
                                        case "s":
                                            // 설정 값 회신
                                            Logger.d(TAG, "blue setup end");
                                            callback.onDataProcessed("SetupEnd", cardNumberArray[2]);
                                            break;
                                        case "S":
                                            Logger.d(TAG, "blue setup end");
                                            callback.onDataProcessed("SetupStart", cardNumberArray[2]);
                                            break;
                                    }

                                } else if( StringHelper.nexToString(cardNumberArray[0]).equals("A")) {
                                    // alive 회신이 들어왔을 때 카운터 리셋 및 복구 로그 출력
                                    if (isErrorState[0]) {
                                        Logger.e(TAG, "Module Alive 회신이 다시 정상적으로 수신되었습니다.");
                                        isErrorState[0] = false;
                                        sendBroadcastConnectInformation("connection_ok");
                                    }
                                    aliveFailCount[0] = 0;
                                    sendStateInformation(moduleData);
                                } else if( StringHelper.nexToString(cardNumberArray[0]).equals("C")) {
                                    String cardNumber = StringHelper.mergeRange(cardNumberArray,2,2);
                                    sendBroadcastDetect(cardNumber);
                                } else if (StringHelper.nexToString(cardNumberArray[0]).equals("S")) {

                                }
                            } else {

                                if (currentTime - lastAliveTime >= 10000) {
                                    //Logger.e(TAG, "send module alive() " );
                                    serialBLE.alive_fromLOBBY();
                                    lastAliveTime = currentTime;

                                    // alive 회신이 없을 때 카운터 증가
                                    aliveFailCount[0]++;

                                    // 2회 이상 회신이 없으면 에러 로그 출력
                                    if (aliveFailCount[0] >= 2 && !isErrorState[0]) {
                                        Logger.e(TAG, "Error: Module Alive 회신이 2회 이상 수신되지 않았습니다.");
                                        isErrorState[0] = true;
                                        sendBroadcastConnectInformation("connection_fail");
                                    } else {
                                        sendBroadcastConnectInformation("connection_ok");
                                    }

                                }
                            }
                            //카드만가져오냐?
                        }
                    }
                    LauncherApp.mSleep(200);
                }
            }
        });
        rfCardScanThread.start();
    }

}