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

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.cs.FunctionID;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.signal.JsonUtil;

import org.json.JSONObject;


public class QLoginReq extends QJsonMsg{

    public static class Data {

        public String method;
        public String device;
        public String serialCode;
        public String builCode;
        public String macAddr;
        public String ipAddr;
        public String ipAddress;
        public String port;
    }

    public Data data;

    public QLoginReq(boolean init, int port, String packageVersion,
                     String upgradeState) {
        super(FunctionID.LOGIN_REQ, true);
        data = new Data();
        data.method = "connect";
        data.device = "lobby";
        data.serialCode = (String) SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,"");
        data.builCode = (String) SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,"");
        data.macAddr = (String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_MACADDRESS,"");
        data.ipAddr = (String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS,"");;
    }

    public JSONObject toJSON() {
        JSONObject json = new JSONObject();
        JsonUtil.jsonPut(json, "method", data.method);
        JsonUtil.jsonPut(json, "device", data.device);
        JsonUtil.jsonPut(json, "serialCode", data.serialCode);
        JsonUtil.jsonPut(json, "builCode", data.builCode);
        JsonUtil.jsonPut(json, "macAddr", data.macAddr);
        JsonUtil.jsonPut(json, "ipAddr", data.ipAddr);
        return json;
    }

    public String toJSONString() {
        return toJSON().toString();
    }
}
