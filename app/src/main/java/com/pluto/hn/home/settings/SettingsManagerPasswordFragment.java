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

import static android.app.Activity.RESULT_CANCELED;
import static android.app.Activity.RESULT_OK;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.DhcpInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;

import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.utils.IpConfigure;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsNetworkBinding;
import com.pluto.hn.home.databinding.FragmentSettingsPwdCommonBinding;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Locale;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsManagerPasswordFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsManagerPasswordFragment extends SettingsChildFragment {

    private static final String TAG = "ManagerPassword";
    private FragmentSettingsPwdCommonBinding binding;
    private boolean settingsChanged;
    private final InputFilter[] textFilter = new InputFilter[1];
    RestFulApiRequestHelper. OnApiCallResultListener callbackListener;

    public SettingsManagerPasswordFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsNetworkFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsManagerPasswordFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsManagerPasswordFragment fragment = new SettingsManagerPasswordFragment(baseFragment);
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
        binding = FragmentSettingsPwdCommonBinding.inflate(inflater, container, false);
        textFilter[0] = (source, start, end, dest, dstart, dend) -> {
            Log.d(TAG, source + ", " + dest);
            settingsChanged = true;
            return source;
        };
        binding.labelName2.setVisibility(View.GONE);
        binding.unitNumber.setVisibility(View.GONE);
        String prePwd = (String) SettingsHelper.get(SettingsHelper.ADMIN__MANAGER_PASSWORD, "0000");

        binding.pwdNew2.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                String pwdNew = binding.pwdNew.getText().toString();
                if( !pwdNew.equals(s.toString())) {
                    binding.prevPwdVerfiy2.setText("비밀번호가 일치하지 않습니다");
                    binding.prevPwdVerfiy2.setTextColor(Color.parseColor("#FF5E5E"));
                } else {
                    binding.prevPwdVerfiy2.setText("비밀번호가 일치 합니다");
                    binding.prevPwdVerfiy2.setTextColor(Color.parseColor("#42d8af"));
                }
            }
        });

        binding.pwdNew.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                if( s.length() < 4 ) {
                    binding.prevPwdVerfiy.setText("비밀번호는 4자리 이상이어야 합니다");
                    binding.prevPwdVerfiy.setTextColor(Color.parseColor("#FF5E5E"));
                } else {
                    binding.prevPwdVerfiy.setText("");
                }
            }
        });

        binding.saveButton.setOnClickListener( v -> {
            saveSettings();
            settingsChanged = false;
        });


        hideKeyboardOnFocus(binding.mainLayout);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        String prePwd = (String) SettingsHelper.get(SettingsHelper.ADMIN__MANAGER_PASSWORD, "0000");
        // rewrite the flag that's been changed by text filters
        settingsChanged = false;

    }
    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        hideKeyboardThen(() -> {
            if (settingsChanged) {
                UserQuestionDialog.build(" 설정을 중단하시겠습니까?\n" +
                                "작성된 내용은 모두 삭제 됩니다.",
                        "중단 하기", "계속 하기",
                        (result -> {
                            if (result.equals("cancel")) {
                                baseFragment.showSettingsMenuView();
                            }
                        })).show(getParentFragmentManager(), "question_dialog");
            } else {
                baseFragment.showPasswordAndRfCardSettingsView();
            }
        });
    }

    private void hideKeyboardOnFocus(View view) {
        if(view instanceof ViewGroup) {
            int childCnt = ((ViewGroup)view).getChildCount();
            for(int i=0; i<childCnt; i++) {
                View childView = ((ViewGroup)view).getChildAt(i);
                if(childView instanceof ViewGroup) {
                    hideKeyboardOnFocus(childView);
                }
                else if(!(childView instanceof AppCompatEditText)) {
                    registerTouchListener(view);
                }
            }
        } else {
            registerTouchListener(view);
        }
    }

    private void registerTouchListener(View view) {
        view.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
                return false;
            }
        });
    }

    private void saveSettings() {
        String newPwd = String.valueOf(binding.pwdNew.getText());
        String newPwd2 = String.valueOf(binding.pwdNew2.getText());

        if(newPwd.length() < 4 ) {
            UserNotifyDialog.newInstance("비밀번호는 4자리 이상이어야 합니다.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        if(newPwd.isEmpty()) {
            UserNotifyDialog.newInstance("비밀번호를 입력해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }

        if(!newPwd.equals(newPwd2)) {
            UserNotifyDialog.newInstance("비밀번호를 다시 확인해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }
        showLoadingSpinner();
        SettingsHelper.set(SettingsHelper.ADMIN__MANAGER_OLD_PASSWORD,SettingsHelper.get(SettingsHelper.ADMIN__MANAGER_PASSWORD,"0000"));
        SettingsHelper.set(SettingsHelper.ADMIN__MANAGER_PASSWORD, newPwd);


        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResultListener) this::onCallback);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("managerPwd", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("managerPwd",callbackListener);
                }
            }
        }, 2000);


        settingsChanged = false;
    }

    public boolean isSettingsChanged() {
        return settingsChanged;
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();

        try {
            if (result.getString("result").equals("true")) {
                UserNotifyDialog.newInstance("관리자비밀번호 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else  {
                String reason = result.getString("reason");
                if(reason == null || reason.isEmpty()) reason = "네트워크 점검 필요";
                UserNotifyDialog.newInstance("관리자비밀번호 설정이\n 로비에 저장 되었으나\n" +
                        " 서버에는 저장되지 않았습니다.\n사유- "+reason).show(getParentFragmentManager(), "settings_fail");
            }
            hideLoadingSpinner();
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }


}