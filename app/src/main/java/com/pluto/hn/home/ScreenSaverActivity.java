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

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.databinding.DataBindingUtil;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.model.SensorStatus;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.ActivityScreenSaverBinding;
import com.pluto.hn.home.service.SensorService;

import java.util.concurrent.atomic.AtomicBoolean;

public class ScreenSaverActivity extends Activity {

    private ActivityScreenSaverBinding binding;
    private final AtomicBoolean keyEntered = new AtomicBoolean(false);

    private final BroadcastReceiver broadcastReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if(LauncherApp.ACTION_FINISH_SCREENSAVER.equals(intent.getAction())) {
                // screen wake up 용으로 사용한다.
                keyEntered.set(true); // key input black
                back2Home(LauncherApp.ACTION_MOTION_DETECTED, 0); // false action
            }
            else if(SensorService.ACTION_SENSOR_STATUS_CHANGED.equals(intent.getAction())) {
                int sensorId = intent.getIntExtra("id", -1);
                //Logger.d(TAG, "%s changed = %d", sensorName, status);
                if(sensorId == SensorStatus.SENSOR_INFRARED) {
                    int motionLevel = intent.getIntExtra("status", 0);
                    boolean useProximitySensor = (boolean) SettingsHelper.getValue(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR,
                            SettingsHelper.DEFAULT__USE_PROXIMITY_SENSOR);
                    if(useProximitySensor) {
                        if(motionLevel > 6) { // 80cm
                            keyEntered.set(true); // key input black
                            // screen wake up 용으로 사용한다.
                            back2Home(LauncherApp.ACTION_MOTION_DETECTED, 0);
                        }
                    }
                }
            }
        }
    };


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //Remove title bar
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        //Remove notification bar
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        binding = DataBindingUtil.setContentView(this, R.layout.activity_screen_saver);
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(LauncherApp.ACTION_FINISH_SCREENSAVER);
        intentFilter.addAction(SensorService.ACTION_SENSOR_STATUS_CHANGED);
        LocalBroadcastManager.getInstance(this)
                .registerReceiver(broadcastReceiver,intentFilter);
        // screen off
        if(!LauncherApp.getInstance().isScreenOff()) {
            LauncherApp.getInstance().setScreenOff();
        }
    }

    private synchronized void back2Home(String action, int keyCode) {
        LauncherApp.getInstance().setScreenOn();
        Intent intent = new Intent(action);
        intent.putExtra("keyCode", keyCode);
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
        finish();
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE
                        // Set the content to appear under the system bars so that the
                        // content doesn't resize when the system bars hide and show.
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        // Hide the nav bar and status bar
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if(!keyEntered.get()) {
            keyEntered.set(true);
            back2Home(LauncherApp.ACTION_KEY_DOWN_EVENT, keyCode);
            Logger.e("ScreenSaver", "ACTION_KEY_DOWN_EVENT =  " + keyCode);
        }
        return true;
    }

    @Override
    protected void onDestroy() {
        LocalBroadcastManager.getInstance(this)
                .unregisterReceiver(broadcastReceiver);
        super.onDestroy();
    }

}