package com.pluto.pjsip2.stack;

import android.util.Log;

import org.pjsip.pjsua2.Account;
import org.pjsip.pjsua2.AccountConfig;
import org.pjsip.pjsua2.CallOpParam;
import org.pjsip.pjsua2.Endpoint;
import org.pjsip.pjsua2.OnIncomingCallParam;
import org.pjsip.pjsua2.OnIncomingSubscribeParam;
import org.pjsip.pjsua2.OnInstantMessageParam;
import org.pjsip.pjsua2.OnInstantMessageStatusParam;
import org.pjsip.pjsua2.OnRegStartedParam;
import org.pjsip.pjsua2.OnRegStateParam;
import org.pjsip.pjsua2.OnSendRequestParam;
import org.pjsip.pjsua2.pjsip_status_code;

public class SipAccount extends Account {

    private static final String TAG = SipAccount.class.getSimpleName();

    private AccountConfig accountConfig;

    private SipStackObserver callAgentObserver;
    private Endpoint endpoint;
    public void setCallStackObserver(SipStackObserver observer) {
        synchronized (this) {
            callAgentObserver = observer;
        }
    }

    /* registration not supported yet, only supports peer-to-peer calls
     */
    public SipAccount(AccountConfig config, Endpoint endpoint) {
        this.endpoint = endpoint;
        accountConfig = config;
//        AuthCredInfoVector creds = accountConfig.getSipConfig().getAuthCreds();
//        creds.add(new AuthCredInfo("Digest", "*", username, 0, password));
    }

    public AccountConfig getAccountConfig() {
        return accountConfig;
    }

    @Override
    public void onIncomingCall(OnIncomingCallParam prm) {
        Log.d(TAG, "======== Incoming call ======== : " + prm.getCallId());
        synchronized (this) {
            SipCallAgent sipCallAgent = new SipCallAgent(this, prm.getCallId(), endpoint);
            CallOpParam callOpParam = new CallOpParam();
            callOpParam.setStatusCode(pjsip_status_code.PJSIP_SC_PROGRESS);
            try {
                // Answer the incoming call with a 183 progress status
                sipCallAgent.answer(callOpParam);
            } catch (Exception e) {
                Log.e(TAG, "Error process incoming call", e);
            }
            if(callAgentObserver != null)
                callAgentObserver.notifyIncomingCall(sipCallAgent);
        }
    }

    @Override
    public void onRegStarted(OnRegStartedParam prm) {
        super.onRegStarted(prm);
    }

    @Override
    public void onRegState(OnRegStateParam prm) {
        super.onRegState(prm);
        // Handle registration state change if needed
        synchronized (this) {
            if(callAgentObserver != null) {
                callAgentObserver.notifyRegState(prm.getCode(), prm.getReason(),
                        prm.getExpiration());
            }
        }
    }

    @Override
    public void onInstantMessage(OnInstantMessageParam prm) {
        Log.d(TAG,"======== Incoming message ======== ");
        Log.d(TAG,"From     : " + prm.getFromUri());
        Log.d(TAG,"To       : " + prm.getToUri());
        Log.d(TAG,"Contact  : " + prm.getContactUri());
        Log.d(TAG,"Mimetype : " + prm.getContentType());
        Log.d(TAG,"Body     : " + prm.getMsgBody());
        // Handle incoming instant message if needed
        synchronized (this) {
            if(callAgentObserver != null)
                callAgentObserver.notifyInstanceMessage(prm);
        }
    }
}
