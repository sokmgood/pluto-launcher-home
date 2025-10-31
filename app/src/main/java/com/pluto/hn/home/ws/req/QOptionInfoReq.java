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

public class QOptionInfoReq extends QJsonMsg {
    public Data data;
    public static final String ALL = "0";
    public static final String CALL_TIME = "1";
    public static final String USE_PURPOSE_SET = "2";
    public static final String SOUND_SET = "3";
    public static final String SCREEN_SET = "4";
    public static final String SYSTEM_SET = "5";
    public static final String LOBBY_PWD_SET = "6";
    public static final String AUTO_UPDATE_SET = "7";

    public QOptionInfoReq(boolean result, String tid) {
        super(FunctionID.OPTION_INFO_REQ, true, tid);
        data = new Data();
    }

    public QOptionInfoReq(boolean result) {
        super(FunctionID.OPTION_INFO_REQ, true);
        data = new Data();

    }

    public static class Data {
        public String optType;
    }
}
