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
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.pluto.h323.stack.media.LocalVideoReader;
import com.pluto.h323.stack.media.RemoteVideoPlayer;
import com.pluto.hn.home.Lobby2Activity;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.model.CallStatus;
import com.pluto.hn.home.commonlib.model.RemoteDevice;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.service.CallStackService;
import com.pluto.hn.home.session.CallClient;
import com.pluto.hn.home.session.VoIPSession;
import com.pluto.hn.home.signal.IRtcMessageEvents;
import com.pluto.rtc.lib.AppRTCAudioManager;
import com.pluto.rtc.lib.AppRTCClient;
import com.pluto.rtc.lib.PeerConnectionClient;

import org.webrtc.Camera2Enumerator;
import org.webrtc.CameraEnumerator;
import org.webrtc.EglBase;
import org.webrtc.IceCandidate;
import org.webrtc.Logging;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.SessionDescription;
import org.webrtc.StatsReport;
import org.webrtc.SurfaceViewRenderer;
import org.webrtc.VideoCapturer;
import org.webrtc.VideoSink;

import java.util.ArrayList;
import java.util.List;

public class VoIPCallSession implements  CallSession , Handler.Callback {
    private final static String TAG = VoIPCallSession.class.getSimpleName();

    private final Handler handler = new Handler(Looper.getMainLooper(), this);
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
    private static final String VIDEO_CODE_NAME = "H264 Baseline";
    public static final String ACTION_DIALOG_RESPONSE = "action_CallSessionDialog_response";
    public static final String EXTRA_RESULT = "extra_result";
    private final EglBase eglBase;
    private int duration = DEFAULT_DURATION;

    private SurfaceViewRenderer localRenderer ;
    private SurfaceViewRenderer remoteRenderer;

    private CallClient callClient;
    private CallStatus callStatus;

    private RemoteDevice remoteDevice;
    private String remoteBuilding;
    private String remoteUnit;

    private boolean isUsedSession = false;

    private final List<com.pluto.hn.home.session.CallSession.OnCallStatusChangedEvent> mRegisteredStatusChangedListeners = new ArrayList<>();
    private final List<com.pluto.hn.home.session.CallSession.OnDestroyedEvent> mRegisteredDestroyedEventListeners = new ArrayList<>();
    protected List<com.pluto.hn.home.session.CallSession.OnAboutToHangupEvent> mRegisteredAboutToHangupListeners = new ArrayList<>();


    private final ArrayList<CallSession.CallSessionCallback> callSessionCallbacks = new ArrayList<>();

    public VoIPCallSession(EglBase eglBase, SurfaceViewRenderer localRenderer, SurfaceViewRenderer remoteRenderer) {
        this.eglBase = eglBase;
        this.localRenderer = localRenderer;
        this.remoteRenderer = remoteRenderer;

    }


    @Override
    public boolean handleMessage(@NonNull Message message) {

        switch(message.what) {
            case MSG_DISMISS_DIALOG: {

                if(callStatus != CallStatus.TERMINATING) {
                    notifyTerminated();
                }
                break;
            }
            case MSG_CALL_STATUS_CHANGED: {
                //callStatusChanged(); //just1
                break;
            }
            case MSG_AUDIO_VOLUME_CHANGED: {
                // THIS IS NOT WORKING
//                if(peerConnectionClient != null)
//                    peerConnectionClient.setAudioVolume(message.arg1);
                if(mVoipSession != null) {
                    mVoipSession.setCallVolume(message.arg1);
                }
                break;
            }
        }
        return false;
    }

    public void initialize(Context context, SurfaceViewRenderer localRenderer, SurfaceViewRenderer remoteRenderer) {

    }


    private ProxyVideoSink remoteProxyRenderer;
    private ProxyVideoSink localProxyVideoSink;
    private final List<VideoSink> remoteSinks = new ArrayList<>();
    private VideoCapturer videoCapturer;

    public AppRTCClient.SignalingParameters rtcSignalingParams;
    public AppRTCClient.RoomConnectionParameters roomConnectionParameters;
    public SessionDescription remoteSessionDescription;

