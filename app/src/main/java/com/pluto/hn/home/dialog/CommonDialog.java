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
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.DrawableRes;
import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.databinding.LayoutQuestionDialogBinding;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

public class CommonDialog extends AlertDialog.Builder implements
        DialogInterface.OnDismissListener, DialogInterface.OnKeyListener {

    @Retention(RetentionPolicy.SOURCE)
    @IntDef({RESULT_CANCEL, RESULT_OK})
    public @interface ResultId {}
    public static final int RESULT_CANCEL = 0;
    public static final int RESULT_OK = 1;

    public interface OnDialogDismissListener {
        void onDialogDismiss(CommonDialog dialog, @ResultId int result);
    }

    private final Context context;
    private OnDialogDismissListener onDialogDismissListener;
    private final Handler autoDismissHandler = new Handler(Looper.getMainLooper());
    private final Runnable dismissRunnable = this::onTimeExpired;

    private int duration = DEFAULT_DURATION;

    public static final int DEFAULT_DURATION = 3000;
    public static final int ICON_INFORMATION = 0;
    public static final int ICON_WARNING = 1;
    public static final int ICON_ERROR = 2;
    public static final int ICON_QUESTION = 3;
    public static final int ICON_PROGRESS = 4;

    public static final int BTN_OK_ONLY = 0;
    public static final int BTN_YES_NO = 1;
    public static final int BTN_CANCEL_ONLY = 2;
    public static final int BTN_OK_CANCEL = 3;
    public static final int BTN_NONE = 4;

    private LayoutQuestionDialogBinding binding;
    private @ResultId int result;
    private int durationTracker;
    private AlertDialog alertDialog;
    private Bundle bundle;

    private boolean keyBlock;

    public static CommonDialog make(@NonNull Context context,
        String message, int iconType, int buttonType) {
        Bundle bundle = new Bundle();
        bundle.putString("message", message);
        bundle.putInt("icon", iconType);
        bundle.putInt("buttons", buttonType);
        return new CommonDialog(context, bundle);
    }

    public static CommonDialog informationDialog(@NonNull Context context, String message) {
        return make(context, message, ICON_INFORMATION, BTN_NONE);
    }

    public static CommonDialog errorDialog(@NonNull Context context, String message) {
        return make(context, message, ICON_ERROR, BTN_NONE);
    }

    public static CommonDialog questionDialog(@NonNull Context context, String message) {
        return make(context, message, ICON_QUESTION, BTN_NONE);
    }

    public static CommonDialog progressDialog(@NonNull Context context, String message) {
        return make(context, message, ICON_PROGRESS, 0);
    }

    public CommonDialog(@NonNull Context context, @Nullable Bundle bundle) {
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
        View view = LayoutInflater.from(context).inflate(R.layout.layout_question_dialog, null);
        binding = LayoutQuestionDialogBinding.bind(view);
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

        if(this.bundle != null) {
            String message = bundle.getString("message");
            setMessage(message);
            int iconType = bundle.getInt("icon");
            int buttonType = bundle.getInt("buttons");

            switch (iconType) {
                case ICON_INFORMATION: default:
                case ICON_WARNING:
                case ICON_ERROR:
                    setIcon(R.drawable.icon_alert_80px);
                    break;
                case ICON_QUESTION:
                    setIcon(R.drawable.icon_question_mark_80px);
                    break;
                case ICON_PROGRESS:
                    binding.alertIcon.setVisibility(View.INVISIBLE);
                    binding.progressIndicator.setVisibility(View.VISIBLE);
                    break;
            }

            binding.positiveButton.setVisibility(View.GONE);
            binding.negativeButton.setVisibility(View.GONE);

            if(iconType != ICON_PROGRESS) {
                switch (buttonType) {
                    case BTN_YES_NO:
                    default:
                        setPositiveText("예");
                        setNegativeText("아니오");
                        break;
                    case BTN_OK_ONLY:
                        setPositiveText("확인");
                        break;
                    case BTN_CANCEL_ONLY:
                        setNegativeText("취소");
                        break;
                    case BTN_OK_CANCEL:
                        setPositiveText("확인");
                        setNegativeText("취소");
                        break;
                    case BTN_NONE:
                        break;
                }
            }
        }

        binding.positiveButton.setOnClickListener(v -> {
            cancel(RESULT_OK);
        });

        binding.negativeButton.setOnClickListener(v -> {
            cancel(RESULT_CANCEL);
        });

        autoDismissHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                cancel(RESULT_CANCEL);
            }
        }, duration);

        alertDialog.setOnDismissListener(this);
        alertDialog.setCancelable(false);
        alertDialog.setOnKeyListener(new DialogInterface.OnKeyListener() {
            @Override
            public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                if(event.getAction() == KeyEvent.ACTION_UP) {
                    if(!getKeyEventBlock())
                        alertDialog.dismiss();
                    SoundHelper.playKeySound();
                }
                return false;
            }
        });
        alertDialog.show();

        return alertDialog;
    }

    @Override
    public boolean onKey(DialogInterface dialogInterface, int i, KeyEvent keyEvent) {
        // not working...
        return false;
    }

    public void cancel(int result) {
        this.result = result;
        alertDialog.dismiss();
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        if(onDialogDismissListener != null) {
            onDialogDismissListener.onDialogDismiss(CommonDialog.this, result);
        }
        autoDismissHandler.removeCallbacksAndMessages(null);
    }

    public CommonDialog setOnDismissListener(OnDialogDismissListener listener) {
        this.onDialogDismissListener = listener;
        return this;
    }

    @Override
    public CommonDialog setMessage(CharSequence text) {
        binding.alertText.setText(text);
        return this;
    }

    @Override
    public CommonDialog setMessage(@StringRes int resId) {
        binding.alertText.setText(resId);
        return this;
    }

    @Override
    public CommonDialog setIcon(@DrawableRes int resId) {
        Drawable drawable = ContextCompat.getDrawable(getContext(), resId);
        if(drawable != null) {
            //drawable.mutate();
            //drawable.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
            binding.alertIcon.setImageDrawable(drawable);
        }
        return this;
    }

    @Override
    public CommonDialog setIcon(@NonNull Drawable drawable) {
        //drawable.mutate();
        //drawable.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        binding.alertIcon.setImageDrawable(drawable);
        return this;
    }

    private void setPositiveText(CharSequence text) {
        binding.positiveButton.setText(text);
        if(TextUtils.isEmpty(binding.positiveButton.getText())) {
            binding.positiveButton.setVisibility(View.GONE);
        }
        else {
            binding.positiveButton.setVisibility(View.VISIBLE);
        }
    }

    private void setPositiveText(@StringRes int resId) {
        if(resId != 0) {
            binding.positiveButton.setText(resId);
        }
        else {
            binding.positiveButton.setText("");
        }
        if(TextUtils.isEmpty(binding.positiveButton.getText().toString())) {
            binding.positiveButton.setVisibility(View.GONE);
        }
        else {
            binding.positiveButton.setVisibility(View.VISIBLE);
        }
    }

    private void setNegativeText(CharSequence text) {
        binding.negativeButton.setText(text);
        if(TextUtils.isEmpty(binding.negativeButton.getText().toString())) {
            binding.negativeButton.setVisibility(View.GONE);
        }
        else {
            binding.negativeButton.setVisibility(View.VISIBLE);
        }
    }

    private void setNegativeText(@StringRes int resId) {
        if(resId != 0) {
            binding.negativeButton.setText(resId);
        }
        else {
            binding.negativeButton.setText("");
        }
        if(TextUtils.isEmpty(binding.negativeButton.getText().toString())) {
            binding.negativeButton.setVisibility(View.GONE);
        }
        else {
            binding.negativeButton.setVisibility(View.VISIBLE);
        }
    }

    public void setDuration(int millis) {
        duration = millis;
    }

    public void setKeyEventBlock(boolean keyBlock) {
        this.keyBlock = keyBlock;
    }

    public boolean getKeyEventBlock() {
        return this.keyBlock;
    }
}
