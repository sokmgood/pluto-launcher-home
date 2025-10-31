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

import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;

import androidx.annotation.Nullable;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.cs.XLoginReq;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.cs.XPhoneConfigSet;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.InputStream;

public class SystemInitHelper {

    private static final String TAG = SystemInitHelper.class.getCanonicalName();

    public static final String ACTION_SYSTEM_INIT_CHANGED = TAG + ".ACTION_SYSTEM_INIT_CHANGED";


    public static final String LoginReqFileName = "login_request.txt";
    public static final String PhoneConfigInfoName  = "phone_config_info.txt";
    public static final String RoomInfoFileName = "room_info.txt";
    public static final String DeviceListInfoFileName = "device_list_info.txt";

    public static void saveLoginReqToStorage(Context context, XLoginReq loginReq) {
        if(StorageHelper.writeConfigToStorage(
                LoginReqFileName, loginReq.toString())) {
            LocalBroadcastManager.getInstance(context)
                    .sendBroadcast(new Intent(ACTION_SYSTEM_INIT_CHANGED));
        }
    }

    public static XLoginReq loadLoginReqFromStorage(Context context) {
        String content = StorageHelper.readConfigFromStorage(LoginReqFileName);
        if(!StringHelper.isEmpty(content)) {
            try {
                return new Gson().fromJson(content, XLoginReq.class);
            }catch(JsonSyntaxException e) {
                e.printStackTrace();
            }
        }

        try {
            Resources res = context.getResources();
            InputStream fin = res.openRawResource(R.raw.default_login_request);

            StringBuilder stringBuilder = new StringBuilder();
            byte[] b = new byte[fin.available()];
            while(fin.read(b)!=-1) {
                stringBuilder.append(new String(b));
            }
            content = stringBuilder.toString();
            if(!StringHelper.isEmpty(content)) {
                try {
                    return new Gson().fromJson(content, XLoginReq.class);
                }catch(JsonSyntaxException e) {
                    e.printStackTrace();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    public static void savePhoneConfigToStorage(Context context, XPhoneConfigSet infoReq) {
        StorageHelper.writeConfigToStorage(
                PhoneConfigInfoName, infoReq.toString());
    }

    @Nullable
    public static XPhoneConfigSet loadPhoneConfigInfoFromStorage(Context context) {
        String content = StorageHelper.readConfigFromStorage(PhoneConfigInfoName);
        if(!StringHelper.isEmpty(content)) {
            try {
                return new Gson().fromJson(content, XPhoneConfigSet.class);
            }catch(JsonSyntaxException ignored) {
                //e.printStackTrace();
            }
        }
        return null;
    }


}
