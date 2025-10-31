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
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutDigitButtonBinding;

public class LayoutDigitButton extends CardView {

    private LayoutDigitButtonBinding binding;
    private OnClickListener onClickListener;

    public LayoutDigitButton(@NonNull Context context) {
        this(context, null);
    }

    public LayoutDigitButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public LayoutDigitButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        binding = LayoutDigitButtonBinding.inflate(LayoutInflater.from(context), this, true);
        TypedArray attrValues = context.obtainStyledAttributes(attrs, R.styleable.LayoutDigitButton);
        Drawable iconSrc = attrValues.getDrawable(R.styleable.LayoutDigitButton_imageSource);
        if(iconSrc != null ) {
            binding.image.setVisibility(View.VISIBLE);
            binding.image.setImageDrawable(iconSrc);
            binding.number.setVisibility(View.GONE);
        } else {
            binding.image.setVisibility(View.GONE);
            binding.number.setVisibility(View.VISIBLE);
            String text = attrValues.getString(R.styleable.LayoutDigitButton_digit);
            binding.number.setText(text);
            assert text != null;
            if( text.equals("*")) {
                int paddingInDp = 10;
                float scale = context.getResources().getDisplayMetrics().density;
                int paddingInPx = (int) (paddingInDp * scale + 0.5f);

                binding.number.setPadding(
                        binding.number.getPaddingLeft(),
                        paddingInPx,
                        binding.number.getPaddingRight(),
                        binding.number.getPaddingBottom()
                );
            }
        }
        attrValues.recycle();
        setClickable(true);
    }
}
