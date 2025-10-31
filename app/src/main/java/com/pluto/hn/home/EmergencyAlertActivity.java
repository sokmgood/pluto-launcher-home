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
import android.content.IntentFilter;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.databinding.DataBindingUtil;
import androidx.fragment.app.FragmentActivity;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;


import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.ActivityEmergencyAlertBinding;


public class EmergencyAlertActivity extends FragmentActivity {

    private static final String TAG = EmergencyAlertActivity.class.getSimpleName();

    public static final String ALERT_TYPE_EMERGENCY = "android.action.alert.ALERT_TYPE_EMERGENCY";
    public static final String ALERT_TYPE_EMERGENCY_RELEASED = "android.action.alert.ALERT_TYPE_EMERGENCY_RELEASED";

    private static final int ALERT_EMERGENCY = 0;

    private static final int TIME_TICK = 500;
    private static final int PAUSE_EXPIRE_TIME = 30000; // 30초


    private ActivityEmergencyAlertBinding binding;
    private final Handler alertCycleHandler = new Handler(Looper.getMainLooper());
    private boolean pauseSound = false;

    private int timeElapsed = 0;
    private long timeSoundPaused = 0;
    private final Runnable alertCycleRunnable = new Runnable() {
        @Override
        public void run() {
            long elapsedTime = System.currentTimeMillis();
            if (timeElapsed % 6 == 0) //every 3 sec
                playAlert();
            if(pauseSound && (timeSoundPaused + PAUSE_EXPIRE_TIME) < elapsedTime) {
                pauseSound = false;
                Logger.d(TAG, "sound paused expired");
            }
            timeElapsed++;
            alertCycleHandler.postDelayed(alertCycleRunnable, TIME_TICK);
        }
    };

    private final BroadcastReceiver localBroadCastListener = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (EmergencyAlertActivity.ALERT_TYPE_EMERGENCY_RELEASED.equals(intent.getAction())) {
                //(Boolean) SettingsHelper.get(SettingsHelper.ADMIN__EMERGENCY_ALERTED_SHOW, false)
                SettingsHelper.set(SettingsHelper.ADMIN__EMERGENCY_ALERTED_SHOW, false);
                Intent intent1 = new Intent(LauncherApp.getInstance(), Lobby2Activity.class);
                intent1.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent1);
                finish();
            }
        }
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //Remove title bar
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        //Remove notification bar
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        IntentFilter intentFilter1 = new IntentFilter();
        intentFilter1.addAction(EmergencyAlertActivity.ALERT_TYPE_EMERGENCY_RELEASED);
        LocalBroadcastManager.getInstance(this).registerReceiver(localBroadCastListener, intentFilter1);

//        binding = DataBindingUtil.setContentView(this,
//                R.layout.layout_pluto_emergency_dialog);

        binding = ActivityEmergencyAlertBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        alertCycleHandler.post(alertCycleRunnable);
        if(LauncherApp.getInstance().isScreenOff()) {
            LauncherApp.getInstance().setScreenOn();
        }

        //

    }

    @Override
    protected void onStart() {
        super.onStart();
    }


    @Override
    protected void onDestroy() {
        alertCycleHandler.removeCallbacksAndMessages(null);
        LocalBroadcastManager.getInstance(this).unregisterReceiver(localBroadCastListener);
        super.onDestroy();
    }

    private void playAlert() {
        SoundHelper.voicePlayer(getApplicationContext(), SoundHelper.VOICE_EMERGENCY_ALERT, false, true);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_G) {
            Intent intent = new Intent(EmergencyAlertActivity.this, Lobby2Activity.class);
            intent.setAction(LauncherApp.ACTION_EMERGENCY_GUARD_CALL);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        }
        return super.onKeyDown(keyCode, event);
    }
}
