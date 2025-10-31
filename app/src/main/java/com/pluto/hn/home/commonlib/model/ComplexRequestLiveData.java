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

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;


import java.util.ArrayList;
import java.util.List;

public class ComplexRequestLiveData extends ViewModel {

    private final MutableLiveData<List<ComplexRequestObject>> liveData
            = new MutableLiveData<>();

    public ComplexRequestLiveData() {
        super();
        ArrayList<ComplexRequestObject> listData = new ArrayList<>();
        liveData.setValue(listData);
    }

    public int getSize() {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData != null) return listData.size();
        return 0;
    }

    public void clearAll() {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData != null) {
            listData.clear();
            liveData.postValue(listData);
        }
    }

    public void addRequest(ComplexRequestObject requestObject) {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData == null) {
            listData = new ArrayList<>();
        }
        listData.add(requestObject);
        liveData.postValue(listData);
    }

    public void removeRequest(String fid, String tid) {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData == null) {
            return;
        }
        for(ComplexRequestObject request : listData ) {
            if(request.funcId.equals(fid) && request.tid.equals(tid)) {
                listData.remove(request);
                break;
            }
        }
    }

    public void removeRequest(String fid) {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData == null) {
            return;
        }
        listData.removeIf(request -> request.funcId.equals(fid));
    }

    public void setRequestFailed(String funcId, String tid) {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData == null) {
            return;
        }
        long currentTimeInMillis = System.currentTimeMillis();
        for(ComplexRequestObject request : listData ) {
            if(request.funcId.equals(funcId) && request.tid.equals(tid)) {
                request.setRequestFailed();
                break;
            }
        }
        liveData.postValue(listData);
    }

    public void findResponse(String header, String message) {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData == null) {
            return;
        }
        for(ComplexRequestObject request : listData ) {
            if(request.equals(header)) {
                request.setResponse(message);
                liveData.postValue(listData);
                break;
            }
        }
    }

    public void checkForExpiredRequest() {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData == null) {
            return;
        }
        long currentTimeInMillis = System.currentTimeMillis();
        for(ComplexRequestObject request : listData ) {
            if(currentTimeInMillis > request.expireTime) {
                request.onTimeout();
                break;
            }
        }
        liveData.postValue(listData);
    }

    public void removeRequest(ComplexRequestObject request) {
        List<ComplexRequestObject> listData = liveData.getValue();
        if(listData == null) {
            return;
        }
        listData.remove(request);
    }

    public MutableLiveData<List<ComplexRequestObject>> getRequests() {
        return liveData;
    }
}
