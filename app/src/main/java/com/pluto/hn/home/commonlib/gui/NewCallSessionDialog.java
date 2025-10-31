/*
 * Copyright (c) 2025 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.commonlib.gui;

import static com.pluto.hn.home.session2.H323CallSession.ACTION_DIALOG_RESPONSE;
import static com.pluto.hn.home.session2.H323CallSession.EXTRA_RESULT;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.YuvImage;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.Html;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.slider.Slider;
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
import com.pluto.hn.home.session2.CallSessionManager;
import com.pluto.hn.home.session2.CallType;
import com.pluto.hn.home.session2.ProxyVideoSink;
import com.pluto.hn.home.session2.VoIPCallSession;
import com.pluto.hn.home.session2.H323CallSession;
import com.pluto.hn.home.session2.CallSession;

import org.webrtc.EglBase;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoFrame;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class NewCallSessionDialog extends DialogFragment implements
        Handler.Callback{
    private final static String TAG = NewCallSessionDialog.class.getSimpleName();
    private final Handler handler = new Handler(Looper.getMainLooper(), this);
    private LayoutPlutoCommonDialogBinding binding;

    private static RemoteDevice remoteDevice;
    private String remoteBuilding;
    private String remoteUnit;
    private final static int MSG_DISMISS_DIALOG = 10;
    private static final int MSG_CALL_STATUS_CHANGED = 11;
    private static final int MSG_CHECK_CALL_ALIVE = 12;
    private static final int MSG_AUDIO_VOLUME_CHANGED = 13;
    private static final int STAT_CALLBACK_PERIOD = 1000; //milli seconds
    private static final int DEFAULT_DURATION = 30000;
    private static final int DEFAULT_TALKING_TIME = 180000; // 3 minutes (test 30 minutes)
    private static final boolean ENABLE_VIDEO = true;
    private static final int VIDEO_HEIGHT = 352;
    private static final int VIDEO_WIDTH = 288;
    private CallStatus callStatus;
    private SurfaceViewRenderer localRenderer;
    private SurfaceViewRenderer remoteRenderer;
    private CallSessionManager callSessionManager;

    private ProxyVideoSink remoteProxyRenderer ;
    private  ProxyVideoSink localProxyVideoSink ;

    private EglBase eglBase;
    private SurfaceViewRenderer webRtcView;
    private View h323View;
    private View h323RemoteView;
    private LocalVideoReader videoRecorder;
    private RemoteVideoPlayer videoPlayer;


    public NewCallSessionDialog(String building, String unit, RemoteDevice remoteDevice) {
        Bundle bundle = new Bundle();
        bundle.putString("addressDong", building);
        bundle.putString("addressHo", unit);
        bundle.putString("remoteDevice", remoteDevice.toString());
        setArguments(bundle);


    }

    public static NewCallSessionDialog residentCall(String building, String unit
    , RemoteDevice remoteDevice) {

        return new NewCallSessionDialog( building, unit, remoteDevice);

    }


    private void initCallSessions() {
        Log.d(TAG, "initCallSessions를 수행");
        initRenderViews(requireContext());

        String unitIp = "192.168.45.65";
        if ( remoteBuilding.equals("1001") && remoteUnit.equals("201")) {
            unitIp = "10.3.1.100";
        }
        // 생성 시 context 와 renderer 를 함께 넘겨 초기화
        callSessionManager = new CallSessionManager(
                requireContext(),
                remoteBuilding, remoteUnit, unitIp, remoteDevice);

        // WebRTC 세션 추가
        CallSession webrtcSession = new VoIPCallSession(eglBase, localRenderer, remoteRenderer);
        callSessionManager.add(webrtcSession);

        remoteProxyRenderer = webrtcSession.getRemoteProxyRenderer();
        localProxyVideoSink = webrtcSession.getLocalProxyVideoSink();

        Log.d(TAG, "webrtc Sessions add");
        // H.323 세션 추가 (예: H323CallSession 클래스 필요)
        CallSession h323Session = new H323CallSession(requireContext(),videoRecorder, videoPlayer);  // 이 클래스는 별도 구현 필요
        callSessionManager.add(h323Session);
        Log.d(TAG, "h323 Sessions add");
        switchToH323View();

        handler.sendEmptyMessageDelayed(MSG_CHECK_CALL_ALIVE,DEFAULT_DURATION );
        // 기본 이미지 호출
        displayUI("call");
        // 콜백 등록 후 시작
        callSessionManager.startAll(new CallSession.CallSessionCallback() {
            @Override
            public void onCallConnected(CallSession session) {
                Log.d(TAG, "onCallConnected calledonCallConnected called");
                int maxDuration = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_MAX_DURATION, DEFAULT_TALKING_TIME);
                int callVolume = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME, 5);
                Logger.e(TAG, "setting the call volume = " + callVolume);
                Logger.e(TAG, "setting the maxDuration = " + maxDuration);

                callSessionManager.terminateOtherSessions(session); //common
                handler.removeMessages(MSG_CHECK_CALL_ALIVE);

                if( session.getType() == CallType.H323) {
                    //switchToH323View(); H323의 경우에는 Audio Service를 이미 설정했음..

                    session.setCallVolume(callVolume);
                    session.scheduleHangupTimer(maxDuration);
                } else if( session.getType() == CallType.WEBRTC){

                    // WebRTC 의 경우에만 Audio Service를 설정
                    if (isAdded()) {
                        Log.d(TAG, "session setAudioEnabled OK");
                        session.setAudioEnabled(requireContext());
                    }
                    Log.d(TAG,"Controled Audio");
                    AudioService.setAudioDefaultMixerVolume(); // adjust mic gain (H/W)
                    AudioService.setMicMute(false);
                    session.setCallVolume(callVolume);
                    session.scheduleHangupTimer(maxDuration);
                }

                ensureUiThread(()-> {
                    Log.d(TAG, "chanage UI");
                    if( session.getType() == CallType.WEBRTC) {
                        switchToWebRTCView();  // 반드시 UI Thread에서 호출
                    }
                });
                displayUI("connect");


            }

            @Override
            public void onCallRining(CallSession session) {
                Log.d(TAG, "call ringing onCallRining");
                SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, true);
                AudioService.setMicMute(true);
                /*
                ensureUiThread(()-> {
                    switch (remoteDevice) {
                        case OFFICEPHONE:
                            binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_4);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>관리사무소</font>와<br>호출 중 입니다.", 0));
                            binding.secondaryText.setText(R.string.phrase_wait);
                            break;
                        case GUARDPHONE:
                            binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_3);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>경비실</font>을<br>호출 중 입니다.", 0));
                            binding.secondaryText.setText(R.string.phrase_wait);
                            break;
                        case INTERPHONE:

                            String primaryMsg = String.format(Locale.getDefault(),
                                    "<font color='#439bff'>%s</font>동 <font color='#439bff'>%s</font>호를<br>호출 중 입니다.",
                                    remoteBuilding, remoteUnit);
                            binding.imageView.setImageResource(R.drawable.icon_interphone);
                            binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                            binding.secondaryText.setText(R.string.phrase_wait);
                            break;
                    }
                });

                 */

            }

            @Override
            public void onCallDialing(CallSession session) {

            }

            @Override
            public void onCallTerminated(CallSession session) {
                Log.d(TAG, "onCallTerminated called");
                displayUI("terminate");
                SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
                handler.removeCallbacksAndMessages(null);
                cleanUpResources();

                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    callSessionManager.release(); // 항상 호출
                    if (isAdded() && getDialog() != null && getDialog().isShowing()) {
                        dismiss();
                    }
                }, 1500);

            }

            @Override
            public void onCallEnded(CallSession session) {
                Log.d(TAG, "onCallEnded called but not implemented");

            }

            @Override
            public void onCallFailed(CallSession session, String reason) {

            }

            @Override
            public void onCallMessage(CallSession session, String message) {
                Log.d(TAG, "[peerConnection] onRemoteMessage " + message);
                if(!TextUtils.isEmpty(message)) {
                    if(message.equals("lobby-door-open")) {
                        // 결과를 브로드캐스트로 전송
                        if (isAdded()) {
                            Intent intent = new Intent(ACTION_DIALOG_RESPONSE);
                            intent.putExtra(EXTRA_RESULT, "lobby-door-open");
                            LocalBroadcastManager.getInstance(requireContext()).sendBroadcast(intent);

                            handler.removeCallbacksAndMessages(null);
                            clearResources();

                            new Handler(Looper.getMainLooper()).post(() -> {
                                dismiss();  // isAdded() 이미 체크했으므로 안전
                            });
                        } else {
                            Log.w(TAG, "Fragment not attached, skip broadcast and dismiss");
                        }
                    }
                }
            }
        });
    }
    private void ensureUiThread(Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            new Handler(Looper.getMainLooper()).post(action);
        }
    }

    public void displayUI(String UI) {
        switch(UI) {
            case "call":
                ensureUiThread(() -> {
                    switch (remoteDevice) {
                        case OFFICEPHONE:
                            binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_4);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>관리사무소</font>와<br>호출 중 입니다.", 0));
                            binding.secondaryText.setText(R.string.phrase_wait);
                            break;
                        case GUARDPHONE:
                            binding.imageView.setImageResource(R.drawable.lobbyphone_main_icon_3);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>경비실</font>을<br>호출 중 입니다.", 0));
                            binding.secondaryText.setText(R.string.phrase_wait);
                            break;
                        case INTERPHONE:

                            String primaryMsg = String.format(Locale.getDefault(),
                                    "<font color='#439bff'>%s</font>동 <font color='#439bff'>%s</font>호를<br>호출 중 입니다.",
                                    remoteBuilding, remoteUnit);
                            binding.imageView.setImageResource(R.drawable.icon_interphone);
                            binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                            binding.secondaryText.setText(R.string.phrase_wait);
                            break;
                    }
                });
                break;
            case "connect":
                ensureUiThread(() -> {
                    switch (remoteDevice) {
                        case OFFICEPHONE:
                            binding.imageView.setImageResource(R.drawable.icon_manager);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>관리사무소</font>와<br>연결 되었습니다.", 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                        case GUARDPHONE:
                            binding.imageView.setImageResource(R.drawable.icon_guard);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>경비실</font>을<br>연결 되었습니다", 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                        case INTERPHONE:
                            String primaryMsg = String.format(Locale.getDefault(),
                                    "<font color='#439bff'>%s</font>동 <font color='#439bff'>%s</font>호와<br>연결 되었습니다",
                                    remoteBuilding, remoteUnit);
                            binding.imageView.setImageResource(R.drawable.icon_user);
                            binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                    }
                });
                break;
            case "reject":
                ensureUiThread(() -> {
                    switch (remoteDevice) {
                        case OFFICEPHONE:
                            binding.imageView.setImageResource(R.drawable.fail_icon);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>관리사무소</font>가<br>호출되지 않았습니다.", 0));
                            binding.secondaryText.setText(R.string.retry_calling_office);
                            break;
                        case GUARDPHONE:
                            binding.imageView.setImageResource(R.drawable.fail_icon);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>경비실</font>이<br>호출되지 않았습니다.", 0));
                            binding.secondaryText.setText(R.string.retry_calling_security);
                            break;
                        case INTERPHONE:
                            String primaryMsg = String.format(Locale.getDefault(),
                                    "<font color='#439bff'>%s</font>동 <font color='#439bff'>%s</font>호가<br>호출되지 않았습니다.",
                                    remoteBuilding, remoteUnit);
                            binding.imageView.setImageResource(R.drawable.fail_icon);
                            binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                            binding.secondaryText.setText(R.string.retry_calling_resident);
                            break;

                    }
                });
                break;
            case "terminate":
                ensureUiThread(() -> {
                    switch (remoteDevice) {
                        case OFFICEPHONE:
                            binding.imageView.setImageResource(R.drawable.fail_icon);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>관리사무소</font>가<br>와 연결이 종료되었습니다..", 0));
                            binding.secondaryText.setText(R.string.retry_calling_office);
                            break;
                        case GUARDPHONE:
                            binding.imageView.setImageResource(R.drawable.fail_icon);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>경비실</font>과<br>연결이 종료되었습니다.", 0));
                            binding.secondaryText.setText(R.string.retry_calling_security);
                            break;
                        case INTERPHONE:
                            String primaryMsg = String.format(Locale.getDefault(),
                                    "<font color='#439bff'>%s</font>동 <font color='#439bff'>%s</font>호와<br>연결이 종료되었습니다.",
                                    remoteBuilding, remoteUnit);
                            binding.imageView.setImageResource(R.drawable.fail_icon);
                            binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                            binding.secondaryText.setText(R.string.retry_calling_resident);
                            break;

                    }
                });
                break;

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

        //initRenderViews(requireContext());

        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if(getArguments() != null) {
            remoteBuilding = getArguments().getString("addressDong");
            remoteUnit = getArguments().getString("addressHo");

            String remoteType = getArguments().getString("remoteDevice");

            Log.d(TAG, "remtoeBuilding = " + remoteBuilding);
            Log.d(TAG, "remtoeUnit = " + remoteUnit);
            Log.d(TAG, "remtoeDevice = " + remoteType);


            if(RemoteDevice.GUARDPHONE.toString().equals(remoteType)) {
                remoteDevice = RemoteDevice.GUARDPHONE;
                startSecurityCall("");

            }
            else if(RemoteDevice.OFFICEPHONE.toString().equals(remoteType)) {
                remoteDevice = RemoteDevice.OFFICEPHONE;
                startOfficeCall("");

            }
            else if(RemoteDevice.INTERPHONE.toString().equals(remoteType)
                    && (!StringHelper.isEmpty(remoteBuilding) && !StringHelper.isEmpty(remoteUnit))) {
                remoteDevice = RemoteDevice.INTERPHONE;
                startOutgoingCall(remoteBuilding, remoteUnit, RemoteDevice.INTERPHONE);

            }
        }
    }

    private void initRenderViews(Context context) {
        if (context == null) {
            throw new IllegalArgumentException("Context must not be null");
        }
        eglBase = EglBase.create();

        //본인 영
        localRenderer = new SurfaceViewRenderer(context);
        localRenderer.init(eglBase.getEglBaseContext(), null);
        localRenderer.setZOrderMediaOverlay(true);
        localRenderer.setEnableHardwareScaler(true);

        //상대방 영상
        remoteRenderer = new SurfaceViewRenderer(context);
        remoteRenderer.init(eglBase.getEglBaseContext(), null);
        remoteRenderer.setEnableHardwareScaler(false);
        remoteRenderer.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));


        videoRecorder = new LocalVideoReader(1920,1080);
        h323View = videoRecorder.createPreview(context);
        h323View.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        videoPlayer = new RemoteVideoPlayer();
        h323RemoteView = videoPlayer.startPreview(context);
        h323RemoteView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

    }
    public void switchToWebRTCView() {

        Log.d(TAG, "switchToWebRTCView is called");
        if( localRenderer != null) {
            binding.localVideo.removeAllViews();
            binding.localVideo.addView(localRenderer);

            localProxyVideoSink = new ProxyVideoSink(remoteBuilding,remoteUnit,true);
            localProxyVideoSink.setTarget(localRenderer);
        }
        if ( remoteRenderer != null ) {
            binding.remoteVideo.removeAllViews();
            binding.remoteVideo.addView(remoteRenderer);
            remoteProxyRenderer = new ProxyVideoSink(remoteBuilding,remoteUnit,false);
            remoteProxyRenderer.setTarget(remoteRenderer);
        }

        // WebRTC용 sink 연결
        for (CallSession session : callSessionManager.parallelSessions) {
            if(session.getType() == CallType.WEBRTC) {
                Log.d(TAG, "switchToWebRTCView is called webrtc localProxyvidoeSink");
                session.setLocalProxyVideoSink(localProxyVideoSink);
                session.setRemoteProxyRenderer(remoteProxyRenderer);
            }
        }
    }
    public void switchToH323View() {
        Log.d(TAG, "switchToH323View is called");
        binding.localVideo.removeAllViews();
        binding.localVideo.addView(h323View);

        binding.remoteVideo.removeAllViews();
        binding.remoteVideo.addView(h323RemoteView);
        //session 에 넘경 줘야 함
        for (CallSession session : callSessionManager.parallelSessions) {
            if(session.getType() == CallType.H323) {
                session.setLocalVideoRecorder(videoRecorder);
                session.setRemoteVideoPlayer(videoPlayer);
            }
        }


    }
    public void releaseRenderResources() {
            Log.d(TAG, "releaseRenderResources is called");
            // 1. WebRTC Renderer 해제
            if (localRenderer != null) {
                localRenderer.release();
                localRenderer = null;
            }
            if (remoteRenderer != null) {
                remoteRenderer.release();
                remoteRenderer = null;
            }

            // 2. EGL 해제
//            if (eglBase != null) {
//                try {
//                    eglBase.release();
//                } catch (RuntimeException e) {
//                    Log.w(TAG, "EGL release skipped due to EGL_BAD_DISPLAY or already detached", e);
//                } catch (Exception e) {
//                    Log.e(TAG, "Unknown error during eglBase release", e);
//                }
//                eglBase = null;
//            }

            // 3. videoRecorder 해제 (H.323 송신용)
            if (videoRecorder != null) {
                videoRecorder = null;
            }

            // 4. videoPlayer 해제 (H.323 수신용)
            if (videoPlayer != null) {
                videoPlayer = null;
            }

            Log.d(TAG, "모든 영상 관련 리소스 정상 해제됨");

    }
    private void startOutgoingCall(String remoteBuilding, String remoteUnit, RemoteDevice remoteDevice) {
        initCallSessions();
    }

    private void startOfficeCall(String s) {
    }

    private void startSecurityCall(String s) {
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
        dialog.setOnDismissListener(this);
        setStyle(STYLE_NO_FRAME, R.style.Europa_Fragment_CommonDialog);
        return dialog;
    }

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
        if(getDialog() != null  && getDialog().getWindow() != null)
            getDialog().getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        refreshDismissMessage();
    }

    @Override
    public void onDestroyView() {
        Log.d(TAG, "onDestroyView Called");
        super.onDestroyView();
        releaseRenderResources();
    }

    @Override
    public boolean handleMessage(@NonNull Message message) {
        switch(message.what) {
            case MSG_CHECK_CALL_ALIVE:
                displayUI("reject");
                Log.d(TAG, "MSG_CHECK_CALL_ALIVE");
                callSessionManager.release();  //통화
                dismiss();
                break;
            case MSG_DISMISS_DIALOG: {
                displayUI("terminate");
                Log.d(TAG, "MSG_DISMISS_DIALOG");
                callSessionManager.release();  //통화
                dismiss();
                break;
            }
            case MSG_CALL_STATUS_CHANGED: {
                break;
            }
            case MSG_AUDIO_VOLUME_CHANGED: {
                // THIS IS NOT WORKING
//                if(peerConnectionClient != null)
//                    peerConnectionClient.setAudioVolume(message.arg1);
//                if(mVoipSession != null) {
//                    mVoipSession.setCallVolume(message.arg1);
//                }
                break;
            }
        }
        return false;
    }

    private void refreshDismissMessage() {
        int maxDuration = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_MAX_DURATION, DEFAULT_TALKING_TIME);
        //handler.removeCallbacksAndMessages(null);
        handler.removeMessages(MSG_DISMISS_DIALOG);
        handler.sendEmptyMessageDelayed(MSG_DISMISS_DIALOG, maxDuration);
    }

    private void cleanUpResources() {
        Log.d(TAG, "dialog dismissed - Clean up view-related resource ");
        clearResources();

    }
    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        Log.d(TAG, "onDismiss()");
        super.onDismiss(dialog);
        cleanUpResources();
        Intent intent = new Intent(LauncherApp.ACTION_KEY_DOWN_EVENT);
        LocalBroadcastManager.getInstance(requireContext())
                .sendBroadcast(intent);
    }

    private void clearResources() {

        handler.post(() -> {
                    //영상처리 뷰 메모리 해제ㄹㄹ
                    binding.localVideo.removeAllViews();
                    binding.remoteVideo.removeAllViews();
        });


        handler.removeCallbacksAndMessages(null);
        CallStackService.stopRinging();
    }

}
