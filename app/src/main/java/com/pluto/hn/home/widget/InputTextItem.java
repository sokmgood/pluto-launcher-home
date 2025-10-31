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
import android.text.InputFilter;
import android.text.InputType;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.R;
import com.pluto.hn.home.databinding.LayoutInputItemViewBinding;

public class InputTextItem extends FrameLayout {

    private LayoutInputItemViewBinding binding;

    public InputTextItem(@NonNull Context context) {
        this(context, null);
    }

    public InputTextItem(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public InputTextItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public InputTextItem(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutInputItemViewBinding.inflate(LayoutInflater.from(context), this, true);
        binding.item.setText("");
        TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.InputTextItem, defStyleAttr, defStyleRes);
        try {
            String number = typedArray.getString(R.styleable.InputTextItem_numberText);
            binding.number.setText(number);
            String item = typedArray.getString(R.styleable.InputTextItem_itemText);
            binding.item.setText(item);
            int inputType = typedArray.getInt(R.styleable.InputTextItem_android_inputType, InputType.TYPE_CLASS_TEXT);
            binding.input.setInputType(inputType);
        } finally {
            typedArray.recycle();
        }
    }

    public void setFilters(InputFilter [] inputFilters) {
        binding.input.setFilters(inputFilters);
    }

    public void setText(String text) {
        binding.input.setText(text);
    }

    public boolean containsString(String text) {
        return binding.input.getText().toString().contains(text);
    }

    public String getText() {
        return binding.input.getText().toString();
    }

    public void addChar(char ch) {
        String text = binding.input.getText().toString();
        text += ch;
        binding.input.setText(text);
    }

    public void addString(String ch) {
        String text = binding.input.getText().toString();
        text += ch;
        binding.input.setText(text);
    }

    public void removeLastChar() {
        String text = binding.input.getText().toString();
        if(!text.isEmpty()) {
            text = text.substring(0, text.length()-1);
            binding.input.setText(text);
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        if(enabled) {
            binding.input.setBackgroundResource(R.drawable.input_text_bg);
            binding.input.setTextColor(getContext().getColor(R.color.white));
        } else {
            binding.input.setBackgroundResource(R.drawable.input_text2_bg);
            binding.input.setTextColor(getContext().getColor(R.color.light_gray));
        }
        super.setEnabled(enabled);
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
        binding.input.setActivated(activated);
    }
}
