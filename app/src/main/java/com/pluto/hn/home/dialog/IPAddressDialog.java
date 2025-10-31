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
import android.os.Bundle;
import android.text.InputFilter;
import android.text.Spanned;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.databinding.DataBindingUtil;
import androidx.fragment.app.DialogFragment;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.KeyPadHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.DialogInputIpaddressBinding;

public class IPAddressDialog extends LobbyDialog implements
        DialogInterface.OnDismissListener {

    private static final String TAG = IPAddressDialog.class.getSimpleName();

    public interface OnDialogDismissListener {
        void onDialogDismiss(DialogFragment dialog, String input, int result);
    }
    private OnDialogDismissListener onDialogDismissListener;

    private DialogInputIpaddressBinding binding;

    private InputFilter[] mIpAddressFilters = new InputFilter[1];

    private DialogInterface.OnKeyListener mKeyListener = new DialogInterface.OnKeyListener() {
        @Override
        public boolean onKey(DialogInterface v, int keyCode, KeyEvent event) {

            // exception F12
            if(keyCode == KeyPadHelper.WAKE_UP_KEY)
                return true;

//            if(event.getAction() == KeyEvent.ACTION_UP) {
//                LauncherApp.KeyStatus.put(event.getKeyCode(), false);
//            }
//            else
            if(event.getAction() == KeyEvent.ACTION_UP) {
                if (Boolean.FALSE.equals(LauncherApp.KeyStatus.get(event.getKeyCode()))) {
                    KeyPadHelper.ledOn();
                    resetTimeout();
                    LauncherApp.KeyStatus.put(event.getKeyCode(), true);
                    SoundHelper.playKeySound();
                    switch (keyCode) {
                        case KeyEvent.KEYCODE_1:
                            keyInput("1");
                            break;
                        case KeyEvent.KEYCODE_2:
                            keyInput("2");
                            break;
                        case KeyEvent.KEYCODE_3:
                            keyInput("3");
                            break;
                        case KeyEvent.KEYCODE_4:
                            keyInput("4");
                            break;
                        case KeyEvent.KEYCODE_5:
                            keyInput("5");
                            break;
                        case KeyEvent.KEYCODE_6:
                            keyInput("6");
                            break;
                        case KeyEvent.KEYCODE_7:
                            keyInput("7");
                            break;
                        case KeyEvent.KEYCODE_8:
                            keyInput("8");
                            break;
                        case KeyEvent.KEYCODE_9:
                            keyInput("9");
                            break;
                        case KeyEvent.KEYCODE_0:
                            keyInput("0");
                            break;
                        case KeyEvent.KEYCODE_P:
                            deleteOneChar();
                            break;
                        case KeyEvent.KEYCODE_G:
                        case KeyEvent.KEYCODE_C:
                            setResult(RESULT_CANCEL);
                            dismiss();
                            break;
                        case KeyEvent.KEYCODE_L:
                            setResult(RESULT_OK);
                            dismiss();
                            break;
                        case KeyEvent.KEYCODE_D:
                            keyInput(".");
                            break;
                    }
                }
            }
            return false;
        }
    };

    public static IPAddressDialog make(Context context,
                                           CharSequence password) {

        IPAddressDialog dialog = new IPAddressDialog();
        Bundle args = new Bundle();
        args.putString("password", password.toString());
        dialog.setArguments(args);
        return dialog;
    }

    public IPAddressDialog() {
        super();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DataBindingUtil.inflate(inflater, R.layout.dialog_input_ipaddress,
                container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mIpAddressFilters[0] = new InputFilter() {
            @Override
            public CharSequence filter(CharSequence source, int start,
                                       int end, Spanned dest, int dstart, int dend) {
                if (end > start) {
                    String destTxt = dest.toString();
                    String resultingTxt = destTxt.substring(0, dstart) +
                        source.subSequence(start, end) +
                        destTxt.substring(dend);

                    if (!source.toString().matches ("^\\d{1,3}(\\." +
                        "(\\d{1,3}(\\.(\\d{1,3}(\\.(\\d{1,3})?)?)?)?)?)?")) {
                        Logger.e(TAG, "source failed, invalid input");
                        return resultingTxt.substring(0, end-1);
                    } else {
                        String[] splits = source.toString().split("\\.");
                        if(splits.length > 4) {
                            Logger.e(TAG, "source failed, too many dots");
                            return resultingTxt.substring(0, end-1);
                        }
                        for (String syntax : splits) {
                            if (Integer.parseInt(syntax) > 255) {
                                Logger.e(TAG, "source failed, address out of range");
                                return resultingTxt.substring(0, end-1);
                            }
                        }
                    }
                }
                return source;
            }
        };

        binding.txtUserInput.setFilters(mIpAddressFilters);
    }

    private void keyInput(String key) {
        String text = binding.txtUserInput.getText().toString() + key;
        binding.txtUserInput.setText(text);
    }

    private void deleteOneChar() {
        try {
            String text = binding.txtUserInput.getText().toString();
            text = text.substring(0, text.length() - 1);
            binding.txtUserInput.setText(text);
        }
        catch(IndexOutOfBoundsException e) {
            Logger.e(TAG, "IndexOutOfBoundsException");
        }
    }

    public IPAddressDialog setOnDismissListener(OnDialogDismissListener listener) {
        this.onDialogDismissListener = listener;
        return this;
    }

    public IPAddressDialog setDescription(String text) {
        binding.message.setText(text);
        return this;
    }

    public IPAddressDialog setDescription(int resId) {
        binding.message.setText(getResources().getString(resId));
        return this;
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        if(onDialogDismissListener != null) {
            onDialogDismissListener.onDialogDismiss(this,
                    binding.txtUserInput.getText().toString(), getResult());
        }
        super.onDismiss(dialog);
    }
}