    private AppRTCAudioManager rtcAudioManager;
    private PeerConnectionClient peerConnectionClient;
    private PeerConnectionClient.PeerConnectionParameters peerConnectionParameters;
    private long callStartedTimeMs;
    private int mCallTimeout = 180*1000;
    private VoIPSession mVoipSession;

    public void addCallback(CallSessionCallback callback) {
        if (callback != null && !callSessionCallbacks.contains(callback)) {
            callSessionCallbacks.add(callback);
        }
    }

    public void removeCallback(CallSessionCallback callback) {
        callSessionCallbacks.remove(callback);
    }
    public void notifyCallConnected() {
        isUsedSession = true;
        CallStackService.stopRinging();
        if(rtcAudioManager != null) {
            rtcAudioManager.start(null);
            rtcAudioManager.setDefaultAudioDevice(AppRTCAudioManager.AudioDevice.SPEAKER_PHONE);
            rtcAudioManager.setSpeakerphoneOn(true);
            rtcAudioManager.setMicrophoneMute(false);
        }
        if(peerConnectionClient != null) {
            peerConnectionClient.setAudioEnabled(true);
            peerConnectionClient.setVideoEnabled(true);
            if(videoCapturer != null) {
                peerConnectionClient.startVideoSource();
            }
        }
        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallConnected(this);
        }
    }
    public void notifyRinging() {
        Log.d(TAG, "call ringing notifyRinging-" +CallType.WEBRTC + "size = " + (callSessionCallbacks != null ? callSessionCallbacks.size() : "null"));
        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallRining(this);
        }
    }
    public void notifyDialing() {
        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallDialing(this);
        }
    }
    public void notifyTerminated() {
        Log.d(TAG, "notifyTerminated" + CallType.WEBRTC + ":" + isUsedSession);
        clearResources();

        if( true ) {
            CallStackService.stopRinging(); // stops ringing
            CallStackService.setAudioManagerNormalMode();
            for (CallSessionCallback callback : callSessionCallbacks) {
                Log.d(TAG, "notfiyTerminated callback.onCallTerminated");
                callback.onCallTerminated(this);
            }
        }
    }

    public void notifyCallEnded() {
        Log.d(TAG, "notifyCallEnded" + CallType.WEBRTC);
        clearResources();

    }

    public void notifyCallFailed(String reason) {
        Log.d(TAG, "notifyCallFailed" + CallType.WEBRTC);

    }

    public void notifyCallMessage(String reason) {
        Log.d(TAG, "notifyCallMessage" + CallType.WEBRTC);
        for (CallSessionCallback callback : callSessionCallbacks) {
            callback.onCallMessage(this, reason);
        }
    }


    private final PeerConnectionClient.PeerConnectionEvents peerConnectionEvents
            = new PeerConnectionClient.PeerConnectionEvents() {
        @Override
        public void onLocalDescription(final SessionDescription sdp) {
            //if (Lobby2Activity.getInstance() != null) {
                final long delta = System.currentTimeMillis() - callStartedTimeMs;
                handler.post(() -> {
                    if (mVoipSession != null) {
                        if (mVoipSession.isIncoming()) { // outgoing
                            Log.d(TAG, "[peerConnection:incoming] Local SDP created... Send to the client");
                            Log.d(TAG, "sdp = " + sdp.description);
                            mVoipSession.sendOfferSdp(sdp);
                        } else {
                            Log.d(TAG, "[peerConnection:outgoing] Local SDP created... Send to the server");
                            mVoipSession.sendAnswerSdp(sdp);
                        }
                    }
                    if (peerConnectionParameters.videoMaxBitrate > 0) {
                        Log.d(TAG, "Set video maximum bitrate: " + peerConnectionParameters.videoMaxBitrate);
                        peerConnectionClient.setVideoMaxBitrate(peerConnectionParameters.videoMaxBitrate);
                    }
                });
            //}
        }

        @Override
        public void onIceCandidate(IceCandidate candidate) {
            handler.post(() -> {
                    if (mVoipSession != null) {
                        Log.d(TAG, "[peerConnection] onIceCandidate: incoming ? " + mVoipSession.isIncoming());
                        mVoipSession.sendLocalIceCandidate(candidate);
                    }
             });

        }

        @Override
        public void onIceCandidatesRemoved(IceCandidate[] candidates) {
            handler.post(()-> {
                    if (mVoipSession != null) {
                        Log.d(TAG, "[peerConnection] onIceCandidatesRemoved: " + mVoipSession.isIncoming());
                        mVoipSession.sendLocalIceCandidateRemovals(candidates);
                    }
             });

        }

        @Override
        public void onIceConnected() {

            final long delta = System.currentTimeMillis() - callStartedTimeMs;
            handler.post(() -> Log.d(TAG, "[peerConnection] ICE connected, delay=" + delta + "ms"));
            //mVoipSession.setCallStatus(CallStatus.CONNECTED);

        }

        @Override
        public void onIceDisconnected() {
            handler.post(() -> Log.d(TAG, "[peerConnection] ICE disconnected"));
        }

        @Override
        public void onConnected() {

            final long delta = System.currentTimeMillis() - callStartedTimeMs;
            handler.post(() -> {
                Log.d(TAG, "[peerConnection] DTLS connected, delay=" + delta + "ms");
                peerConnectionClient.enableStatsEvents(true, STAT_CALLBACK_PERIOD);
            });

        }

        @Override
        public void onDisconnected() {
            handler.post(()  -> Log.d(TAG, "[peerConnection] onDisconnected"));

        }

        @Override
        public void onPeerConnectionClosed() {
            Log.d(TAG, "[peerConnection] onPeerConnectionClosed");
            handler.post(() -> {
                    //Log.d(TAG, "onPeerConnectionClosed");
            });

        }

        @Override
        public void onPeerConnectionStatsReady(StatsReport[] reports) {
            handler.post(() -> Log.d(TAG, "[peerConnection] onPeerConnectionStatsReady"));
        }

        @Override
        public void onPeerConnectionError(String description) {
            Log.d(TAG, "[peerConnection] onPeerConnectionError");
//            에러 발생했을 때...
//            if (Lobby2Activity.getInstance() != null) {
//                Lobby2Activity.getInstance().runOnUiThread(() -> {
//                    if (isAdded()) {
//                        Toast.makeText(requireContext(), "ice connection Error", Toast.LENGTH_SHORT).show();
//                    }
//                });
//            }
            notifyCallFailed("[peerConnection] onPeerConnectionError");
        }
    };

    protected final IRtcMessageEvents rtcMessageCallback
            = new IRtcMessageEvents() {

        @Override
        public void onInviteReceived(boolean isServer,String sender, String device) {
            if(isServer) { // only client is making this event
                Log.d(TAG, "[peerConnection] the server received invite!! ");
                mVoipSession.setCallStatus(CallStatus.INCOMING);
            }
        }

        @Override
        public void onInviteUpdated(boolean isServer, String clientId) {
            if(mVoipSession.isIncoming()) { // only client will receive this message
                Log.d(TAG, "[peerConnection] the client received new clientId - " + clientId);
                ////////////////////////////////////////////////////////////////////
                // Mobile only
                // We already have the connection.
                // We must create peerConnectionClient with Local SignalParameters
                ////////////////////////////////////////////////////////////////////
                rtcSignalingParams = new AppRTCClient.SignalingParameters(
                        // Ice servers are not needed for direct connections.
                        SettingsHelper.getIceServerList(),
                        true, // Client side acts as the initiator on direct connections.
                        mVoipSession.getClientId(), // clientId
                        null, // wssUrl
                        null, // wwsPostUrl
                        null, // offerSdp
                        new ArrayList<>() // iceCandidates
                );

                peerConnectionClient.createPeerConnection(
                        localProxyVideoSink, remoteSinks, videoCapturer,
                        rtcSignalingParams);
                // Create offer. Offer SDP will be sent to answering client in
                // PeerConnectionEvents.onLocalDescription event.
                Log.d(TAG, "[peerConnection] Creating OFFER...");
                peerConnectionClient.createOffer();
            }
        }

        @Override
        public void onInviteAckReceived(boolean isServer,String sender, String device) {
            if(!isServer) { // only client is making this event
                Log.d(TAG, "[peerConnection] the server sent a response!! ");
                mVoipSession.setCallStatus(CallStatus.DIALING);
            }
        }

        @Override
        public void onConnectedToRoom(boolean isServer, AppRTCClient.SignalingParameters params) {
            Log.d(TAG, "[peerConnection] event - onConnectedToRoom(" + (isServer ? "server" : "client") + ")");
            if(!isServer) {
                //mVoipSession.setCallStatus(CallStatus.RINGING);
                //mVoipSession.setCallStatus(CallStatus.CONNECTED);
                Log.d(TAG, "[peerConnection] event - onConnectedToRoom(" + mVoipSession.getCallStatus());
            }

            if(!mVoipSession.isIncoming()) {
                if (params.offerSdp != null) {
                    if(localProxyVideoSink == null) Log.d(TAG, "[peerConnection] localProxyVideoSink is null!!");
                    peerConnectionClient.createPeerConnection(
                            localProxyVideoSink, remoteSinks, videoCapturer, params);
                    peerConnectionClient.setRemoteDescription(params.offerSdp);
                    Log.d(TAG, "[peerConnection] create an ANSWER...." + "\n" + params.offerSdp.description );
                    peerConnectionClient.createAnswer();
                } else {
                    Log.e(TAG, "[peerConnection] offer sdp is empty!!");
                }
            }
            else {
                Log.e(TAG, "[peerConnection] current voip session is an incoming one!! - ignore");
            }
        }

        @Override
        public void onRemoteDescription(boolean isServer, SessionDescription sdp) {
            Log.d(TAG, "[peerConnection] event - onRemoteDescription(" + (isServer ? "server" : "client") + ")");
            if(remoteSessionDescription == null) {
                if(isServer) {
                    // server only
                    mVoipSession.setCallStatus(CallStatus.RINGING);
                }
            }
            remoteSessionDescription = sdp;
            if(mVoipSession.isIncoming()) {
                peerConnectionClient.setRemoteDescription(remoteSessionDescription);
            }
        }

        @Override
        public void onRemoteIceCandidate(boolean isServer, IceCandidate candidate) {
            // not applicable for direct-connection.
            Log.d(TAG, "[peerConnection] onRemoteIceCandidate(" + (isServer ? "server" : "client") + ")");
            Log.d(TAG, "[peerConnection] " + candidate.sdp);
//            if(!isServer) {
//                mVoipSession.setCallStatus(CallStatus.RINGING);
//            }
            if(peerConnectionClient != null) {
                peerConnectionClient.addRemoteIceCandidate(candidate);
            }
        }

        @Override
        public void onRemoteIceCandidatesRemoved(boolean isServer, IceCandidate[] candidates) {
            if(candidates == null) return;
            Log.d(TAG, "onRemoteIceCandidatesRemoved(" + isServer + ")");
            if(peerConnectionClient != null) {
                peerConnectionClient.removeRemoteIceCandidates(candidates);
            }
        }

        @Override
        public void onRemoteAccepted(boolean isServer, String sender, String device) {
            Log.d(TAG, "[peerConnection] onRemoteAccepted & connected (" + (isServer ? "server" : "client") + ")");

            mVoipSession.setCallStatus(CallStatus.CONNECTED);
            notifyCallConnected();
        }

        @Override
        public void onRemoteMessage(boolean isServer, String infoMessage) {
            Log.d(TAG, "[peerConnection] onRemoteMessage(" + (isServer ? "server" : "client") + ") " + infoMessage);
            if(mVoipSession != null && !TextUtils.isEmpty(infoMessage)) {
                if(infoMessage.equals("lobby-door-open")) {
                    notifyCallMessage("lobby-door-open");
                    notifyCallEnded();
                }
            }
        }

        @Override
        public void onChannelClose(boolean isServer) {
            Log.d(TAG, "[peerConnection] onChannelClose(" + (isServer ? "server" : "client") + ") ");
            mVoipSession.setCallStatus(CallStatus.TERMINATING);
            notifyTerminated();
        }

        @Override
        public void onChannelError(boolean isServer, String description) {
            Log.d(TAG, "[peerConnection] onChannelError(" + (isServer ? "server" : "client") + ", " + description + ")");
            notifyCallFailed("[peerConnection] onChannelError(" + (isServer ? "server" : "client") + ", " + description + ")");
        }

        @Override
        public void onPickUpCall(boolean isServer) {
            Log.d(TAG, "[peerConnection] onPickUpCall(" + (isServer ? "server" : "client") + ")");
            mVoipSession.setCallStatus(CallStatus.CONNECTED);
        }
    };

    private @Nullable VideoCapturer createCameraCaptureMachine(CameraEnumerator enumerator) {
        final String[] deviceNames = enumerator.getDeviceNames();

        // First, try to find front facing camera
        Log.d(TAG, "[peerConnection] Looking for front facing cameras.");
        for (String deviceName : deviceNames) {
            if (enumerator.isFrontFacing(deviceName)) {
                VideoCapturer videoCapturer = enumerator.createCapturer(deviceName, null);
                if (videoCapturer != null) {
                    Log.d(TAG, "Creating front facing camera capturer.");
                    return videoCapturer;
                }
            }
        }

        // Front facing camera not found, try something else
        Log.d(TAG, "[peerConnection] Looking for other cameras.");
        for (String deviceName : deviceNames) {
            if (!enumerator.isFrontFacing(deviceName)) {
                Log.d(TAG, "Creating other camera capturer.");
                VideoCapturer videoCapturer = enumerator.createCapturer(deviceName, null);
                if (videoCapturer != null) {
                    return videoCapturer;
                }
            }
        }

        return null;
    }

