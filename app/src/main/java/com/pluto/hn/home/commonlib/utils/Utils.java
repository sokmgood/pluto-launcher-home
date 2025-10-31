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

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.pluto.hn.home.commonlib.helper.SettingsHelper;

import java.util.Calendar;
import java.util.Random;

public class Utils {

    public static String getKeyString(int keyCode) {
        switch(keyCode) {
            case KeyEvent.KEYCODE_1: return "1";
            case KeyEvent.KEYCODE_2: return "2";
            case KeyEvent.KEYCODE_3: return "3";
            case KeyEvent.KEYCODE_4: return "4";
            case KeyEvent.KEYCODE_5: return "5";
            case KeyEvent.KEYCODE_6: return "6";
            case KeyEvent.KEYCODE_7: return "7";
            case KeyEvent.KEYCODE_8: return "8";
            case KeyEvent.KEYCODE_9: return "9";
            case KeyEvent.KEYCODE_0: return "0";
        }

        return "";
    }

    public static String generateRandom(int length) {
        StringBuilder randomNumber = new StringBuilder();
        for(int i=0; i<length; i++) {
            randomNumber.append(new Random().nextInt(9));
        }
        return randomNumber.toString();
    }

    private static Toast globalToast;
    public static void showToast(Context context, String content, int duration) {
        Handler mHandler = new Handler(Looper.getMainLooper());
        mHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if(globalToast != null)
                    globalToast.cancel();
                // 사용하고자 하는 코드
                globalToast = Toast.makeText(context, content, duration);
                ViewGroup group = (ViewGroup) globalToast.getView();
                TextView messageTextView = (TextView) group.getChildAt(0);
                messageTextView.setTextColor(Color.BLACK);
                messageTextView.setTextSize(24);
                globalToast.show();
            }
        }, 0);
    }

    public static void showToast(Context context, int resId, int duration) {
        showToast(context, context.getResources().getString(resId), duration);
    }

    public static String getBuildingFromAddress(Context context, String address) {
        String temp = address;
        String building = "동";
        String unit = "호";
        if(temp.endsWith(building)) {
            temp.replace(building, "");
        }
        else if(temp.contains(building)) {
            int index = temp.indexOf(building);
            temp = temp.substring(0, index);
        }
        else if(temp.endsWith(unit)){
            temp = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, "");
        }
        return temp;
    }


    public static String getUnitFromAddress(Context context, String address) {
        String temp = address;
        String building = "동";
        String unit = "호";
        if(temp.endsWith(building)) {
            temp = "";
        }
        else if(temp.contains(building)) {
            int index = temp.indexOf(building);
            temp = temp.substring(index+1);
            if(temp.endsWith(unit))
                temp = temp.replace(unit, "");
        }
        else if(temp.endsWith(unit)) {
            temp = temp.replace(unit, "");
        }
        return temp;
    }
    
    public static String getFileExtension(String fileName) {
        if(!TextUtils.isEmpty(fileName)) {
            int pos = fileName.lastIndexOf(".");
            return fileName.substring(pos + 1);
        }
        return "";
    }
    
    public static int parseInt(String text, int defValue) {
        if(!TextUtils.isEmpty(text)) {
            try {
                return Integer.parseInt(text);
            }
            catch(NumberFormatException ignored) {}
        }
        return defValue;
    }

    public static int getRandomNumber(int min, int max) {
        long seed = System.currentTimeMillis();
        Random rand = new Random(seed);
        return rand.nextInt(max) + min;
    }

    public static boolean strcmp(String a, String b) {
        if(TextUtils.isEmpty(a))
            return false;
        if(TextUtils.isEmpty(b))
            return false;
        return a.equals(b);
    }

    @NonNull
    public static String getDayOfWeekString(int dayOfWeek) {
        String [] days = {
                "일", "월", "화", "수", "목", "금", "토"
        };
        if(dayOfWeek >= Calendar.SUNDAY && dayOfWeek <= Calendar.SATURDAY)
            return days[dayOfWeek - 1];
        return "";
    }

    /**
     * 단지서버가 8 자만을 저장하고 비교하므로
     * 단지서버와 동일하게 여기에서도 8 자리만 저장/비교 한다.
     */
    public static final int MAX_CARD_NUM = 8;
    public static String trimCardNumber(String cardNumber) {
        return cardNumber.substring(0, Math.min(cardNumber.length(), MAX_CARD_NUM));
    }

    public static String intToHex(int value) {
        return String.format("0x%04x", value);
    }
}
