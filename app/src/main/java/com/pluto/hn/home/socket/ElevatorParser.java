/*
 * Copyright (c) 2024 PLUTO.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * PLUTO. CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * PLUTO. CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */

package com.pluto.hn.home.socket;

import org.json.JSONException;
import org.json.JSONObject;

public class ElevatorParser implements MessageParser {
    private static final String COMMAND_ELEVatOR_CALL = "elevatorCall";
    private static final String RESPONSE_SUCCESS = "doorOpenSuccess";
    private static final String RESPONSE_FAILED = "doorOpenFailed";

    public static class ElevatorCommand {
        private String command;
        private long timestamp;
        private int floor;

        public ElevatorCommand(String command, int floor) {
            this.command = command;
            this.timestamp = System.currentTimeMillis();
            this.floor = floor;
        }

        // Getters and setters
        public String getCommand() { return command; }
        public long getTimestamp() { return timestamp; }
        public int getFloor() { return floor; }
    }

    public static class ElevatorResponse {
        private String response;
        private String reason;
        private boolean success;

        public ElevatorResponse(String response, String reason) {
            this.response = response;
            this.reason = reason;
            this.success = RESPONSE_SUCCESS.equals(response);
        }

        public String getResponse() { return response; }
        public String getReason() { return reason; }
        public boolean isSuccess() { return success; }
    }

    @Override
    public String encode(Object message) throws JSONException {
        if (message instanceof ElevatorCommand) {
            ElevatorCommand cmd = (ElevatorCommand) message;
            JSONObject json = new JSONObject();
            json.put("command", cmd.getCommand());
            json.put("timestamp", cmd.getTimestamp());
            json.put("floor", cmd.getFloor());
            return json.toString();
        }
        throw new IllegalArgumentException("Unsupported message type");
    }

    @Override
    public Object decode(String message) throws JSONException {
        JSONObject json = new JSONObject(message);
        if (json.has("response")) {
            return new ElevatorResponse(
                    json.getString("response"),
                    json.optString("reason", "")
            );
        }
        throw new IllegalArgumentException("Invalid message format");
    }
}
