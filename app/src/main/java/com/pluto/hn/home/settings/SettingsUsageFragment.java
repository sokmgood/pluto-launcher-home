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

import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.model.BleData;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsUsageBinding;
import com.pluto.hn.home.service.BLEService;

import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsUsageFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsUsageFragment extends SettingsChildFragment implements Handler.Callback {

    private static final String TAG = SettingsUsageFragment.class.getSimpleName();
    private FragmentSettingsUsageBinding binding;
    private boolean settingChanged;
    private AlertDialog loadingDialog;
    private BLEService bleService;
    private static final int MSG_BLE_AUTH_ON = 100;
    private static final int MSG_BLE_AUTH_OFF = 200;
    private boolean isServiceBound = false;
    private boolean isBleUsed = true;
    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;

    private static final int BLE_CALLBACK_TIMEOUT_MS = 3000;
    private enum BleOp { AUTH_ON, AUTH_OFF, NONE }
    private BleOp expectedOp = BleOp.NONE;
    private Runnable bleCallbackTimeoutTask;

    public SettingsUsageFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    private final ServiceConnection bleConnection = new ServiceConnection() {

        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            BLEService.LocalBinder localBinder = (BLEService.LocalBinder) service;
            bleService = localBinder.getService();

            Logger.d(TAG, "--------------- ble service connected ---------------");
            isServiceBound = true;
            bleService.setCallback(new BLEService.DataCallback() {
                @Override
                public void onDataProcessed(String resultCommand, String result) {
                    cancelBleCallbackWatchdog(); // ★ 타임아웃 해제
                    hideLoadingSpinner();

                    // 결과 파싱
                    final boolean isOn  = "SettingON".equals(resultCommand);
                    final boolean isOff = "SettingOFF".equals(resultCommand);

                    // ★ 의도와 결과 검증
                    boolean mismatch = false;
                    if (expectedOp == BleOp.AUTH_ON && !isOn)  mismatch = true;
                    if (expectedOp == BleOp.AUTH_OFF && !isOff) mismatch = true;

                    if (mismatch) {
                        UserNotifyDialog.newInstance(
                                "요청한 동작과 다른 응답이 수신되었습니다.\n" +
                                        "요청: " + expectedOp + ", 응답: " + resultCommand
                        ).show(getParentFragmentManager(), "ble_mismatch");
                    }
                    expectedOp = BleOp.NONE;

                    Log.d(TAG, "BLE resultCommand=" + resultCommand);

                    if (isOn) {
                        UserNotifyDialog.newInstance("블루투스 인증이 \n켜졌습니다.")
                                .show(getParentFragmentManager(), "settings");
                        handler.sendMessage(handler.obtainMessage(MSG_BLE_AUTH_ON));

                    } else if (isOff) {
                        UserNotifyDialog.newInstance("블루투스 인증이 \n꺼졌습니다.")
                                .show(getParentFragmentManager(), "settings");
                        handler.sendMessage(handler.obtainMessage(MSG_BLE_AUTH_OFF));

                    } else {
                        // 알 수 없는 커맨드 대응(선택)
                        UserNotifyDialog.newInstance(
                                "알 수 없는 응답을 수신했습니다: " + resultCommand
                        ).show(getParentFragmentManager(), "settings_unknown");
                    }

                }

                @Override
                public void onError(String errorMessage) {
                    loadingDialog.dismiss();
                    UserNotifyDialog.newInstance("블루투스 모듈의 통신정보가 로비에 저장되었으나\n" +
                            "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_fail");
                }
            });


        }

        @Override
        public void onServiceDisconnected(ComponentName name) {

            cancelBleCallbackWatchdog();
            expectedOp = BleOp.NONE;
            bleService = null;
            isServiceBound = false;

            Logger.d(TAG, "--------------- ble service disconnected ---------------");
        }
    };

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsUsageFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsUsageFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsUsageFragment fragment = new SettingsUsageFragment(baseFragment);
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
        binding = FragmentSettingsUsageBinding.inflate(inflater, container, false);
        // Inflate the layout for this fragment
        binding.usageGroup1.setOnToggledListener((view, tag) -> {
            Log.d(TAG, "usage setting changed = " + tag);
            settingChanged = true;
        });
        binding.usageGroup2.setOnToggledListener((view, tag) -> {
            Log.d(TAG, "network setting changed = " + tag);
            settingChanged = true;
        });
        binding.usageGroup3.setOnToggledListener((view, tag) -> {
            showLoadingSpinner();
            if( tag.equals("bluetooth_on") ) {
                if( !isBleUsed ) {
                    requestBleAuthOn();
                    isBleUsed = true;
                    Logger.d(TAG, "블루투스 설정 켜기 요청 전송");
                    BleData bleData = new BleData();
                    bleData.reset("0");
                    bleService.sendCommand(bleData,"U");
                }

            } else {
                if( isBleUsed ) {
                    requestBleAuthOff();
                    isBleUsed = false;
                    Logger.d(TAG, "블루투스 설정 끄기 요청 전송");
                    BleData bleData = new BleData();
                    bleData.reset("0");
                    bleService.sendCommand(bleData,"u");
                }
            }
            Log.d(TAG, "bluetooth setting changed = " + tag);
            settingChanged = true;
        });
        binding.usageGroup4.setOnToggledListener((view, tag) -> {
            Log.d(TAG, "QR setting changed = " + tag);
            settingChanged = true;
        });

        binding.saveButton.setOnClickListener(this::saveSettings);

        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();

        // 서비스 바인딩
        Intent intent = new Intent(getActivity(), BLEService.class);
        getActivity().bindService(intent, bleConnection, Context.BIND_AUTO_CREATE);
    }

    @Override
    public void onStop() {
        super.onStop();
        if(isServiceBound) {
            getActivity().unbindService(bleConnection);
            isServiceBound = false;
        }
    }
    @Override
    public void onResume() {
        super.onResume();
        int type = (int) SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_RESIDENTIAL);
        Log.i(TAG, "Usage Type" + type);
        switch(type) {
            case SettingsHelper.USAGE_RESIDENTIAL:
                binding.usageGroup1.setSelected("resident");
                break;
            case SettingsHelper.USAGE_COMMON_PUBLIC:
                binding.usageGroup1.setSelected("public");
                break;
            case SettingsHelper.USAGE_PARKING:
                binding.usageGroup1.setSelected("parking");
                break;
//            case SettingsHelper.USAGE_ROOFTOP:
//                binding.usageGroup1.setSelected("roof_top");
//                break;
        }
        boolean enableNetwork = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK, true);
        binding.usageGroup2.setSelected(enableNetwork ? "network_on" : "network_off");

        boolean enableBluetooth = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_BLUETOOTH, false);
        binding.usageGroup3.setSelected(enableBluetooth ? "bluetooth_on" : "bluetooth_off");

        boolean enableQr = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_QR, false);
        binding.usageGroup4.setSelected(enableQr ? "qr_on":"qr_off");
    }

    private void saveSettings(View view) {
        showLoadingSpinner();
        String grp1Selection = binding.usageGroup1.getSelectedTag();
        Log.i(TAG, "saveSettings type " + grp1Selection);
        switch(grp1Selection) {
            case "resident":
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_RESIDENTIAL);
                Log.i(TAG, "saveSettings type resident");
                break;
            case "public":
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_COMMON_PUBLIC);
                Log.i(TAG, "saveSettings type public");
                break;
            case "parking":
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_PARKING);
                Log.i(TAG, "saveSettings type parking" + SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE, 99));
                break;
