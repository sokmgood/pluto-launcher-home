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
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutNumberedItemViewBinding;

public class NumberedTextItem extends FrameLayout {

    private LayoutNumberedItemViewBinding binding;

    public NumberedTextItem(@NonNull Context context) {
        this(context, null);
    }

    public NumberedTextItem(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public NumberedTextItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public NumberedTextItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutNumberedItemViewBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.NumberedTextItem, defStyleAttr, defStyleRes);
        try {
            String number = typedArray.getString(R.styleable.NumberedTextItem_numberText);
            binding.number.setText(number);
            String item = typedArray.getString(R.styleable.NumberedTextItem_itemText);
            binding.item.setText(item);
        } finally {
            typedArray.recycle();
        }
    }

    @Override
    public void dispatchSetActivated(boolean activated) {
        super.dispatchSetActivated(activated);
        Typeface typeface;
        if(activated) {
            typeface = getResources().getFont(R.font.nanum_gothic_bold);
        } else {
            typeface = getResources().getFont(R.font.nanum_gothic);
        }
        binding.item.setTypeface(typeface);
        binding.number.setActivated(activated);
    }

    public void setText(CharSequence text) {
        binding.item.setText(text);
    }

    public void setText(@StringRes int resId) {
        binding.item.setText(resId);
    }

    public String getText() {
        return binding.item.getText().toString();
    }
}
