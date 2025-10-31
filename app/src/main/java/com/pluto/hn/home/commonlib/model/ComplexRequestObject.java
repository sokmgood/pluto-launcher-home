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
package com.pluto.hn.home.commonlib.model;

import androidx.lifecycle.LifecycleOwner;

import com.pluto.hn.home.commonlib.cs.XHeader;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import org.json.JSONException;
import org.json.JSONObject;

public class ComplexRequestObject {

    private static final String TAG = "ComplexRequest";

    public final long expireTime;
    public String funcId;
    public String tid;
    public String request;
    public String response;

    public boolean requestAdded;
    public boolean stateChanged;
    public int REQUEST_STATE = REQUEST_STARTED;

    public static final String REASON_MALFORMED_MESSAGE = "malformed message error";
    public static final String REASON_RESPONSE_TIMEOUT = "response time out";
    public static final String REASON_REQUEST_FAILED = "request failed";

    public static final int REQUEST_STARTED = 0;
    public static final int REQUEST_RESPONSE = 1;
    public static final int REQUEST_ERROR = 2;

    private static final int TIMEOUT = 5000;

    public interface Listener {
        void onResponse(String response);
        void onError(String reason);
    }
    private LifecycleOwner lifecycleOwner;
    private String errorPhrase;
    private final Listener responseListener;

    public ComplexRequestObject(LifecycleOwner lifecycleOwner, String request, Listener listener) {
        this.lifecycleOwner = lifecycleOwner;
        expireTime = System.currentTimeMillis() + TIMEOUT;
        responseListener = listener;
        try {
            JSONObject jsonObject = new JSONObject(request);
            String header = jsonObject.getString("header"); // parse header first
            XHeader xheader = new Gson().fromJson(header, XHeader.class);
            this.funcId = xheader.functionID;
            this.tid = xheader.transactionID;
            this.request = request;
            this.stateChanged = false;
            this.requestAdded = true;
    }
        catch(JsonSyntaxException | JSONException e) {
            e.printStackTrace();
            this.errorPhrase = REASON_MALFORMED_MESSAGE;
            this.requestAdded = false;
            this.stateChanged = true;
        }
    }

    public boolean equals(String header) {
        XHeader xheader = new Gson().fromJson(header, XHeader.class);
        if(StringHelper.isEmpty(xheader.functionID)) return false;
        if(StringHelper.isEmpty(xheader.transactionID)) return false;
        return(xheader.functionID.equals(this.funcId) && xheader.transactionID.equals(this.tid));
    }

    public void setResponse(String response) {
        REQUEST_STATE = REQUEST_RESPONSE;
        this.response = response;
        this.requestAdded = false;
        this.stateChanged = true;
    }

    public void onTimeout() {
        REQUEST_STATE = REQUEST_ERROR;
        this.errorPhrase = REASON_RESPONSE_TIMEOUT;
        this.requestAdded = false;
        this.stateChanged = true;
    }

    public void setRequestFailed() {
        REQUEST_STATE = REQUEST_ERROR;
        this.errorPhrase = REASON_REQUEST_FAILED;
        this.requestAdded = false;
        this.stateChanged = true;
    }

    public void setRequested() {
        this.requestAdded = false;
    }

    public void triggerListener() {
        switch(REQUEST_STATE) {
            case REQUEST_RESPONSE:
                if(this.lifecycleOwner != null && responseListener != null) {
                    Logger.d(TAG, "Request - responded = " + this.funcId);
                    responseListener.onResponse(this.response);
                }
                break;
            case REQUEST_ERROR:
                if(this.lifecycleOwner != null && responseListener != null) {
                    Logger.d(TAG, "Request - error = " + this.funcId + "/" + this.errorPhrase);
                    responseListener.onError(this.errorPhrase);
                }
                break;
        }
    }
}
