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
 * - entranceDtime = "yyyyMMddHHmmss"
 * - entranceMethod =
 *      0: -
 *      1; 출입카드
 *      2: 비밀번호
 *      3: BLE
 */
public class QLobbyEntranceNotify extends QJsonMsg {
    
    public static final String METHOD_NONE = "0";
    public static final String METHOD_PWD = "1";
    public static final String METHOD_CARD = "2";
    
    public static final String ENTRANCE_ABNORMAL = "0";
    public static final String ENTRANCE_NORMAL = "1";

    public Data data;

    public static class Data {
        public String occurTime;
        public String lobbyIOUserType; // "1" (비밀번호), "2" (출입카드)
        public String dongho;
        public String cardNo;
        public String entranceFlag;
    }
    public QLobbyEntranceNotify() {
        super(FunctionID.LOBBY_ENTRANCE_NOTIFY, true);
        data = new Data();
    }

    public QLobbyEntranceNotify(String time, String method) {
        super(FunctionID.LOBBY_ENTRANCE_NOTIFY, true);
        data = new Data();
        data.occurTime = time;
        data.lobbyIOUserType = method;
    }
}
