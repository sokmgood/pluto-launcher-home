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


import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.helper.PasswordDBHelper;
import com.pluto.hn.home.commonlib.helper.QrNumberDBHelper;
import com.pluto.hn.home.commonlib.helper.RFCardDBHelper;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.TimeHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.FragmentSettingsCardCommonBinding;
import com.pluto.hn.home.databinding.FragmentSettingsPwdCommonBinding;
import com.pluto.hn.home.service.BLEService;

import java.util.Objects;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingsMemberDetailCardFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingsMemberDetailCardFragment extends SettingsChildFragment {

    private static final String TAG = "ManagerPassword";
    private @NonNull FragmentSettingsCardCommonBinding binding;
    private boolean settingsChanged;
    private final InputFilter[] textFilter = new InputFilter[1];
    RestFulApiRequestHelper. OnApiCallResultListener callbackListener;
    private String building = "";
    private String unit = "";
    private String cardNumber = "";
    private String certyificate_type = "";
    private boolean pwdPreviousFlag = false;
    public final static int CARD_READ = 13;
    public SettingsMemberDetailCardFragment(SettingsBaseFragment baseFragment) {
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
    public static SettingsMemberDetailCardFragment newInstance(SettingsBaseFragment baseFragment, Bundle bundle) {
        SettingsMemberDetailCardFragment fragment = new SettingsMemberDetailCardFragment(baseFragment);
        fragment.setArguments(bundle);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Bundle args = getArguments();
        if (args != null) {
            building = args.getString("building", "");
            unit = args.getString("unit", "");
            cardNumber = args.getString("cardNumber", "");
            certyificate_type = args.getString("type","");
        }


    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentSettingsCardCommonBinding.inflate(inflater, container, false);

        textFilter[0] = (source, start, end, dest, dstart, dend) -> {
            Log.d(TAG, source + ", " + dest);
            settingsChanged = true;
            return source;
        };

        binding.saveButton.setOnClickListener( v -> {

            if(Objects.requireNonNull(binding.cardRead.getText()).toString().isEmpty()) {
                UserNotifyDialog.newInstance("카드를 리더기에 터치하세요.")
                        .show(getParentFragmentManager(), "save_error");
                return;
            }
            saveSettings();
            settingsChanged = false;
        });


        hideKeyboardOnFocus(binding.mainLayout);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();

        // rewrite the flag that's been changed by text filters
        settingsChanged = false;
        setupBroadcastReceiver();

    }
    @Override
    public void onStop() {
        super.onStop();
        LocalBroadcastManager.getInstance(requireContext()).unregisterReceiver(receiver);
    }
    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onBackClick(SettingsBaseFragment parent) {
        hideKeyboardThen(() -> {
            Bundle bundle = new Bundle();
            bundle.putString("unit", unit);
            if(settingsChanged) {
                UserQuestionDialog.build(" 설정을 중단하시겠습니까?\n" +
                                "작성된 내용은 모두 삭제 됩니다.",
                        "중단 하기", "계속 하기",
                        (result -> {
                            if (result.equals("cancel")) {
                                baseFragment.showPasswordAndRfCardSettingsView2(bundle);
                            }
                        })).show(getParentFragmentManager(), "question_dialog");
            }
            else {

                baseFragment.showPasswordAndRfCardSettingsView2(bundle);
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
        String card = String.valueOf(binding.cardRead.getText());
        unit = String.valueOf(binding.unitNumber.getText());

        if(unit.length() < 3 ) {
            UserNotifyDialog.newInstance("세대 호수를 입력해 주세요.")
                    .show(getParentFragmentManager(), "save_error");
            return;
        }

        if(RFCardDBHelper.insertItem(TimeHelper.current().getTime(), building, unit,card,"lobby") > 0 ){
            UserNotifyDialog dialog = UserNotifyDialog.newInstance(" 출입카드가 \n"+
                    "정상적으로 저장 되었습니다.");
            dialog.show(getParentFragmentManager(),"settings_success");
            settingsChanged = true;
        } else {
            UserNotifyDialog dialog = UserNotifyDialog.newInstance(" 출입카드가\n"+
                    "정상적으로 저장 되지 않았습니다.");
            dialog.show(getParentFragmentManager(), "settings_fail");
            settingsChanged = false;
        }
    }

    public boolean isSettingsChanged() {
        return settingsChanged;
    }

    public void onCallback(Boolean result) {
        //String result = object.toString();

    }

    private final Handler handler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == CARD_READ) {
                Logger.d(TAG, "CARD_read-" + (String) msg.obj);
                binding.cardRead.setText((String) msg.obj);
            }
        }

    };
    private BroadcastReceiver receiver;
    private void setupBroadcastReceiver() {

        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                Logger.e(TAG, "detailPassowrd card input sendBroadcastCard for bleModule" + intent.getAction());
                if( BLEService.CARD_DETECTED.equals(intent.getAction()) ) {
                    Log.d(TAG, "onReceive BLEService.CARD_DETECTEDE");
                    String result = intent.getStringExtra("cardNumber");
                    Message message = handler.obtainMessage();
                    message.what = CARD_READ;
                    message.obj = result;
                    handler.sendMessage(message);
                }

            }


        };
        IntentFilter filter = new IntentFilter();
        filter.addAction(BLEService.CARD_DETECTED);

        LocalBroadcastManager.getInstance(requireContext())
                .registerReceiver(receiver, filter);

        Logger.d(TAG, "card read ready");
    }

}