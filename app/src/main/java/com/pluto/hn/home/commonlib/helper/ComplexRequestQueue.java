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


import android.os.Handler;
import android.os.Looper;

import androidx.activity.ComponentActivity;

import androidx.lifecycle.ViewModelProvider;


import com.pluto.hn.home.commonlib.model.ComplexRequestLiveData;
import com.pluto.hn.home.commonlib.model.ComplexRequestObject;
import com.pluto.hn.home.commonlib.utils.Logger;


import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;


public class ComplexRequestQueue {

    private static final String TAG = ComplexRequestQueue.class.getSimpleName();

    private final ComplexRequestLiveData requestLiveData;
    private final Handler timeOutHandler = new Handler(Looper.myLooper());
    private final ReentrantLock observerLock = new ReentrantLock();

    public ComplexRequestQueue(ComponentActivity activity) {
        requestLiveData = new ViewModelProvider(activity).get(ComplexRequestLiveData.class);
        requestLiveData.getRequests().observe(activity, requests -> {
            observerLock.lock();
            List<ComplexRequestObject> requestToBeRemoved = new ArrayList<>();
            for(ComplexRequestObject request : requests) {
                if(request.requestAdded) {
                    Logger.d(TAG, "Request Added = " + request.funcId);
                    triggerRequest(request);
                }
                else if(request.stateChanged) {
                    request.triggerListener();
                    requestToBeRemoved.add(request);
                }
            }
            for(ComplexRequestObject req : requestToBeRemoved) {
                requestLiveData.removeRequest(req);
            }
            observerLock.unlock();
        });
        timeOutHandler.postDelayed(this::checkRequestsExpiry, 1000);
    }

    public void destroyQueue() {
        requestLiveData.clearAll();
        timeOutHandler.removeCallbacksAndMessages(null);
    }

    public void registerResponse(String message) {
        if(requestLiveData.getSize() > 0 && !StringHelper.isEmpty(message)) {
            try {
                JSONObject jsonObject = new JSONObject(message);
                String header = jsonObject.getString("header"); // parse header first
                requestLiveData.findResponse(header, message);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }

    public void addRequestToQueue(ComplexRequestObject request) {
        Logger.d(TAG, "Add Request to the queue");
        requestLiveData.addRequest(request);
    }

    public void cancelRequest(String fid, String tid) {
        requestLiveData.removeRequest(fid, tid);
    }

    private void checkRequestsExpiry() {
        requestLiveData.checkForExpiredRequest();
        timeOutHandler.postDelayed(this::checkRequestsExpiry, 1000);
    }

    private void triggerRequest(ComplexRequestObject request) {
        String tid = ComplexWsHelper.sendRequest(request.funcId, request.request);
        Logger.d(TAG, "Request triggered = " + tid);
        if(StringHelper.isEmpty(tid) || tid.equals(ComplexWsHelper.REQ_FAILED)){
            request.setRequestFailed();
        }
        else {
            request.setRequested();
        }
    }
}
