package com.pluto.hn.home.signal;

import org.webrtc.IceCandidate;
import org.webrtc.SessionDescription;

public interface IRtcMessageActions {

    void startConnecting();
    /**
     * Send Invite to the other participant
     */
    void sendInvite();


    /**
     * Send Invite Ack to the other participant
     */
    void sendInviteAck();

    /**
     * Send offer SDP to the other participant.
     */
    void sendOfferSdp(final SessionDescription sdp);

    /**
     * Send answer SDP to the other participant.
     */
    void sendAnswerSdp(final SessionDescription sdp);

    /**
     * Send Ice candidate to the other participant.
     */
    void sendLocalIceCandidate(final IceCandidate candidate);

    /**
     * Send removed ICE candidates to the other participant.
     */
    void sendLocalIceCandidateRemovals(final IceCandidate[] candidates);

    /**
     * Send and call accepting to the other participant.
     */
    void sendAccept();

    /**
     * lobby response send AcceptAck When received Accept from signal Server
     */
    void sendAcceptAck();
    /**
     * Send an informative message to the other participant.
     */
    void sendInfoMessage(String message);

    /**
     * Send bye (hang up)
     */
    void sendBye(int code);


    void disconnect();
}
