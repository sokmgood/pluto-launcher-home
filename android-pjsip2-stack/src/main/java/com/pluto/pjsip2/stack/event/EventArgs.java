package com.pluto.pjsip2.stack.event;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

public abstract class EventArgs implements Parcelable {
    public static final String EXTRA_EMBEDDED = "EXTRA_" + EventArgs.class.getCanonicalName();
    public EventArgs(){
        super();
    }
    protected EventArgs(Parcel in) {
        readFromParcel(in);
    }
    abstract protected void readFromParcel(Parcel in);
    public int describeContents() {
        return 0;
    }
    abstract public void writeToParcel(@NonNull Parcel out, int flags);
}
