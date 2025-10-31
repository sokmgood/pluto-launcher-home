package com.pluto.hn.home.signal;

import android.os.Parcel;
import android.os.Parcelable;

public class RemoteClientInfo implements Parcelable {

    public String agent;
    public String device;
    public String ip;
    public String number;

    public RemoteClientInfo() {
        // empty constructor
        this.agent = "";
        this.device = "";
        this.ip = "";
        this.number = "";
    }

    public RemoteClientInfo(String agent, String device, String ip, String number) {
        this.agent = agent;
        this.device = device;
        this.ip = ip;
        this.number = number;
    }

    protected RemoteClientInfo(Parcel in) {
        this.agent = in.readString();
        this.device = in.readString();
        this.ip = in.readString();
        this.number = in.readString();
    }

    public static final Creator<RemoteClientInfo> CREATOR = new Creator<RemoteClientInfo>() {
        @Override
        public RemoteClientInfo createFromParcel(Parcel in) {
            return new RemoteClientInfo(in);
        }

        @Override
        public RemoteClientInfo[] newArray(int size) {
            return new RemoteClientInfo[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeString(this.agent);
        parcel.writeString(this.device);
        parcel.writeString(this.ip);
        parcel.writeString(this.number);
    }
}
