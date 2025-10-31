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
import com.pluto.hn.home.commonlib.cs.XLoginReq;

public class QSpecificInfoReq extends QJsonMsg {

    public XLoginReq.Data data;

    public QSpecificInfoReq(boolean resultOk) { super(FunctionID.SPECIFIC_INFO_REQ, resultOk);}

    public QSpecificInfoReq(boolean resultOk, String tid) {
        super(FunctionID.SPECIFIC_INFO_REQ, resultOk, tid);
        data = new XLoginReq.Data();
    }
}
