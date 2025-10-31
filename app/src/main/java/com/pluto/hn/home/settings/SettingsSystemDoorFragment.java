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
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.databinding.FragmentSettingsSystemDoorBinding;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemDoorFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemDoorFragment extends SettingsChildFragment  {

    private FragmentSettingsSystemDoorBinding binding;
    private boolean settingsChanged;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;
    public SettingsSystemDoorFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSystemDoorFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemDoorFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemDoorFragment fragment = new SettingsSystemDoorFragment(baseFragment);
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
        binding = FragmentSettingsSystemDoorBinding.inflate(inflater, container, false);
        binding.radioDoorOpenTime.setOnToggledListener( (view, tag) -> {
            Log.d("Door Open Time", tag + " seconds selected");
            settingsChanged = true;
        });
        binding.saveButton.setOnClickListener(this::saveSettings);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        int duration = (int)SettingsHelper.get(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 5);
        switch(duration) {
            case 1: binding.radioDoorOpenTime.setSelected("1"); break;
            case 3: binding.radioDoorOpenTime.setSelected("3"); break;
            case 5: default: binding.radioDoorOpenTime.setSelected("5"); break;
            case 10: binding.radioDoorOpenTime.setSelected("10"); break;
            case 15: binding.radioDoorOpenTime.setSelected("15"); break;
            case 30: binding.radioDoorOpenTime.setSelected("30"); break;
        }
    }

    private void saveSettings(View view) {
        showLoadingSpinner();
        String tag = binding.radioDoorOpenTime.getSelectedTag();
        switch(tag) {
            case "1": SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 1); break;
            case "3": SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 3); break;
            case "5": SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 5); break;
            case "10": SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 10); break;
            case "15": SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 15); break;
            case "30": SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 30); break;
        }
        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {

                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("door_open_time", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("door_open_time",callbackListener);
                }
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
            }
        }, 2000);

        settingsChanged = false;
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();

        try {
            if (result.getString("result").equals("true")) {
                UserNotifyDialog.newInstance("문열림 시간 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else {
                UserNotifyDialog.newInstance("문열림 시간 설정이 로비에 저장되었으나\n" +
                        "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
            }
            hideLoadingSpinner();
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("문열림 시간 설정을 중단하시겠습니까?\n" +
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
}