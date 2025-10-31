
package com.pluto.h323.stack;

import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.util.Log;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.h323.stack.event.InviteEventArgs;
import com.pluto.h323.stack.event.StackEventArgs;

/**
 * The type Service client.
 */
public class H323ServiceHelper {

    public static final String ACTION_H323_SERVICE_STATUS_CHANGED = "vendor.support.device.H323_SERVICE_STATUS";
    public static final String ACTION_H323_INCOMING_CALL = "vendor.support.device.H323_INCOMING_CALL";

    public static boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x64")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk".equals(Build.PRODUCT);
    }

    public interface OnConnectionListener {
        void onConnected(boolean status);
    }
    private OnConnectionListener listener;
    /**
     * The constant TAG.
     */
    protected static final String TAG = H323ServiceHelper.class.getCanonicalName();
    private IH323StackService h323StackService;
    private final IH323StackCallback internalServiceCallback = new IH323StackCallback.Stub(){
        @Override
        public void onStackStateChanged(StackEventArgs args) throws RemoteException {
            switch(args.getType()) {
                case START_OK:
                    Log.d(TAG, "stack started ok");
                    break;
                case START_NOK:
                    Log.e(TAG, "stack failed to start");
                    break;
                case STOP_OK:
                    Log.d(TAG, "stack stopped");
                    break;
                case STOP_NOK:
                    Log.e(TAG, "stack failed to stop");
                    break;
            }
        }
        @Override
        public void onInviteStateChanged(InviteEventArgs args) throws RemoteException {
            switch(args.getType()) {
                case INCOMING:
                    Log.d(TAG, "incoming call detected");
                    sendIncomingCallEvent(args);
                    break;
                case RINGING:
                    Log.d(TAG, "call ringing");
                    break;
                case CONNECTED:
                    Log.d(TAG, "call connected");
                    break;
                case TERMINATED:
                    Log.d(TAG, "call terminated");
                    break;
            }
        }
    }; // for incoming call alert (broadcasting)
    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            connectionHandler.removeCallbacks(connectionTrailTask);
            h323StackService = IH323StackService.Stub.asInterface(service);
            Log.d(TAG, "--------------- h323 stack service connected. ---------------");
            sendConnectionEvent(true);
            try {
                h323StackService.registerStackEventListener(internalServiceCallback);
            } catch (RemoteException e) {
                Log.e(TAG, "registerStackEventListener failed: " + e.getMessage());
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            h323StackService = null;
            sendConnectionEvent(false);
            reconnect();
        }
    };

    /**
     * The Context.
     */
    protected final Context context;
    /**
     * The Connection handler.
     */
    protected final Handler connectionHandler;
    /**
     * The Local broadcast manager.
     */
    protected final LocalBroadcastManager localBroadcastManager;

    /**
     * retrying service connection..
     */
    protected final Runnable connectionTrailTask = this::tryConnect;

    protected String packageName;

    /**
     * Instantiates a new Service client.
     *
     * @param context       the context
     */
    public H323ServiceHelper(Context context, String packageName) {
        this.context = context;
        this.localBroadcastManager = LocalBroadcastManager.getInstance(context);
        this.connectionHandler = new Handler(Looper.getMainLooper());
        this.packageName = packageName;
    }

    @SuppressLint("ObsoleteSdkInt")
    public void startService(OnConnectionListener listener) {
        this.listener = listener;
        // Android O 이상부터 background service를 허용하지 않는다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(new Intent(context, H323StackService.class));
        } else {
            context.startService(new Intent(context, H323StackService.class));
        }
        tryConnect(); // try connect with all reasons
    }

    /**
     * Reconnect.
     */
    protected void reconnect() {
        disconnectService();
        connectionHandler.removeCallbacks(connectionTrailTask);
        connectionHandler.postDelayed(connectionTrailTask, 200);
    }

    /**
     * Send connection event.
     *
     * @param connected the connected
     */
    protected void sendConnectionEvent(boolean connected) {
        if(this.listener != null) {
            listener.onConnected(true);
        }
        Intent intent = new Intent(ACTION_H323_SERVICE_STATUS_CHANGED);
        intent.putExtra("connected", connected);
        localBroadcastManager.sendBroadcast(intent);
    }

    private void sendIncomingCallEvent(InviteEventArgs args) {
        Intent intent = new Intent(ACTION_H323_INCOMING_CALL);
        intent.putExtra(InviteEventArgs.EXTRA_EMBEDDED, args);
        localBroadcastManager.sendBroadcast(intent);
    }
    
    @Override
    protected void finalize() throws Throwable {
        if(context != null) {
            disconnectService();
        }
        super.finalize();
    }

    /**
     * Try connect.
     */
    protected void tryConnect() {
        connect(packageName);
        connectionHandler.postDelayed(connectionTrailTask, 2000);
    }

    /**
     * Is connected boolean.
     *
     * @return the boolean
     */
    public boolean isConnected() {
        if( h323StackService == null) {
            Log.e(TAG, "service not connected yet");
            return false;
        }
        return true;
    }

    /**
     * Connect service boolean.
     *
     * @return the boolean
     */
    private boolean connect(String packageName) {
        Log.d(TAG, "try to bind to h323 stack service.from " + packageName);
        Intent intent = new Intent(IH323StackService.class.getCanonicalName());
            intent.setClassName(this.packageName,
                    H323StackService.class.getCanonicalName());
        return context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    /**
     * Disconnect service.
     */
    public void disconnectService() {
        if(this.listener != null) {
            listener.onConnected(false);
        }
        connectionHandler.removeCallbacksAndMessages(null);
        try {
            // Service not registered error can occur
            context.unbindService(serviceConnection);
        }
        catch(IllegalArgumentException e) {
            Log.e(TAG, "failed to unbind service: " + e.getMessage());
            return;
        }
    }

    public boolean registerServiceCallback(IH323StackCallback callback) {
        if(isConnected()) {
            try {
                h323StackService.registerStackEventListener(callback);
                return true;
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public boolean unregisterServiceCallback(IH323StackCallback callback) {
        if(isConnected()) {
            try {
                h323StackService.unregisterStackEventListener(callback);
                return true;
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public boolean startStack(String gkAddr, String gkId, int port, String userAlias) {
        if(isConnected()) {
            try {
                return h323StackService.startStack(gkAddr, gkId, port, userAlias);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public boolean stopStack() {
        if(isConnected()) {
            try {
                return h323StackService.stopStack();
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public String makeCall(String remoteId, String ipaddress, int port) {
        if(isConnected()) {
            try {
                return h323StackService.makeCall(remoteId, ipaddress, port);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return "failed";
    }

    public boolean answerCall(String token) {
        if(isConnected()) {
            try {
                return h323StackService.answerCall(token);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    public boolean hangupCall(String token) {
        if(isConnected()) {
            try {
                return h323StackService.hangupCall(token);
            } catch (RemoteException e) {
                e.printStackTrace();
            }
        }
        return false;
    }
}
