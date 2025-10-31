package com.pluto.hn.home.session;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Random;

public class CallClient implements Parcelable {

    public int id;
    public boolean incoming;
    public String callType;
    public String device;
    public String agent;
    public String ip;
    public String address;
    public String phone;
    public String roomId;
    public int subId; // sub-phone id kind (only for outgoing call) 0 == none

    public CallClient(boolean incoming) {
        this.id = new Random().nextInt(89999999) + 10000000;
        this.incoming = incoming;
        this.callType = "";
        this.device = "";
        this.agent = "";
        this.ip = "";
        this.address = "";
        this.phone = "";
        this.roomId = "";
        this.subId = 0;
    }

    public CallClient(boolean incoming, String callType, String device,
                      String agent, String ip, String address, String phone, int subId) {
        // empty constructor
        this.id = new Random().nextInt(89999999) + 10000000;
        this.incoming = incoming;
        this.callType = callType;
        this.device = device;
        this.agent = agent;
        this.ip = ip;
        this.address = address;
        this.phone = phone;
        this.roomId = "";
        this.subId = subId;
    }

    protected CallClient(Parcel in) {
        this.id = in.readInt();
        this.incoming = in.readInt() > 0;
        this.callType = in.readString();
        this.agent = in.readString();
        this.device = in.readString();
        this.ip = in.readString();
        this.address = in.readString();
        this.phone = in.readString();
        this.roomId = in.readString();
        this.subId = in.readInt();
    }

    public static final Creator<CallClient> CREATOR = new Creator<CallClient>() {
        @Override
        public CallClient createFromParcel(Parcel in) {
            return new CallClient(in);
        }

        @Override
        public CallClient[] newArray(int size) {
            return new CallClient[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeInt(this.id);
        parcel.writeInt(this.incoming ? 1:0);
        parcel.writeString(this.callType);
        parcel.writeString(this.agent);
        parcel.writeString(this.device);
        parcel.writeString(this.ip);
        parcel.writeString(this.address);
        parcel.writeString(this.phone);
        parcel.writeString(this.roomId);
        parcel.writeInt(this.subId);
    }
}
