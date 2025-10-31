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


package com.pluto.hn.home.session;

import android.app.Activity;
import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;
import android.util.Log;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.model.CallStatus;
import com.pluto.hn.home.commonlib.utils.Utils;
import com.pluto.hn.home.service.CallStackService;
import com.pluto.hn.home.signal.IRtcMessageEvents;
import com.pluto.hn.home.signal.RtcMessageClient;
import com.pluto.hn.home.signal.RtcMessageServer;

import org.webrtc.IceCandidate;
import org.webrtc.NetworkMonitor;
import org.webrtc.SessionDescription;

public class VoIPSession extends CallSession implements ICallSession {

    private final static String TAG = VoIPSession.class.getSimpleName();

    public static final String LOBBY = "lobbyphone";
    public static final String DEFAULT = "interphone";
    public static final String OFFICE = "officephone";
    public static final String GUARD = "guardphone";

    private String mTerminatingReason;
    private final Handler mHangupHandler = new Handler();
    private final Runnable mHangupRunnable = new Runnable() {
        @Override
        public void run() {
            mTerminatingReason = "noSipSessionExist";
            setCallStatus(CallStatus.TERMINATING);
        }
    };

    private final RtcMessageServer signalingServer;
    private final RtcMessageClient signalingClient;

    private String getHostAddress(String agent) {
        String result = agent.replace("rtc:", "");
        int starting = result.indexOf("@");
        return result.substring(starting+1);
    }

    private String getTargetAddress(String agent) {
        String result = agent.replace("rtc:", "");
        int ending = result.indexOf("@");
        return result.substring(0, ending);
    }

    /**
     * default constructor
     */
    public VoIPSession(Activity activity, CallClient client,
                       IRtcMessageEvents rtcMessageCallback) throws NullPointerException {
        super(activity, client.callType, client.device, client.address,
                client.incoming, client.subId > 0);
        signalingServer = CallStackService.getSignalServer();
        if(signalingServer != null) {
            signalingServer.registerCallback(rtcMessageCallback);
        }
        if(client.incoming) {
            String peerHost = getHostAddress(client.agent);
            String peerAddress = getTargetAddress(client.agent);
            String roomId = client.roomId;
            Log.d(TAG, "[Incoming] peerHost = " + peerHost + ", peerAddress = " + peerAddress + ", room id = " + roomId);
            signalingClient = RtcMessageClient.create(activity, false,
                    roomId, peerAddress, peerHost, rtcMessageCallback, client.device);
            setCallStatus(CallStatus.INCOMING);
        }
        else {
            String peerHost = client.ip;
            String peerAddress = client.address;
            String roomId = Utils.generateRandom(8); // random room id
            Log.d(TAG, "[Outgoing] peerHost = " + peerHost + ", peerAddress = " + peerAddress);
            signalingClient = RtcMessageClient.create(activity, true,
                    roomId, peerAddress, peerHost, rtcMessageCallback, client.device);
            setCallStatus(CallStatus.DIALING);
        }
    }


    public String getRoomId() {
        return String.valueOf(signalingClient.getRoomId());
    }

    public String getClientId() {
        return String.valueOf(signalingClient.getClientId());
    }


    /**
     *
     * @param paused paused status
     * @return
     */
    @Override
    public boolean setPaused(boolean paused) {
        if(super.setPaused(paused)) {
            setCallStatus(mStatus);
            return true;
        }
        return false;
    }


    /**
     * change melody volume
     * @param volume
     * @return current volume index
     */
    public int setBellVolume(int volume) {
        mBellVolume = volume;
        return mBellVolume;
    }

