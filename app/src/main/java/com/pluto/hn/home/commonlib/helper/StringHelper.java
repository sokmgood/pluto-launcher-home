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

import android.net.InetAddresses;
import android.os.Build;
import android.util.Patterns;

import java.util.Locale;

public class StringHelper {
    public static boolean isEmpty(CharSequence text) {
        return (text == null || text.toString().isEmpty());
    }

    public static boolean isAnyEmpty(CharSequence... texts) {
        if (texts == null || texts.length == 0) return true;
        for (CharSequence text : texts) {
            if (text == null || text.toString().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static boolean equals(CharSequence t1, CharSequence...t2) {
        if(t1 == null || t2 == null) return false;
        for (CharSequence charSequence : t2) {
            if(charSequence != null) {
                if (t1.toString().equalsIgnoreCase(charSequence.toString()))
                    return true;
            }
        }
        return false;
    }
    public static boolean equalsIgnoreCase(CharSequence t1, CharSequence t2) {
        if(isEmpty(t1) || isEmpty(t2)) return false;
        return t1.toString().equalsIgnoreCase(t2.toString());
    }

    public static int toInt(CharSequence a, int defValue) {
        if(isEmpty(a)) return defValue;
        try {
            return Integer.parseInt(a.toString());
        }catch (NumberFormatException ignored) {}
        return defValue;
    }
    
    public static String formAddress(String building, String unit) {
        if(isEmpty(building) || isEmpty(unit)) return "";
        try {
            int b = Integer.parseInt(building);
            int u = Integer.parseInt(unit);
            return String.format(Locale.getDefault(), "%04d%04d", b, u);
        }catch (NumberFormatException ignored) {}
        return "";
    }
    
    public static String trimStartZero (String num) {
        return Integer.toString(Integer.parseInt(num));
    }

    public static String toTemperature(String temperature) {
        if(isEmpty(temperature)) return "-.-\u2103";
        try {
            Float temp = Float.parseFloat(temperature);
            return String.format(Locale.getDefault(), "%.1f\u2103", temp);
        }catch(NumberFormatException e) {
            return "-.-\u2103";
        }
    }

    public static String toTemperature2(String temperature) {
        if(isEmpty(temperature)) return "--\u00B0";
        try {
            float temp = Float.parseFloat(temperature);
            return String.format(Locale.getDefault(), "%d\u00B0", (long)temp);
        }catch(NumberFormatException e) {
            return "--\u00B0";
        }
    }

    public static boolean equals(boolean ignoreCase, CharSequence t1, CharSequence...t2) {
        if(isEmpty(t1) || t2 == null || t2.length == 0) return false;
        for (CharSequence charSequence : t2) {
            if(ignoreCase) {
                if(t1.toString().equalsIgnoreCase(charSequence.toString()))
                    return true;
            } else {
                if (t1.equals(charSequence)) return true;
            }
        }
        return false;
    }

    public static String intToIpAddress(int addr) {
        return  ((addr & 0xFF) + "." +
                ((addr >>>= 8) & 0xFF) + "." +
                ((addr >>>= 8) & 0xFF) + "." +
                ((addr >>>= 8) & 0xFF));
    }

    public static boolean validateIpAddress(String address) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return InetAddresses.isNumericAddress(address);
        }
        else {
            return Patterns.IP_ADDRESS.matcher(address).matches();
        }
    }

    public static String nexToString(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid hex string");
        }

        StringBuilder output = new StringBuilder();
        for (int i = 0; i < hex.length(); i += 2) {
            String str = hex.substring(i, i + 2);
            output.append((char) Integer.parseInt(str, 16));
        }
        return output.toString();
    }
    public static String mergeRange(String[] tokens, int start, int end) {
        if(tokens == null || tokens.length == 0 || start < 0 || end >= tokens.length) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        // start부터 end까지 반복하며 문자열 이어 붙이기
        for (int i = start; i <= end; i++) {
            sb.append(tokens[i]);
        }

        return sb.toString();
    }
}