//            case "roof_top":
//                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_ROOFTOP);
//                break;
        }

        String grp2Selection = binding.usageGroup2.getSelectedTag();
        SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_NETWORK, grp2Selection.equals("network_on"));
        String grp3Selection = binding.usageGroup3.getSelectedTag();
        SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_BLUETOOTH, grp3Selection.equals("bluetooth_on"));
        String grp4Selection = binding.usageGroup4.getSelectedTag();
        SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_QR, grp4Selection.equals("qr_on"));

        callSaveApi();

        settingChanged = false;
    }

    private void callSaveApi() {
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
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();

        if (result.optString("result").equals("true")) {
            UserNotifyDialog.newInstance("용도 설정이 정상적으로\n" +
                    " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");

            boolean enableNetwork = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK, true);
            if(!SystemInfo.isEmulator()) {
                Settings.Global.putInt(requireContext().getContentResolver(),
                        SettingsHelper.ADMIN__ENABLE_NETWORK, enableNetwork ? 1 : 0);
            }
        } else {
            UserNotifyDialog.newInstance("용도 설정이 로비에 저장되었으나\n" +
                    "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
        }
        hideLoadingSpinner();
    }
        @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingChanged) {
            UserQuestionDialog.build("사용용도 설정을 중단하시겠습니까?\n" +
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

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        switch (msg.what) {
            case MSG_BLE_AUTH_ON:
                SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_BLUETOOTH, true);
                //callSaveApi();
                return true;
            case MSG_BLE_AUTH_OFF:
                SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_BLUETOOTH, false);
                //callSaveApi();
                return true;
            default:
                UserQuestionDialog.build("블루투스 설정 응답이 오지 않았습니다?\n" +
                                "설정을 서버에 전송 하시겠습니까?",
                        "중단 하기", "계속 하기",
                        (result -> {
                            if (result.equals("okay")) {
                               callSaveApi();
                            }
                        })).show(getParentFragmentManager(), "question_dialog");
                return false;
        }
    }

    private void startBleCallbackWatchdog(BleOp op) {
        expectedOp = op; // 내가 보낸 의도 저장

        cancelBleCallbackWatchdog(); // 중복 제거

        bleCallbackTimeoutTask = new Runnable() {
            @Override
            public void run() {
                hideLoadingSpinner();

                String msg;
                if (expectedOp == BleOp.AUTH_ON) {
                    msg = "블루투스 사용 '켜기' 요청했지만 3초 이내 응답이 없습니다.\n"
                            + "네트워크·BLE 상태 확인 후 다시 시도해 주세요.";
                    binding.usageGroup2.setSelected("bluetooth_off");
                } else if (expectedOp == BleOp.AUTH_OFF) {
                    msg = "블루투스 사용 '끄기' 요청했지만 3초 이내 응답이 없습니다.\n"
                            + "네트워크·BLE 상태 확인 후 다시 시도해 주세요.";
                    binding.usageGroup2.setSelected("bluetooth_on");
                } else {
                    msg = "블루투스 모듈 응답이 지연되고 있습니다. 다시 시도해 주세요.";
                }

                UserNotifyDialog.newInstance(msg)
                        .show(getParentFragmentManager(), "ble_timeout");

                // 필요하면 여기서 재시도 트리거 가능
                // sendBleSettingCommand(expectedOp);
                expectedOp = BleOp.NONE; // 실패로 종료
            }
        };

        handler.postDelayed(bleCallbackTimeoutTask, BLE_CALLBACK_TIMEOUT_MS);
    }

    private void cancelBleCallbackWatchdog() {
        if (bleCallbackTimeoutTask != null) {
            handler.removeCallbacks(bleCallbackTimeoutTask);
            bleCallbackTimeoutTask = null;
        }
    }
    // ====== 예: 설정 요청 보낼 때 호출 ======
    private void requestBleAuthOn() {
        // 실제 전송 로직: bleService.sendSettingOn();
        startBleCallbackWatchdog(BleOp.AUTH_ON);
    }
    private void requestBleAuthOff() {
        // 실제 전송 로직: bleService.sendSettingOff();
        startBleCallbackWatchdog(BleOp.AUTH_OFF);
    }
}