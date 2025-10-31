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


package com.pluto.hn.home.commonlib.gui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.utils.Logger;

/**
 * 현재 프로젝트의 모든 Activity 의 Parent Activity.
 */
public abstract class BaseFragment extends Fragment {

    public static final int SCREEN_TIME_OUT = 30000;
    public static int createFragmentCount = 0;
    public final static String BUNDLE_ID_CLIENT = "call-client";
    protected Handler handler = new Handler(Looper.getMainLooper());
    //protected Runnable back2MainRunnable = this::back2Main;
    private final int fragmentIndex;
    public BaseFragment(int index) {
        super();
        fragmentIndex = index;
    }

    public int getFragmentIndex() {
        return fragmentIndex;
    }
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ++createFragmentCount;
        Logger.d(LauncherApp.TAG, "Fragment View created : " + createFragmentCount);
    }

    @Override
    public void onStart() {
        super.onStart();
        //handler.postDelayed(back2MainRunnable, SCREEN_TIME_OUT);
    }

    @Override
    public void onStop() {
        //handler.removeCallbacks(back2MainRunnable);
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        --createFragmentCount;
        Logger.d(LauncherApp.TAG, "Fragment View destroyed : " + createFragmentCount);
        super.onDestroyView();
    }

    public abstract boolean onKeyReleased(KeyEvent keyEvent);
    public abstract boolean onKeyLongPressed(KeyEvent keyEvent);

    protected void restartScreenTimeout() {
       // handler.removeCallbacks(back2MainRunnable);
        //handler.postDelayed(back2MainRunnable, SCREEN_TIME_OUT);
    }
}
