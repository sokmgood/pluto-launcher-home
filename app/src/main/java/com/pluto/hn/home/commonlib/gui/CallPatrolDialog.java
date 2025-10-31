/*
 * Copyright (c) 2022-2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * 저작권자의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */
package com.pluto.hn.home.commonlib.gui;

import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.shape.MaterialShapeDrawable;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.RestFulApiRequestHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.model.RemoteDevice;
import com.pluto.hn.home.databinding.LayoutPlutoCallDialogBinding;
import com.pluto.hn.home.databinding.LayoutPlutoPatrolDialogBinding;
import com.pluto.hn.home.settings.UserNotifyDialog;

import org.json.JSONException;

public class CallPatrolDialog extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback {

    private final static String TAG = CallPatrolDialog.class.getSimpleName();
    public static final String ACTION_PatrolDialog_RESPONSE = "com.example.app.patrol.DIALOG_RESPONSE";
    public static final String EXTRA_RESULT = "extra_result";
    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private BroadcastReceiver receiver;
    private static final String Dialog_ClOSE_ACTION = "dialog_close";
    private final static int MSG_DISMISS_DIALOG = 10;
    private static final int MSG_CALL_STATUS_CHANGED = 11;
    private static final int MSG_CHECK_CALL_ALIVE = 12;

    private static final int STAT_CALLBACK_PERIOD = 1000; //milli seconds
    private static final int DEFAULT_DURATION = 30000;
    private static final int DEFAULT_TALKING_TIME = 180000; // 3 minutes
    private static final int VIDEO_HEIGHT = 352;
    private static final int VIDEO_WIDTH = 288;
    private static final String VIDEO_CODE_NAME = "H264 Baseline";
    public final static int DOOR_OPEN = 12;
    private int duration = DEFAULT_DURATION;

    private LayoutPlutoPatrolDialogBinding binding;
    private String dialNumber = "";
    private String currentFocus = "";
    public interface OnDialogShownListener {
        void onDialogShown();
    }

    private OnDialogShownListener listener;

    public void setOnDialogShownListener(OnDialogShownListener listener) {
        this.listener = listener;
    }
    public CallPatrolDialog(Context context, String s, String s1) {
    }


    private void onDialPadClicked(View view, String tag) {
        switch(tag) {
            case "0":
            case "1":
            case "2":
            case "3":
            case "4":
            case "5":
            case "6":
            case "7":
            case "8":
            case "9":
                dialNumber += tag;
                break;
            case "asterisk":
                dialNumber += "*";
                break;
            case "backspace":
                if(!dialNumber.isEmpty()) {
                    dialNumber = dialNumber.substring(0, dialNumber.length()-1);
                }
                break;
        }

        if( currentFocus == "dong") {
            if( dialNumber.length() > 4) {
                return;
            };
            binding.inputDong.setText(dialNumber);
        } else if( currentFocus == "ho") {
            if( dialNumber.length() > 4) {
                return;
            }
            binding.inputHo.setText(dialNumber);
        } else {
            if( dialNumber.length() == 3) {
                dialNumber += "-";
            }
            if( dialNumber.length() == 8) {
                dialNumber += "-";
            }
            if( dialNumber.length() > 13) {
                return;
            }
            binding.inputPhone.setText(dialNumber);
        }

    }

