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

import android.content.Context;
import android.net.DhcpInfo;
import android.net.wifi.WifiManager;
import android.util.Log;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkError;
import com.android.volley.NoConnectionError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.pluto.hn.home.commonlib.utils.IpConfigure;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

public class RestFulApiRequestHelper {

    private static final String TAG = RestFulApiRequestHelper.class.getSimpleName();
    Context context;
    FragmentManager fm;
    private static RestFulApiRequestHelper hInstance = null;
    /**
     * Please use getInstance(Context context) instead..
     * @return Instance of Preference
     */
    @Nullable
    public static RestFulApiRequestHelper getInstance() {
        if(hInstance == null) return null;
        return hInstance;
    }

    @NonNull
    public static RestFulApiRequestHelper getInstance(Context context) {
        if(hInstance == null) {
            return create(context);
        }
        return hInstance;
    }

    public static RestFulApiRequestHelper create(Context context) {
        if(hInstance == null) {
            hInstance = new RestFulApiRequestHelper(context);
        }
        return hInstance;
    }

    public void sendEntranceHistory(String nDong, String nHo, String pwd, String type, String res) throws JSONException {
        JSONObject jsonObject = new JSONObject();

        try {
            jsonObject.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonObject.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonObject.put("builDong",nDong);
            jsonObject.put("builHo",nHo);
            jsonObject.put("authenticate",res);

            String urlPath = "";
            /*
            출입 방식(
BT - 블루투스
 "inType" : "1"
 "passWord" " ""

lobby RF - 로비폰 카드 인식
 "inType" : "2"
 "passWord" " "카드번호"

lobby pwd - 공용 비밀번호
 "inType" : "3"
 "passWord" " "사용한 비밀번호"

lobby resi pwd - 입주자 세대 비밀번호
 "inType" : "4"
 "passWord" " "사용한 비밀번호"

Qr - QR코드 인식
 "inType" : "5"

 "passWord" Qr번호라던지 기타값 없은 =""

call - Gayo APP(세대호출)
 "inType" : "6"
 "passWord" " ""

ARS - 순찰)
 "inType" : "7"
 "passWord" " ""
             */
            switch (type) {
                case "ble":
                    jsonObject.put("inType","1");
                    jsonObject.put("passWord", pwd);
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;
                case "card":
                    jsonObject.put("inType","2");
                    jsonObject.put("passWord", pwd);
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;
                case "p_password":
                    jsonObject.put("inType","3");
                    jsonObject.put("passWord", pwd);
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;
                case "password":
                    jsonObject.put("inType","4");
                    jsonObject.put("passWord", pwd);
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;
                case "qr":
                case "qr1":
                case "qr2":
                    jsonObject.put("inType","5");
                    jsonObject.put("passWord", pwd);
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;
                case "call":
                    jsonObject.put("inType","6");
                    jsonObject.put("passWord","call");
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;
                case "ars":
                    jsonObject.put("inType","7");
                    jsonObject.put("passWord", pwd);
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;
                case "patrol":
                    jsonObject.put("inType","8");
                    jsonObject.put("passWord", pwd);
                    urlPath = "/lobbyphone/lobby/entrance";
                    break;

            }
            // Instantiate the RequestQueue.
            //RequestQueue queue = Volley.newRequestQueue(activity);
            //private void callVolley(String registApi, JSONObject jsonObject,
            //        String urlPath, OnApiCallResponseListener callbackResponseListener,
            //        OnApiCallResultListener callbackListener)
            callVolley( "update","entrance",jsonObject, SettingsHelper.getRestFulServerURL() + urlPath, callbackResponseListener,callbackListener);
            /*
            SingletonRequestQueue queue = SingletonRequestQueue.getInstance(context.getApplicationContext());
            Log.d(TAG, "trying to connect to " + SettingsHelper.getRestFulServerURL() + urlPath);
            JSONObject finalJsonObject = jsonObject;
            JsonObjectRequest jsonRequest = new JsonObjectRequest(Request.Method.POST,
                    SettingsHelper.getRestFulServerURL() + urlPath,
                    finalJsonObject,
                    new Response.Listener<JSONObject>() {
                        @Override
                        public void onResponse(JSONObject response) {
                            Log.d(TAG, "response = " + response);
                            parseRtcServerResponseUpdate(response,type );
                        }
                    },
                    new Response.ErrorListener() {
                        @Override
                        public void onErrorResponse(VolleyError error) {
                            // TODO: Handle error
                            try {
                                //Log.e("TAG", String.valueOf(error.networkResponse.statusCode));
                                Log.e(TAG, "error:" + error.getMessage(), error);
                                JSONObject json = new JSONObject();
                                json.put("result","false");
                                json.put("reason","api error");
                                callbackListener.onApiCalled(json);
                            }catch(Exception ex) {
                                Log.e(TAG, "error:" + ex.getMessage(), ex);
                            }

                        }
                    }
            ) {
                public Map<String, String> getHeaders() throws AuthFailureError {
                    Map<String, String> header = new HashMap<>();
                    header.put("Content-Type", "application/json");
                    header.put("Host", "gayo-smarthome-swapslot.azurewebsites.net");
                    header.put("Content-Length", String.valueOf(finalJsonObject.toString().getBytes().length));

                    if (SystemInfo.isEmulator()) {
                        WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
                        DhcpInfo d = wifiManager.getDhcpInfo();
                        header.put("MacAddr", EthernetHelper.getHardwareAddress());
                        header.put("IPAddr", StringHelper.intToIpAddress(d.ipAddress));
//                        header.put("IPAddr","192.168.0.203");
//                        header.put("MacAddr","00-00-00-00");
                        header.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE).toString());
                        header.put("serialode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL).toString());
                        header.put("Authorization", SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, SettingsHelper.DEFAULT_APTTOKEN).toString());
                    } else {
                        IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(context);
                        header.put("MacAddr", EthernetHelper.getHardwareAddress());
                        header.put("IPAddr", ipConfigure.ipAddress);
//                        header.put("IPAddr","192.168.0.203");
//                        header.put("MacAddr","00-00-00-00");
                        header.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE).toString());
                        header.put("serialcode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL).toString());
                        header.put("Authorization", SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, SettingsHelper.DEFAULT_APTSERIAL).toString());
                    }
                    return header;
                }

            };

            Log.d(TAG, "body=" + new String(jsonRequest.getBody()));
            Log.d(TAG, "header" + new String(String.valueOf(jsonRequest.getHeaders())));
            queue.addToRequestQueue(jsonRequest);

             */
            //queue.add(jsonRequest);
        } catch (Exception e) {
            Log.e(TAG, "veolley-error:" + e.getMessage(), e);
            JSONObject json = new JSONObject();
            json.put("result","false");
            json.put("reason","volley error");
            //callbackListener.onApiCalled(json);
        }
    }

