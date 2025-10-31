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
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.FragmentSettingsSoundBinding;
import com.pluto.hn.home.service.CallStackService;
import com.pluto.hn.home.session.RingtoneHandler;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSoundFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSoundFragment extends SettingsChildFragment implements Handler.Callback {

    private static final String TAG = "SoundSetting";
    private FragmentSettingsSoundBinding binding;
    private boolean settingsChanged;
    private MediaPlayer mediaPlayer;
    private AudioManager audioManager;
    private Handler handler;

    private final static int MSG_MUSIC_FORCE_STOP = 101;

    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;
    public SettingsSoundFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSoundFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSoundFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSoundFragment fragment = new SettingsSoundFragment(baseFragment);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {

        }
        handler = new Handler(Looper.getMainLooper(), this);
        audioManager = (AudioManager) requireContext().getSystemService(Context.AUDIO_SERVICE);
    }

    private final VolumeControl.OnVolumeStatusChangedListener volumeStatusChangedListener =
            new VolumeControl.OnVolumeStatusChangedListener() {
                @Override
                public void volumeMuteChanged(View view, boolean mute) {
                    stopPlayingNoDelay();
                    settingsChanged = true;
                }

                @Override
                public void volumeValueChanged(View view, int volume) {
                    stopPlayingNoDelay();
                    if(view == binding.volumeIncall) {
                        Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                        startPlaying(uri, AudioAttributes.USAGE_MEDIA, volume);
                    }
                    else if(view == binding.volumeRing) {
                        Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                        startPlaying(uri, AudioAttributes.USAGE_MEDIA, volume);
                    }
                    else if(view == binding.volumeNotification) {
                        Uri uri= RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                        startPlaying(uri, AudioAttributes.USAGE_MEDIA, volume);
                    }
                    else if(view == binding.volumeAdvertise) {
                        Uri uri= RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                        startPlaying(uri, AudioAttributes.USAGE_MEDIA, volume);
                    }
                    else if(view == binding.volumeButton) {
                        //SoundHelper.playKeySound(volume);
                        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION);
                        int adjusted = (int)(volume / 10.f * (float)max);
                        audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, adjusted, 0);
                        audioManager.playSoundEffect(AudioManager.FX_KEY_CLICK);
                    }
                    settingsChanged = true;
                }
            };

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentSettingsSoundBinding.inflate(inflater, container, false);
        binding.saveButton.setOnClickListener(this::saveSettings);
        binding.volumeIncall.setMaxVolume(10);
        binding.volumeIncall.setOnVolumeStatusChangedListener(volumeStatusChangedListener);
        binding.volumeRing.setMaxVolume(10);
        binding.volumeRing.setOnVolumeStatusChangedListener(volumeStatusChangedListener);
        binding.volumeNotification.setMaxVolume(10);
        binding.volumeNotification.setOnVolumeStatusChangedListener(volumeStatusChangedListener);
        binding.volumeButton.setMaxVolume(10);
        binding.volumeButton.setOnVolumeStatusChangedListener(volumeStatusChangedListener);
        binding.volumeAdvertise.setMaxVolume(10);
        binding.volumeAdvertise.setOnVolumeStatusChangedListener(volumeStatusChangedListener);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        int level = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME, 5);
        binding.volumeIncall.setVolume(level);
        level = (int)SettingsHelper.get(SettingsHelper.ADMIN__ALERT_VOLUME, 5);
        binding.volumeNotification.setVolume(level);
        level = (int)SettingsHelper.get(SettingsHelper.ADMIN__BUTTON_VOLUME, 5);
        binding.volumeButton.setVolume(level);
        level = (int)SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5);
        binding.volumeRing.setVolume(level);
        level = (int)SettingsHelper.get(SettingsHelper.ADMIN__ADS_VOLUME, 5);
        binding.volumeAdvertise.setVolume(level);
    }

    @Override
    public void onPause() {
        super.onPause();
        stopPlayingNoDelay();
    }

    private void saveSettings(View view) {
        showLoadingSpinner();

        stopPlayingNoDelay();
        int level = binding.volumeIncall.getVolume();
        SettingsHelper.set(SettingsHelper.ADMIN__CALL_VOLUME, level);

        level = binding.volumeNotification.getVolume();
        SettingsHelper.set(SettingsHelper.ADMIN__ALERT_VOLUME, level);

        level = binding.volumeButton.getVolume();
        SettingsHelper.set(SettingsHelper.ADMIN__BUTTON_VOLUME, level);

        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION);
        int adjusted = (int)(level / 10.f * (float)max);
        audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, adjusted, 0);

        Log.d(TAG, "notification volume = " + SettingsHelper.get(SettingsHelper.ADMIN__BUTTON_VOLUME, 5) + " => " + adjusted);

        level = binding.volumeRing.getVolume();
        SettingsHelper.set(SettingsHelper.ADMIN__RING_VOLUME, level);
        level = binding.volumeAdvertise.getVolume();
        SettingsHelper.set(SettingsHelper.ADMIN__ADS_VOLUME, level);



        if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
            callbackListener = this::onCallback;
            RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                    //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();

                    apiHelper.sendRegistrationInfoToServer("sound",callbackListener);
                }
            }, 2000);
        } else {

            UserNotifyDialog dialog = UserNotifyDialog.newInstance("소리 설정이\n"+
                    "정상적으로 저장 되었습니다.");
            dialog.show(getParentFragmentManager(), "settings_done");
        }

        settingsChanged = false;
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("소리 설정을 중단하시겠습니까?\n" +
                            "설정한 내용은 모두 삭제 됩니다.",
                    "중단 하기", "계속 하기",
                    (result -> {
                        if (result.equals("cancel")) {
                            baseFragment.showSettingsMenuView();
                        }
                    })).show(getParentFragmentManager(), "question_dialog");
            return;
        }
        baseFragment.showSettingsMenuView();
    }


    public void onCallback(JSONObject result) {
        //String result = object.toString();

        try {
            if (result.getString("result").equals("true")) {
                UserNotifyDialog.newInstance("소리 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else {
                UserNotifyDialog.newInstance("소리 설정이 로비에 저장되었으나\n" +
                        "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
            }
            hideLoadingSpinner();
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private synchronized void startPlaying(Uri uri, int attribute, int volume) {
        try {
            if(mediaPlayer == null) {
                mediaPlayer = new MediaPlayer();
            } else {
                try {
                    if (mediaPlayer.isPlaying()) {
                        Log.i(TAG, "ringtone player is already playing..");
                        return;
                    }
                } catch (IllegalStateException ignored) { /* if  internal player not been initialized */}
            }
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(attribute)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC) .build();

            mediaPlayer.reset();
            mediaPlayer.setDataSource(requireContext(), uri);
            mediaPlayer.setLooping(false);
            mediaPlayer.setAudioAttributes(audioAttributes);
            mediaPlayer.setVolume(volume / 10.f, volume / 10.f);
            mediaPlayer.setOnErrorListener((mp, what, extra) -> {
                Logger.e(TAG, "ringtone player error " + what + "," + extra);
                mediaPlayer.reset();
                return false;
            });
            mediaPlayer.setOnPreparedListener(MediaPlayer::start);
            mediaPlayer.setOnCompletionListener(MediaPlayer::stop);
            try {
                mediaPlayer.prepareAsync(); // use synced
                stopPlayingDelayed(2000); // stops 2 second later
            } catch (IllegalStateException ignore) {}
            //mediaPlayer.start();
            Log.i(TAG, "#################### music starts ###################");
        }
        catch (Exception e) {
            Log.e(TAG,"cannot handle ringtone");
        }
    }

    private void stopPlayingDelayed(int delay) {
        handler.removeMessages(MSG_MUSIC_FORCE_STOP);
        handler.sendEmptyMessageDelayed(MSG_MUSIC_FORCE_STOP, delay);
    }

    private void stopPlayingNoDelay() {
        handler.removeMessages(MSG_MUSIC_FORCE_STOP);
        stopPlaying();
    }

    private synchronized void stopPlaying() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
            } catch (IllegalStateException e) {
                Log.e(TAG, "MediaPlayer IllegalStateException");
            }
            Log.i(TAG, "#################### music stops ###################");
            mediaPlayer.reset();
            mediaPlayer.release();
            mediaPlayer = null;
        }

//        if (audioManager != null) {
//            audioManager.setStreamVolume(AudioManager.STREAM_SYSTEM,
//                    audioManager.getStreamMaxVolume(AudioManager.STREAM_SYSTEM), 0);
//        }
    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        if(msg.what == MSG_MUSIC_FORCE_STOP) {
            stopPlaying();
        }
        return false;
    }
}