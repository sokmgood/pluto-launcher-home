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

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.DataBindingUtil;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutUpdateDialogBinding;


/**
 * The type Update confirm dialog.
 */
public class UpdateConfirmDialog extends DialogFragment implements
        DialogInterface.OnDismissListener {

    /**
     * The interface On dialog event listener.
     */
    public interface OnDialogEventListener {
        /**
         * On dialog dismiss.
         *
         * @param dialog the dialog
         * @param result the result
         */
        void onDialogDismiss(UpdateConfirmDialog dialog, int result);
    }

    private OnDialogEventListener onDialogEventListener;
    private final Handler autoDismissHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoDismissRunnable = this::dismiss;

    /**
     * The constant RESULT_OK.
     */
    public static final int RESULT_OK = 1;
    /**
     * The constant RESULT_CANCEL.
     */
    public static final int RESULT_CANCEL = 0;

    /**
     * The constant DEFAULT_DURATION.
     */
    public static final int DEFAULT_DURATION = 10000;

    /**
     * The constant OK_ONLY.
     */
    public static final int OK_ONLY = 0;
    /**
     * The constant YES_NO.
     */
    public static final int YES_NO = 1;
    /**
     * The constant CANCEL_ONLY.
     */
    public static final int CANCEL_ONLY = 2;
    /**
     * The constant OK_CANCEL.
     */
    public static final int OK_CANCEL = 3;

    //private BlurDialogEngine mBlurEngine;
    private int result = RESULT_CANCEL;

    /**
     * Instantiates a new Update confirm dialog.
     */
    public UpdateConfirmDialog() {
        // must have empty argument
    }

    private LayoutUpdateDialogBinding binding;

    /**
     * Make update confirm dialog.
     *
     * @param context the context
     * @return the update confirm dialog
     */
    public static UpdateConfirmDialog make(Context context) {
        return new UpdateConfirmDialog();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        //mBlurEngine = new BlurDialogEngine(getActivity());
    }

    @Override
    public void onResume() {
        super.onResume();
        //mBlurEngine.onResume(getRetainInstance());
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        //mBlurEngine.onDetach();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DataBindingUtil.inflate(inflater, R.layout.layout_update_dialog,
                container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        //make background transparent
        getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        //hide system navigation bar
        getDialog().getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION);
        getDialog().setOnDismissListener(this);

        binding.positiveButton.setOnClickListener(v -> {
            result = RESULT_OK;
            dismiss();
        });

        binding.negativeButton.setOnClickListener(v -> {
            result = RESULT_CANCEL;
            dismiss();
        });
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        autoDismissHandler.removeCallbacksAndMessages(null);
        //mBlurEngine.onDismiss();
        if(onDialogEventListener != null) {
            onDialogEventListener.onDialogDismiss(UpdateConfirmDialog.this, result);
        }
        super.onDismiss(dialog);
    }

    /**
     * Sets on dismiss listener.
     *
     * @param listener the listener
     * @return the on dismiss listener
     */
    public UpdateConfirmDialog setOnDismissListener(OnDialogEventListener listener) {
        this.onDialogEventListener = listener;
        return this;
    }

    /**
     * Cancel.
     */
    public void cancel() {
        dismiss();
        autoDismissHandler.removeCallbacksAndMessages(null);
    }

    @Override
    public void show(@NonNull FragmentManager manager, @Nullable String tag) {
        autoDismissHandler.postDelayed(autoDismissRunnable, DEFAULT_DURATION);
        super.show(manager, tag);

    }
}
