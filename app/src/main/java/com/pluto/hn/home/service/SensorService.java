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
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import android.os.Message;
import android.provider.Settings;
import android.util.Log;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;


import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.model.SensorStatus;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import java.util.LinkedList;
import java.util.List;
import java.util.Random;

public class SensorService extends Service implements Handler.Callback {

    private static final String TAG = "Core/Sensor";
    public static final String ACTION_SENSOR_STATUS_CHANGED = "vendor.support.device.SENSOR_STATUS_CHANGED";

    private final static int IR_SENSOR_MIN_THRESHOLD = 7;
    private final static int IR_SENSOR_MAX_THRESHOLD = 27;
    private final static int DOOR_STAYS_OPEN = 5000;

    private static SensorService serviceInstance;
    public static SensorService getInstance() {
        return serviceInstance;
    }

    private final List<SensorStatus> sensorStatusList = new LinkedList<>(){{
        add(new SensorStatus(SensorStatus.SENSOR_INFRARED, 0, 0)); /* not a gpio, cannot turn off */
        add(new SensorStatus(SensorStatus.DOOR_STATUS, NativeSensors.port("gpio1_a6"), 0));
        add(new SensorStatus(SensorStatus.EXTERNAL_DOOR_OPEN, NativeSensors.port("gpio4_b6"), 0));
        add(new SensorStatus(SensorStatus.EMERGENCY_DOOR, NativeSensors.port("gpio4_b7"), 0));
        add(new SensorStatus(SensorStatus.AUTO_DOOR, NativeSensors.port("gpio4_c0"), 0));
    }};

    private final Handler handler = new Handler(Looper.getMainLooper(), this);


    private final static int MSG_DETECT_SENSORS = 1000;
    private final static int MSG_AUTO_DOOR_OPEN = 1001;
    private final static int MSG_AUTO_DOOR_CLOSE = 1002;

    private Thread sensorDetectThread;
    private boolean sensorDetectStop;
    private LocalBroadcastManager localBroadcastManager;
    private boolean isParcelArrived;

    private String doorOpenType;

    public final NativeSensors.OnNativeStatusChangedListener nativeListener = (sensor_name, sensor_status) -> {
         Log.d(TAG, "status changed: sensor_name = " + sensor_name + ", sensor_status = " + sensor_status);
        int sensorId;
        boolean isSendBoradcast = true;
        switch(sensor_name) {
            case "door_status":
                sensorId = SensorStatus.DOOR_STATUS;
                break;
            case "door_button":
                sensorId = SensorStatus.EXTERNAL_DOOR_OPEN;
                break;
            case "door_emgncy":
                sensorId = SensorStatus.EMERGENCY_DOOR;
                break;
            case "door_o_auto":
                sensorId = SensorStatus.AUTO_DOOR;
                break;
            case "infrared_sensor":
                sensorId = SensorStatus.SENSOR_INFRARED;
                isSendBoradcast = (boolean) SettingsHelper.get(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR,false);
                break;
            default:
                return;
        }

        sensorStatusList.get(sensorId).status = sensor_status;
        if(isSendBoradcast) {
            sendBroadcast(sensorId, sensor_status);
        }

    };

