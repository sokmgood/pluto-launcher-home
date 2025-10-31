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
package com.pluto.hn.home.commonlib.helper;

import android.annotation.SuppressLint;

import android.content.Context;

import android.content.SharedPreferences;
import android.net.Uri;


import android.provider.Settings;
import android.util.Log;
import android.util.Range;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler;
import androidx.datastore.preferences.core.MutablePreferences;
import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.preferences.core.PreferencesKeys;
import androidx.datastore.preferences.rxjava3.RxPreferenceDataStoreBuilder;
import androidx.datastore.rxjava3.RxDataStore;

import com.pluto.hn.home.LauncherApp;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import org.json.JSONException;
import org.json.JSONObject;
import org.webrtc.PeerConnection;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import io.reactivex.rxjava3.core.Single;
import kotlin.jvm.functions.Function1;

public class SettingsHelper {

    private static final String TAG = SettingsHelper.class.getSimpleName();


    public static final int USAGE_RESIDENTIAL = 0;
    public static final int USAGE_COMMON_PUBLIC = 1;
    public static final int USAGE_PARKING = 2;
    public static final int USAGE_ROOFTOP = 3;

    public static final int IO_OFF = 0;
    public static final boolean IO_NC = false;
    public static final boolean IO_NO = true;

    public static final String PREF_SERVICE_CLASS = "com.pluto.hn.common.service.SettingsService";
    public static final String PREF_CONNECTION_STATUS_CHANGED = TAG + ".CONNECTION_STATUS_CHANGED";
    public static final String PREF_PROPERTY_VALUE_CHANGED = TAG + ".PROPERTY_VALUE_CHANGED";
    public static final String TAG_URI = "uri";
    public static final String TAG_KEY = "key";
    public static final String TAG_VALUE = "value";
    public static final Range<Long> EXPOSURE_RANGE = new Range<>(10000000L, 80000000L);
    public static long calculateExposureTime(int progress) {
        long step = ((EXPOSURE_RANGE.getUpper() - EXPOSURE_RANGE.getLower()) / 100);
        return (step * progress + EXPOSURE_RANGE.getLower());
    }

    public static final int KEY_SOUND_NONE = 0;
    public static final int KEY_SOUND_DEFAULT = 1;
    public static final int KEY_SOUND_VOICE = 2;
    public static final String ADMIN_PASSWORD = "9987";
    public static final String ANDROID_SETTINGS_PWD = "9989";
    public static final String IP_DNS1 = "8.8.8.8";
    public static final String IP_DNS2 = "8.8.4.4";

    public static final String TEST_SIP_SERVER_IP = "125.242.8.15";
    public static final String TEST_SIP_SERVER_PORT = "35060";

    public static final String LOBBY__ACCESS_TOKEN              = "lobby/phone/access_token";
    public static final String PHONE__CALL_TOTAL         = "system/phone/call_count";

    public static final int LOBBY_TYPE_RESIDENTIAL = 0; // 단지서버 프로토콜 기준 = 1
    public static final int LOBBY_TYPE_COMMON = 1; // 단지서버 프로토콜 기준 = 2
    public static final int LOBBY_TYPE_CAR_ACCESS = 2; // 단지서버 프로토콜 기준 = 3
    public static final int LOBBY_TYPE_ROOFTOP = 3; // 단지서버 프로토콜 기준 = 4

    public static final String PHONE__ACCESS_TOKEN           = "lobby/admin/access_token";
    public static final String ADMIN__LOBBY_TYPE                = "lobby/admin/usage/lobby_type";
    public static final String ADMIN__ENABLE_NETWORK            = "lobby/admin/usage/enable_network";
    public static final String ADMIN__ENABLE_BLUETOOTH          = "lobby/admin/usage/enable_bluetooth";
    public static final String ADMIN__ENABLE_QR                 = "lobby/admin/usage/enable_qr";
    public static final String ADMIN__LED_QR         = "lobby/admin/usage/led_qr";
    public static final String ADMIN__MAIN_SCREEN_TIME          = "lobby/admin/main_screen_time";
    public static final boolean DEFAULT__MAIN_SCREEN_TIME       = true;
    public static final String ADMIN__MAIN_SCREEN_WEATHER       = "lobby/admin/main_screen_weather";
    public static final boolean DEFAULT__MAIN_SCREEN_WEATHER    = true;
    public static final String ADMIN__MAIN_SCREEN_ANNOUNCE      = "lobby/admin/main_screen_announce";
    public static final boolean DEFAULT__MAIN_SCREEN_ANNOUNCE   = true;
    public static final String ADMIN__MAIN_SCREEN_PARCEL        = "lobby/admin/main_screen_parcel";
    public static final boolean DEFAULT__MAIN_SCREEN_PARCEL     = true;
    public static final String ADMIN__MAIN_SCREEN_PARKING       = "lobby/admin/main_screen_parking";
    public static final boolean DEFAULT__MAIN_SCREEN_PARKING    = true;
    public static final String ADMIN__MAIN_SCREEN_AD            = "lobby/admin/main_screen_advertise";
    public static final String ADMIN__MAIN_SCREEN_MUTE_MODE     = "lobby/admin/main_screen_mute_mode";
    public static final boolean DEFAULT__MAIN_SCREEN_MUTE_MODE  = true;
    public static final String ADMIN__USE_PROXIMITY_SENSOR      = "lobby/admin/proximity/use_sensor"; // boolean
    public static final boolean DEFAULT__USE_PROXIMITY_SENSOR   = true;
    public static final String ADMIN__USE_DOOR_ID_SENSOR      = "lobby/admin/DOOR_ID/use_door_id_sensor"; // boolean
    public static final boolean DEFAULT__USE_DOOR_ID_SENSOR   = false;

    public static final String ADMIN__USE_AUTOGATE_SENSOR       = "lobby/admin/autogate/use_autogate"; // boolean
    public static final boolean DEFAULT__USE_AUTOGATE_SENSOR   = false;
    public static final String  ADMIN__USE_PASSWORD = "lobby/admin/password/use_password"; // boolean";
    public static final boolean DEFAULT__USE_PASSWORD = false;
    public static final String ADMIN__USE_FIRST_KEY_APPLY       = "lobby/admin/proximity/first_key"; // boolean

    public static final String SYSTEM__PHONE_TYPE               = "lobby/system/phone/type";
    public static final String PHONE__FLAG_UPDATING             = "lobby/phone/flag/updating";
    public static final String PHONE__FLAG_CALLING              = "lobby/phone/flag/calling";

    public static final String TEMP__BUILDING_NUMBER           = "lobby/admin/temp/building";
    public static final String TEMP__ID_DEVICE                 = "lobby/admin/temp/id";

    public static final String ADMIN__COMPLEX_CODE              = "lobby/admin/device/complex";
    public static final String ADMIN__DEVICE_NAME               = "lobby/admin/device/name";
    public static final String ADMIN__BUILDING_NUMBER           = "lobby/admin/device/building";
    public static final String ADMIN__UNIT_NUMBER                 = "lobby/admin/device/unit";
    public static final String ADMIN__FLOOR_NUMBER              = "lobby/admin/device/floor";
    public static final String ADMIN__LINE_NUMBER               = "lobby/admin/device/line";
    public static final String ADMIN__LINE_NUMBER2               = "lobby/admin/device/line2";
    public static final String ADMIN__BLE_ID                   = "lobby/admin/device/ble_id";
    public static final String ADMIN__ID_DEVICE                 = "lobby/admin/device/id";
    public static final String ADMIN__SERIAL_DEVICE             = "lobby/admin/device/serial";
    public static final String ADMIN__PHONE_TYPE                = "lobby/admin/phone_type"            ; // str   'interphone'
    public static final String ADMIN__COMPLEX_SERVER_IP         = "lobby/admin/complex_server_ip"     ;	// str   ""
    public static final String ADMIN__COMPLEX_SERVER_PORT       = "lobby/admin/complex_server_port"   ;	// int   30000

