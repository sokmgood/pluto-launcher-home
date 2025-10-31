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
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.ApiCallbackListener;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.FragmentSettingsScreenBinding;
import com.pluto.hn.home.databinding.LayoutSettingsScreenOptionViewBinding;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsScreenFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsScreenFragment extends SettingsChildFragment  {

    private static final String TAG = SettingsScreenFragment.class.getSimpleName();

    private FragmentSettingsScreenBinding binding;
    private RecyclerAdapter recyclerAdapter;
    private boolean settingsChanged;
    RestFulApiRequestHelper.OnApiCallResultListener callbackListener;

    public static final int SCREEN_OPT_0_TIME = 0;
    public static final int SCREEN_OPT_1_WEATHER = 1;
    public static final int SCREEN_OPT_2_NOTICE = 2;
    public static final int SCREEN_OPT_3_PARCEL = 3;
    public static final int SCREEN_OPT_4_PARKING = 4;
    public static final int SCREEN_OPT_5_AD = 5;

    private int savedBrightnessLevel = 0;

    private final List<Integer> brightnessValue = new ArrayList<>() {{
        add(10);
        add(50);
        add(80);
        add(100);
        add(120);
        add(140);
        add(160);
        add(180);
        add(200);
        add(220);
    }};

    public SettingsScreenFragment(SettingsBaseFragment baseFragment) {
        // Required empty public constructor
        super(baseFragment);
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param bundle Parameter 1.
     * @return A new instance of fragment SettingsScreenFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingsScreenFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsScreenFragment fragment = new SettingsScreenFragment(baseFragment);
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
        binding = FragmentSettingsScreenBinding.inflate(inflater, container, false);
        binding.recyclerView.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        recyclerAdapter = new RecyclerAdapter();
        binding.recyclerView.setAdapter(recyclerAdapter);
        recyclerAdapter.setOnOptionChangedListener( (view, index, opt) -> {
            //TODO: save option ???
            settingsChanged = true;
        });
        binding.brightnessSlider.setMax(brightnessValue.size());
        binding.dimmer.setOnClickListener( v -> {
            int currentProgress = binding.brightnessSlider.getProgress();
            Log.d(TAG, "dimmer currentProgress : " + currentProgress);
            if(--currentProgress >= 0) {
                binding.brightnessSlider.setProgress(currentProgress);
                --currentProgress;
                if( currentProgress < 0 )   currentProgress = 0;
                changeScreenBrightness(brightnessValue.get(currentProgress));
                settingsChanged = true;
            }
        });
        binding.brighter.setOnClickListener( v -> {
            int currentProgress = binding.brightnessSlider.getProgress();
            Log.d(TAG, "brighter currentProgress : " + currentProgress);
            if((++currentProgress ) <= brightnessValue.size()) {
                binding.brightnessSlider.setProgress(currentProgress);
                changeScreenBrightness(brightnessValue.get(--currentProgress));
                settingsChanged = true;
            }
        });
        binding.brightnessSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if(fromUser) {
                    Log.d(TAG, "brighter currentProgress : " + progress);
                    if (progress > 9 ) progress = 9;
                    Log.d(TAG, "brighter currentProgress : " + brightnessValue.get(progress));
                    changeScreenBrightness(brightnessValue.get(progress));
                    settingsChanged = true;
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
        int brightness = (int)SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS_INDEX, 5);
        savedBrightnessLevel = brightness;
        if(savedBrightnessLevel >= 0) {
            binding.brightnessSlider.setProgress(savedBrightnessLevel);
        } else {
            binding.brightnessSlider.setProgress(5);
            savedBrightnessLevel = 5;
        }
        boolean timeIndicator = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_TIME, true);
        recyclerAdapter.changeOption(SCREEN_OPT_0_TIME, timeIndicator);
        boolean weatherIndication = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_WEATHER, true);
        recyclerAdapter.changeOption(SCREEN_OPT_1_WEATHER, weatherIndication);
        boolean noticeIndication = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_ANNOUNCE, true);
        recyclerAdapter.changeOption(SCREEN_OPT_2_NOTICE, noticeIndication);
        boolean parcelIndication = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL, true);
        recyclerAdapter.changeOption(SCREEN_OPT_3_PARCEL, parcelIndication);
        boolean parkingIndication = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARKING, true);
        recyclerAdapter.changeOption(SCREEN_OPT_4_PARKING, parkingIndication);
//        boolean adIndication = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_AD, true);
//        recyclerAdapter.changeOption(SCREEN_OPT_5_AD, adIndication);

        String screenSaverLogoType = (String)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_SAVER_TYPE,"screen_saver_logo_on");
        if( screenSaverLogoType.equals("screen_saver_logo_on")) {
            binding.screenSaverLogo.setSelected(true);
            binding.screenSaverUrl.setSelected(false);
        } else {
            binding.screenSaverLogo.setSelected(false);
            binding.screenSaverUrl.setSelected(true);
        }


    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        //changeScreenBrightness(savedBrightnessLevel);
    }

    private void saveSettings(View view) {
        showLoadingSpinner();
        boolean timeIndicator = recyclerAdapter.getOption(SCREEN_OPT_0_TIME);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_TIME, timeIndicator);
        boolean weatherIndication = recyclerAdapter.getOption(SCREEN_OPT_1_WEATHER);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_WEATHER, weatherIndication);
        boolean noticeIndication = recyclerAdapter.getOption(SCREEN_OPT_2_NOTICE);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_ANNOUNCE, noticeIndication);
        boolean parcelIndication = recyclerAdapter.getOption(SCREEN_OPT_3_PARCEL);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL, parcelIndication);
        boolean parkingIndication = recyclerAdapter.getOption(SCREEN_OPT_4_PARKING);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARKING, parkingIndication);
