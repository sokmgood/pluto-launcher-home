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

package com.pluto.hn.home.session2;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.RemoteException;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import com.pluto.h323.stack.H323ServiceHelper;
import com.pluto.h323.stack.IH323StackCallback;
import com.pluto.h323.stack.event.InviteEventArgs;
import com.pluto.h323.stack.event.StackEventArgs;
import com.pluto.h323.stack.media.GLVideoSink;
import com.pluto.h323.stack.media.LocalVideoReader;
import com.pluto.h323.stack.media.RemoteVideoPlayer;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.model.CallStatus;
import com.pluto.hn.home.commonlib.model.RemoteDevice;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.databinding.LayoutPlutoCommonDialogBinding;
import com.pluto.hn.home.service.AudioService;
import com.pluto.hn.home.service.CallStackService;

import org.webrtc.SurfaceViewRenderer;

import java.util.ArrayList;

public class H323CallSession implements CallSession , Handler.Callback {

    private final static String TAG = H323CallSession.class.getSimpleName();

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
    private String callToken;
    private RemoteDevice remoteDevice;
    private String peerBuilding;
    private String peerUnit;
    private String peerIpAddress;
    private View localVideoView;
    private LocalVideoReader videoRecorder;
    private RemoteVideoPlayer videoPlayer;
    private H323ServiceHelper h323Service;
    private Context context;
    private Boolean isUsedSession = false;
    private ProxyVideoSink remoteProxyRenderer = null;
    private ProxyVideoSink localProxyVideoSink = null;
    private final ArrayList<CallSessionCallback> callSessionCallbacks = new ArrayList<>();

    public H323CallSession(Context context, LocalVideoReader videoRecorder, RemoteVideoPlayer videoPlayer) {
        this.context = context;
        this.videoRecorder = videoRecorder;
        this.videoPlayer = videoPlayer;
        h323Service = LauncherApp.getInstance().getH323StackHelper();
        //handler.sendEmptyMessageDelayed(MSG_CALL_REGISTER_CALLBACK, 1000);
    }

