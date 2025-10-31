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

import java.util.ArrayList;
import java.util.List;

public class QLobbyIOUserRes extends QJsonMsg {

    public static final String TYPE_PASSWORD = "1";
    public static final String TYPE_CARD = "2";

    public static final String FLAG_WHOLE = "0";
    public static final String FLAG_INDV = "1";

    public static class Data {
        public List<DonghoCard> donghoCard;
        public List<DonghoPwd> donghoPwd;
        public String dataFlag;
    }

    public static class DonghoCard {
        public String dongho;
        public List<String> cardNo = new ArrayList<>();
    }

    public static class DonghoPwd {
        public String dongho;
        public String ioPwd;
    }

    public Data data;
    public QLobbyIOUserRes(boolean result) {
        super(FunctionID.LOBBY_IO_USER_REQ, result);
        data = new Data();
    }
    public QLobbyIOUserRes(boolean result, String tid) {
        super(FunctionID.LOBBY_IO_USER_REQ, result, tid);
        data = new Data();
    }
}
