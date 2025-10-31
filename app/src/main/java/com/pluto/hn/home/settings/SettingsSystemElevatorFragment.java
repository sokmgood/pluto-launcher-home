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

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.databinding.FragmentSettingsSystemElevatorBinding;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemElevatorFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemElevatorFragment extends SettingsChildFragment {

    private FragmentSettingsSystemElevatorBinding binding;
    private boolean settingsChanged;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;
    public SettingsSystemElevatorFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSystemElevatorFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemElevatorFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemElevatorFragment fragment = new SettingsSystemElevatorFragment(baseFragment);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentSettingsSystemElevatorBinding.inflate(inflater, container, false);
        binding.radioPassword.setOnToggledListener( (view, tag) -> {
            settingsChanged = true;
        });
        binding.radioOnCall.setOnToggledListener( (view, tag) -> {
            settingsChanged = true;
        });
        binding.radioBluetooth.setOnToggledListener( (view, tag) -> {
            settingsChanged = true;
        });
        binding.radioCard.setOnToggledListener((view, tag) -> {
            settingsChanged = true;
        });
        binding.radioQr.setOnToggledListener((view, tag) -> {
            settingsChanged = true;
        });
        binding.timeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if(fromUser) {
                    // do we have to change anything???
                    settingsChanged = true;
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        binding.minus.setOnClickListener( v -> {
            int progress = binding.timeSlider.getProgress();
            binding.timeSlider.setProgress(--progress);
            settingsChanged = true;
        });
        binding.plus.setOnClickListener( v -> {
            int progress = binding.timeSlider.getProgress();
            binding.timeSlider.setProgress(++progress);
            settingsChanged = true;
        });

        binding.saveButton.setOnClickListener(this::saveSettings);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        boolean radioPassword = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_PWD, true);
        binding.radioPassword.setSelected(radioPassword ? "pwd_on" : "pwd_off");
        boolean radioOnCall = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_ANS, true);
        binding.radioOnCall.setSelected(radioOnCall ? "call_on" : "call_off");
        boolean radioBluetooth = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_BT, true);
        binding.radioBluetooth.setSelected(radioBluetooth ? "bt_on" : "bt_off");
        boolean radioCard = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_CARD, true);
        binding.radioCard.setSelected(radioCard ? "card_on" : "card_off");
        boolean radioQr = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_QR, true);
        binding.radioQr.setSelected(radioQr ? "qr_on" : "qr_off");

        binding.timeSlider.setMax(10);
        int delayTime = (int)SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_DELAY_TIME, 3);;
        binding.timeSlider.setProgress(delayTime);
    }

    private void saveSettings(View view) {
        showLoadingSpinner();
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_PWD,
                binding.radioPassword.getSelectedTag().equals("pwd_on"));
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_ANS,
                binding.radioOnCall.getSelectedTag().equals("call_on"));
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_BT,
                binding.radioBluetooth.getSelectedTag().equals("bt_on"));
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_CARD,
                binding.radioCard.getSelectedTag().equals("card_on"));
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_QR,
                binding.radioQr.getSelectedTag().equals("qr_on"));
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_DELAY_TIME,
                binding.timeSlider.getProgress());


        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("elevator", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("elevator",callbackListener);
                }

            }
        }, 2000);


        settingsChanged = false;
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("엘리베이터 호출 설정을\n" +
                            "중단하시겠습니까?\n" +
                            "설정한 내용은 모두 삭제 됩니다.",
                    "중단 하기", "계속 하기",
                    (result -> {
                        if (result.equals("cancel")) {
                            baseFragment.showSystemSettingsView(true);
                        }
                    })).show(getParentFragmentManager(), "question_dialog");
            return;
        }
        baseFragment.showSystemSettingsView(true);
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();


        try {

            if (result.getString("result").equals("true")) {
                UserNotifyDialog.newInstance("엘리베이터 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else {
                UserNotifyDialog.newInstance("엘리베이터 설정이 로비에 저장되었으나\n" +
                        "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
            }
            hideLoadingSpinner();
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }
}