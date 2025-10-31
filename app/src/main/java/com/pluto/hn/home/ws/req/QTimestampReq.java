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
 * 6.11	시간정보 요청
 * 월패드가 단지서버로 현재 시간정보(Timestamp)를 요청하고 단지서버는 그에 대한 응답을 하는 기능이다.
 * 단지서버는 시간정보 요청 수신 단말의 Alive 상태 현황을 업데이트 한다.
 */
public class QTimestampReq extends QJsonMsg {

    public QTimestampReq() {
        super(FunctionID.TIMESTAMP_REQ, true);
    }
}
