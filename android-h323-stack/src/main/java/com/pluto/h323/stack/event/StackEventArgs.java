package com.pluto.h323.stack.event;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

public class StackEventArgs extends EventArgs {
    private final static String TAG = StackEventArgs.class.getCanonicalName();

    private StackEventTypes type;
    private String reason;

    public StackEventArgs(Parcel in) {
        super(in);
    }

    public StackEventArgs(StackEventTypes type, String reason) {
        super();
        this.type = type;
        this.reason = reason;
    }

    public StackEventTypes getType() {
        return type;
    }

    public String getReason() {
        return reason;
    }

    public static final Parcelable.Creator<StackEventArgs> CREATOR = new Parcelable.Creator<StackEventArgs>() {
        public StackEventArgs createFromParcel(Parcel in) {
            return new StackEventArgs(in);
        }

        public StackEventArgs[] newArray(int size) {
            return new StackEventArgs[size];
        }
    };

    @Override
    protected void readFromParcel(Parcel in) {
        type = StackEventTypes.values()[in.readInt()];
        reason = in.readString();
    }

    @Override
    public void writeToParcel(@NonNull Parcel out, int flags) {
        out.writeInt(type.getValue());
        out.writeString(reason);
    }
}
