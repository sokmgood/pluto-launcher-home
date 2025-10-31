package com.pluto.hn.home.signal;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.pluto.hn.home.commonlib.helper.SettingsHelper;
import com.pluto.hn.home.commonlib.utils.Utils;
import com.pluto.hn.home.service.CallStackService;
import com.pluto.hn.home.session.CallClient;

import org.java_websocket.WebSocket;
import org.java_websocket.drafts.Draft;
import org.java_websocket.exceptions.InvalidDataException;
import org.java_websocket.exceptions.WebsocketNotConnectedException;
import org.java_websocket.framing.Framedata;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.handshake.ServerHandshakeBuilder;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.webrtc.IceCandidate;
import org.webrtc.SessionDescription;

import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * A simple WebSocketServer implementation. Keeps track of a "chatroom".
 */
public class RtcMessageServer extends WebSocketServer implements IRtcMessageActions  {

    private static final String TAG = "RtcMessageServer";

    public static final String INCOMING_CALL_DETECTED = RtcMessageServer.class.getCanonicalName() + ".INCOMING_CALL_DETECTED";

    private final Handler handler;
    private final ExecutorService executor;
    private final LocalBroadcastManager localBroadcastManager;
    private final List<IRtcMessageEvents> eventCallbacks;
    private ConnectionState serverState;
    private boolean sessionLock = false;
    private String remoteAgentString = "";

    private WebSocket remoteSocket;
    private String roomId;
    private String clientId;

    private final Runnable remoteConnectionChecker
            = new Runnable() {
        @Override
        public void run() {
            sessionLock = false;
            remoteSocket.closeConnection(100, "bye");
            for(IRtcMessageEvents events : eventCallbacks) {
                events.onChannelClose(true);
            }
            remoteSocket = null;
        }
    };

    private void setConnectionExpireTime(int ms) {
        handler.removeCallbacks(remoteConnectionChecker);
        handler.postDelayed(remoteConnectionChecker, ms);
    }

    private void resetConnectionExpireTime() {
        handler.removeCallbacks(remoteConnectionChecker);
    }

    public RtcMessageServer(Context context, int port) throws UnknownHostException {
        super(new InetSocketAddress(port));
        setReuseAddr(true);
        this.roomId = Utils.generateRandom(8);
        this.clientId = Utils.generateRandom(8);
        this.handler = new Handler(Looper.myLooper());
        this.localBroadcastManager = LocalBroadcastManager.getInstance(context);
        this.executor = Executors.newSingleThreadExecutor();
        this.eventCallbacks = new ArrayList<>();
    }

    public void registerCallback(IRtcMessageEvents callback){
        if(!this.eventCallbacks.contains(callback))
            this.eventCallbacks.add(callback);
    }

    public void unregisterCallback(IRtcMessageEvents callback) {
        this.eventCallbacks.remove(callback);
    }

    public boolean isConnected() {
        return (sessionLock && remoteSocket != null);
    }


    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        /* single client accepted */
        Log.d(TAG,conn + " has join the room!");
        try {
            String ipAddress = conn.getRemoteSocketAddress().getAddress().getHostAddress();
            if("127.0.0.1".equals(ipAddress)) {
                Log.d(TAG, "[RtcMessageServer]: Local host is connected.. this is probably testing reason! keep going..");
            }
        }
        catch (NullPointerException e) {
            e.printStackTrace();
            return;
        }

