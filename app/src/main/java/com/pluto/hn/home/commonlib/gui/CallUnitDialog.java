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
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.Camera2StillCapture;
import com.pluto.hn.home.commonlib.helper.ImageUploader;
import com.pluto.hn.home.commonlib.helper.QuickStillCapture;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.model.RemoteDevice;
import com.pluto.hn.home.databinding.LayoutPlutoCallDialogBinding;
import com.pluto.hn.home.settings.UserNotifyDialog;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CallUnitDialog extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback {

    private final static String TAG = CallUnitDialog.class.getSimpleName();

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

    private LayoutPlutoCallDialogBinding binding;
    private String dialNumber = "";
    private String currentFocus = "";

    public interface OnDialogShownListener {
        void onDialogShown();
    }

    private OnDialogShownListener listener;

    public void setOnDialogShownListener(OnDialogShownListener listener) {
        this.listener = listener;
    }

    public CallUnitDialog(Context context, String s, String s1) {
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
            binding.inputDong.setText(dialNumber);
        } else {
            binding.inputHo.setText(dialNumber);
        }

    }

    private void setupBroadcastReceiver() {
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                Log.d(TAG, "onReceive()" + intent.getAction());
                if (CallSessionDialog_WebRTC.ACTION_DIALOG_RESPONSE.equals(intent.getAction())) {
                    Log.d(TAG, "onReceive()");
                    String result = intent.getStringExtra(CallSessionDialog_WebRTC.EXTRA_RESULT);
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
        binding = LayoutPlutoCallDialogBinding.inflate(inflater, container, true);

        binding.dialPad.setOnDigitClickListener(this::onDialPadClicked);
        binding.buttonCall.setOnClickListener(this::onCallResidentClicked);

        int type = (int) SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_RESIDENTIAL);
        switch(type) {
            case SettingsHelper.USAGE_RESIDENTIAL:
                binding.inputDong.setFocusable(false);
                binding.inputDong.setCursorVisible(false);
                binding.inputDong.setClickable(false);
                binding.inputDong.setLongClickable(false);
                break;
            case SettingsHelper.USAGE_COMMON_PUBLIC:
            case SettingsHelper.USAGE_PARKING:
                break;
//            case SettingsHelper.USAGE_ROOFTOP:
//                binding.usageGroup1.setSelected("roof_top");
//                break;
        }

        binding.inputDong.setOnFocusChangeListener((v,hasFocus)->{
            if( hasFocus) {
                currentFocus = "dong";
                dialNumber = "";

            }
        });
        binding.inputHo.setOnFocusChangeListener((v,hasFocus)->{
            if( hasFocus) {
                currentFocus = "ho";
                dialNumber = "";
            }
        });
        binding.inputHo.post(()-> { binding.inputHo.requestFocus();});

        binding.buttonClose.setOnClickListener(v-> {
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

            String aptName = (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE, "1234");
            String filePath = StorageHelper.getMediaStoragePath(StorageHelper.PATH_VISITOR);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss", Locale.getDefault());
            String timeString =  sdf.format(new Date());
            filePath += String.format(Locale.getDefault(),
                    "%s/%s/%s/%s.jpg",
                    aptName,
                    binding.inputDong.getText().toString(),
                    binding.inputHo.getText().toString(),
                    timeString);

            if(StringHelper.isAnyEmpty(aptName, binding.inputDong.getText().toString(), binding.inputHo.getText().toString(),filePath)) {
                Log.e(TAG, "Save snapshot skipped: not configured");
                return;
            }

            File dir = new File(filePath).getParentFile();
            if(dir == null) {
                Log.e(TAG, "Failed to access dir: " + filePath);
                return;
            }
            // 상위 디렉터리까지 모두 생성
            if(!dir.exists() && !dir.mkdirs()) {
                Log.e(TAG, "Failed to create dir: " + dir.getAbsolutePath());
                return;
            }



            Log.d("Camera2StillCapture", "trying: " );
            File out = new File(filePath);

//            Camera2StillCapture.captureOne(
//                    requireContext(), 0, 0, 0, new File(filePath), 90,
//                    new Camera2StillCapture.Callback() {
//                        @Override public void onSuccess(File f) {
//                            // ← 여기 도달 = 파일 저장 끝 + 카메라 완전 반납(onClosed까지)
//                            Log.d("Camera2StillCapture", "onSuccess:: " );
//                            callDialog();
//                        }
//                        @Override public void onError(Exception e) {
//                            callDialog();
//                        }
//                    }
//            );
            QuickStillCapture.captureOne(
                    requireContext(),
                    /*cameraIndex*/ 0,                // 0: 후면, 1: 전면 (단말 마다 다를 수 있음)
                    new File(filePath),
                    /*jpegQuality*/ 85,
                    new QuickStillCapture.Callback() {
                        @Override public void onSuccess(File f) { /* 여기서 다음 단계 진행 (반납 완료 상태) */
                            Log.d("Camera2StillCapture", "onSuccess:: " + f.getAbsolutePath() );
                            callDialog(f);

                        }
                        @Override public void onError(Exception e) { /* 에러 처리 */
                            callDialog(null);
                        }
                    }
            );

        } catch (Exception e) {
            Log.e(TAG, "Camera2StillCapture() : " + e.getMessage());
        }
    }

    private void callDialog(File f) {
        try {
            SoundHelper.voicePlayer(requireActivity().getApplicationContext(), SoundHelper.VOICE_WALLPAD_CALL, false);

            String building = binding.inputDong.getText().toString();
            String unit = binding.inputHo.getText().toString();
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    //
                    if (isAdded()) {
                        String building = binding.inputDong.getText().toString();
                        String unit = binding.inputHo.getText().toString();
                        try {
                            NewCallSessionDialog.residentCall(building, unit, RemoteDevice.INTERPHONE)
                                    .show(getParentFragmentManager(), "resident_calls");

                           if(f != null) {
                               ImageUploader.sendImage(
                                       "https://gayosmarthome.bluen.co.kr/lobbyphone/snapshot/update",
                                       f,
                                       (String)SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE, "1234"),
                                       (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE, "1234"),
                                       building,
                                       unit,
                                       getContext()
                               );
                               Log.d(TAG, "ImageUploader.sendImage()");
                           }
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                if (isAdded()) {
                                    dismiss(); // 또는 dismissAllowingStateLoss();
                                }
                            }, 1000);
                        } catch (IllegalStateException e) {
                            Log.w("CallUnitDialog", "Cannot show dialog - fragment not attached", e);
                        }
                    }
                }
            }, 1000); // 2초 후 실행


        } catch(StringIndexOutOfBoundsException e) {
            Log.e(TAG, "onCallResidentClicked() : " + e.getMessage());

        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.inputDong.setText(SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,"101").toString());
        binding.inputHo.setText("");
        binding.inputDong.setInputType(0);
        binding.inputHo.setInputType(0);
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
        IntentFilter filter = new IntentFilter(CallSessionDialog_WebRTC.ACTION_DIALOG_RESPONSE);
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
        //등록된 message 나 Callback 을 지워준다.
        //이후 MSG_DISMISS_DIALOG 가  불릴 경우 App Crash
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
