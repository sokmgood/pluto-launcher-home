/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * the person who wro is prohibited.
 *

 */

package com.pluto.hn.home.signal;


import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Utils;
import com.pluto.hn.home.service.CallStackService;
import com.pluto.rtc.lib.AppRTCClient;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.exceptions.WebsocketNotConnectedException;
import org.java_websocket.handshake.ServerHandshake;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.webrtc.IceCandidate;
import org.webrtc.SessionDescription;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class RtcMessageClient extends WebSocketClient implements IRtcMessageActions {

    private static final String TAG = "RtcMessageClient";



    public static final String REMOTE_SERVER_CONNECTED
            = RtcMessageClient.class.getCanonicalName() + ".REMOTE_SERVER_CONNECTED";

    //soft
    private final java.util.concurrent.atomic.AtomicBoolean closed = new java.util.concurrent.atomic.AtomicBoolean(false);
    //soft
    private final java.util.concurrent.atomic.AtomicBoolean localCloseInitiated = new java.util.concurrent.atomic.AtomicBoolean(false);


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

    private final Runnable remoteConnectionChecker
            = new Runnable() {
        @Override
        public void run() {
        }
    };

    private void setInviteExpireTime(int ms) {
        handler.removeCallbacks(remoteConnectionChecker);
        handler.postDelayed(remoteConnectionChecker, ms);
    }

    private void resetInviteExpireTime() {
        handler.removeCallbacks(remoteConnectionChecker);
    }

    private final Handler handler;
    private final ExecutorService executor;
    private ConnectionState clientState;
    private final IRtcMessageEvents events;
    private boolean initiator;
    private String sender;
    private String receiver;
    private String serverUri;
    private String roomId;
    private String clientId;
    private String remoteDevice;

    private String guardSerialCode;
    private String officeSerialCode;

    private final LocalBroadcastManager localBroadcastManager;

    public static RtcMessageClient create(Context context,
                                          boolean initiator,
                                          String roomId,
                                          String targetAddress,
                                          String serverIp,
                                          IRtcMessageEvents events,
                                          String clientDevice) {

        String webServer = SettingsHelper.USE_TEST_SERVER ?
                SettingsHelper.TEST_WSSERVER : SettingsHelper.WSSERVER;

        if( clientDevice.equals("guardphone")) {
            webServer = webServer.replace("/lobby", "/gayo");
        }

        Map<String, String> httpHeaders = getStringStringMap();

        Log.d(TAG,"[RtcMessageClient]: httpHeaders: " + httpHeaders);

//        if(!serverIp.contains(webServer)) {
//            Matcher matcher = IP_PATTERN.matcher(serverIp);
//            if (!matcher.matches()) {
//                Log.e(TAG, "[RtcMessageClient]: serverIp must match IP_PATTERN for RtcMessageClient.");
//                return null;
//            }
//
//            String ip = matcher.group(1);
//            String portStr = matcher.group(matcher.groupCount());
//            int port = CallStackService.getSignalServer() != null ?
//                    CallStackService.getSignalServer().getPort() : 8088;
//            if (portStr != null) {
//                try {
//                    port = Integer.parseInt(portStr);
//                } catch (NumberFormatException e) {
//                    Log.e(TAG, "[RtcMessageClient]: Invalid port number: " + portStr);
//                }
//            }
//            String ws = "ws://" + ip + ":" + port;
//            Log.d(TAG,"[RtcMessageClient]: creating WebSocket Client: " + ws);
//            return new RtcMessageClient(context, initiator,
//                    roomId, targetAddress, ws, events, httpHeaders);
//        }
        String ws = serverIp + "/ws";
            Log.d(TAG,"[RtcMessageClient]: creating WebSocket Client: " + ws);
            return new RtcMessageClient(context, initiator,
                                        roomId, targetAddress, ws, events, httpHeaders, clientDevice);
//        String wsServer = serverIp;
//        if(!serverIp.contains("ws://"))
//            wsServer = "ws://" + serverIp;
//        if(!wsServer.contains("/ws")) {
//            wsServer += "/ws";
//        }
//
//        return new RtcMessageClient(context, initiator, roomId,
//                targetAddress, wsServer, events, httpHeaders);
    }

    private static @NonNull Map<String, String> getStringStringMap() {
        Map<String, String> httpHeaders = new HashMap<String, String>();
        httpHeaders.put("Sec-WebSocket-Extensions", "permessage-deflate; client_max_window_bits");
        httpHeaders.put("Authorization", (String)SettingsHelper.get(SettingsHelper.LOBBY__ACCESS_TOKEN,SettingsHelper.DEFAULT_APTTOKEN));
        httpHeaders.put("MacAddr",(String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_MACADDRESS,""));
        httpHeaders.put("IPAddr",(String)SettingsHelper.get(SettingsHelper.ADMIN__NETWORK_IPADDRESS,""));
//        httpHeaders.put("IPAddr","192.168.0.203");
//        httpHeaders.put("MacAddr","00-00-00-00");
        httpHeaders.put("BuilCode", (String)SettingsHelper.get(SettingsHelper.ADMIN__LOBBY_APT_CODE,SettingsHelper.DEFAULT_APTCODE));
        httpHeaders.put("serialCode",(String)SettingsHelper.get(SettingsHelper.ADMIN__SERIAL_DEVICE,SettingsHelper.DEFAULT_APTSERIAL));
        return httpHeaders;
    }

    public static RtcMessageClient create(Context context,
                                          boolean initiator,
                                          String roomId,
                                          String serverUri,
                                          IRtcMessageEvents events,Map<String, String> httpHeaders) {

        Log.d(TAG,"[RtcMessageClient]: creating WebSocket Client: " + serverUri);
        return new RtcMessageClient(context, initiator, roomId,
                "callfusionRTC", serverUri, events, httpHeaders, "interphone");
    }

    private RtcMessageClient(Context context,
                             boolean initiator,
                             String roomId,
                             String targetAddress,
                             String serverHost,
                             IRtcMessageEvents events,
                             Map<String, String> httpHeaders,
                             String clientDevice) {

        super(URI.create(serverHost), httpHeaders);
        // ----------- experimental ----------- //
        setReuseAddr(true);
        setConnectionLostTimeout(30); // 30 seconds
        startConnectionLostTimer();
        this.initiator = initiator;
        this.serverUri = serverHost.replace("ws://", "");
        this.serverUri = serverUri.replace("/ws", "");
        this.handler = new Handler(Looper.myLooper());
        this.sender = SettingsHelper.getUserAgent(this.serverUri);
        this.receiver = "rtc:" + targetAddress + "@" + this.serverUri;
        this.events = events;
        this.localBroadcastManager = LocalBroadcastManager.getInstance(context);
        this.roomId = roomId;
        this.clientId = Utils.generateRandom(8);
        this.remoteDevice = clientDevice;
        executor = Executors.newSingleThreadExecutor();
        clientState = ConnectionState.NEW;
    }

    @Override
    public void onOpen(ServerHandshake handShakeData) {
        Log.d(TAG, "[RtcMessageClient]: web socket client connected to the server");
        clientState = ConnectionState.OPENED;
        setInviteExpireTime(3000); // the "invite-ack" should received in 3 seconds.
        if(this.initiator)
            sendInvite(); // send invite (I am the initiator)
        else
            sendInviteAck();
    }

    @Override
    public void onMessage(String message) {
        if(TextUtils.isEmpty(message)) return;
        Log.d(TAG, "[RtcMessageClient]: we received " + message);
        try {
            JSONObject json = new JSONObject(message);

            if(json.has("error")) {
                String error = json.getString("error");
                if(!TextUtils.isEmpty(error)) {
                    Log.e(TAG, "[RtcMessageClient]: error -> " + error);
                    return;
                }
            }

            if( json.has("receiver")) {
                this.receiver = json.getString("receiver");
            }

            SessionDescription sdp;
            switch(json.getString("method")) {
                case RtcMethod.INVITE:
                    /////////////////////////////////////////////////////////////////////
                    // mobile phone will receive "invite" message over Firebase message
                    /////////////////////////////////////////////////////////////////////
                   Log.e(TAG, "[RtcMessageClient]: Okay I joined the room!!" + roomId);
//                        events.onInviteReceived(false,
//                                json.getString("sender"),
//                                json.getString("device"));
                    break;
                case RtcMethod.OK:
                    try {
                        clientState = ConnectionState.INVITED;
                        this.clientId = json.getString("clientid");
                        if (json.has("roomid")) {
                            this.roomId = json.getString("roomid");
                        }
                        events.onInviteUpdated(true, clientId);

                    } catch (NumberFormatException e) {
                        e.printStackTrace();
                    }
                    break;
                case RtcMethod.UPDATE:
                    try {
                        clientState = ConnectionState.INVITED;
                        this.clientId = json.getString("clientid");
                        events.onInviteUpdated(false, clientId);
                    }
                    catch(NumberFormatException e) {
                        e.printStackTrace();
                    }
                    break;
                case RtcMethod.INVITE_ACK:
                    resetInviteExpireTime();
                    clientState = ConnectionState.INVITED;
                    events.onInviteAckReceived(false,
                            json.getString("sender"),
                            json.getString("device"));
                    //임시
                    //events.onRemoteAccepted(false, json.getString("sender"),
                    //        json.getString("device"));
                    break;
                case RtcMethod.SERVER_ACCEPT:
                    clientState = ConnectionState.INVITED;
                    this.officeSerialCode = json.optString("officeSerialCode", "000000");
                    this.guardSerialCode = json.optString("guardSerialCode", "111111");
                    events.onRemoteAccepted(false, json.getString("sender"),
                            json.getString("device"));
                    Log.d(TAG, "[RtcMessageClient]: remote accepted and send acceptAck");
                    sendAcceptAck();
                    break;
                case RtcMethod.SERVER_OFFER:
                    // Offer comes at first from the server
                    // We need to save it...
                    clientState = ConnectionState.INVITED;
                    sdp = new SessionDescription(
                            SessionDescription.Type.OFFER, json.getString("sdp"));

                    AppRTCClient.SignalingParameters parameters = new AppRTCClient.SignalingParameters(
                            // Ice servers are not needed for direct connections.
                            SettingsHelper.getIceServerList(),
                            false, // This code will only be run on the client side. So, we are not the initiator.
                            null, // clientId
                            null, // wssUrl
                            null, // wssPostUrl
                            sdp, // offerSdp
                            null // iceCandidates
                    );
                    events.onConnectedToRoom(false,parameters);


                    break;

                case RtcMethod.CANDIDATE:
                    clientState = ConnectionState.INVITED;

                    if (json.has("candidate")) {
                        if(json.has("sdp")) {
                            json.remove("sdp");
                        }
                        events.onRemoteIceCandidate(false,JsonUtil.toJavaCandidate(json));
                    }
                    break;
                case RtcMethod.SERVER_PICKUP:
                    events.onPickUpCall(false);
                    Log.d(TAG, "[RtcMessageClient]: remote pickup and send pickup Ack");
                    sendPickUpAck();
                    break;
                case RtcMethod.REMOVE_CANDIDATES:
                    JSONArray candidateArray = json.getJSONArray("candidates");
                    IceCandidate[] candidates = new IceCandidate[candidateArray.length()];
                    for (int i = 0; i < candidateArray.length(); ++i) {
                        candidates[i] = JsonUtil.toJavaCandidate(candidateArray.getJSONObject(i));
                    }
                    events.onRemoteIceCandidatesRemoved(false,candidates);
                    break;
                case RtcMethod.CLIENT_ANSWER:
                    Log.e(TAG, "[RtcMessageClient]: the client should not receive this message");
                    if( json.has("sdp")) {
                        sdp = new SessionDescription(
                                SessionDescription.Type.ANSWER, json.getString("sdp"));
                        events.onRemoteDescription(false,sdp);
                    }

                    break;
                case RtcMethod.INFO_MESSAGE:
                    events.onRemoteMessage(false, json.getString("message"));
                    break;
                case RtcMethod.ACCEPT_ACK:
                    break;
                case RtcMethod.INVITE_AWAY:
                case RtcMethod.BYE:
                    events.onChannelClose(false);
                    break;
                default:
                    reportError("Unexpected WS message: " + message);
                    break;

            }
        } catch (JSONException e) {
            reportError("TCP message JSON parsing error: " + e.toString());
        }
    }

    private void sendPickUpAck() {
        try {
            executor.execute(() -> {
                if (clientState != ConnectionState.INVITED) {
                    reportError("[RTCMessageServer]: Sending pickup ack in non invited state. " + clientState);
                    return;
                }
                Log.d(TAG, "[RTCMessageClient] Send pickup ack I'm receive call");
                RtcMessage message = new RtcMessage(RtcMethod.SERVER_PICKUP_ACK,
                        this.sender,
                        this.receiver, "100",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, this.clientId);
                //JSONObject json = message.toAcceptAck();
                JSONObject json = message.toJsonObject();
                //JsonUtil.jsonPut(json, "type", "accept");
                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send pickup Ack" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
                clientState = ConnectionState.INVITED;
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(), e);
        }
    }


    @Override
    public void onClose(int code, String reason, boolean remote) {
        Log.d(TAG, "[RtcMessageClient]: web socket client closed");
        clientState = ConnectionState.CLOSED;
        executor.shutdown();
    }

    @Override
    public void onError(Exception ex) {
        Log.d(TAG, "[RtcMessageClient]: web socket client got an error" );
        Log.e(TAG,ex.getMessage(), ex);
        clientState = ConnectionState.ERROR;
    }


    public String getRoomId() {
        return roomId;
    }

    public String getClientId() {
        return clientId;
    }

    public boolean isConnected() {
        return (clientState == ConnectionState.CONNECTED);
    }

    // AppRTCClient implementation
    /**
     * Connects to the room, roomId in connectionsParameters is required. roomId must be a valid
     * IP address matching IP_PATTERN.
     */
    @Override
    public void startConnecting() {
        Log.d(TAG,"[RtcMessageClient]: connecting to server: " + this.receiver);
        try {
            executor.execute(this::connect);
        }
        catch(RejectedExecutionException | IllegalArgumentException e) {
            Log.e(TAG, "[RtcMessageClient]: connecting....");
        }
    }

    @Override
    public void sendInvite() {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RtcMessageClient]: Send invite");
                if (clientState != ConnectionState.OPENED) {
                    reportError("[RtcMessageClient]: Sending invite in non opened state.");
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.INVITE,
                        this.sender, this.receiver, "100",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, String.valueOf(this.clientId));
                try {
                    String messageString = message.toJsonObject().toString();
                    Log.d(TAG, "[RtcMessageClient]:Send invite" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    @Override
    public void sendInviteAck() {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RtcMessageClient]: Send invite-ack");
                if (clientState != ConnectionState.OPENED) {
                    reportError("Sending invite in non opened state.");
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.INVITE_ACK,
                        this.sender, this.receiver, "180",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, this.clientId);
                try {
                    String messageString = message.toJsonObject().toString();
                    Log.d(TAG, "[RtcMessageClient]:Send invite" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    @Override
    public void sendAccept() {
        try {
            executor.execute(() -> {
                if (clientState != ConnectionState.INVITED) {
                    reportError("[RTCMessageServer]: Sending Accept in non invited state. " + clientState);
                    return;
                }
                Log.d(TAG, "[RTCMessageClient] Send Accept");
                clientState = ConnectionState.CONNECTED;
                RtcMessage message = new RtcMessage(RtcMethod.SERVER_ACCEPT,
                        this.sender,
                        this.receiver, "200",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "type", "accept");
                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send invite" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    @Override
    public void sendAcceptAck() {
        try {
            executor.execute(() -> {
                if (clientState != ConnectionState.INVITED) {
                    reportError("[RTCMessageServer]: Sending Accept in non invited state. " + clientState);
                    return;
                }
                Log.d(TAG, "[RTCMessageClient] Send Accept I'm receive call");
                RtcMessage message = new RtcMessage(RtcMethod.ACCEPT_ACK,
                        this.sender,
                        this.receiver, "100",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, this.clientId,
                        this.guardSerialCode,this.officeSerialCode);
                //JSONObject json = message.toAcceptAck();
                JSONObject json = message.toJsonObject();
                //JsonUtil.jsonPut(json, "type", "accept");

                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send Accet Ack" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
                clientState = ConnectionState.INVITED;
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    @Override
    public void sendInfoMessage(String info) {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RtcMessageClient]: Send Info Message");
                if (clientState != ConnectionState.CONNECTED && clientState != ConnectionState.INVITED) {
                    reportError("Sending offer SDP in non connected state.");
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.INFO_MESSAGE,
                        this.sender, this.receiver, "200",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "info", info);
                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send Info Message" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    @Override
    public void sendOfferSdp(SessionDescription sdp) {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RtcMessageClient]: Send Offer Sdp");
                if (clientState != ConnectionState.INVITED) {
                    reportError("Sending Offer SDP in non invited state."  + clientState );
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.SERVER_OFFER,
                        this.sender, this.receiver, "200",
                        SettingsHelper.getDeviceString(),this.remoteDevice, this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "sdp", sdp.description);
                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send Offer Sdp" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    @Override
    public void sendAnswerSdp(SessionDescription sdp) {
        try {
            executor.execute(() -> {
                if (clientState != ConnectionState.INVITED) {
                    reportError("Sending Answer SDP in non invited state. " + clientState);
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.CLIENT_ANSWER,
                        this.sender, this.receiver, "200",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "sdp", sdp.description);
                try {
                    String messageString = json.toString();
                    send(messageString);
                    Log.d(TAG, "[RtcMessageClient]:Send Answer Sdp" + messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }

            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }

        clientState = ConnectionState.INVITED;
    }

    // AppRTCClient implementation
    @Override
    public void sendLocalIceCandidate(IceCandidate candidate) {
        try {
            executor.execute(() -> {
                if (clientState != ConnectionState.INVITED) {
                    reportError("Sending ICE candidate in non invited state. " + clientState);
                    return;
                }
                Log.d(TAG, "[RtcMessageClient]: Send Local IceCandidate");
                RtcMessage message = new RtcMessage(RtcMethod.CANDIDATE,
                        this.sender, this.receiver, "200",
                        SettingsHelper.getDeviceString(),this.remoteDevice, this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "label", candidate.sdpMLineIndex);
                JsonUtil.jsonPut(json, "id", candidate.sdpMid);
                JsonUtil.jsonPut(json, "candidate", candidate.sdp);
                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send Local IceCandidate" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    // AppRTCClient implementation
    @Override
    public void sendLocalIceCandidateRemovals(IceCandidate[] candidates) {
        try {
            executor.execute(() -> {
                if (clientState != ConnectionState.CONNECTED) {
                    reportError("Sending ICE candidate removals in non connected state.");
                    return;
                }
                Log.d(TAG, "[RtcMessageClient]: Send Local IceCandidate removals ");
                RtcMessage message = new RtcMessage(RtcMethod.REMOVE_CANDIDATES,
                        this.sender, this.receiver, "200",
                        SettingsHelper.getDeviceString(), this.remoteDevice,this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JSONArray jsonArray = new JSONArray();
                for (final IceCandidate candidate : candidates) {
                    jsonArray.put(JsonUtil.toJsonCandidate(candidate));
                }
                JsonUtil.jsonPut(json, "candidates", jsonArray);
                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send Local IceCandidate removals" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    @Override
    public void sendBye(int code) {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RtcMessageClient]: Send Bye: " + code);
                RtcMessage message = new RtcMessage(RtcMethod.BYE,
                        this.sender, this.receiver, String.valueOf(code),
                        SettingsHelper.getDeviceString(),this.remoteDevice, this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "type", "bye");
                try {
                    String messageString = json.toString();
                    Log.d(TAG, "[RtcMessageClient]:Send Bye" + messageString);
                    send(messageString);
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageClient]: socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }

    private void doCleanup() {
        try {
            // === 기존 disconnect() 안에서 하던 실제 정리 로직들을 이곳으로 이동 ===
            // 예: 소켓/채널/리스너/타이머 해제, 큐 비우기 등
            final var s = getSocket(); // 스냅샷
            if (s != null) {
                closeConnection(200, "bye"); // 내부가 멱등(여러 번 호출해도 안전)하다는 전제
            }
            // ... 기타 리소스 정리
           Log.d(TAG, "[RtcMessageClient] socket cleanup done.");
        } catch (Throwable t) {
            Log.e(TAG, "[RtcMessageClient] doCleanup() error", t);
        } finally {
            closed.set(true); // 재호출 방지
        }
    }
    @Override
    public void disconnect() {
//        try {
//            executor.execute(() -> {
//                Log.d(TAG, "[RtcMessageClient]: disconnect from the server");
//                closeConnection(200, "bye");
//            });
//        }
//        catch(RejectedExecutionException e) {
//            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
//        }

        // 이미 닫혔으면 바로 리턴 (중복 호출 방지)
        if (!closed.compareAndSet(false, true)) {
            android.util.Log.d(TAG, "disconnect(): already closed, skip");
            return;
        }

        // 선택: 로컬에서 닫기 시작 마킹 (원인 추적용)
        localCloseInitiated.set(true);

        Runnable task = this::doCleanup;

        // 사용 중인 executor 확인
        java.util.concurrent.ExecutorService exec = this.executor;

        // 풀이 없거나 이미 내려간 상태면 인라인 실행 (예외/로그 노이즈 방지)
        if (exec == null || exec.isShutdown() || exec.isTerminated()) {
            android.util.Log.d(TAG, "disconnect(): executor down, run inline");
            task.run();
            return;
        }

        try {
            exec.execute(task);
        } catch (java.util.concurrent.RejectedExecutionException ex) {
            // 거부되면 동기 실행으로 폴백 → 더 이상 예외 없음
            android.util.Log.w(TAG, "disconnect(): rejected, run inline", ex);
            task.run();
        }


    }

    // --------------------------------------------------------------------
    // Helper functions.
    private void reportError(final String errorMessage) {
        Log.e(TAG, errorMessage);
        try {
            executor.execute(() -> {
                if (clientState != ConnectionState.ERROR) {
                    //clientState = ConnectionState.ERROR; // this will block the message to be sent.
                    events.onChannelError(false, errorMessage);
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageClient]: " + e.getMessage(),e);
        }
    }
}
