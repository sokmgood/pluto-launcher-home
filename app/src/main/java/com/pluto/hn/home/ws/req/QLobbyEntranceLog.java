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

import java.util.List;

public class QLobbyEntranceLog extends QJsonMsg {

    public static final String TYPE_PASSWORD = "1";
    public static final String TYPE_CARD = "2";
    public static final String UNAPPROVED = "0";
    public static final String APPROVAL = "1";
    public Data data;

    public static class Data {
        public String dataLength;
        public List<InoutLog> inoutLog;
    }

    public QLobbyEntranceLog() {
        super(FunctionID.LOBBY_ENTRANCE_LOG, true);
        data = new Data();
    }

    public static class InoutLog {
        public String occurTime;
        public String lobbyIOUserType;
        public String dongho;
        public String cardNo;
        public String entranceFlag;
    }
}
