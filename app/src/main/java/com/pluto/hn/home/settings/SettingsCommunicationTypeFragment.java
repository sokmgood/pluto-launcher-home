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
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.fragment.app.Fragment;

import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.databinding.FragmentSettingsCommunicationtypeBinding;
import com.pluto.hn.home.databinding.FragmentSettingsUsageBinding;

import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsCommunicationTypeFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsCommunicationTypeFragment extends SettingsChildFragment {

    private static final String TAG = SettingsCommunicationTypeFragment.class.getSimpleName();
    private FragmentSettingsCommunicationtypeBinding binding;
    private boolean settingChanged;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;

    public SettingsCommunicationTypeFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsUsageFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsCommunicationTypeFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsCommunicationTypeFragment fragment = new SettingsCommunicationTypeFragment(baseFragment);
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
        binding = FragmentSettingsCommunicationtypeBinding.inflate(inflater, container, false);
        // Inflate the layout for this fragment
        binding.commucationGroup.setOnToggledListener((view, tag) -> {
            Log.d(TAG, "usage setting changed = " + tag);
            settingChanged = true;
        });

        binding.saveButton.setOnClickListener(this::saveSettings);

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        binding.commucationGroup.setSelected(SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_COMMUNICATION_TYPE, "cloud").toString());
    }

    private void saveSettings(View view) {
        String grp1Selection = binding.commucationGroup.getSelectedTag();

        showLoadingSpinner();
        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_COMMUNICATION_TYPE,
                grp1Selection);

        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("usage", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("usage",callbackListener);
                }

            }
        }, 2000);


        settingChanged = false;
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();

        if (result.optString("result").equals("true")) {
            UserNotifyDialog.newInstance("로비 통신방식 설정이 정상적으로\n" +
                    " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
        } else {
            UserNotifyDialog.newInstance("로비 통신방식 로비에 저장되었으나\n" +
                    "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요.").show(getParentFragmentManager(), "settings_done");
        }
        hideLoadingSpinner();
    }
        @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingChanged) {
            UserQuestionDialog.build("로비 통신방식 설정을 중단하시겠습니까?\n" +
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
}