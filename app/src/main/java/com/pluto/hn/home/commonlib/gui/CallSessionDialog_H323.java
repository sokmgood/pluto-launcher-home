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
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.YuvImage;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.text.Html;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.slider.Slider;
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
import com.pluto.hn.home.service.AudioService;
import com.pluto.hn.home.service.CallStackService;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CallSessionDialog_H323 extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback {

    private final static String TAG = CallSessionDialog_H323.class.getSimpleName();

    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private final static int MSG_DISMISS_DIALOG = 10;
    private static final int MSG_CHECK_CALLING_TIMEOUT = 12;
    private static final int MSG_AUDIO_VOLUME_CHANGED = 13;
    private static final int STAT_CALLBACK_PERIOD = 1000; //milli seconds
    private static final int DEFAULT_DURATION = 30000;
    private static final int DEFAULT_TALKING_TIME = 180000; // 3 minutes (test 30 minutes)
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
    private LayoutPlutoCommonDialogBinding binding;
    private String callToken;
    private RemoteDevice remoteDevice;
    private String peerBuilding;
    private String peerUnit;
    private String peerIpAddress;
    private CallStatus callStatus;
    private View localVideoView;
    private LocalVideoReader videoRecorder;
    private RemoteVideoPlayer videoPlayer;
    private H323ServiceHelper h323Service;
    private int localFrameSkipCount = 0;

    private final IH323StackCallback stackCallback = new IH323StackCallback.Stub() {
        @Override
        public void onStackStateChanged(StackEventArgs args) throws RemoteException {
            switch(args.getType()) {
                case START_OK:
                    Log.d(TAG, "stack started ok");
                    // it is safe to start native interface here
                    videoRecorder.registerCallbackNow();
                    videoPlayer.registerCallbackNow();
                    // callback function register를 끝내고 나서 발신/착신 을 수행한다.
                    processCallRequest();
                    break;
                case START_NOK:
                    Log.e(TAG, "stack failed to start");
                    break;
                case STOP_OK:
                    Log.d(TAG, "stack stopped");
                    break;
                case STOP_NOK:
                    Log.e(TAG, "stack failed to stop");
                    break;
            }
        }

        @Override
        public void onInviteStateChanged(InviteEventArgs args) throws RemoteException {
            switch(args.getType()) {
                case INCOMING: {
                    Message message = handler.obtainMessage(MSG_CALL_STATUS_INCOMING,
                            args);
                    message.sendToTarget();
                    break;
                }
                case RINGING: {
                    Message message = handler.obtainMessage(MSG_CALL_STATUS_RINGING,
                            args);
                    message.sendToTarget();
                    break;
                }
                case CONNECTED: {
                    Message message = handler.obtainMessage(MSG_CALL_STATUS_CONNECTED,
                            args);
                    message.sendToTarget();
                    break;
                }
                case TERMINATED: {
                    Message message = handler.obtainMessage(MSG_CALL_STATUS_TERMINATED,
                            args);
                    message.sendToTarget();
                    break;
                }
                case DOOROPEN: {
                    Message message = handler.obtainMessage(MSG_CALL_OPEN_DOOR_REQUEST,
                            args);
                    message.sendToTarget();
                    break;
                }
            }
        }
    };

    public static CallSessionDialog_H323 officeCall(@NonNull Context context,
                                                    String dong,
                                                    String ho) {
        return new CallSessionDialog_H323(context, dong, ho, RemoteDevice.OFFICEPHONE);
    }

    public static CallSessionDialog_H323 securityCall(@NonNull Context context,
                                                      String dong,
                                                      String ho) {
        return new CallSessionDialog_H323(context, dong, ho, RemoteDevice.GUARDPHONE);
    }

    public static CallSessionDialog_H323 residentCall(@NonNull Context context,
                                                      String dong,
                                                      String ho) {
        return new CallSessionDialog_H323(context, dong, ho, RemoteDevice.INTERPHONE);
    }

    //TODO: get the IP address for the dong, ho
    public String getIpAddressFor(String dong, String ho) {
        //return "192.168.0.67";
        if( ho.equals("201")) {
            return "10.3.1.100";
        } else {
            return "10.10.10.10";
        }
    }

    public CallSessionDialog_H323(@NonNull Context context,
                                  String dong, String ho,
                                  RemoteDevice remoteDevice) {
        super();
        if(LauncherApp.getInstance() != null) {
            h323Service = LauncherApp.getInstance().getH323StackHelper();
            Bundle bundle = new Bundle();
            bundle.putString("addressDong", dong);
            bundle.putString("addressHo", ho);
            bundle.putString("ipAddress", getIpAddressFor(dong, ho));
            bundle.putString("remoteDevice", remoteDevice.toString());
            setArguments(bundle);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = LayoutPlutoCommonDialogBinding.inflate(inflater, container, true);

        binding.buttonLayout.setOnClickListener( v -> {
            handler.sendEmptyMessage(MSG_DISMISS_DIALOG);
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
        videoRecorder = new LocalVideoReader(1920, 1080);
        videoPlayer = new RemoteVideoPlayer();
        handler.sendEmptyMessageDelayed(MSG_CALL_REGISTER_CALLBACK, 1000);
        return binding.getRoot();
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
    }

    private void processCallRequest() {
        if(getArguments() != null) {
            String remoteType = getArguments().getString("remoteDevice");
            peerBuilding = getArguments().getString("addressDong");
            peerUnit = getArguments().getString("addressHo");
            Log.d(TAG, "getArguments() -> remoteType = " + remoteType + " dong = " + peerBuilding + " ho = " + peerUnit);
            if(RemoteDevice.GUARDPHONE.toString().equals(remoteType)) {
                remoteDevice = RemoteDevice.GUARDPHONE;
                peerIpAddress = getArguments().getString("ipAddress");
                startSecurityCall(peerIpAddress);
            }
            else if(RemoteDevice.OFFICEPHONE.toString().equals(remoteType)) {
                remoteDevice = RemoteDevice.OFFICEPHONE;
                peerIpAddress = getArguments().getString("ipAddress");
                startOfficeCall(peerIpAddress);
            }
            else if(RemoteDevice.INTERPHONE.toString().equals(remoteType)
                    && (!StringHelper.isEmpty(peerBuilding) && !StringHelper.isEmpty(peerUnit))) {
                peerIpAddress = getArguments().getString("ipAddress");
                remoteDevice = RemoteDevice.INTERPHONE;
                startOutgoingCall(peerBuilding, peerUnit, peerIpAddress, remoteDevice);
            } else {
                Toast.makeText(requireContext(), "동/호 정보를 확인하고 다시 시도해주세요.",Toast.LENGTH_SHORT).show();
                setCallStatus(CallStatus.TERMINATING);
            }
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
            //handler.sendEmptyMessageDelayed(MSG_CALL_STATUS_CONNECTED, 20000);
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
        String remoteAlias = building + "B" + unit + "U" + "@" + peerDevice.toString();
        // TODO: get remote port number
        int remotePort = H323_DEFAULT_PORT;

        int volume = (int)SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5);
        CallStackService.startRinging(volume); // always ringing
        Log.d(TAG, "making a call to remote:" + remoteAlias + " (" + peerIp + "@" + remotePort + ")");
        try {
            callToken = h323Service.makeCall(remoteAlias, peerIp, remotePort);
            if (callToken.equals("failed")) {
//                Toast.makeText(requireContext(), "Making a call to remote failed",
//                        Toast.LENGTH_SHORT).show();
                return false;
            } else {
                startLocalCamera();
                startRemoteView();
                handler.sendEmptyMessageDelayed(MSG_CHECK_CALLING_TIMEOUT, DEFAULT_DURATION);
//                Toast.makeText(requireContext(), "Making a call to remote....",
//                        Toast.LENGTH_SHORT).show();
                return true;
            }
        } catch (NumberFormatException e) {
//            Toast.makeText(requireContext(), "Remote Port is not a number",
//                    Toast.LENGTH_SHORT).show();
        }
        return false;
    }

    public void setVidoReader(LocalVideoReader videoRecorder) {
        this.videoRecorder = videoRecorder;
    }

    public void setLocalVideoView(View localVideoView) {
        this.localVideoView = localVideoView;
    }

    private void saveLocalSnapShot(byte [] data, int width, int height, int previewFormat) {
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
        if(dir != null && !dir.exists()) {
            // 상위 디렉터리까지 모두 생성
            if (!dir.mkdirs()) {
                Log.e(TAG, "failed to create directory: " + dir.getAbsolutePath());
                return;
            }
        }

        YuvImage yuvImage = new YuvImage(data, previewFormat, width, height, null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new Rect(0, 0, width, height), 90, out);
        byte[] jpegData = out.toByteArray();
        // 파일로 저장
        File file = new File(filePath);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(jpegData);
            Log.i(TAG, "Snapshot saved: " + filePath);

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
            Log.e(TAG, "failed to save snapshot: " + e.getMessage());
        }
    }


    private void startLocalCamera() {
        localVideoView = videoRecorder.createPreview(requireContext());
        if(localVideoView != null) {
            binding.localVideo.setVisibility(View.VISIBLE);
            ViewGroup parentView = (ViewGroup) localVideoView.getParent();
            if (parentView != null) {
                parentView.removeView(localVideoView);
            }
            localVideoView.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));

            binding.localVideo.removeAllViews();
            binding.localVideo.addView(localVideoView);
            binding.localVideo.bringToFront();

            videoRecorder.setCameraPreviewListener(new LocalVideoReader.CameraPreviewListener() {
                @Override
                public void onSurfaceAvailable(LocalVideoReader reader) {
                    //Log.d(TAG, "onSurfaceAvailable");
                    videoRecorder.startPreview();
                }
                @Override
                public void onPreviewStarted(LocalVideoReader reader) {
                    //Log.d(TAG, "onPreviewStarted");
                }

                @Override
                public void onPreviewFrame(LocalVideoReader reader, byte[] data) {
                    int width = reader.getVideoWidth();
                    int height = reader.getVideoHeight();
                    int previewFormat = reader.getPreviewFormat();
                    if(++localFrameSkipCount == 20) { // around 1 second later
                        // skip 5 frames and save one frame to storage
                        saveLocalSnapShot(data, width, height, previewFormat);
                    }
                }

                @Override
                public void onPreviewStopped(LocalVideoReader reader) {}
            });
        }
    }

    private void startRemoteView() {
        GLVideoSink videoSink = videoPlayer.startPreview(requireContext());
        if (videoSink != null) {
            videoPlayer.setVideoPlayerListener(new RemoteVideoPlayer.VideoPlayerListener() {
                @Override
                public void onVideoPlayerOpened(int width, int height) {
                }

                @Override
                public void onVideoPlayerClosed() {
                }

                @Override
                public void onVideoPlayerStarted() {
                }

                @Override
                public void onVideoPlayerStopped() {
                }
            });
        }
    }

    private void stopLocalPreview() {
        if(videoRecorder != null) {
            videoRecorder.isCameraRunning();
            videoRecorder.destroyPreview();
            videoRecorder = null;
        }
        if (localVideoView != null) {
            binding.localVideo.removeAllViews();
            localVideoView = null;
        }
    }

    private void stopRemoteView() {
        if(videoPlayer != null) {
            videoPlayer.stopPreview();
            videoPlayer = null;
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
            case MSG_CALL_STATUS_INCOMING: {
                InviteEventArgs args = (InviteEventArgs)message.obj;
                callToken = args.getToken();
                Log.d(TAG, "[Change] incoming call detected: " + callToken);
                break;
            }
            case MSG_CALL_STATUS_RINGING: {
                Log.d(TAG, "[Change]call ringing");
                setCallStatus(CallStatus.RINGING);

                break;
            }
            case MSG_CALL_STATUS_CONNECTED: {
                Log.d(TAG, "[Change]call connected");
                setCallStatus(CallStatus.CONNECTED);
                break;
            }
            case MSG_CALL_STATUS_TERMINATED: {
                Log.d(TAG, "[Change]call terminated");
                setCallStatus(CallStatus.TERMINATING);
                break;
            }
            case MSG_CALL_OPEN_DOOR_REQUEST: {
                Log.d(TAG, "[Change]open door request");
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
            case MSG_CALL_REGISTER_CALLBACK: {
                boolean ok = h323Service.registerServiceCallback(stackCallback);
                if(!ok) {
                    handler.sendEmptyMessageDelayed(MSG_CALL_REGISTER_CALLBACK, 1000);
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
                startLocalCamera();
                startRemoteView();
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
                stopLocalPreview();
                stopRemoteView();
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
                if(h323Service != null) {
                    h323Service.hangupCall(callToken);
                    h323Service = null;
                }
                handler.removeCallbacksAndMessages(null);
                handler.postDelayed(this::dismiss, 500);
                break;
        }

        callStatus = status;
    }
}
