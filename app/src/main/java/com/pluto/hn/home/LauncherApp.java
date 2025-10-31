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


package com.pluto.hn.home;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.media.AudioManager;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.rxjava3.RxDataStore;

import com.pluto.h323.stack.H323ServiceHelper;
import com.pluto.hn.home.commonlib.helper.OkHttpPendingUploadWorker;
import com.pluto.hn.home.commonlib.model.UpdatePackage;
import com.pluto.hn.home.db.Repository;
import com.pluto.hn.home.commonlib.cs.XLoginReq;
import com.pluto.hn.home.commonlib.helper.ComplexWsHelper;
import com.pluto.hn.home.commonlib.helper.EthernetHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.helper.SystemInitHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.service.AudioService;
import com.pluto.hn.home.service.BLEService;
import com.pluto.hn.home.service.CallStackService;
import com.pluto.hn.home.service.ComplexWsService;
import com.pluto.hn.home.service.LogcatBgService;
import com.pluto.hn.home.service.SensorService;
import com.pluto.hn.home.util.VisitorVideoUploadTask;
import com.github.anrwatchdog.ANRWatchDog;
import com.pluto.pjsip2.stack.SipStackService;

import java.io.BufferedReader;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;


public class LauncherApp extends Application {

    public static final String ACTION_FINISH_SCREENSAVER = "android.intent.action.ACTION_FINISH_SCREENSAVER";
    public static final String ACTION_KEY_DOWN_EVENT = "android.intent.action.KEY_DOWN_EVENT";
    public static final String ACTION_MOTION_DETECTED =  "android.intent.action.MOTION_DETECTED";
    public static final String ACTION_EMERGENCY_GUARD_CALL = "android.action.alert.ALERT_TYPE_EMERGENCY_GUARD_CALL";
    public static final String TAG = "LauncherApp";
    public static final String TEST_DONG = "101";
    public static final String TEST_HO = "101";

    private static final int H323_DEFAULT_PORT = 1720;
    private static final String H323_USER_AGENT = "Pluto-LobbyPhone"; // 동, 호

    private static final int HW_REV = 2; // inherited from Wall-pad
    private static LauncherApp sInstance;

    static {
        System.loadLibrary("devicemanager");
        //System.loadLibrary("android_h323_stack"); // h323 stack library start
        //PlutoEndPoint.start_h323_process();
    }

    private RxDataStore<Preferences> dataStore;
    private SoundHelper soundHelper;
    private ComplexWsHelper complexWsHelper;
    private static XLoginReq loginReq;
    private int screenBrightnessLevel;
    private boolean screenOff;
    private H323ServiceHelper h323StackHelper;

    /////////////////////////////////////////////////////////////
    private boolean networkConnected = false;
    private int localActiveNetwork;
    private String localIpAddress;
    private final Handler handler = new Handler(Looper.getMainLooper());

    public static boolean isPhoneUpdating = false;
    //public static boolean mPhoneRFCardNumView = false;
    //public static boolean mPhoneRFCardRegisterMode = false;
    public static boolean isPhoneCalling = false;
    //public static boolean mSystemSettings = false;
    //public static boolean mEmergencyDoorState = false;
    public static boolean keyEventAfterWakeup = true;

