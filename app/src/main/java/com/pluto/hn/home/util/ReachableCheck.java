/*
 * Copyright (c) 2023-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */


package com.pluto.hn.home.util;

import com.pluto.hn.home.commonlib.utils.Logger;

import java.io.IOException;
import java.net.InetAddress;

public class ReachableCheck {
    private static final String TAG = ReachableCheck.class.getSimpleName();
    public interface OnResultListener {
        void isReachable(boolean result);
    }

    private final String hostname;
    private OnResultListener listener;
    private void setOnResultListener(OnResultListener listener) {
        this.listener = listener;
    }

    private ReachableCheck(String hostname) {
        this.hostname = hostname;
    }
    private void start() {
        // isReachable method should be called in OTHER THREAD
        new Thread(() -> {
            boolean result = true;
            /*
            try {
                if(!InetAddress.getByName(hostname).isReachable(1000)) {
                    Logger.e(TAG, "server is not reachable1-" + hostname);
                } else {
                    result = true;
                }
            } catch (IOException e) {
                Logger.e(TAG, "server is not reachable2-"  + hostname);
            }

             */
            if(listener != null) {
                listener.isReachable(result);
            }
        }).start();
    }

    public static void start(String hostname, OnResultListener listener) {
        ReachableCheck reachableCheck = new ReachableCheck(hostname);
        reachableCheck.setOnResultListener(listener);
        reachableCheck.start();
    }

}
