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

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.provider.Settings;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.annotation.RawRes;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.EmergencyAlertActivity;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.cs.FunctionID;
import com.pluto.hn.home.commonlib.cs.XApplyRequest;
import com.pluto.hn.home.commonlib.cs.XHeader;
import com.pluto.hn.home.commonlib.cs.XLobbyIOUserReq;
import com.pluto.hn.home.commonlib.cs.XLobbyIOUserRes;
import com.pluto.hn.home.commonlib.cs.XLobbyIOUserSet;
import com.pluto.hn.home.commonlib.cs.XLoginReq;
import com.pluto.hn.home.commonlib.cs.XOptionInfoReq;
import com.pluto.hn.home.commonlib.cs.XOptionInfoRes;
import com.pluto.hn.home.commonlib.cs.XOptionInfoSet;
import com.pluto.hn.home.commonlib.cs.XPhoneConfigSet;
import com.pluto.hn.home.commonlib.cs.XResetReq;
import com.pluto.hn.home.commonlib.cs.XRestartReq;
import com.pluto.hn.home.commonlib.cs.XSpecificInfoReq;
import com.pluto.hn.home.commonlib.cs.XSpecificInfoSetReq;
import com.pluto.hn.home.commonlib.cs.XTimestampReq;
import com.pluto.hn.home.commonlib.cs.XUnreceivedParcelReq;
import com.pluto.hn.home.commonlib.cs.XUnreceivedParcelSyncReq;
import com.pluto.hn.home.commonlib.cs.XWeatherInfo;
import com.pluto.hn.home.commonlib.helper.ComplexWsHelper;
import com.pluto.hn.home.commonlib.helper.EntranceLogHelper;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.PasswordDBHelper;
import com.pluto.hn.home.commonlib.helper.RFCardDBHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.helper.SystemInitHelper;
import com.pluto.hn.home.commonlib.helper.TimeHelper;
import com.pluto.hn.home.commonlib.helper.UpdateHelper;
import com.pluto.hn.home.commonlib.model.UpdatePackage;
import com.pluto.hn.home.commonlib.utils.IpConfigure;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.db.Repository;
import com.pluto.hn.home.IWsService;
import com.pluto.hn.home.IWsServiceCallback;
import com.pluto.hn.home.R;
import com.pluto.hn.home.util.ConnectableCheck;
import com.pluto.hn.home.util.ReachableCheck;
import com.pluto.hn.home.ws.ComplexWsClient;
import com.pluto.hn.home.ws.IComplexWsEvents;

import com.pluto.hn.home.ws.req.QApplyNoti;
import com.pluto.hn.home.ws.req.QApplyRequest;
import com.pluto.hn.home.ws.req.QFireAlarmNotify;
import com.pluto.hn.home.ws.req.QFireToNormalReq;
import com.pluto.hn.home.ws.req.QLobbyEntranceLog;
import com.pluto.hn.home.ws.req.QLobbyEntranceNotify;
import com.pluto.hn.home.ws.req.QLobbyIOUserReq;
import com.pluto.hn.home.ws.req.QLobbyIOUserRes;
import com.pluto.hn.home.ws.req.QLobbyIOUserSet;
import com.pluto.hn.home.ws.req.QLoginReq;
import com.pluto.hn.home.ws.req.QOptionInfoRes;
import com.pluto.hn.home.ws.req.QOptionInfoSet;
import com.pluto.hn.home.ws.req.QPhoneConfigInfoReq;
import com.pluto.hn.home.ws.req.QPhoneConfigSet;
import com.pluto.hn.home.ws.req.QResetReq;
import com.pluto.hn.home.ws.req.QRestartNotify;
import com.pluto.hn.home.ws.req.QRestartReq;
import com.pluto.hn.home.ws.req.QSpecificInfoReq;
import com.pluto.hn.home.ws.req.QSpecificInfoRsp;
import com.pluto.hn.home.ws.req.QSpecificInfoSet;
import com.pluto.hn.home.ws.req.QTimestampReq;
import com.pluto.hn.home.ws.req.QUnreceivedParcelSyncReq;
import com.pluto.hn.home.ws.req.QVersionInfoReq;
import com.pluto.hn.home.ws.req.QLobbyVisitorNotify;
import com.pluto.hn.home.ws.req.QWeatherInfo;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

import org.java_websocket.client.WebSocketClient;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.Random;

public class ComplexWsService extends Service implements IComplexWsEvents {

    private static final String TAG = ComplexWsService.class.getSimpleName();
    public static final String ACTION_CONNECTION_STATUS_CHANGED =  TAG + ".CONNECTION_STATUS_CHANGED";
    private static final int FIRST_TRY_IN_MILLIS = 10000; // 10초
    private static final int ERROR_TRY_IN_MILLIS = 60000; //1분
    private static final int CONN_TRY_IN_MILLIS = 10000; // 10초
    private static final int WEATHER_REQ_IN_MILLIS = 60000; //1분

    private static final String CS_DEFAULT_ROUTE = "evt";
    private static final boolean GW_TEST_SERVER = false;
    private static final String GW_DEFAULT_ROUTE = "connect/lobby";

    private static final int PROTOCOL_VERSION = 109;

    private static class JsonMessage {
        public int trial;
        public boolean isRequest;
        public String functionId;
        public String json;

        public JsonMessage(String id, String json, int trial, boolean isReq) {
            this.trial = Math.max(1, trial);
            this.functionId = id;
            this.json = json;
            this.isRequest = isReq;
        }
    }

    private static ComplexWsService complexWsServiceInstance;
    public static ComplexWsService getInstance() {
        return complexWsServiceInstance;
    }

    private final Object syncObject = new Object();
    private final Queue<JsonMessage> jsonMessageQueue = new LinkedList<>();
    private final Queue<JsonMessage> messageWaitQueue = new LinkedList<>();

    private static String localIpAddress;
    private static int activeNetworkType;
    private ComplexWsClient complexClient;
    private ComplexWsClient gatewayClient;
    private String myAddressDong;
    private String myAddressHo;
    private XWeatherInfo savedWeatherInfo;
    private boolean provisionDone;

    private LocalBroadcastManager localBroadcastManager;
    private final ContentObserver settingsContentObserver = new ContentObserver(new Handler()) {
        @Override
        public void onChange(boolean selfChange, @Nullable Uri uri) {
            if(uri == null) return;
            if(uri.toString().equals(SettingsHelper.getContentString(SettingsHelper.ADMIN__COMPLEX_SERVER_IP))
              //  || uri.toString().equals(SettingsHelper.getContentString(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT))
                || SettingsHelper.getContentString(SettingsHelper.ADMIN__BUILDING_NUMBER).equals(uri.toString())
                || SettingsHelper.getContentString(SettingsHelper.ADMIN__UNIT_NUMBER).equals(uri.toString()))
            {
                if(complexClient != null && complexClient.isConnected()) {
                    // restart connection
                    Logger.e(TAG, "server ip and port has been changed.. reconnecting");
                    serviceHandler.removeCallbacksAndMessages(null);
                    serviceHandler.postDelayed(ComplexWsService.this::disconnectService, 1000);
                }
            }
        }
    };

    private final BroadcastReceiver networkEventReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // compileSdkVersion 23
            updateActiveNetworkInfo();
        }
    };

    private final Handler mainLooperHandler = new Handler(Looper.getMainLooper());
    private final Handler serviceHandler = new Handler(Looper.myLooper());
    private final Handler gwServiceHandler = new Handler(Looper.myLooper());
    //////////////////////////////////////////////////////////////////
    // 서버에 connect 하기 위한 runnable
    //////////////////////////////////////////////////////////////////
    private final Runnable serviceConnectionRunnable = new Runnable() {
        @Override
        public void run() {
            // 동, 호수 체크
//            String dongCode = (String)SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, "");
            if(SystemInfo.isEmulator()) {
                //SettingsHelper.set(SettingsHelper.ADMIN__BUILDING_NUMBER, "0066");
                //SettingsHelper.set(SettingsHelper.ADMIN__ID_DEVICE, "testserialcode1");
            }
            String dongCode = "9999";
            String deviceId = (String)SettingsHelper.get(SettingsHelper.ADMIN__ID_DEVICE, "");
            if(StringHelper.isEmpty(dongCode) || StringHelper.isEmpty(deviceId)) {
                Logger.e(TAG,"주소(동/호) 정보가 없습니다.dongCode:" + dongCode  + "deviceId:" + deviceId);
                //SystemDialog.make(this,"주소(동/호) 정보가 없습니다.\n일부 서비스가 제한됩니다.", 180000).show();
            }
            tryConnecting();
            // connecting 시도가 실패하면 10초 후 retry.
            Logger.e(TAG, "try connecting every retry in 10 sec");
            serviceHandler.postDelayed(serviceConnectionRunnable, CONN_TRY_IN_MILLIS);
        }
    };

    private final Runnable gwServiceConnectionRunnable = this::tryConnectingGateway;
    private final Runnable weatherRequestRunnable = this::requestWeatherPeriodically;
    //////////////////////////////////////////////////////////////////
    private boolean messageQueuePopRunning = false;
    //////////////////////////////////////////////////////////////////
    // packet 을 서버에 보내기 위한 runnable.
    //////////////////////////////////////////////////////////////////
    private final Runnable messageQueuePop = new Runnable() {
        @Override
        public void run() {
            messageQueuePopRunning = true;
            JsonMessage message = null;
            synchronized (syncObject) {
                if (!jsonMessageQueue.isEmpty()) {
                    message = jsonMessageQueue.poll();
                }
            }
            if (message != null && message.trial > 0) {
                if (!sendMessageResponse(message.functionId, message.json, message.trial, message.isRequest)) {
                    synchronized (syncObject) {
                        // failed to send request (??????)
                        message.trial--; // trial 을 하나 줄인다.
                        if (message.trial > 0) {
                            jsonMessageQueue.add(message);
                        }
                    }
                }
            }
            if (jsonMessageQueue.isEmpty()) {
                messageQueuePopRunning = false;
            } else
                serviceHandler.postDelayed(messageQueuePop, 100);

        }
    };
    //////////////////////////////////////////////////////////////////
    // test packet 을 Queue 에 넣기 위한 runnable.
    //////////////////////////////////////////////////////////////////
    private int provisionRetryCount = 0;
    private final Runnable provisioningTask = new Runnable() {
        @Override
        public void run() {
            serviceHandler.removeCallbacks(provisioningTask); // always remove first
            if(!provisionSet.isEmpty()) {
                Logger.d(TAG, "Provision Requesting..... [retried : " + provisionRetryCount +"] - step: " + provisionSet.size());
                sendRequest(provisionSet.peek(), "", 1);
                serviceHandler.postDelayed(provisioningTask, 1000);
                provisionRetryCount++;
                if(provisionRetryCount > 20) {
                    provisionRetryCount = 0;
                    Logger.e(TAG, "Provision retry count exceeded it's limit.....resetting");
                    if(complexClient != null && complexClient.isConnected()) {
                        complexClient.disconnect();
                    }
                    else {
                        postProcessOnChannelClosure();
                    }
                }
            }
            else {
                provisionRetryCount = 0;
                //sendRequest(FunctionID.TIMESTAMP_REQ, "", 1);
                int updateTime = new Random().nextInt(180000)+180000;
                serviceHandler.postDelayed(provisioningTask, updateTime);
            }
        }
    };
    //////////////////////////////////////////////////////////////////
    private final Queue<String> provisionSet = new LinkedList<>();

    private final RemoteCallbackList<IWsServiceCallback> mCallbacks = new RemoteCallbackList<>();
    private final IWsService.Stub mBinder = new IWsService.Stub() {
        @Override
        public boolean registerCallback(IWsServiceCallback callback) throws RemoteException {
            if(callback != null) {
                return mCallbacks.register(callback);
            }
            return false;
        }

        @Override
        public boolean unregisterCallback(IWsServiceCallback callback) throws RemoteException {
            if(callback != null) {
                return mCallbacks.unregister(callback);
            }
            return false;
        }

        @Override
        public boolean sendResponse(String functionId, boolean result) throws RemoteException {
            switch(functionId) {
                case FunctionID.APPLY_REQUEST:
                    QApplyRequest applyRequest = new QApplyRequest(result);
                    return !ComplexWsService.this.sendResponse(functionId, applyRequest.toString(), 1).equals(ComplexWsHelper.REQ_FAILED);
                case FunctionID.SPECIFIC_INFO_SET:
                    QSpecificInfoSet specificInfoSet = new QSpecificInfoSet(result);
                    return !ComplexWsService.this.sendResponse(functionId, specificInfoSet.toString(), 1).equals(ComplexWsHelper.REQ_FAILED);
                case FunctionID.OPTION_INFO_SET:
                    QOptionInfoSet optionInfoSet = new QOptionInfoSet(result);
                    return !ComplexWsService.this.sendResponse(functionId, optionInfoSet.toString(), 1).equals(ComplexWsHelper.REQ_FAILED);
                case FunctionID.PHONE_CONFIG_SET:
                    QPhoneConfigSet phoneConfigInfoSet = new QPhoneConfigSet(result);
                    return !ComplexWsService.this.sendResponse(functionId, phoneConfigInfoSet.toString(), 1).equals(ComplexWsHelper.REQ_FAILED);
                case FunctionID.RESET_REQ:
                    QResetReq resetReq = new QResetReq(result);
                    return !ComplexWsService.this.sendResponse(functionId, resetReq.toString(), 1).equals(ComplexWsHelper.REQ_FAILED);
                case FunctionID.RESTART_REQ:
                    QRestartReq restartReq = new QRestartReq(result);
                    return !ComplexWsService.this.sendResponse(functionId, restartReq.toString(), 1).equals(ComplexWsHelper.REQ_FAILED);
            }
            return false;
        }

        @Override
        public String sendRequest(String functionId, String request) throws RemoteException {
            return ComplexWsService.this.sendRequest(functionId, request, 1);
        }

        @Override
        public String notifyRestart(@CsUtils.RestartReason String reason) throws RemoteException {
            QRestartNotify restartNotify = new QRestartNotify(reason);
            ComplexWsService.this.sendRequest(FunctionID.RESTART_NOTIFY,
                    restartNotify.toString(false), 1);
            return restartNotify.header.transactionID;
        }


        @Override
        public String notifyEmergencySet(boolean set, String type,
                                       String location, String description) throws RemoteException {
//            QEmergencyInfoSet infoSet = new QEmergencyInfoSet(true);
//            QEmergencyInfoSet.Emergency emergency = new QEmergencyInfoSet.Emergency();
//            emergency.state = set ? "1":"0";
//            emergency.type = type;
//            emergency.location = location;
//            emergency.locationDesc = description;
//            infoSet.data.emergency.add(emergency);
//            ComplexWsService.this.sendRequest(FunctionID.EMERGENCY_INFO_SET,
//                    infoSet.toString(false), 1);
//            return infoSet.header.transactionID;
            return "";
        }

        @Override
        public String notifyVisitor(String path, String fileName) throws RemoteException {
            QLobbyVisitorNotify notify = new QLobbyVisitorNotify(true);
            notify.data.path = path;
            notify.data.fileName = fileName;
            ComplexWsService.this.sendRequest(FunctionID.LOBBY_VISITOR_NOTIFY,
                    notify.toString(false), 1);
            return notify.header.transactionID;
        }
        
        @Override
        public String notifyLobbyEntry(String method, String dong, String ho, String cardNo, String entranceFlag) throws RemoteException {
            QLobbyEntranceNotify notify = new QLobbyEntranceNotify();
            notify.data.occurTime = TimeHelper.nowToString("yyyyMMddHHmmss");
            notify.data.lobbyIOUserType = method; // "1" (비밀번호), "2" (출입카드)
            try {
                int dongCode = Integer.parseInt(dong);
                int hoCode = Integer.parseInt(ho);
                notify.data.dongho = String.format(Locale.getDefault(), "%04d%04d", dongCode, hoCode);
                notify.data.cardNo = cardNo;
                if(method.equals("2")) {
                    notify.data.entranceFlag = entranceFlag; // "0" (미승인출입), "1" (승인)
                }
                else {
                    notify.data.entranceFlag = "";
                }
                ComplexWsService.this.sendRequest(FunctionID.LOBBY_ENTRANCE_NOTIFY,
                        notify.toString(false), 1);
            } catch(NumberFormatException e) {
                throw new RemoteException("NumberFormatException");
            }
            return notify.header.transactionID;
        }
        
        @Override
        public String notifyPasswordChange(String type, String oldPwd, String newPwd) throws RemoteException {
            return "";
        }

        @Override
        public String requestWeatherInfo() throws RemoteException {
            if(savedWeatherInfo == null) {
                QWeatherInfo weatherInfo = new QWeatherInfo();
                ComplexWsService.this.sendRequest(FunctionID.WEATHER_INFO_REQ,
                        weatherInfo.toString(), 1);
                return weatherInfo.header.transactionID;
            } else {
                try {
                    int size = mCallbacks.beginBroadcast();
                    for(int i=0; i<size; i++) {
                        mCallbacks.getBroadcastItem(i).onMessageReceived(
                                FunctionID.WEATHER_INFO_REQ, savedWeatherInfo.toString());
                    }
                    mCallbacks.finishBroadcast();
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return savedWeatherInfo.header.transactionID;
            }
        }

        @Override
        public void reconnect() throws RemoteException {
            if(gatewayClient != null && gatewayClient.isConnected()) {
                gatewayClient.disconnect();
            }
            if(complexClient != null && complexClient.isConnected()) {
                complexClient.disconnect();
            }
            else {
                postProcessOnChannelClosure();
            }
        }

        @Override
        public boolean isConnected() {
            return (complexClient != null && complexClient.isConnected());
        }

        @Override
        public boolean isGatewayConnected() throws RemoteException {
            return (gatewayClient != null && gatewayClient.isConnected());
        }
    };

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        if(IWsService.class.getCanonicalName().equals(intent.getAction())) {
            return mBinder;
        }
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (SystemInfo.isEmulator()) {
            try {
                Intent notificationIntent = new Intent(this, LauncherApp.class);
                PendingIntent pendingIntent = PendingIntent.getActivity(this,
                        0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

                NotificationCompat.Builder builder;
                String CHANNEL_ID = "call_stack_service";
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                        "Call Service Channel",
                        NotificationManager.IMPORTANCE_DEFAULT);

                ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE))
                        .createNotificationChannel(channel);

                builder = new NotificationCompat.Builder(this, CHANNEL_ID);
                builder.setSmallIcon(R.drawable.gayo_logo)
                        .setContentIntent(pendingIntent);
                startForeground(1, builder.build());
            } catch(IllegalArgumentException ex) {
                ex.printStackTrace();
            }
        }
        complexWsServiceInstance = this;
        localBroadcastManager = LocalBroadcastManager.getInstance(getApplicationContext());

        // 10초 후 최초 시도.
        serviceHandler.postDelayed(serviceConnectionRunnable, FIRST_TRY_IN_MILLIS);
        getContentResolver().registerContentObserver(SettingsHelper.getContentUri("lobby/admin"),
                true, settingsContentObserver);