//    private @Nullable VideoCapturer createVideoCaptureMachine() {
//        final VideoCapturer videoCapturer;
//        videoCapturer = createCameraCaptureMachine(new Camera2Enumerator(requireContext()));
//        if (videoCapturer == null) {
//            Log.e(TAG, "[peerConnection] Failed to open camera");
//            return null;
//        }
//        Logging.d(TAG, "[peerConnection] Creating capturer using camera1 API.");
//        return videoCapturer;
//    }


    private @Nullable VideoCapturer createVideoCaptureMachine(Context context) {
        final VideoCapturer videoCapturer;
        videoCapturer = createCameraCaptureMachine(new Camera2Enumerator(context));
        if (videoCapturer == null) {
            Log.e(TAG, "[peerConnection] Failed to open camera");
            return null;
        }
        Logging.d(TAG, "[peerConnection] Creating capturer using camera2 API.");
        return videoCapturer;
    }
    private boolean startCallNow(Context context, String building, String unit, String peerIp,
                                 RemoteDevice peerDevice) {
        if (mVoipSession != null) return false;

        this.remoteDevice = peerDevice;
        this.remoteBuilding = building;
        this.remoteUnit = unit;

        callClient = new CallClient(false);
        callClient.callType = "voip";
        callClient.device = (peerDevice == RemoteDevice.GUARDPHONE) ? "guardphone" : "interphone";
        callClient.ip = SettingsHelper.getWebsocketServer();
        callClient.address = building + "B" + unit + "U";

        Log.d(TAG, "[peerConnection] VOIP outgoing call created....[" + peerIp + "]");
        mVoipSession = new VoIPSession(Lobby2Activity.getInstance(), callClient, rtcMessageCallback);

        mVoipSession.addCallStatusChangedEvent(mCallStatusChangedListener);
        mVoipSession.addOnAboutToHangupListener(mAboutToHangupEvent);

        int volume = (int) SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5);
        CallStackService.startRinging(volume);

        int userValue = (int) SettingsHelper.get(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE, 50);
        long exposureTime = SettingsHelper.calculateExposureTime(userValue);

        peerConnectionParameters = new PeerConnectionClient.PeerConnectionParameters(
                ENABLE_VIDEO, false, true,
                VIDEO_WIDTH, VIDEO_HEIGHT, 15,
                (int) exposureTime, 512, VIDEO_CODE_NAME, true,
                false, 32, "PCMU",
                true, false,
                false,
                false,
                true,
                true,
                true,
                true,
                false,
                null);

        /*
        EglBase eglBase = EglBase.create();

        localRenderer.init(eglBase.getEglBaseContext(), null);
        localRenderer.setZOrderMediaOverlay(true);
        localRenderer.setEnableHardwareScaler(true);

        remoteRenderer.init(eglBase.getEglBaseContext(), null);
        remoteRenderer.setEnableHardwareScaler(false);
        */
        if (ENABLE_VIDEO) {
            videoCapturer = createVideoCaptureMachine(context);
        }

        peerConnectionClient = new PeerConnectionClient(context, eglBase, peerConnectionParameters, peerConnectionEvents);
        peerConnectionClient.createPeerConnectionFactory(new PeerConnectionFactory.Options());

