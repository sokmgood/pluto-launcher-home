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


package com.pluto.hn.home.ws;


import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;


import androidx.annotation.NonNull;

import com.pluto.hn.home.BuildConfig;
import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.helper.StringHelper;
import com.pluto.hn.home.commonlib.utils.Logger;
import com.pluto.hn.home.commonlib.utils.SystemInfo;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.exceptions.WebsocketNotConnectedException;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONObject;

import java.net.SocketException;
import java.net.URI;
import java.security.cert.CertificateException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;


public class ComplexWsClient extends WebSocketClient {

    private static final String TAG = ComplexWsClient.class.getSimpleName();
    public static final String REMOTE_SERVER_CONNECTED
            = ComplexWsClient.class.getCanonicalName() + ".REMOTE_SERVER_CONNECTED";

    // Regex pattern used for checking if room id looks like an IP.
    public static final Pattern IP_PATTERN = Pattern.compile("("
            // IPv4
            + "((\\d+\\.){3}\\d+)|"
            // IPv6
            + "\\[((([0-9a-fA-F]{1,4}:)*[0-9a-fA-F]{1,4})?::"
            + "(([0-9a-fA-F]{1,4}:)*[0-9a-fA-F]{1,4})?)\\]|"
            + "\\[(([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4})\\]|"
            // IPv6 without []
            + "((([0-9a-fA-F]{1,4}:)*[0-9a-fA-F]{1,4})?::(([0-9a-fA-F]{1,4}:)*[0-9a-fA-F]{1,4})?)|"
            + "(([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4})|"
            // Literals
            + "localhost"
            + ")"
            // Optional port number
            + "(:(\\d+))?");

    private final ExecutorService executor;
    private ConnectionState connectionState;
    private String serverUri;
    private IComplexWsEvents eventCallback;
    private boolean TX_LOGGING = true; //BuildConfig.COMPLEX_WS_CLIENT_LOG;
    private boolean RX_LOGGING = true; //BuildConfig.COMPLEX_WS_CLIENT_LOG;


    @SuppressLint("CustomX509TrustManager")
    public static ComplexWsClient createUnsafe(Context context, boolean secure,
                                                           String serverIp,
                                                           int port,
                                                           String route,
                                                           IComplexWsEvents eventsCallback) {
        try {
            // Create a trust manager that does not validate certificate chains
            final TrustManager[] trustAllCerts = new TrustManager[] {
                    new X509TrustManager() {
                        @Override
                        public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
                        }

                        @Override
                        public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
                        }

                        @Override
                        public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                            return new java.security.cert.X509Certificate[]{};
                        }
                    }
            };

            // Install the all-trusting trust manager
            final SSLContext sslContext = SSLContext.getInstance("TLSv1.2");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            SSLParameters sslParameters = sslContext.getDefaultSSLParameters();
            sslParameters.setNeedClientAuth(false);
            // Create an ssl socket factory with our all-trusting manager
            final SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();

            String wsUrl;
            wsUrl = serverIp + "/" + route;
//            if(secure)
//                wsUrl = "wss://" + serverIp + ":" + port + "/" + route;
//            else
//                wsUrl = "ws://" + serverIp + ":" + port + "/" + route;
            Logger.d(TAG,"creating WebSocket Client: " + wsUrl);

            // Create all-trusting host name verifier
            HostnameVerifier allHostsValid = new HostnameVerifier() {
                public boolean verify(String hostname, SSLSession session) {
                    return true;
                }
            };
            HttpsURLConnection.setDefaultHostnameVerifier(allHostsValid);

            ComplexWsClient complexWsClient = new ComplexWsClient(context, wsUrl, eventsCallback,getStringStringMap());
            complexWsClient.setSocketFactory(sslSocketFactory);
            return complexWsClient;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static ComplexWsClient create(Context context, boolean secure,
                                         String serverIp,
                                         int port,
                                         String route,
                                         IComplexWsEvents eventsCallback) {
        String wsUrl;
        wsUrl = serverIp + "/" + route;
//        if(secure)
//            wsUrl = "wss://" + serverIp + ":" + port + "/" + route;
//        else
//            wsUrl = "ws://" + serverIp + ":" + port + "/" + route;

        Logger.d(TAG,"creating WebSocket Client: " + wsUrl);
        //Logger.d(TAG,"creating WebSocket Headers: " + getStringStringMap().toString());

        return new ComplexWsClient(context, wsUrl, eventsCallback,getStringStringMap());
    }

    public static ComplexWsClient create(Context context, boolean secure,
                                         String serverIp,
                                         String route,
                                         IComplexWsEvents eventsCallback) {

//        Matcher matcher = IP_PATTERN.matcher(serverIp);
//        if (!matcher.matches()) {
//            Logger.e(TAG, "serverIp must match IP_PATTERN for RtcMessageClient.");
//            return null;
//        }
//
//        String ip = matcher.group(1);
//        String portStr = matcher.group(matcher.groupCount());
//
//        int port = CsUtils.LOBBY_SIGNAL_PORT;
//        if (portStr != null) {
//            try {
//                port = Integer.parseInt(portStr);
//            } catch (NumberFormatException e) {
//                Logger.e(TAG, "Invalid port number: " + portStr);
//            }
//        }
        String wsUrl;
        wsUrl = serverIp + "/" + route;
//        if(secure)
//            wsUrl = "wss://" + ip + ":" + port + "/" + route;
//        else
//            wsUrl = "ws://" + ip + ":" + port + "/" + route;

        Map<String, String> httpHeaders = getStringStringMap();


//        Logger.d(TAG,"creating WebSocket Client: " + wsUrl);
//        Logger.d(TAG,"creating WebSocket headers: " + httpHeaders.get("Authorization"));
//        Logger.d(TAG,"creating WebSocket headers: " + httpHeaders.get("MacAddr"));
//        Logger.d(TAG,"creating WebSocket headers: " + httpHeaders.get("IPAddr"));
//        Logger.d(TAG,"creating WebSocket headers: " + httpHeaders.get("BuilCode"));
//        Logger.d(TAG,"creating WebSocket headers: " + httpHeaders.get("serialCode"));

        return new ComplexWsClient(context, wsUrl, eventsCallback, httpHeaders);
    }

    private static @NonNull Map<String, String> getStringStringMap() {
        Map<String, String> httpHeaders = new HashMap<String, String>();
        httpHeaders.put("Sec-WebSocket-Version", "13");
        httpHeaders.put("Sec-WebSocket-Extensions", "permessage-deflate; client_max_window_bits");
        httpHeaders.put("Authorization", (String)SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN,SettingsHelper.DEFAULT_APTTOKEN));
        httpHeaders.put("MacAddr",(String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_MACADDRESS,""));
        httpHeaders.put("IPAddr",(String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS,""));
