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
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.pluto.hn.home.GayoMainFragment;
import com.pluto.hn.home.Lobby2Activity;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.model.BleData;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.FragmentSettingsSystemBluetoothBinding;
import com.pluto.hn.home.service.BLEService;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemBluetoothFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemBluetoothFragment extends SettingsChildFragment implements Handler.Callback {
    private static final String TAG = GayoMainFragment.class.getSimpleName();

    private FragmentSettingsSystemBluetoothBinding binding;
    private boolean settingsChanged = false;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;
    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private AlertDialog loadingDialog;
    private BLEService bleService;
    private boolean isServiceBound = false;

    private final int sensorSensitivityMin = 0;
    private final int sensorSensitivityMax = 14;
    private final int sensorDistanceMin = 0;
    private final int sensorDistanceMax = 3;

    private static final int MSG_SET_TEXT = 100;
    private static final int MSG_SET_START = 101;
    private static final int MSG_SET_END = 102;
    private static final int MSG_SET_WRITE = 103;

    private static final int BLE_CALLBACK_TIMEOUT_MS = 5000;
    private enum BleOp { SETUP_START, SETUP_END, SETUP_LOADING, SETUP_SAVE,NONE }
    private BleOp expectedOp = BleOp.NONE;
    private Runnable bleCallbackTimeoutTask;
    public SettingsSystemBluetoothFragment(SettingsBaseFragment baseFragment) {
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
    public static SettingsSystemBluetoothFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemBluetoothFragment fragment = new SettingsSystemBluetoothFragment(baseFragment);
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
        binding = FragmentSettingsSystemBluetoothBinding.inflate(inflater, container, false);


        binding.sensorDistanceSlider.setMin(sensorDistanceMin);
        binding.sensorDistanceSlider.setMax(sensorDistanceMax);
        binding.sensorDistanceSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if(fromUser) {
                    // do we have to change anything???

                    binding.sensorDistanceValue.setText(String.valueOf(progress));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        binding.sensorDistanceLow.setOnClickListener( v -> {
            int progress = binding.sensorDistanceSlider.getProgress();
            if(progress <= sensorDistanceMin) return;
            binding.sensorDistanceSlider.setProgress(--progress);
            binding.sensorDistanceValue.setText(String.valueOf(progress));

        });
        binding.sensorDistanceHigh.setOnClickListener( v -> {
            int progress = binding.sensorDistanceSlider.getProgress();
            if(progress >= sensorDistanceMax) return;
            binding.sensorDistanceSlider.setProgress(++progress);
            binding.sensorDistanceValue.setText(String.valueOf(progress));

        });

        binding.sensorSensitivitySlider.setMin(sensorSensitivityMin);
        binding.sensorSensitivitySlider.setMax(sensorSensitivityMax);
        binding.sensorSensitivitySlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if(fromUser) {
                    // do we have to change anything???

                    binding.sensorSensitivityValue.setText(String.valueOf(progress + sensorSensitivityMin));
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        binding.sensorSensitivityLow.setOnClickListener( v -> {
            int progress = binding.sensorSensitivitySlider.getProgress();
            if(progress <= sensorSensitivityMin) return;
            binding.sensorSensitivitySlider.setProgress(--progress);
            binding.sensorSensitivityValue.setText(String.valueOf(progress));

        });
        binding.sensorSensitivityHigh.setOnClickListener( v -> {
            int progress = binding.sensorSensitivitySlider.getProgress();
            if(progress >= sensorSensitivityMax) return;
            binding.sensorSensitivitySlider.setProgress(++progress);
            binding.sensorSensitivityValue.setText(String.valueOf(progress));

        });

        //binding.saveButton.setOnClickListener(this::saveSettings);

        binding.btnLoadData.setOnClickListener(v-> {

//            loadingDialog.show();
//            new Handler(Looper.getMainLooper()).postDelayed(() -> {
//                if (loadingDialog.isShowing()) {
//                    loadingDialog.dismiss();
//                }
//            }, 5000); // 5000ms = 5초

            getSettings();
        });

        binding.btnRealse.setOnClickListener(v-> {
            byeSettings();
        });


        binding.saveButton.setOnClickListener(v-> {
//            loadingDialog.show();
//            new Handler(Looper.getMainLooper()).postDelayed(() -> {
//                if (loadingDialog.isShowing()) {
//                    loadingDialog.dismiss();
//                }
//            }, 5000); // 5000ms = 5초

            UserQuestionDialog.build("블루투스 설정을 전송하시겠습니까?",
                    "중단 하기", "계속 하기",
                    (result -> {
                        if (result.equals("okay")) {
                            saveSettings(this.getView());
                        }
                    })).show(getParentFragmentManager(), "question_dialog");
        });

        initLoadingDialog();
        hideKeyboardOnFocus(binding.mainLayout);
        return binding.getRoot();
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
    @Override
    public void onStart() {
        super.onStart();
        String aptCode = (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE);
        String building = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        String line1 = (String)SettingsHelper.get(SettingsHelper.ADMIN__LINE_NUMBER, "0001");
        String line2 = (String)SettingsHelper.get(SettingsHelper.ADMIN__LINE_NUMBER2, "0002");

        int sensitivity = 0;
        int distance = 0;

        if( line1.length() < 4 ) {
            line1 = "0000" + line1;
            line1 = line1.substring(line1.length() - 4);
        }
        if( line2.length() < 4 ) {
            line2 = "0000" + line2;
            line2 = line2.substring(line2.length() - 4);
        }

        binding.inputAptCode.setText(aptCode);
        binding.inputDong.setText(building);
        binding.inputLine1.setText(line1);
        binding.inputLine2.setText(line2);

        binding.sensorSensitivitySlider.setProgress(sensitivity);
        binding.sensorSensitivityValue.setText(String.valueOf(sensitivity));

        binding.sensorDistanceSlider.setProgress(distance);
        binding.sensorDistanceValue.setText(String.valueOf(distance));

        setSetupStart();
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

    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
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
                    loadingDialog.dismiss();
                    cancelBleCallbackWatchdog(); // ★ 타임아웃 해제
                    hideLoadingSpinner();
                    //결과를 UI 에 반영

                    switch(resultCommand) {
                        case "SetupStart":
                            UserNotifyDialog.showOnce(getParentFragmentManager(), "블루투스 모듈 셋업 모드로 \n" +
                                    " 진입했습니다");
                            requestBleSetupLoad();
                            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    BleData bleData = new BleData();
                                    bleData.reset("0");
                                    Logger.d(TAG, "bluetooth request setup Config");
                                    bleService.sendCommand(bleData, "W");
                                }
                                }, 1000);
                            handler.sendMessage(handler.obtainMessage(MSG_SET_START));
                            break;
                        case "SetupEnd":
                            UserNotifyDialog.showOnce(getParentFragmentManager(),"블루투스 모듈 셋업 모드를 \n해제했습니다.");
                            handler.sendMessage(handler.obtainMessage(MSG_SET_END));
                            break;
                        case "SettingRead":
                            UserNotifyDialog.showOnce(getParentFragmentManager(), "블루투스 모듈의 \n설정정보를 읽었습니다.");
                            handler.sendMessage(handler.obtainMessage(MSG_SET_TEXT, parsetHexStringToBleData(result)));
                            settingsChanged = true;
                            break;
                        case "SettingWrite":
                            UserNotifyDialog.showOnce(getParentFragmentManager(), "블루투스 모듈의 \n설정정보를 저장했습니다.");
                            handler.sendMessage(handler.obtainMessage(MSG_SET_WRITE, getBleDataFromBinding()));
                            settingsChanged = true;
                            break;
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
            bleService = null;
            isServiceBound = false;
            Logger.d(TAG, "--------------- ble service disconnected ---------------");
        }
    };
    private void initLoadingDialog() {
        TextView message = new TextView(requireContext());
        message.setText("모듈 통신을 시도 합니다");
        message.setTextColor(Color.BLACK); // ✅ 글자색을 검정색으로 설정
        message.setTextSize(20); // <-- 폰트 크기 조정 (sp 단위)
        message.setPadding(50, 40, 50, 40); // 여백도 추가하면 보기 좋음
        message.setGravity(Gravity.CENTER); // <-- 텍스트가 가운데 정렬

        loadingDialog = new AlertDialog.Builder(requireContext())
                .setView(message)
                .setCancelable(false)
                .create();
    }
    private void getSettings() {

        BleData bleData = new BleData();

        requestBleSetupStart();
        Logger.d(TAG, "설정정보조회요청");
        bleData.reset("0");
        bleService.sendCommand(bleData,"S");

        if(getActivity() instanceof Lobby2Activity) {
            ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
        }
    }
    private void

    byeSettings() {

        UserQuestionDialog.build("블루투스 설정모드를\n" +
                        "해제합니다",
                "중단 하기", "계속 하기",
                (result -> {
                    if (result.equals("cancel")) {
                        //baseFragment.showSystemSettingsView(true);
                    } else {
                        requestBleSetupStart();
                        BleData bleData = new BleData();
                        bleData.initValue("0");
                        bleService.sendCommand(bleData,"s");
                    }
                })).show(getParentFragmentManager(), "question_dialog");

        if(getActivity() instanceof Lobby2Activity) {
            ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
        }
    }

    private BleData parsetHexStringToBleData(String hexString) {

        hexString = hexString.substring(6);
        Logger.d(TAG, "hexString = " + hexString);
        // 콤마로 분리
        String[] hexValues = hexString.split(",");

        // 결과 저장할 BleData 객체 생성
        BleData bleData = new BleData();

        // aptCode (인덱스 0-1)
        bleData.aptCode = (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,"0000");

        // building (인덱스 2-3)
        bleData.building = String.format("%02X%02X",
                Integer.parseInt(hexValues[2], 16),
                Integer.parseInt(hexValues[3], 16));

        // line1 (인덱스 4-5)
        bleData.line1 = String.format("%02X%02X",
                Integer.parseInt(hexValues[4], 16),
                Integer.parseInt(hexValues[5], 16));

        // line2 (인덱스 6-7)
        bleData.line2 = String.format("%02X%02X",
                Integer.parseInt(hexValues[6], 16),
                Integer.parseInt(hexValues[7], 16));

        // bleId (인덱스 8-9)
        bleData.bleId = String.format("%02X%02X",
                Integer.parseInt(hexValues[8], 16),
                Integer.parseInt(hexValues[9], 16));

        // senSorSensivity (인덱스 10) - 정수로 변환
        int sensivity = Integer.parseInt(hexValues[10], 16);
        bleData.senSorSensivity = String.valueOf(sensivity);

        // senSorDistance (인덱스 11) - 정수로 변환
        int distance = Integer.parseInt(hexValues[11], 16);
        bleData.senSorDistance = String.valueOf(distance);

        // F1 (인덱스 13)
        bleData.F1 = String.format("%02X",
                Integer.parseInt(hexValues[12], 16));

        // F2 (인덱스 14)
        bleData.F2 = String.format("%02X",
                Integer.parseInt(hexValues[13], 16));

        // F2 (인덱스 14)
        bleData.macAddress = String.format("%02X%02X%02X%02X%02X%02X",
                Integer.parseInt(hexValues[14], 16),
                Integer.parseInt(hexValues[15], 16),
                Integer.parseInt(hexValues[16], 16),
                Integer.parseInt(hexValues[17], 16),
                Integer.parseInt(hexValues[18], 16),
                Integer.parseInt(hexValues[19], 16));
        return bleData;
    }
    public void setBindingData(BleData bleData) {
        if (bleData == null || binding == null) {
            Logger.e(TAG, "bleData or binding is null");
            return;
        }
        Logger.d(TAG, "building = " + bleData.building);
        // TextView에 데이터 설정
        binding.inputAptCode.setText(bleData.aptCode);
        binding.inputDong.setText(bleData.building);
        binding.inputLine1.setText(bleData.line1);
        binding.inputLine2.setText(bleData.line2);
        binding.inputProductId.setText(bleData.bleId);

        // 센서 관련 데이터 설정
        binding.sensorDistanceValue.setText(bleData.senSorSensivity);
        binding.sensorDistanceValue.setText(bleData.senSorDistance);


        // F1, F2 데이터 설정
        binding.inputFirmwareversion.setText(bleData.F1.substring(1, 2));
        binding.inputSlaveversion.setText(bleData.F2.substring(1, 2));


        binding.inputMacaddress.setText(bleData.macAddress);
        // 추가적인 UI 업데이트가 필요한 경우 여기에 작성
        // 예: 센서 값에 따른 SeekBar 또는 ProgressBar 설정
        if (!bleData.senSorSensivity.equals("00")) {
            try {
                int sensitivity = Integer.parseInt(bleData.senSorSensivity);
                binding.sensorSensitivitySlider.setProgress(sensitivity);
                binding.sensorSensitivityValue.setText(String.valueOf(sensitivity));
            } catch (NumberFormatException e) {
                // 잘못된 형식 처리
            }
        }

        if (!bleData.senSorDistance.equals("00")) {
            try {
                int distance = Integer.parseInt(bleData.senSorDistance);
                binding.sensorDistanceSlider.setProgress(distance);
                binding.sensorDistanceValue.setText(String.valueOf(distance));
            } catch (NumberFormatException e) {
                // 잘못된 형식 처리
            }
        }
    }
    private void saveSettings(View view) {
        if (settingsChanged) {

            if(binding.inputLine1.length() != 4 ) {
                UserNotifyDialog.newInstance("라인1을 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            if(binding.inputLine2.length() != 4 ) {
                UserNotifyDialog.newInstance("라인2을 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            if(binding.inputProductId.length() != 4 ) {
                UserNotifyDialog.newInstance("제품ID를 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            if(binding.inputAptCode.length() != 4 ) {
                UserNotifyDialog.newInstance("아파트코드를 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            if(binding.inputDong.length() != 4 ) {
                UserNotifyDialog.newInstance("로비폰 동정보를 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            if(binding.inputMacaddress.length() != 12 ) {
                UserNotifyDialog.newInstance("MAC주소를 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            if(binding.inputFirmwareversion.length() != 1 ) {
                UserNotifyDialog.newInstance("펌웨어버전을 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            if(binding.inputSlaveversion.length() != 1 ) {
                UserNotifyDialog.newInstance("슬레이브버전을 확인해 주세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }

            requestBleSetupSave();
            BleData bleData = new BleData();
            bleData = getBleDataFromBinding();
            bleData.initValue("1");
            bleService.sendCommand(bleData, "w");

        } else {
            UserNotifyDialog.newInstance("블루투스 설정 및 해제를 \n" +
                    " 먼저 수행해 주세요").show(getParentFragmentManager(), "settings_done");
        }


//        callbackListener = this::onCallback;
//        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
//        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
//            @Override
//            public void run() {
//                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
//                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
//                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
//                    apiHelper.sendRegistrationInfoToServer("bluetooth", callbackListener);
//                } else {
//                    apiHelper.sendRegistrationInfoDisk("bluetooth",callbackListener);
//                }
//            }
//        }, 2000);

//        hideLoadingSpinner();
//        settingsChanged = false;
    }


    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        hideKeyboardThen(() -> {
            if(settingsChanged) {
                UserQuestionDialog.build("블루투스 설정을 중단하시겠습니까?\n" +
                                "설정한 내용은 모두 삭제 됩니다.",
                        "중단 하기", "계속 하기",
                        (result -> {
                            if (result.equals("cancel")) {
                                baseFragment.showSystemSettingsView(true);
                            }
                        })).show(getParentFragmentManager(), "question_dialog");
                return;
            }
            if(getActivity() instanceof Lobby2Activity) {
                ((Lobby2Activity)getActivity()).refreshScreenOffTimer_for_fragment();
            }
            baseFragment.showSystemSettingsView(true);
        });

    }

    public void callApi(BleData bleData) {
        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getContext(), (RestFulApiRequestHelper.OnApiCallResultListener) this::onCallback);
        BleData finalBleData = bleData;
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("bluetooth", finalBleData.toJsonObjectForBleSettings(), callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("bluetooth", finalBleData.toJsonObjectForBleSettings(),callbackListener);
                }
            }
        }, 2000);
    }

    public void onCallback(JSONObject result) {
        //String result = object.toString();
        hideLoadingSpinner();

        try {
            if (result.getString("result").equals("true")) {

                UserNotifyDialog.newInstance("블루투스 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
                settingsChanged = false;
            } else {
                UserNotifyDialog.newInstance("블루투스 설정이 로비에 저장되었으나, \n" +
                        " 서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
                settingsChanged = true;
            }

        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    public BleData getBleDataFromBinding() {
        if (binding == null) {
            return null;
        }

        BleData bleData = new BleData();

        // TextView로부터 데이터 읽기
        bleData.aptCode = binding.inputAptCode.getText().toString();
        bleData.building = binding.inputDong.getText().toString();
        bleData.line1 = binding.inputLine1.getText().toString();
        bleData.line2 = binding.inputLine2.getText().toString();
        bleData.bleId = binding.inputProductId.getText().toString();

        // 센서 관련 데이터 읽기
        bleData.senSorSensivity = binding.sensorSensitivityValue.getText().toString();
        bleData.senSorDistance = binding.sensorDistanceValue.getText().toString();
        // F1, F2 데이터 읽기 및 조합
        bleData.F1 = binding.inputFirmwareversion.getText().toString();
        bleData.F2 = binding.inputSlaveversion.getText().toString();

        // 슬라이더 값은 필요시 textvote 대신 슬라이더에서 직접 읽을 수 있음
        // 예: int sensitivity = binding.sensorSensitivitySlider.getProgress();
        // bleData.senSorSensivity = Integer.toHexString(sensitivity);

        return bleData;
    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        switch (msg.what) {
            case MSG_SET_TEXT:
                if (msg.obj instanceof BleData) {
                    BleData data = (BleData) msg.obj;
                    setBindingData(data);
                }
                setSetupEnd();
                return true;
            case MSG_SET_END:
                setSetupStart();
                return true;
            case MSG_SET_WRITE:
                if (msg.obj instanceof BleData) {
                    BleData data = (BleData) msg.obj;
                    handler.postDelayed(() -> callApi(data), 2000);
                }
                return true;
            default:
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
                if (expectedOp == BleOp.SETUP_START) {
                    msg = "블루투스 '설정모드진입' 요청했지만 3초 이내 응답이 없습니다.\n"
                            + "네트워크·BLE 상태 확인 후 다시 시도해 주세요.";
                    setSetupStart();
                } else if( expectedOp == BleOp.SETUP_END) {
                    msg = "블루투스 '설정모드해제' 요청했지만 3초 이내 응답이 없습니다.\n"
                            + "네트워크·BLE 상태 확인 후 다시 시도해 주세요.";
                    setSetupEnd();
                } else if (expectedOp == BleOp.SETUP_LOADING) {
                    msg = "블루투스 '설정정보 로딩' 요청했지만 3초 이내 응답이 없습니다.\n"
                            + "네트워크·BLE 상태 확인 후 다시 시도해 주세요.";
                    setSetupStart();
                } else if (expectedOp == BleOp.SETUP_SAVE) {
                    msg = "블루투스 '설정정보 저장' 요청했지만 3초 이내 응답이 없습니다.\n"
                            + "네트워크·BLE 상태 확인 후 다시 시도해 주세요.";
                    setSetupEnd();
                } else {
                    msg = "블루투스 모듈 응답이 지연되고 있습니다. 다시 시도해 주세요.";
                }

                //UserNotifyDialog.newInstance(msg)
                //        .show(getParentFragmentManager(), "ble_timeout");
                UserNotifyDialog.showOnce(getParentFragmentManager(), msg);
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
    private void requestBleSetupStart() {
        showLoadingSpinner();
        startBleCallbackWatchdog(BleOp.SETUP_START);
    }
    private void requestBleSetupEnd() {
        showLoadingSpinner();
        startBleCallbackWatchdog(BleOp.SETUP_END);
    }
    private void requestBleSetupLoad() {
        showLoadingSpinner();
        startBleCallbackWatchdog(BleOp.SETUP_LOADING);
    }
    private void requestBleSetupSave() {
        showLoadingSpinner();
        startBleCallbackWatchdog(BleOp.SETUP_SAVE);
    }

    private void setSetupStart() {
        binding.btnLoadData.setEnabled(true);
        binding.btnLoadData.setTextColor(Color.parseColor("#4a4a4a"));
        binding.btnLoadData.refreshDrawableState();

        binding.btnRealse.setEnabled(false);
        binding.btnRealse.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_400));
        binding.btnRealse.refreshDrawableState();

        binding.saveButton.setEnabled(false);
        binding.saveButton.setTextColor(ContextCompat.getColor(requireContext(), R.color.gray_400));
        binding.saveButton.refreshDrawableState();
    }
    private void setSetupEnd() {

        binding.btnLoadData.setEnabled(false);
        binding.btnLoadData.setTextColor(
                ContextCompat.getColor(requireContext(), R.color.gray_400)
        );
        binding.btnRealse.setEnabled(true);
        binding.btnRealse.setTextColor(Color.parseColor("#4a4a4a"));

        binding.saveButton.setEnabled(true);
        binding.saveButton.setTextColor(Color.parseColor("#4a4a4a"));
    }
}