    public static final String ADMIN__SIGNAL_SERVER_IP          = "lobby/admin/signal_server_ip";
    public static final String ADMIN__SIGNAL_SERVER_PORT        = "lobby/admin/signal_server_port";
    public static final String ADMIN__SIP_SERVER_IP             = "lobby/admin/sip_server_ip";
    public static final String ADMIN__SIP_SERVER_PORT           = "lobby/admin/sip_server_port";

    public static final String ADMIN__RESTAPI_SERVER_IP          = "lobby/admin/restapi_server_id";

    public static final String ADMIN__ID_GUARDPHONE             = "lobby/admin/guard_phone_id"        ;	// int   0
    public static final String ADMIN__ID_OFFICEPHONE            = "lobby/admin/office_phone_id"       ;	// int   0
    public static final String ADMIN__IS_STATIC_ADDRESS         = "lobby/admin/network_is_static_address"; //boolean
    public static final String ADMIN__NETWORK_GATEWAY           = "lobby/admin/network_gateway"       ;	// str   ""
    public static final String ADMIN__NETWORK_IPADDRESS         = "lobby/admin/network_ipaddress"     ;	// str   ""
    public static final String ADMIN__NETWORK_MACADDRESS         = "lobby/admin/network_macaddress"     ;	// str   ""
    public static final String ADMIN__NETWORK_NETMASK           = "lobby/admin/network_netmask"       ;	// str   ""
    public static final String ADMIN__SPECIFICATION_PATH        = "lobby/admin/specification_path"    ; // path to the downloaded specification
    public static final String ADMIN__KEY_SOUND                 = "lobby/admin/key_sound"            ;

    public static final String ADMIN__APT_TYPE                  = "lobby/admin/apt_type"              ; // apartment type
    public static final String ADMIN__SW_VERSION                = "lobby/admin/sw_version"            ; //런처 버전
    public static final String ADMIN__FTP_IPADDR                = "lobby/admin/ftp_ip_address"        ; //FTP IPADDR?
    public static final String ADMIN__FTP_PORT                  = "lobby/admin/ftp_port"              ; //PORT 21?
    public static final String ADMIN__FTP_USERNAME              = "lobby/admin/ftp_username"          ; //FTP UR
    public static final String ADMIN__FTP_PASSWORD              = "lobby/admin/ftp_password"          ; //FTP PW
    public static final String ADMIN__SW_FILENAME               = "lobby/admin/sw_filename"           ; //런처 apk 네임
    public static final String ADMIN__SW_DOWNPATH               = "lobby/admin/sw_downpath"           ; //서버의 URL
    public static final String ADMIN__SW_SYSPATH                = "lobby/admin/sw_syspath"            ; //
    public static final String ADMIN__SENSOR_ALERTED            = "lobby/admin/sensor_alerted"        ; // long
    public static final String ADMIN__SCREEN_OFF_TIMEOUT        = "lobby/admin/screen_off_timeout"     ;	// int   15000
    public static final int DEFAULT__SCREEN_OFF_TIMEOUT = 180000;
    public static final String ADMIN__SCREEN_BRIGHTNESS         = "lobby/admin/screen_brightness"       ;	// int
    public static final String ADMIN__SCREEN_BRIGHTNESS_INDEX   = "lobby/admin/screen_brightness_index"       ;	// int
    public static final String ADMIN__SCREEN_OFF_TIMEOUT_INDEX  = "lobby/admin/screen_off_timeout_index"     ;	// int   1
    public static final String ADMIN__CAMERA_WHITE_BALANCE      = "lobby/admin/camera_white_balance"   ;	// int

    public static final String ADMIN__DOOR_OPEN_DURATION        = "lobby/admin/door/open_duration";
    public static final String ADMIN__DOOR_OPEN_PORT_USE        =  "lobby/admin/io_port/door_open_use";
    public static final String ADMIN__DOOR_OPEN_PORT_TYPE       = "lobby/admin/io_port/door_open_type"; // boolean false-n/c true-n/o
    public static final String ADMIN__DOOR_DETECT_PORT_USE      = "lobby/admin/io_port/door_detect_use"; // boolean
    public static final String ADMIN__DOOR_DETECT_PORT_TYPE     = "lobby/admin/io_port/door_detect_type"; // String "nc"/"no"/"off"
    public static final String ADMIN__EXT_DOOR_OPEN_PORT_USE    =  "lobby/admin/io_port/ext_door_open_use"; // boolean
    public static final String ADMIN__EXT_DOOR_OPEN_PORT_TYPE   = "lobby/admin/io_port/ext_door_open_type"; // boolean false-n/c true-n/o

    public static final String ADMIN__SENSOR_ALERTED_SHOW       = "lobby/admin/sensor_alerted_show";
    public static final String ADMIN__EMERGENCY_ALERTED_SHOW    = "lobby/admin/emergency_alerted_show";  // boolean
    public static final String ADMIN__LAST_SW_UPDATED           = "lobby/admin/software_updated_last_time"; // boolean
    public static final String ADMIN__AUTO_SW_UPDATE            = "lobby/admin/auto_update.software"; // boolean

    public static final String ADMIN__RING_MELODY_URI           = "lobby/admin/melody/ring";	// str   ""
    public static final String ADMIN__RING_VOLUME               = "lobby/admin/volume/ring_volume";	// int   5
    public static final String ADMIN__CALL_VOLUME               = "lobby/admin/volume/call_volume";	// int   5
    public static final String ADMIN__ALERT_VOLUME              = "lobby/admin/volume/alert_volume";	// int   5
    public static final String ADMIN__BUTTON_VOLUME             = "lobby/admin/volume/button_volume";	// int
    public static final String ADMIN__ADS_VOLUME               = "lobby/admin/volume/ads_volume";	// int   5//   5

    public static final String ADMIN__PASSWORD_4_LOBBY          = "lobby/admin/password/lobby";
    public static final String ADMIN__PASSWORD_4_OFFICE         = "lobby/admin/password/office";
    public static final String ADMIN__PASSWORD_4_PUBLIC         = "lobby/admin/password/public";

    public static final String ADMIN__SOUND_ANNOUNCE_ON         = "lobby/admin/sound_effect/announce"; //boolean
    public static final String ADMIN__SOUND_PARCEL_ON           = "lobby/admin/sound_effect/parcel"; //boolean
    public static final String ADMIN__SOUND_PARKING_ON          = "lobby/admin/sound_effect/parking"; //boolean
    public static final String ADMIN__SOUND_TOUCH_ON            = "lobby/admin/sound_effect/touch"; //boolean

    public static final String ADMIN__ELEVATOR_CALL_ON_PWD       = "lobby/admin/elevator/call_on_pwd"; // boolean
    public static final String ADMIN__ELEVATOR_CALL_ON_ANS       = "lobby/admin/elevator/call_on_ans"; // boolean
    public static final String ADMIN__ELEVATOR_CALL_ON_BT        = "lobby/admin/elevator/call_on_bt"; // boolean
    public static final String ADMIN__ELEVATOR_CALL_ON_CARD      = "lobby/admin/elevator/call_on_card"; // boolean
    public static final String ADMIN__ELEVATOR_CALL_ON_QR        = "lobby/admin/elevator/call_on_qr"; // boolean
    public static final String ADMIN__ELEVATOR_DELAY_TIME        = "lobby/admin/elevator/call_delay"; // integer

