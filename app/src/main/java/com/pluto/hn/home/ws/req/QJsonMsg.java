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


package com.pluto.hn.home.ws.req;

import androidx.annotation.NonNull;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.cs.XHeader;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public abstract class QJsonMsg {

    ExclusionStrategy strategy = new ExclusionStrategy() {
        @Override
        public boolean shouldSkipClass(Class<?> clazz) {
            return false;
        }

        @Override
        public boolean shouldSkipField(FieldAttributes field) {
            return field.getName().startsWith("resultCode");
        }
    };

    public XHeader header;
    public String resultCode;

    public QJsonMsg(String functionId, boolean result) {
        header = CsUtils.makeXHeader(functionId, LauncherApp.getAccessToken());
        resultCode = result ? "OK" : "FAIL";
    }

    public QJsonMsg(String functionId, boolean result, String tid) {
        header = CsUtils.makeXHeader(functionId, LauncherApp.getAccessToken(), tid);
        resultCode = result ? "OK" : "FAIL";
    }

    public QJsonMsg() {

    }

    public void setTransactionId(String tid) {
        header.transactionID = tid;
    }

    @NonNull
    @Override
    public String toString() {
        return toString(true);
    }

    @NonNull
    public String toString(boolean needResultCode) {
        if(SystemInfo.isEmulator()) {
            Gson gson;
            if(needResultCode) {
                gson = new GsonBuilder()
                        .setPrettyPrinting().create();
            }
            else {
                gson = new GsonBuilder().addSerializationExclusionStrategy(strategy)
                        .setPrettyPrinting().create();
            }
            return gson.toJson(this);
        }
        Gson gson;
        if(needResultCode) {
            gson = new GsonBuilder().create();
        }
        else {
            gson = new GsonBuilder()
                    .addSerializationExclusionStrategy(strategy).create();
        }
        return gson.toJson(this);
    }
}
