package com.pluto.pjsip2.stack;

import android.util.Log;

import org.pjsip.pjsua2.AudioMedia;
import org.pjsip.pjsua2.Call;
import org.pjsip.pjsua2.CallInfo;
import org.pjsip.pjsua2.CallMediaInfo;
import org.pjsip.pjsua2.CallMediaInfoVector;
import org.pjsip.pjsua2.Endpoint;
import org.pjsip.pjsua2.OnCallMediaEventParam;
import org.pjsip.pjsua2.OnCallMediaStateParam;
import org.pjsip.pjsua2.OnCallRxTextParam;
import org.pjsip.pjsua2.OnCallSdpCreatedParam;
import org.pjsip.pjsua2.OnCallStateParam;
import org.pjsip.pjsua2.OnCallTsxStateParam;
import org.pjsip.pjsua2.OnInstantMessageParam;
import org.pjsip.pjsua2.OnStreamCreatedParam;
import org.pjsip.pjsua2.OnStreamDestroyedParam;
import org.pjsip.pjsua2.OnStreamPreCreateParam;
import org.pjsip.pjsua2.VideoPreview;
import org.pjsip.pjsua2.VideoPreviewOpParam;
import org.pjsip.pjsua2.VideoWindow;
import org.pjsip.pjsua2.pjmedia_dir;
import org.pjsip.pjsua2.pjmedia_type;
import org.pjsip.pjsua2.pjsip_inv_state;
import org.pjsip.pjsua2.pjsip_role_e;
import org.pjsip.pjsua2.pjsua2;
import org.pjsip.pjsua2.pjsua_call_media_status;

public class SipCallAgent extends Call {

    private static final String TAG = SipCallAgent.class.getSimpleName();

    private SipStackObserver callAgentObserver;
    public void setCallStackObserver(SipStackObserver observer) {
        synchronized (this) {
            callAgentObserver = observer;
        }
    }

    private VideoWindow remoteVideo;
    private VideoPreview localVideo;
    private Endpoint endpoint;
    private boolean localVideoStarted = false;
    public boolean isLocalVideoStarted() {
        return localVideoStarted;
    }

    public SipCallAgent(SipAccount acc, Endpoint endpoint) {
        this(acc, -1, endpoint);
    }

    public SipCallAgent(SipAccount acc, int call_id, Endpoint endpoint) {
        super(acc, call_id);
        this.endpoint = endpoint;
        this.remoteVideo = null;
        this.localVideo = null;
        this.localVideoStarted = false;
    }

    public VideoPreview getLocalVideo() {
        return localVideo;
    }

    public VideoWindow getRemoteVideo() {
        return remoteVideo;
    }

    /**
     * Callback for call state changes.
     * This method is called when the call state changes, such as when the call is established
     * @param prm       Callback parameter.
     */
    @Override
    public void onCallState(OnCallStateParam prm) {
        boolean maybeTerminated = false;
        try {
            CallInfo ci = getInfo();
            Log.i(TAG, "=== CALL STATE DEBUG ===");
            Log.i(TAG, "Call state changed: " + ci.getState() + " for call ID: " + ci.getId());
            Log.i(TAG, "Call state reason: " + ci.getStateText());
            Log.i(TAG, "Last status code: " + ci.getLastStatusCode());
            Log.i(TAG, "Last reason: " + ci.getLastReason());
            Log.i(TAG, "Remote URI: " + ci.getRemoteUri());
            Log.i(TAG, "Local URI: " + ci.getLocalUri());
            Log.i(TAG, "Call direction: " + (ci.getRole() == pjsip_role_e.PJSIP_ROLE_UAC ? "OUTGOING" : "INCOMING"));

            // Log detailed call information for INVITE debugging
            if (ci.getState() == pjsip_inv_state.PJSIP_INV_STATE_CALLING) {
                Log.w(TAG, "*** INVITE sent to: " + ci.getRemoteUri() + " ***");
                Log.w(TAG, "*** From local: " + ci.getLocalUri() + " ***");
            }

            if (ci.getState() == pjsip_inv_state.PJSIP_INV_STATE_DISCONNECTED) {
                maybeTerminated = true;
                Log.i(TAG, "Call disconnected - Reason: " + ci.getLastReason() + " Code: " + ci.getLastStatusCode());
                if (localVideoStarted)
                    localVideo.stop();
                Log.d(TAG, this.dump(true, ""));
            }
            Log.i(TAG, "========================");
        } catch (Exception e) {
            Log.e(TAG, "Error getting call info", e);
        }
        // Should not delete this call instance (self) in this context,
        // so the observer should manage this call instance deletion
        // out of this callback context.
        if(callAgentObserver != null) {
            callAgentObserver.notifyCallState(this, maybeTerminated);
        }
    }

