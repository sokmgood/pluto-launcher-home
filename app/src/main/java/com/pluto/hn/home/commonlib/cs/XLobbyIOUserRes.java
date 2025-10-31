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

import java.util.List;

public class XLobbyIOUserRes extends XJsonMsg {
    public Data data;
    public String resultCode;
    public static final String FLAG_WHOLE = "0";
    public static final String FLAG_INDV = "1";

    public static class Data {
        public String lobbyIOUserType;
        public List<DonghoCard> donghoCard;
        public List<DonghoPwd> donghoPwd;
        public String dataFlag;
    }

    public static class DonghoCard {
        public String dongho;
        public List<String> cardNo;
    }

    public static class DonghoPwd {
        public String dongho;
        public String ioPwd;
    }

    public XLobbyIOUserRes() {
        super();
        data = new Data();
    }
}
