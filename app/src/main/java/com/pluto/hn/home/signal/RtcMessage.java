/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 *
 */

package com.pluto.hn.home.signal;

import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Logger;

import org.json.JSONObject;

public class RtcMessage {

    public final String method; // "invite", "invite-ack", "offer", "answer", "candidate", "remove-candidates", "bye", "error"
    public final String sender; // "source URI"
    public final String receiver; // targte URI
    public final String code; // target URI
    public final String device; // "interphone", "lobbyphone", "guardphone", ....
    public final String roomId;
    public final String clientId;
    private final String remoteDevice;
    private  String guardSerialCode = "00000000";
    private  String officeSerialCode = "11111111";


    public RtcMessage(String method, String sender, String receiver, String code,
                      String device, String remoteDevice, String roomId, String clientId,
                      String guardSerialCode, String officeSerialCode) {
        this.method = method;
        this.sender = sender;
        this.receiver = receiver;
        this.code = code;
        this.device = device;
        this.remoteDevice = remoteDevice;
        this.roomId = roomId;
        this.clientId = clientId;
        this.guardSerialCode = guardSerialCode;
        this.officeSerialCode = officeSerialCode;
    }

    public RtcMessage(String method, String sender, String receiver, String code,
                      String device, String remoteDevice, String roomId, String clientId) {
        this.method = method;
        this.sender = sender;
        this.receiver = receiver;
        this.code = code;
        this.device = device;
        this.remoteDevice = remoteDevice;
        this.roomId = roomId;
        this.clientId = clientId;
    }
    /* for server */
    public RtcMessage(String method, String sender, String receiver, String code,
                      String device, String roomId, String clientId) {
        this.method = method;
        this.sender = sender;
        this.receiver = receiver;
        this.code = code;
        this.device = device;
        this.roomId = roomId;
        this.clientId = clientId;
        this.remoteDevice = "";
    }

    public JSONObject toJsonObject() {
        JSONObject json = new JSONObject();
        JsonUtil.jsonPut(json, "method", this.method);
        JsonUtil.jsonPut(json, "sender", this.sender);
        JsonUtil.jsonPut(json, "SerialCode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
        JsonUtil.jsonPut(json, "BuilCode", SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
        //JsonUtil.jsonPut(json, "lobbyPhoneName", SettingsHelper.get(SettingsHelper.ADMIN__DEVICE_NAME,""));
        //JsonUtil.jsonPut(json, "line", SettingsHelper.get(SettingsHelper.ADMIN__LINE_NUMBER,"1"));
        JsonUtil.jsonPut(json, "receiver", this.receiver);
        JsonUtil.jsonPut(json, "code", String.valueOf(this.code));
        JsonUtil.jsonPut(json, "device", this.device);
        JsonUtil.jsonPut(json, "roomid", this.roomId);
        JsonUtil.jsonPut(json, "clientid", this.clientId);
        String[] addr = parseRTCAddress(this.receiver);
        JsonUtil.jsonPut(json, "builDong", addr[0]);
        JsonUtil.jsonPut(json, "builHo", addr[1]);

        if( this.remoteDevice.equals("guardphone")) {
            JsonUtil.jsonPut(json, "callDevice","guard");
            JsonUtil.jsonPut(json, "guardSerialCode", this.guardSerialCode);
        } else if( this.remoteDevice.equals("officephone")){
            JsonUtil.jsonPut(json, "callDevice","office");
            JsonUtil.jsonPut(json, "officeSerialCode", this.officeSerialCode);
        } else {
            JsonUtil.jsonPut(json, "callDevice","interphone");
        }


        return json;
    }
    public JSONObject toAcceptAck() {
        JSONObject json = new JSONObject();
        JsonUtil.jsonPut(json, "method", this.method);
        JsonUtil.jsonPut(json, "code", String.valueOf(this.code));
        JsonUtil.jsonPut(json, "device", this.device);
        return json;
    }

    private String[] parseRTCAddress(String address) {
        String[] res = {"100","100"};
        try {
            // "rtc:" 이후부터 "@" 이전까지의 문자열 추출
            int startIndex = address.indexOf("rtc:") + 4;
            int endIndex = address.indexOf("@");
            if (endIndex == -1) {
                throw new IllegalArgumentException("Invalid RTC address format");
            }

            String idPart = address.substring(startIndex, endIndex);

            // "B" 문자를 기준으로 분리
            String[] ids = idPart.split("B");
            if (ids.length != 2) {
                //throw new IllegalArgumentException("Cannot parse IDs from address");
            } {
                res[0] = ids[0];  // 첫 번째 ID (B 이전)
                res[1] = ids[1].split("U")[0];  // 두 번째 ID (B 이후, U 이전)

                int colonIndex = res[1].indexOf(":");
                if (colonIndex != -1) {
                    res[1] =  res[1].substring(0, colonIndex);
                }
            }
            return res;
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse RTC address: " + e.getMessage());
        }
    }
}