//        httpHeaders.put("MacAddr","00-00-00-00");
//        httpHeaders.put("IPAddr","192.168.0.203");
        httpHeaders.put("BuilCode", (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
        httpHeaders.put("serialCode",(String)SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
        return httpHeaders;
    }

    private ComplexWsClient(Context context, String serverHost, IComplexWsEvents eventsCallback, Map<String, String> httpHeaders) {
        super(URI.create(serverHost), httpHeaders);

        setReuseAddr(true);
        setConnectionLostTimeout(5); // 5 seconds
        startConnectionLostTimer();

        this.serverUri = serverHost;
        //String hostName = serverHost.replace("ws://", "");
        //hostName = hostName.replace("/ws", "");
        executor = Executors.newSingleThreadExecutor();
        connectionState = ConnectionState.NEW;
        this.eventCallback = eventsCallback;
    }

    public void setLogging(boolean tx, boolean rx) {
        TX_LOGGING = tx;
        RX_LOGGING = rx;
    }

    @Override
    public void onOpen(ServerHandshake handShakeData) {
        Logger.d(TAG, "web socket client connected to the server");
        try {
            getSocket().setReceiveBufferSize(65535); //64K

        } catch (SocketException e) {
            Logger.e(TAG, e.getMessage(), e);
        }
        connectionState = ConnectionState.CONNECTED;
        if(eventCallback != null) {
            eventCallback.onChannelOpened(this);
        }
    }

    @Override
    public void onMessage(String message) {
        if(StringHelper.isEmpty(message)) return;
        if(RX_LOGGING) {
            Logger.e(TAG, "we received  [" + message.length() + "]\n-----------------\n" + message + "\n-----------------\n");
        }
        if(eventCallback != null) {
            eventCallback.onChannelMessage(this, message);
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        Logger.e(TAG, "web socket client closed-" + reason);
        connectionState = ConnectionState.CLOSED;
        if(eventCallback != null) {
            Logger.e(TAG, "web socket client closed callChannelClose-" );
            eventCallback.onChannelClose(this, reason);
        }

        executor.shutdown();
    }

    @Override
    public void onError(Exception ex) {
        Logger.e(TAG, "web socket client got an error" + ex.getMessage(), ex);
        connectionState = ConnectionState.ERROR;
        if(eventCallback != null) {
            eventCallback.onChannelClose(this, ex.getMessage());
        }
    }


    public boolean isConnected() {
        if(SystemInfo.isEmulator()) return true;
        return (connectionState == ConnectionState.CONNECTED);
    }

    public void startConnecting() {
        try {
            Logger.d(TAG, "connecting to server: " + this.serverUri);
            executor.execute(this::connect);
        }
        catch(RejectedExecutionException e) {
            Logger.e(TAG, "connecting failed : " + this.serverUri);
            Logger.e(TAG, e.getMessage());
        }
    }

    public void sendRequest(String json) {
        sendMessage(true, json);
    }

    public void sendResponse(String json) {
        sendMessage(false, json);
    }
    public void sendMessage(boolean req, String json) {
        try {
            //if(SystemInfo.isEmulator()) return;
            executor.execute(() -> {
                if(TX_LOGGING) {
                    Logger.d(TAG, "Send "+ ( req ? "Request":"Response")+" message = " + json);
                }
                if (connectionState != ConnectionState.CONNECTED) {
                    reportError("Sending request in non connected state.");
                    return;
                }
                try {
                    send(json);
                }
                catch(WebsocketNotConnectedException e) {
                    Logger.e(TAG, "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Logger.e(TAG, e.getMessage());
        }
    }

    public void disconnect() {
        try {
            executor.execute(() -> {
                Logger.d(TAG, "disconnect from the server");
                closeConnection(200, "bye");
            });
        }
        catch(RejectedExecutionException e) {
            Logger.e(TAG, e.getMessage());
        }
    }

    // --------------------------------------------------------------------
    // Helper functions.
    private void reportError(final String errorMessage) {
        Logger.e(TAG, errorMessage);
    }

    public int getPort() {
        try {
            return getSocket().getPort();
        } catch (NullPointerException ignored) {}
        return 0;
    }


}
