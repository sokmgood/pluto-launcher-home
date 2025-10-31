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

package com.pluto.hn.home;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.db.Repository;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.IpConfigure;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.service.AudioService;

import com.pluto.hn.home.service.CallStackService;

import com.pluto.hn.home.service.SensorService;

public class BootCompletedReceiver extends BroadcastReceiver {

    private static final String TAG = BootCompletedReceiver.class.getSimpleName();
    public static boolean bootCompleted = false;
    private int assign_cnt;
    private Context context;
    private final Handler networkAssignHandler = new Handler(Looper.myLooper());
    private final Runnable networkAssignRunnable = this::doNetworkAssigning;
    private EthernetHelper ethernetHelper;
    @Override
    public void onReceive(Context context, Intent intent) {
        if(Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            this.context = context;
            bootCompleted = true;
            if(!SystemInfo.isEmulator()) {
                //reset Update flag
                Settings.Global.putInt(context.getContentResolver(), "package_update_created", 0);
            }
            SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
            SettingsHelper.set(SettingsHelper.PHONE__CALL_TOTAL, 0);  // set call count to zero
            Repository.create(context);
            assign_cnt = 0;
            ethernetHelper = EthernetHelper.create(context.getApplicationContext());
            networkAssignHandler.postDelayed(networkAssignRunnable,2000);

            context.startService(new Intent(context, AudioService.class));
            if(!SystemInfo.isEmulator()) {
                context.startService(new Intent(context, SensorService.class));
            }
            context.startService(new Intent(context, CallStackService.class));
        }
    }

    private void doNetworkAssigning() {
        if(LauncherApp.getInstance() != null && ethernetHelper.isConnected()) {
            IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(LauncherApp.getInstance());
            if (ipConfigure.ipAssignment == IpConfigure.IpAssignment.STATIC) {
                Logger.e(TAG, "================== Re-Assign IP Address ==================");
                EthernetHelper.setStaticIpConfiguration(ipConfigure.ipAddress,
                        ipConfigure.netmask, ipConfigure.gateway, SettingsHelper.IP_DNS1, SettingsHelper.IP_DNS2);
            } else if (ipConfigure.ipAssignment == IpConfigure.IpAssignment.UNASSIGNED) {
                Logger.e(TAG, "================== Network NOT Assigned yet "+ assign_cnt + "==================");
                if (assign_cnt > 0) {
                    if ((Boolean) SettingsHelper.get(SettingsHelper.ADMIN__IS_STATIC_ADDRESS, false)) {
                        Logger.e(TAG, "================== Network Assigned(SettingsHelper) ==================");
                        EthernetHelper.setStaticIpConfiguration(
                                (String) SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS, ""),
                                (String) SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_NETMASK, ""),
                                (String) SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_GATEWAY, ""),
                                SettingsHelper.IP_DNS1,
                                SettingsHelper.IP_DNS2
                        );
                    } else {
                        EthernetHelper.setDhcpConfiguration();
                    }
                } else {
                    networkAssignHandler.postDelayed(networkAssignRunnable, 2000);
                }
                assign_cnt++;
            }
            return;
        }
        if(!SystemInfo.isEmulator()) {
            Logger.e("BootCompletedReceiver", "================== Ethernet Service NOT connected ==================");
            networkAssignHandler.postDelayed(networkAssignRunnable, 1000);
        }
    }
}