    @Override
    public void onCallMediaState(OnCallMediaStateParam prm) {
        CallInfo ci;
        try {
            ci = getInfo();
        } catch (Exception e) {
            Log.e(TAG, "Error getting call info", e);
            return;
        }

        CallMediaInfoVector cmiv = ci.getMedia();
        Log.i(TAG, "Call media state changed for call ID: " + ci.getId() +
                ", media count: " + cmiv.size());
        for (int i = 0; i < cmiv.size(); i++) {
            CallMediaInfo cmi = cmiv.get(i);

            if (cmi.getType() == pjmedia_type.PJMEDIA_TYPE_AUDIO &&
                    (cmi.getStatus() == pjsua_call_media_status.PJSUA_CALL_MEDIA_ACTIVE ||
                            cmi.getStatus() == pjsua_call_media_status.PJSUA_CALL_MEDIA_REMOTE_HOLD))
            {
                // connect ports
                try {
                    AudioMedia am = getAudioMedia(i);
                    endpoint.audDevManager().getCaptureDevMedia().
                            startTransmit(am);
                    am.startTransmit(endpoint.audDevManager().
                            getPlaybackDevMedia());
                } catch (Exception e) {
                    Log.e(TAG, "Failed connecting media ports" +
                            e.getMessage());
                    continue;
                }
            } else if (cmi.getType() == pjmedia_type.PJMEDIA_TYPE_VIDEO &&
                    cmi.getStatus() == pjsua_call_media_status.PJSUA_CALL_MEDIA_ACTIVE)
            {
                if (SipUtils.isEmulator() && ci.getRole() == pjsip_role_e.PJSIP_ROLE_UAS)
                {
                    return;
                }
                /* If local video was started, stop it first in case capture device has changed */
                if (localVideoStarted) {
                    try {
                        localVideoStarted = false;
                        localVideo.stop();
                        localVideo.delete();
                        localVideo = null;
                    } catch (Exception ignore) {}
                }

                if (cmi.getVideoIncomingWindowId() != pjsua2.INVALID_ID)
                    remoteVideo = new VideoWindow(cmi.getVideoIncomingWindowId());

                if ((cmi.getDir() & pjmedia_dir.PJMEDIA_DIR_ENCODING) != 0) {
                    localVideo = new VideoPreview(cmi.getVideoCapDev());
                    if (!localVideoStarted) {
                        try {
                            localVideo.start(new VideoPreviewOpParam());
                            localVideoStarted = true;
                        } catch (Exception e) {
                            Log.e(TAG, "Failed start video preview" +
                                    e.getMessage());
                            continue;
                        }
                    }
                }
            }
        }

        if(callAgentObserver != null) {
            callAgentObserver.notifyCallMediaState(this);
        }
    }

    @Override
    public void onCallRxText(OnCallRxTextParam prm) {
        // This method can be overridden if needed, currently not used
        Log.i(TAG, "Received text message in call: " + getId());
        // You can access the text message using prm.getText()
        String textMessage = prm.getText();
        Log.d(TAG, "Received text: " + textMessage);
        // You can also access the SIP event details if needed
    }

    @Override
    public void onInstantMessage(OnInstantMessageParam prm) {
        // This method can be overridden if needed, currently not used
        Log.i(TAG, "Received instant message in call: " + getId());
        // You can access the instant message details using prm.getMsg()
    }

    @Override
    public void onCallMediaEvent(OnCallMediaEventParam prm) {
        // This method can be overridden if needed, currently not used
//        CallInfo ci;
//        try {
//            ci = getInfo();
//            Log.i(TAG, "Call media event: " + ci.getId() +
//                    ", role: " + ci.getRole() +
//                    ", media count: " + ci.getMedia().size());
//        } catch (Exception e) {
//            Log.e(TAG, "Error getting call info", e);
//            return;
//        }

        if (callAgentObserver != null)
            callAgentObserver.notifyCallMediaEvent(this, prm);
    }
}
