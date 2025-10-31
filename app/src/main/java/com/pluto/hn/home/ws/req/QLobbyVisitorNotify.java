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


package com.pluto.hn.home.ws.req;


import com.pluto.hn.home.commonlib.cs.FunctionID;

/**
 * PART 2
 * 2.8.1	방문자 통보
 */
public class QLobbyVisitorNotify extends QJsonMsg {

    public Data data;

    public static class Data {
        public String path;
        public String fileName;
    }
    public QLobbyVisitorNotify(boolean result) {
        super(FunctionID.LOBBY_VISITOR_NOTIFY, result);
        data = new Data();
    }

    public QLobbyVisitorNotify(boolean result, String path, String fileName) {
        super(FunctionID.LOBBY_VISITOR_NOTIFY, result);
        data = new Data();
        data.path = path;
        data.fileName = fileName;
    }
}
