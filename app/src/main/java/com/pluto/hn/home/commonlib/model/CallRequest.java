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

import android.os.Parcel;
import android.os.Parcelable;

public class CallRequest implements Parcelable {

    private final static String TAG = CallRequest.class.getCanonicalName();

    public static final String ADDRESS_DELIMITER = "_";
    public static final int SIGNAL_PORT = 45060;
    public static final String ACTION_CALL_REQUEST = TAG + ".ACTION_CALL_REQUEST";

    public static final String EXTRA_EMBEDDED = "EXTRA_" + TAG;

    private CallType _callType;
    private LocalDevice _localDevice;
    private RemoteDevice _peerDevice;
    private String _peerName;
    private String _peerNumber;

    public static String makeSipAgent(String building, String unit, String peerIp) {
        return "sip:" + building + CallRequest.ADDRESS_DELIMITER + unit + "@" + peerIp + ":" + CallRequest.SIGNAL_PORT;
    }

    public static final Creator<CallRequest> CREATOR = new Creator<CallRequest>() {
        public CallRequest createFromParcel(Parcel in) {
            return new CallRequest(in);
        }

        public CallRequest[] newArray(int size) {
            return new CallRequest[size];
        }
    };

    public CallRequest(CallType callType, LocalDevice localDevice, RemoteDevice peerDevice, String peerName, String peerNumber) {
        super();
        this._callType = callType;
        this._localDevice = localDevice;
        this._peerDevice = peerDevice;
        this._peerName = peerName;
        this._peerNumber = peerNumber;
    }

    public CallType getCallType() {
        return this._callType;
    }

    public LocalDevice getLocalDevice() {
        return this._localDevice;
    }

    public RemoteDevice getPeerDevice() {
        return this._peerDevice;
    }

    public String getPeerName() {
        return this._peerName;
    }

    public String getPeerNumber() {
        return this._peerNumber;
    }

    protected CallRequest(Parcel in) {
        readFromParcel(in);
    }

    public int describeContents() {
        return 0;
    }

    private void readFromParcel(Parcel in) {
        this._callType = CallType.valueFrom(in.readString());
        this._localDevice = LocalDevice.valueFrom(in.readString());
        this._peerDevice = RemoteDevice.valueFrom(in.readString());
        this._peerName = in.readString();
        this._peerNumber = in.readString();
    }

    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(this._callType.toString());
        dest.writeString(this._localDevice.toString());
        dest.writeString(this._peerDevice.toString());
        dest.writeString(this._peerName);
        dest.writeString(this._peerNumber);
    }
}
