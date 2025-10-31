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

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.os.RemoteException;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;


import com.pluto.hn.home.IWsService;
import com.pluto.hn.home.IWsServiceCallback;
import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.cs.FunctionID;
import com.pluto.hn.home.commonlib.cs.XLoginReq;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.ws.req.QApplyRequest;
import com.pluto.hn.home.ws.req.QLobbyIOUserReq;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

public class ComplexWsHelper extends ServiceClient{

    private static final String TAG = ComplexWsHelper.class.getSimpleName();

    public static final String REQ_FAILED = "RequestFailed";
    public static final String SERVICE_CLASS_NAME = SERVICE_PACKAGE_NAME + ".service.ComplexWsService";

    public static final String CONNECTION_STATUS_CHANGED = TAG + ".CONNECTION_STATUS_CHANGED";
    public static final String ACTION_CS_CHANNEL_OPENED = "vendor.support.server.ACTION_CS_CHANNEL_OPENED";
    public static final String ACTION_CS_CHANNEL_CLOSED = "vendor.support.server.ACTION_CS_CHANNEL_CLOSED";
    public static final String ACTION_GW_CHANNEL_OPENED = "vendor.support.server.ACTION_GW_CHANNEL_OPENED";
    public static final String ACTION_GW_CHANNEL_CLOSED = "vendor.support.server.ACTION_GW_CHANNEL_CLOSED";
    public static final String ACTION_CS_MESSAGE_RECEIVED = "vendor.support.server.ACTION_CS_MESSAGE_RECEIVED";
    public static final String ACTION_GW_MESSAGE_RECEIVED = "vendor.support.server.ACTION_GW_MESSAGE_RECEIVED";
    public static final String ACTION_CS_NOTIFICATION_RECEIVED = "vendor.support.server.ACTION_CS_NOTIFICATION_RECEIVED";

    private static XLoginReq loginReq;
    private String localIpAddress;
    private int activeNetworkType;
    private String myAddressDong;
    private String myAddressHo;

