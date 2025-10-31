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
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.databinding.LayoutAnnouncementBinding;

public class AnnouncementLayout extends FrameLayout {

    private LayoutAnnouncementBinding binding;

    public AnnouncementLayout(@NonNull Context context) {
        this(context, null);
    }

    public AnnouncementLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AnnouncementLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public AnnouncementLayout(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutAnnouncementBinding.inflate(LayoutInflater.from(context), this, true);
    }

    public void setTitle(String title) {
        binding.title.setText("제목: " + title);
    }

    public void setDate(String date) {
        binding.date.setText("공지일: " + date);
    }

    public void setContent(String content) {
        binding.content.setText(content);
    }
}