//        myAddressDong = (String)SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, "");
        myAddressDong = "9999";
        myAddressHo = (String)SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER, "");
        updateActiveNetworkInfo();

        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkEventReceiver, intentFilter);

    }

    @Override
    public void onDestroy() {
        unregisterReceiver(networkEventReceiver);
        getContentResolver().unregisterContentObserver(settingsContentObserver);
        serviceHandler.removeCallbacksAndMessages(null);
        gwServiceHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }


    private void resetProvisioning() {
        // provisioning 을 다시 해야한다.
        provisionDone = false;
        provisionSet.clear();
        //provisionSet.add(FunctionID.LOGIN_REQ);
        //provisionSet.add(FunctionID.APPLY_REQUEST);
        //provisionSet.add(FunctionID.SPECIFIC_INFO_REQ);
        //provisionSet.add(FunctionID.LOBBY_IO_USER_REQ_CARD);
        //provisionSet.add(FunctionID.LOBBY_IO_USER_REQ_PWD);
        //provisionSet.add(FunctionID.TIMESTAMP_REQ);
    }
    
    private void removeFromProvisionSet(String functionId) {
        try {
            provisionSet.remove(functionId);
        } catch(NoSuchElementException e) {
            e.printStackTrace();
        }
        if(provisionSet.isEmpty()) {
            provisionDone = true;
        }
    }

    private boolean isProvisionDone() {
        return provisionSet.isEmpty();
    }

    public synchronized boolean isConnected() {
        if(SystemInfo.isEmulator()) return true;
        if(complexClient != null) {
            return complexClient.isConnected();
        }
        return false;
    }
    
    public String sendResponse(String functionId, String json, int trial) {
        return sendJsonMessage(functionId, json, trial, false);
    }

    public void sendResponseNew(String method) {
        JSONObject jsonObject = new JSONObject();

        try {
            jsonObject.put("method",method);
            jsonObject.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonObject.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonObject.put("builDong",SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,SettingsHelper.ADMIN__BUILDING_NUMBER));
            jsonObject.put("builHo",SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER,SettingsHelper.ADMIN__UNIT_NUMBER));
            jsonObject.put("device","lobby");
            jsonObject.put("result","true");

        } catch (Exception e) {
            Log.e(TAG, "websocket response-error:" + e.getMessage(), e);
            try {
                jsonObject.put("method",method);
                jsonObject.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
                jsonObject.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
                jsonObject.put("builDong",SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,SettingsHelper.ADMIN__BUILDING_NUMBER));
                jsonObject.put("builHo",SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER,SettingsHelper.ADMIN__UNIT_NUMBER));
                jsonObject.put("device","lobby");
                jsonObject.put("result","false");

            } catch (JSONException ex) {
                throw new RuntimeException(ex);
            }
        }
        sendJsonMessage(method, jsonObject.toString(), 1, false);
    }

    public void sendResponsError(String method, String error) {
        JSONObject jsonObject = new JSONObject();

        try {
            jsonObject.put("method",method);
            jsonObject.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonObject.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonObject.put("builDong",SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,SettingsHelper.ADMIN__BUILDING_NUMBER));
            jsonObject.put("builHo",SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER,SettingsHelper.ADMIN__UNIT_NUMBER));
            jsonObject.put("device","lobby");
            jsonObject.put("result","false");
            jsonObject.put("error",error);


        } catch (Exception e) {
            Log.e(TAG, "websocket response-error:" + e.getMessage(), e);
            try {
                jsonObject.put("method",method);
                jsonObject.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
                jsonObject.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
                jsonObject.put("builDong",SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,SettingsHelper.ADMIN__BUILDING_NUMBER));
                jsonObject.put("builHo",SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER,SettingsHelper.ADMIN__UNIT_NUMBER));
                jsonObject.put("device","lobby");
                jsonObject.put("result","false");
                jsonObject.put("error", e.getMessage());

            } catch (JSONException ex) {
                throw new RuntimeException(ex);
            }
        }
        sendJsonMessage(method, jsonObject.toString(), 1, false);
    }


    public String sendRequest(String functionId, String json, int trial) {
        return sendJsonMessage(functionId, json, trial, true);
    }

    public String sendJsonMessage(String functionId, String json, int trial, boolean isReq) {
        if (isConnected()) {
            try {
                if (!StringHelper.isEmpty(functionId)) {
                    synchronized (syncObject) {
                        jsonMessageQueue.add(new JsonMessage(functionId, json, trial, isReq));
                    }
                    if (!messageQueuePopRunning) {
                        serviceHandler.removeCallbacks(messageQueuePop); //always remove first
                        serviceHandler.postDelayed(messageQueuePop, 100);
                    }
                    return "";
                }
            } catch (JsonSyntaxException e) {
                Log.e(TAG, e.getMessage(), e);
            }
        }
        else {
            Logger.e(TAG, "WebSocket server is not connected");
        }
        return ComplexWsHelper.REQ_FAILED;
    }

    private void sendEmulatedMessage(String functionId, @RawRes int rawFile) {
        if (SystemInfo.isEmulator()) {
            Logger.d(TAG, "sendRequestInternal = " + functionId);
            serviceHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    String content = StorageHelper.readRawFile(getApplicationContext(), rawFile);
                    onChannelMessage(complexClient, content);
                }
            }, 300);
        }
    }
    private synchronized boolean sendMessageResponse(String method, String json, int trials, boolean isReq) {
        if (isConnected()) {
            if (StringHelper.isEmpty(method)) return false;
            if (SystemInfo.isEmulator()) {
                Logger.d(TAG, "send message = " + method + ", message = " + json);
            }

            if(complexClient != null && complexClient.isConnected()) {
              complexClient.sendRequest(json);
              return true;
            }
        }
        return false;
    }
    private synchronized boolean sendMessageInternal(String functionId, String json, int trials, boolean isReq) {
        if (isConnected()) {
            if (StringHelper.isEmpty(functionId)) return false;
            if (SystemInfo.isEmulator()) {
                Logger.d(TAG, "send message = " + functionId + ", message = " + json);
            }
            switch(functionId) {
                /* 월패드 초기화 인증 */
                case FunctionID.LOGIN_REQ:
                    try {
                        if(complexClient != null && complexClient.isConnected()) {
                            if(!provisionDone) {
                                CsUtils.resetUUID();
                                PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
                                int updated = (int) Settings.Global.getInt(getContentResolver(), "update_completed_restart_required", 0);
                                String updateType = CsUtils.Upgrade_None;
                                if (updated > 0) {
                                    Settings.Global.putInt(getContentResolver(), "update_completed_restart_required", 0);
//                                    updateType = updated == 1 ? CsUtils.Upgrade_Success:CsUtils.Upgrade_Fail;
                                }

                                Log.d("****", String.valueOf(complexClient.getPort()));
                                Log.d("****", String.valueOf(packageInfo.versionName));
                                Log.d("****", String.valueOf(updateType));

                                QLoginReq loginReq = new QLoginReq(true, complexClient.getPort(), packageInfo.versionName, updateType);
                                Logger.d(FunctionID.LOGIN_REQ, loginReq.toJSONString());
                                //complexClient.sendRequest(loginReq.toJSONString());

                                provisionDone(); //임시로
                            } else {
                                if (StringHelper.isEmpty(json)) {
                                    complexClient.sendResponse(json);
                                }
                            }
                            if (SystemInfo.isEmulator()) {
                            //    sendEmulatedMessage(FunctionID.LOGIN_REQ, R.raw.cs_xlogin_request);
                                return true;
                            }
                            return true;
                        }
                    }
                    catch (PackageManager.NameNotFoundException e) {
                        e.printStackTrace();
                    }
                    break;
                /* 소프트웨어 업그레이드(버전확인요청) */
                case FunctionID.APPLY_REQUEST:
                    if(complexClient != null && complexClient.isConnected()) {
                        if(provisionDone && !StringHelper.isEmpty(json)) {
                            // provision이 끝나면 json 메시지 그대로 보낸다.
                            complexClient.sendRequest(json);
                        } else {
                            QApplyRequest applyRequest = new QApplyRequest(true);
                            complexClient.sendRequest(applyRequest.toString(false));
                            if (SystemInfo.isEmulator()) {
                                sendEmulatedMessage(FunctionID.APPLY_REQUEST, R.raw.cs_xapply_request);
                                return true;
                            }
                        }
                    }
                    break;
                /* 개별 설정정보 조회 요청 */
                case FunctionID.SPECIFIC_INFO_REQ:
                    if(complexClient != null && complexClient.isConnected()) {
                        if (!StringHelper.isEmpty(json)) {
                            // 단지 서버 -> 월패드로 조회를 한 경우에 대한 res
                            complexClient.sendResponse(json);
                        } else {
                            // 월패드 -> 단지서버로 조회를 한 경우에 대한 req
                            QSpecificInfoRsp specificInfoRsp = new QSpecificInfoRsp("all");
                            //Logger.d(TAG, "sendMessageInternal = " + FunctionID.SPECIFIC_INFO_REQ);
                            complexClient.sendRequest(specificInfoRsp.toString(false));
                        }
                        if (SystemInfo.isEmulator()) {
                            sendEmulatedMessage(FunctionID.SPECIFIC_INFO_REQ, R.raw.cs_xspecific_info_request);
                            return true;
                        }
                    }
                    break;
                /* 전화 환경 정보 조회 요청 */
                case FunctionID.PHONE_CONFIG_REQ:
                    if (complexClient != null && complexClient.isConnected()) {
                        Logger.d(TAG, "sendMessageInternal = " + FunctionID.PHONE_CONFIG_REQ);
                        if(isReq)
                            complexClient.sendRequest(json);
                        else
                            complexClient.sendResponse(json);
                    }
                    break;
                /* 월패드 재시작 통보 */
                case FunctionID.RESTART_NOTIFY:
                    if (complexClient != null && complexClient.isConnected()) {
                        Logger.d(TAG, "sendMessageInternal = " + FunctionID.RESTART_NOTIFY);
                        complexClient.sendRequest(json);
                    }
                    break;
                /* 시간 정보 요청 */
                case FunctionID.TIMESTAMP_REQ:
                    if (complexClient != null && complexClient.isConnected()) {
                        QTimestampReq timestampReq = new QTimestampReq();
                        //Logger.d(FunctionID.TIMESTAMP_REQ, timestampReq.toString());
                        complexClient.sendRequest(timestampReq.toString(false));
                        if (SystemInfo.isEmulator()) {
                            sendEmulatedMessage(FunctionID.TIMESTAMP_REQ, R.raw.cs_xtimestamp_req);
                            return true;
                        }
                    }
                    break;
                case FunctionID.LOBBY_IO_USER_REQ_CARD:
                    if (complexClient != null && complexClient.isConnected()) {
                        if (!provisionDone) {
                            QLobbyIOUserReq cardRequest = new QLobbyIOUserReq(true);
                            cardRequest.data.lobbyIOUserType = QLobbyIOUserReq.TYPE_CARD;
                            cardRequest.data.dataFlag = QLobbyIOUserReq.FLAG_WHOLE;
                            complexClient.sendRequest(cardRequest.toString(false));
                            if (SystemInfo.isEmulator()) {
                                sendEmulatedMessage(FunctionID.LOBBY_IO_USER_REQ, R.raw.cs_x_lobby_io_user_req_card);
                                return true;
                            }
                            break;
                        }
                    }
                    break;
                case FunctionID.LOBBY_IO_USER_REQ_PWD:
                    if (complexClient != null && complexClient.isConnected()) {
                        if (!provisionDone) {
                            QLobbyIOUserReq pwRequest = new QLobbyIOUserReq(true);
                            pwRequest.data.lobbyIOUserType = QLobbyIOUserReq.TYPE_PASSWORD;
                            pwRequest.data.dataFlag = QLobbyIOUserReq.FLAG_WHOLE;
                            complexClient.sendRequest(pwRequest.toString(false));
                            if (SystemInfo.isEmulator()) {
                                sendEmulatedMessage(FunctionID.LOBBY_IO_USER_REQ, R.raw.cs_x_lobby_io_user_req_pwd);
                                return true;
                            }
                            break;
                        }
                    }
                    break;
                case FunctionID.LOBBY_IO_USER_REQ:
                    /* 양방향 */
                    if (complexClient != null && complexClient.isConnected()) {
                        if (!provisionDone) {
                            QLobbyIOUserReq pwRequest = new QLobbyIOUserReq(true);
                            pwRequest.data.lobbyIOUserType = QLobbyIOUserReq.TYPE_PASSWORD;
                            pwRequest.data.dataFlag = QLobbyIOUserReq.FLAG_WHOLE;
                            complexClient.sendRequest(pwRequest.toString(false));

                            QLobbyIOUserReq cardRequest = new QLobbyIOUserReq(true);
                            cardRequest.data.lobbyIOUserType = QLobbyIOUserReq.TYPE_CARD;
                            cardRequest.data.dataFlag = QLobbyIOUserReq.FLAG_WHOLE;
                            complexClient.sendRequest(cardRequest.toString(false));

                            break;
                        }
                        if (isReq)
                            complexClient.sendRequest(json);
                        else
                            complexClient.sendResponse(json);
                        Logger.d(TAG, "sendMessageInternal = " + FunctionID.LOBBY_IO_USER_REQ);
                    }
                    break;
                case FunctionID.WEATHER_INFO_REQ:
                    if(gatewayClient != null && gatewayClient.isConnected()) {
                        Logger.d(TAG, "----- sending to GATEWAY / message starts -----");
                        gatewayClient.sendRequest(json);
                        Logger.d(TAG, "----- sending to GATEWAY / message ends -----");
                    }
                    break;
                default:
                    if (complexClient != null && complexClient.isConnected()) {
                        if(isReq)
                            complexClient.sendRequest(json);
                        else
                            complexClient.sendResponse(json);
                    }
                    break;
            }
        }
        return false;
    }

    private void tryConnecting() {
        String serverIp = (String)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_IP, "20.39.198.22");
        //int serverPort = (Integer)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT, 28089);

        if(!StringHelper.isEmpty(serverIp) ) {
            //ReachableCheck.start(serverIp, this::connect2ComplexClientAfterReachableCheck);
            Log.d(TAG, "ws server :" + serverIp);

            ConnectableCheck.start(serverIp, getApplicationContext(), this::connect2ComplexClientAfterReachableCheck);
        } else {
            Log.d(TAG, " ws server failed");
            Logger.d(TAG, "ws server :" + (String)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_IP, "20.39.198.22"));
            Logger.d(TAG, "ws server :" + (String)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT, 28098));
        }
    }

    private void testisGood(String msg) {
        Log.d(TAG, "I love you");
    }

    private void connect2ComplexClientAfterReachableCheck(boolean reachable) {
        if(reachable) {
            serviceHandler.post(() -> {
                // create client socket in main thread
                //String serverPort = (String)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT, "28089");
                String serverUri = (String) SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_IP, "20.39.198.22");
                //Log.d(TAG, "connect2ComplexClientAfterReachableCheck" + serverUri);
                complexClient = ComplexWsClient.create(getApplicationContext(),
                        false, serverUri, CS_DEFAULT_ROUTE, ComplexWsService.this);
                // provisioning 을 다시 해야한다.
                resetProvisioning();
                complexClient.startConnecting();
            }); // if reachable == true
        } else {
            Logger.d(TAG, "failed ws server ip:" + (String)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_IP, "20.39.198.22"));
            //Logger.d(TAG, "failed ws server port:" + (String)SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT, "28089"));
        }

    }

    private void tryConnectingGateway() {
        if(gatewayClient != null && gatewayClient.isConnected()) {
            gwServiceHandler.removeCallbacksAndMessages(null);
            gatewayClient.disconnect();
        }

        XLoginReq loginReq = ComplexWsHelper.getLoginReq(getApplicationContext());
        if(CsUtils.validateLoginReq(loginReq)) {
            String gwServerIp;
            String gwServerPort;
            if (GW_TEST_SERVER) {
                gwServerIp = "20.39.198.22"; // TEST SERVER
                gwServerPort = "28088"; // TEST SERVER
            } else {
                gwServerIp = loginReq.data.addressInfo.complexGwServerIP;
                gwServerPort = loginReq.data.addressInfo.complexGwServerPort;
            }
            if (!StringHelper.isEmpty(gwServerIp) && !StringHelper.isEmpty(gwServerPort)) {
                ReachableCheck.start(gwServerIp, this::connect2GatewayClientAfterReachableCheck);
            }
        }
    }

    private void connect2GatewayClientAfterReachableCheck(boolean reachable) {
        if(reachable) {
            serviceHandler.post(() -> {
                // create client socket in main thread
                XLoginReq loginReq = ComplexWsHelper.getLoginReq(getApplicationContext());
                if (CsUtils.validateLoginReq(loginReq)) { // this is already checked, but just do it again
                    String gwServerIp;
                    String gwServerPort;
                    if (GW_TEST_SERVER) {
                        gwServerIp = "192.168.0.248"; // TEST SERVER
                        gwServerPort = "8020"; // TEST SERVER
                    } else {
                        gwServerIp = loginReq.data.addressInfo.complexGwServerIP;
                        gwServerPort = loginReq.data.addressInfo.complexGwServerPort;
                    }

                    try {
                        Logger.e(TAG, "trying to connect to gateway server [" + gwServerIp + ":" + gwServerPort + "]");
                        int port = Integer.parseInt(gwServerPort);
                        gatewayClient = ComplexWsClient.createUnsafe(getApplicationContext(),
                                true, gwServerIp, port, GW_DEFAULT_ROUTE, ComplexWsService.this);
                        gatewayClient.startConnecting();
                    } catch (NumberFormatException e) {
                        e.printStackTrace();
                    }
                }
            });
        }
        else {
            Logger.e(TAG, "not reachable gateway server ");
            // reachable == true
        }
    }
    /**
     * Send a weather request every 10 minutes.
     */
    private void requestWeatherPeriodically() {
        gwServiceHandler.removeCallbacks(weatherRequestRunnable);
        Calendar calendar = Calendar.getInstance();
        if(calendar.get(Calendar.MINUTE) % 10 == 0) {
            QWeatherInfo weatherInfo = new QWeatherInfo();
            Logger.d(FunctionID.WEATHER_INFO_REQ, weatherInfo.toString());
            //RestApi 호출
            ComplexWsService.this.sendRequest(FunctionID.WEATHER_INFO_REQ,
                    weatherInfo.toString(), 1);
        }
        gwServiceHandler.postDelayed(weatherRequestRunnable, WEATHER_REQ_IN_MILLIS);
    }

    // ------------- WebSocket Client Event  ------------- //

    @Override
    public void onChannelOpened(WebSocketClient client) {
        if(client!= null) {
            if (client.equals(complexClient)) {
                Logger.e(TAG, "ComplexClient - onChannelOpened!!!...");
                // connecting state (??)
                Intent intent = new Intent(ACTION_CONNECTION_STATUS_CHANGED);
                intent.putExtra("status", "open");
                localBroadcastManager.sendBroadcast(intent);
                resetProvisioning();
                serviceHandler.removeCallbacksAndMessages(null); // remove all remaining messages
                serviceHandler.postDelayed(provisioningTask, 1000);
                try {
                    int size = mCallbacks.beginBroadcast();
                    for (int i = 0; i < size; i++) {
                        mCallbacks.getBroadcastItem(i).onCSChannelOpened();
                    }
                    mCallbacks.finishBroadcast();
                }catch(Exception e) {
                    e.printStackTrace();
                }
                stopSendingMessages();
                startSendingMessages();

            } else if (client.equals(gatewayClient)) {
                Logger.e(TAG, "GatewayClient onChannelOpened!!!...");
                try {
                    int size = mCallbacks.beginBroadcast();
                    for (int i = 0; i < size; i++) {
                        mCallbacks.getBroadcastItem(i).onGWChannelOpened();
                    }
                    mCallbacks.finishBroadcast();
                }catch(Exception e) {
                    e.printStackTrace();
                };
                gwServiceHandler.removeCallbacksAndMessages(null);
                gwServiceHandler.postDelayed(weatherRequestRunnable, 3000);
            }
        }
    }

    @Override
    public void onChannelConnected(WebSocketClient client) {
        if(client!= null) {
            if (client.equals(complexClient)) {
                // connected - we can communicate!!
                Intent intent = new Intent(ACTION_CONNECTION_STATUS_CHANGED);
                intent.putExtra("status", "connected");
                localBroadcastManager.sendBroadcast(intent);
                // start message Queue Handling..
                serviceHandler.removeCallbacks(messageQueuePop);
                serviceHandler.postDelayed(messageQueuePop, 100);
            } else if (client.equals(gatewayClient)) {
                Logger.e(TAG, "GatewayClient onChannelConnected!!!...");
            }
        }
    }

    public void onEmulatedMessage(String message) {
        onChannelMessage(complexClient, message);
    }

    @Override
    public void onChannelMessage(WebSocketClient client, String message) {
        boolean isRes = true;
        if(LauncherApp.isUpdating()) {
            Logger.e(TAG, "------------------- The system is updating ------------------");
            Logger.e(TAG, "------------------- Ignore server message ------------------");
            return;
        }
        String xMethod = parseMethod(message);
        if(xMethod == null) return;
        switch(xMethod) {
            /* 로비폰 초기화 인증 */

            case "connected":
                process_FunctionID_LOGIN_LOBBY_REQ(xMethod, message);
                break;

            /* 소프트웨어 업그레이드(버전확인요청) */
            case "versioninfo":
                if(!provisionDone) {
                    process_FunctionID_APPLY_LOBBY_REQ(xMethod, message);
                } else {
                    process_FunctionID_APPLY_LOBBY_REQ_NORMAL(xMethod, message);
                }
                break;
            /* 시간 정보 요청 */
            case "weatherinfo":
                process_FunctionID_WEATHER_INFO_REQ(null, message);

                /* broadcasting 하지 않는다. */
                return;
            case "device/conn/check":
                //process_check_device_conn(xMethod, message);
                break;
            case "update/name":
                process_change_lobby_name(xMethod, message);
                break;
            case "update/bt/rssi":
                process_change_bt_rssi(xMethod, message);
                break;
            case "update/usage":
                process_change_usage(xMethod, message);
                break;
            case "check/firmware/update":
                process_check_last_sw_updated(xMethod, message);
                break;
            case "update/bt":
                process_change_bt_enable(xMethod, message);
                break;
            case "update/qr":
                process_change_qr_enable(xMethod, message);
                break;
            case "update/autoupdate":
                process_change_auto_update(xMethod, message);
                break;
            case "update/ui/brightness":
                process_change_brightness(xMethod, message);
                break;
            case "update/ui/time":
                process_change_time_enable(xMethod, message);
                break;
            case "update/ui/weather":
                process_change_weather_enable(xMethod, message);
                break;
            case "update/ui/notice":
                process_change_notice_enable(xMethod, message);
                break;
            case "update/ui/ad":
                process_change_ad_enable(xMethod, message);
                break;
            case "update/ui/post":
                process_change_post_enable(xMethod, message);
                break;
            case "update/ui/parkingloc":
                process_change_parking_loc(xMethod, message);
                break;
            case "update/sound/phonecall":
                process_change_phonecall_sound(xMethod, message);
                break;
            case "update/sound/call":
                process_change_call_sound(xMethod, message);
                break;
            case "update/sound/alarm":
                process_change_alarm_sound(xMethod, message);
                break;
            case "update/sound/button":
                process_change_button_sound(xMethod, message);
                break;
            case "update/sound/ad":
                process_change_ad_sound(xMethod, message);
                break;
            case "update/elv/password":
                process_change_elv_password(xMethod, message);
                break;
            case "update/elv/call":
                process_change_elv_call(xMethod, message);
                break;
            case "update/elv/bt":
                process_change_elv_bt(xMethod, message);
                break;
            case "update/elv/card":
                process_change_elv_card(xMethod,message);
                break;
            case "update/elv/qr":
                process_change_elv_qr(xMethod,message);
                break;
            case "update/elv/delay":
                process_change_elv_delay(xMethod, message);
                break;
            case "update/password/gate":
                process_change_common_pwd(xMethod, message);
                break;
            case "update/password/office":
                process_change_master_pwd(xMethod, message);
                break;
            case "register/resipwd":
                process_change_reg_pwd(xMethod, message);
                break;
            case "delete/resipwd":
                process_change_del_pwd(xMethod, message);
                break;
            case "register/card":
                process_change_reg_card(xMethod, message);
                break;
            case "register/card/all":
                process_change_reg_card_all(xMethod, message);
                break;
            case "delete/card":
                process_change_del_card(xMethod, message);
                break;
            case "update/construct":
                break;
            case "update/autocard":
                break;
            case "update/gate/sensor":
                break;
            case "update/term":
                break;
            case "update/qr/led":
                break;
            case "update/qr/mode":
                break;
            case "patrol/on":
                process_change_patrolState(xMethod, "O");
                break;
            case "patrol/off":
                process_change_patrolState(xMethod, "X");
                break;
            case "patrol/mode":
                process_change_patrolMode(xMethod, message);
            case "ok":
                //process_change_patrolState(xMethod, message);
                isRes =false;
                break;
            case "OK":
                isRes =false;
            case "update/partrol/time":
                break;
            case "update/setting/movingmode":
                process_change_movingmode(xMethod,message);
                break;
            case "register/notice":
                break;
            case "delete/notice":
                break;
            case "gate/open":
                break;
            case "update/setting/sleeptime":
                process_change_sleeptime(xMethod, message);
                break;
            case "update/swupdate":
                process_change_update_sw(xMethod, message);
                break;
            case "update/setting/camAperture":
                process_change_cam_aperture(xMethod, message);
                // camAperture 설정 처리
                break;
            case "update/setting/extSwitchMode":
                process_change_extSwitchMode(xMethod, message);
                // extSwitchMode 설정 처리
                break;
            case "update/setting/extSwitchFlag":
                process_change_extSwitchFlag(xMethod, message);
                // extSwitchFlag 설정 처리
                break;
            case "update/setting/switchMode":
                process_change_switchMode(xMethod, message);
                // switchMode 설정 처리
                break;
            case "update/setting/gateTimer":
                process_change_gateTimer(xMethod, message);
                // gateTimer 설정 처리
                break;
            case "update/setting/proxDistance":
                // proxDistance 설정 처리
                break;
            case "update/setting/proxSwitch":
                process_change_proxSwitch(xMethod, message);
                // proxSwitch 설정 처리
                break;
            case "update/setting/autoProd":
                // autoProd 설정 처리
                break;
            case "update/setting/resiPwdUseFlag":
                process_change_resiPwdUseFlag(xMethod, message);
                // resiPwdUseFlag 설정 처리
                break;
            case "update/setting/fanTemperature":
                // fanTemperature 설정 처리
                break;
            case "update/setting/snapshotMode":
                // snapshotMode 설정 처리
                break;
            case "update/setting/dooropenusage":
                process_change_dooropenusage(xMethod, message);
                // autoGate 설정 처리
                break;
            case "update/setting/proxFlag":
                // proxFlag 설정 처리
                process_change_motionSensor(xMethod, message);
                break;
        }
        if( isRes ) sendResponseNew(xMethod);

        int size = mCallbacks.beginBroadcast();
        for(int i=0; i<size; i++) {
            try {
                mCallbacks.getBroadcastItem(i).onMessageReceived("", message);
            } catch (RemoteException e) {
                Log.d(TAG, e.getMessage(),e);
            }
        }
        mCallbacks.finishBroadcast();
    }

    private void process_change_parking_loc(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            int flag = Integer.parseInt(jsonObject.optString("flag","O"));
            SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, flag);

        } catch(JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_motionSensor(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            String flag = jsonObject.optString("flag","1");
            SettingsHelper.set(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR, flag.equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }

    }

    private void process_change_patrolState(String xMethod, String flag) {
        try {
            SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_PATROLSTATE, flag);
        } catch (Exception e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }
    private void process_change_patrolMode(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            String flag = jsonObject.optString("patrolModeCode","O1");
            SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_PATROLSTATE_MODE, flag);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_dooropenusage(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            String flag = jsonObject.optString("doorOpenUsage","X");
            String flag2 = jsonObject.optString("doorOpenType","detect");

            SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_USE, flag);
            SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_TYPE, flag2);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_resiPwdUseFlag(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            String flag = jsonObject.optString("flag","O");

            SettingsHelper.set(SettingsHelper.ADMIN__USE_PASSWORD, flag.equals("O"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_proxSwitch(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            String flag = jsonObject.optString("flag","1");

            SettingsHelper.set(SettingsHelper.ADMIN__USE_DOOR_ID_SENSOR, flag.equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_gateTimer(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            int sTimer = 15;
            int timer = jsonObject.optInt("time",15);

            SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, timer);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_switchMode(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            int mode = jsonObject.getInt("mode");

            SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE, mode == 1);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_extSwitchFlag(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            int mode = jsonObject.getInt("mode");

            SettingsHelper.set(SettingsHelper.ADMIN__EXT_DOOR_OPEN_PORT_USE, mode == 1);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_extSwitchMode(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            int mode = jsonObject.getInt("mode");

            SettingsHelper.set(SettingsHelper.ADMIN__EXT_DOOR_OPEN_PORT_TYPE, mode == 1);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_cam_aperture(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            int camAperture = jsonObject.getInt("camAperture");
            if (camAperture > 90 ) camAperture = 90;
            if (camAperture < 10 ) camAperture = 10;

            SettingsHelper.set(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE, camAperture);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_check_device_conn(String xMethod, String message) {
        JSONObject responseObt = new JSONObject();
        try {
            // 필드 추가
            responseObt.put("method", "device/conn/check");
            responseObt.put("device", "lobby");
            responseObt.put("code", "100");
            responseObt.put("serialCode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            responseObt.put("builCode", SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,"0004"));

        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
        if(complexClient != null && complexClient.isConnected()) {
                complexClient.sendResponse(String.valueOf(responseObt));
        }
    }

    private void process_change_update_sw(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            String version = jsonObject.optString("lastversion");
            if(UpdateHelper.isVersionUpdated(version)) {
                UpdateHelper.showUpdateConfirmDialog();
            }
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_sleeptime(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            int sTimer = 15000;
            int timer = jsonObject.optInt("time",15);
            //Log.d("Sleep Time", "sleep time selected -> " + timer);
            switch(timer) {
                case 15:
                    break;
                case 30: sTimer=30000;break;
                case 60: sTimer=60000;break;
                case 180: sTimer=180000;break;
                case 300: sTimer=300000;break;
                case 0: sTimer=0;break;
            }
            SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, sTimer);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }

    }

    private void process_change_elv_delay(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_DELAY_TIME, jsonObject.getInt("time"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_elv_qr(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_QR, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_elv_card(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_CARD, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_elv_bt(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_BT, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_elv_call(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_ANS, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_elv_password(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_PWD, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_ad_sound(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ADS_VOLUME, jsonObject.getInt("volume"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_button_sound(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__BUTTON_VOLUME, jsonObject.getInt("volume"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_alarm_sound(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ALERT_VOLUME, jsonObject.getInt("volume"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_call_sound(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__RING_VOLUME, jsonObject.getInt("volume"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_phonecall_sound(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__CALL_VOLUME, jsonObject.getInt("volume"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_post_enable(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_ad_enable(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_AD, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_notice_enable(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_ANNOUNCE, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_weather_enable(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_WEATHER, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_time_enable(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_TIME, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_movingmode(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__MOVEMODE_ON, jsonObject.getString("flag").equals("1"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_del_card(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            String dong = jsonObject.getString("builDong");
            String ho = jsonObject.getString("builHo");
            JSONArray cardNo = jsonObject.getJSONArray("cardNo");

            for (int i = 0; i < cardNo.length(); i++) {
                String card = cardNo.getString(i);
                RFCardDBHelper.removeItem(dong,ho,card);
                Logger.d(TAG, " rfcard remove by remote " + dong +"," + ho + "," + card);
            }

        } catch (JSONException e) {
            Log.e(TAG, "process_change_del_card", e);
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_reg_card_all(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            JSONArray jsonArray = jsonObject.getJSONArray("carddata");

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject card = jsonArray.getJSONObject(i);
                String dong = card.getString("builDong");
                String ho = card.getString("builHo");
                String cardNo = card.getString("cardNo");
                RFCardDBHelper.insertItem(System.currentTimeMillis(),dong, ho, cardNo,"server");
                Logger.d(TAG, " rfcard saved by remote " + dong +"," + ho + "," + cardNo);
            }

        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_reg_card(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            String dong = jsonObject.getString("builDong");
            String ho = jsonObject.getString("builHo");
            String cardNo = jsonObject.getString("cardNo");

            boolean isExist = RFCardDBHelper.hasCardNumber(cardNo);
            if( isExist) {
                sendResponsError(xMethod, "cardNo duplicated");
            } else {
                RFCardDBHelper.insertItem(System.currentTimeMillis(),dong, ho, cardNo,"server");
            }
            Logger.d(TAG, " rfcard saved by remote " + dong +"," + ho + "," + cardNo);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_master_pwd(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN_PASSWORD, jsonObject.getString("password"));
            Logger.d(TAG, " change lobby master password " + jsonObject.getString("password"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_common_pwd(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_PASSWORD, jsonObject.getString("password"));
            Log.d(TAG, " change lobby common password " + jsonObject.getString("password"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_brightness(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS_INDEX, jsonObject.getInt("brightness"));
            Logger.d(TAG, " change brightness " + jsonObject.getInt("brightness"));
            if(!SystemInfo.isEmulator()) {
                Settings.System.putInt(getApplicationContext().getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS, mapInputToBrightness(jsonObject.getInt("brightness")));
            }
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private int mapInputToBrightness(int input) {
        if (input < 1) input = 1;
        if (input > 10) input = 10;

        // 변환 계산
        return 1 + (int) ((input - 1) * (254.0 / 9.0));
    }

    private void process_change_auto_update(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__AUTO_SW_UPDATE, jsonObject.getString("flag").equals("1"));
            Logger.d(TAG, " change auto AUTO_SW_UPDATE " + jsonObject.getInt("flag"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_qr_enable(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_QR, jsonObject.getString("flag").equals("1"));
            Logger.d(TAG, " change qr enable " + jsonObject.getInt("flag"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_bt_enable(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_BLUETOOTH, jsonObject.getString("flag").equals("1"));
            //modul에게 전달 필요
            Logger.d(TAG, " change bt enable " + jsonObject.getInt("flag"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_bt_rssi(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__BLUETOOTH_STRENGTH, jsonObject.getInt("rssi"));
            //modul에게 전달 필요
            Logger.d(TAG, " change bt rssi " + jsonObject.getInt("rssi"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_check_last_sw_updated(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__LAST_SW_UPDATED, jsonObject.getString("release date"));
            Logger.d(TAG, " check last update sw " + jsonObject.getString("release date"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_usage(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);

            if( jsonObject.getString("usage").equals("0")) {
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_RESIDENTIAL);
            } else if (jsonObject.getString("usage").equals("1")) {
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_COMMON_PUBLIC);
            } else if (jsonObject.getString("usage").equals("2")) {
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_PARKING);
            } else if (jsonObject.getString("usage").equals("3")) {
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_ROOFTOP);
            }
            Logger.d(TAG, " change usage " + jsonObject.getInt("usage"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_lobby_name(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            SettingsHelper.set(SettingsHelper.ADMIN__DEVICE_NAME, jsonObject.getString("name"));
            Logger.d(TAG, " change lobby name " + jsonObject.getString("name"));
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_del_pwd(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            String dong = jsonObject.getString("builDong");
            String ho = jsonObject.getString("builHo");
            String pwd = jsonObject.getString("password");

            PasswordDBHelper.removeAll(dong, ho);

            Logger.d(TAG, " builHo Password DB updated/saved " + dong +"," + ho);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private void process_change_reg_pwd(String xMethod, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            String dong = jsonObject.getString("builDong");
            String ho = jsonObject.getString("builHo");
            String pwd = jsonObject.getString("password");

            PasswordDBHelper.removeAll(dong, ho);
            PasswordDBHelper.insertItem(System.currentTimeMillis(),dong, ho, pwd,
                    "server");
            Logger.d(TAG, " builHo Password DB updated/saved " + dong +"," + ho);
        } catch (JSONException e) {
            sendResponsError(xMethod, e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public void onChannelMessage2(WebSocketClient client, String message) {

        if(LauncherApp.isUpdating()) {
            Logger.e(TAG, "------------------- The system is updating ------------------");
            Logger.e(TAG, "------------------- Ignore server message ------------------");
            return;
        }

        XHeader xHeader = parseHeader(message);
        if(xHeader == null) return;
        switch(xHeader.functionID) {
            /* 월패드 초기화 인증 */
            case FunctionID.LOGIN_REQ:
                process_FunctionID_LOGIN_REQ(xHeader, message);
                break;
            /* 소프트웨어 업그레이드(버전확인요청) */
            case FunctionID.APPLY_REQUEST:
                if(!provisionDone) {
                    process_FunctionID_APPLY_REQ(xHeader, message);
                } else {
                    process_FunctionID_APPLY_REQ_NORMAL(xHeader, message);
                }
                break;
            /* 개별 설정정보 조회 요청 */
            case FunctionID.SPECIFIC_INFO_REQ:
                process_FunctionID_SPECIFIC_INFO_REQ(xHeader, message);
                break;
            /* 개별 설정 요청 */
            case FunctionID.SPECIFIC_INFO_SET:
                process_FunctionID_SPECIFIC_INFO_SET(xHeader, message);
                break;
            case FunctionID.OPTION_INFO_REQ:
                process_FunctionID_OPTION_INFO_REQ(xHeader, message);
                return;
            case FunctionID.OPTION_INFO_SET:
                process_FunctionID_OPTION_INFO_SET(xHeader, message);
                return;
            /* 전화 환경정보 조회 요청 */
            case FunctionID.PHONE_CONFIG_REQ:
                process_FunctionID_PHONE_CONFIG_REQ(xHeader, message);
                break;
            /* 전화 환경정보 설정 요청 */
            case FunctionID.PHONE_CONFIG_SET:
                process_FunctionID_PHONE_CONFIG_SET(xHeader, message);
                break;
            /* 월패드 재시작 요청 */
            case FunctionID.RESTART_REQ:
                process_FunctionID_RESTART_REQ(xHeader, message);
                break;
            /* 월패드 초기화 후 재시작 요청 */
            case FunctionID.RESET_REQ:
                process_FunctionID_RESET_REQ(xHeader, message);
                break;
            case FunctionID.LOBBY_IO_USER_REQ:
                process_FunctionID_LOBBY_IO_USER_REQ(xHeader, message);
                break;
            /* 시간 정보 요청 */
            case FunctionID.TIMESTAMP_REQ:
                process_FunctionID_TIMESTAMP_REQ(xHeader, message);
                /* broadcasting 하지 않는다. */
                return;
            case FunctionID.VERSION_INFO_REQ:
                process_FunctionID_VERSION_INFO_REQ(xHeader, message);
                return;
            case FunctionID.WEATHER_INFO_REQ:
                process_FunctionID_WEATHER_INFO_REQ(xHeader, message);
                return;
            case FunctionID.FIRE_ALARM_NOTIFY:
                process_FunctionID_FIRE_ALARM_NOTIFY(xHeader, message);
                break;
            case FunctionID.FIRE_TO_NORMAL_REQ:
                process_FunctionID_FIRE_TO_NORMAL_REQ(xHeader, message);
                break;
            case FunctionID.UNRECEIVED_PARCEL_REQ:
                process_FunctionID_UNRECEIVED_PARCEL_REQ(xHeader, message);
                break;
            case FunctionID.UNRECEIVED_PARCEL_SYNC_REQ:
                process_FunctionID_UNRECEIVED_PARCEL_SYNC_REQ(xHeader, message);
                break;
            case FunctionID.LOBBY_IO_USER_SET:
                process_FunctionId_LOBBY_IO_USER_SET(xHeader, message);
                break;
        }

        int size = mCallbacks.beginBroadcast();
        for(int i=0; i<size; i++) {
            try {
                mCallbacks.getBroadcastItem(i).onMessageReceived(xHeader.functionID, message);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        mCallbacks.finishBroadcast();
    }

    @Override
    public void onChannelClose(WebSocketClient client, final String reason) {

        if(client!= null) {
            if (client.equals(complexClient)) {

                Logger.e(TAG, "Connection Closed... connection retry in 10 sec");
                postProcessOnChannelClosure();
                try {
                    int size = mCallbacks.beginBroadcast();
                    for (int i = 0; i < size; i++) {
                        mCallbacks.getBroadcastItem(i).onCSChannelClosed();
                    }
                    mCallbacks.finishBroadcast();
                } catch (Exception e) {
                    // 서버와의 접속이 동시에 끊어지면 beginBroadcast() 에서 에러 발생.
                    e.printStackTrace();
                }

            } else if (client.equals(gatewayClient)) {
                Logger.e(TAG, "GatewayClient onChannelClose!!!...");
                try {
                    int size = mCallbacks.beginBroadcast();
                    for (int i = 0; i < size; i++) {
                        mCallbacks.getBroadcastItem(i).onGWChannelClosed();
                    }
                    mCallbacks.finishBroadcast();
                } catch (Exception e) {
                    // 서버와의 접속이 동시에 끊어지면 beginBroadcast() 에서 에러 발생.
                    e.printStackTrace();
                }
                Logger.e(TAG, "GatewayClient connect retrial in 1 minute");
                gwServiceHandler.removeCallbacksAndMessages(null);
                gwServiceHandler.postDelayed(gwServiceConnectionRunnable, CONN_TRY_IN_MILLIS);
            }
        } else {
            Logger.d(TAG, "onChannelClose is Called But Client is null.");
        }
    }

    private void postProcessOnChannelClosure() {
        messageQueuePopRunning = false;
        serviceHandler.removeCallbacksAndMessages(null);
        // connection 이 끊어지면 10초 후 재시도
        serviceHandler.postDelayed(serviceConnectionRunnable, CONN_TRY_IN_MILLIS);
        Intent intent = new Intent(ACTION_CONNECTION_STATUS_CHANGED);
        intent.putExtra("status", "close");
        localBroadcastManager.sendBroadcast(intent);
    }

    @Override
    public void onChannelError(WebSocketClient client, String description) {
        if(client!= null) {
            if (client.equals(complexClient)) {
                Logger.e(TAG, "Connection Error... connection retry in 1 minute");
                messageQueuePopRunning = false;
                serviceHandler.removeCallbacksAndMessages(null);
                // 에러가 발생하면 connection 종료 후 재시도
                complexClient.disconnect();
                // 1분 후 재시도
                serviceHandler.postDelayed(serviceConnectionRunnable, ERROR_TRY_IN_MILLIS);
                Intent intent = new Intent(ACTION_CONNECTION_STATUS_CHANGED);
                intent.putExtra("status", "error");
                localBroadcastManager.sendBroadcast(intent);
            }
            else if (client.equals(gatewayClient)) {
                Logger.e(TAG, "GatewayClient onChannelError!!!..." + description);
                gatewayClient.disconnect();
                gwServiceHandler.removeCallbacksAndMessages(null);
                gwServiceHandler.postDelayed(gwServiceConnectionRunnable, ERROR_TRY_IN_MILLIS);
            }
        }
    }

    private String parseMethod(String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            return jsonObject.getString("method");
        } catch (JSONException e) {
            Logger.e(TAG, "----- failed to parse to method parseMethod-----\n" + message);
        }
        return null;
    }
    private XHeader parseHeader(String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            String xheader = jsonObject.getString("header"); // parse header first
            XHeader header = new Gson().fromJson(xheader, XHeader.class);
            if (header == null) {
                Logger.e(TAG, "----- failed to parse to Json parseHeader1-----\n" + xheader);
                return null;
            }
            return header;
        } catch (JSONException e) {
            Logger.e(TAG, "----- failed to parse to Json parseHeader2-----\n" + message, e);
        }
        return null;
    }

    /**
     * lobby 요청 -> 단지서버 응답
     * @param xMethod xMethod
     * @param message Json Message
     */
    private void process_FunctionID_LOGIN_LOBBY_REQ(String xMethod, String message) {
        try {
            XLoginReq request = new Gson().fromJson(message, XLoginReq.class);
            Logger.d(FunctionID.LOGIN_REQ, request.toString());
            LauncherApp.updateLoginReq(request);
            SystemInitHelper.saveLoginReqToStorage(getApplicationContext(), request);
            gwServiceHandler.removeCallbacksAndMessages(null);
            gwServiceHandler.postDelayed(gwServiceConnectionRunnable, 3000); // 3초 후 Connection
            removeFromProvisionSet(FunctionID.LOGIN_REQ);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void provisionDone() {
        removeFromProvisionSet(FunctionID.LOGIN_REQ);
    }



    /**
     * 월패드 요청 -> 단지서버 응답
     * @param header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_LOGIN_REQ(XHeader header, String message) {
        try {
            XLoginReq request = new Gson().fromJson(message, XLoginReq.class);
            //Logger.d(FunctionID.LOGIN_REQ, request.toString());
            LauncherApp.updateLoginReq(request);
            SystemInitHelper.saveLoginReqToStorage(getApplicationContext(), request);
            gwServiceHandler.removeCallbacksAndMessages(null);
            gwServiceHandler.postDelayed(gwServiceConnectionRunnable, 3000); // 3초 후 Connection
            removeFromProvisionSet(FunctionID.LOGIN_REQ);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 월패드 요청 -> 단지서버 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_APPLY_REQ(XHeader header, String message) {
        try {
            XApplyRequest request = new Gson().fromJson(message, XApplyRequest.class);
            Logger.d(FunctionID.APPLY_REQUEST, request.toString());
            //////////////////////////////////////////////////////
            // upgrade check needed
            //////////////////////////////////////////////////////
            if(!StringHelper.isEmpty(request.data.applyType) && !LauncherApp.isPhoneCalling) {
                saveFtpInformation(request);
            }
            //////////////////////////////////////////////////////
            removeFromProvisionSet(FunctionID.APPLY_REQUEST);
        } catch (Exception ignored) {}
        // no response
    }

    /**
     * Lobby 요청 -> 단지서버 응답
     * @param xMethod header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_APPLY_LOBBY_REQ(String xMethod, String message) {
        try {
            XApplyRequest request = new Gson().fromJson(message, XApplyRequest.class);
            Logger.d(FunctionID.APPLY_REQUEST, request.toString());
            //////////////////////////////////////////////////////
            // upgrade check needed
            //////////////////////////////////////////////////////
            if(!StringHelper.isEmpty(request.data.applyType) && !LauncherApp.isPhoneCalling) {
                saveFtpInformation(request);
            }
            //////////////////////////////////////////////////////
            removeFromProvisionSet(FunctionID.APPLY_REQUEST);
        } catch (Exception ignored) {}
        // no response
    }

    private void saveFtpInformation(XApplyRequest request) {
        if (!(StringHelper.isEmpty(request.data.targetURL) ||
                StringHelper.isEmpty(request.data.ftpID) ||
                StringHelper.isEmpty(request.data.ftpPwd))) {

            URL url = null;
            try {
                url = new URL(request.data.targetURL.replace("sftp","ftp"));
            } catch (MalformedURLException e) {
                e.printStackTrace();
                return;
            }

            String ipAddress = url.getHost();
            int port = url.getPort() <= 0 ? 22 : url.getPort();
            String path = url.getPath();
            Logger.e(TAG, "URL - ip = " + ipAddress + ", port = " + port + ", path = " + path);
            SettingsHelper.set(SettingsHelper.ADMIN__FTP_IPADDR, ipAddress);
            SettingsHelper.set(SettingsHelper.ADMIN__FTP_PORT, port);
            SettingsHelper.set(SettingsHelper.ADMIN__FTP_USERNAME, request.data.ftpID);
            SettingsHelper.set(SettingsHelper.ADMIN__FTP_PASSWORD, request.data.ftpPwd);
        }
    }

    private void process_FunctionID_APPLY_REQ_NORMAL(XHeader header, String message) {

    }

    private void process_FunctionID_APPLY_LOBBY_REQ_NORMAL(String xMethod, String message) {
//        XApplyRequest request = new Gson().fromJson(message, XApplyRequest.class);
//        Logger.d(FunctionID.APPLY_REQUEST, request.toString());
//        if(!StringHelper.isEmpty(request.resultCode) && LobbyActivity.isAdmin) {
//            Logger.e(FunctionID.APPLY_REQUEST, "this is response... process stops here");
//            return;
//        }
//        //////////////////////////////////////////////////////
//        // upgrade check needed
//        //////////////////////////////////////////////////////
//        if(StringHelper.isEmpty(request.data.applyType) || LauncherApp.isPhoneCalling) {
//            QApplyRequest response = new QApplyRequest(false, "");
//            sendResponse(FunctionID.APPLY_REQUEST, response.toString(), 1);
//            return;
//        }
//        else {
//            if (request.data.applyType.toUpperCase(Locale.ROOT).equals("UPDATE")) {
//                if(internalStartUpdate(request, true))
//                    return;
//            }
//        }
//
//        //아무것도 하지 않았으므로 False 를 발송한다.
//        QApplyRequest response = new QApplyRequest(false, "");
//        sendResponse(FunctionID.APPLY_REQUEST, response.toString(), 1);
    }

    private boolean internalStartUpdate(XApplyRequest request, boolean responseNeeded) {

        if (!(StringHelper.isEmpty(request.data.targetURL) ||
                StringHelper.isEmpty(request.data.ftpID) ||
                StringHelper.isEmpty(request.data.ftpPwd)) &&
                request.data.applyFile.size() > 0) {
            try {
                // FTP 만을 지원
                URL url = new URL(request.data.targetURL.replace("sftp", "ftp"));
                if (url.getProtocol().equals("ftp")) {
                    String ipAddress = url.getHost();
                    int port = url.getPort() <= 0 ? 22 : url.getPort();
                    String path = url.getPath();
                    Logger.d(TAG, "URL - ip = " + ipAddress + ", port = " + port + ", path = " + path);
                    SettingsHelper.set(SettingsHelper.ADMIN__FTP_IPADDR, ipAddress);
                    SettingsHelper.set(SettingsHelper.ADMIN__FTP_PORT, port);
                    SettingsHelper.set(SettingsHelper.ADMIN__FTP_USERNAME, request.data.ftpID);
                    SettingsHelper.set(SettingsHelper.ADMIN__FTP_PASSWORD, request.data.ftpPwd);

                    if (StringHelper.equalsIgnoreCase(request.data.applyType, "UPDATE")) {
                        UpdatePackage updatePackage = new UpdatePackage();
                        for (XApplyRequest.ApplyFile file : request.data.applyFile) {
                            if (file.fileName.equals("package.conf")) {
                                // VERSION CHECK ROUTINE!!!!!
                                Bundle bundle = new Bundle();
                                bundle.putString("server", ipAddress);
                                bundle.putInt("port", port);
                                bundle.putString("user", request.data.ftpID);
                                bundle.putString("password", request.data.ftpPwd);
                                bundle.putString("path", path);
                                bundle.putString("file", file.fileName);
                                if (responseNeeded) {
                                    bundle.putString("transactionId", request.header.transactionID);
                                }
                                // Task 에서 Response 를 발송한다.
                                new UpdateCheckTask().execute(bundle);
                                return true;
                            } else {
                                // VERSION CHECK 없이 UPDATE!!!
                                UpdatePackage.Item item = new UpdatePackage.Item();
                                String currentVersion = getPackageVersion(LauncherApp.getInstance(), file.packageName);
                                Logger.d(TAG, "package name = " + file.packageName + " -> local: " + currentVersion + " / remote: " + file.version);
                                if (!currentVersion.equals(file.version)) {
                                    item.version = file.version;
                                    item.packageName = file.packageName;
                                    item.application = file.application;
                                    item.fileName = file.fileName;
                                    updatePackage.packages.add(item);
                                }
                            }
                        }

                        if (!StringHelper.isEmpty(ipAddress) && port > 0
                                && updatePackage.packages.size() > 0) {
                            QApplyNoti applyNoti = new QApplyNoti(true);
                            applyNoti.data.timestamp = TimeHelper.nowToString("yyyy-MM-dd HH:mm:ss");
                            applyNoti.data.applyType = "Update";
                            sendRequest(FunctionID.APPLY_NOTI, applyNoti.toString(false), 1);
                            try {
                                Intent intent = new Intent("android.intent.action.UPDATE_WITH_CONFIG");
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                intent.setClassName("com.pluto.hn.packageinstaller",
                                        "com.pluto.hn.packageinstaller.UpdateActivity");
                                intent.putExtra("ip", ipAddress);
                                intent.putExtra("port", String.valueOf(port));
                                intent.putExtra("usr", request.data.ftpID);
                                intent.putExtra("pwd", request.data.ftpPwd);
                                intent.putExtra("path", path);
                                intent.putExtra("config", updatePackage.toJson());
                                LauncherApp.getInstance().startActivity(intent);
                            }catch(ActivityNotFoundException e) {
                                e.printStackTrace();
                            }
                            if (responseNeeded) {
                                QApplyRequest response = new QApplyRequest(true, request.header.transactionID);
                                sendResponse(FunctionID.APPLY_REQUEST, response.toString(), 1);
                            }
                            return true;
                        }
                    }
                }
            } catch (MalformedURLException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    /**
     * 월패드 요청 -> 단지서버 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_SPECIFIC_INFO_REQ(XHeader header, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            if(jsonObject.isNull("resultCode")) {
                // this is the request from the server
                JSONObject data = jsonObject.getJSONObject("data");
                String type = data.getString("SpecificInfoType"); // Capital S
                QSpecificInfoReq response = new QSpecificInfoReq(true, header.transactionID);
                response.header.transactionID = header.transactionID;
                if (type.equals("all")) {
                    XLoginReq loginReq = ComplexWsHelper.getLoginReq(getApplicationContext());
                    if (loginReq != null) {
                        response.data = loginReq.data;
                    }
                    IpConfigure ipInfo = EthernetHelper.getIpConfiguration(getApplicationContext());
                    response.data.basicInfo.ipAddress = ipInfo.ipAddress;
                    response.data.basicInfo.gateway = ipInfo.gateway;
                    response.data.basicInfo.subnet = ipInfo.netmask;
                    response.resultCode = "OK";
                    sendResponse(FunctionID.SPECIFIC_INFO_REQ, response.toString(), 1);
                    return;
                }
                response.resultCode = "FAIL";
                sendResponse(FunctionID.SPECIFIC_INFO_REQ, response.toString(), 1);
            } else {
                // this is the response from the server
                XSpecificInfoReq request = new Gson().fromJson(message, XSpecificInfoReq.class);
                Logger.d(FunctionID.SPECIFIC_INFO_REQ, request.toString());
                if (request.resultCode.equals("OK")) {
                    removeFromProvisionSet(FunctionID.SPECIFIC_INFO_REQ);
                }
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        // no response
    }

    /**
     * 단지서버 요청 -> 월패드 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_SPECIFIC_INFO_SET(XHeader header, String message) {
        XSpecificInfoSetReq infoSetReq = new Gson().fromJson(message, XSpecificInfoSetReq.class);
        XLoginReq loginReq = ComplexWsHelper.getLoginReq(getApplicationContext());
        boolean loginReqChanged = false;
        if(infoSetReq.data.addressInfo.complexApiServerIP != null) {
            loginReq.data.addressInfo = infoSetReq.data.addressInfo;
            loginReqChanged = true;
        }
        if(infoSetReq.data.alias.lobbyPhoneContact != null) {
            loginReq.data.alias = infoSetReq.data.alias;
            loginReqChanged = true;
        }
        if(infoSetReq.data.contentsUseURL.notice != null) {
            loginReq.data.contentsUseURL = infoSetReq.data.contentsUseURL;
            loginReqChanged = true;
        }
        if(infoSetReq.data.volume.size() > 0) {
            loginReq.data.volume.clear();
            loginReq.data.volume.addAll(infoSetReq.data.volume);
            loginReqChanged = true;
        }
        if(infoSetReq.data.midiVolume.emergency != null) {
            loginReq.data.midiVolume = infoSetReq.data.midiVolume;
            loginReqChanged = true;
        }
        if(infoSetReq.data.basicInfo.ipAddress != null) {
            loginReq.data.basicInfo = infoSetReq.data.basicInfo;
            loginReqChanged = true;
        }
        if(infoSetReq.data.initInfoFile.path != null) {
            loginReq.data.initInfoFile = infoSetReq.data.initInfoFile;
            loginReqChanged = true;
        }
        if(loginReqChanged) {
            SystemInitHelper.saveLoginReqToStorage(getApplicationContext(), loginReq);
        }
        QSpecificInfoSet infoSet = new QSpecificInfoSet(true, header.transactionID);
        sendResponse(FunctionID.SPECIFIC_INFO_SET, infoSet.toString(), 1);
    }

    /**
     * 단지서버 요청 -> 월패드 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_OPTION_INFO_REQ(XHeader header, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            JSONObject data = jsonObject.getJSONObject("data");
            if(data.isNull("optType")) {
                XOptionInfoRes response = new Gson().fromJson(message,XOptionInfoRes.class);
                Logger.d(TAG, response.toString());
                if ("OK".equals(response.resultCode)) {
                    // 단말에서 요청하지 않으므로 Response 도 없다.
                    // 그러므로 저장할 필요가 없다.
                    // OPTION_INFO_SET 으로 저장한다.
                }
            }
            else {
                XOptionInfoReq request = new Gson().fromJson(message, XOptionInfoReq.class);
                Logger.d(TAG, request.toString());
                QOptionInfoRes response = new QOptionInfoRes(true, header.transactionID);
                String type = request.data.optType;
                if(type.equals("0") || type.equals("1")) {
                    QOptionInfoRes.CallTime callTime = new QOptionInfoRes.CallTime();
                    callTime.callType = "VOIP";
                    int iCallTime =  (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_MAX_DURATION, 180000);
                    callTime.callTime = String.valueOf(iCallTime/1000);
                    response.data.callTime = callTime;
                }
                if(type.equals("0") || type.equals("2")) {
                    int lobbyType = (int)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE,
                            SettingsHelper.LOBBY_TYPE_RESIDENTIAL);
                    response.data.usePurposeSet = String.valueOf(lobbyType + 1); // 서버는 index 가 1 부터
                }

                response.data.autoUpdateSet = ((boolean)SettingsHelper.get(SettingsHelper.ADMIN__AUTO_SW_UPDATE, true) ? "1":"0");
                sendResponse(FunctionID.OPTION_INFO_REQ, response.toString(true),1);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    /**
     * 단지서버 요청 -> 월패드 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_OPTION_INFO_SET(XHeader header, String message) {
        XOptionInfoSet request = new Gson().fromJson(message, XOptionInfoSet.class);
        Logger.d(TAG, request.toString());
        if(StringHelper.equals(true, request.data.callTime.callType, "VOIP", "INNER")) {
            try {
                int callTime = Integer.parseInt(request.data.callTime.callTime);
                if(callTime > 0) { //0보다 커야 한다.
                    SettingsHelper.set(SettingsHelper.ADMIN__CALL_MAX_DURATION, callTime);
                }
            }
            catch(NumberFormatException e) {
                e.printStackTrace();
            }
        }

        boolean restartRequired = false;
        int lobbyType = (int)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE,
                SettingsHelper.LOBBY_TYPE_RESIDENTIAL);
        if(!StringHelper.isEmpty(request.data.usePurposeSet)) {
            try {
                int purpose = Integer.parseInt(request.data.usePurposeSet);
                if(lobbyType != purpose-1 && (purpose >=1 && purpose<=3)) { // index 주의
                    SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, (purpose-1));
                    restartRequired = true;
                }
            } catch (NumberFormatException ignored) {}
        }

        if (request.data.systemSet != null) {

            int fire = StringHelper.toInt(request.data.systemSet.fireInterlock, -1);
            if(fire >= 0 && fire < 3) {
                SettingsHelper.set(SettingsHelper.ADMIN__FIRE_ALARM_INTERACT, fire);
            }
        }
        if (request.data.pwdSet != null) {
            if(!StringHelper.isEmpty(request.data.pwdSet.managerPwd)) {
                SettingsHelper.set(SettingsHelper.ADMIN__MANAGER_PASSWORD,
                        request.data.pwdSet.managerPwd);
            }
            if(!StringHelper.isEmpty(request.data.pwdSet.lobbyOpenPwd)) {
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_PASSWORD,
                        request.data.pwdSet.lobbyOpenPwd);
            }
            if(!StringHelper.isEmpty(request.data.pwdSet.screenConfigPwd)) {
                SettingsHelper.set(SettingsHelper.ADMIN__CONFIG_PASSWORD,
                        request.data.pwdSet.screenConfigPwd);
            }
        }
        if (!StringHelper.isEmpty(request.data.autoUpdateSet)) {
            int enable = StringHelper.toInt(request.data.autoUpdateSet, 0);
            if(enable == 1 || enable == 0) {
                SettingsHelper.set(SettingsHelper.ADMIN__AUTO_SW_UPDATE, enable==1);
            }

        }

        QOptionInfoSet infoSet = new QOptionInfoSet(true, header.transactionID);
        sendRequest(FunctionID.OPTION_INFO_SET, infoSet.toString(), 1);
    }


    private void process_FunctionID_PHONE_CONFIG_REQ(XHeader header, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            if(jsonObject.isNull("data")) {
                // this is the request from the server
                QPhoneConfigInfoReq infoReq = new QPhoneConfigInfoReq(true, header.transactionID);
                XPhoneConfigSet savedInfo = SystemInitHelper.loadPhoneConfigInfoFromStorage(getApplicationContext());
                if (savedInfo == null) {
                    infoReq.data.homeNo = "";
                    infoReq.data.uri = "";
                    infoReq.data.sipServerIP = "";
                    infoReq.data.sipServerPort = "";
                    infoReq.data.expiry = "";
                    infoReq.data.user = "";
                    infoReq.data.pwd = "";
                    infoReq.data.deviceName = "";
                    infoReq.data.domain = "";
                } else {
                    infoReq.data = savedInfo.data;
                }
                sendResponse(FunctionID.PHONE_CONFIG_REQ, infoReq.toString(), 1);
            }
            else {
                // this is the response from the server
                // let's just ignore it.
            }
        } catch(JSONException e) {
            e.printStackTrace();
        }
    }

    private void process_FunctionID_PHONE_CONFIG_SET(XHeader header, String message) {
        boolean result = true;
        try {
            XPhoneConfigSet request = new Gson().fromJson(message, XPhoneConfigSet.class);
            SystemInitHelper.savePhoneConfigToStorage(getApplicationContext(), request);
        } catch (JsonSyntaxException e) {
            e.printStackTrace();
            result = false;
        }
        QPhoneConfigSet infoSet = new QPhoneConfigSet(result, header.transactionID);
        sendResponse(FunctionID.PHONE_CONFIG_SET, infoSet.toString(), 1);
    }

    /**
     * 단지서버 요청 -> 월패드 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_RESTART_REQ(XHeader header, String message) {
        XRestartReq request = new Gson().fromJson(message, XRestartReq.class);
        if(StringHelper.equals(true, request.data.softwareType, "HN")) {
            QRestartReq response = new QRestartReq(true, header.transactionID);
            sendResponse(FunctionID.RESTART_REQ, response.toString(true), 1);
            mainLooperHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    pm.reboot("server requested");
                }
            }, 3000);
            QRestartNotify notify = new QRestartNotify("0");
            sendResponse(FunctionID.RESTART_NOTIFY, notify.toString(), 1);
        }
    }

    /**
     * 단지서버 요청 -> 월패드 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_RESET_REQ(XHeader header, String message) {
        XResetReq request = new Gson().fromJson(message, XResetReq.class);
        if(StringHelper.equals(true, request.data.softwareType, "HN")) {
            QResetReq response = new QResetReq(true, header.transactionID);
            sendResponse(FunctionID.RESET_REQ, response.toString(false), 1);
            if(!SystemInfo.isEmulator())
                doAdminDataReset();
            // RESET
            mainLooperHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    pm.reboot("server requested");
                }
            }, 3000);
            QRestartNotify notify = new QRestartNotify("1");
            sendResponse(FunctionID.RESTART_NOTIFY, notify.toString(), 1);
        }
    }

    /**
     * 월패드 <-> 단자시버 (양방향)
     * @param header XHeader
     * @param message String
     */
    private void process_FunctionID_LOBBY_IO_USER_REQ(XHeader header, String message) {
            final XLobbyIOUserRes res = new Gson(). fromJson(message, XLobbyIOUserRes.class);
            Log.d(TAG, header.functionID + " " + res.resultCode);
            if (!StringHelper.isEmpty(res.resultCode)) {
                // response from the server -------------------------
                if(StringHelper.isEmpty(res.data.lobbyIOUserType)) {
                    // 단지 서버 에서 온 값 저장
                    process_FunctionID_LOBBY_IO_USER_AS_RESPONSE(res);
                } else {
                    process_FunctionID_LOBBY_IO_USER_REQ_v1_0_8(header, message);
                }
            }
            else {
                // request from the sever  -------------------------
                // 단지 서버로 값 보내기
                XLobbyIOUserReq req = new Gson().fromJson(message, XLobbyIOUserReq.class);
                process_FunctionID_LOBBY_IO_USER_AS_REQUEST(header, req);
            }
    }

    /**
     * 월패드 <-> 단자시버 (양방향)
     * @param res XLobbyIOUserRes
     */
    private void process_FunctionID_LOBBY_IO_USER_AS_RESPONSE(XLobbyIOUserRes res) {
        if (!StringHelper.equals(true, res.resultCode, "OK")) return;
        // DATA FLAG 가 "0" 이면 (Whole)
        if (StringHelper.equals(XLobbyIOUserRes.FLAG_WHOLE, res.data.dataFlag)) {
            if (res.data.donghoCard != null) {
                removeFromProvisionSet(FunctionID.LOBBY_IO_USER_REQ_CARD);
                new Thread(() -> {
                    RFCardDBHelper.removeAll();
                    for (XLobbyIOUserRes.DonghoCard donghoCard : res.data.donghoCard) {
                        for (String cardNum : donghoCard.cardNo) {
                            try {
                                RFCardDBHelper.insertItem(System.currentTimeMillis(),
                                        StringHelper.trimStartZero(donghoCard.dongho.substring(0, 4)),
                                        StringHelper.trimStartZero(donghoCard.dongho.substring(4, 8)),
                                        cardNum,
                                        "server");
                                Log.w(TAG, "WHOLE RFCard DB updated/saved " + donghoCard.dongho);
                            } catch (StringIndexOutOfBoundsException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }).start();
            }
            if (res.data.donghoPwd != null) {
                removeFromProvisionSet(FunctionID.LOBBY_IO_USER_REQ_PWD);
                new Thread(() -> {
                    PasswordDBHelper.removeAll();
                    for (XLobbyIOUserRes.DonghoPwd donghoPwd : res.data.donghoPwd) {
                        try {
                            PasswordDBHelper.insertItem(System.currentTimeMillis(),
                                    StringHelper.trimStartZero(donghoPwd.dongho.substring(0, 4)),
                                    StringHelper.trimStartZero(donghoPwd.dongho.substring(4, 8)),
                                    donghoPwd.ioPwd,
                                    "server");
                            Logger.d(TAG, "WHOLE Password DB updated/saved " + donghoPwd.dongho);
                        } catch (StringIndexOutOfBoundsException e) {
                            e.printStackTrace();
                        }
                    }
                }).start();
            }
        } else if (StringHelper.equals(XLobbyIOUserRes.FLAG_INDV, res.data.dataFlag)) {
            if (res.data.donghoCard != null) {
                for (XLobbyIOUserRes.DonghoCard donghoCard : res.data.donghoCard) {
                    try {
                        String dong = StringHelper.trimStartZero(donghoCard.dongho.substring(0, 4));
                        String ho = StringHelper.trimStartZero(donghoCard.dongho.substring(4, 8));
                        RFCardDBHelper.removeAll(dong, ho);

                        for (String cardNum : donghoCard.cardNo) {
                            RFCardDBHelper.insertItem(System.currentTimeMillis(), dong, ho, cardNum,
                                    "server");
                            Logger.d(TAG, "INDV RFCArd DB updated/saved " + donghoCard.dongho);
                        }
                    } catch (StringIndexOutOfBoundsException e) {
                        e.printStackTrace();
                    }
                }
            }
            if (res.data.donghoPwd != null) {
                for (XLobbyIOUserRes.DonghoPwd donghoPwd : res.data.donghoPwd) {
                    try {
                        String dong = StringHelper.trimStartZero(donghoPwd.dongho.substring(0, 4));
                        String ho = StringHelper.trimStartZero(donghoPwd.dongho.substring(4, 8));
                        PasswordDBHelper.removeAll(dong, ho);
                        PasswordDBHelper.insertItem(System.currentTimeMillis(),dong, ho, donghoPwd.ioPwd,
                                "server");
                        Logger.d(TAG, "INDV Password DB updated/saved " + donghoPwd.dongho);
                    } catch (StringIndexOutOfBoundsException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void process_FunctionID_LOBBY_IO_USER_AS_REQUEST(XHeader header, XLobbyIOUserReq req) {
        // 단지서버로 값 보내기
        if (StringHelper.equals(QLobbyIOUserRes.TYPE_PASSWORD, req.data.lobbyIOUserType)) {
            QLobbyIOUserRes response = new QLobbyIOUserRes(true, header.transactionID);
            response.data.dataFlag = req.data.dataFlag;
            response.data.donghoPwd = new ArrayList<>();
            if (QLobbyIOUserRes.FLAG_WHOLE.equals(req.data.dataFlag)) {
                Map<String, String> donghoPwd = new HashMap<>();
                List<PasswordDBHelper.Item> items = PasswordDBHelper.load();
                for (PasswordDBHelper.Item item : items) {
                    String dongho = StringHelper.formAddress(item.building, item.unit);
                    donghoPwd.put(dongho, item.password);
                }

                for (String key : donghoPwd.keySet()) {
                    QLobbyIOUserRes.DonghoPwd tmp = new QLobbyIOUserRes.DonghoPwd();
                    if (donghoPwd.get(key) != null) {
                        tmp.dongho = key;
                        tmp.ioPwd = donghoPwd.get(key);
                    }
                    response.data.donghoPwd.add(tmp);
                }
                sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);

            } else if (StringHelper.equals(QLobbyIOUserRes.FLAG_INDV, req.data.dataFlag)) {
                String building = StringHelper.trimStartZero(req.data.dongho.substring(0,4));
                String unit = StringHelper.trimStartZero(req.data.dongho.substring(4,8));
                List<PasswordDBHelper.Item> items = PasswordDBHelper.load(building, unit);
                QLobbyIOUserRes.DonghoPwd tmp = new QLobbyIOUserRes.DonghoPwd();
                tmp.dongho = req.data.dongho;
                if (!items.isEmpty())
                    tmp.ioPwd = items.get(0).password;
                else
                    tmp.ioPwd = "";
                sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);
            }

        } else if (StringHelper.equals(QLobbyIOUserRes.TYPE_CARD, req.data.lobbyIOUserType)) {
            QLobbyIOUserRes response = new QLobbyIOUserRes(true, header.transactionID);
            response.data.dataFlag = req.data.dataFlag;
            response.data.donghoCard = new ArrayList<>();
            if (QLobbyIOUserRes.FLAG_WHOLE.equals(req.data.dataFlag)) {
                Map<String, List<String>> donghoCard = new HashMap<>();
                List<RFCardDBHelper.Item> items = RFCardDBHelper.load();
                for (RFCardDBHelper.Item item : items) {
                    try {
                        String dong = String.format(Locale.getDefault(),
                                "%04d", Integer.parseInt(item.building));
                        String ho = String.format(Locale.getDefault(),
                                "%04d", Integer.parseInt(item.unit));
                        String dongho = dong + ho;

                        if (donghoCard.containsKey(dongho)) {
                            donghoCard.get(dongho).add(item.cardNum);
                        } else {
                            List<String> tmp = new ArrayList<>();
                            tmp.add(item.cardNum);
                            donghoCard.put(dongho, tmp);
                        }
                    } catch(Exception e) {
                        e.printStackTrace();
                    }
                }

                for (String key : donghoCard.keySet()) {
                    QLobbyIOUserRes.DonghoCard tmp = new QLobbyIOUserRes.DonghoCard();
                    if (donghoCard.get(key) != null) {
                        tmp.dongho = key;
                        tmp.cardNo.addAll(donghoCard.get(key));
                    }
                    response.data.donghoCard.add(tmp);
                }
                sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);

            } else if (StringHelper.equals(QLobbyIOUserRes.FLAG_INDV, req.data.dataFlag)) {
                String building = StringHelper.trimStartZero(req.data.dongho.substring(0,4));
                String unit = StringHelper.trimStartZero(req.data.dongho.substring(4,8));
                List<RFCardDBHelper.Item> items = RFCardDBHelper.load(building,unit);
                QLobbyIOUserRes.DonghoCard tmp = new QLobbyIOUserRes.DonghoCard();
                tmp.dongho = req.data.dongho;
                for (RFCardDBHelper.Item item : items) {
                    tmp.cardNo.add(item.cardNum);
                }
                sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);
            }
        }
    }

    /**
     * 월패드 <-> 단자시버 (양방향)
     * @param header XHeader
     * @param message String
     */
    private void process_FunctionID_LOBBY_IO_USER_REQ_v1_0_8(XHeader header, String message) {
        try {
            final XLobbyIOUserRes res = new Gson(). fromJson(message, XLobbyIOUserRes.class);
            if(!StringHelper.isEmpty(res.resultCode)) {
                if(!StringHelper.equals(true, res.resultCode, "OK")) {
                    Logger.e(TAG, "LOBBY_IO_USER_REQ result failed");
                    return;
                }
                // 단지서버에서 온 값 저장
                if (StringHelper.equals(XLobbyIOUserRes.FLAG_WHOLE, res.data.dataFlag)) {
                    if (StringHelper.equals(QLobbyIOUserRes.TYPE_CARD, res.data.lobbyIOUserType)) {
                        removeFromProvisionSet(FunctionID.LOBBY_IO_USER_REQ_CARD);
                        if (res.data.donghoCard != null) {
                            new Thread(() -> {
                                RFCardDBHelper.removeAll();
                                for (XLobbyIOUserRes.DonghoCard donghoCard : res.data.donghoCard) {
                                    for (String cardNum : donghoCard.cardNo) {
                                        try {
                                            String dong = StringHelper.trimStartZero(donghoCard.dongho.substring(0, 4));
                                            String ho = StringHelper.trimStartZero(donghoCard.dongho.substring(4, 8));
                                            RFCardDBHelper.insertItem(System.currentTimeMillis(), dong, ho, cardNum,
                                                    "server");
                                            Logger.d(TAG, "WHOLE RFCard DB has been updated/saved " + donghoCard.dongho);
                                        } catch (StringIndexOutOfBoundsException e) {
                                            e.printStackTrace();
                                        }
                                    }
                                }
                                StorageHelper.sync();
                            }).start();
                        }
                    } else if (StringHelper.equals(QLobbyIOUserRes.TYPE_PASSWORD, res.data.lobbyIOUserType)) {
                        removeFromProvisionSet(FunctionID.LOBBY_IO_USER_REQ_PWD);
                        if (res.data.donghoPwd != null) {
                            new Thread(() -> {
                                PasswordDBHelper.removeAll();
                                for (XLobbyIOUserRes.DonghoPwd donghoPwd : res.data.donghoPwd) {
                                    try {
                                        String dong = StringHelper.trimStartZero(donghoPwd.dongho.substring(0, 4));
                                        String ho = StringHelper.trimStartZero(donghoPwd.dongho.substring(4, 8));
                                        PasswordDBHelper.insertItem(System.currentTimeMillis(),
                                                dong, ho, donghoPwd.ioPwd, "server");
                                        Logger.d(TAG, "WHOLE Password DB has been updated/saved " + donghoPwd.dongho);
                                    } catch (StringIndexOutOfBoundsException e) {
                                        e.printStackTrace();
                                    }
                                }
                                StorageHelper.sync();
                            }).start();
                        }
                    }
                } else if (StringHelper.equals(XLobbyIOUserRes.FLAG_INDV, res.data.dataFlag)) {
                    if (StringHelper.equals(QLobbyIOUserRes.TYPE_CARD, res.data.lobbyIOUserType)) {
                        if (res.data.donghoCard != null) {
                            for (XLobbyIOUserRes.DonghoCard donghoCard : res.data.donghoCard) {
                                try {
                                    String dong = StringHelper.trimStartZero(donghoCard.dongho.substring(0, 4));
                                    String ho = StringHelper.trimStartZero(donghoCard.dongho.substring(4, 8));
                                    RFCardDBHelper.removeAll(dong, ho);

                                    for (String cardNum : donghoCard.cardNo) {
                                        RFCardDBHelper.insertItem(System.currentTimeMillis(),
                                                dong, ho, cardNum, "server");
                                        Logger.d(TAG, "INDV RFCard DB has been updated/saved " + donghoCard.dongho);
                                    }
                                } catch (StringIndexOutOfBoundsException e) {
                                    e.printStackTrace();
                                }
                            }
                            StorageHelper.sync();
                        }
                    } else if (StringHelper.equals(QLobbyIOUserRes.TYPE_PASSWORD, res.data.lobbyIOUserType)) {
                        if (res.data.donghoPwd != null) {
                            for (XLobbyIOUserRes.DonghoPwd donghoPwd : res.data.donghoPwd) {
                                try {
                                    String dong = StringHelper.trimStartZero(donghoPwd.dongho.substring(0, 4));
                                    String ho = StringHelper.trimStartZero(donghoPwd.dongho.substring(4, 8));
                                    PasswordDBHelper.removeAll(dong, ho);
                                    PasswordDBHelper.insertItem(System.currentTimeMillis(),
                                            dong, ho, donghoPwd.ioPwd, "server");
                                    Logger.d(TAG, "INDV Password DB has been updated/saved " + donghoPwd.dongho);
                                } catch (StringIndexOutOfBoundsException e) {
                                    e.printStackTrace();
                                }
                            }
                            StorageHelper.sync();
                        }
                    }
                }
            } // result code exist!! (response)
            else { // no result code (let's send a respond to the server)
                // 단지서버로 값 보내기
                XLobbyIOUserReq req = new Gson().fromJson(message, XLobbyIOUserReq.class);
                if (StringHelper.equals(QLobbyIOUserRes.TYPE_PASSWORD, req.data.lobbyIOUserType)) {
                    QLobbyIOUserRes response = new QLobbyIOUserRes(true);
                    response.data.donghoPwd = new ArrayList<>();
                    response.data.dataFlag = req.data.dataFlag;
                    if (QLobbyIOUserRes.FLAG_WHOLE.equals(req.data.dataFlag)) {
                        Map<String, String> donghoPwd = new HashMap<>();
                        List<PasswordDBHelper.Item> items = PasswordDBHelper.load();
                        for (PasswordDBHelper.Item item : items) {
                            String dongho = StringHelper.formAddress(item.building, item.unit);
                            donghoPwd.put(dongho, item.password);
                        }

                        for (String key : donghoPwd.keySet()) {
                            QLobbyIOUserRes.DonghoPwd tmp = new QLobbyIOUserRes.DonghoPwd();
                            if (donghoPwd.get(key) != null) {
                                tmp.dongho = key;
                                tmp.ioPwd = donghoPwd.get(key);
                            }
                            response.data.donghoPwd.add(tmp);
                        }
                        sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);

                    } else if (StringHelper.equals(QLobbyIOUserRes.FLAG_INDV, req.data.dataFlag)) {
                        String building = StringHelper.trimStartZero(req.data.dongho.substring(0,4));
                        String unit = StringHelper.trimStartZero(req.data.dongho.substring(4,8));
                        List<PasswordDBHelper.Item> items = PasswordDBHelper.load(building, unit);
                        QLobbyIOUserRes.DonghoPwd tmp = new QLobbyIOUserRes.DonghoPwd();
                        tmp.dongho = req.data.dongho;
                        if (!items.isEmpty())
                            tmp.ioPwd = items.get(0).password;
                        else
                            tmp.ioPwd = "";
                        sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);
                    }

                } else if (StringHelper.equals(QLobbyIOUserRes.TYPE_CARD, req.data.lobbyIOUserType)) {
                    QLobbyIOUserRes response = new QLobbyIOUserRes(true);
                    response.data.dataFlag = req.data.dataFlag;
                    response.data.donghoCard = new ArrayList<>();
                    if (QLobbyIOUserRes.FLAG_WHOLE.equals(req.data.dataFlag)) {
                        Map<String, List<String>> donghoCard = new HashMap<>();

                        List<RFCardDBHelper.Item> items = RFCardDBHelper.load();
                        for (RFCardDBHelper.Item item : items) {
                            String dongho = String.format(Locale.getDefault(), "%04d%04d",
                                    Integer.parseInt(item.building), Integer.parseInt(item.unit));
                            if (donghoCard.containsKey(dongho)) {
                                donghoCard.get(dongho).add(item.cardNum);
                            } else {
                                List<String> tmp = new ArrayList<>();
                                tmp.add(item.cardNum);
                                donghoCard.put(dongho,tmp);
                            }
                        }

                        for (String key : donghoCard.keySet()) {
                            QLobbyIOUserRes.DonghoCard tmp = new QLobbyIOUserRes.DonghoCard();
                            if (donghoCard.get(key) != null) {
                                tmp.dongho = key;
                                tmp.cardNo.addAll(donghoCard.get(key));
                            }
                            response.data.donghoCard.add(tmp);
                        }
                        sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);

                    } else if (StringHelper.equals(QLobbyIOUserRes.FLAG_INDV, req.data.dataFlag)) {
                        String building = StringHelper.trimStartZero(req.data.dongho.substring(0,4));
                        String unit = StringHelper.trimStartZero(req.data.dongho.substring(4,8));
                        List<RFCardDBHelper.Item> items = RFCardDBHelper.load(building,unit);
                        QLobbyIOUserRes.DonghoCard tmp = new QLobbyIOUserRes.DonghoCard();
                        tmp.dongho = req.data.dongho;
                        for (RFCardDBHelper.Item item : items) {
                            tmp.cardNo.add(item.cardNum);
                        }
                        sendResponse(FunctionID.LOBBY_IO_USER_REQ, response.toString(true), 1);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 월패드 요청 -> 단지서버 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_TIMESTAMP_REQ(XHeader header, String message) {
        XTimestampReq request = new Gson().fromJson(message, XTimestampReq.class);
        Logger.d(TAG, request.toString());

        if(!StringHelper.isEmpty(request.data.timestamp) && !LauncherApp.isPhoneCalling) {
            try {
                long currentTimeSpec = System.currentTimeMillis() / 1000;
                long systemTime = TimeHelper.stringToLong(request.data.timestamp, "yyyyMMddHHmmss");
                long systemTimeInSec = systemTime / 1000;
                Logger.d(TAG, "currentTime = " + currentTimeSpec + " vs serverTime = " + systemTimeInSec);
                if(Math.abs(currentTimeSpec - systemTimeInSec) > 5) {
                    Logger.e(TAG, "======================== SYSTEM TIME CHANGED =========================");
                    SystemInfo.setSystemTime(getApplicationContext(), systemTime);
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        if(!provisionDone) {
            Logger.e(TAG, "_______provision_finished_______");
            if (EntranceLogHelper.getCount(getContentResolver()) > 0) {
                QLobbyEntranceLog entranceLogNoti = new QLobbyEntranceLog();
                entranceLogNoti.data.dataLength = Integer.toString(EntranceLogHelper.getCount(getContentResolver()));
                List<EntranceLogHelper.Item> logList = EntranceLogHelper.loadAll();
                entranceLogNoti.data.inoutLog = new ArrayList<>();
                for (EntranceLogHelper.Item log : logList) {
                    QLobbyEntranceLog.InoutLog tmp = new QLobbyEntranceLog.InoutLog();
                    tmp.occurTime = TimeHelper.timeInMillisToString(log.occurTime, "yyyyMMddhhmmss");
                    tmp.lobbyIOUserType = log.lobbyIOUserType;
                    tmp.dongho = log.dongho;
                    tmp.cardNo = log.cardNo;
                    tmp.entranceFlag = log.entranceFlag;
                    entranceLogNoti.data.inoutLog.add(tmp);
                }
                Logger.d(FunctionID.LOBBY_ENTRANCE_LOG,"request : " + entranceLogNoti.toString(false));
                sendRequest(FunctionID.LOBBY_ENTRANCE_LOG,entranceLogNoti.toString(false),1);
                EntranceLogHelper.removeRows(getContentResolver());
            }
            serviceHandler.removeCallbacks(provisioningTask);
            int updateTime = new Random().nextInt(180000)+180000;
            serviceHandler.postDelayed(provisioningTask, updateTime);
        }
    
        removeFromProvisionSet(FunctionID.TIMESTAMP_REQ);
    }

    /**
     * 월패드 요청 -> 단지서버 응답
     * @param xMethod header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_TIMESTAMP_LOBBY_REQ(String xMethod, String message) {
        XTimestampReq request = new Gson().fromJson(message, XTimestampReq.class);
        Logger.d(TAG, request.toString());

        if(!StringHelper.isEmpty(request.data.timestamp) && !LauncherApp.isPhoneCalling) {
            try {
                long currentTimeSpec = System.currentTimeMillis() / 1000;
                long systemTime = TimeHelper.stringToLong(request.data.timestamp, "yyyyMMddHHmmss");
                long systemTimeInSec = systemTime / 1000;
                Logger.d(TAG, "currentTime = " + currentTimeSpec + " vs serverTime = " + systemTimeInSec);
                if(Math.abs(currentTimeSpec - systemTimeInSec) > 5) {
                    Logger.e(TAG, "======================== SYSTEM TIME CHANGED =========================");
                    SystemInfo.setSystemTime(getApplicationContext(), systemTime);
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
        }

        if(!provisionDone) {
            Logger.e(TAG, "_______provision_finished_______");
            if (EntranceLogHelper.getCount(getContentResolver()) > 0) {
                QLobbyEntranceLog entranceLogNoti = new QLobbyEntranceLog();
                entranceLogNoti.data.dataLength = Integer.toString(EntranceLogHelper.getCount(getContentResolver()));
                List<EntranceLogHelper.Item> logList = EntranceLogHelper.loadAll();
                entranceLogNoti.data.inoutLog = new ArrayList<>();
                for (EntranceLogHelper.Item log : logList) {
                    QLobbyEntranceLog.InoutLog tmp = new QLobbyEntranceLog.InoutLog();
                    tmp.occurTime = TimeHelper.timeInMillisToString(log.occurTime, "yyyyMMddhhmmss");
                    tmp.lobbyIOUserType = log.lobbyIOUserType;
                    tmp.dongho = log.dongho;
                    tmp.cardNo = log.cardNo;
                    tmp.entranceFlag = log.entranceFlag;
                    entranceLogNoti.data.inoutLog.add(tmp);
                }
                Logger.d(FunctionID.LOBBY_ENTRANCE_LOG,"request : " + entranceLogNoti.toString(false));
                sendRequest(FunctionID.LOBBY_ENTRANCE_LOG,entranceLogNoti.toString(false),1);
                EntranceLogHelper.removeRows(getContentResolver());
            }
            serviceHandler.removeCallbacks(provisioningTask);
            int updateTime = new Random().nextInt(180000)+180000;
            serviceHandler.postDelayed(provisioningTask, updateTime);
        }

        removeFromProvisionSet(FunctionID.TIMESTAMP_REQ);
    }


    /**
     * 단지서버 요청 -> 월패드 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_VERSION_INFO_REQ(XHeader header, String message) {
        Logger.d(TAG, "VERSION INFO REQ - " + message);
        QVersionInfoReq versionInfoReq = new QVersionInfoReq(true, header.transactionID);
        versionInfoReq.data = new QVersionInfoReq.Data();
        String packagePath =Environment.getExternalStorageDirectory().getAbsolutePath() + "/HomeNetwork/update/package.conf";
        File packageFile = new File(packagePath);
        if(packageFile.exists()) {
            try {
                BufferedReader bufferedReader = new BufferedReader(new FileReader(packageFile));
                StringBuilder builder = new StringBuilder();
                String line;
                while((line = bufferedReader.readLine())!=null) {
                    builder.append(line);
                }
                Logger.d(TAG, builder.toString());
                UpdatePackage packageInfo = new Gson().fromJson(builder.toString(), UpdatePackage.class);
                Logger.d(TAG, packageInfo.toString());
                versionInfoReq.data.versionInfo = new ArrayList<>();
                for(UpdatePackage.Item item : packageInfo.packages) {
                    QVersionInfoReq.VersionInfo versionInfo = new QVersionInfoReq.VersionInfo();
                    versionInfo.fileType = item.fileName;
                    versionInfo.fileName = item.version;
                    versionInfo.fileDesc = item.packageName;
                    versionInfoReq.data.versionInfo.add(versionInfo);
                }
            } catch (IOException | JsonSyntaxException e) {
                e.printStackTrace();
            }
        } else {
            HashMap<String, String> applicationMap = new HashMap<>() {{
                put("com.pluto.hn.home", "공동현관런처");
            }};

            for(String key : applicationMap.keySet()) {
                QVersionInfoReq.VersionInfo versionInfo = new QVersionInfoReq.VersionInfo();
                versionInfo.fileType = key;
                versionInfo.fileName = getPackageVersion(getApplicationContext(), key);
                versionInfo.fileDesc = applicationMap.get(key);
                versionInfoReq.data.versionInfo.add(versionInfo);
            }
        }
        sendResponse(FunctionID.VERSION_INFO_REQ, versionInfoReq.toString(), 1);
    }

    /**
     * 월패드 요청 -> 단지서버 응답
     * @param header header XHeader
     * @param message Json Message
     */
    private void process_FunctionID_WEATHER_INFO_REQ(XHeader header, String message) {
        boolean broadcastNow = (savedWeatherInfo == null);
        savedWeatherInfo = new Gson().fromJson(message, XWeatherInfo.class);
        if(broadcastNow) {
            int size = mCallbacks.beginBroadcast();
            for(int i=0; i<size; i++) {
                try {
                    mCallbacks.getBroadcastItem(i).onMessageReceived(FunctionID.WEATHER_INFO_REQ, message);
                } catch (RemoteException e) {
                    e.printStackTrace();
                }
            }
            mCallbacks.finishBroadcast();
        }
    }

    private void process_FunctionID_FIRE_ALARM_NOTIFY(XHeader header,  String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            if(jsonObject.isNull("resultCode")) {
                if (!LauncherApp.isPhoneCalling) {
                    if (SensorService.getInstance() != null) {
                        SensorService.getInstance().openAutoDoor(false, false);
                    }
                    LocalBroadcastManager.getInstance(getApplicationContext())
                                    .sendBroadcast(new Intent(LauncherApp.ACTION_FINISH_SCREENSAVER));
                    SettingsHelper.set(SettingsHelper.ADMIN__EMERGENCY_ALERTED_SHOW, true);
                    Intent intent = new Intent(LauncherApp.getInstance(), EmergencyAlertActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    LauncherApp.getInstance().startActivity(intent);
                }

                QFireAlarmNotify response = new QFireAlarmNotify(true, header.transactionID);
                sendRequest(FunctionID.FIRE_ALARM_NOTIFY, response.toString(true), 1);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void process_FunctionID_FIRE_TO_NORMAL_REQ(XHeader header, String message) {
        try {
            JSONObject jsonObject = new JSONObject(message);
            if (jsonObject.isNull("resultCode")) {
                if(!LauncherApp.isPhoneCalling) {
                    if (SensorService.getInstance() != null) {
                        SensorService.getInstance().closeAutoDoor();
                    }
                    LocalBroadcastManager.getInstance(getApplicationContext())
                            .sendBroadcast(new Intent(EmergencyAlertActivity.ALERT_TYPE_EMERGENCY_RELEASED));
                }
                QFireToNormalReq response = new QFireToNormalReq(true, header.transactionID);
                sendRequest(FunctionID.FIRE_TO_NORMAL_REQ, response.toString(true), 1);
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }

    }

    private void process_FunctionID_UNRECEIVED_PARCEL_REQ(XHeader header, String message) {
        XUnreceivedParcelReq request = new Gson().fromJson(message,XUnreceivedParcelReq.class);
        if(StringHelper.equals(request.resultCode, "OK")) {
            LauncherApp.updateParcelList(request.data.dongho);
        }
    }

    private void process_FunctionID_UNRECEIVED_PARCEL_SYNC_REQ(XHeader header, String message) {
        XUnreceivedParcelSyncReq request = new Gson().fromJson(message, XUnreceivedParcelSyncReq.class);
        LauncherApp.updateParcelList(request.data.dongho);
        QUnreceivedParcelSyncReq resp = new QUnreceivedParcelSyncReq(request.header.transactionID, true);
        sendResponse(FunctionID.UNRECEIVED_PARCEL_SYNC_REQ, resp.toString(), 1);
    }

    private void process_FunctionId_LOBBY_IO_USER_SET(XHeader header, String message) {
        XLobbyIOUserSet response = new Gson().fromJson(message, XLobbyIOUserSet.class);
        boolean result = true;
        //user type check
        switch (response.data.lobbyIOUserType) {
            case XLobbyIOUserSet.TYPE_PWD:
            case XLobbyIOUserSet.TYPE_CARD:
                break;
            default:
                result = false;
                break;
        }
        //data flag check
        switch (response.data.dataFlag) {
            case XLobbyIOUserSet.FLAG_WHOLE_RES:
            case XLobbyIOUserSet.FLAG_INDIV_RES:
                break;
            default:
                result = false;
                break;
        }
        //cmd type check (does not exist)
        switch (response.data.cmdType) {
            case XLobbyIOUserSet.CMD_REGISTER:
            case XLobbyIOUserSet.CMD_REMOVE:
                break;
            default:
                result = false;
                break;
        }
        if (result && response.data.dataFlag.equals(XLobbyIOUserSet.FLAG_INDIV_RES)) {
            // 개별 세대에 동/호 정보가 누락되면 fail
            if (response.data.dongho.length() != 8)
                result = false;
        }


        //dataflag = 0(전체세대), cmdType = 1(등록) 이면 6.6.1 공동현관 출입 사용자 정보 요청 후 데이터 갱신.
        if (result && StringHelper.equals(response.data.dataFlag, XLobbyIOUserSet.FLAG_WHOLE_RES)){
            // 전체세대
            if (StringHelper.equals(response.data.cmdType, XLobbyIOUserSet.CMD_REGISTER)) {
                // 6.6.1 요청 후 데이터 갱신
                QLobbyIOUserReq req = new QLobbyIOUserReq(true, header.transactionID);
                req.data.lobbyIOUserType = response.data.lobbyIOUserType;
                req.data.dataFlag = response.data.dataFlag;
                sendRequest(FunctionID.LOBBY_IO_USER_REQ,req.toString(true),1);
            } else if (StringHelper.equals(response.data.cmdType, XLobbyIOUserSet.CMD_REMOVE)) {
                // 전체세대 삭제 -> io user type 체크후 해당 db 삭제
                if (StringHelper.equals(response.data.lobbyIOUserType, XLobbyIOUserSet.TYPE_PWD)) {
                    // pw db delete
                    PasswordDBHelper.removeAll();
                    Logger.d(FunctionID.LOBBY_IO_USER_SET, "Password all deleted");
                } else if (StringHelper.equals(response.data.lobbyIOUserType, XLobbyIOUserSet.TYPE_CARD)) {
                    // card db delete
                    RFCardDBHelper.removeAll();
                    Logger.d(FunctionID.LOBBY_IO_USER_SET, "RF card all deleted");
                }
            }
        } else if (result && StringHelper.equals(response.data.dataFlag, XLobbyIOUserSet.FLAG_INDIV_RES)) {
            // 개별세대
            if (StringHelper.equals(response.data.cmdType, XLobbyIOUserSet.CMD_REGISTER)) {
                // 등록 helper insert
                if (StringHelper.equals(response.data.lobbyIOUserType, XLobbyIOUserSet.TYPE_PWD)) {
                    if(!StringHelper.isEmpty(response.data.ioValue)) {
                        // pw item insert (version 1.0.9 and above)
                        PasswordDBHelper.insertItem(System.currentTimeMillis(),
                                response.data.dongho.substring(0, 4),
                                response.data.dongho.substring(4, 8),
                                response.data.ioValue,
                                "server");
                        Logger.d(FunctionID.LOBBY_IO_USER_SET, "Password inserted "  + response.data.dongho + " - " + response.data.ioValue);
                    }
                    else if(!StringHelper.isEmpty(response.data.cardNo)) {
                        // pw item insert (old version)
                        PasswordDBHelper.insertItem(System.currentTimeMillis(),
                                response.data.dongho.substring(0, 4),
                                response.data.dongho.substring(4, 8),
                                response.data.cardNo,
                                "server");
                        Logger.d(FunctionID.LOBBY_IO_USER_SET, "Password inserted "  + response.data.dongho + " - " + response.data.cardNo);
                    }

                } else if (StringHelper.equals(response.data.lobbyIOUserType,XLobbyIOUserSet.TYPE_CARD)) {
                    // card item insert (version 1.0.9 and above)
                    if(!StringHelper.isEmpty(response.data.ioValue)) {
                        RFCardDBHelper.insertItem(System.currentTimeMillis(),
                                response.data.dongho.substring(0, 4),
                                response.data.dongho.substring(4, 8),
                                response.data.ioValue,
                                "server");
                        Logger.d(FunctionID.LOBBY_IO_USER_SET, "RF card inserted " + response.data.dongho + " - " + response.data.ioValue);
                    }
                    // old version
                    else if(!StringHelper.isEmpty(response.data.cardNo)) {
                        RFCardDBHelper.insertItem(System.currentTimeMillis(),
                                response.data.dongho.substring(0, 4),
                                response.data.dongho.substring(4, 8),
                                response.data.cardNo,
                                "server");
                        Logger.d(FunctionID.LOBBY_IO_USER_SET, "RF card inserted " + response.data.dongho + " - " + response.data.cardNo);
                    }

                }
            } else if (StringHelper.equals(response.data.cmdType,XLobbyIOUserSet.CMD_REMOVE)) {
                // 삭제 helper remove
                if (StringHelper.equals(response.data.lobbyIOUserType, XLobbyIOUserSet.TYPE_PWD)) {
                    if(!StringHelper.isEmpty(response.data.ioValue)) {
                        // pw item remove (version 1.0.9 and above)
                        if (PasswordDBHelper.hasPwNumber(response.data.ioValue).equals("NO"))
                            Logger.d(FunctionID.LOBBY_IO_USER_SET, "Password deleted");
                    }
                    else if(!StringHelper.isEmpty(response.data.cardNo)) {
                        // pw item remove
                        if (PasswordDBHelper.hasPwNumber(response.data.cardNo).equals("NO"))
                            Logger.d(FunctionID.LOBBY_IO_USER_SET, "Password deleted");
                    }
                } else if (StringHelper.equals(response.data.lobbyIOUserType, XLobbyIOUserSet.TYPE_CARD)) {
                    if(!StringHelper.isEmpty(response.data.ioValue)) {
                        // card item remove (version 1.0.9 and above)
                        if(RFCardDBHelper.hasCardNumber(response.data.ioValue))
                            Logger.d(FunctionID.LOBBY_IO_USER_SET, "RF card deleted");
                    }
                    else if(!StringHelper.isEmpty(response.data.cardNo)) {
                        // card item remove
                        if(RFCardDBHelper.hasCardNumber(response.data.cardNo))
                            Logger.d(FunctionID.LOBBY_IO_USER_SET, "RF card deleted");
                    }
                }
            }
        }

        QLobbyIOUserSet res = new QLobbyIOUserSet(result, header.transactionID);
        sendResponse(FunctionID.LOBBY_IO_USER_SET, res.toString(true),1);

    }


    private void broadcastNotification(@CsUtils.NotificationType int type, Bundle bundle) {
        int size = mCallbacks.beginBroadcast();
        for(int i=0; i<size; i++) {
            try {
                mCallbacks.getBroadcastItem(i).onNotificationReceived(type, bundle);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        mCallbacks.finishBroadcast();
    }

    static class UpdateCheckTask extends AsyncTask<Bundle, Void, Boolean> {

        private static final String DOWNLOAD_DIR = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getPath();

        String ftpUrl;
        int port;
        String userId;
        String userPwd;
        String path;
        String file;
        String tid;

        @Override
        protected void onPostExecute(Boolean result) {
            super.onPostExecute(result);
            //반드시 transaction ID 가 있을 경우에만 Response 를 발송한다.
            if(ComplexWsService.getInstance() != null && !StringHelper.isEmpty(tid)) {
                QApplyRequest response = new QApplyRequest(result, tid);
                ComplexWsService.getInstance().sendResponse(FunctionID.APPLY_REQUEST, response.toString(), 1);
            }
            if(result) {
                if(ComplexWsService.getInstance() != null) {
                    QApplyNoti applyNoti = new QApplyNoti(true);
                    applyNoti.data.timestamp = TimeHelper.nowToString("yyyy-MM-dd HH:mm:ss");
                    applyNoti.data.applyType = "Update";
                    ComplexWsService.getInstance().sendRequest(FunctionID.APPLY_NOTI,applyNoti.toString(false),1);
                }
                Intent intent = new Intent();
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.setClassName("com.pluto.hn.packageinstaller",
                        "com.pluto.hn.packageinstaller.UpdateActivity");
                intent.putExtra("ip", ftpUrl);
                intent.putExtra("port", String.valueOf(port));
                intent.putExtra("usr", userId);
                intent.putExtra("pwd", userPwd);
                intent.putExtra("path", path);
                intent.putExtra("file", file);
                LauncherApp.getInstance().startActivity(intent);
            }
        }

        @Override
        protected Boolean doInBackground(Bundle... params) {
            try {
                ftpUrl = params[0].getString("server");
                port = params[0].getInt("port");
                userId = params[0].getString("user");
                userPwd = params[0].getString("password");
                path = params[0].getString("path");
                file = params[0].getString("file");
                tid = params[0].getString("transactionId");

                JSch ssh = new JSch();
                Session session = ssh.getSession(userId, ftpUrl, port);
                java.util.Properties config = new java.util.Properties();
                config.put("StrictHostKeyChecking", "no");
                session.setConfig(config);
                session.setPassword(userPwd);
                session.connect(3000);
                Channel channel = session.openChannel("sftp");
                channel.connect();

                ChannelSftp sftp = (ChannelSftp) channel;
                if (path.startsWith("/"))
                    path = "." + path;
                else if (StringHelper.isEmpty(path))
                    path = "/";
                sftp.cd(path);
                sftp.get(file,DOWNLOAD_DIR + "/" + file);
                if(file.equals("package.conf")) {
                    try {
                        BufferedReader bufferedReader = new BufferedReader(new FileReader(DOWNLOAD_DIR + "/" + file));
                        StringBuilder builder = new StringBuilder();
                        String line;
                        while((line = bufferedReader.readLine())!=null) {
                            builder.append(line);
                        }
                        Logger.d(TAG, builder.toString());
                        UpdatePackage packageInfo = new Gson().fromJson(builder.toString(), UpdatePackage.class);
                        Logger.d(TAG, packageInfo.toJson());
                        if(packageInfo.packages.size() > 0) {
                            for(UpdatePackage.Item item : packageInfo.packages) {
                                // configuration 다온로드 OK!!!!
                                String currentVersion = getPackageVersion(LauncherApp.getInstance(), item.packageName);
                                Logger.d(TAG, "package name = " + item.packageName + " -> local: " + currentVersion + " / remote: " + item.version);
                                if(currentVersion.isEmpty())
                                    return true;
                                else if(!currentVersion.equals(item.version))
                                    return true;
                            }
                        }
                    } catch (IOException | JsonSyntaxException e) {
                        e.printStackTrace();
                    }
                }
            }
            catch (Exception e) {
                e.printStackTrace();
            }
            return false;
        }
    }

    private static String getPackageVersion(Context context, String packageName) {
        try {
            PackageInfo packageInfo = context.getPackageManager().getPackageInfo(packageName, 0);
            return packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            //Handle exception
        }
        return "Package Not found";
    }

    private void doAdminDataReset() {
        new Thread(() -> {
            SettingsHelper.factoryReset(this);
            if(Repository.getInstance() != null) {
                Repository.getInstance().clearAll();
            }
            ComplexWsHelper.notifyRestart(CsUtils.Restart_Reset);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
                    pm.reboot("factory reset");
                }
            }, 1000);
        }).start();
    }

    public void updateActiveNetworkInfo() {
        boolean ipAddressChanged = false;
        String ipAddress = "";
        int networkType = 0;
        ConnectivityManager connMgr = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        if(connMgr != null) {
            Network activeNetwork = connMgr.getActiveNetwork();
            if (activeNetwork != null) {
                NetworkCapabilities capabilities = connMgr.getNetworkCapabilities(activeNetwork);
                if (capabilities != null) {
                    LinkProperties linkProperties = connMgr.getLinkProperties(activeNetwork);
                    if (linkProperties != null) {
                        List<LinkAddress> linkAddresses = linkProperties.getLinkAddresses();
                        for (int i = 0; i < linkAddresses.size(); i++) {
                            LinkAddress linkAddress = linkAddresses.get(i);
                            if (SystemInfo.isGlobalPreferred(linkAddress)) {
                                ipAddress = linkAddress.getAddress().getHostAddress();
                                break;
                            }
                        }

                        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                            networkType = NetworkCapabilities.TRANSPORT_ETHERNET;
                        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                            networkType = NetworkCapabilities.TRANSPORT_WIFI;
                        }

                        if (ipAddress != null && !ipAddress.isEmpty()) {
                            // Null check 필수.
                            ipAddressChanged = (localIpAddress == null || !localIpAddress.equals(ipAddress));
                        }
                    }
                }
            }
        }

        if(StringHelper.isEmpty(ipAddress) || networkType == 0) {
            // Network disconnected!!!
            Logger.e(TAG, "<=============== NETWORK NOT CONNECTED ===============>");
            activeNetworkType = networkType;
        }
        else {
            localIpAddress = ipAddress;
            if(activeNetworkType != networkType || ipAddressChanged) {
                activeNetworkType = networkType;
                if(complexClient != null && complexClient.isConnected()) {
                    // restart service
                    serviceHandler.removeCallbacksAndMessages(null);
                    serviceHandler.postDelayed(ComplexWsService.this::disconnectService, 1000);
                }
            }
        }
    }

    public String getLocalIpAddress() {
        return localIpAddress;
    }

    public int getActiveNetworkType() {
        updateActiveNetworkInfo();
        return activeNetworkType;
    }

    private void disconnectService() {
        // 에러가 발생하면 connection 종료 후 재시도
        if(complexClient != null) {
            complexClient.disconnect();
        }
        // 1분 후 재시도
        serviceHandler.removeCallbacks(serviceConnectionRunnable);
        serviceHandler.postDelayed(serviceConnectionRunnable, ERROR_TRY_IN_MILLIS);
        Intent intent = new Intent(ACTION_CONNECTION_STATUS_CHANGED);
        intent.putExtra("status", "error");
        localBroadcastManager.sendBroadcast(intent);
    }

    private Runnable messageSenderRunnable;
    private void startSendingMessages() {
        messageSenderRunnable = new Runnable() {
            @Override
            public void run() {
                sendMessageToServer(); // ❶ 메시지를 보내는 함수 호출
                gwServiceHandler.postDelayed(this, 15000);

            }
        };

        gwServiceHandler.postDelayed(messageSenderRunnable, 15000); // ❸ 처음 시작도 15초 후
    }

    private void stopSendingMessages() {
        if (messageSenderRunnable != null) {
            gwServiceHandler.removeCallbacks(messageSenderRunnable);
            messageSenderRunnable = null;
        }
    }

    private void sendMessageToServer() {
        try {
            JSONObject json = new JSONObject();
            json.put("method", "conn");
            json.put("device", "lobby");

            String jsonString = json.toString();
            complexClient.sendRequest(jsonString);

        } catch (Exception e) {
            Logger.e(TAG, e.getMessage(), e);
        }
    }


}