    public interface OnResponseListener {
        void onResponse(String message);
    }
    private List<OnResponseListener> onResponseListeners;
    private static WeakReference<ComplexWsHelper> sInstance = null;
    private IWsService mWsService = null;
    private final ServiceConnection mServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            mWsService = IWsService.Stub.asInterface(service);
            Logger.d(TAG, "--------------- Service connected ---------------");
            sendConnectionEvent(CONNECTION_STATUS_CHANGED,true);
            if(isServerConnected()) { // if already connected...
                sendConnectionEvent(ACTION_CS_CHANNEL_OPENED, true);
            }
            try {
                mWsService.registerCallback(serviceCallback);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            Logger.d(TAG, "--------------- Service disconnected ---------------");
            mWsService = null;
            sendConnectionEvent(CONNECTION_STATUS_CHANGED,false);
            reconnect(1000);
        }
    };

    private final IWsServiceCallback serviceCallback = new IWsServiceCallback.Stub() {
        @Override
        public void onCSChannelOpened() throws RemoteException {
            sendConnectionEvent(ACTION_CS_CHANNEL_OPENED, true);
        }

        @Override
        public void onCSChannelClosed() throws RemoteException {
            sendConnectionEvent(ACTION_CS_CHANNEL_CLOSED, true);
        }

        @Override
        public void onGWChannelOpened() throws RemoteException {
            sendConnectionEvent(ACTION_GW_CHANNEL_OPENED, true);
        }

        @Override
        public void onGWChannelClosed() throws RemoteException {
            sendConnectionEvent(ACTION_GW_CHANNEL_CLOSED, true);
        }

        @Override
        public void onMessageReceived(String functionId, String message) throws RemoteException {
            for(OnResponseListener listener : onResponseListeners) {
                listener.onResponse(message);
            }
            sendMessageEvent(functionId, message);
            if(functionId.equals(FunctionID.LOGIN_REQ)) {
                loginReq = SystemInitHelper.loadLoginReqFromStorage(context);
            }
        }

        @Override
        public void onNotificationReceived(int type, Bundle bundle) throws RemoteException {
            sendNotificationEvent(type, bundle);
        }
    };

    /**
     * Please use getInstance(Context context) instead..
     * @return Instance of Preference
     */
    @Nullable
    public static ComplexWsHelper getInstance() {
        if(sInstance == null) return null;
        return sInstance.get();
    }

    @NonNull
    public static ComplexWsHelper getInstance(Context context) {
        if(sInstance == null) {
            return create(context);
        }
        return sInstance.get();
    }

    public static ComplexWsHelper create(Context context) {
        if(sInstance == null) {
            ComplexWsHelper instance = new ComplexWsHelper(context);
            sInstance = new WeakReference<>(instance);
        }
        return sInstance.get();
    }

    public static XLoginReq getLoginReq(Context context) {
        return SystemInitHelper.loadLoginReqFromStorage(context);
    }
    
    public ComplexWsHelper(Context context) {
        super(context, SERVICE_CLASS_NAME);
        onResponseListeners = new ArrayList<>();
        loginReq = SystemInitHelper.loadLoginReqFromStorage(context);
        connectionHandler.post(connectServiceTask);
    }

    public void registerResponseListener(OnResponseListener listener) {
        this.onResponseListeners.add(listener);
    }

    public void unregisterResponseListener(OnResponseListener listener) {
        this.onResponseListeners.remove(listener);
    }

    public static void reloadLoginReq(Context context) {
        loginReq = SystemInitHelper.loadLoginReqFromStorage(context);
    }


    @Override
    public boolean isConnected() {
        return mWsService != null;
    }

    @Override
    public void connectService() {
        Logger.d(TAG, "--------------- connecting ---------------");
        Intent intent = new Intent();
        intent.setClassName(SERVICE_PACKAGE_NAME, SERVICE_CLASS_NAME);
        intent.setAction(IWsService.class.getCanonicalName());
        context.bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    public void disconnectService() {
        connectionHandler.removeCallbacksAndMessages(null);
        try {
            if(mWsService != null) {
                mWsService.unregisterCallback(serviceCallback);
                // Service not registered error can occur
                context.unbindService(mServiceConnection);
            }
        }
        catch(RemoteException|IllegalArgumentException e) {
            e.printStackTrace();
        }
    }

    private void sendMessageEvent(String functionId, String message) {
        Intent intent = new Intent(ACTION_CS_MESSAGE_RECEIVED);
        intent.putExtra("functionId", functionId);
        intent.putExtra("message", message);
        localBroadcastManager.sendBroadcast(intent);
    }

    private void sendNotificationEvent(@CsUtils.NotificationType int type, Bundle bundle) {
        Intent intent = new Intent(ACTION_CS_NOTIFICATION_RECEIVED);
        intent.putExtra("notification", type);
        intent.putExtra("extra", bundle);
        localBroadcastManager.sendBroadcast(intent);
    }

    public IWsService getService() {
        return mWsService;
    }

    private static boolean isServiceDisconnected() {
        if(sInstance == null || sInstance.get()==null) {
            Logger.e(TAG, "instance not created yet");
            return true;
        }
        if(sInstance.get().mWsService == null) {
            Logger.e(TAG, "service connection not established yet");
            sInstance.get().reconnect(500);
            return true;
        }
        return false;
    }

    public static void reconnectServer() {
        if(SystemInfo.isEmulator()) return;
        if(isServiceDisconnected())  {
            return;
        }
        try {
            sInstance.get().mWsService.reconnect();
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    public static boolean isServerConnected() {
        if(SystemInfo.isEmulator()) return false;
        if(isServiceDisconnected())  {
            return false;
        }

        try {
            return sInstance.get().mWsService.isConnected();
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static boolean isGatewayConnected() {
        if(SystemInfo.isEmulator()) return false;
        if(isServiceDisconnected())  {
            return false;
        }

        try {
            return sInstance.get().mWsService.isGatewayConnected();
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static String sendRequest(String functionId, String json) {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            return sInstance.get().mWsService.sendRequest(functionId, json);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }

    public static String requestPWDBUpdate() {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            QLobbyIOUserReq request = new QLobbyIOUserReq(true);
            request.data.lobbyIOUserType = QLobbyIOUserReq.TYPE_PASSWORD;
            request.data.dataFlag = QLobbyIOUserReq.FLAG_WHOLE;
            return sInstance.get().mWsService.sendRequest(FunctionID.LOBBY_IO_USER_REQ, request.toString(false));
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }

    public static String requestCardDBUpdate() {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            QLobbyIOUserReq request = new QLobbyIOUserReq(true);
            request.data.lobbyIOUserType = QLobbyIOUserReq.TYPE_CARD;
            request.data.dataFlag = QLobbyIOUserReq.FLAG_WHOLE;
            return sInstance.get().mWsService.sendRequest(FunctionID.LOBBY_IO_USER_REQ, request.toString(false));
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }

    public static String requestAppVersion() {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            QApplyRequest applyRequest = new QApplyRequest(true);
            return sInstance.get().mWsService.sendRequest(FunctionID.APPLY_REQUEST, applyRequest.toString(false));
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }

    public static boolean responseUpgrade(boolean ok) {
        if(isServiceDisconnected())  {
            return false;
        }
        try {
            return sInstance.get().mWsService.sendResponse(FunctionID.APPLY_REQUEST, ok);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static boolean responseSpecificInfoSet(boolean ok) {
        if(isServiceDisconnected())  {
            return false;
        }
        try {
            return sInstance.get().mWsService.sendResponse(FunctionID.SPECIFIC_INFO_SET, ok);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static String notifyRestart(@CsUtils.RestartReason String reason) {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            return sInstance.get().mWsService.notifyRestart(reason);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }


    public static String notifyPasswordChanged(String type, String oldPwd, String newPwd) {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            return sInstance.get().mWsService.notifyPasswordChange(type, oldPwd, newPwd);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }
    
    
    public static String notifyLobbyEntry(String method, String number, String dong, String ho, String flag) {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            return sInstance.get().mWsService.notifyLobbyEntry(method, dong, ho, number, flag);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }

    public static String notifyEmergencySet(boolean set, String type, String location, String description) {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            return sInstance.get().mWsService.notifyEmergencySet(set, type, location, description);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }

    public static String notifyVisitor(String path, String fileName) {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            return sInstance.get().mWsService.notifyVisitor(path, fileName);
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }

    public static String requestWeather() {
        if(isServiceDisconnected())  {
            return REQ_FAILED;
        }
        try {
            return sInstance.get().mWsService.requestWeatherInfo();
        } catch (RemoteException e) {
            e.printStackTrace();
        }
        return REQ_FAILED;
    }
}
