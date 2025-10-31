package com.pluto.hn.home.session;

import com.pluto.hn.home.commonlib.model.CallStatus;

import java.util.Date;

public interface ICallSession {

    /**
     *
     * @return
     */
    Date getStartedTime();

    /**
     *
     * @return
     */
    Date getCallEndTime();

    /**
     *
     * @return
     */
    long getDuration();

    /**
     *
     * @return
     */
    boolean isIncoming();

    /**
     *
     * @return
     */
    String getPeerDevice();

    /**
     *
     * @return
     */
    String getPeerNumber();

    /**
     *
     * @return
     */
    CallStatus getCallStatus();

    /**
     *
     * @return
     */
    long getSessionId();

    /**
     *
     * @return
     */
    boolean isMissed();

    /**
     *
     * @return
     */
    Date getCallConnectedTime();



    /**
     *
     */
    boolean setPaused(boolean enable);


    /**
     * change melody volume
     * @param volume
     * @return current volume index
     */
    int setBellVolume(int volume);

    /**
     * change in-call volume
     * @param volume
     */
    void setCallVolume(int volume);

    /**
     * trying to make a call with local device name
     */
    void makeCall();

    /**
     * trying to connect a call with local device name
     */
    void acceptCall();

    /**
     * trying to hangup a call with local device name
     */
    void rejectCall();
    /**
     * trying to hangup a call with local device name
     */
    void hangupCall();
}
