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
import android.util.Log;

import com.pluto.h323.stack.media.LocalVideoReader;
import com.pluto.h323.stack.media.RemoteVideoPlayer;
import com.pluto.hn.home.commonlib.model.RemoteDevice;

import org.webrtc.SurfaceViewRenderer;

public interface CallSession {
    void startCall(Context context, String building, String unit, String peerIp,
                   RemoteDevice peerDevice, SurfaceViewRenderer localRenderer, SurfaceViewRenderer remoteRenderer);
    void endCall();
    void notifyCallConnected();
    void notifyRinging();
    void notifyDialing();
    void notifyTerminated();
    void notifyCallEnded();
    void notifyCallFailed(String reason);
    void notifyCallMessage(String reason);

    void setCallback(CallSessionCallback callback);
    CallSessionCallback getCallback();
    boolean getUsedSession();
    void setUsedSession(boolean usedSession);
    CallType getType(); // WEBRTC or H323

    void setCallVolume(int callVolume);

    void scheduleHangupTimer(int maxDuration);

    ProxyVideoSink getRemoteProxyRenderer();
    ProxyVideoSink getLocalProxyVideoSink();
    void setLocalProxyVideoSink(ProxyVideoSink localProxyVideoSink);
    void setRemoteProxyRenderer(ProxyVideoSink remoteProxyRenderer);

    void setRemoteProxyVideoSink(ProxyVideoSink remoteProxyRenderer);

    void setLocalVideoView(LocalVideoReader videoRecorder);
    void setLocalVideoRecorder(LocalVideoReader videoRecorder);
    void setRemoteVideoPlayer(RemoteVideoPlayer videoPlayer);
    void setRemoteVideoView(RemoteVideoPlayer videoPlayer);

    void setAudioEnabled(Context context);

    interface CallSessionCallback {
        void onCallConnected(CallSession session);
        void onCallRining(CallSession session);
        void onCallDialing(CallSession session);
        void onCallTerminated(CallSession session);
        void onCallEnded(CallSession session);
        void onCallFailed(CallSession session, String reason);

        void onCallMessage(CallSession session, String message);
    }
}
