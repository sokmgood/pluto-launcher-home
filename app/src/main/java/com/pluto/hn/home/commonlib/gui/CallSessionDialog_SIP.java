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
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.text.Html;
import android.util.Log;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;
import com.pluto.h323.stack.H323ServiceHelper;
import com.pluto.h323.stack.IH323StackCallback;
import com.pluto.h323.stack.event.InviteEventArgs;
import com.pluto.h323.stack.event.StackEventArgs;
import com.pluto.h323.stack.media.GLVideoSink;
import com.pluto.h323.stack.media.LocalVideoReader;
import com.pluto.h323.stack.media.RemoteVideoPlayer;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StorageHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.model.CallStatus;
import com.pluto.hn.home.commonlib.model.RemoteDevice;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.LayoutPlutoCommonDialogBinding;
import com.pluto.hn.home.databinding.LayoutPlutoCommonDialogSipBinding;
import com.pluto.hn.home.service.AudioService;
import com.pluto.hn.home.service.CallStackService;
import com.pluto.pjsip2.stack.SipCallAgent;
import com.pluto.pjsip2.stack.SipStackService;
import com.pluto.pjsip2.stack.VideoSurfaceViewHandler;

import org.pjsip.pjsua2.CallInfo;
import org.pjsip.pjsua2.CallMediaInfo;
import org.pjsip.pjsua2.CallMediaInfoVector;
import org.pjsip.pjsua2.CallOpParam;
import org.pjsip.pjsua2.OnCallMediaEventParam;
import org.pjsip.pjsua2.OnInstantMessageParam;
import org.pjsip.pjsua2.OnTimerParam;
import org.pjsip.pjsua2.VideoMedia;
import org.pjsip.pjsua2.VideoWindow;
import org.pjsip.pjsua2.pjmedia_orient;
import org.pjsip.pjsua2.pjsip_inv_state;
import org.pjsip.pjsua2.pjsip_status_code;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CallSessionDialog_SIP extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback, SipStackService.ServiceListener {

    private final static String TAG = CallSessionDialog_SIP.class.getSimpleName();
    private static final org.slf4j.Logger log = LoggerFactory.getLogger(CallSessionDialog_SIP.class);

    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private final static int MSG_DISMISS_DIALOG = 10;
    private static final int MSG_CHECK_CALLING_TIMEOUT = 12;
    private static final int MSG_AUDIO_VOLUME_CHANGED = 13;
    private static final int STAT_CALLBACK_PERIOD = 1000; //milli seconds
    private static final int DEFAULT_DURATION = 30000;
    private static final int DEFAULT_TALKING_TIME = 180000 * 10; // 3 minutes (test 30 minutes)
    private static final boolean ENABLE_VIDEO = true;
    private static final int VIDEO_HEIGHT = 352;
    private static final int VIDEO_WIDTH = 288;
    private static final String VIDEO_CODE_NAME = "H264 Baseline";
    public static final String ACTION_DIALOG_RESPONSE = "action_CallSessionDialog_response";
    public static final String EXTRA_RESULT = "extra_result";

    private static final int H323_DEFAULT_PORT = 1720;

    private static final int MSG_CALL_STATUS_INCOMING = 100;
    private static final int MSG_CALL_STATUS_RINGING = 101;
    private static final int MSG_CALL_STATUS_CONNECTED = 102;
    private static final int MSG_CALL_STATUS_TERMINATED = 103;
    private static final int MSG_CALL_OPEN_DOOR_REQUEST = 10000;

    private static final int MSG_CALL_REGISTER_CALLBACK = 200;
    private LayoutPlutoCommonDialogSipBinding binding;

    private RemoteDevice remoteDevice;
    private String remoteType;
    private String peerBuilding;
    private String peerUnit;
    private String peerIpAddress;
    private CallStatus callStatus;
    private View localVideoView;

    private SipStackService serviceBinder;
    private SipCallAgent currentCallAgent;
    private CallInfo currentCallInfo;

    private VideoSurfaceViewHandler localVideoHandler;
    private VideoSurfaceViewHandler remoteVideoHandler;
    private int localFrameDropCount = 0; // drop 5 frames

    private int displayOrientation = pjmedia_orient.PJMEDIA_ORIENT_UNKNOWN; // 현재 디스플레이 방향


    public static CallSessionDialog_SIP officeCall(String dong, String ho) {
        return new CallSessionDialog_SIP(dong, ho, RemoteDevice.OFFICEPHONE);
    }

    public static CallSessionDialog_SIP securityCall(String dong, String ho) {
        return new CallSessionDialog_SIP(dong, ho, RemoteDevice.GUARDPHONE);
    }

    public static CallSessionDialog_SIP residentCall(String dong, String ho) {
        return new CallSessionDialog_SIP(dong, ho, RemoteDevice.INTERPHONE);
    }

    //TODO: get the IP address for the dong, ho
    public String getIpAddressFor(String dong, String ho) {
        //return "192.168.0.67";
        if( ho.equals("201")) {
            return "10.3.1.100";
        } else if( ho.equals("805")) {
            return "192.168.0.67";
        } else {
            return "10.10.10.10";
        }
    }

    public CallSessionDialog_SIP(String dong, String ho,
                                 RemoteDevice remoteDevice) {
        super();
        if(LauncherApp.getInstance() != null) {
            Bundle bundle = new Bundle();
            bundle.putString("addressDong", dong);
            bundle.putString("addressHo", ho);
            bundle.putString("ipAddress", getIpAddressFor(dong, ho));
            bundle.putString("remoteDevice", remoteDevice.toString());
            setArguments(bundle);
        }
    }

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            Log.d(TAG, "Service connected: " + name);
            SipStackService.LocalBinder binder = (SipStackService.LocalBinder) service;
            serviceBinder = binder.getService();
            serviceBinder.registerServiceListener(CallSessionDialog_SIP.this);
            if(serviceBinder.getStackStatus()) {
                Log.d(TAG, "sip stack already started");
                // set video orientation based on current display rotation
                Display display = requireContext().getDisplay();
                int rotation = display.getRotation();

                switch (rotation) {
                    case Surface.ROTATION_0:   // Portrait
                        displayOrientation = pjmedia_orient.PJMEDIA_ORIENT_NATURAL;
                        break;
                    case Surface.ROTATION_90:  // Landscape, home button on the right
                        displayOrientation = pjmedia_orient.PJMEDIA_ORIENT_ROTATE_90DEG;
                        break;
                    case Surface.ROTATION_180:
                        displayOrientation = pjmedia_orient.PJMEDIA_ORIENT_ROTATE_90DEG;
                        break;
                    case Surface.ROTATION_270: // Landscape, home button on the left
                        displayOrientation = pjmedia_orient.PJMEDIA_ORIENT_ROTATE_270DEG;
                        break;
                    default:
                        displayOrientation = pjmedia_orient.PJMEDIA_ORIENT_UNKNOWN;
                }

                serviceBinder.setVideoOrientation(displayOrientation);
                handler.removeMessages(MSG_DISMISS_DIALOG);
                postServiceConnected();
            }
            // pjsipService의 public 메서드 직접 호출 가능
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            Log.d(TAG, "Service disconnected: " + name);
            if(serviceBinder != null)
                serviceBinder.unregisterServiceListener(CallSessionDialog_SIP.this);
            serviceBinder = null;
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = LayoutPlutoCommonDialogSipBinding.inflate(inflater, container, true);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.buttonLayout.setOnClickListener( v -> {
            hangupCall();
        });

        binding.callVolume.addOnChangeListener(new Slider.OnChangeListener() {
            @Override
            public void onValueChange(@NonNull Slider slider, float value, boolean fromUser) {
                handler.removeMessages(MSG_AUDIO_VOLUME_CHANGED);
                Message msg = handler.obtainMessage(MSG_AUDIO_VOLUME_CHANGED);
                msg.arg1 = (int)value;
                handler.sendMessageDelayed(msg, 300);
            }
        });

        localVideoHandler = new VideoSurfaceViewHandler(binding.localVideo);
        remoteVideoHandler = new VideoSurfaceViewHandler(binding.remoteVideo);
        localVideoHandler.setOnVideoFrameListener((textureView, frameCount) -> {
            if (frameCount == 20) { // around 1 second later
                saveLocalSnapShot(textureView);
            }
        });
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
        // need to set timer for preparing fail to connect sip stack service
        handler.sendEmptyMessageDelayed(MSG_DISMISS_DIALOG, 5000);
        // bind sip stack service
        Intent intent = new Intent(SipStackService.class.getCanonicalName());
        intent.setClassName(requireContext().getPackageName(),
                SipStackService.class.getCanonicalName());
        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
        // 다이얼로그에 아이콘과 문구를 그리기 위해 먼저 arguments를 처리한다.
        processCallRequest();
    }

    @Override
    public void onStop() {
        super.onStop();
        // unbind sip stack service explicitly (without this, it may cause application crash)
        if(serviceBinder != null)
            serviceBinder.unregisterServiceListener(CallSessionDialog_SIP.this);
        requireContext().unbindService(serviceConnection);
    }

    private void processCallRequest() {
        if(getArguments() != null) {
            remoteType = getArguments().getString("remoteDevice");
            peerBuilding = getArguments().getString("addressDong");
            peerUnit = getArguments().getString("addressHo");
            peerIpAddress = getArguments().getString("ipAddress");
            Log.d(TAG, "getArguments() -> remoteType = " + remoteType + " dong = " + peerBuilding + " ho = " + peerUnit);
            if(RemoteDevice.GUARDPHONE.toString().equals(remoteType)) {
                remoteDevice = RemoteDevice.GUARDPHONE;
            }
            else if(RemoteDevice.OFFICEPHONE.toString().equals(remoteType)) {
                remoteDevice = RemoteDevice.OFFICEPHONE;
            }
            else if(RemoteDevice.INTERPHONE.toString().equals(remoteType)
                    && (!StringHelper.isEmpty(peerBuilding) && !StringHelper.isEmpty(peerUnit))) {
                remoteDevice = RemoteDevice.INTERPHONE;
            } else {
                Snackbar.make(binding.getRoot(), "동/호 정보를 확인하고 다시 시도해주세요.",Snackbar.LENGTH_SHORT).show();
                setCallStatus(CallStatus.TERMINATING);
                return;
            }
            setCallStatus(CallStatus.DIALING);
        }
    }

    private void postServiceConnected() {
        if(remoteDevice == RemoteDevice.GUARDPHONE) {
            startSecurityCall(peerIpAddress);
        }
        else if(remoteDevice == RemoteDevice.OFFICEPHONE) {
            startOfficeCall(peerIpAddress);
        }
        else if(remoteDevice == RemoteDevice.INTERPHONE
                && (!StringHelper.isEmpty(peerBuilding) && !StringHelper.isEmpty(peerUnit))) {
            startOutgoingCall(peerBuilding, peerUnit, peerIpAddress, remoteDevice);
        } else {
            Snackbar.make(binding.getRoot(), "동/호 정보를 확인하고 다시 시도해주세요.",Snackbar.LENGTH_SHORT).show();
            setCallStatus(CallStatus.TERMINATING);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // 반드시 Resume 안에서 실행해야 한다.
        if(getDialog() != null  && getDialog().getWindow() != null)
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    private void startOutgoingCall(String building, String unit, String ipAddress, RemoteDevice device) {
        // you don't need to know the device ip address
        if(makeCall(building, unit, ipAddress, device)) {
            setCallStatus(CallStatus.DIALING);
        } else {
            setCallStatus(CallStatus.TERMINATING);
        }
    }


    private void startSecurityCall(String ipAddress) {
        peerBuilding = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        peerUnit = "0001";
        if(makeCall(peerBuilding, peerUnit, ipAddress, RemoteDevice.GUARDPHONE))
            setCallStatus(CallStatus.DIALING);
        else
            setCallStatus(CallStatus.TERMINATING);
    }

    private void startOfficeCall(String ipAddress) {
        peerBuilding = "0100";
        peerUnit = "0001";
        if(makeCall(peerBuilding, peerUnit, ipAddress, RemoteDevice.OFFICEPHONE)) {
            setCallStatus(CallStatus.DIALING);
        } else {
            setCallStatus(CallStatus.TERMINATING);
        }
    }

    private boolean makeCall(String building, String unit, String peerIp, RemoteDevice peerDevice) {
        // TODO: get remote port number
        int remotePort = 5060;

        int volume = (int)SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5);
        CallStackService.startRinging(volume); // always ringing
        try {
            if (serviceBinder != null) {
                String remoteAlias = String.format("%05d%05d", Integer.parseInt(building), Integer.parseInt(unit));
                Log.d(TAG, "making a call to remote:" + remoteAlias + " (" + peerIp + "@" + remotePort + ")");
                String peerUri;
                if(serviceBinder.getRegistrationStatus())
                    peerUri = "sip:" + remoteAlias + "@" + serviceBinder.getServerHost();
                else
                    peerUri = "sip:" + remoteAlias + "@" + peerIp + ":" + remotePort;

                try {
                    currentCallAgent = serviceBinder.makeCall(peerUri); // 서비스에 구현 필요
                } catch ( Exception e) {
                    currentCallAgent = null;
                    Snackbar.make(binding.getRoot(),
                            getString(R.string.video_call_failed) + ": " + e.getMessage(),
                            Snackbar.LENGTH_LONG).show();
                    return false;
                }
                handler.sendEmptyMessageDelayed(MSG_CHECK_CALLING_TIMEOUT, DEFAULT_DURATION);
                Snackbar.make(binding.getRoot(), "Making a call to remote....",
                        Snackbar.LENGTH_SHORT).show();
                return true;
            }
            else {
                Snackbar.make(binding.getRoot(), "SIP Service is not ready",
                        Snackbar.LENGTH_SHORT).show();
            }
        } catch (NumberFormatException e) {
            Snackbar.make(binding.getRoot(), "Remote Port is not a number",
                    Snackbar.LENGTH_SHORT).show();
        }
        return false;
    }

    @NonNull
    private CallOpParam getCallOpParam() {
        int code = pjsip_status_code.PJSIP_SC_OK;
        if(currentCallInfo != null) {
            switch(currentCallInfo.getState()) {
                case pjsip_inv_state.PJSIP_INV_STATE_INCOMING:
                    code = pjsip_status_code.PJSIP_SC_DECLINE; // 수신 통화 거절
                    break;
                case pjsip_inv_state.PJSIP_INV_STATE_EARLY:
                case pjsip_inv_state.PJSIP_INV_STATE_CONNECTING:
                case pjsip_inv_state.PJSIP_INV_STATE_CONFIRMED:
                case pjsip_inv_state.PJSIP_INV_STATE_CALLING:
                    code = pjsip_status_code.PJSIP_SC_OK; // 연결된 통화 종료
                    break;
            }
        }

        CallOpParam prm = new CallOpParam();
        prm.setStatusCode(code);
        return prm;
    }

    private void hangupCall() {
        CallStackService.stopRinging();
        if (serviceBinder != null && currentCallAgent != null) {
            localVideoHandler.resetVideoWindow();
            remoteVideoHandler.resetVideoWindow();

            CallOpParam prm = getCallOpParam();
            try {
                currentCallAgent.hangup(prm);
                // CallAgent needs to be deleted after hanging up. but it needs some time.
                Snackbar.make(binding.getRoot(), getString(R.string.call_ended), Snackbar.LENGTH_SHORT).show();
            } catch (Exception e) {
                Log.e(TAG, getString(R.string.call_hangup_failed) + e.getMessage());
                Snackbar.make(binding.getRoot(), getString(R.string.call_hangup_failed) + e.getMessage(), Snackbar.LENGTH_LONG).show();
                setCallStatus(CallStatus.TERMINATING);
            }
        } else {
            dismiss();
            Log.e(TAG, getString(R.string.no_active_call));
            Snackbar.make(binding.getRoot(), getString(R.string.no_active_call), Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean handleMessage(@NonNull Message message) {
        switch(message.what) {
            case MSG_DISMISS_DIALOG:
            case MSG_CHECK_CALLING_TIMEOUT: {
                handler.removeMessages(MSG_CHECK_CALLING_TIMEOUT);
                setCallStatus(CallStatus.TERMINATING);
                break;
            }
            case MSG_CALL_OPEN_DOOR_REQUEST: {
                Log.d(TAG, "open door request");
                setCallStatus(CallStatus.TERMINATING);
                Intent intent = new Intent(ACTION_DIALOG_RESPONSE);
                intent.putExtra(EXTRA_RESULT, "lobby-door-open");
                Context ctx = getContext();
                if (ctx != null && isAdded()) {
                    LocalBroadcastManager.getInstance(ctx)
                            .sendBroadcast(intent);
                    // 안전하게 처리
                }
                break;
            }
            case MSG_AUDIO_VOLUME_CHANGED: {
                // THIS IS NOT WORKING
//                if(peerConnectionClient != null)
//                    peerConnectionClient.setAudioVolume(message.arg1);
                break;
            }
        }
        return false;
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        Intent intent = new Intent(LauncherApp.ACTION_KEY_DOWN_EVENT);
        LocalBroadcastManager.getInstance(requireContext())
                .sendBroadcast(intent);
    }

    private void setCallStatus(CallStatus status) {
        switch (status) {
            case DIALING:
                // audio is controlled automatically on the H323 stack
                // fallthrough
            case RINGING: {
                SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, true);
                switch (remoteDevice) {
                    case OFFICEPHONE:
                        binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_4);
                        binding.primaryText.setText(Html.fromHtml("<font color='#26c6da'>관리사무소</font>와<br>호출 중 입니다.", 0));
                        binding.secondaryText.setText(R.string.phrase_wait);
                        break;
                    case GUARDPHONE:
                        binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_3);
                        binding.primaryText.setText(Html.fromHtml("<font color='#26c6da'>경비실</font>을<br>호출 중 입니다.", 0));
                        binding.secondaryText.setText(R.string.phrase_wait);
                        break;
                    case INTERPHONE:
                        String primaryMsg = String.format(Locale.getDefault(),
                                "<font color='#26c6da'>%s</font>동 <font color='#26c6da'>%s</font>호를<br>호출 중 입니다.",
                                peerBuilding, peerUnit);
                        binding.imageView.setImageResource(R.drawable.icon_interphone);
                        binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                        binding.secondaryText.setText(R.string.phrase_wait);
                        break;
                }
                break;
            }
            case CONNECTED:
                if(callStatus != status) {
                    CallStackService.stopRinging(); // stops ringing
                    CallStackService.setAudioManagerInCallMode();
                    int callDuration = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_MAX_DURATION, DEFAULT_TALKING_TIME);
                    int callVolume = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME, 5);
                    Logger.e(TAG, "setting the call volume = " + callVolume);
                    handler.removeMessages(MSG_CHECK_CALLING_TIMEOUT);
                    handler.sendEmptyMessageDelayed(MSG_CHECK_CALLING_TIMEOUT, callDuration);
                    // audio is controlled automatically on the H323 stack
                    //AudioService.setAudioDefaultMixerVolume(); // adjust mic gain (H/W)
                    AudioService.setAudioH323MixerVolume(); // adjust mic gain (H/W)
                    switch(remoteDevice) {
                        case OFFICEPHONE:
                            binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_4);
                            binding.primaryText.setText(Html.fromHtml("<font color='#26c6da'>관리사무소</font>와<br>연결 되었습니다.", 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                        case GUARDPHONE:
                            binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_3);
                            binding.primaryText.setText(Html.fromHtml("<font color='#26c6da'>경비실</font>을<br>연결 되었습니다", 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                        case INTERPHONE:
                            String primaryMsg = String.format(Locale.getDefault(),
                                    "<font color='#26c6da'>%s</font>동 <font color='#26c6da'>%s</font>호와<br>연결 되었습니다",
                                    peerBuilding, peerUnit );
                            binding.imageView.setImageResource(R.drawable.icon_user);
                            binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                    }
                }
                break;
            case TERMINATING:
                SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
                CallStackService.stopRinging(); // stops ringing
                CallStackService.setAudioManagerNormalMode();
                if(callStatus != status) {
                    if(callStatus != CallStatus.CONNECTED) {
                        switch (remoteDevice) {
                            case OFFICEPHONE:
                                binding.imageView.setImageResource(R.drawable.icon_terminating);
                                binding.primaryText.setText(Html.fromHtml("<font color='#26c6da'>관리사무소</font>가<br>호출되지 않았습니다.", 0));
                                binding.secondaryText.setText(R.string.retry_calling_office);
                                break;
                            case GUARDPHONE:
                                binding.imageView.setImageResource(R.drawable.icon_terminating);
                                binding.primaryText.setText(Html.fromHtml("<font color='#26c6da'>경비실</font>이<br>호출되지 않았습니다.", 0));
                                binding.secondaryText.setText(R.string.retry_calling_security);
                                break;
                            case INTERPHONE:
                                String primaryMsg = String.format(Locale.getDefault(),
                                        "<font color='#26c6da'>%s</font>동 <font color='#26c6da'>%s</font>호가<br>호출되지 않았습니다.",
                                        peerBuilding, peerUnit);
                                binding.imageView.setImageResource(R.drawable.icon_user_terminating);
                                binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                                binding.secondaryText.setText(R.string.retry_calling_resident);
                                break;
                        }
                    }
                }
                handler.removeCallbacksAndMessages(null);
                handler.postDelayed(this::dismiss, 500);
                break;
        }

        callStatus = status;
    }


    private void runOnUiThread(Runnable runnable) {
        if(getActivity() != null) {
            getActivity().runOnUiThread(runnable);
        } else {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                runnable.run();
            } else {
                new Handler(Looper.getMainLooper()).post(runnable);
            }
        }
    }

    /* sip stack listener */
    @Override
    public void onNotifyStackStatus(boolean started) {
        Log.d(TAG, "Stack started: " + started);
    }

    /* sip stack listener */
    @Override
    public void onNotifyRegState(int code, String reason, long expiration) {
        Log.d(TAG, "Registration state changed: " + code + ", " + reason + ", " + expiration);
    }

    /* sip stack listener */
    @Override
    public void onNotifyIncomingCall(SipCallAgent callAgent) {
        // this is not happening in the lobby phone.
        try {
            Log.d(TAG, "incoming call from: " + callAgent.getInfo().getRemoteUri());
        } catch (Exception e) {
            Log.e(TAG, getString(R.string.get_call_info_failed) + ": " + e.getMessage());
        }
        CallOpParam prm = new CallOpParam(true);
        runOnUiThread(() -> {
            if (currentCallAgent != null) {
                Log.d(TAG, getString(R.string.already_in_call));
                prm.setStatusCode(pjsip_status_code.PJSIP_SC_BUSY_HERE);
                try {
                    callAgent.hangup(prm); // 수신 통화 종료
                    callAgent.delete();
                } catch (Exception e) {
                    Log.e(TAG, getString(R.string.call_hangup_failed) + e.getMessage());
                }
                Snackbar.make(binding.getRoot(), getString(R.string.already_in_call), Snackbar.LENGTH_SHORT).show();
                return;
            }
            currentCallAgent = callAgent; // 새 통화 에이전트 설정
            prm.setStatusCode(pjsip_status_code.PJSIP_SC_RINGING);
            //askAnswerOrReject();
        });
    }

    /* sip stack listener */
    @Override
    public void onNotifyCallState(SipCallAgent callAgent, boolean maybeTerminated) {
        if (currentCallAgent != null && callAgent.getId() != currentCallAgent.getId()) {
            Log.e(TAG, "onNotifyCallState: "
                    + getString(R.string.not_current_call_agent)
                    + ", currentCallAgent: " + (currentCallAgent != null ? currentCallAgent.getId() : "null")
                    + ", callAgent: " + callAgent.getId());
            return;
        }
        int callState = pjsip_inv_state.PJSIP_INV_STATE_NULL; // 기본 상태는 연결 해제
        try {
            currentCallInfo = callAgent.getInfo();
            callState = currentCallInfo.getState();
        } catch (Exception e) {
            if(maybeTerminated && currentCallAgent != null) {
                Log.d(TAG, "Call terminated, deleting CallAgent: " + currentCallAgent.getId());
                callState = pjsip_inv_state.PJSIP_INV_STATE_DISCONNECTED; // 연결 해제 상태로 설정
            } else {
                Log.e(TAG,  "Failed to get call info: " + e.getMessage());
                return; // 예외 발생 시 더 이상 진행하지 않음
            }
        }

        final int finalCallState = callState;
        runOnUiThread(() -> {
            Log.d(TAG, "Call state changed: " + finalCallState);
            switch (finalCallState) {
                case pjsip_inv_state.PJSIP_INV_STATE_CALLING:
                    Log.d(TAG, getString(R.string.call_calling));
                    setCallStatus(CallStatus.RINGING);
                    currentCallAgent = callAgent;
                    break;
                case pjsip_inv_state.PJSIP_INV_STATE_INCOMING:
                    Log.d(TAG, getString(R.string.call_incoming));
                    break;
                case pjsip_inv_state.PJSIP_INV_STATE_CONNECTING:
                    Log.d(TAG, getString(R.string.call_connecting));
                    break;
                case pjsip_inv_state.PJSIP_INV_STATE_EARLY:
                    Log.d(TAG, getString(R.string.call_early));
                    break;
                case pjsip_inv_state.PJSIP_INV_STATE_CONFIRMED:
                    Log.d(TAG, getString(R.string.call_confirmed));
                    setCallStatus(CallStatus.CONNECTED);
                    Snackbar.make(binding.getRoot(), getString(R.string.call_confirmed), Snackbar.LENGTH_SHORT).show();
                    break;
                case pjsip_inv_state.PJSIP_INV_STATE_DISCONNECTED:
                    Log.d(TAG, getString(R.string.call_disconnected));
                    Snackbar.make(binding.getRoot(), getString(R.string.call_disconnected), Snackbar.LENGTH_SHORT).show();
                    setCallStatus(CallStatus.TERMINATING);
                    currentCallAgent.delete();
                    currentCallAgent = null;
                    break;
            }
        });
    }

    private void saveLocalSnapShot(TextureView textureView) {
        if(textureView == null || !textureView.isAvailable()) {
            Log.e(TAG, "TextureView is not available for snapshot");
            return;
        }
        final Bitmap bitmap = textureView.getBitmap();
        if (bitmap != null) {
            new Thread(() -> {
                // save bitmap to file
                String aptName = (String) SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_CODE, "1234");
                String filePath = StorageHelper.getMediaStoragePath(StorageHelper.PATH_VISITOR);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss", Locale.getDefault());
                String timeString = sdf.format(new Date());
                filePath += String.format(Locale.getDefault(),
                        "%s/%s/%s/%s.jpg", aptName, peerBuilding, peerUnit, timeString);

                if (StringHelper.isAnyEmpty(aptName, peerBuilding, peerUnit, filePath)) {
                    Log.e(TAG, "Save snapshot skipped: not configured");
                    return;
                }

                File dir = new File(filePath).getParentFile();
                if(dir == null) {
                    Log.e(TAG, "Cannot access the directory: " + filePath);
                    return;
                }
                if (!dir.exists() && !dir.mkdirs()) {
                    // 상위 디렉터리까지 모두 생성
                    Log.e(TAG, "Failed to create directory: " + dir.getAbsolutePath());
                    return;
                }

                File file = new File(filePath);
                try (FileOutputStream out = new FileOutputStream(file)) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
                    Log.i(TAG, "Snapshot saved: " + file.getAbsolutePath());
                    if (file.exists() && SystemInfo.isEmulator()) {
                        // 파일 저장 성공 시 다이얼로그 표시
                        requireActivity().runOnUiThread(() -> {
                            android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(requireContext());
                            builder.setTitle("스냅샷 저장됨");
                            // 이미지 미리보기 추가
                            android.widget.ImageView imageView = new android.widget.ImageView(requireContext());
                            imageView.setImageURI(android.net.Uri.fromFile(file));
                            builder.setView(imageView);
                            builder.setMessage("파일 경로:\n" + file.getAbsolutePath());
                            builder.setPositiveButton("확인", null);
                            builder.show();
                        });
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }).start();
        }
    }

    /* sip stack listener */
    @Override
    public void onNotifyCallMediaState(SipCallAgent callAgent) {
        if (currentCallAgent == null || callAgent.getId() != currentCallAgent.getId()) {
            Log.d(TAG, "onNotifyCallMediaState: " + getString(R.string.not_current_call_agent));
            return;
        }

        try {
            currentCallInfo = callAgent.getInfo();
        } catch (Exception e) {
            Log.e(TAG, getString(R.string.get_call_info_failed) + ": " + e.getMessage());
            return;
        }
        Log.d(TAG, "Call media state changed: " + currentCallInfo.getState());

        runOnUiThread(() -> {
            CallMediaInfoVector mediaInfos = currentCallInfo.getMedia();
            for(int i = 0; i < mediaInfos.size(); i++) {
                Log.d(TAG, "Media " + i + ": " + mediaInfos.get(i).getType() + ", Status: " + mediaInfos.get(i).getStatus());
                CallMediaInfo mediaInfo = mediaInfos.get(i);
                if (mediaInfo.getType() == org.pjsip.pjsua2.pjmedia_type.PJMEDIA_TYPE_VIDEO) {
                    VideoWindow localWindowHandle = currentCallAgent.getLocalVideo().getVideoWindow();
                    localVideoHandler.setVideoWindow(localWindowHandle);
                    VideoWindow remoteWindowHandle = currentCallAgent.getRemoteVideo();
                    remoteVideoHandler.setVideoWindow(remoteWindowHandle);
                    Log.d(TAG, "Video media is active, local and remote video windows set.");
                }
            }
            switch (currentCallInfo.getState()) {
                case pjsip_inv_state.PJSIP_INV_STATE_DISCONNECTED:
                    Log.d(TAG, getString(R.string.call_disconnected));
                    setCallStatus(CallStatus.TERMINATING);
                    currentCallAgent.delete();
                    currentCallAgent = null;
                    break;
                case pjsip_inv_state.PJSIP_INV_STATE_CONFIRMED:
                    Log.d(TAG, getString(R.string.call_connected));
                    setCallStatus(CallStatus.CONNECTED);
                    break;
            }
        });
    }

    /* sip stack listener */
    @Override
    public void onNotifyChangeNetwork() {
        Log.d(TAG, "Network changed, re-registering...");
    }

    /* sip stack listener */
    @Override
    public void onNotifyCallMediaEvent(SipCallAgent callAgent, OnCallMediaEventParam prm) {

    }

    /* sip stack listener */
    @Override
    public void onNotifyTimer(OnTimerParam prm) {
        Log.d(TAG, "Timer event: " + prm.getMsecDelay());
    }

    /* sip stack listener */
    @Override
    public void onNotifyInstanceMessage(OnInstantMessageParam prm) {
        Log.d(TAG, "Instant message received: " + prm.getMsgBody());
    }
}