    private final ContentObserver settingsObserver = new ContentObserver(new Handler()) {
        @Override
        public void onChange(boolean selfChange, @Nullable Uri uri) {
            super.onChange(selfChange, uri);
            if(uri != null && uri.equals(Settings.Global.CONTENT_URI)) {
                //doorOpenType = (String) SettingsHelper.get(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE, "nc");
                if( (boolean)SettingsHelper.get(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE, true ))
                {
                    doorOpenType = "no";
                }
                else {
                    doorOpenType = "nc";
                }
            }
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        Logger.d(TAG, "service created");
        return START_STICKY;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        serviceInstance = this;
        NativeSensors.initialize(nativeListener);
        localBroadcastManager = LocalBroadcastManager.getInstance(this);
        //doorOpenType = (String) SettingsHelper.get(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE, "nc");
        if( (boolean)SettingsHelper.get(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE, true ))
        {
            doorOpenType = "no";
        }
        else {
            doorOpenType = "nc";
        }
        getContentResolver().registerContentObserver(
                Settings.Global.CONTENT_URI, true, settingsObserver);
        if(SystemInfo.isEmulator()) {
            startEmulatorSensorThread();
        }
    }

    public void openAutoDoor(boolean autoClose, boolean isParcel) {
        isParcelArrived = isParcel;
        handler.removeMessages(MSG_AUTO_DOOR_OPEN);
        handler.sendEmptyMessageDelayed(MSG_AUTO_DOOR_OPEN,500);
        if(autoClose) {
            handler.removeMessages(MSG_AUTO_DOOR_CLOSE);
            handler.sendEmptyMessageDelayed(MSG_AUTO_DOOR_CLOSE, DOOR_STAYS_OPEN);
        }

    }

    public void closeAutoDoor() {
        handler.removeMessages(MSG_AUTO_DOOR_CLOSE);
        handler.sendEmptyMessageDelayed(MSG_AUTO_DOOR_CLOSE, 200);
    }

    private static boolean isServiceAvailable() {
        if(getInstance() == null) {
            Log.e(TAG, "service is not available");
        }
        return getInstance() != null;
    }

    public static int getStatus(int sensor_id) {
        if(isServiceAvailable()) {
            try {
                return getInstance().sensorStatusList.get(sensor_id).status;
            } catch(Exception ignore) {
                // do nothing.
            }
        }
        return -1;
    }

    public static void setStatus(int sensor_id, boolean on) {
        if(isServiceAvailable()) {
            try {
                int port = getInstance().sensorStatusList.get(sensor_id).gpioNum;
                if(port > 0) {
                    NativeSensors.write(port, on ? 1 : 0);
                }
            } catch(Exception ignore) {
                // do nothing.
            }
        }
    }

    public static void setDoorOpen(boolean stayOn) {
        if(isServiceAvailable()) {
            getInstance().openAutoDoor(!stayOn, false);
        }
    }

    public static void setDoorClose() {
        if(isServiceAvailable()) {
            getInstance().closeAutoDoor();
        }
    }

    private void startEmulatorSensorThread() {
        if(sensorDetectThread == null) {
            sensorDetectStop = false;
            sensorDetectThread = new Thread(new Runnable() {
                @Override
                public void run() {
                    boolean firstRound = true;

                    while (!sensorDetectStop) {
                        for (SensorStatus sensorStatus : sensorStatusList) {
                            int value;
                            if (SensorStatus.SENSOR_INFRARED == sensorStatus.id) {
                                value = new Random().nextInt(IR_SENSOR_MIN_THRESHOLD) + 3;
                                if (value < IR_SENSOR_MIN_THRESHOLD || value > IR_SENSOR_MAX_THRESHOLD)
                                    value = 0;
                            } else {
                                value = 0;
                            }
                            if (!firstRound) {
                                if (sensorStatus.status != value) {
                                    sensorStatus.status = value;
                                    if (SensorStatus.EMERGENCY_DOOR == sensorStatus.id) {
                                        if (sensorStatus.status == 0)
                                            setDoorOpen(true);
                                        else
                                            setDoorClose();
                                    } else if (SensorStatus.EXTERNAL_DOOR_OPEN == sensorStatus.id) {
                                        if(sensorStatus.status == 1)
                                            setDoorOpen(false);
                                    }
                                    sendBroadcast(sensorStatus);
                                }
                            }

                            try {
                                Thread.sleep(50); //20이면 너무 빠른가...
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        }

                        firstRound = false;
                    }
                }
            });
            sensorDetectThread.setName("sensorThread");
            sensorDetectThread.start();
        }
    }

    private void sendBroadcast(int sensorId, int sensorStatus) {
        sendBroadcast(new SensorStatus(sensorId, sensorStatus));
    }

    private void sendBroadcast(SensorStatus status) {
        Message msg = handler.obtainMessage(MSG_DETECT_SENSORS, status);
        handler.sendMessage(msg);
    }

    @Override
    public void onDestroy() {
        if(sensorDetectThread != null) {
            sensorDetectStop = true;
            try {
                sensorDetectThread.join(2000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            sensorDetectThread = null;
        }
        getContentResolver().unregisterContentObserver(settingsObserver);
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
        Logger.e(TAG, "service destroyed");
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {

        switch(msg.what) {
            case MSG_DETECT_SENSORS: {
                SensorStatus status = (SensorStatus)msg.obj;

                if(status.id == SensorStatus.EXTERNAL_DOOR_OPEN) {
                    setDoorOpen(false);
                    openAutoDoor(true, false);
                } else {
                    Intent intent = new Intent(ACTION_SENSOR_STATUS_CHANGED);
                    intent.putExtra("id", status.id);
                    intent.putExtra("status", status.status);
                    localBroadcastManager.sendBroadcast(intent);
                }

                Log.d(TAG, "MSG_DETECT_SENSORS: id" +status.id);
                break;
            }
            case MSG_AUTO_DOOR_OPEN: {
                internalAutoDoorOpen();
                break;
            }
            case MSG_AUTO_DOOR_CLOSE: {
                internalAutoDoorClose();
                break;
            }
        }
        return false;
    }

    private void internalAutoDoorOpen () {
        if (isParcelArrived) {
            SoundHelper.voicePlayer(getApplicationContext(), SoundHelper.VOICE_PARCEL_ARRIVED, false);
        } else {
            SoundHelper.voicePlayer(getApplicationContext(), SoundHelper.VOICE_DOOR_OPENING, false);
        }
        if (!SystemInfo.isEmulator()) {
            int port = getInstance().sensorStatusList.get(SensorStatus.AUTO_DOOR).gpioNum;
            int value = doorOpenType.equals("nc") ? 1 : 0;
            NativeSensors.write(port, value);
            Log.d(TAG, "auto door open port: " + port + ", type: " + doorOpenType + ", value: " + value);
        }
        isParcelArrived = false;
    }

    private void internalAutoDoorClose() {
        if(!SystemInfo.isEmulator()) {
            int port = getInstance().sensorStatusList.get(SensorStatus.AUTO_DOOR).gpioNum;
            int value = doorOpenType.equals("nc") ? 0 : 1;
            NativeSensors.write(port, value);
            Log.d(TAG, "auto door close port: " + port + ", type: " + doorOpenType + ", value: " + value);
        }
    }
}