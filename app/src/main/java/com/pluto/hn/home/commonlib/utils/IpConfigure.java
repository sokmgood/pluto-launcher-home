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
package com.pluto.hn.home.commonlib.utils;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

/**
 * A class representing a configured network.
 * this class was copied from android framework
 */
public class IpConfigure implements Parcelable {
    private static final String TAG = "IpConfigure";

    public enum IpAssignment {
        /* Use statically configured IP settings. Configuration can be accessed
         * with staticIpConfiguration */
        STATIC,
        /* Use dynamically configured IP settings */
        DHCP,
        /* Use for pppoe */
        PPPOE,
        /* no IP details are assigned, this is used to indicate
         * that any existing IP settings should be retained */
        UNASSIGNED
    }

    public IpAssignment ipAssignment;
    public String ipAddress;
    public String netmask;
    public String gateway;

    public IpConfigure() {
        this.ipAssignment = IpAssignment.UNASSIGNED;
        this.ipAddress = "";
        this.netmask = "";
        this.gateway = "";
    }

    public IpConfigure(IpAssignment ipAssignment,
                       String ipAddress, String netmask, String gateway) {
        this.ipAssignment = ipAssignment;
        this.ipAddress = ipAddress;
        this.netmask = netmask;
        this.gateway = gateway;
    }

    public IpAssignment getIpAssignment() {
        return ipAssignment;
    }

    public void setIpAssignment(IpAssignment ipAssignment) {
        this.ipAssignment = ipAssignment;
    }


    @Override
    public String toString() {
        StringBuilder sbuf = new StringBuilder();
        //sbuf.append("IP assignment: " + ipAssignment.toString());
        sbuf.append("\n");
        if (ipAddress != null) {
            //sbuf.append("IP Address: " + ipAddress );
            sbuf.append("\n");
        }
        if (netmask != null) {
            //sbuf.append("Netmask Address: " + netmask );
            sbuf.append("\n");
        }
        if (gateway != null) {
            //sbuf.append("Gateway Address: " + gateway );
            sbuf.append("\n");
        }
        return sbuf.toString();
    }

    /** Implement the Parcelable interface */
    public int describeContents() {
        return 0;
    }


    protected IpConfigure(Parcel in) {
        String ipAssignment = in.readString();

        if(ipAssignment.equals("STATIC"))
            this.ipAssignment = IpAssignment.STATIC;
        else if(ipAssignment.equals("DHCP"))
            this.ipAssignment = IpAssignment.DHCP;
        else if(ipAssignment.equals("PPPOE"))
            this.ipAssignment = IpAssignment.PPPOE;
        else
            this.ipAssignment = IpAssignment.UNASSIGNED;
        this.ipAddress = in.readString();
        this.netmask = in.readString();
        this.gateway = in.readString();
    }

    /** Implement the Parcelable interface  */
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(ipAssignment.name());
        dest.writeString(ipAddress);
        dest.writeString(netmask);
        dest.writeString(gateway);
    }

    /** Implement the Parcelable interface */
    public static final @NonNull Creator<IpConfigure> CREATOR =
            new Creator<IpConfigure>() {
                public IpConfigure createFromParcel(Parcel in) {
                    return new IpConfigure(in);
                }

                public IpConfigure[] newArray(int size) {
                    return new IpConfigure[size];
                }
            };
}
