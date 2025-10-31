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


package com.pluto.hn.home.commonlib.cs;

import android.annotation.SuppressLint;

import androidx.annotation.IntDef;
import androidx.annotation.StringDef;

import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.UUID;

public class CsUtils {

    @Retention(RetentionPolicy.SOURCE)
    @StringDef({ Restart_Normal, Restart_Reset, Restart_Upgrade, Restart_Etc })
    public @interface RestartReason {}
    public static final String Restart_Normal =  "0";
    public static final String Restart_Reset = "1";
    public static final String Restart_Upgrade = "3";
    public static final String Restart_Etc = "4";

    @Retention(RetentionPolicy.SOURCE)
    @StringDef({ Upgrade_None, Upgrade_Success, Upgrade_InProgress, Upgrade_Fail })
    public @interface UpgradeState {}
    public static final String Upgrade_None =  "NO_UPGRADE";
    public static final String Upgrade_Success = "SUCCESS";
    public static final String Upgrade_InProgress = "IN_PROGRESS";
    public static final String Upgrade_Fail = "FAIL";

    @Retention(RetentionPolicy.SOURCE)
    @IntDef({ Notify_Announce, Notify_Parking, Notify_Parcel, Notify_ElevatorArrived, Notify_EVCharge,
            Notify_EMS, Notify_HomeVisitor, Notify_LobbyVisitor, Notify_HomeDoor, Notify_LobbyDoor,
            Notify_OnePass, Notify_Fire, Notify_Emergency, Notify_Etc, Notify_ElevatorControl, Notify_ElevatorStatus })
    public @interface NotificationType {}
    public static final int Notify_Announce =  0;
    public static final int Notify_Parking =  1;
    public static final int Notify_Parcel = 2;
    public static final int Notify_ElevatorArrived = 3;
    public static final int Notify_EVCharge = 4;
    public static final int Notify_EMS = 5;
    public static final int Notify_HomeVisitor = 6;
    public static final int Notify_LobbyVisitor = 7;
    public static final int Notify_HomeDoor = 8;
    public static final int Notify_LobbyDoor = 9;
    public static final int Notify_OnePass = 10;
    public static final int Notify_Fire = 11;
    public static final int Notify_Emergency = 12;
    public static final int Notify_Etc = 13;
    public static final int Notify_ElevatorControl = 14;
    public static final int Notify_ElevatorStatus = 15;

    public static final int SIGNAL_PORT = 8577;
    public static final String PROTOCOL_VERSION = "v1.1.1";
    public static final String NORMAL_MESSAGE = "NORMAL";
    public static final String PAYLOAD_TYPE = "JSON";
    public static final String CS_NODE_ID = "0000000000000000";
    public static final String SOFTWARE_TYPE = "HN";
    public static final String MODEL_NAME = "DSHL-07L1";
    public static final int LOBBY_SIGNAL_PORT = 9577;

    private static String uniqueId;
    public static void resetUUID() {
        uniqueId = null;
    }

    @SuppressLint("DefaultLocale")
    public static String makeSourceId() {
        String complexCode = (String) SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_CODE, "0000");
        String building = "9999";
//        String building = (String)SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, "9999");
        String id = (String)SettingsHelper.get(SettingsHelper.ADMIN__ID_DEVICE, "9901");
        try {
            int cc = Integer.parseInt(complexCode);
            int b = Integer.parseInt(building);
            int i = Integer.parseInt(id);
            return String.format("%04d%04d%04d0002", cc, b, i); // example: 0000 | 9999 | 0001 | 0002
        }catch(NumberFormatException e) {
            e.printStackTrace();
        }
        return "00000000000000";
    }

    public static String getAccessToken() {
        String token = (String)SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, "");
        if(StringHelper.isEmpty(token))
            return UUID.randomUUID().toString();
        return token;
    }

    public static XHeader makeXHeader(String functionId, String accessToken) {
        uniqueId = UUID.randomUUID().toString();
        XHeader header = new XHeader();
        header.protocolVer = CsUtils.PROTOCOL_VERSION;
        header.messageFlag = CsUtils.NORMAL_MESSAGE;
        header.payloadType = CsUtils.PAYLOAD_TYPE;
        header.functionID = functionId;
        header.sourceID = CsUtils.makeSourceId();
        header.destinationID = CsUtils.CS_NODE_ID; // ???? (UNKNOWN)
        header.transactionID = uniqueId;
        header.accessToken = accessToken;
        return header;
    }

    public static XHeader makeXHeader(String functionId, String accessToken, String tid) {
        XHeader header = new XHeader();
        header.protocolVer = CsUtils.PROTOCOL_VERSION;
        header.messageFlag = CsUtils.NORMAL_MESSAGE;
        header.payloadType = CsUtils.PAYLOAD_TYPE;
        header.functionID = functionId;
        header.sourceID = CsUtils.makeSourceId();
        header.destinationID = CsUtils.CS_NODE_ID; // ???? (UNKNOWN)
        header.transactionID = tid;
        header.accessToken = accessToken;
        return header;
    }

    public static String getSecurityTimeOutIndex(int seconds) {
        if(seconds >= 600)
            return "1";
        else if(seconds >= 300)
            return "2";
        else if(seconds >= 240)
            return "3";
        else if(seconds >= 180)
            return "4";
        else if(seconds >= 150)
            return "5";
        else if(seconds >= 120)
            return "6";
        else if(seconds >= 90)
            return "7";
        else if(seconds >= 60)
            return "8";
        return "9";
    }

    public static int getSecurityTimeOutFromIndex(String index) {
        switch(index) {
            case "1": return 600;
            case "2": return 300;
            case "3": return 240;
            case "4": return 180;
            case "5": return 150;
            case "6": return 120;
            case "7": return 90;
            case "8": default: return 60;
            case "0": return 30;
        }
    }


    public static boolean validateLoginReq(XLoginReq loginReq) {
        if(loginReq == null) return false;
        if(loginReq.data == null) return false;
        if(loginReq.data.addressInfo == null) return false;
        if(loginReq.data.basicInfo == null) return false;
        return (loginReq.data.contentsUseURL != null);
    }
}
