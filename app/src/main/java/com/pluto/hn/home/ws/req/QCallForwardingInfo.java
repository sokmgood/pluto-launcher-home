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

/**
 * 착신 상태 요청
 * direction: WallPad -> Guardphone
 */
public class QCallForwardingInfo extends QJsonMsg {

    public static class Data {
        public String occurTime; // N/A
        public String callForwardTo; // 착신대상 경비실기 IP Address
        public String callForwardStatus; //0: 해제, 1:착신
    }

    public Data data;
    public static final String CALL_FORWARDING_INFO = "CallForwardingInfo";

    public QCallForwardingInfo() {
        super(CALL_FORWARDING_INFO, true);
        data = new Data();
    }

}