    public void sendAlarm(String nDong, String alarm, String version, String type) throws JSONException {
        JSONObject jsonObject = new JSONObject();

        try {
            jsonObject.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonObject.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonObject.put("builDong",SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,SettingsHelper.ADMIN__BUILDING_NUMBER));

            String urlPath = "";
            if (type.equals("bleModule")) {
                jsonObject.put("version", version);
                jsonObject.put("alarm", alarm);
                urlPath = "/lobbyphone/lobby/module/alarm";
            }

            callVolley( "update",type, jsonObject, SettingsHelper.getRestFulServerURL() + urlPath, callbackResponseListener,callbackListener);

        } catch (Exception e) {
            Log.e(TAG, "veolley-error:" + e.getMessage(), e);
            JSONObject json = new JSONObject();
            json.put("result","false");
            json.put("reason","volley error");
            //callbackListener.onApiCalled(json);
        }
    }
    public interface OnApiCallResultListener {
        void onApiCalled(JSONObject res);
    }

    public interface OnApiCallResponseListener {
        void onApiResponsed(JSONObject res );
    }
    private OnApiCallResultListener callbackListener;
    private OnApiCallResponseListener callbackResponseListener;
    public final String REQ_FAILED = "RequestFailed";
    public final String SETTINGS_NETWORK =  "/lobbyphone/device/network/";
    public final String SETTINGS_TOKEN = "/lobbyphone/device/CreateJwtTokenString";
    public final String SETTINGS_SOUND =  "/lobbyphone/device/setting/sound/";
    public final String SETTINGS_USAGE =  "/lobbyphone/device/setting/usage/";


    public final String SETTINGS_SCREEN =  "/lobbyphone/device/setting/ui/";
    public final String SETTINGS_IO_CONFIG =  "/lobbyphone/device/setting/IO/";

    public final String SETTINGS_MOTION_SENSOR = "/lobbyphone/device/setting/prox/";
    public final String SETTINGS_SLEEP_TIME =  "/lobbyphone/device/setting/sleep/";
    public final String SETTINGS_EV_CALL =  "/lobbyphone/device/setting/elv/";
    public final String SETTINGS_BLE_RFPOWER =  "/lobbyphone/device/setting/btd/";
    public final String SETTINGS_DOOR_OPEN =  "/lobbyphone/device/setting/gate/timer/";

    public final String SETTINGS_QRSCANNER =  "/lobbyphone/device/setting/qr/scan/";
    public final String SETTINGS_CAMERA_LIGHT =  "/lobbyphone/device/setting/cam/";

    public final String SETTINGS_DELIVERY_EVENT =  "/lobbyphone/device/deli/";
    public final String SETTINGS_MOVEMODE =  "/lobbyphone/device/moving/";
    public final String SETTINGS_WEATHER = "/device/wt/";
    public final String SETTINGS_PASSWORD_MASTER =  "/lobbyphone/device/admin/p/update"; //관리자마스터
    public final String SETTINGS_PASSWORD_MANAGER =  "/lobbyphone/device/mana/p/"; //관리자(설치자)
    public final String SETTINGS_PASSWORD_COMMON =  "/lobbyphone/mainent/update/password"; //공용비번
    public final String SETTINGS_DOOROPEN_USAGE = "/lobbyphone/device/setting/dooropenusage/update";

    public RestFulApiRequestHelper(Context context, OnApiCallResultListener callbackListener) {
        this.context = context;
        this.callbackListener = callbackListener;
    }
    public RestFulApiRequestHelper(Context context, OnApiCallResponseListener callbackListener) {
        this.context = context;
        this.callbackResponseListener = callbackListener;
    }
    public RestFulApiRequestHelper(Context context ){
        this.context = context;
    }
    public RestFulApiRequestHelper(Context context, FragmentManager fm) {
        this.context = context;
        this.fm = fm;
    }

    public void setOnResultListener(OnApiCallResultListener listener) {
        this.callbackListener = listener;
    }
    public void setOnResponseListener(OnApiCallResponseListener listener) {
        this.callbackResponseListener = listener;
    }

    public void sendRegistrationInfoToServer(String registApi, RestFulApiRequestHelper.OnApiCallResultListener callbackListener) {
        sendRegistrationInfoToServer(true, null, registApi, callbackListener);
    }
    public void sendRegistrationInfoToServer(String registApi, JSONObject jObject, RestFulApiRequestHelper.OnApiCallResultListener callbackListener) {
        sendRegistrationInfoToServer(true, jObject, registApi, callbackListener);
    }

    public void sendRegistrationInfoDisk(String registApi, JSONObject jObject, RestFulApiRequestHelper.OnApiCallResultListener callbackListener) {
        sendRegistrationInfoToServer(false, jObject, registApi, callbackListener);
    }
    public void sendRegistrationInfoDisk(String registApi,  RestFulApiRequestHelper.OnApiCallResultListener callbackListener) {
        sendRegistrationInfoToServer(false, null, registApi, callbackListener);
    }

    public void sendRegistrationInfoToServer(Boolean isNetwork, JSONObject jObject, String registApi, RestFulApiRequestHelper.OnApiCallResultListener callbackListener) {

        this.callbackListener = callbackListener;
        JSONObject jResult = new JSONObject();
        if (context == null) {
            try {
                jResult.put("result", "false");
                jResult.put("reason", "context is null");

                callbackListener.onApiCalled(jResult);
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
            return;
        }

        JSONObject jsonObject = null;
        String urlPath = "";
        switch (registApi) {
            case "login":
                jsonObject = getLoginParams();
                urlPath = SETTINGS_TOKEN;
                break;
            case "network":
                jsonObject = getNetworkParams();
                urlPath = SETTINGS_NETWORK + "update";
                break;
            case "usage":
                jsonObject = getUsageParams();
                urlPath = SETTINGS_USAGE + "update";
                break;
            case "sound":
                jsonObject = getSoundParams();
                urlPath = SETTINGS_SOUND + "update";
                break;
            case "screen":
                jsonObject = getScreenParams();
                urlPath = SETTINGS_SCREEN + "update";
                break;
            case "ioConfig":
                jsonObject = getioConfigParams();
                urlPath = SETTINGS_IO_CONFIG + "update";
                break;
            case "sleep":
                jsonObject = getSleepParams();
                urlPath = SETTINGS_SLEEP_TIME + "update";
                break;
            case "motionSensor":
                jsonObject = getMotionSensorParams();
                urlPath = SETTINGS_MOTION_SENSOR + "update";
                break;
            case "elevator":
                jsonObject = getElevatorParams();
                urlPath = SETTINGS_EV_CALL + "update";
                break;
            case "bluetooth":
                jsonObject = jObject;
                urlPath = SETTINGS_BLE_RFPOWER + "update";
                break;
            case "qrscanner":
                jsonObject = getQrscannerParams();
                urlPath = SETTINGS_SCREEN + "update";
                break;
            case "door_open_time":
                jsonObject = getDoorOpenTimeParams();
                urlPath = SETTINGS_DOOR_OPEN + "update";
                break;
            case "carmera":
                jsonObject = getCameraParams();
                urlPath = SETTINGS_CAMERA_LIGHT + "update";
                break;
            case "delivery":
                jsonObject = getDeliverParams();
                urlPath = SETTINGS_DELIVERY_EVENT + "update";
                break;
            case "movemode":
                jsonObject = getMoveModeParams();
                urlPath = SETTINGS_MOVEMODE + "update";
                break;
            case "masterPwd":
                jsonObject = getMasterPwdParams();
                urlPath = SETTINGS_PASSWORD_MASTER;
                break;
            case "managerPwd":
                jsonObject = getManagerPwdParams();
                urlPath = SETTINGS_PASSWORD_MANAGER + "update";
                break;
            case "commonPwd":
                jsonObject = getCommonPwdParams();
                urlPath = SETTINGS_PASSWORD_COMMON;
                break;
            case "roof_top":
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_ROOFTOP);
                break;
            case "lastversion":
                jsonObject = getLastVersionParams();
                break;
            case "cardinfo":
                jsonObject = getCardInfoParams();
                break;
            case "dooropen_usage":
                jsonObject = getDoorOpenUsageParams();
                urlPath = SETTINGS_DOOROPEN_USAGE;
                break;
        }
        if (jsonObject == null)
            return;

        //disk save
        String fileName = registApi + ".txt";
        StorageHelper.writeConfigToStorage(fileName, jsonObject.toString());

        if( !isNetwork) {
            try {
                jResult.put("result", "true");
                callbackListener.onApiCalled(jResult);
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }

            return;
        }
        callVolley( "update",registApi,jsonObject, SettingsHelper.getRestFulServerURL() + urlPath, callbackResponseListener,callbackListener);

        /**
        try {
            // Instantiate the RequestQueue.
            //RequestQueue queue = Volley.newRequestQueue(activity);
            SingletonRequestQueue queue = SingletonRequestQueue.getInstance(context.getApplicationContext());
            Log.d(TAG, "trying to connect to " + SettingsHelper.getRestFulServerURL() + urlPath);
            JSONObject finalJsonObject = jsonObject;

            JsonObjectRequest jsonRequest = new JsonObjectRequest(Request.Method.POST,
                    SettingsHelper.getRestFulServerURL() + urlPath,
                    finalJsonObject,
                    new Response.Listener<JSONObject>() {
                        @Override
                        public void onResponse(JSONObject response) {
                            Log.d(TAG, "response = " + response);

                            String result = response.optString("result");
                            String message = response.optString("message");
                            Log.d(TAG, "sendRegistrationInfoToServer result -" + result);
                            JSONObject jResult = new JSONObject();
                            if ( result.startsWith("E")) {
                                try {
                                    jResult.put("result", "false");
                                    jResult.put("reason", "parse error");
                                    if(callbackListener != null)
                                        callbackListener.onApiCalled(jResult);
                                } catch (JSONException e) {
                                    throw new RuntimeException(e);
                                }
                            } else {
                                try {
                                    jResult.put("result", "true");
                                    if(callbackListener != null)
                                        callbackListener.onApiCalled(jResult);
                                } catch (JSONException e) {
                                    throw new RuntimeException(e);
                                }
                            }
                        }
                    },
                    new Response.ErrorListener() {
                        @Override
                        public void onErrorResponse(VolleyError error) {
                            // TODO: Handle error
                            try {
                                //Log.e("TAG", String.valueOf(error.networkResponse.statusCode));
                                Log.e(TAG, "error:" + error.getMessage(), error);
                                jResult.put("result","false");
                                jResult.put("reason","api error");
                                callbackListener.onApiCalled(jResult);
                            }catch(Exception ex) {
                                Log.e(TAG, "error:" + ex.getMessage(), ex);
                            }

                        }
                    }
            ) {
                public Map<String, String> getHeaders() throws AuthFailureError {
                    Map<String, String> header = new HashMap<>();
                    header.put("Content-Type", "application/json");
                    header.put("Host", "gayosmarthome.bluen.co.kr");
                    header.put("Content-Length", String.valueOf(finalJsonObject.toString().getBytes().length));

                    if (SystemInfo.isEmulator()) {
                        WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
                        DhcpInfo d = wifiManager.getDhcpInfo();
//                        header.put("MacAddr", "00-00-00-00");
//                        header.put("IPAddr", "192.168.0.203");
                        header.put("MacAddr", EthernetHelper.getHardwareAddress());
                        header.put("IPAddr", StringHelper.intToIpAddress(d.ipAddress));
                        header.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE).toString());

                        header.put("serialcode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL).toString());
                    } else {
                        IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(context);
                        header.put("MacAddr", EthernetHelper.getHardwareAddress());
                        header.put("IPAddr", ipConfigure.ipAddress);
//                        header.put("MacAddr", "00-00-00-00");
//                        header.put("IPAddr", "192.168.0.203");
                        header.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE).toString());
                        header.put("serialcode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL).toString());
                    }

                    if(!registApi.equals("login")) {

                        //header.put("Authorization", SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, "").toString());
                        header.put("Authorization", "Bearer " + "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzZXJpYWxDb2RlIjoic3RyaW5nIiwic2lkIjoiNDY0MzU0Y2Y1ZjhmNDNkOGE4OWVjNjNjZTc3MGFmNzUiLCJleHAiOjI1MzQwMjI2ODQwMCwiaXNzIjoiQmx1ZW4iLCJhdWQiOiJHYXlvU3RhckhvbWUifQ.6Run9xsFA_iA9ecGMtx8-AxbRRg4JiYlpQzEuYwUdrk");
                    }
                    return header;
                }

            };

            Log.d(TAG, "body=" + new String(jsonRequest.getBody()));
            Log.d(TAG, "header" + new String(String.valueOf(jsonRequest.getHeaders())));
            queue.addToRequestQueue(jsonRequest);
            //queue.add(jsonRequest);
        } catch (Exception e) {
            Log.e(TAG, "velley-error:" + e.getMessage(), e);
            try {
                jResult.put("result", "false");
                jResult.put("reason", "velley-error:");
                callbackListener.onApiCalled(jResult);
            } catch (JSONException ex) {
                throw new RuntimeException(ex);
            }

        }
             */
    }

    private JSONObject getDoorOpenUsageParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            if( (boolean) SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_USE,false)) {
                jsonParams.put("doorOpenUsage", "O");
            } else {
                jsonParams.put("doorOpenUsage", "X");
            }
            jsonParams.put("doorOpenType", SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_TYPE,"detect"));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }
        return jsonParams;
    }
    private JSONObject getDoorOpenUsageInfo() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }
        return jsonParams;
    }
    private JSONObject getCardInfoParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }
        return jsonParams;
    }

    private JSONObject getLastVersionParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getCommonPwdParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("gatePassword", SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_PASSWORD,""));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getManagerPwdParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("oldSettingPassword", SettingsHelper.get(SettingsHelper.ADMIN__MANAGER_OLD_PASSWORD,""));
            jsonParams.put("settingPassword", SettingsHelper.get(SettingsHelper.ADMIN__MANAGER_PASSWORD,""));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getMasterPwdParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("oldMasterPassword", "9986");
            jsonParams.put("masterPassword", "9987");

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    public void getRegistrationInfoAllToServer() {
        getRegistrationInfoToServer("aptName");
        getRegistrationInfoToServer("usage");
        getRegistrationInfoToServer("sound");
        getRegistrationInfoToServer("screen");
        getRegistrationInfoToServer("ioConfig");
        getRegistrationInfoToServer("motionSensor");
        getRegistrationInfoToServer("elevator");
        getRegistrationInfoToServer("bluetooth");
        //getRegistrationInfoToServer("qrscanner");
        getRegistrationInfoToServer("door_open_time");
        //getRegistrationInfoToServer("delivery");
        getRegistrationInfoToServer("movemode");
        getRegistrationInfoToServer("dooropen_usage");
    }
    public void getInformationFromServer(String api,JSONObject obj) {
        if(context == null) {
            try {
                JSONObject jResult = new JSONObject();
                jResult.put("result", "false");
                jResult.put("reason", "context is null");
                if (callbackListener != null) callbackListener.onApiCalled(jResult);
                if (callbackResponseListener != null ) callbackResponseListener.onApiResponsed(jResult);
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        JSONObject jsonObject = getBodyHeaders();
        String urlPath = "";

        if (api.equals("qr")) {
            try {
                jsonObject.put("TicketId", obj.optString("qr"));
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
            urlPath = "/lobbyphone/resident/qr/valid";
        }

        CustomJsonRequest jsonRequest = null;
        callVolley("select",api,jsonObject,SettingsHelper.getRestFulServerURL() + urlPath,callbackResponseListener, callbackListener);
//        try {
//            // Instantiate the RequestQueue.
//            //RequestQueue queue = Volley.newRequestQueue(activity);
//            SingletonRequestQueue queue = SingletonRequestQueue.getInstance(context.getApplicationContext());
//            Log.d(TAG, "trying to connect to " + SettingsHelper.getRestFulServerURL()+ urlPath);
//             jsonRequest = new CustomJsonRequest(Request.Method.POST,
//                    SettingsHelper.getRestFulServerURL()+ urlPath,
//                    jsonObject,
//                    new Response.Listener<JSONObject>() {
//                        @Override
//                        public void onResponse(JSONObject response) {
//
//                            Log.d(TAG, "response1 = " + response);
//                            if (api.equals("qr") ) {
//                                if (callbackResponseListener != null) {
//                                    try {
//                                        response.put("api",api);
//                                        response.put("dong", obj.optString("dong"));
//                                        response.put("ho",obj.optString("ho"));
//                                    } catch (JSONException e) {
//                                        throw new RuntimeException(e);
//                                    }
//                                    callbackResponseListener.onApiResponsed(response);
//                                }
//                            }
//                        }
//                    },
//                    new Response.ErrorListener() {
//                        @Override
//                        public void onErrorResponse(VolleyError error) {
//                            // TODO: Handle error
//                            Log.e(TAG, "error - " + error.toString());
//
//                            jsonRequest
//
//                            assert jsonRequest != null;
//                            OfflineQueue.getInstance().enqueue(
//                                    "POST",
//                                    urlPath,
//                                    jsonRequest.getHeaders(),
//                                    jsonRequest.getBody(), 5);
//
//
//                            if (api.equals("qr")) {
//                                JSONObject jResult = new JSONObject();
//                                try {
//                                    jResult.put("api",api);
//                                    jResult.put("dong", obj.optString("dong"));
//                                    jResult.put("ho",obj.optString("ho"));
//                                    jResult.put("result","false");
//                                    jResult.put("reason","network_fail");
//                                    if (callbackResponseListener != null)
//                                        callbackResponseListener.onApiResponsed(jResult);
//                                } catch (JSONException e) {
//                                    throw new RuntimeException(e);
//                                }
//
//                            } else {
//                                try {
//                                    JSONObject jResult = new JSONObject();
//                                    jResult.put("result", "false");
//                                    jResult.put("reason", "api called error");
//                                    if (callbackListener != null)
//                                        callbackListener.onApiCalled(jResult);
//                                } catch (JSONException e) {
//                                    throw new RuntimeException(e);
//                                }
//                            }
//
//                        }
//                    }
//            ) {
//                public Map<String, String> getHeaders() throws AuthFailureError {
//                    Map<String, String> header = new HashMap<>();
//                    header.put("Content-Type", "application/json");
//                    header.put("Authorization", (String) SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, SettingsHelper.DEFAULT_APTTOKEN));
//
//                    return header;
//                }
//
//            };
//
//            //Log.d(TAG, new String(jsonRequest.getBody()));
//            queue.addToRequestQueue(jsonRequest);
//            //queue.add(jsonRequest);
//        } catch (Exception e) {
//            Log.e(TAG, e.getMessage(), e);
//            JSONObject jResult = new JSONObject();
//            try {
//
//                jResult.put("result", "false");
//                jResult.put("reason", "api called error");
//                callbackListener.onApiCalled(jResult);
//
//                assert jsonRequest != null;
//                OfflineQueue.getInstance().enqueue(
//                        "POST",
//                        urlPath,
//                        jsonRequest.getHeaders(),
//                        jsonRequest.getBody(), 5);
//
//            } catch (JSONException | AuthFailureError ex) {
//                throw new RuntimeException(ex);
//            }
//            callbackListener.onApiCalled(jResult);
//        }

    }
    public void getRegistrationInfoToServer(String registApi) {


        if(context == null) {
            try {
                JSONObject jResult = new JSONObject();
                jResult.put("result", "false");
                jResult.put("reason", "context is null");
                if (callbackListener != null) callbackListener.onApiCalled(jResult);
                if (callbackResponseListener != null ) callbackResponseListener.onApiResponsed(jResult);
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        JSONObject jsonObject = getBodyHeaders();
        String urlPath = "";

        switch(registApi) {
            case "network":
                urlPath = SETTINGS_NETWORK + "update";
                break;
            case "usage":
                urlPath = SETTINGS_USAGE + "info";
                break;
            case "sound":
                urlPath = SETTINGS_SOUND + "info";
                break;
            case "screen":
                urlPath = SETTINGS_SCREEN + "info";
                break;
            case "ioConfig":
                urlPath = SETTINGS_IO_CONFIG + "info";
                break;
            case "sleep":
                urlPath = SETTINGS_SLEEP_TIME + "info";
                break;
            case "motionSensor":
                urlPath = SETTINGS_MOTION_SENSOR+ "info";
                break;
            case "elevator":
                urlPath = SETTINGS_EV_CALL + "info";
                break;
            case "bluetooth":
                urlPath = SETTINGS_BLE_RFPOWER + "info";
                break;
            case "qrscanner":
                urlPath = SETTINGS_QRSCANNER + "info";
                break;
            case "door_open_time":
                urlPath = SETTINGS_DOOR_OPEN + "info";
                break;
            case "carmera":
                jsonObject = getCameraParams();
                urlPath = SETTINGS_SCREEN + "update";
                break;
            case "delivery":
                jsonObject = getDeliverParams();
                urlPath = SETTINGS_DELIVERY_EVENT + "info";
                break;
            case "movemode":
                jsonObject = getMoveModeParams();
                urlPath = SETTINGS_MOVEMODE + "info";
                break;
            case "weather":
                jsonObject = getWeatherParams();
                urlPath = SETTINGS_WEATHER + "info";
                break;
            case "roof_top":
                SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_ROOFTOP);
                break;
            case "cardinfo":
                jsonObject = getCardInfoParams();
                urlPath = "/lobbyphone/get/rfcard/info";
                break;
            case "aptName":
                jsonObject = getApartName();
                urlPath = "/lobbyphone/main/info";
                break;
            case "dooropen_usage":
                jsonObject = getDoorOpenUsageInfo();
                urlPath = "/lobbyphone/device/setting/dooropenusage/info";
                break;

        }

        callVolley("select",registApi, jsonObject, SettingsHelper.getRestFulServerURL()+ urlPath, callbackResponseListener, callbackListener);
//        CustomJsonRequest jsonRequest = null;
//        try {
//            // Instantiate the RequestQueue.
//            //RequestQueue queue = Volley.newRequestQueue(activity);
//            SingletonRequestQueue queue = SingletonRequestQueue.getInstance(context.getApplicationContext());
//            Log.d(TAG, "trying to connect to " + SettingsHelper.getRestFulServerURL()+ urlPath);
//            String finalUrlPath = urlPath;
//            CustomJsonRequest finalJsonRequest = jsonRequest;
//            jsonRequest = new CustomJsonRequest(Request.Method.POST,
//                    SettingsHelper.getRestFulServerURL()+ urlPath,
//                    jsonObject,
//                    new Response.Listener<JSONObject>() {
//                        @Override
//                        public void onResponse(JSONObject response) {
//
//                            Log.d(TAG, "response1 = " + response);
//                            if (registApi.equals("weather") || registApi.equals("cardinfo")) {
//                                try {
//                                    response.put("api",registApi);
//                                } catch (JSONException e) {
//                                    throw new RuntimeException(e);
//                                }
//                                if (callbackResponseListener != null) {
//                                    callbackResponseListener.onApiResponsed(response);
//                                }
//                            } else {
//                                parseRtcServerResponseInfo(response, registApi);
//                            }
//
//                        }
//                    },
//                    new Response.ErrorListener() {
//                        @Override
//                        public void onErrorResponse(VolleyError error) {
//                            // TODO: Handle error
//                            Log.e(TAG, "error - " + error.toString());
//
//                            int code = -1;
//                            String body = null;
//
//                            if( error.networkResponse == null ) {
//                                // ✅ 네트워크 단절, DNS 실패, 타임아웃 등
//                                if (error instanceof TimeoutError) {
//                                    Log.w(TAG, "TimeoutError: 서버 응답 지연 또는 연결 타임아웃");
//                                } else if (error instanceof NoConnectionError) {
//                                    Log.w(TAG, "NoConnectionError: 네트워크 단절 또는 DNS 실패");
//                                } else if (error instanceof NetworkError) {
//                                    Log.w(TAG, "NetworkError: 소켓 레벨 예외 (인터넷 불안정)");
//                                } else {
//                                    Log.w(TAG, "기타 네트워크 예외: " + error.getClass().getSimpleName());
//                                }
//                                assert false;
//                                try {
//                                    OfflineQueue.getInstance().enqueue(
//                                            "POST",
//                                            finalUrlPath,
//                                            finalJsonRequest.getHeaders(),
//                                            finalJsonRequest.getBody(), 5);
//                                } catch (AuthFailureError e) {
//                                    throw new RuntimeException(e);
//                                }
//
//                            } else {
//                                code = error.networkResponse.statusCode;
//                                try {
//                                    body = new String(error.networkResponse.data, StandardCharsets.UTF_8);
//                                } catch (Exception ignore) {}
//                            }
//
//
//
//
//                            if (registApi.equals("weather")) {
//                                if (callbackResponseListener != null)
//                                    callbackResponseListener.onApiResponsed(null);
//                            } else {
//                                try {
//                                    JSONObject jResult = new JSONObject();
//                                    jResult.put("result", "false");
//                                    jResult.put("reason", "api called error");
//                                    if (callbackListener != null)
//                                        callbackListener.onApiCalled(jResult);
//                                } catch (JSONException e) {
//                                    throw new RuntimeException(e);
//                                }
//                            }
//
//                        }
//                    }
//            ) {
//                public Map<String, String> getHeaders() throws AuthFailureError {
//                    Map<String, String> header = new HashMap<>();
//                    header.put("Content-Type", "application/json");
//                    header.put("Authorization", (String) SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, SettingsHelper.DEFAULT_APTTOKEN));
//
//                    return header;
//                }
//
//            };
//
//            //Log.d(TAG, new String(jsonRequest.getBody()));
//            queue.addToRequestQueue(jsonRequest);
//            //queue.add(jsonRequest);
//        } catch (Exception e) {
//            Log.e(TAG, e.getMessage(), e);
//            JSONObject jResult = new JSONObject();
//            try {
//
//                jResult.put("result", "false");
//                jResult.put("reason", "api called error");
//                callbackListener.onApiCalled(jResult);
//
//                assert jsonRequest != null;
//                OfflineQueue.getInstance().enqueue(
//                        "POST",
//                        urlPath,
//                        jsonRequest.getHeaders(),
//                        jsonRequest.getBody(), 5);
//            } catch (JSONException | AuthFailureError ex) {
//                throw new RuntimeException(ex);
//            }
//            callbackListener.onApiCalled(jResult);
//
//
//        }


    }

    private JSONObject getApartName() {
        JSONObject jsonParams = new JSONObject();
        try {
            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,
                    SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }
        return jsonParams;
    }

    /**
     *
     * @param jsonObject
     * @param urlPath
     * @param callbackResponseListener
     * @param callbackListener
     */
    private void callVolley(
                            final String cmdType,
                            final String restfulApi,
                            final JSONObject jsonObject,
                            final String urlPath,
                            final OnApiCallResponseListener callbackResponseListener,
                            final OnApiCallResultListener callbackListener) {


        JsonObjectRequest jsonRequest = null;

            try {
                SingletonRequestQueue q = SingletonRequestQueue.getInstance(context.getApplicationContext());
                jsonRequest = new JsonObjectRequest(
                        Request.Method.POST,
                        urlPath,
                        jsonObject,
                        response -> {
                            Log.d(TAG, "request url " + urlPath);
                            Log.d(TAG, "onResponse: " + response);
                            try {
                                if ("weather".equals(restfulApi) || "cardinfo".equals(restfulApi) || "aptName".equals(restfulApi)) {
                                    response.put("api", restfulApi);
                                    if (callbackResponseListener != null) callbackResponseListener.onApiResponsed(response);
                                } else if ("qr".equals(restfulApi)) {
                                    if (callbackResponseListener != null) {
                                        response.put("api", restfulApi);
                                        response.put("dong", jsonObject.optString("dong"));
                                        response.put("ho", jsonObject.optString("ho"));
                                        callbackResponseListener.onApiResponsed(response);
                                    }
                                } else {
                                    if( cmdType.equals("update")) {
                                        JSONObject jResult = new JSONObject();
                                        if ( response.optString("result").startsWith("E")) {
                                            try {
                                                jResult.put("result", "false");
                                                jResult.put("reason", "parse error");
                                                if(callbackListener != null)
                                                    callbackListener.onApiCalled(jResult);
                                            } catch (JSONException e) {
                                                throw new RuntimeException(e);
                                            }
                                        } else {
                                            try {
                                                jResult.put("result", "true");
                                                if(callbackListener != null)
                                                    callbackListener.onApiCalled(jResult);
                                            } catch (JSONException e) {
                                                throw new RuntimeException(e);
                                            }
                                        }
                                    } else {
                                        parseRtcServerResponseInfo(response, restfulApi);
                                    }
                                }
                            } catch (Exception ex) {
                                Log.e(TAG, "onResponse handling error", ex);
                            }
                        },
                        error -> {
                            // 🔎 에러 상세 진단
                            Integer code = null;
                            String respBody = null;

                            if (error.networkResponse != null) {
                                code = error.networkResponse.statusCode;
                                try {
                                    respBody = new String(error.networkResponse.data, java.nio.charset.StandardCharsets.UTF_8);
                                } catch (Exception ignored) {}
                            }

                            Log.e(TAG, "onErrorResponse: type=" + error.getClass().getSimpleName()
                                    + " http=" + code
                                    + " msg=" + (error.getMessage() != null ? error.getMessage() : "null"));

                            if (code == null) {
                                // ✅ 네트워크 단절/타임아웃 계열
                                if (error instanceof com.android.volley.TimeoutError) {
                                    Log.w(TAG, "TimeoutError: 서버 응답 지연/타임아웃");
                                } else if (error instanceof com.android.volley.NoConnectionError) {
                                    Log.w(TAG, "NoConnectionError: 네트워크 단절/DNS 실패");
                                } else if (error instanceof com.android.volley.NetworkError) {
                                    Log.w(TAG, "NetworkError: 소켓/전송 중 예외");
                                } else {
                                    Log.w(TAG, "Unknown network exception");
                                }

                                // 오프라인 큐 적재 (필요한 API만)
                                if ("entrance".equals(restfulApi)) {
                                    OfflineQueue.getInstance().enqueue(
                                            "POST", urlPath, getGayoHeaders(String.valueOf(jsonObject.toString().getBytes().length)), jsonObject, 5
                                    );
                                    Log.w(TAG, "inserted to OfflineQueue");
                                }
                            } else {
                                // 서버가 응답을 준 경우
                                Log.e(TAG, "HTTP " + code + " body=" + respBody);
                            }

                            try {
                                JSONObject json = new JSONObject();
                                json.put("result", "false");
                                json.put("reason", "api error");
                                if (callbackListener != null) callbackListener.onApiCalled(json);
                            } catch (Exception ex) {
                                Log.e(TAG, "error-callback failed", ex);
                            }
                        }
                ) {
                    @Override
                    public Map<String, String> getHeaders() throws com.android.volley.AuthFailureError {
                        // ❌ Content-Length 넣지 마세요!
                        return getGayoHeaders(String.valueOf(jsonObject.toString().getBytes().length));
                    }

                    @Override
                    public String getBodyContentType() {
                        // 명시적으로 JSON UTF-8
                        return "application/json; charset=utf-8";
                    }
                };

                // 바디 로깅 (안전 스니펫)
                byte[] bodyBytes = jsonRequest.getBody();
                Log.d(TAG, "req headers=" + getGayoHeaders(String.valueOf(jsonObject.toString().getBytes().length)));
                Log.d(TAG, "req body=" + (bodyBytes != null ? new String(bodyBytes, java.nio.charset.StandardCharsets.UTF_8) : "null"));

                // ⏱ 타임아웃 현실화 (예: 15초)
                jsonRequest.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                        5000, // 5s
                        0,     // no retry (Worker/상위 정책에서 재시도)
                        1.0f
                ));

                //Log.d(TAG, "add req url=" + urlPath + " tag=" + jsonRequest.getTag() +
                //        " rqHash=" + System.identityHashCode(SingletonRequestQueue.getInstance(context).getRequestQueue()));

                // 큐에 추가
                q.addToRequestQueue(jsonRequest); // 내부가 RequestQueue.add()로 위임되는지 확인 필요
                // 또는: q.getRequestQueue().add(jsonRequest);
            } catch (Exception e) {
                Log.e(TAG, "volley-Exception:" + e.getMessage(), e);
                JSONObject json = new JSONObject();
                try {
                    json.put("result","false");
                    json.put("reason","volley error");
                    callbackListener.onApiCalled(json);
                } catch (JSONException ex) {
                    throw new RuntimeException(ex);
                }
            }
            //queue.add(jsonRequest);


    }

    private Map<String, String> getGayoHeaders(String length) {
        String urlPath = (String) SettingsHelper.get(SettingsHelper.ADMIN__RESTAPI_SERVER_IP,"https://sjsoft.shop");
        String host = urlPath.replaceFirst("^https://", "");;


        Map<String, String> header = new HashMap<>();
        header.put("Content-Type", "application/json");
        header.put("Host", host);
        //header.put("Content-Length", length);

        if (SystemInfo.isEmulator()) {
            WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
            DhcpInfo d = wifiManager.getDhcpInfo();
            header.put("MacAddr", EthernetHelper.getHardwareAddress());
            header.put("IPAddr", StringHelper.intToIpAddress(d.ipAddress));
//                        header.put("IPAddr","192.168.0.203");
//                        header.put("MacAddr","00-00-00-00");
            header.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE).toString());
            header.put("serialode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL).toString());
            header.put("Authorization", SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, SettingsHelper.DEFAULT_APTTOKEN).toString());
        } else {
            IpConfigure ipConfigure = EthernetHelper.getIpConfiguration(context);
            header.put("MacAddr", EthernetHelper.getHardwareAddress());
            header.put("IPAddr", ipConfigure.ipAddress);
//                        header.put("IPAddr","192.168.0.203");
//                        header.put("MacAddr","00-00-00-00");
            header.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE).toString());
            header.put("serialcode", SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL).toString());
            header.put("Authorization", SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN, SettingsHelper.DEFAULT_APTSERIAL).toString());
        }
        return header;
    }
    private void parseRtcServerResponseUpdate(JSONObject jsonObject, String registApi) {
        try {
            String result = "";
            String message = "";
            String authenorization = "";

            if( jsonObject.has("result" )) result = jsonObject.getString("result").toLowerCase();
            if( jsonObject.has("message")) message = jsonObject.getString("message");
            if( jsonObject.has("authorization")) {
                authenorization = jsonObject.getString("authorization");
                SettingsHelper.set(SettingsHelper.LOBBY__ACCESS_TOKEN, authenorization);
            }
            Log.d(TAG, "parseRtcServerResponseUpdate result -" + result);
            Log.d(TAG,"message:" + message);
            //Log.d(TAG,"Authorization:" + (String)SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN,"이상해"));
            //String result = jsonObject.getString("result");
            JSONObject jResult = new JSONObject();
            if ( result.startsWith("error") || result.startsWith("false")) {
                try {
                    jResult.put("result", "false");
                    jResult.put("reason", message);
                    callbackListener.onApiCalled(jResult);
                } catch (JSONException e) {
                    throw new RuntimeException(e);
                }
            } else {
                try {
                    jResult.put("result", "true");
                    callbackListener.onApiCalled(jResult);
                } catch (JSONException e) {
                    throw new RuntimeException(e);
                }
            }

        } catch (JSONException e) {
            Log.e(TAG, e.getMessage(), e);
        }
    }

    public void parseRtcServerResponseInfo(JSONObject jsonObject, String registApi) {
        JSONObject jResult = new JSONObject();

        try {
            switch(registApi) {
                case "login":
                    Log.d(TAG, "authorization received ok");
                    String auth = jsonObject.optString("authorization","");
                    SettingsHelper.set(SettingsHelper.LOBBY__ACCESS_TOKEN, auth);
                    jResult.put("result", "true");
                    callbackListener.onApiCalled(jResult);
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "network":
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "usage":
                    SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE,
                            jsonObject.optInt("usage",0));
                    SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_NETWORK,
                            jsonObject.optString("useNetWork","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_BLUETOOTH,
                            jsonObject.optString("useBt","0").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_QR,
                            jsonObject.optString("useQR","0").equals("1"));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "sound":
                    SettingsHelper.set(SettingsHelper.ADMIN__CALL_VOLUME,
                            Integer.parseInt(jsonObject.optString("phoneVol","5")));
                    SettingsHelper.set(SettingsHelper.ADMIN__RING_VOLUME,
                            Integer.parseInt(jsonObject.optString("callVol","5")));
                    SettingsHelper.set(SettingsHelper.ADMIN__ALERT_VOLUME,
                            Integer.parseInt(jsonObject.optString("alarmVol","5")));
                    SettingsHelper.set(SettingsHelper.ADMIN__BUTTON_VOLUME,
                            Integer.parseInt(jsonObject.optString("buttonVol","5")));
                    SettingsHelper.set(SettingsHelper.ADMIN__ADS_VOLUME,
                            Integer.parseInt(jsonObject.optString("adVol","5")));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "screen":
                    SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_TIME,
                            jsonObject.optString("timeFlag","1").equals("1"));
                   // SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_WEATHER,
                   //         jsonObject.getString("weatherFlag").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_ANNOUNCE,
                            jsonObject.optString("noticeFlag","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL,
                            jsonObject.optString("deliveryFlag","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARKING,
                            jsonObject.optString("parkingLoc","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_AD,
                            jsonObject.optString("adFlag","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS,
                            Integer.parseInt(jsonObject.optString("brightness","220")));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "ioConfig":
                    SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE,
                            jsonObject.optInt("switchMode",1));
                    SettingsHelper.set(SettingsHelper.ADMIN__EXT_DOOR_OPEN_PORT_USE,
                            jsonObject.optInt("extSwitchFlag",1));
                    SettingsHelper.set(SettingsHelper.ADMIN__EXT_DOOR_OPEN_PORT_TYPE,
                            jsonObject.optInt("extSwitchMode",1));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "sleep":
                    int sTimer = 15000;
                    int timer = jsonObject.optInt("sleepTimer",(int)SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT,
                            SettingsHelper.DEFAULT__SCREEN_OFF_TIMEOUT));
                    if( timer < 301 ) {
                        switch (timer) {
                            case 15:
                                sTimer = 15000;
                                break;
                            case 30:
                                sTimer = 30000;
                                break;
                            case 60:
                                sTimer = 60000;
                                break;
                            case 180:
                                sTimer = 180000;
                                break;
                            case 300:
                                sTimer = 300000;
                                break;
                            case 0:
                                sTimer = 0;
                                break;
                        }
                        SettingsHelper.set(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT,
                                sTimer);
                    }

                    break;
                case "motionSensor":
                    SettingsHelper.set(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR,
                            jsonObject.optString("proxFlag","0").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__USE_DOOR_ID_SENSOR,
                            jsonObject.optString("proxSwitchFlag","0").equals("1"));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "elevator":
                    SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_PWD,
                            jsonObject.optString("usePassWordCall","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_ANS,
                            jsonObject.optString("useResiCall","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_BT,
                            jsonObject.optString("useBtCall","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_CARD,
                            jsonObject.optString("useCardCall","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_QR,
                            jsonObject.optString("useQRCall","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__ELEVATOR_DELAY_TIME,
                            jsonObject.optString("elvCallTime","1").equals("1"));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "bluetooth":
                    SettingsHelper.set(SettingsHelper.ADMIN__BLUETOOTH_STRENGTH,
                            jsonObject.optString("dtdec", "-95"));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "qrscanner":
                    SettingsHelper.set(SettingsHelper.ADMIN__ENABLE_QR,
                            jsonObject.optString("qRScannerMode","1").equals("1"));
                    SettingsHelper.set(SettingsHelper.ADMIN__LED_QR,
                            jsonObject.optInt("qRBrightness",5));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "door_open_time":
                    SettingsHelper.set(SettingsHelper.ADMIN__DOOR_OPEN_DURATION,
                            jsonObject.optInt("gateOpenTimer",15000));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "carmera":
                    SettingsHelper.set(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE,
                            jsonObject.optInt("whiteBalance",95));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "delivery":
                    SettingsHelper.set(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL,
                            jsonObject.optString("deliveryFlag","0").equals("1"));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "movemode":
                    SettingsHelper.set(SettingsHelper.ADMIN__MOVEMODE_ON,
                            jsonObject.optString("movingMode","0").equals("1"));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;

                case "roof_top":
                    SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_TYPE,
                            SettingsHelper.USAGE_ROOFTOP);
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "aptName":
                    SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_APT_NAME,
                            jsonObject.optString("aptName",""));
                    SettingsHelper.set(SettingsHelper.ADMIN__DEVICE_NAME,
                            jsonObject.optString("lobbyPhoneName",""));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;
                case "dooropen_usage":
                    if( jsonObject.optString("doorOpenUsage","X").equals("O") ) {
                        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_USE,"O");
                    } else {
                        SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_USE,"X");
                    }
                    SettingsHelper.set(SettingsHelper.ADMIN__LOBBY_DOOR_OPEN_TYPE,jsonObject.optString("doorOpenType","detect"));
                    Log.e(TAG, "parseRtcServerResponseInfo Setting:"+ registApi);
                    break;

            }
            String result = jsonObject.optString("result");
            String message = jsonObject.optString("message");
            Log.d(TAG, "parseRtcServerResponseInfo result -" + result);

            jResult.put("api",registApi);
            if ( result.startsWith("E") || result.startsWith("e")) {
                try {
                    jResult.put("result", "false");
                    jResult.put("reason", "parse error");
                    if(callbackListener != null)
                        callbackListener.onApiCalled(jResult);
                } catch (JSONException e) {
                    throw new RuntimeException(e);
                }
            } else {
                try {
                    jResult.put("result", "true");
                    if(callbackListener != null)
                        callbackListener.onApiCalled(jResult);
                } catch (JSONException e) {
                    throw new RuntimeException(e);
                }
            }

        } catch (JSONException e) {
            Log.e(TAG, e.getMessage(), e);
        }
    }
    private JSONObject getBodyHeaders() {

        JSONObject jsonParams = new JSONObject();

        try {
            jsonParams.put("serialCode",
                    SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,""));
            jsonParams.put("builCode",
                    SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,""));


        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;

    }
    private JSONObject getLoginParams() {
        JSONObject jsonParams = new JSONObject();

        try {
            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("macAddr",SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_MACADDRESS,"00-00-00-00-00-00"));
            jsonParams.put("ipAddr",SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS,"0.0.0.0"));