    private final IH323StackCallback stackCallback = new IH323StackCallback.Stub() {
        @Override
        public void onStackStateChanged(StackEventArgs args) throws RemoteException {
            switch(args.getType()) {
                case START_OK:
                    Log.d(TAG, "323 stack started ok");
                    // it is safe to start native interface here
                    if (videoRecorder == null) {
                        Log.e(TAG, "videoRecorder is NULL!!!");  // ← 이 로그 꼭 넣어보세요
                    } else {
                        Log.d(TAG, "registering video callback...");
                        videoRecorder.registerCallbackNow();
                    }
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
    private void processCallRequest() {
        String remoteType = remoteDevice.toString();
        Log.d(TAG, "processCallRequest remoteType = " + remoteType + " dong = " + peerBuilding + " ho = " + peerUnit);
        if(RemoteDevice.GUARDPHONE.toString().equals(remoteType)) {
            remoteDevice = RemoteDevice.GUARDPHONE;
            startSecurityCall(peerIpAddress);
        }
        else if(RemoteDevice.OFFICEPHONE.toString().equals(remoteType)) {
            remoteDevice = RemoteDevice.OFFICEPHONE;
            startOfficeCall(peerIpAddress);
        }
        else if(RemoteDevice.INTERPHONE.toString().equals(remoteType)
                && (!StringHelper.isEmpty(peerBuilding) && !StringHelper.isEmpty(peerUnit))) {
            remoteDevice = RemoteDevice.INTERPHONE;
            startOutgoingCall(peerBuilding, peerUnit, peerIpAddress, remoteDevice);
        } else {
//            Toast.makeText(context, "동/호 정보를 확인하고 다시 시도해주세요.",Toast.LENGTH_SHORT).show();
            //setCallStatus(CallStatus.TERMINATING);
            Log.d(TAG, "processCallRequest - bad");
            notifyTerminated();
        }

    }

    private void startOutgoingCall(String building, String unit, String ipAddress, RemoteDevice device) {
        // you don't need to know the device ip address
        if(makeCall(building, unit, ipAddress, device)) {
            //setCallStatus(CallStatus.DIALING);
            Log.d(TAG, "startOutgoingCall - try call");
            notifyDialing();
        } else {
            //setCallStatus(CallStatus.TERMINATING);
            Log.d(TAG, "startOutgoingCall - terminate call");
            notifyTerminated();
        }
    }

    private void startSecurityCall(String ipAddress) {
        peerBuilding = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        peerUnit = "0001";
        if(makeCall(peerBuilding, peerUnit, ipAddress, RemoteDevice.GUARDPHONE))
            //setCallStatus(CallStatus.DIALING);
            notifyDialing();
        else
            //setCallStatus(CallStatus.TERMINATING);
            notifyTerminated();
    }
    private boolean makeCall(String building, String unit, String peerIp, RemoteDevice peerDevice) {
        String remoteAlias = building + "B" + unit + "U" + "@" + peerDevice.toString();
        // TODO: get remote port number
        int remotePort = H323_DEFAULT_PORT;

        int volume = (int)SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5);
        CallStackService.startRinging(volume); // always ringing

        try {
            callToken = h323Service.makeCall(remoteAlias, peerIp, remotePort);
            if (callToken.equals("failed")) {
                Log.d(TAG, "Making a call remote failed" + CallType.H323);
//                Toast.makeText(context, "Making a call to remote failed",
//                        Toast.LENGTH_SHORT).show();
                return false;
            } else {
                startLocalCamera();
                startRemoteView();
                Log.d(TAG, "makcall and calling_timeout - " + DEFAULT_DURATION);
                handler.sendEmptyMessageDelayed(MSG_CHECK_CALLING_TIMEOUT, DEFAULT_DURATION);
//                Toast.makeText(context, "Making a call to remote....",
//                        Toast.LENGTH_SHORT).show();
                //Log.d(TAG, "Making a call to remote....2" + CallType.H323);
                return true;
            }

        } catch (NumberFormatException e) {
            Log.e(TAG, "Making Port is not a number" + CallType.H323, e);
//            Toast.makeText(context, "Remote Port is not a number",
//                    Toast.LENGTH_SHORT).show();
        }
        Log.d(TAG, "making a call to remote:" + remoteAlias + " (" + peerIp + "@" + remotePort + ")");
        return false;
    }
    private void startLocalCamera() {
        //localVideoView = videoRecorder.createPreview(context);
//        if(localVideoView != null) {
//            binding.localVideo.setVisibility(View.VISIBLE);
//            ViewGroup parentView = (ViewGroup) localVideoView.getParent();
//            if (parentView != null) {
//                parentView.removeView(localVideoView);
//            }
//            localVideoView.setLayoutParams(new ViewGroup.LayoutParams(
//                    ViewGroup.LayoutParams.MATCH_PARENT,
//                    ViewGroup.LayoutParams.MATCH_PARENT));
//
//            binding.localVideo.removeAllViews();
//            binding.localVideo.addView(localVideoView);
//            binding.localVideo.bringToFront();

            videoRecorder.setCameraPreviewListener(new LocalVideoReader.CameraPreviewListener() {
                @Override
                public void onSurfaceAvailable(LocalVideoReader reader) {
                    Log.d(TAG, "local camera surface is available");
                    videoRecorder.startPreview();
                }
                @Override
                public void onPreviewStarted(LocalVideoReader reader) {
                    Log.d(TAG, "local camera preview is started");
                }
                @Override
                public void onPreviewFrame(LocalVideoReader reader, byte[] data) {
                    // do nothing
                }
                @Override
                public void onPreviewStopped(LocalVideoReader reader) {
                    Log.d(TAG, "local camera preview is stopped");
                }
            });
 //       }
    }

    private void startRemoteView() {
        GLVideoSink videoSink = videoPlayer.startPreview(context);
        if (videoSink != null) {
            videoPlayer.setVideoPlayerListener(new RemoteVideoPlayer.VideoPlayerListener() {
                @Override
                public void onVideoPlayerOpened(int width, int height) {}
                @Override
                public void onVideoPlayerClosed() {}
                @Override
                public void onVideoPlayerStarted() {}
                @Override
                public void onVideoPlayerStopped() {}
            });
        }
    }
    private void startOfficeCall(String ipAddress) {
        peerBuilding = "0100";
        peerUnit = "0001";
        if(makeCall(peerBuilding, peerUnit, ipAddress, RemoteDevice.OFFICEPHONE)) {
            //setCallStatus(CallStatus.DIALING);
            notifyDialing();
        } else {
            //setCallStatus(CallStatus.TERMINATING);
            notifyTerminated();
        }
    }
    private void stopLocalPreview() {
        if(videoRecorder != null) {
            videoRecorder.isCameraRunning();
            videoRecorder.destroyPreview();
            videoRecorder = null;
        }
        if (localVideoView != null) {
            localVideoView = null;
        }
    }

    private void stopRemoteView() {
        if(videoPlayer != null) {
            videoPlayer.stopPreview();
            videoPlayer = null;
        }
    }
    public void initialize(Context context, SurfaceViewRenderer localRenderer, SurfaceViewRenderer remoteRenderer) {
        this.context = context;
    }

    @Override
    public void startCall(Context context, String building, String unit, String peerIp,
                          RemoteDevice peerDevice,
                          SurfaceViewRenderer localRenderer, SurfaceViewRenderer remoteRenderer) {

        remoteDevice = peerDevice;
        peerBuilding = building;
        peerUnit = unit;
        peerIpAddress = peerIp;
        String remoteType = peerDevice.toString();
        Log.d(TAG, "getArguments() -> remoteType = " + remoteType + " dong = " + peerBuilding + " ho = " + peerUnit);
        handler.sendEmptyMessageDelayed(MSG_CALL_REGISTER_CALLBACK, 1000);
        remoteProxyRenderer = new ProxyVideoSink(peerBuilding, peerUnit,false);
        localProxyVideoSink = new ProxyVideoSink(peerBuilding, peerUnit,true);
    }

    @Override
    public void endCall() {
        Log.d(TAG, "[H323CallSession] endCall() ");
        SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
//        CallStackService.stopRinging(); // stops ringing
//        CallStackService.setAudioManagerNormalMode();
        stopLocalPreview();
        stopRemoteView();

        if(h323Service != null) {
            Log.d(TAG, "[H323CallSession] endCall() h323Service" + CallType.H323);
            h323Service.hangupCall(callToken);
            h323Service = null;
        }
        handler.removeCallbacksAndMessages(null);

    }
    @Override
    public void notifyCallConnected() {
        Log.d(TAG, "notifyCallConnected is caleed " + CallType.H323);
        isUsedSession = true;
        CallStackService.stopRinging(); // stops ringing
        CallStackService.setAudioManagerInCallMode();
        int callDuration = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_MAX_DURATION, DEFAULT_TALKING_TIME);
        int callVolume = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME, 5);
        Logger.e(TAG, "setting the call volume = " + callVolume);
        Logger.e(TAG,"setting callDuration" + callDuration);
        handler.removeMessages(MSG_CHECK_CALLING_TIMEOUT);
        handler.sendEmptyMessageDelayed(MSG_CHECK_CALLING_TIMEOUT, callDuration);
        // audio is controlled automatically on the H323 stack
        //AudioService.setAudioDefaultMixerVolume(); // adjust mic gain (H/W)
        AudioService.setAudioH323MixerVolume();

        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallConnected(this);
        }
    }

    @Override
    public void notifyRinging() {
        Log.d(TAG, "call rining notifyRinging-" + CallType.H323+": size = " + (callSessionCallbacks != null ? callSessionCallbacks.size() : "null"));
        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallRining(this);
        }
    }

    @Override
    public void notifyDialing() {
        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallDialing(this);
        }
    }

    @Override
    public void notifyTerminated() {
        Log.d(TAG, "call ternimated notifyTerminated " + CallType.H323 + " isUsedSession" + isUsedSession);
        SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);

        stopLocalPreview();
        stopRemoteView();
        if(h323Service != null) {
            h323Service.hangupCall(callToken);
            h323Service = null;
        }
        handler.removeCallbacksAndMessages(null);

        if( isUsedSession ) {
            CallStackService.stopRinging(); // stops ringing
            CallStackService.setAudioManagerNormalMode();

            for (CallSessionCallback callback : callSessionCallbacks) {
                Log.d(TAG, "call terminated callback.onCallTerminated just count");
                callback.onCallTerminated(this);
            }
        }

    }

    //

    @Override
    public void notifyCallEnded() {
        Log.d(TAG, "notifyCallEnded is caleed " + CallType.H323);
        stopLocalPreview();
        stopRemoteView();
    }

    @Override
    public void notifyCallFailed(String reason) {
        Log.d(TAG, "notifyCallFailed is caleed " + CallType.H323);

    }

    @Override
    public void notifyCallMessage(String reason) {
        Log.d(TAG, "notifyCallMessage is caleed " + CallType.H323);
        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallMessage(this, reason);
        }
    }

    @Override
    public void setCallback(CallSessionCallback callback) {
        Log.d(TAG, "setCallback just called ");
        callSessionCallbacks.add(callback);
    }

    @Override
    public CallSessionCallback getCallback() {
        return null;
    }

    @Override
    public boolean getUsedSession() {

        return isUsedSession;
    }

    @Override
    public void setUsedSession(boolean usedSession) {
        this.isUsedSession = usedSession;
    }

    @Override
    public CallType getType() {
        return CallType.H323;
    }

    @Override
    public void setCallVolume(int callVolume) {

    }

    @Override
    public void scheduleHangupTimer(int maxDuration) {

    }

    @Override
    public ProxyVideoSink getRemoteProxyRenderer() {
        return remoteProxyRenderer;
    }

    @Override
    public ProxyVideoSink getLocalProxyVideoSink() {
        return localProxyVideoSink;
    }

    @Override
    public void setLocalProxyVideoSink(ProxyVideoSink localProxyVideoSink) {

    }

    @Override
    public void setRemoteProxyRenderer(ProxyVideoSink remoteProxyRenderer) {

    }

    @Override
    public void setRemoteProxyVideoSink(ProxyVideoSink remoteProxyRenderer) {

    }

    @Override
    public void setLocalVideoView(LocalVideoReader videoRecorder) {

    }

    @Override
    public void setLocalVideoRecorder(LocalVideoReader videoRecorder) {
        this.videoRecorder = videoRecorder;
    }

    @Override
    public void setRemoteVideoPlayer(RemoteVideoPlayer videoPlayer) {
        this.videoPlayer = videoPlayer;
    }

    @Override
    public void setRemoteVideoView(RemoteVideoPlayer videoPlayer) {

    }

    @Override
    public void setAudioEnabled(Context context) {

    }

    @Override
    public boolean handleMessage(@NonNull Message message) {
        switch(message.what) {
            case MSG_DISMISS_DIALOG:
            case MSG_CHECK_CALLING_TIMEOUT: {
                handler.removeMessages(MSG_CHECK_CALLING_TIMEOUT);
                Log.d(TAG, "incoming call detected: MSG_CHECK_CALLING_TIMEOUT" + callToken);
                notifyTerminated();
                break;
            }
            case MSG_CALL_STATUS_INCOMING: {
                InviteEventArgs args = (InviteEventArgs)message.obj;
                callToken = args.getToken();
                Log.d(TAG, "incoming call detected: " + callToken);
//                Toast.makeText(context,
//                        "You have an incoming call, ignore this", Toast.LENGTH_SHORT).show();
                break;
            }
            case MSG_CALL_STATUS_RINGING: {
                Log.d(TAG, "call ringing");
                notifyRinging();
                //handler.sendEmptyMessageDelayed(MSG_CALL_STATUS_CONNECTED, 15000);  //for ekiga
                break;
            }
            case MSG_CALL_STATUS_CONNECTED: {
                Log.d(TAG, "call connected");
                notifyCallConnected();
                break;
            }
            case MSG_CALL_STATUS_TERMINATED: {
                Log.d(TAG, "call terminated-MSG_CALL_STATUS_TERMINATED");
                notifyTerminated();
                break;
            }
            case MSG_CALL_OPEN_DOOR_REQUEST: {
                Log.d(TAG, "open door request");
                notifyCallMessage("lobby-door-open");
                notifyTerminated();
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


}

