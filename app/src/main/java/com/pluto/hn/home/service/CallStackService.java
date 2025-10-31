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


package com.pluto.hn.home.service;

import static java.lang.Thread.sleep;


import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.database.ContentObserver;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;

import android.util.Log;


import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.R;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import com.pluto.hn.home.session.RingtoneHandler;

import com.pluto.hn.home.signal.RtcMessageServer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.ref.WeakReference;

import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public class CallStackService extends Service {

    private final static String TAG = CallStackService.class.getSimpleName();
    public final static String kBundleCallRequest = "call-request";
    public final static int MAX_VIDEO_CLIPS = 50;

    private static WeakReference<CallStackService> hInstance = null;
    //! CallStackService 가 이미 시작 되었는지를 판단하는 Flag
    public static boolean mStarted = false;
    //! H264 Baseline profile 을 포함한 코덱 리스트
    public final static int RTC_SIGNAL_PORT = 8088;
    public final static String kBundlePeerClient = "remote-client";
    private RtcMessageServer rtcMessageServer;
    /////////////////////////////////////////////////////////////////////////////////////////////////////////
    private static final AtomicBoolean ngnEngineLock = new AtomicBoolean(false);
    private static final int DELAY_RESTART_SIP_STACK = 3000;
    private int mActiveNetworkType = -1;
    private AudioManager mAudioManager;

    // you must create Handler outside of TimerTask.
    private final Handler restartHandler
            = new Handler(Looper.getMainLooper());
    private final Handler serviceHandler = new Handler(Looper.getMainLooper());
    private String mLocalIpAddress = "";
    private RingtoneHandler ringtoneHandler;
    private int mCurrentStream = -1;
    private boolean mAudioFocused;
    private int mCurrentAudioMode;

    private LocalBroadcastManager mLocalBroadcastManager = null;

    /**
     * Gets instance.
     *
     * @return the instance
     */
    public static CallStackService getInstance() {
        if(hInstance != null)
            return hInstance.get();
        return null;
    }

    /**
     * Restart service.
     */
    public void restartService() {
        if(hInstance != null) {
            Intent serviceIntent = new Intent(LauncherApp.getInstance(), CallStackService.class);
            LauncherApp.getInstance().stopService(serviceIntent);
        }
        restartHandler.removeCallbacksAndMessages(null);
        restartHandler.postDelayed(() -> {
            Intent serviceIntent = new Intent(LauncherApp.getInstance(), CallStackService.class);
            LauncherApp.getInstance().startService(serviceIntent);
        }, DELAY_RESTART_SIP_STACK);
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Overloaded function for Service::onStartCommand
     *  Called by the system. this method can be called multiple times.
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        super.onStartCommand(intent, flags, startId);
        return START_STICKY;
    }

    private final BroadcastReceiver internalBroadcastReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if(RtcMessageServer.INCOMING_CALL_DETECTED.equals(action)) {
                Log.e(TAG, "onConnectedToRoom - Incoming call is not allowed for Lobby phone");
            }
        }
    };


    /**
     * SettingsHelper Observer
     */
    private final ContentObserver settingsObserver = new ContentObserver(serviceHandler) {
        @Override
        public void onChange(boolean selfChange, Uri uri) {
            Logger.d(TAG, uri.toString() + " has been changed");
        }
    };

    /**
     * Update Active network information
     * @return true if information has been updated
     */
    private boolean updateActiveNetworkInfo() {
        String ipAddress = "";
        int networkType = 0;
        ConnectivityManager connMgr = (ConnectivityManager) getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if(connMgr == null) {
            mLocalIpAddress = "";
            mActiveNetworkType = 0;
            return true; // true something wrong;
        }
        Network activeNetwork = connMgr.getActiveNetwork();
        if (activeNetwork == null) {
            mLocalIpAddress = "";
            mActiveNetworkType = 0;
            return true; // true something wrong;
        }
        NetworkCapabilities capabilities = connMgr.getNetworkCapabilities(activeNetwork);
        if(capabilities == null) {
            mLocalIpAddress = "";
            mActiveNetworkType = 0;
            return true; // true something wrong;
        }
        LinkProperties linkProperties = connMgr.getLinkProperties(activeNetwork);
        if (linkProperties == null) {
            mLocalIpAddress = "";
            mActiveNetworkType = 0;
            return true; // true something wrong;
        }
        List<LinkAddress> linkAddresses = linkProperties.getLinkAddresses();
        for (int i = 0; i < linkAddresses.size(); i++) {
            LinkAddress linkAddress = linkAddresses.get(i);
            if (SystemInfo.isGlobalPreferred(linkAddress)) {
                ipAddress = linkAddress.getAddress().getHostAddress();
                break;
            }
        }

        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            networkType = NetworkCapabilities.TRANSPORT_ETHERNET;
        }
        else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            if(SystemInfo.isEmulator()) // let's just say it's ethernet
                networkType = NetworkCapabilities.TRANSPORT_ETHERNET;
            else
                networkType = NetworkCapabilities.TRANSPORT_WIFI;
        }

        if((ipAddress != null && !ipAddress.equals(mLocalIpAddress))
                || networkType !=mActiveNetworkType) {
            mLocalIpAddress = ipAddress;
            mActiveNetworkType = networkType;
            return true;
        }
        return false;
    }

    /**
     * Overloaded function for Service::onCreate
     *  Called by the system when the service is first created.
     */
    @Override
    public void onCreate() {
        super.onCreate();

        if (SystemInfo.isEmulator()) {
            try {
                Intent notificationIntent = new Intent(this, LauncherApp.class);
                PendingIntent pendingIntent = PendingIntent.getActivity(this,
                        0, notificationIntent, PendingIntent.FLAG_IMMUTABLE);

                NotificationCompat.Builder builder;
                String CHANNEL_ID = "call_stack_service";
                NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                        "Call Service Channel",
                        NotificationManager.IMPORTANCE_DEFAULT);

                ((NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE))
                        .createNotificationChannel(channel);

                builder = new NotificationCompat.Builder(this, CHANNEL_ID);
                builder.setSmallIcon(R.drawable.gayo_logo)
                        .setContentIntent(pendingIntent);
                startForeground(1, builder.build());
            } catch(IllegalArgumentException ex) {
                ex.printStackTrace();
            }
        }
        hInstance = new WeakReference<>(this);
        Logger.d(TAG, "== CallStack Service Created == ");
        // Active Network Connection TYPE 을 초기화 한다.
        mActiveNetworkType = -1;
        updateActiveNetworkInfo();
        mLocalBroadcastManager = LocalBroadcastManager.getInstance(getApplicationContext());
        mAudioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);

        IntentFilter intentFilter1 = new IntentFilter();
        intentFilter1.addAction(SettingsHelper.PREF_PROPERTY_VALUE_CHANGED);
        intentFilter1.addAction(SoundHelper.ACTION_AUDIO_CONFIG_CHANGED);
        mLocalBroadcastManager.registerReceiver(internalBroadcastReceiver, intentFilter1);
        
        if(!SystemInfo.isEmulator()) {
            IntentFilter intentFilter2 = new IntentFilter();
            intentFilter2.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
            registerReceiver(networkEventReceiver, intentFilter2);
        }

        ringtoneHandler = new RingtoneHandler(getApplicationContext());
        ringtoneHandler.onStart();
        mStarted = true;
        copyMelodyFile();
        getContentResolver().registerContentObserver(
                Settings.Global.getUriFor( "video_resolution" ),
                false, settingsObserver);

        IntentFilter intentFilter3 = new IntentFilter();
        intentFilter3.addAction(RtcMessageServer.INCOMING_CALL_DETECTED);
        mLocalBroadcastManager.registerReceiver(internalBroadcastReceiver, intentFilter1);

        try {
            rtcMessageServer = new RtcMessageServer(getApplication(), RTC_SIGNAL_PORT);
            rtcMessageServer.start();
        }
        catch (UnknownHostException e) {
            Log.e(TAG, "rtcMessageServer Error" + e.getMessage(),e);
        }
    }

    @Override
    public void onDestroy() {
        serviceHandler.removeCallbacksAndMessages(null);

        try {
            rtcMessageServer.stop();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        if(!SystemInfo.isEmulator()) {
            // java.lang.RuntimeException
            unregisterReceiver(networkEventReceiver);
        }
        getContentResolver().unregisterContentObserver(settingsObserver);
        mLocalBroadcastManager.unregisterReceiver(internalBroadcastReceiver);
        //ringtoneHandler.onStop(); //sjsoft 링 호출을 동시에 하니 더 상위레벨에서 관리
        restartHandler.removeCallbacksAndMessages(null);
        Logger.d(TAG, "== CallStack Service destroyed ==");
        hInstance = null;
        super.onDestroy();
        // ---------------- we need to restart the service ---------------- //
        restartService();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Nullable
    public static RtcMessageServer getSignalServer() {
        if(hInstance != null && hInstance.get() != null)
            return  hInstance.get().rtcMessageServer;
        return null;
    }


    /**
     * Is valid boolean.
     *
     * @return the boolean
     */
    public static boolean isValid() {
        return (hInstance != null && hInstance.get() != null);
    }

    public static void requestAudioFocus(int stream){
        if(!isValid()) return;
        CallStackService s = hInstance.get();
        if (! s.mAudioFocused || (s.mCurrentStream != stream)) {
            AudioFocusRequest focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setOnAudioFocusChangeListener(new AudioManager.OnAudioFocusChangeListener() {
                        @Override
                        public void onAudioFocusChange(int focusChange) {
                            Log.d(TAG, "[AudioManager] Audio focus changed: " + focusChange);
                            s.mAudioFocused = true;
                            s.mCurrentStream = stream;
                        }
                    })
                    .build();

            s.mAudioManager.requestAudioFocus(focusRequest);
        }
    }

    public static void setAudioManagerInCallMode() {
        if(!isValid()) return;
        CallStackService s = hInstance.get();
        if (s.mAudioManager.getMode() == AudioManager.MODE_IN_COMMUNICATION) {
            Log.w(TAG, "[AudioManager] already in MODE_IN_COMMUNICATION, skipping...");
            //s.mAudioManager.setSpeakerphoneOn(true);
            return;
        }
        Log.d(TAG, "[AudioManager]      Mode: MODE_IN_COMMUNICATION");
        s.mAudioManager.setSpeakerphoneOn(true);
        s.mAudioManager.setMode(AudioManager.MODE_IN_COMMUNICATION);
        s.mCurrentAudioMode = AudioManager.MODE_IN_COMMUNICATION;
    }

    public static void setAudioManagerNormalMode() {
        if(!isValid()) return;
        CallStackService s = hInstance.get();
        if (s.mAudioManager.getMode() == AudioManager.MODE_NORMAL) {
            Log.w(TAG, "[AudioManager] already in MODE_NORMAL, skipping...");
            return;
        }
        Log.d(TAG, "[AudioManager] Mode: MODE_NORMAL");
        s.mAudioManager.setMode(AudioManager.MODE_NORMAL);
        s.mCurrentAudioMode = AudioManager.MODE_NORMAL;
    }

    public static int getAudioMode() {
        if(!isValid()) return AudioManager.MODE_NORMAL;
        return hInstance.get().mCurrentAudioMode;
    }

    /**
     * Start ringing.
     * @param volume value of audio volume
     */
    public static synchronized void startRinging(int volume)  {
        if(!isValid()) return;
        if(hInstance.get() != null) {
            try(AssetFileDescriptor afd = hInstance.get().getAssets().openFd("ringtone_sound.wav");){
                hInstance.get().ringtoneHandler.playRingTone(afd, volume);
            } catch (IOException e) {
                Log.d(TAG, Objects.requireNonNull(e.getMessage()));
            }
        }
    }

    /**
     * Change ringtone volume.
     *
     * @param volume the volume
     */
    public static void changeRingtoneVolume(int volume) {
        if(!isValid()) return;
        hInstance.get().ringtoneHandler.setRingToneVolume(volume);
    }


    /**
     * Stop ringing.
     */
    public static synchronized void stopRinging() {
        if(!isValid()) return;
        hInstance.get().ringtoneHandler.stopRingTone();
    }

    // A BroadcastReceiver that listens for network changes.
    private final BroadcastReceiver networkEventReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            // compileSdkVersion 23
            if(!updateActiveNetworkInfo()) return; // it's ok
            Logger.d(TAG, "[NETWORK] received - network status changed");
        }
    };

    /**
     * Copy the melody file from the assets folder to the external storage
     *
     * @return The path to the melody file.
     */
    private void copyMelodyFile() {
        AssetManager assetManager = getAssets();
        String[] files = null;
        try {
            files = assetManager.list("ringtone");
        } catch (IOException e) {
            Logger.e("tag", "Failed to get asset file list.", e);
        }

        if (files != null) {
            for (String filename : files) {
                InputStream in = null;
                OutputStream out = null;
                try {
                    String melodyPath = Environment.getExternalStorageDirectory().getAbsolutePath() + "/Ringtones/";
                    String melodyFilename = melodyPath + filename;

                    File path = new File(melodyPath);
                    if(!path.exists()) {
                        path.mkdirs();
                    }

                    File melodyFile = new File(melodyFilename);
                    if (!melodyFile.exists() || melodyFile.length() <= 0) {
                        in = assetManager.open("ringtone/" + filename);
                        File outFile = new File(melodyPath, filename);
                        out = new FileOutputStream(outFile);
                        copyFile(in, out);
                    }

                    Logger.d(TAG, "Melody file copied = " + melodyFilename);
                    return;
                } catch (IOException e) {
                    Logger.e("tag", "Failed to copy asset file: " + filename, e);
                } finally {
                    if (in != null) {
                        try {
                            in.close();
                        } catch (IOException e) {
                            // NOOP
                        }
                    }
                    if (out != null) {
                        try {
                            out.close();
                        } catch (IOException e) {
                            // NOOP
                        }
                    }
                }
            }
        }
        return;
    }

    /**
     * Copy the contents of the input stream to the output stream.
     *
     * @param in The input stream to read from.
     * @param out The output stream to write the file to.
     */
    private void copyFile(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[1024];
        int read;
        while((read = in.read(buffer)) != -1){
            out.write(buffer, 0, read);
        }
    }
}
