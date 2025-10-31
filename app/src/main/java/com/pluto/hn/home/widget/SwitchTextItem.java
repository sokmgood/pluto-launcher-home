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
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutSwitchItemViewBinding;

public class SwitchTextItem extends FrameLayout {

    private LayoutSwitchItemViewBinding binding;

    public SwitchTextItem(@NonNull Context context) {
        this(context, null);
    }

    public SwitchTextItem(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SwitchTextItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public SwitchTextItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutSwitchItemViewBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.SwitchTextItem, defStyleAttr, defStyleRes);
        try {
            String number = typedArray.getString(R.styleable.SwitchTextItem_numberText);
            binding.number.setText(number);
            String item = typedArray.getString(R.styleable.SwitchTextItem_itemText);
            binding.item.setText(item);
        } finally {
            typedArray.recycle();
        }
    }

    public void setTitle(String text) {
        binding.item.setText(text);
    }

    public void setChecked(boolean checked) {
        binding.onOffSwitch.setChecked(checked);
    }

    public boolean isChecked() {
        return binding.onOffSwitch.isChecked();
    }

    @Override
    public void dispatchSetActivated(boolean activated) {
        super.dispatchSetActivated(activated);
        binding.number.setActivated(true);
    }
}
