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

import static android.content.Context.ALARM_SERVICE;

import android.app.AlarmManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.LinkAddress;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

import com.pluto.hn.home.commonlib.helper.EthernetHelper;

import java.util.Calendar;

public class SystemInfo {

    public static final String SERVICE_PACKAGE_NAME = "com.pluto.hn.home";
    public static final String DATABASE_AUTHORITY = "com.pluto.hn.common.provider";

    public static final int SEC_MODE_IN_HOUSE = 0;
    public static final int SEC_MODE_OUTING = 1;
    public static final int SEC_MODE_SLEEPING = 2;

    public static boolean checkIfRebooted(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(context.getPackageName(), Context.MODE_PRIVATE);

        long savedUptime = prefs.getLong("timestamp", 0);
        long currentUptime = System.currentTimeMillis() - SystemClock.elapsedRealtime();
        // Giving it a threshold of 10ms since the calculation may be off by one sometimes.
        if (Math.abs(currentUptime - savedUptime) < 10) // millis
            return false;

        prefs.edit().putLong("timestamp", currentUptime).apply();
        return true;
    }

    // this is crucial if the time is updated
    public static void updateTimeStamp(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(context.getPackageName(), Context.MODE_PRIVATE);
        long currentUptime = System.currentTimeMillis() - SystemClock.elapsedRealtime();
        prefs.edit().putLong("timestamp", currentUptime).apply();
    }

    private static int emulatorCheck = -1;
    public static boolean isEmulator() {
        if(emulatorCheck < 0) {
            Log.d("isEmulator", Build.FINGERPRINT);
            Log.d("isEmulator", Build.MODEL);
            Log.d("isEmulator", Build.MANUFACTURER);
            boolean isEmulator = Build.FINGERPRINT.contains("generic_x86_64")
                    || Build.FINGERPRINT.contains("sdk_phone_x86_64")
                    || Build.FINGERPRINT.contains("sdk_phone64_x86_64")
                    || Build.FINGERPRINT.contains("generic_x86")
                    || Build.FINGERPRINT.contains("sdk_phone_x86")
                    || Build.FINGERPRINT.contains("emulator_arm64")
                    || Build.FINGERPRINT.contains("sdk_phone64_arm64")
                    || Build.FINGERPRINT.contains("emulator64_arm64")
                    || Build.FINGERPRINT.contains("emulator64_x86_64")
                    || Build.FINGERPRINT.startsWith("unknown")
                    || Build.MODEL.contains("google_sdk")
                    || Build.MODEL.contains("Emulator")
                    || Build.MODEL.contains("Android SDK built for x64")
                    || Build.MODEL.contains("Android SDK built for arm64")
                    || Build.MANUFACTURER.contains("Genymotion")
                    || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                    || "google_sdk".equals(Build.PRODUCT);
            emulatorCheck = isEmulator ? 1:0;
            Log.d("isEmulator", "isEmulator="+emulatorCheck);
        }
        return emulatorCheck==1;

    }

    public static void setSystemTime(Context context, int year, int month, int day, int hour, int minute) {
        final Calendar c = Calendar.getInstance();

        c.set(year, month-1, day, hour, minute, 0);

        if(!isEmulator()) {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(ALARM_SERVICE);
            alarmManager.setTime(c.getTimeInMillis());
            updateTimeStamp(context);
        }
    }

    public static void setSystemTime(Context context, long timeInMillis) {
        final Calendar c = Calendar.getInstance();

        if(!isEmulator()) {
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(ALARM_SERVICE);
            alarmManager.setTime(timeInMillis);
            updateTimeStamp(context);
        }
    }

    public static boolean isGlobalPreferred(LinkAddress linkAddress) {
        return EthernetHelper.isGlobalPreferred(linkAddress);
    }

    public static boolean isNetworkAvailable(Context context) {
        return EthernetHelper.isNetworkAvailable(context);
    }

    public static String getLocalWiredNetworkAddress(Context context) {
        return EthernetHelper.getIpAddress(context);
    }


}
