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


package com.pluto.hn.home.commonlib.cs;

public class XLobbyIOUserSet extends XJsonMsg {

    public final static String TYPE_PWD = "1";
    public final static String TYPE_CARD = "2";
    public final static String FLAG_WHOLE_RES = "0";
    public final static String FLAG_INDIV_RES = "1";

    public final static String CMD_REGISTER = "1";
    public final static String CMD_REMOVE = "2";

    public Data data;

    public static class Data {
        public String lobbyIOUserType;
        public String dataFlag;
        public String cmdType;
        public String dongho;
        public String cardNo;
        public String ioValue; // 1.0.9
    }

    public XLobbyIOUserSet() {
        super();
        data = new Data();
    }
}
