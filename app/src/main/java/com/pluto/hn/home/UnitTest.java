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


package com.pluto.hn.home;

import android.os.Handler;
import android.util.Log;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.cs.FunctionID;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.helper.TimeHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.service.ComplexWsService;
import com.pluto.hn.home.ws.req.QLobbyIOUserReq;

public class UnitTest {

    private static final String TAG = UnitTest.class.getSimpleName();
    public static void requestRFCardList() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = "{\n" +
                            "   \"header\":{\n" +
                            "      \"protocolVer\":\"v1.1.1\",\n" +
                            "      \"messageFlag\":\"URGENT\",\n" +
                            "      \"payloadType\":\"JSON\",\n" +
                            "      \"functionID\":\"FireAlarmNoti\",\n" +
                            "      \"sourceID\":\"0000000000000000\",\n" +
                            "      \"destinationID\":\"0000999900010002\",\n" +
                            "      \"transactionID\":\"6d809e28-1df8-11ed-861d-0242ac120002\",\n" +
                            "      \"accessToken\":\"6fee0f11-9c5e-4340-845c-34e6b5e6dd3b\"\n" +
                            "   }\n" +
                            "}";
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onChannelMessage(null,message);
                }
            }, 1000);
        }
    }

    public static void requestPasswordList() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = "{\n" +
                            "   \"header\":{\n" +
                            "      \"protocolVer\":\"v1.1.1\",\n" +
                            "      \"messageFlag\":\"URGENT\",\n" +
                            "      \"payloadType\":\"JSON\",\n" +
                            "      \"functionID\":\"FireAlarmNoti\",\n" +
                            "      \"sourceID\":\"0000000000000000\",\n" +
                            "      \"destinationID\":\"0000999900010002\",\n" +
                            "      \"transactionID\":\"6d809e28-1df8-11ed-861d-0242ac120002\",\n" +
                            "      \"accessToken\":\"6fee0f11-9c5e-4340-845c-34e6b5e6dd3b\"\n" +
                            "   }\n" +
                            "}";

                    QLobbyIOUserReq req = new QLobbyIOUserReq(true);
                    req.data.lobbyIOUserType = "2";
                    req.data.dataFlag = "1";
                    req.data.dongho = "01010102";
                    Log.d("UnitTest", req.toString(false));
                    ComplexWsService.getInstance().sendRequest(FunctionID.LOBBY_IO_USER_REQ, req.toString(false), 1);
                }
            }, 1000);
        }
    }


    public static void requestSpecificInfoReq() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = StorageHelper.readRawFile(LauncherApp.getInstance(), R.raw.unit_test_cs_specific_info_req);
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onEmulatedMessage(message);
                }
            }, 1000);
        }
    }

    public static void requestOptionInfoReq() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = StorageHelper.readRawFile(LauncherApp.getInstance(), R.raw.unit_test_cs_option_info_req);
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onEmulatedMessage(message);
                }
            }, 1000);
        }
    }

    public static void requestPhoneConfigInfoReq() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = StorageHelper.readRawFile(LauncherApp.getInstance(), R.raw.unit_test_cs_phone_config_info_req);
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onEmulatedMessage(message);
                }
            }, 1000);
        }
    }

    public static void requestPhoneConfigInfoSet() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = StorageHelper.readRawFile(LauncherApp.getInstance(), R.raw.unit_test_cs_phone_config_info_set);
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onEmulatedMessage(message);
                }
            }, 1000);
        }
    }

    public static void requestUnReceivedParcelSyncReq() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = StorageHelper.readRawFile(LauncherApp.getInstance(), R.raw.unit_test_cs_parcel_sync_req);
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onEmulatedMessage(message);
                }
            }, 1000);
        }
    }

    public static void requestLobbyIOUserReq() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = StorageHelper.readRawFile(LauncherApp.getInstance(), R.raw.unit_test_cs_lobby_io_user_req);
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onEmulatedMessage(message);
                }
            }, 1000);
        }
    }

    public static void requestLobbyIOUserSet() {
        if (ComplexWsService.getInstance() != null) {
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    String message = StorageHelper.readRawFile(LauncherApp.getInstance(), R.raw.unit_test_cs_lobby_io_user_set);
                    Log.d("UnitTest", message);
                    ComplexWsService.getInstance().onEmulatedMessage(message);
                }
            }, 1000);
        }
    }

    public static void videoRecordingPath(String targetBuilding, String targetUnit) {
        String path = StorageHelper.getMediaStoragePath(StorageHelper.PATH_VISITOR_LOBBY);
        String videoRecordFile = path + TimeHelper.nowToString("yyyyMMddHHmmss")
                + "_" + StringHelper.formAddress(targetBuilding, targetUnit) + ".mp4";
        Logger.d(TAG, "video recording --- " + videoRecordFile);
    }
}
