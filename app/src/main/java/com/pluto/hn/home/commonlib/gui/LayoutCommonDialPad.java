/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */
package com.pluto.hn.home.commonlib.gui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.databinding.LayoutCommonDialPadBinding;

public class LayoutCommonDialPad extends FrameLayout implements View.OnClickListener {

    private LayoutCommonDialPadBinding binding;

    public interface OnDigitClickListener {
        void onDigitClicked(View view, String tag);
    }
    private OnDigitClickListener onDigitClickListener;

    public LayoutCommonDialPad(@NonNull Context context) {
        this(context, null, 0 , 0);
    }

    public LayoutCommonDialPad(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0, 0);
    }

    public LayoutCommonDialPad(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public LayoutCommonDialPad(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutCommonDialPadBinding.inflate(
                LayoutInflater.from(context), this, true);
        binding.dial0.setOnClickListener(this);
        binding.dial1.setOnClickListener(this);
        binding.dial2.setOnClickListener(this);
        binding.dial3.setOnClickListener(this);
        binding.dial4.setOnClickListener(this);
        binding.dial5.setOnClickListener(this);
        binding.dial6.setOnClickListener(this);
        binding.dial7.setOnClickListener(this);
        binding.dial8.setOnClickListener(this);
        binding.dial9.setOnClickListener(this);
        binding.dialAsterisk.setOnClickListener(this);
        binding.dialDel.setOnClickListener(this);
    }

    public void setOnDigitClickListener(OnDigitClickListener listener) {
        onDigitClickListener = listener;
    }


    @Override
    public void onClick(View view) {
        if(onDigitClickListener != null) {
            onDigitClickListener.onDigitClicked(view, view.getTag().toString());
        }
    }
}
