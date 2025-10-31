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
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.DataBindingUtil;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;


import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.KeyPadHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.databinding.DialogInputPasswordBinding;


public class PasswordDialog extends LobbyDialog implements
        DialogInterface.OnDismissListener {

    private static final String TAG = PasswordDialog.class.getSimpleName();
    private static final int LONG_PRESS = 1500;

    public interface OnDialogDismissListener {
        void onDialogDismiss(DialogFragment dialog, String input, int result);
    }

    private OnDialogDismissListener onDialogDismissListener;

    private DialogInputPasswordBinding binding;
    private KeyEvent mLastPressed;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable mLongPressRunnable = new Runnable() {
        @Override
        public void run() {
            if(mLastPressed != null
                    && mLastPressed.getKeyCode() == KeyEvent.KEYCODE_G) {
                setResult(RESULT_SECURITY);
                dismiss();
            }
        }
    };

    protected void startLongPressDetector(KeyEvent event) {
        mLastPressed = event;
        handler.removeCallbacks(mLongPressRunnable);
        handler.postDelayed(mLongPressRunnable, LONG_PRESS);
    }

    protected void stopLongPressDetector() {
        handler.postDelayed(mLongPressRunnable, LONG_PRESS);
        mLastPressed = null;
    }

    private final DialogInterface.OnKeyListener mKeyListener = (v, keyCode, event) -> {
        // exception F12
        refreshDismissHandler();
        if(keyCode == KeyPadHelper.WAKE_UP_KEY)
            return true;

//        if(event.getAction() == KeyEvent.ACTION_UP) {
//            stopLongPressDetector();
//            LauncherApp.KeyStatus.put(event.getKeyCode(), false);
//        }
//        else
        if(event.getAction() == KeyEvent.ACTION_UP) {
            if (Boolean.FALSE.equals(LauncherApp.KeyStatus.get(event.getKeyCode()))) {
                KeyPadHelper.ledOn();
                resetTimeout();
                startLongPressDetector(event);
                LauncherApp.KeyStatus.put(event.getKeyCode(), true);
                SoundHelper.playKeySound();
                switch (keyCode) {
                    case KeyEvent.KEYCODE_1:
                    case KeyEvent.KEYCODE_2:
                    case KeyEvent.KEYCODE_3:
                    case KeyEvent.KEYCODE_4:
                    case KeyEvent.KEYCODE_5:
                    case KeyEvent.KEYCODE_6:
                    case KeyEvent.KEYCODE_7:
                    case KeyEvent.KEYCODE_8:
                    case KeyEvent.KEYCODE_9:
                    case KeyEvent.KEYCODE_0:
                        char key = (char)('0' + (keyCode - KeyEvent.KEYCODE_0));
                        keyInput(key);
                        break;
                    case KeyEvent.KEYCODE_C:
                        setResult(RESULT_CANCEL);
                        dismiss();
                        break;
                    case KeyEvent.KEYCODE_L:
                        if (isAdmin()) {
                            setResult(RESULT_ADMIN_DOOR_OPEN);
                            dismiss();
                            break;
                        }
                        setResult(RESULT_OK);
                        dismiss();
                        break;
                    case KeyEvent.KEYCODE_D:
                        if (isMain() && isAdmin()) {
                            setResult(RESULT_ADMIN_DOOR_OPEN);
                            dismiss();
                            break;
                        }
                        if (isAdmin()) {
                            setResult(RESULT_ADMIN_SET);
                            dismiss();
                            break;
                        }
                        setResult(RESULT_OK);
                        dismiss();
                        break;
                    case KeyEvent.KEYCODE_P:
                    case KeyEvent.KEYCODE_G:
                        deleteOnChar();
                        break;
                }
            }
        }
        return false;
    };

    private int maxPasswordLength = 6;
    private final FragmentManager fragmentManager;
    private boolean isAdmin;

    private boolean isMain;

    public PasswordDialog(FragmentManager fm, boolean admin, boolean main) {
        super();
        isAdmin = admin;
        fragmentManager = fm;
        isMain = main;
    }
    private boolean isAdmin () {
        return isAdmin;
    }

    private boolean isMain () {
        return isMain;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DataBindingUtil.inflate(inflater, R.layout.dialog_input_password,
                container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        getDialog().setOnKeyListener(mKeyListener);
    }

    private void keyInput(char key) {
        String input = binding.txtUserInput.getText().toString();
        if(input.length() < maxPasswordLength) {
            input = input + key;
            binding.txtUserInput.setText(input);
            if (input.length() >= maxPasswordLength) {
                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        setResult(RESULT_OK); dismiss();
                    }
                }, 200);
            }
        }
    }
    
    private void deleteOnChar() {
        String input = binding.txtUserInput.getText().toString();
        if(input.length() > 0) {
            input = input.substring(0, input.length() - 1);
            binding.txtUserInput.setText(input);
        }
    }

    private final Runnable dismissRunnable = this::dismiss;
    private void refreshDismissHandler() {
        handler.removeCallbacks(dismissRunnable);
        handler.postDelayed(dismissRunnable, 3000);
    }

    public PasswordDialog setMaxPasswordLength(int len) {
        maxPasswordLength = len;
        return this;
    }
    public PasswordDialog setDescription(String text) {
        binding.message.setText(text);
        return this;
    }

    public PasswordDialog setDescription(int resId) {
        binding.message.setText(getResources().getString(resId));
        return this;
    }

    public PasswordDialog setText(String text) {
        binding.txtUserInput.setText(text);
        return this;
    }

    public PasswordDialog setOnDismissListener(OnDialogDismissListener listener) {
        this.onDialogDismissListener = listener;
        return this;
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        handler.removeCallbacksAndMessages(null);
        String input = binding.txtUserInput.getText().toString();
        if(onDialogDismissListener != null) {
            onDialogDismissListener.onDialogDismiss(this,
                    input, getResult());
        }
        super.onDismiss(dialog);
    }

    public void show() {
        super.show(this.fragmentManager, "password_dialog");
        refreshDismissHandler();
    }
}

