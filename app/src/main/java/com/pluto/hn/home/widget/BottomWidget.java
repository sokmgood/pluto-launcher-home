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
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutBottomTypeBinding;

public class BottomWidget extends FrameLayout {

    public BottomWidget(@NonNull Context context) {
        this(context, null);
    }

    public BottomWidget(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BottomWidget(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    private final LayoutBottomTypeBinding binding;

    public BottomWidget(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutBottomTypeBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.BottomWidget, defStyleAttr, defStyleRes);
        boolean visible = typedArray.getBoolean(R.styleable.BottomWidget_topVisible, true);
        boolean item1Visible = typedArray.getBoolean(R.styleable.BottomWidget_item1Visible, true);
        boolean item2Visible = typedArray.getBoolean(R.styleable.BottomWidget_item2Visible, true);
        boolean item3Visible = typedArray.getBoolean(R.styleable.BottomWidget_item3Visible, true);
        boolean item4Visible = typedArray.getBoolean(R.styleable.BottomWidget_item4Visible, true);
        boolean item5Visible = typedArray.getBoolean(R.styleable.BottomWidget_item5Visible, true);
        boolean item6Visible = typedArray.getBoolean(R.styleable.BottomWidget_item6Visible, true);
        setTopLeftVisibility(item1Visible);
        setTopMidVisibility(item2Visible);
        setTopRightVisibility(item3Visible);
        setBottomLeftVisibility(item4Visible);
        setBottomMidVisibility(item5Visible);
        setBottomRightVisibility(item6Visible);
        setTopVisibility(visible);
        typedArray.recycle();
    }

    public void setTopVisibility(boolean visible) {
        binding.bottomLayout1.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setTopLeftButton(@DrawableRes int resId, String text) {
        binding.item1Icon.setImageResource(resId);
        binding.item1Text.setText(text);
    }

    public void setTopLeftVisibility(boolean visible) {
        binding.item1Icon.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        binding.item1Text.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    public void setTopMidButton(@DrawableRes int resId, String text) {
        binding.item2Icon.setImageResource(resId);
        binding.item2Text.setText(text);
    }

    public void setTopMidVisibility(boolean visible) {
        binding.item2Icon.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        binding.item2Text.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    public void setTopRightButton(@DrawableRes int resId, String text) {
        binding.item3Icon.setImageResource(resId);
        binding.item3Text.setText(text);
    }

    public void setTopRightVisibility(boolean visible) {
        binding.item3Icon.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        binding.item3Text.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    public void setBottomLeftButton(@DrawableRes int resId, String text) {
        binding.item4Icon.setImageResource(resId);
        binding.item4Text.setText(text);
    }

    public void setBottomLeftVisibility(boolean visible) {
        binding.item4Icon.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        binding.item4Text.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    public void setBottomMidButton(@DrawableRes int resId, String text) {
        binding.item5Icon.setImageResource(resId);
        binding.item5Text.setText(text);
    }

    public void setBottomMidVisibility(boolean visible) {
        binding.item5Icon.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        binding.item5Text.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    public void setBottomRightButton(@DrawableRes int resId, String text) {
        binding.item6Icon.setImageResource(resId);
        binding.item6Text.setText(text);
    }

    public void setBottomRightVisibility(boolean visible) {
        binding.item6Icon.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
        binding.item6Text.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }
}
