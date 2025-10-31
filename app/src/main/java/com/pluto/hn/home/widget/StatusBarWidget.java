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


package com.pluto.hn.home.widget;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.TimeHelper;
import com.pluto.hn.home.databinding.LayoutStatusBarBinding;

public class StatusBarWidget extends FrameLayout implements Handler.Callback {

    private LayoutStatusBarBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper(), this);

    public static final int NETWORK_DISCONNECTED = 0;
    public static final int NETWORK_CONN_SERVER_DISCON = 1;
    public static final int NETWORK_CONN_SERVER_OK = 3;
    public static final int NETWORK_SERVER_OK = 2;
    private static final int TIME_TICK = 10;

    public static final int BLESERVICE_OK = 0;
    public static final int BLESERVICE_DISCON = 1;
    public static final int BLESERVICE_CONN = 2;


    public StatusBarWidget(@NonNull Context context) {
        this(context, null);
    }

    public StatusBarWidget(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public StatusBarWidget(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public StatusBarWidget(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutStatusBarBinding.inflate(LayoutInflater.from(context), this, true);
        getContext().getContentResolver().registerContentObserver(
                Settings.Global.getUriFor(SettingsHelper.ADMIN__ENABLE_NETWORK),
                false, settingsObserver);
        //handler.sendEmptyMessageDelayed(TIME_TICK, 1000);
        binding.timeText.setVisibility(View.INVISIBLE);
        binding.mainIcon.setVisibility(View.INVISIBLE);
        checkNetwork();
    }
    public void checkNetwork() {
        boolean enable_network = (boolean) SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK, true);
        if (!enable_network) {
            binding.networkStatus.setVisibility(View.GONE);
        }
        else {
            binding.networkStatus.setVisibility(View.VISIBLE);
        }
    }

    private final ContentObserver settingsObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
        @Override
        public void onChange(boolean selfChange) {
            Log.d("SettingsObserver", "ADMIN__ENABLE_NETWORK 값이 변경 되었습니다.");
            checkNetwork();
        }
    };

    @Override
    protected void onDetachedFromWindow() {
        getContext().getContentResolver().unregisterContentObserver(settingsObserver);
        super.onDetachedFromWindow();
    }

    public void showMotionSensing(int level) {
        //binding.motionStatus.setVisibility(View.VISIBLE);
    }

    public void hideMotionSensing() {
        //binding.motionStatus.setVisibility(View.GONE);
    }

    public void setNetworkStatus(int status) {
        switch(status) {
            case NETWORK_DISCONNECTED: default:
                binding.networkStatus.setImageResource(R.drawable.network_status_0);
                binding.svrStatus.setImageResource(R.drawable.cloud_n_icon);
                //Log.d("StatusBarWidget", "NETWORK_DISCONNECTED");
                break;
            case NETWORK_CONN_SERVER_DISCON:
                binding.networkStatus.setImageResource(R.drawable.network_status_2);
                //Log.d("StatusBarWidget", "NETWORK_CONN_SERVER_DISCON");
                binding.svrStatus.setImageResource(R.drawable.cloud_n_icon);
                //Log.d("StatusBarWidget", "NETWORK_CONN_SERVER_DISCON");
                break;
            case NETWORK_SERVER_OK:
                binding.networkStatus.setImageResource(R.drawable.network_status_2);
               // Log.d("StatusBarWidget", "NETWORK_SERVER_OK");
                break;
            case NETWORK_CONN_SERVER_OK:
                binding.networkStatus.setImageResource(R.drawable.network_status_2);
                //Log.d("StatusBarWidget", "NETWORK_SERVER_OK");
                binding.svrStatus.setImageResource(R.drawable.cloud_icon);
                //Log.d("StatusBarWidget", "NETWORK_CONN_SERVER_DISCON");
                break;
        }
    }

    public void setConnectionStatus(boolean activated) {
        binding.networkStatus.setActivated(activated);
    }
    public void setBleServiceStatus(int status) {
        switch(status) {
            case BLESERVICE_DISCON: default:
                binding.bluetoothStatus.setImageResource(R.drawable.bluetooth_n_icon);
                break;
            case BLESERVICE_OK:
                binding.bluetoothStatus.setImageResource(R.drawable.bluetooth_icon);
                break;
        }
    }
    @Override
    public boolean handleMessage(@NonNull Message msg) {
        if(msg.what == TIME_TICK) {
            binding.timeText.setText(TimeHelper.nowToString("a HH:mm"));
            handler.sendEmptyMessageDelayed(TIME_TICK, 1000);
        }
        return false;
    }
}
