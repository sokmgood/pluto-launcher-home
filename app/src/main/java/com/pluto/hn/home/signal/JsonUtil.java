package com.pluto.hn.home.signal;

import org.json.JSONException;
import org.json.JSONObject;
import org.webrtc.IceCandidate;

public class JsonUtil {

    // Converts a Java candidate to a JSONObject.
    public static JSONObject toJsonCandidate(final IceCandidate candidate) {
        JSONObject json = new JSONObject();
        jsonPut(json, "label", candidate.sdpMLineIndex);
        jsonPut(json, "id", candidate.sdpMid);
        jsonPut(json, "candidate", candidate.sdp);
        return json;
    }

    public static void jsonPut(JSONObject json, String key, Object value) {
        try {
            json.put(key, value);
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    public static IceCandidate toJavaCandidate(String jsonString) throws JSONException {
        JSONObject json = new JSONObject(jsonString);
        return new IceCandidate(
                json.getString("id"), json.getInt("label"), json.getString("candidate"));
    }

    public static IceCandidate toJavaCandidate(JSONObject json) throws JSONException {
        return new IceCandidate(
                json.getString("id"), json.getInt("label"), json.getString("candidate"));
    }
}