//            jsonParams.put("macAddr","00-00-00-00");
//            jsonParams.put("ipAddr","192.168.0.203");


        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }
    private JSONObject getNetworkParams() {

        JSONObject jsonParams = new JSONObject();

        try {
            jsonParams.put("aptName",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_NAME,SettingsHelper.DEFAULT_APTNAME));
            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("builDong", SettingsHelper.get(SettingsHelper.ADMIN__BUILDING_NUMBER,SettingsHelper.DEFAULT_APTBUILDING));
            jsonParams.put("lobbyPhoneName",SettingsHelper.get(SettingsHelper.ADMIN__DEVICE_NAME,SettingsHelper.DEFAULT_APTUNIT));
            jsonParams.put("locIp",SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS,"0.0.0.0"));
            jsonParams.put("subNet",SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_NETMASK,"255.255.255.0"));
            jsonParams.put("gatewayIP",SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_GATEWAY,"0.0.0.0"));
            jsonParams.put("serverIp",SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_IP,SettingsHelper.WEBSERVER));
                       jsonParams.put("serverPort",
                    SettingsHelper.get(SettingsHelper.ADMIN__COMPLEX_SERVER_PORT,"28098"));
            jsonParams.put("macAddress",SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_MACADDRESS,"00-00-00-00-00-00"));
        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;

    }
    private JSONObject getDoorOpenTimeParams() {

        JSONObject jsonParams = new JSONObject();
        try {
            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("gateOpenTimer",SettingsHelper.get(SettingsHelper.ADMIN__DOOR_OPEN_DURATION,2).toString());

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }
    private JSONObject getUsageParams() {

        JSONObject jsonParams = new JSONObject();
        try {
            jsonParams.put("serialCode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            // FIXME: SettingsHelper will return integer, so make sure to convert it to string
            jsonParams.put("usage",
                    SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_TYPE, SettingsHelper.USAGE_RESIDENTIAL).toString()); // string or integer
            jsonParams.put("useNetWork",
                    SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_NETWORK,false).equals(true)?"1":"0");
            jsonParams.put("useBt",
                    SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_BLUETOOTH,false).equals(true)?"1":"0");
            jsonParams.put("useQR",
                    SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_QR,false).equals(true)?"1":"0");

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }
    private JSONObject getSoundParams() {
        JSONObject jsonParams = new JSONObject();
        try {
            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("phoneVol",String.valueOf((int)SettingsHelper.get(SettingsHelper.ADMIN__CALL_VOLUME,5)));
            jsonParams.put("callVol",String.valueOf((int)SettingsHelper.get(SettingsHelper.ADMIN__RING_VOLUME, 5)));
            jsonParams.put("alarmVol",String.valueOf((int)SettingsHelper.get(SettingsHelper.ADMIN__ALERT_VOLUME,5)));
            jsonParams.put("buttonVol",String.valueOf((int)SettingsHelper.get(SettingsHelper.ADMIN__BUTTON_VOLUME,5)));
            jsonParams.put("adVol", String.valueOf((int)SettingsHelper.get(SettingsHelper.ADMIN__ADS_VOLUME,10)));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;

    }
    private JSONObject getScreenParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("brightness",SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_BRIGHTNESS_INDEX, 175));
            jsonParams.put("timeFlag",SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_TIME,false).equals(true)?"1":"0");
            jsonParams.put("dateFlag",SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_TIME,false).equals(true)?"1":"0");
            jsonParams.put("noticeFlag",SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_ANNOUNCE,false).equals(true)?"1":"0");
            jsonParams.put("adFlag", SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_AD,false).equals(true)?"1":"0");
            jsonParams.put("deliveryFlag", SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL,false).equals(true)?"1":"0");
            jsonParams.put("parkingLoc", SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARKING,false).equals(true)?"1":"0");

            jsonParams.put("adPosition",1);

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;

    }

    private JSONObject getSleepParams() {
        JSONObject jsonParams = new JSONObject();
        try {
            int sTimer = 15;
            int timer = (Integer)SettingsHelper.get(SettingsHelper.ADMIN__SCREEN_OFF_TIMEOUT,10);
            switch(timer) {
                case 15000: sTimer=15;break;
                case 30000: sTimer=30;break;
                case 60000: sTimer=60;break;
                case 180000: sTimer=180;break;
                case 300000: sTimer=300;break;
                case 0: sTimer=0;break;
            }
            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("sleepTimer",sTimer);

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;

    }

    /**
     * get ioConfig params
     * "switchMode": 문열림I/O 설정(int) : 1->N/C , 0-> N/O,
     * "extSwitchFlag": 외부 문열림 감지 사용 여부(int) : 0 ->OFF, 1 -> ON
     * "extSwitchMode": 외부 문열림 I/O 설정(int): 1->N/C, 0->N/O
     * @return
     */
    private JSONObject getioConfigParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("switchMode",SettingsHelper.get(SettingsHelper.ADMIN__DOOR_OPEN_PORT_TYPE, false).equals(true)?1:0);
            jsonParams.put("extSwitchMode",SettingsHelper.get(SettingsHelper.ADMIN__EXT_DOOR_OPEN_PORT_TYPE, false).equals(true)?1:0);
            jsonParams.put("extSwitchFlag",SettingsHelper.get(SettingsHelper.ADMIN__EXT_DOOR_OPEN_PORT_USE,false).equals(true)?1:0);

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getMotionSensorParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("proxFlag",SettingsHelper.get(SettingsHelper.ADMIN__USE_PROXIMITY_SENSOR, false).equals(true)?"1":"0");
            jsonParams.put("proxSwitchFlag",SettingsHelper.get(SettingsHelper.ADMIN__USE_DOOR_ID_SENSOR, false).equals(true)?"1":"0");


        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }


    private JSONObject getMoveModeParams() {

        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("movingMode",SettingsHelper.get(SettingsHelper.ADMIN__MOVEMODE_ON, false).equals(true)?"1":"0");

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getWeatherParams() {
        JSONObject jsonParams = new JSONObject();
        try {
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }
        return jsonParams;
    }

    private JSONObject getDeliverParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("deliveryFlag",SettingsHelper.get(SettingsHelper.ADMIN__MAIN_SCREEN_PARCEL, false).equals(true)?"1":"0");
        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getCameraParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("camAperture",SettingsHelper.get(SettingsHelper.ADMIN__CAMERA_WHITE_BALANCE, 5));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getQrscannerParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("qRBrightness",SettingsHelper.get(SettingsHelper.ADMIN__LED_QR, 10));
            jsonParams.put("qRScannerMode",SettingsHelper.get(SettingsHelper.ADMIN__ENABLE_QR, false).equals(true)?"1":"0");


        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getBluetoothParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("bluetoothFlag",SettingsHelper.get(SettingsHelper.ADMIN__BLUETOOTH_STRENGTH,5));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }

    private JSONObject getElevatorParams() {
        JSONObject jsonParams = new JSONObject();
        try {

            jsonParams.put("serialcode",SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
            jsonParams.put("builCode",SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
            jsonParams.put("usePassWordCall",SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_PWD, false).equals(true)?"1":"0");
            jsonParams.put("useResiCall",SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_ANS, false).equals(true)?"1":"0");
            jsonParams.put("useBtCall",SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_BT, false).equals(true)?"1":"0");
            jsonParams.put("useCardCall",SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_CARD, false).equals(true)?"1":"0");
            jsonParams.put("useQRCall",SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_CALL_ON_QR, false).equals(true)?"1":"0");
            jsonParams.put("elvCallTime",SettingsHelper.get(SettingsHelper.ADMIN__ELEVATOR_DELAY_TIME, 2));

        } catch( JSONException e ) {
            Log.d(TAG, e.getMessage(), e);
        }

        return jsonParams;
    }
}

