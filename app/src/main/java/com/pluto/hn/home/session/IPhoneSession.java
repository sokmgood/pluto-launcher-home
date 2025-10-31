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


package com.pluto.hn.home.session;

import com.pluto.hn.home.commonlib.model.CallStatus;
import com.pluto.hn.home.commonlib.model.CallType;
import com.pluto.hn.home.commonlib.model.LocalDevice;
import com.pluto.hn.home.commonlib.model.RemoteDevice;

import java.util.Date;

public interface IPhoneSession {

    /**
     *
     * @return
     */
    CallType getCallType();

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
    LocalDevice getMyDevice();

    /**
     *
     * @return
     */
    RemoteDevice getPeerDevice();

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
     * @param local
     */
    void setMyDevice(LocalDevice local);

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
     * @return current volume index
     */
    void setCallVolume(int volume);

    /**
     * trying to make a call with local device name
     * @return
     */
    boolean makeCall();

    /**
     * trying to connect a call with local device name
     * @return
     */
    boolean acceptCall();

    /**
     * trying to hangup a call with local device name
     */
    void rejectCall();
    /**
     * trying to hangup a call with local device name
     */
    void hangupCall();
}
