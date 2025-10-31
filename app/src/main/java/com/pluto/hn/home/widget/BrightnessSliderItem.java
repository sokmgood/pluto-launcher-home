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
import com.pluto.hn.home.databinding.LayoutBrightnessSliderViewBinding;
import com.google.android.material.slider.Slider;

public class BrightnessSliderItem extends FrameLayout {

    private LayoutBrightnessSliderViewBinding binding;
    private Slider.OnChangeListener onSliderChangeListener;

    public BrightnessSliderItem(@NonNull Context context) {
        this(context, null);
    }

    public BrightnessSliderItem(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BrightnessSliderItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public BrightnessSliderItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutBrightnessSliderViewBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.BrightnessSliderItem, defStyleAttr, defStyleRes);
        try {
            String minusNumber = typedArray.getString(R.styleable.BrightnessSliderItem_minusNumber);
            binding.minus.setText(minusNumber);
            String plusNumber = typedArray.getString(R.styleable.BrightnessSliderItem_plusNumber);
            binding.plus.setText(plusNumber);
        } finally {
            typedArray.recycle();
        }
    }

    public void addOnSliderChangeListener(Slider.OnChangeListener listener) {
        binding.brightSeek.addOnChangeListener(listener);
    }

    public void removeOnSliderChangeListener(Slider.OnChangeListener listener) {
        binding.brightSeek.removeOnChangeListener(listener);
    }

    public void setMinMax(int min, int max) {
        binding.brightSeek.setValueFrom(min);
        binding.brightSeek.setValueTo(max);
    }

    public void setValue(int value) {
        binding.brightSeek.setValue(value);
    }

    public int getMax() {
       return (int)binding.brightSeek.getValueTo();
    }

    public int getMin() {
        return (int)binding.brightSeek.getValueFrom();
    }

    public int getValue() {
        return (int)binding.brightSeek.getValue();
    }
}
