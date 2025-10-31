package com.pluto.pjsip2.stack;


import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import org.pjsip.PjCameraInfo2;
import org.pjsip.pjsua2.AccountConfig;
import org.pjsip.pjsua2.AuthCredInfo;
import org.pjsip.pjsua2.CallOpParam;
import org.pjsip.pjsua2.OnCallMediaEventParam;
import org.pjsip.pjsua2.OnInstantMessageParam;
import org.pjsip.pjsua2.OnTimerParam;

import java.util.ArrayList;
import java.util.List;

public class SipStackService extends Service implements Handler.Callback, SipStackObserver {

    public interface ServiceListener {

        void onNotifyStackStatus(boolean started);

        void onNotifyRegState(int code, String reason, long expiration);

        void onNotifyIncomingCall(SipCallAgent callAgent);

        void onNotifyCallState(SipCallAgent callAgent, boolean maybeTerminated);

        void onNotifyCallMediaState(SipCallAgent callAgent);

        void onNotifyChangeNetwork();

        void onNotifyCallMediaEvent(SipCallAgent callAgent, OnCallMediaEventParam prm);

        void onNotifyTimer(OnTimerParam prm);

        void onNotifyInstanceMessage(OnInstantMessageParam prm);
    }


    public static final String COMMAND_START = "com.pluto.pjsip2.stack.START";
    public static final String COMMAND_STOP = "com.pluto.pjsip2.stack.STOP";
    public static final String COMMAND_RESTART = "com.pluto.pjsip2.stack.RESTART";
    public static final String NETWORK_CHANGED = "com.pluto.pjsip2.stack.NETWORK_CHANGED";
    public static final String SERVER_HOST = "com.pluto.pjsip2.stack.SERVER_HOST";
    public static final String SERVER_PORT = "com.pluto.pjsip2.stack.SERVER_PORT";
    public static final String SIGNAL_PORT = "com.pluto.pjsip2.stack.SIGNAL_PORT";
    public static final String SIGNAL_SIP_URI = "com.pluto.pjsip2.stack.SIGNAL_SIP_URI";
    public static final String AUTH_USERNAME = "com.pluto.pjsip2.stack.AUTH_USERNAME";
    public static final String AUTH_PASSWORD = "com.pluto.pjsip2.stack.AUTH_PASSWORD";
    private static final String TAG = SipStackService.class.getSimpleName();
    private final Handler internalHandler = new Handler(Looper.getMainLooper(), this);
    private final List<ServiceListener> serviceListeners
            = new ArrayList<>();

    private SipUserAgent userAgent = null;
    private SipCallAgent currentCallAgent = null;
    private SipAccount sipAccount;;
    private SipAccountConfig accountConfig;
    private static boolean stackStarted = false;
    public static boolean isStackStarted() {
        return stackStarted;
    }

    private int registrationStatus = 0;
    private boolean registrationRequested = false;

    private String serverHostName;
    private int serverPortNumber;
    private int localPortNumber;

