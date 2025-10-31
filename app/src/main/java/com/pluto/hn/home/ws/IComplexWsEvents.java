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

import org.java_websocket.client.WebSocketClient;

public interface IComplexWsEvents {

    void onChannelOpened(WebSocketClient client);

    void onChannelConnected(WebSocketClient client);
    /**
     * Callback fired once remote send some type of message
     */
    void onChannelMessage(WebSocketClient client, final String message);

    /**
     * Callback fired once channel is closed.
     */
    void onChannelClose(WebSocketClient client, final String reason);

    /**
     * Callback fired once channel error happened.
     */
    void onChannelError(WebSocketClient client, final String description);
}
