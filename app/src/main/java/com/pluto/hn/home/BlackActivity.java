/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import java.lang.ref.WeakReference;

import android.content.BroadcastReceiver;
import android.view.Window;
import android.view.WindowManager;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.ActivityScreenSaverBinding;
import com.pluto.hn.home.service.BLEService;

public class BlackActivity extends AppCompatActivity {
    private static final long FADE_DURATION = 500; // 페이드 효과 지속시간 (밀리초)
    private WeakReference<Context> contextRef;
    private int lastBrightnessLevel;

    private ActivityScreenSaverBinding binding ;
    // Broadcast Action (송신 코드와 동일한 값을 사용)
    public static final String CARD_DETECTED = "com.example.CARD_DETECTED";
    private static final String TAG = "CardReceiverActivity";

    // 브로드캐스트 수신자 정의
    private final BroadcastReceiver motionReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // 액션이 CARD_DETECTED 인지 확인
            if (intent != null && LauncherApp.ACTION_MOTION_DETECTED.equals(intent.getAction())) {
                Logger.d(TAG, "motionReceiver received");
                setScreenClose();
            }
            if( intent != null && BLEService.NEAR_DETECTED.equals(intent.getAction())) {
                setScreenClose();
            }
        }
    };
    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        contextRef = new WeakReference<>(this);
        //Remove title bar
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        //Remove notification bar
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
        );
        binding = ActivityScreenSaverBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        Logger.d(TAG, "Screen Saver binding done");

        String screenSaverLogoType = (String) SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_SAVER_TYPE,"screen_saver_logo_on");
        if( screenSaverLogoType.equals("screen_saver_logo_on")) {
            binding.screenSaver.setBackgroundResource(R.drawable.background_gradient_main);
            binding.imageView.setVisibility(View.VISIBLE);
        } else {
            binding.screenSaver.setBackgroundColor(Color.BLACK);
            binding.imageView.setVisibility(View.INVISIBLE);
        }






        // 2) (선택) 초기 alpha 0 -> 페이드 인
        binding.imageView.setAlpha(0f);
        binding.imageView.animate()
                .alpha(1f)
                .setDuration(FADE_DURATION)
                .start();

        // 3) 브로드캐스트 리시버 등록
        IntentFilter filter = new IntentFilter(LauncherApp.ACTION_MOTION_DETECTED);
        LocalBroadcastManager.getInstance(this).registerReceiver(motionReceiver, filter);

        binding.screenSaver.setOnTouchListener(new View.OnTouchListener() {
            @SuppressLint("ClickableViewAccessibility")
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    // 페이드 아웃 애니메이션
                    Logger.d(TAG, "Screen Saver onTouched");
                    setScreenClose();

                }
                return true;
            }

        });

    }
    private void setScreenClose() {
        Logger.d(TAG, "setScreenClose() called");

        Context context = contextRef.get();
        if (context == null) {
            Logger.e(TAG, "contextRef is null");
            return;
        }

        if (context instanceof Activity) {
            Logger.d(TAG, "context is Activity: finishing Activity");

            // 브로드캐스트 전송
            Intent intent = new Intent(LauncherApp.ACTION_KEY_DOWN_EVENT);
            LocalBroadcastManager.getInstance(context).sendBroadcast(intent);
            Logger.d(TAG, "Broadcast sent: " + LauncherApp.ACTION_KEY_DOWN_EVENT);

            // 액티비티 종료
            ((Activity) context).finish();
            ((Activity) context).overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);

            Logger.d(TAG, "Activity finished and transition applied");
        } else {
            Logger.e(TAG, "context is NOT an Activity. Cannot finish()");
        }
    }

    @Override
    protected void onPostResume() {
        super.onPostResume();
        // Brightness 조절
        lastBrightnessLevel = Settings.System.getInt(getContentResolver(),
                Settings.System.SCREEN_BRIGHTNESS, 255);
        if(!SystemInfo.isEmulator()) {
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, 0);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if(!SystemInfo.isEmulator()) {
            // Brightness 조절
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, lastBrightnessLevel);
        }
    }

    @Override
    public void onBackPressed() {
        // 뒤로가기 버튼 막기
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        // Activity 종료 시 브로드캐스트 수신자 해제
        LocalBroadcastManager.getInstance(this).unregisterReceiver(motionReceiver);
        super.onDestroy();
    }
}