//sj
//        localProxyVideoSink.setTarget(localRenderer);
//        remoteProxyRenderer.setTarget(remoteRenderer);
//        remoteSinks.add(remoteProxyRenderer);

        callStartedTimeMs = System.currentTimeMillis();

        try {
            mVoipSession.setInCallTimeout(mCallTimeout);
//            rtcAudioManager = AppRTCAudioManager.create(context);
//            rtcAudioManager.setMicrophoneMute(true);

            mVoipSession.makeCall();

            handler.sendEmptyMessage(MSG_CALL_STATUS_CHANGED);

            if (!mVoipSession.setPaused(false)) {
                Log.d(TAG,"startCallNow but callStatusChanged //");
                //callStatusChanged(); //just
                //notifyRinging();
            }

            //handler.sendEmptyMessageDelayed(MSG_CHECK_CALL_ALIVE, 30000);

        } catch (Exception e) {
            Log.d(TAG, e.getMessage(), e);
            return false;
        }

        if (TextUtils.isEmpty(mVoipSession.getRoomId())) {
            Log.e(TAG, "[peerConnection] The room id cannot be empty!!!");
//            Toast.makeText(context, "The room id cannot be zero!!!", Toast.LENGTH_SHORT).show();
        }

        return true;
    }

    public void setAudioEnabled(Context context) {
        Log.d(TAG, "setAudioEnabled");

        if (Looper.myLooper() == Looper.getMainLooper()) {
            // Already on UI thread
            rtcAudioManager = AppRTCAudioManager.create(context);
            //rtcAudioManager.setMicrophoneMute(true);
            if(mVoipSession != null) {
                Log.d(TAG, "setAudioEnabled-InCallMode");
                mVoipSession.setAudioManagerInCallMode();

            }
        } else {
            // Switch to UI thread
            new Handler(Looper.getMainLooper()).post(() -> {
                rtcAudioManager = AppRTCAudioManager.create(context);
                //rtcAudioManager.setMicrophoneMute(true);
                if(mVoipSession != null) {
                    Log.d(TAG, "setAudioEnabled-InCallMode");
                    mVoipSession.setAudioManagerInCallMode();

                }
            });
        }
    }
    private final Object mSyncLock = new Object();
    public void addCallStatusChangedEvent(com.pluto.hn.home.session.CallSession.OnCallStatusChangedEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredStatusChangedListeners.add(listener);
        }
    }

    public void removeCallStatusChangedEvent(com.pluto.hn.home.session.CallSession.OnCallStatusChangedEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredStatusChangedListeners.remove(listener);
        }
    }

    public void addOnAboutToHangupListener(com.pluto.hn.home.session.CallSession.OnAboutToHangupEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredAboutToHangupListeners.add(listener);
        }
    }

    public void removeOnAboutToHangupListener(com.pluto.hn.home.session.CallSession.OnAboutToHangupEvent listener) {
        synchronized (mSyncLock) {
            mRegisteredAboutToHangupListeners.remove(listener);
        }
    }

    public void starMedia() {

    }
    public void stopMedia() {

    }
    private void startLocalCamera() {

    }
    private void startRemoteView() {

    }
    private final com.pluto.hn.home.session.CallSession.OnCallStatusChangedEvent mCallStatusChangedListener
            = new com.pluto.hn.home.session.CallSession.OnCallStatusChangedEvent() {
        @Override
        public void onStatusChanged(com.pluto.hn.home.session.CallSession session,
                                    CallStatus status) {
            if(session != null ) {
                handler.sendEmptyMessage(MSG_CALL_STATUS_CHANGED);
            }
        }
    };

    private final com.pluto.hn.home.session.CallSession.OnAboutToHangupEvent mAboutToHangupEvent
            = (com.pluto.hn.home.session.CallSession session, String reason) -> {
        handler.post(new Runnable() {
                @Override
                public void run() {
                    Log.d(TAG, "[VoipCallSession] HangUpEvent");
                    notifyCallEnded();
//                    if(TextUtils.isEmpty(reason))
//                        return;
//                    if (reason.contains("Busy") || reason.contains("Decline")) {
//                        if (session != null) {
//                            // Toast.makeText(getContext(), "The line is busy", Toast.LENGTH_SHORT).show();
//                        }
//                    } else if (reason.contains("noSipSessionExist")) {
//                        if (session != null && !session.isIncoming()) {
//                            // Toast.makeText(getContext(),"The call is already terminated", Toast.LENGTH_SHORT).show();
//                        }
//                    }

                }
        });

    };

    private void cleareSomeResource() {

//        binding.localCameraFrame.release();
//        binding.remoteVideoFrame.release();

        handler.removeCallbacksAndMessages(null);
        handler.post(() -> {
            Log.d(TAG, "▶ [clearResources] UI 스레드에서 리소스 해제 시작");


            if (localProxyVideoSink != null) {
                localProxyVideoSink.setTarget(null);
                localProxyVideoSink = null;
            }

            if (remoteProxyRenderer != null) {
                remoteProxyRenderer.setTarget(null);
                remoteProxyRenderer = null;
            }

            if (localRenderer != null) {
                localRenderer.release();
                localRenderer = null;
            }

            if (remoteRenderer != null) {
                remoteRenderer.release();
                remoteRenderer = null;
            }

            if (videoCapturer != null) {
                try {
                    videoCapturer.stopCapture();
                } catch (InterruptedException e) {
                    Log.w(TAG, "Failed to stop capture", e);
                }
                videoCapturer.dispose();
                videoCapturer = null;
            }

            if (peerConnectionClient != null) {
                peerConnectionClient.close();
                peerConnectionClient = null;
            }

            Log.d(TAG, "✅ [clearResources] 리소스 해제 완료");
        });

        if(mVoipSession != null) {
            mVoipSession.removeCallStatusChangedEvent(mCallStatusChangedListener);
            mVoipSession.removeOnAboutToHangupListener(mAboutToHangupEvent);
        }
    }

    private void clearResources() {

//        binding.localCameraFrame.release();
//        binding.remoteVideoFrame.release();

        handler.removeCallbacksAndMessages(null);
        handler.post(() -> {
            Log.d(TAG, "▶ [clearResources] UI 스레드에서 리소스 해제 시작");

            if (rtcAudioManager != null) {
                rtcAudioManager.stop();
                rtcAudioManager = null;
            }

            if (localProxyVideoSink != null) {
                localProxyVideoSink.setTarget(null);
                localProxyVideoSink = null;
            }

            if (remoteProxyRenderer != null) {
                remoteProxyRenderer.setTarget(null);
                remoteProxyRenderer = null;
            }

            if (localRenderer != null) {
                localRenderer.release();
                localRenderer = null;
            }

            if (remoteRenderer != null) {
                remoteRenderer.release();
                remoteRenderer = null;
            }

            if (videoCapturer != null) {
                try {
                    videoCapturer.stopCapture();
                } catch (InterruptedException e) {
                    Log.w(TAG, "Failed to stop capture", e);
                }
                videoCapturer.dispose();
                videoCapturer = null;
            }

            if (peerConnectionClient != null) {
                peerConnectionClient.close();
                peerConnectionClient = null;
            }

            Log.d(TAG, "✅ [clearResources] 리소스 해제 완료");
        });

        if(mVoipSession != null) {
            mVoipSession.removeCallStatusChangedEvent(mCallStatusChangedListener);
            mVoipSession.removeOnAboutToHangupListener(mAboutToHangupEvent);
        }
        CallStackService.stopRinging();
    }

    private void callStatusChanged() {
        if(mVoipSession != null) {
            Log.d(TAG, " callStatusChanged [" + mVoipSession.getCallStatus().toString() + "]");
            switch(mVoipSession.getCallStatus()) {
                case INCOMING:
                    break;
                case DIALING:
                case RINGING:
                    if(mVoipSession.isIncoming()) {
                        notifyRinging();
                    }
                    else {
                        notifyRinging();
                    }
                    if(SystemInfo.isEmulator()) {
                        if(peerConnectionClient != null) {
                            peerConnectionClient.setAudioEnabled(true);
                            peerConnectionClient.setVideoEnabled(true);
                            if(videoCapturer != null) {
                                peerConnectionClient.startVideoSource();
                            }
                        }
                    }
                    break;
                case CONNECTED:
                    notifyCallConnected();
                    break;
                case TERMINATING:
                    notifyTerminated();
                    break;
            }
        }
    }
    @Override
    public void startCall(Context context, String building, String unit, String peerIp,
                          RemoteDevice peerDevice, SurfaceViewRenderer localRenderer, SurfaceViewRenderer remoteRenderer) {

        Log.d(TAG, "[VoipCallSession] startCall()");
        if( localRenderer == null) Log.d(TAG, "[VoipCallSession] is localRenderer is null");
        if( remoteRenderer == null) Log.d(TAG, "[VoipCallSession] is remoteRenderer is null");
        if( this.localRenderer == null) Log.d(TAG, "[VoipCallSession] is this.localRenderer is null");
        if( this.remoteRenderer == null) Log.d(TAG, "[VoipCallSession] is this.remoteRenderer is null");
        this.localRenderer = localRenderer;
        this.remoteRenderer = remoteRenderer;
        startCallNow( context,  building,  unit,  peerIp,peerDevice);

    }

    @Override
    public void endCall() {
        Log.d(TAG, "[VoipCallSession] endCall()");
        cleareSomeResource();
//        필요없
        if(mVoipSession != null) {
                mVoipSession.hangupCall();
                //mVoipSession.rejectCall();
                //notifyTerminated();
            mVoipSession = null;
        }
    }

    @Override
    public void setCallback(CallSessionCallback callback) {
        Log.d(TAG, "setCallback just called");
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
        return CallType.WEBRTC;
    }

    @Override
    public void setCallVolume(int callVolume) {
        mVoipSession.setCallVolume(callVolume);
    }

    @Override
    public void scheduleHangupTimer(int maxDuration) {
        mVoipSession.scheduleHangupTimer(maxDuration);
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
     this.localProxyVideoSink = localProxyVideoSink;
    }

    @Override
    public void setRemoteProxyRenderer(ProxyVideoSink remoteProxyRenderer) {

    }

    @Override
    public void setRemoteProxyVideoSink(ProxyVideoSink remoteProxyRenderer) {
        this.remoteProxyRenderer = remoteProxyRenderer;
    }

    @Override
    public void setLocalVideoView(LocalVideoReader videoRecorder) {

    }

    @Override
    public void setLocalVideoRecorder(LocalVideoReader videoRecorder) {

    }

    @Override
    public void setRemoteVideoPlayer(RemoteVideoPlayer videoPlayer) {

    }

    @Override
    public void setRemoteVideoView(RemoteVideoPlayer videoPlayer) {

    }

}
