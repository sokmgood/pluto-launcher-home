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

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutDoorOpenDialogBinding;


public class DoorOpenDialog extends AlertDialog.Builder implements
        DialogInterface.OnDismissListener, DialogInterface.OnKeyListener {

    public interface OnDialogDismissListener {
        void onDialogDismiss(DoorOpenDialog dialog, int result);
    }

    private final Context context;
    private OnDialogDismissListener onDialogDismissListener;
    private final Handler autoDismissHandler = new Handler(Looper.getMainLooper());
    private final Runnable dismissRunnable = this::onTimeExpired;

    private int duration = DEFAULT_DURATION;

    public static final int DEFAULT_DURATION = 3000;

    private LayoutDoorOpenDialogBinding binding;
    private int durationTracker;
    private AlertDialog alertDialog;
    private Bundle bundle;

    public static DoorOpenDialog make(@NonNull Context context) {
        return new DoorOpenDialog(context, null);
    }

    public DoorOpenDialog(@NonNull Context context, @Nullable Bundle bundle) {
        super(context, R.style.AlertDialogTheme);
        this.context = context;
        this.bundle = bundle;
    }

    private void onTimeExpired() {
        if(durationTracker >= this.duration) {
            alertDialog.dismiss();
        }
        else {
            durationTracker+=1000;
            autoDismissHandler.postDelayed(dismissRunnable, 1000);
        }
    }

    @SuppressLint("InflateParams")
    @Override
    public AlertDialog show() {
        View view = LayoutInflater.from(context).inflate(R.layout.layout_door_open_dialog, null);
        binding = LayoutDoorOpenDialogBinding.bind(view);
        setView(binding.getRoot());
        alertDialog = create();
        final Window dialogWindow = alertDialog.getWindow();
        final WindowManager.LayoutParams dialogWindowAttributes = dialogWindow.getAttributes();
        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
        lp.copyFrom(dialogWindowAttributes);
        lp.width = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 420, context.getResources().getDisplayMetrics());
        lp.height = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 400, context.getResources().getDisplayMetrics());
        dialogWindow.setAttributes(lp);
        // Set to TYPE_SYSTEM_ALERT so that the Service can display it
        dialogWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialogWindow.setBackgroundDrawableResource(android.R.color.transparent);
        dialogWindow.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY );

        autoDismissHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                cancel(0);
            }
        }, duration);

        alertDialog.setOnDismissListener(this);
        alertDialog.setCancelable(false);
        alertDialog.show();

        return alertDialog;
    }

    @Override
    public boolean onKey(DialogInterface dialogInterface, int i, KeyEvent keyEvent) {
        return false;
    }

    public void cancel(int result) {
        alertDialog.dismiss();
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        if(onDialogDismissListener != null) {
            onDialogDismissListener.onDialogDismiss(DoorOpenDialog.this, 0);
        }
        autoDismissHandler.removeCallbacksAndMessages(null);
    }

    public DoorOpenDialog setOnDismissListener(OnDialogDismissListener listener) {
        this.onDialogDismissListener = listener;
        return this;
    }

    @Override
    public DoorOpenDialog setMessage(CharSequence text) {
        binding.alertText.setText(text);
        return this;
    }

    @Override
    public DoorOpenDialog setMessage(@StringRes int resId) {
        binding.alertText.setText(resId);
        return this;
    }

    private void setDuration(int millis) {
        duration = millis;
    }
}
