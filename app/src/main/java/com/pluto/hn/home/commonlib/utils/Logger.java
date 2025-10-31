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

import android.util.Log;

public class Logger {
    private static int LogLevel = Log.DEBUG;
    public static void setLogLevel(int level) {
        LogLevel = level;
        Log.d("Logger", "logging level has been set to " + LogLevel);
    }
    public static void v(String tag,  String msg) {
        if(LogLevel <= Log.VERBOSE) {
            if (msg.length() > 4000) {
                int chunkCount = msg.length() / 4000;     // integer division
                for (int i = 0; i <= chunkCount; i++) {
                    int max = 4000 * (i + 1);
                    if (max >= msg.length()) {
                        Log.v(tag, msg.substring(4000 * i));
                    } else {
                        Log.v(tag, msg.substring(4000 * i, max));
                    }
                }
                return;
            }
            Log.v(tag, msg);
        }
    }
    public static void d(String tag, String msg) {
        if(LogLevel <= Log.DEBUG) {
            if (msg.length() > 4000) {
                int chunkCount = msg.length() / 4000;     // integer division
                for (int i = 0; i <= chunkCount; i++) {
                    int max = 4000 * (i + 1);
                    if (max >= msg.length()) {
                        Log.d(tag, msg.substring(4000 * i));
                    } else {
                        Log.d(tag, msg.substring(4000 * i, max));
                    }
                }
                return;
            }
            Log.d(tag, msg);
        }
    }
    public static void i(String tag, String msg) {
        if(LogLevel <= Log.INFO) {
            if (msg.length() > 4000) {
                int chunkCount = msg.length() / 4000;     // integer division
                for (int i = 0; i <= chunkCount; i++) {
                    int max = 4000 * (i + 1);
                    if (max >= msg.length()) {
                        Log.i(tag, msg.substring(4000 * i));
                    } else {
                        Log.i(tag, msg.substring(4000 * i, max));
                    }
                }
                return;
            }
            Log.i(tag, msg);
        }
    }
    public static void w(String tag, String msg) {
        if(LogLevel <= Log.WARN) {
            if (msg.length() > 4000) {
                int chunkCount = msg.length() / 4000;     // integer division
                for (int i = 0; i <= chunkCount; i++) {
                    int max = 4000 * (i + 1);
                    if (max >= msg.length()) {
                        Log.w(tag, msg.substring(4000 * i));
                    } else {
                        Log.w(tag, msg.substring(4000 * i, max));
                    }
                }
                return;
            }
            Log.w(tag, msg);
        }
    }
    public static void e(String tag, String msg) {
        if(LogLevel <= Log.ERROR) {
            if (msg.length() > 4000) {
                int chunkCount = msg.length() / 4000;     // integer division
                for (int i = 0; i <= chunkCount; i++) {
                    int max = 4000 * (i + 1);
                    if (max >= msg.length()) {
                        Log.e(tag, msg.substring(4000 * i));
                    } else {
                        Log.e(tag, msg.substring(4000 * i, max));
                    }
                }
                return;
            }
            Log.e(tag, msg);
        }
    }
    public static void v(String tag, String format, Object... args) {
        if(LogLevel <= Log.VERBOSE) {
            Log.v(tag, String.format(format, args));
        }
    }
    public static void d(String tag, String format, Object... args) {
        if(LogLevel <= Log.DEBUG) {
            Log.d(tag, String.format(format, args));
        }
    }
    public static void i(String tag, String format, Object... args) {
        if(LogLevel <= Log.INFO) {
            Log.i(tag, String.format(format, args));
        }
    }
    public static void w(String tag, String format, Object... args) {
        if(LogLevel <= Log.WARN) {
            Log.w(tag, String.format(format, args));
        }
    }
    public static void e(String tag, String format, Object... args) {
        if(LogLevel <= Log.ERROR) {
            Log.e(tag, String.format(format, args));
        }
    }

}
