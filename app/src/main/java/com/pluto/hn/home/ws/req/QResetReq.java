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

import com.pluto.hn.home.commonlib.cs.CsUtils;
import com.pluto.hn.home.commonlib.cs.FunctionID;

public class QResetReq extends QJsonMsg {
    public Data data;

    public static class Data {
        public String softwareType;
    }

    public QResetReq(boolean resultOk) {
        super(FunctionID.RESET_REQ, resultOk);
        data = new Data();
        data.softwareType = CsUtils.SOFTWARE_TYPE;
    }

    public QResetReq(boolean resultOk, String tid) {
        super(FunctionID.RESET_REQ, resultOk, tid);
        data = new Data();
        data.softwareType = CsUtils.SOFTWARE_TYPE;
    }
}