    public static int phoneCallCount = 0;
    private final SettingsHelper.SettingsChangeListener settingsObserver = (key, value) -> {
        if(StringHelper.isEmpty(key)) return;
        if(key.contains(SettingsHelper.ADMIN__USE_FIRST_KEY_APPLY)) {
            keyEventAfterWakeup = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__USE_FIRST_KEY_APPLY, true);
        } else if(key.contains("package_update_created")) {
            isPhoneUpdating = Settings.Global.getInt(getInstance().getContentResolver(),
                    "package_update_created", 0) == 1;
            Logger.e(TAG, "phone update flag changed = " + isPhoneUpdating);
        } else if(key.contains(SettingsHelper.PHONE__FLAG_CALLING)) {
            isPhoneCalling = (boolean)SettingsHelper.get(SettingsHelper.PHONE__FLAG_CALLING, true);
            Logger.e(TAG, "phone call flag changed = " + isPhoneCalling);
        } else if(key.contains(SettingsHelper.ADMIN__BUILDING_NUMBER) || key.contains(SettingsHelper.ADMIN__UNIT_NUMBER)) {
            startSipService();
            networkChangeNotifyToSipStack();
        }
    };


    private final ConnectivityManager.NetworkCallback networkCallback = new ConnectivityManager.NetworkCallback() {
        @Override
        public void onAvailable(@NonNull Network network) {
            super.onAvailable(network);
            Log.d(TAG, "NetworkCallback onAvailable");
            updateActiveNetworkInfo();
        }

        @Override
        public void onLost(@NonNull Network network) {
            super.onLost(network);
            Log.d(TAG, "NetworkCallback onLost");
            updateActiveNetworkInfo();
        }
    };


    /////////////////////////////////////////////////////////////
    // Unreceived Parcel Address List Container
    public static List<String> unreceivedParcelList = new ArrayList<>();
    /////////////////////////////////////////////////////////////
    public static Map<Integer, Boolean> KeyStatus = new HashMap<Integer, Boolean>(){{
        put(KeyEvent.KEYCODE_1, false);
        put(KeyEvent.KEYCODE_2, false);
        put(KeyEvent.KEYCODE_3, false);
        put(KeyEvent.KEYCODE_4, false);
        put(KeyEvent.KEYCODE_5, false);
        put(KeyEvent.KEYCODE_6, false);
        put(KeyEvent.KEYCODE_7, false);
        put(KeyEvent.KEYCODE_8, false);
        put(KeyEvent.KEYCODE_9, false);
        put(KeyEvent.KEYCODE_0, false);
        put(KeyEvent.KEYCODE_L, false);
        put(KeyEvent.KEYCODE_G, false);
        put(KeyEvent.KEYCODE_P, false);
        put(KeyEvent.KEYCODE_C, false);
        put(KeyEvent.KEYCODE_D, false);
    }};

    public LauncherApp() {
        super();
    }

    public static LauncherApp getInstance() {
        return (LauncherApp) sInstance;
    }

    public H323ServiceHelper getH323StackHelper() {
        return h323StackHelper;
    }


    @Override
    public void onCreate() {
        super.onCreate();
        sInstance = this;
        // create settings helper at first
        SettingsHelper.create(getApplicationContext());
        setDefaultScreenBrightness();
        LauncherApp.getInstance().setScreenOn();
        Repository.create(this);

        if(!SystemInfo.isEmulator()) {
           startService(new Intent(this, SensorService.class));
            startService(new Intent(this, AudioService.class));
            startService(new Intent(this, BLEService.class));
            startService(new Intent(this, ComplexWsService.class));
            startService(new Intent(this, CallStackService.class));
            startService(new Intent(this, LogcatBgService.class));
        }
        //startService(new Intent(this, RFIDService.class));

        createHelpers();
        try {
            // log buffer clear
            Runtime.getRuntime().exec("logcat -G 256K");
        } catch (IOException e) {
            e.printStackTrace();
        }
        Log.d(TAG, "Kernel = " + readKernelVersion());
        Log.d(TAG, "Android = " + Build.VERSION.RELEASE + "," + Build.VERSION.INCREMENTAL + "," + Build.VERSION.SDK);
        Log.d(TAG, "Model = " + Build.MODEL.toString().toUpperCase());
        Log.d(TAG, "Product = " + Build.PRODUCT.toString().toUpperCase());
        SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);
        //getLoginInfo();
        setDefaultVolumes();
        setTimeAndLocale();
        SettingsHelper.registerListener(settingsObserver);

        ConnectivityManager connMgr = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        if(connMgr != null) {
            connMgr.registerDefaultNetworkCallback(networkCallback);
        }
        updateActiveNetworkInfo();
        //LogMediaCodecInfo();
        new ANRWatchDog(10000).start(); //10s timeo

        OkHttpPendingUploadWorker.registerPeriodic(this);
    }

    private void setDefaultVolumes() {
        AudioManager audioManager = (AudioManager)getSystemService(Context.AUDIO_SERVICE);
        int maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING);
        audioManager.setStreamVolume(AudioManager.STREAM_RING, maxVolume, 0);
        maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL);
        audioManager.setStreamVolume(AudioManager.STREAM_VOICE_CALL, maxVolume, 0);
        maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, maxVolume, 0);

        int buttonVolume = (int)SettingsHelper.get(SettingsHelper.ADMIN__BUTTON_VOLUME, 5);
        int max = audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION);
        int adjusted = (int)(buttonVolume / 10.f * (float)max);
        audioManager.setStreamVolume(AudioManager.STREAM_NOTIFICATION, adjusted, 0);

    }

    private void setTimeAndLocale() {
        if(!SystemInfo.isEmulator()) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            am.setTimeZone("Asia/Seoul");

            Locale locale = new Locale("ko");
            Locale.setDefault(locale);
            Resources resources = getResources();
            Configuration config = resources.getConfiguration();
            config.setLocale(locale);
            createConfigurationContext(config);
        }
    }

    @Override
    public void onTerminate() {
        destroyHelpers();
        SettingsHelper.unregisterListener(settingsObserver);
        ConnectivityManager connMgr = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        if(connMgr != null) {
            connMgr.unregisterNetworkCallback(networkCallback);
        }
        super.onTerminate();
        sInstance = null;
    }

    private void createHelpers() {
        EthernetHelper.create(getApplicationContext());
        complexWsHelper = ComplexWsHelper.create(getApplicationContext());
        soundHelper = SoundHelper.create(getApplicationContext());
        //createH323ServiceHelper();
    }

    private void updateActiveNetworkInfo() {
        //Log.d(TAG, "updateActiveNetworkInfo");
        String ipAddress = "";
        int networkType = 0;
        ConnectivityManager connMgr = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connMgr != null) {
            Network activeNetwork = connMgr.getActiveNetwork();
            if (activeNetwork != null) {
                NetworkCapabilities capabilities = connMgr.getNetworkCapabilities(activeNetwork);
                if (capabilities != null) {
                    LinkProperties linkProperties = connMgr.getLinkProperties(activeNetwork);
                    if (linkProperties != null) {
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
                        } else if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                            networkType = NetworkCapabilities.TRANSPORT_WIFI;
                        }

                        if (ipAddress != null && !ipAddress.isEmpty()) {
                            // Null check 필수.
                        }
                    }
                }
            }
        }

        if (StringHelper.isEmpty(ipAddress) || networkType == 0) {
            // Network disconnected!!!
            Log.e(TAG, "<=============== NETWORK NOT CONNECTED ===============>");
            networkConnected = false;
            localActiveNetwork = networkType;
            localIpAddress = ipAddress;
        } else {
            if(!networkConnected) {
                Log.d(TAG, "<=============== NETWORK CONNECTED ===============>");
                networkConnected = true;
            }
            if (localActiveNetwork != networkType || !localIpAddress.equals(ipAddress)) {
                Log.d(TAG, "Network changed : " + localActiveNetwork + " -> " + networkType);
                Log.d(TAG, "IP changed : " + localIpAddress + " -> " + ipAddress);
                localActiveNetwork = networkType;
                localIpAddress = ipAddress;
                networkChangeNotifyToSipStack();
            }
        }
    }

    private void createH323ServiceHelper() {
        if(h323StackHelper == null) {
            h323StackHelper = new H323ServiceHelper(this, getPackageName());
            h323StackHelper.startService(status -> {
                if (status) {
                    if (SystemInfo.isEmulator())
                        h323StackHelper.startStack("", "",
                                H323_DEFAULT_PORT + 1, H323_USER_AGENT);
                    else
                        h323StackHelper.startStack("", "",
                                H323_DEFAULT_PORT, H323_USER_AGENT);
                }
            });
        }
    }

    private void destroyHelpers() {
        complexWsHelper.disconnectService();
        soundHelper.disconnectService();
        h323StackHelper.disconnectService();
    }

    public static int getHwRevision() {
        Logger.d(TAG, "Build.MODEL = " + Build.MODEL);
        return HW_REV;
    }

    private boolean isPermissionGranted(String permission) {
        return ContextCompat.checkSelfPermission(this, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean isWriteSettingsPermissionGranted(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Settings.System.canWrite(context);
        }
        return true; // Android 6.0 (API 23) 이전 버전에서는 항상 true 반환
    }
    private void setDefaultScreenBrightness() {
        int [] brightnessArray = getResources().getIntArray(R.array.brightness_step_values);
        int step = (int)SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS_INDEX, brightnessArray.length/2);
        //screenBrightnessLevel = brightnessArray[step];
        if( isWriteSettingsPermissionGranted(LauncherApp.getInstance() )) {
            screenBrightnessLevel = 220;
            //if(isPermissionGranted(Manifest.permission.WRITE_SETTINGS)) {
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, screenBrightnessLevel);
        }
    }

    public void setScreenOff() {
        // save current brightness level
        screenBrightnessLevel = Settings.System.getInt(getInstance().getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 180);
        Logger.e(TAG, "set screen off = " + screenBrightnessLevel);
        //if(isPermissionGranted(Manifest.permission.WRITE_SETTINGS)) {
        if( isWriteSettingsPermissionGranted(LauncherApp.getInstance() )) {
            Logger.e(TAG, "i have WRITE_SETTINGS permission");
            Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 1); // off

        }

        try {
            // log buffer clear
            Runtime.getRuntime().exec("logcat -c");
        } catch (IOException e) {
            e.printStackTrace();
        }
        screenOff = true;
        if(SystemInfo.isEmulator()) {
            Toast.makeText(this, "Screen is OFF", Toast.LENGTH_SHORT).show();
        }
    }

    public void setScreenOn() {
        int currentLevel = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 175);
        if(currentLevel != screenBrightnessLevel) {
            Logger.e(TAG, "set screen on = " + screenBrightnessLevel);
            // if(isPermissionGranted(Manifest.permission.WRITE_SETTINGS)) {
            if( isWriteSettingsPermissionGranted(LauncherApp.getInstance() )) {
                Logger.e(TAG, "set screen on ok = " + screenBrightnessLevel);
                Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, screenBrightnessLevel);
            }
        }

        if(screenBrightnessLevel > 10) screenOff = false;

        // screen 이 켜지면 택배 등록 정보를 요청 한다.
        boolean parcelReq = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL, true);
        if(parcelReq && ComplexWsHelper.isServerConnected()) {
            //TODO: 택배 정보 수신 필요
        } else {
            unreceivedParcelList.clear();
        }
        if(ComplexWsHelper.isGatewayConnected()) {
            String token = ComplexWsHelper.requestWeather();
//            if(!token.equals(ComplexWsHelper.REQ_FAILED)) { //ok
//                return;
//            }
        }

        if(SystemInfo.isEmulator()) {
            Toast.makeText(this, "Screen is ON", Toast.LENGTH_SHORT).show();
        }
    }

    public static boolean isScreenOffAllowed() {
        return !(isPhoneCalling || isPhoneUpdating );
    }

    public boolean isScreenOff() {
        return screenOff;
    }

    public static String readKernelVersion() {
        try {
            Process p = Runtime.getRuntime().exec("uname -a");
            InputStream is = null;
            if (p.waitFor() == 0) {
                is = p.getInputStream();
            } else {
                is = p.getErrorStream();
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(is),
                    256);
            String line = br.readLine();
            br.close();
            return line;
        } catch (Exception ex) {
            return "ERROR: " + ex.getMessage();
        }
    }


    public XLoginReq getLoginInfo() {
        if(loginReq == null) {
            loginReq = SystemInitHelper.loadLoginReqFromStorage(this);
            if (loginReq != null) {
                Logger.d(TAG, "header.accessToken = " + loginReq.header.accessToken);
                Logger.d(TAG, loginReq.toString());
            } else {
                Logger.e(TAG, "failed to load login request data");
            }
        }
        return loginReq;
    }

    public static String getHomeInfoServerUrl() {
        XLoginReq loginReq = ComplexWsHelper.getLoginReq(LauncherApp.getInstance());
        if(loginReq != null) {
            try {
                String serverIP = loginReq.data.addressInfo.complexApiServerIP;
                String serverPort = loginReq.data.addressInfo.complexApiServerPort;
                return "http://" + serverIP + ":" + serverPort + "/homeInfo";
            } catch (NullPointerException e) {
                e.printStackTrace();
            }
        }
        return "";
    }

    public static String getLobbyPhoneServerUrl() {
        XLoginReq loginReq = ComplexWsHelper.getLoginReq(LauncherApp.getInstance());
        if(loginReq != null) {
            try {
                String serverIP = loginReq.data.addressInfo.complexApiServerIP;
                String serverPort = loginReq.data.addressInfo.complexApiServerPort;
                return "http://" + serverIP + ":" + serverPort + "/lobbyPhone";
            } catch (NullPointerException e) {
                e.printStackTrace();
            }
        }
        return "";
    }


    public static String getRequestUrl() {
        XLoginReq loginReq = ComplexWsHelper.getLoginReq(LauncherApp.getInstance());
        if(loginReq != null) {
            String serverIP = loginReq.data.addressInfo.complexApiServerIP;
            String serverPort =  loginReq.data.addressInfo.complexApiServerPort;
            String url =  loginReq.data.contentsUseURL.notice;
            return "http://" + serverIP + ":" + serverPort + "/password/";
        }
        return "";
    }

    public static String getAccessToken() {
        String token = (String)SettingsHelper.get(SettingsHelper.PHONE__ACCESS_TOKEN, "");
        if(StringHelper.isEmpty(token))
            return UUID.randomUUID().toString();
        return token;
    }

    public static void updateLoginReq(XLoginReq loginReq) {
        if(loginReq != null) {
            SettingsHelper.set(SettingsHelper.PHONE__ACCESS_TOKEN, loginReq.accessToken);
        }
    }

    public static boolean isUpdating() {
        return Settings.Global.getInt(getInstance().getContentResolver(),
                "package_update_created", 0) == 1;
    }

    public static void updateParcelList(@Nullable List<String>  list) {
        boolean parcelVisible = (boolean)SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL,
                SettingsHelper.DEFAULT__MAIN_SCREEN_PARCEL);
        if (parcelVisible) {
            unreceivedParcelList.clear();
            if (list != null && list.size() > 0)
                unreceivedParcelList.addAll(list);
        }
    }

    public static boolean hasUnreceivedParcel(String dong, String ho) {
        try {
            int dongCode = StringHelper.toInt(dong, -1);
            int hoCode = StringHelper.toInt(ho, -1);
            if(dongCode >= 0 && hoCode >= 0) {
                String address = String.format(Locale.getDefault(),
                        "%04d%04d", dongCode, hoCode);
                return unreceivedParcelList.contains(address);
            }
        } catch (NumberFormatException e) {
            e.printStackTrace();
        }
        return false;
    }

    public static void mSleep(long ms) {
        try {
            Thread.sleep(ms);
        }
        catch(InterruptedException ignored){}
    }

    /**
     * Sleep for the specified number of milliseconds and nanoseconds.
     *
     * @param ms milliseconds to sleep
     * @param ns The number of nanoseconds to sleep.
     */
    public static void nSleep(long ms, int ns) {
        try {
            Thread.sleep(ms, ns);
        }
        catch(InterruptedException ignored){}
    }


    private static final VisitorVideoUploadTask visitorVideoUploadTask
            = new VisitorVideoUploadTask();
    public static void uploadVisitorVideo(String building, String unit, String filename) {
        // TODO: check if the server path is right!!
        String serverPath = "lobby_visitor/" +
                building
                + "/" +
                unit;

        if(!visitorVideoUploadTask.isRunning()) {
            visitorVideoUploadTask.setLocalFile(filename);
            visitorVideoUploadTask.setUploadPath(serverPath);
            visitorVideoUploadTask.checkHostAndUpload();
        }
    }

    /**
     * Use this method to call update the package.
     * UpdatePackage class is the POJO for the package.json file.
     */
    public void startUpdateWithPackage(String serverIp, int serverPort, String user,
                                       String password, String path,
                                       UpdatePackage updatePackage) {
        Intent intent = new Intent("android.intent.action.UPDATE_WITH_CONFIG");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setClassName("com.pluto.hn.installer",
                "com.pluto.hn.installer.UpdateActivity");
        intent.putExtra("ip", serverIp);
        intent.putExtra("port", String.valueOf(serverPort));
        intent.putExtra("usr", user);
        intent.putExtra("pwd", password);
        intent.putExtra("path", path);
        intent.putExtra("config", updatePackage.toJson());
        startActivity(intent);
    }


    @SuppressLint("DefaultLocale")
    private final Runnable startSipServiceInternal = new Runnable() {
        @Override
        public void run() {
            String sipServerIp = (String) SettingsHelper.get(SettingsHelper.ADMIN__SIP_SERVER_IP,
                    SettingsHelper.TEST_SIP_SERVER_IP);
            String sipServerPort = (String) SettingsHelper.get(SettingsHelper.ADMIN__SIP_SERVER_PORT,
                    SettingsHelper.TEST_SIP_SERVER_PORT);
            final String kTestSipDomain = "pluto.org";
            final String kTestAuthPassword = "pwd1234";
            String building = (String) SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, "");
            String unit = (String) SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER, "");
            // SIP 서비스 시작
            Intent intent = new Intent(SipStackService.COMMAND_START);
            intent.setClassName(getPackageName(), SipStackService.class.getCanonicalName());
            intent.putExtra(SipStackService.SERVER_HOST, sipServerIp);
            intent.putExtra(SipStackService.SERVER_PORT, Integer.parseInt(sipServerPort));
            intent.putExtra(SipStackService.SIGNAL_PORT, 5060);
            String alias = String.format("%05d%05d", Integer.parseInt(building), Integer.parseInt(unit));
            // Use actual device IP instead of localhost
            intent.putExtra(SipStackService.SIGNAL_SIP_URI, "sip:" + alias + "@" + kTestSipDomain);
            intent.putExtra(SipStackService.AUTH_USERNAME, alias);
            intent.putExtra(SipStackService.AUTH_PASSWORD, kTestAuthPassword);
            startService(intent);
        }
    };


    public void startSipService() {
        String building = (String)SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, "");
        String unit = (String)SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER, "");
        if(StringHelper.isEmpty(localIpAddress) || StringHelper.isEmpty(building) || StringHelper.isEmpty(unit)) {
            Log.d(TAG, "failed to startSipService -- ip:" + localIpAddress + ", building:" + building + ", unit:" + unit);
            return;
        }
        handler.removeCallbacks(startSipServiceInternal);
        handler.postDelayed(startSipServiceInternal, 1000);
    }


    private void networkChangeNotifyToSipStack() {
        if(SipStackService.isStackStarted()) {
            Intent intent = new Intent(SipStackService.NETWORK_CHANGED);
            intent.setClassName(getPackageName(), SipStackService.class.getCanonicalName());
            startService(intent);
        } else {
            startSipService();
        }
    }

    public static void LogMediaCodecInfo() {

        if (SystemInfo.isEmulator()) {
            Log.d(TAG, "Emulator detected, skipping MediaCodec info logging.");
            return;
        }

        MediaCodecList codecList = new MediaCodecList(MediaCodecList.ALL_CODECS);
        MediaCodecInfo[] codecInfos = codecList.getCodecInfos();

        for (MediaCodecInfo codecInfo : codecInfos) {
            StringBuilder sb = new StringBuilder();
            sb.append("Name: ").append(codecInfo.getName()).append("\n");
            sb.append("Type: ").append(codecInfo.isEncoder() ? "Encoder" : "Decoder").append("\n");
            sb.append("Supported Types: ").append(Arrays.toString(codecInfo.getSupportedTypes())).append("\n");

            MediaCodecInfo.CodecCapabilities capabilities = codecInfo.getCapabilitiesForType(codecInfo.getSupportedTypes()[0]);
            if (capabilities != null) {
                sb.append("Color Formats: ").append(Arrays.toString(capabilities.colorFormats)).append("\n");
                sb.append("Profile Levels: ");
                for (MediaCodecInfo.CodecProfileLevel profileLevel : capabilities.profileLevels) {
                    sb.append("Profile: ").append(profileLevel.profile).append(", Level: ").append(profileLevel.level).append("; ");
                }
                sb.append("\n");
            }

            Log.d(TAG, sb.toString());
        }
    }
}