    static {
        try {
            System.loadLibrary("avutil");
            Log.d(TAG, "Loaded native library avutil");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Failed to load native library avutil\n" + e);
        }
        try {
            System.loadLibrary("avcodec");
            Log.d(TAG, "Loaded native library avcodec");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Failed to load native library avcodec\n" + e);
        }
        try {
            System.loadLibrary("avformat");
            Log.d(TAG, "Loaded native library avformat");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Failed to load native library avformat\n" + e);
        }
        try {
            System.loadLibrary("swscale");
            Log.d(TAG, "Loaded native library swscale");
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Failed to load native library swscale\n" + e);
        }
        if(SipUtils.isEmulator()) {
            // some emulator doesn't have libc++ stl library
            System.loadLibrary("c++_shared");
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called by the PJSIP stack to notify the service of various events.
     * It is used to handle registration state changes, incoming calls, call state changes,
     * @param code
     * @param reason
     * @param expiration
     */
    @Override
    public void notifyRegState(int code, String reason, long expiration) {
        synchronized (this) {
            registrationStatus = code;
            // 계정이 준비된 상태(예: code == 0 또는 code == 200)에서만 등록 시도, 중복 방지
            if (!registrationRequested && (code == 0 || code == 200)) {
                registrationRequested = true;
                startRegister(true);
                Log.d(TAG, "Registration successful with code: " + code + ", reason: " + reason);
            } else if (code >= 300) {
                registrationRequested = false; // 등록 실패 시 다시 시도할 수 있도록 플래그 재설정
                Log.w(TAG, "Registration failed with code: " + code + ", reason: " + reason);
            } else {
                Log.d(TAG, "Registration state changed: code=" + code + ", reason=" + reason + ", expiration=" + expiration);
            }
            for (ServiceListener listener : serviceListeners) {
                listener.onNotifyRegState(code, reason, expiration);
            }
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called when there is an incoming call.
     * It notifies all registered listeners about the incoming call.
     * @param callAgent The call agent representing the incoming call.
     */
    @Override
    public void notifyIncomingCall(SipCallAgent callAgent) {
        synchronized (this) {
            if(callAgent != null) {
                // this is important to set the observer for the call agent
                callAgent.setCallStackObserver(this);
                for (ServiceListener listener : serviceListeners) {
                    listener.onNotifyIncomingCall(callAgent);
                }
            }
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called when the call state changes.
     * It notifies all registered listeners about the call state change.
     * @param callAgent The call agent representing the call.
     */
    @Override
    public void notifyCallState(SipCallAgent callAgent, boolean maybeTerminated) {
        synchronized (this) {
            Log.d(TAG, "Call state changed for call agent: " + callAgent.getId());
            for (ServiceListener listener : serviceListeners) {
                listener.onNotifyCallState(callAgent, maybeTerminated);
            }
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called when the call media state changes.
     * It notifies all registered listeners about the call media state change.
     * @param callAgent The call agent representing the call.
     */
    @Override
    public void notifyCallMediaState(SipCallAgent callAgent) {
        synchronized (this) {
            for (ServiceListener listener : serviceListeners) {
                listener.onNotifyCallMediaState(callAgent);
            }
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called when there is a change in the network.
     * It can be used to handle network changes, such as switching between Wi-Fi and mobile data.
     */
    @Override
    public void notifyChangeNetwork() {
        synchronized (this) {
            for (ServiceListener listener : serviceListeners) {
                listener.onNotifyChangeNetwork();
            }
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called when there is a media event related to the call.
     * It notifies all registered listeners about the call media event.
     * @param callAgent The call agent representing the call.
     * @param prm The parameters of the call media event.
     */
    @Override
    public void notifyCallMediaEvent(SipCallAgent callAgent, OnCallMediaEventParam prm) {
        synchronized (this) {
            for (ServiceListener listener : serviceListeners) {
                listener.onNotifyCallMediaEvent(callAgent, prm);
            }
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called when a timer event occurs.
     * It can be used to handle periodic tasks or timeouts.
     * @param prm The parameters of the timer event.
     */
    @Override
    public void notifyTimer(OnTimerParam prm) {
        synchronized (this) {
            for (ServiceListener listener : serviceListeners) {
                listener.onNotifyTimer(prm);
            }
        }
    }

    /**
     * Sip stack observer interface implementation.
     * This method is called when there is an incoming instant message.
     * It notifies all registered listeners about the incoming instant message.
     * @param prm The parameters of the incoming instant message.
     */
    @Override
    public void notifyInstanceMessage(OnInstantMessageParam prm) {
        synchronized (this) {
            for (ServiceListener listener : serviceListeners) {
                listener.onNotifyInstanceMessage(prm);
            }
        }
    }

    public class LocalBinder extends android.os.Binder {
        public SipStackService getService() {
            return SipStackService.this;
        }
    }
    private final LocalBinder binder = new LocalBinder();

    private void showToast(String message) {
        Log.w(TAG, message);
        // Toasts are disabled to prevent ANR in some cases.
//        if (Looper.myLooper() == Looper.getMainLooper()) {
//            Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
//        } else {
//            internalHandler.post(() -> Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show());
//        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "sip stack service created");
        String CHANNEL_ID = "pluto_sip_call_service";
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                "sip Call Channel",
                NotificationManager.IMPORTANCE_DEFAULT);
        ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE))
                .createNotificationChannel(channel);
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("")
                .setContentText("").build();

        startForeground(1, notification);
    }


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        if (intent != null && intent.getAction() != null) {
            serverHostName = intent.getStringExtra(SERVER_HOST);
            serverPortNumber = intent.getIntExtra(SERVER_PORT, 5060);
            int port = intent.getIntExtra(SIGNAL_PORT, 5060);
            String sipUri = intent.getStringExtra(SIGNAL_SIP_URI);
            String username = intent.getStringExtra(AUTH_USERNAME);
            String password = intent.getStringExtra(AUTH_PASSWORD);
            switch (intent.getAction()) {
                case COMMAND_RESTART: {
                    internalHandler.postDelayed(() -> {
                        if(!stackStarted) {
                            if (startStack(serverHostName, serverPortNumber,  port, sipUri, username, password)) {
                                showToast("sip stack restarted successfully");
                                stackStarted = true;
                            } else {
                                showToast("Failed to start sip stack");
                                stackStarted = false;
                            }
                        }
                    }, 1000);
                    break;
                }
                case COMMAND_STOP: {
                    // pjsip stack should not be restarted at all.
//                    if(serverStarted) {
//                        if (!stopStack()) {
//                            showToast("Failed to stop PJSIP stack");
//                            return START_STICKY;
//                        } else {
//                            showToast("PJSIP stack stopped successfully");
//                        }
//                    }
                    Log.e(TAG,  "Stopping sip stack is not allowed.");
                    stackStarted = false;
                    break;
                }
                case NETWORK_CHANGED:
                    if (stackStarted) {
                        if(userAgent != null) {
                            userAgent.handleNetworkChange();
                        }
                    }
                    break;
                case COMMAND_START:
                default: {
                    if (startStack(serverHostName, serverPortNumber, port, sipUri, username, password)) {
                        showToast("sip stack started successfully");
                        stackStarted = true;
                    } else {
                        showToast("Failed to start sip stack");
                        stackStarted = false;
                    }
                }
            }
        }
        //Log.d(TAG, "PJSIP stack service started");
        return START_STICKY;
    }


    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        stopStack();
        stackStarted = false;
        super.onDestroy();
    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        return false;
    }

    public void registerServiceListener(ServiceListener listener) {
        if(!serviceListeners.contains(listener)) {
            Log.d(TAG, "Registering listener: " + listener);
            serviceListeners.add(listener);
        } else {
            Log.w(TAG, "Listener already registered: " + listener);
        }
    }

    public void unregisterServiceListener(ServiceListener listener) {
        if(serviceListeners.contains(listener)) {
            Log.d(TAG, "Unregistering listener: " + listener);
            serviceListeners.remove(listener);
            return;
        }
        Log.w(TAG, "Listener not found: " + listener);
    }

    public boolean getStackStatus() {
        return userAgent != null && userAgent.getEndpoint() != null && !userAgent.accountList.isEmpty();
    }

    private synchronized boolean startStack(String serverIp, int serverPort, int localPort, String sipUri, String username, String password) {
        //he capture device uses Camera2 API
        CameraManager cm = (CameraManager)getSystemService(Context.CAMERA_SERVICE);
        PjCameraInfo2.SetCameraManager(cm);
        if(userAgent == null) {
            userAgent = SipUserAgent.getInstance(this, getFilesDir().getAbsolutePath(),
                    false, localPort, false);
        }

        if (userAgent.accountList.isEmpty()) {
            AccountConfig config = new AccountConfig();
            if (sipUri == null || sipUri.isEmpty())
                config.setIdUri("sip:localhost");
            else
                config.setIdUri(sipUri);
            setRegistrar(config, serverIp, serverPort);
            config.getRegConfig().setRegisterOnAdd(true);
            config.getSipConfig().getAuthCreds().add(new AuthCredInfo("digest", "*", username, 0, password));
            config.getNatConfig().setIceEnabled(false);
            config.getVideoConfig().setAutoTransmitOutgoing(true);
            config.getVideoConfig().setAutoShowIncoming(true);
            config.getVideoConfig().setDefaultCaptureDevice(userAgent.getVideoCaptureDevice());
            userAgent.addAccount(config);
            registrationRequested = false;
        }
        else {
            changeUserAccount(serverIp, serverPort, sipUri, username, password);
            registrationRequested = false;
        }

        for (ServiceListener listener : serviceListeners) {
            listener.onNotifyStackStatus(true);
        }

        return true;
    }

    private void changeUserAccount(String serverIp, int serverPort, String sipUri, String username, String password) {
        if (userAgent != null) {
            Log.d(TAG, "Changing user account = " + sipUri);
            AccountConfig config = new AccountConfig();
            if(sipUri == null || sipUri.isEmpty())
                config.setIdUri("sip:localhost");
            else
                config.setIdUri(sipUri);

            setRegistrar(config, serverIp, serverPort);
            config.getRegConfig().setRegisterOnAdd(true);
            config.getSipConfig().getAuthCreds().add(new AuthCredInfo("digest", "*", username, 0, password));
            config.getNatConfig().setIceEnabled(false);
            config.getVideoConfig().setAutoTransmitOutgoing(true);
            config.getVideoConfig().setAutoShowIncoming(true);
            config.getVideoConfig().setDefaultCaptureDevice(userAgent.getVideoCaptureDevice());
            userAgent.addAccount(config);
        }
    }

    private void setRegistrar(AccountConfig config, String serverIp, int serverPort) {
        if (serverIp == null || serverIp.isEmpty())
            config.getRegConfig().setRegistrarUri("sip:localhost");
        else {
            if (serverPort <= 0)
                config.getRegConfig().setRegistrarUri("sip:" + serverIp);
            else
                config.getRegConfig().setRegistrarUri("sip:" + serverIp + ":" + serverPort);

            Log.d(TAG, "Setting registrar to " + config.getRegConfig().getRegistrarUri());
        }
    }

    private synchronized void stopStack() {
        if (userAgent != null) {
            try {
                stopRegister();
                SipUserAgent.destroyInstance();
                userAgent = null;
                for(ServiceListener listener : serviceListeners) {
                    listener.onNotifyStackStatus(false);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error destroying PJSIP", e);
            }
        }
    }

    public synchronized void startRegister(boolean renew) {
        if (userAgent != null && !userAgent.accountList.isEmpty()) {
            sipAccount = userAgent.accountList.get(0);
            sipAccount.setCallStackObserver(this);
            try {
                sipAccount.setRegistration(renew);
            } catch (Exception e) {
                Log.e(TAG, "Error starting registration", e);
            }
        } else {
            Log.w(TAG, "User agent is null or no accounts available, cannot start registration.");
        }
    }

    public synchronized void stopRegister() {
        if (userAgent != null && !userAgent.accountList.isEmpty()) {
            sipAccount = userAgent.accountList.get(0);
            sipAccount.setCallStackObserver(this);
            try {
                sipAccount.shutdown();
            } catch (Exception e) {
                Log.e(TAG, "Error stopping registration", e);
            }
        } else {
            Log.w(TAG, "User agent is null or no accounts available, cannot stop registration.");
        }
    }

    public boolean getRegistrationStatus() {
        return registrationStatus == 200;
    }

    public String getServerHost() {
        return serverHostName + ":" + serverPortNumber;
    }

    public String getSipDomain() {
        if(sipAccount != null) {
            String idUri = sipAccount.getAccountConfig().getIdUri();
            if(idUri != null && idUri.startsWith("sip:")) {
                int atIndex = idUri.indexOf('@');
                if(atIndex > 4) {
                    return idUri.substring(atIndex + 1);
                }
            }
        }
        return "localhost";
    }

    public synchronized SipCallAgent makeCall(String calleeUri) throws Exception {

        // previouse call instacne check
        if(currentCallAgent != null) {
            try {
                currentCallAgent.delete();
                currentCallAgent = null;
            } catch (Exception e) {
                Log.e(TAG, "Error hanging up previous call", e);
            }
        }

        if (userAgent.accountList.isEmpty()) {
            throw new Exception("No SIP account registered.");
        }

        // sipAccount를 첫 번째 계정으로 설정
        sipAccount = userAgent.accountList.get(0);
        sipAccount.setCallStackObserver(this);

        CallOpParam prm = new CallOpParam(true); // True for outgoing call
        prm.getOpt().setVideoCount(1); // 비디오 스트림 활성화
        currentCallAgent = new SipCallAgent(sipAccount, -1, userAgent.getEndpoint());
        currentCallAgent.setCallStackObserver(this);
        try {
            currentCallAgent.makeCall(calleeUri, prm);
        } catch (Exception e) {
            Log.e(TAG, "Error making call to " + calleeUri, e);
            currentCallAgent.delete();
            throw e;
        }

        return currentCallAgent;
    }

    public synchronized void setVideoOrientation(int orientation) {
        if (userAgent != null && !userAgent.accountList.isEmpty()) {
            AccountConfig config = userAgent.accountList.get(0).getAccountConfig();
            int cap_dev = config.getVideoConfig().getDefaultCaptureDevice();
            try {
                userAgent.getEndpoint().vidDevManager().setCaptureOrient(cap_dev, orientation, true);
            } catch (Exception e) {
                Log.e(TAG, "Error setting video orientation", e);
            }
        } else {
            Log.w(TAG, "User agent is null, cannot set video orientation.");
        }
    }

    // use callAgent.answer() instead
    // This method is deprecated and should not be used.
    // It is kept here for reference but should not be called in new code.
    @Deprecated
    public synchronized boolean answerCall(SipCallAgent callAgent)  {
        if (callAgent != null) {
            try {
                CallOpParam prm = new CallOpParam(true); // True for answering
                callAgent.answer(prm);
                return true;
            } catch (Exception e) {
                Log.e(TAG, "Error answering call", e);
            }
        } else {
            Log.w(TAG, "Call agent is null, cannot answer.");
        }
        // If we reach here, it means the call could not be answered
        return false;
    }

    // use callAgent.hangup() instead
    // This method is deprecated and should not be used.
    // It is kept here for reference but should not be called in new code.
    @Deprecated
    public synchronized void hangUpCall(SipCallAgent callAgent)  {
        if (callAgent != null && currentCallAgent == callAgent) {
            try {
                CallOpParam prm = new CallOpParam(true); // True for hanging up
                currentCallAgent.hangup(prm);
                currentCallAgent.delete();
                currentCallAgent = null;
                Log.d(TAG, "Call hung up successfully.");
            } catch (Exception e) {
                Log.e(TAG, "Error hanging up call", e);
            }
        } else {
            Log.w(TAG, "Call agent is null, cannot hang up.");
        }
    }
}