        try {
            if (!sessionLock) {
                sessionLock = true;
                remoteSocket = conn;
                setConnectionExpireTime(3000); // the invite message should be arrived in 3 seconds;
            }
            else {
                if(remoteSocket != conn) {
                    remoteSocket = conn;
                    Log.e(TAG, "[RtcMessageServer]: connection has been changed.....");
                }
//                if(remoteSocket!=null && remoteSocket != conn)
//                    sendBye(486);
            }
        }
        catch (Exception e) {
            e.printStackTrace();;
        }
    }


    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        Log.d(TAG,"[RtcMessageServer]: " + conn + " has left the room!");
        if(sessionLock && remoteSocket == conn) {
            for(IRtcMessageEvents events : this.eventCallbacks) {
                events.onChannelClose(true);
            }
            sessionLock = false;
        }
    }


    @Override
    public void onMessage(WebSocket conn, String msg) {
        Log.d(TAG, "[RtcMessageServer] got : " + msg);
        try {
            JSONObject json = new JSONObject(msg);
            SessionDescription sdp;
            switch(json.getString("method")) {
                case RtcMethod.INVITE:
                    resetConnectionExpireTime();
                    //////////////////////////////////////
                    CallClient callClient = new CallClient(true);
                    callClient.callType = "voip";
                    callClient.agent = json.getString("sender");
                    callClient.device = json.getString("device");
                    callClient.ip = conn.getRemoteSocketAddress().getAddress().getHostAddress();
                    remoteAgentString = callClient.agent;
                    //////////////////////////////////////
                    if("127.0.0.1".equals( callClient.ip)) {
                        Log.e(TAG, "my address = " + callClient.agent);
                        Log.e(TAG, "my device = " + callClient.device);
                        Log.e(TAG, "my ipaddress = " +  callClient.ip);
                    }
                    else {
                        Intent intent = new Intent(INCOMING_CALL_DETECTED);
                        intent.putExtra(CallStackService.kBundlePeerClient, callClient);
                        localBroadcastManager.sendBroadcast(intent);
                    }
                    serverState = ConnectionState.INVITED;
                    sendInviteAck(); // we must send it  back to the client
                    break;
                case RtcMethod.INVITE_ACK:
                    Log.e(TAG, "[RtcMessageServer] the server cannot receive this message " + RtcMethod.INVITE_ACK);
                    break;
                case RtcMethod.CANDIDATE:
                    for(IRtcMessageEvents events : this.eventCallbacks) {
                        events.onRemoteIceCandidate(true, JsonUtil.toJavaCandidate(json));
                    }
                    break;
                case RtcMethod.REMOVE_CANDIDATES:
                    JSONArray candidateArray = json.getJSONArray("candidates");
                    IceCandidate[] candidates = new IceCandidate[candidateArray.length()];
                    for (int i = 0; i < candidateArray.length(); ++i) {
                        candidates[i] = JsonUtil.toJavaCandidate(candidateArray.getJSONObject(i));
                    }
                    for (IRtcMessageEvents events : this.eventCallbacks) {
                        events.onRemoteIceCandidatesRemoved(true, candidates);
                    }
                    break;
                case RtcMethod.CLIENT_ANSWER:
                    // the client send Answer after sending offer
                    sdp = new SessionDescription(
                            SessionDescription.Type.ANSWER, json.getString("sdp"));
                    for(IRtcMessageEvents events : this.eventCallbacks) {
                        events.onRemoteDescription(true, sdp);
                    }
                    break;
                case RtcMethod.SERVER_OFFER:
                    Log.e(TAG, "[RtcMessageServer] the server cannot receive this message " + RtcMethod.SERVER_OFFER);
                    break;
                case RtcMethod.SERVER_ACCEPT:
                    Log.e(TAG, "[RtcMessageServer] the server cannot receive this message " + RtcMethod.SERVER_ACCEPT);
                    break;
                case RtcMethod.BYE:
                    for(IRtcMessageEvents events : this.eventCallbacks) {
                        events.onChannelClose(true);
                    }
                    break;
                default:
                    reportError("Unexpected WS message: " + msg);
                    break;

            }
        } catch (JSONException e) {
            reportError("TCP message JSON parsing error: " + e.toString());
        }
    }

    @Override
    public void onMessage(WebSocket conn, ByteBuffer message) {
        Log.d(TAG, "[RtcMessageServer]" + conn + "/ ChatServer onMessage(ByteBuffer) : " + message);
    }


    @Override
    public void onError(WebSocket conn, Exception ex) {
        ex.printStackTrace();
        if (conn != null) {
            // some errors like port binding failed may not be assignable to a specific websocket
        }
    }

    @Override
    public void onStart() {
        Log.d(TAG,"[RtcMessageServer] Web socket server started!");
        setConnectionLostTimeout(0);
//        setConnectionLostTimeout(100);
    }

    @Override
    public void startConnecting() {
        Log.e(TAG, "[RtcMessageServer] this is not server operation");
    }

    @Override
    public void sendInvite() {
        Log.e(TAG, "[RtcMessageServer] this is not server operation");
    }

    @Override
    public void sendInviteAck() {
        try {
            executor.execute(() -> {
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                Log.d(TAG, "[RtcMessageServer] Send invite-ack");
                if (serverState != ConnectionState.INVITED) {
                    reportError("Sending invite in non invited state.");
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.INVITE_ACK,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "180",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                try {
                    remoteSocket.send(message.toJsonObject().toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageServer] socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "exception: " + e.getMessage());
        }
    }

    @Override
    public void sendOfferSdp(final SessionDescription sdp) {
        try {
            executor.execute(() -> {
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                Log.d(TAG, "[RtcMessageServer] Send Offer Sdp");
                if (serverState != ConnectionState.CONNECTED) {
                    reportError("Sending offer SDP in non CONNECTED state.");
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.SERVER_OFFER,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "200",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "sdp", sdp.description);
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "exception: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageServer]" + e.getMessage());
        }
    }

    /* AppRtcClient */
    @Override
    public void sendAnswerSdp(final SessionDescription sdp) {
        try {
            executor.execute(() -> {
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.CLIENT_ANSWER,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "200",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "sdp", sdp.description);
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageServer]: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageServer]: " + e.getMessage());
        }
    }

    /* AppRtcClient */
    @Override
    public void sendLocalIceCandidate(final IceCandidate candidate) {
        try {
            executor.execute(() -> {
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                Log.d(TAG, "[RtcMessageServer]:Send Local IceCandidate");

                if (serverState != ConnectionState.CONNECTED) {
                    reportError("Sending ICE candidate in non connected state.");
                    return;
                }

                RtcMessage message = new RtcMessage(RtcMethod.CANDIDATE,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "200",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "label", candidate.sdpMLineIndex);
                JsonUtil.jsonPut(json, "id", candidate.sdpMid);
                JsonUtil.jsonPut(json, "candidate", candidate.sdp);
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageServer]: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "exception: " + e.getMessage());
        }
    }

    /* AppRtcClient */
    @Override
    public void sendLocalIceCandidateRemovals(final IceCandidate[] candidates) {
        try {
            executor.execute(() -> {
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                Log.d(TAG, "[RtcMessageServer]: Send Local IceCandidate Removal");

                if (serverState != ConnectionState.CONNECTED) {
                    reportError("Sending ICE candidate removals in non connected state.");
                    return;
                }

                RtcMessage message = new RtcMessage(RtcMethod.REMOVE_CANDIDATES,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "200",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);

                JSONArray jsonArray = new JSONArray();
                for (final IceCandidate candidate : candidates) {
                    jsonArray.put(JsonUtil.toJsonCandidate(candidate));
                }
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "candidates", jsonArray);
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RtcMessageServer]: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RtcMessageServer]: " + e.getMessage());
        }
    }

    @Override
    public void sendAccept() {
        try {
            executor.execute(() -> {
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                if (serverState != ConnectionState.INVITED) {
                    reportError("[RTCMessageServer]: Sending Accept in non invited state. " + serverState);
                    return;
                }
                Log.d(TAG, "[RTCMessageServer]: Send Accept");
                serverState = ConnectionState.CONNECTED;
                RtcMessage message = new RtcMessage(RtcMethod.SERVER_ACCEPT,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "200",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "type", "accept");
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RTCMessageServer]: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RTCMessageServer]: " + e.getMessage());
        }
    }

    @Override
    public void sendAcceptAck() {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RTCMessageServer]: Send sendAcceptAck");
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                if (serverState != ConnectionState.INVITED) {
                    reportError("Sending sendAcceptAck in non INVITED state.");
                    return;
                }

                RtcMessage message = new RtcMessage(RtcMethod.ACCEPT_ACK,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "200",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                //JsonUtil.jsonPut(json, "info", info);
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RTCMessageServer]: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RTCMessageServer]: " + e.getMessage());
        }
    }

    @Override
    public void sendInfoMessage(String info) {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RTCMessageServer]: Send Info Message");
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                if (serverState != ConnectionState.CONNECTED) {
                    reportError("Sending ICE candidate removals in non connected state.");
                    return;
                }

                RtcMessage message = new RtcMessage(RtcMethod.INFO_MESSAGE,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, "200",
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "info", info);
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RTCMessageServer]: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RTCMessageServer]: " + e.getMessage());
        }
    }

    @Override
    public void sendBye(int code) {
        try {
            executor.execute(() -> {
                Log.d(TAG, "[RTCMessageServer]: Send Bye: " + code);
                if(remoteSocket == null) {
                    //Log.e(TAG, "remote client is disconnected");
                    return;
                }
                RtcMessage message = new RtcMessage(RtcMethod.BYE,
                        SettingsHelper.getUserAgent(SettingsHelper.WSSERVER),
                        remoteAgentString, String.valueOf(code),
                        SettingsHelper.getDeviceString(), this.roomId, this.clientId);
                JSONObject json = message.toJsonObject();
                JsonUtil.jsonPut(json, "type", "bye");
                try {
                    remoteSocket.send(json.toString());
                }
                catch(WebsocketNotConnectedException e) {
                    Log.e(TAG, "[RTCMessageServer]: " + "socket not connected");
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RTCMessageServer]: " + e.getMessage());
        }
    }

    @Override
    public void disconnect() {

    }

    private void reportError(final String errorMessage) {
        Log.e(TAG, errorMessage);
        try {
            executor.execute(() -> {
                if (serverState != ConnectionState.ERROR) {
                    //serverState = ConnectionState.ERROR;
                    for (IRtcMessageEvents events : this.eventCallbacks) {
                        events.onChannelError(true, errorMessage);
                    }
                }
            });
        }
        catch(RejectedExecutionException e) {
            Log.e(TAG, "[RTCMessageServer]: " + e.getMessage());
        }
    }

    /* for debugging purpose */
    @Override
    public ServerHandshakeBuilder onWebsocketHandshakeReceivedAsServer(WebSocket conn, Draft draft, ClientHandshake request) throws InvalidDataException {
        Log.d(TAG, "[RTCMessageServer]: onWebsocketHandshakeReceivedAsServer");
        return super.onWebsocketHandshakeReceivedAsServer(conn, draft, request);
    }

    @Override
    public void onWebsocketPing(WebSocket conn, Framedata f) {
        Log.d(TAG, "[RTCMessageServer]: onWebsocketPing");
        super.onWebsocketPing(conn, f);
    }
}