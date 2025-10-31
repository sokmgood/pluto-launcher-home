package com.pluto.h323.stack.event;

import android.os.Parcel;
import android.os.Parcelable;

public class InviteEventArgs extends EventArgs {

    private final static String TAG = InviteEventArgs.class.getCanonicalName();

    private String token;
    private InviteEventTypes type;
    private int reasonToTerminate;

    public InviteEventArgs(Parcel in) {
        super(in);
    }

    public InviteEventArgs(String token,
                           InviteEventTypes type,
                           int reasonToTerminate) {
        super();
        this.token = token;
        this.type = type;
        this.reasonToTerminate = reasonToTerminate;
    }

    public static final Parcelable.Creator<InviteEventArgs> CREATOR = new Parcelable.Creator<InviteEventArgs>() {
        public InviteEventArgs createFromParcel(Parcel in) {
            return new InviteEventArgs(in);
        }

        public InviteEventArgs[] newArray(int size) {
            return new InviteEventArgs[size];
        }
    };

    public String getToken() {
        return token;
    }

    public InviteEventTypes getType() {
        return type;
    }

    public int getReasonToTerminate() {
        return reasonToTerminate;
    }

    @Override
    protected void readFromParcel(Parcel in) {
        token = in.readString();
        type = InviteEventTypes.values()[in.readInt()];
        reasonToTerminate = in.readInt();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(token);
        dest.writeInt(type.getValue());
        dest.writeInt(reasonToTerminate);
    }
}
