package com.pluto.pjsip2.stack;

import org.pjsip.pjsua2.OnCallMediaEventParam;
import org.pjsip.pjsua2.OnInstantMessageParam;
import org.pjsip.pjsua2.OnTimerParam;

public interface SipStackObserver {
    void notifyRegState(int code, String reason, long expiration);
    void notifyIncomingCall(SipCallAgent callAgent);
    void notifyCallState(SipCallAgent callAgent, boolean maybeTerminated);
    void notifyCallMediaState(SipCallAgent callAgent);
    void notifyChangeNetwork();
    void notifyCallMediaEvent(SipCallAgent callAgent, OnCallMediaEventParam prm);
    void notifyTimer(OnTimerParam prm);
    void notifyInstanceMessage(OnInstantMessageParam prm);
}
