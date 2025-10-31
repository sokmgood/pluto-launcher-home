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


package com.pluto.hn.home.session;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;

import android.os.Vibrator;
import android.util.Log;


import com.pluto.hn.home.commonlib.utils.Logger;


public class RingtoneHandler {
    
    private static final String TAG = RingtoneHandler.class.getSimpleName();
    private static final int DELAY_RINGTONE_REPEAT = 100;
    
    private Context context;
    
    private AudioAttributes audioAttributes;
    private AudioManager audioManager;
    private Vibrator vibrator;
    private int audioStream = -1;

    private MediaPlayer ringtonePlayer;
    private String ringTone;
    private int ringToneVolume;
    
    private MediaPlayer ringBackTonePlayer;
    private boolean ringBackPlay;
    private int ringBackVolume;

    public RingtoneHandler(Context context) {
        this.context = context;
        audioManager = (AudioManager)context. getSystemService(Context.AUDIO_SERVICE);
        vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }

    public void onStart() {
        stopRingBackTone();
        stopRingTone();
    }

    public void onStop() {
        stopRingBackTone();
        stopRingTone();
    }
    
    public void requestAudioFocus(int stream){
        if (audioStream != stream) {
            int res = audioManager.requestAudioFocus(null, stream, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE);
            Logger.d(TAG, "Audio focus requested: " + (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED ? "Granted" : "Denied"));
            if (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                audioStream = stream;
            }
        }
    }
    
    public synchronized void stopRingBackTone() {
        ringBackPlay = false;
        if (ringBackTonePlayer == null) return;
        if (ringBackTonePlayer.isPlaying())
            ringBackTonePlayer.stop();
        else {
            ringBackTonePlayer.release();
            ringBackTonePlayer = null;
        }
    }


    public synchronized void playRingTone(AssetFileDescriptor afd, int volume) {
        try {
            if(ringtonePlayer == null) {
                ringtonePlayer = new MediaPlayer();
                audioAttributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC) .build();
            } else {
                try {
                    if (ringtonePlayer.isPlaying()) {
                        Log.i(TAG, "ringtone player is already playing..");
                        return;
                    }
                } catch (IllegalStateException ignored) { /* if  internal player not been initialized */}
            }

            ringtonePlayer.reset();
            
            ringtonePlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            ringtonePlayer.setLooping(true);
            ringtonePlayer.setAudioAttributes(audioAttributes);
            ringtonePlayer.setVolume(volume / 10.f, volume / 10.f);
            ringtonePlayer.setOnErrorListener((mp, what, extra) -> {
                Logger.e(TAG, "ringtone player error " + what + "," + extra);
                ringtonePlayer.reset();
                return false;
            });
            ringtonePlayer.prepare(); // use synced
            ringtonePlayer.start();
            Log.i(TAG, "#################### ringtone starts ###################");
        }
        catch (Exception e) {
            e.printStackTrace();
            Logger.e(TAG,"cannot handle ringtone");
        }
    }

    public synchronized void stopRingTone() {
        if (ringtonePlayer != null) {
            try {
                if (ringtonePlayer.isPlaying()) {
                    ringtonePlayer.stop();
                }
            } catch (IllegalStateException e) {
                Logger.e(TAG, "MediaPlayer IllegalStateException");
            }
            Log.i(TAG, "#################### ringtone stops ###################");
            ringtonePlayer.reset();
            ringtonePlayer.release();
            ringtonePlayer = null;
        }

//        if (audioManager != null) {
//            audioManager.setStreamVolume(AudioManager.STREAM_SYSTEM,
//                    audioManager.getStreamMaxVolume(AudioManager.STREAM_SYSTEM), 0);
//        }
    }

    public void setRingToneVolume(int volume) {
        if(ringtonePlayer != null && ringtonePlayer.isPlaying()) {
            ringtonePlayer.setVolume(volume/10.f, volume/10.f);
        }
    }

    public void setRingBackToneVolume(int volume) {
        if(ringBackTonePlayer != null && ringBackTonePlayer.isPlaying()) {
            ringBackTonePlayer.setVolume(volume/10.f, volume/10.f);
        }
    }
}
