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

import android.content.Context;
import android.util.Log;

import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Logger;

import org.json.JSONObject;

public class ConnectableCheck {
    private static final String TAG = ConnectableCheck.class.getSimpleName();
    public interface OnResultListener {
        void onCallBackConnectedCheck(boolean res);
    }

    private final String hostname;
    Context context;
    private OnResultListener listener;
    private void setOnResultListener(OnResultListener listener) {
        this.listener = listener;
    }

    private ConnectableCheck(String hostname, Context context) {
        this.hostname = hostname;
        this.context = context;
    }
    private void start() {
        // isReachable method should be called in OTHER THREAD
        new Thread(() -> {
            boolean result = true;
            if( (Boolean) SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(context);
                apiHelper.sendRegistrationInfoToServer("login",
                        this::onConnectCheck);
            } else {
                Log.d(TAG, "network off ");
            }

        }).start();
    }

    private void onConnectCheck(JSONObject res) {
        Logger.e(TAG, "connectCheck1:" + res.optString("result"));
        if(listener != null) {
            if(res.optString("result").equals("true")) {
                //Logger.e(TAG, "serveronConnectCheck2:" + res.optString("result"));
                listener.onCallBackConnectedCheck(true);
            } else {
                //Logger.e(TAG, "serveronConnectCheck3:" + res.optString("result"));
                listener.onCallBackConnectedCheck(false);
            }
        }

    }

    public static void start(String hostname, Context context, OnResultListener listener) {
        ConnectableCheck connectableCheck = new ConnectableCheck(hostname, context);
        connectableCheck.setOnResultListener(listener);
        connectableCheck.start();
    }

}
