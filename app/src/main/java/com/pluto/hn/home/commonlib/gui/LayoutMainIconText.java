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
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutMainIconQrTextBinding;
import com.pluto.hn.home.databinding.LayoutMainIconTextBinding;

public class LayoutMainIconText extends CardView {

    private LayoutMainIconQrTextBinding binding;

    public LayoutMainIconText(@NonNull Context context) {
        this(context, null, 0);
    }

    public LayoutMainIconText(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LayoutMainIconText(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = LayoutMainIconQrTextBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray attrValues = context.obtainStyledAttributes(attrs, R.styleable.LayoutMainIconText);
        Drawable iconSrc = attrValues.getDrawable(R.styleable.LayoutMainIconText_mainButtonIcon);
        if(iconSrc != null ) {
            binding.image.setImageDrawable(iconSrc);
        }
        String text = attrValues.getString(R.styleable.LayoutMainIconText_mainButtonText);
        if(text != null) {
            binding.text.setText(text);
        }
        int textSize = attrValues.getDimensionPixelSize(R.styleable.LayoutMainIconText_mainButtonTextSize, 22);
        binding.text.setTextSize(textSize);
        attrValues.recycle();
    }
}
