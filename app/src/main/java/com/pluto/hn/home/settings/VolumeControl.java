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

package com.pluto.hn.home.settings;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.hn.home.databinding.LayoutSettingsVolumeControlBinding;

public class VolumeControl extends FrameLayout {

    private LayoutSettingsVolumeControlBinding binding;
    private boolean volumeMute;
    private int savedVolume;

    public interface OnVolumeStatusChangedListener {
        void volumeMuteChanged(View view, boolean mute);
        void volumeValueChanged(View view, int volume);
    }
    private OnVolumeStatusChangedListener volumeStatusChangedListener;
    public void setOnVolumeStatusChangedListener(OnVolumeStatusChangedListener listener) {
        volumeStatusChangedListener = listener;
    }

    public VolumeControl(@NonNull Context context) {
        this(context, null);
    }

    public VolumeControl(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public VolumeControl(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public VolumeControl(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        binding = LayoutSettingsVolumeControlBinding.inflate(LayoutInflater.from(context),
                this, true);
        binding.volumeDown.setOnClickListener( v -> {
//            setMute(!isMute());
//            if(isMute()) {
//                binding.volumeSlider.setProgress(0);
//            }
//            if(volumeStatusChangedListener != null) {
//                volumeStatusChangedListener.volumeMuteChanged(this, !volumeMute);
//            }
            savedVolume = savedVolume -1;
            if(savedVolume < 0) savedVolume = 0;
            binding.volumeSlider.setProgress(savedVolume);
            if(volumeStatusChangedListener != null) {
                volumeStatusChangedListener.volumeValueChanged(VolumeControl.this, savedVolume);
            }

        });
        binding.volumeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if(fromUser) {
                    if(volumeStatusChangedListener != null) {
                        setMute(false);
                        volumeStatusChangedListener.volumeValueChanged(VolumeControl.this, progress);
                    }
                    savedVolume = progress;
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        binding.volumeUp.setOnClickListener( v -> {
//            if(isMute()) {
//                binding.volumeSlider.setProgress(savedVolume);
//                setMute(false);
//            }
            savedVolume = savedVolume +1;
            if(savedVolume > binding.volumeSlider.getMax()) savedVolume = binding.volumeSlider.getMax();
            binding.volumeSlider.setProgress(savedVolume);
            if(volumeStatusChangedListener != null) {
                volumeStatusChangedListener.volumeValueChanged(VolumeControl.this, savedVolume);
            }

        });

        savedVolume = binding.volumeSlider.getProgress();
    }

    public void setMaxVolume(int max) {
        binding.volumeSlider.setMax(max);
    }

    public void setVolume(int volume) {
        binding.volumeSlider.setProgress(volume);
        savedVolume = volume;
    }

    public int getVolume() {
        return binding.volumeSlider.getProgress();
    }

    public void setMute(boolean mute) {
        volumeMute = mute;
    }

    public boolean isMute() {
        return volumeMute;
    }

}
