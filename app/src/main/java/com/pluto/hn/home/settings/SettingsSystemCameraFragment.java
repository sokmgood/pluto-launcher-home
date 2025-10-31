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
import android.graphics.Matrix;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.util.Range;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;
import android.widget.Toast;

import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.Camera2Controller;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsSystemCameraBinding;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsSystemCameraFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsSystemCameraFragment extends SettingsChildFragment
            implements Camera2Controller.Camera2CallBackListener, Handler.Callback {

    private final String TAG = SettingsSystemCameraFragment.class.getSimpleName();
    private FragmentSettingsSystemCameraBinding binding;
    private boolean settingsChanged;
    private Camera2Controller camera2Controller;
    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private final int MSG_SET_CAMERA_EXPOSURE_TIME = 1;

    private Range<Integer> compensationRange;
    private Range<Long> exposureRange;

    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;
    public SettingsSystemCameraFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsSystemCameraFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsSystemCameraFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsSystemCameraFragment fragment = new SettingsSystemCameraFragment(baseFragment);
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
        binding = FragmentSettingsSystemCameraBinding.inflate(inflater, container, false);
        binding.dimmer.setOnClickListener( v -> {
            int brightness = binding.brightnessSlider.getProgress();
            binding.brightnessSlider.setProgress(--brightness);
            settingsChanged = true;
        });
        binding.brighter.setOnClickListener( v -> {
            int brightness = binding.brightnessSlider.getProgress();
            binding.brightnessSlider.setProgress(++brightness);
            settingsChanged = true;
        });
        binding.brightnessSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if(fromUser) {
                    settingsChanged = true;
                    if(camera2Controller != null) {
                        handler.removeMessages(MSG_SET_CAMERA_EXPOSURE_TIME);
                        Message msg = handler.obtainMessage(MSG_SET_CAMERA_EXPOSURE_TIME, progress, 0);
                        handler.sendMessageDelayed(msg, 300);
                    }
                }
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        binding.saveButton.setOnClickListener(this::saveSettings);
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();
        int progress = (int)SettingsHelper.get(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE, 50);
        binding.brightnessSlider.setProgress(progress);
        exposureRange = getCameraExposureRange();
        if(exposureRange != null) {
            Log.d(TAG, "Exposure Range = " + exposureRange.toString() + ", white balance = " + progress);

        } else {
            Log.d(TAG, "failed to get Exposure range");
        }
        startCamera2Preview();
        setCameraChangeExposureTime(progress, true);
    }

    @Override
    public void onPause() {
        stopCamera2Preview();
        super.onPause();
    }

    private void saveSettings(View view) {
        showLoadingSpinner();;
        int whiteBalance = binding.brightnessSlider.getProgress();
        SettingsHelper.set(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE, whiteBalance);

        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("carmera", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("carmera",callbackListener);
                }

            }
        }, 2000);

        settingsChanged = false;
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("카메라 설정을 중단하시겠습니까?\n" +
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
                UserNotifyDialog.newInstance("카메라 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else {
                UserNotifyDialog.newInstance("카메라 설정이 로비에 저장되었으나\n" +
                        "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_done");
            }
            hideLoadingSpinner();
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private void textureViewRotation() {
        if(SystemInfo.isEmulator()) {
            int viewWidth = binding.textureFrame.getWidth();
            int viewHeight = binding.textureFrame.getHeight();
            Matrix matrix = new Matrix();
            matrix.reset();
            int px = viewWidth / 2;
            int py = viewHeight / 2;
            matrix.postRotate(270, px, py);
            float ratio = (float) viewHeight / viewWidth;
            matrix.postScale(1 / ratio, ratio, px, py);
            binding.textureFrame.setTransform(matrix);
        }
    }

    private Range<Integer> getCameraCompensationRange() {
        CameraCharacteristics chars = null;
        try {
            CameraManager cameraManager = (CameraManager) requireContext().getSystemService(Context.CAMERA_SERVICE);
            chars = cameraManager.getCameraCharacteristics(String.valueOf(0));
            return chars.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
        return null;
    }

    ///  mod 2025-0509
    /// getting exposure time range from SENSOR_INFO_EXPOSURE_TIME_RANGE
    /// 실험 치를 반영하여 SettingsHelper에 반영함.
    private Range<Long> getCameraExposureRange() {
//        CameraCharacteristics chars = null;
//        try {
//            CameraManager cameraManager = (CameraManager) requireContext().getSystemService(Context.CAMERA_SERVICE);
//            chars = cameraManager.getCameraCharacteristics(String.valueOf(0));
//            return chars.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
//        } catch (CameraAccessException e) {
//            Log.e(TAG, "getCameraExposureRange: " + e.getMessage());
//        }
//        return null;
        return SettingsHelper.EXPOSURE_RANGE;
    }

    private void startCamera2Preview()  {
        binding.textureFrame.setVisibility(View.VISIBLE);
        if(binding.textureFrame.getSurfaceTexture()!= null) {
            if(camera2Controller == null) {
                try {
                    camera2Controller = Camera2Controller.createInstance(getContext(),
                            0, 3200, 2400, false);
                    camera2Controller.setOnCallBackListener(this);
                    textureViewRotation();
                    camera2Controller.startPreview(binding.textureFrame);
                } catch( CameraAccessException e) {
                    e.printStackTrace();
                }
            }
        }
        else {
            handler.postDelayed(this::startCamera2Preview, 100);
        }
    }
    private void setCameraChangeExposureTime(int progress, boolean isResume)  {
        if(camera2Controller != null) {
            long exposureTime = SettingsHelper.calculateExposureTime(progress);
            Log.d(TAG,  "exposure time = " + exposureTime);
            if( exposureTime >= exposureRange.getLower() && exposureTime <= exposureRange.getUpper()) {
                camera2Controller.changeExposureTime(exposureTime);
            }

        }
        else {
            if( isResume ) {
                handler.removeMessages(MSG_SET_CAMERA_EXPOSURE_TIME);
                Message msg = handler.obtainMessage(MSG_SET_CAMERA_EXPOSURE_TIME, progress, 0);
                handler.sendMessageDelayed(msg, 300);
            }
        }
    }

    private void stopCamera2Preview() {
        if(camera2Controller != null) {
            camera2Controller.stopPreview();
            camera2Controller = null;
        }
    }

    @Override
    public void onCameraOpened(Camera2Controller controller) {

    }

    @Override
    public void onCameraClosed(Camera2Controller controller, int error) {
        if(getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                if (error > 0) {
                    Toast.makeText(getContext(), "Please check your camera", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    @Override
    public void onPreviewStarted(Camera2Controller controller) {
        if(getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                binding.textureFrame.setVisibility(View.VISIBLE);
            });
        }
    }

    @Override
    public void onPreviewStopped(Camera2Controller controller) {
        if(getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                binding.textureFrame.setVisibility(View.GONE);
            });
        }
    }

    @Override
    public boolean handleMessage(@NonNull Message message) {
        if(message.what == MSG_SET_CAMERA_EXPOSURE_TIME) {
            setCameraChangeExposureTime(message.arg1, false);
        }
        return false;
    }
}