    public static final String ADMIN__MOVEMODE_ON                = "lobby/admin/movemode/movemode_on"; //

    public static final String ADMIN__CALL_MAX_DURATION          = "lobby/admin/call/max_duration"       ;

    public static final String ADMIN__OPT_USE_CAMERA             = "lobby/admin/opt_use_camera"       ; // boolean
    public static final String ADMIN__OPT_GUARD_CAMERA           = "lobby/admin/opt_guard_camera"       ; // boolean
    public static final String ADMIN__OPT_VOICE_MEMO             = "lobby/admin/opt_voice_memo"       ; // boolean
    public static final String ADMIN__OPT_VIDEO_MEMO             = "lobby/admin/opt_video_memo"       ; // boolean

    public static final String ADMIN__BLUETOOTH_STRENGTH         = "lobby/admin/bluetooth_strength";

    public static final String ADMIN__HOME_MODE                  = "lobby/user/current_home_mode"      ; // int   1->indoor, 2->outdoor, 3->sleep @See SecSensorEvent.java
    public static final String ADMIN__HOME_MODE_ARMED            = "lobby/user/home_mode_armed"        ; // boolean (when the home mode is outdoor or sleep and it has been succeeded)
    public static final String ADMIN__OUTMODE_COUNTDOWN          = "lobby/user/out_mode_countdown"     ; // boolean (when the home mode is outdoor or sleep and it has been succeeded)
    public static final String ADMIN__USER_MODE_METHOD            = "lobby/user/user_mode_method"       ; // int (XcpEngine.java - 842)
    public static final String ADMIN__CONFIG_PASSWORD            = "lobby/user/config_password"       ; // str base64
    public static final String ADMIN__LOBBY_PASSWORD             = "lobby/user/lobby_password"     ; // str base64
    public static final String ADMIN__MANAGER_PASSWORD           = "lobby/admin/manager_password"     ; // str base64
    public static final String ADMIN__MANAGER_OLD_PASSWORD             = "lobby/user/manager_old_password"       ; // str base64

    public static final String ADMIN__ELEVATOR_CALL              = "lobby/admin/elevator_call"          ; // boolean 사용자 엘리베이터 요청 있음/없음
    public static final String ADMIN__FIRE_ALARM_INTERACT        = "lobby/admin/fire_alarm_interact"    ; // "0": 없음, "1": 접점방식, "2": 단지서버

    public static final String ADMIN__SEC__ENTER_DELAY_SEC        = "lobby/user/sec.enter_delay_sec"    ;	// int   60
    public static final String ADMIN__SEC__LEAVE_DELAY_SEC        = "lobby/user/sec.leave_delay_sec"    ;	// int   0
    public static final String ADMIN__LOBBY_COMMUNICATION_TYPE   = "lobby/admin/communication_type";
    public static final String DEBUG_CALL_TEST_ON                = "lobby/debug/call_test/on";
    public static final String DEBUG_CALL_TEST_IP                = "lobby/debug/call_test/target_ip";
    public static final String DEBUG_CALL_TEST_NUMBER            = "lobby/debug/call_test/number";
    public static final String DEBUG_CALL_TEST_DURATION          = "lobby/debug/call_test/duration";
    public static final String DEBUG_CALL_TEST_PERIOD            = "lobby/debug/call_test/period";

    public static final String SYSTEM__LOG_LEVEL             = "lobby/system/log_level";

    public static final String ADMIN__LOBBY_APT_NAME            = "lobby/admin/apt_name";
    public static final String ADMIN__LOBBY_APT_CODE            = "lobby/admin/apt_code";
    public static final String ADMIN__LOBBY_PATROLSTATE         = "lobby/admin/patrol/state";
    public static final String ADMIN__LOBBY_PATROLSTATE_MODE   = "lobby/admin/patrol/state_mode";

    public static final String ADMIN__LOBBY_DOOR_OPEN_USE      = "lobby/admin/door/open_use";
    public static final String ADMIN__LOBBY_DOOR_OPEN_TYPE     = "lobby/admin/door/open_type";

    public static final String ADMIN__MAIN_SCREEN_SAVER_TYPE      = "lobby/admin/main/screensaver/type";
    public static final String ADMIN__MAIN_SCREEN_SAVER_URL = "lobby/admin/main/screensaver/url";
    private static SettingsHelper hInstance = null;

    public interface SettingsChangeListener {
        void onSettingsChanged(String key, Object value);
    }

    private static final List<SettingsChangeListener> listeners = new ArrayList<>();

    public static void registerListener(SettingsChangeListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public static void unregisterListener(SettingsChangeListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(String key, Object value) {
        for (SettingsChangeListener listener : listeners) {
            listener.onSettingsChanged(key, value);
        }
    }

    // this is for actual device
    SharedPreferences lobbyPreferences;
    // this is only for emulator
    RxDataStore<Preferences> dataStoreRX;

    public static Uri getContentUri(String key) {
        return Uri.parse(Settings.Global.CONTENT_URI + "/" + key);
    }

    public static String getContentString(String key) {
        return Settings.Global.CONTENT_URI + "/" + key;
    }

    /**
     * Please use getInstance(Context context) instead..
     * @return Instance of Preference
     */
    @Nullable
    public static SettingsHelper getInstance() {
        if(hInstance == null) return null;
        return hInstance;
    }

    @NonNull
    public static SettingsHelper getInstance(Context context) {
        if(hInstance == null) {
            return create(context);
        }
        return hInstance;
    }

    public static SettingsHelper create(Context context) {
        if(hInstance == null) {
            hInstance = new SettingsHelper(context);
        }
        return hInstance;
    }

    private Preferences emptyPreference() {
        Logger.d(TAG, "Preference may corrupted - clear all data");
        removeCorrupted("lobby_settings");
        return null;
    }

    private SettingsHelper(Context context) {
//        if(SystemInfo.isEmulator()) {
//            ReplaceFileCorruptionHandler<Preferences> corruptionHandler = new ReplaceFileCorruptionHandler<>(
//                    e -> emptyPreference());
//            dataStoreRX = new RxPreferenceDataStoreBuilder(context, "lobby_settings")
//                    .setCorruptionHandler(corruptionHandler).build();
//            Logger.d(TAG, "SettingsHelper data store created");
//            lobbyPreferences = context.getSharedPreferences("lobby_settings", Context.MODE_PRIVATE);
//        } else {
        {
            lobbyPreferences = context.getSharedPreferences("lobby_settings", Context.MODE_PRIVATE);
        }
    }

    private void removeCorrupted(String name) {
        Logger.d(TAG, "DIR = " + LauncherApp.getInstance().getFilesDir() + "/datastore/");
        File dir = new File(LauncherApp.getInstance().getFilesDir() + "/datastore/");
        if (dir.exists()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if(file.getName().startsWith(name)) {
                        if(file.delete()) {
                            Logger.d(TAG, "removed corrupted file " + file.getName());
                        } else {
                            Logger.e(TAG, "failed to removed corrupted file " + file.getName());
                        }
                    }
                }
            }
        }
    }


