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
import com.pluto.hn.home.databinding.FragmentSettingsSystemSleepTimeBinding;

import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemSleepTimeFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemSleepTimeFragment extends SettingsChildFragment  {

    private FragmentSettingsSystemSleepTimeBinding binding;
    private boolean settingsChanged;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;

    public SettingsSystemSleepTimeFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSystemSleepTimeFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemSleepTimeFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemSleepTimeFragment fragment = new SettingsSystemSleepTimeFragment(baseFragment);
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
    public void onResume() {
        super.onResume();
        int sleepTime = (int) SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 30);
        Log.d("Sleep Time onResume", "sleep time selected -> " + sleepTime);
        switch(sleepTime) {
            case 15000:
                binding.toggleGroup.setSelected("15");
                break;
            case 30000:
                binding.toggleGroup.setSelected("30");
                break;
            case 60000:
                binding.toggleGroup.setSelected("60");
                break;
            case 180000:default:
                binding.toggleGroup.setSelected("180");
                break;
            case 300000:
                binding.toggleGroup.setSelected("300");
                break;
            case 0:
                binding.toggleGroup.setSelected("0");
                break;
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentSettingsSystemSleepTimeBinding.inflate(inflater, container, false);
        binding.toggleGroup.setOnToggledListener( (view, tag) -> {
            Log.d("Sleep Time", "sleep time selected -> " + tag);
            settingsChanged = true;
        });
        binding.saveButton.setOnClickListener(this::saveSettings);
        return binding.getRoot();
    }

    private void saveSettings(View view) {
        showLoadingSpinner();
        String grp1Selection = binding.toggleGroup.getSelectedTag();
        Log.d("Sleep Time", "sleep time selected -> " + grp1Selection);
        switch(grp1Selection) {
            case "15": SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 15000); break;
            case "30": SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 30000); break;
            case "60": SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 60000); break;
            case "180": SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 180000); break;
            case "300": SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 300000); break;
            case "0": SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 0); break;
        }
        Log.d("Sleep Time", "sleep time selected -> " + SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 0));


        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("sleep", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("sleep",callbackListener);
                }

            }
        }, 1000);
        hideLoadingSpinner();

        settingsChanged = false;
    }
    public void onCallback(JSONObject result) {
        //String result = object.toString();  

        if (result.optString("result").equals("true")) {
            UserNotifyDialog.newInstance("SLEEP 시간 설정이 정상적으로\n" +
                    " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
        } else {
            UserNotifyDialog.newInstance("SLEEP 시간 설정이 로비에 저장되었으나\n" +
                    "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
        }
        hideLoadingSpinner();
    }
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("SLEEP 시간 설정을\n" +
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
}