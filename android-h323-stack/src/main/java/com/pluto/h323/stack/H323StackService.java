package com.pluto.h323.stack;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteCallbackList;
import android.os.RemoteException;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.pluto.h323.stack.event.InviteEventArgs;
import com.pluto.h323.stack.event.InviteEventTypes;
import com.pluto.h323.stack.event.StackEventArgs;
import com.pluto.h323.stack.event.StackEventTypes;

public class H323StackService extends Service {

    private static final String TAG = H323StackService.class.getSimpleName();
    private static final String BUNDLE_GK_ADDR = "gkAddr";
    private static final String BUNDLE_GK_ID = "gkId";
    private static final String BUNDLE_PORT = "port";
    private static final String BUNDLE_USER_ALIAS = "userAlias";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final RemoteCallbackList<IH323StackCallback> listeners = new RemoteCallbackList<>();

    private static H323StackService sharedInstance;
    public static H323StackService getInstance() {
        return sharedInstance;
    }
    private PlutoEndPoint localEndPoint;

    static {
        if(H323ServiceHelper.isEmulator()) {
            // some emulator doesn't have libc++ stl library
            System.loadLibrary("c++_shared");
        }
        System.loadLibrary("android_h323_stack"); // h323 stack library start
        PlutoEndPoint.start_h323_process();
    }

    private final IH323StackService.Stub serviceBinder = new IH323StackService.Stub() {

        @Override
        public boolean registerStackEventListener(IH323StackCallback listener) throws RemoteException {
            boolean result = listeners.register(listener);
            if(localEndPoint != null && localEndPoint.isInitialized()) {
                listener.onStackStateChanged(new StackEventArgs(StackEventTypes.START_OK, ""));
            }
            return result;
        }

        @Override
        public boolean unregisterStackEventListener(IH323StackCallback listener) throws RemoteException {
            return listeners.unregister(listener);
        }

        @Override
        public boolean startStack(String gkAddr, String gkId, int port, String userAlias) throws RemoteException {
            handleStartStackEvent(gkAddr, gkId, port, userAlias);
            return true;
        }

        @Override
        public boolean stopStack() throws RemoteException {
            handleStopStackEvent();
            return true;
        }

        @Override
        public String makeCall(String remoteId, String ipaddress, int port) throws RemoteException {
            if(localEndPoint != null) {
                return localEndPoint.startCall(remoteId, ipaddress, port);
            }
            return "failed"; // no endpoint created
        }

        @Override
        public boolean answerCall(String token) throws RemoteException {
            if(localEndPoint != null) {
                return localEndPoint.answerCall(token);
            }
            Log.e(TAG, "endpoint not created");
            return false;
        }

        @Override
        public boolean hangupCall(String token) throws RemoteException {
            if(localEndPoint != null) {
                return localEndPoint.hangupCall(token);
            }
            Log.e(TAG, "endpoint not created");
            return false;
        }
    };

    private final PlutoEndPoint.OnCallStateChangedListener callStateChangedListener
            = new PlutoEndPoint.OnCallStateChangedListener() {
        @Override
        public void onStateChanged(PlutoEndPoint agent, String token, InviteEventTypes state) {
            switch (state) {
                case INCOMING:
                    Log.d(TAG, "incoming call detected onStateChanged");
                    handleInviteEvent(token, InviteEventTypes.INCOMING);
                    break;
                case RINGING:
                    Log.d(TAG, "outgoing call ringing onStateChanged");
                    handleInviteEvent(token, InviteEventTypes.RINGING);
                    break;
                case CONNECTED:
                    Log.d(TAG, "call connected onStateChanged");
                    handleInviteEvent(token, InviteEventTypes.CONNECTED);
                    break;
                case TERMINATED:
                    Log.d(TAG, "call terminated onStateChanged");
                    handleInviteEvent(token, InviteEventTypes.TERMINATED);
                    break;
            }
        }

        @Override
        public void onDoorOpenRequest(PlutoEndPoint agent, String token) {
            Log.d(TAG, "door open request");
            handleInviteEvent(token, InviteEventTypes.DOOROPEN);
        }
    };

    private void handleStartStackEvent(String gkAddr,
                                       String gkId,
                                       int port,
                                       String userAlias) {
        handler.post(() -> {
            boolean init = true;
            if (localEndPoint == null) {
                localEndPoint = new PlutoEndPoint(gkAddr, gkId, port, userAlias);
                init = localEndPoint.initialize(getBaseContext(), callStateChangedListener);
            } else {
                Log.e(TAG, "h323 end point started already");
            }
            StackEventArgs args = new StackEventArgs(
                (init ? StackEventTypes.START_OK : StackEventTypes.START_NOK), "");
            int count = listeners.beginBroadcast();
            for (int i = 0; i < count; i++) {
                try {
                    listeners.getBroadcastItem(i).onStackStateChanged(args);
                } catch (RemoteException e) {
                    Log.e(TAG, "failed to broadcast... but ignore this error");
                }
            }
            listeners.finishBroadcast();
        });
    }

    private void handleStopStackEvent() {
        handler.post(() -> {
            if(localEndPoint != null) {
                localEndPoint.terminate();
                localEndPoint = null;
            }
            StackEventArgs args = new StackEventArgs(StackEventTypes.STOP_OK, "");
            int count = listeners.beginBroadcast();
            for (int i = 0; i < count; i++) {
                try {
                    listeners.getBroadcastItem(i).onStackStateChanged(args);
                } catch (RemoteException e) {
                    Log.e(TAG, "failed to broadcast... but ignore this error");
                    //throw new RuntimeException(e);
                }
            }
            listeners.finishBroadcast();
        });
    }

    private void handleInviteEvent(String token, InviteEventTypes state) {
        handler.post(() -> {
            InviteEventArgs args = new InviteEventArgs(token, state, 0);
            int count = listeners.beginBroadcast();
            for (int i = 0; i < count; i++) {
                try {
                    listeners.getBroadcastItem(i).onInviteStateChanged(args);
                } catch (RemoteException e) {
                    Log.e(TAG, "failed to broadcast... but ignore this error");
                    //throw new RuntimeException(e);
                }
            }
            listeners.finishBroadcast();
        });
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "H323 stack service created");
        sharedInstance = this;
        String CHANNEL_ID = "h323_call_service";
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                "H323 Call Channel",
                NotificationManager.IMPORTANCE_DEFAULT);

        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(channel);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("")
                .setContentText("").build();

        startForeground(1, notification);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        Log.d(TAG, "H323 stack service started");
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return serviceBinder;
    }
}
