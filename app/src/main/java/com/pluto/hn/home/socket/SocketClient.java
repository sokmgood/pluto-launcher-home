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

import com.pluto.hn.home.commonlib.utils.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

public class SocketClient {
    private static final String TAG = "SocketClient";

    public enum Encoding {
        ASCII("ASCII"),
        UTF16LE("UTF-16LE");

        private final String charsetName;

        Encoding(String charsetName) {
            this.charsetName = charsetName;
        }

        public String getCharsetName() {
            return charsetName;
        }
    }

    private final Socket socket;
    private final BufferedReader reader;
    private final PrintWriter writer;
    private final SocketCallback callback;
    private final MessageParser parser;
    private final Encoding encoding;

    public interface SocketCallback {
        void onMessageReceived(Object message);
        void onConnectionStateChanged(boolean isConnected);
        void onError(String error);
    }

    public SocketClient(String host, int port, SocketCallback callback,
                        MessageParser parser, Encoding encoding) throws IOException {
        this.callback = callback;
        this.parser = parser;
        this.encoding = encoding;
        this.socket = new Socket(host, port);

        this.reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), encoding.getCharsetName())
        );
        this.writer = new PrintWriter(
                new OutputStreamWriter(socket.getOutputStream(), encoding.getCharsetName()),
                true
        );
    }

    public void sendMessage(Object message) {
        if (writer != null && !socket.isClosed()) {
            try {
                String encodedMessage = parser.encode(message);
                writer.println(encodedMessage);
            } catch (Exception e) {
                callback.onError("Message encoding error: " + e.getMessage());
            }
        }
    }

    public void startReading() {
        new Thread(() -> {
            while (!Thread.currentThread().isInterrupted() && !socket.isClosed()) {
                try {
                    String message = reader.readLine();
                    if (message != null) {
                        Object decodedMessage = parser.decode(message);
                        callback.onMessageReceived(decodedMessage);
                    }
                } catch (Exception e) {
                    callback.onError("Reading error: " + e.getMessage());
                    break;
                }
            }
        }).start();
    }

    public void close() {
        try {
            if (writer != null) writer.close();
            if (reader != null) reader.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            Logger.e(TAG, "Error closing socket: " + e.getMessage());
        }
    }
}