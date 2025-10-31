package com.pluto.h323.stack;

import static com.pluto.h323.stack.event.InviteEventTypes.CONNECTED;
import static com.pluto.h323.stack.event.InviteEventTypes.INCOMING;
import static com.pluto.h323.stack.event.InviteEventTypes.RINGING;
import static com.pluto.h323.stack.event.InviteEventTypes.TERMINATED;

import android.content.Context;
import android.util.Log;

import com.pluto.h323.stack.event.InviteEventTypes;
import com.pluto.h323.stack.media.LocalVideoReader;
import com.pluto.h323.stack.media.RemoteAudioPlayer;
import com.pluto.h323.stack.media.LocalAudioReader;

import java.util.Locale;

public class PlutoEndPoint {

    private static final String TAG = PlutoEndPoint.class.getSimpleName();
    private long nativePtr;
    private boolean initialized;
    private String callToken;

    /* native callback listener interface */
    public interface OnIncomingCallListener {
        void onIncomingCallDetected(String token);
    }

    /* native callback listener interface */
    public interface OnConnectionEstablishedListener {
        void onConnectionEstablished(String token);
    }
    /* native callback listener interface */
    public interface OnConnectionClearedListener {
        void onConnectionCleared(String token);
    }
    /* native callback listener interface */
    public interface OnStartLogicalChannelListener {
        void onStartLogicalChannel();
    }
    public interface OnUserInputStringListener {
        void onUserInputString(String input);
    }

    private final OnIncomingCallListener incomingCallListener = token -> {
        Log.d(TAG, "onIncomingCallDetected " + token);
        if(this.callStateChangedListener != null) {
            this.callStateChangedListener.onStateChanged(this, token, INCOMING);
        }
    };

    /* native callback listener interface */
    private final OnConnectionEstablishedListener connectionEstablishedListener
            = token -> {
        Log.d(TAG, "onConnectionEstablished " + token);
        callToken = token;
        if(this.callStateChangedListener != null) {
            this.callStateChangedListener.onStateChanged(this, token, RINGING); // connected -> ringing
        }
    };
    /* native callback listener interface */
    private final OnConnectionClearedListener connectionClearedListener
            = token -> {
        Log.d(TAG, "onConnectionCleared " + token);
        if(this.callStateChangedListener != null) {
            this.callStateChangedListener.onStateChanged(this, token, TERMINATED);
        }
    };
    /* native callback listener interface */
    private final OnStartLogicalChannelListener startLogicalChannelListener
            = () -> {
        Log.d(TAG, "onStartLogicalChannel");
    };

    private final OnUserInputStringListener userInputStringListener
            = (inputString) -> {
        Log.d(TAG, "onUserInputString: " + inputString);
        switch (inputString.toUpperCase(Locale.ROOT)) {
            case "VOICE_ON":
                if(this.callStateChangedListener != null) {
                    this.callStateChangedListener.onStateChanged(this, callToken, CONNECTED); // connected -> ringing
                }
                break;
            case "OPENDOOR":
                if(this.callStateChangedListener != null) {
                    this.callStateChangedListener.onDoorOpenRequest(this, callToken);
                }
                break;
        }
    };

    public native static void start_h323_process();
    private native long create(String gkAddr, String gkId, int port, String userAlias);
    private native void destroy(long nativePtr);
    private native boolean initialize(long nativePtr);
    private native String makeCall(long nativePtr, String localId, String remoteId, String ipaddress, int port);

    private native void setOnIncomingCallListener(long nativePtr, OnIncomingCallListener listener);
    private native void setConnectionEstablishedListener(long nativePtr,
                                                          OnConnectionEstablishedListener listener);
    private native void setConnectionClearedListener(long nativePtr,
                                                      OnConnectionClearedListener listener);
    private native void setStartLogicalChannelListener(long nativePtr,
                                                        OnStartLogicalChannelListener listener);
    private native void setOnUserInputStringListener(long nativePtr, OnUserInputStringListener listener);
    private native void answerCall(long nativePtr, String token);
    private native void hangupCall(long nativePtr, String token);
    private native void setAudioParam(long nativePtr, int samplingRate, int channels, int bitPerSample);
    public interface OnCallStateChangedListener {
        void onStateChanged(PlutoEndPoint agent, String token, InviteEventTypes state);
        void onDoorOpenRequest(PlutoEndPoint agent, String token);
    }
    private RemoteAudioPlayer mAudioPlayerChannel;
    private LocalAudioReader mAudioRecorderChannel;
    private LocalVideoReader mVideoReaderChannel;
    private OnCallStateChangedListener callStateChangedListener;

    public PlutoEndPoint(String gkAddr, String gkId, int port, String userAlias) {
        this.nativePtr = create(gkAddr, gkId, port, userAlias);
        initialized = false;
    }

    public synchronized void terminate() {
        initialized = false;
        if (this.nativePtr != 0) {
            destroy(this.nativePtr);
            this.nativePtr = 0;
        }
    }

    public synchronized boolean initialize(Context context, OnCallStateChangedListener listener) {
        if (this.nativePtr != 0) {
            setOnIncomingCallListener(this.nativePtr, incomingCallListener);
            /* DO NOT CHANGE TO RAMDA EXPRESSION - JNI will FAILED */
            setConnectionEstablishedListener(this.nativePtr, connectionEstablishedListener);
            /* DO NOT CHANGE TO RAMDA EXPRESSION - JNI will FAIL */
            setConnectionClearedListener(this.nativePtr, connectionClearedListener);
            /* DO NOT CHANGE TO RAMDA EXPRESSION - JNI will FAIL */
            setStartLogicalChannelListener(this.nativePtr, startLogicalChannelListener);
            /* DO NOT CHANGE TO RAMDA EXPRESSION - JNI will FAIL */
            setOnUserInputStringListener(this.nativePtr, userInputStringListener);
            initialized = initialize(this.nativePtr);

            mAudioPlayerChannel = new RemoteAudioPlayer(context, nativePtr);
            mAudioRecorderChannel = new LocalAudioReader(context, nativePtr);

            setAudioParam(this.nativePtr,
                    mAudioPlayerChannel.getSampleRate(),
                    mAudioPlayerChannel.getChannels(),
                    mAudioPlayerChannel.getBitPerSample());

            this.callStateChangedListener = listener;
        }
        return initialized;
    }

    public synchronized boolean isInitialized() {
        return initialized;
    }

    public String startCall(String remoteId, String ipaddress, int port) {
        if(initialized) {
            String token = makeCall(this.nativePtr, "localId", remoteId, ipaddress, port);
            if(token != null) {
                if(this.callStateChangedListener != null) {
                    this.callStateChangedListener.onStateChanged(this, token, RINGING);
                }
                return token;
            }
        }


        return "failed";
    }

    public boolean answerCall(String token) {
        if(initialized) {
            // todo: implement this
            answerCall(this.nativePtr, token);
            return true;
        }
        return false;
    }

    public boolean hangupCall(String token) {
        if(initialized) {
            hangupCall(this.nativePtr, token);
            return true;
        }
        return false;
    }

    @Override
    protected void finalize() throws Throwable {
        terminate();
        super.finalize();
    }

}
