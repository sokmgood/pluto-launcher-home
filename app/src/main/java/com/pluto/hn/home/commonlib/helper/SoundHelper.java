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
package com.pluto.hn.home.commonlib.helper;

import static java.lang.annotation.RetentionPolicy.SOURCE;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.IBinder;
import android.os.RemoteException;
import android.provider.MediaStore;
import android.util.Log;

import androidx.annotation.IntDef;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RawRes;

import com.pluto.hn.home.IAudioService;
import com.pluto.hn.home.IAudioServiceCallback;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.service.CallStackService;

import java.lang.annotation.Retention;
import java.lang.ref.WeakReference;

public class SoundHelper extends ServiceClient {


    private static final String TAG = SoundHelper.class.getSimpleName();

    public static final String SERVICE_CLASS_NAME = SERVICE_PACKAGE_NAME + ".service.AudioService";
    public static final String ACTION_AUDIO_CONFIG_CHANGED = "vendor.support.device.AUDIO_CONFIG_CHANGED";
    public static final String AUDIO_CONNECTION_STATUS_CHANGED = TAG + ".CONNECTION_STATUS_CHANGED";
    public static final String AUDIO_SERVICE_NAME = IAudioService.class.getName();

    public static final int DOOR_MIX = 0x101F;
    public static final int SPEAKER_CTRL = 0x1019;
    public static final int DOOR_TX = 0x1012;
    public static final int DOOR_RX = 0x100f;
    public static final int PSTN_RX = 0x1021; // not used ???
    public static final int DAC_LEFT = 0x100d;
    public static final int DAC_RIGHT = 0x100e;
    public static final int MIC_CTRL = 0x1015;

    public static int MIC_MUTE_VALUE = 0xb6;

    private int doorPhoneMicVolume;
    private IAudioService mAudioService = null;
    private static WeakReference<SoundHelper> sInstance = null;

