/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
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

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.helper.ComplexWsHelper;
import com.pluto.hn.home.commonlib.helper.KeyPadHelper;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.SoundHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.model.SensorStatus;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;
import com.pluto.hn.home.databinding.ActivityLauncher2Binding;
import com.pluto.hn.home.service.BLEService;
import com.pluto.hn.home.service.ComplexWsService;
import com.pluto.hn.home.service.RFIDService;
import com.pluto.hn.home.service.SensorService;
import com.pluto.hn.home.settings.SettingsBaseFragment;
import com.pluto.hn.home.settings.SettingsMenuFragment;
import com.pluto.hn.home.widget.StatusBarWidget;
import com.pluto.hn.home.ws.ComplexWsClient;
import com.pluto.pjsip2.stack.SipStackService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Lobby2Activity extends AppCompatActivity
        implements Handler.Callback, View.OnTouchListener {

    private final static String TAG = Lobby2Activity.class.getSimpleName();
    private final static int GAYO_MAIN_FRAGMENT = 0;
    private final static int SETTING_MENU_FRAGMENT = 1;
    private static final int CARD_DETECTION_LOCK_PERIOD = 3000;
    private boolean cardDetectionLock;
    private static String localIpAddress;
    private int currentFragment = GAYO_MAIN_FRAGMENT;

    private ActivityLauncher2Binding binding;
    private int localActiveNetwork;

    private static Lobby2Activity hInstance;
    public static Lobby2Activity getInstance() {
        return hInstance;
    }
    private final Runnable releaseCardDetectionLockRun = this::releaseCardDetectionLock;

    private final Handler activityHandler = new Handler(Looper.getMainLooper());
    private final Handler handler = new Handler(Looper.getMainLooper(), this);

    private final BroadcastReceiver networkEventListener = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.d(TAG, "network changed received OK");
            localIpAddress = "";
            localActiveNetwork = 0;
            if(ComplexWsService.getInstance() != null) {
                localActiveNetwork = ComplexWsService.getInstance().getActiveNetworkType();
                localIpAddress = ComplexWsService.getInstance().getLocalIpAddress();
            }
            Log.d(TAG, "isServerConnected:" + ComplexWsHelper.isServerConnected());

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


    private final static int PERMISSION_REQUEST_CODE = 1020;
    private final static int MSG_SCREEN_OFF_TIMEOUT = 1;
    private final static int MSG_CHECK_NETWORK_STATUS = 2;
    private final static int MSG_PERMISSION_CHECK = 3;

    private final BroadcastReceiver localBroadcastListener = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Logger.d(TAG, "localBroadcastListener received- OK " + intent.getAction());
            if(SensorService.ACTION_SENSOR_STATUS_CHANGED.equals(intent.getAction())) {
                int sensorId = intent.getIntExtra("id", -1);
                //Logger.d(TAG, "%s changed = %d", sensorName, status);
                if(sensorId == SensorStatus.SENSOR_INFRARED) {
                    int status = intent.getIntExtra("status", 0);
                    processMotionLevel(status);
                }
                if(sensorId == SensorStatus.EMERGENCY_DOOR) {
                    int status = intent.getIntExtra("status", 0);
                    Logger.d(TAG, "received EMERGENCY_DOOR" + status);
                    processEmergencyDoor(status);
                }
                if(sensorId == SensorStatus.EXTERNAL_DOOR_OPEN) {
                    int status = intent.getIntExtra("status", 0);
                    Logger.d(TAG, "received EXTERNAL_DOOR_OPEN" + status);
                    processEmergencyDoor(status);
                }
            }
            else if(ComplexWsService.ACTION_CONNECTION_STATUS_CHANGED.equals(intent.getAction())) {
                String status = intent.getStringExtra("status");
            }
            else if(BLEService.CARD_DETECTED.equals(intent.getAction())) {
                synchronized (this) {
                    //Logger.d(TAG, "card detected >>>> " + cardDetectionLock);

                    if (LauncherApp.isPhoneCalling) {
                        Logger.d(TAG, "Current Admin Mode or Calling");
                        return;
                    }
                    if (!cardDetectionLock) {
                        startCardDetectionAutoLock();

//                        if(currentFragmentIndex == Fragments.MAIN) {
//                            if(LauncherApp.getInstance().isScreenOff()) {
//                                LauncherApp.getInstance().setScreenOn();
//                            }
//                            startScreenOffTimeout();
//                        }

                        String cardNumber = intent.getStringExtra("cardNumber");
                        //cardNumberProcess(cardNumber);
                    }
                }
            }
            else if(BLEService.STATE_DETECTED.equals(intent.getAction())) {
                synchronized (this) {
                    String isConnect = intent.getStringExtra("isConnect");
                    assert isConnect != null;
                    //Logger.d(TAG, "ble state detected >>>> " + isConnect);

                }
            }
            else if(intent.getAction().equals(ComplexWsHelper.ACTION_CS_CHANNEL_OPENED)) {
                //binding.statusBar.setNetworkStatus(StatusBarWidget.NETWORK_CONN_SERVER_OK);
                UpdateWorker.startUpdateWorker(context);
            }
            else if(intent.getAction().equals(ComplexWsHelper.ACTION_CS_CHANNEL_CLOSED)) {
                if(localActiveNetwork > 0 && !StringHelper.isEmpty(localIpAddress)) {
                    //binding.statusBar.setNetworkStatus(StatusBarWidget.NETWORK_CONN_SERVER_DISCON);
                } else {
                    //binding.statusBar.setNetworkStatus(StatusBarWidget.NETWORK_DISCONNECTED);
                }
            }
            else if(intent.getAction().equals(LauncherApp.ACTION_KEY_DOWN_EVENT))   {
                Logger.d(TAG, "ACTION_KEY_DOWN_EVENT from Black");
                refreshScreenOffTimer();
            }
        }
    };



    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        //Logger.d(TAG, "dispatchTouchEvent occurred");
        refreshScreenOffTimer();
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        Logger.d(TAG, "dispatchKeyEvent occurred");
        refreshScreenOffTimer();
        return super.dispatchKeyEvent(event);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        hInstance = this;
        //Remove title bar
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN);
        if (getSupportActionBar() != null) {
            Log.d(TAG, "trying hide state bar");
            getSupportActionBar().hide();
        }

        binding = ActivityLauncher2Binding.inflate(LayoutInflater.from(this));
        setContentView(binding.getRoot());

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        View decor = getWindow().getDecorView();

        // AndroidX InsetsController
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), decor);

        if (controller != null) {
            // 상태바 + 내비게이션 바 숨김
            controller.hide(WindowInsetsCompat.Type.statusBars()
                    | WindowInsetsCompat.Type.navigationBars());

            // 스와이프로 잠깐 보였다가 자동으로 사라지게
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

            // 바 아이콘을 밝게(흰색) 표현하고 싶을 땐 false
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            v.setPadding(0, 0, 0, 0);   // 상단 패딩 등 싹 제거
            return WindowInsetsCompat.CONSUMED; // 인셋 소비 -> 더 이상 위로 전달되지 않음
        });

        binding.gestureOverlay.setOnTouchListener(this);

        if (savedInstanceState == null) {
            binding.appTitleText.setVisibility(View.GONE);
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .replace(R.id.fragment_container, GayoMainFragment.class, null,"GayoMainFragment")
                    .commit();
        }

        IntentFilter intentFilter0 = new IntentFilter();
        intentFilter0.addAction(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkEventListener, intentFilter0);

        IntentFilter intentFilter1 = new IntentFilter();
        intentFilter1.addAction(SensorService.ACTION_SENSOR_STATUS_CHANGED);
        intentFilter1.addAction(ComplexWsHelper.ACTION_CS_CHANNEL_OPENED);
        intentFilter1.addAction(ComplexWsHelper.ACTION_CS_CHANNEL_CLOSED);
        intentFilter1.addAction(LauncherApp.ACTION_KEY_DOWN_EVENT);
        intentFilter1.addAction(BLEService.STATE_DETECTED);// RFCARD number detecttion
        LocalBroadcastManager.getInstance(this).registerReceiver(localBroadcastListener, intentFilter1);

        ConnectivityManager connMgr = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        if(connMgr != null) {
            connMgr.registerDefaultNetworkCallback(networkCallback);
        }

        loadDeviceSetting();
        refreshScreenOffTimer();
        updateActiveNetworkInfo();
        //***********************************************************************/
        // must be called before the owning lifecycle reaches the CREATED state
        requestNecessaryPermissions();
        //***********************************************************************/
    }

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    protected void onPostResume() {
        super.onPostResume();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        getWindow().getDecorView().post(this::applyImmersiveMode);

    }

    @Override
    public boolean handleMessage(@NonNull Message msg) {
        if(msg.what == MSG_SCREEN_OFF_TIMEOUT) {
//            if(LauncherApp.getInstance() != null) {
//                LauncherApp.getInstance().setScreenOff();
//            }
            if(currentFragment == GAYO_MAIN_FRAGMENT) {
                Intent intent = new Intent(Lobby2Activity.this, BlackActivity.class);
                startActivity(intent);
                // 페이드 인 애니메이션 적용
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            } else {
                showGayoMainFragment();
                refreshScreenOffTimer();
            }

        }
        else if(msg.what == MSG_CHECK_NETWORK_STATUS) {
            updateActiveNetworkInfo();
        }
        else if(msg.what == MSG_PERMISSION_CHECK) {

        }
        return false;
    }
    private void applyImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false); // ✅ 인셋 제거
            getWindow().setStatusBarColor(Color.TRANSPARENT);
            getWindow().setNavigationBarColor(Color.TRANSPARENT);

            final WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                // 상태바·내비게이션바 숨김
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                // 스와이프로 일시 표시 후 자동 숨김
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        }
    }
    private int countOpenDialogs() {
        FragmentManager fragmentManager = getSupportFragmentManager();
        int openDialogCount = 0;
        List<Fragment> fragments = fragmentManager.getFragments();
        for (Fragment fragment : fragments) {
            if(fragment != null && fragment.isVisible()) {
                String tag = fragment.getTag();
                if(tag != null) {
                    Log.d(TAG, "I Touched fragment name is " + tag);
                } else {
                    Log.d(TAG, "I Touched fragmenet name is null");
                }
            }
        }

        return fragments.size();
    }
    @Override
    public boolean onTouch(View v, MotionEvent event) {
        //Log.d(TAG, "I Touched Screen1");
        if(event.getAction() == MotionEvent.ACTION_DOWN) {

            FragmentManager fm = getSupportFragmentManager();
            List<Fragment> fragments = fm.getFragments();
            //Log.d(TAG, "I Touched Screen2" + fragments.size());

            if( fragments.size() < 3 ) refreshScreenOffTimer();
        }

        return false;
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(networkEventListener);
        ConnectivityManager connMgr = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        if(connMgr != null) {
            connMgr.unregisterNetworkCallback(networkCallback);
        }
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case PERMISSION_REQUEST_CODE:
                // If request is cancelled, the result arrays are empty.
                if (grantResults.length > 0 &&
                        grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d(TAG, "permissions granted");
                } else {
                    // Explain to the user that the feature is unavailable because
                    // the feature requires a permission that the user has denied.
                    // At the same time, respect the user's decision. Don't link to
                    // system settings in an effort to convince the user to change
                    // their decision.
                }
                return;
        }
        // Other 'case' lines to check for other
        // permissions this app might request.
    }

    private void loadDeviceSetting() {
        // Lcd Brightness
        Resources res = getResources();
        if(!SystemInfo.isEmulator()) {
            int [] brightnessArray = res.getIntArray(R.array.brightness_step_values);
            int brightness = (int)SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS_INDEX,
                    brightnessArray.length/2);
//            Settings.System.putInt(getContentResolver(),
//                    Settings.System.SCREEN_BRIGHTNESS, brightnessArray[brightness]);
        }
    }
    public void refreshScreenOffTimer_for_fragment() {
        Log.d(TAG, "refreshScreenOffTimer_for_fragment");
        handler.removeMessages(MSG_SCREEN_OFF_TIMEOUT);

    }
    public void refreshScreenOffTimer() {
        handler.removeMessages(MSG_SCREEN_OFF_TIMEOUT);
        int screenTimeOut = SettingsHelper.DEFAULT__SCREEN_OFF_TIMEOUT;
        try {
            screenTimeOut = (int)SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT,
                    SettingsHelper.DEFAULT__SCREEN_OFF_TIMEOUT);
        } catch (Exception e) {
            e.printStackTrace();
        }
        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, screenTimeOut);

        //Log.d("Sleep Time", "refreshScreenOffTimer" + screenTimeOut);
        //Log.d(TAG, "refreshScreenOffTimer start--" + screenTimeOut);
        if( screenTimeOut > 0 ) handler.sendEmptyMessageDelayed(MSG_SCREEN_OFF_TIMEOUT, screenTimeOut);
        /*
        handler.removeMessages(MSG_SCREEN_OFF_TIMEOUT);
        Log.e(TAG, "refreshScreenOffTimer" + LauncherApp.getInstance().isScreenOff());
        Log.e(TAG, "refreshScreenOffTimer" + LauncherApp.getInstance());
        if(LauncherApp.getInstance() != null && LauncherApp.getInstance().isScreenOff()) {
            Log.e(TAG, "refreshScreenOffTimer screen on");
            LauncherApp.getInstance().setScreenOn();
        }

        int screenTimeOut = (int)SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 15000);
        Log.d(TAG, "refreshScreenOffTimer start--" + screenTimeOut);
        if( screenTimeOut > 0 ) handler.sendEmptyMessageDelayed(MSG_SCREEN_OFF_TIMEOUT, screenTimeOut);

        */
    }

    public static String getIpAddress() {
        return localIpAddress;
    }

    private void updateActiveNetworkInfo() {
        //Log.d(TAG, "updateActiveNetworkInfo");
        handler.removeMessages(MSG_CHECK_NETWORK_STATUS);
        String ipAddress = "";
        int networkType = 0;
        ConnectivityManager connMgr = (ConnectivityManager)getSystemService(Context.CONNECTIVITY_SERVICE);
        if(connMgr != null) {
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

        if(StringHelper.isEmpty(ipAddress) || networkType == 0) {
            // Network disconnected!!!
            Log.e(TAG, "<=============== NETWORK NOT CONNECTED ===============>");
            localActiveNetwork = networkType;
            localIpAddress = ipAddress;
        }
        else {
            if(localActiveNetwork != networkType || !localIpAddress.equals(ipAddress)) {
                Log.d(TAG, "<=============== NETWORK CONNECTED ===============>");
                Log.d(TAG, "Network changed : " + localActiveNetwork + " -> " + networkType);
                Log.d(TAG, "IP changed : " + localIpAddress + " -> " + ipAddress);
                localActiveNetwork = networkType;
                localIpAddress = ipAddress;
            }
        }

        //Log.d(TAG, "isServerConnected:" + ComplexWsHelper.isServerConnected());


        handler.sendEmptyMessageDelayed(MSG_CHECK_NETWORK_STATUS, 3000);
    }

    private void handleDeniedPermissions(Map<String, Boolean> result) {
        for(String permission : result.keySet()) {
            Log.d(TAG, "permission denied = " + permission);
        }
        //requestNecessaryPermissions();
    }

    private void onAllPermissionsGranted() {
        Log.d(TAG, "all the permissions are granted....");
    }

    private final ActivityResultLauncher<String[]> requestPermissionsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                // Handle the permission results here
                if (result.containsValue(false)) {
                    // At least one permission was denied
                    handleDeniedPermissions(result);
                } else {
                    // All permissions were granted
                    onAllPermissionsGranted();
                }
            });

    private final String[] REQUIRED_PERMISSIONS = new String[]{
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.RECORD_AUDIO,
//            android.Manifest.permission.WRITE_SETTINGS, //protected permission
            android.Manifest.permission.ACCESS_WIFI_STATE,
//            android.Manifest.permission.SYSTEM_ALERT_WINDOW, //protected permission
//          android.Manifest.permission.WRITE_EXTERNAL_STORAGE, //protected permission
    };

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    private final String[] REQUIRED_PERMISSIONS_T = new String[]{
            android.Manifest.permission.CAMERA,
            android.Manifest.permission.RECORD_AUDIO,
//            android.Manifest.permission.WRITE_SETTINGS, //protected permission
            android.Manifest.permission.ACCESS_WIFI_STATE,
//            android.Manifest.permission.SYSTEM_ALERT_WINDOW, //protected permission
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE, //protected permission
            android.Manifest.permission.READ_MEDIA_VIDEO
    };

    private boolean arePermissionsGranted() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            for (String permission : REQUIRED_PERMISSIONS_T) {
                if (ContextCompat.checkSelfPermission(this, permission)
                        != PackageManager.PERMISSION_GRANTED) {
                    return false;
                }
            }
        } else {
            for (String permission : REQUIRED_PERMISSIONS) {
                if (ContextCompat.checkSelfPermission(this, permission)
                        != PackageManager.PERMISSION_GRANTED) {
                    return false;
                }
            }
        }
        return true;
    }

    private void requestNecessaryPermissions() {
        List<String> permissionsToRequest = new ArrayList<>();
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            for (String permission : REQUIRED_PERMISSIONS_T) {
                if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                    permissionsToRequest.add(permission);
                }
            }
        } else {
            for (String permission : REQUIRED_PERMISSIONS) {
                if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                    permissionsToRequest.add(permission);
                }
            }
        }

        if (!permissionsToRequest.isEmpty()) {
            requestPermissionsLauncher.launch(permissionsToRequest.toArray(new String[0]));
        } else {
            // All permissions are already granted
            onAllPermissionsGranted();
        }
    }

    public void showGayoMainFragment() {
//        if(currentFragment != GAYO_MAIN_FRAGMENT) {
//            Log.d(TAG, "show main fragment");
//            getSupportFragmentManager().beginTransaction()
//                    .setReorderingAllowed(true)
//                    .setCustomAnimations(R.anim.anim_slide_in_left, R.anim.anim_slide_out_right)
//                    .replace(R.id.fragment_container, GayoMainFragment.class, null,"GayoMainFragment")
//                    //.commit();
//                    .commitAllowingStateLoss();  //
//            currentFragment = GAYO_MAIN_FRAGMENT;
//        }
        if (currentFragment != GAYO_MAIN_FRAGMENT) {
            Log.d(TAG, "show main fragment");

            FragmentManager fm = getSupportFragmentManager();
            if (!fm.isStateSaved()) {
                fm.beginTransaction()
                        .setReorderingAllowed(true)
                        .setCustomAnimations(R.anim.anim_slide_in_left, R.anim.anim_slide_out_right)
                        .replace(R.id.fragment_container, GayoMainFragment.class, null,"GayoMainFragment")
                        .commit();
                currentFragment = GAYO_MAIN_FRAGMENT;
            } else {
                // 상태 저장 이후이면 다음 루프로 안전하게 넘기기
                new Handler(Looper.getMainLooper()).post(() -> {
                    if (!isFinishing()) {
                        getSupportFragmentManager().beginTransaction()
                                .setReorderingAllowed(true)
                                .setCustomAnimations(R.anim.anim_slide_in_left, R.anim.anim_slide_out_right)
                                .replace(R.id.fragment_container, GayoMainFragment.class, null,"GayoMainFragment")
                                .commitAllowingStateLoss();
                        currentFragment = GAYO_MAIN_FRAGMENT;
                    }
                });
            }
        }
    }

    public void showSettingsMenuFragment() {
        if(currentFragment != SETTING_MENU_FRAGMENT) {
            Log.d(TAG, "show settings menu fragment");
            getSupportFragmentManager().beginTransaction()
                    .setReorderingAllowed(true)
                    .setCustomAnimations(R.anim.anim_slide_in_right, R.anim.anim_slide_out_left)
                    .replace(R.id.fragment_container, SettingsBaseFragment.class, null, "settings_menu")
                    .commit();
            currentFragment = SETTING_MENU_FRAGMENT;
        }
    }
    private void processMotionLevel(int motionLevel) {
        boolean useProximitySensor = (boolean)SettingsHelper.getValue(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR,
                SettingsHelper.DEFAULT__USE_PROXIMITY_SENSOR);
        if(!useProximitySensor) {
            Logger.e(TAG, "proximity sensor disabled. no reaction to this.");
            return;
        }


        if(motionLevel != 0) { // 80cm
            // screen wake up 용으로 사용한다.
            stopScreenOffTimeout();
            if (LauncherApp.getInstance().isScreenOff()) {
                LauncherApp.getInstance().setScreenOn();
                // set led on after motion detected
                KeyPadHelper.ledOn();
            }
        }
    }
    private void processEmergencyDoor(int status) {
        if( status == 1) {
            //SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, 0);
            Intent intent = new Intent(Lobby2Activity.this, EmergencyAlertActivity.class);
            startActivity(intent);
            // 페이드 인 애니메이션 적용
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        } else {
            Intent intent = new Intent(this, Lobby2Activity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            refreshScreenOffTimer();
        }
    }

    private void stopScreenOffTimeout() {
        refreshScreenOffTimer();
    }
    private void startScreenOffTimeout() {
        refreshScreenOffTimer();
    }
    private void startCardDetectionAutoLock() {
        Logger.d(TAG, "card detection auto lock started");
        cardDetectionLock = true;
        activityHandler.postDelayed(releaseCardDetectionLockRun,
                CARD_DETECTION_LOCK_PERIOD);
    }

    private void releaseCardDetectionLock() {
        Logger.d(TAG, "card detection auto lock released");
        activityHandler.removeCallbacks(releaseCardDetectionLockRun);
        cardDetectionLock = false;
    }
}