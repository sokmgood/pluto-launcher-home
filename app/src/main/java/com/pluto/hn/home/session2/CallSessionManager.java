package com.pluto.hn.home.session2;

import android.content.Context;
import android.util.Log;
import com.pluto.hn.home.commonlib.model.RemoteDevice;

import org.webrtc.SurfaceViewRenderer;

import java.util.ArrayList;
import java.util.List;

public class CallSessionManager {
    private final Context context;


    private final String building;
    private final String unit;
    private final String peerIp;
    private final RemoteDevice peerDevice;
    private CallSession currentSession;
    public final List<CallSession> parallelSessions = new ArrayList<>();
    private boolean isCallConnected = false;

    public CallSessionManager(Context context,
                               String building, String unit, String peerIp, RemoteDevice peerDevice) {
        this.context = context;
        this.building = building;
        this.unit = unit;
        this.peerIp = peerIp;
        this.peerDevice = peerDevice;
    }

    public void add(CallSession session) {
        parallelSessions.add(session);
    }

    public void startAll(CallSession.CallSessionCallback callback) {
        for (CallSession session : parallelSessions) {
            session.setCallback(callback);
            /*
            session.setCallback(new CallSession.CallSessionCallback() {
                @Override
                public void onCallConnected(CallSession s) {
                    if (!isCallConnected) {
                        Log.d("CallSessionManager", "onCallConnected isCallConnected false" + s.getType());
                        isCallConnected = true;
                        currentSession = s;
                        terminateOtherSessions(s);
                        callback.onCallConnected(s);
                    }
                }

                @Override
                public void onCallRining(CallSession session) {
                    currentSession = session;
                    callback.onCallRining(session);
                }

                @Override
                public void onCallDialing(CallSession session) {
                    currentSession = session;
                    callback.onCallDialing(session);
                }

                @Override
                public void onCallTerminated(CallSession session) {
                    currentSession = session;
                    callback.onCallTerminated(session);
                }

                @Override
                public void onCallEnded(CallSession session) {
                    if (session == currentSession) {
                        callback.onCallEnded(session);
                    }
                }

                @Override
                public void onCallFailed(CallSession session, String reason) {
                    currentSession = session;
                    if (!isCallConnected) {
                        callback.onCallFailed(session, reason);
                    }
                }

                @Override
                public void onCallMessage(CallSession session, String message) {
                    currentSession = session;
                    callback.onCallMessage(session, message);
                }
            });
            */
            if (session.getType() == CallType.WEBRTC) {
                Log.d("CallSessionManager", "session.getType() webrtc: " + session.getType());
                if (session instanceof VoIPCallSession) {
                    session.startCall( context, building, unit, peerIp, peerDevice, null, null );
                }
            }
            if (session.getType() == CallType.H323) {
                Log.d("CallSessionManager", "session.getType() h323: " + session.getType());
                if (session instanceof H323CallSession) {
                    //((H323CallSession) session).initialize(context, null, null );
                    session.startCall( context, building, unit, peerIp, peerDevice, null, null );

                }
            }
        }
    }



    public void endCurrentCall() {
        if (currentSession != null) {
            currentSession.endCall();
        }
        parallelSessions.clear();
        isCallConnected = false;
        currentSession = null;
    }
    public CallSession getCurrentSession() {
        return currentSession;
    }
    public void setCurrentSession(CallSession currentSession) {
        this.currentSession = currentSession;
    }

    public boolean isConnected() {
        return isCallConnected;
    }

    public void release() {
        for (CallSession session : parallelSessions) {

            session.endCall();
        }
    }
    public void terminateOtherSessions(CallSession connectedSession) {
        for (CallSession session : parallelSessions) {
            if( connectedSession == null ) {
                session.setUsedSession(false);
                session.notifyTerminated();
            } else {
                session.setUsedSession(true);
                if (session != connectedSession) {
                    Log.d("CallSessionManager", "terminateOtherSessions session.getType(): " + session.getType());
                    session.setUsedSession(false);
                    session.endCall();
                }
            }

        }
        //parallelSessions.clear();
    }
}