    private final ServiceConnection mAudioServiceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            mAudioService = IAudioService.Stub.asInterface(service);
            Logger.d(TAG, "--------------- service connected ---------------");
            sendConnectionEvent(AUDIO_CONNECTION_STATUS_CHANGED, true);
            try {
                mAudioService.registerCallback(audioServiceCallback);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            Logger.d(TAG, "--------------- service disconnected ---------------");
            mAudioService = null;
            sendConnectionEvent(AUDIO_CONNECTION_STATUS_CHANGED, false);
            reconnect(1000);
        }
    };

    private final IAudioServiceCallback audioServiceCallback = new IAudioServiceCallback.Stub() {
        @Override
        public void onPathChanged(int paramIndex) {
            Intent intent = new Intent(ACTION_AUDIO_CONFIG_CHANGED);
            intent.putExtra("pathIndex", paramIndex);
            localBroadcastManager.sendBroadcast(intent);
        }
    };

    /**
     * Please use getInstance(Context context) instead..
     * @return Instance of Preference
     */
    @Nullable
    public static SoundHelper getInstance() {
        if(sInstance == null) return null;
        return sInstance.get();
    }

    @NonNull
    public static SoundHelper getInstance(Context context) {
        if(sInstance == null) {
            return create(context);
        }
        return sInstance.get();
    }

    public static SoundHelper create(Context context) {
        if(sInstance == null) {
            SoundHelper instance = new SoundHelper(context);
            sInstance = new WeakReference<>(instance);
            // Max System Volume
            AudioManager audioManager = (AudioManager)context. getSystemService(Context.AUDIO_SERVICE);
            int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_SYSTEM);
            audioManager.setStreamVolume(AudioManager.STREAM_SYSTEM, maxVolume, 0);
        }
        return sInstance.get();
    }

    private SoundHelper(Context context) {
        super(context, SERVICE_CLASS_NAME);
        connectionHandler.post(connectServiceTask);
    }

    @Override
    public boolean isConnected() {
        return (mAudioService != null);
    }

    @Override
    public void connectService() {
        Logger.d(TAG, "--------------- connecting ---------------");
        Intent intent = new Intent();
        intent.setClassName(SERVICE_PACKAGE_NAME, SERVICE_CLASS_NAME);
        intent.setAction(IAudioService.class.getCanonicalName());
        context.bindService(intent, mAudioServiceConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    public void disconnectService() {
        connectionHandler.removeCallbacksAndMessages(null);
        try {
            if(mAudioService != null) {
                mAudioService.unregisterCallback(audioServiceCallback);
                // Service not registered error can occur
                context.unbindService(mAudioServiceConnection);
            }
        }
        catch(RemoteException|IllegalArgumentException ignored) {
            //e.printStackTrace();
        }
    }

    private static boolean isServiceDisconnected() {
        if(sInstance == null || sInstance.get()==null) {
            Logger.e(TAG, "instance not created yet");
            return true;
        }
        if(sInstance.get().mAudioService == null) {
            Logger.e(TAG, "service connection not established yet");
            sInstance.get().reconnect(500);
            return true;
        }
        return false;
    }

    public static void setConfiguration(int configuration) {
        if (isServiceDisconnected()) {
            return;
        }
        try {

            IAudioService audioService = sInstance.get().mAudioService;
            switch (configuration) {
                case IAudioService.CONFIG_NONE:
                case IAudioService.CONFIG_INIT:
                case IAudioService.CONFIG_NORMAL:
                    audioService.setConfiguration(IAudioService.CONFIG_NORMAL);
                    break;
                case IAudioService.CONFIG_DOOR1:
                case IAudioService.CONFIG_DOOR2:
                case IAudioService.CONFIG_VOIP_SUB:
                case IAudioService.CONFIG_RECORD:
                case IAudioService.CONFIG_VOIP:
                case IAudioService.CONFIG_PSTN_CALL:
                case IAudioService.CONFIG_PSTN_DTMF:
                case IAudioService.CONFIG_DOOR_MELODY_ON:
                case IAudioService.CONFIG_DOOR_MELODY_OFF:
                case IAudioService.CONFIG_DOOR_TRANSFER:
                case IAudioService.CONFIG_HANDSET_ON:
                case IAudioService.CONFIG_HANDSET_OFF:
                case IAudioService.CONFIG_DOOR1_SUB:
                case IAudioService.CONFIG_DOOR2_SUB:
                    audioService.setConfiguration(configuration);
                    break;
            }
        }
        catch(RemoteException ex) {
            ex.printStackTrace();
        }
    }

    public static void setBridge(int audioBridge) {
        if (isServiceDisconnected()) {
            return;
        }
        try {
            IAudioService audioService = sInstance.get().mAudioService;
            if (audioService != null) {
                switch (audioBridge) {
                    case IAudioService.BRIDGE_UNKNOWN:
                        break;
                    case IAudioService.BRIDGE_SPK_ONLY:
                    case IAudioService.BRIDGE_SPK_DOOR1:
                    case IAudioService.BRIDGE_SPK_DOOR2:
                    case IAudioService.BRIDGE_SPK_SUB:
                    case IAudioService.BRIDGE_DOOR1_SUB:
                    case IAudioService.BRIDGE_DOOR2_SUB:
                    case IAudioService.BRIDGE_DOOR1_MEL:
                    case IAudioService.BRIDGE_DOOR2_MEL:
                    default:
                        audioService.setBridge(audioBridge);
                        break;
                }
                //audioService.getBridgeIndex();
            }
        }
        catch(RemoteException ex) {
            ex.printStackTrace();
        }
    }

    public static void setSpeakerOn() {
        if (isServiceDisconnected()) {
            return;
        }
//        try {
//            sInstance.get().mAudioService.writeReg(SPEAKER_CTRL, 0x00);
//        }
//        catch(RemoteException e) {
//            e.printStackTrace();
//        }
    }

    public static void setSpeakerOff() {
        if (isServiceDisconnected()) {
            return;
        }
//        try {
//            sInstance.get().mAudioService.writeReg(SPEAKER_CTRL, 0x04);
//        }
//        catch(RemoteException e) {
//            e.printStackTrace();
//        }
    }

    public static void setSpkVolume(int volume) {
        if (isServiceDisconnected()) {
            return;
        }
        try {
            sInstance.get().mAudioService.writeReg(SPEAKER_CTRL, volume);
        }
        catch(RemoteException e) {
            e.printStackTrace();
        }
    }

    public static int getSpkVolume() {
        if (isServiceDisconnected()) {
            return 0;
        }
        try {
           return sInstance.get().mAudioService.readReg(SPEAKER_CTRL);
        }
        catch(RemoteException ex) {
            ex.printStackTrace();
        }
        return 0;
    }

    public static int getSpkVolForDoor() {
        if (isServiceDisconnected()) {
            return 0;
        }
        try {
            return sInstance.get().mAudioService.readReg(DOOR_MIX);
        }
        catch(RemoteException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public static int setSpkVolForDoor(int value) {
        if (isServiceDisconnected()) {
            return 0;
        }

        try {
            return sInstance.get().mAudioService.writeReg(DOOR_MIX, value);
        }
        catch(RemoteException ex) {
            ex.printStackTrace();
        }
        return -1;
    }

    public static int setSpkVolForPSTN(int value) {
        if (isServiceDisconnected()) {
            return 0;
        }

        try {
            return sInstance.get().mAudioService.writeReg(PSTN_RX, value);
        }
        catch(RemoteException ex) {
            ex.printStackTrace();
        }
        return -1;
    }

    public static int getSpkVolForPSTN() {
        if (isServiceDisconnected()) {
            return 0;
        }

        try {
            return sInstance.get().mAudioService.readReg(PSTN_RX);
        }
        catch(RemoteException e) {
            e.printStackTrace();
        }
        return -1;
    }

    /**
     * Mic Mute control
     * @param mute true for enabling mute.
     */
    public static void setMicMuteForDoor(boolean mute) {
        if (isServiceDisconnected()) {
            return;
        }

        if(mute) {
            try {
                int value = sInstance.get().mAudioService.readReg(MIC_CTRL);
                if (value != MIC_MUTE_VALUE) {
                    sInstance.get().doorPhoneMicVolume = value;
                }
                sInstance.get().mAudioService.writeReg(MIC_CTRL, MIC_MUTE_VALUE);
            }
            catch (RemoteException ex) {
                ex.printStackTrace();
            }
        }
        else {
            try {
                int value = sInstance.get().mAudioService.readReg(MIC_CTRL);
                if (value == MIC_MUTE_VALUE) {
                    sInstance.get().mAudioService.writeReg(MIC_CTRL,
                            sInstance.get().doorPhoneMicVolume);
                }
            }
            catch (RemoteException ex) {
                ex.printStackTrace();
            }

        }
    }

    public static int setMicVolForDoor(int value) {
        return 0;
    }


    public static void playKeySound() {
        if(sInstance != null) {
            Context context = sInstance.get().context;
            AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            int volume = (int) SettingsHelper.get(SettingsHelper.ADMIN__BUTTON_VOLUME, 5);
            audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, volume/10.f);
        }
    }

    public static void playKeySound(int volume) {
        if(sInstance != null) {
            Context context = sInstance.get().context;
            AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK, volume/10.f);
        }
    }

    @Retention(SOURCE)
    @IntDef({VOICE_EMERGENCY_ALERT,
            VOICE_DOOR_OPENING,
            VOICE_PARCEL_ARRIVED,
            VOICE_CARD_CHECK, VOICE_BARCODE_RECOG,VOICE_PASSWORD_CHECK, VOICE_CALLING,
            VOICE_CALL_DISCONNETED,VOICE_CALLING_GUARD,VOICE_WALLPAD_CALL})
    public @interface VoiceRes {}
    public static final int VOICE_EMERGENCY_ALERT = 0;
    public static final int VOICE_DOOR_OPENING = 1;
    public static final int VOICE_PARCEL_ARRIVED = 2;
    public static final int VOICE_BARCODE_RECOG = 3;
    public static final int VOICE_CARD_CHECK = 4;
    public static final int VOICE_PASSWORD_CHECK = 5;
    public static final int VOICE_CALLING = 6;
    public static final int VOICE_CALL_DISCONNETED = 7;
    public static final int VOICE_CALLING_GUARD = 8;
    public static final int VOICE_WALLPAD_CALL = 9;

    public static void voicePlayer(@NonNull Context context, @VoiceRes int voiceRes, boolean repeat) {
        voicePlayer(context, voiceRes, repeat, false);
    }

    public static void voicePlayer(@NonNull Context context, @VoiceRes int voiceRes, boolean repeat, boolean emergency) {
        @RawRes int rawIndex = 0;
        switch(voiceRes) {
            case VOICE_EMERGENCY_ALERT:
                rawIndex = R.raw.audio_0_emergency_alert;
                break;
            case VOICE_DOOR_OPENING:
                rawIndex = R.raw.audio_1_door_opening;
                break;
            case VOICE_PASSWORD_CHECK:
                rawIndex = R.raw.audio_2_password_check;
                break;
            case VOICE_BARCODE_RECOG:
                rawIndex = R.raw.audio_7_bar_code_recognized;
                break;
            case VOICE_CARD_CHECK:
                rawIndex = R.raw.audio_3_card_check;
                break;
            case VOICE_WALLPAD_CALL:
                rawIndex = R.raw.audio_4_wallpad_call;
                break;
            case VOICE_CALLING:
                rawIndex = R.raw.audio_10_calling;
                break;
            case VOICE_CALLING_GUARD:
                rawIndex = R.raw.audio_5_guard_call;
                break;
            case VOICE_CALL_DISCONNETED:
                rawIndex = R.raw.audio_8_call_disconnected;
                break;
            case VOICE_PARCEL_ARRIVED:
                rawIndex = R.raw.audio_9_keeping_your_parcel;
                break;
        }

        if(rawIndex != 0) {
            int volume = 5;
            try {
                volume = (int) SettingsHelper.get(SettingsHelper.ADMIN__ALERT_VOLUME, 5);
            } catch(Exception e) {
                SettingsHelper.set(SettingsHelper.ADMIN__ALERT_VOLUME, 5);
            }
            MediaPlayer mediaPlayer = MediaPlayer.create(context, rawIndex);
            AudioManager audioManager = (AudioManager)context. getSystemService(Context.AUDIO_SERVICE);
            final int previousAudioMode = audioManager.getMode();
            audioManager.setMode(AudioManager.MODE_NORMAL);
            int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            if (emergency) {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0);
                mediaPlayer.setVolume(1.0f, 1.0f);
            } else {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume/2, 0);
                mediaPlayer.setVolume(volume / 10.f, volume / 10.f);
            }
            mediaPlayer.setLooping(repeat);
            mediaPlayer.setOnPreparedListener(MediaPlayer::start);
            mediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    mp.release();
                    if(CallStackService.getAudioMode() != AudioManager.MODE_NORMAL) {
                        audioManager.setMode(previousAudioMode);
                    }
                }
            });
            mediaPlayer.setOnInfoListener((mp, what, extra) -> {
                Log.e(TAG, "media player info - " + what);
                return false;
            });
            try {
                Log.e(TAG, "playing sound ------ " + rawIndex);
                mediaPlayer.prepareAsync();
            } catch (IllegalStateException ignore) {
                // this is happening.. but still playing ok
            }
        }
    }

}
