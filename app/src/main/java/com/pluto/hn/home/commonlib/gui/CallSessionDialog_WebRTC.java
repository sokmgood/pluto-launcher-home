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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.slider.Slider;
import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.Lobby2Activity;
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
import com.pluto.hn.home.session.CallClient;
import com.pluto.hn.home.session.CallSession;
import com.pluto.hn.home.session.VoIPSession;
import com.pluto.hn.home.signal.IRtcMessageEvents;
import com.pluto.rtc.lib.AppRTCAudioManager;
import com.pluto.rtc.lib.AppRTCClient;
import com.pluto.rtc.lib.PeerConnectionClient;

import org.webrtc.Camera2Enumerator;
import org.webrtc.CameraEnumerator;
import org.webrtc.EglBase;
import org.webrtc.IceCandidate;
import org.webrtc.JavaI420Buffer;
import org.webrtc.Logging;
import org.webrtc.PeerConnectionFactory;
import org.webrtc.SessionDescription;
import org.webrtc.StatsReport;
import org.webrtc.VideoCapturer;
import org.webrtc.VideoFrame;
import org.webrtc.VideoSink;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CallSessionDialog_WebRTC extends DialogFragment implements
        DialogInterface.OnDismissListener, Handler.Callback {

    private final static String TAG = CallSessionDialog_WebRTC.class.getSimpleName();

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
    private int duration = DEFAULT_DURATION;

    private LayoutPlutoCommonDialogBinding binding;
    private CallClient callClient;
    private CallStatus callStatus;

    private RemoteDevice remoteDevice;
    private String remoteBuilding;
    private String remoteUnit;

    private void saveLocalSnapShot(
            final String remoteBuilding,
            final String remoteUnit,
            final VideoFrame videoFrame) {
        String aptName = (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE, "1234");
        String filePath = StorageHelper.getMediaStoragePath(StorageHelper.PATH_VISITOR);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd_HH_mm_ss", Locale.getDefault());
        String timeString =  sdf.format(new Date());
        filePath += String.format(Locale.getDefault(),
                "%s/%s/%s/%s.jpg", aptName, remoteBuilding, remoteUnit, timeString);

        if(StringHelper.isAnyEmpty(aptName, remoteBuilding, remoteUnit, filePath)) {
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

        VideoFrame.I420Buffer buffer = videoFrame.getBuffer().toI420();

        int width = buffer.getWidth();
        int height = buffer.getHeight();

        // YUV 데이터를 JPEG로 변환
        byte[] yuvBytes = new byte[width * height * 3 / 2];

        ByteBuffer yBuffer = buffer.getDataY();
        ByteBuffer uBuffer = buffer.getDataU();
        ByteBuffer vBuffer = buffer.getDataV();
        int strideY = buffer.getStrideY();
        int strideU = buffer.getStrideU();
        int strideV = buffer.getStrideV();

        // I420(YUV420) -> NV21 변환
        byte[] nv21 = new byte[width * height * 3 / 2];

        // Y 채널 복사
        for (int i = 0; i < height; i++) {
            yBuffer.position(i * strideY);
            yBuffer.get(nv21, i * width, width);
        }

        // VU 채널 복사 (NV21은 VU 순서)
        int uvStart = width * height;
        for (int i = 0; i < height / 2; i++) {
            uBuffer.position(i * strideU);
            vBuffer.position(i * strideV);
            for (int j = 0; j < width / 2; j++) {
                nv21[uvStart++] = vBuffer.get(); // V
                nv21[uvStart++] = uBuffer.get(); // U
            }
        }

        YuvImage yuvImage = new YuvImage(nv21, ImageFormat.NV21, width, height, null);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        yuvImage.compressToJpeg(new android.graphics.Rect(0, 0, width, height), 90, out);

        byte[] jpegBytes = out.toByteArray();

        File file = new File(filePath);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(jpegBytes);
            fos.flush();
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
            Log.i(TAG, "스냅샷 저장 완료: " + filePath);
        } catch (IOException e) {
            Log.e(TAG, "이미지 저장 실패: " + e.getMessage());
        }
    }


    private class ProxyVideoSink implements VideoSink {
        private VideoSink target;
        private CallSessionDialog_WebRTC dialog;
        private boolean isLocal = false;
        private int localFrameDropCount; // drop 5 frames

        public ProxyVideoSink(CallSessionDialog_WebRTC dialog, boolean isLocal) {
            super();
            this.dialog = dialog;
            this.isLocal = isLocal;
            localFrameDropCount = 0;
        }

        @Override
        synchronized public void onFrame(VideoFrame frame) {
            if (target == null) {
                //Logging.d(TAG, "Dropping frame in proxy because target is null.");
                return;
            }
            localFrameDropCount++;
            Log.d(TAG, "onFrame: " + (isLocal ? "local" : "remote") + ", count=" + localFrameDropCount);
            if(localFrameDropCount == 20 && isLocal) { // around 1 second later
                // drop first 5 frames && capture one frame
                saveLocalSnapShot(dialog.remoteBuilding, dialog.remoteUnit, frame);
            }
            target.onFrame(frame);
        }

        synchronized public void setTarget(VideoSink target) {
            this.target = target;
        }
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


    private final PeerConnectionClient.PeerConnectionEvents peerConnectionEvents
            = new PeerConnectionClient.PeerConnectionEvents() {
        @Override
        public void onLocalDescription(final SessionDescription sdp) {
            if(Lobby2Activity.getInstance() != null) {
                final long delta = System.currentTimeMillis() - callStartedTimeMs;
                Lobby2Activity.getInstance().runOnUiThread(() -> {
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
            }
        }

        @Override
        public void onIceCandidate(IceCandidate candidate) {
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> {
                    if (mVoipSession != null) {
                        Log.d(TAG, "[peerConnection] onIceCandidate: incoming ? " + mVoipSession.isIncoming());
                        mVoipSession.sendLocalIceCandidate(candidate);
                    }
                });
            }
        }

        @Override
        public void onIceCandidatesRemoved(IceCandidate[] candidates) {
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> {
                    if (mVoipSession != null) {
                        Log.d(TAG, "[peerConnection] onIceCandidatesRemoved: " + mVoipSession.isIncoming());
                        mVoipSession.sendLocalIceCandidateRemovals(candidates);
                    }
                });
            }
        }

        @Override
        public void onIceConnected() {
            if(Lobby2Activity.getInstance() != null) {
                final long delta = System.currentTimeMillis() - callStartedTimeMs;
                Lobby2Activity.getInstance().runOnUiThread(() -> Log.d(TAG, "[peerConnection] ICE connected, delay=" + delta + "ms"));
                mVoipSession.setCallStatus(CallStatus.CONNECTED);
            }
        }

        @Override
        public void onIceDisconnected() {
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> Log.d(TAG, "[peerConnection] ICE disconnected"));
            }
        }

        @Override
        public void onConnected() {
            if(Lobby2Activity.getInstance() != null) {
                final long delta = System.currentTimeMillis() - callStartedTimeMs;
                Lobby2Activity.getInstance().runOnUiThread(() -> {
                    Log.d(TAG, "[peerConnection] DTLS connected, delay=" + delta + "ms");
                    peerConnectionClient.enableStatsEvents(true, STAT_CALLBACK_PERIOD);
                });
            }
        }

        @Override
        public void onDisconnected() {
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> Log.d(TAG, "[peerConnection] onDisconnected"));
            }
        }

        @Override
        public void onPeerConnectionClosed() {
            Log.d(TAG, "[peerConnection] onPeerConnectionClosed");
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> {
                    //Log.d(TAG, "onPeerConnectionClosed");
                });
            }
        }

        @Override
        public void onPeerConnectionStatsReady(StatsReport[] reports) {
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> Log.d(TAG, "[peerConnection] onPeerConnectionStatsReady"));
            }
        }

        @Override
        public void onPeerConnectionError(String description) {
            Log.d(TAG, "[peerConnection] onPeerConnectionError");
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), "ice connection Error", Toast.LENGTH_SHORT).show();
                    }
                });
            }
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
                mVoipSession.setCallStatus(CallStatus.RINGING);
                //mVoipSession.setCallStatus(CallStatus.CONNECTED);
                Log.d(TAG, "[peerConnection] event - onConnectedToRoom(" + mVoipSession.getCallStatus());
            }

            if(!mVoipSession.isIncoming()) {
                if (params.offerSdp != null) {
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
            if(!isServer) {
                mVoipSession.setCallStatus(CallStatus.RINGING);
            }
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
            Log.d(TAG, "[peerConnection] onRemoteAccepted(" + (isServer ? "server" : "client") + ")");
            mVoipSession.setCallStatus(CallStatus.CONNECTED);
        }

        @Override
        public void onRemoteMessage(boolean isServer, String infoMessage) {
            Log.d(TAG, "[peerConnection] onRemoteMessage(" + (isServer ? "server" : "client") + ") " + infoMessage);
            if(mVoipSession != null && !TextUtils.isEmpty(infoMessage)) {
                if(infoMessage.equals("lobby-door-open")) {
                    //SensorService.setDoorOpen(false);
                    // 결과를 브로드캐스트로 전송
                    Intent intent = new Intent(ACTION_DIALOG_RESPONSE);
                    intent.putExtra(EXTRA_RESULT, "lobby-door-open");
                    LocalBroadcastManager.getInstance(requireContext())
                            .sendBroadcast(intent);

                    handler.removeCallbacksAndMessages(null);
                    clearResources();
                    dismiss();
                }
            }
        }

        @Override
        public void onChannelClose(boolean isServer) {
            mVoipSession.setCallStatus(CallStatus.TERMINATING);
        }

        @Override
        public void onChannelError(boolean isServer, String description) {
            Log.d(TAG, "[peerConnection] onChannelError(" + (isServer ? "server" : "client") + ", " + description + ")");
            if(Lobby2Activity.getInstance() != null) {
                Lobby2Activity.getInstance().runOnUiThread(() -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(), description, Toast.LENGTH_SHORT).show();
                    }
                });
            }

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
        for (String deviceName : deviceNames) {
            if(SystemInfo.isEmulator()) {
                // for emulator, pick the back facing camera
                if (!enumerator.isFrontFacing(deviceName)) {
                    VideoCapturer videoCapturer = enumerator.createCapturer(deviceName, null);
                    if (videoCapturer != null) {
                        Log.d(TAG, "Creating front facing camera capturer.");
                        return videoCapturer;
                    }
                }

            } else {
                Log.d(TAG, "[peerConnection] Looking for front facing cameras.");
                if (enumerator.isFrontFacing(deviceName)) {
                    VideoCapturer videoCapturer = enumerator.createCapturer(deviceName, null);
                    if (videoCapturer != null) {
                        Log.d(TAG, "Creating front facing camera capturer.");
                        return videoCapturer;
                    }
                }
            }
        }

        // Front facing camera not found, try something else
        Logging.d(TAG, "[peerConnection] Looking for other cameras.");
        for (String deviceName : deviceNames) {
            if (!enumerator.isFrontFacing(deviceName)) {
                Logging.d(TAG, "Creating other camera capturer.");
                VideoCapturer videoCapturer = enumerator.createCapturer(deviceName, null);
                if (videoCapturer != null) {
                    return videoCapturer;
                }
            }
        }

        return null;
    }

    private @Nullable VideoCapturer createVideoCaptureMachine() {
        final VideoCapturer videoCapturer;
        videoCapturer = createCameraCaptureMachine(new Camera2Enumerator(requireContext()));
        if (videoCapturer == null) {
            Log.e(TAG, "[peerConnection] Failed to open camera");
            return null;
        }
        Logging.d(TAG, "[peerConnection] Creating capturer using camera2 API.");
        return videoCapturer;
    }

    private final CallSession.OnCallStatusChangedEvent mCallStatusChangedListener
            = new CallSession.OnCallStatusChangedEvent() {
        @Override
        public void onStatusChanged(CallSession session,
                                    CallStatus status) {
            if(session != null ) {
                handler.sendEmptyMessage(MSG_CALL_STATUS_CHANGED);
            }
        }
    };

    private final CallSession.OnAboutToHangupEvent mAboutToHangupEvent
            = (CallSession session, String reason) -> {
        if(Lobby2Activity.getInstance() != null) {
            Lobby2Activity.getInstance().runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Log.d(TAG, " onAboutToHangupEvent");
                    if(TextUtils.isEmpty(reason))
                        return;
                    if (reason.contains("Busy") || reason.contains("Decline")) {
                        if (session != null) {
                           // Toast.makeText(getContext(), "The line is busy", Toast.LENGTH_SHORT).show();
                        }
                    } else if (reason.contains("noSipSessionExist")) {
                        if (session != null && !session.isIncoming()) {
                           // Toast.makeText(getContext(),"The call is already terminated", Toast.LENGTH_SHORT).show();
                        }
                    }

                }
            });
        }
    };

    private boolean startCallNow(String building, String unit, String peerIp, RemoteDevice peerDevice) {
        if (mVoipSession == null) {

            callClient = new CallClient(false);
            callClient.callType = "voip";
            if (peerDevice == RemoteDevice.OFFICEPHONE) {
                callClient.device = "officephone";
            } else if (peerDevice == RemoteDevice.GUARDPHONE){
                callClient.device = "guardphone";
            } else {
                callClient.device = "interphone";
            }
            callClient.ip = peerIp;
            callClient.address = building + "B" + unit + "U";
            this.remoteDevice = peerDevice;
            this.remoteBuilding = building;
            this.remoteUnit = unit;

            int volume = (int)SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5);
            CallStackService.startRinging(volume); // always ringing
            Log.e(TAG, "[peerConnection] VOIP outgoing call created...." + peerIp);
            mVoipSession = new VoIPSession(Lobby2Activity.getInstance(), callClient, rtcMessageCallback);
            int userValue = (int)SettingsHelper.get(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE, 50);
            long exposureTime = SettingsHelper.calculateExposureTime(userValue);
            peerConnectionParameters =
                    new PeerConnectionClient.PeerConnectionParameters(
                            ENABLE_VIDEO, false, true,
                            VIDEO_WIDTH, VIDEO_HEIGHT, 15,
                            (int)exposureTime, 512, VIDEO_CODE_NAME, true,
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
            EglBase eglBase = EglBase.create();

            binding.localCameraFrame.init(eglBase.getEglBaseContext(), null);
            binding.localCameraFrame.setZOrderMediaOverlay(true);
            binding.localCameraFrame.setEnableHardwareScaler(true /* enabled */);

            binding.remoteVideoFrame.init(eglBase.getEglBaseContext(), null);
            binding.remoteVideoFrame.setEnableHardwareScaler(false /* enabled */);

            if(ENABLE_VIDEO) {
                videoCapturer = createVideoCaptureMachine();
            }

            peerConnectionClient = new PeerConnectionClient(
                    getContext(), eglBase, peerConnectionParameters, peerConnectionEvents);

            PeerConnectionFactory.Options options = new PeerConnectionFactory.Options();
            peerConnectionClient.createPeerConnectionFactory(options);

            localProxyVideoSink.setTarget(binding.localCameraFrame);
            remoteProxyRenderer.setTarget(binding.remoteVideoFrame);
            remoteSinks.add(remoteProxyRenderer);
            callStartedTimeMs = System.currentTimeMillis();

            try {
                mVoipSession.setInCallTimeout(mCallTimeout);
                rtcAudioManager = AppRTCAudioManager.create(getContext());
                rtcAudioManager.setMicrophoneMute(true);
                mVoipSession.addCallStatusChangedEvent(mCallStatusChangedListener);
                mVoipSession.addOnAboutToHangupListener(mAboutToHangupEvent);
                mVoipSession.makeCall();
                // make sure current call status applied
                handler.sendEmptyMessage(MSG_CALL_STATUS_CHANGED);

                if (mVoipSession != null) {
                    if (!mVoipSession.setPaused(false)) {
                            // when setPaused returns true, callStatusChanged will be called
                            // automatically by calling "registerReceiver()" method.
                            // so we have make sure 'callStatusChanged()' method is called when it's not.
                            callStatusChanged();
                    }
                    handler.sendEmptyMessageDelayed(MSG_CHECK_CALL_ALIVE, 3000);
                }
                else {
                    Log.e(TAG, "[peerConnection] mVoipSession is missing ");
                    return false;
                }


                if(SystemInfo.isEmulator()) { // only client will receive this message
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
                    peerConnectionClient.setAudioEnabled(false);
                    peerConnectionClient.setVideoEnabled(true);
                    peerConnectionClient.startVideoSource();
                }
            }
            catch(Exception e) {
                Log.e(TAG,e.getMessage());
                return false;
            }

            if(StringHelper.isEmpty(mVoipSession.getRoomId())) {
                Log.e(TAG, "[peerConnection] The room id cannot be empty!!!");
                Toast.makeText(getContext(),
                        "The room id cannot be zero!!!", Toast.LENGTH_SHORT).show();
                //((CallViewActivity)getActivity()).finishDelayed(3000);
            }
            return true;
        }
        else {
            return false;
        }
    }

    private void startOutgoingCall(String building, String unit, RemoteDevice device) {
        // you don't need to know the device ip address
        // RTC server will automatically match two devices
        startCallNow(building, unit, SettingsHelper.getWebsocketServer(), device);
        setCallStatus(CallStatus.DIALING);
    }

    private void startSecurityCall(String ipAddress) {
        String building = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        startCallNow(building, "0001", SettingsHelper.getWebsocketServer(), RemoteDevice.GUARDPHONE);
        setCallStatus(CallStatus.DIALING);
    }

    private void startOfficeCall(String ipAddress) {
        startCallNow("0100", "0001", SettingsHelper.getWebsocketServer(), RemoteDevice.OFFICEPHONE);
        setCallStatus(CallStatus.DIALING);
    }

    public static CallSessionDialog_WebRTC make(String dong, String ho, RemoteDevice remoteDevice) {
        return new CallSessionDialog_WebRTC(dong, ho, remoteDevice);
    }

    public static CallSessionDialog_WebRTC officeCall(String dong, String ho) {
        return make(dong, ho, RemoteDevice.OFFICEPHONE);
    }

    public static CallSessionDialog_WebRTC securityCall(String dong, String ho) {
        return make(dong, ho, RemoteDevice.GUARDPHONE);
    }

    public static CallSessionDialog_WebRTC residentCall(String dong, String ho) {
        return make(dong, ho, RemoteDevice.INTERPHONE);
    }

    public CallSessionDialog_WebRTC(String dong, String ho, RemoteDevice remoteDevice) {
        super();
        Bundle bundle = new Bundle();
        bundle.putString("addressDong", dong);
        bundle.putString("addressHo", ho);
        bundle.putString("remoteDevice", remoteDevice.toString());
        setArguments(bundle);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = LayoutPlutoCommonDialogBinding.inflate(inflater, container, true);
        if(getArguments() != null) {
            remoteBuilding = getArguments().getString("addressDong");
            remoteUnit = getArguments().getString("addressHo");

            remoteProxyRenderer = new ProxyVideoSink(this,false);
            localProxyVideoSink = new ProxyVideoSink(this,true);

            String remoteType = getArguments().getString("remoteDevice");
            if(RemoteDevice.GUARDPHONE.toString().equals(remoteType)) {
                startSecurityCall("");
            }
            else if(RemoteDevice.OFFICEPHONE.toString().equals(remoteType)) {
                startOfficeCall("");
            }
            else if(RemoteDevice.INTERPHONE.toString().equals(remoteType)
                && (!StringHelper.isEmpty(remoteBuilding) && !StringHelper.isEmpty(remoteUnit))) {
                startOutgoingCall(remoteBuilding, remoteUnit, RemoteDevice.INTERPHONE);
            }
        }

        binding.buttonLayout.setOnClickListener( v -> {
            new Handler(Looper.getMainLooper()).postDelayed(this::callTerminat, 100);
            //handler.sendEmptyMessage(MSG_DISMISS_DIALOG);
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
    public boolean handleMessage(@NonNull Message message) {
        switch(message.what) {
            case MSG_CHECK_CALL_ALIVE:
            case MSG_DISMISS_DIALOG: {
                if(callStatus != CallStatus.TERMINATING) {
                    setCallStatus(CallStatus.TERMINATING);
                } else {
                    dismiss(); // close dialog
                }
                break;
            }
            case MSG_CALL_STATUS_CHANGED: {
                callStatusChanged();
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

    private void refreshDismissMessage() {
        handler.removeCallbacksAndMessages(null);
        handler.sendEmptyMessageDelayed(MSG_DISMISS_DIALOG, 30000);
    }

    private void callStatusChanged() {
        if(mVoipSession != null) {

            Log.d(TAG, "[peerConnection] Call status changed => [" + mVoipSession.getCallStatus().toString() + "]");

            switch(mVoipSession.getCallStatus()) {
                case INCOMING:
                    setCallStatus(CallStatus.INCOMING);
                    refreshDismissMessage();
                    break;
                case RINGING:
                    if(mVoipSession.isIncoming()) {
                        setCallStatus(CallStatus.INCOMING);
                    }
                    else {
                        setCallStatus(CallStatus.RINGING);
                    }

                    refreshDismissMessage();
                    break;
                case CONNECTED:
                    Log.d(TAG, "[peerConnection] Starting the audio manager...");
                    handler.removeMessages(MSG_DISMISS_DIALOG);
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
                    setCallStatus(CallStatus.CONNECTED);
                    break;
                case TERMINATING:
                    if(callStatus != CallStatus.TERMINATING) {
                        setCallStatus(CallStatus.TERMINATING);
                    }
                    break;
            }
        }
    }
    private void setCallStatus(CallStatus status) {
        if(mVoipSession == null) {
            SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
            return;
        }
        switch(status) {
            case RINGING:
            case DIALING:
                SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, true);
                AudioService.setMicMute(true);
                switch(remoteDevice) {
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
                                remoteBuilding, remoteUnit );
                        binding.imageView.setImageResource(R.drawable.icon_interphone);
                        binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                        binding.secondaryText.setText(R.string.phrase_wait);
                        break;
                }
                break;
            case CONNECTED:
                if(callStatus != status) {
                    int maxDuration = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_MAX_DURATION, DEFAULT_TALKING_TIME);
                    int callVolume = (int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME, 5);
                    Logger.e(TAG, "setting the call volume = " + callVolume);
                    AudioService.setAudioDefaultMixerVolume(); // adjust mic gain (H/W)
                    AudioService.setMicMute(false);
                    mVoipSession.setCallVolume(callVolume);
                    mVoipSession.scheduleHangupTimer(maxDuration);
                    switch(remoteDevice) {
                        case OFFICEPHONE:
                            binding.imageView.setImageResource(R.drawable.icon_manager);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>관리사무소</font>와<br>연결 되었습니다.", 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                        case GUARDPHONE:
                            binding.imageView.setImageResource(R.drawable.icon_guard);
                            binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>경비실</font>과<br>연결 되었습니다", 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                        case INTERPHONE:
                            String primaryMsg = String.format(Locale.getDefault(),
                                    "<font color='#439bff'>%s</font>동 <font color='#439bff'>%s</font>호와<br>연결 되었습니다",
                                    remoteBuilding, remoteUnit );
                            binding.imageView.setImageResource(R.drawable.icon_user);
                            binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                            binding.secondaryText.setText(R.string.phrase_talk);
                            break;
                    }
                }
                break;

            case TERMINATING:
                if(callStatus != status) {
                    if(callStatus != CallStatus.CONNECTED) {
                        switch (remoteDevice) {
                            case OFFICEPHONE:
                                binding.imageView.setImageResource(R.drawable.icon_terminating);
                                binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>관리사무소</font>가<br>호출되지 않았습니다.", 0));
                                binding.secondaryText.setText(R.string.retry_calling_office);
                                break;
                            case GUARDPHONE:
                                binding.imageView.setImageResource(R.drawable.icon_terminating);
                                binding.primaryText.setText(Html.fromHtml("<font color='#439bff'>경비실</font>이<br>호출되지 않았습니다.", 0));
                                binding.secondaryText.setText(R.string.retry_calling_security);
                                break;
                            case INTERPHONE:
                                String primaryMsg = String.format(Locale.getDefault(),
                                        "<font color='#26c6da'>%s</font>동 <font color='#439bff'>%s</font>호가<br>호출되지 않았습니다.",
                                        remoteBuilding, remoteUnit);
                                binding.imageView.setImageResource(R.drawable.icon_user_terminating);
                                binding.primaryText.setText(Html.fromHtml(primaryMsg, 0));
                                binding.secondaryText.setText(R.string.retry_calling_resident);
                                break;
                        }
                    }
                    mVoipSession.cancelHangupTimer();
                }

                SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
                handler.removeCallbacksAndMessages(null);
                cleanUpResources();
                new Handler(Looper.getMainLooper()).postDelayed(() -> dismiss(), 1500);
                return;
        }
        callStatus = status;
    }
    private void callTerminat() {

        mVoipSession.cancelHangupTimer();

        SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
        handler.removeCallbacksAndMessages(null);
        cleanUpResources();
        new Handler(Looper.getMainLooper()).postDelayed(() -> dismiss(), 1500);
    }
    private void cleanUpResources() {
        Log.d(TAG, "dialog dismissed - clear resources");
        CallStackService.stopRinging();
        clearResources();
        if(mVoipSession != null) {
            mVoipSession.hangupCall();
            mVoipSession = null;
        }
    }
    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {

        super.onDismiss(dialog);
        cleanUpResources();
        Intent intent = new Intent(LauncherApp.ACTION_KEY_DOWN_EVENT);
        LocalBroadcastManager.getInstance(requireContext())
                .sendBroadcast(intent);
    }

    private void clearResources() {

        binding.localCameraFrame.release();
        binding.remoteVideoFrame.release();

        handler.removeCallbacksAndMessages(null);
        if(rtcAudioManager != null) {
            rtcAudioManager.stop();
            rtcAudioManager = null;
        }
        if(peerConnectionClient != null) {
            peerConnectionClient.setVideoEnabled(false);
            peerConnectionClient.setAudioEnabled(false);
            peerConnectionClient.stopVideoSource();
            peerConnectionClient.close();
            peerConnectionClient = null;
        }
        remoteProxyRenderer.setTarget(null);
        localProxyVideoSink.setTarget(null);
        if(videoCapturer != null) {
            try {
                videoCapturer.stopCapture();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            videoCapturer = null;
        }
        if(mVoipSession != null) {
            mVoipSession.removeCallStatusChangedEvent(mCallStatusChangedListener);
            mVoipSession.removeOnAboutToHangupListener(mAboutToHangupEvent);
        }
        CallStackService.stopRinging();
    }


}