    public Integer getInt(String key, int defaultValue) {
        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<Integer> PREF_KEY = PreferencesKeys.intKey(key);
//                Single<Integer> value = dataStoreRX.data().firstOrError().map(prefs -> prefs.get(PREF_KEY)).onErrorReturnItem(defaultValue);
//                return value.blockingGet();
//            } else {
//                Logger.e(TAG, "dataStoreRX is null");
//            }
            return lobbyPreferences.getInt(key, defaultValue);
        } else {
            return lobbyPreferences.getInt(key, defaultValue);
        }
    }

    public Long getLong(String key, long defaultValue) {
        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<Long> PREF_KEY = PreferencesKeys.longKey(key);
//                Single<Long> value = dataStoreRX.data().firstOrError().map(prefs -> prefs.get(PREF_KEY)).onErrorReturnItem(defaultValue);
//                return value.blockingGet();
//            } else {
//                Logger.e(TAG, "dataStoreRX is null");
//            }
            return lobbyPreferences.getLong(key, defaultValue);
        } else {
            return lobbyPreferences.getLong(key, defaultValue);
        }

    }

    public Boolean getBoolean(String key, boolean defaultValue) {
        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<Boolean> PREF_KEY = PreferencesKeys.booleanKey(key);
//                Single<Boolean> value = dataStoreRX.data().firstOrError().map(prefs -> prefs.get(PREF_KEY)).onErrorReturnItem(defaultValue);
//                return value.blockingGet();
//            } else {
//                Logger.e(TAG, "dataStoreRX is null");
//            }
            return lobbyPreferences.getBoolean(key, defaultValue);
        } else {
            return lobbyPreferences.getBoolean(key, defaultValue);
        }
    }

    public String getString(String key, String defaultValue) {
        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<String> PREF_KEY = PreferencesKeys.stringKey(key);
//                Single<String> value = dataStoreRX.data().firstOrError().map(prefs -> prefs.get(PREF_KEY)).onErrorReturnItem(defaultValue);
//                return value.blockingGet();
//            } else {
//                Logger.e(TAG, "dataStoreRX is null");
//            }
            return lobbyPreferences.getString(key, defaultValue);
        } else {
            try {
                return lobbyPreferences.getString(key, defaultValue);
            } catch (ClassCastException e) {
                Log.e(TAG, e.getMessage(),e);
            }
        }
        return defaultValue;
    }

    public Float getFloat(String key, Float defaultValue) {
        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<Float> PREF_KEY = PreferencesKeys.floatKey(key);
//                Single<Float> value = dataStoreRX.data().firstOrError().map(prefs -> prefs.get(PREF_KEY)).onErrorReturnItem(defaultValue);
//                return value.blockingGet();
//            } else {
//                Logger.e(TAG, "dataStoreRX is null");
//            }
            return lobbyPreferences.getFloat(key, defaultValue);
        } else {
            return lobbyPreferences.getFloat(key, defaultValue);
        }
        //return defaultValue;
    }

    public static List<String> getArray (String key) {

        if (hInstance != null) {
            String tmp = hInstance.getString(key, "");
            if (StringHelper.isEmpty(tmp)) {
                return new ArrayList<String>();
            }
            try {
                JSONObject tmpJson = new JSONObject(tmp);
                ArrayList<String> result = new ArrayList<>();
                for (int i = 0; i < tmpJson.length(); i++) {
                    result.add(tmpJson.getString(String.valueOf(i)));
                }
                return result;
            } catch (JSONException e) {
                Logger.e(TAG, "getArray error", e);
            }
        }
        return new ArrayList<String>();

    }

    @SuppressLint("CheckResult")
    public boolean putInt(String key, int value) {
        if(SystemInfo.isEmulator()) {
            if(lobbyPreferences.edit().putInt(key, value).commit()) {
                notifyListeners(key, value);
                return true;
            }
//            if (dataStoreRX != null) {
//                Preferences.Key<Integer> PREF_KEY = PreferencesKeys.intKey(key);
//                dataStoreRX.updateDataAsync(prefsIn -> {
//                    MutablePreferences mutablePreferences = prefsIn.toMutablePreferences();
//                    mutablePreferences.set(PREF_KEY, value);
//                    return Single.just(mutablePreferences);
//                }).subscribe(
//                    result -> {
//                        notifyListeners(key, value);
//                        Logger.d(TAG,"*** PutInt" + "Successfully updated preference");
//                    },
//                    error -> Logger.e(TAG,"*** PutInt" + "Failed to update preference", error)
//                );
//            }
//            return true; // cannot verify whether RX java write is successful or not
            return true;
        } else {
            if(lobbyPreferences.edit().putInt(key, value).commit()) {
                notifyListeners(key, value);
                return true;
            }
            return false;
        }
    }

    @SuppressLint("CheckResult")
    public boolean putLong(String key, long value) {
//        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<Long> PREF_KEY = PreferencesKeys.longKey(key);
//                dataStoreRX.updateDataAsync(prefsIn -> {
//                    MutablePreferences mutablePreferences = prefsIn.toMutablePreferences();
//                    mutablePreferences.set(PREF_KEY, value);
//                    return Single.just(mutablePreferences);
//                }).subscribe(
//                    result -> {
//                        notifyListeners(key, value);
//                        Logger.d(TAG,"*** PutLong" + "Successfully updated preference");
//                    },
//                    error -> Logger.e(TAG,"*** PutLong" + "Failed to update preference", error)
//                );
//            }
//            return true; // cannot verify whether RX java write is successful or not
//        } else
          {
            if(lobbyPreferences.edit().putLong(key, value).commit()) {
                notifyListeners(key, value);
                return true;
            }
            return false;
        }
    }

    @SuppressLint("CheckResult")
    public boolean putBoolean(String key, boolean value) {
//        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<Boolean> PREF_KEY = PreferencesKeys.booleanKey(key);
//                dataStoreRX.updateDataAsync(prefsIn -> {
//                    MutablePreferences mutablePreferences = prefsIn.toMutablePreferences();
//                    mutablePreferences.set(PREF_KEY, value);
//                    return Single.just(mutablePreferences);
//                }).subscribe(
//                    resultValue -> {
//                        notifyListeners(key, value);
//                        Logger.d(TAG,"*** PutBoolean" + "Successfully updated preference");
//                    },
//                    error -> Logger.e(TAG,"*** PutBoolean" + "Failed to update preference", error)
//                );
//            }
//            return true; // cannot verify whether RX java write is successful or not
//        } else
          {
            if(lobbyPreferences.edit().putBoolean(key, value).commit()) {
                notifyListeners(key, value);
                return true;
            }
            return false;
        }
    }

    @SuppressLint("CheckResult")
    public boolean putString(String key, String value) {
//        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<String> PREF_KEY = PreferencesKeys.stringKey(key);
//                Logger.d(TAG, "*** PutString:" + "Key: " + PREF_KEY);
//                dataStoreRX.updateDataAsync(prefsIn -> {
//                    try {
//                        MutablePreferences mutablePreferences = prefsIn.toMutablePreferences();
//                        String currentValue = mutablePreferences.get(PREF_KEY);
//                        Logger.d(TAG,"*** PutString:" + "Current value: " + (currentValue != null ? currentValue : "null"));
//                        mutablePreferences.set(PREF_KEY, value);
//                        return Single.just(mutablePreferences);
//                    } catch (Exception e) {
//                        Logger.e(TAG,"*** PutString:" + "Error updating preference", e);
//                        return Single.error(e);
//                    }
//                }).subscribe(
//                        result -> {
//                            notifyListeners(key, value);
//                            Logger.d(TAG,"*** PutString" + "Successfully updated preference");
//                        },
//                        error -> Logger.e(TAG,"*** PutString" + "Failed to update preference", error)
//                );
//            }
//            return true; // cannot verify whether RX java write is successful or not
//        } else
           {
            if(lobbyPreferences.edit().putString(key, value).commit()) {
                notifyListeners(key, value);
                return true;
            }
            return false;
        }
    }

    @SuppressLint("CheckResult")
    public boolean putFloat(String key, Float value) {
//        if(SystemInfo.isEmulator()) {
//            if (dataStoreRX != null) {
//                Preferences.Key<Float> PREF_KEY = PreferencesKeys.floatKey(key);
//                dataStoreRX.updateDataAsync(prefsIn -> {
//                    MutablePreferences mutablePreferences = prefsIn.toMutablePreferences();
//                    mutablePreferences.set(PREF_KEY, value);
//                    return Single.just(mutablePreferences);
//                }).subscribe(
//                        result -> {
//                            notifyListeners(key, value);
//                            Logger.d(TAG,"*** PutFloat" + "Successfully updated preference");
//                        },
//                        error -> Logger.e(TAG,"*** PutFloat" + "Failed to update preference", error)
//                );
//            }
//            return true; // cannot verify whether RX java write is successful or not
//        } else {
        {
            return lobbyPreferences.edit().putFloat(key, value).commit();
        }
    }

    public static void putArray(String key, List<String> value) {
        if (hInstance != null) {
            JSONObject tmpJson = new JSONObject();
            try {
                for (int i = 0 ; i < value.size(); i++) {
                    tmpJson.put(String.valueOf(i), value.get(i));
                }
                hInstance.putString(key, tmpJson.toString());
            } catch (JSONException e) {
               Logger.e(TAG, "putArray error", e);
            }
        }
    }

    public static Object getValue(String key, Object defaultValue) {
        if (hInstance != null) {
            try {
                if (defaultValue instanceof Integer) {
                    return hInstance.getInt(key, (int)defaultValue);
                }
                else if (defaultValue instanceof Long) {
                    return hInstance.getLong(key, (long) defaultValue);
                }
                else if (defaultValue instanceof String) {
                    return hInstance.getString(key, (String) defaultValue);
                }
                else if (defaultValue instanceof CharSequence) {
                    return hInstance.getString(key, defaultValue.toString());
                }
                else if (defaultValue instanceof Boolean) {
                    return hInstance.getBoolean(key, (Boolean)defaultValue);
                }
                else if (defaultValue instanceof Float) {
                    return hInstance.getFloat(key, (float) defaultValue);
                }
            } catch (Exception e) {
                if (defaultValue instanceof Integer) {
                    SettingsHelper.setValue(key, (int)defaultValue);
                    return hInstance.getInt(key, (int)defaultValue);
                }
                else if (defaultValue instanceof Long) {
                    SettingsHelper.setValue(key, (long)defaultValue);
                    return hInstance.getLong(key, (long) defaultValue);
                }
                else if (defaultValue instanceof String) {
                    SettingsHelper.setValue(key, (String)defaultValue);
                    return hInstance.getString(key, (String) defaultValue);
                }
                else if (defaultValue instanceof CharSequence) {
                    SettingsHelper.setValue(key, (String)defaultValue);
                    return hInstance.getString(key, defaultValue.toString());
                }
                else if (defaultValue instanceof Boolean) {
                    SettingsHelper.setValue(key, (Boolean)defaultValue);
                    return hInstance.getBoolean(key, (Boolean)defaultValue);
                }
                else if (defaultValue instanceof Float) {
                    SettingsHelper.setValue(key, (float)defaultValue);
                    return hInstance.getFloat(key, (float) defaultValue);
                }
                String stackTrace = Log.getStackTraceString(e);
                Logger.e(TAG, "getValue error:"+e.getMessage(),e);
                Logger.d(TAG, "key error"+ stackTrace);
            }
        }

        return defaultValue;
    }

    public static void setValue(String key, Object value) {
        // 0) 기본 검증
        if (hInstance == null) {
            Logger.e(TAG, "setValue: preference service not created (hInstance == null)");
            return;
        }
        if (key == null || key.isEmpty()) {
            Logger.e(TAG, "setValue: invalid key (null/empty)");
            return;
        }
        if (value == null) {
            Logger.e(TAG, "setValue: value is null (key=" + key + ")");
            return;
        }

        boolean ok = false;
        String type = value.getClass().getSimpleName();

        try {
            // 1) 지원 타입만 명확히 처리 (String/CharSequence는 하나로 합침)
            if (value instanceof Integer) {
                ok = hInstance.putInt(key, (Integer) value);
                type = "Integer";
            } else if (value instanceof Long) {
                ok = hInstance.putLong(key, (Long) value);
                type = "Long";
            } else if (value instanceof Boolean) {
                ok = hInstance.putBoolean(key, (Boolean) value);
                type = "Boolean";
            } else if (value instanceof CharSequence) {
                ok = hInstance.putString(key, value.toString());
                type = "String";
            } else {
                // 2) 미지원 타입: 실패 로깅 (원하면 여기서 toString()으로 저장 시도 가능)
                Logger.e(TAG, "setValue: unsupported type [" + type + "] for key=" + key +
                        " (value=" + safeToString(value) + ")");
                return;
            }

            // 3) 결과 로깅
            if (ok) {
                //Logger.d(TAG, "setValue OK [" + type + "] " + key + "=" + safeToString(value));
            } else {
                Logger.e(TAG, "setValue FAILED [" + type + "] " + key + "=" + safeToString(value));
            }

        } catch (Throwable e) {
            // 4) 예외 로깅(값 출력은 안전 래퍼로)
            Logger.e(TAG, "setValue EXCEPTION key=" + key + ", type=" + type +
                    ", value=" + safeToString(value) + e.getMessage(), e);
            e.printStackTrace();
        }
    }

    // 값 로그 시 toString()에서 또 예외가 나지 않게 방어
    private static String safeToString(Object v) {
        try {
            return String.valueOf(v);
        } catch (Throwable t) {
            return "<toString-error>";
        }
    }

    public static void setValueold(String key, Object value) {
        try {
            if (value instanceof Integer) {
                if(!hInstance.putInt(key, (Integer) value))
                    Logger.e(TAG, "(integer)write failed => " + key + "=" + value);
            }
            else if (value instanceof Long) {
                if(!hInstance.putLong(key, (Long) value)) {
                    Logger.e(TAG, "(long)write failed => " + key + "=" + value);
                }
            }
            else if (value instanceof String) {
                if(!hInstance.putString(key, (String) value)) {
                    Logger.e(TAG, "(string) write failed => " + key + "=" + value);
                }
            }
            else if (value instanceof CharSequence) {
                if(!hInstance.putString(key, ((CharSequence) value).toString())) {
                    Logger.e(TAG, "(char) write failed => " + key + "=" + value);
                }
            }
            else if (value instanceof Boolean) {
                if(!hInstance.putBoolean(key, (Boolean) value)) {
                    Logger.e(TAG, "(boolean)write failed => " + key + "=" + value);
                }
            }
        }
        catch (Exception e) {
            if(hInstance == null) {
                Logger.e(TAG, "preference service not created");
            } else {
                Logger.e(TAG, "wrong type (" + key + "=" + value + ")");
            }
            Logger.e(TAG, "setValue error", e);
        }
    }

    public static void set(String key, Object value) {
        setValue(key, value);
    }

    public static Object get(String key, Object value) {
        return getValue(key, value);
    }
    
    public static String getPhoneType() {
        return (String) getValue(SettingsHelper.SYSTEM__PHONE_TYPE, "lobbyphone");
    }

    public static void savePrimaryPassword(String password) {
        if (!StringHelper.isEmpty(password)) {
            String encrypted = Crypto.encrypt("primary_password", password);
            set(SettingsHelper.ADMIN__CONFIG_PASSWORD, encrypted);
        }
    }

    public static boolean comparePrimaryPassword(String password) {
        if (StringHelper.isEmpty(password))
            return false;
        String encrypted =  Crypto.encrypt("primary_password", password);
        String defaultPassword = Crypto.encrypt("primary_password", "0000");
        String savedPassword = (String)get(SettingsHelper.ADMIN__CONFIG_PASSWORD, defaultPassword);
        return savedPassword.equals(encrypted);
    }


    public static List<String> getAdminKeys() {
        List<String> keys = new ArrayList<>();
        keys.add(PHONE__ACCESS_TOKEN);
        keys.add(ADMIN__LOBBY_APT_NAME);
        keys.add(ADMIN__LOBBY_TYPE);
        keys.add(ADMIN__LOBBY_APT_CODE);
        keys.add(ADMIN__ENABLE_NETWORK);
        keys.add(ADMIN__MAIN_SCREEN_TIME);
        keys.add(ADMIN__MAIN_SCREEN_WEATHER);
        keys.add(ADMIN__MAIN_SCREEN_ANNOUNCE);
        keys.add(ADMIN__MAIN_SCREEN_PARCEL);
        keys.add(ADMIN__MAIN_SCREEN_PARKING);
        keys.add(ADMIN__MAIN_SCREEN_MUTE_MODE);
        keys.add(ADMIN__USE_PROXIMITY_SENSOR);
        keys.add(ADMIN__USE_DOOR_ID_SENSOR);
        keys.add(ADMIN__USE_FIRST_KEY_APPLY);
        keys.add(SYSTEM__PHONE_TYPE);
        keys.add(PHONE__FLAG_UPDATING);
        keys.add(PHONE__FLAG_CALLING);
        keys.add(ADMIN__COMPLEX_CODE);
        keys.add(ADMIN__DEVICE_NAME);
        keys.add(ADMIN__BUILDING_NUMBER);
        keys.add(ADMIN__UNIT_NUMBER);
        keys.add(ADMIN__ID_DEVICE);
        keys.add(ADMIN__LINE_NUMBER);
        keys.add(ADMIN__LINE_NUMBER2);
        keys.add(ADMIN__BLE_ID);
        keys.add(ADMIN__FLOOR_NUMBER);
        keys.add(ADMIN__SERIAL_DEVICE);
        keys.add(ADMIN__PHONE_TYPE);
        keys.add(ADMIN__COMPLEX_SERVER_IP);
        keys.add(ADMIN__COMPLEX_SERVER_PORT);
        keys.add(ADMIN__SIGNAL_SERVER_IP);
        keys.add(ADMIN__SIGNAL_SERVER_PORT);
        keys.add(ADMIN__RESTAPI_SERVER_IP);
        keys.add(ADMIN__ID_GUARDPHONE);
        keys.add(ADMIN__ID_OFFICEPHONE);
        keys.add(ADMIN__IS_STATIC_ADDRESS);
        keys.add(ADMIN__NETWORK_GATEWAY);
        keys.add(ADMIN__NETWORK_IPADDRESS);
        keys.add(ADMIN__NETWORK_MACADDRESS);
        keys.add(ADMIN__NETWORK_NETMASK);
        keys.add(ADMIN__SPECIFICATION_PATH);
        keys.add(ADMIN__KEY_SOUND);
        keys.add(ADMIN__APT_TYPE);
        keys.add(ADMIN__SW_VERSION);
        keys.add(ADMIN__FTP_IPADDR);
        keys.add(ADMIN__FTP_PORT);
        keys.add(ADMIN__FTP_USERNAME);
        keys.add(ADMIN__FTP_PASSWORD);
        keys.add(ADMIN__SW_FILENAME);
        keys.add(ADMIN__SW_DOWNPATH);
        keys.add(ADMIN__SW_SYSPATH);
        keys.add(ADMIN__SENSOR_ALERTED);
        keys.add(ADMIN__SCREEN_OFF_TIMEOUT);
        keys.add(ADMIN__SCREEN_BRIGHTNESS);
        keys.add(ADMIN__SCREEN_BRIGHTNESS_INDEX);
        keys.add(ADMIN__SCREEN_OFF_TIMEOUT_INDEX);
        keys.add(ADMIN__DOOR_OPEN_DURATION);
        keys.add(ADMIN__DOOR_OPEN_PORT_TYPE);
        keys.add(ADMIN__DOOR_DETECT_PORT_USE);
        keys.add(ADMIN__DOOR_DETECT_PORT_TYPE);
        keys.add(ADMIN__SENSOR_ALERTED_SHOW);
        keys.add(ADMIN__EMERGENCY_ALERTED_SHOW);
        keys.add(ADMIN__LAST_SW_UPDATED);
        keys.add(ADMIN__RING_MELODY_URI);
        keys.add(ADMIN__RING_VOLUME);
        keys.add(ADMIN__CALL_VOLUME);
        keys.add(ADMIN__ALERT_VOLUME);
        keys.add(ADMIN__BUTTON_VOLUME);
        keys.add(ADMIN__PASSWORD_4_LOBBY);
        keys.add(ADMIN__PASSWORD_4_OFFICE);
        keys.add(ADMIN__PASSWORD_4_PUBLIC);
        keys.add(ADMIN__SOUND_ANNOUNCE_ON);
        keys.add(ADMIN__SOUND_PARCEL_ON);
        keys.add(ADMIN__SOUND_PARKING_ON);
        keys.add(ADMIN__SOUND_TOUCH_ON);
        keys.add(ADMIN__ELEVATOR_CALL_ON_BT);
        keys.add(ADMIN__ELEVATOR_CALL_ON_PWD);
        keys.add(ADMIN__ELEVATOR_CALL_ON_ANS);
        keys.add(ADMIN__ELEVATOR_CALL_ON_CARD);
        keys.add(ADMIN__ELEVATOR_CALL_ON_QR);
        keys.add(ADMIN__ELEVATOR_DELAY_TIME);
        keys.add(ADMIN__MOVEMODE_ON);
        keys.add(ADMIN__CALL_MAX_DURATION);
        keys.add(ADMIN__OPT_USE_CAMERA);
        keys.add(ADMIN__OPT_GUARD_CAMERA);
        keys.add(ADMIN__OPT_VOICE_MEMO);
        keys.add(ADMIN__OPT_VIDEO_MEMO);
        keys.add(ADMIN__HOME_MODE);
        keys.add(ADMIN__HOME_MODE_ARMED);
        keys.add(ADMIN__OUTMODE_COUNTDOWN);
        keys.add(ADMIN__USER_MODE_METHOD);
        keys.add(ADMIN__CONFIG_PASSWORD);
        keys.add(ADMIN__LOBBY_PASSWORD);
        keys.add(ADMIN__MANAGER_PASSWORD);
        keys.add(ADMIN__MANAGER_OLD_PASSWORD);
        keys.add(ADMIN__FIRE_ALARM_INTERACT);
        keys.add(ADMIN__ELEVATOR_CALL);
        keys.add(ADMIN__SEC__ENTER_DELAY_SEC);
        keys.add(ADMIN__SEC__LEAVE_DELAY_SEC);
        keys.add(ADMIN__ENABLE_QR);
        keys.add(ADMIN__LED_QR);

        keys.add(ADMIN__AUTO_SW_UPDATE);
        keys.add(ADMIN__LOBBY_COMMUNICATION_TYPE);

        keys.add(ADMIN__USE_AUTOGATE_SENSOR);
        keys.add(ADMIN__USE_PASSWORD);

        keys.add(ICESERVER1_IPV4);
        keys.add(ADMIN__LOBBY_PATROLSTATE);
        keys.add(ADMIN__LOBBY_PATROLSTATE_MODE);

        keys.add(ADMIN__MAIN_SCREEN_SAVER_TYPE);
        keys.add(ADMIN__MAIN_SCREEN_SAVER_URL);

        keys.add(ADMIN__LOBBY_DOOR_OPEN_USE);
        keys.add(ADMIN__LOBBY_DOOR_OPEN_TYPE);

        return keys;
    }

    public static void factoryReset(@Nullable Context context) {
//        for(String key : getAdminKeys()) {
//            SettingsHelper.set(key, "");
//        }
        // SettingsHelper 초기화 예시
// 모든 Admin Key의 기본값을 초기화합니다.

        SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_NETWORK, true);
        SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_BLUETOOTH, true);
        SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_QR, true);

        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_TIME, SettingsHelper.DEFAULT__MAIN_SCREEN_TIME);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_WEATHER, SettingsHelper.DEFAULT__MAIN_SCREEN_WEATHER);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_ANNOUNCE, SettingsHelper.DEFAULT__MAIN_SCREEN_ANNOUNCE);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL, SettingsHelper.DEFAULT__MAIN_SCREEN_PARCEL);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARKING, SettingsHelper.DEFAULT__MAIN_SCREEN_PARKING);
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_MUTE_MODE, SettingsHelper.DEFAULT__MAIN_SCREEN_MUTE_MODE);

        SettingsHelper.set(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR, SettingsHelper.DEFAULT__USE_PROXIMITY_SENSOR);
        SettingsHelper.set(SettingsHelper.ADMIN__USE_DOOR_ID_SENSOR, SettingsHelper.DEFAULT__USE_DOOR_ID_SENSOR);
        SettingsHelper.set(SettingsHelper.ADMIN__USE_AUTOGATE_SENSOR, SettingsHelper.DEFAULT__USE_AUTOGATE_SENSOR);
        SettingsHelper.set(SettingsHelper.ADMIN__USE_PASSWORD, SettingsHelper.DEFAULT__USE_PASSWORD);

        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.LOBBY_TYPE_RESIDENTIAL);
        SettingsHelper.set(SettingsHelper.SYSTEM__PHONE_TYPE, SettingsHelper.getPhoneType());
        SettingsHelper.set(SettingsHelper.PHONE__FLAG_UPDATING, false);
        SettingsHelper.set(SettingsHelper.PHONE__FLAG_CALLING, false);

        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT, SettingsHelper.DEFAULT__SCREEN_OFF_TIMEOUT);
        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS, 180);
        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS_INDEX, 3);
        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT_INDEX, 1);

        SettingsHelper.set(SettingsHelper.ADMIN__SENSOR_ALERTED, 0L);
        SettingsHelper.set(SettingsHelper.ADMIN__SENSOR_ALERTED_SHOW, false);
        SettingsHelper.set(SettingsHelper.ADMIN__EMERGENCY_ALERTED_SHOW, false);
        SettingsHelper.set(SettingsHelper.ADMIN__LAST_SW_UPDATED, false);
        SettingsHelper.set(SettingsHelper.ADMIN__AUTO_SW_UPDATE, false);

        SettingsHelper.set(SettingsHelper.ADMIN__RING_MELODY_URI, "");
        SettingsHelper.set(SettingsHelper.ADMIN__RING_VOLUME, 5);
        SettingsHelper.set(SettingsHelper.ADMIN__CALL_VOLUME, 5);
        SettingsHelper.set(SettingsHelper.ADMIN__ALERT_VOLUME, 5);
        SettingsHelper.set(SettingsHelper.ADMIN__BUTTON_VOLUME, 5);
        SettingsHelper.set(SettingsHelper.ADMIN__ADS_VOLUME, 5);

        SettingsHelper.set(SettingsHelper.ADMIN__SOUND_ANNOUNCE_ON, true);
        SettingsHelper.set(SettingsHelper.ADMIN__SOUND_PARCEL_ON, true);
        SettingsHelper.set(SettingsHelper.ADMIN__SOUND_PARKING_ON, true);
        SettingsHelper.set(SettingsHelper.ADMIN__SOUND_TOUCH_ON, true);

        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_PWD, false);
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_ANS, false);
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_BT, false);
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_CARD, false);
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_QR, false);
        SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_DELAY_TIME, 0);

        SettingsHelper.set(SettingsHelper.ADMIN__OPT_USE_CAMERA, false);
        SettingsHelper.set(SettingsHelper.ADMIN__OPT_GUARD_CAMERA, false);
        SettingsHelper.set(SettingsHelper.ADMIN__OPT_VOICE_MEMO, false);
        SettingsHelper.set(SettingsHelper.ADMIN__OPT_VIDEO_MEMO, false);

        SettingsHelper.set(SettingsHelper.ADMIN__USE_FIRST_KEY_APPLY, false);
        SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION, 5);
        SettingsHelper.set(SettingsHelper.ADMIN__DOOR_DETECT_PORT_TYPE, "off");
        SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE, SettingsHelper.IO_NC);
        SettingsHelper.set(SettingsHelper.ADMIN__EXT_DOOR_OPEN_PORT_TYPE, SettingsHelper.IO_NC);

        SettingsHelper.set(SettingsHelper.ADMIN__HOME_MODE, 1);
        SettingsHelper.set(SettingsHelper.ADMIN__HOME_MODE_ARMED, false);
        SettingsHelper.set(SettingsHelper.ADMIN__OUTMODE_COUNTDOWN, false);

        SettingsHelper.set(SettingsHelper.ADMIN__SEC__ENTER_DELAY_SEC, 60);
        SettingsHelper.set(SettingsHelper.ADMIN__SEC__LEAVE_DELAY_SEC, 0);

        SettingsHelper.set(SettingsHelper.ADMIN__IS_STATIC_ADDRESS, false);
        SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_GATEWAY, "");
        SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_IPADDRESS, "");
        SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_MACADDRESS, "");
        SettingsHelper.set(SettingsHelper.ADMIN__NETWORK_NETMASK, "");

        SettingsHelper.set(SettingsHelper.ADMIN__DEVICE_NAME, SettingsHelper.getDeviceString());
        SettingsHelper.set(SettingsHelper.ADMIN__COMPLEX_CODE, "");
        SettingsHelper.set(SettingsHelper.ADMIN__BUILDING_NUMBER, SettingsHelper.DEFAULT_APTBUILDING);
        SettingsHelper.set(SettingsHelper.ADMIN__UNIT_NUMBER, SettingsHelper.DEFAULT_APTUNIT);
        SettingsHelper.set(SettingsHelper.ADMIN__SERIAL_DEVICE, SettingsHelper.DEFAULT_APTSERIAL);
        SettingsHelper.set(SettingsHelper.ADMIN__COMPLEX_SERVER_IP, "");
        SettingsHelper.set(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT, "30000");
        SettingsHelper.set(SettingsHelper.ADMIN__SIGNAL_SERVER_IP, SettingsHelper.WSSERVER);
        SettingsHelper.set(SettingsHelper.ADMIN__SIGNAL_SERVER_PORT, "28088");
        SettingsHelper.set(SettingsHelper.ADMIN__RESTAPI_SERVER_IP, SettingsHelper.WEBSERVER);

        SettingsHelper.set(SettingsHelper.ADMIN__APT_TYPE, "");
        SettingsHelper.set(SettingsHelper.ADMIN__FTP_IPADDR, "");
        SettingsHelper.set(SettingsHelper.ADMIN__FTP_PORT, "21");
        SettingsHelper.set(SettingsHelper.ADMIN__FTP_USERNAME, "");
        SettingsHelper.set(SettingsHelper.ADMIN__FTP_PASSWORD, "");
        SettingsHelper.set(SettingsHelper.ADMIN__SW_FILENAME, "");
        SettingsHelper.set(SettingsHelper.ADMIN__SW_DOWNPATH, "");
        SettingsHelper.set(SettingsHelper.ADMIN__SW_SYSPATH, "");
        SettingsHelper.set(SettingsHelper.ADMIN__SW_VERSION, "");

        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_APT_NAME, SettingsHelper.DEFAULT_APTNAME);
        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_APT_CODE, SettingsHelper.DEFAULT_APTCODE);
        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_COMMUNICATION_TYPE, "");
        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_USE, false);
        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_TYPE, "password");

        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_SAVER_TYPE, "");
        SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_SAVER_URL, "");

    }

    public static final boolean USE_TEST_SERVER = false;
    public static final String updateServer = "20.39.198.22";
    public static final String updatePort = "22";
    public static final String updateUser = "ftplobby";
    public static final String updatePwd = "!@devlobby";
    public static final String updatePath = "update/packages";
    public static final String updateFile = "package.conf";
    public static final String WEBSERVER = "https://gayosmarthome.bluen.co.kr";
    public static final String WSSERVER = "wss://smarthomesignalserver.bluen.co.kr:28088";
    public static final String WSSERVER_EVT = "wss://smarthomesignalserver.bluen.co.kr:28089";
    public static final String DEFAULT_APTNAME = "아름다운 아파트";
    public static final String DEFAULT_APTCODE = "0004";
    public static final String DEFAULT_APTBUILDING = "101";
    public static final String DEFAULT_APTUNIT = "1";
    public static final String DEFAULT_APTSERIAL = "";
    public static final String DEFAULT_APTTOKEN = "";


    public static final String TEST_WEBSERVER = "http://sjsoft.shop:28088";
    public static final String TEST_WSSERVER = "ws://sjsoft.shop:28088";

    public static final String ICESERVER1_IPV4 = "20.39.198.22:28092"; //"52.141.27.186:28092"; //"20.214.83.45:28092";
    public static final String ICESERVER1_IPV6 = "[fe80::222:48ff:fef6:fd0c]:28092"; //"[fe80::222:48ff:fecc:74d2]:28092";
    public static final String ICESERVER1_USER = "jejezz";
    public static final String ICESERVER1_PWD = "pluto";

    public static final String ICESERVER2_IPV4 = "14.35.204.28:28092"; //"20.214.83.45:28092";
    public static final String ICESERVER2_USER = "jejezz";
    public static final String ICESERVER2_PWD = "trustno1";


    public static final String TEST_ICESERVER_IPV4 = "192.168.219.200:28092";
    public static final String TEST_ICESERVER_IPV6 = "[fe80::2e44:b281:238f:fd12]:28092";

    public static final String PREF = "rtc_phone_pref";
    public static final String ACTION_CALL_CLIENT_INFO = "FOREGROUND_RTC_CALL_CLIENT_INFO";

    private static final List<String> stunServerList = new ArrayList<String>() {{
        add("stun:stun.l.google.com:19302");
        add("stun:" + ICESERVER1_IPV4);
        add("stun:" + ICESERVER2_IPV4);
    }};


    private static final List<String> turnServerList1 = new ArrayList<String>() {{
        add("turn:"+ ICESERVER1_IPV4 + "?transport=udp");
        add("turn:"+ ICESERVER1_IPV4 + "?transport=tcp");
    }};

    private static final List<String> turnServerList2 = new ArrayList<String>() {{
        add("turn:"+ ICESERVER2_IPV4 + "?transport=udp");
        add("turn:"+ ICESERVER2_IPV4 + "?transport=tcp");
    }};

    private static final List<String> testTurnServerList = new ArrayList<String>() {{
        add("turn:"+ TEST_ICESERVER_IPV4 + "?transport=udp");
        add("turn:"+ TEST_ICESERVER_IPV6 + "?transport=udp");
        add("turn:"+ TEST_ICESERVER_IPV4 + "?transport=tcp");
        add("turn:"+ TEST_ICESERVER_IPV6 + "?transport=tcp");
        add("stun:"+ TEST_ICESERVER_IPV4);
        add("stun:"+ TEST_ICESERVER_IPV6);
    }};

    private static final List<PeerConnection.IceServer> iceServers = new ArrayList<>() {{
        add(PeerConnection.IceServer.builder(stunServerList)
                .createIceServer());
        add(PeerConnection.IceServer.builder(turnServerList1)
                .setUsername(ICESERVER1_USER)
                .setPassword(ICESERVER1_PWD)
                .createIceServer());
        add(PeerConnection.IceServer.builder(turnServerList2)
                .setUsername(ICESERVER2_USER)
                .setPassword(ICESERVER2_PWD)
                .createIceServer());
    }};

    private static final List<PeerConnection.IceServer> testIceServers = new ArrayList<>() {{
        add(PeerConnection.IceServer.builder(testTurnServerList)
                .setUsername(ICESERVER1_USER)
                .setPassword(ICESERVER1_PWD)
                .createIceServer());
    }};

    public static List<PeerConnection.IceServer> getIceServerList() {
        return (USE_TEST_SERVER ? testIceServers : iceServers);
    }

    public static String getWebsocketServer() {
        String signalSeverIp = (String)SettingsHelper.get(SettingsHelper.ADMIN__SIGNAL_SERVER_IP,SettingsHelper.WSSERVER);
        return USE_TEST_SERVER ?
                TEST_WSSERVER: signalSeverIp;
    }

    public static String getRestFulServerURL() {
        String restServerIp = (String)SettingsHelper.get(SettingsHelper.ADMIN__RESTAPI_SERVER_IP,SettingsHelper.WEBSERVER);
        return restServerIp ;
    }

    public static String getRegisterURL() {
        return USE_TEST_SERVER ?
                TEST_WEBSERVER + "/register/mobile" :
                WEBSERVER + "/register/mobile";
    }

    public static String getUserAgent(String server) {
        String dong = (String)SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER, "101");
        String ho =(String)SettingsHelper.get(SettingsHelper.ADMIN__UNIT_NUMBER, "9001");
        String code = (String)SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,"0000");
        if(dong.isEmpty() || ho.isEmpty())
            return "rtc:" + "101B1502U" + "@" + server;
        else
            return "rtc:" + dong + "B" + ho + "U:" + code+"@" +server;
    }

    public static String getDeviceString() {
        return "lobby";
    }
}

