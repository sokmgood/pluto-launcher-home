package com.pluto.hn.home.signal;

import com.pluto.rtc.lib.AppRTCClient;

import org.webrtc.IceCandidate;
import org.webrtc.SessionDescription;

public interface IRtcMessageEvents {

    /**
     * A client sent a invite message.
     * and the server received (only server will receive this message)
     */
    void onInviteReceived(boolean isServer, String sender, String device);

    /**
     * WS server send update message with the server-generated client id
     * @param isServer
     * @param clientId
     */
    void onInviteUpdated(boolean isServer, String clientId);

    /**
     * The server send 'invite-ack" after it receives "invite"
     * so this event will be fired when the client receives server's "invite-ack".
     */
    void onInviteAckReceived(boolean isServer, String sender, String device);

    /**
     * Callback fired once the room's signaling parameters
     * SignalingParameters are extracted.
     */
    void onConnectedToRoom(boolean isServer, final AppRTCClient.SignalingParameters params);

    /**
     * Callback fired once remote SDP is received.
     */
    void onRemoteDescription(boolean isServer, final SessionDescription sdp);

    /**
     * Callback fired once remote Ice candidate is received.
     */
    void onRemoteIceCandidate(boolean isServer, final IceCandidate candidate);

    /**
     * Callback fired once remote Ice candidate removals are received.
     */
    void onRemoteIceCandidatesRemoved(boolean isServer, final IceCandidate[] candidates);

    /**
     * Callback fired once remote send some type of message
     * @param sender
     * @param device
     */
    void onRemoteAccepted(boolean isServer, String sender, String device);

    /**
     * Callback fired once remote send some type of message
     * @param info String
     */
    void onRemoteMessage(boolean isServer, final String info);

    /**
     * Callback fired once channel is closed.
     */
    void onChannelClose(boolean isServer);

    /**
     * Callback fired once channel error happened.
     */
    void onChannelError(boolean isServer, final String description);

    /**
     * Callback on Pick Up the Call
     */
    void onPickUpCall(boolean isServer);

}
