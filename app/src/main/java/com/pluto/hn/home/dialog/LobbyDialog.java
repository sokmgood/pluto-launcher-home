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


package com.pluto.hn.home.dialog;

import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.pluto.hn.home.commonlib.helper.SoundHelper;

public abstract class LobbyDialog extends DialogFragment implements
        DialogInterface.OnDismissListener {

    public static final int DEFAULT_DURATION = 30000;
    public static final int RESULT_OK = 1;
    public static final int RESULT_ADMIN_SET = 2;
    public static final int RESULT_ADMIN_DOOR_OPEN = 3;
    public static final int RESULT_CANCEL = 0;
    public static final int RESULT_SECURITY = 10;

    protected final Handler autoDismissHandler = new Handler(Looper.getMainLooper());
    protected int duration = DEFAULT_DURATION;
    private final Runnable dismissRunnable = this::dismiss;
    private int result = RESULT_CANCEL;

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        //make background transparent
        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        //hide system navigation bar
        getDialog().getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
        getDialog().setOnDismissListener(this);
        getDialog().setOnKeyListener(new DialogInterface.OnKeyListener() {
            @Override
            public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                if(event.getAction() == KeyEvent.ACTION_UP)
                    SoundHelper.playKeySound();
                return false;
            }
        });
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        autoDismissHandler.removeCallbacksAndMessages(null);
    }

    protected void resetTimeout() {
        autoDismissHandler.removeCallbacksAndMessages(null);
        autoDismissHandler.postDelayed(dismissRunnable, duration);
    }

    protected void setResult(int result) {
        this.result = result;
    }

    protected int getResult() {
        return result;
    }

    @Override
    public void show(@NonNull FragmentManager manager, @Nullable String tag) {
        autoDismissHandler.postDelayed(dismissRunnable, duration);
        //  IllegalStateException: Can not perform this action after onSaveInstanceState
        manager.beginTransaction().add(this, "").commitAllowingStateLoss();
        //super.show(manager, tag);
    }
}