//        boolean adIndication = recyclerAdapter.getOption(SCREEN_OPT_5_AD);
//        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_AD, adIndication);

        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_SAVER_TYPE,binding.screenSaverGroup.getSelectedTag());
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_SAVER_URL,binding.screenSaverUrl.getText().toString().trim());

        int progress = binding.brightnessSlider.getProgress();
        if( progress == 10  ) progress = 9;
        savedBrightnessLevel = brightnessValue.get(progress);
        Log.d(TAG, "saveSettings savedBrightnessLevel : " + binding.brightnessSlider.getProgress());
        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS_INDEX, binding.brightnessSlider.getProgress());
        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS, savedBrightnessLevel);


        callbackListener = this::onCallback;
        RestFulApiRequestHelper apiHelper = new RestFulApiRequestHelper(getActivity(),callbackListener);
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                //IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(getContext());
                //Toast.makeText(getContext(), ipConfigure.toString(), Toast.LENGTH_SHORT).show();
                if( (Boolean)SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false) ) {
                    apiHelper.sendRegistrationInfoToServer("screen", callbackListener);
                } else {
                    apiHelper.sendRegistrationInfoDisk("screen",callbackListener);
                }
            }
        }, 2000);


        settingsChanged = false;
    }

    private void changeScreenBrightness(int value) {
        if(!SystemInfo.isEmulator()) {
            Settings.System.putInt(requireContext().getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, value);
        }
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        if(settingsChanged) {
            UserQuestionDialog.build("화면 설정을 중단하시겠습니까?\n" +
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
                UserNotifyDialog.newInstance("화면 설정이 정상적으로\n" +
                        " 저장 되었습니다.").show(getParentFragmentManager(), "settings_done");
            } else  {
                UserNotifyDialog.newInstance("화면 설정이 로비에 저장되었으나,\n" +
                        "서버에는 전송되지 않았습니다. 인터넷 연결 확인 후 다시 저장해 주세요").show(getParentFragmentManager(), "settings_fail");
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
        hideLoadingSpinner();
    }

    private static class RecyclerAdapter extends RecyclerView.Adapter<RecyclerAdapter.ViewHolder> {

        private final  List<String> screenOptions = new ArrayList<>() {{
            add("시간 표시");
            add("날씨 표시");
            add("공지사항 표시");
            add("택배 알림");
            add("주차위치 알림");
            //add("광고 표시");
        }};

        private final HashMap<Integer, Boolean> optionValues = new LinkedHashMap<>() {{
            put(SCREEN_OPT_0_TIME, false);
            put(SCREEN_OPT_1_WEATHER, false);
            put(SCREEN_OPT_2_NOTICE, false);
            put(SCREEN_OPT_3_PARCEL, false);
            put(SCREEN_OPT_4_PARKING, false);
            //put(SCREEN_OPT_5_AD, false);
        }};

        public interface OnOptionChangedListener {
            void onChanged(View view, int index, boolean opt);
        }
        private OnOptionChangedListener onOptionChangedListener;
        public void setOnOptionChangedListener(OnOptionChangedListener listener) {
            onOptionChangedListener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            return new ViewHolder(LayoutInflater.from(context)
                    .inflate(R.layout.layout_settings_screen_option_view, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.setContent(screenOptions.get(position));
            holder.setSwitch(Boolean.TRUE.equals(optionValues.get(position)));
            holder.binding.onoffSwitch.setOnCheckedStatusChangedListener( (button, status) -> {
                optionValues.put(position, status);
                if(onOptionChangedListener != null) {
                    onOptionChangedListener.onChanged(button, position, status);
                }
            });
        }

        public void changeOption(int index, boolean opt) {
            optionValues.put(index, opt);
        }

        public boolean getOption(int index) {
            if(optionValues.containsKey(index))
                return Boolean.TRUE.equals(optionValues.get(index));
            return false;
        }

        @Override
        public int getItemCount() {
            return screenOptions.size();
        }

        public static class ViewHolder extends RecyclerView.ViewHolder {

            private LayoutSettingsScreenOptionViewBinding binding;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                binding = LayoutSettingsScreenOptionViewBinding.bind(itemView);
            }

            public void setContent(String content) {
                binding.content.setText(content);
            }

            public void setSwitch(boolean on) {
                binding.onoffSwitch.setChecked(on);
            }

            public boolean isOn() {
                return binding.onoffSwitch.isChecked();
            }
        }
    }
}