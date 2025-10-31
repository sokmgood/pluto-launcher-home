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


package com.pluto.hn.home.session;

import android.os.Parcel;
import android.os.Parcelable;

import com.pluto.hn.home.commonlib.model.CallRequest;
import com.pluto.hn.home.commonlib.model.CallType;
import com.pluto.hn.home.commonlib.model.RemoteDevice;


public class CallViewRequest implements Parcelable {

    public boolean incoming;
    public int callType;
    public int remoteDevice; // it is valid only incoming == false
    public int doorIndex; // for doorphone only
    public String pstnNumber; // for pstn only
    public long voipSessionId; // for voip only
    public String voipRemoteInfo; // for voipOnly
    public String peerName; // more information
    public int subphoneId; // for outgoing call only
    
    public static CallViewRequest fromCallRequest(CallRequest request) {
        CallType type = CallType.valueFrom(request.getCallType().toString());
        RemoteDevice peer = RemoteDevice.valueFrom(request.getPeerDevice().toString());
        String name = request.getPeerName();
        String number = request.getPeerNumber();
        CallViewRequest callViewRequest = new CallViewRequest(false, type.getValue());
        if(type == CallType.VOIP) callViewRequest.voipRemoteInfo = number;
        else if(type == CallType.PSTN) callViewRequest.pstnNumber = number;
        callViewRequest.remoteDevice = peer.getValue();
        callViewRequest.peerName = name;
        return callViewRequest;
    }

    public CallViewRequest(boolean incoming, int callType) {
        this.incoming = incoming;
        this.callType = callType;
        this.subphoneId = 0;
    }

    protected CallViewRequest(Parcel in) {
        incoming = in.readInt() != 0;
        callType = in.readInt();
        remoteDevice = in.readInt();
        doorIndex = in.readInt();
        pstnNumber = in.readString();
        voipSessionId = in.readLong();
        voipRemoteInfo = in.readString();
        peerName = in.readString();
        subphoneId = in.readInt();
    }

    public static final Creator<CallViewRequest> CREATOR = new Creator<CallViewRequest>() {
        @Override
        public CallViewRequest createFromParcel(Parcel in) {
            return new CallViewRequest(in);
        }

        @Override
        public CallViewRequest[] newArray(int size) {
            return new CallViewRequest[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt((incoming ? 1 : 0));
        parcel.writeInt(callType);
        parcel.writeInt(remoteDevice);
        parcel.writeInt(doorIndex);
        parcel.writeString(pstnNumber);
        parcel.writeLong(voipSessionId);
        parcel.writeString(voipRemoteInfo);
        parcel.writeString(peerName);
        parcel.writeInt(subphoneId);
    }
}