    /**
     * change in-call volume
     * @param volume
     */
    public void setCallVolume(int volume) { // 10 steps
        if(LauncherApp.getInstance() != null) {
            AudioManager audioManager = (AudioManager) LauncherApp.getInstance().getSystemService(Context.AUDIO_SERVICE);
            int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL);
            float adjustedVolume = maxVolume * (volume / 10.f);
            //audioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, (int)adjustedVolume, AudioManager.FLAG_PLAY_SOUND | AudioManager.FLAG_SHOW_UI);
            audioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, (int)adjustedVolume, 0);
            mCallVolume = volume;
            saveCallVolume();
        }
    }

    public void makeOffer() {
        if(isIncoming()) {
            signalingClient.startConnecting();
            setCallStatus(CallStatus.RINGING);
        }
    }

    /**
     * trying to make a call with local device name
     */
    @Override
    public void makeCall() {
        if(!isIncoming()) {
            CallStackService.setAudioManagerInCallMode();
            signalingClient.startConnecting();
            setCallStatus(CallStatus.DIALING);
        }
    }

    /**
     * 나중에 지울 것
     */
    public void makeCallNoAudio() {
        if(!isIncoming()) {
            //CallStackService.setAudioManagerInCallMode();
            signalingClient.startConnecting();
            setCallStatus(CallStatus.DIALING);
        }
    }

    public void setAudioManagerInCallMode() {
        CallStackService.setAudioManagerInCallMode();
    }
    /**
     * trying to connect a call with local device name
     */
    @Override
    public void acceptCall() {
        if(isIncoming()) {
            CallStackService.setAudioManagerInCallMode();
            if (signalingClient != null) {
                signalingClient.sendAccept();
                setCallStatus(CallStatus.CONNECTED);
            }
            if (signalingServer != null) {
                signalingServer.sendAccept();
                setCallStatus(CallStatus.CONNECTED);
            }

            if (getCallStatus() != CallStatus.CONNECTED) {
                mTerminatingReason = "noSipSessionExist";
                setCallStatus(CallStatus.TERMINATING);
            }
        }
    }

    @Override
    public void rejectCall() {
        Log.d(TAG, "[VOIPSession] reject the call");
        mTerminatingReason = "rejectCall";
        mIsMissed = false;
        hangupCall();
    }

    public void rejectAsMissed() {
        Log.d(TAG, "[VOIPSession] reject the call as a missed one");
        setCallStatus(CallStatus.TERMINATING);
        hangupCall();
    }

    /**
     * trying to hangup a call with local device name
     */
    @Override
    public void hangupCall() {
        Log.d(TAG, "[VOIPSession] hangup the call");
        disconnectFromRoom();
        mHangupHandler.removeCallbacks(mHangupRunnable);
        mHangupHandler.postDelayed(mHangupRunnable, 1000);
    }
    
    /**
     * Session 이 이미 종료되어 hangup 호출이 불가능할 때
     */
    public void terminateCall() {
        mTerminatingReason = "noSipSessionExist";
        setCallStatus(CallStatus.TERMINATING);
    }

    @Override
    public void setCallStatus(CallStatus status) {
        super.setCallStatus(status);
        switch(status) {
            case INCOMING:
                break;
            case DIALING:
                break;
            case RINGING:
                CallStackService.startRinging(5);
                super.setCallStatus(CallStatus.RINGING);
                break;
            case CONNECTED:
                mIsMissed = false;
                CallStackService.stopRinging();
                CallStackService.requestAudioFocus(AudioManager.STREAM_VOICE_CALL);
                break;
            case TERMINATING:
                mHangupHandler.removeCallbacks(mHangupRunnable);
                CallStackService.setAudioManagerNormalMode();
                Log.d(TAG, "call terminated changed -> " + mStatus);
                Log.d(TAG, String.valueOf(mRegisteredAboutToHangupListeners.size()));
                for(OnAboutToHangupEvent listener:mRegisteredAboutToHangupListeners) {
                    listener.onAboutToHangup(VoIPSession.this, mTerminatingReason);
                }
                break;
        }

    }

    @Override
    protected void finalize() throws Throwable {
        if(signalingClient != null) {
            signalingClient.disconnect();
        }
        if(signalingServer != null) {
            signalingServer.disconnect();
        }
        super.finalize();
    }

    public boolean isConnected() {
        if(isIncoming()) {
            return signalingServer.isConnected();
        }
        if(signalingClient != null) {
            return signalingClient.isConnected();
        }
        return false;
    }

    public void sendAcceptAck() {
        if(isIncoming()) {
            signalingServer.sendAcceptAck();
        }
        if(signalingClient != null) {
            signalingClient.sendAcceptAck();
        }
    }

    public void sendOfferSdp(final SessionDescription description) {
        if(isIncoming()) {
            signalingServer.sendOfferSdp(description);
        }
        if(signalingClient != null) {
            signalingClient.sendOfferSdp(description);
        }
    }

    public void sendAnswerSdp(final SessionDescription description) {
        if(isIncoming()) {
            signalingServer.sendAnswerSdp(description);
        }
        if(signalingClient != null){
            signalingClient.sendAnswerSdp(description);
        }
    }


    public void sendLocalIceCandidate(final IceCandidate candidate) {
        if(isIncoming()) {
            signalingServer.sendLocalIceCandidate(candidate);
        }
        if(signalingClient != null) {
            signalingClient.sendLocalIceCandidate(candidate);
        }
    }

    public void sendLocalIceCandidateRemovals(final IceCandidate[] candidates) {
        if(isIncoming()) {
            signalingServer.sendLocalIceCandidateRemovals(candidates);
        }
        if(signalingClient != null) {
            signalingClient.sendLocalIceCandidateRemovals(candidates);
        }
    }

    public void sendDoorOpen() {
        if(isIncoming()) {
            signalingServer.sendInfoMessage("open the door");
        }
        else {

        }
    }

    public void sendVideoStart() {

    }

    public void sendVideoStop() {

    }

    public void disconnectFromRoom() {
        Log.d(TAG, "[VOIPSession] disconnect from the room");
        boolean disconnectedSent = false;
        if(signalingServer.isConnected()) {
            signalingServer.sendBye(200);
            signalingServer.disconnect();
            disconnectedSent = true;
        }
        if(signalingClient != null) {
            signalingClient.sendBye(200);
            signalingClient.disconnect();
            disconnectedSent = true;
        }

        mTerminatingReason = "noSipSessionExist";
        setCallStatus(CallStatus.TERMINATING);

        // Work-around solution to stopMonitoring function
        // is not called from the native.
        if(NetworkMonitor.getInstance() != null) {
            NetworkMonitor.getInstance().stopMonitoring();
        }
    }

}