    private void setupBroadcastReceiver() {
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                Log.d(TAG, "onReceive()" + intent.getAction());
                if (CallSessionDialog.ACTION_DIALOG_RESPONSE.equals(intent.getAction())) {
                    Log.d(TAG, "onReceive()");
                    String result = intent.getStringExtra(CallSessionDialog.EXTRA_RESULT);
                    Message message = handler.obtainMessage();
                    message.what = DOOR_OPEN;
                    message.obj = result;
                    handler.sendMessage(message);
                }
            }
        };
    }
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = LayoutPlutoPatrolDialogBinding.inflate(inflater, container, true);

        binding.dialPad.setOnDigitClickListener(this::onDialPadClicked);
        binding.buttonCall.setOnClickListener(this::onCallResidentClicked);

        int savedUsageType = (int)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE,SettingsHelper.USAGE_RESIDENTIAL);
        Log.d(TAG, "onCreateView()" + savedUsageType);
        if( savedUsageType == SettingsHelper.USAGE_PARKING) {
            Log.d(TAG, "onCreateView() forcus 활성화");
            binding.inputDong.setFocusable(true);
            binding.inputDong.setClickable(true);
            binding.inputDong.setFocusableInTouchMode(true); // ← 이게 중요
            binding.inputDong.setClickable(true);            // 클릭해서 포커스 유도
            binding.inputDong.setCursorVisible(false);       // 커서는 숨김(원하실 때
        }
        binding.inputDong.setOnFocusChangeListener((v,hasFocus)->{
            if( hasFocus) {
                Log.d(TAG, "onCreateView() dong 활성화");
                currentFocus = "dong";
                dialNumber = "";
                binding.inputDongCard.setStrokeWidth(6);   // px 단위
                binding.inputHoCard.setStrokeWidth(0);   // px 단위
                binding.inputPhoneCard.setStrokeWidth(0);   // px 단위
            }

        });
        binding.inputHo.setOnFocusChangeListener((v,hasFocus)->{
            if( hasFocus) {
                currentFocus = "ho";
                dialNumber = "";
                binding.inputDongCard.setStrokeWidth(0);   // px 단위
                binding.inputHoCard.setStrokeWidth(6);   // px 단위
                binding.inputPhoneCard.setStrokeWidth(0);   // px 단위
            }
        });
        binding.inputPhone.setOnFocusChangeListener((v,hasFocus)->{
            if( hasFocus) {
                currentFocus = "phone";
                dialNumber = "";
                binding.inputDongCard.setStrokeWidth(0);   // px 단위
                binding.inputHoCard.setStrokeWidth(0);   // px 단위
                binding.inputPhoneCard.setStrokeWidth(6);   // px 단위
            }
        });
        binding.inputHo.post(()-> { binding.inputHo.requestFocus();});
        //binding.inputDong.post(()-> { binding.inputDong.requestFocus();});
        //binding.inputPhone.post(()-> { binding.inputPhone.requestFocus();});

        binding.buttonCall.setOnClickListener(v-> {

            Intent intent = new Intent(ACTION_PatrolDialog_RESPONSE);
            intent.putExtra(EXTRA_RESULT, "open");
            LocalBroadcastManager.getInstance(requireContext())
                    .sendBroadcast(intent);
            //resfulApi 호출
            try {
                RestFulApiRequestHelper.getInstance(getContext()).sendEntranceHistory(binding.inputDong.getText().toString(),
                        binding.inputHo.getText().toString(),
                        binding.inputPhone.getText().toString(),
                        "patrol","OK");
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
            dismiss();
                });
        setupBroadcastReceiver();
        return binding.getRoot();
    }
    private void onCallResidentClicked(View view) {

        if(binding.inputDong.getText().toString().isEmpty() ) {
            binding.inputDong.post(()-> { binding.inputDong.requestFocus();});
            UserNotifyDialog.newInstance(" 동을 정확하게 입력해 주세요")
                    .show(getParentFragmentManager(), "call_error");
            return;
        }
        if(binding.inputHo.getText().toString().isEmpty()) {
            binding.inputHo.post(()-> { binding.inputHo.requestFocus();});
//            binding.primaryText.setText("")
//            UserNotifyDialog.newInstance("호수를 정확하게 입력해 주세요")
//                    .show(getParentFragmentManager(), "call_error");
            return;
        }

        try {
            SoundHelper.voicePlayer(requireActivity().getApplicationContext(), SoundHelper.VOICE_WALLPAD_CALL, false);

            String building = binding.inputDong.getText().toString();
            String unit = binding.inputHo.getText().toString();
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    //
                    if (isAdded()) {
                        try {
                            NewCallSessionDialog.residentCall(building, unit, RemoteDevice.INTERPHONE)
                                    .show(getParentFragmentManager(), "resident_calls");
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                if (isAdded()) {
                                    dismiss(); // 또는 dismissAllowingStateLoss();
                                }
                            },1000);
                        } catch (IllegalStateException e) {
                            Log.w("CallUnitDialog", "Cannot show dialog - fragment not attached", e);
                        }
                    }
                }
            }, 1000); // 2초 후 실행


        } catch(StringIndexOutOfBoundsException e) {
            Log.e(TAG, "onCallResidentClicked() : " + e.getMessage());

        }

       //openCallViewActivity();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.inputDong.setText(SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,"101").toString());
        binding.inputHo.setText("");
        binding.inputDong.setInputType(0);
        binding.inputHo.setInputType(0);
        binding.inputPhone.setInputType(0);

        currentFocus = "dong";


    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        // The only reason you might override this method when using onCreateView() is
        // to modify any dialog characteristics. For example, the dialog includes a
        // title by default, but your custom layout might not need it. So here you can
        // remove the dialog title, but you must call the superclass to get the Dialog.
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);
        setStyle(STYLE_NO_FRAME, R.style.Europa_Fragment_CommonDialog);
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();

        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();

            // 1. 어두운 배경 제거
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);

            // 2. 배경 완전 투명하게
            //window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setBackgroundDrawable(
                    new ColorDrawable(Color.parseColor("#80000000"))  // #AARRGGBB 형태
            );

            dialog.setCanceledOnTouchOutside(false); // 👈 외부 터치 시 닫히지 않도록 설정
        }


    }

    @Override
    public void onResume() {
        super.onResume();
        // 반드시 Resume 안에서 실행해야 한다.
        binding.inputDong.setText(SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,"101").toString());
        if(getDialog() != null  && getDialog().getWindow() != null)
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        IntentFilter filter = new IntentFilter(CallSessionDialog.ACTION_DIALOG_RESPONSE);
        LocalBroadcastManager.getInstance(requireContext())
                .registerReceiver(receiver, filter);
        refreshDismissMessage();

        if (listener != null) listener.onDialogShown();
    }
    @Override
    public void onPause() {
        super.onPause();
        LocalBroadcastManager.getInstance(requireContext()).unregisterReceiver(receiver);
    }

    @Override
    public void onDestroyView() {

        // 이후 MSG_DISMISS_DIALOG 가  불릴 경우 App Crash
        handler.removeCallbacksAndMessages(null);
        super.onDestroyView();
    }

    @Override
    public boolean handleMessage(@NonNull Message message) {
        if(message.what == MSG_DISMISS_DIALOG || message.what == DOOR_OPEN) {
            if (getDialog() != null && getParentFragmentManager() != null &&
                    !getParentFragmentManager().isStateSaved()) {
                dismiss();
            }
        }
        return false;
    }

    private void refreshDismissMessage() {
        handler.removeCallbacksAndMessages(null);
        handler.sendEmptyMessageDelayed(MSG_DISMISS_DIALOG, 30000);
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        // 정리 작업
        Log.d(TAG, "onDismiss()");
        Intent intent = new Intent(LauncherApp.ACTION_KEY_DOWN_EVENT);
        LocalBroadcastManager.getInstance(requireContext())
                .sendBroadcast(intent);
    }
}
