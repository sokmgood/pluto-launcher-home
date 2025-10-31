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
import com.pluto.hn.home.databinding.LayoutVolumeSliderViewBinding;
import com.google.android.material.slider.Slider;

public class VolumeSliderItem extends FrameLayout {

    private LayoutVolumeSliderViewBinding binding;
    private Slider.OnChangeListener onSliderChangeListener;

    public VolumeSliderItem(@NonNull Context context) {
        this(context, null);
    }

    public VolumeSliderItem(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public VolumeSliderItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public VolumeSliderItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutVolumeSliderViewBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.VolumeSliderItem, defStyleAttr, defStyleRes);
        try {
            String minusNumber = typedArray.getString(R.styleable.VolumeSliderItem_minusNumber);
            binding.minus.setText(minusNumber);
            String plusNumber = typedArray.getString(R.styleable.VolumeSliderItem_plusNumber);
            binding.plus.setText(plusNumber);
        } finally {
            typedArray.recycle();
        }
    }

    public void addOnSliderChangeListener(Slider.OnChangeListener listener) {
        binding.volumeSeek.addOnChangeListener(listener);
    }

    public void removeOnSliderChangeListener(Slider.OnChangeListener listener) {
        binding.volumeSeek.removeOnChangeListener(listener);
    }

    public void setMinMax(int min, int max) {
        binding.volumeSeek.setValueFrom(min);
        binding.volumeSeek.setValueTo(max);
    }

    public int getMin() {
        return (int)binding.volumeSeek.getValueFrom();
    }

    public int getMax() {
        return (int)binding.volumeSeek.getValueTo();
    }

    public void setValue(int value) {
        binding.volumeSeek.setValue(value);
    }
}
