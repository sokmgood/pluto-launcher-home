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


package com.pluto.hn.home.commonlib.helper;


import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.os.IBinder;
import android.os.RemoteException;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.commonlib.utils.IpConfigure;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.europa.net.IEthernetService;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

public class EthernetHelper extends ServiceClient {

    private static final String TAG = "EthernetService";

    public static final String ETHERNET_SERVICE_NAME = IEthernetService.class.getName();
    public static final String SERVICE_CLASS_NAME = "com.europa.net.EthernetService";
    public static final String ETHERNET_INTERFACE = SystemInfo.isEmulator() ? "wlan0" : "eth0";

    private static WeakReference<EthernetHelper> sInstance = null;
    private IEthernetService mEthernetService = null;

    private final ServiceConnection mEthernetServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            mEthernetService = IEthernetService.Stub.asInterface(service);
            Logger.d(TAG, "--------------- EthernetService connected ---------------");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            mEthernetService = null;
        }
    };


    /**
     * Please use getInstance(Context context) instead..
     * @return Instance of Preference
     */
    @Nullable
    public static EthernetHelper getInstance() {
        if(sInstance == null) return null;
        return sInstance.get();
    }


    @NonNull
    public static EthernetHelper getInstance(Context context) {
        if(sInstance == null) {
            return create(context);
        }
        return sInstance.get();
    }

    public static EthernetHelper create(Context context) {
        if(sInstance == null) {
            Logger.d(TAG, "create EthernetHelper ");
            EthernetHelper instance = new EthernetHelper(context);
            sInstance = new WeakReference<>(instance);
            Logger.d(TAG, sInstance.toString());
        }
        return sInstance.get();
    }

    private EthernetHelper(Context context) {
        super(context, SERVICE_CLASS_NAME);
        if(!SystemInfo.isEmulator()) {
            connectionHandler.post(connectServiceTask);
        }
    }


    @Override
    public boolean isConnected() {
        return mEthernetService != null;
    }

    @Override
    public void connectService() {
        if(!SystemInfo.isEmulator()) {
            Intent intent = new Intent();
            intent.setClassName("com.europa.net", SERVICE_CLASS_NAME);
            intent.setAction(IEthernetService.class.getCanonicalName());
            context.bindService(intent, mEthernetServiceConnection, Context.BIND_AUTO_CREATE);
        }
    }

    @Override
    public void disconnectService() {
        if(!SystemInfo.isEmulator()) {
            connectionHandler.removeCallbacksAndMessages(null);
            try {
                if (isConnected()) {
                    // Service not registered error can occur
                    context.unbindService(mEthernetServiceConnection);
                }
            } catch (IllegalArgumentException e) {
                e.printStackTrace();
            }
        }
    }

    public IEthernetService getService() {
        return mEthernetService;
    }

    public static void setStaticIpConfiguration(String ipAddress,
                             String netmask,
                             String gateway,
                             String dns1,
                             String dns2) {
        if(!SystemInfo.isEmulator()) {
            if (sInstance.get() == null) return;
            EthernetHelper helper = sInstance.get();
            if (helper.mEthernetService == null) return;
            try {
                helper.mEthernetService.setStaticConfiguration(ETHERNET_INTERFACE,
                        ipAddress, netmask, gateway, dns1, dns2);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }

    public static void setDhcpConfiguration() {
        if(!SystemInfo.isEmulator()) {
            if (sInstance.get() == null) return;
            EthernetHelper helper = sInstance.get();
            if (helper.mEthernetService == null) return;
            try {
                helper.mEthernetService.setDhcpConfiguration(ETHERNET_INTERFACE);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
    }

    public static @NonNull
    IpConfigure getIpConfiguration(Context context) {

        IpConfigure ipConfigure = new IpConfigure();

        Logger.d(TAG, ipConfigure.toString());
        if(!SystemInfo.isEmulator()) {
            if(sInstance.get() == null) return ipConfigure;
        }

        try {
            ConnectivityManager connMgr = (ConnectivityManager)context
                    .getSystemService(Context.CONNECTIVITY_SERVICE);
            if (connMgr == null) {
                Logger.e(TAG, "connectivity manager not exists");
                return ipConfigure;
            }

            Network activeNetwork = connMgr.getActiveNetwork();
            if (activeNetwork == null) {
                Logger.e(TAG, "no active network found");
                return ipConfigure;
            }

            NetworkCapabilities capabilities = connMgr.getNetworkCapabilities(activeNetwork);
            if (capabilities == null) {
                Logger.e(TAG, "no active network capability");
                return ipConfigure;
            }

            if(!SystemInfo.isEmulator()) {
                EthernetHelper helper = sInstance.get();
                if(helper.mEthernetService == null) return ipConfigure;
                String assignment = helper.mEthernetService.getIpAssignment(ETHERNET_INTERFACE);
                if (assignment.equals("DHCP")) {
                    ipConfigure.ipAssignment = IpConfigure.IpAssignment.DHCP;
                } else if (assignment.equals("STATIC")) {
                    ipConfigure.ipAssignment = IpConfigure.IpAssignment.STATIC;
                } else if (assignment.equals("PPPOE")) {
                    ipConfigure.ipAssignment = IpConfigure.IpAssignment.PPPOE;
                } else {
                    ipConfigure.ipAssignment = IpConfigure.IpAssignment.UNASSIGNED;
                }
                ipConfigure.ipAddress = helper.mEthernetService.getIpAddress(ETHERNET_INTERFACE);
                ipConfigure.netmask = helper.mEthernetService.getNetmask(ETHERNET_INTERFACE);
                ipConfigure.gateway = helper.mEthernetService.getGateway(ETHERNET_INTERFACE);
            }
            else {
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                        || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    LinkProperties linkProperties = connMgr.getLinkProperties(activeNetwork);
                    if (linkProperties == null) {
                        Logger.e(TAG, "no ethernet link found");
                        return ipConfigure;
                    }
                    List<LinkAddress> linkAddresses = linkProperties.getLinkAddresses();

                    for (int i = 0; i < linkAddresses.size(); ++i) {
                        LinkAddress linkAddress = linkAddresses.get(i);
                        if (linkAddress.getAddress() instanceof Inet4Address) {
                            if (!linkAddress.getAddress().isAnyLocalAddress()) {
                                ipConfigure.ipAddress = linkAddress.getAddress().getHostAddress();

                                try {
                                    NetworkInterface networkInterface =
                                            NetworkInterface.getByInetAddress(linkAddress.getAddress());
                                    for (InterfaceAddress address : networkInterface.getInterfaceAddresses()) {
                                        if (address.getAddress() instanceof Inet4Address) {
                                            short netPrefix = address.getNetworkPrefixLength();
                                            int shft = 0xffffffff << (32 - netPrefix);
                                            int oct1 = ((byte) ((shft & 0xff000000) >> 24)) & 0xff;
                                            int oct2 = ((byte) ((shft & 0x00ff0000) >> 16)) & 0xff;
                                            int oct3 = ((byte) ((shft & 0x0000ff00) >> 8)) & 0xff;
                                            int oct4 = ((byte) (shft & 0x000000ff)) & 0xff;
                                            String submask = oct1 + "." + oct2 + "." + oct3 + "." + oct4;
                                            ipConfigure.netmask = submask;
                                            break;
                                        }
                                    }
                                } catch (IOException e) {
                                    Logger.e(TAG, e.getMessage());
                                    ipConfigure.netmask = "0.0.0.0";
                                }
                                break;
                            }
                            ;
                        }
                    }

                    List<RouteInfo> routeInfos = linkProperties.getRoutes();
                    for (RouteInfo route : routeInfos) {
                        if (route.getGateway() instanceof Inet4Address) {
                            if (!route.getGateway().isAnyLocalAddress()) {
                                ipConfigure.gateway = route.getGateway().getHostAddress();
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Exception var8) {
            Logger.e(TAG, "active network is not present");
        }

        return ipConfigure;
    }


    public static int convertNetmaskToPfxLength(String subnetMask) throws UnknownHostException {
        InetAddress netmask = InetAddress.getByName(subnetMask);
        byte[] netmaskBytes = netmask.getAddress();
        int pfxLength = 0;
        boolean zero = false;
        for (byte b : netmaskBytes) {
            int mask = 0x80;
            for (int i = 0; i < 8; i++) {
                int result = b & mask;
                if (result == 0) {
                    zero = true;
                } else if (zero) {
                    return -1;
                } else {
                    pfxLength++;
                }
                mask >>>= 1;
            }
        }
        return pfxLength;
    }

    private static boolean isIPv6ULA(InetAddress address) {
        if (address instanceof Inet6Address) {
            byte[] bytes = address.getAddress();
            return ((bytes[0] & (byte)0xfe) == (byte)0xfc);
        }
        return false;
    }
    public static boolean isGlobalPreferred(LinkAddress linkAddress) {
        /*
         * Note that addresses flagged as IFA_F_OPTIMISTIC are
         * simultaneously flagged as IFA_F_TENTATIVE (when the tentative
         * state has cleared either DAD has succeeded or failed, and both
         * flags are cleared regardless).
         */
        int scope = linkAddress.getScope();
        int flags = linkAddress.getFlags();
        return (scope == android.system.OsConstants.RT_SCOPE_UNIVERSE &&
                !isIPv6ULA(linkAddress.getAddress()) &&
                (flags & (android.system.OsConstants.IFA_F_DADFAILED | android.system.OsConstants.IFA_F_DEPRECATED)) == 0L &&
                ((flags & android.system.OsConstants.IFA_F_TENTATIVE) == 0L || (flags & android.system.OsConstants.IFA_F_OPTIMISTIC) != 0L));
    }

    public static boolean isNetworkAvailable(Context context) {
        if(context != null) {
            ConnectivityManager connMgr = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if(connMgr == null) return false;
            Network activeNetwork = connMgr.getActiveNetwork();
            if (activeNetwork == null) return false;
            NetworkCapabilities capabilities = connMgr.getNetworkCapabilities(activeNetwork);
            if(capabilities == null) return false;
            return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                    || (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        }
        return false;
    }
    public static String getIpAddress(Context context) {
        try {
            ConnectivityManager connMgr = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (connMgr == null) return "";
            Network activeNetwork = connMgr.getActiveNetwork();
            if (activeNetwork == null) return "";
            NetworkCapabilities capabilities = connMgr.getNetworkCapabilities(activeNetwork);
            if (capabilities == null) return "";
            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                LinkProperties linkProperties = connMgr.getLinkProperties(activeNetwork);
                if (linkProperties == null) return "";
                List<LinkAddress> linkAddresses = linkProperties.getLinkAddresses();
                for (int i = 0; i < linkAddresses.size(); i++) {
                    LinkAddress linkAddress = linkAddresses.get(i);
                    if (isGlobalPreferred(linkAddress)) {
                        return linkAddress.getAddress().getHostAddress();
                    }
                }
            }
        }
        catch(NullPointerException ignored) {
            Logger.e("Network", "active network is not present");
        }
        return "";
    }

    public static String getHardwareAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if( interfaces != null) {
                List<NetworkInterface> all = Collections.list(NetworkInterface.getNetworkInterfaces());
                for (NetworkInterface nif : all) {
                    //Logger.d(TAG, "network interface name = " + nif.getName());
                    if (!nif.getName().equalsIgnoreCase("eth0")) continue;
                    byte[] macBytes = nif.getHardwareAddress();
                    if (macBytes == null) return "00:00:00:00:00:00";
                    StringBuilder res1 = new StringBuilder();
                    for (byte data : macBytes) {
                        res1.append(String.format("%02X:", data));
                    }
                    //Logger.d(TAG, "mac address = " + res1);
                    if (res1.length() > 0) {
                        res1.deleteCharAt(res1.length() - 1); // Trim
                    }
                    return res1.toString();
                }
            }
        } catch (SocketException e) {
            e.printStackTrace();
        }
        return "00:00:00:00:00:00";
    }
}
